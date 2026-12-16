package com.example.mastermartini.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.mastermartini.data.model.Postre
import com.example.mastermartini.ui.theme.BakeryWarmBackground
import com.example.mastermartini.ui.theme.BakerySurface
import com.example.mastermartini.ui.theme.MartiniGold
import com.example.mastermartini.ui.theme.MartiniGreen
import com.example.mastermartini.ui.theme.MartiniGreenDark
import com.example.mastermartini.ui.theme.TextPrimary
import com.example.mastermartini.ui.theme.TextSecondary
import com.example.mastermartini.ui.viewmodel.PostresViewModel

private val RojoFavorito = Color(0xFFC62828)

/** Postres de inspiración: recetas de una API pública (Retrofit), guardables en el teléfono (Room), con estado en un ViewModel. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostresScreen(viewModel: PostresViewModel, onBack: () -> Unit) {
    val estado by viewModel.estado.collectAsState()
    val favoritos by viewModel.favoritos.collectAsState()
    var pestana by remember { mutableIntStateOf(0) }
    val idsGuardados = remember(favoritos) { favoritos.map { it.id }.toSet() }
    // Recuerda el último postre abierto para que el detalle no quede vacío mientras se anima su salida
    val ultimo = remember { arrayOfNulls<Postre>(1) }
    estado.seleccionado?.let { ultimo[0] = it }

    BackHandler(enabled = estado.seleccionado != null) { viewModel.cerrarDetalle() }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text("Postres de inspiración", color = Color.White, fontWeight = FontWeight.Bold) },
            navigationIcon = {
                // Con un postre abierto la flecha vuelve a la lista; solo sin detalle sale de la pantalla
                IconButton(onClick = { if (estado.seleccionado != null) viewModel.cerrarDetalle() else onBack() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = Color.White)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MartiniGreen)
        )
    }) { padding ->
        Box(Modifier.fillMaxSize().padding(padding).background(BakeryWarmBackground)) {
            Column(Modifier.fillMaxSize()) {
                TabRow(selectedTabIndex = pestana) {
                    Tab(selected = pestana == 0, onClick = { pestana = 0 }, text = { Text("Explorar") })
                    Tab(selected = pestana == 1, onClick = { pestana = 1 }, text = { Text("Guardados (${favoritos.size})") })
                }
                if (pestana == 0) {
                    Column(Modifier.fillMaxSize()) {
                        OutlinedTextField(
                            value = estado.consulta,
                            onValueChange = viewModel::cambiarConsulta,
                            label = { Text("Buscar postre") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            isError = estado.errorConsulta != null,
                            supportingText = { Text(estado.errorConsulta ?: "Ej.: chocolate, pastel, tarta.") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { viewModel.buscar() }),
                            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp)
                        )
                        when {
                            estado.cargando -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = MartiniGreen)
                            }
                            estado.error != null -> Column(
                                Modifier.fillMaxWidth().padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(estado.error ?: "", color = Color(0xFFB3261E))
                                Button(
                                    onClick = viewModel::cargar,
                                    colors = ButtonDefaults.buttonColors(containerColor = MartiniGold, contentColor = MartiniGreenDark)
                                ) { Text("Reintentar", fontWeight = FontWeight.Bold) }
                            }
                            estado.postres.isEmpty() -> Text(
                                "No se encontraron postres con esa búsqueda.",
                                color = TextSecondary, modifier = Modifier.padding(16.dp)
                            )
                            else -> ListaPostres(estado.postres, idsGuardados, viewModel::abrir, viewModel::alternarFavorito)
                        }
                    }
                } else {
                    if (favoritos.isEmpty()) {
                        Text(
                            "Aún no guardas postres. Toca el corazón en Explorar: se guardan en tu teléfono y se ven sin conexión.",
                            color = TextSecondary, modifier = Modifier.padding(16.dp)
                        )
                    } else {
                        ListaPostres(favoritos, idsGuardados, viewModel::abrir, viewModel::alternarFavorito)
                    }
                }
            }

            AnimatedVisibility(
                visible = estado.seleccionado != null,
                enter = fadeIn() + slideInVertically { it / 4 },
                exit = fadeOut() + slideOutVertically { it / 4 }
            ) {
                val postre = estado.seleccionado ?: ultimo[0]
                if (postre != null) {
                    DetallePostre(
                        postre = postre,
                        guardado = postre.id in idsGuardados,
                        cargando = estado.cargandoDetalle,
                        error = estado.errorDetalle,
                        onCerrar = viewModel::cerrarDetalle,
                        onAlternarFavorito = { viewModel.alternarFavorito(postre) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ListaPostres(
    postres: List<Postre>,
    idsGuardados: Set<String>,
    onAbrir: (Postre) -> Unit,
    onAlternarFavorito: (Postre) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(postres, key = { it.id }) { p ->
            TarjetaPostre(p, p.id in idsGuardados, onClick = { onAbrir(p) }, onAlternarFavorito = { onAlternarFavorito(p) })
        }
    }
}

@Composable
internal fun TarjetaPostre(postre: Postre, guardado: Boolean, onClick: () -> Unit, onAlternarFavorito: () -> Unit) {
    // Animación de retroalimentación: el corazón cambia de color suavemente al guardar o quitar
    val tinte by animateColorAsState(if (guardado) RojoFavorito else TextSecondary, label = "corazón")
    Card(
        colors = CardDefaults.cardColors(containerColor = BakerySurface),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().clickable { onClick() }
    ) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            AsyncImage(
                model = postre.imagenUrl,
                contentDescription = postre.nombre,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(72.dp).clip(RoundedCornerShape(10.dp))
            )
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(postre.nombre, fontWeight = FontWeight.Bold, color = TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                postre.area?.let { Text(it, fontSize = 12.sp, color = TextSecondary) }
            }
            IconButton(onClick = onAlternarFavorito) {
                Icon(
                    imageVector = if (guardado) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = if (guardado) "Quitar de guardados" else "Guardar postre",
                    tint = tinte
                )
            }
        }
    }
}

@Composable
private fun DetallePostre(
    postre: Postre,
    guardado: Boolean,
    cargando: Boolean,
    error: String?,
    onCerrar: () -> Unit,
    onAlternarFavorito: () -> Unit
) {
    Surface(color = BakeryWarmBackground, modifier = Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Box {
                AsyncImage(
                    model = postre.imagenUrl,
                    contentDescription = postre.nombre,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(220.dp)
                )
                IconButton(onClick = onCerrar, modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Cerrar detalle", tint = Color.White)
                }
            }
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(postre.nombre, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = MartiniGreenDark)
                val datos = listOfNotNull(postre.categoria, postre.area).joinToString(" · ")
                if (datos.isNotEmpty()) Text(datos, color = TextSecondary, fontSize = 13.sp)
                Button(
                    onClick = onAlternarFavorito,
                    colors = ButtonDefaults.buttonColors(containerColor = MartiniGold, contentColor = MartiniGreenDark),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) { Text(if (guardado) "Quitar de guardados" else "Guardar en mi teléfono", fontWeight = FontWeight.Bold) }

                if (cargando) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    Text("Cargando la receta…", fontSize = 12.sp, color = TextSecondary)
                }
                error?.let { Text(it, color = Color(0xFFB3261E)) }

                if (postre.ingredientes.isNotEmpty()) {
                    Text("Ingredientes", fontWeight = FontWeight.Bold, color = MartiniGreenDark)
                    postre.ingredientes.forEach { Text("• $it", color = TextPrimary) }
                }
                postre.instrucciones?.let {
                    Text("Preparación", fontWeight = FontWeight.Bold, color = MartiniGreenDark)
                    Text(it, color = TextPrimary)
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
