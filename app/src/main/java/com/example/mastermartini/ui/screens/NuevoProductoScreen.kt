package com.example.mastermartini.ui.screens

import android.widget.Toast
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

    fun guardar() {
        error = FormValidators.product(nombre, descripcion, existingNames - setOfNotNull(editar?.name))
        if (error != null) return
        scope.launch {
            guardando = true
            val id = editar?.backendId
            (if (id != null) backend.updateProduct(id, nombre, descripcion) else backend.createProduct(nombre, descripcion))
                .onSuccess {
                    Toast.makeText(context, if (editar != null) "Cambios guardados" else "Producto creado", Toast.LENGTH_SHORT).show()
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
