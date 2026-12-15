package com.example.mastermartini

import com.example.mastermartini.data.model.Postre
import com.example.mastermartini.data.remote.MealApi
import com.example.mastermartini.data.repository.PostresRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Qué se prueba: PostresRepository, que une la API pública (Retrofit) con la tabla de favoritos (Room).
 * Qué se simula: la API (MockWebServer con respuestas escritas a mano, con la misma forma que TheMealDB) y el DAO de Room
 * (FakePostreDao en memoria). Retrofit, OkHttp y el repositorio son los reales.
 * Por qué importa: aquí se decide qué ve la persona cuando la API devuelve cosas raras (sin resultados, campos vacíos,
 * errores) y que lo guardado en el teléfono vuelve idéntico.
 */
class PostresRepositoryTest {

    private lateinit var server: MockWebServer
    private lateinit var dao: FakePostreDao
    private lateinit var repo: PostresRepository
    private var ahora = 1_000L

    @Before
    fun preparar() {
        server = MockWebServer().apply { start() }
        dao = FakePostreDao()
        repo = PostresRepository(MealApi.create(server.url("/").toString()), dao, reloj = { ahora })
    }

    @After
    fun cerrar() {
        server.shutdown()
    }

    @Test
    fun cargarPostres_pideLaCategoriaDessertYConvierteElListado() {
        server.enqueue(MockResponse().setBody(PostresJson.listado))

        val r = runBlocking { repo.cargarPostres() }

        assertEquals("GET /filter.php?c=Dessert", server.takeRequest().let { "${it.method} ${it.path}" })
        val lista = r.getOrNull().orEmpty()
        assertEquals(listOf("53138", "52768"), lista.map { it.id })
        assertEquals("Alfajores", lista[0].nombre)
        assertEquals("Argentina", lista[0].area)
        assertNull("el listado no trae receta: se pide aparte", lista[0].instrucciones)
    }

    @Test
    fun buscar_descartaLosQueNoSonPostres() {
        server.enqueue(MockResponse().setBody(PostresJson.busqueda))

        val r = runBlocking { repo.buscar("  chocolate ") }

        assertEquals("GET /search.php?s=chocolate", server.takeRequest().let { "${it.method} ${it.path}" })
        assertEquals(listOf("Chocolate Gateau"), r.getOrNull().orEmpty().map { it.nombre })
    }

    @Test
    fun buscar_cuandoLaApiRespondeMealsNull_devuelveListaVaciaSinFallar() {
        server.enqueue(MockResponse().setBody(PostresJson.sinResultados))

        val r = runBlocking { repo.buscar("zzzz") }

        assertTrue(r.isSuccess)
        assertEquals(emptyList<Postre>(), r.getOrNull())
    }

    @Test
    fun detalle_juntaMedidaEIngredienteYSaltaLosVaciosYNulos() {
        server.enqueue(MockResponse().setBody(PostresJson.detalle))

        val p = runBlocking { repo.detalle("53138") }.getOrNull()

        assertEquals("GET /lookup.php?i=53138", server.takeRequest().let { "${it.method} ${it.path}" })
        assertEquals(listOf("200g Butter", "2 cups Flour", "Dulce de leche"), p?.ingredientes)
        assertEquals("Batir la mantequilla y armar.", p?.instrucciones)
        assertEquals("Dessert", p?.categoria)
    }

    @Test
    fun detalle_siNoExiste_devuelveUnMensajeClaro() {
        server.enqueue(MockResponse().setBody(PostresJson.sinResultados))

        val r = runBlocking { repo.detalle("0") }

        assertTrue(r.isFailure)
        assertEquals("No se encontró el postre.", r.exceptionOrNull()?.message)
    }

    @Test
    fun errorDelServidor_seConvierteEnMensajeConElCodigo() {
        server.enqueue(MockResponse().setResponseCode(500))

        val r = runBlocking { repo.cargarPostres() }

        assertTrue(r.isFailure)
        assertEquals("El servicio de recetas respondió con error (500).", r.exceptionOrNull()?.message)
    }

    @Test
    fun sinConexion_seConvierteEnMensajeDeConexion() {
        val sinServidor = PostresRepository(MealApi.create("http://localhost:1/"), dao)

        val r = runBlocking { sinServidor.cargarPostres() }

        assertTrue(r.isFailure)
        assertEquals("No se pudo conectar con el servicio de recetas. Revisa tu conexión.", r.exceptionOrNull()?.message)
    }

    @Test
    fun guardarYQuitar_loGuardadoVuelveIgualYElMasRecienteVaPrimero() = runBlocking {
        val a = Postre("1", "Alfajores", "https://x/a.jpg", "Dessert", "Argentina", "Armar.", listOf("200g Butter", "Dulce de leche"))
        val b = Postre("2", "Gateau", null, null, null, null, emptyList())

        ahora = 1_000; repo.guardar(a)
        ahora = 2_000; repo.guardar(b)

        val guardados = repo.favoritos().first()
        assertEquals(listOf("2", "1"), guardados.map { it.id })
        assertEquals(a, guardados.first { it.id == "1" })

        repo.quitar("2")
        assertEquals(listOf("1"), repo.favoritos().first().map { it.id })
    }
}
