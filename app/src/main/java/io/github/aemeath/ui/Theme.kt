package io.github.aemeath.ui

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import io.github.aemeath.data.AppSettings

/** Morado de la noche: el color base detrás de la imagen de fondo. */
val NightBlue = Color(0xFF120A2A)

/** Lavanda clara del día. */
val DayMist = Color(0xFFF3EEFB)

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
    onBackground = Color(0xFFF7F1FF),
    surface = NightBlue,
    onSurface = Color(0xFFF7F1FF),
    surfaceVariant = Color(0xFF2A1A55),
    onSurfaceVariant = Color(0xFFDCCFF2),
    surfaceContainer = Color(0xFF1C1240),
    surfaceContainerHigh = Color(0xFF251852),
    surfaceContainerHighest = Color(0xFF2F1F63),
    outline = Color(0xFF9A7ED0),
    outlineVariant = Color(0xFF4A3880),
)

// El mismo cielo, de día: lavanda clara con rosa y texto ciruela oscuro
private val DayColors = lightColorScheme(
    primary = Color(0xFFB4407F),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFBD3EA),
    onPrimaryContainer = Color(0xFF4A0F33),
    secondary = Color(0xFF6E52B8),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE6DCFF),
    onSecondaryContainer = Color(0xFF26145A),
    background = DayMist,
    onBackground = Color(0xFF241A38),
    surface = Color(0xFFFBF8FF),
    onSurface = Color(0xFF241A38),
    surfaceVariant = Color(0xFFEAE2F5),
    onSurfaceVariant = Color(0xFF4F4466),
    surfaceContainer = Color(0xFFF6F1FD),
    surfaceContainerHigh = Color(0xFFFFFFFF),
    surfaceContainerHighest = Color(0xFFEDE5F8),
    outline = Color(0xFF9C8DB8),
    outlineVariant = Color(0xFFD5CAE6),
)

/** True cuando la app se ve de día. */
val LocalIsDay = staticCompositionLocalOf { false }

/** Lee el modo día/noche elegido (y la hora, si está en automático). */
@Composable
fun rememberIsDay(): Boolean {
    val mode by AppSettings.themeMode.collectAsState()
    val now = rememberNow(60_000L)
    return remember(mode, now / 60_000L) { AppSettings.isDay(now) }
}

@Composable
fun AemeathTheme(day: Boolean = false, content: @Composable () -> Unit) {
    val colors = if (day) DayColors else NightColors
    MaterialTheme(colorScheme = colors, typography = AemeathTypography) {
        // Color de texto por defecto: sin esto, el texto fuera de una superficie salía negro
        CompositionLocalProvider(
            LocalContentColor provides colors.onBackground,
            LocalIsDay provides day,
            content = content,
        )
    }
}
