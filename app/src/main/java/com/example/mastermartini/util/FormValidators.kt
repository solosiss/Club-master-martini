package com.example.mastermartini.util

/**
 * Reglas de los formularios, fuera de la interfaz: cada función devuelve el mensaje
 * de error para mostrar (el primero que encuentra) o null si los datos están bien.
 */
object FormValidators {
    private val EMAIL = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")

    fun isValidEmail(email: String) = EMAIL.matches(email.trim())

    fun registration(
        name: String,
        email: String,
        phone: String,
        password: String,
        businessName: String,
        address: String,
        employees: String,
        confirmation: String
    ): String? = when {
        name.isBlank() -> "Por favor ingresa tu nombre completo."
        !isValidEmail(email) -> "Ingresa un correo electrónico válido."
        phone.isBlank() -> "Ingresa un teléfono de contacto."
        password.length < 6 -> "La contraseña debe tener al menos 6 caracteres."
        businessName.isBlank() -> "Por favor indica el nombre de tu negocio o taller."
        address.isBlank() -> "Por favor indica tu dirección de despacho o taller."
        (employees.toIntOrNull() ?: 0) < 1 -> "Indica cuántas personas trabajan en tu negocio."
        confirmation.trim().lowercase() != "se validar" -> "Escribe \"se validar\" para continuar."
        else -> null
    }

    /** Una lección necesita sus datos, un tipo de negocio y un video: enlace de YouTube o archivo del teléfono. */
    fun lesson(
        title: String,
        description: String,
        category: String,
        chef: String,
        hasTargetBusiness: Boolean,
        youtubeInput: String,
        hasVideoFile: Boolean
    ): String? = when {
        listOf(title, description, category, chef).any { it.isBlank() } -> "Completa título, descripción, categoría y chef."
        !hasTargetBusiness -> "Elige para qué tipo de negocio es."
        youtubeInput.isNotBlank() && extractYoutubeId(youtubeInput) == null ->
            "El enlace de YouTube no es válido. Pega el enlace completo del video."
        youtubeInput.isBlank() && !hasVideoFile -> "Agrega un enlace de YouTube o elige un video del teléfono."
        else -> null
    }
}
