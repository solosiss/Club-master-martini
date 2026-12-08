package com.example.mastermartini

import com.example.mastermartini.data.model.BusinessType
import com.example.mastermartini.data.model.Lesson
import com.example.mastermartini.data.model.Product
import com.example.mastermartini.data.photoFileName
import com.example.mastermartini.data.remote.VideoAccess
import com.example.mastermartini.data.repository.formatDuration
import com.example.mastermartini.util.buildShareText
import com.example.mastermartini.util.cleanVoiceQuery
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 10 pruebas unitarias de Club Master Martini.
 *
 * Cubren: duración de los videos, direcciones y sesión para verlos desde el backend,
 * texto para compartir una receta, búsqueda por voz y foto de perfil.
 * (El inicio de sesión y los pedidos hablan con el backend: se prueban con humo.sh del backend.)
 */
class DiezPruebasUnitariasTest {

    private val leccion = Lesson(
        id = "1", title = "Pancake de Avena", description = "d", category = "Panadería",
        chefName = "Chef Lili Cañete (invitada)", durationSeconds = 287, durationFormatted = "4:47",
        difficulty = "Básico", recommendedFor = listOf(BusinessType.PANADERIA_PASTELERIA),
        productsUsed = listOf(Product(id = "p1", name = "Chocolate Caravella", description = "d"))
    )

    @After
    fun limpiar() {
        VideoAccess.token = { null }
    }

    // ---------- Duración de los videos ----------

    @Test
    fun `1 - sin duracion conocida no se muestra nada`() {
        assertEquals("", formatDuration(0))
        assertEquals("", formatDuration(-5))
    }

    @Test
    fun `2 - la duracion en minutos se muestra como m_ss`() {
        assertEquals("0:25", formatDuration(25))
        assertEquals("4:47", formatDuration(287))
    }

    @Test
    fun `3 - la duracion de una hora o mas incluye las horas`() {
        assertEquals("1:02:05", formatDuration(3725))
    }

    // ---------- Videos desde el backend ----------

    @Test
    fun `4 - las direcciones del video y la miniatura apuntan al backend sin doble barra`() {
        VideoAccess.baseUrl = "http://host/"
        assertEquals("http://host/videos/videos/7/archivo", VideoAccess.videoUrl(7))
        assertEquals("http://host/videos/videos/7/miniatura", VideoAccess.thumbnailUrl(7))
    }

    @Test
    fun `5 - con sesion el video se pide con el token del usuario`() {
        VideoAccess.token = { "abc" }
        assertEquals(mapOf("Authorization" to "Bearer abc"), VideoAccess.headers())
    }

    @Test
    fun `6 - sin sesion no se envia ninguna cabecera de autorizacion`() {
        VideoAccess.token = { null }
        assertTrue(VideoAccess.headers().isEmpty())
    }

    // ---------- Compartir, voz y foto de perfil ----------

    @Test
    fun `7 - el texto para compartir incluye titulo, chef e insumos`() {
        val t = buildShareText(leccion)
        assertTrue(t.contains("Pancake de Avena"))
        assertTrue(t.contains("Chef Lili Cañete"))
        assertTrue(t.contains("Chocolate Caravella"))
    }

    @Test
    fun `8 - el texto para compartir ya no enlaza a YouTube`() {
        assertFalse(buildShareText(leccion).contains("youtu"))
    }

    @Test
    fun `9 - la busqueda por voz limpia espacios y puntuacion`() {
        assertEquals("crema para batir", cleanVoiceQuery("  crema   para batir.  "))
        assertEquals("chocolate", cleanVoiceQuery("chocolate,"))
    }

    @Test
    fun `10 - el nombre del archivo de foto es estable y seguro`() {
        assertEquals(photoFileName("Ana@Correo.cl"), photoFileName("  ana@correo.cl "))
        val a = photoFileName("ana@correo.cl")
        assertNotEquals(a, photoFileName("luis@correo.cl"))
        assertTrue(a.endsWith(".jpg"))
        assertFalse(a.contains("@") || a.contains("/") || a.contains(" "))
    }
}
