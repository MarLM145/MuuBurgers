package com.bitepos.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bitepos.app.domain.Periodo
import com.bitepos.app.domain.VentaProducto
import com.bitepos.app.domain.dinero
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun ReportesScreen(vm: AdminVM) {
    var pestana by rememberSaveable { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = pestana) {
            Tab(selected = pestana == 0, onClick = { pestana = 0 }, text = { Text("Corte de caja") })
            Tab(selected = pestana == 1, onClick = { pestana = 1 }, text = { Text("Ventas por producto") })
        }
        if (pestana == 0) CorteDeCaja(vm) else Analitica(vm)
    }
}

private val formatoFecha = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM yyyy", Locale("es", "MX"))

/** RF15: acumulado del día por método de pago, calculado en vivo. */
@Composable
private fun CorteDeCaja(vm: AdminVM) {
    val corte by vm.corte.collectAsStateWithLifecycle()
    val fecha by vm.fechaCorte.collectAsStateWithLifecycle()
    val esHoy = fecha == LocalDate.now()

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { vm.moverFechaCorte(-1) }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Día anterior")
            }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    (if (esHoy) "Hoy · " else "") + fecha.format(formatoFecha).replaceFirstChar { it.uppercase() },
                    fontWeight = FontWeight.Bold, textAlign = TextAlign.Center
                )
                Text("${corte.numPedidos} órdenes cobradas", style = MaterialTheme.typography.bodySmall)
            }
            IconButton(onClick = { vm.moverFechaCorte(1) }, enabled = !esHoy) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Día siguiente")
            }
        }
        if (!esHoy) TextButton(onClick = vm::irAHoy) { Text("Volver a hoy") }

        MontoCard("💵 Efectivo (esperado en caja física)", corte.efectivo)
        MontoCard("🏦 Transferencia (recibido en banco)", corte.transferencia)
        MontoCard("💳 Tarjeta (cobrado en terminal)", corte.tarjeta)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Text("TOTAL DEL DÍA", color = androidx.compose.ui.graphics.Color.White, fontWeight = FontWeight.Bold)
                Text(
                    corte.total.dinero(),
                    color = androidx.compose.ui.graphics.Color.White,
                    fontSize = 36.sp, fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
private fun MontoCard(titulo: String, monto: Double) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), elevation = CardDefaults.cardElevation(2.dp)) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(titulo, modifier = Modifier.weight(1f))
            Text(monto.dinero(), fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}

private val DIAS = listOf(
    DayOfWeek.MONDAY to "Lun", DayOfWeek.TUESDAY to "Mar", DayOfWeek.WEDNESDAY to "Mié",
    DayOfWeek.THURSDAY to "Jue", DayOfWeek.FRIDAY to "Vie", DayOfWeek.SATURDAY to "Sáb", DayOfWeek.SUNDAY to "Dom"
)

/** RF16: más y menos vendidos por periodo y, opcionalmente, por día de la semana. */
@Composable
private fun Analitica(vm: AdminVM) {
    val analitica by vm.analitica.collectAsStateWithLifecycle()
    val periodo by vm.periodo.collectAsStateWithLifecycle()
    val dia by vm.diaSemana.collectAsStateWithLifecycle()

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Periodo", fontWeight = FontWeight.SemiBold)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Periodo.entries.forEach { p ->
                FilterChip(selected = periodo == p, onClick = { vm.elegirPeriodo(p) }, label = { Text(p.etiqueta) })
            }
        }
        Text("Día de la semana", fontWeight = FontWeight.SemiBold)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = dia == null, onClick = { vm.elegirDiaSemana(null) }, label = { Text("Todos") })
            DIAS.forEach { (d, nombre) ->
                FilterChip(selected = dia == d, onClick = { vm.elegirDiaSemana(d) }, label = { Text(nombre) })
            }
        }

        val a = analitica
        if (a == null) {
            Text("Cargando…")
        } else {
            Text("${a.numPedidos} órdenes en el periodo", style = MaterialTheme.typography.bodySmall)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Destacado("🏆 Más vendido", a.masVendido, Modifier.weight(1f))
                Destacado("📉 Menos vendido", a.menosVendido, Modifier.weight(1f))
            }
            Text(
                "Úsalo para planear la compra de insumos perecederos (pan, carne, piña…).",
                style = MaterialTheme.typography.bodySmall
            )
            val maximo = (a.ranking.firstOrNull()?.unidades ?: 0).coerceAtLeast(1)
            a.ranking.forEach { v -> FilaRanking(v, maximo) }
        }
    }
}

@Composable
private fun Destacado(titulo: String, venta: VentaProducto?, modifier: Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
        Column(Modifier.padding(14.dp)) {
            Text(titulo, style = MaterialTheme.typography.labelLarge)
            if (venta == null) {
                Text("Sin datos", fontWeight = FontWeight.Bold)
            } else {
                Text(venta.nombre, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                Text("${venta.unidades} vendidos")
            }
        }
    }
}

@Composable
private fun FilaRanking(v: VentaProducto, maximo: Int) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth()) {
            Text(v.nombre, modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium)
            Text("${v.unidades} · ${v.ingresos.dinero()}")
        }
        Box(
            Modifier.fillMaxWidth().height(8.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(4.dp))
        ) {
            Box(
                Modifier.fillMaxWidth(v.unidades.toFloat() / maximo).fillMaxHeight()
                    .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(4.dp))
            )
        }
    }
}
