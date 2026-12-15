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

    const val PRODUCT_NAME_MAX = 150
    const val PRODUCT_DESCRIPTION_MAX = 500

    /**
     * Deja un nombre en su forma comparable: sin mayúsculas, sin tildes y sin símbolos ni espacios repetidos.
     * Sigue el mismo criterio con el que el servidor arma la clave de un producto, así "Bravo  Crem" y "bravo crem"
     * cuentan como el mismo producto también aquí, antes de enviar nada.
     */
    fun normalizeName(name: String): String =
        java.text.Normalizer.normalize(name.trim().lowercase(), java.text.Normalizer.Form.NFD)
            .replace(Regex("\\p{M}"), "")
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim()

    /** Un producto necesita nombre y descripción dentro de los largos que acepta la base de datos, y no repetir uno existente. */
    fun product(name: String, description: String, existingNames: List<String>): String? {
        val n = name.trim()
        val d = description.trim()
        return when {
            n.isEmpty() -> "Escribe el nombre del producto."
            n.length < 3 -> "El nombre debe tener al menos 3 caracteres."
            n.length > PRODUCT_NAME_MAX -> "El nombre no puede pasar de $PRODUCT_NAME_MAX caracteres."
            normalizeName(n).isEmpty() -> "El nombre debe incluir letras o números."
            existingNames.any { normalizeName(it) == normalizeName(n) } -> "Ya existe un producto con ese nombre."
            d.isEmpty() -> "Escribe una descripción del producto."
            d.length < 10 -> "La descripción debe tener al menos 10 caracteres."
            d.length > PRODUCT_DESCRIPTION_MAX -> "La descripción no puede pasar de $PRODUCT_DESCRIPTION_MAX caracteres."
            else -> null
        }
    }

    /** La búsqueda de postres puede ir vacía (muestra todos), pero si se escribe algo debe tener sentido. */
    fun searchQuery(query: String): String? {
        val q = query.trim()
        return when {
            q.isEmpty() -> null
            q.length < 2 -> "Escribe al menos 2 letras para buscar."
            q.length > 40 -> "La búsqueda no puede pasar de 40 caracteres."
            q.none { it.isLetterOrDigit() } -> "Usa letras o números para buscar."
            else -> null
        }
    }
}
