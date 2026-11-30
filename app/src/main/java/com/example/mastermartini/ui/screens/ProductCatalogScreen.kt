package com.example.mastermartini.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.ui.text.style.TextAlign
import com.example.mastermartini.util.MAX_SAMPLES_PER_PRODUCT
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.mastermartini.data.model.Product
import com.example.mastermartini.data.model.User
import com.example.mastermartini.ui.components.BrandHeader
import com.example.mastermartini.ui.components.StatusBarScrim
import com.example.mastermartini.ui.components.rememberVoiceSearch
import com.example.mastermartini.ui.theme.BakeryWarmBackground
import com.example.mastermartini.ui.theme.MartiniGreen
import com.example.mastermartini.ui.theme.OutlineNeutral
import com.example.mastermartini.ui.theme.SuccessGreen
import com.example.mastermartini.ui.theme.TextPrimary
import com.example.mastermartini.ui.theme.TextSecondary
import com.example.mastermartini.util.sampleButtonLabel

@Composable
fun ProductCatalogScreen(
    user: User,
    products: List<Product>,
    onRequestSample: (Product, quantity: Int, notes: String) -> Unit,
    onNavigateBack: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val startVoice = rememberVoiceSearch { searchQuery = it }
    var quantities by remember { mutableStateOf(mapOf<String, Int>()) }
    var showDialog by remember { mutableStateOf(false) }
    var successMessage by remember { mutableStateOf<String?>(null) }

    val filtered = products.filter {
        searchQuery.isBlank() ||
            it.name.contains(searchQuery, ignoreCase = true) ||
            it.description.contains(searchQuery, ignoreCase = true)
    }
    val selected = products.filter { (quantities[it.id] ?: 0) > 0 }
    val totalUnits = quantities.values.sum()

    Box(modifier = Modifier.fillMaxSize().background(BakeryWarmBackground)) {
        Column(Modifier.fillMaxSize()) {
        BrandHeader(title = "Catálogo de insumos", onBack = onNavigateBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = if (selected.isEmpty()) 24.dp else 120.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Buscar insumos", fontSize = 14.sp) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = MartiniGreen) },
                        trailingIcon = {
                            IconButton(onClick = startVoice, modifier = Modifier.size(56.dp)) {
                                Icon(Icons.Default.Mic, contentDescription = "Buscar por voz", tint = MartiniGreen)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 4.dp),
                        shape = RoundedCornerShape(10.dp),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedBorderColor = MartiniGreen,
                            unfocusedBorderColor = OutlineNeutral
                        )
                    )
            }
            items(filtered, key = { it.id }) { product ->
                ProductRow(product, quantities[product.id] ?: 0) { n ->
                    quantities = quantities + (product.id to n.coerceIn(0, MAX_SAMPLES_PER_PRODUCT))
                }
            }
        }
        }

        if (selected.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 16.dp)
                    .fillMaxWidth()
                    .shadow(8.dp, RoundedCornerShape(28.dp))
                    .clip(RoundedCornerShape(28.dp))
                    .background(MartiniGreen)
                    .clickable(role = Role.Button) { showDialog = true }
                    .padding(vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(sampleButtonLabel(totalUnits), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
        StatusBarScrim(Modifier.align(Alignment.TopStart))
    }

    if (showDialog) {
        var notes by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(sampleButtonLabel(totalUnits), fontWeight = FontWeight.Bold, color = MartiniGreen) },
            text = {
                Column {
                    selected.forEach { Text("• ${it.name} ×${quantities[it.id]}", fontWeight = FontWeight.Medium, fontSize = 14.sp) }
                    Spacer(Modifier.height(8.dp))
                    Text("Despacho a: ${user.businessName} (${user.address})", fontSize = 12.sp, color = TextSecondary)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        placeholder = { Text("Notas para el asesor técnico…", fontSize = 12.sp) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        selected.forEach { onRequestSample(it, quantities[it.id] ?: 1, notes) }
                        successMessage = "Solicitud enviada a Master Martini Chile (${totalUnits} ${if (totalUnits == 1) "muestra" else "muestras"})."
                        quantities = emptyMap()
                        showDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MartiniGreen)
                ) { Text("Confirmar") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Cancelar") } }
        )
    }

    successMessage?.let { msg ->
        AlertDialog(
            onDismissRequest = { successMessage = null },
            title = { Text("Muestra registrada", color = SuccessGreen, fontWeight = FontWeight.Bold) },
            text = { Text(msg) },
            confirmButton = { Button(onClick = { successMessage = null }) { Text("OK") } }
        )
    }
}

@Composable
private fun ProductRow(product: Product, quantity: Int, onQuantity: (Int) -> Unit) {
    val selected = quantity > 0
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) MartiniGreen else OutlineNeutral),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(88.dp).clip(RoundedCornerShape(8.dp)).background(Color.White), contentAlignment = Alignment.Center) {
                if (product.imageUrl != null) {
                    AsyncImage(product.imageUrl, contentDescription = product.name, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                } else product.imageRes?.let {
                    Image(painterResource(it), contentDescription = product.name, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                } ?: Icon(Icons.Default.Inventory2, contentDescription = null, tint = MartiniGreen.copy(alpha = 0.35f), modifier = Modifier.size(40.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(product.name, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(product.description, fontSize = 12.sp, color = TextSecondary, lineHeight = 16.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onQuantity(quantity - 1) }, enabled = quantity > 0, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.Remove, contentDescription = "Quitar una muestra de ${product.name}", tint = if (quantity > 0) MartiniGreen else OutlineNeutral)
                    }
                    Text("$quantity", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary, modifier = Modifier.width(32.dp), textAlign = TextAlign.Center)
                    IconButton(onClick = { onQuantity(quantity + 1) }, enabled = quantity < MAX_SAMPLES_PER_PRODUCT, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.Add, contentDescription = "Agregar una muestra de ${product.name}", tint = if (quantity < MAX_SAMPLES_PER_PRODUCT) MartiniGreen else OutlineNeutral)
                    }
                }
            }
        }
    }
}
