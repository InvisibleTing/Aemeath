package io.github.aemeath.ui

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.aemeath.R
import io.github.aemeath.data.Mix
import io.github.aemeath.data.PRESET_MIXES
import io.github.aemeath.playback.SoundController

/** Pestaña Mezclas: las tuyas y las sugeridas. */
@Composable
fun MixesScreen(onMixApplied: () -> Unit) {
    val saved by SoundController.savedMixes.collectAsState()
    val current by SoundController.sounds.collectAsState()
    var toDelete by remember { mutableStateOf<Mix?>(null) }

    val play: (Mix) -> Unit = { mix ->
        SoundController.applyMix(mix)
        onMixApplied()
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = bottomSpace()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        item { PageHeader("Mezclas", strap = "Combinaciones para dormir") }

        item { SectionTitle("Mis mezclas", strap = "Guardadas por ti", trailing = if (saved.isEmpty()) null else "${saved.size}") }
        if (saved.isEmpty()) {
            item {
                NightCard(spacing = 4.dp) {
                    Text("Aún no tienes mezclas", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Combina sonidos en Sonidos y toca «Guardar».",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            item {
                GlassGroup {
                    saved.forEachIndexed { i, mix ->
                        MixRow(mix, playing = mix.sounds == current, first = i == 0, onPlay = { play(mix) }, onDelete = { toDelete = mix })
                    }
                }
            }
        }

        item { SectionTitle("Sugeridas", strap = "Para empezar") }
        item {
            GlassGroup {
                PRESET_MIXES.forEachIndexed { i, mix ->
                    MixRow(mix, playing = mix.sounds == current, first = i == 0, onPlay = { play(mix) }, onDelete = null)
                }
            }
        }
        item { StarLine(Modifier.padding(top = 8.dp)) }
    }

    toDelete?.let { mix ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("¿Borrar «${mix.name}»?") },
            text = { Text("La mezcla se quitará de tu lista.") },
            confirmButton = {
                TextButton(onClick = {
                    SoundController.deleteMix(mix)
                    toDelete = null
                }) { Text("Borrar") }
            },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Cancelar") } },
        )
    }
}

/** Fila de mezcla: icono, nombre en Garamond, sus sonidos y ▶. */
@Composable
private fun MixRow(mix: Mix, playing: Boolean, first: Boolean, onPlay: () -> Unit, onDelete: (() -> Unit)?) {
    val colors = MaterialTheme.colorScheme
    val types = mix.sounds.keys.toList()
    if (!first) ThinLine()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPlay)
            .padding(vertical = 12.dp),
    ) {
        IconBadge(types.firstOrNull()?.icon ?: R.drawable.ic_headphones, contentDescription = null, size = 44.dp, active = playing)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(mix.name, style = MaterialTheme.typography.titleMedium, color = colors.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(3.dp))
            SoundIconRow(types, size = 15.dp)
            Text(
                types.joinToString(" · ") { it.label },
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (onDelete != null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onDelete),
            ) {
                Icon(painterResource(R.drawable.ic_close), contentDescription = "Borrar", tint = colors.onSurfaceVariant, modifier = Modifier.size(18.dp))
            }
        }
        Icon(
            painterResource(if (playing) R.drawable.ic_check else R.drawable.ic_play),
            contentDescription = "Reproducir",
            tint = colors.primary,
            modifier = Modifier.size(28.dp),
        )
    }
}
