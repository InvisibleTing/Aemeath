package io.github.aemeath.data

import android.content.Context
import android.content.SharedPreferences
import io.github.aemeath.audio.SoundType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import kotlin.math.abs

/** Una noche registrada en el diario. */
data class SleepNight(
    val bedtime: Long,      // cuando empezaron los sonidos (epoch ms)
    val wake: Long,         // cuando despertaste
    val latencyMin: Int,    // lo que tardaste en dormirte
    val awakenings: Int,    // veces que despertaste (3 = tres o más)
    val rating: Int,        // tu calificación, 1 a 5 estrellas
    val sounds: List<String>,
    val score: Int,         // puntuación 0..100 calculada al guardar
) {
    /** Minutos dormidos estimados. */
    val asleepMinutes: Int
        get() = ((wake - bedtime) / 60_000L - latencyMin).toInt().coerceAtLeast(0)
}

/** Noche en curso: empezó al poner los sonidos y aún no se cierra. */
data class OpenNight(val start: Long, val sounds: List<String>)

/** Resultado de la puntuación, con una frase amable. */
data class ScoreLabel(val title: String, val message: String)

/**
 * Diario de sueño. Todo se guarda solo en el teléfono (SharedPreferences), sin internet.
 */
object SleepDiary {
    private const val HOUR = 3_600_000L
    private const val KEY_NIGHTS = "sleep_nights"
    private const val KEY_OPEN = "sleep_open"

    /** Horas en las que poner sonidos empieza a registrar la noche automáticamente. */
    private const val NIGHT_FROM = 18
    private const val NIGHT_TO = 5

    /** Desde cuántas horas después de acostarte se ofrece la tarjeta de la mañana. */
    const val CHECK_IN_AFTER_HOURS = 3

    private lateinit var prefs: SharedPreferences

    private val _nights = MutableStateFlow<List<SleepNight>>(emptyList())
    val nights: StateFlow<List<SleepNight>> = _nights.asStateFlow()

    private val _open = MutableStateFlow<OpenNight?>(null)
    val open: StateFlow<OpenNight?> = _open.asStateFlow()

    fun init(context: Context) {
        if (::prefs.isInitialized) return
        prefs = context.getSharedPreferences("aemeath_sleep", Context.MODE_PRIVATE)
        _nights.value = loadNights()
        _open.value = loadOpen()
        // Una noche abierta de hace más de 20 horas ya no tiene sentido completarla
        val o = _open.value
        if (o != null && System.currentTimeMillis() - o.start > 20 * HOUR) discardOpen()
    }

    fun isNightTime(now: Long = System.currentTimeMillis()): Boolean {
        val hour = Calendar.getInstance().apply { timeInMillis = now }.get(Calendar.HOUR_OF_DAY)
        return hour >= NIGHT_FROM || hour < NIGHT_TO
    }

    /** Se llama al empezar a sonar. De noche abre el registro automáticamente. */
    fun onSoundsStarted(sounds: Collection<SoundType>) {
        if (_open.value != null) return
        if (!isNightTime()) return
        startNight(sounds)
    }

    /** Empieza a registrar la noche a mano (por ejemplo, una siesta o si te acuestas temprano). */
    fun startNight(sounds: Collection<SoundType>) {
        if (_open.value != null) return
        val night = OpenNight(System.currentTimeMillis(), sounds.map { it.name })
        _open.value = night
        prefs.edit().putString(KEY_OPEN, JSONObject().put("start", night.start).put("sounds", JSONArray(night.sounds)).toString()).apply()
    }

    fun discardOpen() {
        _open.value = null
        prefs.edit().remove(KEY_OPEN).apply()
    }

    /** True si ya pasó suficiente tiempo como para preguntar cómo dormiste. */
    fun isReadyForCheckIn(now: Long = System.currentTimeMillis()): Boolean {
        val o = _open.value ?: return false
        return now - o.start >= CHECK_IN_AFTER_HOURS * HOUR
    }

    /** Cierra la noche con las respuestas de la mañana y devuelve la noche guardada. */
    fun complete(wake: Long, latencyMin: Int, awakenings: Int, rating: Int): SleepNight? {
        val o = _open.value ?: return null
        val base = SleepNight(o.start, wake.coerceAtLeast(o.start + 60_000L), latencyMin, awakenings, rating, o.sounds, 0)
        val night = base.copy(score = score(base, _nights.value))
        val updated = (_nights.value + night).sortedBy { it.bedtime }
        _nights.value = updated
        saveNights(updated)
        discardOpen()
        return night
    }

    /** Une noches de un respaldo (las que ya tienes no se duplican). Devuelve cuántas se añadieron. */
    fun importNights(list: List<SleepNight>): Int {
        val existing = _nights.value.map { it.bedtime }.toSet()
        val fresh = list.filter { it.bedtime !in existing }.distinctBy { it.bedtime }
        if (fresh.isEmpty()) return 0
        val updated = (_nights.value + fresh).sortedBy { it.bedtime }
        _nights.value = updated
        saveNights(updated)
        return fresh.size
    }

    fun delete(night: SleepNight) {
        val updated = _nights.value - night
        _nights.value = updated
        saveNights(updated)
    }

    // ---------------- Puntuación ----------------

    /**
     * Puntuación 0..100:
     *  - Duración (40): lo ideal para un adulto es entre 7 y 9 horas.
     *  - Tiempo en dormirte (15), despertares (15) y tu calificación (20).
     *  - Regularidad (10): acostarte a una hora parecida a la de tus noches anteriores.
     */
    fun score(night: SleepNight, history: List<SleepNight>): Int {
        val hours = night.asleepMinutes / 60f
        val duration = when {
            hours < 4f -> 0f
            hours < 7f -> 40f * (hours - 4f) / 3f
            hours <= 9f -> 40f
            else -> (40f - (hours - 9f) * 10f).coerceAtLeast(20f)
        }
        val latency = when {
            night.latencyMin <= 15 -> 15f
            night.latencyMin <= 30 -> 10f
            night.latencyMin <= 45 -> 6f
            night.latencyMin <= 60 -> 3f
            else -> 0f
        }
        val wakes = when (night.awakenings) {
            0 -> 15f
            1 -> 10f
            2 -> 5f
            else -> 0f
        }
        val rating = night.rating.coerceIn(1, 5) * 4f
        val previous = history.filter { it.bedtime < night.bedtime }.takeLast(7)
        val regularity = if (previous.isEmpty()) {
            10f
        } else {
            val avg = previous.map { bedMinutes(it.bedtime) }.average()
            val diff = abs(bedMinutes(night.bedtime) - avg)
            when {
                diff <= 30 -> 10f
                diff <= 60 -> 6f
                diff <= 120 -> 3f
                else -> 0f
            }
        }
        return (duration + latency + wakes + rating + regularity).toInt().coerceIn(0, 100)
    }

    /** Minutos desde el mediodía: así las 23:00 y la 01:00 quedan cerca una de otra. */
    fun bedMinutes(time: Long): Int {
        val c = Calendar.getInstance().apply { timeInMillis = time }
        val minutes = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
        return (minutes - 12 * 60 + 24 * 60) % (24 * 60)
    }

    fun label(night: SleepNight): ScoreLabel {
        val hours = night.asleepMinutes / 60f
        val title = when {
            night.score >= 85 -> "Excelente"
            night.score >= 70 -> "Buena noche"
            night.score >= 50 -> "Regular"
            else -> "Noche difícil"
        }
        val message = when {
            hours < 6f -> "Dormiste menos de 6 horas. Intenta acostarte un poco más temprano hoy."
            night.latencyMin >= 60 -> "Te costó dormirte. Prueba la respiración 4-7-8 antes de acostarte."
            night.awakenings >= 2 -> "Despertaste varias veces. Un sonido constante, como la lluvia o el ventilador, puede ayudar."
            hours > 9.5f -> "Dormiste mucho. Si te sientes cansado, intenta mantener horarios regulares."
            night.score >= 85 -> "¡Así se descansa! Mantén esta rutina."
            else -> "Vas bien. Acostarte a la misma hora cada día ayuda mucho."
        }
        return ScoreLabel(title, message)
    }

    // ---------------- Guardado ----------------

    private fun loadNights(): List<SleepNight> = try {
        val array = JSONArray(prefs.getString(KEY_NIGHTS, "[]"))
        (0 until array.length()).map { i ->
            val o = array.getJSONObject(i)
            val sounds = o.optJSONArray("sounds")
            SleepNight(
                bedtime = o.getLong("bed"),
                wake = o.getLong("wake"),
                latencyMin = o.optInt("lat"),
                awakenings = o.optInt("wakes"),
                rating = o.optInt("rating", 3),
                sounds = if (sounds == null) emptyList() else (0 until sounds.length()).map { sounds.getString(it) },
                score = o.optInt("score"),
            )
        }.sortedBy { it.bedtime }
    } catch (e: Exception) {
        emptyList()
    }

    private fun saveNights(list: List<SleepNight>) {
        val array = JSONArray()
        list.forEach { n ->
            array.put(
                JSONObject()
                    .put("bed", n.bedtime).put("wake", n.wake).put("lat", n.latencyMin)
                    .put("wakes", n.awakenings).put("rating", n.rating)
                    .put("sounds", JSONArray(n.sounds)).put("score", n.score),
            )
        }
        prefs.edit().putString(KEY_NIGHTS, array.toString()).apply()
    }

    private fun loadOpen(): OpenNight? = try {
        prefs.getString(KEY_OPEN, null)?.let { raw ->
            val o = JSONObject(raw)
            val s = o.optJSONArray("sounds")
            OpenNight(o.getLong("start"), if (s == null) emptyList() else (0 until s.length()).map { s.getString(it) })
        }
    } catch (e: Exception) {
        null
    }
}
