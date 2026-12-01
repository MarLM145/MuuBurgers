package com.bitepos.app

import android.app.Application
import com.bitepos.app.data.FirebaseAuthRepositorio
import com.bitepos.app.data.FirestoreCatalogoRepositorio
import com.bitepos.app.data.FirestorePedidosRepositorio
import com.bitepos.app.domain.AuthRepositorio
import com.bitepos.app.domain.CatalogoRepositorio
import com.bitepos.app.domain.PedidosRepositorio
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

/** Contenedor sencillo de dependencias (sin librerías de DI). */
class Contenedor(app: Application) {
    private val db = FirebaseFirestore.getInstance()
    val auth: AuthRepositorio = FirebaseAuthRepositorio(FirebaseAuth.getInstance(), db, app)
    val catalogo: CatalogoRepositorio = FirestoreCatalogoRepositorio(db, app)
    val pedidos: PedidosRepositorio = FirestorePedidosRepositorio(db)
}

class BiteposApp : Application() {
    val contenedor: Contenedor by lazy { Contenedor(this) }
}
