package com.example.mastermartini.util

private val ALLOWED_DOMAINS = listOf(
    "youtube-nocookie.com",
    "youtube.com",
    "ytimg.com",
    "googlevideo.com"
)

fun isAllowedUrl(url: String, ownHost: String): Boolean {
    val uri = try { java.net.URI(url) } catch (e: Exception) { return false }
    if (uri.scheme != "https" || uri.userInfo != null) return false
    val host = uri.host?.lowercase() ?: return false
    return host == ownHost || ALLOWED_DOMAINS.any { host == it || host.endsWith(".$it") }
}
