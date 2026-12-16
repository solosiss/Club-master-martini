package com.example.mastermartini.ui.screens

import android.widget.Toast
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.example.mastermartini.data.remote.FotoWeb
import com.example.mastermartini.data.remote.FotosMastermartini
import com.example.mastermartini.data.repository.FotoProducto
import com.example.mastermartini.ui.components.MEDIA_PREFIX
import com.example.mastermartini.ui.components.ProductImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mastermartini.data.model.Product
import com.example.mastermartini.data.repository.BackendRepository
import com.example.mastermartini.ui.theme.BakeryWarmBackground
import com.example.mastermartini.ui.theme.MartiniGold
import com.example.mastermartini.ui.theme.MartiniGreen
import com.example.mastermartini.ui.theme.MartiniGreenDark
import com.example.mastermartini.ui.theme.TextSecondary
import com.example.mastermartini.util.FormValidators
import kotlinx.coroutines.launch

/** Formulario de «Nuevo producto» del administrador: valida en el teléfono y recién después llama al catálogo. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NuevoProductoScreen(
    backend: BackendRepository,
    existingNames: List<String>,
    onBack: () -> Unit,
    onCreated: () -> Unit,
    editar: Product? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var nombre by remember { mutableStateOf(editar?.name.orEmpty()) }
    var descripcion by remember { mutableStateOf(editar?.description.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }
    var guardando by remember { mutableStateOf(false) }
    var foto by remember { mutableStateOf<FotoProducto>(FotoProducto.Igual) }
    var fotoManual by remember { mutableStateOf(false) }
    var sugeridas by remember { mutableStateOf<List<FotoWeb>>(emptyList()) }
    var buscando by remember { mutableStateOf(false) }

    LaunchedEffect(nombre) {
        // Al abrir un producto para editarlo no se le cambia la foto hasta que se toque el nombre.
        if (nombre == editar?.name) {
            sugeridas = emptyList()
            buscando = false
            if (!fotoManual) foto = FotoProducto.Igual
            return@LaunchedEffect
        }
        delay(500)
        buscando = true
        sugeridas = FotosMastermartini.buscar(nombre).getOrDefault(emptyList())
        buscando = false
        if (!fotoManual) foto = sugeridas.firstOrNull()?.let { FotoProducto.Web(it.id) } ?: FotoProducto.Igual
    }

    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            val jpeg = withContext(Dispatchers.IO) { runCatching { comprimirFoto(context, uri) }.getOrNull() }
            if (jpeg == null) error = "No se pudo leer esa foto."
            else { foto = FotoProducto.Galeria(jpeg); fotoManual = true }
        }
    }

    fun guardar() {
        error = FormValidators.product(nombre, descripcion, existingNames - setOfNotNull(editar?.name))
        if (error != null) return
        scope.launch {
            guardando = true
            val id = editar?.backendId
            val elegida = foto
            var aviso = if (editar != null) "Cambios guardados" else "Producto creado"
            val resultado = if (id != null) backend.updateProduct(id, nombre, descripcion, elegida)
            else backend.createProduct(nombre, descripcion, (elegida as? FotoProducto.Web)?.mediaId).onSuccess { creado ->
                // El producto ya existe: si la foto falla se avisa, pero no se reintenta la creación.
                if (elegida is FotoProducto.Galeria) backend.uploadProductPhoto(creado.backendId!!, elegida.jpeg)
                    .onFailure { aviso = "Producto creado, pero la foto no se pudo subir" }
            }
            resultado
                .onSuccess {
                    Toast.makeText(context, aviso, Toast.LENGTH_LONG).show()
                    onCreated()
                }
                .onFailure {
                    error = it.message
                    guardando = false
                }
        }
    }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text(if (editar != null) "Editar producto" else "Nuevo producto", color = Color.White, fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(onClick = onBack, enabled = !guardando) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = Color.White)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MartiniGreen)
        )
    }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).background(BakeryWarmBackground)
                .verticalScroll(rememberScrollState()).imePadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = nombre,
                onValueChange = { nombre = it; error = null },
                label = { Text("Nombre del producto") },
                supportingText = { Text("${nombre.trim().length}/${FormValidators.PRODUCT_NAME_MAX}") },
                enabled = !guardando,
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            val vista = when (val f = foto) {
                is FotoProducto.Web -> Product(id = "", name = nombre, description = "", imageUrl = MEDIA_PREFIX + f.mediaId)
                FotoProducto.Igual -> editar
                else -> null
            }
            Box(
                Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(12.dp)).background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                val f = foto
                when {
                    f is FotoProducto.Galeria -> AsyncImage(f.jpeg, contentDescription = "Foto elegida", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                    vista != null -> ProductImage(vista, Modifier.fillMaxSize())
                    else -> Text("Sin foto", color = TextSecondary)
                }
                if (buscando) CircularProgressIndicator(color = MartiniGreen)
            }
            if (sugeridas.isNotEmpty()) LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(sugeridas, key = { it.id }) { s ->
                    val marcada = (foto as? FotoProducto.Web)?.mediaId == s.id
                    AsyncImage(
                        s.url, contentDescription = "Foto de mastermartini.cl", contentScale = ContentScale.Crop,
                        modifier = Modifier.size(72.dp).clip(RoundedCornerShape(8.dp)).background(Color.White)
                            .border(if (marcada) 3.dp else 1.dp, if (marcada) MartiniGreen else Color.LightGray, RoundedCornerShape(8.dp))
                            .clickable(enabled = !guardando) { foto = FotoProducto.Web(s.id); fotoManual = true }
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { galeria.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    enabled = !guardando, modifier = Modifier.weight(1f).height(48.dp)
                ) { Text("Subir de la galería", color = MartiniGreen) }
                if (foto != FotoProducto.Ninguna && (foto != FotoProducto.Igual || editar?.imageUrl != null || editar?.imageRes != null)) TextButton(
                    onClick = { foto = FotoProducto.Ninguna; fotoManual = true },
                    enabled = !guardando, modifier = Modifier.height(48.dp)
                ) { Text("Quitar foto", color = Color(0xFFB3261E)) }
            }
            OutlinedTextField(
                value = descripcion,
                onValueChange = { descripcion = it; error = null },
                label = { Text("Descripción") },
                supportingText = { Text("${descripcion.trim().length}/${FormValidators.PRODUCT_DESCRIPTION_MAX}") },
                enabled = !guardando,
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                "El producto aparece en el catálogo y se puede elegir como insumo al crear una lección.",
                fontSize = 12.sp, color = TextSecondary
            )
            error?.let { Text(it, color = Color(0xFFB3261E)) }
            Button(
                onClick = ::guardar,
                enabled = !guardando,
                colors = ButtonDefaults.buttonColors(containerColor = MartiniGold, contentColor = MartiniGreenDark),
                modifier = Modifier.fillMaxWidth().height(56.dp)
            ) { Text(if (guardando) "Guardando…" else if (editar != null) "Guardar cambios" else "Crear producto", fontWeight = FontWeight.ExtraBold) }
        }
    }
}

/** Reduce la foto a unos 800 px y la pasa a JPEG: el servidor acepta hasta 1 MB. */
private fun comprimirFoto(context: Context, uri: Uri): ByteArray {
    val bitmap = if (Build.VERSION.SDK_INT >= 28) {
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val lado = maxOf(info.size.width, info.size.height)
            if (lado > 800) decoder.setTargetSize(info.size.width * 800 / lado, info.size.height * 800 / lado)
        }
    } else {
        // shortcut: en Android 7 y 8 no se corrige la rotación EXIF; usar ExifInterface si molesta.
        val opciones = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it, null, opciones) }
        opciones.inSampleSize = maxOf(1, maxOf(opciones.outWidth, opciones.outHeight) / 800)
        opciones.inJustDecodeBounds = false
        context.contentResolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it, null, opciones)!! }
    }
    // JPEG no tiene transparencia: se pone fondo blanco para que un PNG recortado no salga negro.
    val plano = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
    Canvas(plano).apply { drawColor(android.graphics.Color.WHITE); drawBitmap(bitmap, 0f, 0f, null) }
    return ByteArrayOutputStream().also { plano.compress(Bitmap.CompressFormat.JPEG, 80, it) }.toByteArray()
}
