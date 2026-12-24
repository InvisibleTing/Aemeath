package io.github.aemeath.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import kotlin.math.sin
import kotlin.random.Random

private class Flake(
    val x: Float,
    val y0: Float,
    val speed: Float,
    val radius: Float,
    val sway: Float,
    val phase: Float,
    val alpha: Float,
    val star: Boolean,
)

/**
 * Nieve navideña: copos y estrellitas que caen despacio.
 * Solo se muestra en temporada (1 de diciembre al 6 de enero) si está activada en Ajustes.
 */
@Composable
fun Snowfall(modifier: Modifier = Modifier, count: Int = 36) {
    var t by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val start = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            t = (now - start) / 1_000_000_000f
        }
    }
    val flakes = remember {
        val r = Random(12)
        List(count) {
            Flake(
                x = r.nextFloat(),
                y0 = r.nextFloat(),
                speed = 0.025f + r.nextFloat() * 0.05f,
                radius = 1.2f + r.nextFloat() * 2.2f,
                sway = 0.4f + r.nextFloat() * 0.8f,
                phase = r.nextFloat() * 6.28f,
                alpha = 0.35f + r.nextFloat() * 0.5f,
                star = r.nextFloat() < 0.18f,
            )
        }
    }
    // De día la nieve blanca no se vería sobre el cielo claro: va en rosa
    val day = LocalIsDay.current
    val flakeColor = if (day) Color(0xFFD982B5) else Color.White
    val starColor = if (day) Color(0xFFB98AE6) else Color(0xFFFFE9F4)
    Canvas(modifier) {
        flakes.forEach { f ->
            val y = (((f.y0 + t * f.speed) % 1.1f) - 0.05f) * size.height
            val x = (f.x + 0.025f * sin(t * f.sway + f.phase)) * size.width
            val color = flakeColor.copy(alpha = f.alpha)
            if (f.star) {
                val r = f.radius * density * 2.4f
                val w = r * 0.18f
                val star = Path().apply {
                    moveTo(x, y - r)
                    quadraticBezierTo(x + w, y - w, x + r, y)
                    quadraticBezierTo(x + w, y + w, x, y + r)
                    quadraticBezierTo(x - w, y + w, x - r, y)
                    quadraticBezierTo(x - w, y - w, x, y - r)
                    close()
                }
                drawPath(star, starColor.copy(alpha = f.alpha))
            } else {
                drawCircle(color, radius = f.radius * density, center = Offset(x, y))
            }
        }
    }
}
