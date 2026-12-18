// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.player.dub

import android.app.ActivityManager
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Process
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsVitsModelConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.LinkedHashMap
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * 100% Offline Neural Hindi TTS synthesizer backed by Sherpa-ONNX Piper VITS models.
 *
 * Crash & Memory Fixes:
 * - Strict [mutex] locking around BOTH synthesis AND [releaseAll] -> eliminates native JNI
 *   use-after-free SIGSEGV crashes completely!
 * - Automatic RAM-aware LRU session cache (1 Piper model on <6 GB phones, 2 on >=6 GB phones)
 *   -> prevents Android LMK / native OOM crashes during multi-character anime scenes!
 * - Zero Android system TextToSpeech / Google TTS fallback.
 */
class HindiDubNeuralTts(private val context: Context) {

    data class SynthesizedSpeech(
        val sampleRate: Int,
        val pcmMono: FloatArray
    )

    private val mutex = Mutex()
    private val sessions = LinkedHashMap<String, OfflineTts>(4, 0.75f, true)
    @Volatile
    private var released = false

    private val maxLoadedSessions: Int by lazy {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(mi)
        val totalRamGb = mi.totalMem / (1024L * 1024L * 1024L)
        if (totalRamGb >= 6L) 2 else 1
    }

    private val cpuThreads: Int
        get() = (Runtime.getRuntime().availableProcessors() / 2).coerceIn(2, 3)

    suspend fun synthesize(
        hindiText: String,
        voice: HindiDubVoice,
        emotion: DubEmotion,
        userSpeed: Float,
        maxSlotDurationMs: Long
    ): SynthesizedSpeech? = withContext(Dispatchers.Default) {
        runCatching { Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND) }
        val cleanText = hindiText.trim()
        if (cleanText.isBlank() || released) return@withContext null

        val rawAudio = mutex.withLock {
            if (released) return@withLock null
            val resolvedPack = resolveEffectivePackName(voice.basePiperPack)
            val tts = getOrLoadSessionLocked(resolvedPack) ?: return@withLock null
            val genSpeed = (voice.baseSpeed * userSpeed.coerceIn(0.75f, 1.35f) * emotionTempoFactor(emotion))
                .coerceIn(0.72f, 1.42f)
            runCatching {
                tts.generate(text = cleanText, sid = 0, speed = genSpeed)
            }.getOrNull()
        } ?: return@withContext null

        if (rawAudio.samples.isEmpty() || rawAudio.sampleRate <= 0) return@withContext null

        val shaped = runCatching {
            HindiDubVoiceDsp.shapeAndAct(
                input = rawAudio.samples,
                sampleRate = rawAudio.sampleRate,
                voice = voice,
                emotion = emotion,
                maxSlotDurationMs = maxSlotDurationMs
            )
        }.getOrDefault(rawAudio.samples)
        if (shaped.isEmpty()) return@withContext null
        SynthesizedSpeech(sampleRate = rawAudio.sampleRate, pcmMono = shaped)
    }

    suspend fun previewVoice(voice: HindiDubVoice, style: HindiLanguageStyle) =
        withContext(Dispatchers.IO) {
            val sampleLine = when (style) {
                HindiLanguageStyle.SHUDDH -> when (voice) {
                    HindiDubVoice.VOICE_1_FEMALE_NATURAL -> "नमस्ते, मैं अनन्या हूँ। यह शुद्ध हिंदी की स्वाभाविक आवाज़ है।"
                    HindiDubVoice.VOICE_2_FEMALE_EXPRESSIVE -> "वाह! आज का दिन अत्यंत अद्भुत और रोमांचक होने वाला है!"
                    HindiDubVoice.VOICE_3_MALE_NATURAL -> "नमस्कार, मैं रोहन हूँ। हम इस चुनौती का सामना साथ मिलकर करेंगे।"
                    HindiDubVoice.VOICE_4_MALE_DEEP -> "सावधान रहो, इस अंधेरे के पीछे एक गहरा रहस्य छिपा है।"
                    HindiDubVoice.VOICE_5_CHILD -> "अरे वाह! देखो वहाँ आकाश में कितनी सुंदर रोशनी चमक रही है!"
                    HindiDubVoice.VOICE_6_ELDERLY -> "धैर्य रखो वत्स, सच्ची शक्ति सदैव शांत मन में निवास करती है।"
                }
                HindiLanguageStyle.CONVERSATIONAL -> when (voice) {
                    HindiDubVoice.VOICE_1_FEMALE_NATURAL -> "हाय, मैं अनन्या हूँ। चलो देखते हैं आगे क्या होने वाला है।"
                    HindiDubVoice.VOICE_2_FEMALE_EXPRESSIVE -> "अरे यार, जल्दी चलो! वरना हम फिर से लेट हो जाएंगे!"
                    HindiDubVoice.VOICE_3_MALE_NATURAL -> "मैं रोहन हूँ। चिंता मत करो, मैं सब संभाल लूँगा।"
                    HindiDubVoice.VOICE_4_MALE_DEEP -> "तो आखिर तुम आ ही गए... इस बार बचकर नहीं जा पाओगे।"
                    HindiDubVoice.VOICE_5_CHILD -> "अरे देखो ना! ये कितना कमाल का है, मुझे भी खेलना है!"
                    HindiDubVoice.VOICE_6_ELDERLY -> "सुनो बेटा, जल्दबाज़ी मत करो, अनुभव की बात हमेशा काम आती है।"
                }
            }
            val speech = synthesize(
                hindiText = sampleLine,
                voice = voice,
                emotion = if (voice == HindiDubVoice.VOICE_2_FEMALE_EXPRESSIVE || voice == HindiDubVoice.VOICE_5_CHILD) {
                    DubEmotion.EXCITED
                } else {
                    DubEmotion.NEUTRAL
                },
                userSpeed = 1.0f,
                maxSlotDurationMs = 8_000L
            ) ?: return@withContext
            playPcmPreview(speech.pcmMono, speech.sampleRate)
        }

    suspend fun releaseAllSuspended() {
        released = true
        mutex.withLock {
            sessions.values.forEach { runCatching { it.release() } }
            sessions.clear()
        }
    }

    fun markActive() {
        released = false
    }

    private fun resolveEffectivePackName(packName: String): String {
        val exact = HindiDubModelManager.piperVoiceDir(context, packName)
        val hasExact = exact.isDirectory && exact.walkTopDown().any { it.isFile && it.extension == "onnx" }
        if (hasExact) return packName
        return if (packName == "vits-piper-hi_IN-pratham-medium") {
            "vits-piper-hi_IN-rohan-medium"
        } else {
            packName
        }
    }

    private fun getOrLoadSessionLocked(packName: String): OfflineTts? {
        sessions[packName]?.let { return it }
        val (onnxFile, tokensFile) = HindiDubModelManager.locatePiperPack(context, packName)
            ?: return null
        val espeakDir = HindiDubModelManager.espeakDir(context)
        if (!espeakDir.isDirectory) return null

        // Evict least-recently-used Piper model BEFORE allocating a new ONNX runtime session
        while (sessions.size >= maxLoadedSessions) {
            val eldestKey = sessions.keys.firstOrNull() ?: break
            val evicted = sessions.remove(eldestKey)
            runCatching { evicted?.release() }
        }

        val vitsConfig = OfflineTtsVitsModelConfig(
            model = onnxFile.absolutePath,
            lexicon = "",
            tokens = tokensFile.absolutePath,
            dataDir = espeakDir.absolutePath,
            noiseScale = 0.667f,
            noiseScaleW = 0.8f,
            lengthScale = 1.0f
        )
        val modelConfig = OfflineTtsModelConfig(
            vits = vitsConfig,
            numThreads = cpuThreads,
            debug = false,
            provider = "cpu"
        )
        val config = OfflineTtsConfig(
            model = modelConfig,
            maxNumSentences = 2
        )
        return runCatching {
            OfflineTts(assetManager = null, config = config).also { sessions[packName] = it }
        }.getOrNull()
    }

    private fun emotionTempoFactor(emotion: DubEmotion): Float = when (emotion) {
        DubEmotion.EXCITED -> 1.06f
        DubEmotion.ANGRY -> 1.08f
        DubEmotion.SURPRISED -> 1.05f
        DubEmotion.SAD -> 0.91f
        DubEmotion.WHISPER -> 0.92f
        DubEmotion.FEARFUL -> 1.04f
        DubEmotion.QUESTION -> 1.01f
        DubEmotion.NEUTRAL -> 1.00f
    }

    private suspend fun playPcmPreview(pcm: FloatArray, sampleRate: Int) {
        val pcm16 = ShortArray(pcm.size) { i ->
            (pcm[i].coerceIn(-1f, 1f) * 32767f).roundToInt().coerceIn(-32768, 32767).toShort()
        }
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4096)
        val track = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(max(minBuf * 2, 16_384))
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        }.getOrNull() ?: return

        try {
            track.play()
            var offset = 0
            while (offset < pcm16.size) {
                val chunk = minOf(4096, pcm16.size - offset)
                val written = track.write(pcm16, offset, chunk)
                if (written <= 0) break
                offset += written
            }
            val tailMs = ((minBuf * 1000L) / (sampleRate * 2L)).coerceIn(120L, 450L)
            delay(tailMs)
            runCatching { track.stop() }
        } finally {
            runCatching { track.release() }
        }
    }
}
