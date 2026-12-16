package com.example.mastermartini

import com.example.mastermartini.ui.screens.fechaChile
import org.junit.Assert.assertEquals
import org.junit.Test

class FechaChileTest {
    @Test
    fun convierteDeUtcAHoraDeChile() {
        assertEquals("16-12-2026 18:05", fechaChile("2026-12-16T21:05:09.123Z"))
        assertEquals("15-12-2026 23:30", fechaChile("2026-12-16T02:30:00Z"))
        assertEquals("sin fecha", fechaChile("sin fecha"))
    }
}
