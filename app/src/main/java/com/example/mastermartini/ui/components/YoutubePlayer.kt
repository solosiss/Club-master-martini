package com.example.mastermartini.ui.components

import android.annotation.SuppressLint
import android.graphics.Color
import android.util.Log
import android.webkit.ConsoleMessage
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.mastermartini.BuildConfig
import com.example.mastermartini.util.ORIGEN_APP
import com.example.mastermartini.util.isAllowedPlayerHost
import com.example.mastermartini.util.isValidYoutubeId
import com.example.mastermartini.util.youtubePlayerHtml
import java.io.ByteArrayInputStream

private const val TAG = "YoutubePlayer"

/**
 * Reproductor de YouTube encerrado en la app: solo muestra el video de la lección.
 * - Cualquier enlace que intente abrir otra página (título, logotipo, "Ver en YouTube") se bloquea.
 * - Solo se permiten peticiones a los dominios que YouTube necesita para reproducir.
 * - Sin pantalla completa, sin menú de pulsación larga, sin acceso a archivos.
 * - Al terminar, el video vuelve al inicio y se pausa: no se muestran sugerencias, solo se puede repetir ese video.
 * Los bloqueos quedan en Logcat con la etiqueta YoutubePlayer.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YoutubePlayer(videoId: String, onError: () -> Unit, modifier: Modifier = Modifier) {
    // El ID viene del servidor y se inserta en la página: si no tiene la forma de un ID de YouTube, no se carga nada.
    if (!isValidYoutubeId(videoId)) {
        LaunchedEffect(videoId) { onError() }
        return
    }
    val context = LocalContext.current
    val html = remember(videoId) { youtubePlayerHtml(videoId) }
    val webView = remember(videoId) {
        WebView(context).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.mediaPlaybackRequiresUserGesture = false
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.setSupportMultipleWindows(false)
            setBackgroundColor(Color.BLACK)
            if (BuildConfig.DEBUG) WebView.setWebContentsDebuggingEnabled(true)
            isLongClickable = false
            setOnLongClickListener { true }
            webChromeClient = object : WebChromeClient() {
                override fun onConsoleMessage(m: ConsoleMessage): Boolean {
                    Log.d(TAG, "consola: ${m.message()} (${m.sourceId()}:${m.lineNumber()})")
                    return true
                }
            }
            webViewClient = object : WebViewClient() {
                // La página se carga una sola vez desde aquí; cualquier otra navegación principal es un enlace que sale del video.
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                    if (!request.isForMainFrame) return false
                    Log.d(TAG, "navegación bloqueada: ${request.url}")
                    return true
                }

                override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                    // Solo se filtran las peticiones de red; about:blank, data: y blob: son internas de la página.
                    if (request.url.scheme !in listOf("http", "https") || isAllowedPlayerHost(request.url.host)) return null
                    Log.d(TAG, "petición bloqueada: ${request.url.host}")
                    return WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
                }

                override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                    Log.d(TAG, "error ${error.errorCode} en ${request.url.host} (principal=${request.isForMainFrame})")
                    if (request.isForMainFrame) onError()
                }
            }
            loadDataWithBaseURL(ORIGEN_APP, html, "text/html", "utf-8", null)
        }
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(webView, lifecycle) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_STOP) webView.onPause() }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            webView.destroy()
        }
    }
    AndroidView(factory = { webView }, modifier = modifier)
}
