package io.github.aemeath.ui

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import io.github.aemeath.data.ReleaseInfo
import io.github.aemeath.data.Updater
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

/** Aviso de versión nueva compartido: lo usan la revisión automática y el botón de Ajustes. */
object UpdateCenter {
    private val _available = MutableStateFlow<ReleaseInfo?>(null)
    val available: StateFlow<ReleaseInfo?> = _available.asStateFlow()
    fun show(release: ReleaseInfo) { _available.value = release }
    fun dismiss() { _available.value = null }
}

/**
 * Al abrir la app:
 *  - Si acabas de actualizar, muestra el informe de novedades de esta versión.
 *  - Si hay una versión nueva en GitHub, ofrece descargarla e instalarla.
 */
@Composable
fun UpdateHost() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var whatsNew by remember { mutableStateOf<ReleaseInfo?>(null) }
    val available by UpdateCenter.available.collectAsState()
    var progress by remember { mutableStateOf<Float?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var downloaded by remember { mutableStateOf<File?>(null) }

    LaunchedEffect(Unit) {
        val prefs = context.getSharedPreferences("aemeath", Context.MODE_PRIVATE)
        val lastSeen = prefs.getInt("last_seen_version", 0)
        val current = Updater.currentVersion
        if (lastSeen in 1 until current) {
            whatsNew = Updater.release(Updater.currentName)
        }
        prefs.edit().putInt("last_seen_version", current).apply()

        val latest = Updater.latest()
        if (latest != null && latest.versionCode > current && latest.apkUrl != null) {
            UpdateCenter.show(latest)
        }
    }

    val news = whatsNew
    if (news != null) {
        AlertDialog(
            onDismissRequest = { whatsNew = null },
            title = { Text("Novedades de la versión ${news.name}") },
            text = { Notes(news.notes.ifBlank { "Mejoras y correcciones." }) },
            confirmButton = { TextButton(onClick = { whatsNew = null }) { Text("Entendido") } },
        )
        return
    }

    val update = available ?: return
    AlertDialog(
        onDismissRequest = { if (progress == null) UpdateCenter.dismiss() },
        title = { Text("Nueva versión ${update.name}") },
        text = {
            Column {
                Text(
                    "Tienes la ${Updater.currentName}. Esto es lo nuevo:",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(8.dp))
                Notes(update.notes.ifBlank { "Mejoras y correcciones." })
                progress?.let { p ->
                    Spacer(Modifier.height(12.dp))
                    LinearProgressIndicator(progress = { p }, modifier = Modifier.fillMaxWidth())
                    Text("Descargando… ${(p * 100).toInt()} %", style = MaterialTheme.typography.bodySmall)
                }
                message?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = progress == null,
                onClick = {
                    val ready = downloaded
                    if (ready != null && ready.exists()) {
                        if (!Updater.install(context, ready)) {
                            message = "Permite instalar apps desde Aemeath, vuelve y toca Actualizar otra vez."
                        }
                        return@TextButton
                    }
                    val url = update.apkUrl ?: return@TextButton
                    scope.launch {
                        message = null
                        progress = 0f
                        try {
                            val file = Updater.download(context, url) { progress = it }
                            downloaded = file
                            progress = null
                            if (!Updater.install(context, file)) {
                                message = "Permite instalar apps desde Aemeath, vuelve y toca Actualizar otra vez."
                            }
                        } catch (e: Exception) {
                            progress = null
                            message = "No se pudo descargar. Revisa tu conexión e inténtalo de nuevo."
                        }
                    }
                },
            ) { Text("Actualizar") }
        },
        dismissButton = {
            TextButton(enabled = progress == null, onClick = { UpdateCenter.dismiss() }) { Text("Más tarde") }
        },
    )
}

@Composable
private fun Notes(text: String) {
    Text(
        // Limpia un poco el formato Markdown de GitHub para leerlo como texto
        text.lines().joinToString("\n") { line ->
            line.trimStart('#', ' ').replace("**", "").let { if (it.startsWith("- ") || it.startsWith("* ")) "• " + it.drop(2) else it }
        },
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier
            .heightIn(max = 300.dp)
            .verticalScroll(rememberScrollState()),
    )
}
