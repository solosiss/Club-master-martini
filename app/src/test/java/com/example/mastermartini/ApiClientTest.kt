package com.example.mastermartini

import com.example.mastermartini.data.remote.ApiCallException
import com.example.mastermartini.data.remote.ApiClient
import com.example.mastermartini.data.remote.LoginRequest
import com.example.mastermartini.data.remote.SessionStore
import io.mockk.every
import io.mockk.mockk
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
 * Qué se prueba: cómo la app traduce las respuestas del backend (y la falta de red) en mensajes para la persona,
 * y que cada llamada lleve el token de la sesión.
 * Qué se simula: el servidor (MockWebServer, con respuestas escritas a mano) y la sesión guardada (MockK).
 * Por qué importa: es el único punto por donde pasa todo error de red; si falla, la pantalla no puede explicar qué pasó.
 */
class ApiClientTest {

    private lateinit var server: MockWebServer
    private lateinit var session: SessionStore

    @Before
    fun preparar() {
        server = MockWebServer().apply { start() }
        session = mockk(relaxed = true)
        every { session.token } returns null
    }

    @After
    fun cerrar() {
        server.shutdown()
    }

    private fun cliente() = ApiClient(session, server.url("/").toString())
    private val loginMalo = LoginRequest("ana@correo.cl", "mala", "NEGOCIO")

    @Test
    fun errorConCuerpoDelBackend_usaSuCodigoYSuMensaje() {
        server.enqueue(MockResponse().setResponseCode(401).setBody("""{"codigo":"CREDENCIALES_INVALIDAS","mensaje":"Correo o contraseña incorrectos."}"""))
        val api = cliente()
        val e = runBlocking { api.call { api.usuarios.login(loginMalo) } }.exceptionOrNull() as ApiCallException
        assertEquals(401, e.statusCode)
        assertEquals("CREDENCIALES_INVALIDAS", e.codigo)
        assertEquals("Correo o contraseña incorrectos.", e.message)
    }

    @Test
    fun errorSinCuerpoUtil_usaUnMensajeGenericoConElCodigoHttp() {
        server.enqueue(MockResponse().setResponseCode(500).setBody("<html>Bad gateway</html>"))
        val api = cliente()
        val e = runBlocking { api.call { api.usuarios.login(loginMalo) } }.exceptionOrNull() as ApiCallException
        assertEquals(500, e.statusCode)
        assertEquals("HTTP_500", e.codigo)
        assertEquals("Error del servidor (500).", e.message)
    }

    @Test
    fun sinConexionConElServidor_pideRevisarLaRed() {
        val api = ApiClient(session, "http://127.0.0.1:1/")
        val e = runBlocking { api.call { api.usuarios.login(loginMalo) } }.exceptionOrNull() as ApiCallException
        assertNull(e.statusCode)
        assertEquals("SIN_CONEXION", e.codigo)
        assertEquals("No se pudo conectar al servidor. Revisa tu conexión Wi-Fi.", e.message)
    }

    @Test
    fun conSesion_cadaLlamadaViajaConElTokenComoBearer() {
        every { session.token } returns "token-de-prueba"
        server.enqueue(MockResponse().setResponseCode(200).setBody("[]"))
        val api = cliente()
        val r = runBlocking { api.call { api.catalogo.listarLecciones() } }
        assertTrue(r.isSuccess)
        assertEquals("Bearer token-de-prueba", server.takeRequest().getHeader("Authorization"))
    }

    @Test
    fun sinSesion_noSeEnviaCabeceraDeAutorizacion() {
        server.enqueue(MockResponse().setResponseCode(200).setBody("[]"))
        val api = cliente()
        runBlocking { api.call { api.catalogo.listarLecciones() } }
        assertNull(server.takeRequest().getHeader("Authorization"))
    }
}
