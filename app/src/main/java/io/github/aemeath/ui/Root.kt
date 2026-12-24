package io.github.aemeath.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.aemeath.R
import io.github.aemeath.data.AppSettings
import io.github.aemeath.glass.backdrop.backdrops.layerBackdrop
import kotlinx.coroutines.delay
import java.util.Locale

private data class Tab(val label: String, @DrawableRes val icon: Int)

private val TABS = listOf(
    Tab("Inicio", R.drawable.ic_nav_home),
    Tab("Mezclas", R.drawable.ic_nav_mixes),
    Tab("Diario", R.drawable.ic_nav_diary),
    Tab("Respirar", R.drawable.ic_nav_breath),
)

@Composable
fun AemeathRoot() = GlassScope {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var resting by rememberSaveable { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    val seasonalOn by AppSettings.seasonal.collectAsState()
    val snow = seasonalOn && AppSettings.isHolidaySeason()

    if (resting) {
        RestScreen(onExit = { resting = false })
        return@GlassScope
    }

    Box(Modifier.fillMaxSize()) {
        AppBackground()
        if (snow) Snowfall(Modifier.fillMaxSize())
        if (showSettings) {
            SettingsScreen(onBack = { showSettings = false })
        } else {
            Scaffold(
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.onBackground,
                bottomBar = { GlassNavBar(selected = tab, onSelect = { tab = it }) },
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
    }
    MorningCheckInHost()
}

/** Barra de pestañas flotante de vidrio. */
@Composable
private fun GlassNavBar(selected: Int, onSelect: (Int) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, bottom = 10.dp, top = 4.dp)
            .glassPanel(corner = 30.dp, lensStrength = 1.3f)
            .padding(horizontal = 6.dp, vertical = 6.dp),
    ) {
        TABS.forEachIndexed { index, item ->
            val isSel = index == selected
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(if (isSel) colors.primary.copy(alpha = 0.22f) else Color.Transparent)
                    .clickable { onSelect(index) }
                    .padding(vertical = 7.dp),
            ) {
                Icon(
                    painterResource(item.icon),
                    contentDescription = item.label,
                    tint = if (isSel) colors.primary else colors.onSurfaceVariant,
                    modifier = Modifier.size(24.dp),
                )
                Text(
                    item.label,
                    fontSize = 11.sp,
                    fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (isSel) colors.primary else colors.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * El cielo de fondo (de día o de noche), con un velo para que el texto se lea.
 * Es lo que el cristal líquido difumina y deforma.
 */
@Composable
fun AppBackground() {
    val day = LocalIsDay.current
    val slot = LocalGlass.current
    if (slot != null) SideEffect { slot.active = true }
    Box(
        Modifier
            .fillMaxSize()
            .then(if (slot != null) Modifier.layerBackdrop(slot.backdrop) else Modifier)
            .background(if (day) DayMist else NightBlue),
    ) {
        Crossfade(targetState = day, animationSpec = tween(700), label = "cielo") { isDay ->
            Image(
                painterResource(if (isDay) R.drawable.app_background_day else R.drawable.app_background),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        if (day) {
                            listOf(Color(0x33FFFFFF), Color(0x66F6F1FD), Color(0xB3F3EEFB))
                        } else {
                            listOf(Color(0x8012082A), Color(0xA612082A), Color(0xE012082A))
                        },
                    ),
                ),
        )
    }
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
