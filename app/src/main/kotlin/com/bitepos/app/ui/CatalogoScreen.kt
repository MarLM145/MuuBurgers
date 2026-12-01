package com.bitepos.app.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bitepos.app.data.ImagenUtil
import com.bitepos.app.domain.Modificador
import com.bitepos.app.domain.Producto
import com.bitepos.app.domain.dinero
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** RF05: alta, edición y baja de productos con precio, descripción, foto y extras. */
@Composable
fun CatalogoScreen(vm: AdminVM) {
    val productos by vm.productos.collectAsStateWithLifecycle()
    var editando by remember { mutableStateOf<Producto?>(null) }
    var creando by remember { mutableStateOf(false) }
    var porEliminar by remember { mutableStateOf<Producto?>(null) }

    Box(Modifier.fillMaxSize()) {
        if (productos.isEmpty()) {
            Column(
                Modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Aún no hay productos en el menú", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Puedes cargar un menú de ejemplo de hamburguesería y editarlo, o crear los productos uno por uno.",
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
                Button(onClick = vm::cargarMenuEjemplo, modifier = Modifier.height(AlturaBoton)) {
                    Text("Cargar menú de ejemplo")
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(12.dp, 12.dp, 12.dp, 96.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(
                    productos.sortedWith(compareBy({ it.categoria }, { it.nombre })),
                    key = { it.id }
                ) { p ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            FotoProducto(
                                p.imagenBase64, p.categoria,
                                Modifier.size(64.dp)
                            )
                            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                Text(p.nombre, fontWeight = FontWeight.Bold)
                                Text("${p.categoria} · ${p.modificadores.size} extras", style = MaterialTheme.typography.bodySmall)
                                Text(p.precio.dinero(), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.ExtraBold)
                            }
                            IconButton(onClick = { editando = p }) { Icon(Icons.Default.Edit, contentDescription = "Editar") }
                            IconButton(onClick = { porEliminar = p }) {
                                Icon(Icons.Default.Delete, contentDescription = "Eliminar", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
        ExtendedFloatingActionButton(
            onClick = { creando = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
            icon = { Icon(Icons.Default.Add, contentDescription = null) },
            text = { Text("Nuevo producto") }
        )
    }

    if (creando || editando != null) {
        ProductoEditor(
            inicial = editando,
            categoriasExistentes = productos.map { it.categoria },
            onGuardar = { vm.guardarProducto(it); creando = false; editando = null },
            onCerrar = { creando = false; editando = null }
        )
    }

    porEliminar?.let { p ->
        AlertDialog(
            onDismissRequest = { porEliminar = null },
            title = { Text("¿Eliminar producto?") },
            text = { Text("\"${p.nombre}\" dejará de aparecer en el menú. Las ventas ya registradas no se modifican.") },
            confirmButton = {
                TextButton(onClick = { vm.eliminarProducto(p.id); porEliminar = null }) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { porEliminar = null }) { Text("Cancelar") } }
        )
    }
}

private data class ModEdicion(val nombre: String, val precio: String)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProductoEditor(
    inicial: Producto?,
    categoriasExistentes: List<String>,
    onGuardar: (Producto) -> Unit,
    onCerrar: () -> Unit
) {
    val contexto = LocalContext.current
    val alcance = rememberCoroutineScope()

    var nombre by remember { mutableStateOf(inicial?.nombre.orEmpty()) }
    var descripcion by remember { mutableStateOf(inicial?.descripcion.orEmpty()) }
    var precio by remember { mutableStateOf(inicial?.precio?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() }.orEmpty()) }
    var categoria by remember { mutableStateOf(inicial?.categoria ?: "Hamburguesas") }
    var foto by remember { mutableStateOf(inicial?.imagenBase64.orEmpty()) }
    val extras = remember {
        mutableStateListOf<ModEdicion>().apply {
            inicial?.modificadores?.forEach { add(ModEdicion(it.nombre, it.precioExtra.toString())) }
        }
    }

    val selectorFoto = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            alcance.launch {
                val nueva = withContext(Dispatchers.IO) { ImagenUtil.desdeUri(contexto, uri) }
                if (nueva != null) foto = nueva
            }
        }
    }

    val precioNumero = precio.replace(',', '.').toDoubleOrNull()
    val valido = nombre.isNotBlank() && precioNumero != null && precioNumero >= 0 && categoria.isNotBlank()
    val sugeridas = (listOf("Hamburguesas", "Combos", "Papas", "Bebidas") + categoriasExistentes).distinct()

    Dialog(onDismissRequest = onCerrar, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth(0.94f).widthIn(max = 560.dp)
        ) {
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    if (inicial == null) "Nuevo producto" else "Editar producto",
                    style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold
                )
                if (inicial != null) Text("ID: ${inicial.id}", style = MaterialTheme.typography.bodySmall)

                Row(verticalAlignment = Alignment.CenterVertically) {
                    FotoProducto(foto, categoria, Modifier.size(96.dp))
                    OutlinedButton(
                        onClick = { selectorFoto.launch("image/*") },
                        modifier = Modifier.padding(start = 12.dp).height(AlturaBoton)
                    ) { Text(if (foto.isBlank()) "Elegir foto" else "Cambiar foto") }
                    if (foto.isNotBlank()) TextButton(onClick = { foto = "" }) { Text("Quitar") }
                }

                OutlinedTextField(
                    value = nombre, onValueChange = { nombre = it }, label = { Text("Nombre comercial") },
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = descripcion, onValueChange = { descripcion = it },
                    label = { Text("Descripción (ingredientes y características)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = precio, onValueChange = { precio = it }, label = { Text("Precio unitario ($)") },
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                Text("Categoría", fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    sugeridas.forEach { c ->
                        FilterChip(selected = categoria == c, onClick = { categoria = c }, label = { Text(c) })
                    }
                }
                OutlinedTextField(
                    value = categoria, onValueChange = { categoria = it }, label = { Text("o escribe otra categoría") },
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )

                Text("Extras / modificadores", fontWeight = FontWeight.SemiBold)
                extras.forEachIndexed { i, m ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = m.nombre, onValueChange = { extras[i] = m.copy(nombre = it) },
                            label = { Text("Extra") }, singleLine = true, modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = m.precio, onValueChange = { extras[i] = m.copy(precio = it) },
                            label = { Text("+$") }, singleLine = true, modifier = Modifier.width(88.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                        )
                        IconButton(onClick = { extras.removeAt(i) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Quitar extra", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
                OutlinedButton(onClick = { extras.add(ModEdicion("", "0")) }) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Text(" Agregar extra")
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onCerrar) { Text("Cancelar") }
                    Button(
                        enabled = valido,
                        modifier = Modifier.height(AlturaBoton),
                        onClick = {
                            onGuardar(
                                Producto(
                                    id = inicial?.id.orEmpty(),
                                    nombre = nombre.trim(),
                                    descripcion = descripcion.trim(),
                                    precio = precioNumero ?: 0.0,
                                    categoria = categoria.trim(),
                                    modificadores = extras
                                        .filter { it.nombre.isNotBlank() }
                                        .map { Modificador(it.nombre.trim(), it.precio.replace(',', '.').toDoubleOrNull() ?: 0.0) },
                                    imagenBase64 = foto
                                )
                            )
                        }
                    ) { Text("Guardar", fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}
