// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.player.dub

import android.content.Context
import java.io.File
import java.lang.reflect.Method
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sqrt

/**
 * Offline Speaker Diarization, Voice Fingerprinting & Real Character Gender/Age Classifier.
 *
 * Combines:
 * 1. Sherpa-ONNX 3D-Speaker neural speaker embeddings (`SpeakerEmbeddingExtractor`) for reliable
 *    multi-speaker separation and consistent character tracking across an entire episode.
 * 2. Acoustic YIN fundamental pitch (F0 Hz) + spectral brightness/centroid analysis of the
 *    original character's voice to match real gender & vocal age:
 *      - Female character -> Female voice (Voice 1 Ananya / Voice 2 Kavya)
 *      - Male character -> Male voice (Voice 3 Rohan / Voice 4 Pratham)
 *      - Child character -> Child voice (Voice 5 Aarav)
 *      - Mature/elderly deep male -> Old Man voice (Voice 6 Dadaji)
 * 3. Cross-episode character voice persistence per series key, plus instant manual reassignment.
 */
class HindiDubSpeakerDiarizer(
    private val context: Context,
    private val seriesKey: String
) {

    private data class SpeakerCluster(
        val id: String,
        val index: Int,
        var centroid: FloatArray?,
        val pitchSamples: MutableList<Float> = mutableListOf(),
        val brightnessSamples: MutableList<Float> = mutableListOf(),
        var genderAge: SpeakerGenderAge,
        var assignedVoice: HindiDubVoice,
        var isManualOverride: Boolean = false,
        var utteranceCount: Int = 1
    ) {
        fun medianPitchHz(): Float {
            if (pitchSamples.isEmpty()) return 0f
            val sorted = pitchSamples.sorted()
            return sorted[sorted.size / 2]
        }

        fun toDetectedSpeaker(): DetectedSpeaker = DetectedSpeaker(
            speakerId = id,
            label = "Speaker $index (${genderAge.label})",
            genderAge = genderAge,
            medianPitchHz = medianPitchHz(),
            assignedVoice = assignedVoice,
            isManualOverride = isManualOverride,
            utteranceCount = utteranceCount
        )
    }

    private val lock = Any()
    private val clusters = mutableListOf<SpeakerCluster>()
    private val savedSeriesMap: MutableMap<String, HindiDubVoice> =
        HindiDubPreferencesStore.loadSeriesSpeakerVoices(context, seriesKey).toMutableMap()

    @Volatile
    private var embedder: ReflectiveSpeakerEmbedder? = null

    private var femaleAssignedCount = 0
    private var maleAssignedCount = 0

    fun initialize(threads: Int = 2) {
        synchronized(lock) {
            if (embedder != null) return
            val modelFile = HindiDubModelManager.speakerModelFile(context)
            if (modelFile.isFile && modelFile.length() > 4_000_000L) {
                embedder = ReflectiveSpeakerEmbedder.create(modelFile.absolutePath, threads)
            }
        }
    }

    fun release() {
        synchronized(lock) {
            embedder?.close()
            embedder = null
        }
    }

    fun currentSpeakers(): List<DetectedSpeaker> = synchronized(lock) {
        clusters.map { it.toDetectedSpeaker() }
    }

    fun reassignSpeakerVoice(speakerId: String, voice: HindiDubVoice) {
        synchronized(lock) {
            val cluster = clusters.firstOrNull { it.id == speakerId } ?: return
            cluster.assignedVoice = voice
            cluster.isManualOverride = true
            savedSeriesMap[speakerId] = voice
            HindiDubPreferencesStore.saveSeriesSpeakerVoices(context, seriesKey, savedSeriesMap)
        }
    }

    /**
     * Identifies the speaker for a 16 kHz mono speech segment and assigns the matching realistic
     * Hindi neural voice (respecting real character gender/age and any manual override).
     */
    fun identifyAndAssign(
        pcm16k: FloatArray,
        autoAssign: Boolean,
        manualOverrides: Map<String, HindiDubVoice>
    ): DetectedSpeaker {
        val acoustic = analyzeVoiceAcoustics(pcm16k, 16_000)
        val embedding = synchronized(lock) {
            embedder?.embed(pcm16k)?.let { normalizeL2(it) }
        }

        return synchronized(lock) {
            val matched = findBestClusterLocked(embedding, acoustic)
            if (matched != null) {
                matched.utteranceCount++
                if (acoustic.pitchHz > 55f) {
                    if (matched.pitchSamples.size < 32) matched.pitchSamples.add(acoustic.pitchHz)
                    if (matched.brightnessSamples.size < 32) matched.brightnessSamples.add(acoustic.spectralCentroidHz)
                }
                if (embedding != null) {
                    matched.centroid = blendCentroid(matched.centroid, embedding, matched.utteranceCount)
                }
                // Refine gender/age smoothly during the first 4 utterances if not manually overridden
                if (autoAssign && !matched.isManualOverride && matched.utteranceCount <= 4 && matched.pitchSamples.size >= 2) {
                    val refinedGender = classifyGenderAge(
                        medianPitchHz = matched.medianPitchHz(),
                        avgCentroidHz = matched.brightnessSamples.average().toFloat(),
                        zcr = acoustic.zeroCrossingRate
                    )
                    if (refinedGender != SpeakerGenderAge.UNKNOWN && refinedGender != matched.genderAge) {
                        matched.genderAge = refinedGender
                        matched.assignedVoice = pickVoiceForGenderAge(refinedGender, matched.index)
                    }
                }
                val override = manualOverrides[matched.id]
                if (override != null) {
                    matched.assignedVoice = override
                    matched.isManualOverride = true
                }
                return@synchronized matched.toDetectedSpeaker()
            }

            // Create a new distinct speaker cluster
            val newIndex = clusters.size + 1
            val newId = "spk_$newIndex"
            val genderAge = classifyGenderAge(
                medianPitchHz = acoustic.pitchHz,
                avgCentroidHz = acoustic.spectralCentroidHz,
                zcr = acoustic.zeroCrossingRate
            )
            val savedVoice = manualOverrides[newId] ?: savedSeriesMap[newId]
            val chosenVoice = savedVoice ?: if (autoAssign) {
                pickVoiceForGenderAge(genderAge, newIndex)
            } else {
                HindiDubVoice.entries[(newIndex - 1) % HindiDubVoice.entries.size]
            }

            val cluster = SpeakerCluster(
                id = newId,
                index = newIndex,
                centroid = embedding,
                genderAge = genderAge,
                assignedVoice = chosenVoice,
                isManualOverride = savedVoice != null
            )
            if (acoustic.pitchHz > 55f) {
                cluster.pitchSamples.add(acoustic.pitchHz)
                cluster.brightnessSamples.add(acoustic.spectralCentroidHz)
            }
            clusters.add(cluster)
            if (savedVoice == null && clusters.size <= 16) {
                savedSeriesMap[newId] = chosenVoice
                HindiDubPreferencesStore.saveSeriesSpeakerVoices(context, seriesKey, savedSeriesMap)
            }
            cluster.toDetectedSpeaker()
        }
    }

    private fun findBestClusterLocked(
        embedding: FloatArray?,
        acoustic: VoiceAcoustics
    ): SpeakerCluster? {
        if (clusters.isEmpty()) return null

        // 1. Prefer neural 3D-Speaker cosine similarity when embeddings are available
        if (embedding != null) {
            var best: SpeakerCluster? = null
            var bestScore = 0.60f
            for (c in clusters) {
                val cen = c.centroid ?: continue
                val sim = cosineSimilarity(embedding, cen)
                // Guard against cross-gender confusion if pitch differs wildly (>85 Hz)
                val cPitch = c.medianPitchHz()
                val pitchPenalty = if (cPitch > 60f && acoustic.pitchHz > 60f && abs(cPitch - acoustic.pitchHz) > 85f) {
                    0.14f
                } else {
                    0f
                }
                val adjusted = sim - pitchPenalty
                if (adjusted > bestScore) {
                    bestScore = adjusted
                    best = c
                }
            }
            if (best != null) return best
        }

        // 2. Fallback to pitch + spectral centroid proximity (e.g. if speaker model not installed or very short clip)
        if (acoustic.pitchHz > 55f) {
            var best: SpeakerCluster? = null
            var bestDist = 26f
            for (c in clusters) {
                val cp = c.medianPitchHz()
                if (cp <= 55f) continue
                val dist = abs(cp - acoustic.pitchHz)
                if (dist < bestDist) {
                    bestDist = dist
                    best = c
                }
            }
            if (best != null) return best
        }

        // Cap total speaker clusters to 12 to prevent fragmentation on noisy scenes
        if (clusters.size >= 12) {
            return if (embedding != null) {
                clusters.maxByOrNull { c -> c.centroid?.let { cosineSimilarity(embedding, it) } ?: -1f }
            } else {
                clusters.minByOrNull { c -> abs(c.medianPitchHz() - acoustic.pitchHz) }
            }
        }
        return null
    }

    private fun pickVoiceForGenderAge(genderAge: SpeakerGenderAge, speakerIndex: Int): HindiDubVoice {
        return when (genderAge) {
            SpeakerGenderAge.CHILD -> HindiDubVoice.VOICE_5_CHILD
            SpeakerGenderAge.ELDERLY_MALE -> HindiDubVoice.VOICE_6_ELDERLY
            SpeakerGenderAge.FEMALE -> {
                val pick = if (femaleAssignedCount % 2 == 0) {
                    HindiDubVoice.VOICE_1_FEMALE_NATURAL
                } else {
                    HindiDubVoice.VOICE_2_FEMALE_EXPRESSIVE
                }
                femaleAssignedCount++
                pick
            }
            SpeakerGenderAge.MALE -> {
                val pick = if (maleAssignedCount % 2 == 0) {
                    HindiDubVoice.VOICE_3_MALE_NATURAL
                } else {
                    HindiDubVoice.VOICE_4_MALE_DEEP
                }
                maleAssignedCount++
                pick
            }
            SpeakerGenderAge.UNKNOWN -> {
                if (speakerIndex % 2 == 1) HindiDubVoice.VOICE_3_MALE_NATURAL
                else HindiDubVoice.VOICE_1_FEMALE_NATURAL
            }
        }
    }

    private fun classifyGenderAge(
        medianPitchHz: Float,
        avgCentroidHz: Float,
        zcr: Float
    ): SpeakerGenderAge {
        if (medianPitchHz <= 55f) return SpeakerGenderAge.UNKNOWN
        return when {
            // High-pitched bright anime child voice
            medianPitchHz >= 295f || (medianPitchHz >= 265f && avgCentroidHz >= 2250f) ->
                SpeakerGenderAge.CHILD
            // Female anime voice range (typically 185–295 Hz)
            medianPitchHz >= 185f ->
                SpeakerGenderAge.FEMALE
            // Ambiguous border 168–185 Hz: resolve using spectral brightness (female formants are brighter)
            medianPitchHz >= 168f ->
                if (avgCentroidHz >= 1850f) SpeakerGenderAge.FEMALE else SpeakerGenderAge.MALE
            // Very low / gravelly mature elderly male voice
            medianPitchHz < 104f || (medianPitchHz < 118f && avgCentroidHz < 1220f && zcr < 0.085f) ->
                SpeakerGenderAge.ELDERLY_MALE
            // Standard adult / teen male voice (104–168 Hz)
            else ->
                SpeakerGenderAge.MALE
        }
    }

    private data class VoiceAcoustics(
        val pitchHz: Float,
        val spectralCentroidHz: Float,
        val zeroCrossingRate: Float,
        val rmsEnergy: Float
    )

    /**
     * Real YIN pitch estimator + spectral brightness estimator over voiced frames of a 16 kHz clip.
     */
    private fun analyzeVoiceAcoustics(pcm: FloatArray, sampleRate: Int): VoiceAcoustics {
        if (pcm.size < 1024) return VoiceAcoustics(0f, 1500f, 0.08f, 0f)
        val frameSize = 1024
        val hop = 512
        val minLag = sampleRate / 480 // 480 Hz max F0
        val maxLag = sampleRate / 65  // 65 Hz min F0

        val pitches = mutableListOf<Float>()
        var totalEnergy = 0.0
        var totalZcr = 0.0
        var voicedFrames = 0
        var centroidAcc = 0.0

        var start = 0
        while (start + frameSize <= pcm.size) {
            var energy = 0.0
            var zc = 0
            for (i in 0 until frameSize) {
                val s = pcm[start + i]
                energy += s * s
                if (i > 0 && ((pcm[start + i - 1] >= 0f) != (s >= 0f))) zc++
            }
            val rms = sqrt(energy / frameSize)
            if (rms > 0.015) {
                totalEnergy += rms
                val zcr = zc.toDouble() / frameSize
                totalZcr += zcr

                // YIN difference function + cumulative mean normalized difference (CMND)
                val half = frameSize / 2
                val diff = FloatArray(maxLag + 1)
                for (tau in 1..maxLag) {
                    var sum = 0f
                    var i = 0
                    while (i < half) {
                        val d = pcm[start + i] - pcm[start + i + tau]
                        sum += d * d
                        i += 2 // 2x stride keeps YIN <0.4 ms/frame on mobile ARM CPUs
                    }
                    diff[tau] = sum
                }
                var runningSum = 0f
                var bestTau = -1
                var minCmnd = 0.22f
                for (tau in 1..maxLag) {
                    runningSum += diff[tau]
                    val cmnd = if (runningSum > 1e-9f) diff[tau] * tau / runningSum else 1f
                    if (tau >= minLag && cmnd < minCmnd) {
                        minCmnd = cmnd
                        bestTau = tau
                    }
                }
                if (bestTau > 0) {
                    pitches.add(sampleRate.toFloat() / bestTau.toFloat())
                    // Approximate spectral centroid via first-difference energy ratio (fast O(N))
                    var diffEnergy = 0.0
                    for (i in 1 until frameSize) {
                        val d = pcm[start + i] - pcm[start + i - 1]
                        diffEnergy += d * d
                    }
                    val approxCentroid = (sampleRate / (2.0 * PI)) * sqrt(diffEnergy / (energy + 1e-9))
                    centroidAcc += approxCentroid.coerceIn(300.0, 5000.0)
                    voicedFrames++
                }
            }
            start += hop
        }

        val medianPitch = if (pitches.isNotEmpty()) {
            val s = pitches.sorted()
            s[s.size / 2]
        } else 0f

        val avgCentroid = if (voicedFrames > 0) (centroidAcc / voicedFrames).toFloat() else 1600f
        val avgZcr = if (voicedFrames > 0) (totalZcr / voicedFrames).toFloat() else 0.08f
        val avgRms = if (voicedFrames > 0) (totalEnergy / voicedFrames).toFloat() else 0f
        return VoiceAcoustics(medianPitch, avgCentroid, avgZcr, avgRms)
    }

    private fun normalizeL2(v: FloatArray): FloatArray {
        var sumSq = 0.0
        for (x in v) sumSq += x * x
        val norm = sqrt(sumSq).toFloat().coerceAtLeast(1e-6f)
        return FloatArray(v.size) { v[it] / norm }
    }

    private fun cosineSimilarity(a: FloatArray, b: FloatArray): Float {
        val len = minOf(a.size, b.size)
        var dot = 0f
        for (i in 0 until len) dot += a[i] * b[i]
        return dot
    }

    private fun blendCentroid(old: FloatArray?, incoming: FloatArray, count: Int): FloatArray {
        if (old == null || old.size != incoming.size) return incoming
        val alpha = (1f / count.coerceAtMost(12)).coerceAtLeast(0.12f)
        val out = FloatArray(old.size) { i -> old[i] * (1f - alpha) + incoming[i] * alpha }
        return normalizeL2(out)
    }
}

/**
 * Reflective bridge to Sherpa-ONNX's `SpeakerEmbeddingExtractor` so the app builds cleanly
 * against any Sherpa-ONNX 1.12+ / 1.13.8 AAR and degrades safely to pitch+formant clustering
 * if speaker classes are absent.
 */
internal class ReflectiveSpeakerEmbedder private constructor(
    private val extractor: Any,
    private val createStream: Method,
    private val createArgs: Array<Any>,
    private val acceptWaveform: Method,
    private val inputFinished: Method,
    private val releaseStream: Method?,
    private val isReady: Method,
    private val compute: Method,
    private val releaseExtractor: Method?
) {
    fun embed(pcm16k: FloatArray): FloatArray? {
        if (pcm16k.size < 4000) return null
        val stream = createStream.invoke(extractor, *createArgs) ?: return null
        return try {
            acceptWaveform.invoke(stream, pcm16k, 16_000)
            inputFinished.invoke(stream)
            val ready = isReady.invoke(extractor, stream)
            if (ready is Boolean && !ready) return null
            compute.invoke(extractor, stream) as? FloatArray
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { releaseStream?.invoke(stream) }
        }
    }

    fun close() {
        runCatching { releaseExtractor?.invoke(extractor) }
    }

    companion object {
        private const val PKG = "com.k2fsa.sherpa.onnx."

        fun create(modelPath: String, threads: Int): ReflectiveSpeakerEmbedder? {
            return runCatching {
                val cfgCls = Class.forName(PKG + "SpeakerEmbeddingExtractorConfig")
                val extCls = Class.forName(PKG + "SpeakerEmbeddingExtractor")
                val cfgCtor = cfgCls.constructors.filter { !it.isSynthetic }
                    .maxByOrNull { it.parameterTypes.size } ?: return null
                val cfgArgs = arrayOfNulls<Any>(cfgCtor.parameterTypes.size)
                var strIdx = 0
                for (i in cfgCtor.parameterTypes.indices) {
                    when (cfgCtor.parameterTypes[i]) {
                        String::class.java -> {
                            cfgArgs[i] = if (strIdx == 0) modelPath else "cpu"
                            strIdx++
                        }
                        Int::class.javaPrimitiveType -> cfgArgs[i] = threads.coerceIn(1, 4)
                        Boolean::class.javaPrimitiveType -> cfgArgs[i] = false
                        else -> return null
                    }
                }
                val cfg = cfgCtor.newInstance(*cfgArgs)
                val extCtor = extCls.constructors.filter { !it.isSynthetic }.firstOrNull { c ->
                    c.parameterTypes.isNotEmpty() && c.parameterTypes.last() == cfgCls
                } ?: return null
                val extArgs = arrayOfNulls<Any>(extCtor.parameterTypes.size)
                extArgs[extArgs.lastIndex] = cfg
                val extractor = extCtor.newInstance(*extArgs)

                fun findMethod(cls: Class<*>, name: String, params: Int): Method? =
                    cls.methods.firstOrNull { it.name == name && it.parameterTypes.size == params && !it.isSynthetic }

                val c0 = findMethod(extCls, "createStream", 0)
                val createStream = c0 ?: findMethod(extCls, "createStream", 1) ?: return null
                val createArgs: Array<Any> = if (c0 != null) emptyArray() else arrayOf("")
                val streamCls = createStream.returnType
                val accept = findMethod(streamCls, "acceptWaveform", 2) ?: return null
                val finished = findMethod(streamCls, "inputFinished", 0) ?: return null
                val relStream = findMethod(streamCls, "release", 0)
                val ready = findMethod(extCls, "isReady", 1) ?: return null
                val compute = findMethod(extCls, "compute", 1) ?: return null
                val relExt = findMethod(extCls, "release", 0)
                ReflectiveSpeakerEmbedder(
                    extractor, createStream, createArgs, accept, finished, relStream, ready, compute, relExt
                )
            }.getOrNull()
        }
    }
}
