package com.example.mastermartini

import com.example.mastermartini.data.remote.MealApi
import com.example.mastermartini.data.repository.PostresRepository
import com.example.mastermartini.ui.viewmodel.PostresUiState
import com.example.mastermartini.ui.viewmodel.PostresViewModel
import com.example.mastermartini.util.FormValidators
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Qué se prueba: PostresViewModel (estado de la pantalla de postres) y la regla de la búsqueda (FormValidators.searchQuery).
 * Qué se simula: la API (MockWebServer) y el DAO de Room (FakePostreDao). El ViewModel, el repositorio y Retrofit son reales;
 * el hilo principal de Android se reemplaza por uno de pruebas porque en un test de JVM no existe.
 * Por qué importa: el ViewModel decide qué estado ve la pantalla (cargando, lista, error, búsqueda inválida)
 * y evita hacer peticiones inútiles; si falla, la pantalla muestra datos equivocados.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PostresViewModelTest {

    private lateinit var server: MockWebServer
    private lateinit var repo: PostresRepository

    @Before
    fun preparar() {
        Dispatchers.setMain(Dispatchers.Unconfined)
        server = MockWebServer().apply { start() }
        repo = PostresRepository(MealApi.create(server.url("/").toString()), FakePostreDao())
    }

    @After
    fun cerrar() {
        server.shutdown()
        Dispatchers.resetMain()
    }

    private fun <T> esperar(bloque: suspend () -> T): T = runBlocking { withTimeout(5_000) { bloque() } }

    private fun PostresViewModel.esperarEstado(condicion: (PostresUiState) -> Boolean) =
        esperar { estado.first { condicion(it) } }

    @Test
    fun alCrearse_cargaLosPostresYApagaElIndicadorDeCarga() {
        server.enqueue(MockResponse().setBody(PostresJson.listado))

        val vm = PostresViewModel(repo)
        val estado = vm.esperarEstado { !it.cargando && it.postres.isNotEmpty() }

        assertEquals(listOf("Alfajores", "Apple Frangipan Tart"), estado.postres.map { it.nombre })
        assertNull(estado.error)
    }

    @Test
    fun siLaApiFalla_elEstadoTraeElMensajeDeError() {
        server.enqueue(MockResponse().setResponseCode(500))

        val vm = PostresViewModel(repo)
        val estado = vm.esperarEstado { it.error != null }

        assertEquals("El servicio de recetas respondió con error (500).", estado.error)
        assertTrue(estado.postres.isEmpty())
        assertEquals(false, estado.cargando)
    }

    @Test
    fun busquedaInvalida_muestraElErrorYNoHaceOtraPeticion() {
        server.enqueue(MockResponse().setBody(PostresJson.listado))
        val vm = PostresViewModel(repo)
        vm.esperarEstado { !it.cargando && it.postres.isNotEmpty() }

        vm.cambiarConsulta("a")
        vm.buscar()

        assertEquals("Escribe al menos 2 letras para buscar.", vm.estado.value.errorConsulta)
        assertEquals("solo la carga inicial", 1, server.requestCount)
    }

    @Test
    fun busquedaValida_reemplazaLaListaConLosResultados() {
        server.enqueue(MockResponse().setBody(PostresJson.listado))
        val vm = PostresViewModel(repo)
        vm.esperarEstado { !it.cargando && it.postres.isNotEmpty() }
        server.enqueue(MockResponse().setBody(PostresJson.busqueda))

        vm.cambiarConsulta("chocolate")
        vm.buscar()
        val estado = vm.esperarEstado { it.postres.map { p -> p.nombre } == listOf("Chocolate Gateau") }

        assertNull(estado.errorConsulta)
        assertEquals(2, server.requestCount)
    }

    @Test
    fun abrirUnPostreResumido_pideLaRecetaCompletaYLaDejaSeleccionada() {
        server.enqueue(MockResponse().setBody(PostresJson.listado))
        val vm = PostresViewModel(repo)
        val resumen = vm.esperarEstado { it.postres.isNotEmpty() }.postres.first { it.id == "53138" }
        server.enqueue(MockResponse().setBody(PostresJson.detalle))

        vm.abrir(resumen)
        val estado = vm.esperarEstado { it.seleccionado?.instrucciones != null }

        assertEquals(false, estado.cargandoDetalle)
        assertEquals(3, estado.seleccionado?.ingredientes?.size)

        vm.cerrarDetalle()
        assertNull(vm.estado.value.seleccionado)
    }

    @Test
    fun alternarFavorito_guardaConLaRecetaCompletaYLaSegundaVezLoQuita() {
        server.enqueue(MockResponse().setBody(PostresJson.listado))
        val vm = PostresViewModel(repo)
        val resumen = vm.esperarEstado { it.postres.isNotEmpty() }.postres.first { it.id == "53138" }
        server.enqueue(MockResponse().setBody(PostresJson.detalle))

        vm.alternarFavorito(resumen)
        val guardados = esperar { repo.favoritos().first { it.isNotEmpty() } }

        assertEquals("53138", guardados.single().id)
        assertNotNull("al guardar trae la receta completa para verla sin conexión", guardados.single().instrucciones)

        vm.alternarFavorito(resumen)
        assertTrue(esperar { repo.favoritos().first { it.isEmpty() } }.isEmpty())
    }

    // ---------- Regla de la búsqueda ----------

    @Test
    fun reglaDeBusqueda_vaciaEsValidaYLosCasosMalosTienenSuMensaje() {
        assertNull(FormValidators.searchQuery(""))
        assertNull(FormValidators.searchQuery("   "))
        assertNull(FormValidators.searchQuery("pie"))
        assertEquals("Escribe al menos 2 letras para buscar.", FormValidators.searchQuery("a"))
        assertEquals("La búsqueda no puede pasar de 40 caracteres.", FormValidators.searchQuery("a".repeat(41)))
        assertEquals("Usa letras o números para buscar.", FormValidators.searchQuery("?!"))
    }
}
