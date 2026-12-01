package com.bitepos.app.data

import com.bitepos.app.domain.EstadoOrden
import com.bitepos.app.domain.LineaCocina
import com.bitepos.app.domain.LineaPedido
import com.bitepos.app.domain.MetodoPago
import com.bitepos.app.domain.Modalidad
import com.bitepos.app.domain.Modificador
import com.bitepos.app.domain.Pedido
import com.bitepos.app.domain.Producto
import com.bitepos.app.domain.TicketCocina
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior

// ---------- Producto ----------

internal fun Producto.aMapa(): Map<String, Any> = mapOf(
    "nombre" to nombre,
    "descripcion" to descripcion,
    "precio" to precio,
    "categoria" to categoria,
    "modificadores" to modificadores.map { mapOf("nombre" to it.nombre, "precioExtra" to it.precioExtra) },
    "imagenBase64" to imagenBase64
)

private fun Map<*, *>.aModificador() = Modificador(
    nombre = this["nombre"] as? String ?: "",
    precioExtra = (this["precioExtra"] as? Number)?.toDouble() ?: 0.0
)

internal fun DocumentSnapshot.aProducto() = Producto(
    id = id,
    nombre = getString("nombre").orEmpty(),
    descripcion = getString("descripcion").orEmpty(),
    precio = getDouble("precio") ?: 0.0,
    categoria = getString("categoria") ?: "Otros",
    modificadores = (get("modificadores") as? List<*>).orEmpty()
        .mapNotNull { (it as? Map<*, *>)?.aModificador() },
    imagenBase64 = getString("imagenBase64").orEmpty()
)

// ---------- Pedido (con montos: solo Administrador) ----------

internal fun LineaPedido.aMapa(): Map<String, Any> = mapOf(
    "productoId" to productoId,
    "nombre" to nombre,
    "cantidad" to cantidad,
    "precioUnitario" to precioUnitario,
    "modificadores" to modificadores.map { mapOf("nombre" to it.nombre, "precioExtra" to it.precioExtra) }
)

private fun Map<*, *>.aLinea() = LineaPedido(
    productoId = this["productoId"] as? String ?: "",
    nombre = this["nombre"] as? String ?: "",
    cantidad = (this["cantidad"] as? Number)?.toInt() ?: 1,
    precioUnitario = (this["precioUnitario"] as? Number)?.toDouble() ?: 0.0,
    modificadores = (this["modificadores"] as? List<*>).orEmpty()
        .mapNotNull { (it as? Map<*, *>)?.aModificador() }
)

private fun DocumentSnapshot.creadoEnMillis(): Long =
    getTimestamp("creadoEn", ServerTimestampBehavior.ESTIMATE)?.toDate()?.time ?: System.currentTimeMillis()

internal fun DocumentSnapshot.aPedido(): Pedido? {
    val folio = getLong("folio")?.toInt() ?: return null
    val metodo = runCatching { MetodoPago.valueOf(getString("metodoPago").orEmpty()) }.getOrNull() ?: return null
    val modalidad = runCatching { Modalidad.valueOf(getString("modalidad").orEmpty()) }.getOrNull() ?: return null
    return Pedido(
        id = id,
        folio = folio,
        fechaDia = getString("fechaDia").orEmpty(),
        creadoEn = creadoEnMillis(),
        lineas = (get("lineas") as? List<*>).orEmpty().mapNotNull { (it as? Map<*, *>)?.aLinea() },
        total = getDouble("total") ?: 0.0,
        metodoPago = metodo,
        modalidad = modalidad
    )
}

// ---------- Ticket de cocina (sin montos) ----------

internal fun LineaPedido.aMapaCocina(): Map<String, Any> = mapOf(
    "nombre" to nombre,
    "cantidad" to cantidad,
    "modificadores" to modificadores.map { it.nombre }
)

internal fun DocumentSnapshot.aTicketCocina(): TicketCocina? {
    val folio = getLong("folio")?.toInt() ?: return null
    val modalidad = runCatching { Modalidad.valueOf(getString("modalidad").orEmpty()) }.getOrNull() ?: return null
    val estado = runCatching { EstadoOrden.valueOf(getString("estado").orEmpty()) }.getOrNull() ?: return null
    val lineas = (get("lineas") as? List<*>).orEmpty().mapNotNull { item ->
        val m = item as? Map<*, *> ?: return@mapNotNull null
        LineaCocina(
            nombre = m["nombre"] as? String ?: "",
            cantidad = (m["cantidad"] as? Number)?.toInt() ?: 1,
            modificadores = (m["modificadores"] as? List<*>).orEmpty().filterIsInstance<String>()
        )
    }
    return TicketCocina(
        id = id,
        folio = folio,
        fechaDia = getString("fechaDia").orEmpty(),
        creadoEn = creadoEnMillis(),
        modalidad = modalidad,
        estado = estado,
        lineas = lineas
    )
}
