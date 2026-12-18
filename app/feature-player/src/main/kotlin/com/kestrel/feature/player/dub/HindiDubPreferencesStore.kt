// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.player.dub

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

/**
 * Lightweight SharedPreferences store shared between Kestrel Settings and the live Player
 * so Hindi AI Dubbing preferences (language style, volumes, speed, voice assignments,
 * and series-scoped character voice memory) stay synchronized instantaneously.
 */
object HindiDubPreferencesStore {

    private const val PREF_NAME = "kestrel_hindi_ai_dub_prefs"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_AUDIO_MODE = "audio_mode"
    private const val KEY_HINDI_STYLE = "hindi_style"
    private const val KEY_AUTO_ASSIGN = "auto_assign_voices"
    private const val KEY_SPEECH_SPEED = "speech_speed"
    private const val KEY_ORIG_DIALOGUE_VOL = "original_dialogue_volume"
    private const val KEY_HINDI_VOICE_VOL = "hindi_voice_volume"
    private const val KEY_PRESERVE_BGM = "preserve_bgm"
    private const val KEY_PREFER_LLM = "prefer_local_llm"
    private const val KEY_ASR_SIZE = "asr_model_size"
    private const val KEY_SERIES_VOICES_PREFIX = "series_voices_"

    private val _config = MutableStateFlow(HindiDubConfig())
    val config: StateFlow<HindiDubConfig> = _config.asStateFlow()

    @Volatile
    private var initialized = false

    fun ensureLoaded(context: Context): HindiDubConfig {
        if (!initialized) {
            synchronized(this) {
                if (!initialized) {
                    _config.value = readFromDisk(context.applicationContext)
                    initialized = true
                }
            }
        }
        return _config.value
    }

    fun update(context: Context, transform: (HindiDubConfig) -> HindiDubConfig): HindiDubConfig {
        val current = ensureLoaded(context)
        val updated = transform(current)
        val clamped = updated.copy(
            speechSpeed = updated.speechSpeed.coerceIn(0.75f, 1.35f),
            originalDialogueVolume = updated.originalDialogueVolume.coerceIn(0f, 1f),
            hindiVoiceVolume = updated.hindiVoiceVolume.coerceIn(0f, 1.5f)
        )
        _config.value = clamped
        writeToDisk(context.applicationContext, clamped)
        return clamped
    }

    fun saveSeriesSpeakerVoices(
        context: Context,
        seriesKey: String,
        speakerToVoice: Map<String, HindiDubVoice>
    ) {
        if (seriesKey.isBlank()) return
        val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val json = JSONObject()
        speakerToVoice.forEach { (speakerId, voice) ->
            json.put(speakerId, voice.voiceId)
        }
        prefs.edit().putString(KEY_SERIES_VOICES_PREFIX + sanitizeKey(seriesKey), json.toString()).apply()
    }

    fun loadSeriesSpeakerVoices(context: Context, seriesKey: String): Map<String, HindiDubVoice> {
        if (seriesKey.isBlank()) return emptyMap()
        val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_SERIES_VOICES_PREFIX + sanitizeKey(seriesKey), null)
            ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val result = linkedMapOf<String, HindiDubVoice>()
            val iter = obj.keys()
            while (iter.hasNext()) {
                val key = iter.next()
                val voice = HindiDubVoice.fromId(obj.optString(key))
                if (voice != null) result[key] = voice
            }
            result
        }.getOrDefault(emptyMap())
    }

    private fun readFromDisk(context: Context): HindiDubConfig {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val audioMode = runCatching {
            DubAudioMode.valueOf(prefs.getString(KEY_AUDIO_MODE, DubAudioMode.HINDI_AI_DUB.name)!!)
        }.getOrDefault(DubAudioMode.HINDI_AI_DUB)
        val style = runCatching {
            HindiLanguageStyle.valueOf(
                prefs.getString(KEY_HINDI_STYLE, HindiLanguageStyle.CONVERSATIONAL.name)!!
            )
        }.getOrDefault(HindiLanguageStyle.CONVERSATIONAL)
        val asr = runCatching {
            DubAsrModelSize.valueOf(prefs.getString(KEY_ASR_SIZE, DubAsrModelSize.TINY.name)!!)
        }.getOrDefault(DubAsrModelSize.TINY)
        return HindiDubConfig(
            enabled = prefs.getBoolean(KEY_ENABLED, false),
            audioMode = audioMode,
            hindiStyle = style,
            autoAssignVoices = prefs.getBoolean(KEY_AUTO_ASSIGN, true),
            speechSpeed = prefs.getFloat(KEY_SPEECH_SPEED, 1.0f).coerceIn(0.75f, 1.35f),
            originalDialogueVolume = prefs.getFloat(KEY_ORIG_DIALOGUE_VOL, 0.14f).coerceIn(0f, 1f),
            hindiVoiceVolume = prefs.getFloat(KEY_HINDI_VOICE_VOL, 1.0f).coerceIn(0f, 1.5f),
            preserveBackgroundMusic = prefs.getBoolean(KEY_PRESERVE_BGM, true),
            preferLocalContextLlm = prefs.getBoolean(KEY_PREFER_LLM, true),
            preferredAsrSize = asr
        )
    }

    private fun writeToDisk(context: Context, cfg: HindiDubConfig) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_ENABLED, cfg.enabled)
            .putString(KEY_AUDIO_MODE, cfg.audioMode.name)
            .putString(KEY_HINDI_STYLE, cfg.hindiStyle.name)
            .putBoolean(KEY_AUTO_ASSIGN, cfg.autoAssignVoices)
            .putFloat(KEY_SPEECH_SPEED, cfg.speechSpeed)
            .putFloat(KEY_ORIG_DIALOGUE_VOL, cfg.originalDialogueVolume)
            .putFloat(KEY_HINDI_VOICE_VOL, cfg.hindiVoiceVolume)
            .putBoolean(KEY_PRESERVE_BGM, cfg.preserveBackgroundMusic)
            .putBoolean(KEY_PREFER_LLM, cfg.preferLocalContextLlm)
            .putString(KEY_ASR_SIZE, cfg.preferredAsrSize.name)
            .apply()
    }

    private fun sanitizeKey(raw: String): String =
        raw.lowercase().replace(Regex("[^a-z0-9]+"), "_").take(64)
}
