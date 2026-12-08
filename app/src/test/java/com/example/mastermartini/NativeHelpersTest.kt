package com.example.mastermartini

import com.example.mastermartini.data.photoFileName
import com.example.mastermartini.data.model.BusinessType
import com.example.mastermartini.data.model.Lesson
import com.example.mastermartini.data.model.Product
import com.example.mastermartini.util.buildShareText
import com.example.mastermartini.util.cleanVoiceQuery
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NativeHelpersTest {
    private val withProducts = Lesson(
        id = "l1", title = "Pancake de Avena", description = "d", category = "Panadería",
        chefName = "Chef Lili Cañete (invitada)", durationSeconds = 120, durationFormatted = "2:00",
        difficulty = "Básico",
        recommendedFor = listOf(BusinessType.entries.first()),
        productsUsed = listOf(Product(id = "p1", name = "Chocolate Caravella", description = "d"))
    )
    private val withoutProducts = withProducts.copy(productsUsed = emptyList())

    @Test
    fun share_includesTitleChefAndProducts() {
        val t = buildShareText(withProducts)
        assertTrue(t.contains(withProducts.title))
        assertTrue(t.contains(withProducts.chefName.substringBefore("(").trim()))
        withProducts.productsUsed.forEach { assertTrue(t.contains(it.name)) }
        assertFalse(t.contains("youtu"))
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
