package io.github.aemeath.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/*
 * Las piezas propias de la interfaz de Aemeath.
 * Todo sale de «la línea con estrella»: una línea fina con la estrella de cuatro puntas
 * de la entrada. Está en los separadores, los interruptores, los deslizadores de volumen
 * y las pestañas (idea tomada de la línea con púa de Rover). Las letras y el cristal
 * vienen de Shorekeeper.
 */

// ── La estrella ───────────────────────────────────────────────────────────────────────────────────

/** Estrella de cuatro puntas con lados curvos, centrada en [c]. */
fun DrawScope.drawStar(c: Offset, r: Float, color: Color, waist: Float = 0.2f) {
    val w = r * waist
    val p = Path().apply {
        moveTo(c.x, c.y - r)
        quadraticBezierTo(c.x + w, c.y - w, c.x + r, c.y)
        quadraticBezierTo(c.x + w, c.y + w, c.x, c.y + r)
        quadraticBezierTo(c.x - w, c.y + w, c.x - r, c.y)
        quadraticBezierTo(c.x - w, c.y - w, c.x, c.y - r)
        close()
    }
    drawPath(p, color)
}

/** Separador: una línea fina con una estrellita al centro. */
@Composable
fun StarLine(modifier: Modifier = Modifier, star: Boolean = true) {
    val colors = MaterialTheme.colorScheme
    Canvas(modifier.fillMaxWidth().height(12.dp)) {
        val y = size.height / 2
        val mid = size.width / 2
        val gap = if (star) 10.dp.toPx() else 0f
        val line = Brush.horizontalGradient(
            0f to Color.Transparent, 0.5f to colors.outline.copy(alpha = 0.55f), 1f to Color.Transparent,
        )
        drawLine(line, Offset(0f, y), Offset(mid - gap, y), 1.dp.toPx())
        drawLine(line, Offset(mid + gap, y), Offset(size.width, y), 1.dp.toPx())
        if (star) drawStar(Offset(mid, y), 5.dp.toPx(), colors.primary)
    }
}

// ── Textos ────────────────────────────────────────────────────────────────────────────────────────

/** Etiqueta pequeña en mayúsculas espaciadas: «SONANDO AHORA». */
@Composable
fun Strap(text: String, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.primary) {
    Text(text.uppercase(), style = AeType.Strap.copy(shadow = skyTextShadow()), color = color, modifier = modifier, maxLines = 1)
}

/** Encabezado de pantalla: etiqueta arriba, nombre caligráfico grande y acciones a la derecha. */
@Composable
fun PageHeader(
    title: String,
    strap: String? = null,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(verticalAlignment = Alignment.Bottom, modifier = modifier.fillMaxWidth().padding(top = 6.dp)) {
        Column(Modifier.weight(1f)) {
            if (strap != null) Strap(strap, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                title,
                style = AeType.Page.copy(shadow = skyTextShadow()),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 14.dp), content = actions)
    }
}

/** Encabezado de sección: etiqueta pequeña y título en Garamond. */
@Composable
fun SectionTitle(title: String, strap: String? = null, modifier: Modifier = Modifier, trailing: String? = null) {
    Row(verticalAlignment = Alignment.Bottom, modifier = modifier.fillMaxWidth().padding(top = 10.dp, bottom = 2.dp)) {
        Column(Modifier.weight(1f)) {
            if (strap != null) Strap(strap)
            Text(
                title,
                style = MaterialTheme.typography.titleLarge.copy(shadow = skyTextShadow()),
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
        if (trailing != null) {
            Text(
                trailing,
                style = MaterialTheme.typography.bodySmall.copy(shadow = skyTextShadow()),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 3.dp),
            )
        }
    }
}

// ── Toque ─────────────────────────────────────────────────────────────────────────────────────────

/** Se encoge un poco al presionar y vuelve con un resorte. */
@Composable
fun Modifier.pressable(onClick: () -> Unit, enabled: Boolean = true, role: Role = Role.Button): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) 0.95f else 1f, Fluid.bouncy(), label = "presión")
    return this
        .graphicsLayer { scaleX = s; scaleY = s }
        .clickable(interactionSource = source, indication = null, enabled = enabled, role = role, onClick = onClick)
}

// ── Botones ───────────────────────────────────────────────────────────────────────────────────────

/** Botón principal: cápsula con degradado rosa-lavanda (o de vidrio si [primary] es false). */
@Composable
fun AeButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    primary: Boolean = true,
    enabled: Boolean = true,
) {
    val colors = MaterialTheme.colorScheme
    val day = LocalIsDay.current
    val shape = RoundedCornerShape(50)
    val content = if (primary) colors.onPrimary else colors.onSurface
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .alpha(if (enabled) 1f else 0.45f)
            .pressable(onClick, enabled)
            .clip(shape)
            .background(
                if (primary) Brush.linearGradient(listOf(colors.primary, colors.secondary))
                else Brush.linearGradient(
                    listOf(
                        (if (day) Color.White else colors.surfaceContainerHighest).copy(alpha = if (day) 0.6f else 0.45f),
                        (if (day) Color.White else colors.surfaceContainerHighest).copy(alpha = if (day) 0.45f else 0.3f),
                    ),
                ),
            )
            .border(1.dp, if (primary) Color.White.copy(alpha = 0.25f) else colors.outline.copy(alpha = 0.5f), shape)
            .heightIn(min = 44.dp)
            .padding(horizontal = 18.dp, vertical = 10.dp),
    ) {
        if (icon != null) {
            Icon(painterResource(icon), contentDescription = null, tint = if (primary) content else colors.primary, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, color = content, maxLines = 1)
    }
}

/** Botón redondo con un icono (día/noche, ajustes, cerrar). */
@Composable
fun RoundButton(@DrawableRes icon: Int, description: String, onClick: () -> Unit, size: Dp = 42.dp) {
    val colors = MaterialTheme.colorScheme
    val day = LocalIsDay.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .pressable(onClick)
            .clip(RoundedCornerShape(50))
            .background(if (day) Color.White.copy(alpha = 0.65f) else Color(0x7012082A))
            .border(1.dp, colors.outline.copy(alpha = 0.45f), RoundedCornerShape(50)),
    ) {
        Icon(painterResource(icon), contentDescription = description, tint = colors.primary, modifier = Modifier.size(size * 0.5f))
    }
}

// ── Controles con la estrella ─────────────────────────────────────────────────────────────────────

/** Interruptor: una estrella que corre por la línea. */
@Composable
fun StarSwitch(checked: Boolean, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val colors = MaterialTheme.colorScheme
    val on by animateFloatAsState(if (checked) 1f else 0f, Fluid.bouncy(), label = "estrella")
    Canvas(modifier.size(50.dp, 28.dp).alpha(if (enabled) 1f else 0.4f)) {
        val y = size.height / 2
        val pad = 11.dp.toPx()
        val x = pad + (size.width - 2 * pad) * on
        drawLine(colors.outline.copy(alpha = 0.7f), Offset(2f, y), Offset(size.width - 2f, y), 2.dp.toPx(), StrokeCap.Round)
        drawLine(colors.primary, Offset(2f, y), Offset(x.coerceAtLeast(2f), y), 3.dp.toPx(), StrokeCap.Round)
        val c = lerp(colors.onSurfaceVariant, colors.primary, on.coerceIn(0f, 1f))
        if (on > 0.5f) drawCircle(colors.primary.copy(alpha = 0.22f * on), 12.dp.toPx(), Offset(x, y))
        drawStar(Offset(x, y), (8.5f + 2.5f * on).dp.toPx(), c, waist = 0.22f)
    }
}

/**
 * Deslizador de volumen: la línea se llena hasta la estrella.
 * Se arrastra o se toca en cualquier punto.
 */
@Composable
fun StarSlider(value: Float, onChange: (Float) -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val latest by rememberUpdatedState(onChange)
    var dragging by remember { mutableStateOf(false) }
    val grow by animateFloatAsState(if (dragging) 1f else 0f, Fluid.bouncy(), label = "agarre")
    Canvas(
        modifier
            .height(30.dp)
            .pointerInput(Unit) {
                detectTapGestures { o -> latest(((o.x - 12.dp.toPx()) / (size.width - 24.dp.toPx())).coerceIn(0f, 1f)) }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { dragging = true },
                    onDragEnd = { dragging = false },
                    onDragCancel = { dragging = false },
                ) { change, _ ->
                    change.consume()
                    latest(((change.position.x - 12.dp.toPx()) / (size.width - 24.dp.toPx())).coerceIn(0f, 1f))
                }
            },
    ) {
        val y = size.height / 2
        val pad = 12.dp.toPx()
        val x = pad + (size.width - 2 * pad) * value.coerceIn(0f, 1f)
        drawLine(colors.outline.copy(alpha = 0.45f), Offset(pad, y), Offset(size.width - pad, y), 3.dp.toPx(), StrokeCap.Round)
        drawLine(
            Brush.horizontalGradient(listOf(colors.secondary, colors.primary), startX = pad, endX = x.coerceAtLeast(pad + 1f)),
            Offset(pad, y), Offset(x, y), 3.5.dp.toPx(), StrokeCap.Round,
        )
        drawCircle(colors.primary.copy(alpha = 0.18f + 0.12f * grow), (10 + 4 * grow).dp.toPx(), Offset(x, y))
        drawStar(Offset(x, y), (9f + 3f * grow).dp.toPx(), colors.primary, waist = 0.22f)
    }
}

/** Pestañas de texto: la elegida va en Garamond con una línea y una estrellita debajo. */
@Composable
fun TextTabs(items: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier, scroll: Boolean = true) {
    val row = if (scroll) modifier.horizontalScroll(rememberScrollState()) else modifier.fillMaxWidth()
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = row) {
        items.forEachIndexed { i, label ->
            TextTab(label, i == selected, { onSelect(i) }, if (scroll) Modifier else Modifier.weight(1f))
        }
    }
}

@Composable
private fun TextTab(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val line by animateFloatAsState(if (selected) 1f else 0f, tween(260), label = "subrayado")
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .heightIn(min = 44.dp)
            .selectable(selected, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 10.dp),
    ) {
        Text(
            text,
            maxLines = 1,
            style = (if (selected) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium)
                .copy(shadow = skyTextShadow()),
            color = if (selected) colors.primary else colors.onSurfaceVariant,
            modifier = Modifier.drawBehind {
                if (line <= 0f) return@drawBehind
                val y = size.height + 5.dp.toPx()
                val half = size.width / 2 * line
                drawLine(colors.primary, Offset(size.width / 2 - half, y), Offset(size.width / 2 + half, y), 1.6.dp.toPx(), StrokeCap.Round)
                drawStar(Offset(size.width / 2, y), 4.dp.toPx() * line, colors.primary)
            },
        )
    }
}

// ── Filas de opciones (estilo Rover) ──────────────────────────────────────────────────────────────

/** Panel de vidrio que agrupa filas. */
@Composable
fun GlassGroup(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .glassPanel(corner = 26.dp)
            .padding(horizontal = 18.dp, vertical = 4.dp),
        content = content,
    )
}

@Composable
fun ThinLine(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)))
}

/** Fila «nombre … valor ›». */
@Composable
fun OptionRow(
    text: String,
    onClick: () -> Unit,
    value: String? = null,
    description: String? = null,
    @DrawableRes icon: Int? = null,
    first: Boolean = false,
    enabled: Boolean = true,
) {
    val colors = MaterialTheme.colorScheme
    if (!first) ThinLine()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.45f)
            .clickable(enabled = enabled, onClick = onClick)
            .heightIn(min = 54.dp)
            .padding(vertical = 8.dp),
    ) {
        if (icon != null) {
            Icon(painterResource(icon), contentDescription = null, tint = colors.primary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(text, style = MaterialTheme.typography.bodyLarge, color = colors.onSurface)
            if (description != null) Text(description, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
        if (value != null) {
            Text(
                value,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 12.dp),
            )
        }
        Text("›", style = MaterialTheme.typography.titleLarge, color = colors.onSurfaceVariant, modifier = Modifier.padding(start = 8.dp))
    }
}

/** Fila con interruptor de estrella. */
@Composable
fun SwitchRow(
    text: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    description: String? = null,
    @DrawableRes icon: Int? = null,
    first: Boolean = false,
    enabled: Boolean = true,
) {
    val colors = MaterialTheme.colorScheme
    if (!first) ThinLine()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.45f)
            .toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onChange)
            .heightIn(min = 56.dp)
            .padding(vertical = 8.dp),
    ) {
        if (icon != null) {
            Icon(painterResource(icon), contentDescription = null, tint = colors.primary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(text, style = MaterialTheme.typography.bodyLarge, color = colors.onSurface)
            if (description != null) Text(description, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
        Spacer(Modifier.width(14.dp))
        StarSwitch(checked, enabled = enabled)
    }
}
