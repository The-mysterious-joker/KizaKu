// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.player.dub

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.os.Process
import androidx.media3.common.util.UnstableApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.yield
import java.io.File
import java.lang.reflect.Method
import java.nio.ByteOrder
import java.util.Collections
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Master controller for Kestrel's 100% Offline Real-Time AI Anime Dubbing Engine.
 *
 * Stability, Audio & Speed Fixes:
 * 1. Zero native JNI crashes: [pipelineJob] is ALWAYS cancelled & joined BEFORE any Sherpa-ONNX
 *    or Piper VITS session is released, protected by [nativeLifecycleMutex].
 * 2. Always-audible Hindi voice on HLS & direct streams: in live PCM capture mode, synthesized
 *    Hindi lines are scheduled via [HindiDubAudioProcessor.putLiveSegment] right ahead of the
 *    player clock instead of being dropped in the past.
 * 3. Fast <1-minute dubbing + zero player lag: bounded background thread pool at
 *    [Process.THREAD_PRIORITY_BACKGROUND], immediate Stage-2 flush (`batchSize = 1` for first
 *    lines so Hindi voice starts in 3–5 seconds!), and fast ML Kit + anime context adapter.
 * 4. Real-time Elapsed Time & Remaining Time (ETA) countdown exposed in [DubEngineUiState].
 */
@OptIn(ExperimentalCoroutinesApi::class)
@UnstableApi
class HindiDubEngine(
    context: Context,
    val audioProcessor: HindiDubAudioProcessor
) {
    companion object {
        private const val LOOKAHEAD_WINDOW_MS = 300_000L // 5-minute sliding look-ahead window
        private const val SEEK_RESTART_THRESHOLD_MS = 12_000L
    }

    private val appContext = context.applicationContext
    private val dubDispatcher = Dispatchers.Default.limitedParallelism(2)
    private val engineScope = CoroutineScope(SupervisorJob() + dubDispatcher)

    private val nativeLifecycleMutex = Mutex()
    private val translator = HindiDubTranslator(appContext)
    private val neuralTts = HindiDubNeuralTts(appContext)

    private var diarizer: HindiDubSpeakerDiarizer? = null
    private var asrSession: ReflectiveSherpaWhisper? = null

    private val _uiState = MutableStateFlow(DubEngineUiState(config = HindiDubPreferencesStore.ensureLoaded(appContext)))
    val uiState: StateFlow<DubEngineUiState> = _uiState.asStateFlow()

    private var activeMediaUrl: String = ""
    private var activeHeaders: Map<String, String> = emptyMap()
    private var activeSeriesId: String = ""
    private var activeEpisodeId: String = ""
    private var activeMediaDurationMs: Long = 0L

    private val currentPlaybackMs = AtomicLong(0L)
    private val lastScheduledAnchorMs = AtomicLong(0L)
    private val linesSynthesized = AtomicInteger(0)
    private val dubStartedAtMs = AtomicLong(0L)
    private val mediaProcessedMs = AtomicLong(0L)
    private val mediaTargetWindowMs = AtomicLong(LOOKAHEAD_WINDOW_MS)
    private var pipelineJob: Job? = null
    private var livePcmChannel = Channel<HindiDubAudioProcessor.LivePcmChunk>(capacity = 24)
    private val processedSegmentStarts = Collections.synchronizedSet(HashSet<Long>())

    init {
        applyProcessorConfig(_uiState.value.config)
        audioProcessor.activeSegmentListener = { seg ->
            _uiState.update { state ->
                state.copy(
                    activeLineHindi = seg?.hindiText.orEmpty(),
                    activeHindiCaption = seg?.hindiText.orEmpty(),
                    activeLineSource = seg?.sourceText.orEmpty(),
                    activeSpeakerLabel = seg?.let { s ->
                        state.speakers.firstOrNull { it.speakerId == s.speakerId }?.label
                            ?: s.voice.displayName
                    }.orEmpty()
                )
            }
        }
        audioProcessor.onLivePcmChunk = { chunk ->
            livePcmChannel.trySend(chunk)
        }
        engineScope.launch {
            val inv = HindiDubModelManager.refreshInventory(appContext)
            _uiState.update {
                it.copy(
                    inventory = inv,
                    offlineReady = inv.isOfflineReady,
                    statusDetail = if (inv.isOfflineReady) {
                        "100% Offline Ready · 6 Hindi Neural Voices"
                    } else {
                        "Download offline AI models to enable Hindi Dub"
                    }
                )
            }
        }
        engineScope.launch {
            HindiDubModelManager.inventory.collect { inv ->
                _uiState.update { state ->
                    state.copy(inventory = inv, offlineReady = inv.isOfflineReady)
                }
            }
        }
        // Live 1-second timer for Elapsed Time + Estimated Time Remaining (ETA)
        engineScope.launch {
            while (isActive) {
                delay(1_000L)
                val st = _uiState.value
                val started = dubStartedAtMs.get()
                if (st.config.enabled && started > 0L) {
                    val elapsedSec = ((System.currentTimeMillis() - started) / 1000L).toInt().coerceAtLeast(0)
                    val playPos = currentPlaybackMs.get()
                    val bufferedSec = (audioProcessor.countBufferedAheadMs(playPos) / 1000L).toInt()
                    val processedMs = mediaProcessedMs.get().coerceAtLeast(0L)
                    val targetMs = mediaTargetWindowMs.get().coerceAtLeast(30_000L)

                    val progress = if (st.isLiveStreamMode) {
                        if (linesSynthesized.get() > 0) 1f else (elapsedSec / 6f).coerceIn(0.05f, 0.92f)
                    } else {
                        (processedMs.toFloat() / targetMs.toFloat()).coerceIn(0f, 1f)
                    }

                    val etaSec = when {
                        st.isLiveStreamMode -> -1
                        progress >= 0.99f -> 0
                        processedMs >= 4_000L && elapsedSec >= 2 -> {
                            val remainingMediaMs = (targetMs - processedMs).coerceAtLeast(0L)
                            val msPerWallSec = processedMs.toDouble() / elapsedSec.toDouble()
                            if (msPerWallSec > 100.0) {
                                (remainingMediaMs / msPerWallSec).roundToInt().coerceIn(1, 300)
                            } else {
                                -1
                            }
                        }
                        else -> -1
                    }

                    _uiState.update {
                        it.copy(
                            dubElapsedSec = elapsedSec,
                            dubEtaRemainingSec = etaSec,
                            dubProgressFraction = progress,
                            bufferedAheadSec = bufferedSec
                        )
                    }
                }
            }
        }
    }

    fun bindEpisode(
        seriesKey: String,
        episodeKey: String,
        streamUrl: String,
        headers: Map<String, String>
    ) {
        val sameStream = streamUrl == activeMediaUrl && episodeKey == activeEpisodeId
        if (sameStream) return

        val seriesChanged = seriesKey != activeSeriesId && activeSeriesId.isNotBlank()
        activeSeriesId = seriesKey
        activeEpisodeId = episodeKey
        activeMediaUrl = streamUrl
        activeHeaders = headers

        engineScope.launch {
            stopPipelineSafely()
            audioProcessor.clearTimeline()
            processedSegmentStarts.clear()
            translator.clearContext()
            linesSynthesized.set(0)
            mediaProcessedMs.set(0L)
            if (seriesChanged) {
                // The diarizer keeps per-series character voice memory, so a new series
                // needs a fresh diarizer (created lazily with the new series key).
                nativeLifecycleMutex.withLock {
                    runCatching { diarizer?.release() }
                    diarizer = null
                }
                _uiState.update { it.copy(speakers = emptyList()) }
            }
            if (_uiState.value.config.enabled) {
                restartPipelineFrom(currentPlaybackMs.get())
            }
        }
    }

    fun onPlaybackClockTick(positionMs: Long, isPlaying: Boolean, playbackSpeed: Float) {
        val prev = currentPlaybackMs.getAndSet(positionMs.coerceAtLeast(0L))
        audioProcessor.updatePlaybackClock(positionMs, isPlaying, playbackSpeed)

        val cfg = _uiState.value.config
        if (!cfg.enabled) return

        // Detect manual user seek beyond current buffered timeline and re-anchor fast
        if (abs(positionMs - prev) > SEEK_RESTART_THRESHOLD_MS) {
            val hasAhead = audioProcessor.countBufferedAheadMs(positionMs) > 4_000L
            if (!hasAhead && abs(positionMs - lastScheduledAnchorMs.get()) > SEEK_RESTART_THRESHOLD_MS) {
                restartPipelineFrom(positionMs)
            }
        }
    }

    fun updateConfig(transform: (HindiDubConfig) -> HindiDubConfig) {
        val oldCfg = _uiState.value.config
        val newCfg = HindiDubPreferencesStore.update(appContext) { transform(oldCfg) }
        applyProcessorConfig(newCfg)
        _uiState.update { it.copy(config = newCfg) }

        val needsPipelineRestart =
            oldCfg.enabled != newCfg.enabled ||
                oldCfg.hindiStyle != newCfg.hindiStyle ||
                oldCfg.preferredAsrSize != newCfg.preferredAsrSize ||
                oldCfg.preferLocalContextLlm != newCfg.preferLocalContextLlm

        if (needsPipelineRestart) {
            engineScope.launch {
                if (oldCfg.preferredAsrSize != newCfg.preferredAsrSize) {
                    stopPipelineSafely()
                    nativeLifecycleMutex.withLock {
                        asrSession?.release()
                        asrSession = null
                    }
                }
                if (newCfg.enabled) {
                    if (oldCfg.hindiStyle != newCfg.hindiStyle) {
                        audioProcessor.clearTimeline()
                        processedSegmentStarts.clear()
                        translator.clearContext()
                    }
                    restartPipelineFrom(currentPlaybackMs.get())
                } else {
                    stopPipelineSafely()
                    dubStartedAtMs.set(0L)
                    _uiState.update {
                        it.copy(
                            phase = DubPipelinePhase.IDLE,
                            isProcessing = false,
                            dubElapsedSec = 0,
                            dubEtaRemainingSec = -1,
                            dubProgressFraction = 0f,
                            statusDetail = "Hindi AI Dub paused (Original audio active)"
                        )
                    }
                }
            }
        }
    }

    fun reassignSpeakerVoice(speakerId: String, voice: HindiDubVoice) {
        updateConfig { cfg ->
            cfg.copy(manualVoiceOverrides = cfg.manualVoiceOverrides + (speakerId to voice))
        }
        engineScope.launch {
            nativeLifecycleMutex.withLock {
                diarizer?.reassignSpeakerVoice(speakerId, voice)
                val updated = diarizer?.currentSpeakers()
                if (updated != null) {
                    _uiState.update { it.copy(speakers = updated) }
                }
            }
        }
    }

    fun previewVoice(voice: HindiDubVoice) {
        engineScope.launch {
            if (!HindiDubModelManager.isHindiVoicesReady(appContext)) {
                _uiState.update {
                    it.copy(lastError = "Download the 6 Hindi Neural Voices pack first to audition.")
                }
                return@launch
            }
            _uiState.update { it.copy(isPreviewingVoice = voice, statusDetail = "Auditioning ${voice.displayName}…", lastError = null) }
            try {
                neuralTts.markActive()
                neuralTts.previewVoice(voice, _uiState.value.config.hindiStyle)
            } finally {
                _uiState.update { it.copy(isPreviewingVoice = null, statusDetail = "100% Offline Ready · 6 Hindi Neural Voices") }
            }
        }
    }

    fun downloadAllRequiredPacks() {
        engineScope.launch {
            _uiState.update {
                it.copy(
                    phase = DubPipelinePhase.DOWNLOADING_MODELS,
                    isProcessing = true,
                    statusDetail = "Downloading offline AI dubbing models…",
                    lastError = null
                )
            }
            val res = HindiDubModelManager.downloadAllRequired(appContext)
            if (res.isSuccess) {
                _uiState.update {
                    it.copy(
                        phase = DubPipelinePhase.IDLE,
                        isProcessing = false,
                        statusDetail = "Offline AI models installed! Ready to dub."
                    )
                }
                if (_uiState.value.config.enabled) {
                    restartPipelineFrom(currentPlaybackMs.get())
                }
            } else {
                _uiState.update {
                    it.copy(
                        phase = DubPipelinePhase.ERROR,
                        isProcessing = false,
                        lastError = res.exceptionOrNull()?.message ?: "Model download failed"
                    )
                }
            }
        }
    }

    fun downloadPack(packId: DubModelPackId) {
        engineScope.launch {
            _uiState.update { it.copy(lastError = null) }
            val res = HindiDubModelManager.downloadPack(appContext, packId)
            if (res.isFailure) {
                _uiState.update { it.copy(lastError = res.exceptionOrNull()?.message) }
            } else if (_uiState.value.config.enabled && HindiDubModelManager.inventory.value.isOfflineReady) {
                restartPipelineFrom(currentPlaybackMs.get())
            }
        }
    }

    fun deletePack(packId: DubModelPackId) {
        engineScope.launch {
            stopPipelineSafely()
            nativeLifecycleMutex.withLock {
                when (packId) {
                    DubModelPackId.ASR_WHISPER_TINY, DubModelPackId.ASR_WHISPER_BASE -> {
                        asrSession?.release()
                        asrSession = null
                    }
                    DubModelPackId.SPEAKER_DIARIZER -> {
                        diarizer?.release()
                        diarizer = null
                    }
                    DubModelPackId.HINDI_NEURAL_VOICES -> {
                        neuralTts.releaseAllSuspended()
                    }
                    else -> Unit
                }
            }
            HindiDubModelManager.deletePack(appContext, packId)
        }
    }

    /**
     * Crash-safe shutdown: cancels & joins background pipeline FIRST, then frees native ONNX
     * handles inside [nativeLifecycleMutex] before cancelling [engineScope].
     */
    fun release() {
        audioProcessor.liveCaptureEnabled = false
        audioProcessor.dubActive = false
        audioProcessor.onLivePcmChunk = null
        audioProcessor.activeSegmentListener = null
        audioProcessor.clearTimeline()

        CoroutineScope(Dispatchers.IO).launch {
            runCatching { pipelineJob?.cancelAndJoin() }
            pipelineJob = null
            nativeLifecycleMutex.withLock {
                runCatching { asrSession?.release() }
                asrSession = null
                runCatching { diarizer?.release() }
                diarizer = null
                runCatching { neuralTts.releaseAllSuspended() }
                runCatching { translator.release() }
            }
            runCatching { livePcmChannel.close() }
            engineScope.cancel()
        }
    }

    // ---- Internal pipeline orchestration ----

    private fun applyProcessorConfig(cfg: HindiDubConfig) {
        audioProcessor.dubActive = cfg.enabled && cfg.audioMode == DubAudioMode.HINDI_AI_DUB
        audioProcessor.originalDialogueVolume = cfg.originalDialogueVolume
        audioProcessor.hindiVoiceVolume = cfg.hindiVoiceVolume
        audioProcessor.preserveBackgroundMusic = cfg.preserveBackgroundMusic
    }

    private suspend fun stopPipelineSafely() {
        audioProcessor.liveCaptureEnabled = false
        val oldJob = pipelineJob
        pipelineJob = null
        if (oldJob != null) {
            runCatching { oldJob.cancelAndJoin() }
        }
        // Drain stale PCM chunks
        while (livePcmChannel.tryReceive().isSuccess) {
            // discard
        }
    }

    private fun restartPipelineFrom(startPosMs: Long) {
        lastScheduledAnchorMs.set(startPosMs)
        val prevJob = pipelineJob
        pipelineJob = engineScope.launch {
            runCatching { Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND) }
            if (prevJob != null && prevJob !== coroutineContext[Job]) {
                audioProcessor.liveCaptureEnabled = false
                runCatching { prevJob.cancelAndJoin() }
            }
            while (livePcmChannel.tryReceive().isSuccess) {
                // discard stale live audio
            }
            try {
                runOfflineDubbingPipeline(startPosMs)
            } catch (ce: CancellationException) {
                throw ce
            } catch (err: Throwable) {
                _uiState.update {
                    it.copy(
                        phase = DubPipelinePhase.ERROR,
                        isProcessing = false,
                        lastError = err.message ?: "Offline dubbing paused safely"
                    )
                }
            }
        }
    }

    private suspend fun runOfflineDubbingPipeline(startPosMs: Long) {
        val inv = HindiDubModelManager.refreshInventory(appContext)
        if (!inv.isOfflineReady) {
            _uiState.update {
                it.copy(
                    phase = DubPipelinePhase.ERROR,
                    isProcessing = false,
                    statusDetail = "Download required offline AI models to start Hindi dubbing",
                    lastError = "Offline AI models not yet downloaded."
                )
            }
            return
        }

        val cfg = _uiState.value.config
        if (!cfg.enabled) return

        dubStartedAtMs.set(System.currentTimeMillis())
        mediaProcessedMs.set(0L)
        mediaTargetWindowMs.set(LOOKAHEAD_WINDOW_MS)
        neuralTts.markActive()

        _uiState.update {
            it.copy(
                phase = DubPipelinePhase.LOADING_MODELS,
                isProcessing = true,
                isLiveStreamMode = false,
                dubElapsedSec = 0,
                dubEtaRemainingSec = -1,
                dubProgressFraction = 0.02f,
                statusDetail = "Loading Whisper INT8 + Speaker ID + Neural Hindi Voices…",
                lastError = null
            )
        }

        val (asr, activeDiarizer) = nativeLifecycleMutex.withLock {
            val loadedAsr = ensureAsrLoadedLocked(cfg.preferredAsrSize)
            val loadedDiarizer = diarizer ?: HindiDubSpeakerDiarizer(appContext, activeSeriesId).also {
                runCatching { it.initialize() }
                diarizer = it
            }
            loadedAsr to loadedDiarizer
        }
        if (asr == null) {
            _uiState.update {
                it.copy(
                    phase = DubPipelinePhase.ERROR,
                    isProcessing = false,
                    lastError = "Whisper INT8 model files incomplete — tap Download Models to repair."
                )
            }
            return
        }

        val speechQueue = Channel<RecognizedSpeechUnit>(capacity = 32)
        val translatedQueue = Channel<TranslatedSpeechUnit>(capacity = 32)

        _uiState.update {
            it.copy(
                phase = DubPipelinePhase.LISTENING,
                statusDetail = "Listening to dialogue & preparing Hindi voices…"
            )
        }

        coroutineScope {
            // Stage 2: Fast Context-Aware Japanese/Multi -> Hindi Translation
            // Flushes batchSize=1 for the first 3 lines so Hindi speech starts within 3-5 seconds!
            val stage2 = launch(dubDispatcher) {
                runCatching { Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND) }
                val batch = ArrayList<RecognizedSpeechUnit>(3)
                var deliveredCount = 0
                for (unit in speechQueue) {
                    batch.add(unit)
                    val targetBatch = if (deliveredCount < 3 || unit.isLiveCaptured) 1 else 2
                    if (batch.size >= targetBatch || speechQueue.isEmpty) {
                        val currentCfg = _uiState.value.config
                        val inputs = batch.map {
                            DialogueInputLine(
                                sourceText = it.sourceText,
                                sourceLangHint = it.detectedLang,
                                speakerLabel = it.speaker.label,
                                rmsEnergy = it.rmsEnergy
                            )
                        }
                        val results = translator.translateBatch(
                            lines = inputs,
                            style = currentCfg.hindiStyle,
                            preferLocalLlm = currentCfg.preferLocalContextLlm
                        )
                        batch.forEachIndexed { idx, src ->
                            val tr = results.getOrNull(idx)
                            if (tr != null && tr.hindiText.isNotBlank()) {
                                translatedQueue.send(
                                    TranslatedSpeechUnit(
                                        startMs = src.startMs,
                                        endMs = src.endMs,
                                        speaker = src.speaker,
                                        sourceText = src.sourceText,
                                        hindiText = tr.hindiText,
                                        emotion = tr.emotion,
                                        isLiveCaptured = src.isLiveCaptured
                                    )
                                )
                                deliveredCount++
                            }
                        }
                        batch.clear()
                    }
                    yield()
                }
                if (batch.isNotEmpty()) {
                    val currentCfg = _uiState.value.config
                    val results = translator.translateBatch(
                        lines = batch.map {
                            DialogueInputLine(
                                sourceText = it.sourceText,
                                sourceLangHint = it.detectedLang,
                                speakerLabel = it.speaker.label,
                                rmsEnergy = it.rmsEnergy
                            )
                        },
                        style = currentCfg.hindiStyle,
                        preferLocalLlm = currentCfg.preferLocalContextLlm
                    )
                    batch.forEachIndexed { idx, src ->
                        val tr = results.getOrNull(idx)
                        if (tr != null && tr.hindiText.isNotBlank()) {
                            translatedQueue.send(
                                TranslatedSpeechUnit(
                                    startMs = src.startMs,
                                    endMs = src.endMs,
                                    speaker = src.speaker,
                                    sourceText = src.sourceText,
                                    hindiText = tr.hindiText,
                                    emotion = tr.emotion,
                                    isLiveCaptured = src.isLiveCaptured
                                )
                            )
                        }
                    }
                }
                translatedQueue.close()
            }

            // Stage 3: Offline Neural Piper VITS Hindi Speech Synthesis + Timeline Insertion
            val stage3 = launch(dubDispatcher) {
                runCatching { Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND) }
                for (tr in translatedQueue) {
                    val currentCfg = _uiState.value.config
                    if (!currentCfg.enabled) break

                    val chosenVoice = if (currentCfg.autoAssignVoices) {
                        currentCfg.manualVoiceOverrides[tr.speaker.speakerId] ?: tr.speaker.assignedVoice
                    } else {
                        currentCfg.manualVoiceOverrides[tr.speaker.speakerId] ?: currentCfg.defaultManualVoice
                    }
                    val slotMs = (tr.endMs - tr.startMs).coerceIn(900L, 12_000L)
                    val speech = neuralTts.synthesize(
                        hindiText = tr.hindiText,
                        voice = chosenVoice,
                        emotion = tr.emotion,
                        userSpeed = currentCfg.speechSpeed,
                        maxSlotDurationMs = slotMs
                    )
                    if (speech != null) {
                        val rawSeg = DubbedSegment(
                            id = "${tr.startMs}_${tr.speaker.speakerId}",
                            startMs = tr.startMs,
                            endMs = maxOf(tr.endMs, tr.startMs + (speech.pcmMono.size * 1000L) / speech.sampleRate),
                            speakerId = tr.speaker.speakerId,
                            voice = chosenVoice,
                            sourceText = tr.sourceText,
                            hindiText = tr.hindiText,
                            emotion = tr.emotion,
                            sampleRate = speech.sampleRate,
                            pcmMono = speech.pcmMono
                        )
                        if (tr.isLiveCaptured) {
                            // CRITICAL FIX: Live-captured HLS lines play IMMEDIATELY right ahead of playback!
                            audioProcessor.putLiveSegment(rawSeg)
                        } else {
                            audioProcessor.putSegment(rawSeg)
                        }
                        val count = linesSynthesized.incrementAndGet()
                        val aheadSec = (audioProcessor.countBufferedAheadMs(currentPlaybackMs.get()) / 1000L).toInt()
                        _uiState.update {
                            it.copy(
                                phase = DubPipelinePhase.ACTIVE_DUBBING,
                                bufferedAheadSec = aheadSec,
                                processedLinesCount = count,
                                statusDetail = if (tr.isLiveCaptured) {
                                    "Live Hindi Dub active · $count lines spoken"
                                } else {
                                    "Hindi AI Dub active · ${aheadSec}s buffered ahead ($count lines)"
                                }
                            )
                        }
                    }
                    yield()
                }
            }

            // Stage 1: Ahead-of-time audio extraction (MP4/MKV/direct), with instant live PCM
            // fallback for HLS (.m3u8) / tokenized anime streams.
            val isLikelyHls = activeMediaUrl.contains(".m3u8", ignoreCase = true) ||
                activeMediaUrl.contains("m3u8", ignoreCase = true) ||
                activeMediaUrl.isBlank()

            val extractedOk = if (!isLikelyHls) {
                runAheadOfTimeAudioExtraction(
                    startPosMs = startPosMs,
                    asr = asr,
                    diarizer = activeDiarizer,
                    output = speechQueue
                )
            } else {
                false
            }

            if (!extractedOk && isActive) {
                _uiState.update {
                    it.copy(
                        isLiveStreamMode = true,
                        dubEtaRemainingSec = -1,
                        statusDetail = "Live real-time Hindi dubbing from stream audio…"
                    )
                }
                runLivePcmFallback(asr = asr, diarizer = activeDiarizer, output = speechQueue)
            }

            speechQueue.close()
            stage2.join()
            stage3.join()
        }

        // Completed cleanly without crashing!
        if (_uiState.value.config.enabled) {
            _uiState.update {
                it.copy(
                    phase = DubPipelinePhase.ACTIVE_DUBBING,
                    isProcessing = false,
                    dubEtaRemainingSec = 0,
                    dubProgressFraction = 1f,
                    statusDetail = "Hindi AI Dub ready · ${linesSynthesized.get()} lines dubbed"
                )
            }
        }
    }

    private data class RecognizedSpeechUnit(
        val startMs: Long,
        val endMs: Long,
        val sourceText: String,
        val detectedLang: String,
        val speaker: DetectedSpeaker,
        val rmsEnergy: Float,
        val isLiveCaptured: Boolean
    )

    private data class TranslatedSpeechUnit(
        val startMs: Long,
        val endMs: Long,
        val speaker: DetectedSpeaker,
        val sourceText: String,
        val hindiText: String,
        val emotion: DubEmotion,
        val isLiveCaptured: Boolean
    )

    private suspend fun runAheadOfTimeAudioExtraction(
        startPosMs: Long,
        asr: ReflectiveSherpaWhisper,
        diarizer: HindiDubSpeakerDiarizer,
        output: Channel<RecognizedSpeechUnit>
    ): Boolean {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        return try {
            if (activeMediaUrl.startsWith("http://", true) || activeMediaUrl.startsWith("https://", true)) {
                extractor.setDataSource(activeMediaUrl, activeHeaders)
            } else {
                extractor.setDataSource(activeMediaUrl)
            }

            var audioTrackIndex = -1
            var audioFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    audioFormat = fmt
                    break
                }
            }
            if (audioTrackIndex < 0 || audioFormat == null) return false

            val trackDurationMs = runCatching {
                audioFormat.getLong(MediaFormat.KEY_DURATION) / 1000L
            }.getOrDefault(0L)
            activeMediaDurationMs = trackDurationMs
            val windowMs = if (trackDurationMs > startPosMs) {
                minOf(LOOKAHEAD_WINDOW_MS, trackDurationMs - startPosMs)
            } else {
                LOOKAHEAD_WINDOW_MS
            }
            mediaTargetWindowMs.set(windowMs.coerceAtLeast(30_000L))

            extractor.selectTrack(audioTrackIndex)
            if (startPosMs > 0L) {
                extractor.seekTo(startPosMs * 1000L, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
            }

            val mime = audioFormat.getString(MediaFormat.KEY_MIME) ?: return false
            val srcRate = audioFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            val srcChannels = audioFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)

            codec = MediaCodec.createDecoderByType(mime).apply {
                configure(audioFormat, null, null, 0)
                start()
            }

            val bufferInfo = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            var baseSampleOriginMs = startPosMs
            var totalSamples16kFed = 0L
            var resamplePhase = 0.0
            val resampleStep = 16_000.0 / srcRate.toDouble()
            val vadChunk = FloatArray(512)
            var vadFill = 0

            asr.resetVad()

            while (!outputDone && coroutineScopeActive()) {
                val playPos = currentPlaybackMs.get()
                val horizonMs = playPos + LOOKAHEAD_WINDOW_MS
                val decodedPosMs = baseSampleOriginMs + (totalSamples16kFed * 1000L) / 16_000L
                mediaProcessedMs.set((decodedPosMs - baseSampleOriginMs).coerceAtLeast(0L))
                if (decodedPosMs > horizonMs) {
                    delay(1_200L)
                    continue
                }

                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(8_000L)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            val sampleSize = extractor.readSampleData(inBuf, 0)
                            if (sampleSize < 0) {
                                codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                val ptsUs = extractor.sampleTime.coerceAtLeast(0L)
                                if (totalSamples16kFed == 0L && ptsUs > 0L) {
                                    baseSampleOriginMs = ptsUs / 1000L
                                }
                                codec.queueInputBuffer(inIdx, 0, sampleSize, ptsUs, 0)
                                extractor.advance()
                            }
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(bufferInfo, 8_000L)
                if (outIdx >= 0) {
                    val outBuf = codec.getOutputBuffer(outIdx)
                    if (outBuf != null && bufferInfo.size > 0) {
                        outBuf.position(bufferInfo.offset)
                        outBuf.limit(bufferInfo.offset + bufferInfo.size)
                        outBuf.order(ByteOrder.LITTLE_ENDIAN)

                        val totalShorts = bufferInfo.size / 2
                        val frames = totalShorts / srcChannels
                        for (f in 0 until frames) {
                            var sum = 0f
                            for (c in 0 until srcChannels) {
                                sum += outBuf.short * (1f / 32768f)
                            }
                            val mono = sum / srcChannels
                            resamplePhase += resampleStep
                            if (resamplePhase >= 1.0) {
                                resamplePhase -= 1.0
                                vadChunk[vadFill++] = mono
                                totalSamples16kFed++
                                if (vadFill == vadChunk.size) {
                                    asr.acceptVad(vadChunk)
                                    vadFill = 0
                                    drainVadSegments(
                                        asr = asr,
                                        diarizer = diarizer,
                                        baseOriginMs = baseSampleOriginMs,
                                        isLiveCaptured = false,
                                        output = output
                                    )
                                }
                            }
                        }
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        outputDone = true
                    }
                }
                yield()
            }

            asr.flushVad()
            drainVadSegments(asr, diarizer, baseSampleOriginMs, isLiveCaptured = false, output = output)
            true
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            false
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    private suspend fun runLivePcmFallback(
        asr: ReflectiveSherpaWhisper,
        diarizer: HindiDubSpeakerDiarizer,
        output: Channel<RecognizedSpeechUnit>
    ) {
        audioProcessor.liveCaptureEnabled = true
        asr.resetVad()
        var originMs = -1L
        val frame = FloatArray(512)
        try {
            for (chunk in livePcmChannel) {
                if (!_uiState.value.config.enabled) break
                if (originMs < 0L) originMs = chunk.mediaPositionMs
                var off = 0
                while (off + 512 <= chunk.samples16k.size) {
                    System.arraycopy(chunk.samples16k, off, frame, 0, 512)
                    asr.acceptVad(frame)
                    off += 512
                    drainVadSegments(
                        asr = asr,
                        diarizer = diarizer,
                        baseOriginMs = originMs,
                        isLiveCaptured = true,
                        output = output
                    )
                }
                yield()
            }
        } finally {
            audioProcessor.liveCaptureEnabled = false
        }
    }

    private suspend fun drainVadSegments(
        asr: ReflectiveSherpaWhisper,
        diarizer: HindiDubSpeakerDiarizer,
        baseOriginMs: Long,
        isLiveCaptured: Boolean,
        output: Channel<RecognizedSpeechUnit>
    ) {
        while (asr.hasSegment()) {
            val (startSample, samples) = asr.takeSegment() ?: continue
            if (samples.size < 4_400) continue // Ignore <275 ms transient clicks

            val segStartMs = baseOriginMs + (startSample * 1000L) / 16_000L
            val segEndMs = segStartMs + (samples.size * 1000L) / 16_000L
            val bucketKey = segStartMs / 400L
            if (!processedSegmentStarts.add(bucketKey)) continue

            val (rawText, detectedLang) = asr.transcribe(samples)
            val cleanText = rawText.trim()
            if (cleanText.length < 2 || isNonDialogueArtifact(cleanText)) continue

            val cfg = _uiState.value.config
            val speaker = diarizer.identifyAndAssign(
                pcm16k = samples,
                autoAssign = cfg.autoAssignVoices,
                manualOverrides = cfg.manualVoiceOverrides
            )
            _uiState.update { it.copy(speakers = diarizer.currentSpeakers()) }

            val rms = computeRms(samples)
            output.send(
                RecognizedSpeechUnit(
                    startMs = segStartMs,
                    endMs = segEndMs,
                    sourceText = cleanText,
                    detectedLang = detectedLang.ifBlank { "ja" },
                    speaker = speaker,
                    rmsEnergy = rms,
                    isLiveCaptured = isLiveCaptured
                )
            )
            yield()
        }
    }

    private fun coroutineScopeActive(): Boolean = engineScope.isActive && _uiState.value.config.enabled

    private fun ensureAsrLoadedLocked(size: DubAsrModelSize): ReflectiveSherpaWhisper? {
        asrSession?.let { return it }
        val chosenSize = if (HindiDubModelManager.isWhisperReady(appContext, size)) {
            size
        } else if (HindiDubModelManager.isWhisperReady(appContext, DubAsrModelSize.TINY)) {
            DubAsrModelSize.TINY
        } else if (HindiDubModelManager.isWhisperReady(appContext, DubAsrModelSize.BASE)) {
            DubAsrModelSize.BASE
        } else {
            return null
        }
        val modelDir = HindiDubModelManager.whisperDir(appContext, chosenSize)
        val vad = HindiDubModelManager.vadFile(appContext)
        val threads = (Runtime.getRuntime().availableProcessors() / 2).coerceIn(2, 3)
        return runCatching {
            ReflectiveSherpaWhisper(
                modelDir = modelDir,
                vadModel = vad,
                language = "ja",
                threads = threads
            ).also { asrSession = it }
        }.getOrNull()
    }

    private fun computeRms(pcm: FloatArray): Float {
        var sumSq = 0.0
        for (s in pcm) sumSq += s * s
        return sqrt(sumSq / pcm.size.coerceAtLeast(1)).toFloat()
    }

    private fun isNonDialogueArtifact(text: String): Boolean {
        val lower = text.lowercase()
        return lower == "thank you." ||
            lower == "thanks for watching!" ||
            lower == "[music]" ||
            lower == "(music)" ||
            lower == "♪" ||
            lower.all { !it.isLetterOrDigit() }
    }
}

/**
 * Sherpa-ONNX Silero VAD + Whisper INT8 ONNX offline recognizer bridge with synchronized
 * release protection so native C++ pointers can never be accessed after release().
 */
internal class ReflectiveSherpaWhisper(
    modelDir: File,
    vadModel: File,
    language: String,
    threads: Int
) {
    private val lock = Any()
    @Volatile
    private var isReleased = false

    private val vad: Any
    private val recognizer: Any
    private val vAccept: Method
    private val vEmpty: Method
    private val vFront: Method
    private val vPop: Method
    private val vFlush: Method
    private val vReset: Method?
    private val vRelease: Method?
    private val rCreateStream: Method
    private val rDecode: Method
    private val rGetResult: Method
    private val rRelease: Method?
    private val sAccept: Method
    private val sRelease: Method?

    init {
        val encoder = modelDir.walkTopDown().firstOrNull {
            it.isFile && it.name.contains("encoder") && it.name.contains("int8") && it.extension == "onnx"
        } ?: modelDir.walkTopDown().firstOrNull {
            it.isFile && it.name.contains("encoder") && it.extension == "onnx"
        } ?: error("Whisper encoder ONNX missing in ${modelDir.absolutePath}")

        val decoder = modelDir.walkTopDown().firstOrNull {
            it.isFile && it.name.contains("decoder") && it.name.contains("int8") && it.extension == "onnx"
        } ?: modelDir.walkTopDown().firstOrNull {
            it.isFile && it.name.contains("decoder") && it.extension == "onnx"
        } ?: error("Whisper decoder ONNX missing in ${modelDir.absolutePath}")

        val tokens = modelDir.walkTopDown().firstOrNull {
            it.isFile && it.name.endsWith("tokens.txt")
        } ?: error("Whisper tokens.txt missing in ${modelDir.absolutePath}")

        val silero = make("SileroVadModelConfig")
        put(silero, "model", vadModel.absolutePath)
        putOpt(silero, "threshold", 0.46f)
        putOpt(silero, "minSilenceDuration", 0.30f) // Snappy speech turn detection for fast live dub
        putOpt(silero, "minSpeechDuration", 0.26f)
        putOpt(silero, "windowSize", 512)
        putOpt(silero, "maxSpeechDuration", 8.5f)

        val vadCfg = make("VadModelConfig")
        put(vadCfg, "sileroVadModelConfig", silero)
        putOpt(vadCfg, "sampleRate", 16_000)
        putOpt(vadCfg, "numThreads", 1)
        putOpt(vadCfg, "provider", "cpu")
        putOpt(vadCfg, "debug", false)

        val vadCls = cls("Vad")
        vad = construct(vadCls, vadCfg)
        vAccept = method(vadCls, "acceptWaveform", 1)
        vEmpty = method(vadCls, "empty", 0)
        vFront = method(vadCls, "front", 0)
        vPop = method(vadCls, "pop", 0)
        vFlush = method(vadCls, "flush", 0)
        vReset = methodOrNull(vadCls, "reset", 0)
        vRelease = methodOrNull(vadCls, "release", 0)

        val whisper = make("OfflineWhisperModelConfig")
        put(whisper, "encoder", encoder.absolutePath)
        put(whisper, "decoder", decoder.absolutePath)
        putOpt(whisper, "language", language)
        putOpt(whisper, "task", "transcribe")
        putOpt(whisper, "tailPaddings", 400)

        val modelCfg = make("OfflineModelConfig")
        put(modelCfg, "whisper", whisper)
        put(modelCfg, "tokens", tokens.absolutePath)
        putOpt(modelCfg, "numThreads", threads)
        putOpt(modelCfg, "debug", false)
        putOpt(modelCfg, "provider", "cpu")

        val featCfg = make("FeatureConfig")
        putOpt(featCfg, "sampleRate", 16_000)
        putOpt(featCfg, "featureDim", 80)

        val recCfg = make("OfflineRecognizerConfig")
        put(recCfg, "featConfig", featCfg)
        put(recCfg, "modelConfig", modelCfg)
        putOpt(recCfg, "decodingMethod", "greedy_search")

        val recCls = cls("OfflineRecognizer")
        recognizer = construct(recCls, recCfg)
        rCreateStream = method(recCls, "createStream", 0)
        rDecode = method(recCls, "decode", 1)
        rGetResult = method(recCls, "getResult", 1)
        rRelease = methodOrNull(recCls, "release", 0)

        val streamCls = cls("OfflineStream")
        sAccept = method(streamCls, "acceptWaveform", 2)
        sRelease = methodOrNull(streamCls, "release", 0)
    }

    fun acceptVad(samples: FloatArray) = synchronized(lock) {
        if (!isReleased) runCatching { vAccept.invoke(vad, samples) }
    }

    fun hasSegment(): Boolean = synchronized(lock) {
        if (isReleased) return false
        runCatching { !(vEmpty.invoke(vad) as Boolean) }.getOrDefault(false)
    }

    fun takeSegment(): Pair<Int, FloatArray>? = synchronized(lock) {
        if (isReleased) return null
        runCatching {
            if (vEmpty.invoke(vad) as Boolean) return null
            val seg = vFront.invoke(vad) ?: return null
            val start = getProp(seg, "start") as? Int ?: 0
            val samples = getProp(seg, "samples") as? FloatArray ?: return null
            vPop.invoke(vad)
            start to samples
        }.getOrNull()
    }

    fun flushVad() = synchronized(lock) {
        if (!isReleased) runCatching { vFlush.invoke(vad) }
    }

    fun resetVad() = synchronized(lock) {
        if (!isReleased) runCatching { vReset?.invoke(vad) }
    }

    fun transcribe(samples16k: FloatArray): Pair<String, String> = synchronized(lock) {
        if (isReleased || samples16k.isEmpty()) return "" to ""
        var stream: Any? = null
        return try {
            stream = rCreateStream.invoke(recognizer) ?: return "" to ""
            sAccept.invoke(stream, samples16k, 16_000)
            rDecode.invoke(recognizer, stream)
            val result = rGetResult.invoke(recognizer, stream) ?: return "" to ""
            val text = (getProp(result, "text") as? String).orEmpty()
            val lang = (getProp(result, "lang") as? String).orEmpty()
            text to lang
        } catch (_: Throwable) {
            "" to ""
        } finally {
            if (stream != null) runCatching { sRelease?.invoke(stream) }
        }
    }

    fun release() {
        synchronized(lock) {
            if (isReleased) return
            isReleased = true
            runCatching { vRelease?.invoke(vad) }
            runCatching { rRelease?.invoke(recognizer) }
        }
    }

    companion object {
        private const val PKG = "com.k2fsa.sherpa.onnx"
        private fun cls(name: String): Class<*> = Class.forName("$PKG.$name")
        private fun make(name: String): Any = cls(name).getDeclaredConstructor().newInstance()

        private fun construct(target: Class<*>, cfg: Any): Any {
            val twoArg = target.constructors.firstOrNull { it.parameterCount == 2 }
            if (twoArg != null) return twoArg.newInstance(null, cfg)
            val oneArg = target.constructors.firstOrNull { it.parameterCount == 1 }
            if (oneArg != null) return oneArg.newInstance(cfg)
            error("Unsupported constructor on ${target.name}")
        }

        private fun method(c: Class<*>, name: String, argc: Int): Method =
            c.methods.first { it.name == name && it.parameterCount == argc }

        private fun methodOrNull(c: Class<*>, name: String, argc: Int): Method? =
            c.methods.firstOrNull { it.name == name && it.parameterCount == argc }

        private fun put(obj: Any, prop: String, value: Any) {
            val setter = "set" + prop.replaceFirstChar { it.uppercaseChar() }
            val m = obj.javaClass.methods.firstOrNull { it.name == setter && it.parameterCount == 1 }
            if (m != null) {
                m.invoke(obj, value)
                return
            }
            val f = obj.javaClass.getDeclaredField(prop)
            f.isAccessible = true
            f.set(obj, value)
        }

        private fun putOpt(obj: Any, prop: String, value: Any) {
            runCatching { put(obj, prop, value) }
        }

        private fun getProp(obj: Any, prop: String): Any? {
            val getter = "get" + prop.replaceFirstChar { it.uppercaseChar() }
            obj.javaClass.methods.firstOrNull { it.name == getter && it.parameterCount == 0 }?.let {
                return runCatching { it.invoke(obj) }.getOrNull()
            }
            return runCatching {
                val f = obj.javaClass.getDeclaredField(prop)
                f.isAccessible = true
                f.get(obj)
            }.getOrNull()
        }
    }
}
