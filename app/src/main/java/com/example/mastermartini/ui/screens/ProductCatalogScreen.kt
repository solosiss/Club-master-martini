package com.example.mastermartini.ui.screens

import androidx.compose.material3.MaterialTheme
import androidx.compose.material.icons.automirrored.filled.Chat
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.imePadding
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
    quantities: Map<String, Int>,
    onQuantities: (Map<String, Int>) -> Unit,
    onRequestSamples: (List<Pair<Product, Int>>, notes: String, onDone: () -> Unit) -> Unit,
    onNavigateBack: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val startVoice = rememberVoiceSearch { searchQuery = it }
    var showDialog by remember { mutableStateOf(false) }
    var notes by remember { mutableStateOf("") }

    val filtered = products.filter {
        searchQuery.isBlank() ||
            it.name.contains(searchQuery, ignoreCase = true) ||
            it.description.contains(searchQuery, ignoreCase = true)
    }
    val selected = products.filter { (quantities[it.id] ?: 0) > 0 }
    val totalUnits = quantities.values.sum()

    if (showDialog && selected.isNotEmpty()) {
        Carrito(user, selected, quantities, onQuantities, notes, { notes = it },
            onContinuar = {
                onRequestSamples(selected.map { it to (quantities[it.id] ?: 1) }, notes) {
                    onQuantities(emptyMap())
                    notes = ""
                    showDialog = false
                }
            },
            onVolver = { showDialog = false }
        )
        return
    }

    Box(modifier = Modifier.fillMaxSize().background(BakeryWarmBackground)) {
        Column(Modifier.fillMaxSize()) {
        BrandHeader(title = "Catálogo de insumos", onBack = onNavigateBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = if (selected.isEmpty()) 24.dp else 120.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                // Los topes los aplica el servicio de pedidos; si cambian allá, se cambia este texto.
                Text(
                    "La primera unidad es gratis. Hasta 10 muestras por producto y un máximo de 30 al mes.",
                    fontSize = 14.sp, lineHeight = 20.sp, color = MartiniGreen, fontWeight = FontWeight.Medium,
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp)
                        .background(MartiniGreen.copy(alpha = 0.08f), RoundedCornerShape(10.dp)).padding(12.dp)
                )
            }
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
            item {
                        val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
                        val context = androidx.compose.ui.platform.LocalContext.current
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(role = Role.Button) {
                                    // El número es el que publica mastermartini.cl
                                    try {
                                        uriHandler.openUri("https://wa.me/56944570770?text=" + android.net.Uri.encode("Hola Master Martini, me gustaron sus productos y quiero hacer un pedido."))
                                    } catch (e: Exception) {
                                        android.widget.Toast.makeText(context, "No se pudo abrir WhatsApp.", android.widget.Toast.LENGTH_LONG).show()
                                    }
                                },
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF0B6E4F))
                        ) {
                            Row(
                                modifier = Modifier.padding(20.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "¿Te gustaron nuestros productos?",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "Pide ahora a Master Martini por WhatsApp.",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = Color.White
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Image(
                                    androidx.compose.ui.res.painterResource(com.example.mastermartini.R.drawable.ic_whatsapp), contentDescription = null,
                                    modifier = Modifier.size(48.dp).background(Color.White, androidx.compose.foundation.shape.CircleShape).padding(8.dp)
                                )
                            }
                        }
            }
            items(filtered, key = { it.id }) { product ->
                ProductRow(product, quantities[product.id] ?: 0) { n ->
                    onQuantities(quantities + (product.id to n.coerceIn(0, MAX_SAMPLES_PER_PRODUCT)))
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
                Text("Ver carrito ($totalUnits)", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
        StatusBarScrim(Modifier.align(Alignment.TopStart))
    }

}

@Composable
private fun Carrito(
    user: User,
    selected: List<Product>,
    quantities: Map<String, Int>,
    onQuantities: (Map<String, Int>) -> Unit,
    notes: String,
    onNotes: (String) -> Unit,
    onContinuar: () -> Unit,
    onVolver: () -> Unit
) {
    androidx.activity.compose.BackHandler(onBack = onVolver)
    Box(Modifier.fillMaxSize().background(BakeryWarmBackground)) {
        Column(Modifier.fillMaxSize().imePadding()) {
            BrandHeader(title = "Tu carrito", onBack = onVolver)
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "Tu primera muestra es gratis (1 unidad).",
                    fontSize = 14.sp, color = MartiniGreen, fontWeight = FontWeight.Medium,
                    modifier = Modifier.fillMaxWidth()
                        .background(MartiniGreen.copy(alpha = 0.08f), RoundedCornerShape(10.dp)).padding(12.dp)
                )
                selected.forEach { p ->
                    val n = quantities[p.id] ?: 0
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, OutlineNeutral)
                    ) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            com.example.mastermartini.ui.components.ProductImage(p, Modifier.size(72.dp).clip(RoundedCornerShape(8.dp)).background(Color.White))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(p.name, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { onQuantities(quantities + (p.id to n - 1)) }, enabled = n > 1) {
                                        Icon(Icons.Default.Remove, contentDescription = "Quitar una muestra de ${p.name}")
                                    }
                                    Text("$n", fontWeight = FontWeight.Bold)
                                    IconButton(onClick = { onQuantities(quantities + (p.id to n + 1)) }, enabled = n < MAX_SAMPLES_PER_PRODUCT) {
                                        Icon(Icons.Default.Add, contentDescription = "Agregar una muestra de ${p.name}")
                                    }
                                    Spacer(Modifier.weight(1f))
                                    TextButton(onClick = { onQuantities(quantities - p.id) }) { Text("Eliminar", color = Color(0xFFB3261E)) }
                                }
                            }
                        }
                    }
                }
                Text("Despacho a: ${user.businessName} (${user.address})", fontSize = 13.sp, color = TextSecondary)
                OutlinedTextField(
                    value = notes,
                    onValueChange = onNotes,
                    label = { Text("Notas:") },
                    minLines = 3,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Button(
                onClick = onContinuar,
                colors = ButtonDefaults.buttonColors(containerColor = MartiniGreen),
                modifier = Modifier.navigationBarsPadding().padding(16.dp).fillMaxWidth().height(56.dp)
            ) { Text("Continuar", fontSize = 16.sp, fontWeight = FontWeight.Bold) }
        }
        StatusBarScrim(Modifier.align(Alignment.TopStart))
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
            com.example.mastermartini.ui.components.ProductImage(product, Modifier.size(88.dp).clip(RoundedCornerShape(8.dp)).background(Color.White))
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
