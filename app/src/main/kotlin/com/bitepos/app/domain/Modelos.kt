package com.bitepos.app.domain

import java.util.UUID

/** RF02: exactamente dos roles operativos. No existe rol de cliente final (RF04). */
enum class Rol { ADMIN, COCINERO }

enum class Modalidad(val etiqueta: String) {
    AQUI("Comer aquí"),
    LLEVAR("Para llevar")
}

enum class MetodoPago(val etiqueta: String) {
    EFECTIVO("Efectivo"),
    TRANSFERENCIA("Transferencia"),
    TARJETA("Tarjeta")
}

enum class EstadoOrden(val etiqueta: String) {
    EN_PREPARACION("En preparación"),
    LISTA("Lista para entrega"),
    ENTREGADA("Entregada")
}

data class Sesion(
    val uid: String,
    val negocioId: String,
    val negocioNombre: String,
    val rol: Rol
)

data class Modificador(val nombre: String, val precioExtra: Double = 0.0)

data class Producto(
    val id: String = "",
    val nombre: String,
    val descripcion: String = "",
    val precio: Double,
    val categoria: String,
    val modificadores: List<Modificador> = emptyList(),
    val imagenBase64: String = ""
)

data class LineaPedido(
    val key: String = UUID.randomUUID().toString(),
    val productoId: String,
    val nombre: String,
    val cantidad: Int,
    val precioUnitario: Double,
    val modificadores: List<Modificador> = emptyList()
) {
    val subtotal: Double
        get() = (precioUnitario + modificadores.sumOf { it.precioExtra }) * cantidad
}

/** Pedido en captura: vive solo en el dispositivo del Administrador hasta que se cobra (RF07). */
data class Carrito(
    val lineas: List<LineaPedido> = emptyList(),
    val modalidad: Modalidad? = null
) {
    val total: Double get() = lineas.sumOf { it.subtotal }
    val unidades: Int get() = lineas.sumOf { it.cantidad }
}

/** Pedido ya cobrado (con montos). Solo lo ve el Administrador. */
data class Pedido(
    val id: String,
    val folio: Int,
    val fechaDia: String,
    val creadoEn: Long,
    val lineas: List<LineaPedido>,
    val total: Double,
    val metodoPago: MetodoPago,
    val modalidad: Modalidad
)

data class LineaCocina(val nombre: String, val cantidad: Int, val modificadores: List<String>)

/** Ticket de cocina: SIN montos ni método de pago (RF17). */
data class TicketCocina(
    val id: String,
    val folio: Int,
    val fechaDia: String,
    val creadoEn: Long,
    val modalidad: Modalidad,
    val estado: EstadoOrden,
    val lineas: List<LineaCocina>
)

data class PedidoConEstado(
    val pedido: Pedido,
    val estado: EstadoOrden,
    val posicionEnFila: Int?
)

data class Corte(
    val efectivo: Double,
    val transferencia: Double,
    val tarjeta: Double,
    val numPedidos: Int
) {
    val total: Double get() = efectivo + transferencia + tarjeta
}

data class VentaProducto(
    val productoId: String,
    val nombre: String,
    val unidades: Int,
    val ingresos: Double
)

data class Analitica(val ranking: List<VentaProducto>, val numPedidos: Int) {
    val masVendido: VentaProducto? get() = ranking.firstOrNull()?.takeIf { it.unidades > 0 }
    val menosVendido: VentaProducto? get() = if (ranking.size > 1) ranking.last() else null
}

enum class Periodo(val etiqueta: String, val diasAtras: Long) {
    HOY("Hoy", 0),
    SIETE("7 días", 6),
    TREINTA("30 días", 29),
    NOVENTA("90 días", 89)
}
