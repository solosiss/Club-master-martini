package com.example.mastermartini

import com.example.mastermartini.util.ORIGEN_APP
import com.example.mastermartini.util.extractYoutubeId
import com.example.mastermartini.util.isAllowedPlayerHost
import com.example.mastermartini.util.isValidYoutubeId
import com.example.mastermartini.util.youtubePlayerHtml
import com.example.mastermartini.util.youtubeEmbedUrl
import com.example.mastermartini.util.youtubeThumbnailUrl
import com.example.mastermartini.util.youtubeWatchUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Qué se prueba: el administrador pega "lo que sea" y la app debe quedarse solo con el ID del video.
 * Qué se simula: nada; es lógica pura sobre texto.
 * Por qué importa: si el ID sale mal, la lección queda con un video que no existe.
 */
class YoutubeLinksTest {

    private val id = "Dz20QKTeK5I"

    @Test
    fun reconoceLosFormatosDeEnlaceMasComunes() {
        val entradas = listOf(
            id,
            "https://www.youtube.com/watch?v=$id",
            "https://www.youtube.com/watch?feature=share&v=$id&t=10s",
            "https://youtu.be/$id",
            "https://youtu.be/$id?si=abc",
            "https://m.youtube.com/watch?v=$id",
            "https://www.youtube.com/embed/$id",
            "https://www.youtube.com/shorts/$id",
            "www.youtube.com/watch?v=$id",
            "  https://youtu.be/$id  "
        )
        entradas.forEach { assertEquals("Falló con: $it", id, extractYoutubeId(it)) }
    }

    @Test
    fun rechazaTextoQueNoEsUnVideoDeYoutube() {
        listOf(
            null, "", "   ", "hola mundo",
            "https://www.youtube.com/@mastermartinichile",
            "https://www.youtube.com/watch?v=corto",
            "https://otro-sitio.com/watch?v=$id",
            "https://www.youtube.com/watch"
        ).forEach { assertNull("Debía rechazar: $it", extractYoutubeId(it)) }
    }

    @Test
    fun elReproductorSoloPuedePedirRecursosADominiosDeYoutube() {
        listOf("www.youtube.com", "youtube.com", "i.ytimg.com", "rr3---sn-abc.googlevideo.com", "fonts.gstatic.com")
            .forEach { assertTrue("Debía permitir: $it", isAllowedPlayerHost(it)) }
        listOf(null, "", "ejemplo.com", "youtube.com.malo.cl", "notyoutube.com", "evil-ytimg.com")
            .forEach { assertFalse("Debía bloquear: $it", isAllowedPlayerHost(it)) }
    }

    @Test
    fun laPaginaDelReproductorVuelveAlInicioYPausaAlTerminar() {
        val html = youtubePlayerHtml(id)
        assertTrue(html.contains("https://www.youtube.com/embed/$id?"))
        assertTrue("Sin doctype la página queda en modo antiguo y el reproductor puede quedar sin alto", html.startsWith("<!DOCTYPE html>"))
        assertTrue(html.contains("YT.PlayerState.ENDED"))
        assertTrue(html.contains("player.seekTo(0, true)") && html.contains("player.pauseVideo()"))
        assertFalse("No debe haber enlaces", html.contains("href", ignoreCase = true))
        assertTrue("Debe identificarse con el ID de la app", html.contains("origin=$ORIGEN_APP"))
        assertFalse("No puede decir ser youtube.com (error 152)", html.contains("origin=https://www.youtube.com"))
    }

    @Test
    fun laPaginaDelReproductorNoAceptaUnIdQueInyecteCodigo() {
        listOf("", "corto", "abc'); alert(1);//", "Dz20QKTeK5I'+x", "Dz20QKTeK5<").forEach {
            assertFalse("No debía validar: $it", isValidYoutubeId(it))
            assertTrue("Debía fallar con: $it", runCatching { youtubePlayerHtml(it) }.isFailure)
        }
        assertTrue(isValidYoutubeId(id))
    }

    @Test
    fun armaLasDireccionesDeEmbebidoMiniaturaYEnlaceExterno() {
        assertEquals("https://www.youtube.com/embed/$id?playsinline=1&rel=0&fs=0&disablekb=1&iv_load_policy=3&modestbranding=1", youtubeEmbedUrl(id))
        assertEquals("https://img.youtube.com/vi/$id/hqdefault.jpg", youtubeThumbnailUrl(id))
        assertEquals("https://www.youtube.com/watch?v=$id", youtubeWatchUrl(id))
    }
}
