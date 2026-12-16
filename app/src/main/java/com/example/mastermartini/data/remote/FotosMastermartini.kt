package com.example.mastermartini.data.remote

import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap

data class FotoWeb(val id: Long, val url: String)

/** Biblioteca pública de imágenes de mastermartini.cl (WordPress). Cliente propio: aquí nunca va el token de sesión. */
object FotosMastermartini {
    private data class Media(val id: Long, val source_url: String?)

    private val http = OkHttpClient()
    private val urls = ConcurrentHashMap<Long, String>()
    private val base = "https://mastermartini.cl/wp-json/wp/v2/media".toHttpUrl()

    /** Del nombre completo a sus palabras más largas: «Caravella Nocciola» puede no existir, «Caravella» sí. */
    fun terminos(nombre: String): List<String> {
        val limpio = nombre.trim()
        if (limpio.length < 3) return emptyList()
        val palabras = limpio.split(Regex("\\s+")).filter { it.length >= 4 }.sortedByDescending { it.length }
        return (listOf(limpio) + palabras).distinct()
    }

    suspend fun buscar(nombre: String): Result<List<FotoWeb>> = withContext(Dispatchers.IO) {
        runCatching {
            for (termino in terminos(nombre)) {
                val url = base.newBuilder()
                    .addQueryParameter("search", termino)
                    .addQueryParameter("media_type", "image")
                    .addQueryParameter("per_page", "10")
                    .addQueryParameter("_fields", "id,source_url")
                    .build()
                val fotos = http.newCall(Request.Builder().url(url).build()).execute().use { r ->
                    if (!r.isSuccessful) throw IOException("HTTP ${r.code}")
                    Gson().fromJson(r.body!!.string(), Array<Media>::class.java)
                        .mapNotNull { m -> m.source_url?.let { FotoWeb(m.id, it) } }
                }
                if (fotos.isNotEmpty()) {
                    fotos.forEach { urls[it.id] = it.url }
                    return@runCatching fotos
                }
            }
            emptyList()
        }
    }

    suspend fun url(id: Long): String? = urls[id] ?: withContext(Dispatchers.IO) {
        runCatching {
            val url = base.newBuilder().addPathSegment(id.toString()).addQueryParameter("_fields", "id,source_url").build()
            http.newCall(Request.Builder().url(url).build()).execute().use { r ->
                if (!r.isSuccessful) null else Gson().fromJson(r.body!!.string(), Media::class.java).source_url
            }
        }.getOrNull()?.also { urls[id] = it }
    }
}
