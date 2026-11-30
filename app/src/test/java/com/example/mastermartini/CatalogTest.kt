package com.example.mastermartini

import com.example.mastermartini.data.repository.MasterMartiniData
import com.example.mastermartini.util.sampleButtonLabel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogTest {
    private val products = MasterMartiniData.PRODUCTS
    private val lessons = MasterMartiniData.LESSONS

    @Test
    fun everyCatalogProduct_appearsInAtLeastOneLesson() {
        val used = lessons.flatMap { it.productsUsed }.map { it.id }.toSet()
        products.forEach { assertTrue("${it.name} no aparece en ningún video", it.id in used) }
    }

    @Test
    fun everyLessonProduct_isInTheCatalog() {
        val ids = products.map { it.id }.toSet()
        lessons.flatMap { it.productsUsed }.forEach { assertTrue("${it.name} no está en el catálogo", it.id in ids) }
    }

    @Test
    fun catalogProductIds_areUnique() {
        assertEquals(products.size, products.map { it.id }.toSet().size)
    }

    @Test
    fun everyLesson_listsAtLeastOneCatalogProduct() {
        lessons.forEach { assertTrue("${it.title} sin insumos", it.productsUsed.isNotEmpty()) }
    }

    @Test
    fun sampleButtonLabel_singularForOne_pluralForMany() {
        assertEquals("Pedir muestra", sampleButtonLabel(1))
        assertEquals("Pedir muestras", sampleButtonLabel(2))
        assertEquals("Pedir muestras", sampleButtonLabel(5))
    }

    @Test
    fun sampleQuantity_isClampedBetweenOneAndTen() {
        val r = com.example.mastermartini.data.repository.MasterMartiniRepository()
        assertEquals(1, r.createSampleRequest(products[0], quantity = 0).quantity)
        assertEquals(4, r.createSampleRequest(products[0], quantity = 4).quantity)
        assertEquals(10, r.createSampleRequest(products[0], quantity = 99).quantity)
    }

    @Test
    fun everyRecipe_hasIngredientsAndSteps() {
        com.example.mastermartini.data.repository.MasterMartiniData.LESSONS.mapNotNull { it.recipe }.forEach {
            assertTrue(it.ingredients.isNotEmpty() && it.steps.isNotEmpty())
        }
    }
}
