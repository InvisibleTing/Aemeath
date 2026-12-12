package io.github.aemeath.ui

import android.widget.Toast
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.aemeath.audio.SoundType
import io.github.aemeath.playback.SoundController

@Composable
fun SoundsScreen(onRest: () -> Unit) {
    val sounds by SoundController.sounds.collectAsState()
    val playing by SoundController.isPlaying.collectAsState()
    val timerEndsAt by SoundController.timerEndsAt.collectAsState()
    val remaining = rememberRemaining(timerEndsAt)
    var showTimer by remember { mutableStateOf(false) }
    var showSave by remember { mutableStateOf(false) }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(150.dp),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            PlayerHeader(
                sounds = sounds,
                playing = playing,
                remaining = remaining,
                onTimer = { showTimer = true },
                onSave = { showSave = true },
                onRest = onRest,
            )
        }
        items(SoundType.entries, key = { it.name }) { type ->
            SoundCard(type = type, volume = sounds[type])
        }
    }

    if (showTimer) {
        TimerDialog(hasTimer = timerEndsAt != null, onDismiss = { showTimer = false })
    }
    if (showSave) {
        SaveMixDialog(onDismiss = { showSave = false })
    }
}

@Composable
private fun PlayerHeader(
    sounds: Map<SoundType, Float>,
    playing: Boolean,
    remaining: Long?,
    onTimer: () -> Unit,
    onSave: () -> Unit,
    onRest: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val hasSounds = sounds.isNotEmpty()
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 8.dp),
    ) {
        Text("Aemeath", style = MaterialTheme.typography.headlineMedium, color = colors.primary)
        Spacer(Modifier.height(4.dp))
        Text(
            text = if (hasSounds) sounds.keys.joinToString("  ") { it.emoji }
            else "Elige uno o varios sonidos para mezclarlos",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(20.dp))
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(96.dp)
                .clip(CircleShape)
                .background(if (hasSounds) colors.primary else colors.surfaceContainerHighest)
                .clickable(enabled = hasSounds) { SoundController.togglePlay() },
        ) {
            Text(
                text = if (playing) "❚❚" else "▶",
                fontSize = 34.sp,
                color = if (hasSounds) colors.onPrimary else colors.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            HeaderButton(
                text = if (remaining != null) "⏱ ${formatRemaining(remaining)}" else "⏱ Apagar",
                enabled = hasSounds,
                onClick = onTimer,
                modifier = Modifier.weight(1f),
            )
            HeaderButton("💾 Guardar", hasSounds, onSave, Modifier.weight(1f))
            HeaderButton("🌙 Reposo", true, onRest, Modifier.weight(1f))
        }
    }
}

@Composable
private fun HeaderButton(text: String, enabled: Boolean, onClick: () -> Unit, modifier: Modifier) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
        modifier = modifier,
    ) {
        Text(text, fontSize = 13.sp, maxLines = 1)
    }
}

@Composable
private fun SoundCard(type: SoundType, volume: Float?) {
    val colors = MaterialTheme.colorScheme
    val active = volume != null
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(if (active) colors.primaryContainer else colors.surfaceContainerHigh)
            .clickable { SoundController.toggle(type) }
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(type.emoji, fontSize = 26.sp)
            Spacer(Modifier.width(10.dp))
            Text(
                type.label,
                style = MaterialTheme.typography.titleSmall,
                color = if (active) colors.onPrimaryContainer else colors.onSurface,
                maxLines = 2,
            )
        }
        if (volume != null) {
            Slider(
                value = volume,
                onValueChange = { SoundController.setVolume(type, it) },
                valueRange = 0.05f..1f,
            )
        } else {
            Text(
                "Toca para añadir",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(top = 14.dp, bottom = 12.dp),
            )
        }
    }
}

private val TIMER_OPTIONS = listOf(15, 30, 45, 60, 90, 120)

@Composable
private fun TimerDialog(hasTimer: Boolean, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Apagar después de…") },
        text = {
            Column {
                TIMER_OPTIONS.forEach { minutes ->
                    TextButton(
                        onClick = {
                            SoundController.setTimer(minutes)
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(if (minutes < 60) "$minutes minutos" else "${minutes / 60} h ${if (minutes % 60 > 0) "${minutes % 60} min" else ""}".trim())
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "El sonido se desvanece poco a poco durante los últimos minutos.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        },
        dismissButton = {
            if (hasTimer) {
                TextButton(onClick = {
                    SoundController.setTimer(null)
                    onDismiss()
                }) { Text("Quitar") }
            }
        },
    )
}

@Composable
private fun SaveMixDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Guardar mezcla") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(40) },
                label = { Text("Nombre") },
                placeholder = { Text("Mi noche lluviosa") },
                singleLine = true,
            )
        },
        confirmButton = {
            TextButton(onClick = {
                SoundController.saveCurrentMix(name)
                Toast.makeText(context, "Mezcla guardada", Toast.LENGTH_SHORT).show()
                onDismiss()
            }) { Text("Guardar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        },
    )
}
