package com.bitepos.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bitepos.app.domain.EstadoOrden
import com.bitepos.app.domain.PedidoConEstado
import com.bitepos.app.domain.dinero
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val formatoHora = DateTimeFormatter.ofPattern("HH:mm")

fun colorDe(e: EstadoOrden): Color = when (e) {
    EstadoOrden.EN_PREPARACION -> Color(0xFFEF6C00)
    EstadoOrden.LISTA -> Verde
    EstadoOrden.ENTREGADA -> Color(0xFF757575)
}

/** RF14 + RF12: todas las órdenes del día con su estado y posición en la fila. */
@Composable
fun TableroScreen(vm: AdminVM) {
    val tablero by vm.tablero.collectAsStateWithLifecycle()
    var filtro by rememberSaveable { mutableStateOf<String?>(null) }
    val visibles = tablero.filter { filtro == null || it.estado.name == filtro }

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text("Órdenes de hoy", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            val enPrep = tablero.count { it.estado == EstadoOrden.EN_PREPARACION }
            val listas = tablero.count { it.estado == EstadoOrden.LISTA }
            Text(
                "${tablero.size} en total · $enPrep en preparación · $listas listas para entregar",
                style = MaterialTheme.typography.bodySmall
            )
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item { FilterChip(selected = filtro == null, onClick = { filtro = null }, label = { Text("Todas") }) }
            items(EstadoOrden.entries.toList()) { e ->
                FilterChip(selected = filtro == e.name, onClick = { filtro = e.name }, label = { Text(e.etiqueta) })
            }
        }

        if (visibles.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text("No hay órdenes en esta vista", textAlign = TextAlign.Center)
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(320.dp),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(visibles, key = { it.pedido.id }) { p -> TarjetaOrden(p, onEntregar = { vm.entregar(p.pedido.id) }) }
            }
        }
    }
}

@Composable
private fun TarjetaOrden(p: PedidoConEstado, onEntregar: () -> Unit) {
    val pedido = p.pedido
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), elevation = CardDefaults.cardElevation(2.dp)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("#${pedido.folio}", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                Box(Modifier.weight(1f))
                Text(
                    formatoHora.format(Instant.ofEpochMilli(pedido.creadoEn).atZone(ZoneId.systemDefault())),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Etiqueta(p.estado.etiqueta, colorDe(p.estado))
                Etiqueta(pedido.modalidad.etiqueta, colorDe(pedido.modalidad))
            }
            p.posicionEnFila?.let {
                Text("Posición en la fila: $it", fontWeight = FontWeight.SemiBold)
            }
            pedido.lineas.forEach { l ->
                Text("${l.cantidad}× ${l.nombre}", fontWeight = FontWeight.Medium)
                if (l.modificadores.isNotEmpty()) {
                    Text(
                        l.modificadores.joinToString(" · ") { it.nombre },
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            Text("${pedido.total.dinero()} · ${pedido.metodoPago.etiqueta}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
            if (p.estado == EstadoOrden.LISTA) {
                Button(
                    onClick = onEntregar,
                    modifier = Modifier.fillMaxWidth().height(AlturaBoton),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
                ) { Text("Marcar como ENTREGADA", fontWeight = FontWeight.Bold) }
            }
        }
    }
}
