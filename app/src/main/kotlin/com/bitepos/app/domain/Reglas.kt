package com.bitepos.app.domain

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Reglas puras del negocio (sin Android ni Firebase): fáciles de probar y de reutilizar. */
object Reglas {

    private val formatoTicket = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")

    fun fechaHoy(): String = LocalDate.now().toString()

    /** RF14: une pedidos cobrados con su estado en cocina y calcula la posición en la fila. */
    fun armarTablero(pedidos: List<Pedido>, tickets: List<TicketCocina>): List<PedidoConEstado> {
        val porId = tickets.associateBy { it.id }
        fun estadoDe(p: Pedido) = porId[p.id]?.estado ?: EstadoOrden.EN_PREPARACION

        val posiciones = pedidos
            .filter { estadoDe(it) == EstadoOrden.EN_PREPARACION }
            .sortedBy { it.creadoEn }
            .mapIndexed { i, p -> p.id to i + 1 }
            .toMap()

        fun prioridad(e: EstadoOrden) = when (e) {
            EstadoOrden.LISTA -> 0
            EstadoOrden.EN_PREPARACION -> 1
            EstadoOrden.ENTREGADA -> 2
        }

        return pedidos
            .map { PedidoConEstado(it, estadoDe(it), posiciones[it.id]) }
            .sortedWith(
                compareBy<PedidoConEstado> { prioridad(it.estado) }
                    .thenBy { if (it.estado == EstadoOrden.ENTREGADA) -it.pedido.creadoEn else it.pedido.creadoEn }
            )
    }

    /** RF15: acumulado por método de pago + total consolidado. */
    fun calcularCorte(pedidos: List<Pedido>): Corte {
        fun suma(m: MetodoPago) = pedidos.filter { it.metodoPago == m }.sumOf { it.total }
        return Corte(
            efectivo = suma(MetodoPago.EFECTIVO),
            transferencia = suma(MetodoPago.TRANSFERENCIA),
            tarjeta = suma(MetodoPago.TARJETA),
            numPedidos = pedidos.size
        )
    }

    /** RF16: unidades por producto en el periodo (opcionalmente solo un día de la semana). */
    fun calcularAnalitica(pedidos: List<Pedido>, productos: List<Producto>, dia: DayOfWeek?): Analitica {
        val filtrados = if (dia == null) pedidos
        else pedidos.filter { LocalDate.parse(it.fechaDia).dayOfWeek == dia }

        val unidades = HashMap<String, Int>()
        val ingresos = HashMap<String, Double>()
        val nombres = HashMap<String, String>()
        for (p in filtrados) {
            for (l in p.lineas) {
                unidades[l.productoId] = (unidades[l.productoId] ?: 0) + l.cantidad
                ingresos[l.productoId] = (ingresos[l.productoId] ?: 0.0) + l.subtotal
                nombres[l.productoId] = l.nombre
            }
        }
        val catalogo = productos.associateBy { it.id }
        val ids = unidades.keys + productos.map { it.id }
        val ranking = ids.toSet()
            .map { id ->
                VentaProducto(
                    productoId = id,
                    nombre = catalogo[id]?.nombre ?: nombres[id] ?: id,
                    unidades = unidades[id] ?: 0,
                    ingresos = ingresos[id] ?: 0.0
                )
            }
            .sortedWith(compareByDescending<VentaProducto> { it.unidades }.thenBy { it.nombre })
        return Analitica(ranking, filtrados.size)
    }

    /** RF13: texto del comprobante. No contiene ni guarda datos del cliente (RF04). */
    fun textoTicket(negocio: String, p: Pedido): String = buildString {
        appendLine("🍔 $negocio")
        appendLine("Orden #${p.folio} · ${p.modalidad.etiqueta}")
        appendLine(formatoTicket.format(Instant.ofEpochMilli(p.creadoEn).atZone(ZoneId.systemDefault())))
        appendLine("--------------------")
        p.lineas.forEach { l ->
            appendLine("${l.cantidad} x ${l.nombre}  ${l.subtotal.dinero()}")
            l.modificadores.forEach { m ->
                val extra = if (m.precioExtra > 0) " (+${m.precioExtra.dinero()})" else ""
                appendLine("   · ${m.nombre}$extra")
            }
        }
        appendLine("--------------------")
        appendLine("TOTAL: ${p.total.dinero()}")
        appendLine("Pago: ${p.metodoPago.etiqueta}")
        append("¡Gracias por tu compra!")
    }
}
