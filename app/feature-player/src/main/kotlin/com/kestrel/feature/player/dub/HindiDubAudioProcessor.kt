// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.player.dub

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentSkipListMap
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tanh

/**
 * Live Media3 [AudioProcessor] wired directly into ExoPlayer's audio rendering pipeline.
 *
 * Performance & Crash-Safety Upgrades:
 * - Zero-allocation fast pass-through whenever AI Dubbing & capture are idle (zero overhead!)
 * - Pre-allocated per-frame sample scratch array (eliminates GC pressure on ExoPlayer's audio thread)
 * - Full try/catch guard so malformed buffer edge cases never crash playback
 * - [putLiveSegment] schedules live-captured Hindi dub lines right ahead of current playback so
 *   Hindi voices are ALWAYS heard immediately on HLS/tokenized anime streams
 */
@UnstableApi
class HindiDubAudioProcessor : AudioProcessor {

    companion object {
        private const val CAPTURE_TARGET_RATE = 16_000
        private const val CAPTURE_CHUNK_SAMPLES = 3_200 // 200 ms chunks for low-latency live ASR
        private const val MAX_TIMELINE_SEGMENTS = 72
    }

    data class LivePcmChunk(
        val mediaPositionMs: Long,
        val samples16k: FloatArray
    )

    @Volatile
    var dubActive: Boolean = false

    @Volatile
    var originalDialogueVolume: Float = 0.14f

    @Volatile
    var hindiVoiceVolume: Float = 1.15f

    @Volatile
    var preserveBackgroundMusic: Boolean = true

    @Volatile
    var liveCaptureEnabled: Boolean = false

    @Volatile
    var onLivePcmChunk: ((LivePcmChunk) -> Unit)? = null

    @Volatile
    private var syncedPositionMs: Long = 0L

    @Volatile
    private var syncedUpdatedNano: Long = System.nanoTime()

    @Volatile
    private var playbackSpeed: Float = 1.0f

    @Volatile
    private var isPlayingNow: Boolean = false

    @Volatile
    var activeSegmentListener: ((DubbedSegment?) -> Unit)? = null

    private val timeline = ConcurrentSkipListMap<Long, DubbedSegment>()
    @Volatile
    private var lastLiveScheduledEndMs: Long = 0L

    // ---- ExoPlayer AudioProcessor internal state ----

    private var inputFormat: AudioProcessor.AudioFormat = AudioProcessor.AudioFormat.NOT_SET
    private var outputBuffer: ByteBuffer = AudioProcessor.EMPTY_BUFFER
    private var scratchBuffer: ByteBuffer = AudioProcessor.EMPTY_BUFFER
    private var inputEnded: Boolean = false
    private var supported: Boolean = false
    private var channelCount: Int = 2
    private var sampleRate: Int = 48_000
    private var isFloatPcm: Boolean = false
    private var frameSamples: FloatArray = FloatArray(16)

    // Smooth ducking envelope (0 = original untouched, 1 = full vocal suppression)
    private var duckEnvelope: Float = 0f
    private var envelopeAlpha: Float = 0.0008f

    // 2nd-order Butterworth high-pass (180 Hz) and low-pass (4200 Hz) for vocal-band mid isolation
    private var hpB0 = 1.0; private var hpB1 = 0.0; private var hpB2 = 0.0
    private var hpA1 = 0.0; private var hpA2 = 0.0
    private var hpX1 = 0.0; private var hpX2 = 0.0; private var hpY1 = 0.0; private var hpY2 = 0.0

    private var lpB0 = 1.0; private var lpB1 = 0.0; private var lpB2 = 0.0
    private var lpA1 = 0.0; private var lpA2 = 0.0
    private var lpX1 = 0.0; private var lpX2 = 0.0; private var lpY1 = 0.0; private var lpY2 = 0.0

    // Live 16 kHz resampler accumulator
    private var captureBuf = FloatArray(CAPTURE_CHUNK_SAMPLES)
    private var captureFill = 0
    private var captureStartPosMs = 0L
    private var resamplePhase = 0.0
    private var lastReportedSegId: String? = null

    // ---- Public engine API ----

    fun updatePlaybackClock(positionMs: Long, playing: Boolean, speed: Float) {
        syncedPositionMs = positionMs.coerceAtLeast(0L)
        syncedUpdatedNano = System.nanoTime()
        isPlayingNow = playing
        playbackSpeed = speed.coerceIn(0.25f, 3.0f)
    }

    fun currentEstimatedPlaybackMs(): Long {
        val elapsedMs = if (isPlayingNow) {
            ((System.nanoTime() - syncedUpdatedNano) / 1_000_000.0 * playbackSpeed).toLong()
                .coerceIn(0L, 4_000L)
        } else {
            0L
        }
        return (syncedPositionMs + elapsedMs).coerceAtLeast(0L)
    }

    fun putSegment(segment: DubbedSegment) {
        if (segment.pcmMono.isEmpty() || segment.sampleRate <= 0) return
        timeline[segment.startMs] = segment
        pruneOldSegments()
    }

    /**
     * Used by real-time live PCM capture mode (e.g. HLS streams where ahead-of-time MediaExtractor
     * is unavailable): guarantees the synthesized Hindi line is placed right at or just after
     * current playback so the user ALWAYS hears every dubbed sentence clearly without overlaps.
     */
    @Synchronized
    fun putLiveSegment(segment: DubbedSegment): DubbedSegment {
        if (segment.pcmMono.isEmpty() || segment.sampleRate <= 0) return segment
        val nowMs = currentEstimatedPlaybackMs()
        val speechDurMs = segment.durationMs.coerceAtLeast(350L)
        val scheduledStart = maxOf(
            segment.startMs,
            nowMs + 35L,
            if (lastLiveScheduledEndMs > nowMs - 200L) lastLiveScheduledEndMs + 35L else 0L
        )
        val scheduledEnd = scheduledStart + speechDurMs
        lastLiveScheduledEndMs = scheduledEnd
        val adjusted = segment.copy(startMs = scheduledStart, endMs = scheduledEnd)
        timeline[scheduledStart] = adjusted
        pruneOldSegments()
        return adjusted
    }

    private fun pruneOldSegments() {
        val pruneBefore = syncedPositionMs - 60_000L
        if (pruneBefore > 0L && timeline.size > MAX_TIMELINE_SEGMENTS) {
            val staleKeys = timeline.headMap(pruneBefore, false).keys.toList()
            for (k in staleKeys) timeline.remove(k)
        }
    }

    fun clearTimeline() {
        timeline.clear()
        lastLiveScheduledEndMs = 0L
        lastReportedSegId = null
        activeSegmentListener?.invoke(null)
    }

    fun countBufferedAheadMs(fromPositionMs: Long): Long {
        var furthestEnd = fromPositionMs
        for ((start, seg) in timeline.tailMap(fromPositionMs - 4_000L, true)) {
            val end = maxOf(seg.endMs, start + seg.durationMs)
            if (end > furthestEnd) furthestEnd = end
        }
        return (furthestEnd - fromPositionMs).coerceAtLeast(0L)
    }

    fun segmentCount(): Int = timeline.size

    // ---- Media3 AudioProcessor implementation ----

    override fun configure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        val enc = inputAudioFormat.encoding
        val validEnc = enc == C.ENCODING_PCM_16BIT || enc == C.ENCODING_PCM_FLOAT
        val validCh = inputAudioFormat.channelCount in 1..16
        val validRate = inputAudioFormat.sampleRate > 0
        supported = validEnc && validCh && validRate
        if (!supported) {
            inputFormat = AudioProcessor.AudioFormat.NOT_SET
            return AudioProcessor.AudioFormat.NOT_SET
        }
        inputFormat = inputAudioFormat
        channelCount = inputAudioFormat.channelCount
        sampleRate = inputAudioFormat.sampleRate
        isFloatPcm = enc == C.ENCODING_PCM_FLOAT
        if (frameSamples.size < channelCount) {
            frameSamples = FloatArray(channelCount)
        }
        envelopeAlpha = (1.0 - exp(-1.0 / (0.025 * sampleRate))).toFloat()
        computeVocalBandFilters(sampleRate.toDouble())
        resetFilterState()
        return inputAudioFormat
    }

    override fun isActive(): Boolean = supported && inputFormat != AudioProcessor.AudioFormat.NOT_SET

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining <= 0) return

        if (scratchBuffer.capacity() < remaining) {
            scratchBuffer = ByteBuffer.allocateDirect(remaining + 8192).order(ByteOrder.nativeOrder())
        } else {
            scratchBuffer.clear()
        }

        val captureOn = liveCaptureEnabled && onLivePcmChunk != null
        // FAST ZERO-WORK PASS-THROUGH when dubbing is OFF & no capture running!
        if (!dubActive && !captureOn && duckEnvelope < 0.001f) {
            if (lastReportedSegId != null) {
                lastReportedSegId = null
                activeSegmentListener?.invoke(null)
            }
            scratchBuffer.put(inputBuffer)
            scratchBuffer.flip()
            outputBuffer = scratchBuffer
            return
        }

        val startPos = inputBuffer.position()
        try {
            val bytesPerSample = if (isFloatPcm) 4 else 2
            val frameBytes = bytesPerSample * channelCount
            val frameCount = remaining / frameBytes
            val basePosMs = currentEstimatedPlaybackMs()

            val activeSeg = if (dubActive && isPlayingNow) findSegmentAt(basePosMs) else null
            val activeId = activeSeg?.id
            if (activeId != lastReportedSegId) {
                lastReportedSegId = activeId
                activeSegmentListener?.invoke(activeSeg)
            }

            val targetDuck = if (activeSeg != null) 1f else 0f
            val origVol = originalDialogueVolume.coerceIn(0f, 1f)
            val hindiVol = hindiVoiceVolume.coerceIn(0f, 1.5f)
            val preserveBgm = preserveBackgroundMusic
            val resampleStep = CAPTURE_TARGET_RATE.toDouble() / sampleRate.toDouble()

            val segPcm = activeSeg?.pcmMono
            val segRate = activeSeg?.sampleRate ?: 22050
            val segStartMs = activeSeg?.startMs ?: 0L

            for (f in 0 until frameCount) {
                var monoSum = 0f
                for (ch in 0 until channelCount) {
                    val s = readSample(inputBuffer)
                    frameSamples[ch] = s
                    monoSum += s
                }
                val mono = monoSum / channelCount

                // 1. Live 16 kHz mono capture for real-time ASR fallback
                if (captureOn) {
                    if (captureFill == 0) {
                        captureStartPosMs = basePosMs + (f * 1000L) / sampleRate
                    }
                    resamplePhase += resampleStep
                    if (resamplePhase >= 1.0) {
                        resamplePhase -= 1.0
                        captureBuf[captureFill++] = mono
                        if (captureFill >= CAPTURE_CHUNK_SAMPLES) {
                            val emitted = captureBuf.copyOf()
                            val ts = captureStartPosMs
                            captureFill = 0
                            onLivePcmChunk?.invoke(LivePcmChunk(ts, emitted))
                        }
                    }
                }

                // 2. Smooth vocal ducking envelope
                duckEnvelope += (targetDuck - duckEnvelope) * envelopeAlpha

                // 3. Sample Hindi TTS audio locked to current frame timestamp
                var dubSample = 0f
                if (segPcm != null && segPcm.isNotEmpty()) {
                    val framePosMs = basePosMs + (f * 1000.0 / sampleRate * playbackSpeed)
                    val offsetSec = (framePosMs - segStartMs) / 1000.0
                    if (offsetSec >= 0.0) {
                        val idxFloat = offsetSec * segRate
                        val i0 = idxFloat.toInt()
                        if (i0 in 0 until segPcm.size - 1) {
                            val frac = (idxFloat - i0).toFloat()
                            dubSample = (segPcm[i0] + (segPcm[i0 + 1] - segPcm[i0]) * frac) * hindiVol
                        }
                    }
                }

                // 4. Mid-side BGM-preserving vocal ducking + Hindi dub mix
                val duck = duckEnvelope
                if (duck > 0.001f || dubSample != 0f) {
                    val keepGain = 1f - duck * (1f - origVol)
                    if (channelCount == 2 && preserveBgm) {
                        val left = frameSamples[0]
                        val right = frameSamples[1]
                        val mid = 0.5f * (left + right)
                        val side = 0.5f * (left - right)
                        val vocalBandMid = applyVocalBandpass(mid.toDouble()).toFloat()
                        val nonVocalMid = mid - vocalBandMid
                        val processedMid = nonVocalMid * (1f - duck * 0.16f) + vocalBandMid * keepGain
                        val processedSide = side * (1f - duck * 0.12f)
                        writeSample(scratchBuffer, softLimit(processedMid + processedSide + dubSample))
                        writeSample(scratchBuffer, softLimit(processedMid - processedSide + dubSample))
                    } else {
                        for (ch in 0 until channelCount) {
                            val mixed = frameSamples[ch] * keepGain + dubSample
                            writeSample(scratchBuffer, softLimit(mixed))
                        }
                    }
                } else {
                    for (ch in 0 until channelCount) {
                        writeSample(scratchBuffer, frameSamples[ch])
                    }
                }
            }

            // Copy any trailing partial bytes safely
            while (inputBuffer.hasRemaining()) {
                scratchBuffer.put(inputBuffer.get())
            }
            scratchBuffer.flip()
            outputBuffer = scratchBuffer
        } catch (_: Throwable) {
            // Crash-proof safety fallback: restore unmodified audio buffer
            inputBuffer.position(startPos)
            scratchBuffer.clear()
            scratchBuffer.put(inputBuffer)
            scratchBuffer.flip()
            outputBuffer = scratchBuffer
        }
    }

    override fun queueEndOfStream() {
        inputEnded = true
    }

    override fun getOutput(): ByteBuffer {
        val out = outputBuffer
        outputBuffer = AudioProcessor.EMPTY_BUFFER
        return out
    }

    override fun isEnded(): Boolean = inputEnded && outputBuffer === AudioProcessor.EMPTY_BUFFER

    override fun flush() {
        outputBuffer = AudioProcessor.EMPTY_BUFFER
        inputEnded = false
        duckEnvelope = 0f
        captureFill = 0
        resamplePhase = 0.0
        resetFilterState()
    }

    override fun reset() {
        flush()
        scratchBuffer = AudioProcessor.EMPTY_BUFFER
        inputFormat = AudioProcessor.AudioFormat.NOT_SET
        supported = false
    }

    // ---- Internal DSP & lookup helpers ----

    private fun findSegmentAt(positionMs: Long): DubbedSegment? {
        val floor = timeline.floorEntry(positionMs + 60L) ?: return null
        val seg = floor.value
        val segEnd = maxOf(seg.endMs, seg.startMs + seg.durationMs)
        return if (positionMs in (seg.startMs - 40L)..(segEnd + 80L)) seg else null
    }

    private fun readSample(buf: ByteBuffer): Float =
        if (isFloatPcm) {
            buf.float
        } else {
            buf.short * (1f / 32768f)
        }

    private fun writeSample(buf: ByteBuffer, value: Float) {
        if (isFloatPcm) {
            buf.putFloat(value.coerceIn(-1f, 1f))
        } else {
            val s = (value.coerceIn(-1f, 1f) * 32767f).roundToInt().coerceIn(-32768, 32767)
            buf.putShort(s.toShort())
        }
    }

    private fun softLimit(x: Float): Float =
        if (x in -0.88f..0.88f) x else tanh(x.toDouble()).toFloat()

    private fun applyVocalBandpass(x: Double): Double {
        val hp = hpB0 * x + hpB1 * hpX1 + hpB2 * hpX2 - hpA1 * hpY1 - hpA2 * hpY2
        hpX2 = hpX1; hpX1 = x; hpY2 = hpY1; hpY1 = hp
        val lp = lpB0 * hp + lpB1 * lpX1 + lpB2 * lpX2 - lpA1 * lpY1 - lpA2 * lpY2
        lpX2 = lpX1; lpX1 = hp; lpY2 = lpY1; lpY1 = lp
        return lp
    }

    private fun computeVocalBandFilters(fs: Double) {
        val q = 0.70710678
        val wHp = 2.0 * PI * (180.0 / fs).coerceIn(0.001, 0.45)
        val cosHp = cos(wHp)
        val alphaHp = sin(wHp) / (2.0 * q)
        val a0Hp = 1.0 + alphaHp
        hpB0 = ((1.0 + cosHp) * 0.5) / a0Hp
        hpB1 = -(1.0 + cosHp) / a0Hp
        hpB2 = ((1.0 + cosHp) * 0.5) / a0Hp
        hpA1 = (-2.0 * cosHp) / a0Hp
        hpA2 = (1.0 - alphaHp) / a0Hp

        val wLp = 2.0 * PI * (4200.0 / fs).coerceIn(0.01, 0.45)
        val cosLp = cos(wLp)
        val alphaLp = sin(wLp) / (2.0 * q)
        val a0Lp = 1.0 + alphaLp
        lpB0 = ((1.0 - cosLp) * 0.5) / a0Lp
        lpB1 = (1.0 - cosLp) / a0Lp
        lpB2 = ((1.0 - cosLp) * 0.5) / a0Lp
        lpA1 = (-2.0 * cosLp) / a0Lp
        lpA2 = (1.0 - alphaLp) / a0Lp
    }

    private fun resetFilterState() {
        hpX1 = 0.0; hpX2 = 0.0; hpY1 = 0.0; hpY2 = 0.0
        lpX1 = 0.0; lpX2 = 0.0; lpY1 = 0.0; lpY2 = 0.0
    }
}
