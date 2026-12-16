package com.example.mastermartini

import com.example.mastermartini.ui.screens.coincideNombre
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BusquedaProductoTest {
    @Test
    fun buscaSinDistinguirMayusculasNiTildes() {
        assertTrue(coincideNombre("Orasì Barista", "orasi"))
        assertTrue(coincideNombre("Bravo Crem", "  CREM "))
        assertTrue(coincideNombre("Bravo Crem", ""))
        assertFalse(coincideNombre("Bravo Crem", "nocciola"))
    }
}
