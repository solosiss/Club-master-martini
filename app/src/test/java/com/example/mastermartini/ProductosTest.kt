package com.example.mastermartini

import android.content.Context
import com.example.mastermartini.data.remote.SessionStore
import com.example.mastermartini.data.repository.BackendRepository
import com.example.mastermartini.util.FormValidators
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
 * Qué se prueba: el formulario «Nuevo producto» del administrador: sus reglas de validación y las llamadas
 * que hace el repositorio al catálogo (crear y eliminar).
 * Qué se simula: el backend (MockWebServer con respuestas escritas a mano), el Context de Android y la sesión (MockK).
 * Por qué importa: las reglas evitan enviar datos que la base rechazaría, y las pruebas del repositorio
 * fijan qué ruta, qué cuerpo y qué mensaje ve el administrador cuando el servidor responde un error.
 */
class ProductosTest {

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

    private val existentes = listOf("Caravella Nocciola", "Bravo Crem")
    private val descripcionValida = "Crema vegetal para pastelería y repostería."

    private fun validar(nombre: String = "Delice Crema", descripcion: String = descripcionValida) =
        FormValidators.product(nombre, descripcion, existentes)

    // ---------- Validaciones ----------

    @Test
    fun producto_conDatosCorrectos_noTieneError() {
        assertNull(validar())
    }

    @Test
    fun producto_nombreMalo_devuelveSuMensaje() {
        assertEquals("Escribe el nombre del producto.", validar(nombre = "   "))
        assertEquals("El nombre debe tener al menos 3 caracteres.", validar(nombre = "ab"))
        assertEquals("El nombre no puede pasar de 150 caracteres.", validar(nombre = "a".repeat(151)))
        assertEquals("El nombre debe incluir letras o números.", validar(nombre = "¡¡¡???"))
    }

    @Test
    fun producto_nombreEnElLimite_esValido() {
        assertNull(validar(nombre = "a".repeat(150)))
        assertNull(validar(descripcion = "x".repeat(500)))
    }

    @Test
    fun producto_descripcionMala_devuelveSuMensaje() {
        assertEquals("Escribe una descripción del producto.", validar(descripcion = " "))
        assertEquals("La descripción debe tener al menos 10 caracteres.", validar(descripcion = "corta"))
        assertEquals("La descripción no puede pasar de 500 caracteres.", validar(descripcion = "x".repeat(501)))
    }

    @Test
    fun producto_nombreRepetido_ignoraMayusculasTildesYEspacios() {
        val repetido = "Ya existe un producto con ese nombre."
        assertEquals(repetido, validar(nombre = "bravo crem"))
        assertEquals(repetido, validar(nombre = "  BRAVO   CREM  "))
        assertEquals(repetido, validar(nombre = "Caravella Nocciola"))
        assertEquals(repetido, FormValidators.product("Cáravella Nóccióla", descripcionValida, existentes))
    }

    @Test
    fun normalizarNombre_quitaTildesMayusculasYSimbolos() {
        assertEquals("delice crema 2", FormValidators.normalizeName("  DELICE-Crema   2! "))
        assertEquals("orasi barista", FormValidators.normalizeName("Orasì Barista"))
    }

    // ---------- Repositorio ----------

    private fun insumoJson(id: Long, nombre: String, descripcion: String) =
        """{"id":$id,"clave":"prod_nuevo","nombre":"$nombre","descripcion":"$descripcion","imagenRecurso":null,"imagenMediaId":null}"""

    @Test
    fun crearProducto_enviaNombreYDescripcionSinEspaciosYDevuelveElProducto() {
        server.enqueue(MockResponse().setResponseCode(201).setBody(insumoJson(9, "Delice Crema", "Crema vegetal.")))

        val r = runBlocking { repo.createProduct("  Delice Crema ", " Crema vegetal. ") }

        val producto = r.getOrNull()
        assertEquals(9L, producto?.backendId)
        assertEquals("Delice Crema", producto?.name)
        val req = server.takeRequest()
        assertEquals("POST /catalogo/insumos", "${req.method} ${req.path}")
        assertEquals("Bearer token-admin", req.getHeader("Authorization"))
        val cuerpo = req.body.readUtf8()
        assertTrue(cuerpo, cuerpo.contains("\"nombre\":\"Delice Crema\""))
        assertTrue(cuerpo, cuerpo.contains("\"descripcion\":\"Crema vegetal.\""))
    }

    @Test
    fun crearProducto_siElServidorDiceDuplicado_muestraSuMensaje() {
        server.enqueue(MockResponse().setResponseCode(409).setBody("""{"codigo":"INSUMO_DUPLICADO","mensaje":"Ya existe un insumo con ese nombre."}"""))

        val r = runBlocking { repo.createProduct("Bravo Crem", descripcionValida) }

        assertTrue(r.isFailure)
        assertEquals("Ya existe un insumo con ese nombre.", r.exceptionOrNull()?.message)
    }

    @Test
    fun eliminarProducto_llamaAlDeleteDelInsumo() {
        server.enqueue(MockResponse().setResponseCode(204))

        val r = runBlocking { repo.deleteProduct(7) }

        assertTrue(r.isSuccess)
        val req = server.takeRequest()
        assertEquals("DELETE /catalogo/insumos/7", "${req.method} ${req.path}")
    }

    @Test
    fun eliminarProducto_sinPermiso_devuelveElMensajeDelServidor() {
        server.enqueue(MockResponse().setResponseCode(403).setBody("""{"codigo":"SIN_PERMISO","mensaje":"No tienes permiso para esta acción."}"""))

        val r = runBlocking { repo.deleteProduct(7) }

        assertTrue(r.isFailure)
        assertEquals("No tienes permiso para esta acción.", r.exceptionOrNull()?.message)
    }
}
