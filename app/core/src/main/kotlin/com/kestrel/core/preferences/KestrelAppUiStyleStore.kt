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

@Serializable
enum class KestrelDetailUiStyle(val displayName: String, val subtitle: String) {
    EXISTING_MODERN("Aura Modern", "Existing KizaKu streaming details page"),
    EXISTING_CLASSIC("Classic Detail", "Compact hero banner with traditional layout"),
    GLASS_CARD_STATS("Frosted Glass Stats", "Poster card, wavy progress, scalloped score & rank grid"),
    CINEMA_3D_LOGO("Cinema 3D Logo", "Full-bleed hero, 3D layered TMDB logo & collapsing header")
}

@Serializable
enum class KestrelLandscapePlayerStyle(val displayName: String, val subtitle: String) {
    KIZAKU_DEFAULT("Default", "Existing KizaKu player controls"),
    CAPSULE_GLASS("Capsule Glass", "Floating pill islands with Episodes, Audio, Subtitles & Servers"),
    PILL_BAR_MODERN("Modern Pill Bar", "Top meta badges, 5-orb transport & rounded bottom deck"),
    CINEMA_MINIMAL("Cinema Minimal", "Ultra-clean distraction-free floating overlay")
}

@Serializable
enum class KestrelPortraitPlayerStyle(val displayName: String, val subtitle: String) {
    CLASSIC_INLINE("Classic Inline", "Existing KizaKu portrait watch screen"),
    STACKED_STREAM("Stacked Stream Portrait", "5-action bar, tech spec pills & grouped server sources")
}

@Serializable
enum class KestrelProgressSliderStyle(val displayName: String) {
    DEFAULT_M3("Default M3"),
    LINEAR_WAVY("Linear Wavy"),
    CAPSULE("Capsule")
}

@Serializable
enum class KestrelDownloadScreenStyle(val displayName: String, val subtitle: String) {
    CLASSIC_SHEET("Classic Sheet", "Existing quick high-speed download bottom sheet"),
    SMART_TRANSFER("Smart Transfer Screen", "Full page with storage meter, retention, quality & server picker")
}

@Serializable
data class KestrelAppUiStyleSettings(
    val detailUiStyle: KestrelDetailUiStyle = KestrelDetailUiStyle.GLASS_CARD_STATS,
    val verticalEpisodeList: Boolean = true,
    val landscapePlayerStyle: KestrelLandscapePlayerStyle = KestrelLandscapePlayerStyle.CAPSULE_GLASS,
    val portraitPlayerStyle: KestrelPortraitPlayerStyle = KestrelPortraitPlayerStyle.STACKED_STREAM,
    val progressSliderStyle: KestrelProgressSliderStyle = KestrelProgressSliderStyle.LINEAR_WAVY,
    val downloadScreenStyle: KestrelDownloadScreenStyle = KestrelDownloadScreenStyle.SMART_TRANSFER,
    val separateAudioMenu: Boolean = true,
    val separateSubtitleMenu: Boolean = true,
    val posterEpisodeListInPlayer: Boolean = true,
    val enhancedSourcesDrawer: Boolean = true,
    val animatePlayerOverlay: Boolean = true,
    val defaultAnime4kProfileName: String = "MODE_A_HQ"
)

/**
 * Persistent SharedPreferences store for Settings > Appearance > App UI Style.
 * Follows the same singleton StateFlow pattern as [TmdbUserKeyStore] and [KestrelAtelierStore].
 */
object KestrelAppUiStyleStore {
    private const val PREFS_NAME = "kestrel_app_ui_style_prefs"
    private const val KEY_JSON = "app_ui_style_settings_v1"

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    @Volatile
    private var prefs: SharedPreferences? = null

    private val _state = MutableStateFlow(KestrelAppUiStyleSettings())
    val state: StateFlow<KestrelAppUiStyleSettings> = _state.asStateFlow()

    val current: KestrelAppUiStyleSettings
        get() = _state.value

    fun initialize(context: Context) {
        if (prefs != null) return
        synchronized(this) {
            if (prefs != null) return
            val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs = sp
            val raw = sp.getString(KEY_JSON, null)
            if (!raw.isNullOrBlank()) {
                runCatching {
                    _state.value = json.decodeFromString<KestrelAppUiStyleSettings>(raw)
                }
            }
        }
    }

    fun update(transform: (KestrelAppUiStyleSettings) -> KestrelAppUiStyleSettings) {
        val next = transform(_state.value)
        _state.value = next
        prefs?.edit()?.putString(KEY_JSON, json.encodeToString(next))?.apply()
    }

    fun reset() {
        val defaults = KestrelAppUiStyleSettings()
        _state.value = defaults
        prefs?.edit()?.putString(KEY_JSON, json.encodeToString(defaults))?.apply()
    }
}
