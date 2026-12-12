package io.github.aemeath.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.aemeath.R
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

/*
 * Animación de entrada (unos 3.8 s):
 *  1. La ilustración aparece ampliada y difuminada como fondo, con estrellas encima.
 *  2. Surge la tarjeta con la ilustración nítida y un resplandor dorado.
 *  3. Debajo aparece el nombre en cursiva y cruzan estrellas fugaces.
 *  4. La tarjeta se expande hasta llenar la pantalla y se desvanece en la app.
 * Tocar la pantalla la salta.
 */

private const val TOTAL = 3.8f
private val GOLD = Color(0xFFF2C94C)
private val CARD = 230.dp
private val CARD_LIFT = (-40).dp

private fun seg(t: Float, a: Float, b: Float) = ((t - a) / (b - a)).coerceIn(0f, 1f)
private fun ease(x: Float) = x * x * (3f - 2f * x)
private fun lerp(a: Float, b: Float, f: Float) = a + (b - a) * f

private class Star(val x: Float, val y: Float, val radius: Float, val phase: Float, val speed: Float)
private class Meteor(val start: Float, val x: Float, val y: Float, val length: Float)

private val METEORS = listOf(
    Meteor(1.0f, 0.85f, 0.10f, 0.35f),
    Meteor(1.5f, 0.95f, 0.30f, 0.30f),
    Meteor(1.9f, 0.70f, 0.05f, 0.25f),
)

@Composable
fun IntroScreen(onFinished: () -> Unit) {
    var t by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val start = withFrameNanos { it }
        while (t < TOTAL) {
            val now = withFrameNanos { it }
            t = (now - start) / 1_000_000_000f
        }
        onFinished()
    }
    val stars = remember {
        val r = Random(8)
        List(140) { Star(r.nextFloat(), r.nextFloat(), 0.4f + r.nextFloat() * 1.4f, r.nextFloat() * 6.28f, 1f + r.nextFloat() * 2f) }
    }
    val art = painterResource(R.drawable.intro_art)

    val bgIn = ease(seg(t, 0f, 0.7f))
    val cardIn = ease(seg(t, 0.3f, 1.2f))
    val nameIn = ease(seg(t, 1.0f, 1.8f))
    val expand = ease(seg(t, 2.5f, 3.3f))
    val out = 1f - ease(seg(t, 3.2f, TOTAL))

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = out }
            .background(Color(0xFF05071A))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinished,
            ),
    ) {
        // Escala que necesita la tarjeta para cubrir toda la pantalla
        val cover = max(maxWidth.value, maxHeight.value) / CARD.value * 1.05f

        // 1. Fondo: la misma ilustración, ampliada, difuminada y oscurecida
        Image(
            art,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = bgIn
                    val s = lerp(1.25f, 1.08f, seg(t, 0f, TOTAL)) // acercamiento lento
                    scaleX = s
                    scaleY = s
                }
                .blur(28.dp),
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xCC05071A), Color(0x8805071A), Color(0xDD05071A)),
                    ),
                ),
        )

        // Estrellas y estrellas fugaces encima del fondo
        Canvas(Modifier.fillMaxSize()) {
            stars.forEach { s ->
                val a = (0.25f + 0.75f * abs(sin(t * s.speed + s.phase))) * bgIn * (1f - expand)
                drawCircle(Color.White.copy(alpha = a), radius = s.radius * density, center = Offset(s.x * size.width, s.y * size.height))
            }
            METEORS.forEach { m ->
                val p = seg(t, m.start, m.start + 0.7f)
                if (p <= 0f || p >= 1f) return@forEach
                val dir = Offset(-0.8f, 0.6f)
                val head = Offset(m.x * size.width, m.y * size.height) + dir * (size.width * 0.6f * p)
                val tail = head - dir * (size.width * m.length * (1f - p * 0.5f))
                val a = sin(p * Math.PI.toFloat())
                drawLine(
                    Brush.linearGradient(listOf(Color.Transparent, Color.White.copy(alpha = a)), start = tail, end = head),
                    tail, head, strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round,
                )
            }
            val glowR = size.minDimension * 0.48f * (0.8f + 0.2f * cardIn)
            val c = Offset(center.x, center.y + CARD_LIFT.toPx())
            drawCircle(
                Brush.radialGradient(listOf(GOLD.copy(alpha = 0.4f * cardIn * (1f - expand)), Color.Transparent), center = c, radius = glowR),
                radius = glowR, center = c,
            )
        }

        // 2 y 4. Tarjeta nítida que al final se expande a pantalla completa
        val corner = lerp(56f, 0f, expand)
        Box(
            Modifier
                .align(Alignment.Center)
                .offset(y = CARD_LIFT * (1f - expand))
                .size(CARD)
                .graphicsLayer {
                    alpha = cardIn
                    val s = lerp(0.85f + 0.15f * cardIn, cover, expand)
                    scaleX = s
                    scaleY = s
                }
                .clip(RoundedCornerShape((corner / lerp(1f, cover, expand)).dp)),
        ) {
            Image(
                art,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }

        // 3. Nombre en cursiva
        Text(
            "Aemeath",
            fontFamily = FontFamily.Cursive,
            fontSize = 54.sp,
            color = Color(0xFFFFF4D6),
            style = TextStyle(shadow = Shadow(GOLD, Offset.Zero, 24f)),
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = CARD_LIFT + CARD / 2 + 52.dp)
                .graphicsLayer {
                    alpha = nameIn * (1f - seg(expand, 0f, 0.4f))
                    translationY = (1f - nameIn) * 30f
                },
        )
    }
}
