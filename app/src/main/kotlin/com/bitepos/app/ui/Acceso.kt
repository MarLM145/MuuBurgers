package com.bitepos.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import com.bitepos.app.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bitepos.app.domain.Rol

/** Raíz: decide qué ver según la sesión. RF03: el login valida el rol y redirige a su interfaz. */
@Composable
fun BiteposRoot() {
    val vm: SesionVM = viewModel()
    val estado by vm.estado.collectAsStateWithLifecycle()
    val credenciales by vm.credencialesNuevas.collectAsStateWithLifecycle()

    when (val e = estado) {
        SesionVM.Estado.Cargando -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        SesionVM.Estado.SinSesion -> AccesoScreen(vm)
        is SesionVM.Estado.Activa -> when (e.sesion.rol) {
            Rol.ADMIN -> AdminHome(e.sesion, e.instancia, onSalir = vm::cerrarSesion)
            Rol.COCINERO -> CocineroScreen(e.sesion, e.instancia, onSalir = vm::cerrarSesion)
        }
    }

    credenciales?.let { c ->
        AlertDialog(
            onDismissRequest = {},
            title = { Text("¡Negocio registrado!") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Guarda estos datos. El cocinero entra con el código del negocio y su PIN:")
                    Text("Código de negocio: ${c.codigoNegocio}", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                    Text("PIN del cocinero: ${c.pin}", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                }
            },
            confirmButton = { TextButton(onClick = vm::cerrarCredenciales) { Text("Entendido") } }
        )
    }
}

@Composable
fun AccesoScreen(vm: SesionVM) {
    val ocupado by vm.ocupado.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    var registro by rememberSaveable { mutableStateOf(false) }

    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.logo_muu),
                contentDescription = "Logo Muuu-Burgers",
                modifier = Modifier.size(180.dp).clip(CircleShape)
            )
            Text(
                "Punto de venta y cocina",
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyMedium
            )

            if (registro) {
                FormRegistro(ocupado, vm)
                TextButton(onClick = { registro = false; vm.limpiarError() }) { Text("Ya tengo cuenta · Iniciar sesión") }
            } else {
                FormLogin(ocupado, vm)
                TextButton(onClick = { registro = true; vm.limpiarError() }) { Text("Registrar mi negocio") }
            }

            error?.let { Text(it, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center) }
            if (ocupado) CircularProgressIndicator()
        }
    }
}

@Composable
private fun FormLogin(ocupado: Boolean, vm: SesionVM) {
    var pestana by rememberSaveable { mutableIntStateOf(0) }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var codigo by rememberSaveable { mutableStateOf("") }
    var pin by rememberSaveable { mutableStateOf("") }

    TabRow(selectedTabIndex = pestana) {
        Tab(selected = pestana == 0, onClick = { pestana = 0; vm.limpiarError() }, text = { Text("Administrador") })
        Tab(selected = pestana == 1, onClick = { pestana = 1; vm.limpiarError() }, text = { Text("Cocinero") })
    }

    if (pestana == 0) {
        OutlinedTextField(
            value = email, onValueChange = { email = it }, label = { Text("Correo") },
            singleLine = true, modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
        )
        OutlinedTextField(
            value = password, onValueChange = { password = it }, label = { Text("Contraseña") },
            singleLine = true, modifier = Modifier.fillMaxWidth(),
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
        )
        Button(
            onClick = { vm.loginAdmin(email, password) },
            enabled = !ocupado && email.isNotBlank() && password.isNotEmpty(),
            modifier = Modifier.fillMaxWidth().height(AlturaBoton)
        ) { Text("Entrar como Administrador") }
    } else {
        OutlinedTextField(
            value = codigo, onValueChange = { codigo = it.uppercase().take(6) }, label = { Text("Código del negocio") },
            singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = pin, onValueChange = { pin = it.filter(Char::isDigit).take(4) }, label = { Text("PIN (4 dígitos)") },
            singleLine = true, modifier = Modifier.fillMaxWidth(),
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
        )
        Button(
            onClick = { vm.loginCocinero(codigo, pin) },
            enabled = !ocupado && codigo.length == 6 && pin.length == 4,
            modifier = Modifier.fillMaxWidth().height(AlturaBoton)
        ) { Text("Entrar a Cocina") }
    }
}

@Composable
private fun FormRegistro(ocupado: Boolean, vm: SesionVM) {
    var nombre by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var pin by rememberSaveable { mutableStateOf("") }

    Text("Registrar negocio", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
    OutlinedTextField(
        value = nombre, onValueChange = { nombre = it }, label = { Text("Nombre del negocio") },
        singleLine = true, modifier = Modifier.fillMaxWidth()
    )
    OutlinedTextField(
        value = email, onValueChange = { email = it }, label = { Text("Correo del Administrador") },
        singleLine = true, modifier = Modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
    )
    OutlinedTextField(
        value = password, onValueChange = { password = it }, label = { Text("Contraseña (mín. 6 caracteres)") },
        singleLine = true, modifier = Modifier.fillMaxWidth(),
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
    )
    OutlinedTextField(
        value = pin, onValueChange = { pin = it.filter(Char::isDigit).take(4) }, label = { Text("PIN del cocinero (4 dígitos)") },
        singleLine = true, modifier = Modifier.fillMaxWidth(),
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
    )
    Button(
        onClick = { vm.registrar(nombre, email, password, pin) },
        enabled = !ocupado && nombre.isNotBlank() && email.isNotBlank() && password.length >= 6 && pin.length == 4,
        modifier = Modifier.fillMaxWidth().height(AlturaBoton)
    ) { Text("Crear negocio") }
}
