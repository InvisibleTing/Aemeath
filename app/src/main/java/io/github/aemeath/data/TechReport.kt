package io.github.aemeath.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import io.github.aemeath.BuildConfig
import io.github.aemeath.playback.SoundController
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Informe técnico para copiar y pegar cuando algo falla. */
object TechReport {

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    private fun notificationsAllowed(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun build(context: Context): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT)
        val sounds = SoundController.sounds.value
        val open = SleepDiary.open.value
        val sb = StringBuilder()
        sb.appendLine("=== Informe técnico de Aemeath ===")
        sb.appendLine("Fecha: ${fmt.format(Date())}")
        sb.appendLine("Versión: ${BuildConfig.VERSION_NAME} (compilación ${BuildConfig.VERSION_CODE})")
        sb.appendLine("Repositorio: ${BuildConfig.GITHUB_REPO}")
        sb.appendLine("Teléfono: ${Build.MANUFACTURER} ${Build.MODEL}")
        sb.appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        sb.appendLine()
        sb.appendLine("Notificaciones permitidas: ${if (notificationsAllowed(context)) "sí" else "no"}")
        sb.appendLine("Sin optimización de batería: ${if (isIgnoringBatteryOptimizations(context)) "sí" else "no"}")
        sb.appendLine("Puede instalar actualizaciones: ${if (context.packageManager.canRequestPackageInstalls()) "sí" else "no"}")
        sb.appendLine()
        sb.appendLine("Reproduciendo: ${if (SoundController.isPlaying.value) "sí" else "no"}")
        sb.appendLine("Sonidos activos: ${if (sounds.isEmpty()) "ninguno" else sounds.entries.joinToString { "${it.key.name} ${(it.value * 100).toInt()}%" }}")
        sb.appendLine("Temporizador: ${SoundController.timerEndsAt.value?.let { fmt.format(Date(it)) } ?: "no"}")
        sb.appendLine("Mezclas guardadas: ${SoundController.savedMixes.value.size}")
        sb.appendLine()
        sb.appendLine("Noches en el diario: ${SleepDiary.nights.value.size}")
        sb.appendLine("Noche en curso: ${open?.let { "desde ${fmt.format(Date(it.start))}" } ?: "no"}")
        sb.appendLine("Cristal líquido: ${if (AppSettings.glass.value) "activado" else "apagado"}${if (Build.VERSION.SDK_INT < 33) " (no compatible, Android 13+)" else ""}")
        sb.appendLine("Modo: ${AppSettings.themeMode.value.label} (ahora ${if (AppSettings.isDay()) "día" else "noche"})")
        sb.appendLine()
        sb.appendLine("Último cierre inesperado:")
        sb.appendLine(AppSettings.lastCrash ?: "ninguno registrado")
        return sb.toString()
    }
}
