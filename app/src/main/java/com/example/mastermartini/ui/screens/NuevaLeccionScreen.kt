package com.example.mastermartini.ui.screens

import com.example.mastermartini.util.FormValidators
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.Checkbox
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.filled.Close
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mastermartini.data.model.BusinessType
import com.example.mastermartini.data.model.Lesson
import com.example.mastermartini.data.model.Product
import androidx.compose.runtime.toMutableStateList
import com.example.mastermartini.data.remote.LeccionRequest
import com.example.mastermartini.data.remote.RecetaDto
import com.example.mastermartini.data.repository.BackendRepository
import com.example.mastermartini.ui.theme.BakeryWarmBackground
import com.example.mastermartini.ui.theme.MartiniGold
import com.example.mastermartini.ui.theme.MartiniGreen
import com.example.mastermartini.ui.theme.MartiniGreenDark
import com.example.mastermartini.ui.theme.TextSecondary
import com.example.mastermartini.util.extractThumbnailJpeg
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private sealed class Publicacion {
    object Libre : Publicacion()
    data class Subiendo(val paso: String, val avance: Float?) : Publicacion()
    /** La lección ya existe y solo falta el video: se puede reintentar o descartar la lección. */
    data class VideoFallo(val leccionId: Long, val mensaje: String) : Publicacion()
}

/** Crea una lección completa: datos, receta y video del teléfono (con miniatura sacada del propio video). */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NuevaLeccionScreen(
    backend: BackendRepository,
    products: List<Product>,
    categoriasExistentes: List<String>,
    onBack: () -> Unit,
    onPublished: () -> Unit,
    editar: Lesson? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var titulo by remember { mutableStateOf(editar?.title.orEmpty()) }
    var descripcion by remember { mutableStateOf(editar?.description.orEmpty()) }
    var categoria by remember { mutableStateOf(editar?.category.orEmpty()) }
    var chef by remember { mutableStateOf(editar?.chefName.orEmpty()) }
    var dificultad by remember { mutableStateOf(editar?.difficulty ?: "Básico") }
    val paraQuien = remember { mutableStateListOf<BusinessType>().apply { addAll(editar?.recommendedFor.orEmpty()) } }
    val insumos = remember { mutableStateListOf<Long>().apply { addAll(editar?.productsUsed.orEmpty().mapNotNull { it.backendId }) } }
    val ingredientes = remember { (editar?.recipe?.ingredients.orEmpty() + "").toMutableStateList() }
    val pasos = remember { (editar?.recipe?.steps.orEmpty() + "").toMutableStateList() }
    var video by remember { mutableStateOf<Uri?>(null) }
    var estado by remember { mutableStateOf<Publicacion>(Publicacion.Libre) }
    var error by remember { mutableStateOf<String?>(null) }

    // GetContent usa el selector del sistema: no pide permisos de almacenamiento
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { if (it != null) video = it }

    suspend fun subir(leccionId: Long, uri: Uri) {
        estado = Publicacion.Subiendo("Preparando miniatura…", null)
        val mini = withContext(Dispatchers.IO) { extractThumbnailJpeg(context, uri) }
        estado = Publicacion.Subiendo("Subiendo video…", 0f)
        backend.uploadVideo(leccionId, uri, mini) { estado = Publicacion.Subiendo("Subiendo video…", it) }
            .onSuccess { onPublished() }
            .onFailure { estado = Publicacion.VideoFallo(leccionId, it.message ?: "No se pudo subir el video.") }
    }

    fun publicar() {
        val uri = video
        error = FormValidators.lesson(titulo, descripcion, categoria, chef, paraQuien.isNotEmpty(), uri != null || editar != null)
        if (error == null && editar != null) {
            // El backend exige receta completa: se revisa antes para no guardar la lección a medias
            val hayIngredientes = ingredientes.any { it.isNotBlank() }
            val hayPasos = pasos.any { it.isNotBlank() }
            if ((editar.hasRecipe || hayIngredientes || hayPasos) && !(hayIngredientes && hayPasos)) error = "La receta necesita al menos un ingrediente y un paso."
        }
        if (error != null) return
        scope.launch {
            estado = Publicacion.Subiendo("Creando lección…", null)
            val lineas = { t: List<String> -> t.map { it.trim() }.filter { it.isNotEmpty() } }
            val receta = RecetaDto(lineas(ingredientes), lineas(pasos)).takeIf { lineas(ingredientes + pasos).isNotEmpty() }
            val req = LeccionRequest(
                titulo.trim(), descripcion.trim(), categoria.trim(), chef.trim(), dificultad,
                paraQuien.map { it.name }, insumos.toList()
            )
            val id = editar?.backendId
            if (id != null) {
                estado = Publicacion.Subiendo("Guardando…", null)
                backend.updateLesson(id, req, receta)
                    .onSuccess { onPublished() }
                    .onFailure { error = it.message; estado = Publicacion.Libre }
            } else if (uri != null) backend.createLesson(req, receta)
                .onSuccess { nueva -> subir(nueva, uri) }
                .onFailure { error = it.message; estado = Publicacion.Libre }
        }
    }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text(if (editar != null) "Editar lección" else "Nueva lección", color = Color.White, fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(onClick = onBack, enabled = estado !is Publicacion.Subiendo) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = Color.White)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MartiniGreen)
        )
    }) { padding ->
        val bloqueado = estado !is Publicacion.Libre
        Column(
            Modifier.fillMaxSize().padding(padding).background(BakeryWarmBackground).verticalScroll(rememberScrollState()).imePadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(titulo, { titulo = it }, label = { Text("Título") }, enabled = !bloqueado, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(descripcion, { descripcion = it }, label = { Text("Descripción de la técnica") }, enabled = !bloqueado, minLines = 3, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(categoria, { categoria = it }, label = { Text("Categoría") }, enabled = !bloqueado, singleLine = true, modifier = Modifier.fillMaxWidth())
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                categoriasExistentes.forEach { c -> FilterChip(selected = categoria == c, onClick = { categoria = c }, label = { Text(c) }, enabled = !bloqueado) }
            }
            OutlinedTextField(chef, { chef = it }, label = { Text("Chef") }, enabled = !bloqueado, singleLine = true, modifier = Modifier.fillMaxWidth())

            Text("Dificultad", fontWeight = FontWeight.Bold, color = MartiniGreenDark)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Básico", "Intermedio", "Avanzado").forEach { d -> FilterChip(selected = dificultad == d, onClick = { dificultad = d }, label = { Text(d) }, enabled = !bloqueado) }
            }
            Text("Para quién es", fontWeight = FontWeight.Bold, color = MartiniGreenDark)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BusinessType.entries.forEach { b ->
                    FilterChip(
                        selected = b in paraQuien, enabled = !bloqueado,
                        onClick = { if (b in paraQuien) paraQuien.remove(b) else paraQuien.add(b) },
                        label = { Text(b.displayName) }
                    )
                }
            }
            Text("Insumos que usa", fontWeight = FontWeight.Bold, color = MartiniGreenDark)
            products.forEach { p ->
                val id = p.backendId ?: return@forEach
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = id in insumos, enabled = !bloqueado, onCheckedChange = { if (it) insumos.add(id) else insumos.remove(id) })
                    Text(p.name, fontSize = 14.sp)
                }
            }
            ListaAutomatica("Ingredientes", "Ingrediente", ingredientes, !bloqueado)
            ListaAutomatica("Preparación", "Paso", pasos, !bloqueado)

            if (editar == null) {
            OutlinedButton(onClick = { picker.launch("video/*") }, enabled = !bloqueado, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Text(if (video == null) "Elegir video" else "Video elegido")
            }
            Text("Solo MP4.", fontSize = 12.sp, color = TextSecondary)
            }

            error?.let { Text(it, color = Color(0xFFB3261E)) }

            when (val e = estado) {
                is Publicacion.Libre -> Button(
                    onClick = ::publicar,
                    colors = ButtonDefaults.buttonColors(containerColor = MartiniGold, contentColor = MartiniGreenDark),
                    modifier = Modifier.fillMaxWidth().height(56.dp)
                ) { Text(if (editar != null) "Guardar cambios" else "Publicar lección", fontWeight = FontWeight.ExtraBold) }
                is Publicacion.Subiendo -> Column {
                    Text(e.paso, fontWeight = FontWeight.Bold, color = MartiniGreenDark)
                    Spacer(Modifier.height(6.dp))
                    if (e.avance == null) LinearProgressIndicator(Modifier.fillMaxWidth())
                    else LinearProgressIndicator(progress = { e.avance }, modifier = Modifier.fillMaxWidth())
                    Text("No cierres la app mientras sube.", fontSize = 12.sp, color = TextSecondary)
                }
                is Publicacion.VideoFallo -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("La lección se creó, pero el video no subió: ${e.mensaje}", color = Color(0xFFB3261E))
                    Button(onClick = { video?.let { u -> scope.launch { subir(e.leccionId, u) } } }, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Reintentar subida") }
                    TextButton(onClick = {
                        scope.launch { backend.discardLesson(e.leccionId); estado = Publicacion.Libre }
                    }, modifier = Modifier.fillMaxWidth()) { Text("Descartar la lección") }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** Una fila por elemento: al escribir en la última aparece la siguiente, y Enter salta a ella. */
@Composable
private fun ListaAutomatica(titulo: String, item: String, filas: SnapshotStateList<String>, enabled: Boolean) {
    Text(titulo, fontWeight = FontWeight.Bold, color = MartiniGreenDark)
    filas.forEachIndexed { i, texto ->
        OutlinedTextField(
            value = texto,
            onValueChange = {
                filas[i] = it
                if (i == filas.lastIndex && it.isNotBlank()) filas.add("")
            },
            label = { Text("$item ${i + 1}") },
            singleLine = true,
            enabled = enabled,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
            trailingIcon = if (i == filas.lastIndex) null else {
                {
                    IconButton(onClick = { filas.removeAt(i) }, enabled = enabled, modifier = Modifier.focusProperties { canFocus = false }) {
                        Icon(Icons.Default.Close, contentDescription = "Quitar ${item.lowercase()} ${i + 1}")
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}
