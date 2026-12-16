package com.example.mastermartini.data.repository

import com.example.mastermartini.data.local.PostreDao
import com.example.mastermartini.data.local.aEntidad
import com.example.mastermartini.data.local.aModelo
import com.example.mastermartini.data.model.Postre
import com.example.mastermartini.data.remote.MealApiService
import com.example.mastermartini.data.translate.SinTraduccion
import com.example.mastermartini.data.translate.Traductor
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import retrofit2.HttpException
import java.io.IOException

class PostresException(message: String) : Exception(message)

/** Convierte una receta de la API (mapa plano) a [Postre]; devuelve null si le falta el id o el nombre. */
internal fun Map<String, String?>.aPostre(): Postre? {
    val id = this["idMeal"]?.takeIf { it.isNotBlank() } ?: return null
    val nombre = this["strMeal"]?.takeIf { it.isNotBlank() } ?: return null
    val ingredientes = (1..20).mapNotNull { n ->
        val ingrediente = this["strIngredient$n"]?.trim().orEmpty()
        if (ingrediente.isEmpty()) null
        else {
            val medida = this["strMeasure$n"]?.trim().orEmpty()
            if (medida.isEmpty()) ingrediente else "$medida $ingrediente"
        }
    }
    return Postre(
        id = id,
        nombre = nombre,
        imagenUrl = this["strMealThumb"]?.takeIf { it.isNotBlank() },
        categoria = this["strCategory"]?.takeIf { it.isNotBlank() },
        area = this["strArea"]?.takeIf { it.isNotBlank() },
        instrucciones = this["strInstructions"]?.trim()?.takeIf { it.isNotEmpty() },
        ingredientes = ingredientes
    )
}

/**
 * Única puerta de entrada a los datos de postres: la API pública (red) y la tabla de favoritos (Room).
 * El ViewModel no sabe de dónde viene cada cosa.
 */
class PostresRepository(
    private val api: MealApiService,
    private val dao: PostreDao,
    private val traductor: Traductor = SinTraduccion,
    private val reloj: () -> Long = { System.currentTimeMillis() }
) {
    companion object {
        const val CATEGORIA = "Dessert"
    }

    /** La API entrega todo en inglés: se traduce aquí, para que la pantalla y lo guardado en el teléfono ya estén en español. */
    private suspend fun Postre.enEspanol(): Postre = copy(
        nombre = traductor.aEspanol(nombre),
        categoria = categoria?.let { traductor.aEspanol(it) },
        area = area?.let { traductor.aEspanol(it) },
        instrucciones = instrucciones?.let { traductor.aEspanol(it) },
        ingredientes = ingredientes.map { traductor.aEspanol(it) }
    )

    private suspend fun List<Postre>.enEspanol(): List<Postre> = coroutineScope { map { async { it.enEspanol() } }.awaitAll() }

    suspend fun cargarPostres(): Result<List<Postre>> = llamar {
        api.porCategoria(CATEGORIA).meals.orEmpty().mapNotNull { it.aPostre() }.enEspanol()
    }

    /** La búsqueda de la API mezcla categorías; aquí solo interesan los postres. */
    suspend fun buscar(texto: String): Result<List<Postre>> = llamar {
        // La persona busca en español; la API solo entiende inglés.
        api.buscar(traductor.aIngles(texto.trim())).meals.orEmpty()
            .filter { it["strCategory"] == CATEGORIA }
            .mapNotNull { it.aPostre() }
            .enEspanol()
    }

    suspend fun detalle(id: String): Result<Postre> = llamar {
        api.detalle(id).meals?.firstOrNull()?.aPostre()?.enEspanol() ?: throw PostresException("No se encontró el postre.")
    }

    fun favoritos(): Flow<List<Postre>> = dao.observarTodos().map { filas -> filas.map { it.aModelo() } }

    suspend fun guardar(postre: Postre) = dao.guardar(postre.aEntidad(reloj()))

    suspend fun quitar(id: String) = dao.borrar(id)

    /** Todo error de red o del servicio llega a la pantalla como un mensaje claro, nunca como una excepción suelta. */
    private suspend fun <T> llamar(bloque: suspend () -> T): Result<T> = try {
        Result.success(bloque())
    } catch (e: CancellationException) {
        throw e
    } catch (e: PostresException) {
        Result.failure(e)
    } catch (e: HttpException) {
        Result.failure(PostresException("El servicio de recetas respondió con error (${e.code()})."))
    } catch (e: IOException) {
        Result.failure(PostresException("No se pudo conectar con el servicio de recetas. Revisa tu conexión."))
    } catch (e: Exception) {
        Result.failure(PostresException("Ocurrió un error inesperado al leer las recetas."))
    }
}
