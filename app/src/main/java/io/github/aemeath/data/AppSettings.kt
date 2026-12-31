package io.github.aemeath.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.PrintWriter
import java.io.StringWriter
import java.util.Calendar

/** Preferencias de la app (apariencia, avisos) y registro del último error. */
object AppSettings {
    // Clave nueva: el cristal líquido ahora viene encendido para todos
    private const val KEY_GLASS = "liquid_glass"
    private const val KEY_GLASS_AUTO_OFF = "liquid_glass_auto_off"
    private const val KEY_THEME = "theme_mode"
    private const val KEY_SEASONAL = "seasonal"
    private const val KEY_SLEEP_SOUNDS = "sleep_starts_sounds"
    private const val KEY_BATTERY_TIP = "battery_tip_dismissed"
    private const val KEY_CRASH = "last_crash"

    private lateinit var prefs: SharedPreferences

    private val _glass = MutableStateFlow(true)
    /** "Cristal líquido": paneles de vidrio que difuminan y deforman el cielo (Android 13+). */
    val glass: StateFlow<Boolean> = _glass.asStateFlow()

    private val _seasonal = MutableStateFlow(true)
    /** Decoración de temporada (nieve navideña del 1 de diciembre al 6 de enero). */
    val seasonal: StateFlow<Boolean> = _seasonal.asStateFlow()

    private val _themeMode = MutableStateFlow(ThemeMode.AUTO)
    /** Modo día / noche de la app. */
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    /** El cristal se apagó solo porque la app se cerró con él puesto (para avisar una vez). */
    var glassAutoOff: Boolean = false
        private set

    private val _sleepStartsSounds = MutableStateFlow(true)
    /** Al tocar «Empezar a dormir» también empiezan a sonar tus sonidos. */
    val sleepStartsSounds: StateFlow<Boolean> = _sleepStartsSounds.asStateFlow()

    private val _batteryTipDismissed = MutableStateFlow(false)
    val batteryTipDismissed: StateFlow<Boolean> = _batteryTipDismissed.asStateFlow()

    fun init(context: Context) {
        if (::prefs.isInitialized) return
        prefs = context.getSharedPreferences("aemeath_settings", Context.MODE_PRIVATE)
        _glass.value = prefs.getBoolean(KEY_GLASS, true)
        _themeMode.value = ThemeMode.entries.firstOrNull { it.name == prefs.getString(KEY_THEME, null) } ?: ThemeMode.AUTO
        glassAutoOff = prefs.getBoolean(KEY_GLASS_AUTO_OFF, false)
        if (glassAutoOff) prefs.edit().remove(KEY_GLASS_AUTO_OFF).apply()
        _seasonal.value = prefs.getBoolean(KEY_SEASONAL, true)
        _sleepStartsSounds.value = prefs.getBoolean(KEY_SLEEP_SOUNDS, true)
        _batteryTipDismissed.value = prefs.getBoolean(KEY_BATTERY_TIP, false)
        installCrashRecorder()
    }

    fun setGlass(on: Boolean) {
        _glass.value = on
        prefs.edit().putBoolean(KEY_GLASS, on).apply()
    }

    fun setThemeMode(mode: ThemeMode) {
        _themeMode.value = mode
        prefs.edit().putString(KEY_THEME, mode.name).apply()
    }

    /** ¿Toca el aspecto de día? En automático: de 7:00 a 18:59. */
    fun isDay(now: Long = System.currentTimeMillis()): Boolean = when (_themeMode.value) {
        ThemeMode.DAY -> true
        ThemeMode.NIGHT -> false
        ThemeMode.AUTO -> Calendar.getInstance().apply { timeInMillis = now }.get(Calendar.HOUR_OF_DAY) in 7..18
    }

    /** Apaga el cristal líquido si falló en este teléfono. */
    fun disableGlassAfterError() {
        if (!_glass.value) return
        _glass.value = false
        prefs.edit().putBoolean(KEY_GLASS, false).commit()
    }

    fun setSleepStartsSounds(on: Boolean) {
        _sleepStartsSounds.value = on
        prefs.edit().putBoolean(KEY_SLEEP_SOUNDS, on).apply()
    }

    fun setSeasonal(on: Boolean) {
        _seasonal.value = on
        prefs.edit().putBoolean(KEY_SEASONAL, on).apply()
    }

    fun dismissBatteryTip() {
        _batteryTipDismissed.value = true
        prefs.edit().putBoolean(KEY_BATTERY_TIP, true).apply()
    }

    /** True del 1 de diciembre al 6 de enero. */
    fun isHolidaySeason(now: Long = System.currentTimeMillis()): Boolean {
        val c = Calendar.getInstance().apply { timeInMillis = now }
        val month = c.get(Calendar.MONTH)
        val day = c.get(Calendar.DAY_OF_MONTH)
        return month == Calendar.DECEMBER || (month == Calendar.JANUARY && day <= 6)
    }

    /** Mostrar la nieve: estamos en temporada y la opción está activada. */
    fun showSeasonal(): Boolean = _seasonal.value && isHolidaySeason()

    // ---------------- Registro de errores ----------------

    val lastCrash: String? get() = prefs.getString(KEY_CRASH, null)

    fun clearCrash() {
        prefs.edit().remove(KEY_CRASH).apply()
    }

    /** Guarda el último cierre inesperado para mostrarlo en el informe técnico. */
    private fun installCrashRecorder() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try {
                val sw = StringWriter()
                error.printStackTrace(PrintWriter(sw))
                val text = "${java.util.Date()} · hilo ${thread.name}\n" + sw.toString().take(4000)
                val edit = prefs.edit().putString(KEY_CRASH, text)
                // Si la app se cierra con el cristal líquido puesto, se apaga para la próxima vez
                if (_glass.value && text.contains("glass", ignoreCase = true)) {
                    edit.putBoolean(KEY_GLASS, false).putBoolean(KEY_GLASS_AUTO_OFF, true)
                }
                edit.commit() // commit: la app está por cerrarse
            } catch (_: Throwable) {
            }
            previous?.uncaughtException(thread, error)
        }
    }
}

/** Aspecto de la app: automático según la hora, siempre de día o siempre de noche. */
enum class ThemeMode(val label: String) {
    AUTO("Automático"),
    DAY("Día"),
    NIGHT("Noche"),
}
