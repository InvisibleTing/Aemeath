package io.github.aemeath.audio

import io.github.aemeath.audio.Biquad.Type.BAND_PASS
import io.github.aemeath.audio.Biquad.Type.HIGH_PASS
import io.github.aemeath.audio.Biquad.Type.LOW_PASS
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/*
 * Ambientes de ciudad y de casa: mercado, cafetería, autopista, tren y gato.
 * Las voces son murmullos sintéticos: nunca se entiende ninguna palabra.
 */

// ---------------- Murmullo de gente ----------------

/** Una persona hablando a lo lejos: sílabas con formantes de voz, sin palabras reales. */
private class Voice(private val rnd: Random, distance: Float) {
    private val formant1 = Biquad()
    private val formant2 = Biquad()
    private val lowPass = Biquad().set(LOW_PASS, if (distance > 0.6f) 2600f else 4200f)
    private val gain = rnd.range(0.35f, 1f) * (1.2f - distance)
    private val baseF0 = rnd.range(95f, 255f)
    private var phase = rnd.nextFloat()
    private var pitch = baseF0
    private var talking = rnd.nextFloat() < 0.6f
    private var left = (rnd.range(0.2f, 2f) * SAMPLE_RATE).toInt()
    private var syllable = 0
    private var syllableLen = 1
    private var syllableAmp = 0f

    init {
        newSyllable()
    }

    private fun newSyllable() {
        syllable = 0
        syllableLen = (rnd.range(0.09f, 0.28f) * SAMPLE_RATE).toInt()
        syllableAmp = if (rnd.nextFloat() > 0.12f) rnd.range(0.4f, 1f) else 0f
        formant1.set(BAND_PASS, rnd.range(300f, 850f), 4f)
        formant2.set(BAND_PASS, rnd.range(900f, 2400f), 6f)
        pitch = baseF0 * rnd.range(0.9f, 1.15f)
    }

    fun next(noise: Float): Float {
        if (--left <= 0) {
            talking = !talking
            left = ((if (talking) rnd.range(0.8f, 4f) else rnd.range(0.4f, 2.5f)) * SAMPLE_RATE).toInt()
        }
        if (syllable >= syllableLen) newSyllable()
        val x = syllable.toFloat() / syllableLen
        syllable++
        val env = if (talking) sin(PI.toFloat() * x) * syllableAmp else 0f
        phase += pitch / SAMPLE_RATE
        if (phase >= 1f) phase -= 1f
        val source = (phase * 2f - 1f) * 0.7f + noise * 0.5f
        val v = formant1.process(source) + formant2.process(source) * 0.6f
        return lowPass.process(v) * env * gain
    }
}

abstract class Crowd(voices: Int, far: Float) : SoundGenerator() {
    private val people = List(voices) { Voice(rnd, (far + rnd.range(-0.3f, 0.3f)).coerceAtMost(1f)) }
    private val ambience = PinkNoise()
    private val ambienceLp = Biquad().set(LOW_PASS, 700f)

    protected fun crowd(): Float {
        val w = white()
        var v = 0f
        for (p in people) v += p.next(w)
        return v + ambienceLp.process(ambience.next()) * 0.2f
    }
}

class Market : Crowd(voices = 12, far = 0.75f) {
    private val clatter = Array(4) { Drop() }
    private var slot = 0

    override fun next(): Float {
        var v = crowd()
        // Bolsas, cajas y monedas
        if (rnd.nextFloat() < 1.2f / SAMPLE_RATE) {
            clatter[slot].fire(rnd.range(1500f, 4500f), 1.5f, rnd.range(0.1f, 0.3f), rnd.range(15f, 60f))
            slot = (slot + 1) % clatter.size
        }
        val w = white()
        for (d in clatter) v += d.process(w)
        return v
    }
}

class Cafe : Crowd(voices = 6, far = 0.45f) {
    private var pingFreq = 3000.0
    private var pingPhase = 0.0
    private var pingEnv = 0f
    private var pingAmp = 0f
    private val pingDecay = exp(-1f / (SAMPLE_RATE * 0.18f))

    override fun next(): Float {
        var v = crowd()
        // Tazas y cucharitas
        if (pingEnv < 0.001f && rnd.nextFloat() < 0.6f / SAMPLE_RATE) {
            pingFreq = rnd.range(2500f, 5500f).toDouble()
            pingPhase = 0.0
            pingEnv = 1f
            pingAmp = rnd.range(0.06f, 0.18f)
        }
        if (pingEnv >= 0.001f) {
            pingPhase += 2.0 * PI * pingFreq / SAMPLE_RATE
            v += (sin(pingPhase) + 0.5 * sin(pingPhase * 2.76)).toFloat() * pingEnv * pingAmp
            pingEnv *= pingDecay
        }
        return v
    }
}

// ---------------- Autopista ----------------

/** Un vehículo que pasa: se acerca, cruza (con efecto Doppler) y se aleja. */
private class Vehicle {
    var active = false
        private set
    private val body = Biquad()
    private val tires = Biquad().set(HIGH_PASS, 2000f)
    private var t = 0
    private var len = 1
    private var center = 600f
    private var amp = 1f
    private var width = 0.18f

    fun start(rnd: Random) {
        active = true
        t = 0
        val truck = rnd.nextFloat() < 0.2f
        len = ((if (truck) rnd.range(4f, 7f) else rnd.range(2.5f, 5f)) * SAMPLE_RATE).toInt()
        center = if (truck) rnd.range(300f, 450f) else rnd.range(500f, 1100f)
        amp = rnd.range(0.5f, 1f) * (if (truck) 1.3f else 1f)
        width = rnd.range(0.14f, 0.22f)
    }

    fun next(noise: Float): Float {
        if (!active) return 0f
        val x = t.toFloat() / len
        if (t % 64 == 0) body.set(BAND_PASS, center * (1.15f - 0.3f * x), 1.1f)
        t++
        val d = (x - 0.5f) / width
        val env = exp(-d * d) * amp
        if (t >= len) active = false
        return (body.process(noise) * 2.4f + tires.process(noise) * 0.45f) * env
    }
}

class Highway : SoundGenerator() {
    private val brown = BrownNoise()
    private val pink = PinkNoise()
    private val roar = Biquad().set(LOW_PASS, 1300f)
    private val roarHp = Biquad().set(HIGH_PASS, 200f)
    private val flow = SmoothRandom(4f, 0.6f, 1f, rnd)
    private val vehicles = Array(6) { Vehicle() }

    override fun next(): Float {
        if (rnd.nextFloat() < 1f / (1.1f * SAMPLE_RATE)) {
            vehicles.firstOrNull { !it.active }?.start(rnd)
        }
        var v = roarHp.process(roar.process(brown.next() * 0.2f + pink.next() * 0.8f)) * 0.7f * flow.next()
        val p = pink.next()
        for (car in vehicles) v += car.next(p)
        return v
    }
}

// ---------------- Tren nocturno ----------------

class Train : SoundGenerator() {
    private val brown = BrownNoise()
    private val pink = PinkNoise()
    private val rumble = Biquad().set(LOW_PASS, 700f)
    private val rumbleHp = Biquad().set(HIGH_PASS, 260f)
    private val mid = Biquad().set(BAND_PASS, 950f, 0.9f)
    private val sway = SmoothRandom(3f, 0.8f, 1f, rnd)
    private val clackBp = Biquad().set(BAND_PASS, 1700f, 1.4f)
    private val clackDecay = exp(-1f / (SAMPLE_RATE * 0.018f))
    private val thumpDecay = exp(-1f / (SAMPLE_RATE * 0.05f))

    // "Ta-tum ... ta-tum": las ruedas pasando por las juntas de los rieles
    private val hits = intArrayOf(0, (0.13f * SAMPLE_RATE).toInt(), (0.52f * SAMPLE_RATE).toInt(), (0.65f * SAMPLE_RATE).toInt())
    private var period = (1.05f * SAMPLE_RATE).toInt()
    private var pos = 0
    private var clackEnv = 0f
    private var thumpEnv = 0f
    private var thumpPhase = 0.0
    private var hitAmp = 1f

    override fun next(): Float {
        if (pos in hits) {
            clackEnv = 1f
            thumpEnv = 1f
            thumpPhase = 0.0
            hitAmp = if (pos == 0) 1f else rnd.range(0.6f, 1f)
        }
        pos++
        if (pos >= period) {
            pos = 0
            period = (rnd.range(1.0f, 1.1f) * SAMPLE_RATE).toInt()
        }
        val s = sway.next()
        var v = rumbleHp.process(rumble.process(brown.next())) * 0.6f * s + mid.process(pink.next()) * 0.9f * s
        if (clackEnv > 0.001f) {
            v += clackBp.process(white()) * clackEnv * 0.9f * hitAmp
            clackEnv *= clackDecay
        }
        if (thumpEnv > 0.001f) {
            thumpPhase += 2.0 * PI * 230.0 / SAMPLE_RATE
            v += sin(thumpPhase).toFloat() * thumpEnv * 0.5f * hitAmp
            thumpEnv *= thumpDecay
        }
        return v
    }
}

// ---------------- Gato ronroneando ----------------

class Purr : SoundGenerator() {
    private val brown = BrownNoise()
    private val lowPass = Biquad().set(LOW_PASS, 1200f)
    private val resonance = Biquad().set(BAND_PASS, 420f, 1.5f)
    private var breath = 0f
    private var breathLen = 2.6f
    private var pulse = 0f

    override fun next(): Float {
        breath += 1f / (SAMPLE_RATE * breathLen)
        if (breath >= 1f) {
            breath -= 1f
            breathLen = rnd.range(2.3f, 3f)
        }
        // Al inhalar ronronea más suave y un poco más rápido
        val inhale = breath < 0.42f
        val rate = if (inhale) 27f else 24f
        val b = if (inhale) breath / 0.42f else (breath - 0.42f) / 0.58f
        val level = (if (inhale) 0.55f else 1f) * sin(PI.toFloat() * b).coerceAtLeast(0f).pow(0.6f)
        pulse += rate / SAMPLE_RATE
        if (pulse >= 1f) pulse -= 1f
        var pulseEnv = (1f - cos(2f * PI.toFloat() * pulse)) * 0.5f
        pulseEnv *= pulseEnv
        val source = brown.next() * 0.3f + white() * 0.45f
        val v = lowPass.process(source) * 0.6f + resonance.process(source) * 1.8f
        return v * pulseEnv * level
    }
}
