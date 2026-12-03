package com.example.mastermartini

import com.example.mastermartini.data.model.BusinessType
import com.example.mastermartini.data.model.User
import com.example.mastermartini.data.photoFileName
import com.example.mastermartini.data.repository.MasterMartiniData
import com.example.mastermartini.data.repository.MasterMartiniRepository
import com.example.mastermartini.util.cleanVoiceQuery
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 10 pruebas unitarias de Club Master Martini.
 *
 * Cubren: inicio de sesion, registro, cierre de sesion, solicitud de muestras,
 * tipos de negocio, favoritos, busqueda por voz y foto de perfil.
 */
class DiezPruebasUnitariasTest {

    private val lessons = MasterMartiniData.LESSONS

    private fun repo() = MasterMartiniRepository()

    private fun nuevoUsuario(email: String) = User(
        id = "usr_test", name = "Test", email = email, phone = "", businessName = "Negocio de prueba",
        businessRut = "", address = "", businessType = BusinessType.RETAIL, employeeCount = 3
    )

    // ---------- Inicio de sesion, registro y sesion ----------

    @Test
    fun `1 - login con cuenta demo y clave correcta inicia sesion`() {
        val r = repo()
        assertTrue(r.login("pasteleria@mastermartini.cl", "123456").isSuccess)
        assertEquals("pasteleria@mastermartini.cl", r.getCurrentUser()?.email)
    }

    @Test
    fun `2 - login con clave incorrecta falla y no deja sesion iniciada`() {
        val r = repo()
        assertTrue(r.login("pasteleria@mastermartini.cl", "otra-clave").isFailure)
        assertNull(r.getCurrentUser())
    }

    @Test
    fun `3 - login con correo desconocido no registra al usuario`() {
        val r = repo()
        assertTrue(r.login("nuevo@correo.cl", "123456").isFailure)
        assertNull(r.getCurrentUser())
    }

    @Test
    fun `4 - registro permite ingresar despues y rechaza un correo duplicado`() {
        val r = repo()
        assertTrue(r.register(nuevoUsuario("Ana@Correo.cl"), "secreta1").isSuccess)
        r.logout()
        assertTrue(r.login("ana@correo.cl", "secreta1").isSuccess)
        assertTrue(r.register(nuevoUsuario("ana@correo.cl"), "otra123").isFailure)
    }

    @Test
    fun `5 - cerrar sesion borra al usuario actual`() {
        val r = repo()
        r.login("pasteleria@mastermartini.cl", "123456")
        r.logout()
        assertNull(r.getCurrentUser())
    }

    // ---------- Muestras y contenido ----------

    @Test
    fun `6 - pedir una muestra la deja registrada en el historial del usuario`() {
        val r = repo()
        r.login("pasteleria@mastermartini.cl", "123456")
        val producto = MasterMartiniData.PRODUCTS.first()
        val antes = r.getSampleRequests().size

        val solicitud = r.createSampleRequest(producto, "Quiero probar el formato de 1 kg")

        val historial = r.getSampleRequests()
        assertEquals(antes + 1, historial.size)
        assertEquals(solicitud.id, historial.first().id)
        assertEquals(producto.id, historial.first().productId)
        assertEquals("pasteleria@mastermartini.cl", historial.first().userEmail)
        assertEquals("En preparación", historial.first().status)
    }

    @Test
    fun `7 - las lecciones cubren todos los tipos de negocio`() {
        val cubiertos = lessons.flatMap { it.recommendedFor }.toSet()
        assertEquals(BusinessType.entries.toSet(), cubiertos)
    }

    // ---------- Favoritos, voz y foto de perfil ----------

    @Test
    fun `8 - guardar una leccion en favoritos cambia su estado y al repetir lo revierte`() {
        val r = repo()
        r.login("pasteleria@mastermartini.cl", "123456")
        val id = lessons.first().id
        val estadoInicial = r.getCurrentUser()!!.favoriteLessonIds.contains(id)

        val despuesDeUnToque = r.toggleFavorite(id)!!.favoriteLessonIds.contains(id)
        assertEquals(!estadoInicial, despuesDeUnToque)

        val despuesDeDosToques = r.toggleFavorite(id)!!.favoriteLessonIds.contains(id)
        assertEquals(estadoInicial, despuesDeDosToques)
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
