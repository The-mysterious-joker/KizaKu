// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.app.navigation

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kestrel.core.designsystem.KestrelImageLoading
import com.kestrel.domain.model.AnisuUiRedesignSettings
import com.kestrel.domain.model.AppCustomizeSettings
import com.kestrel.domain.model.LibraryEntry
import com.kestrel.domain.model.MangaSummary
import com.kestrel.domain.model.MediaSummary
import com.kestrel.domain.model.UiLayoutMode
import com.kestrel.domain.model.UserProfile
import com.kestrel.feature.home.HomeViewModel
import com.kestrel.feature.library.LibraryViewModel
import com.kestrel.feature.search.AnisuSearchScreen
import com.kestrel.feature.search.SearchUiState
import com.kestrel.feature.search.SearchViewModel
import java.util.Locale

/**
 * Default phone Home route for Aura Glass (`uiLayoutMode == UiLayoutMode.ANISU_GLASS`).
 * Connects Home / Library / AuraShell view models while deferring [SearchViewModel]
 * creation strictly until the user opens the Search tab so cold launch stays instant.
 */
@Composable
fun AnisuGlassHomeRoute(
    customize: AppCustomizeSettings,
    activeProfile: UserProfile,
    activeProviderName: String?,
    appVersionName: String,
    homeViewModel: HomeViewModel,
    libraryViewModel: LibraryViewModel,
    onOpenDetails: (MediaSummary) -> Unit,
    onPlayMedia: (MediaSummary) -> Unit = onOpenDetails,
    onMusicOverlayVisibilityChanged: (Boolean) -> Unit = {},
    onOpenManga: (MangaSummary) -> Unit,
    onOpenNovel: (MangaSummary) -> Unit,
    onOpenMangaProvider: (sourceId: String, sourceName: String) -> Unit = { _, _ -> },
    onOpenNovelProvider: (sourceId: String, sourceName: String) -> Unit = { _, _ -> },
    onContinueNovelChapter: (extensionId: String, sourceId: String, novelUrl: String, chapterUrl: String) -> Unit,
    onOpenProviderPicker: () -> Unit,
    onOpenNotificationTarget: (String) -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenIptv: () -> Unit = {},
    onCheckForUpdates: () -> Unit,
    onOpenSearchForPick: (String) -> Unit,
    modifier: Modifier = Modifier,
    anisuViewModel: AnisuShellViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val homeState by homeViewModel.uiState.collectAsStateWithLifecycle()
    val libraryState by libraryViewModel.uiState.collectAsStateWithLifecycle()
    val scheduleItems by anisuViewModel.scheduleItems.collectAsStateWithLifecycle()
    val notificationPreferences by anisuViewModel.notificationPreferences.collectAsStateWithLifecycle()
    val notificationHistory by anisuViewModel.notificationHistory.collectAsStateWithLifecycle()
    val updatesOverview by anisuViewModel.updatesOverview.collectAsStateWithLifecycle()
    val isLoadingUpdatesOverview by anisuViewModel.isLoadingUpdatesOverview.collectAsStateWithLifecycle()
    val tmdbConnected by anisuViewModel.tmdbConnected.collectAsStateWithLifecycle()
    val mangaProgress by anisuViewModel.mangaProgress.collectAsStateWithLifecycle()

    val heroItems = remember(homeState.rows) {
        val richRow = homeState.rows.firstOrNull { row ->
            row.items.count { !it.posterUrl.isNullOrBlank() } >= 3
        }
        (richRow?.items ?: homeState.rows.flatMap { it.items })
            .filter { !it.posterUrl.isNullOrBlank() }
            .distinctBy { it.id }
            .take(8)
    }

    val completed = remember(libraryState.history) {
        libraryState.history.filter { entry ->
            entry.durationMs > 0L && entry.lastPositionMs * 100L / entry.durationMs >= 90L
        }
    }
    val planning = remember(libraryState.favorites, libraryState.history) {
        val startedIds: Set<String> = libraryState.history.map(LibraryEntry::mediaId).toSet()
        libraryState.favorites.filter { it.mediaId !in startedIds }
    }

    var drawerDiscovery by remember { mutableStateOf<HomeDrawerDiscovery?>(null) }

    val dynamicBgEnabled = customize.dynamicBackground || customize.anisuRedesign.dynamicPosterBackground

    KestrelAnisuShellHost(
        settings = customize.anisuRedesign,
        currentUiLayoutMode = UiLayoutMode.ANISU_GLASS,
        heroItems = heroItems,
        heroDetails = homeState.heroDetails,
        catalogRows = homeState.rows,
        isCatalogLoading = homeState.isLoading,
        catalogErrors = homeState.providerErrors,
        searchUiState = SearchUiState(),
        scheduleItems = scheduleItems,
        profileName = activeProfile.name,
        activeProfile = activeProfile,
        connectedProviderLabel = null,
        activeProviderName = activeProviderName,
        favorites = libraryState.favorites,
        watching = libraryState.continueWatching,
        planning = planning,
        completed = completed,
        dropped = emptyList(),
        notificationPreferences = notificationPreferences,
        notificationHistory = notificationHistory,
        updatesOverview = updatesOverview,
        isLoadingUpdatesOverview = isLoadingUpdatesOverview,
        appVersionName = appVersionName,
        onUpdateSettings = anisuViewModel::updateSettings,
        onSelectUiLayoutMode = anisuViewModel::selectUiLayoutMode,
        onOpenDetails = onOpenDetails,
        onPlayMedia = onPlayMedia,
        onRequestHeroDetails = homeViewModel::requestHeroDetails,
        onToggleFavorite = { item -> homeViewModel.toggleWatchlist(item) },
        onUpdateProfile = anisuViewModel::updateActiveProfile,
        onMusicOverlayVisibilityChanged = onMusicOverlayVisibilityChanged,
        onOpenProviderPicker = onOpenProviderPicker,
        onRetryCatalog = homeViewModel::refreshCatalogs,
        onEnableNotifications = anisuViewModel::enableNotifications,
        onClearNotifications = anisuViewModel::clearNotifications,
        onOpenNotificationTarget = onOpenNotificationTarget,
        onEnsureScheduleLoaded = anisuViewModel::ensureScheduleLoaded,
        onSearchQueryChange = {},
        onSelectSearchCategory = {},
        onSearchSubmit = {},
        onToggleSearchProviderFilter = {},
        onClearSearchProviderFilters = {},
        onOpenSearchGenre = {},
        onCloseSearchGenre = {},
        onClearRecentSearches = {},
        onRemoveRecentSearch = {},
        onOpenManga = onOpenManga,
        onOpenNovel = onOpenNovel,
        onOpenMangaProvider = onOpenMangaProvider,
        onOpenNovelProvider = onOpenNovelProvider,
        onContinueNovelChapter = onContinueNovelChapter,
        onToggleScheduleNotify = anisuViewModel::toggleScheduleNotify,
        onOpenDownloads = onOpenDownloads,
        onOpenIptv = onOpenIptv,
        onCheckForUpdates = onCheckForUpdates,
        onRefreshUpdatesOverview = { anisuViewModel.refreshRepoUpdatesOverview(force = true) },
        onOpenSearchForPick = onOpenSearchForPick,
        onCreateBackup = {
            Toast.makeText(context, "Backup isn't available in this build yet", Toast.LENGTH_SHORT).show()
        },
        onRestoreBackup = {
            Toast.makeText(context, "Restore isn't available in this build yet", Toast.LENGTH_SHORT).show()
        },
        onClearDetailsCache = {
            val freed = KestrelImageLoading.clearAllCaches(context)
            val mb = freed / (1024.0 * 1024.0)
            Toast.makeText(context, String.format(Locale.US, "Cleared %.1f MB of cache", mb), Toast.LENGTH_SHORT).show()
        },
        modifier = modifier,
        dynamicBackgroundEnabled = dynamicBgEnabled,
        downloadManager = anisuViewModel.downloadManager,
        searchTabContent = { onOpenExtensions ->
            LazyAnisuSearchTab(
                settings = customize.anisuRedesign,
                onOpenDetails = onOpenDetails,
                onOpenExtensions = onOpenExtensions,
                discovery = drawerDiscovery,
                onDiscoveryConsumed = { drawerDiscovery = null }
            )
        },
        onDrawerDiscover = { drawerDiscovery = it },
        isCatalogRefreshing = homeState.isRefreshing,
        isCatalogLoadingMore = homeState.isLoadingMore,
        hasMoreCatalogPages = homeState.hasMoreCatalogPages,
        activeDiscoverType = homeState.activeDiscoverType,
        activeDiscoverGenre = homeState.activeDiscoverGenre,
        tmdbConnected = tmdbConnected,
        okHttpClient = anisuViewModel.okHttpClient,
        onSelectDiscoverType = { type ->
            homeViewModel.selectDiscoverFilter(type = type, genre = homeState.activeDiscoverGenre)
        },
        onSelectDiscoverGenre = { genre ->
            homeViewModel.selectDiscoverFilter(type = homeState.activeDiscoverType, genre = genre)
        },
        onSelectDiscoverFilter = { type, genre ->
            homeViewModel.selectDiscoverFilter(type = type, genre = genre)
        },
        onLoadMoreCatalogs = homeViewModel::loadMoreHomeCatalogs,
        navBarStyle = customize.navBarStyle,
        navBarGlassGlow = customize.navBarGlassGlow,
        libraryHistory = libraryState.history,
        mangaProgress = mangaProgress
    )
}

@Composable
private fun LazyAnisuSearchTab(
    settings: AnisuUiRedesignSettings,
    onOpenDetails: (MediaSummary) -> Unit,
    onOpenExtensions: () -> Unit,
    discovery: HomeDrawerDiscovery?,
    onDiscoveryConsumed: () -> Unit,
    searchViewModel: SearchViewModel = hiltViewModel()
) {
    val searchState by searchViewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        searchViewModel.configureScope(false, null)
    }
    LaunchedEffect(discovery) {
        val request = discovery ?: return@LaunchedEffect
        searchViewModel.onPhoneQueryChanged("")
        searchViewModel.closeGenre()
        searchViewModel.selectCategory(request.category)
        if (request.genre != null) {
            searchViewModel.openGenre(request.genre)
        } else if (request.query.isNotBlank()) {
            searchViewModel.onPhoneQueryChanged(request.query)
            searchViewModel.submitPhoneSearch(request.query)
        }
        onDiscoveryConsumed()
    }
    AnisuSearchScreen(
        uiState = searchState,
        settings = settings,
        onQueryChange = searchViewModel::onPhoneQueryChanged,
        onSelectCategory = searchViewModel::selectCategory,
        onSearchSubmit = { overrideQuery -> searchViewModel.submitPhoneSearch(overrideQuery) },
        onOpenDetails = onOpenDetails,
        onToggleProviderFilter = searchViewModel::toggleProviderFilterSelection,
        onClearProviderFilters = searchViewModel::clearProviderFilterSelection,
        onOpenGenre = searchViewModel::openGenre,
        onCloseGenre = searchViewModel::closeGenre,
        onClearRecentSearches = searchViewModel::clearRecentSearches,
        onRemoveRecentSearch = searchViewModel::removeRecentSearch,
        onOpenExtensions = onOpenExtensions
    )
}
