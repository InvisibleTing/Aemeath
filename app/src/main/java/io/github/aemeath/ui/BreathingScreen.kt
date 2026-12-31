package io.github.aemeath.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class Step(val label: String, val seconds: Int, val scale: Float)
private data class BreathPattern(val name: String, val description: String, val steps: List<Step>)

private const val SMALL = 0.55f

private val PATTERNS = listOf(
    BreathPattern(
        "4-7-8",
        "Inhala 4 s, retén 7 s y exhala lentamente 8 s. Repite 4 ciclos al acostarte.",
        listOf(Step("Inhala", 4, 1f), Step("Retén", 7, 1f), Step("Exhala", 8, SMALL)),
    ),
    BreathPattern(
        "Caja",
        "4 s en cada fase: inhala, retén, exhala y pausa. Ayuda a calmar la mente acelerada.",
        listOf(Step("Inhala", 4, 1f), Step("Retén", 4, 1f), Step("Exhala", 4, SMALL), Step("Pausa", 4, SMALL)),
    ),
    BreathPattern(
        "Coherente",
        "Inhala 5 s y exhala 5 s a un ritmo constante, unos minutos seguidos.",
        listOf(Step("Inhala", 5, 1f), Step("Exhala", 5, SMALL)),
    ),
)

@Composable
fun BreathingScreen() {
    var selected by rememberSaveable { mutableIntStateOf(0) }
    var running by remember { mutableStateOf(false) }
    var phase by remember { mutableStateOf("") }
    var count by remember { mutableIntStateOf(0) }
    val scale = remember { Animatable(SMALL) }
    val pattern = PATTERNS[selected]
    val colors = MaterialTheme.colorScheme

    // Mantener la pantalla encendida mientras se practica
    val view = LocalView.current
    DisposableEffect(running) {
        view.keepScreenOn = running
        onDispose { view.keepScreenOn = false }
    }

    LaunchedEffect(running, selected) {
        if (!running) {
            phase = ""
            count = 0
            scale.animateTo(SMALL, tween(700))
            return@LaunchedEffect
        }
        while (true) {
            for (step in pattern.steps) {
                phase = step.label
                launch {
                    scale.animateTo(step.scale, tween(step.seconds * 1000, easing = FastOutSlowInEasing))
                }
                for (s in step.seconds downTo 1) {
                    count = s
                    delay(1000)
                }
            }
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(start = 18.dp, end = 18.dp, top = 8.dp, bottom = bottomSpace()),
    ) {
        PageHeader("Respirar", strap = "Respiración guiada")
        TextTabs(
            items = PATTERNS.map { it.name },
            selected = selected,
            onSelect = {
                selected = it
                running = false
            },
            scroll = false,
        )

        Spacer(Modifier.weight(1f))
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(280.dp)
                .clip(CircleShape)
                .clickable { running = !running },
        ) {
            // Anillo con estrellas: marca el tamaño máximo del círculo
            Canvas(Modifier.fillMaxSize()) {
                val r = size.minDimension / 2 - 4.dp.toPx()
                drawCircle(colors.primary.copy(alpha = 0.35f), r, style = Stroke(1.dp.toPx()))
                for (i in 0 until 8) {
                    val a = i / 8f * 2f * PI.toFloat()
                    drawStar(Offset(center.x + cos(a) * r, center.y + sin(a) * r), 4.dp.toPx(), colors.primary.copy(alpha = 0.7f))
                }
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(10.dp)
                    .graphicsLayer {
                        scaleX = scale.value
                        scaleY = scale.value
                    }
                    .clip(CircleShape)
                    .background(Brush.radialGradient(listOf(Color(0xFFF5A6D3), Color(0xFF9A6FD6), Color(0xFF5A2C80)))),
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    if (running) phase else "Toca para\nempezar",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )
                if (running) {
                    Text("$count", style = AeType.Big, color = Color.White)
                }
            }
        }
        Spacer(Modifier.weight(1f))

        NightCard(spacing = 4.dp) {
            Strap("Cómo se hace")
            Text(pattern.description, style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
        }
        if (running) {
            Spacer(Modifier.height(10.dp))
            AeButton("Detener", onClick = { running = false }, primary = false)
        }
    }
}
