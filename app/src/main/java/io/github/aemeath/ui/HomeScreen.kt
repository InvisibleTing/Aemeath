package io.github.aemeath.ui

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.aemeath.R
import io.github.aemeath.audio.SoundCategory
import io.github.aemeath.audio.SoundType
import io.github.aemeath.data.AppSettings
import io.github.aemeath.data.SleepDiary
import io.github.aemeath.data.TechReport
import io.github.aemeath.data.ThemeMode
import io.github.aemeath.playback.SoundController
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val SPANISH: Locale = Locale.forLanguageTag("es")

fun formatClock(time: Long): String = SimpleDateFormat("HH:mm", SPANISH).format(Date(time))

/** Sonidos de cada categoría, en el orden del catálogo. */
private val SoundCategory.sounds: List<SoundType> get() = SoundType.entries.filter { it.category == this }

/** Pantalla de sonidos: lo que suena arriba y todos los sonidos por categoría. */
@Composable
fun HomeScreen(onRest: () -> Unit, onGo: (Int) -> Unit) {
    val context = LocalContext.current
    val sounds by SoundController.sounds.collectAsState()
    val playing by SoundController.isPlaying.collectAsState()
    val timerEndsAt by SoundController.timerEndsAt.collectAsState()
    val openNight by SleepDiary.open.collectAsState()
    val nights by SleepDiary.nights.collectAsState()
    val tipDismissed by AppSettings.batteryTipDismissed.collectAsState()
    val now = rememberNow(30_000L)
    val batteryOk = remember(now / 30_000L) { TechReport.isIgnoringBatteryOptimizations(context) }
    var category by rememberSaveable { mutableIntStateOf(0) } // 0 = todos
    var showTimer by remember { mutableStateOf(false) }
    var showSave by remember { mutableStateOf(false) }
    val day = LocalIsDay.current

    val categories = SoundCategory.entries
    val shown = if (category == 0) categories else listOf(categories[category - 1])

    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = bottomSpace()),
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        item(key = "header", span = { GridItemSpan(maxLineSpan) }) {
            PageHeader(title = "Aemeath", strap = greetingStrap(now)) {
                RoundButton(
                    icon = if (day) R.drawable.ic_moon else R.drawable.ic_sun,
                    description = if (day) "Modo noche" else "Modo día",
                    onClick = { AppSettings.setThemeMode(if (day) ThemeMode.NIGHT else ThemeMode.DAY) },
                )
            }
        }

        // Noche en curso o la última noche: lleva a la pestaña Dormir
        val open = openNight
        val last = nights.lastOrNull()
        if (open != null || last != null) {
            item(key = "sleep", span = { GridItemSpan(maxLineSpan) }) {
                SleepChip(
                    text = if (open != null) {
                        "Durmiendo desde las ${formatClock(open.start)} · ${formatDuration(((now - open.start) / 60_000L).toInt())}"
                    } else {
                        "Última noche: ${last?.score ?: 0} de 100"
                    },
                    active = open != null,
                    onClick = { onGo(Pages.SLEEP) },
                )
            }
        }

        if (!batteryOk && !tipDismissed) {
            item(key = "battery", span = { GridItemSpan(maxLineSpan) }) { BatteryTip() }
        }

        item(key = "now", span = { GridItemSpan(maxLineSpan) }) {
            NowPlaying(
                sounds = sounds,
                playing = playing,
                timerEndsAt = timerEndsAt,
                onTimer = { showTimer = true },
                onSave = { showSave = true },
                onRest = onRest,
            )
        }

        item(key = "tabs", span = { GridItemSpan(maxLineSpan) }) {
            TextTabs(
                items = listOf("Todos") + categories.map { it.label },
                selected = category,
                onSelect = { category = it },
                modifier = Modifier.padding(top = 6.dp),
            )
        }

        shown.forEach { cat ->
            if (category == 0) {
                item(key = "h_${cat.name}", span = { GridItemSpan(maxLineSpan) }) {
                    val activeCount = cat.sounds.count { it in sounds }
                    SectionTitle(
                        cat.label,
                        strap = categoryStrap(cat),
                        trailing = if (activeCount > 0) "$activeCount sonando" else null,
                    )
                }
            }
            items(cat.sounds, key = { it.name }) { type ->
                SoundTile(type, active = type in sounds)
            }
        }
    }

    if (showTimer) TimerDialog(hasTimer = timerEndsAt != null, onDismiss = { showTimer = false })
    if (showSave) SaveMixDialog(onDismiss = { showSave = false })
}

private fun greetingStrap(now: Long): String {
    val hour = Calendar.getInstance().apply { timeInMillis = now }.get(Calendar.HOUR_OF_DAY)
    val greeting = when (hour) {
        in 5..11 -> "Buenos días"
        in 12..18 -> "Buenas tardes"
        else -> "Buenas noches"
    }
    val date = SimpleDateFormat("EEEE d 'de' MMMM", SPANISH).format(Date(now))
    val season = if (AppSettings.showSeasonal()) " · Felices fiestas" else ""
    return "$greeting · $date$season"
}

private fun categoryStrap(cat: SoundCategory): String = when (cat) {
    SoundCategory.STORM -> "Para la lluvia"
    SoundCategory.NATURE -> "Al aire libre"
    SoundCategory.CALM -> "Para soltar el día"
    SoundCategory.CITY -> "Ruido de fondo"
    SoundCategory.NOISE -> "Para tapar ruidos"
}

@Composable
private fun SleepChip(text: String, active: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .pressable(onClick)
            .glassPanel(corner = 22.dp, highlight = active, lensStrength = 0.6f)
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        IconBadge(if (active) R.drawable.ic_sleeping else R.drawable.ic_night, contentDescription = null, size = 34.dp, active = active)
        Spacer(Modifier.width(12.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = colors.onSurface, modifier = Modifier.weight(1f))
        Text("›", style = MaterialTheme.typography.titleLarge, color = colors.onSurfaceVariant)
    }
}

@Composable
private fun BatteryTip() {
    val context = LocalContext.current
    NightCard(highlight = true, spacing = 10.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(R.drawable.ic_battery, contentDescription = null, size = 36.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Que no se corte de noche", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Tu teléfono podría cerrar Aemeath para ahorrar batería mientras duermes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            AeButton("Permitir", onClick = { requestBatteryExemption(context) }, modifier = Modifier.weight(1f))
            AeButton("Ahora no", onClick = { AppSettings.dismissBatteryTip() }, primary = false, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun NowPlaying(
    sounds: Map<SoundType, Float>,
    playing: Boolean,
    timerEndsAt: Long?,
    onTimer: () -> Unit,
    onSave: () -> Unit,
    onRest: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val remaining = rememberRemaining(timerEndsAt)
    val has = sounds.isNotEmpty()
    NightCard(highlight = playing) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Strap(
                    when {
                        !has -> "Elige tus sonidos"
                        playing && remaining != null -> "Se apaga en ${formatRemaining(remaining)}"
                        playing -> "Sonando ahora"
                        else -> "En pausa"
                    },
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    if (has) sounds.keys.joinToString(" · ") { it.label } else "Toca un sonido para empezar",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(12.dp))
            PlayButton(playing = playing, enabled = has)
        }

        AnimatedVisibility(visible = has, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Column {
                Spacer(Modifier.height(6.dp))
                sounds.forEach { (type, volume) -> MixerRow(type, volume) }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    AeButton(
                        if (remaining != null) formatRemaining(remaining) else "Apagar",
                        onClick = onTimer,
                        icon = R.drawable.ic_timer,
                        primary = remaining != null,
                        modifier = Modifier.weight(1f),
                    )
                    AeButton("Guardar", onClick = onSave, icon = R.drawable.ic_save, primary = false, modifier = Modifier.weight(1f))
                    AeButton("Reposo", onClick = onRest, icon = R.drawable.ic_night, primary = false, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

/** Botón grande de reproducir, con un halo mientras suena. */
@Composable
private fun PlayButton(playing: Boolean, enabled: Boolean) {
    val colors = MaterialTheme.colorScheme
    val halo by animateFloatAsState(if (playing) 1f else 0f, Fluid.spring(0.6f), label = "halo")
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(68.dp)
            .pressable({ SoundController.togglePlay() }, enabled = enabled),
    ) {
        Box(
            Modifier
                .size(68.dp)
                .graphicsLayer {
                    val s = 0.82f + 0.18f * halo
                    scaleX = s
                    scaleY = s
                    alpha = halo
                }
                .clip(CircleShape)
                .background(colors.primary.copy(alpha = 0.22f)),
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(
                    if (enabled) {
                        Brush.linearGradient(listOf(colors.primary, colors.secondary))
                    } else {
                        Brush.linearGradient(listOf(colors.surfaceContainerHighest, colors.surfaceContainerHighest))
                    },
                )
                .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape),
        ) {
            Icon(
                painterResource(if (playing) R.drawable.ic_pause else R.drawable.ic_play),
                contentDescription = if (playing) "Pausar" else "Reproducir",
                tint = if (enabled) colors.onPrimary else colors.onSurfaceVariant,
                modifier = Modifier.size(32.dp),
            )
        }
    }
}

@Composable
private fun MixerRow(type: SoundType, volume: Float) {
    val colors = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        IconBadge(type.icon, contentDescription = null, size = 32.dp)
        Spacer(Modifier.width(8.dp))
        Text(
            type.label,
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width(78.dp),
        )
        StarSlider(
            value = volume,
            onChange = { SoundController.setVolume(type, it) },
            modifier = Modifier.weight(1f),
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .clickable { SoundController.toggle(type) },
        ) {
            Icon(
                painterResource(R.drawable.ic_close),
                contentDescription = "Quitar ${type.label}",
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun SoundTile(type: SoundType, active: Boolean) {
    val colors = MaterialTheme.colorScheme
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .pressable({ SoundController.toggle(type) })
            .glassPanel(corner = 24.dp, highlight = active, lensStrength = 0.7f)
            .padding(vertical = 14.dp, horizontal = 6.dp),
    ) {
        IconBadge(type.icon, contentDescription = null, size = 50.dp, active = active)
        Spacer(Modifier.height(8.dp))
        Text(
            type.label,
            fontSize = 12.sp,
            lineHeight = 14.sp,
            fontFamily = Grotesk,
            textAlign = TextAlign.Center,
            maxLines = 2,
            minLines = 2,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
            color = if (active) colors.onPrimaryContainer else colors.onSurface,
        )
    }
}

private val TIMER_OPTIONS = listOf(15, 30, 45, 60, 90, 120)

@Composable
private fun TimerDialog(hasTimer: Boolean, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { IconBadge(R.drawable.ic_timer, contentDescription = null, size = 44.dp, active = true) },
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
        icon = { IconBadge(R.drawable.ic_save, contentDescription = null, size = 44.dp, active = true) },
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
