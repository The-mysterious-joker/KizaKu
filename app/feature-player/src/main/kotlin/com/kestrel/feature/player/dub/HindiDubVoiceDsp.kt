// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.player.dub

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * Lightweight, fully offline voice sculpting applied on top of the raw Piper VITS output so that
 * the 6 Hindi dub voices sound clearly different (female / male / child / old man) and carry
 * the emotion of the original scene.
 *
 *  1. Pitch + formant shift (resample, then WSOLA time-scale back so duration is preserved)
 *  2. Warmth (low shelf) and brilliance (high shelf) tone shaping
 *  3. Emotion gain / tilt
 *  4. Silence trim + fit into the available dialogue slot (WSOLA, no pitch change)
 *  5. Fades + soft limiter
 */
internal object HindiDubVoiceDsp {

    fun shapeAndAct(
        input: FloatArray,
        sampleRate: Int,
        voice: HindiDubVoice,
        emotion: DubEmotion,
        maxSlotDurationMs: Long
    ): FloatArray {
        if (input.isEmpty() || sampleRate <= 0) return input
        var x = input.copyOf()
        removeDc(x)

        // 1. Voice character: pitch / formant shift while keeping the original duration.
        val semitones = voice.pitchSemitones + emotionPitchSemitones(emotion)
        if (abs(semitones) >= 0.05f) {
            val ratio = 2.0.pow(semitones.toDouble() / 12.0).toFloat()
            val shifted = resampleLinear(x, ratio)
            x = timeScale(shifted, sampleRate, ratio)
        }

        // 2. Tone shaping.
        val tilt = emotionBrillianceDb(emotion)
        if (abs(voice.warmthGainDb) > 0.05f) {
            x = biquad(x, lowShelf(sampleRate, 240.0, voice.warmthGainDb.toDouble()))
        }
        val brightDb = voice.brillianceGainDb + tilt
        if (abs(brightDb) > 0.05f) {
            x = biquad(x, highShelf(sampleRate, 3200.0, brightDb.toDouble()))
        }

        // 3. Trim leading / trailing silence so lip-sync timing is tight.
        x = trimSilence(x, sampleRate)
        if (x.isEmpty()) return x

        // 4. Fit into the dialogue slot without changing pitch.
        if (maxSlotDurationMs > 0L) {
            val durationMs = x.size * 1000L / sampleRate
            if (durationMs > maxSlotDurationMs) {
                val factor = (maxSlotDurationMs.toFloat() / durationMs.toFloat()).coerceIn(0.72f, 1f)
                x = timeScale(x, sampleRate, factor)
            }
        }

        // 5. Level, emotion gain, fades and soft limiter.
        var peak = 0f
        for (v in x) {
            val a = abs(v)
            if (a > peak) peak = a
        }
        val norm = if (peak > 1e-5f) (0.8f / peak).coerceIn(0.4f, 3.0f) else 1f
        val gain = norm * emotionGain(emotion)
        for (i in x.indices) x[i] = softClip(x[i] * gain)

        val fade = (sampleRate * 0.006f).toInt().coerceAtMost(x.size / 2)
        for (i in 0 until fade) {
            val g = i.toFloat() / fade.toFloat()
            x[i] *= g
            x[x.size - 1 - i] *= g
        }
        return x
    }

    // ---- Emotion mapping ----

    private fun emotionPitchSemitones(e: DubEmotion): Float = when (e) {
        DubEmotion.EXCITED -> 0.6f
        DubEmotion.ANGRY -> -0.4f
        DubEmotion.SAD -> -0.5f
        DubEmotion.WHISPER -> 0.0f
        DubEmotion.QUESTION -> 0.3f
        DubEmotion.SURPRISED -> 0.9f
        DubEmotion.FEARFUL -> 0.5f
        DubEmotion.NEUTRAL -> 0.0f
    }

    private fun emotionBrillianceDb(e: DubEmotion): Float = when (e) {
        DubEmotion.EXCITED -> 1.2f
        DubEmotion.ANGRY -> 1.6f
        DubEmotion.SAD -> -1.2f
        DubEmotion.WHISPER -> 3.0f
        DubEmotion.QUESTION -> 0.4f
        DubEmotion.SURPRISED -> 1.0f
        DubEmotion.FEARFUL -> 0.8f
        DubEmotion.NEUTRAL -> 0.0f
    }

    private fun emotionGain(e: DubEmotion): Float = when (e) {
        DubEmotion.EXCITED -> 1.08f
        DubEmotion.ANGRY -> 1.12f
        DubEmotion.SAD -> 0.90f
        DubEmotion.WHISPER -> 0.58f
        DubEmotion.QUESTION -> 1.00f
        DubEmotion.SURPRISED -> 1.06f
        DubEmotion.FEARFUL -> 0.95f
        DubEmotion.NEUTRAL -> 1.00f
    }

    // ---- Basic helpers ----

    private fun removeDc(x: FloatArray) {
        var sum = 0.0
        for (v in x) sum += v
        val mean = (sum / x.size).toFloat()
        if (abs(mean) < 1e-6f) return
        for (i in x.indices) x[i] -= mean
    }

    private fun softClip(v: Float): Float {
        val a = abs(v)
        if (a <= 0.85f) return v
        val clipped = 0.85f + 0.15f * tanh((a - 0.85f) / 0.15f)
        return if (v < 0f) -clipped else clipped
    }

    private fun trimSilence(x: FloatArray, sampleRate: Int): FloatArray {
        val threshold = 0.004f
        var start = 0
        while (start < x.size && abs(x[start]) < threshold) start++
        if (start >= x.size) return FloatArray(0)
        var end = x.size - 1
        while (end > start && abs(x[end]) < threshold) end--
        val pad = (sampleRate * 0.015f).toInt()
        val from = max(0, start - pad)
        val to = min(x.size, end + 1 + pad)
        if (from == 0 && to == x.size) return x
        return x.copyOfRange(from, to)
    }

    /** Linear resampling. ratio > 1 -> shorter & higher pitched, ratio < 1 -> longer & lower. */
    private fun resampleLinear(x: FloatArray, ratio: Float): FloatArray {
        if (x.size < 2 || ratio <= 0f) return x
        val outLen = (x.size / ratio).toInt().coerceAtLeast(1)
        val out = FloatArray(outLen)
        val last = x.size - 1
        for (i in 0 until outLen) {
            val pos = i.toDouble() * ratio
            val i0 = floor(pos).toInt().coerceIn(0, last)
            val i1 = min(i0 + 1, last)
            val frac = (pos - i0).toFloat()
            out[i] = x[i0] * (1f - frac) + x[i1] * frac
        }
        return out
    }

    // ---- WSOLA time-scale (changes duration, keeps pitch) ----

    /**
     * Returns a signal whose length is about `x.size * factor` with the same pitch.
     * factor < 1 shortens (speeds up), factor > 1 lengthens.
     */
    private fun timeScale(x: FloatArray, sampleRate: Int, factor: Float): FloatArray {
        if (abs(factor - 1f) < 0.01f || factor <= 0f) return x
        var frame = (sampleRate * 0.030f).toInt()
        if (frame % 2 != 0) frame++
        if (x.size < frame * 3) return x
        val hopOut = frame / 2
        val search = (sampleRate * 0.008f).toInt().coerceAtLeast(16)
        val outLen = (x.size * factor).toInt().coerceAtLeast(frame)

        val window = FloatArray(frame) { i ->
            (0.5 - 0.5 * cos(2.0 * PI * i / (frame - 1))).toFloat()
        }
        val out = FloatArray(outLen + frame)
        val weight = FloatArray(outLen + frame)

        var outPos = 0
        var prevStart = 0
        var k = 0
        val n = x.size
        while (outPos < outLen) {
            val ideal = (k.toDouble() * hopOut / factor).toInt()
            var start: Int
            if (k == 0) {
                start = 0
            } else {
                val natural = prevStart + hopOut
                val maxStart = n - frame
                if (maxStart <= 0) break
                val lo = max(0, ideal - search)
                val hi = min(maxStart, ideal + search)
                if (hi < lo || natural + frame > n) {
                    start = min(ideal, maxStart).coerceAtLeast(0)
                } else {
                    var bestStart = min(max(ideal, lo), hi)
                    var bestScore = -Float.MAX_VALUE
                    var cand = lo
                    while (cand <= hi) {
                        var dot = 0f
                        var energy = 1e-6f
                        var i = 0
                        while (i < frame) {
                            val a = x[cand + i]
                            val b = x[natural + i]
                            dot += a * b
                            energy += a * a
                            i += 4
                        }
                        val score = dot / sqrt(energy)
                        if (score > bestScore) {
                            bestScore = score
                            bestStart = cand
                        }
                        cand += 2
                    }
                    start = bestStart
                }
            }
            if (start >= n) break
            val len = min(frame, n - start)
            for (i in 0 until len) {
                val w = window[i]
                out[outPos + i] += x[start + i] * w
                weight[outPos + i] += w
            }
            prevStart = start
            outPos += hopOut
            k++
        }

        val result = FloatArray(outLen)
        for (i in 0 until outLen) {
            val w = weight[i]
            result[i] = if (w > 1e-3f) out[i] / w else out[i]
        }
        return result
    }

    // ---- RBJ shelving biquads ----

    private class Biquad(
        val b0: Double,
        val b1: Double,
        val b2: Double,
        val a1: Double,
        val a2: Double
    )

    private fun lowShelf(sampleRate: Int, freqHz: Double, gainDb: Double): Biquad {
        val a = 10.0.pow(gainDb / 40.0)
        val w0 = 2.0 * PI * freqHz / sampleRate
        val cosW = cos(w0)
        val sinW = sin(w0)
        val alpha = sinW / 2.0 * sqrt(2.0)
        val sqrtA2Alpha = 2.0 * sqrt(a) * alpha
        val b0 = a * ((a + 1) - (a - 1) * cosW + sqrtA2Alpha)
        val b1 = 2 * a * ((a - 1) - (a + 1) * cosW)
        val b2 = a * ((a + 1) - (a - 1) * cosW - sqrtA2Alpha)
        val a0 = (a + 1) + (a - 1) * cosW + sqrtA2Alpha
        val a1 = -2 * ((a - 1) + (a + 1) * cosW)
        val a2 = (a + 1) + (a - 1) * cosW - sqrtA2Alpha
        return Biquad(b0 / a0, b1 / a0, b2 / a0, a1 / a0, a2 / a0)
    }

    private fun highShelf(sampleRate: Int, freqHz: Double, gainDb: Double): Biquad {
        val a = 10.0.pow(gainDb / 40.0)
        val safeFreq = min(freqHz, sampleRate * 0.45)
        val w0 = 2.0 * PI * safeFreq / sampleRate
        val cosW = cos(w0)
        val sinW = sin(w0)
        val alpha = sinW / 2.0 * sqrt(2.0)
        val sqrtA2Alpha = 2.0 * sqrt(a) * alpha
        val b0 = a * ((a + 1) + (a - 1) * cosW + sqrtA2Alpha)
        val b1 = -2 * a * ((a - 1) + (a + 1) * cosW)
        val b2 = a * ((a + 1) + (a - 1) * cosW - sqrtA2Alpha)
        val a0 = (a + 1) - (a - 1) * cosW + sqrtA2Alpha
        val a1 = 2 * ((a - 1) - (a + 1) * cosW)
        val a2 = (a + 1) - (a - 1) * cosW - sqrtA2Alpha
        return Biquad(b0 / a0, b1 / a0, b2 / a0, a1 / a0, a2 / a0)
    }

    private fun biquad(x: FloatArray, f: Biquad): FloatArray {
        val y = FloatArray(x.size)
        var x1 = 0.0
        var x2 = 0.0
        var y1 = 0.0
        var y2 = 0.0
        for (i in x.indices) {
            val xi = x[i].toDouble()
            val yi = f.b0 * xi + f.b1 * x1 + f.b2 * x2 - f.a1 * y1 - f.a2 * y2
            x2 = x1
            x1 = xi
            y2 = y1
            y1 = yi
            y[i] = yi.toFloat()
        }
        return y
    }
}
