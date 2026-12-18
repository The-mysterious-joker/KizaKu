// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.core.preferences

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Shared holder for the user's Personal TMDB API key & v4 Read Access Token configured in
 * Settings -> Integrations -> TMDB. Synchronized on boot and whenever Integrations updates TMDB.
 */
@Serializable
data class TmdbUserCredentials(
    val apiKey: String = "",
    val accessToken: String = "",
    val connectedLabel: String = ""
) {
    val hasPersonalKey: Boolean
        get() = apiKey.isNotBlank() || accessToken.isNotBlank()
}

object TmdbUserKeyStore {
    private const val PREFS_NAME = "kestrel_tmdb_user_key_prefs"
    private const val KEY_API_KEY = "personal_tmdb_api_key"
    private const val KEY_ACCESS_TOKEN = "personal_tmdb_access_token"
    private const val KEY_CONNECTED_LABEL = "personal_tmdb_label"

    @Volatile
    private var prefs: SharedPreferences? = null

    private val _credentials = MutableStateFlow(TmdbUserCredentials())
    val credentials: StateFlow<TmdbUserCredentials> = _credentials.asStateFlow()

    val current: TmdbUserCredentials
        get() = _credentials.value

    fun initialize(context: Context) {
        if (prefs != null) return
        synchronized(this) {
            if (prefs != null) return
            val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs = sp
            val apiKey = sp.getString(KEY_API_KEY, "").orEmpty().trim()
            val token = sp.getString(KEY_ACCESS_TOKEN, "").orEmpty().trim()
            val label = sp.getString(KEY_CONNECTED_LABEL, "").orEmpty().trim()
            if (apiKey.isNotEmpty() || token.isNotEmpty() || label.isNotEmpty()) {
                _credentials.value = TmdbUserCredentials(apiKey, token, label)
            }
        }
    }

    fun syncFromAccount(apiKey: String, accessToken: String, label: String = "") {
        val next = TmdbUserCredentials(
            apiKey = apiKey.trim(),
            accessToken = accessToken.trim(),
            connectedLabel = label.trim()
        )
        _credentials.value = next
        prefs?.edit()
            ?.putString(KEY_API_KEY, next.apiKey)
            ?.putString(KEY_ACCESS_TOKEN, next.accessToken)
            ?.putString(KEY_CONNECTED_LABEL, next.connectedLabel)
            ?.apply()
    }

    fun clear() {
        _credentials.value = TmdbUserCredentials()
        prefs?.edit()
            ?.remove(KEY_API_KEY)
            ?.remove(KEY_ACCESS_TOKEN)
            ?.remove(KEY_CONNECTED_LABEL)
            ?.apply()
    }
}

@Serializable
data class StudioEqualizerPrefs(
    val enabled: Boolean = true,
    val mode: String = "simple",
    val mids: Int = 2,
    val treble: Int = 8,
    val bass: Int = 2,
    val bandsDb: List<Float> = listOf(11.4f, 10.4f, 10.7f, 11.3f, 11.5f, 11.5f, 9.2f, 8.8f, 9.6f, 10.1f),
    val activePreset: String = "Signature",
    val autoEqProfile: String? = null,
    val progenitorReverbEnabled: Boolean = false,
    val reverbMix: Float = 0.25f,
    val spatial8dEnabled: Boolean = false,
    val spatial8dSpeed: Float = 0.45f,
    val spatial8dDepth: Float = 0.72f,
    val stereoWidenerEnabled: Boolean = false,
    val stereoWidenerAmount: Float = 0.4f
)

object MusicEqualizerPrefsStore {
    private const val PREFS_NAME = "kestrel_music_eq_prefs"
    private const val KEY_JSON = "studio_eq_json_v1"

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
    }

    @Volatile
    private var prefs: SharedPreferences? = null

    private val _state = MutableStateFlow(StudioEqualizerPrefs())
    val state: StateFlow<StudioEqualizerPrefs> = _state.asStateFlow()

    val current: StudioEqualizerPrefs
        get() = _state.value

    fun initialize(context: Context) {
        if (prefs != null) return
        synchronized(this) {
            if (prefs != null) return
            val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs = sp
            sp.getString(KEY_JSON, null)?.takeIf { it.isNotBlank() }?.let { raw ->
                runCatching { json.decodeFromString<StudioEqualizerPrefs>(raw) }
                    .getOrNull()
                    ?.let { _state.value = it }
            }
        }
    }

    fun update(next: StudioEqualizerPrefs) {
        _state.value = next
        runCatching { json.encodeToString(next) }.getOrNull()?.let { encoded ->
            prefs?.edit()?.putString(KEY_JSON, encoded)?.apply()
        }
    }
}

@Serializable
data class MetadataSourcePref(
    val id: String,
    val title: String,
    val subtitle: String,
    val enabled: Boolean = true
)

@Serializable
data class ContentCatalogPrefs(
    val languageCode: String = "en",
    val languageDisplay: String = "English",
    val metadataSources: List<MetadataSourcePref> = listOf(
        MetadataSourcePref("anizip", "ani.zip", "Mappings + episode titles & thumbnails (Fast, reliable)"),
        MetadataSourcePref("kitsu", "Kitsu", "Anime & episode metadata via kitsu.io"),
        MetadataSourcePref("simkl", "Simkl", "Anime & TV episode data via simkl.com"),
        MetadataSourcePref("anilist", "AniList", "Streaming episode & airing schedule fallback"),
        MetadataSourcePref("tenrai", "Tenrai", "High-resolution banner & anime fallback")
    ),
    val unifiedLibrary: Boolean = false,
    val hideAdultContent: Boolean = false,
    val showCommunityRecommendations: Boolean = true,
    val hideNsfwRecommendations: Boolean = true,
    val filterByLibraryStatus: Boolean = true,
    val anilistHomeCards: Set<String> = setOf("Recommended Animes", "Recommended Mangas"),
    val malHomeCards: Set<String> = setOf("Continue Reading", "Recommended Animes", "Recommended Mangas"),
    val simklHomeCards: Set<String> = setOf("Continue Watching (Movies)", "Continue Watching (Shows)")
)

object ContentCatalogPrefsStore {
    private const val PREFS_NAME = "kestrel_content_catalog_prefs"
    private const val KEY_JSON = "content_catalog_json_v1"

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
    }

    @Volatile
    private var prefs: SharedPreferences? = null

    private val _state = MutableStateFlow(ContentCatalogPrefs())
    val state: StateFlow<ContentCatalogPrefs> = _state.asStateFlow()

    val current: ContentCatalogPrefs
        get() = _state.value

    fun initialize(context: Context) {
        if (prefs != null) return
        synchronized(this) {
            if (prefs != null) return
            val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs = sp
            sp.getString(KEY_JSON, null)?.takeIf { it.isNotBlank() }?.let { raw ->
                runCatching { json.decodeFromString<ContentCatalogPrefs>(raw) }
                    .getOrNull()
                    ?.let { _state.value = it }
            }
        }
    }

    fun update(next: ContentCatalogPrefs) {
        _state.value = next
        runCatching { json.encodeToString(next) }.getOrNull()?.let { encoded ->
            prefs?.edit()?.putString(KEY_JSON, encoded)?.apply()
        }
        KestrelAtelierStore.updateCircleCommunity { circle ->
            circle.copy(
                showCirclePicks = next.showCommunityRecommendations,
                hideNsfwPicks = next.hideNsfwRecommendations || next.hideAdultContent,
                filterByLibraryStatus = next.filterByLibraryStatus
            )
        }
    }
}

@Serializable
data class SubtitleStudioPrefs(
    val fontSizeSp: Int = 20,
    val backgroundOpacity: Float = 0.55f,
    val textColorHex: Long = 0xFFFFFFFFL,
    val backgroundColorHex: Long = 0xFF000000L,
    val targetTranslationLang: String = "bn"
)

object SubtitlePrefsStore {
    private const val PREFS_NAME = "kestrel_subtitle_studio_prefs"
    private const val KEY_JSON = "subtitle_studio_json_v1"

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
    }

    @Volatile
    private var prefs: SharedPreferences? = null

    private val _state = MutableStateFlow(SubtitleStudioPrefs())
    val state: StateFlow<SubtitleStudioPrefs> = _state.asStateFlow()

    val current: SubtitleStudioPrefs
        get() = _state.value

    fun initialize(context: Context) {
        if (prefs != null) return
        synchronized(this) {
            if (prefs != null) return
            val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs = sp
            sp.getString(KEY_JSON, null)?.takeIf { it.isNotBlank() }?.let { raw ->
                runCatching { json.decodeFromString<SubtitleStudioPrefs>(raw) }
                    .getOrNull()
                    ?.let { _state.value = it }
            }
        }
    }

    fun update(next: SubtitleStudioPrefs) {
        _state.value = next
        runCatching { json.encodeToString(next) }.getOrNull()?.let { encoded ->
            prefs?.edit()?.putString(KEY_JSON, encoded)?.apply()
        }
    }
}
