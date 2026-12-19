package io.github.aemeath.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.aemeath.data.Mix
import io.github.aemeath.data.PRESET_MIXES
import io.github.aemeath.data.Updater
import io.github.aemeath.playback.SoundController

@Composable
fun MixesScreen(onMixApplied: () -> Unit) {
    val saved by SoundController.savedMixes.collectAsState()

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item { SectionTitle("Mis mezclas") }
        if (saved.isEmpty()) {
            item {
                Text(
                    "Aún no tienes mezclas. Combina sonidos en la pestaña Sonidos y pulsa “Guardar”.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
        }
        items(saved, key = { "user_" + it.name }) { mix ->
            MixRow(
                mix = mix,
                onPlay = {
                    SoundController.applyMix(mix)
                    onMixApplied()
                },
                onDelete = { SoundController.deleteMix(mix) },
            )
        }
        item { SectionTitle("Sugeridas") }
        items(PRESET_MIXES, key = { "preset_" + it.name }) { mix ->
            MixRow(
                mix = mix,
                onPlay = {
                    SoundController.applyMix(mix)
                    onMixApplied()
                },
                onDelete = null,
            )
        }
        item {
            Text(
                "Aemeath ${Updater.currentName}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 24.dp),
            )
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
    )
}

@Composable
private fun MixRow(mix: Mix, onPlay: () -> Unit, onDelete: (() -> Unit)?) {
    val colors = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.surfaceContainerHigh.copy(alpha = 0.82f))
            .clickable(onClick = onPlay)
            .padding(start = 16.dp, end = 12.dp, top = 14.dp, bottom = 14.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(mix.name, style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
            Text(
                mix.sounds.keys.joinToString(" · ") { "${it.emoji} ${it.label}" },
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
        if (onDelete != null) {
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "Eliminar", tint = colors.onSurfaceVariant)
            }
        }
        Spacer(Modifier.width(4.dp))
        Text("▶", fontSize = 22.sp, color = colors.primary)
    }
}
