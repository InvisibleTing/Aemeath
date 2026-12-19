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
            .padding(24.dp),
    ) {
        Text("Respiración guiada", style = MaterialTheme.typography.headlineSmall, color = colors.primary)
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            PATTERNS.forEachIndexed { index, p ->
                val onClick = {
                    selected = index
                    running = false
                }
                val padding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                if (index == selected) {
                    Button(onClick = onClick, contentPadding = padding, modifier = Modifier.weight(1f)) {
                        Text(p.name, maxLines = 1)
                    }
                } else {
                    OutlinedButton(onClick = onClick, contentPadding = padding, modifier = Modifier.weight(1f)) {
                        Text(p.name, maxLines = 1)
                    }
                }
            }
        }

        Spacer(Modifier.weight(1f))
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(270.dp)
                .clip(CircleShape)
                .clickable { running = !running },
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale.value
                        scaleY = scale.value
                    }
                    .clip(CircleShape)
                    .background(Brush.radialGradient(listOf(Color(0xFFF5A6D3), Color(0xFF5A2C80)))),
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    if (running) phase else "Toca para\nempezar",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )
                if (running) {
                    Text("$count", fontSize = 44.sp, color = Color.White)
                }
            }
        }
        Spacer(Modifier.weight(1f))

        Text(
            pattern.description,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (running) {
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = { running = false }) { Text("Detener") }
        }
    }
}
