package io.github.aemeath.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import io.github.aemeath.data.AppSettings
import io.github.aemeath.data.OpenNight
import io.github.aemeath.playback.SoundController
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.ui.res.painterResource
import io.github.aemeath.R
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.aemeath.audio.SoundType
import io.github.aemeath.data.SleepDiary
import io.github.aemeath.data.SleepNight
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.max

private enum class Period(val label: String) { WEEK("Semana"), MONTH("Mes"), YEAR("Año") }

private class Bar(val label: String, val hours: Float?, val score: Int?)

private val ES: Locale = Locale.forLanguageTag("es")

/**
 * Pestaña Dormir: el diario de sueño se enciende y se apaga solo desde aquí,
 * con «Empezar a dormir» y «Desperté». Debajo, las estadísticas y las noches.
 */
@Composable
fun SleepScreen() {
    val nights by SleepDiary.nights.collectAsState()
    val open by SleepDiary.open.collectAsState()
    val startsSounds by AppSettings.sleepStartsSounds.collectAsState()
    var periodIndex by rememberSaveable { mutableStateOf(0) }
    var toDelete by remember { mutableStateOf<SleepNight?>(null) }
    var confirmCancel by remember { mutableStateOf(false) }
    val period = Period.entries[periodIndex]
    val now = rememberNow(if (open != null) 1_000L else 60_000L)

    val windowStart = startOfWindow(period, now)
    val inWindow = nights.filter { it.wake >= windowStart }
    val bars = buildBars(nights, period, now)

    LazyColumn(
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = bottomSpace()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        item { PageHeader("Dormir", strap = "Tu diario de sueño") }

        item {
            SleepToggleCard(
                open = open,
                now = now,
                onStart = {
                    if (startsSounds && SoundController.sounds.value.isNotEmpty()) SoundController.play()
                    SleepDiary.startNight(SoundController.sounds.value.keys)
                },
                onWake = { CheckInRequest.open() },
                onCancel = { confirmCancel = true },
            )
        }

        item {
            GlassGroup {
                SwitchRow(
                    "Poner mis sonidos al empezar",
                    checked = startsSounds,
                    onChange = { AppSettings.setSleepStartsSounds(it) },
                    description = "Suenan los últimos sonidos que elegiste.",
                    icon = R.drawable.ic_headphones,
                    first = true,
                )
            }
        }

        if (nights.isEmpty()) {
            item {
                NightCard(spacing = 6.dp) {
                    Strap("Cómo funciona")
                    Text("Aún no hay noches registradas", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Toca «Empezar a dormir» al acostarte. Al despertar toca «Desperté»: te preguntaremos " +
                            "cómo dormiste y calificaremos tu noche de 0 a 100. Nada empieza solo.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            item { SectionTitle("Tus noches", strap = "Estadísticas") }

            item {
                TextTabs(
                    items = Period.entries.map { it.label },
                    selected = periodIndex,
                    onSelect = { periodIndex = it },
                    scroll = false,
                )
            }

        item { SummaryRow(inWindow, nights) }

        item {
            NightCard {
                Strap("Horas dormidas")
                Text(
                    "La franja clara marca lo recomendado: de 7 a 9 horas.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                SleepChart(bars)
            }
        }

        item { InsightsCard(inWindow) }

            item { SectionTitle("Noches recientes", strap = "Historial", trailing = "${nights.size} en total") }
            items(nights.takeLast(20).reversed(), key = { it.bedtime }) { night ->
                NightRow(night, onDelete = { toDelete = night })
            }
        }
    }

    if (confirmCancel) {
        AlertDialog(
            onDismissRequest = { confirmCancel = false },
            title = { Text("¿Cancelar esta noche?") },
            text = { Text("Se deja de registrar y no se guarda en el diario.") },
            confirmButton = {
                TextButton(onClick = {
                    SleepDiary.discardOpen()
                    confirmCancel = false
                }) { Text("Cancelar noche") }
            },
            dismissButton = { TextButton(onClick = { confirmCancel = false }) { Text("Seguir") } },
        )
    }

    toDelete?.let { night ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("¿Borrar esta noche?") },
            text = { Text("Se quitará del diario y de las estadísticas.") },
            confirmButton = {
                TextButton(onClick = {
                    SleepDiary.delete(night)
                    toDelete = null
                }) { Text("Borrar") }
            },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Cancelar") } },
        )
    }
}

// ---------------- Encendido y apagado ----------------

@Composable
private fun SleepToggleCard(open: OpenNight?, now: Long, onStart: () -> Unit, onWake: () -> Unit, onCancel: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val on = open != null
    val glow by animateFloatAsState(if (on) 1f else 0f, Fluid.spring(0.7f), label = "luna")
    NightCard(highlight = on) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Strap(if (on) "Registrando tu noche" else "Diario apagado")
            Spacer(Modifier.height(14.dp))
            // El botón grande: luna para empezar, sol para despertar
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(132.dp)
                    .pressable(if (on) onWake else onStart),
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val c = center
                    drawCircle(colors.primary.copy(alpha = 0.10f + 0.12f * glow), size.minDimension / 2)
                    drawCircle(colors.primary.copy(alpha = 0.35f + 0.4f * glow), size.minDimension / 2, style = Stroke(1.5.dp.toPx()))
                    // Estrellitas alrededor, más visibles mientras duermes
                    for (i in 0 until 6) {
                        val a = i / 6f * 2f * PI.toFloat() + 0.4f
                        val r = size.minDimension / 2 + 2.dp.toPx()
                        drawStar(
                            Offset(c.x + cos(a) * r, c.y + sin(a) * r),
                            (3f + 2f * glow).dp.toPx(),
                            colors.primary.copy(alpha = 0.4f + 0.6f * glow),
                        )
                    }
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(colors.primary, colors.secondary))),
                ) {
                    Icon(
                        painterResource(if (on) R.drawable.ic_morning else R.drawable.ic_night),
                        contentDescription = null,
                        tint = colors.onPrimary,
                        modifier = Modifier.size(46.dp),
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            if (open != null) {
                val minutes = ((now - open.start) / 60_000L).toInt()
                Text(
                    formatRemaining(now - open.start),
                    style = AeType.Big,
                    color = colors.onSurface,
                )
                Text(
                    "Te acostaste a las ${formatClock(open.start)} · ${formatDuration(minutes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    AeButton("Desperté", onClick = onWake, icon = R.drawable.ic_morning, modifier = Modifier.weight(1f))
                    AeButton("Cancelar", onClick = onCancel, icon = R.drawable.ic_close, primary = false, modifier = Modifier.weight(1f))
                }
            } else {
                Text("Empezar a dormir", style = MaterialTheme.typography.titleLarge, color = colors.onSurface)
                Text(
                    "Toca la luna al acostarte. El diario solo cuenta cuando tú lo enciendes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

// ---------------- Resumen ----------------

@Composable
private fun SummaryRow(inWindow: List<SleepNight>, all: List<SleepNight>) {
    val avgMinutes = if (inWindow.isEmpty()) 0 else inWindow.map { it.asleepMinutes }.average().toInt()
    val avgScore = if (inWindow.isEmpty()) null else inWindow.map { it.score }.average().toInt()
    val streak = all.reversed().takeWhile { it.score >= 70 }.size
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        StatTile("Promedio", if (inWindow.isEmpty()) "—" else "${avgMinutes / 60}h ${avgMinutes % 60}m", Modifier.weight(1f))
        StatTile(
            "Puntuación",
            avgScore?.toString() ?: "—",
            Modifier.weight(1f),
            valueColor = avgScore?.let { scoreColor(it) },
        )
        StatTile("Racha 70+", if (streak == 1) "1 noche" else "$streak noches", Modifier.weight(1f))
    }
}

@Composable
private fun StatTile(title: String, value: String, modifier: Modifier, valueColor: Color? = null) {
    NightCard(modifier = modifier) {
        Text(title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            color = valueColor ?: MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}

// ---------------- Gráfica ----------------

@Composable
private fun SleepChart(bars: List<Bar>) {
    val colors = MaterialTheme.colorScheme
    val band = colors.primary.copy(alpha = 0.10f)
    val guide = colors.outline.copy(alpha = 0.6f)
    val empty = colors.outline.copy(alpha = 0.25f)
    val maxHours = max(10f, bars.maxOfOrNull { it.hours ?: 0f } ?: 0f)

    Canvas(
        Modifier
            .fillMaxWidth()
            .height(160.dp),
    ) {
        val h = size.height
        fun y(hours: Float) = h - hours / maxHours * h
        // Franja recomendada (7 a 9 h) y línea de 8 h
        drawRect(band, topLeft = Offset(0f, y(9f)), size = Size(size.width, y(7f) - y(9f)))
        drawLine(
            guide, Offset(0f, y(8f)), Offset(size.width, y(8f)), strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f)),
        )
        if (bars.isEmpty()) return@Canvas
        val slot = size.width / bars.size
        val barWidth = (slot * 0.62f).coerceAtMost(28.dp.toPx())
        bars.forEachIndexed { i, bar ->
            val x = i * slot + (slot - barWidth) / 2f
            val hours = bar.hours
            if (hours == null || hours <= 0f) {
                drawRoundRect(empty, Offset(x, h - 3.dp.toPx()), Size(barWidth, 3.dp.toPx()), CornerRadius(2.dp.toPx()))
            } else {
                val top = y(hours.coerceAtMost(maxHours))
                drawRoundRect(
                    scoreColor(bar.score ?: 0),
                    Offset(x, top),
                    Size(barWidth, h - top),
                    CornerRadius(barWidth / 2.5f),
                )
            }
        }
    }
    Spacer(Modifier.height(6.dp))
    Row(Modifier.fillMaxWidth()) {
        bars.forEach { bar ->
            Text(
                bar.label,
                fontSize = 10.sp,
                textAlign = TextAlign.Center,
                maxLines = 1,
                color = colors.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

private fun dayStart(time: Long): Long = Calendar.getInstance().apply {
    timeInMillis = time
    set(Calendar.HOUR_OF_DAY, 0)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
}.timeInMillis

private fun startOfWindow(period: Period, now: Long): Long {
    val c = Calendar.getInstance().apply { timeInMillis = dayStart(now) }
    when (period) {
        Period.WEEK -> c.add(Calendar.DAY_OF_YEAR, -6)
        Period.MONTH -> c.add(Calendar.DAY_OF_YEAR, -29)
        Period.YEAR -> {
            c.set(Calendar.DAY_OF_MONTH, 1)
            c.add(Calendar.MONTH, -11)
        }
    }
    return c.timeInMillis
}

/** Agrupa las noches por el día (o mes) en que despertaste. */
private fun buildBars(nights: List<SleepNight>, period: Period, now: Long): List<Bar> {
    val result = ArrayList<Bar>()
    when (period) {
        Period.WEEK, Period.MONTH -> {
            val days = if (period == Period.WEEK) 7 else 30
            val dayFormat = SimpleDateFormat("EEE", ES)
            for (d in days - 1 downTo 0) {
                val c = Calendar.getInstance().apply { timeInMillis = dayStart(now); add(Calendar.DAY_OF_YEAR, -d) }
                val start = c.timeInMillis
                c.add(Calendar.DAY_OF_YEAR, 1)
                val end = c.timeInMillis
                val those = nights.filter { it.wake in start until end }
                val label = if (period == Period.WEEK) {
                    dayFormat.format(Date(start)).take(2).replaceFirstChar { it.uppercase() }
                } else {
                    val dayOfMonth = Calendar.getInstance().apply { timeInMillis = start }.get(Calendar.DAY_OF_MONTH)
                    if (d % 5 == 0) dayOfMonth.toString() else ""
                }
                result += Bar(
                    label,
                    if (those.isEmpty()) null else those.sumOf { it.asleepMinutes } / 60f,
                    if (those.isEmpty()) null else those.map { it.score }.average().toInt(),
                )
            }
        }
        Period.YEAR -> {
            val monthFormat = SimpleDateFormat("MMM", ES)
            for (m in 11 downTo 0) {
                val c = Calendar.getInstance().apply {
                    timeInMillis = dayStart(now)
                    set(Calendar.DAY_OF_MONTH, 1)
                    add(Calendar.MONTH, -m)
                }
                val start = c.timeInMillis
                c.add(Calendar.MONTH, 1)
                val end = c.timeInMillis
                val those = nights.filter { it.wake in start until end }
                result += Bar(
                    monthFormat.format(Date(start)).take(1).uppercase(),
                    if (those.isEmpty()) null else those.map { it.asleepMinutes }.average().toFloat() / 60f,
                    if (those.isEmpty()) null else those.map { it.score }.average().toInt(),
                )
            }
        }
    }
    return result
}

// ---------------- Consejos ----------------

@Composable
private fun InsightsCard(inWindow: List<SleepNight>) {
    if (inWindow.isEmpty()) return
    val lines = ArrayList<Pair<Int, String>>()

    val avgBed = inWindow.map { SleepDiary.bedMinutes(it.bedtime) }.average().toInt()
    val bedClock = (avgBed + 12 * 60) % (24 * 60)
    lines += R.drawable.ic_sleeping to "Sueles acostarte cerca de las %02d:%02d.".format(bedClock / 60, bedClock % 60)

    val avgLatency = inWindow.map { it.latencyMin }.average()
    if (avgLatency >= 40) lines += R.drawable.ic_hourglass to "Tardas en dormirte. La respiración 4-7-8 antes de acostarte puede ayudar."

    val short = inWindow.count { it.asleepMinutes < 6 * 60 }
    if (short > 0) lines += R.drawable.ic_warning to "$short ${if (short == 1) "noche" else "noches"} con menos de 6 horas de sueño."

    // Con qué mezcla duermes mejor (al menos 2 noches con la misma combinación)
    val best = inWindow.filter { it.sounds.isNotEmpty() }
        .groupBy { it.sounds.sorted() }
        .filter { it.value.size >= 2 }
        .maxByOrNull { group -> group.value.map { it.score }.average() }
    if (best != null) {
        val names = best.key.mapNotNull { key -> SoundType.entries.firstOrNull { it.name == key } }
            .joinToString(" + ") { it.label }
        val avg = best.value.map { it.score }.average().toInt()
        lines += R.drawable.ic_headphones to "Duermes mejor con $names (promedio $avg)."
    }

    NightCard {
        Strap("Lo que dicen tus noches")
        Spacer(Modifier.height(8.dp))
        lines.forEach { (icon, line) ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                Icon(painterResource(icon), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text(line, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

// ---------------- Lista ----------------

@Composable
private fun NightRow(night: SleepNight, onDelete: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val date = SimpleDateFormat("EEE d 'de' MMM", ES).format(Date(night.wake)).replaceFirstChar { it.uppercase() }
    NightCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${night.score}",
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = scoreColor(night.score),
                modifier = Modifier.width(52.dp),
            )
            Column(Modifier.weight(1f)) {
                Text(date, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    "${formatClock(night.bedtime)} → ${formatClock(night.wake)} · ${formatDuration(night.asleepMinutes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    repeat(5) { i ->
                        Icon(
                            painterResource(if (i < night.rating) R.drawable.ic_star else R.drawable.ic_star_border),
                            contentDescription = null,
                            tint = Color(0xFFF2B84C),
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    SoundIconRow(night.sounds.mapNotNull { key -> SoundType.entries.firstOrNull { it.name == key } }, size = 14.dp)
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "Borrar", tint = colors.onSurfaceVariant)
            }
        }
    }
}
