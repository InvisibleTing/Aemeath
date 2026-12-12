package io.github.aemeath.audio

import io.github.aemeath.audio.Biquad.Type.BAND_PASS
import io.github.aemeath.audio.Biquad.Type.HIGH_PASS
import io.github.aemeath.audio.Biquad.Type.LOW_PASS
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Cada sonido se sintetiza en tiempo real, muestra por muestra.
 * No hay archivos de audio: los bucles nunca se repiten de forma audible
 * y el proyecto no depende de grabaciones con licencia.
 */
abstract class SoundGenerator {
    protected val rnd = Random(System.nanoTime())
    protected fun white(): Float = rnd.nextFloat() * 2f - 1f

    /** Devuelve la siguiente muestra (mono, aprox. -1..1). */
    abstract fun next(): Float
}

class WhiteNoise : SoundGenerator() {
    override fun next(): Float = white()
}

/** Ruido rosa (filtro de Paul Kellet). */
class PinkNoise : SoundGenerator() {
    private var b0 = 0f
    private var b1 = 0f
    private var b2 = 0f
    private var b3 = 0f
    private var b4 = 0f
    private var b5 = 0f
    private var b6 = 0f

    override fun next(): Float {
        val w = white()
        b0 = 0.99886f * b0 + w * 0.0555179f
        b1 = 0.99332f * b1 + w * 0.0750759f
        b2 = 0.96900f * b2 + w * 0.1538520f
        b3 = 0.86650f * b3 + w * 0.3104856f
        b4 = 0.55000f * b4 + w * 0.5329522f
        b5 = -0.7616f * b5 - w * 0.0168980f
        val out = b0 + b1 + b2 + b3 + b4 + b5 + b6 + w * 0.5362f
        b6 = w * 0.115926f
        return out * 0.11f
    }
}

/** Ruido marrón (browniano): grave y envolvente. */
class BrownNoise : SoundGenerator() {
    private var last = 0f
    override fun next(): Float {
        last = (last + 0.02f * white()) / 1.02f
        return last * 3.5f
    }
}

class Rain : SoundGenerator() {
    private val pink = PinkNoise()
    private val hp = Biquad().set(HIGH_PASS, 400f)
    private val lp = Biquad().set(LOW_PASS, 6000f)
    private val intensity = SmoothRandom(8f, 0.75f, 1f, rnd)
    private val dropFilter = Biquad()
    private var dropEnv = 0f
    private var dropAmp = 0f
    private var dropDecay = 0.99f

    override fun next(): Float {
        var s = lp.process(hp.process(pink.next())) * intensity.next()
        // Gotas individuales (~25 por segundo)
        if (rnd.nextFloat() < 25f / SAMPLE_RATE) {
            dropEnv = 1f
            dropAmp = 0.15f + rnd.nextFloat() * 0.35f
            dropDecay = exp(-1f / (SAMPLE_RATE * (0.004f + rnd.nextFloat() * 0.012f)))
            dropFilter.set(BAND_PASS, 1500f + rnd.nextFloat() * 4000f, 2f)
        }
        if (dropEnv > 0.001f) {
            s += dropFilter.process(white()) * dropEnv * dropAmp
            dropEnv *= dropDecay
        }
        return s
    }
}

class Thunder : SoundGenerator() {
    private val brown = BrownNoise()
    private val lp = Biquad()
    private val rumble = SmoothRandom(0.4f, 0.3f, 1f, rnd)
    private var wait = nextWait(4f)
    private var t = 0
    private var len = 1
    private var active = false
    private var amp = 1f

    private fun nextWait(minSec: Float) = ((minSec + rnd.nextFloat() * 30f) * SAMPLE_RATE).toInt()

    override fun next(): Float {
        if (!active) {
            if (--wait <= 0) {
                active = true
                t = 0
                len = ((4f + rnd.nextFloat() * 5f) * SAMPLE_RATE).toInt()
                amp = 0.5f + rnd.nextFloat() * 0.5f
                lp.set(LOW_PASS, 120f + rnd.nextFloat() * 200f, 0.8f)
            }
            return 0f
        }
        val x = t.toFloat() / len
        val env = if (x < 0.08f) smooth(x / 0.08f) else exp(-(x - 0.08f) * 4f) * (1f - x)
        t++
        if (t >= len) {
            active = false
            wait = nextWait(12f)
        }
        return lp.process(brown.next()) * env * rumble.next() * amp
    }
}

class Ocean : SoundGenerator() {
    private val brown = BrownNoise()
    private val pink = PinkNoise()
    private val lp = Biquad()
    private var phase = 0.0
    private var period = newPeriod()
    private var counter = 0

    private fun newPeriod() = 7.0 + rnd.nextDouble() * 5.0

    override fun next(): Float {
        phase += 1.0 / (period * SAMPLE_RATE)
        if (phase >= 1.0) {
            phase -= 1.0
            period = newPeriod()
        }
        val p = phase.toFloat()
        // La ola sube, rompe y se retira lentamente
        val shape = if (p < 0.35f) smooth(p / 0.35f) else 1f - smooth((p - 0.35f) / 0.65f)
        if (counter++ % 64 == 0) lp.set(LOW_PASS, 300f + 2500f * shape)
        val env = 0.15f + 0.85f * shape
        return lp.process(brown.next() * 0.6f + pink.next() * 0.6f) * env
    }
}

class Stream : SoundGenerator() {
    private val pink = PinkNoise()
    private val centers = floatArrayOf(500f, 900f, 1600f, 2800f)
    private val filters = Array(centers.size) { Biquad().set(BAND_PASS, centers[it], 1.5f) }
    private val mods = Array(centers.size) { SmoothRandom(0.15f, 0.2f, 1f, rnd) }
    private var counter = 0

    override fun next(): Float {
        if (counter++ % 64 == 0) {
            for (i in centers.indices) {
                filters[i].set(BAND_PASS, centers[i] * (0.85f + rnd.nextFloat() * 0.3f), 1.5f)
            }
        }
        val n = pink.next()
        var s = 0f
        for (i in centers.indices) s += filters[i].process(n) * mods[i].next()
        return s
    }
}

class Wind : SoundGenerator() {
    private val bp1 = Biquad()
    private val bp2 = Biquad()
    private val freq = SmoothRandom(4f, 250f, 900f, rnd)
    private val gust = SmoothRandom(5f, 0.25f, 1f, rnd)
    private var counter = 0

    override fun next(): Float {
        val f = freq.next()
        if (counter++ % 64 == 0) {
            bp1.set(BAND_PASS, f, 3f)
            bp2.set(BAND_PASS, f * 1.9f, 5f)
        }
        val w = white()
        return (bp1.process(w) + bp2.process(w) * 0.4f) * gust.next()
    }
}

class Fire : SoundGenerator() {
    private val brown = BrownNoise()
    private val rumbleLp = Biquad().set(LOW_PASS, 500f)
    private val crackleHp = Biquad().set(HIGH_PASS, 1500f)
    private val flicker = SmoothRandom(0.8f, 0.6f, 1f, rnd)
    private var crackEnv = 0f
    private var crackAmp = 0f
    private var crackDecay = 0.99f

    override fun next(): Float {
        var s = rumbleLp.process(brown.next()) * flicker.next() * 0.8f
        var hi = 0f
        // Chasquidos de la leña
        if (rnd.nextFloat() < 6f / SAMPLE_RATE) {
            crackEnv = 1f
            crackAmp = 0.3f + rnd.nextFloat() * 0.7f
            crackDecay = exp(-1f / (SAMPLE_RATE * (0.001f + rnd.nextFloat() * 0.004f)))
        }
        if (crackEnv > 0.001f) {
            hi += white() * crackEnv * crackAmp
            crackEnv *= crackDecay
        }
        // Chisporroteo fino
        if (rnd.nextFloat() < 80f / SAMPLE_RATE) hi += white() * 0.9f
        s += crackleHp.process(hi)
        return s
    }
}

class Crickets : SoundGenerator() {
    private class Cricket(val freq: Double, val period: Int, val amp: Float, val offset: Int)

    private val crickets = List(3) {
        Cricket(
            freq = 4000.0 + rnd.nextDouble() * 1000.0,
            period = ((0.5f + rnd.nextFloat() * 0.5f) * SAMPLE_RATE).toInt(),
            amp = 0.15f + rnd.nextFloat() * 0.2f,
            offset = rnd.nextInt(SAMPLE_RATE),
        )
    }
    private val pulseLen = (0.018 * SAMPLE_RATE).toInt()
    private val air = PinkNoise()
    private val airLp = Biquad().set(LOW_PASS, 800f)
    private var n = 0L

    override fun next(): Float {
        var s = airLp.process(air.next()) * 0.15f
        for (c in crickets) {
            val pos = ((n + c.offset) % c.period).toInt()
            val pulse = pos / pulseLen
            // Cada canto: 3 pulsos cortos separados por silencios
            if (pulse < 6 && pulse % 2 == 0) {
                val within = (pos % pulseLen).toFloat() / pulseLen
                val env = sin(PI * within).toFloat()
                s += sin(2.0 * PI * c.freq * n / SAMPLE_RATE).toFloat() * env * c.amp
            }
        }
        n++
        return s
    }
}

class Fan : SoundGenerator() {
    private val brown = BrownNoise()
    private val pink = PinkNoise()
    private val lp = Biquad().set(LOW_PASS, 1200f)
    private var humPhase = 0.0
    private var bladePhase = 0.0

    override fun next(): Float {
        humPhase += 2.0 * PI * 100.0 / SAMPLE_RATE
        if (humPhase > 2.0 * PI) humPhase -= 2.0 * PI
        bladePhase += 2.0 * PI * 12.0 / SAMPLE_RATE
        if (bladePhase > 2.0 * PI) bladePhase -= 2.0 * PI
        val hum = (sin(humPhase) * 0.5 + sin(2 * humPhase) * 0.25 + sin(3 * humPhase) * 0.1).toFloat()
        val blade = 0.92f + 0.08f * sin(bladePhase).toFloat()
        return lp.process(brown.next() * 0.7f + pink.next() * 0.5f) * blade + hum * 0.04f
    }
}

/** Latido tranquilo a 60 pulsaciones por minuto. */
class Heartbeat : SoundGenerator() {
    private val beat = SAMPLE_RATE
    private val dubStart = (0.28 * SAMPLE_RATE).toInt()
    private val thumpLen = (0.25 * SAMPLE_RATE).toInt()
    private var pos = 0

    private fun thump(t: Int, freq: Double, amp: Float): Float {
        if (t < 0 || t > thumpLen) return 0f
        val attack = (t / (0.005f * SAMPLE_RATE)).coerceAtMost(1f)
        val decay = exp(-t / (0.05f * SAMPLE_RATE))
        val w = 2.0 * PI * freq * t / SAMPLE_RATE
        return ((sin(w) + 0.3 * sin(2 * w)).toFloat()) * attack * decay * amp
    }

    override fun next(): Float {
        val s = thump(pos, 60.0, 1f) + thump(pos - dubStart, 52.0, 0.7f)
        pos = (pos + 1) % beat
        return s
    }
}
