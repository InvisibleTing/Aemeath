package io.github.aemeath.audio

import io.github.aemeath.audio.Biquad.Type.BAND_PASS
import io.github.aemeath.audio.Biquad.Type.LOW_PASS
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/*
 * Sonidos tonales y de calma: cuenco tibetano, campanas de viento,
 * pájaros al amanecer y reloj de pared.
 */

/** Oscilador senoidal que se apaga lentamente (para campanas y cuencos). */
private class Partial {
    private var freq = 0.0
    private var phase = 0.0
    private var env = 0f
    private var amp = 0f
    private var decay = 0f

    fun strike(frequency: Double, amplitude: Float, seconds: Float) {
        freq = frequency
        phase = 0.0
        env = 1f
        amp = amplitude
        decay = exp(-1f / (SAMPLE_RATE * seconds))
    }

    fun next(): Float {
        if (env < 0.0005f) return 0f
        phase += 2.0 * PI * freq / SAMPLE_RATE
        if (phase > 2.0 * PI) phase -= 2.0 * PI
        val v = sin(phase).toFloat() * env * amp
        env *= decay
        return v
    }
}

class SingingBowl : SoundGenerator() {
    private val bases = doubleArrayOf(261.6, 293.7, 329.6, 392.0)
    private val ratios = doubleArrayOf(1.0, 2.71, 5.15, 8.6)
    private val amps = floatArrayOf(0.8f, 0.7f, 0.35f, 0.12f)
    private val seconds = floatArrayOf(9f, 6f, 3.5f, 2f)
    private val partials = Array(16) { Partial() }
    private var slot = 0
    private var wait = (0.3f * SAMPLE_RATE).toInt()
    private val air = PinkNoise()
    private val airBp = Biquad().set(BAND_PASS, 600f, 0.7f)

    private fun strike() {
        val base = bases[rnd.nextInt(bases.size)]
        val amp = rnd.range(0.6f, 1f)
        for (i in ratios.indices) {
            // Cada parcial va en pareja levemente desafinada: produce el "batido" del cuenco
            for (sign in intArrayOf(-1, 1)) {
                partials[slot].strike(base * ratios[i] + sign * rnd.range(0.6f, 1.8f), amps[i] * amp * 0.5f, seconds[i])
                slot = (slot + 1) % partials.size
            }
        }
    }

    override fun next(): Float {
        if (--wait <= 0) {
            strike()
            wait = (rnd.range(9f, 15f) * SAMPLE_RATE).toInt()
        }
        var v = 0f
        for (p in partials) v += p.next()
        return v + airBp.process(air.next()) * 0.03f
    }
}

class WindChimes : SoundGenerator() {
    private val notes = doubleArrayOf(1046.5, 1174.7, 1318.5, 1568.0, 1760.0, 2093.0) // escala pentatónica
    private val partials = Array(24) { Partial() }
    private var slot = 0
    private val gust = SmoothRandom(4f, 0f, 1f, rnd)
    private val wind = PinkNoise()
    private val windBp = Biquad().set(BAND_PASS, 700f, 1.2f)

    override fun next(): Float {
        val g = gust.next()
        // Con las ráfagas suenan más campanas
        if (rnd.nextFloat() < (0.4f + 6f * g * g) / SAMPLE_RATE) {
            val f = notes[rnd.nextInt(notes.size)]
            val a = rnd.range(0.3f, 0.8f)
            partials[slot].strike(f, a * 0.4f, 2.8f); slot = (slot + 1) % partials.size
            partials[slot].strike(f * 2.76, a * 0.14f, 1.2f); slot = (slot + 1) % partials.size
            partials[slot].strike(f * 5.4, a * 0.06f, 0.6f); slot = (slot + 1) % partials.size
        }
        var v = 0f
        for (p in partials) v += p.next()
        return v + windBp.process(wind.next()) * 0.12f * (0.3f + g)
    }
}

/** Un pájaro que canta frases cortas de vez en cuando. */
private class Bird(private val rnd: Random) {
    private val kind = rnd.nextInt(3) // 0 descendente, 1 ascendente, 2 trino
    private val base = rnd.range(2200f, 4200f)
    private val volume = rnd.range(0.4f, 1f)
    private var phase = 0.0
    private var t = 0
    private var len = 1
    private var f0 = 3000f
    private var f1 = 3000f
    private var amp = 0f
    private var notesLeft = 0
    private var wait = (rnd.range(0.2f, 3f) * SAMPLE_RATE).toInt()
    private var gap = 0

    private fun note() {
        t = 0
        len = (rnd.range(0.04f, 0.14f) * SAMPLE_RATE).toInt()
        when (kind) {
            0 -> { f0 = base * 1.3f; f1 = base * 0.8f }
            1 -> { f0 = base * 0.8f; f1 = base * 1.4f }
            else -> { f0 = base * rnd.range(0.9f, 1.2f); f1 = f0 }
        }
        amp = volume * rnd.range(0.6f, 1f)
        gap = (rnd.range(0.03f, 0.12f) * SAMPLE_RATE).toInt()
    }

    fun next(): Float {
        if (notesLeft <= 0) {
            if (--wait <= 0) {
                notesLeft = 3 + rnd.nextInt(6)
                note()
                wait = (rnd.range(1.5f, 6f) * SAMPLE_RATE).toInt()
            }
            return 0f
        }
        if (t < len) {
            val x = t.toFloat() / len
            t++
            var f = f0 + (f1 - f0) * x
            if (kind == 2) f *= 1f + 0.06f * sin(2f * PI.toFloat() * 30f * t / SAMPLE_RATE)
            phase += 2.0 * PI * f / SAMPLE_RATE
            if (phase > 2.0 * PI) phase -= 2.0 * PI
            return sin(phase).toFloat() * sin(PI.toFloat() * x) * amp
        }
        if (--gap <= 0) {
            notesLeft--
            if (notesLeft > 0) note()
        }
        return 0f
    }
}

class Birds : SoundGenerator() {
    private val birds = List(5) { Bird(rnd) }
    private val leaves = PinkNoise()
    private val leavesBp = Biquad().set(BAND_PASS, 1800f, 0.6f)
    private val breeze = SmoothRandom(5f, 0.3f, 1f, rnd)

    override fun next(): Float {
        var v = 0f
        for (b in birds) v += b.next()
        return v * 0.35f + leavesBp.process(leaves.next()) * 0.15f * breeze.next()
    }
}

class WallClock : SoundGenerator() {
    private val tickBp = Biquad().set(BAND_PASS, 3200f, 2.5f)
    private val tockBp = Biquad().set(BAND_PASS, 2300f, 2.5f)
    private val body = Biquad().set(BAND_PASS, 900f, 3f)
    private val room = PinkNoise()
    private val roomLp = Biquad().set(LOW_PASS, 500f)
    private val decay = exp(-1f / (SAMPLE_RATE * 0.006f))
    private var pos = 0
    private var env = 0f
    private var tick = true

    override fun next(): Float {
        if (pos == 0) {
            env = 1f
            tick = !tick
        }
        pos = (pos + 1) % SAMPLE_RATE // un golpe por segundo: tic... tac...
        var v = 0f
        if (env > 0.001f) {
            val w = white() * env
            v = (if (tick) tickBp.process(w) else tockBp.process(w)) * 1.2f + body.process(w) * 0.8f
            env *= decay
        }
        return v + roomLp.process(room.next()) * 0.03f
    }
}
