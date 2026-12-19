package io.github.aemeath.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Morado de la noche: el color base detrás de la imagen de fondo. */
val NightBlue = Color(0xFF120A2A)

// Paleta rosa y lavanda, a juego con el cielo de la imagen de fondo
private val NightColors = darkColorScheme(
    primary = Color(0xFFF5A6D3),
    onPrimary = Color(0xFF2A0E33),
    primaryContainer = Color(0xFF5A2C80),
    onPrimaryContainer = Color(0xFFFFE3F3),
    secondary = Color(0xFFCDB4FF),
    onSecondary = NightBlue,
    secondaryContainer = Color(0xFF3B2470),
    onSecondaryContainer = Color(0xFFF1E6FF),
    background = NightBlue,
    onBackground = Color(0xFFF4ECFF),
    surface = NightBlue,
    onSurface = Color(0xFFF4ECFF),
    surfaceVariant = Color(0xFF2A1A55),
    onSurfaceVariant = Color(0xFFD2C3EA),
    surfaceContainer = Color(0xFF1C1240),
    surfaceContainerHigh = Color(0xFF251852),
    surfaceContainerHighest = Color(0xFF2F1F63),
    outline = Color(0xFF8A6CC0),
)

@Composable
fun AemeathTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = NightColors, content = content)
}
