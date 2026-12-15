package com.example.mastermartini

import com.example.mastermartini.data.repository.formatDuration
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Qué se prueba: cómo se muestra la duración de un video en los bordes (0, 59 s, 60 s, 59:59, 1 hora).
 * Por qué importa: una lección sin duración conocida no debe mostrar "0:00", y las horas no deben perderse.
 */
class FormatDurationTest {
    @Test
    fun sinDuracionConocida_noMuestraNada() {
        assertEquals("", formatDuration(0))
        assertEquals("", formatDuration(-5))
    }

    @Test
    fun menosDeUnaHora_seMuestraComoMinutosYSegundos() {
        assertEquals("0:59", formatDuration(59))
        assertEquals("1:00", formatDuration(60))
        assertEquals("4:47", formatDuration(287))
        assertEquals("59:59", formatDuration(3599))
    }

    @Test
    fun desdeUnaHora_incluyeLasHoras() {
        assertEquals("1:00:00", formatDuration(3600))
        assertEquals("1:02:05", formatDuration(3725))
    }
}
