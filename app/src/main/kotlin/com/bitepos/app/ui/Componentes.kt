package com.bitepos.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bitepos.app.data.ImagenUtil
import com.bitepos.app.domain.Modalidad
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private fun emojiDe(categoria: String): String = when (categoria.lowercase()) {
    "hamburguesas" -> "🍔"
    "combos" -> "🍟"
    "papas" -> "🍟"
    "bebidas" -> "🥤"
    "postres" -> "🍦"
    else -> "🍽️"
}

/** Foto del producto (guardada en Base64) o, si no hay, un emoji de la categoría. */
@Composable
fun FotoProducto(base64: String, categoria: String, modifier: Modifier = Modifier) {
    val imagen by produceState<ImageBitmap?>(initialValue = null, key1 = base64) {
        value = if (base64.isBlank()) null
        else withContext(Dispatchers.Default) { ImagenUtil.decodificar(base64)?.asImageBitmap() }
    }
    Box(modifier.background(MaterialTheme.colorScheme.secondaryContainer), contentAlignment = Alignment.Center) {
        val img = imagen
        if (img != null) {
            Image(
                bitmap = img,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(emojiDe(categoria), fontSize = 40.sp)
        }
    }
}

@Composable
fun Etiqueta(texto: String, color: Color, modifier: Modifier = Modifier) {
    Surface(color = color, shape = RoundedCornerShape(50), modifier = modifier) {
        Text(
            texto,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            color = Color.White,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold
        )
    }
}

fun colorDe(m: Modalidad): Color = if (m == Modalidad.AQUI) ColorAqui else ColorLlevar

/** Selector de cantidad con botones grandes (RNF03). */
@Composable
fun Cantidad(valor: Int, onMenos: () -> Unit, onMas: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        IconButton(
            onClick = onMenos,
            modifier = Modifier.size(48.dp),
            colors = IconButtonDefaults.filledTonalIconButtonColors()
        ) { Icon(Icons.Default.Remove, contentDescription = "Menos") }
        Text(
            "$valor",
            modifier = Modifier.padding(horizontal = 14.dp),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        IconButton(
            onClick = onMas,
            modifier = Modifier.size(48.dp),
            colors = IconButtonDefaults.filledTonalIconButtonColors()
        ) { Icon(Icons.Default.Add, contentDescription = "Más") }
    }
}

val AlturaBoton = 56.dp
