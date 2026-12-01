package com.bitepos.app.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bitepos.app.domain.Carrito
import com.bitepos.app.domain.LineaPedido
import com.bitepos.app.domain.MetodoPago
import com.bitepos.app.domain.Modalidad
import com.bitepos.app.domain.Modificador
import com.bitepos.app.domain.Pedido
import com.bitepos.app.domain.Producto
import com.bitepos.app.domain.Reglas
import com.bitepos.app.domain.dinero

private val OPCIONES_HAMBURGUESA = listOf(
    "Sin cebolla", "Sin jitomate", "Sin lechuga", "Sin pepinillos",
    "Sin queso", "Sin aderezo", "Término medio", "Término 3/4", "Bien cocida"
)

/** Las opciones rápidas cambian según el tipo de producto (no tiene sentido "sin cebolla" en un refresco). */
private fun opcionesRapidas(categoria: String): List<String> = when (categoria.trim().lowercase()) {
    "bebidas" -> listOf("Con hielo", "Sin hielo", "Poco hielo", "Sin popote")
    "papas" -> listOf("Sin sal", "Poca sal", "Extra crujientes", "Con cátsup", "Sin cátsup", "Con aderezo")
    "combos" -> OPCIONES_HAMBURGUESA + listOf("Refresco con hielo", "Refresco sin hielo", "Papas sin sal")
    "hamburguesas" -> OPCIONES_HAMBURGUESA
    else -> emptyList()
}

/** Toma de pedido (RF06-RF10). Menú táctil con fotos; en tablet, menú + resumen lado a lado (RNF01). */
@Composable
fun PosScreen(vm: AdminVM, negocioNombre: String) {
    val productos by vm.productos.collectAsStateWithLifecycle()
    val carrito by vm.carrito.collectAsStateWithLifecycle()
    val cobrando by vm.cobrando.collectAsStateWithLifecycle()
    val errorCobro by vm.errorCobro.collectAsStateWithLifecycle()
    val ultimo by vm.ultimoPedido.collectAsStateWithLifecycle()

    var seleccionado by remember { mutableStateOf<Producto?>(null) }
    var mostrarCobro by remember { mutableStateOf(false) }
    var verPedido by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(ultimo) {
        if (ultimo != null) {
            mostrarCobro = false
            verPedido = false
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val ancho = maxWidth >= 840.dp
        if (ancho) {
            Row(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f)) { MenuGrid(productos, onElegir = { seleccionado = it }) }
                VerticalDivider()
                Box(Modifier.width(380.dp)) {
                    ResumenPedido(
                        carrito = carrito, vm = vm, onCobrar = { mostrarCobro = true }, onVolver = null
                    )
                }
            }
        } else if (verPedido) {
            BackHandler { verPedido = false }
            ResumenPedido(carrito = carrito, vm = vm, onCobrar = { mostrarCobro = true }, onVolver = { verPedido = false })
        } else {
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f)) { MenuGrid(productos, onElegir = { seleccionado = it }) }
                if (carrito.lineas.isNotEmpty()) {
                    Button(
                        onClick = { verPedido = true },
                        modifier = Modifier.fillMaxWidth().padding(12.dp).height(AlturaBoton),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Default.ShoppingCart, contentDescription = null)
                        Text(
                            "  Ver pedido (${carrito.unidades}) · ${carrito.total.dinero()}",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    seleccionado?.let { producto ->
        PersonalizarDialog(
            producto = producto,
            onCerrar = { seleccionado = null },
            onAgregar = { linea -> vm.agregar(linea); seleccionado = null }
        )
    }

    if (mostrarCobro) {
        CobroDialog(
            total = carrito.total,
            modalidad = carrito.modalidad,
            cobrando = cobrando,
            error = errorCobro,
            onConfirmar = { vm.cobrar(it) },
            onCerrar = { mostrarCobro = false; vm.limpiarErrorCobro() }
        )
    }

    ultimo?.let { pedido ->
        ComprobanteDialog(pedido = pedido, negocioNombre = negocioNombre, onCerrar = vm::cerrarComprobante)
    }
}

@Composable
private fun MenuGrid(productos: List<Producto>, onElegir: (Producto) -> Unit) {
    var categoria by rememberSaveable { mutableStateOf<String?>(null) }
    val categorias = productos.map { it.categoria }.distinct().sorted()
    val visibles = productos
        .filter { categoria == null || it.categoria == categoria }
        .sortedWith(compareBy({ it.categoria }, { it.nombre }))

    Column(Modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.primary, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                Text("Toma de pedido", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                Text("Toca un producto para agregarlo", color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp)
            }
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(selected = categoria == null, onClick = { categoria = null }, label = { Text("Todo") })
            }
            items(categorias) { c ->
                FilterChip(selected = categoria == c, onClick = { categoria = c }, label = { Text(c) })
            }
        }
        if (productos.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(
                    "Aún no hay productos. Ve a la pestaña Menú para agregarlos o cargar el menú de ejemplo.",
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(150.dp),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(visibles, key = { it.id }) { p ->
                    Card(
                        onClick = { onElegir(p) },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(2.dp)
                    ) {
                        FotoProducto(p.imagenBase64, p.categoria, Modifier.fillMaxWidth().aspectRatio(1.15f))
                        Column(Modifier.padding(10.dp)) {
                            Text(p.nombre, fontWeight = FontWeight.SemiBold, maxLines = 2, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                p.precio.dinero(),
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ResumenPedido(carrito: Carrito, vm: AdminVM, onCobrar: () -> Unit, onVolver: (() -> Unit)?) {
    Column(Modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.primary, modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(horizontal = 8.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                if (onVolver != null) {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver al menú", tint = Color.White)
                    }
                } else {
                    Box(Modifier.width(8.dp))
                }
                Text("Pedido actual", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp, modifier = Modifier.weight(1f))
                if (carrito.lineas.isNotEmpty()) {
                    IconButton(onClick = vm::vaciarCarrito) {
                        Icon(Icons.Default.Delete, contentDescription = "Vaciar pedido", tint = Color.White)
                    }
                }
            }
        }

        if (carrito.lineas.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                Text("Agrega productos del menú", textAlign = TextAlign.Center)
            }
        } else {
            LazyColumn(
                Modifier.weight(1f),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(carrito.lineas, key = { it.key }) { l ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.Top) {
                                Column(Modifier.weight(1f)) {
                                    Text(l.nombre, fontWeight = FontWeight.Bold)
                                    l.modificadores.forEach { m ->
                                        val extra = if (m.precioExtra > 0) " (+${m.precioExtra.dinero()})" else ""
                                        Text("· ${m.nombre}$extra", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                Text(l.subtotal.dinero(), fontWeight = FontWeight.Bold)
                            }
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Cantidad(l.cantidad, onMenos = { vm.cambiarCantidad(l.key, -1) }, onMas = { vm.cambiarCantidad(l.key, 1) })
                                Box(Modifier.weight(1f))
                                IconButton(onClick = { vm.quitar(l.key) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Quitar", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider()
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // RF09: modalidad obligatoria
            Text("¿Cómo lo consume?", fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Modalidad.entries.forEach { m ->
                    val activa = carrito.modalidad == m
                    if (activa) {
                        Button(
                            onClick = { vm.fijarModalidad(m) },
                            modifier = Modifier.weight(1f).height(AlturaBoton),
                            colors = ButtonDefaults.buttonColors(containerColor = colorDe(m))
                        ) { Text(m.etiqueta, fontWeight = FontWeight.Bold) }
                    } else {
                        OutlinedButton(
                            onClick = { vm.fijarModalidad(m) },
                            modifier = Modifier.weight(1f).height(AlturaBoton)
                        ) { Text(m.etiqueta) }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Total", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                Text(carrito.total.dinero(), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
            }
            Button(
                onClick = onCobrar,
                enabled = carrito.lineas.isNotEmpty() && carrito.modalidad != null,
                modifier = Modifier.fillMaxWidth().height(60.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
            ) { Text("COBRAR", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp) }
            if (carrito.lineas.isNotEmpty() && carrito.modalidad == null) {
                Text(
                    "Elige comer aquí o para llevar para poder cobrar",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

/** RF06: cantidad, extras con costo, opciones rápidas (sin cebolla, término…) y nota libre. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PersonalizarDialog(producto: Producto, onCerrar: () -> Unit, onAgregar: (LineaPedido) -> Unit) {
    var cantidad by remember { mutableStateOf(1) }
    val extras = remember { mutableStateListOf<Modificador>() }
    val rapidas = remember { mutableStateListOf<String>() }
    val opciones = remember(producto.categoria) { opcionesRapidas(producto.categoria) }
    var nota by remember { mutableStateOf("") }

    val subtotalUnidad = producto.precio + extras.sumOf { it.precioExtra }

    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text(producto.nombre, fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (producto.descripcion.isNotBlank()) Text(producto.descripcion, style = MaterialTheme.typography.bodyMedium)
                Cantidad(cantidad, onMenos = { if (cantidad > 1) cantidad-- }, onMas = { cantidad++ })

                if (producto.modificadores.isNotEmpty()) {
                    Text("Extras", fontWeight = FontWeight.SemiBold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        producto.modificadores.forEach { m ->
                            FilterChip(
                                selected = m in extras,
                                onClick = { if (m in extras) extras.remove(m) else extras.add(m) },
                                label = { Text("${m.nombre} +${m.precioExtra.dinero()}") }
                            )
                        }
                    }
                }

                if (opciones.isNotEmpty()) {
                    Text("Opciones", fontWeight = FontWeight.SemiBold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        opciones.forEach { o ->
                            FilterChip(
                                selected = o in rapidas,
                                onClick = { if (o in rapidas) rapidas.remove(o) else rapidas.add(o) },
                                label = { Text(o) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = nota, onValueChange = { nota = it },
                    label = { Text("Nota para cocina (opcional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val mods = extras.toList() +
                        rapidas.map { Modificador(it, 0.0) } +
                        (if (nota.isNotBlank()) listOf(Modificador(nota.trim(), 0.0)) else emptyList())
                    onAgregar(
                        LineaPedido(
                            productoId = producto.id,
                            nombre = producto.nombre,
                            cantidad = cantidad,
                            precioUnitario = producto.precio,
                            modificadores = mods
                        )
                    )
                },
                modifier = Modifier.height(AlturaBoton)
            ) { Text("Agregar · ${(subtotalUnidad * cantidad).dinero()}", fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onCerrar) { Text("Cancelar") } }
    )
}

/** RF08: tres modalidades de pago, obligatorio elegir una. El método solo se registra (RN-04). */
@Composable
private fun CobroDialog(
    total: Double,
    modalidad: Modalidad?,
    cobrando: Boolean,
    error: String?,
    onConfirmar: (MetodoPago) -> Unit,
    onCerrar: () -> Unit
) {
    var metodo by remember { mutableStateOf<MetodoPago?>(null) }
    AlertDialog(
        onDismissRequest = { if (!cobrando) onCerrar() },
        title = { Text("Cobrar pedido", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(total.dinero(), fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                modalidad?.let { Etiqueta(it.etiqueta, colorDe(it)) }
                Text("Método de pago", fontWeight = FontWeight.SemiBold)
                MetodoPago.entries.forEach { m ->
                    val activo = metodo == m
                    OutlinedButton(
                        onClick = { metodo = m },
                        enabled = !cobrando,
                        modifier = Modifier.fillMaxWidth().height(AlturaBoton),
                        border = BorderStroke(if (activo) 3.dp else 1.dp, if (activo) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outline)
                    ) {
                        Text(
                            (if (activo) "✔ " else "") + m.etiqueta,
                            fontWeight = if (activo) FontWeight.ExtraBold else FontWeight.Normal
                        )
                    }
                }
                Text(
                    "El cobro con tarjeta o transferencia se valida fuera de la app; aquí solo se registra.",
                    style = MaterialTheme.typography.bodySmall
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            Button(
                onClick = { metodo?.let(onConfirmar) },
                enabled = metodo != null && !cobrando,
                modifier = Modifier.height(AlturaBoton),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
            ) {
                if (cobrando) CircularProgressIndicator(Modifier.height(24.dp), color = Color.White, strokeWidth = 2.dp)
                else Text("Confirmar cobro", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { TextButton(onClick = onCerrar, enabled = !cobrando) { Text("Cancelar") } }
    )
}

/** RF10 + RF13: folio asignado y ticket digital opcional (WhatsApp/correo) sin guardar contactos. */
@Composable
private fun ComprobanteDialog(pedido: Pedido, negocioNombre: String, onCerrar: () -> Unit) {
    val contexto = LocalContext.current
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Pago registrado ✔", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text("Orden", style = MaterialTheme.typography.titleMedium)
                Text("#${pedido.folio}", fontSize = 56.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                Etiqueta(pedido.modalidad.etiqueta, colorDe(pedido.modalidad))
                Text("${pedido.total.dinero()} · ${pedido.metodoPago.etiqueta}")
                Text("Ya se envió a cocina.", style = MaterialTheme.typography.bodySmall)
                OutlinedButton(
                    onClick = {
                        val envio = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "Ticket $negocioNombre · Orden #${pedido.folio}")
                            putExtra(Intent.EXTRA_TEXT, Reglas.textoTicket(negocioNombre, pedido))
                        }
                        contexto.startActivity(Intent.createChooser(envio, "Enviar ticket por…"))
                    },
                    modifier = Modifier.fillMaxWidth().height(AlturaBoton)
                ) { Text("Compartir ticket (WhatsApp / correo)") }
            }
        },
        confirmButton = {
            Button(onClick = onCerrar, modifier = Modifier.height(AlturaBoton)) { Text("Listo, nuevo pedido") }
        }
    )
}
