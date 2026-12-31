package io.github.aemeath.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.ui.res.painterResource
import io.github.aemeath.R
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.aemeath.data.OpenNight
import io.github.aemeath.data.SleepDiary
import io.github.aemeath.data.SleepNight
import io.github.aemeath.playback.SoundController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Permite abrir la tarjeta de la mañana desde cualquier pantalla (botón "Desperté"). */
object CheckInRequest {
    private val _requested = MutableStateFlow(false)
    val requested: StateFlow<Boolean> = _requested.asStateFlow()
    fun open() { _requested.value = true }
    fun close() { _requested.value = false }
}

private const val MINUTE = 60_000L
private val GOLD = Color(0xFFF2C94C)

private val LATENCY_OPTIONS = listOf(10 to "Menos de 15 min", 30 to "30 min", 45 to "45 min", 60 to "1 hora", 90 to "Más de 1 h")
private val WAKE_OPTIONS = listOf(0 to "No", 1 to "1 vez", 2 to "2 veces", 3 to "3 o más")
private val RATING_LABELS = listOf("", "Muy mal", "Mal", "Regular", "Bien", "Muy bien")

/**
 * Muestra la tarjeta de la mañana cuando hay una noche abierta desde hace unas horas,
 * o cuando tocas "Desperté". Al guardar, muestra la puntuación de la noche.
 */
@Composable
fun MorningCheckInHost() {
    val open by SleepDiary.open.collectAsState()
    val requested by CheckInRequest.requested.collectAsState()
    val now = rememberNow(60_000L)
    var snoozedUntil by remember { mutableLongStateOf(0L) }
    var result by remember { mutableStateOf<SleepNight?>(null) }

    LaunchedEffect(requested, open) {
        if (requested && open == null) CheckInRequest.close()
    }

    val night = open
    val automatic = night != null && SleepDiary.isReadyForCheckIn(now) && now >= snoozedUntil
    if (night != null && (requested || automatic)) {
        CheckInDialog(
            night = night,
            onSave = { wake, latency, wakes, rating ->
                result = SleepDiary.complete(wake, latency, wakes, rating)
                SoundController.pause() // ya despertaste: los sonidos se apagan suavemente
                CheckInRequest.close()
            },
            onLater = {
                snoozedUntil = System.currentTimeMillis() + 2 * 60 * MINUTE
                CheckInRequest.close()
            },
            onDiscard = {
                SleepDiary.discardOpen()
                CheckInRequest.close()
            },
        )
    }

    result?.let { saved -> ResultDialog(saved, onDismiss = { result = null }) }
}

@Composable
private fun CheckInDialog(
    night: OpenNight,
    onSave: (wake: Long, latency: Int, wakes: Int, rating: Int) -> Unit,
    onLater: () -> Unit,
    onDiscard: () -> Unit,
) {
    var wake by remember(night.start) { mutableLongStateOf(System.currentTimeMillis()) }
    var latency by remember { mutableIntStateOf(30) }
    var wakes by remember { mutableIntStateOf(0) }
    var rating by remember { mutableIntStateOf(0) }
    val colors = MaterialTheme.colorScheme
    val asleep = ((wake - night.start) / MINUTE - latency).toInt().coerceAtLeast(0)

    AlertDialog(
        onDismissRequest = onLater,
        icon = { IconBadge(R.drawable.ic_morning, contentDescription = null, size = 48.dp, active = true) },
        title = { Text("¡Buenos días!") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            ) {
                Text(
                    "Te acostaste a las ${formatClock(night.start)}. Cuéntame cómo te fue para calificar tu noche.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )

                Question("¿A qué hora despertaste?") {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Pill("− 15", selected = false, onClick = {
                            wake = (wake - 15 * MINUTE).coerceAtLeast(night.start + 30 * MINUTE)
                        })
                        Text(
                            formatClock(wake),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f),
                        )
                        Pill("+ 15", selected = false, onClick = {
                            wake = (wake + 15 * MINUTE).coerceAtMost(System.currentTimeMillis())
                        })
                    }
                }

                Question("¿Cuánto tardaste en dormirte?") {
                    OptionRows(LATENCY_OPTIONS, selected = latency, perRow = 3, onSelect = { latency = it })
                }

                Question("¿Despertaste durante la noche?") {
                    OptionRows(WAKE_OPTIONS, selected = wakes, perRow = 4, onSelect = { wakes = it })
                }

                Question("¿Cómo dormiste?") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        (1..5).forEach { i ->
                            Icon(
                                painterResource(if (i <= rating) R.drawable.ic_star else R.drawable.ic_star_border),
                                contentDescription = "$i estrellas",
                                tint = if (i <= rating) GOLD else colors.onSurfaceVariant,
                                modifier = Modifier
                                    .clickable { rating = i }
                                    .padding(horizontal = 2.dp)
                                    .size(34.dp),
                            )
                        }
                        Spacer(Modifier.padding(4.dp))
                        Text(RATING_LABELS[rating], style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                    }
                }

                Text(
                    "Dormiste aproximadamente ${formatDuration(asleep)}.",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.primary,
                )
            }
        },
        confirmButton = {
            TextButton(enabled = rating > 0, onClick = { onSave(wake, latency, wakes, rating) }) {
                Text(if (rating > 0) "Guardar" else "Elige estrellas")
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onDiscard) { Text("Descartar") }
                TextButton(onClick = onLater) { Text("Todavía no") }
            }
        },
    )
}

@Composable
private fun Question(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        content()
    }
}

@Composable
private fun OptionRows(options: List<Pair<Int, String>>, selected: Int, perRow: Int, onSelect: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.chunked(perRow).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                row.forEach { (value, label) ->
                    Pill(label, selected = selected == value, onClick = { onSelect(value) }, modifier = Modifier.weight(1f))
                }
                // Mantiene el mismo ancho de botones en la última fila
                repeat(perRow - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun ResultDialog(night: SleepNight, onDismiss: () -> Unit) {
    val label = SleepDiary.label(night)
    val color = scoreColor(night.score)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tu noche") },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text("${night.score}", fontSize = 64.sp, fontWeight = FontWeight.Bold, color = color)
                Text(label.title, style = MaterialTheme.typography.titleLarge, color = color)
                Spacer(Modifier.padding(4.dp))
                Text(
                    "Dormiste ${formatDuration(night.asleepMinutes)}",
                    style = MaterialTheme.typography.bodyLarge,
                )
                Spacer(Modifier.padding(6.dp))
                Text(
                    label.message,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.padding(6.dp))
                Text(
                    "Es una estimación para ayudarte a conocer tus hábitos, no un diagnóstico.",
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                )
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Listo") } },
    )
}
