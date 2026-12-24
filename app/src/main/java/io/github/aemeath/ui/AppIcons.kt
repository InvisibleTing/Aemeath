package io.github.aemeath.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.annotation.DrawableRes
import io.github.aemeath.R
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.aemeath.audio.SoundCategory
import io.github.aemeath.audio.SoundType

/** Icono de cada sonido (iconos redondeados de Material, en lugar de emojis). */
val SoundType.icon: Int
    get() = when (this) {
        SoundType.RAIN -> R.drawable.ic_s_rain
        SoundType.ROOF_RAIN -> R.drawable.ic_s_roof
        SoundType.THUNDER -> R.drawable.ic_s_thunder
        SoundType.OCEAN -> R.drawable.ic_s_ocean
        SoundType.STREAM -> R.drawable.ic_s_stream
        SoundType.WIND -> R.drawable.ic_s_wind
        SoundType.FIRE -> R.drawable.ic_s_fire
        SoundType.CRICKETS -> R.drawable.ic_s_crickets
        SoundType.BIRDS -> R.drawable.ic_s_birds
        SoundType.BOWL -> R.drawable.ic_s_bowl
        SoundType.CHIMES -> R.drawable.ic_s_chimes
        SoundType.PURR -> R.drawable.ic_s_purr
        SoundType.HEARTBEAT -> R.drawable.ic_s_heart
        SoundType.TRAIN -> R.drawable.ic_s_train
        SoundType.HIGHWAY -> R.drawable.ic_s_highway
        SoundType.MARKET -> R.drawable.ic_s_market
        SoundType.CAFE -> R.drawable.ic_s_cafe
        SoundType.CLOCK -> R.drawable.ic_s_clock
        SoundType.FAN -> R.drawable.ic_s_fan
        SoundType.WHITE -> R.drawable.ic_s_white
        SoundType.PINK -> R.drawable.ic_s_pink
        SoundType.BROWN -> R.drawable.ic_s_brown
    }

val SoundCategory.icon: Int
    get() = when (this) {
        SoundCategory.STORM -> R.drawable.ic_c_storm
        SoundCategory.NATURE -> R.drawable.ic_c_nature
        SoundCategory.CALM -> R.drawable.ic_c_calm
        SoundCategory.CITY -> R.drawable.ic_c_city
        SoundCategory.NOISE -> R.drawable.ic_c_noise
    }

/**
 * Insignia redonda con un brillo rosa-lavanda y el icono dentro.
 * Es el estilo de todos los iconos de la app.
 */
@Composable
fun IconBadge(
    @DrawableRes icon: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    active: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val day = LocalIsDay.current
    val ring = if (active) colors.primary.copy(alpha = 0.9f) else colors.outline.copy(alpha = if (day) 0.35f else 0.4f)
    val fill = if (active) {
        Brush.linearGradient(listOf(colors.primary, colors.secondary))
    } else if (day) {
        Brush.linearGradient(listOf(colors.primaryContainer.copy(alpha = 0.9f), colors.secondaryContainer.copy(alpha = 0.9f)))
    } else {
        Brush.linearGradient(listOf(colors.primary.copy(alpha = 0.22f), colors.secondary.copy(alpha = 0.12f)))
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(fill)
            .border(1.dp, ring, CircleShape),
    ) {
        Icon(
            painterResource(icon),
            contentDescription = contentDescription,
            tint = if (active) colors.onPrimary else colors.primary,
            modifier = Modifier.size(size * 0.54f),
        )
    }
}

/** Fila de iconos pequeños (los sonidos de una mezcla o de una noche). */
@Composable
fun SoundIconRow(types: List<SoundType>, modifier: Modifier = Modifier, size: Dp = 16.dp) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        types.forEach { type ->
            Icon(painterResource(type.icon), contentDescription = type.label, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(size))
        }
    }
}
