package com.example.mastermartini

import com.example.mastermartini.data.parseProducts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProductCatalogApiTest {
    private val drawable = { name: String -> if (name == "prod_caravella") 7 else null }

    @Test
    fun parses_fieldsAndBundledImage() {
        val list = parseProducts("""[{"id":"a","name":"A","description":"d","image":"prod_caravella"}]""", drawable)!!
        assertEquals("A", list[0].name)
        assertEquals(7, list[0].imageRes)
        assertNull(list[0].imageUrl)
    }

    @Test
    fun httpsImage_becomesUrl_butHttpIsDropped() {
        val list = parseProducts(
            """[{"id":"a","name":"A","description":"d","image":"https://x.cl/a.jpg"},
                {"id":"b","name":"B","description":"d","image":"http://x.cl/b.jpg"}]""", drawable)!!
        assertEquals("https://x.cl/a.jpg", list[0].imageUrl)
        assertNull(list[1].imageUrl)
    }

    @Test
    fun skipsBrokenItems_andRejectsGarbageOrEmpty() {
        val list = parseProducts("""[{"id":"a","name":"A","description":"d"},{"name":"sin id"},{"id":"a","name":"dup","description":"d"}]""", drawable)!!
        assertEquals(listOf("a"), list.map { it.id })
        assertNull(parseProducts("no es json", drawable))
        assertNull(parseProducts("[]", drawable))
    }
}
