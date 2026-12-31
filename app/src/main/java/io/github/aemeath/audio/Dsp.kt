package io.github.aemeath.audio

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

const val SAMPLE_RATE = 44100

/** Curva suave 0..1 (smoothstep). */
fun smooth(t: Float): Float {
    val c = t.coerceIn(0f, 1f)
    return c * c * (3f - 2f * c)
}

/** Filtro biquad según el "Audio EQ Cookbook" de Robert Bristow-Johnson. */
class Biquad {
    enum class Type { LOW_PASS, HIGH_PASS, BAND_PASS }

    private var b0 = 1f
    private var b1 = 0f
    private var b2 = 0f
    private var a1 = 0f
    private var a2 = 0f
    private var x1 = 0f
    private var x2 = 0f
    private var y1 = 0f
    private var y2 = 0f

    fun set(type: Type, freq: Float, q: Float = 0.707f): Biquad {
        val f = freq.coerceIn(10f, SAMPLE_RATE * 0.45f)
        val w0 = 2.0 * PI * f / SAMPLE_RATE
        val cosW = cos(w0)
        val alpha = sin(w0) / (2.0 * q)
        val nb0: Double
        val nb1: Double
        val nb2: Double
        when (type) {
            Type.LOW_PASS -> {
                nb0 = (1 - cosW) / 2; nb1 = 1 - cosW; nb2 = (1 - cosW) / 2
            }
            Type.HIGH_PASS -> {
                nb0 = (1 + cosW) / 2; nb1 = -(1 + cosW); nb2 = (1 + cosW) / 2
            }
            Type.BAND_PASS -> {
                nb0 = alpha; nb1 = 0.0; nb2 = -alpha
            }
        }
        val a0 = 1 + alpha
        b0 = (nb0 / a0).toFloat()
        b1 = (nb1 / a0).toFloat()
        b2 = (nb2 / a0).toFloat()
        a1 = (-2 * cosW / a0).toFloat()
        a2 = ((1 - alpha) / a0).toFloat()
        return this
    }

    fun process(x: Float): Float {
        val y = b0 * x + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2
        x2 = x1; x1 = x
        y2 = y1; y1 = y
        return y
    }
}

/**
 * Valor aleatorio que se mueve suavemente entre [min] y [max];
 * cambia de objetivo aproximadamente cada [periodSec] segundos.
 */
class SmoothRandom(
    private val periodSec: Float,
    private val min: Float,
    private val max: Float,
    private val rnd: Random,
) {
    private var from = rnd.nextFloat()
    private var to = rnd.nextFloat()
    private var pos = 0
    private var len = newLength()

    private fun newLength(): Int =
        (periodSec * (0.6f + rnd.nextFloat() * 0.8f) * SAMPLE_RATE).toInt().coerceAtLeast(1)

    fun next(): Float {
        if (pos >= len) {
            from = to
            to = rnd.nextFloat()
            pos = 0
            len = newLength()
        }
        val s = smooth(pos.toFloat() / len)
        pos++
        return min + (max - min) * (from + (to - from) * s)
    }
}

/** Número aleatorio entre [from] y [to]. */
fun Random.range(from: Float, to: Float): Float = from + nextFloat() * (to - from)

/** Impacto breve: ruido filtrado que se apaga rápido (gotas, golpes, chasquidos). */
class Drop {
    private val filter = Biquad()
    private var env = 0f
    private var amp = 0f
    private var decay = 0.99f

    fun fire(freq: Float, q: Float, amplitude: Float, ms: Float) {
        filter.set(Biquad.Type.BAND_PASS, freq, q)
        env = 1f
        amp = amplitude
        decay = kotlin.math.exp(-1f / (SAMPLE_RATE * ms / 1000f))
    }

    fun process(noise: Float): Float {
        if (env < 0.001f) return 0f
        val v = filter.process(noise) * env * amp
        env *= decay
        return v
    }
}

/**
 * Ráfaga de ruido sin resonancia (gotas, golpecitos).
 * Usa filtros de un polo, que no "suenan" a ninguna nota: así las gotas
 * nunca se oyen como pitidos.
 */
class NoiseBurst {
    private var env = 0f
    private var attacking = false
    private var amp = 0f
    private var decay = 0.99f
    private var lpA = 1f
    private var hpA = 0f
    private var lp = 0f
    private var hpX = 0f
    private var hpY = 0f

    /** [lowHz]..[highHz]: banda de la gota; [ms]: cuánto dura. */
    fun fire(lowHz: Float, highHz: Float, amplitude: Float, ms: Float) {
        env = 0f
        attacking = true
        amp = amplitude
        decay = kotlin.math.exp(-1f / (SAMPLE_RATE * ms / 1000f))
        lpA = 1f - kotlin.math.exp(-2f * PI.toFloat() * highHz / SAMPLE_RATE)
        hpA = kotlin.math.exp(-2f * PI.toFloat() * lowHz / SAMPLE_RATE)
    }

    fun process(noise: Float): Float {
        if (!attacking && env < 0.0005f) return 0f
        if (attacking) {
            env += 0.25f // ataque de ~0.1 ms: sin chasquido
            if (env >= 1f) {
                env = 1f
                attacking = false
            }
        } else {
            env *= decay
        }
        lp += lpA * (noise - lp)
        val y = hpA * (hpY + lp - hpX)
        hpX = lp
        hpY = y
        return y * env * amp
    }
}
