package com.example.mastermartini.data.remote

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

/**
 * RetrofitService de la API pública TheMealDB (recetas). A diferencia de los microservicios propios (ApiServices.kt),
 * no usa nuestro token, vive en otro dominio por HTTPS y no podemos cambiar sus respuestas.
 */
interface MealApiService {
    @GET("filter.php")
    suspend fun porCategoria(@Query("c") categoria: String): MealsResponse

    @GET("search.php")
    suspend fun buscar(@Query("s") texto: String): MealsResponse

    @GET("lookup.php")
    suspend fun detalle(@Query("i") id: String): MealsResponse
}

/**
 * La API entrega cada receta como un objeto plano con ingredientes numerados (strIngredient1..20, strMeasure1..20),
 * por eso cada receta se lee como mapa y el repositorio la convierte a [com.example.mastermartini.data.model.Postre].
 * Si no hay resultados, la API responde {"meals": null}.
 */
data class MealsResponse(val meals: List<Map<String, String?>>?)

object MealApi {
    const val BASE_URL = "https://www.themealdb.com/api/json/v1/1/"

    fun create(baseUrl: String = BASE_URL): MealApiService {
        val client = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(MealApiService::class.java)
    }
}
