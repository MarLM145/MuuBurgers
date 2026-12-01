package com.bitepos.app.ui

import android.app.Application
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bitepos.app.domain.EstadoOrden
import com.bitepos.app.domain.Sesion
import com.bitepos.app.domain.TicketCocina
import kotlinx.coroutines.delay

/**
 * Vista del Cocinero (KDS): solo la cola de preparación en orden de llegada.
 * No hay precios, cortes ni reportes en esta pantalla ni en sus datos (RF17).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CocineroScreen(sesion: Sesion, instancia: Long, onSalir: () -> Unit) {
    val app = LocalContext.current.applicationContext as Application
    val vm: CocineroVM = viewModel(key = "cocina-${sesion.negocioId}-$instancia", factory = CocineroVMFactory(app, sesion.negocioId))
    val cola by vm.cola.collectAsStateWithLifecycle()
    val mensaje by vm.mensaje.collectAsStateWithLifecycle()
    var verListas by rememberSaveable { mutableStateOf(false) }
    val snack = remember { SnackbarHostState() }

    LaunchedEffect(mensaje) {
        mensaje?.let { snack.showSnackbar(it); vm.limpiarMensaje() }
    }

    // Reloj para refrescar "hace X min" sin tocar la base de datos.
    val ahora by produceState(System.currentTimeMillis()) {
        while (true) {
            delay(30_000)
            value = System.currentTimeMillis()
        }
    }

    val pendientes = cola.filter { it.estado == EstadoOrden.EN_PREPARACION }
    val listas = cola.filter { it.estado == EstadoOrden.LISTA }
    val visibles = if (verListas) listas else pendientes

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Cocina · ${sesion.negocioNombre}", fontWeight = FontWeight.Bold)
                        Text("${pendientes.size} en preparación", style = MaterialTheme.typography.labelSmall)
                    }
                },
                actions = {
                    IconButton(onClick = onSalir) { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Cerrar sesión") }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Cafe,
                    titleContentColor = Color.White,
                    actionIconContentColor = Color.White
                )
            )
        },
        snackbarHost = { SnackbarHost(snack) }
    ) { relleno ->
        Column(Modifier.padding(relleno).fillMaxSize()) {
            Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !verListas, onClick = { verListas = false }, label = { Text("En preparación (${pendientes.size})") })
                FilterChip(selected = verListas, onClick = { verListas = true }, label = { Text("Listas (${listas.size})") })
            }
            if (visibles.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(
                        if (verListas) "No hay órdenes esperando entrega" else "Sin órdenes pendientes 👌",
                        textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(300.dp),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(visibles, key = { it.id }) { t ->
                        TicketCard(t, ahora, onLista = { vm.marcarLista(t.id) })
                    }
                }
            }
        }
    }
}

private fun hace(creadoEn: Long, ahora: Long): String {
    val min = ((ahora - creadoEn) / 60_000).coerceAtLeast(0)
    return if (min < 1) "hace un momento" else "hace $min min"
}

@Composable
private fun TicketCard(t: TicketCocina, ahora: Long, onLista: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(3.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("#${t.folio}", fontSize = 40.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                Box(Modifier.weight(1f))
                Text(hace(t.creadoEn, ahora), style = MaterialTheme.typography.bodyMedium)
            }
            // RF09: la modalidad se ve grande y de color para decidir emplatado o empaque.
            Etiqueta(t.modalidad.etiqueta.uppercase(), colorDe(t.modalidad), Modifier.fillMaxWidth())
            HorizontalDivider()
            t.lineas.forEach { l ->
                Text("${l.cantidad}×  ${l.nombre}", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                l.modificadores.forEach { m ->
                    Text("      → $m", fontSize = 17.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium)
                }
            }
            if (t.estado == EstadoOrden.EN_PREPARACION) {
                Button(
                    onClick = onLista,
                    modifier = Modifier.fillMaxWidth().height(64.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
                ) { Text("TERMINADA / LISTA", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold) }
            } else {
                Text("✔ Lista · esperando entrega", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.tertiary)
            }
        }
    }
}
