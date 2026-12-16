package com.example.mastermartini.ui.screens

import android.util.Patterns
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.mastermartini.data.repository.BackendRepository
import com.example.mastermartini.ui.theme.BakeryWarmBackground
import com.example.mastermartini.ui.theme.MartiniGold
import com.example.mastermartini.ui.theme.MartiniGreen
import com.example.mastermartini.ui.theme.MartiniGreenDark
import com.example.mastermartini.ui.theme.TextSecondary
import kotlinx.coroutines.launch

/** Recuperar la contraseña en dos pasos: pedir el código con el correo y luego usarlo para fijar la clave nueva. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecuperarScreen(backend: BackendRepository, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var email by remember { mutableStateOf("") }
    var codigo by remember { mutableStateOf("") }
    var clave by remember { mutableStateOf("") }
    var repetir by remember { mutableStateOf("") }
    var codigoPedido by remember { mutableStateOf(false) }
    var ocupado by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun continuar() {
        error = when {
            !Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() -> "Ingresa un correo válido."
            !codigoPedido -> null
            codigo.length != 6 -> "El código tiene 6 números."
            clave.length < 6 -> "La contraseña debe tener al menos 6 caracteres."
            clave != repetir -> "Las contraseñas no coinciden."
            else -> null
        }
        if (error != null) return
        scope.launch {
            ocupado = true
            if (!codigoPedido) {
                backend.requestPasswordReset(email).onSuccess { codigoPedido = true }.onFailure { error = it.message }
            } else {
                backend.resetPassword(email, codigo, clave)
                    .onSuccess {
                        Toast.makeText(context, "Contraseña cambiada. Ya puedes ingresar.", Toast.LENGTH_LONG).show()
                        onBack()
                    }
                    .onFailure { error = it.message }
            }
            ocupado = false
        }
    }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text("Recuperar contraseña", color = Color.White, fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(onClick = onBack, enabled = !ocupado) {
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
            if (codigoPedido) Text("Se ha enviado un código a su correo.", color = TextSecondary)
            OutlinedTextField(
                email, { email = it; error = null }, label = { Text("Correo electrónico") },
                singleLine = true, enabled = !ocupado && !codigoPedido,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth()
            )
            if (codigoPedido) {
                OutlinedTextField(
                    codigo, { v -> codigo = v.filter { it.isDigit() }.take(6); error = null }, label = { Text("Código") },
                    singleLine = true, enabled = !ocupado,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword), modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    clave, { clave = it; error = null }, label = { Text("Contraseña nueva") },
                    singleLine = true, enabled = !ocupado, visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    repetir, { repetir = it; error = null }, label = { Text("Repite la contraseña") },
                    singleLine = true, enabled = !ocupado, visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), modifier = Modifier.fillMaxWidth()
                )
            }
            error?.let { Text(it, color = Color(0xFFB3261E)) }
            Button(
                onClick = ::continuar,
                enabled = !ocupado,
                colors = ButtonDefaults.buttonColors(containerColor = MartiniGold, contentColor = MartiniGreenDark),
                modifier = Modifier.fillMaxWidth().height(56.dp)
            ) { Text(if (codigoPedido) "Cambiar contraseña" else "Enviar código", fontWeight = FontWeight.ExtraBold) }
        }
    }
}
