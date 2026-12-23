package io.github.aemeath.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.aemeath.audio.SoundCategory
import io.github.aemeath.audio.SoundType
import io.github.aemeath.data.AppSettings
import io.github.aemeath.data.OpenNight
import io.github.aemeath.data.SleepDiary
import io.github.aemeath.data.SleepNight
import io.github.aemeath.data.TechReport
import io.github.aemeath.playback.SoundController
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val SPANISH: Locale = Locale.forLanguageTag("es")

fun formatClock(time: Long): String = SimpleDateFormat("HH:mm", SPANISH).format(Date(time))

@Composable
fun HomeScreen(onRest: () -> Unit, onOpenDiary: () -> Unit, onOpenSettings: () -> Unit) {
    val sounds by SoundController.sounds.collectAsState()
    val playing by SoundController.isPlaying.collectAsState()
    val timerEndsAt by SoundController.timerEndsAt.collectAsState()
    val openNight by SleepDiary.open.collectAsState()
    val nights by SleepDiary.nights.collectAsState()
    val remaining = rememberRemaining(timerEndsAt)
    var showTimer by remember { mutableStateOf(false) }
    var showSave by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val tipDismissed by AppSettings.batteryTipDismissed.collectAsState()
    val checkTick = rememberNow(5_000L) // vuelve a revisar al regresar de los ajustes del sistema
    val batteryOk = remember(checkTick) { TechReport.isIgnoringBatteryOptimizations(context) }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(96.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item(key = "hero", span = { GridItemSpan(maxLineSpan) }) {
            Hero(lastNight = nights.lastOrNull(), onOpenDiary = onOpenDiary, onOpenSettings = onOpenSettings)
        }
        item(key = "now", span = { GridItemSpan(maxLineSpan) }) {
            NowPlayingCard(
                sounds = sounds,
                playing = playing,
                remaining = remaining,
                onTimer = { showTimer = true },
                onSave = { showSave = true },
                onRest = onRest,
            )
        }
        if (!batteryOk && !tipDismissed) {
            item(key = "battery", span = { GridItemSpan(maxLineSpan) }) {
                NightCard(highlight = true, spacing = 8.dp) {
                    Text("🔋 Que el sonido no se corte de noche", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Tu teléfono podría cerrar Aemeath para ahorrar batería mientras duermes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Pill("Permitir", selected = true, onClick = { requestBatteryExemption(context) }, modifier = Modifier.weight(1f))
                        Pill("Ahora no", selected = false, onClick = { AppSettings.dismissBatteryTip() }, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
        item(key = "night", span = { GridItemSpan(maxLineSpan) }) {
            NightTrackerCard(open = openNight, active = sounds.keys)
        }
        SoundCategory.entries.forEach { category ->
            val inCategory = SoundType.entries.filter { it.category == category }
            val activeCount = inCategory.count { sounds.containsKey(it) }
            item(key = "header_${category.name}", span = { GridItemSpan(maxLineSpan) }) {
                SectionHeader(category.label, trailing = if (activeCount > 0) "$activeCount activo(s)" else null)
            }
            items(inCategory, key = { it.name }) { type ->
                SoundTile(type = type, active = sounds.containsKey(type))
            }
        }
    }

    if (showTimer) TimerDialog(hasTimer = timerEndsAt != null, onDismiss = { showTimer = false })
    if (showSave) SaveMixDialog(onDismiss = { showSave = false })
}

@Composable
private fun Hero(lastNight: SleepNight?, onOpenDiary: () -> Unit, onOpenSettings: () -> Unit) {
    val now = rememberNow(60_000L)
    val hour = Calendar.getInstance().apply { timeInMillis = now }.get(Calendar.HOUR_OF_DAY)
    val greeting = when (hour) {
        in 5..11 -> "Buenos días"
        in 12..18 -> "Buenas tardes"
        else -> "Buenas noches"
    }
    val date = SimpleDateFormat("EEEE d 'de' MMMM", SPANISH).format(Date(now))
        .replaceFirstChar { it.uppercase() }

    Box(
        Modifier
            .fillMaxWidth()
            .height(132.dp),
    ) {
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .padding(start = 4.dp, bottom = 8.dp),
        ) {
            Text(greeting, fontSize = 32.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
            Text(date, fontSize = 15.sp, color = Color(0xFFE6D8F7))
            if (AppSettings.showSeasonal()) {
                Text("¡Felices fiestas! ✨", fontSize = 14.sp, color = Color(0xFFFFD6EC))
            }
        }
        IconButton(onClick = onOpenSettings, modifier = Modifier.align(Alignment.TopEnd)) {
            Icon(Icons.Filled.Settings, contentDescription = "Ajustes", tint = Color.White)
        }
        if (lastNight != null) {
            val color = scoreColor(lastNight.score)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 8.dp, start = 4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xAA12082A))
                    .border(1.dp, color.copy(alpha = 0.7f), RoundedCornerShape(50))
                    .clickable(onClick = onOpenDiary)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text("Última noche ", fontSize = 12.sp, color = Color(0xFFD6DCF5))
                Text("${lastNight.score}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = color)
            }
        }
    }
}

@Composable
private fun NowPlayingCard(
    sounds: Map<SoundType, Float>,
    playing: Boolean,
    remaining: Long?,
    onTimer: () -> Unit,
    onSave: () -> Unit,
    onRest: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val hasSounds = sounds.isNotEmpty()
    NightCard(highlight = playing) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    when {
                        !hasSounds -> "Crea tu mezcla"
                        playing -> "Sonando ahora"
                        else -> "En pausa"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    when {
                        !hasSounds -> "Toca los sonidos de abajo para combinarlos."
                        remaining != null -> "Se apaga en ${formatRemaining(remaining)}"
                        else -> if (sounds.size == 1) "1 sonido" else "${sounds.size} sonidos"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(if (hasSounds) colors.primary else colors.surfaceContainerHighest)
                    .clickable(enabled = hasSounds) { SoundController.togglePlay() },
            ) {
                Text(
                    if (playing) "❚❚" else "▶",
                    fontSize = 24.sp,
                    color = if (hasSounds) colors.onPrimary else colors.onSurfaceVariant,
                )
            }
        }

        if (hasSounds) {
            Spacer(Modifier.height(10.dp))
            sounds.entries.forEach { (type, volume) -> MixerRow(type, volume) }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Pill(
                    if (remaining != null) "⏱ ${formatRemaining(remaining)}" else "⏱ Apagar",
                    selected = remaining != null,
                    onClick = onTimer,
                    modifier = Modifier.weight(1f),
                )
                Pill("💾 Guardar", selected = false, onClick = onSave, modifier = Modifier.weight(1f))
                Pill("🌙 Reposo", selected = false, onClick = onRest, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun MixerRow(type: SoundType, volume: Float) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(type.emoji, fontSize = 20.sp, modifier = Modifier.width(34.dp))
        Column(Modifier.weight(1f)) {
            Text(type.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Slider(
                value = volume,
                onValueChange = { SoundController.setVolume(type, it) },
                valueRange = 0.05f..1f,
                modifier = Modifier.height(30.dp),
            )
        }
        IconButton(onClick = { SoundController.toggle(type) }) {
            Icon(Icons.Filled.Close, contentDescription = "Quitar ${type.label}", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun NightTrackerCard(open: OpenNight?, active: Set<SoundType>) {
    val now = rememberNow(30_000L)
    val colors = MaterialTheme.colorScheme
    NightCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (open != null) "😴" else "📔", fontSize = 28.sp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                if (open != null) {
                    val minutes = ((now - open.start) / 60_000L).toInt().coerceAtLeast(0)
                    Text("Registrando tu noche", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Desde las ${formatClock(open.start)} · ${formatDuration(minutes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                } else {
                    Text("Diario de sueño", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        if (SleepDiary.isNightTime(now)) "Al poner sonidos empieza a registrarse tu noche."
                        else "De noche se registra solo al poner sonidos.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            if (open != null) {
                Pill("Desperté", selected = true, onClick = { CheckInRequest.open() })
            } else {
                Pill("Empezar", selected = false, onClick = { SleepDiary.startNight(active) })
            }
        }
    }
}

@Composable
private fun SoundTile(type: SoundType, active: Boolean) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(20.dp)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (active) colors.primaryContainer.copy(alpha = 0.9f) else colors.surfaceContainer.copy(alpha = 0.72f))
            .border(1.dp, if (active) colors.primary.copy(alpha = 0.7f) else colors.outline.copy(alpha = 0.25f), shape)
            .clickable { SoundController.toggle(type) }
            .padding(vertical = 12.dp, horizontal = 6.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(if (active) colors.primary.copy(alpha = 0.25f) else colors.surfaceContainerHighest),
        ) {
            Text(type.emoji, fontSize = 24.sp)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            type.label,
            fontSize = 12.sp,
            lineHeight = 14.sp,
            textAlign = TextAlign.Center,
            maxLines = 2,
            minLines = 2,
            color = if (active) colors.onPrimaryContainer else colors.onSurface,
        )
    }
}

private val TIMER_OPTIONS = listOf(15, 30, 45, 60, 90, 120)

@Composable
private fun TimerDialog(hasTimer: Boolean, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Apagar después de…") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TIMER_OPTIONS.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        row.forEach { minutes ->
                            Pill(
                                if (minutes < 60) "$minutes min" else formatDuration(minutes),
                                selected = false,
                                onClick = {
                                    SoundController.setTimer(minutes)
                                    onDismiss()
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
                Text(
                    "El sonido se desvanece poco a poco durante los últimos minutos.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cerrar") } },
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
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
