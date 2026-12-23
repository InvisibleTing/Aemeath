package io.github.aemeath.playback

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import io.github.aemeath.audio.MixerEngine
import io.github.aemeath.audio.SoundType
import io.github.aemeath.data.Mix
import io.github.aemeath.data.MixStore
import io.github.aemeath.data.SleepDiary
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.min

/**
 * Punto central de control: la interfaz y el servicio hablan con este objeto.
 * Mantiene el estado (sonidos activos, reproducción, temporizador, mezclas).
 */
object SoundController {
    /** Tiempo máximo de desvanecimiento al final del temporizador. */
    private const val MAX_FADE_MS = 5 * 60_000L
    const val DEFAULT_VOLUME = 0.6f

    private lateinit var appContext: Context
    private lateinit var store: MixStore
    private val engine = MixerEngine()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var timerJob: Job? = null
    private var stopJob: Job? = null

    private val _sounds = MutableStateFlow<Map<SoundType, Float>>(emptyMap())
    val sounds: StateFlow<Map<SoundType, Float>> = _sounds.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    /** Momento (epoch ms) en que termina el temporizador, o null. */
    private val _timerEndsAt = MutableStateFlow<Long?>(null)
    val timerEndsAt: StateFlow<Long?> = _timerEndsAt.asStateFlow()

    private val _savedMixes = MutableStateFlow<List<Mix>>(emptyList())
    val savedMixes: StateFlow<List<Mix>> = _savedMixes.asStateFlow()

    fun init(context: Context) {
        if (::appContext.isInitialized) return
        appContext = context.applicationContext
        store = MixStore(appContext)
        _sounds.value = store.loadLastSounds()
        _savedMixes.value = store.loadMixes()
    }

    // ---------- Sonidos ----------

    fun toggle(type: SoundType) {
        if (_sounds.value.containsKey(type)) remove(type) else setVolume(type, DEFAULT_VOLUME)
    }

    fun setVolume(type: SoundType, volume: Float) {
        _sounds.value = _sounds.value + (type to volume)
        engine.setVolume(type, volume)
        persist()
        if (!_isPlaying.value) play()
    }

    private fun remove(type: SoundType) {
        _sounds.value = _sounds.value - type
        engine.setVolume(type, 0f)
        persist()
        if (_sounds.value.isEmpty()) pause()
    }

    fun applyMix(mix: Mix) {
        SoundType.entries.forEach { engine.setVolume(it, mix.sounds[it] ?: 0f) }
        _sounds.value = mix.sounds
        persist()
        play()
    }

    private var notifiedKeys: Set<SoundType> = emptySet()

    private fun persist() {
        store.saveLastSounds(_sounds.value)
        // Al mover un volumen no hace falta redibujar el widget, solo al cambiar los sonidos
        if (_sounds.value.keys != notifiedKeys) {
            notifiedKeys = _sounds.value.keys
            notifyShortcuts()
        }
    }

    // ---------- Reproducción ----------

    fun togglePlay() = if (_isPlaying.value) pause() else play()

    fun play() {
        if (_sounds.value.isEmpty()) return
        stopJob?.cancel()
        stopJob = null
        _sounds.value.forEach { (type, volume) -> engine.setVolume(type, volume) }
        if (timerJob == null) engine.setMaster(1f)
        engine.start()
        SleepDiary.onSoundsStarted(_sounds.value.keys)
        if (!_isPlaying.value) {
            _isPlaying.value = true
            notifyShortcuts()
            ContextCompat.startForegroundService(
                appContext, Intent(appContext, SleepSoundService::class.java),
            )
        }
    }

    fun pause() {
        cancelTimer()
        if (!_isPlaying.value) return
        _isPlaying.value = false
        notifyShortcuts()
        engine.setMaster(0f)
        stopJob?.cancel()
        stopJob = scope.launch {
            delay(1200) // deja terminar el desvanecimiento de 1 s
            engine.stop()
        }
        appContext.stopService(Intent(appContext, SleepSoundService::class.java))
    }

    // ---------- Temporizador ----------

    fun setTimer(minutes: Int?) {
        cancelTimer()
        if (minutes == null || _sounds.value.isEmpty()) return
        val total = minutes * 60_000L
        val endsAt = System.currentTimeMillis() + total
        val fade = min(MAX_FADE_MS, total / 2)
        _timerEndsAt.value = endsAt
        play()
        timerJob = scope.launch {
            while (true) {
                val remaining = endsAt - System.currentTimeMillis()
                if (remaining <= 0) break
                if (remaining < fade) {
                    val r = remaining.toFloat() / fade
                    engine.setMaster(r * r)
                }
                delay(1000)
            }
            timerJob = null
            pause()
        }
    }

    private fun cancelTimer() {
        timerJob?.cancel()
        timerJob = null
        _timerEndsAt.value = null
        if (_isPlaying.value) engine.setMaster(1f)
    }

    // ---------- Mezclas guardadas ----------

    fun saveCurrentMix(name: String) {
        if (_sounds.value.isEmpty()) return
        val clean = name.trim().ifEmpty { "Mi mezcla" }
        val updated = _savedMixes.value.filterNot { it.name == clean } + Mix(clean, _sounds.value)
        _savedMixes.value = updated
        store.saveMixes(updated)
    }

    /** Une mezclas de un respaldo; una con el mismo nombre se reemplaza. Devuelve cuántas llegaron. */
    fun importMixes(mixes: List<Mix>): Int {
        if (mixes.isEmpty()) return 0
        val names = mixes.map { it.name }.toSet()
        val updated = _savedMixes.value.filterNot { it.name in names } + mixes
        _savedMixes.value = updated
        store.saveMixes(updated)
        return mixes.size
    }

    /** Avisa al widget y al botón de Ajustes rápidos que cambió lo que suena. */
    private fun notifyShortcuts() {
        if (!::appContext.isInitialized) return
        PlayerWidget.updateAll(appContext)
        QuickTile.refresh(appContext)
    }

    fun deleteMix(mix: Mix) {
        val updated = _savedMixes.value - mix
        _savedMixes.value = updated
        store.saveMixes(updated)
    }
}
