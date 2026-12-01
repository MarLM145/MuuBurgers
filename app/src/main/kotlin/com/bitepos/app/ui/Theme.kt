package com.bitepos.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Rojo = Color(0xFFC62828)
val Mostaza = Color(0xFFF9A825)
val Crema = Color(0xFFFFF8F1)
val Cafe = Color(0xFF3E2723)
val Verde = Color(0xFF2E7D32)
val ColorAqui = Color(0xFF1565C0)
val ColorLlevar = Color(0xFFEF6C00)

private val Esquema = lightColorScheme(
    primary = Rojo,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDAD4),
    onPrimaryContainer = Color(0xFF410002),
    secondary = Mostaza,
    onSecondary = Cafe,
    secondaryContainer = Color(0xFFFFE9B0),
    onSecondaryContainer = Cafe,
    tertiary = Verde,
    onTertiary = Color.White,
    background = Crema,
    onBackground = Cafe,
    surface = Color.White,
    onSurface = Cafe,
    surfaceVariant = Color(0xFFFFEDE0),
    onSurfaceVariant = Cafe
)

@Composable
fun BiteposTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Esquema, content = content)
}
