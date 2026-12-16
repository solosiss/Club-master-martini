package com.example.mastermartini

import com.example.mastermartini.data.remote.MealApi
import com.example.mastermartini.data.repository.PostresRepository
import com.example.mastermartini.data.translate.Traductor
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/** Traductor de mentira: antepone "ES:" al pasar a español y cambia "tarta" por "tart" al pasar a inglés. */
private object TraductorFalso : Traductor {
    override suspend fun aEspanol(texto: String) = "ES:$texto"
    override suspend fun aIngles(texto: String) = texto.replace("tarta", "tart")
}

/**
 * Qué se prueba: que los postres que llegan en inglés de la API se muestran y se guardan en español,
 * y que lo que la persona escribe en español se busca en inglés. La traducción real (ML Kit) se simula.
 */
class PostresTraduccionTest {
    private lateinit var server: MockWebServer
    private lateinit var dao: FakePostreDao
    private lateinit var repo: PostresRepository

    @Before
    fun preparar() {
        server = MockWebServer().apply { start() }
        dao = FakePostreDao()
        repo = PostresRepository(MealApi.create(server.url("/").toString()), dao, TraductorFalso)
    }

    @After
    fun cerrar() {
        server.shutdown()
    }

    @Test
    fun listado_muestraLosNombresYElPaisEnEspanol() {
        server.enqueue(MockResponse().setBody(PostresJson.listado))

        val lista = runBlocking { repo.cargarPostres() }.getOrThrow()

        assertEquals(listOf("ES:Alfajores", "ES:Apple Frangipan Tart"), lista.map { it.nombre })
        assertEquals("ES:Argentina", lista[0].area)
    }

    @Test
    fun detalle_traduceInstruccionesEIngredientesConSuMedida() {
        server.enqueue(MockResponse().setBody(PostresJson.detalle))

        val p = runBlocking { repo.detalle("53138") }.getOrThrow()

        assertEquals("ES:Batir la mantequilla y armar.", p.instrucciones)
        assertEquals(listOf("ES:200g Butter", "ES:2 cups Flour", "ES:Dulce de leche"), p.ingredientes)
    }

    @Test
    fun busqueda_enEspanolLlegaAlaApiEnIngles() {
        server.enqueue(MockResponse().setBody(PostresJson.busqueda))

        runBlocking { repo.buscar("  tarta de manzana ") }

        assertEquals("tart de manzana", server.takeRequest().requestUrl!!.queryParameter("s"))
    }

    @Test
    fun guardarUnPostreTraducido_loDejaEnEspanolEnElTelefono() {
        server.enqueue(MockResponse().setBody(PostresJson.detalle))

        runBlocking {
            repo.guardar(repo.detalle("53138").getOrThrow())
            assertEquals("ES:Alfajores", repo.favoritos().first().single().nombre)
        }
    }
}
