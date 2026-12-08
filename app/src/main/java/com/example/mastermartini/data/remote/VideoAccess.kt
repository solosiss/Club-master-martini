package com.example.mastermartini.data.remote

import com.example.mastermartini.BuildConfig

/** Direcciones y cabecera de sesión para ver videos y miniaturas: el backend las entrega solo con token. */
object VideoAccess {
    var baseUrl: String = BuildConfig.API_BASE_URL
    var token: () -> String? = { null }

    fun videoUrl(leccionId: Long) = "${baseUrl.trimEnd('/')}/videos/videos/$leccionId/archivo"
    fun thumbnailUrl(leccionId: Long) = "${baseUrl.trimEnd('/')}/videos/videos/$leccionId/miniatura"
    fun headers(): Map<String, String> = token()?.let { mapOf("Authorization" to "Bearer $it") } ?: emptyMap()
}
