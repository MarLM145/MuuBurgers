package com.bitepos.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import java.io.ByteArrayOutputStream
import kotlin.math.max

/**
 * Las fotos se reducen (≈480 px, JPEG 80 %) y se guardan como texto Base64 dentro del producto,
 * así no hace falta Firebase Storage. Cada foto pesa unas decenas de KB (límite de Firestore: 1 MB).
 */
object ImagenUtil {
    private const val LADO_MAX = 480

    fun decodificar(base64: String): Bitmap? = runCatching {
        val bytes = Base64.decode(base64, Base64.NO_WRAP)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }.getOrNull()

    fun desdeUri(contexto: Context, uri: Uri): String? = runCatching {
        contexto.contentResolver.openInputStream(uri)?.use { codificar(it.readBytes()) }
    }.getOrNull()

    fun desdeAsset(contexto: Context, ruta: String): String? = runCatching {
        contexto.assets.open(ruta).use { codificar(it.readBytes()) }
    }.getOrNull()

    private fun codificar(bytes: ByteArray): String? {
        val limites = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, limites)
        var muestra = 1
        while (max(limites.outWidth, limites.outHeight) / muestra > LADO_MAX * 2) muestra *= 2
        val opciones = BitmapFactory.Options().apply { inSampleSize = muestra }
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opciones) ?: return null
        val escala = LADO_MAX.toFloat() / max(bitmap.width, bitmap.height)
        val final = if (escala < 1f) {
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * escala).toInt().coerceAtLeast(1),
                (bitmap.height * escala).toInt().coerceAtLeast(1),
                true
            )
        } else bitmap
        val salida = ByteArrayOutputStream()
        final.compress(Bitmap.CompressFormat.JPEG, 80, salida)
        return Base64.encodeToString(salida.toByteArray(), Base64.NO_WRAP)
    }
}
