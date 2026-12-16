package com.example.mastermartini

import com.example.mastermartini.data.remote.FotosMastermartini.terminos
import org.junit.Assert.assertEquals
import org.junit.Test

class FotosMastermartiniTest {
    @Test
    fun pruebaElNombreCompletoYLuegoLasPalabrasMasLargas() {
        assertEquals(listOf("Crema de Caravella", "Caravella", "Crema"), terminos(" Crema de Caravella "))
        assertEquals(listOf("Delice"), terminos("Delice"))
        assertEquals(emptyList<String>(), terminos("ab"))
    }
}
