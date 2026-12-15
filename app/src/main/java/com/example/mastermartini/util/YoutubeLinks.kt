package com.example.mastermartini.util

import java.net.URI

private val ID_YOUTUBE = Regex("^[A-Za-z0-9_-]{11}$")
private val HOSTS_YOUTUBE = setOf(
    "youtube.com", "www.youtube.com", "m.youtube.com", "music.youtube.com",
    "youtube-nocookie.com", "www.youtube-nocookie.com"
)

/**
 * Saca el ID de 11 caracteres de lo que pegue el administrador: el ID solo, un enlace
 * watch?v=, youtu.be/, /embed/, /shorts/ o /live/. Devuelve null si no parece un video de YouTube.
 */
fun extractYoutubeId(input: String?): String? {
    val text = input?.trim().orEmpty()
    if (text.isEmpty()) return null
    if (ID_YOUTUBE.matches(text)) return text
    val withScheme = if (text.startsWith("http://") || text.startsWith("https://")) text else "https://$text"
    val uri = runCatching { URI(withScheme) }.getOrNull() ?: return null
    val host = uri.host?.lowercase() ?: return null
    val path = uri.path.orEmpty().trim('/')
    val candidate = when {
        host == "youtu.be" -> path.substringBefore('/')
        host in HOSTS_YOUTUBE -> {
            val segments = path.split('/')
            when (segments.firstOrNull()) {
                "watch" -> queryParam(uri.rawQuery, "v")
                "embed", "shorts", "live", "v" -> segments.getOrNull(1)
                else -> null
            }
        }
        else -> null
    }
    return candidate?.takeIf { ID_YOUTUBE.matches(it) }
}

/**
 * Origen con el que la app se identifica ante YouTube (el ID de la app). No puede ser youtube.com:
 * si la página dice ser youtube.com, el reproductor responde con error 152.
 */
const val ORIGEN_APP = "https://com.example.mastermartini"

fun isValidYoutubeId(id: String?): Boolean = id != null && ID_YOUTUBE.matches(id)

/**
 * Página del reproductor (API oficial de iframe). Cuando el video termina, vuelve al inicio y se pausa:
 * así no se muestran las sugerencias del final y lo único que se puede hacer es repetir ese mismo video.
 * Solo acepta un ID válido, porque se inserta dentro del código de la página.
 */
fun youtubePlayerHtml(id: String): String {
    require(isValidYoutubeId(id)) { "ID de YouTube no válido" }
    val src = youtubeEmbedUrl(id) + "&autoplay=1&enablejsapi=1&origin=$ORIGEN_APP"
    return """<!DOCTYPE html>
<html><head><meta name="viewport" content="width=device-width, initial-scale=1">
<style>html,body{margin:0;background:#000;overflow:hidden}#yt{position:fixed;top:0;left:0;right:0;bottom:0;width:100%;height:100%;border:0}</style></head>
<body>
<iframe id="yt" src="$src" allow="autoplay; encrypted-media" referrerpolicy="strict-origin-when-cross-origin"></iframe>
<script src="https://www.youtube.com/iframe_api"></script>
<script>
var player;
function onYouTubeIframeAPIReady() {
  player = new YT.Player('yt', {
    events: {
      onReady: function (e) {
        var f = document.getElementById('yt');
        console.log('reproductor listo [v7]; ventana ' + window.innerWidth + 'x' + window.innerHeight + ', iframe ' + f.offsetWidth + 'x' + f.offsetHeight);
        e.target.playVideo();
      },
      onStateChange: function (e) { console.log('estado: ' + e.data); if (e.data === YT.PlayerState.ENDED) { player.seekTo(0, true); player.pauseVideo(); } },
      onError: function (e) { console.log('error del reproductor: ' + e.data); }
    }
  });
}
</script></body></html>"""
}

private fun queryParam(query: String?, name: String): String? =
    query?.split('&')
        ?.map { it.split('=', limit = 2) }
        ?.firstOrNull { it[0] == name }
        ?.getOrNull(1)

// rel=0: las sugerencias salen solo del mismo canal. fs=0 y disablekb=1: sin pantalla completa ni atajos.
// iv_load_policy=3: sin anotaciones con enlaces. modestbranding=1: menos logotipo.
fun youtubeEmbedUrl(id: String) =
    "https://www.youtube.com/embed/$id?playsinline=1&rel=0&fs=0&disablekb=1&iv_load_policy=3&modestbranding=1"

private val DOMINIOS_PERMITIDOS = listOf(
    "youtube.com", "youtube-nocookie.com", "ytimg.com", "googlevideo.com",
    "gstatic.com", "google.com", "googleapis.com", "ggpht.com"
)

/** El reproductor solo puede pedir recursos a los dominios que YouTube necesita para reproducir. */
fun isAllowedPlayerHost(host: String?): Boolean =
    host != null && DOMINIOS_PERMITIDOS.any { host == it || host.endsWith(".$it") }
fun youtubeWatchUrl(id: String) = "https://www.youtube.com/watch?v=$id"
fun youtubeThumbnailUrl(id: String) = "https://img.youtube.com/vi/$id/hqdefault.jpg"
