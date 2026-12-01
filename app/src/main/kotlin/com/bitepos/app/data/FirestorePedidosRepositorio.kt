package com.bitepos.app.data

import com.bitepos.app.domain.EstadoOrden
import com.bitepos.app.domain.LineaPedido
import com.bitepos.app.domain.MetodoPago
import com.bitepos.app.domain.Modalidad
import com.bitepos.app.domain.Pedido
import com.bitepos.app.domain.PedidosRepositorio
import com.bitepos.app.domain.Reglas
import com.bitepos.app.domain.TicketCocina
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await

/**
 * Estructura (todo bajo negocios/{negocioId}, RF01):
 *  - ordenes/{id}   pedido cobrado, con montos (solo Administrador)
 *  - cocina/{id}    ticket sin montos que ve el Cocinero (RF17); mismo id que la orden
 *  - contadores/{yyyy-MM-dd}  último folio del día (RF10)
 */
class FirestorePedidosRepositorio(private val db: FirebaseFirestore) : PedidosRepositorio {

    private fun negocio(id: String) = negocioRef(db, id)

    override suspend fun cobrarYEnviarACocina(
        negocioId: String,
        lineas: List<LineaPedido>,
        metodoPago: MetodoPago,
        modalidad: Modalidad
    ): Pedido = protegido {
        if (lineas.isEmpty()) throw ErrorApp("El pedido está vacío")
        val fecha = Reglas.fechaHoy()
        val total = lineas.sumOf { it.subtotal }
        val raiz = negocio(negocioId)
        val ordenRef = raiz.collection("ordenes").document()
        val cocinaRef = raiz.collection("cocina").document(ordenRef.id)
        val contadorRef = raiz.collection("contadores").document(fecha)

        // Transacción: el folio consecutivo, la orden y el ticket de cocina se crean juntos o no se crean (RF07, RF10).
        val folio: Int = db.runTransaction { tx ->
            val ultimo = tx.get(contadorRef).getLong("ultimo") ?: 0L
            val siguiente = (ultimo + 1).toInt()
            tx.set(contadorRef, mapOf("ultimo" to siguiente))
            tx.set(
                ordenRef,
                mapOf(
                    "folio" to siguiente,
                    "fechaDia" to fecha,
                    "creadoEn" to FieldValue.serverTimestamp(),
                    "lineas" to lineas.map { it.aMapa() },
                    "total" to total,
                    "metodoPago" to metodoPago.name,
                    "modalidad" to modalidad.name
                )
            )
            tx.set(
                cocinaRef,
                mapOf(
                    "folio" to siguiente,
                    "fechaDia" to fecha,
                    "creadoEn" to FieldValue.serverTimestamp(),
                    "modalidad" to modalidad.name,
                    "estado" to EstadoOrden.EN_PREPARACION.name,
                    "lineas" to lineas.map { it.aMapaCocina() }
                )
            )
            siguiente
        }.await()

        Pedido(
            id = ordenRef.id,
            folio = folio,
            fechaDia = fecha,
            creadoEn = System.currentTimeMillis(),
            lineas = lineas,
            total = total,
            metodoPago = metodoPago,
            modalidad = modalidad
        )
    }

    override fun pedidosDelDia(negocioId: String, fechaDia: String): Flow<List<Pedido>> =
        negocio(negocioId).collection("ordenes").whereEqualTo("fechaDia", fechaDia)
            .enVivo { s -> s.documents.mapNotNull { it.aPedido() } }

    override fun pedidosRango(negocioId: String, desde: String, hasta: String): Flow<List<Pedido>> =
        negocio(negocioId).collection("ordenes")
            .whereGreaterThanOrEqualTo("fechaDia", desde)
            .whereLessThanOrEqualTo("fechaDia", hasta)
            .enVivo { s -> s.documents.mapNotNull { it.aPedido() } }

    override fun cocinaDelDia(negocioId: String, fechaDia: String): Flow<List<TicketCocina>> =
        negocio(negocioId).collection("cocina").whereEqualTo("fechaDia", fechaDia)
            .enVivo { s -> s.documents.mapNotNull { it.aTicketCocina() } }

    /** Cola del cocinero: todo lo que no se ha entregado, en orden de llegada (FIFO). */
    override fun colaCocina(negocioId: String): Flow<List<TicketCocina>> =
        negocio(negocioId).collection("cocina")
            .whereIn("estado", listOf(EstadoOrden.EN_PREPARACION.name, EstadoOrden.LISTA.name))
            .enVivo { s -> s.documents.mapNotNull { it.aTicketCocina() }.sortedBy { it.creadoEn } }

    override suspend fun marcarLista(negocioId: String, ordenId: String) = protegido {
        negocio(negocioId).collection("cocina").document(ordenId)
            .update("estado", EstadoOrden.LISTA.name).await()
        Unit
    }

    override suspend fun marcarEntregada(negocioId: String, ordenId: String) = protegido {
        negocio(negocioId).collection("cocina").document(ordenId)
            .update("estado", EstadoOrden.ENTREGADA.name).await()
        Unit
    }
}
