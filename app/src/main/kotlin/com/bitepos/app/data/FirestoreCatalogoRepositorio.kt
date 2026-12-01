package com.bitepos.app.data

import android.content.Context
import com.bitepos.app.domain.CatalogoRepositorio
import com.bitepos.app.domain.Producto
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

internal fun negocioRef(db: FirebaseFirestore, negocioId: String) =
    db.collection("negocios").document(negocioId)

/** Convierte un listener en vivo de Firestore en un Flow. */
internal fun <T> Query.enVivo(mapear: (QuerySnapshot) -> T): Flow<T> = callbackFlow {
    val registro = addSnapshotListener { instantanea, error ->
        if (error != null) {
            close(traducirError(error))
        } else if (instantanea != null) {
            trySend(mapear(instantanea))
        }
    }
    awaitClose { registro.remove() }
}

class FirestoreCatalogoRepositorio(
    private val db: FirebaseFirestore,
    private val contexto: Context
) : CatalogoRepositorio {

    private fun coleccion(negocioId: String) = negocioRef(db, negocioId).collection("productos")

    override fun productos(negocioId: String): Flow<List<Producto>> =
        coleccion(negocioId).enVivo { s -> s.documents.map { it.aProducto() } }

    override suspend fun guardar(negocioId: String, producto: Producto) = protegido {
        val ref = if (producto.id.isBlank()) coleccion(negocioId).document() else coleccion(negocioId).document(producto.id)
        ref.set(producto.aMapa()).await()
        Unit
    }

    override suspend fun eliminar(negocioId: String, productoId: String) = protegido {
        coleccion(negocioId).document(productoId).delete().await()
        Unit
    }

    override suspend fun cargarMenuEjemplo(negocioId: String) = protegido {
        val lote = db.batch()
        MenuEjemplo.productos.forEach { ejemplo ->
            val foto = ImagenUtil.desdeAsset(contexto, "menu/${ejemplo.archivoFoto}").orEmpty()
            val producto = Producto(
                nombre = ejemplo.nombre,
                descripcion = ejemplo.descripcion,
                precio = ejemplo.precio,
                categoria = ejemplo.categoria,
                modificadores = ejemplo.extras,
                imagenBase64 = foto
            )
            lote.set(coleccion(negocioId).document(), producto.aMapa())
        }
        lote.commit().await()
        Unit
    }
}
