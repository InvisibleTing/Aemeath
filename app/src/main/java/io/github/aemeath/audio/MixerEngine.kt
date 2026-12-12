package io.github.aemeath.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Process
import java.util.concurrent.atomic.AtomicIntegerArray
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sign
import kotlin.math.tanh

/**
 * Mezclador en tiempo real: suma los sonidos activos y los envía a un AudioTrack.
 * Los cambios de volumen se suavizan para que nunca haya chasquidos.
 */
class MixerEngine {
    private val types = SoundType.entries
    private val targetVolumes = AtomicIntegerArray(types.size) // bits de Float
    private val currentVolumes = FloatArray(types.size)
    private val generators = arrayOfNulls<SoundGenerator>(types.size)

    @Volatile private var masterTarget = 1f
    @Volatile private var running = false
    private var master = 0f
    private var thread: Thread? = null

    fun setVolume(type: SoundType, volume: Float) {
        targetVolumes.set(type.ordinal, volume.coerceIn(0f, 1f).toRawBits())
    }

    /** Volumen general 0..1 (lo usa el temporizador para desvanecer). */
    fun setMaster(volume: Float) {
        masterTarget = volume.coerceIn(0f, 1f)
    }

    @Synchronized
    fun start() {
        if (running) return
        running = true
        thread = Thread({ loop() }, "AemeathMixer").also { it.start() }
    }

    @Synchronized
    fun stop() {
        running = false
        thread?.join(1000)
        thread = null
    }

    private fun loop() {
        Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
        val frames = 2048
        val minBuffer = AudioTrack.getMinBufferSize(
            SAMPLE_RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_FLOAT,
        )
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setBufferSizeInBytes(max(minBuffer, frames * 4 * 4))
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        val buffer = FloatArray(frames)
        val volumeStep = 1f / (SAMPLE_RATE * 0.6f)  // 0.6 s de 0 a 100 %
        val masterStep = 1f / (SAMPLE_RATE * 1.0f)  // 1 s de 0 a 100 %
        master = 0f
        track.play()
        try {
            while (running) {
                buffer.fill(0f)
                for (i in types.indices) {
                    val target = Float.fromBits(targetVolumes.get(i))
                    var current = currentVolumes[i]
                    if (target <= 0f && current <= 0f) {
                        generators[i] = null // se reinicia limpio la próxima vez
                        continue
                    }
                    val gen = generators[i] ?: types[i].factory().also { generators[i] = it }
                    val gain = types[i].gain
                    for (j in 0 until frames) {
                        current = if (current < target) min(target, current + volumeStep)
                        else max(target, current - volumeStep)
                        // Curva cuadrática: el deslizador se siente más natural
                        buffer[j] += gen.next() * gain * current * current
                    }
                    currentVolumes[i] = current
                }
                val mt = masterTarget
                for (j in 0 until frames) {
                    master = if (master < mt) min(mt, master + masterStep) else max(mt, master - masterStep)
                    buffer[j] = softClip(buffer[j] * master)
                }
                track.write(buffer, 0, frames, AudioTrack.WRITE_BLOCKING)
            }
        } finally {
            track.pause()
            track.flush()
            track.release()
        }
    }

    /** Lineal hasta 0.8; por encima comprime suavemente para no saturar. */
    private fun softClip(x: Float): Float {
        val a = abs(x)
        return if (a < 0.8f) x else sign(x) * (0.8f + 0.2f * tanh((a - 0.8f) / 0.2f))
    }
}
