package io.github.aemeath.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Tarjeta de vidrio: la base visual de la app (cristal líquido si está activo). */
@Composable
fun NightCard(
    modifier: Modifier = Modifier,
    highlight: Boolean = false,
    spacing: Dp = 0.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(spacing),
        modifier = modifier
            .fillMaxWidth()
            .glassPanel(corner = 24.dp, highlight = highlight)
            .padding(18.dp),
        content = content,
    )
}

/** Botón tipo píldora que puede estar seleccionado (filtros, opciones), con icono opcional. */
@Composable
fun Pill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    @DrawableRes icon: Int? = null,
) {
    val colors = MaterialTheme.colorScheme
    val day = LocalIsDay.current
    val shape = RoundedCornerShape(50)
    val content = when {
        !enabled -> colors.onSurfaceVariant.copy(alpha = 0.45f)
        selected -> colors.onPrimary
        else -> colors.onSurface
    }
    Row(
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(shape)
            .background(
                when {
                    selected && enabled -> colors.primary
                    selected -> colors.primary.copy(alpha = 0.45f)
                    day -> Color.White.copy(alpha = 0.55f)
                    else -> colors.surfaceContainerHighest.copy(alpha = 0.35f)
                },
            )
            .border(1.dp, if (selected) colors.primary else colors.outline.copy(alpha = 0.55f), shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
    ) {
        if (icon != null) {
            Icon(
                painterResource(icon),
                contentDescription = null,
                tint = if (selected) content else colors.primary,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = content,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}

/** Sombra suave para el texto que va directo sobre el cielo de fondo. */
@Composable
fun skyTextShadow(): Shadow? =
    if (LocalIsDay.current) null else Shadow(Color.Black.copy(alpha = 0.55f), Offset(0f, 2f), 10f)

/** Título de sección con texto secundario opcional a la derecha. */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: String? = null,
    @DrawableRes icon: Int? = null,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 18.dp, bottom = 6.dp),
    ) {
        if (icon != null) {
            Icon(painterResource(icon), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            title,
            style = MaterialTheme.typography.titleMedium.copy(shadow = skyTextShadow()),
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        if (trailing != null) {
            Text(
                trailing,
                style = MaterialTheme.typography.bodySmall.copy(shadow = skyTextShadow()),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Color de la puntuación de una noche. */
fun scoreColor(score: Int): Color = when {
    score >= 85 -> Color(0xFFF2C94C)
    score >= 70 -> Color(0xFF7FB2FF)
    score >= 50 -> Color(0xFFB9A6F0)
    else -> Color(0xFFF08FA8)
}
