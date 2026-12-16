package com.example.mastermartini.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mastermartini.data.model.Lesson
import com.example.mastermartini.data.model.Product
import com.example.mastermartini.data.repository.AdminOrder
import com.example.mastermartini.data.repository.BackendRepository
import com.example.mastermartini.ui.theme.BakeryWarmBackground
import com.example.mastermartini.ui.theme.BakerySurface
import com.example.mastermartini.ui.theme.MartiniGold
import com.example.mastermartini.ui.theme.MartiniGreen
import com.example.mastermartini.ui.theme.MartiniGreenDark
import com.example.mastermartini.ui.theme.TextPrimary
import com.example.mastermartini.ui.theme.TextSecondary
import kotlinx.coroutines.launch

/** Panel de Master Martini: todos los pedidos (con sus estados) y las lecciones (con «Nueva lección»). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScreen(
    backend: BackendRepository,
    lessons: List<Lesson>,
    products: List<Product>,
    tab: Int,
    onTabChange: (Int) -> Unit,
    onNewLesson: () -> Unit,
    onNewProduct: () -> Unit,
    onLessonsChanged: () -> Unit,
    onProductsChanged: () -> Unit,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var orders by remember { mutableStateOf<List<AdminOrder>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var lessonToDelete by remember { mutableStateOf<Lesson?>(null) }
    var productToDelete by remember { mutableStateOf<Product?>(null) }
    var detalleId by remember { mutableStateOf<Long?>(null) }

    suspend fun reload() {
        loading = true
        backend.loadAllOrders().onSuccess { orders = it; error = null }.onFailure { error = it.message }
        loading = false
    }
    LaunchedEffect(Unit) { reload() }

    fun act(id: Long, estado: String) {
        scope.launch {
            backend.changeOrder(id, estado).onFailure {
                Toast.makeText(context, it.message ?: "No se pudo cambiar el pedido", Toast.LENGTH_LONG).show()
            }
            reload()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Master Martini · Administración", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Color.White) },
                actions = {
                    if (tab == 0) IconButton(onClick = { scope.launch { reload() } }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Actualizar pedidos", tint = Color.White)
                    }
                    IconButton(onClick = onLogout) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Cerrar sesión", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MartiniGreen)
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(selected = tab == 0, onClick = { onTabChange(0) }, icon = { Icon(Icons.Default.Inventory2, null) }, label = { Text("Pedidos") })
                NavigationBarItem(selected = tab == 1, onClick = { onTabChange(1) }, icon = { Icon(Icons.Default.PlayCircle, null) }, label = { Text("Lecciones") })
                NavigationBarItem(selected = tab == 2, onClick = { onTabChange(2) }, icon = { Icon(Icons.Default.Category, null) }, label = { Text("Productos") })
            }
        }
    ) { padding ->
        orders.find { it.pedido.id == detalleId }?.let { o ->
            OrderDetail(o, onDismiss = { detalleId = null }) { estado -> detalleId = null; act(o.pedido.id, estado) }
        }
        productToDelete?.let { p ->
            AlertDialog(
                onDismissRequest = { productToDelete = null },
                title = { Text("¿Eliminar este producto?") },
                text = { Text("«${p.name}» deja de mostrarse en el catálogo y en las lecciones que lo usan.") },
                confirmButton = {
                    TextButton(onClick = {
                        productToDelete = null
                        val id = p.backendId ?: return@TextButton
                        scope.launch {
                            backend.deleteProduct(id)
                                .onSuccess {
                                    Toast.makeText(context, "Producto eliminado", Toast.LENGTH_SHORT).show()
                                    onProductsChanged()
                                }
                                .onFailure {
                                    Toast.makeText(context, it.message ?: "No se pudo eliminar el producto", Toast.LENGTH_LONG).show()
                                }
                        }
                    }) { Text("Eliminar", color = Color(0xFFB3261E), fontWeight = FontWeight.Bold) }
                },
                dismissButton = { TextButton(onClick = { productToDelete = null }) { Text("Cancelar") } }
            )
        }
        lessonToDelete?.let { l ->
            AlertDialog(
                onDismissRequest = { lessonToDelete = null },
                title = { Text("¿Eliminar esta lección?") },
                text = { Text("«${l.title}» se borra con su receta y el progreso de los usuarios. No se puede deshacer.") },
                confirmButton = {
                    TextButton(onClick = {
                        lessonToDelete = null
                        val id = l.backendId ?: return@TextButton
                        scope.launch {
                            backend.deleteLesson(id, l.hasVideo)
                                .onSuccess {
                                    Toast.makeText(context, "Lección eliminada", Toast.LENGTH_SHORT).show()
                                    onLessonsChanged()
                                }
                                .onFailure {
                                    Toast.makeText(context, it.message ?: "No se pudo eliminar la lección", Toast.LENGTH_LONG).show()
                                }
                        }
                    }) { Text("Eliminar", color = Color(0xFFB3261E), fontWeight = FontWeight.Bold) }
                },
                dismissButton = { TextButton(onClick = { lessonToDelete = null }) { Text("Cancelar") } }
            )
        }
        Column(Modifier.fillMaxSize().padding(padding).background(BakeryWarmBackground)) {
            if (tab == 0) {
                if (error != null) Text(error!!, color = Color(0xFFB3261E), modifier = Modifier.padding(16.dp))
                else if (!loading && orders.isEmpty()) Text("Todavía no hay pedidos.", color = TextSecondary, modifier = Modifier.padding(16.dp))
                LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(orders, key = { it.pedido.id }) { o -> OrderCard(o) { detalleId = o.pedido.id } }
                }
            } else if (tab == 1) {
                Button(
                    onClick = onNewLesson,
                    colors = ButtonDefaults.buttonColors(containerColor = MartiniGold, contentColor = MartiniGreenDark),
                    modifier = Modifier.fillMaxWidth().padding(16.dp).height(56.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Text("  Nueva lección", fontWeight = FontWeight.ExtraBold)
                }
                LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(lessons, key = { it.id }) { l ->
                        Card(colors = CardDefaults.cardColors(containerColor = BakerySurface), modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(start = 12.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(l.title, fontWeight = FontWeight.Bold, color = TextPrimary)
                                    val video = if (l.hasVideo) "Con video ${l.durationFormatted}".trim() else "Sin video"
                                    Text(video + " · " + (if (l.hasRecipe) "con receta" else "sin receta"), fontSize = 12.sp, color = TextSecondary)
                                }
                                IconButton(onClick = { lessonToDelete = l }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Eliminar lección ${l.title}", tint = Color(0xFFB3261E))
                                }
                            }
                        }
                    }
                }
            } else {
                Button(
                    onClick = onNewProduct,
                    colors = ButtonDefaults.buttonColors(containerColor = MartiniGold, contentColor = MartiniGreenDark),
                    modifier = Modifier.fillMaxWidth().padding(16.dp).height(56.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Text("  Nuevo producto", fontWeight = FontWeight.ExtraBold)
                }
                LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(products, key = { it.id }) { p ->
                        Card(colors = CardDefaults.cardColors(containerColor = BakerySurface), modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(start = 12.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(p.name, fontWeight = FontWeight.Bold, color = TextPrimary)
                                    Text(p.description, fontSize = 12.sp, color = TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                                IconButton(onClick = { productToDelete = p }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Eliminar producto ${p.name}", tint = Color(0xFFB3261E))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun estadoLegible(estado: String) = when (estado) {
    "PENDIENTE" -> "Pendiente"
    "APROBADO" -> "En preparación"
    "RECHAZADO" -> "Rechazado"
    "DESPACHADO" -> "En tránsito"
    "ENTREGADO" -> "Entregado"
    "CANCELADO" -> "Cancelado"
    else -> estado
}

@Composable
private fun OrderCard(order: AdminOrder, onClick: () -> Unit) {
    val p = order.pedido
    Card(onClick = onClick, colors = CardDefaults.cardColors(containerColor = BakerySurface), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Pedido #${p.id} · ${order.negocio}", fontWeight = FontWeight.Bold, color = MartiniGreenDark, modifier = Modifier.weight(1f))
                Text(estadoLegible(p.estado), fontWeight = FontWeight.Bold, color = MartiniGreen)
            }
            Text(p.creadoEn.take(10) + " · " + p.direccionEnvio, fontSize = 12.sp, color = TextSecondary)
            Spacer(Modifier.height(6.dp))
            p.items.forEach { Text("• ${it.insumoNombre} × ${it.cantidad}", color = TextPrimary, fontSize = 14.sp) }
            Text("Ver detalle", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MartiniGreen, modifier = Modifier.padding(top = 10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OrderDetail(order: AdminOrder, onDismiss: () -> Unit, act: (String) -> Unit) {
    val p = order.pedido
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = BakerySurface) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 28.dp)) {
            Text("Pedido #${p.id}", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = MartiniGreenDark)
            Text(estadoLegible(p.estado) + " · " + p.creadoEn.take(10), color = TextSecondary)

            @Composable fun seccion(titulo: String) =
                Text(titulo, fontWeight = FontWeight.Bold, color = MartiniGreenDark, modifier = Modifier.padding(top = 18.dp, bottom = 4.dp))
            @Composable fun dato(nombre: String, valor: String) {
                if (valor.isNotBlank()) Text("$nombre: $valor", color = TextPrimary, fontSize = 14.sp)
            }

            seccion("Muestras solicitadas")
            p.items.forEach { Text("• ${it.insumoNombre} × ${it.cantidad}", color = TextPrimary, fontSize = 14.sp) }
            seccion("Envío")
            dato("Dirección", p.direccionEnvio)
            dato("Notas", p.notas)
            seccion("Negocio")
            dato("Nombre", order.negocio)
            order.datos?.let { n ->
                dato("RUT", n.rut)
                dato("Rubro", com.example.mastermartini.data.model.BusinessType.entries.find { it.name == n.rubro }?.displayName ?: n.rubro)
                dato("Dirección", n.direccion)
                dato("Teléfono", n.telefono)
                dato("Empleados", n.numEmpleados.toString())
                dato("Verificado", if (n.verificado) "Sí" else "No")
            }

            val estados = listOf("PENDIENTE", "APROBADO", "DESPACHADO", "ENTREGADO")
            if (p.estado in estados) {
                seccion("Cambiar estado")
                estados.forEach { e ->
                    val boton = Modifier.fillMaxWidth().padding(top = 8.dp).height(52.dp)
                    if (e == p.estado) Button(onClick = onDismiss, colors = ButtonDefaults.buttonColors(containerColor = MartiniGreen), modifier = boton) { Text(estadoLegible(e)) }
                    else OutlinedButton(onClick = { act(e) }, modifier = boton) { Text(estadoLegible(e)) }
                }
            }
        }
    }
}
