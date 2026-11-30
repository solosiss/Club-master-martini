package com.example.mastermartini

import com.example.mastermartini.data.photoFileName
import com.example.mastermartini.data.repository.MasterMartiniData
import com.example.mastermartini.util.buildShareText
import com.example.mastermartini.util.cleanVoiceQuery
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NativeHelpersTest {
    private val withProducts = MasterMartiniData.LESSONS.first { it.productsUsed.isNotEmpty() }
    private val withoutProducts = withProducts.copy(productsUsed = emptyList())

    @Test
    fun share_includesTitleChefProductsAndRealYoutubeLink() {
        val t = buildShareText(withProducts)
        assertTrue(t.contains(withProducts.title))
        assertTrue(t.contains(withProducts.chefName.substringBefore("(").trim()))
        withProducts.productsUsed.forEach { assertTrue(t.contains(it.name)) }
        assertTrue(t.contains("https://youtu.be/${withProducts.youtubeVideoId}"))
    }

    @Test
    fun share_neverUsesTheInventedWebLink() {
        assertFalse(buildShareText(withProducts).contains("mastermartini.cl/cursos"))
    }

    @Test
    fun share_lessonWithoutProducts_hasNoProductsSection() {
        assertFalse(buildShareText(withoutProducts).contains("Insumos"))
    }

    @Test
    fun voice_trimsSpacesAndTrailingPunctuation() {
        assertEquals("crema para batir", cleanVoiceQuery("  crema   para batir.  "))
        assertEquals("chocolate", cleanVoiceQuery("chocolate,"))
    }

    @Test
    fun voice_nullOrBlank_givesEmpty() {
        assertEquals("", cleanVoiceQuery(null))
        assertEquals("", cleanVoiceQuery("   "))
    }

    @Test
    fun photoFileName_isStableAcrossCaseAndSpaces() {
        assertEquals(photoFileName("Ana@Correo.cl"), photoFileName("  ana@correo.cl "))
    }

    @Test
    fun photoFileName_differsPerUser_andIsSafeAsAFileName() {
        val a = photoFileName("ana@correo.cl")
        assertNotEquals(a, photoFileName("luis@correo.cl"))
        assertTrue(a.endsWith(".jpg"))
        assertFalse(a.contains("@") || a.contains("/") || a.contains(" "))
    }
}

class WebViewVersionTest {
    @Test
    fun parsesChromeMajorFromUserAgent() {
        val ua = "Mozilla/5.0 (Linux; Android 8.0.0; wv) AppleWebKit/537.36 (KHTML, like Gecko) Version/4.0 Chrome/58.0.3029.125 Mobile Safari/537.36"
        assertEquals(58, com.example.mastermartini.util.chromeMajorVersion(ua))
        assertEquals(133, com.example.mastermartini.util.chromeMajorVersion("... Chrome/133.0.6943.137 Mobile Safari/537.36"))
    }

    @Test
    fun unknownUserAgent_givesNull() {
        assertEquals(null, com.example.mastermartini.util.chromeMajorVersion("Mozilla/5.0 (Windows NT 10.0)"))
    }

    @Test
    fun oldWebViews_cannotPlayYoutubeEmbeds() {
        assertTrue(com.example.mastermartini.util.cannotPlayYoutubeEmbed(58))
        assertFalse(com.example.mastermartini.util.cannotPlayYoutubeEmbed(91))
        assertFalse(com.example.mastermartini.util.cannotPlayYoutubeEmbed(null))
    }
}

class YoutubeAllowlistTest {
    private val own = "com.example.mastermartini"
    private fun ok(url: String) = com.example.mastermartini.util.isAllowedUrl(url, own)

    @Test
    fun allowsYoutubeHostsAndSubdomainsOverHttps() {
        assertTrue(ok("https://www.youtube-nocookie.com/embed/abc"))
        assertTrue(ok("https://youtube-nocookie.com/embed/abc"))
        assertTrue(ok("https://www.youtube.com/s/player/x.js"))
        assertTrue(ok("https://i.ytimg.com/vi/x/hqdefault.jpg"))
        assertTrue(ok("https://rr1---sn-abc.googlevideo.com/videoplayback"))
    }

    @Test
    fun allowsOwnBasePage() {
        assertTrue(ok("https://$own/"))
    }

    @Test
    fun blocksLookAlikeDomains() {
        assertFalse(ok("https://evil-youtube.com/"))
        assertFalse(ok("https://youtube.com.evil.com/"))
        assertFalse(ok("https://notyoutube-nocookie.com/"))
        assertFalse(ok("https://youtube.com@evil.com/"))
    }

    @Test
    fun blocksOtherSitesAndSchemes() {
        assertFalse(ok("https://example.org/"))
        assertFalse(ok("http://www.youtube.com/watch?v=x"))
        assertFalse(ok("file:///data/data/com.example.mastermartini/files/profile/a.jpg"))
        assertFalse(ok("javascript:alert(1)"))
        assertFalse(ok("intent://scan/#Intent;scheme=zxing;end"))
    }

    @Test
    fun blocksMalformedOrEmpty() {
        assertFalse(ok(""))
        assertFalse(ok("not a url"))
        assertFalse(ok("https://"))
    }
}
