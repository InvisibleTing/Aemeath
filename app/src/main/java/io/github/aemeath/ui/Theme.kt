package io.github.aemeath.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val NightBlue = Color(0xFF0A1035)

private val NightColors = darkColorScheme(
    primary = Color(0xFFF2C94C),
    onPrimary = Color(0xFF1A1A2E),
    primaryContainer = Color(0xFF253A9E),
    onPrimaryContainer = Color(0xFFFFF1C7),
    secondary = Color(0xFF9FD8FF),
    onSecondary = NightBlue,
    secondaryContainer = Color(0xFF1C2A6E),
    onSecondaryContainer = Color(0xFFDDEBFF),
    background = NightBlue,
    onBackground = Color(0xFFE6EBFF),
    surface = NightBlue,
    onSurface = Color(0xFFE6EBFF),
    surfaceVariant = Color(0xFF141C52),
    onSurfaceVariant = Color(0xFFB4BEE6),
    surfaceContainer = Color(0xFF0F1745),
    surfaceContainerHigh = Color(0xFF16205A),
    surfaceContainerHighest = Color(0xFF1D296B),
    outline = Color(0xFF4A5AA8),
)

@Composable
fun AemeathTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = NightColors, content = content)
}
