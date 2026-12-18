// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.app.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import android.content.Context
import com.kestrel.core.designsystem.KizakuLiveRecommendationsStore
import com.kestrel.core.download.HighSpeedDownloadManager
import com.kestrel.core.preferences.TmdbUserKeyStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.map
import okhttp3.OkHttpClient
import com.kestrel.data.repository.TmdbExtendedDetailsClient
import com.kestrel.domain.model.AnisuUiRedesignSettings
import com.kestrel.domain.model.AppUpdatesOverview
import com.kestrel.domain.model.MangaProgressInfo
import com.kestrel.domain.model.NotificationHistoryItem
import com.kestrel.domain.model.NotificationPreferences
import com.kestrel.domain.model.ScheduleAiringItem
import com.kestrel.domain.model.UiLayoutMode
import com.kestrel.domain.repository.AppUpdateRepository
import com.kestrel.domain.repository.MangaRepository
import com.kestrel.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Backs the Aura Glass shell: lazy weekly airing schedule, clean notification inbox state,
 * live GitHub commits/changelog/download stats for App Updates, and persistence of
 * [AnisuUiRedesignSettings] inside AppCustomizeSettings.
 */
@HiltViewModel
class AnisuShellViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val settingsRepository: SettingsRepository,
    private val tmdbClient: TmdbExtendedDetailsClient,
    private val appUpdateRepository: AppUpdateRepository,
    private val mangaRepository: MangaRepository,
    val downloadManager: HighSpeedDownloadManager,
    val okHttpClient: OkHttpClient
) : ViewModel() {

    val tmdbConnected: StateFlow<Boolean> = TmdbUserKeyStore.credentials
        .map { it.hasPersonalKey }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = TmdbUserKeyStore.current.hasPersonalKey
        )

    val mangaProgress: StateFlow<List<MangaProgressInfo>> = mangaRepository.libraryEntries
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    init {
        viewModelScope.launch(Dispatchers.IO) {
            TmdbUserKeyStore.initialize(appContext)
            KizakuLiveRecommendationsStore.loadCached(appContext)
            KizakuLiveRecommendationsStore.refreshFromRemote(appContext, force = false)
        }
    }

    private val rawSchedule = MutableStateFlow<List<ScheduleAiringItem>>(emptyList())
    private val notifiedIds = MutableStateFlow<Set<String>>(emptySet())
    private var scheduleRequested = false

    val scheduleItems: StateFlow<List<ScheduleAiringItem>> = combine(rawSchedule, notifiedIds) { items, ids ->
        items.map { it.copy(isNotified = it.id in ids) }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val notificationPreferences: StateFlow<NotificationPreferences> =
        settingsRepository.notificationPreferences.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = NotificationPreferences()
        )

    val notificationHistory: StateFlow<List<NotificationHistoryItem>> =
        settingsRepository.notificationHistory.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    private val _updatesOverview = MutableStateFlow<AppUpdatesOverview?>(null)
    val updatesOverview: StateFlow<AppUpdatesOverview?> = _updatesOverview.asStateFlow()

    private val _isLoadingUpdatesOverview = MutableStateFlow(false)
    val isLoadingUpdatesOverview: StateFlow<Boolean> = _isLoadingUpdatesOverview.asStateFlow()

    /** Lazily loads the weekly schedule only when the user visits the Schedule tab. */
    fun ensureScheduleLoaded() {
        if (scheduleRequested) return
        scheduleRequested = true
        viewModelScope.launch(Dispatchers.IO) {
            val items = runCatching { tmdbClient.fetchWeeklySchedule() }.getOrDefault(emptyList())
            if (items.isEmpty()) {
                scheduleRequested = false
            } else {
                rawSchedule.value = items
            }
        }
    }

    fun toggleScheduleNotify(id: String) {
        notifiedIds.update { if (id in it) it - id else it + id }
    }

    fun enableNotifications() {
        viewModelScope.launch {
            settingsRepository.updateNotificationPreferences { it.copy(enabled = true) }
        }
    }

    fun clearNotifications() {
        viewModelScope.launch {
            settingsRepository.clearNotificationHistory()
        }
    }

    fun refreshRepoUpdatesOverview(force: Boolean = false) {
        if (_isLoadingUpdatesOverview.value) return
        if (!force && _updatesOverview.value != null) return
        _isLoadingUpdatesOverview.value = true
        viewModelScope.launch(Dispatchers.IO) {
            appUpdateRepository.fetchRepoUpdatesOverview()
                .onSuccess { overview -> _updatesOverview.value = overview }
            _isLoadingUpdatesOverview.value = false
        }
    }

    fun updateSettings(transform: (AnisuUiRedesignSettings) -> AnisuUiRedesignSettings) {
        viewModelScope.launch {
            settingsRepository.updateAppCustomizeSettings {
                it.copy(anisuRedesign = transform(it.anisuRedesign))
            }
        }
    }

    fun selectUiLayoutMode(mode: UiLayoutMode) {
        viewModelScope.launch {
            settingsRepository.updateAppCustomizeSettings { it.copy(uiLayoutMode = mode) }
        }
    }

    fun updateActiveProfile(
        id: String,
        name: String,
        avatarColorHex: Long,
        avatarUrl: String?
    ) {
        val clean = name.trim().ifEmpty { "Guest" }
        viewModelScope.launch {
            settingsRepository.updateProfilesState { state ->
                state.copy(
                    profiles = state.profiles.map { profile ->
                        if (profile.id == id) {
                            profile.copy(
                                name = clean,
                                avatarColorHex = avatarColorHex,
                                avatarUrl = avatarUrl?.trim()?.ifBlank { null }
                            )
                        } else {
                            profile
                        }
                    }
                )
            }
        }
    }
}
