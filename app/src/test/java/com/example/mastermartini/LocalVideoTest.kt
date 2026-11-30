package com.example.mastermartini

import com.example.mastermartini.util.localVideoPath
import com.example.mastermartini.util.videoSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LocalVideoTest {
    @Test
    fun videoPresente_devuelveSuRutaEnAssets() {
        assertEquals("videos/abc123.mp4", localVideoPath(arrayOf("otro.mp4", "abc123.mp4"), "abc123"))
    }

    @Test
    fun videoAusenteOCarpetaVacia_devuelveNull() {
        assertNull(localVideoPath(arrayOf("otro.mp4"), "abc123"))
        assertNull(localVideoPath(emptyArray(), "abc123"))
        assertNull(localVideoPath(null, "abc123"))
        assertNull(localVideoPath(arrayOf(".mp4"), ""))
    }

    private val base = "https://github.com/u/r/releases/download/videos"

    @Test
    fun fuente_prefiereElVideoIncluidoEnLaApp() {
        assertEquals("asset:///videos/abc.mp4", videoSource("videos/abc.mp4", "abc", base))
    }

    @Test
    fun fuente_sinVideoIncluido_usaLaRelease() {
        assertEquals("$base/abc.mp4", videoSource(null, "abc", base))
        assertEquals("$base/abc.mp4", videoSource(null, "abc", "$base/"))
    }

    @Test
    fun fuente_sinDireccionSeguraNiVideo_devuelveNull_paraUsarYouTube() {
        assertNull(videoSource(null, "abc", ""))
        assertNull(videoSource(null, "abc", "http://inseguro.cl/v"))
        assertNull(videoSource(null, "", base))
    }
}
