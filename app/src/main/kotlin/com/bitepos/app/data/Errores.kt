package com.bitepos.app.data

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException

/** Error con mensaje listo para mostrar al usuario. */
class ErrorApp(mensaje: String, causa: Throwable? = null) : Exception(mensaje, causa)

internal fun traducirError(e: Throwable): ErrorApp = when (e) {
    is ErrorApp -> e
    is FirebaseAuthWeakPasswordException -> ErrorApp("La contraseña es muy débil (mínimo 6 caracteres)", e)
    is FirebaseAuthInvalidUserException -> ErrorApp("No existe una cuenta con esos datos", e)
    is FirebaseAuthInvalidCredentialsException -> ErrorApp("Credenciales incorrectas o formato inválido", e)
    is FirebaseAuthUserCollisionException -> ErrorApp("Ese correo ya está registrado", e)
    is FirebaseNetworkException -> ErrorApp("Sin conexión a internet", e)
    is FirebaseFirestoreException -> when (e.code) {
        FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            ErrorApp("Sin permisos para esta operación (revisa las reglas de Firestore)", e)
        FirebaseFirestoreException.Code.UNAVAILABLE ->
            ErrorApp("Sin conexión con el servidor. Intenta de nuevo", e)
        else -> ErrorApp(e.message ?: "Error de base de datos", e)
    }
    else -> ErrorApp(e.message ?: "Error inesperado", e)
}

internal inline fun <T> protegido(bloque: () -> T): T =
    try {
        bloque()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        throw traducirError(e)
    }

/** Mensaje en español listo para la interfaz. */
fun traducirErrorPublico(e: Throwable): String = traducirError(e).message ?: "Error inesperado"
