package io.github.aemeath.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.aemeath.R
import io.github.aemeath.data.AppSettings
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/*
 * Animación de entrada (3.8 s), con el mismo ritmo que la de Rover:
 *  1. Un pequeño círculo de puntos crece y se vuelve una tarjeta.
 *  2. Los puntos dibujan una estrella de cuatro puntas.
 *  3. La estrella estalla: destello, rayos, anillos y chispas.
 *  4. Queda una estrella pequeña sobre el nombre AEMEATH.
 *  5. Todo se desvanece y aparece la app.
 * Tocar la pantalla la salta.
 */

private const val TOTAL = 3.8f
private val STAR = Color(0xFFFFE9F4)
private val PINK = Color(0xFFF5A6D3)
private val LILAC = Color(0xFFC9A6FF)
private val NAME = Color(0xFFF7D9E8)

private fun seg(t: Float, a: Float, b: Float) = ((t - a) / (b - a)).coerceIn(0f, 1f)
private fun ease(x: Float) = x * x * (3f - 2f * x)
private fun lerp(a: Float, b: Float, f: Float) = a + (b - a) * f

private class Ray(val angle: Float, val length: Float, val width: Float)
private class Spark(val angle: Float, val speed: Float, val size: Float)
private class BgStar(val x: Float, val y: Float, val r: Float, val phase: Float)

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
    val rays = remember {
        val r = Random(4)
        List(28) { Ray(r.nextFloat() * 2f * PI.toFloat(), 0.5f + r.nextFloat() * 0.6f, 1f + r.nextFloat() * 2.5f) }
    }
    val sparks = remember {
        val r = Random(9)
        List(70) { Spark(r.nextFloat() * 2f * PI.toFloat(), 0.25f + r.nextFloat() * 0.75f, 1f + r.nextFloat() * 1.8f) }
    }
    val stars = remember {
        val r = Random(2)
        List(90) { BgStar(r.nextFloat(), r.nextFloat(), 0.5f + r.nextFloat() * 1.2f, r.nextFloat() * 6.28f) }
    }

    val bgIn = ease(seg(t, 0f, 1.4f))
    val out = 1f - ease(seg(t, 3.2f, TOTAL))
    val nameIn = ease(seg(t, 1.85f, 2.35f))

    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = out }
            .background(Color(0xFF07040F))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinished,
            ),
    ) {
        // El cielo rosa aparece apenas, muy oscuro, detrás de todo
        Image(
            painterResource(R.drawable.app_background),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = 0.22f * bgIn },
        )

        if (AppSettings.showSeasonal()) Snowfall(Modifier.fillMaxSize(), count = 50)

        Canvas(Modifier.fillMaxSize()) {
            val c = Offset(center.x, center.y - 60.dp.toPx())
            val seconds = t

            // Oscurece el centro del cielo para que la estrella no compita con el logo del fondo
            val veil = size.minDimension * 0.55f
            drawCircle(
                Brush.radialGradient(listOf(Color(0xF207040F), Color(0xB307040F), Color.Transparent), center = c, radius = veil),
                radius = veil, center = c,
            )

            // Estrellitas del fondo
            stars.forEach { s ->
                val a = (0.2f + 0.6f * abs(sin(seconds * 2f + s.phase))) * bgIn
                drawCircle(Color.White.copy(alpha = a), radius = s.r * density, center = Offset(s.x * size.width, s.y * size.height))
            }

            drawTile(seconds, c)
            drawBurst(seconds, c, rays, sparks)
            drawEmblem(seconds, c)
        }

        // Nombre con aberración de color al aparecer
        val split = (1f - nameIn) * 6f
        listOf(
            Color(0xFF7FE9FF).copy(alpha = 0.6f * (1f - nameIn)) to -split,
            Color(0xFFFF7FD0).copy(alpha = 0.6f * (1f - nameIn)) to split,
            NAME.copy(alpha = nameIn) to 0f,
        ).forEach { (color, dx) ->
            Text(
                "AEMEATH",
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 30.sp,
                letterSpacing = 10.sp,
                color = color,
                style = TextStyle(shadow = Shadow(PINK.copy(alpha = 0.6f * nameIn), Offset.Zero, 18f)),
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(x = dx.dp, y = 40.dp),
            )
        }
        if (AppSettings.showSeasonal()) {
            Text(
                "Felices fiestas",
                fontFamily = FontFamily.Serif,
                fontSize = 15.sp,
                letterSpacing = 4.sp,
                color = PINK.copy(alpha = nameIn),
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(y = 84.dp),
            )
        }
    }
}

/** Estrella de cuatro puntas con lados curvos. */
private fun sparklePath(c: Offset, r: Float, waist: Float = 0.14f): Path = Path().apply {
    val w = r * waist
    moveTo(c.x, c.y - r)
    quadraticBezierTo(c.x + w, c.y - w, c.x + r, c.y)
    quadraticBezierTo(c.x + w, c.y + w, c.x, c.y + r)
    quadraticBezierTo(c.x - w, c.y + w, c.x - r, c.y)
    quadraticBezierTo(c.x - w, c.y - w, c.x, c.y - r)
    close()
}

/** 1 y 2: círculo de puntos → tarjeta → estrella dibujada con puntos. */
private fun DrawScope.drawTile(t: Float, c: Offset) {
    val grow = ease(seg(t, 0.15f, 0.6f))
    val morph = ease(seg(t, 0.6f, 1.0f))
    val fade = 1f - ease(seg(t, 1.55f, 1.9f))
    if (grow <= 0f || fade <= 0f) return

    val side = lerp(lerp(10.dp.toPx(), 110.dp.toPx(), grow), 150.dp.toPx(), morph)
    val corner = lerp(side / 2f, side * 0.24f, morph)
    val rect = RoundRect(c.x - side / 2f, c.y - side / 2f, c.x + side / 2f, c.y + side / 2f, CornerRadius(corner))
    val clip = Path().apply { addRoundRect(rect) }

    // La estrella "crece" desde el centro a lo largo de la cuadrícula
    val form = ease(seg(t, 1.0f, 1.5f))
    val sharpness = lerp(7f, 1.25f, form)
    val step = 4.5.dp.toPx()
    val half = side / 2f
    val n = (half / step).toInt()
    val faint = ArrayList<Offset>()
    val bright = ArrayList<Offset>()
    for (i in -n..n) for (j in -n..n) {
        val x = i * step
        val y = j * step
        val star = 1f - (sqrt(abs(x) / half) + sqrt(abs(y) / half)) * sharpness
        val p = Offset(c.x + x, c.y + y)
        if (form > 0f && star > 0f) bright.add(p) else faint.add(p)
    }
    clipPath(clip) {
        drawRect(Color(0xFF120A26).copy(alpha = 0.9f * fade))
        drawPoints(faint, PointMode.Points, LILAC.copy(alpha = 0.28f * fade), strokeWidth = 1.3.dp.toPx(), cap = StrokeCap.Round)
        drawPoints(bright, PointMode.Points, STAR.copy(alpha = fade), strokeWidth = 2.4.dp.toPx(), cap = StrokeCap.Round)
    }
    drawPath(clip, PINK.copy(alpha = 0.55f * fade * grow), style = Stroke(1.2.dp.toPx()))
    drawPath(
        Path().apply { addRoundRect(RoundRect(rect.left - 5.dp.toPx(), rect.top - 5.dp.toPx(), rect.right + 5.dp.toPx(), rect.bottom + 5.dp.toPx(), CornerRadius(corner + 5.dp.toPx()))) },
        LILAC.copy(alpha = 0.25f * fade * morph),
        style = Stroke(0.8.dp.toPx()),
    )
}

/** 3: el estallido de luz. */
private fun DrawScope.drawBurst(t: Float, c: Offset, rays: List<Ray>, sparks: List<Spark>) {
    val unit = size.minDimension
    // Destello: crece rápido y luego se encoge hasta el emblema
    val rise = ease(seg(t, 1.45f, 1.62f))
    val settle = ease(seg(t, 1.62f, 2.1f))
    if (rise > 0f && settle < 1f) {
        val r = lerp(lerp(14.dp.toPx(), unit * 0.42f, rise), 26.dp.toPx(), settle)
        val glowR = r * 1.6f
        drawCircle(
            Brush.radialGradient(listOf(PINK.copy(alpha = 0.55f * (1f - settle)), Color.Transparent), center = c, radius = glowR),
            radius = glowR, center = c,
        )
        drawPath(sparklePath(c, r, 0.08f), STAR.copy(alpha = 0.95f))
    }

    // Rayos de luz
    val rayP = seg(t, 1.52f, 2.4f)
    if (rayP > 0f && rayP < 1f) {
        val a = 1f - ease(rayP)
        rays.forEach { ray ->
            val dir = Offset(cos(ray.angle), sin(ray.angle))
            val len = unit * ray.length * (0.4f + 0.6f * ease(rayP))
            drawLine(
                Brush.linearGradient(listOf(STAR.copy(alpha = 0.7f * a), Color.Transparent), start = c, end = c + dir * len),
                c, c + dir * len, strokeWidth = ray.width.dp.toPx(), cap = StrokeCap.Round,
            )
        }
    }

    // Anillos que se expanden
    for (k in 0..2) {
        val p = seg(t, 1.55f + k * 0.12f, 2.6f + k * 0.12f)
        if (p <= 0f || p >= 1f) continue
        drawCircle(
            LILAC.copy(alpha = 0.45f * (1f - p)),
            radius = lerp(40.dp.toPx(), unit * (0.55f + k * 0.12f), ease(p)),
            center = c,
            style = Stroke(1.dp.toPx()),
        )
    }

    // Chispas como estrellas fugaces
    val sp = seg(t, 1.55f, 2.5f)
    if (sp > 0f && sp < 1f) {
        val travel = 1f - (1f - sp) * (1f - sp)
        sparks.forEach { s ->
            val dir = Offset(cos(s.angle), sin(s.angle))
            val head = c + dir * (unit * 0.6f * s.speed * travel)
            val tail = head - dir * (unit * 0.05f * s.speed * (1f - sp))
            drawLine(
                (if (s.speed > 0.6f) STAR else PINK).copy(alpha = 1f - sp),
                tail, head, strokeWidth = s.size.dp.toPx(), cap = StrokeCap.Round,
            )
        }
    }
}

/** 4: la estrella final, con dos destellos pequeños arriba y abajo. */
private fun DrawScope.drawEmblem(t: Float, c: Offset) {
    val a = ease(seg(t, 2.0f, 2.3f))
    if (a <= 0f) return
    val pulse = 1f + 0.04f * sin(t * 4f)
    val r = 26.dp.toPx() * pulse
    drawCircle(
        Brush.radialGradient(listOf(PINK.copy(alpha = 0.35f * a), Color.Transparent), center = c, radius = r * 2.4f),
        radius = r * 2.4f, center = c,
    )
    drawPath(sparklePath(c, r, 0.08f), STAR.copy(alpha = a))
    val small = 6.dp.toPx()
    drawPath(sparklePath(Offset(c.x, c.y - 40.dp.toPx()), small, 0.1f), STAR.copy(alpha = 0.8f * a))
    drawPath(sparklePath(Offset(c.x, c.y + 40.dp.toPx()), small, 0.1f), STAR.copy(alpha = 0.8f * a))
}
