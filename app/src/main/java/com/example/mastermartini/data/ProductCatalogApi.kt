package com.example.mastermartini.data

import android.content.Context
import com.example.mastermartini.data.model.Product
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

// Vacío = sin red: la app usa el catálogo incluido. Debe ser https; se completa cuando el JSON esté alojado.
const val CATALOG_URL = ""

private const val MAX_BYTES = 1_000_000

/** Lista de objetos {id, name, description, image}; image = nombre de un drawable incluido o URL https. Null si no hay nada válido. */
fun parseProducts(json: String, drawableByName: (String) -> Int?): List<Product>? {
    val array = runCatching { JSONArray(json) }.getOrNull() ?: return null
    val seen = HashSet<String>()
    val products = (0 until array.length()).mapNotNull { i ->
        val o = array.optJSONObject(i) ?: return@mapNotNull null
        val id = o.optString("id").trim()
        val name = o.optString("name").trim()
        if (id.isEmpty() || name.isEmpty() || !seen.add(id)) return@mapNotNull null
        val image = o.optString("image").trim()
        Product(
            id = id,
            name = name,
            description = o.optString("description").trim(),
            imageRes = if (image.startsWith("http")) null else drawableByName(image),
            imageUrl = image.takeIf { it.startsWith("https://") }
        )
    }
    return products.ifEmpty { null }
}

/** Catálogo remoto → última copia buena guardada → null (el llamador usa el incluido). */
suspend fun loadRemoteCatalog(context: Context, url: String = CATALOG_URL): List<Product>? = withContext(Dispatchers.IO) {
    val cache = File(context.filesDir, "catalog.json")
    val drawable = { name: String ->
        context.resources.getIdentifier(name, "drawable", context.packageName).takeIf { it != 0 }
    }
    if (url.startsWith("https://")) {
        val body = runCatching {
            val c = URL(url).openConnection() as HttpURLConnection
            c.connectTimeout = 4000
            c.readTimeout = 4000
            c.inputStream.use { it.readNBytes(MAX_BYTES).toString(Charsets.UTF_8) }
        }.getOrNull()
        parseProducts(body ?: "", drawable)?.let { cache.writeText(body!!); return@withContext it }
    }
    runCatching { cache.readText() }.getOrNull()?.let { parseProducts(it, drawable) }
}
