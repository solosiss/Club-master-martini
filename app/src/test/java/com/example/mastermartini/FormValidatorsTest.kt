package com.example.mastermartini

import com.example.mastermartini.util.FormValidators
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Qué se prueba: las reglas de los formularios de registro y de "Nueva lección", que viven fuera de la pantalla.
 * Qué se simula: nada; son funciones puras que reciben el texto de cada campo.
 * Por qué importa: son lo que impide enviar al servidor datos incompletos y define el mensaje que ve la persona.
 */
class FormValidatorsTest {

    private fun registro(
        name: String = "Ana Pérez", email: String = "ana@correo.cl", phone: String = "+56912345678",
        password: String = "secreto1", business: String = "Pastelería Ana", address: String = "Calle 1, Santiago",
        employees: String = "3", confirmation: String = "se validar"
    ) = FormValidators.registration(name, email, phone, password, business, address, employees, confirmation)

    @Test
    fun registro_conTodosLosDatosCorrectos_noTieneError() {
        assertNull(registro())
    }

    @Test
    fun registro_cadaCampoMalo_devuelveSuPropioMensaje() {
        assertEquals("Por favor ingresa tu nombre completo.", registro(name = "  "))
        assertEquals("Ingresa un correo electrónico válido.", registro(email = "ana@correo"))
        assertEquals("Ingresa un teléfono de contacto.", registro(phone = ""))
        assertEquals("La contraseña debe tener al menos 6 caracteres.", registro(password = "12345"))
        assertEquals("Por favor indica el nombre de tu negocio o taller.", registro(business = ""))
        assertEquals("Por favor indica tu dirección de despacho o taller.", registro(address = " "))
        assertEquals("Indica cuántas personas trabajan en tu negocio.", registro(employees = "0"))
        assertEquals("Indica cuántas personas trabajan en tu negocio.", registro(employees = "abc"))
        assertEquals("Escribe \"se validar\" para continuar.", registro(confirmation = "no se"))
    }

    @Test
    fun registro_conVariosErrores_muestraElPrimeroEnElOrdenDelFormulario() {
        assertEquals("Por favor ingresa tu nombre completo.", registro(name = "", email = "malo", password = "1"))
    }

    @Test
    fun registro_laContrasenaDeSeisCaracteresPasa_yLaConfirmacionIgnoraMayusculasYEspacios() {
        assertNull(registro(password = "123456", confirmation = "  SE Validar "))
    }

    @Test
    fun correo_aceptaFormatosNormalesYRechazaLosRotos() {
        assertTrue(FormValidators.isValidEmail("ana@correo.cl"))
        assertTrue(FormValidators.isValidEmail("  ana.perez+club@mail.co.cl "))
        listOf("", "ana", "ana@", "@correo.cl", "ana@correo", "ana @correo.cl", "a@@b.cl")
            .forEach { assertFalse("Debía rechazar: '$it'", FormValidators.isValidEmail(it)) }
    }

    private fun leccion(
        title: String = "Pancake", description: String = "Receta", category: String = "Recetas", chef: String = "Chef",
        business: Boolean = true, youtube: String = "", file: Boolean = false
    ) = FormValidators.lesson(title, description, category, chef, business, youtube, file)

    @Test
    fun leccion_conEnlaceDeYoutubeValido_noNecesitaArchivo() {
        assertNull(leccion(youtube = "https://youtu.be/Dz20QKTeK5I"))
    }

    @Test
    fun leccion_conArchivoDelTelefono_noNecesitaEnlace() {
        assertNull(leccion(file = true))
    }

    @Test
    fun leccion_sinVideoDeNingunTipo_pideAgregarUno() {
        assertEquals("Agrega un enlace de YouTube o elige un video del teléfono.", leccion())
    }

    @Test
    fun leccion_conEnlaceInvalido_avisaAunqueHayaArchivo() {
        assertEquals("El enlace de YouTube no es válido. Pega el enlace completo del video.", leccion(youtube = "esto no es un enlace", file = true))
    }

    @Test
    fun leccion_faltanDatosOTipoDeNegocio_sePideAntesQueElVideo() {
        assertEquals("Completa título, descripción, categoría y chef.", leccion(title = " ", youtube = "Dz20QKTeK5I"))
        assertEquals("Elige para qué tipo de negocio es.", leccion(business = false, youtube = "Dz20QKTeK5I"))
    }
}
