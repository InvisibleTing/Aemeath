package io.github.aemeath.ui

import android.app.StatusBarManager
import android.appwidget.AppWidgetManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon as MaterialIcon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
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
    context.startActivity(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    )
}

private fun toast(context: Context, text: String) = Toast.makeText(context, text, Toast.LENGTH_LONG).show()

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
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

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                MaterialIcon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = MaterialTheme.colorScheme.onBackground)
            }
            Text(
                "Ajustes",
                style = MaterialTheme.typography.headlineSmall.copy(shadow = skyTextShadow()),
                fontWeight = FontWeight.SemiBold,
            )
        }

        // ---------- Apariencia ----------
        SectionHeader("Apariencia", icon = R.drawable.ic_auto_mode)
        NightCard(spacing = 8.dp) {
            Text("Modo de la app", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(
                "En automático se ve de día de 7:00 a 19:00 y de noche el resto del tiempo.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                ThemeMode.entries.forEach { mode ->
                    Pill(
                        mode.label,
                        selected = themeMode == mode,
                        onClick = { AppSettings.setThemeMode(mode) },
                        modifier = Modifier.weight(1f),
                        icon = when (mode) {
                            ThemeMode.AUTO -> R.drawable.ic_auto_mode
                            ThemeMode.DAY -> R.drawable.ic_sun
                            ThemeMode.NIGHT -> R.drawable.ic_moon
                        },
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            SwitchRow(
                title = "Cristal líquido",
                description = if (glassSupported) {
                    "Paneles de vidrio que difuminan y deforman el cielo, con el borde iluminado."
                } else {
                    "Necesita Android 13 o superior. En tu teléfono las tarjetas se ven translúcidas."
                },
                checked = glass && glassSupported,
                enabled = glassSupported,
                onChange = { AppSettings.setGlass(it) },
            )
            Spacer(Modifier.height(6.dp))
            SwitchRow(
                title = "Decoración de temporada",
                description = "Nieve y estrellitas del 1 de diciembre al 6 de enero." +
                    if (AppSettings.isHolidaySeason()) " ¡Ya es temporada!" else "",
                checked = seasonal,
                onChange = { AppSettings.setSeasonal(it) },
            )
        }

        // ---------- Batería ----------
        SectionHeader("Sonido toda la noche", icon = R.drawable.ic_battery)
        NightCard(highlight = !batteryOk, spacing = 8.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MaterialIcon(
                    painterResource(if (batteryOk) R.drawable.ic_check else R.drawable.ic_warning),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    if (batteryOk) "Aemeath puede sonar toda la noche" else "Tu teléfono podría cortar el sonido",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Text(
                if (batteryOk) {
                    "Android no cerrará la app para ahorrar batería."
                } else {
                    "Para ahorrar batería, Android puede cerrar Aemeath mientras duermes. Permite que siga funcionando."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                "En Xiaomi, Samsung, Huawei, Oppo y otros, revisa también en los ajustes de la app opciones como " +
                    "«Inicio automático», «Sin restricciones» o «Apps en suspensión».",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                if (!batteryOk) {
                    Pill("Permitir", selected = true, onClick = { requestBatteryExemption(context) }, modifier = Modifier.weight(1f))
                }
                Pill("Ajustes de la app", selected = false, onClick = { openAppDetails(context) }, modifier = Modifier.weight(1f))
            }
        }

        // ---------- Acceso rápido ----------
        SectionHeader("Acceso rápido", icon = R.drawable.ic_play)
        NightCard(spacing = 8.dp) {
            Text("Botón en Ajustes rápidos", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(
                "Baja el panel de arriba, toca el lápiz y arrastra «Aemeath». Pausa al instante o abre tu última mezcla.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (Build.VERSION.SDK_INT >= 33) {
                Pill("Añadir botón", selected = false, onClick = { addQuickTile(context) })
            }
            Spacer(Modifier.height(6.dp))
            Text("Widget", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(
                "Mantén presionada la pantalla de inicio, entra a Widgets y busca «Aemeath».",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val widgets = AppWidgetManager.getInstance(context)
            if (widgets.isRequestPinAppWidgetSupported) {
                Pill("Añadir widget", selected = false, onClick = {
                    widgets.requestPinAppWidget(ComponentName(context, PlayerWidget::class.java), null, null)
                })
            }
        }

        // ---------- Datos ----------
        SectionHeader("Tus datos", icon = R.drawable.ic_save)
        NightCard(spacing = 8.dp) {
            Text(
                "Guarda tu diario de sueño, tus mezclas y tus ajustes en un archivo. Así no los pierdes si cambias de teléfono.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Pill("Crear respaldo", selected = true, onClick = { exportLauncher.launch(Backup.suggestedName()) }, modifier = Modifier.weight(1f))
                Pill("Restaurar", selected = false, onClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }, modifier = Modifier.weight(1f))
            }
        }

        // ---------- Acerca de ----------
        SectionHeader("Acerca de", icon = R.drawable.ic_headphones)
        NightCard(spacing = 8.dp) {
            Text("Aemeath ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(
                "Gratis, sin anuncios y de código abierto.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Pill(
                    if (checking) "Buscando…" else "Buscar actualizaciones",
                    selected = true,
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
                    modifier = Modifier.weight(1f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Pill("Informe técnico", selected = false, onClick = { report = TechReport.build(context) }, modifier = Modifier.weight(1f))
                Pill("Ver en GitHub", selected = false, onClick = {
                    try {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/${BuildConfig.GITHUB_REPO}"))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    } catch (_: ActivityNotFoundException) {
                        toast(context, "No hay un navegador instalado.")
                    }
                }, modifier = Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(24.dp))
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
        Icon.createWithResource(context, R.drawable.ic_notification),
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
private fun SwitchRow(
    title: String,
    description: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onChange, enabled = enabled)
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
