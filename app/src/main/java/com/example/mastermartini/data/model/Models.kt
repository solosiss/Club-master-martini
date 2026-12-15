package com.example.mastermartini.data.model

import androidx.annotation.DrawableRes
import com.example.mastermartini.R

/**
 * Tipos de negocio atendidos por Master Martini Chile
 */
enum class BusinessType(val displayName: String, @DrawableRes val iconRes: Int, val description: String) {
    PANADERIA_PASTELERIA("Panadería y Pastelería", R.drawable.ic_biz_bread, "Pastelería de vitrina, masas de hoja, bollería, tortas y postres"),
    CHOCOLATERIA("Chocolatería", R.drawable.ic_biz_chocolate, "Moldeo, templado, bombones y coberturas"),
    GELATERIA("Gelatería", R.drawable.ic_biz_icecream, "Helado artesanal, bases en polvo y veteados"),
    FOOD_SERVICE("Food Service", R.drawable.ic_biz_chefhat, "Hoteles, casinos, cafés y restaurantes"),
    RETAIL("Retail", R.drawable.ic_biz_store, "Productos para el consumidor final");

    companion object {
        fun fromDisplayName(name: String): BusinessType {
            return entries.firstOrNull { it.displayName.equals(name, ignoreCase = true) } ?: PANADERIA_PASTELERIA
        }

        fun fromBackend(value: String): BusinessType {
            val clean = value.trim().uppercase()
            return entries.firstOrNull { it.name == clean } ?: fromDisplayName(value)
        }
    }
}

/**
 * Modelo de Usuario / Cliente
 */
data class User(
    val id: String,
    val name: String,
    val email: String,
    val phone: String,
    val businessName: String,
    val businessRut: String,
    val address: String,
    val businessType: BusinessType,
    val employeeCount: Int,
    val interests: List<String> = emptyList(),
    val favoriteLessonIds: Set<String> = emptySet(),
    val completedLessonIds: Set<String> = emptySet(),
    val largeTextEnabled: Boolean = false,
    val role: String = "CLIENTE",
    val businessId: Long? = null,
    val verified: Boolean = true
)

/**
 * Insumo oficial Master Martini
 */
data class Product(
    val id: String,
    val name: String,
    val description: String,
    @DrawableRes val imageRes: Int? = null,
    val imageUrl: String? = null,
    val backendId: Long? = null
)

/** Receta para leer en vez de ver el video; la escribe el equipo a partir de cada video. */
data class Recipe(val ingredients: List<String>, val steps: List<String>)

/**
 * Lección técnica / Video de capacitación
 */
data class Lesson(
    val id: String,
    val title: String,
    val description: String,
    val category: String,
    val chefName: String,
    val durationSeconds: Int,
    val durationFormatted: String,
    val difficulty: String, // Básico, Intermedio, Avanzado
    val recommendedFor: List<BusinessType>,
    val productsUsed: List<Product>,
    val recipe: Recipe? = null,
    val backendId: Long? = null,
    val hasRecipe: Boolean = recipe != null,
    val hasVideo: Boolean = false,
    val hasThumbnail: Boolean = false,
    /** ID del video en YouTube (canal oficial); se usa cuando la lección no tiene video propio subido. */
    val youtubeId: String? = null
)

/**
 * Solicitud de muestra técnica de insumos (comercial)
 */
data class SampleRequest(
    val id: String,
    val userId: String,
    val userEmail: String,
    val productId: String,
    val productName: String,
    val businessName: String,
    val contactPhone: String,
    val deliveryAddress: String,
    val requestedAt: String,
    val status: String = "En preparación", // Recibida, En preparación, Despachada
    val notes: String = "",
    val quantity: Int = 1
)
