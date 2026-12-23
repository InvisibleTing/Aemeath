package io.github.aemeath.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.collectAsState
import io.github.aemeath.data.AppSettings
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import io.github.aemeath.R
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.util.Locale

private val TABS = listOf(
    "Inicio" to "🌙",
    "Mezclas" to "🎚️",
    "Diario" to "📔",
    "Respirar" to "🌬️",
)

@Composable
fun AemeathRoot() {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var resting by rememberSaveable { mutableStateOf(false) }

    var showSettings by rememberSaveable { mutableStateOf(false) }
    val glass by AppSettings.glass.collectAsState()
    val seasonalOn by AppSettings.seasonal.collectAsState()
    val snow = seasonalOn && AppSettings.isHolidaySeason()

    if (resting) {
        RestScreen(onExit = { resting = false })
        return
    }
    if (showSettings) {
        Box(Modifier.fillMaxSize()) {
            AppBackground(blurred = glass)
            if (snow) Snowfall(Modifier.fillMaxSize())
            SettingsScreen(onBack = { showSettings = false })
        }
        MorningCheckInHost()
        return
    }

    Box(Modifier.fillMaxSize()) {
        AppBackground(blurred = glass)
        if (snow) Snowfall(Modifier.fillMaxSize())
        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.88f)) {
                    TABS.forEachIndexed { index, (label, emoji) ->
                        NavigationBarItem(
                            selected = tab == index,
                            onClick = { tab = index },
                            icon = { Text(emoji, fontSize = 20.sp) },
                            label = { Text(label) },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            ),
                        )
                    }
                }
            },
        ) { padding ->
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                when (tab) {
                    0 -> HomeScreen(onRest = { resting = true }, onOpenDiary = { tab = 2 }, onOpenSettings = { showSettings = true })
                    1 -> MixesScreen(onMixApplied = { tab = 0 })
                    2 -> DiaryScreen()
                    else -> BreathingScreen()
                }
            }
        }
    }
    MorningCheckInHost()
}

/** La imagen del cielo rosa de fondo, oscurecida para que el texto se lea bien. */
@Composable
fun AppBackground(blurred: Boolean = false) {
    Image(
        painterResource(R.drawable.app_background),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        // Cristal líquido: el cielo se desenfoca (Android 12+; en versiones anteriores no tiene efecto)
        modifier = if (blurred) Modifier.fillMaxSize().blur(22.dp) else Modifier.fillMaxSize(),
    )
    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0x9912082A), Color(0xB312082A), Color(0xE612082A)),
                ),
            ),
    )
}

/** Hora actual que se actualiza cada [periodMs] milisegundos. */
@Composable
fun rememberNow(periodMs: Long = 1000L): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(periodMs) {
        while (true) {
            now = System.currentTimeMillis()
            delay(periodMs)
        }
    }
    return now
}

/** "7 h 25 min" a partir de minutos. */
fun formatDuration(minutes: Int): String {
    val h = minutes / 60
    val m = minutes % 60
    return when {
        h == 0 -> "$m min"
        m == 0 -> "$h h"
        else -> "$h h $m min"
    }
}

/** Milisegundos que faltan para [endsAt], actualizado cada segundo. */
@Composable
fun rememberRemaining(endsAt: Long?): Long? {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(endsAt) {
        while (endsAt != null) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }
    return endsAt?.let { (it - now).coerceAtLeast(0L) }
}

fun formatRemaining(ms: Long): String {
    val totalSec = (ms + 999) / 1000
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return if (h > 0) {
        String.format(Locale.ROOT, "%d:%02d:%02d", h, m, s)
    } else {
        String.format(Locale.ROOT, "%d:%02d", m, s)
    }
}
