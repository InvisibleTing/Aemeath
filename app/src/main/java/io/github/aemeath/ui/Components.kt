package io.github.aemeath.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import io.github.aemeath.data.AppSettings
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Tarjeta redondeada con un leve degradado y borde fino: la base visual de la app. */
@Composable
fun NightCard(
    modifier: Modifier = Modifier,
    highlight: Boolean = false,
    spacing: androidx.compose.ui.unit.Dp = 0.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(24.dp)
    val glass by AppSettings.glass.collectAsState()
    // Con "cristal líquido" las tarjetas son más transparentes y tienen un borde de luz
    val a = if (glass) 0.62f else 1f
    Column(
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(spacing),
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    // Semitransparente: deja ver un poco el cielo de fondo
                    if (highlight) {
                        listOf(colors.primaryContainer.copy(alpha = 0.88f * a), colors.surfaceContainerHigh.copy(alpha = 0.82f * a))
                    } else {
                        listOf(colors.surfaceContainerHigh.copy(alpha = 0.82f * a), colors.surfaceContainer.copy(alpha = 0.72f * a))
                    },
                ),
            )
            .border(1.dp, if (glass) Color.White.copy(alpha = 0.22f) else colors.outline.copy(alpha = 0.35f), shape)
            .padding(18.dp),
        content = content,
    )
}

/** Botón tipo píldora que puede estar seleccionado (filtros, opciones). */
@Composable
fun Pill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(50)
    Text(
        text,
        fontSize = 13.sp,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        color = when {
            !enabled -> colors.onSurfaceVariant.copy(alpha = 0.4f)
            selected -> colors.onPrimary
            else -> colors.onSurface
        },
        textAlign = TextAlign.Center,
        maxLines = 1,
        modifier = modifier
            .clip(shape)
            .background(if (selected) colors.primary else Color.Transparent)
            .border(1.dp, if (selected) colors.primary else colors.outline.copy(alpha = 0.6f), shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
    )
}

/** Título de sección con texto secundario opcional a la derecha. */
@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, trailing: String? = null) {
    Row(
        verticalAlignment = Alignment.Bottom,
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 18.dp, bottom = 6.dp),
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        if (trailing != null) {
            Text(trailing, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
