package com.example.mastermartini

import com.example.mastermartini.data.remote.VideoAccess
import com.example.mastermartini.data.repository.formatDuration
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class VideoAccessTest {
    @After
    fun limpiar() { VideoAccess.token = { null } }

    @Test
    fun urls_apuntanAlBackend_sinDobleBarra() {
        VideoAccess.baseUrl = "http://host/"
        assertEquals("http://host/videos/videos/7/archivo", VideoAccess.videoUrl(7))
        assertEquals("http://host/videos/videos/7/miniatura", VideoAccess.thumbnailUrl(7))
    }

    @Test
    fun cabecera_llevaElTokenDeLaSesion_ySinSesionVa_vacia() {
        VideoAccess.token = { "abc" }
        assertEquals(mapOf("Authorization" to "Bearer abc"), VideoAccess.headers())
        VideoAccess.token = { null }
        assertEquals(emptyMap<String, String>(), VideoAccess.headers())
    }

    @Test
    fun duracion_seFormateaComoMinutosYSegundos() {
        assertEquals("", formatDuration(0))
        assertEquals("0:25", formatDuration(25))
        assertEquals("4:47", formatDuration(287))
        assertEquals("1:02:05", formatDuration(3725))
    }
}
