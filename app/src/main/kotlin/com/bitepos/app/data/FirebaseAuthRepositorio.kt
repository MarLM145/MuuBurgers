package com.bitepos.app.data

import android.content.Context
import com.bitepos.app.domain.AuthRepositorio
import com.bitepos.app.domain.Rol
import com.bitepos.app.domain.Sesion
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom

/**
 * RF01-RF03. Cada negocio tiene un `negocioId`. Usuarios:
 *  - Administrador: cuenta Firebase (correo + contraseña).
 *  - Cocinero: cuenta Firebase derivada del código del negocio + PIN de 4 dígitos.
 * El documento `usuarios/{uid}` guarda {negocioId, rol}; las reglas de Firestore lo usan para
 * aislar los datos por negocio y por rol.
 */
class FirebaseAuthRepositorio(
    private val auth: FirebaseAuth,
    private val db: FirebaseFirestore,
    private val contexto: Context
) : AuthRepositorio {

    override suspend fun restaurarSesion(): Sesion? = protegido {
        val usuario = auth.currentUser ?: return@protegido null
        try {
            cargarSesion(usuario.uid)
        } catch (e: ErrorApp) {
            auth.signOut()
            null
        }
    }

    override suspend fun iniciarSesionAdmin(email: String, password: String): Sesion = protegido {
        val usuario = auth.signInWithEmailAndPassword(email.trim(), password).await().user
            ?: throw ErrorApp("No se pudo iniciar sesión")
        val sesion = cargarSesion(usuario.uid)
        if (sesion.rol != Rol.ADMIN) {
            auth.signOut()
            throw ErrorApp("Esta cuenta no es de Administrador")
        }
        sesion
    }

    override suspend fun iniciarSesionCocinero(negocioId: String, pin: String): Sesion = protegido {
        val codigo = negocioId.trim().uppercase()
        val usuario = auth.signInWithEmailAndPassword(emailCocinero(codigo), passwordCocinero(codigo, pin)).await().user
            ?: throw ErrorApp("No se pudo iniciar sesión")
        val sesion = cargarSesion(usuario.uid)
        if (sesion.rol != Rol.COCINERO) {
            auth.signOut()
            throw ErrorApp("Esta cuenta no es de Cocinero")
        }
        sesion
    }

    override suspend fun registrarNegocio(
        nombre: String,
        email: String,
        password: String,
        pin: String
    ): Sesion = protegido {
        if (nombre.isBlank()) throw ErrorApp("Escribe el nombre del negocio")
        if (pin.length != 4 || !pin.all { it.isDigit() }) throw ErrorApp("El PIN del cocinero debe tener 4 dígitos")

        val negocioId = generarCodigo()
        val admin = auth.createUserWithEmailAndPassword(email.trim(), password).await().user
            ?: throw ErrorApp("No se pudo crear la cuenta")
        try {
            // La cuenta del cocinero se crea con una segunda instancia de Firebase para no cerrar la sesión del admin.
            val secundaria = authSecundaria()
            val cocinero = try {
                secundaria.createUserWithEmailAndPassword(
                    emailCocinero(negocioId),
                    passwordCocinero(negocioId, pin)
                ).await().user ?: throw ErrorApp("No se pudo crear el acceso del cocinero")
            } finally {
                secundaria.signOut()
            }

            val lote = db.batch()
            lote.set(
                db.collection("negocios").document(negocioId),
                mapOf(
                    "nombre" to nombre.trim(),
                    "adminUid" to admin.uid,
                    "creadoEn" to FieldValue.serverTimestamp()
                )
            )
            lote.set(
                db.collection("usuarios").document(admin.uid),
                mapOf("negocioId" to negocioId, "rol" to Rol.ADMIN.name)
            )
            lote.set(
                db.collection("usuarios").document(cocinero.uid),
                mapOf("negocioId" to negocioId, "rol" to Rol.COCINERO.name)
            )
            lote.commit().await()
            Sesion(admin.uid, negocioId, nombre.trim(), Rol.ADMIN)
        } catch (e: Exception) {
            // Deshacer la cuenta de admin si algo falló a medias (mejor esfuerzo).
            runCatching { admin.delete().await() }
            if (e is CancellationException) throw e
            throw e
        }
    }

    override fun cerrarSesion() {
        auth.signOut()
    }

    private suspend fun cargarSesion(uid: String): Sesion {
        val usuario = db.collection("usuarios").document(uid).get().await()
        val negocioId = usuario.getString("negocioId") ?: throw ErrorApp("Cuenta sin negocio asignado")
        val rol = runCatching { Rol.valueOf(usuario.getString("rol").orEmpty()) }.getOrNull()
            ?: throw ErrorApp("Cuenta sin rol válido")
        val negocio = db.collection("negocios").document(negocioId).get().await()
        return Sesion(uid, negocioId, negocio.getString("nombre") ?: "Mi negocio", rol)
    }

    private fun authSecundaria(): FirebaseAuth {
        val nombre = "registro-cocinero"
        val app = try {
            FirebaseApp.getInstance(nombre)
        } catch (e: IllegalStateException) {
            FirebaseApp.initializeApp(contexto, FirebaseApp.getInstance().options, nombre)
        }
        return FirebaseAuth.getInstance(app)
    }

    private fun generarCodigo(): String {
        val alfabeto = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789" // sin 0/O/1/I para evitar confusiones
        val azar = SecureRandom()
        return (1..6).map { alfabeto[azar.nextInt(alfabeto.length)] }.joinToString("")
    }

    private fun emailCocinero(negocioId: String) = "cocinero.${negocioId.lowercase()}@bitepos.app"
    private fun passwordCocinero(negocioId: String, pin: String) = "$pin${negocioId.uppercase()}"
}
