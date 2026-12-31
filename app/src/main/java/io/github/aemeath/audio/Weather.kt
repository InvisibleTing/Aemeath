package io.github.aemeath.audio

import io.github.aemeath.audio.Biquad.Type.BAND_PASS
import io.github.aemeath.audio.Biquad.Type.HIGH_PASS
import io.github.aemeath.audio.Biquad.Type.LOW_PASS
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/*
 * Sonidos de lluvia y tormenta.
 * Casi toda su energía está por encima de 300 Hz para que se oigan
 * también en la bocina del teléfono, no solo con audífonos.
 */

class Rain : SoundGenerator() {
    private val pink = PinkNoise()
    private val brown = BrownNoise()
    private val hissHp = Biquad().set(HIGH_PASS, 350f)
    private val hissLp = Biquad().set(LOW_PASS, 7500f)
    private val body = Biquad().set(LOW_PASS, 700f)
    private val intensity = SmoothRandom(6f, 0.7f, 1f, rnd)
    private val drops = Array(12) { NoiseBurst() }
    private var slot = 0

    override fun next(): Float {
        val i = intensity.next()
        var v = hissLp.process(hissHp.process(pink.next())) * 1.05f * i + body.process(brown.next()) * 0.30f * i
        // Gotas cercanas (~110 por segundo), casi todas suaves y alguna más fuerte
        if (rnd.nextFloat() < 110f / SAMPLE_RATE * i) {
            val a = rnd.nextFloat().let { it * it }
            drops[slot].fire(rnd.range(1500f, 3000f), rnd.range(4000f, 9000f), 0.15f + 0.7f * a, rnd.range(1.5f, 5f))
            slot = (slot + 1) % drops.size
        }
        val w = white()
        for (d in drops) v += d.process(w)
        return v * 0.8f
    }
}

class RoofRain : SoundGenerator() {
    private val pink = PinkNoise()
    private val brown = BrownNoise()
    private val roar = Biquad().set(LOW_PASS, 1500f)
    private val roarHp = Biquad().set(HIGH_PASS, 180f)
    private val intensity = SmoothRandom(5f, 0.75f, 1f, rnd)
    private val drops = Array(16) { NoiseBurst() }
    private var slot = 0

    override fun next(): Float {
        val i = intensity.next()
        var v = roarHp.process(roar.process(brown.next() * 0.2f + pink.next() * 0.9f)) * 1.1f * i
        // Golpeteo sobre el techo (~150 por segundo). Antes había una "gotera" con tono que sonaba a pitido.
        if (rnd.nextFloat() < 150f / SAMPLE_RATE * i) {
            val a = rnd.nextFloat().let { it * it }
            drops[slot].fire(rnd.range(300f, 700f), rnd.range(1500f, 3200f), 0.25f + 0.8f * a, rnd.range(3f, 9f))
            slot = (slot + 1) % drops.size
        }
        val w = white()
        for (d in drops) v += d.process(w)
        return v * 0.69f
    }
}

class Thunder : SoundGenerator() {
    private val brown = BrownNoise()
    private val pink = PinkNoise()
    private val rumbleLp = Biquad().set(LOW_PASS, 900f, 0.8f)
    private val midBp = Biquad().set(BAND_PASS, 500f, 0.7f)
    private val crackBp = Biquad().set(BAND_PASS, 1800f, 0.6f)
    private val background = Biquad().set(BAND_PASS, 420f, 0.6f)

    private var wait = (1.2f * SAMPLE_RATE).toInt() // el primer trueno llega pronto
    private var t = 0
    private var len = 1
    private var active = false
    private var amp = 1f

    // Cada trueno es una suma de "retumbos" que se superponen
    private var bumpCenter = FloatArray(0)
    private var bumpWidth = FloatArray(0)
    private var bumpAmp = FloatArray(0)

    private fun startStrike() {
        active = true
        t = 0
        len = (rnd.range(5f, 9f) * SAMPLE_RATE).toInt()
        amp = rnd.range(0.6f, 1f)
        val n = 4 + rnd.nextInt(3)
        bumpCenter = FloatArray(n) { rnd.range(0.02f, 0.6f) }
        bumpWidth = FloatArray(n) { rnd.range(0.06f, 0.18f) }
        bumpAmp = FloatArray(n) { rnd.range(0.4f, 1f) }
        // El estallido inicial
        bumpCenter[n - 1] = 0.03f
        bumpWidth[n - 1] = 0.05f
        bumpAmp[n - 1] = 1f
    }

    override fun next(): Float {
        val distant = background.process(pink.next()) * 0.10f // retumbo lejano constante
        if (!active) {
            if (--wait <= 0) startStrike()
            return distant
        }
        val x = t.toFloat() / len
        t++
        var env = 0f
        for (j in bumpCenter.indices) {
            val d = (x - bumpCenter[j]) / bumpWidth[j]
            env += bumpAmp[j] * exp(-d * d)
        }
        env *= (1f - x) * amp
        val crack = if (x < 0.15f) exp(-x * 40f) * 0.9f * amp else 0f
        val b = brown.next()
        val p = pink.next()
        val v = rumbleLp.process(b) * env * 0.5f + midBp.process(p) * env * 2.6f + crackBp.process(p) * crack
        if (t >= len) {
            active = false
            wait = (rnd.range(10f, 25f) * SAMPLE_RATE).toInt()
        }
        return v + distant
    }
}
