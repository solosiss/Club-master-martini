package com.example.mastermartini

import com.example.mastermartini.ui.screens.errorTarjeta
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class PagoTest {
    @Test
    fun validaElFormatoDeLaTarjeta() {
        assertNull(errorTarjeta("4051885600446623", "1230", "123"))
        assertNotNull(errorTarjeta("4051", "1230", "123"))
        assertNotNull(errorTarjeta("4051885600446623", "1330", "123"))
        assertNotNull(errorTarjeta("4051885600446623", "", "123"))
        assertNotNull(errorTarjeta("4051885600446623", "1230", "12"))
    }
}
