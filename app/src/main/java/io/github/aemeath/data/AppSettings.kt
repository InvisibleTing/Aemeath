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
    private const val KEY_GLASS = "glass"
    private const val KEY_SEASONAL = "seasonal"
    private const val KEY_BATTERY_TIP = "battery_tip_dismissed"
    private const val KEY_CRASH = "last_crash"

    private lateinit var prefs: SharedPreferences

    private val _glass = MutableStateFlow(false)
    /** "Cristal líquido": el cielo de fondo se desenfoca detrás de las tarjetas. */
    val glass: StateFlow<Boolean> = _glass.asStateFlow()

    private val _seasonal = MutableStateFlow(true)
    /** Decoración de temporada (nieve navideña del 1 de diciembre al 6 de enero). */
    val seasonal: StateFlow<Boolean> = _seasonal.asStateFlow()

    private val _batteryTipDismissed = MutableStateFlow(false)
    val batteryTipDismissed: StateFlow<Boolean> = _batteryTipDismissed.asStateFlow()

    fun init(context: Context) {
        if (::prefs.isInitialized) return
        prefs = context.getSharedPreferences("aemeath_settings", Context.MODE_PRIVATE)
        _glass.value = prefs.getBoolean(KEY_GLASS, false)
        _seasonal.value = prefs.getBoolean(KEY_SEASONAL, true)
        _batteryTipDismissed.value = prefs.getBoolean(KEY_BATTERY_TIP, false)
        installCrashRecorder()
    }

    fun setGlass(on: Boolean) {
        _glass.value = on
        prefs.edit().putBoolean(KEY_GLASS, on).apply()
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
                prefs.edit().putString(KEY_CRASH, text).commit() // commit: la app está por cerrarse
            } catch (_: Throwable) {
            }
            previous?.uncaughtException(thread, error)
        }
    }
}
