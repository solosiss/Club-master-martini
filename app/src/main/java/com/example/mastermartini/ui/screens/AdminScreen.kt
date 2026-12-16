package com.example.mastermartini.ui.screens

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.mastermartini.R
import com.example.mastermartini.ui.components.BrandLogo
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.ui.graphics.vector.ImageVector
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
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Close
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedTextField
import com.example.mastermartini.data.remote.NegocioDto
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
    onEditLesson: (Lesson) -> Unit,
    onEditProduct: (Product) -> Unit,
    onLessonsChanged: () -> Unit,
    onProductsChanged: () -> Unit,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var orders by remember { mutableStateOf<List<AdminOrder>>(emptyList()) }
    var negocios by remember { mutableStateOf<List<NegocioDto>>(emptyList()) }
    var verificando by remember { mutableStateOf<Long?>(null) }
    var negocioARechazar by remember { mutableStateOf<NegocioDto?>(null) }
    var filtroNegocios by remember { mutableStateOf(0) }
    var filtroPedidos by remember { mutableStateOf(0) }
    var busqueda by remember { mutableStateOf("") }

    fun marcar(n: NegocioDto, verificar: Boolean) {
        verificando = n.id
        scope.launch {
            (if (verificar) backend.verifyBusiness(n.id) else backend.rejectBusiness(n.id))
                .onSuccess { v -> negocios = negocios.map { if (it.id == v.id) v else it } }
                .onFailure { Toast.makeText(context, it.message ?: "No se pudo guardar", Toast.LENGTH_LONG).show() }
            verificando = null
        }
    }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var lessonToDelete by remember { mutableStateOf<Lesson?>(null) }
    var productToDelete by remember { mutableStateOf<Product?>(null) }
    var detalleId by remember { mutableStateOf<Long?>(null) }

    suspend fun reload() {
        loading = true
        backend.loadAllOrders().onSuccess { orders = it; error = null }.onFailure { error = it.message }
        backend.loadBusinesses().onSuccess { negocios = it }.onFailure { error = it.message }
        loading = false
    }
    LaunchedEffect(Unit) { reload() }

    fun act(id: Long, estado: String) {
        scope.launch {
            (if (estado == "RECHAZADO") backend.rejectOrder(id) else backend.changeOrder(id, estado)).onFailure {
                Toast.makeText(context, it.message ?: "No se pudo cambiar el pedido", Toast.LENGTH_LONG).show()
            }
            reload()
        }
    }

    BackHandler(enabled = tab != -1) { onTabChange(-1) }

    Scaffold(
        topBar = {
            if (tab != -1) TopAppBar(
                navigationIcon = {
                    if (tab != -1) IconButton(onClick = { onTabChange(-1) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver al menú", tint = Color.White)
                    }
                },
                title = { Text(listOf("Pedidos", "Lecciones", "Productos", "Negocios").getOrElse(tab) { "Master Martini · Administración" }, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Color.White) },
                actions = {
                    if (tab == 0 || tab == 3) IconButton(onClick = { scope.launch { reload() } }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Actualizar", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MartiniGreen)
            )
        }
    ) { padding ->
        orders.find { it.pedido.id == detalleId }?.let { o ->
            OrderDetail(o, onDismiss = { detalleId = null }) { estado -> detalleId = null; act(o.pedido.id, estado) }
        }
        negocioARechazar?.let { n ->
            AlertDialog(
                onDismissRequest = { negocioARechazar = null },
                title = { Text("¿Rechazar este negocio?") },
                text = { Text("«${n.nombre}» no podrá pedir muestras. Puedes verificarlo después.") },
                confirmButton = {
                    TextButton(onClick = { negocioARechazar = null; marcar(n, verificar = false) }) {
                        Text("Rechazar", color = Color(0xFFB3261E), fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = { TextButton(onClick = { negocioARechazar = null }) { Text("Cancelar") } }
            )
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
        Column(Modifier.fillMaxSize().padding(bottom = padding.calculateBottomPadding(), top = if (tab == -1) 0.dp else padding.calculateTopPadding()).background(BakeryWarmBackground)) {
            if (tab == -1) {
                AdminMenu(orders, !loading && error == null, lessons.count { it.hasVideo }, products.size, negocios.count { !it.verificado && !it.rechazado }, onTabChange, { detalleId = it }, onLogout)
            } else if (tab == 0) {
                if (error != null) Text(error!!, color = Color(0xFFB3261E), modifier = Modifier.padding(16.dp))
                val grupos = listOf(
                    "Todos" to null,
                    "Pendientes" to setOf("PENDIENTE"),
                    "En preparación" to setOf("APROBADO"),
                    "En tránsito" to setOf("DESPACHADO"),
                    "Completados" to setOf("ENTREGADO"),
                    "Rechazados" to setOf("RECHAZADO", "CANCELADO")
                )
                fun de(estados: Set<String>?) = orders.filter { estados == null || it.pedido.estado in estados }
                Filtros(grupos.map { (nombre, estados) -> "$nombre (${de(estados).size})" }, filtroPedidos) { filtroPedidos = it }
                val visibles = de(grupos[filtroPedidos].second)
                if (!loading && error == null && visibles.isEmpty()) Text("No hay pedidos aquí.", color = TextSecondary, modifier = Modifier.padding(16.dp))
                LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(visibles, key = { it.pedido.id }) { o -> OrderCard(o) { detalleId = o.pedido.id } }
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
                                IconButton(onClick = { onEditLesson(l) }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Editar lección ${l.title}", tint = MartiniGreen)
                                }
                                IconButton(onClick = { lessonToDelete = l }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Eliminar lección ${l.title}", tint = Color(0xFFB3261E))
                                }
                            }
                        }
                    }
                }
            } else if (tab == 3) {
                if (error != null) Text(error!!, color = Color(0xFFB3261E), modifier = Modifier.padding(16.dp))
                val grupos = listOf(
                    "Sin verificar" to negocios.filter { !it.verificado && !it.rechazado },
                    "Verificados" to negocios.filter { it.verificado },
                    "Rechazados" to negocios.filter { it.rechazado }
                )
                Filtros(grupos.map { (nombre, lista) -> "$nombre (${lista.size})" }, filtroNegocios) { filtroNegocios = it }
                val visibles = grupos[filtroNegocios].second
                if (!loading && error == null && visibles.isEmpty()) Text("No hay negocios aquí.", color = TextSecondary, modifier = Modifier.padding(16.dp))
                LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(visibles, key = { it.id }) { n ->
                        Card(colors = CardDefaults.cardColors(containerColor = BakerySurface), modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp)) {
                                Text(n.nombre, fontWeight = FontWeight.Bold, color = TextPrimary)
                                Text("RUT ${n.rut} · ${n.telefono}", fontSize = 12.sp, color = TextSecondary)
                                Text(n.direccion, fontSize = 12.sp, color = TextSecondary)
                                Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    if (!n.rechazado) OutlinedButton(
                                        onClick = { negocioARechazar = n }, enabled = verificando == null,
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFB3261E)),
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) { Text(if (n.verificado) "Quitar verificación" else "Rechazar") }
                                    if (!n.verificado) Button(
                                        onClick = { marcar(n, verificar = true) }, enabled = verificando == null,
                                        colors = ButtonDefaults.buttonColors(containerColor = MartiniGold, contentColor = MartiniGreenDark),
                                        modifier = Modifier.weight(1f).height(48.dp)
                                    ) { Text("Verificar", fontWeight = FontWeight.Bold) }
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
                OutlinedTextField(
                    value = busqueda, onValueChange = { busqueda = it },
                    placeholder = { Text("Buscar por nombre") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = MartiniGreen) },
                    trailingIcon = {
                        if (busqueda.isNotEmpty()) IconButton(onClick = { busqueda = "" }) { Icon(Icons.Default.Close, contentDescription = "Borrar búsqueda") }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                )
                val visibles = products.filter { coincideNombre(it.name, busqueda) }
                if (visibles.isEmpty() && busqueda.isNotBlank()) Text("Ningún producto se llama así.", color = TextSecondary, modifier = Modifier.padding(horizontal = 16.dp))
                LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(visibles, key = { it.id }) { p ->
                        Card(colors = CardDefaults.cardColors(containerColor = BakerySurface), modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(start = 12.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(p.name, fontWeight = FontWeight.Bold, color = TextPrimary)
                                    Text(p.description, fontSize = 12.sp, color = TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                                IconButton(onClick = { onEditProduct(p) }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Editar producto ${p.name}", tint = MartiniGreen)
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminMenu(
    orders: List<AdminOrder>,
    cargado: Boolean,
    videos: Int,
    productos: Int,
    porVerificar: Int,
    onTabChange: (Int) -> Unit,
    onOpenOrder: (Long) -> Unit,
    onLogout: () -> Unit
) {
    class Bloque(val nombre: String, val dato: String, val icono: ImageVector, val onClick: () -> Unit)
    val bloques = listOf(
        Bloque("Pedidos", if (cargado) "${orders.size} en total" else "", Icons.Default.Inventory2) { onTabChange(0) },
        Bloque("Lecciones", "$videos videos", Icons.Default.PlayCircle) { onTabChange(1) },
        Bloque("Productos", "$productos activos", Icons.Default.Category) { onTabChange(2) },
        Bloque("Negocios", if (!cargado) "" else if (porVerificar == 0) "Todos verificados" else "$porVerificar por verificar", Icons.Default.Store) { onTabChange(3) },
        Bloque("Cerrar sesión", "", Icons.AutoMirrored.Filled.Logout, onLogout)
    )
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Box(Modifier.fillMaxWidth().height(250.dp).background(MartiniGreen).clipToBounds()) {
            Image(
                painterResource(R.drawable.admin_hero), contentDescription = null,
                contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize()
            )
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.6f), 0.5f to Color.Black.copy(alpha = 0.25f), 1f to MartiniGreen)))
            BrandLogo(width = 110.dp, modifier = Modifier.align(Alignment.TopStart).statusBarsPadding().padding(start = 20.dp, top = 10.dp))
            Column(Modifier.align(Alignment.BottomStart).padding(20.dp)) {
                Text("Hola, Admin", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                Text(SimpleDateFormat("EEEE d 'de' MMMM", Locale("es", "CL")).format(Date()), fontSize = 14.sp, color = MartiniGold, fontWeight = FontWeight.Bold)
            }
        }
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (cargado) {
                val pendientes = orders.filter { it.pedido.estado == "PENDIENTE" }
                Card(
                    onClick = { onTabChange(0) },
                    colors = CardDefaults.cardColors(containerColor = if (pendientes.isEmpty()) BakerySurface else MartiniGold, contentColor = MartiniGreenDark),
                    shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(16.dp)) {
                        if (pendientes.isEmpty()) Text("Todo al día", fontWeight = FontWeight.Bold)
                        else {
                            Text(if (pendientes.size == 1) "1 pedido pendiente" else "${pendientes.size} pedidos pendientes", fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                        }
                    }
                }
            }
            bloques.chunked(2).forEach { fila ->
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    fila.forEach { b ->
                        Card(
                            onClick = b.onClick,
                            colors = CardDefaults.cardColors(containerColor = BakerySurface, contentColor = MartiniGreenDark),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 132.dp)
                        ) {
                            Column(Modifier.padding(16.dp)) {
                                Icon(b.icono, contentDescription = null, modifier = Modifier.size(36.dp), tint = MartiniGreen)
                                Spacer(Modifier.height(12.dp))
                                Text(b.nombre, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                if (b.dato.isNotEmpty()) Text(b.dato, fontSize = 13.sp, color = TextSecondary)
                            }
                        }
                    }
                }
            }
            if (cargado && orders.isNotEmpty()) {
                Text("Últimos pedidos", fontWeight = FontWeight.Bold, color = MartiniGreenDark, modifier = Modifier.padding(top = 8.dp))
                orders.take(3).forEach { o ->
                    Card(onClick = { onOpenOrder(o.pedido.id) }, colors = CardDefaults.cardColors(containerColor = BakerySurface), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.heightIn(min = 56.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("#${o.pedido.id}  ${o.negocio}", color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            Text(estadoLegible(o.pedido.estado), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MartiniGreen)
                        }
                    }
                }
            }
        }
    }
}

/** Sin distinguir mayúsculas ni tildes: «orasi» encuentra «Orasì Barista». */
internal fun coincideNombre(nombre: String, busqueda: String): Boolean {
    fun plano(s: String) = java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD).replace(Regex("\\p{M}"), "").lowercase()
    return plano(nombre).contains(plano(busqueda.trim()))
}

@Composable
private fun Filtros(opciones: List<String>, elegida: Int, onElegir: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        opciones.forEachIndexed { i, texto ->
            FilterChip(
                selected = i == elegida, onClick = { onElegir(i) }, label = { Text(texto) },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MartiniGreen, selectedLabelColor = Color.White)
            )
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

            var confirmarRechazo by remember { mutableStateOf(false) }
            if (confirmarRechazo) AlertDialog(
                onDismissRequest = { confirmarRechazo = false },
                title = { Text("¿Rechazar el pedido #${p.id}?") },
                text = { Text("No se puede deshacer.") },
                confirmButton = {
                    TextButton(onClick = { confirmarRechazo = false; act("RECHAZADO") }) {
                        Text("Rechazar", color = Color(0xFFB3261E), fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = { TextButton(onClick = { confirmarRechazo = false }) { Text("Cancelar") } }
            )
            val estados = listOf("PENDIENTE", "APROBADO", "DESPACHADO", "ENTREGADO")
            if (p.estado in estados) {
                seccion("Cambiar estado")
                estados.forEach { e ->
                    val boton = Modifier.fillMaxWidth().padding(top = 8.dp).height(52.dp)
                    if (e == p.estado) Button(onClick = onDismiss, colors = ButtonDefaults.buttonColors(containerColor = MartiniGreen), modifier = boton) { Text(estadoLegible(e)) }
                    else OutlinedButton(onClick = { act(e) }, modifier = boton) { Text(estadoLegible(e)) }
                }
                if (p.estado == "PENDIENTE") TextButton(
                    onClick = { confirmarRechazo = true },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(52.dp)
                ) { Text("Rechazar pedido", color = Color(0xFFB3261E), fontWeight = FontWeight.Bold) }
            }
        }
    }
}
