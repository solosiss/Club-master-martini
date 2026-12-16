package com.example.mastermartini.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mastermartini.data.model.Product
import com.example.mastermartini.data.remote.PedidoDto
import com.example.mastermartini.data.repository.BackendRepository
import com.example.mastermartini.ui.components.BrandHeader
import com.example.mastermartini.ui.components.ProductImage
import com.example.mastermartini.ui.components.StatusBarScrim
import com.example.mastermartini.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

private val PASOS = listOf("PENDIENTE" to "Recibido", "APROBADO" to "En preparación", "DESPACHADO" to "En tránsito", "ENTREGADO" to "Entregado")
private val Rojo = Color(0xFFB3261E)

private fun nombreEstado(estado: String) = when (estado) {
    "RECHAZADO" -> "Rechazado"
    "CANCELADO" -> "Cancelado"
    else -> PASOS.firstOrNull { it.first == estado }?.second ?: estado
}

/** "2026-12-16T21:05:09.123Z" (UTC, como lo manda el backend) → "16-12-2026 18:05" en hora de Chile. */
internal fun fechaChile(iso: String): String = runCatching {
    val entrada = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
    SimpleDateFormat("dd-MM-yyyy HH:mm", Locale.US).apply { timeZone = TimeZone.getTimeZone("America/Santiago") }
        .format(entrada.parse(iso.take(19))!!)
}.getOrDefault(iso)

@Composable
fun MisPedidosScreen(backend: BackendRepository, catalogo: List<Product>, onBack: () -> Unit) {
    var pedidos by remember { mutableStateOf<List<PedidoDto>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var intento by remember { mutableIntStateOf(0) }
    var abiertoId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(intento) {
        error = null
        backend.api.call { backend.api.pedidos.listarPedidos() }
            .onSuccess { lista -> pedidos = lista.sortedByDescending { it.id } }
            .onFailure { error = it.message }
    }

    val abierto = pedidos?.firstOrNull { it.id == abiertoId }
    BackHandler(enabled = abierto != null) { abiertoId = null }

    Box(Modifier.fillMaxSize().background(BakeryWarmBackground)) {
        Column(Modifier.fillMaxSize()) {
            BrandHeader(
                title = abierto?.let { "Pedido #${it.id}" } ?: "Mis pedidos",
                onBack = { if (abierto != null) abiertoId = null else onBack() }
            )
            val lista = pedidos
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when {
                    error != null -> {
                        Text(error.orEmpty(), color = Rojo)
                        Button(onClick = { intento++ }, colors = ButtonDefaults.buttonColors(containerColor = MartiniGreen)) { Text("Reintentar") }
                    }
                    lista == null -> CircularProgressIndicator(color = MartiniGreen, modifier = Modifier.align(Alignment.CenterHorizontally))
                    lista.isEmpty() -> Text("Todavía no has pedido muestras.", color = TextSecondary)
                    abierto != null -> Detalle(abierto, catalogo)
                    else -> lista.forEach { p -> Resumen(p) { abiertoId = p.id } }
                }
            }
        }
        StatusBarScrim(Modifier.align(Alignment.TopStart))
    }
}

@Composable
private fun Tarjeta(modifier: Modifier = Modifier, contenido: @Composable () -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) { Column(Modifier.padding(16.dp)) { contenido() } }
}

@Composable
private fun Resumen(p: PedidoDto, onClick: () -> Unit) {
    Tarjeta(Modifier.clip(RoundedCornerShape(12.dp)).clickable { onClick() }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Pedido #${p.id}", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MartiniGreenDark, modifier = Modifier.weight(1f))
            Text(nombreEstado(p.estado), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = if (p.estado in setOf("RECHAZADO", "CANCELADO")) Rojo else MartiniGreen)
        }
        Text(fechaChile(p.creadoEn), fontSize = 12.sp, color = TextSecondary, modifier = Modifier.padding(top = 4.dp, bottom = 8.dp))
        p.items.forEach { Text("• ${it.insumoNombre} × ${it.cantidad}", fontSize = 14.sp, color = TextPrimary) }
        Text("Ver detalle", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MartiniGreen, modifier = Modifier.padding(top = 10.dp))
    }
}

@Composable
private fun Detalle(p: PedidoDto, catalogo: List<Product>) {
    Tarjeta {
        Text("Seguimiento", fontWeight = FontWeight.Bold, color = MartiniGreenDark)
        Spacer(Modifier.height(12.dp))
        val actual = PASOS.indexOfFirst { it.first == p.estado }
        if (actual < 0) {
            Text("Este pedido fue ${nombreEstado(p.estado).lowercase()}.", color = Rojo, fontWeight = FontWeight.Medium)
        } else PASOS.forEachIndexed { i, (_, nombre) ->
            val hecho = i <= actual
            Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(28.dp).background(if (hecho) MartiniGreen else OutlineNeutral, CircleShape), contentAlignment = Alignment.Center) {
                    if (hecho) Icon(Icons.Default.Check, contentDescription = "Completado", tint = Color.White, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(12.dp))
                Text(nombre, color = if (hecho) TextPrimary else TextSecondary, fontWeight = if (i == actual) FontWeight.Bold else FontWeight.Normal)
            }
        }
    }
    Tarjeta {
        val unidades = p.items.sumOf { it.cantidad }
        Text("Productos ($unidades ${if (unidades == 1) "muestra" else "muestras"})", fontWeight = FontWeight.Bold, color = MartiniGreenDark)
        p.items.forEach { item ->
            Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                val producto = catalogo.firstOrNull { it.backendId == item.insumoId }
                    ?: Product(id = "", name = item.insumoNombre, description = "")
                ProductImage(producto, Modifier.size(64.dp).clip(RoundedCornerShape(8.dp)).background(BakerySurface))
                Spacer(Modifier.width(12.dp))
                Text(item.insumoNombre, color = TextPrimary, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                Text("× ${item.cantidad}", color = TextPrimary, fontWeight = FontWeight.Bold)
            }
        }
    }
    Tarjeta {
        Text("Envío", fontWeight = FontWeight.Bold, color = MartiniGreenDark)
        Dato("Dirección", p.direccionEnvio)
        if (p.notas.isNotBlank()) Dato("Notas", p.notas)
        Dato("Pedido el", fechaChile(p.creadoEn))
        if (p.actualizadoEn != p.creadoEn) Dato("Última actualización", fechaChile(p.actualizadoEn))
    }
}

@Composable
private fun Dato(titulo: String, valor: String) {
    Text(titulo, fontSize = 12.sp, color = TextSecondary, modifier = Modifier.padding(top = 10.dp))
    Text(valor, fontSize = 15.sp, color = TextPrimary)
}
