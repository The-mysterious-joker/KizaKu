// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.manga.translate

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Persistent preference store for Hikari's Manga & Novel Translation settings in Kestrel.
 * Supports global settings plus optional per-series overrides keyed by series URL/ID.
 */
object MangaTranslatePrefs {
    private const val PREF_NAME = "kestrel_manga_translate_prefs"
    private const val KEY_GLOBAL = "global_settings_json"
    private const val KEY_SERIES_PREFIX = "series_settings_"

    @Volatile
    private var appContext: Context? = null

    private val _globalSettings = MutableStateFlow(MangaTranslateSettings.DEFAULTS)
    val globalSettings: StateFlow<MangaTranslateSettings> = _globalSettings.asStateFlow()

    fun configure(context: Context) {
        if (appContext != null) return
        val app = context.applicationContext
        appContext = app
        val loaded = loadGlobal(app)
        _globalSettings.value = loaded
        MangaTranslateRuntime.settings = loaded
    }

    fun loadGlobal(context: Context): MangaTranslateSettings {
        val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_GLOBAL, null)
        return MangaTranslateSettings.fromJson(raw)
    }

    fun saveGlobal(context: Context, settings: MangaTranslateSettings) {
        val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_GLOBAL, settings.toJson().toString()).apply()
        _globalSettings.value = settings
        MangaTranslateRuntime.settings = settings
    }

    fun loadForSeries(context: Context, seriesKey: String): MangaTranslateSettings {
        val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val key = KEY_SERIES_PREFIX + seriesKey.hashCode()
        val raw = prefs.getString(key, null)
        val loaded = if (raw != null) MangaTranslateSettings.fromJson(raw) else loadGlobal(context)
        MangaTranslateRuntime.settings = loaded
        return loaded
    }

    fun saveForSeries(context: Context, seriesKey: String, settings: MangaTranslateSettings) {
        val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val key = KEY_SERIES_PREFIX + seriesKey.hashCode()
        prefs.edit()
            .putString(key, settings.toJson().toString())
            .putString(KEY_GLOBAL, settings.toJson().toString())
            .apply()
        _globalSettings.value = settings
        MangaTranslateRuntime.settings = settings
    }
}
