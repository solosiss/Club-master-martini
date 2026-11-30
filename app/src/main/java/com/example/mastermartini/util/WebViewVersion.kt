package com.example.mastermartini.util

/** Versión mayor de Chrome/WebView según su user agent ("Chrome/58.0.3029.125" da 58). */
fun chromeMajorVersion(userAgent: String): Int? =
    Regex("Chrome/(\\d+)").find(userAgent)?.groupValues?.get(1)?.toIntOrNull()

/**
 * Por debajo de Chrome 71 el reproductor de YouTube falla (usa queueMicrotask, que esos WebView no tienen) y
 * no se dibuja el video aunque suene. Medido: WebView 58 falla, 91 y posteriores funcionan.
 */
private const val MIN_CHROME_FOR_YOUTUBE_EMBED = 71

fun cannotPlayYoutubeEmbed(chromeMajor: Int?): Boolean =
    chromeMajor != null && chromeMajor < MIN_CHROME_FOR_YOUTUBE_EMBED
