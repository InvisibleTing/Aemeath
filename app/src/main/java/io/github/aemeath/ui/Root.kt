package io.github.aemeath.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.aemeath.R
import io.github.aemeath.data.AppSettings
import io.github.aemeath.glass.backdrop.backdrops.layerBackdrop
import io.github.aemeath.glass.backdrop.drawBackdrop
import io.github.aemeath.glass.backdrop.effects.blur
import io.github.aemeath.glass.backdrop.effects.lens
import io.github.aemeath.glass.backdrop.effects.vibrancy
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

private data class Tab(val label: String, @DrawableRes val icon: Int)

private val TABS = listOf(
    Tab("Sonidos", R.drawable.ic_headphones),
    Tab("Mezclas", R.drawable.ic_nav_mixes),
    Tab("Dormir", R.drawable.ic_nav_home),
    Tab("Respirar", R.drawable.ic_nav_breath),
    Tab("Ajustes", R.drawable.ic_settings),
)

/** Páginas de la app (en el orden de la barra). */
object Pages {
    const val SOUNDS = 0
    const val MIXES = 1
    const val SLEEP = 2
    const val BREATH = 3
    const val SETTINGS = 4
}

/** Espacio que deja cada página abajo para que la barra flotante no tape nada. */
@Composable
fun bottomSpace(): Dp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 108.dp

@Composable
fun AemeathRoot() = GlassScope {
    var resting by rememberSaveable { mutableStateOf(false) }
    val seasonalOn by AppSettings.seasonal.collectAsState()
    val snow = seasonalOn && AppSettings.isHolidaySeason()
    val pager = rememberPagerState(pageCount = { TABS.size })
    val scope = rememberCoroutineScope()
    val go: (Int) -> Unit = { page -> scope.launch { pager.animateScrollToPage(page, animationSpec = Fluid.spring(0.5f, 0.9f)) } }

    if (resting) {
        RestScreen(onExit = { resting = false })
        return@GlassScope
    }

    Box(Modifier.fillMaxSize()) {
        AppBackground()
        if (snow) Snowfall(Modifier.fillMaxSize())
        HorizontalPager(
            state = pager,
            beyondViewportPageCount = 1,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            // La página que se va se aleja un poco y se desvanece, como en Shorekeeper
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val d = abs((pager.currentPage - page) + pager.currentPageOffsetFraction).coerceIn(0f, 1f)
                        alpha = 1f - 0.5f * d
                        val sc = 1f - 0.06f * d
                        scaleX = sc
                        scaleY = sc
                    },
            ) {
                when (page) {
                    Pages.SOUNDS -> HomeScreen(onRest = { resting = true }, onGo = go)
                    Pages.MIXES -> MixesScreen(onMixApplied = { go(Pages.SOUNDS) })
                    Pages.SLEEP -> SleepScreen()
                    Pages.BREATH -> BreathingScreen()
                    else -> SettingsScreen()
                }
            }
        }
        FloatingNav(
            position = pager.currentPage + pager.currentPageOffsetFraction,
            onSelect = go,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
    MorningCheckInHost()
}

/**
 * Barra de pestañas flotante de vidrio. El resaltado es una lente que sigue al deslizar
 * entre páginas y que se puede arrastrar con el dedo; al soltarla cae en la pestaña más cercana.
 */
@Composable
private fun FloatingNav(position: Float, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    val last = (TABS.size - 1).toFloat()
    val pill = RoundedCornerShape(30.dp)
    var drag by remember { mutableStateOf<Float?>(null) }
    val lift by animateFloatAsState(if (drag != null) 1f else 0f, Fluid.bouncy(), label = "lente")
    BoxWithConstraints(
        modifier
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .fillMaxWidth()
            .height(68.dp)
            .glassPanel(corner = 34.dp, lensStrength = 1.2f),
    ) {
        val cell = maxWidth / TABS.size
        val cellPx = with(LocalDensity.current) { cell.toPx() }
        val at = (drag ?: position).coerceIn(0f, last)
        // La lente
        Box(
            Modifier
                .offset(x = cell * at)
                .width(cell)
                .fillMaxHeight()
                .padding(5.dp)
                .graphicsLayer {
                    val sc = 1f + 0.1f * lift
                    scaleX = sc
                    scaleY = sc
                }
                .lensKey(pill),
        )
        Row(
            Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { o -> drag = (o.x / cellPx - 0.5f).coerceIn(0f, last) },
                        onDragEnd = {
                            drag?.let { onSelect(it.roundToInt()) }
                            drag = null
                        },
                        onDragCancel = { drag = null },
                    ) { change, dx ->
                        change.consume()
                        val before = drag ?: return@detectHorizontalDragGestures
                        val now = (before + dx / cellPx).coerceIn(0f, last)
                        if (now.roundToInt() != before.roundToInt()) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        drag = now
                    }
                },
        ) {
            TABS.forEachIndexed { i, tab ->
                val near = (1f - abs(at - i)).coerceIn(0f, 1f)
                val tint = lerp(colors.onSurfaceVariant, colors.primary, near)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(pill)
                        .clickable { onSelect(i) },
                ) {
                    Icon(
                        painterResource(tab.icon),
                        contentDescription = tab.label,
                        tint = tint,
                        modifier = Modifier
                            .size(23.dp)
                            .graphicsLayer {
                                val s = 1f + 0.12f * near
                                scaleX = s
                                scaleY = s
                            },
                    )
                    Text(
                        tab.label,
                        fontSize = 10.sp,
                        fontFamily = Grotesk,
                        fontWeight = if (near > 0.5f) FontWeight.SemiBold else FontWeight.Medium,
                        color = tint,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/** Lente clara: casi sin difuminar, con la refracción fuerte en el borde. */
@Composable
private fun Modifier.lensKey(shape: RoundedCornerShape): Modifier {
    val colors = MaterialTheme.colorScheme
    val slot = LocalGlass.current
    val fill = colors.primaryContainer
    if (!glassActive() || slot == null) {
        return this.clip(shape).background(fill.copy(alpha = 0.75f)).border(1.dp, colors.primary.copy(alpha = 0.35f), shape)
    }
    val density = LocalDensity.current
    val scale = 0.33f
    val band = with(density) { 14.dp.toPx() } * scale
    val amount = with(density) { 20.dp.toPx() } * scale
    val blurPx = with(density) { 1.5.dp.toPx() } * scale
    return this.drawBackdrop(
        backdrop = slot.backdrop,
        shape = { shape },
        effects = {
            vibrancy()
            blur(blurPx)
            lens(min(band, min(size.width, size.height) / 2f), amount, depthEffect = true, chromaticAberration = true)
        },
        onDrawSurface = { drawRect(fill.copy(alpha = 0.5f)) },
        backdropScale = scale,
    )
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
