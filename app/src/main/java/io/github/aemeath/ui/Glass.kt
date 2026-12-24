package io.github.aemeath.ui

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.aemeath.data.AppSettings
import io.github.aemeath.glass.backdrop.backdrops.LayerBackdrop
import io.github.aemeath.glass.backdrop.backdrops.rememberLayerBackdrop
import io.github.aemeath.glass.backdrop.drawBackdrop
import io.github.aemeath.glass.backdrop.effects.blur
import io.github.aemeath.glass.backdrop.effects.lens
import io.github.aemeath.glass.backdrop.effects.vibrancy
import kotlin.math.min

/*
 * Cristal líquido, el mismo de Shorekeeper (biblioteca Backdrop de Kyant0, Apache 2.0).
 * El fondo del cielo se graba en una capa y cada panel la difumina y la deforma como
 * un vidrio, con el borde iluminado. Necesita Android 13 o superior.
 */

/** El fondo que muestrea el cristal. Lo graba [AppBackground]. */
class GlassSlot(val backdrop: LayerBackdrop) {
    /** Pasa a true cuando el fondo ya está en pantalla y se puede muestrear. */
    var active by mutableStateOf(false)
}

val LocalGlass = staticCompositionLocalOf<GlassSlot?> { null }

/** El cristal líquido funciona en este teléfono (Android 13+). */
val glassSupported: Boolean get() = Build.VERSION.SDK_INT >= 33

/** Da a su contenido un fondo propio para el cristal. */
@Composable
fun GlassScope(content: @Composable () -> Unit) {
    val backdrop = rememberLayerBackdrop()
    val slot = remember(backdrop) { GlassSlot(backdrop) }
    CompositionLocalProvider(LocalGlass provides slot, content = content)
}

/** ¿Hay que dibujar cristal líquido ahora mismo? */
@Composable
fun glassActive(): Boolean {
    val on by AppSettings.glass.collectAsState()
    val slot = LocalGlass.current
    return on && glassSupported && slot != null && slot.active
}

/**
 * Panel de vidrio. Con el cristal líquido activo difumina y deforma el cielo;
 * si no, es una tarjeta translúcida normal.
 *
 * @param highlight panel destacado (algo sonando, una alerta): toma el tono rosa
 * @param lensStrength cuánto se deforma el borde (1 = normal)
 */
@Composable
fun Modifier.glassPanel(
    corner: Dp = 24.dp,
    highlight: Boolean = false,
    lensStrength: Float = 1f,
): Modifier {
    val shape = RoundedCornerShape(corner)
    val colors = MaterialTheme.colorScheme
    val day = LocalIsDay.current
    val slot = LocalGlass.current
    val tone = if (highlight) colors.primaryContainer else colors.surfaceContainerHigh

    if (glassActive() && slot != null) {
        val density = LocalDensity.current
        // El fondo se procesa a un tercio de resolución: el desenfoque lo disimula y va más fluido
        val scale = 0.33f
        val blurPx = with(density) { 6.dp.toPx() } * scale
        val bandPx = with(density) { 18.dp.toPx() } * scale
        val amountPx = with(density) { 26.dp.toPx() } * scale * lensStrength
        val fill = tone.copy(alpha = if (day) 0.52f else if (highlight) 0.5f else 0.36f)
        return this.drawBackdrop(
            backdrop = slot.backdrop,
            shape = { shape },
            effects = {
                vibrancy()
                blur(blurPx)
                lens(min(bandPx, min(size.width, size.height) / 2f), amountPx, depthEffect = true, chromaticAberration = true)
            },
            onDrawSurface = { drawRect(fill) },
            backdropScale = scale,
        )
    }

    // Sin cristal líquido: tarjeta translúcida con un degradado suave
    val top = if (day) 0.80f else 0.82f
    val bottom = if (day) 0.70f else 0.70f
    return this
        .clip(shape)
        .background(
            Brush.verticalGradient(
                if (highlight) {
                    listOf(colors.primaryContainer.copy(alpha = top + 0.06f), colors.surfaceContainerHigh.copy(alpha = top))
                } else {
                    listOf(colors.surfaceContainerHigh.copy(alpha = top), colors.surfaceContainer.copy(alpha = bottom))
                },
            ),
        )
        .border(1.dp, if (day) Color.White.copy(alpha = 0.7f) else colors.outline.copy(alpha = 0.35f), shape)
}
