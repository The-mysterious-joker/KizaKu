// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.player.dub

import androidx.compose.runtime.Immutable

/**
 * Six distinct, realistic offline Hindi neural voices powered by local Piper VITS ONNX models
 * combined with speaker-specific vocal-tract formant, pitch, and prosody sculpting.
 */
enum class HindiDubVoice(
    val voiceId: String,
    val displayName: String,
    val roleSummary: String,
    val basePiperPack: String,
    val pitchSemitones: Float,
    val baseSpeed: Float,
    val warmthGainDb: Float,
    val brillianceGainDb: Float,
    val genderTag: String
) {
    VOICE_1_FEMALE_NATURAL(
        voiceId = "voice_1",
        displayName = "Voice 1 · Ananya (Female)",
        roleSummary = "Natural & realistic female voice",
        basePiperPack = "vits-piper-hi_IN-priyamvada-medium",
        pitchSemitones = 0.0f,
        baseSpeed = 1.00f,
        warmthGainDb = 0.6f,
        brillianceGainDb = 0.5f,
        genderTag = "FEMALE"
    ),
    VOICE_2_FEMALE_EXPRESSIVE(
        voiceId = "voice_2",
        displayName = "Voice 2 · Kavya (Female)",
        roleSummary = "Bright, expressive & energetic tone",
        basePiperPack = "vits-piper-hi_IN-priyamvada-medium",
        pitchSemitones = 1.85f,
        baseSpeed = 1.06f,
        warmthGainDb = -0.8f,
        brillianceGainDb = 2.4f,
        genderTag = "FEMALE"
    ),
    VOICE_3_MALE_NATURAL(
        voiceId = "voice_3",
        displayName = "Voice 3 · Rohan (Male)",
        roleSummary = "Natural & balanced male voice",
        basePiperPack = "vits-piper-hi_IN-rohan-medium",
        pitchSemitones = 0.0f,
        baseSpeed = 1.00f,
        warmthGainDb = 0.8f,
        brillianceGainDb = 0.4f,
        genderTag = "MALE"
    ),
    VOICE_4_MALE_DEEP(
        voiceId = "voice_4",
        displayName = "Voice 4 · Vikram (Male)",
        roleSummary = "Deep, bold & authoritative male tone",
        basePiperPack = "vits-piper-hi_IN-pratham-medium",
        pitchSemitones = -2.10f,
        baseSpeed = 0.96f,
        warmthGainDb = 2.8f,
        brillianceGainDb = -0.7f,
        genderTag = "MALE"
    ),
    VOICE_5_CHILD(
        voiceId = "voice_5",
        displayName = "Voice 5 · Aarav (Child)",
        roleSummary = "Natural childlike & playful voice",
        basePiperPack = "vits-piper-hi_IN-priyamvada-medium",
        pitchSemitones = 4.35f,
        baseSpeed = 1.10f,
        warmthGainDb = -1.6f,
        brillianceGainDb = 3.2f,
        genderTag = "CHILD"
    ),
    VOICE_6_ELDERLY(
        voiceId = "voice_6",
        displayName = "Voice 6 · Guruji (Old Man)",
        roleSummary = "Mature, gravelly elderly voice",
        basePiperPack = "vits-piper-hi_IN-pratham-medium",
        pitchSemitones = -3.85f,
        baseSpeed = 0.87f,
        warmthGainDb = 3.8f,
        brillianceGainDb = -2.4f,
        genderTag = "ELDERLY"
    );

    /** Short role text shown under the voice name in the Dub control sheet. */
    val roleLabel: String
        get() = roleSummary

    companion object {
        fun fromId(id: String?): HindiDubVoice =
            entries.firstOrNull { it.voiceId == id || it.name == id } ?: VOICE_1_FEMALE_NATURAL
    }
}

enum class HindiLanguageStyle(
    val displayName: String,
    val nativeLabel: String,
    val description: String
) {
    SHUDDH(
        "Shuddh Hindi",
        "शुद्ध हिंदी",
        "Formal, clean & grammatically pure Hindi"
    ),
    CONVERSATIONAL(
        "Normal Hindi",
        "बोलचाल",
        "Natural everyday Hinglish & anime dialogue flow"
    );

    val subtitle: String
        get() = description
}

enum class DubAudioMode(val displayName: String) {
    ORIGINAL("Original Audio"),
    HINDI_AI_DUB("Hindi AI Dub");

    val label: String
        get() = displayName
}

enum class DubAsrModelSize(val id: String, val displayName: String, val approxMb: Int) {
    TINY("whisper-tiny", "Whisper Tiny INT8 (Fastest)", 44),
    BASE("whisper-base", "Whisper Base INT8 (Higher Accuracy)", 108)
}

enum class DubEmotion {
    NEUTRAL,
    EXCITED,
    ANGRY,
    SAD,
    WHISPER,
    QUESTION,
    SURPRISED,
    FEARFUL
}

enum class DubPipelinePhase(val label: String) {
    IDLE("Ready"),
    DOWNLOADING_MODELS("Downloading Offline Models"),
    LOADING_MODELS("Loading Offline AI Engines"),
    LISTENING("Listening & Recognizing Speech"),
    TRANSLATING("Translating Context to Hindi"),
    SYNTHESIZING("Generating Neural Hindi Speech"),
    ACTIVE_DUBBING("Hindi AI Dub Active"),
    ERROR("Setup Needed")
}

enum class DubModelPackId(
    val title: String,
    val description: String,
    val approxSizeMb: Int,
    val required: Boolean
) {
    ASR_WHISPER_TINY(
        title = "Whisper Tiny + Silero VAD",
        description = "Offline multilingual Japanese/English speech recognition & voice activity detector",
        approxSizeMb = 44,
        required = true
    ),
    ASR_WHISPER_BASE(
        title = "Whisper Base INT8 (Optional)",
        description = "Higher-accuracy Japanese anime dialogue recognition for fast conversations",
        approxSizeMb = 108,
        required = false
    ),
    SPEAKER_DIARIZER(
        title = "3D-Speaker Voice ID",
        description = "Offline neural speaker embeddings for automatic character voice assignment",
        approxSizeMb = 26,
        required = true
    ),
    HINDI_NEURAL_VOICES(
        title = "6 Realistic Hindi Neural Voices",
        description = "Fast offline Piper VITS Hindi neural models powering all 6 distinct character voices",
        approxSizeMb = 128,
        required = true
    ),
    TRANSLATOR_MLKIT(
        title = "Offline Japanese/English → Hindi Pack",
        description = "Ultra-fast offline neural translator + anime context & style engine",
        approxSizeMb = 62,
        required = true
    ),
    TRANSLATOR_GEMMA3_LLM(
        title = "Gemma 3 1B Context Translator (Optional)",
        description = "Deep offline dialogue-context LLM (heavier RAM & slower; optional)",
        approxSizeMb = 806,
        required = false
    );

    val requiredForOffline: Boolean
        get() = required

    val subtitle: String
        get() = description

    val approxMb: Int
        get() = approxSizeMb
}

@Immutable
data class DubModelPackState(
    val id: DubModelPackId,
    val installed: Boolean = false,
    val downloading: Boolean = false,
    val progress: Float = 0f,
    val sizeMb: Long = 0L,
    val statusNote: String = ""
)

@Immutable
data class DubModelInventory(
    val packs: List<DubModelPackState> = DubModelPackId.entries.map { DubModelPackState(it) },
    val totalStorageMb: Long = 0L,
    val isOfflineReady: Boolean = false,
    val hasContextLlm: Boolean = false,
    val lastError: String? = null
) {
    fun pack(id: DubModelPackId): DubModelPackState =
        packs.firstOrNull { it.id == id } ?: DubModelPackState(id)
}

/** Real character gender / age class detected from the original voice (pitch + brightness). */
enum class SpeakerGenderAge(val label: String) {
    UNKNOWN("Unknown"),
    FEMALE("Female"),
    MALE("Male"),
    CHILD("Child"),
    ELDERLY_MALE("Old Man")
}

@Immutable
data class DetectedSpeaker(
    val speakerId: String,
    val label: String,
    val genderAge: SpeakerGenderAge = SpeakerGenderAge.UNKNOWN,
    val medianPitchHz: Float = 0f,
    val assignedVoice: HindiDubVoice,
    val isManualOverride: Boolean = false,
    val utteranceCount: Int = 1
)

/**
 * A synthesized, lip-synced Hindi dialogue segment placed on the video timeline.
 */
data class DubbedSegment(
    val id: String,
    val startMs: Long,
    val endMs: Long,
    val speakerId: String,
    val voice: HindiDubVoice,
    val sourceText: String,
    val hindiText: String,
    val emotion: DubEmotion,
    val sampleRate: Int,
    val pcmMono: FloatArray
) {
    val durationMs: Long
        get() = if (sampleRate > 0) (pcmMono.size * 1000L) / sampleRate else 0L
}

@Immutable
data class HindiDubConfig(
    val enabled: Boolean = false,
    val audioMode: DubAudioMode = DubAudioMode.HINDI_AI_DUB,
    val hindiStyle: HindiLanguageStyle = HindiLanguageStyle.CONVERSATIONAL,
    val autoAssignVoices: Boolean = true,
    val defaultManualVoice: HindiDubVoice = HindiDubVoice.VOICE_1_FEMALE_NATURAL,
    val speechSpeed: Float = 1.0f,
    val originalDialogueVolume: Float = 0.14f,
    val hindiVoiceVolume: Float = 1.15f,
    val preserveBackgroundMusic: Boolean = true,
    val preferredAsrSize: DubAsrModelSize = DubAsrModelSize.TINY,
    /**
     * Disabled by default to keep memory usage safe (<300 MB) and dubbing speed fast (<1 min per
     * 5-minute block) on all phones. Users on high-RAM flagships can opt in if Gemma 3 is installed.
     */
    val preferLocalContextLlm: Boolean = false,
    val manualVoiceOverrides: Map<String, HindiDubVoice> = emptyMap()
)

@Immutable
data class DubEngineUiState(
    val config: HindiDubConfig = HindiDubConfig(),
    val phase: DubPipelinePhase = DubPipelinePhase.IDLE,
    val statusDetail: String = "Offline Hindi AI Dubbing ready",
    val offlineReady: Boolean = false,
    val isProcessing: Boolean = false,
    val isLiveStreamMode: Boolean = false,
    val bufferedAheadSec: Int = 0,
    val processedLinesCount: Int = 0,
    val dubElapsedSec: Int = 0,
    /** -1 when live streaming or estimating; >= 0 shows live countdown in seconds. */
    val dubEtaRemainingSec: Int = -1,
    val dubProgressFraction: Float = 0f,
    val activeLineHindi: String = "",
    val activeHindiCaption: String = "",
    val activeLineSource: String = "",
    val activeSpeakerLabel: String = "",
    val isPreviewingVoice: HindiDubVoice? = null,
    val speakers: List<DetectedSpeaker> = emptyList(),
    val inventory: DubModelInventory = DubModelInventory(),
    val lastError: String? = null
)
