package com.example.mastermartini

import android.content.Context
import com.example.mastermartini.data.remote.LeccionRequest
import com.example.mastermartini.data.remote.RecetaDto
import com.example.mastermartini.data.remote.SessionStore
import com.example.mastermartini.data.repository.BackendRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Qué se prueba: la lógica de lecciones del repositorio (crear con receta, borrar con video, cargar la lista).
 * Qué se simula: el backend completo (MockWebServer con respuestas escritas a mano), el Context de Android y la
 * sesión (MockK). El repositorio, Retrofit y OkHttp son los reales.
 * Por qué importa: aquí se decide qué le pasa al administrador cuando algo falla a mitad de camino
 * (no dejar lecciones a medias, no dejar videos huérfanos, no perder la lista porque falle un servicio).
 */
class BackendRepositoryTest {

    private lateinit var server: MockWebServer
    private lateinit var repo: BackendRepository

    @Before
    fun preparar() {
        server = MockWebServer().apply { start() }
        val session = mockk<SessionStore>(relaxed = true)
        every { session.token } returns "token-admin"
        repo = BackendRepository(mockk<Context>(relaxed = true), session, server.url("/").toString())
    }

    @After
    fun cerrar() {
        server.shutdown()
    }

    // El servidor aún devuelve "youtubeId" (siempre vacío para lecciones nuevas): la app debe ignorarlo sin fallar.
    private fun leccionJson(id: Long) =
        """{"id":$id,"titulo":"Lección $id","descripcion":"D","categoria":"Recetas","chef":"Chef","youtubeId":null,"dificultad":"Básico","recomendadoPara":["GELATERIA"],"insumos":[],"tieneReceta":false,"receta":null}"""

    private val pedido = LeccionRequest("Pancake", "Receta", "Recetas", "Chef", "Básico", listOf("GELATERIA"), emptyList())

    private fun llamadas(n: Int) = (1..n).map { server.takeRequest().let { r -> "${r.method} ${r.path}" } }

    @Test
    fun crearLeccion_siLaRecetaFalla_borraLaLeccionRecienCreada() {
        server.enqueue(MockResponse().setResponseCode(201).setBody(leccionJson(42)))
        server.enqueue(MockResponse().setResponseCode(422).setBody("""{"codigo":"DATOS_INVALIDOS","mensaje":"La receta necesita ingredientes y pasos."}"""))
        server.enqueue(MockResponse().setResponseCode(204))

        val r = runBlocking { repo.createLesson(pedido, RecetaDto(listOf("harina"), listOf("mezclar"))) }

        assertTrue(r.isFailure)
        assertEquals("La receta necesita ingredientes y pasos.", r.exceptionOrNull()?.message)
        assertEquals(
            listOf("POST /catalogo/lecciones", "PUT /catalogo/lecciones/42/receta", "DELETE /catalogo/lecciones/42"),
            llamadas(3)
        )
    }

    @Test
    fun crearLeccion_sinReceta_haceUnaSolaLlamadaYNoEnviaYoutube() {
        server.enqueue(MockResponse().setResponseCode(201).setBody(leccionJson(5)))

        val r = runBlocking { repo.createLesson(pedido, null) }

        assertEquals(5L, r.getOrNull())
        assertEquals(1, server.requestCount)
        val cuerpo = server.takeRequest().body.readUtf8()
        assertFalse(cuerpo, cuerpo.contains("youtube", ignoreCase = true))
    }

    @Test
    fun borrarLeccion_conVideoPropio_borraPrimeroElVideoYLuegoLaLeccion() {
        server.enqueue(MockResponse().setResponseCode(204))
        server.enqueue(MockResponse().setResponseCode(204))

        val r = runBlocking { repo.deleteLesson(7, hasVideo = true) }

        assertTrue(r.isSuccess)
        assertEquals(listOf("DELETE /videos/videos/7", "DELETE /catalogo/lecciones/7"), llamadas(2))
    }

    @Test
    fun borrarLeccion_sinVideoPropio_noLlamaAlServicioDeVideos() {
        server.enqueue(MockResponse().setResponseCode(204))

        val r = runBlocking { repo.deleteLesson(7, hasVideo = false) }

        assertTrue(r.isSuccess)
        assertEquals(listOf("DELETE /catalogo/lecciones/7"), llamadas(1))
    }

    @Test
    fun borrarLeccion_siElVideoYaNoExiste_igualBorraLaLeccion() {
        server.enqueue(MockResponse().setResponseCode(404).setBody("""{"codigo":"NO_ENCONTRADO","mensaje":"No existe."}"""))
        server.enqueue(MockResponse().setResponseCode(204))

        val r = runBlocking { repo.deleteLesson(7, hasVideo = true) }

        assertTrue(r.isSuccess)
        assertEquals(2, server.requestCount)
    }

    @Test
    fun borrarLeccion_siElBackendLoRechaza_devuelveSuMensaje() {
        server.enqueue(MockResponse().setResponseCode(403).setBody("""{"codigo":"PROHIBIDO","mensaje":"Solo el equipo de Master Martini puede hacer esto."}"""))

        val r = runBlocking { repo.deleteLesson(7, hasVideo = false) }

        assertTrue(r.isFailure)
        assertEquals("Solo el equipo de Master Martini puede hacer esto.", r.exceptionOrNull()?.message)
    }

    @Test
    fun editarProducto_conservaLaFotoQueYaTenia() {
        val json = """{"id":3,"clave":"bravo","nombre":"Bravo","descripcion":"Vieja","imagenRecurso":"prod_bravo_crem","imagenMediaId":99}"""
        server.enqueue(MockResponse().setBody(json))
        server.enqueue(MockResponse().setBody(json))

        val r = runBlocking { repo.updateProduct(3, " Bravo ", " Descripción nueva ") }

        assertTrue(r.isSuccess)
        assertEquals("GET /catalogo/insumos/3", server.takeRequest().let { "${it.method} ${it.path}" })
        val put = server.takeRequest()
        assertEquals("PUT /catalogo/insumos/3", "${put.method} ${put.path}")
        assertEquals("""{"nombre":"Bravo","descripcion":"Descripción nueva","imagenRecurso":"prod_bravo_crem","imagenMediaId":99}""", put.body.readUtf8())
    }

    @Test
    fun editarLeccion_guardaDatosYReceta() {
        server.enqueue(MockResponse().setBody(leccionJson(4)))
        server.enqueue(MockResponse().setBody("""{"ingredientes":["harina"],"pasos":["mezclar"]}"""))

        val r = runBlocking { repo.updateLesson(4, pedido, RecetaDto(listOf("harina"), listOf("mezclar"))) }

        assertTrue(r.isSuccess)
        assertEquals(listOf("PUT /catalogo/lecciones/4", "PUT /catalogo/lecciones/4/receta"), llamadas(2))
    }

    @Test
    fun restablecerClave_conCodigoMalo_devuelveElMensajeDelServidor() {
        server.enqueue(MockResponse().setResponseCode(400).setBody("""{"codigo":"CODIGO_INVALIDO","mensaje":"El código no es válido o ya venció."}"""))

        val r = runBlocking { repo.resetPassword(" a@b.cl ", "000000", "nueva123") }

        assertEquals("El código no es válido o ya venció.", r.exceptionOrNull()?.message)
        val pedido = server.takeRequest()
        assertEquals("POST /usuarios/auth/restablecer", "${pedido.method} ${pedido.path}")
        assertEquals("""{"email":"a@b.cl","codigo":"000000","nuevaPassword":"nueva123"}""", pedido.body.readUtf8())
    }

    @Test
    fun verificarNegocio_llamaAlEndpointDelNegocio() {
        server.enqueue(MockResponse().setBody("""{"id":8,"nombre":"N","rut":"1-9","rubro":"PANADERIA","direccion":"D","telefono":"1","numEmpleados":1,"verificado":true}"""))

        val r = runBlocking { repo.verifyBusiness(8) }

        assertTrue(r.getOrThrow().verificado)
        assertEquals(listOf("PUT /usuarios/negocios/8/verificar"), llamadas(1))
    }

    @Test
    fun cargarLecciones_siFallaLaListaDeVideos_lasLeccionesSeVenSinVideo() {
        server.enqueue(MockResponse().setResponseCode(500))
        server.enqueue(MockResponse().setResponseCode(200).setBody("[" + leccionJson(1) + "]"))

        val lecciones = runBlocking { repo.loadLessons() }.getOrThrow()

        assertEquals(1, lecciones.size)
        assertFalse(lecciones[0].hasVideo)
    }

    @Test
    fun cargarLecciones_conVideoSubido_marcaVideoMiniaturaYDuracion() {
        server.enqueue(MockResponse().setResponseCode(200).setBody("""[{"leccionId":1,"duracionSeg":287,"tieneMiniatura":true}]"""))
        server.enqueue(MockResponse().setResponseCode(200).setBody("[" + leccionJson(1) + "]"))

        val l = runBlocking { repo.loadLessons() }.getOrThrow().single()

        assertTrue(l.hasVideo)
        assertTrue(l.hasThumbnail)
        assertEquals("4:47", l.durationFormatted)
    }
}
