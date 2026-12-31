package io.github.aemeath.ui

import android.app.StatusBarManager
import android.appwidget.AppWidgetManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.aemeath.BuildConfig
import io.github.aemeath.R
import io.github.aemeath.data.AppSettings
import io.github.aemeath.data.Backup
import io.github.aemeath.data.TechReport
import io.github.aemeath.data.ThemeMode
import io.github.aemeath.data.Updater
import io.github.aemeath.playback.PlayerWidget
import io.github.aemeath.playback.QuickTile
import kotlinx.coroutines.launch

/** Pide a Android que no cierre Aemeath para ahorrar batería mientras suena de noche. */
fun requestBatteryExemption(context: Context) {
    val pkg = Uri.parse("package:${context.packageName}")
    try {
        context.startActivity(
            Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    } catch (_: ActivityNotFoundException) {
        try {
            context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: ActivityNotFoundException) {
            openAppDetails(context)
        }
    }
}

fun openAppDetails(context: Context) {
    try {
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    } catch (_: ActivityNotFoundException) {
        toast(context, "No se pudieron abrir los ajustes del sistema")
    }
}

private fun toast(context: Context, text: String) = Toast.makeText(context, text, Toast.LENGTH_LONG).show()

/** Pestaña Ajustes, con filas «nombre … valor» agrupadas en paneles de vidrio (estilo Rover). */
@Composable
fun SettingsScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val glass by AppSettings.glass.collectAsState()
    val themeMode by AppSettings.themeMode.collectAsState()
    val seasonal by AppSettings.seasonal.collectAsState()
    val now = rememberNow(3_000L) // vuelve a revisar la batería al regresar de los ajustes del sistema
    val batteryOk = remember(now) { TechReport.isIgnoringBatteryOptimizations(context) }
    var checking by remember { mutableStateOf(false) }
    var report by remember { mutableStateOf<String?>(null) }
    var restoreMessage by remember { mutableStateOf<String?>(null) }
    var themeDialog by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    Backup.export(context, uri)
                    toast(context, "Respaldo guardado")
                } catch (e: Exception) {
                    toast(context, "No se pudo guardar el respaldo")
                }
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                restoreMessage = try {
                    val r = Backup.restore(context, uri)
                    "Listo. Se añadieron ${r.nights} noches al diario y ${r.mixes} mezclas. Lo que ya tenías no se borró."
                } catch (e: Exception) {
                    e.message ?: "No se pudo leer el respaldo."
                }
            }
        }
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = bottomSpace()),
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
    ) {
        item { PageHeader("Ajustes", strap = "Aemeath ${BuildConfig.VERSION_NAME}") }

        // ---------- Apariencia ----------
        item { SectionTitle("Apariencia", strap = "Cómo se ve") }
        item {
            GlassGroup {
                OptionRow(
                    "Modo de la app",
                    onClick = { themeDialog = true },
                    value = themeMode.label,
                    description = "En automático es de día de 7:00 a 19:00",
                    icon = when (themeMode) {
                        ThemeMode.AUTO -> R.drawable.ic_auto_mode
                        ThemeMode.DAY -> R.drawable.ic_sun
                        ThemeMode.NIGHT -> R.drawable.ic_moon
                    },
                    first = true,
                )
                SwitchRow(
                    "Cristal líquido",
                    checked = glass && glassSupported,
                    onChange = { AppSettings.setGlass(it) },
                    description = if (glassSupported) {
                        "Paneles de vidrio que deforman el cielo, con el borde iluminado"
                    } else {
                        "Necesita Android 13 o superior"
                    },
                    icon = R.drawable.ic_auto_mode,
                    enabled = glassSupported,
                )
                SwitchRow(
                    "Decoración de temporada",
                    checked = seasonal,
                    onChange = { AppSettings.setSeasonal(it) },
                    description = "Nieve y estrellitas del 1 de diciembre al 6 de enero",
                    icon = R.drawable.ic_star,
                )
            }
        }

        // ---------- Toda la noche ----------
        item { SectionTitle("Toda la noche", strap = "Que el sonido no se corte") }
        item {
            GlassGroup {
                OptionRow(
                    if (batteryOk) "Sin restricciones de batería" else "Permitir sonar toda la noche",
                    onClick = { if (!batteryOk) requestBatteryExemption(context) else openAppDetails(context) },
                    value = if (batteryOk) "Listo" else "Permitir",
                    description = if (batteryOk) {
                        "Android no cerrará la app para ahorrar batería"
                    } else {
                        "Android podría cerrar Aemeath mientras duermes"
                    },
                    icon = if (batteryOk) R.drawable.ic_check else R.drawable.ic_warning,
                    first = true,
                )
                OptionRow(
                    "Ajustes de la app en Android",
                    onClick = { openAppDetails(context) },
                    description = "En Xiaomi, POCO, Samsung o Motorola revisa «Inicio automático» y «Sin restricciones»",
                    icon = R.drawable.ic_battery,
                )
            }
        }

        // ---------- Acceso rápido ----------
        item { SectionTitle("Acceso rápido", strap = "Sin abrir la app") }
        item {
            val widgets = AppWidgetManager.getInstance(context)
            GlassGroup {
                OptionRow(
                    "Botón en Ajustes rápidos",
                    onClick = {
                        if (Build.VERSION.SDK_INT >= 33) addQuickTile(context)
                        else toast(context, "Baja el panel de arriba, toca el lápiz y arrastra «Aemeath»")
                    },
                    description = "Pausa o vuelve a poner tu última mezcla",
                    value = if (Build.VERSION.SDK_INT >= 33) "Añadir" else null,
                    icon = R.drawable.ic_play,
                    first = true,
                )
                OptionRow(
                    "Widget en la pantalla de inicio",
                    onClick = {
                        if (widgets.isRequestPinAppWidgetSupported) {
                            widgets.requestPinAppWidget(ComponentName(context, PlayerWidget::class.java), null, null)
                        } else {
                            toast(context, "Mantén presionada la pantalla de inicio, entra a Widgets y busca «Aemeath»")
                        }
                    },
                    description = "Reproducir y pausar desde tu pantalla",
                    value = "Añadir",
                    icon = R.drawable.ic_headphones,
                )
            }
        }

        // ---------- Datos ----------
        item { SectionTitle("Tus datos", strap = "Diario, mezclas y ajustes") }
        item {
            GlassGroup {
                OptionRow(
                    "Crear respaldo",
                    onClick = { exportLauncher.launch(Backup.suggestedName()) },
                    description = "Guárdalo para no perderlo si cambias de teléfono",
                    icon = R.drawable.ic_save,
                    first = true,
                )
                OptionRow(
                    "Restaurar respaldo",
                    onClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
                    description = "Se suma a lo que ya tienes, sin borrar nada",
                    icon = R.drawable.ic_nav_diary,
                )
            }
        }

        // ---------- Acerca de ----------
        item { SectionTitle("Acerca de", strap = "Gratis y de código abierto") }
        item {
            GlassGroup {
                OptionRow(
                    if (checking) "Buscando…" else "Buscar actualizaciones",
                    enabled = !checking,
                    onClick = {
                        scope.launch {
                            checking = true
                            val latest = Updater.latest()
                            checking = false
                            when {
                                latest == null -> toast(context, "No se pudo conectar con GitHub. Revisa tu conexión.")
                                latest.versionCode > Updater.currentVersion && latest.apkUrl != null -> UpdateCenter.show(latest)
                                else -> toast(context, "Ya tienes la versión más reciente (${Updater.currentName}).")
                            }
                        }
                    },
                    value = Updater.currentName,
                    icon = R.drawable.ic_check,
                    first = true,
                )
                OptionRow(
                    "Informe técnico",
                    onClick = { report = TechReport.build(context) },
                    description = "Cópialo cuando reportes un problema",
                    icon = R.drawable.ic_warning,
                )
                OptionRow(
                    "Ver en GitHub",
                    onClick = {
                        try {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/${BuildConfig.GITHUB_REPO}"))
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                            )
                        } catch (_: ActivityNotFoundException) {
                            toast(context, "No hay un navegador instalado.")
                        }
                    },
                    value = BuildConfig.GITHUB_REPO.substringAfter('/'),
                    icon = R.drawable.ic_star_border,
                )
            }
        }
        item {
            Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                StarLine()
                Text(
                    "Letras: Pinyon Script, EB Garamond y Montserrat (OFL). Cristal: Backdrop de Kyant0. Iconos: Material Icons.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                )
            }
        }
    }

    if (themeDialog) {
        AlertDialog(
            onDismissRequest = { themeDialog = false },
            icon = { IconBadge(R.drawable.ic_auto_mode, contentDescription = null, size = 44.dp, active = true) },
            title = { Text("Modo de la app") },
            text = {
                Column {
                    ThemeMode.entries.forEachIndexed { i, mode ->
                        OptionRow(
                            mode.label,
                            onClick = {
                                AppSettings.setThemeMode(mode)
                                themeDialog = false
                            },
                            value = if (mode == themeMode) "✓" else null,
                            description = when (mode) {
                                ThemeMode.AUTO -> "Según la hora del día"
                                ThemeMode.DAY -> "Cielo claro siempre"
                                ThemeMode.NIGHT -> "Cielo de noche siempre"
                            },
                            icon = when (mode) {
                                ThemeMode.AUTO -> R.drawable.ic_auto_mode
                                ThemeMode.DAY -> R.drawable.ic_sun
                                ThemeMode.NIGHT -> R.drawable.ic_moon
                            },
                            first = i == 0,
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { themeDialog = false }) { Text("Cerrar") } },
        )
    }

    report?.let { text -> TechReportDialog(text, onDismiss = { report = null }) }
    restoreMessage?.let { msg ->
        AlertDialog(
            onDismissRequest = { restoreMessage = null },
            title = { Text("Restaurar respaldo") },
            text = { Text(msg) },
            confirmButton = { TextButton(onClick = { restoreMessage = null }) { Text("Entendido") } },
        )
    }
}

private fun addQuickTile(context: Context) {
    if (Build.VERSION.SDK_INT < 33) return
    val manager = context.getSystemService(StatusBarManager::class.java) ?: return
    manager.requestAddTileService(
        ComponentName(context, QuickTile::class.java),
        "Aemeath",
        android.graphics.drawable.Icon.createWithResource(context, R.drawable.ic_notification),
        context.mainExecutor,
    ) { result ->
        val text = when (result) {
            StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED -> "Botón añadido a los Ajustes rápidos"
            StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED -> "El botón ya estaba en los Ajustes rápidos"
            else -> null
        }
        if (text != null) toast(context, text)
    }
}

@Composable
private fun TechReportDialog(text: String, onDismiss: () -> Unit) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Informe técnico") },
        text = {
            Column {
                Text(
                    "Cópialo y pégalo cuando reportes un problema.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    modifier = Modifier
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                clipboard.setText(AnnotatedString(text))
                toast(context, "Informe copiado")
            }) { Text("Copiar") }
        },
        dismissButton = {
            Row {
                if (AppSettings.lastCrash != null) {
                    TextButton(onClick = {
                        AppSettings.clearCrash()
                        onDismiss()
                    }) { Text("Borrar errores") }
                }
                TextButton(onClick = onDismiss) { Text("Cerrar") }
            }
        },
    )
}
