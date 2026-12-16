package com.example.mastermartini.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.mastermartini.ui.theme.BakeryWarmBackground
import com.example.mastermartini.ui.theme.MartiniGold
import com.example.mastermartini.ui.theme.MartiniGreen
import com.example.mastermartini.ui.theme.MartiniGreenDark
import com.example.mastermartini.ui.theme.TextPrimary
import com.example.mastermartini.ui.theme.TextSecondary

/** Pedido que el backend respondió con PAGO_REQUERIDO y espera a que se elija cómo pagarlo. */
class PorPagar(val items: List<Pair<Long, Int>>, val notes: String, val onDone: () -> Unit)

private val MEDIOS = listOf("CREDITO" to "Tarjeta de crédito", "DEBITO" to "Tarjeta de débito", "WEBPAY" to "Webpay")

/** Devuelve qué le falta a la tarjeta, o null si el formato está bien. No valida contra ningún banco. */
fun errorTarjeta(numero: String, vence: String, cvv: String): String? = when {
    numero.length != 16 -> "El número de la tarjeta tiene 16 dígitos."
    vence.length != 4 || vence.take(2).toInt() !in 1..12 -> "La fecha va como mes y año, por ejemplo 1230."
    cvv.length != 3 -> "El CVV tiene 3 dígitos."
    else -> null
}

/** Portal de pago de demostración: los datos de la tarjeta no salen de esta pantalla ni se guardan. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PagoDialog(unidades: Int, ocupado: Boolean, onPagar: (metodo: String) -> Unit, onCerrar: () -> Unit) {
    var medio by remember { mutableStateOf("CREDITO") }
    var numero by remember { mutableStateOf("") }
    var vence by remember { mutableStateOf("") }
    var cvv by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = { if (!ocupado) onCerrar() }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Scaffold(topBar = {
            TopAppBar(
                title = { Text("Pago", color = Color.White, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onCerrar, enabled = !ocupado) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MartiniGreen)
            )
        }) { padding ->
            Column(
                Modifier.fillMaxSize().padding(padding).background(BakeryWarmBackground)
                    .verticalScroll(rememberScrollState()).imePadding().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Ya usaste tu muestra gratis.", color = TextSecondary)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (unidades == 1) "1 muestra" else "$unidades muestras", color = TextPrimary, modifier = Modifier.weight(1f))
                    Text("Total $0", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MartiniGreenDark)
                }
                HorizontalDivider()
                MEDIOS.forEach { (id, nombre) ->
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 56.dp)
                            .selectable(selected = medio == id, enabled = !ocupado, role = Role.RadioButton) { medio = id; error = null },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = medio == id, onClick = null, colors = RadioButtonDefaults.colors(selectedColor = MartiniGreen))
                        Spacer(Modifier.width(12.dp))
                        Text(nombre, color = TextPrimary)
                    }
                }
                if (medio == "WEBPAY") {
                    Text("Pagarás a través de Webpay Plus.", color = TextSecondary)
                } else {
                    Campo(numero, "Número de tarjeta", 16, ocupado) { numero = it; error = null }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Campo(vence, "Vence (MMAA)", 4, ocupado, Modifier.weight(1f)) { vence = it; error = null }
                        Campo(cvv, "CVV", 3, ocupado, Modifier.weight(1f), PasswordVisualTransformation()) { cvv = it; error = null }
                    }
                    TextButton(onClick = { numero = "4051885600446623"; vence = "1230"; cvv = "123"; error = null }, enabled = !ocupado) {
                        Text("Usar tarjeta de prueba", color = MartiniGreen)
                    }
                }
                error?.let { Text(it, color = Color(0xFFB3261E)) }
                Button(
                    onClick = {
                        error = if (medio == "WEBPAY") null else errorTarjeta(numero, vence, cvv)
                        if (error == null) onPagar(medio)
                    },
                    enabled = !ocupado,
                    colors = ButtonDefaults.buttonColors(containerColor = MartiniGold, contentColor = MartiniGreenDark),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                ) { Text(if (ocupado) "Procesando…" else "Pagar $0", fontWeight = FontWeight.ExtraBold) }
                Text(
                    "Modo demostración: no se hace ningún cobro. No ingreses una tarjeta real.",
                    style = MaterialTheme.typography.bodySmall, color = TextSecondary
                )
            }
        }
    }
}

@Composable
private fun Campo(
    valor: String, etiqueta: String, largo: Int, ocupado: Boolean,
    modifier: Modifier = Modifier.fillMaxWidth(), visual: VisualTransformation = VisualTransformation.None,
    onCambio: (String) -> Unit
) = OutlinedTextField(
    value = valor, onValueChange = { v -> onCambio(v.filter { it.isDigit() }.take(largo)) },
    label = { Text(etiqueta) }, singleLine = true, enabled = !ocupado, visualTransformation = visual,
    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = modifier
)
