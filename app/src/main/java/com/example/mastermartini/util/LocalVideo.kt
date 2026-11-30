package com.example.mastermartini.util

/** Ruta dentro de assets del video incluido en la app (videos/<youtubeId>.mp4), o null si no está. */
fun localVideoPath(available: Array<String>?, youtubeId: String): String? =
    if (youtubeId.isNotBlank() && available?.contains("$youtubeId.mp4") == true) "videos/$youtubeId.mp4" else null

/** Adjuntos de la Release "videos" en GitHub: <youtubeId>.mp4. Si alguno falta, la pantalla vuelve a YouTube. */
const val VIDEO_BASE_URL = "https://github.com/solosiss/Club-master-martini/releases/download/videos"

/** De dónde reproducir: el video incluido en la app, si no la Release (solo https), si no null (YouTube). */
fun videoSource(localPath: String?, youtubeId: String, baseUrl: String = VIDEO_BASE_URL): String? = when {
    localPath != null -> "asset:///$localPath"
    youtubeId.isNotBlank() && baseUrl.startsWith("https://") -> "${baseUrl.trimEnd('/')}/$youtubeId.mp4"
    else -> null
}
