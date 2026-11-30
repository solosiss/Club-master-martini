package com.example.mastermartini.ui.screens

import com.example.mastermartini.util.isAllowedUrl
import androidx.compose.material3.MaterialTheme
import com.example.mastermartini.util.chromeMajorVersion
import com.example.mastermartini.util.cannotPlayYoutubeEmbed
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.animateFloatAsState
import kotlinx.coroutines.delay
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.animation.core.tween
import com.example.mastermartini.util.shareLesson
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import com.example.mastermartini.ui.components.LessonThumbnail
import androidx.compose.material.icons.filled.Lightbulb
import com.example.mastermartini.ui.components.VideoPlayer
import com.example.mastermartini.util.localVideoPath
import com.example.mastermartini.util.videoSource
import com.example.mastermartini.util.sampleButtonLabel
import androidx.compose.foundation.Image
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import android.annotation.SuppressLint
import android.content.Intent
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.mastermartini.data.model.Lesson
import com.example.mastermartini.data.model.Product
import com.example.mastermartini.data.model.User
import com.example.mastermartini.ui.theme.*
import com.example.mastermartini.ui.theme.BakerySurface
import com.example.mastermartini.ui.theme.MartiniGreenDark
import com.example.mastermartini.ui.theme.MartiniGreenMid
import com.example.mastermartini.ui.theme.MartiniGreen
import com.example.mastermartini.ui.theme.MartiniGold
import com.example.mastermartini.ui.theme.TextPrimary
import com.example.mastermartini.ui.theme.TextSecondary

/** Alto del reproductor; también se escribe en el HTML del WebView (en px). */
private val PlayerHeight = 230.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoDetailScreen(
    lesson: Lesson,
    user: User,
    isFavorite: Boolean,
    isCompleted: Boolean,
    onNavigateBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onToggleCompleted: () -> Unit,
    onRequestSample: (Product, notes: String) -> Unit
) {
    val context = LocalContext.current
    var playerVisible by remember { mutableStateOf(false) }
    var readMode by remember { mutableStateOf(false) }
    // Reproductor propio con el video incluido o el de la Release; si falla, se vuelve a YouTube
    val assets = LocalContext.current.assets
    var ownVideoFailed by remember(lesson.id) { mutableStateOf(false) }
    val ownVideo = remember(lesson.id) {
        videoSource(localVideoPath(assets.list("videos"), lesson.youtubeVideoId), lesson.youtubeVideoId)
    }

    // WebView demasiado antiguo (Android viejo, algunos emuladores): YouTube no corre ahí; se avisa en vez de mostrar negro
    val oldWebView = remember {
        cannotPlayYoutubeEmbed(chromeMajorVersion(android.webkit.WebSettings.getDefaultUserAgent(context)))
    }
    // false hasta que YouTube avisa que el video está reproduciéndose: mientras, se ve la miniatura y no el negro de carga
    var playerReady by remember(lesson.id) { mutableStateOf(false) }
    var showSampleDialogForProduct by remember { mutableStateOf<Product?>(null) }
    var sampleSuccessMessage by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = lesson.category,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack, modifier = Modifier.size(56.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                            tint = Color.White
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onToggleFavorite) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = "Guardar",
                            tint = if (isFavorite) MartiniGold else Color.White
                        )
                    }
                    IconButton(onClick = { shareLesson(context, lesson) }) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Compartir receta",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MartiniGreen
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(BakeryWarmBackground)
                .verticalScroll(rememberScrollState())
        ) {
            if (!readMode) {
            // ================= REPRODUCTOR DE VIDEO =================
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(PlayerHeight)
                    .background(Color.Black)
            ) {
                if (playerVisible && ownVideo != null && !ownVideoFailed) {
                    VideoPlayer(ownVideo, onError = { ownVideoFailed = true }, Modifier.fillMaxSize())
                } else if (playerVisible && oldWebView) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            "El navegador interno de este dispositivo es muy antiguo para reproducir el video aquí.",
                            color = Color.White,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = {
                                val ver = Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://youtu.be/${lesson.youtubeVideoId}"))
                                try { context.startActivity(ver) } catch (e: android.content.ActivityNotFoundException) {
                                    android.widget.Toast.makeText(context, "No hay una app para abrir el enlace.", android.widget.Toast.LENGTH_LONG).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MartiniGold, contentColor = MartiniGreenDark),
                            modifier = Modifier.heightIn(min = 56.dp)
                        ) { Text("Ver en YouTube") }
                    }
                } else if (playerVisible) {
                    // Reproductor embebido de YouTube (canal oficial)
                    AndroidView(
                        factory = { ctx ->
                            WebView(ctx).apply {
                                // Sin esto el WebView se mide como "alto según contenido": html y body valen 0 px y el
                                // reproductor de YouTube (que usa alturas en %) queda sin altura aunque esté reproduciendo
                                layoutParams = android.view.ViewGroup.LayoutParams(
                                    android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                                    android.view.ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                @SuppressLint("SetJavaScriptEnabled")
                                settings.javaScriptEnabled = true
                                settings.mediaPlaybackRequiresUserGesture = false
                                settings.domStorageEnabled = true
                                settings.allowFileAccess = false
                                settings.allowContentAccess = false
                                settings.javaScriptCanOpenWindowsAutomatically = false
                                settings.setSupportMultipleWindows(false)
                                settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                settings.setGeolocationEnabled(false)
                                if (android.os.Build.VERSION.SDK_INT >= 26) settings.safeBrowsingEnabled = true
                                // Solo en depuración: errores del reproductor en Logcat (filtro "YouTubePlayer") y chrome://inspect
                                val debuggable = (ctx.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0
                                if (debuggable) WebView.setWebContentsDebuggingEnabled(true)
                                webChromeClient = object : WebChromeClient() {
                                    override fun onPermissionRequest(request: android.webkit.PermissionRequest?) { request?.deny() }
                                    override fun onGeolocationPermissionsShowPrompt(origin: String?, callback: android.webkit.GeolocationPermissions.Callback?) { callback?.invoke(origin, false, false) }
                                    override fun onConsoleMessage(m: android.webkit.ConsoleMessage): Boolean {
                                        if (m.message() == "MM_PLAYING") playerReady = true
                                        if (debuggable) android.util.Log.d("YouTubePlayer", "${m.messageLevel()}: ${m.message()} (${m.sourceId()}:${m.lineNumber()})")
                                        return super.onConsoleMessage(m)
                                    }
                                }
                                var ownPageServed = false
                                webViewClient = object : WebViewClient() {
                                    override fun shouldInterceptRequest(view: WebView?, request: android.webkit.WebResourceRequest?): android.webkit.WebResourceResponse? {
                                        val url = request?.url?.toString().orEmpty()
                                        if (request?.isForMainFrame == true && !ownPageServed && url.startsWith("data:text/html")) {
                                            ownPageServed = true
                                            return null
                                        }
                                        if (isAllowedUrl(url, ctx.packageName)) return null
                                        if (debuggable) android.util.Log.d("YouTubePlayer", "Bloqueado: $url")
                                        return android.webkit.WebResourceResponse("text/plain", "utf-8", 403, "Bloqueado", emptyMap(), java.io.ByteArrayInputStream(ByteArray(0)))
                                    }
                                    override fun shouldOverrideUrlLoading(view: WebView?, request: android.webkit.WebResourceRequest?): Boolean {
                                        val url = request?.url?.toString().orEmpty()
                                        val allowed = isAllowedUrl(url, ctx.packageName)
                                        if (!allowed && debuggable) android.util.Log.d("YouTubePlayer", "Navegación bloqueada: $url")
                                        return !allowed
                                    }
                                    override fun onReceivedError(view: WebView?, request: android.webkit.WebResourceRequest?, error: android.webkit.WebResourceError?) {
                                        if (debuggable) android.util.Log.d("YouTubePlayer", "Error de red: ${request?.url} -> ${error?.description}")
                                    }
                                    override fun onReceivedHttpError(view: WebView?, request: android.webkit.WebResourceRequest?, errorResponse: android.webkit.WebResourceResponse?) {
                                        if (debuggable) android.util.Log.d("YouTubePlayer", "HTTP ${errorResponse?.statusCode}: ${request?.url}")
                                    }
                                }
                                // YouTube rechaza (error 152-4) a quien se hace pasar por youtube.com y exige un
                                // origen propio (error 153 si falta): se usa el nombre del paquete de la app
                                val origin = "https://" + ctx.packageName
                                // El alto va en px: en este WebView height:100% y 100vh se resuelven a 0, y el iframe de YouTube
                                // quedaba de 0 px de alto (el video sonaba pero no se veía)
                                val h = PlayerHeight.value.toInt()
                                val htmlData = """
                                    <!DOCTYPE html>
                                    <html>
                                    <head>
                                        <meta name="viewport" content="width=device-width, initial-scale=1">
                                        <style>
                                            html, body { margin: 0; padding: 0; width: 100%; height: ${h}px; background: #000; overflow: hidden; }
                                            iframe { position: absolute; top: 0; left: 0; width: 100%; height: ${h}px; border: 0; }
                                        </style>
                                    </head>
                                    <body>
                                        <iframe
                                            src="https://www.youtube-nocookie.com/embed/${lesson.youtubeVideoId}?autoplay=1&controls=1&playsinline=1&rel=0&enablejsapi=1&origin=$origin"
                                            allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture"
                                            allowfullscreen>
                                        </iframe>
                                        <script>
                                            // Pide a YouTube los cambios de estado y avisa al app por consola cuando empieza a reproducir
                                            var f = document.querySelector('iframe');
                                            window.addEventListener('message', function (e) {
                                                if (String(e.origin).indexOf('youtube') < 0) return;
                                                try {
                                                    var d = typeof e.data === 'string' ? JSON.parse(e.data) : e.data;
                                                    var st = d.event === 'onStateChange' ? d.info : (d.info && d.info.playerState);
                                                    if (st === 1) console.log('MM_PLAYING');
                                                } catch (x) {}
                                            });
                                            f.addEventListener('load', function () {
                                                f.contentWindow.postMessage(JSON.stringify({ event: 'listening', id: 1, channel: 'widget' }), '*');
                                            });
                                        </script>
                                    </body>
                                    </html>
                                """.trimIndent()
                                loadDataWithBaseURL("$origin/", htmlData, "text/html", "utf-8", null)
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                    // Hasta que empiece el video: la miniatura con un indicador de carga, sin parpadeo negro
                    val coverAlpha by animateFloatAsState(if (playerReady) 0f else 1f, tween(300), label = "portada")
                    if (coverAlpha > 0f) {
                        Box(
                            Modifier.matchParentSize().graphicsLayer { alpha = coverAlpha },
                            contentAlignment = Alignment.Center
                        ) {
                            LessonThumbnail(lesson, Modifier.fillMaxSize())
                            CircularProgressIndicator(color = MartiniGold, modifier = Modifier.size(48.dp))
                        }
                    }
                    // Si YouTube no avisa (sin red o sin respuesta), la capa no se queda para siempre
                    LaunchedEffect(lesson.id) { delay(6000); playerReady = true }
                } else {
                    // Miniatura oficial con botón grande; el video carga solo al tocar (ahorra datos)
                    LessonThumbnail(lesson, Modifier.fillMaxSize())
                    Surface(
                        shape = CircleShape,
                        color = MartiniGold,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(72.dp)
                            .clickable(role = Role.Button) { playerVisible = true }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "Reproducir video",
                                tint = MartiniGreenDark,
                                modifier = Modifier.size(44.dp)
                            )
                        }
                    }
                }
            }

            }

            // ================= CONTENIDO DE LA LECCIÓN =================
            Column(modifier = Modifier.padding(16.dp)) {
                // Título y datos técnicos
                Text(
                    text = lesson.title,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MartiniGreenDark
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MartiniGreen
                    ) {
                        Text(
                            text = "Dificultad: " + lesson.difficulty,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }

                    if (lesson.durationSeconds > 0) {
                        Text(
                            text = lesson.durationFormatted,
                            fontSize = 12.sp,
                            color = TextSecondary,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Text(
                        text = lesson.chefName.substringBefore("(").trim(),
                        fontSize = 12.sp,
                        color = TextSecondary,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Botones de acción rápida: Marcar Completada
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onToggleCompleted,
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isCompleted) SuccessGreen else MartiniGreenMid,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isCompleted) "Lección completada" else "Marcar como Vista",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Button(
                        onClick = { readMode = !readMode },
                        modifier = Modifier.align(Alignment.CenterHorizontally).fillMaxWidth(0.75f).height(32.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = MartiniGreen),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MartiniGreen)
                    ) { Text(if (readMode) "Ver video" else "Leer receta", fontSize = 12.sp, fontWeight = FontWeight.Medium) }
                Spacer(modifier = Modifier.height(16.dp))

                if (readMode) lesson.recipe.let { r ->
                  if (r == null) {
                    Text("La receta escrita de este video estará disponible pronto.", fontSize = 16.sp, color = TextSecondary, lineHeight = 24.sp)
                    Spacer(Modifier.height(20.dp))
                  } else {
                    Text("Ingredientes", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = MartiniGreenDark)
                    r.ingredients.forEach {
                        Text("• $it", fontSize = 16.sp, color = TextPrimary, lineHeight = 24.sp, modifier = Modifier.padding(top = 6.dp))
                    }
                    Spacer(Modifier.height(20.dp))
                    Text("Preparación", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = MartiniGreenDark)
                    r.steps.forEachIndexed { i, step ->
                        Text("${i + 1}. $step", fontSize = 16.sp, color = TextPrimary, lineHeight = 24.sp, modifier = Modifier.padding(top = 8.dp))
                    }
                    Spacer(Modifier.height(20.dp))
                  }
                }

                // Descripción técnica
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = BakerySurface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "Descripción de la Técnica",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MartiniGreen
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = lesson.description,
                            fontSize = 14.sp,
                            color = TextPrimary,
                            lineHeight = 20.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                if (lesson.productsUsed.isNotEmpty()) {
                    // ================= INSUMOS MASTER MARTINI UTILIZADOS =================
                    // Requisito crítico del informe: relacionar cursos técnicos con productos
                    Text(
                        text = "Insumos Master Martini Requeridos",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = MartiniGreenDark
                    )
                    Text(
                        text = "Para reproducir esta receta con garantía de resultado profesional en tu negocio:",
                        fontSize = 12.sp,
                        color = TextSecondary,
                        modifier = Modifier.padding(top = 2.dp, bottom = 10.dp)
                    )

                    lesson.productsUsed.forEach { product ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(containerColor = BakerySurface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.size(64.dp).clip(RoundedCornerShape(8.dp)).background(androidx.compose.ui.graphics.Color.White), contentAlignment = Alignment.Center) {
                                        product.imageRes?.let {
                                            Image(painterResource(it), contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(text = product.name, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                        Text(text = product.description, fontSize = 12.sp, color = TextSecondary, lineHeight = 17.sp, maxLines = 3)
                                    }
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(
                                    onClick = { showSampleDialogForProduct = product },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MartiniGreen, contentColor = androidx.compose.ui.graphics.Color.White)
                                ) {
                                    Text(text = sampleButtonLabel(1), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(30.dp))
            }
        }
    }

    // Modal de Solicitud de Muestra Gratuita
    showSampleDialogForProduct?.let { product ->
        var sampleNotes by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSampleDialogForProduct = null },
            title = {
                Text(
                    text = "Solicitar Muestra Gratuita",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MartiniGreen
                )
            },
            text = {
                Column {
                    Text(
                        text = "Producto: " + product.name,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = TextPrimary
                    )

                    Surface(
                        color = BakerySurfaceVariant,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(text = "Datos de Envío Confirmados:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MartiniGreenDark)
                            Text(text = "Negocio: ${user.businessName}", fontSize = 12.sp)
                            Text(text = "Contacto: ${user.name} (${user.phone})", fontSize = 12.sp)
                            Text(text = "Dirección: ${user.address}", fontSize = 12.sp)
                        }
                    }

                    Text(
                        text = "Comentarios o pruebas a realizar:",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = sampleNotes,
                        onValueChange = { sampleNotes = it },
                        placeholder = { Text("Ej: Queremos probar estabilidad en tortas de vitrina", fontSize = 12.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3,
                        shape = RoundedCornerShape(8.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRequestSample(product, sampleNotes)
                        showSampleDialogForProduct = null
                        sampleSuccessMessage = "¡Solicitud registrada con éxito para ${product.name}! El equipo técnico de Master Martini Chile te contactará."
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MartiniGreen,
                        contentColor = Color.White
                    )
                ) {
                    Text("Confirmar Pedido")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSampleDialogForProduct = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    // Modal de Éxito de Muestra
    sampleSuccessMessage?.let { msg ->
        AlertDialog(
            onDismissRequest = { sampleSuccessMessage = null },
            title = {
                Text(text = "Solicitud recibida", fontWeight = FontWeight.Bold, color = SuccessGreen)
            },
            text = { Text(text = msg, fontSize = 14.sp) },
            confirmButton = {
                Button(
                    onClick = { sampleSuccessMessage = null },
                    colors = ButtonDefaults.buttonColors(containerColor = MartiniGreen)
                ) {
                    Text("Aceptar")
                }
            }
        )
    }
}
