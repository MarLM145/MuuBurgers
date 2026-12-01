package com.bitepos.app.ui

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.SoupKitchen
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Badge
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bitepos.app.domain.EstadoOrden
import com.bitepos.app.domain.Sesion

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminHome(sesion: Sesion, instancia: Long, onSalir: () -> Unit) {
    val app = LocalContext.current.applicationContext as Application
    val vm: AdminVM = viewModel(key = "admin-${sesion.negocioId}-$instancia", factory = AdminVMFactory(app, sesion.negocioId))
    var pestana by rememberSaveable { mutableIntStateOf(0) }
    val snack = remember { SnackbarHostState() }
    val tablero by vm.tablero.collectAsStateWithLifecycle()
    val listas = tablero.count { it.estado == EstadoOrden.LISTA }

    // RF12: aviso en pantalla cuando el cocinero termina una orden.
    LaunchedEffect(vm) { vm.avisos.collect { snack.showSnackbar(it) } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(sesion.negocioNombre, fontWeight = FontWeight.Bold)
                        Text(
                            "Administrador · Código de negocio: ${sesion.negocioId}",
                            style = androidx.compose.material3.MaterialTheme.typography.labelSmall
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onSalir) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Cerrar sesión")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                    titleContentColor = androidx.compose.ui.graphics.Color.White,
                    actionIconContentColor = androidx.compose.ui.graphics.Color.White
                )
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = pestana == 0, onClick = { pestana = 0 },
                    icon = { Icon(Icons.Default.PointOfSale, contentDescription = null) },
                    label = { Text("Pedido") }
                )
                NavigationBarItem(
                    selected = pestana == 1, onClick = { pestana = 1 },
                    icon = {
                        BadgedBox(badge = { if (listas > 0) Badge { Text("$listas") } }) {
                            Icon(Icons.Default.SoupKitchen, contentDescription = null)
                        }
                    },
                    label = { Text("Tablero") }
                )
                NavigationBarItem(
                    selected = pestana == 2, onClick = { pestana = 2 },
                    icon = { Icon(Icons.Default.BarChart, contentDescription = null) },
                    label = { Text("Reportes") }
                )
                NavigationBarItem(
                    selected = pestana == 3, onClick = { pestana = 3 },
                    icon = { Icon(Icons.Default.Fastfood, contentDescription = null) },
                    label = { Text("Menú") }
                )
            }
        },
        snackbarHost = { SnackbarHost(snack) }
    ) { relleno ->
        Box(Modifier.padding(relleno)) {
            when (pestana) {
                0 -> PosScreen(vm, sesion.negocioNombre)
                1 -> TableroScreen(vm)
                2 -> ReportesScreen(vm)
                else -> CatalogoScreen(vm)
            }
        }
    }
}
