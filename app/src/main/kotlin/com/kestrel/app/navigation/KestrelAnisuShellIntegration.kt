// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.app.navigation

import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import com.kestrel.core.designsystem.KizakuLiveSignalStore
import com.kestrel.core.designsystem.KizakuLiveRecommendationsStore
import com.kestrel.domain.model.DefaultHomeGenreFilters
import com.kestrel.domain.model.HomeDiscoverType
import com.kestrel.domain.model.HomeGenreFilter
import com.kestrel.feature.home.DiscoverCategory
import com.kestrel.feature.home.DrawerLibraryDestination
import com.kestrel.feature.schedule.ScheduleOrNewsHostScreen
import okhttp3.OkHttpClient
import com.kestrel.feature.home.KestrelHomeDrawerContent
import com.kestrel.feature.search.DefaultSearchGenreCategories
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.kestrel.domain.model.AppThemeMode
import com.kestrel.domain.model.AnisuColorSwatch
import com.kestrel.core.designsystem.LocalKestrelColors
import com.kestrel.core.designsystem.KestrelTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil3.compose.AsyncImage
import com.kestrel.core.designsystem.AnisuAmbientCirclesBackground
import com.kestrel.core.designsystem.AnisuFrostedCard
import com.kestrel.core.designsystem.AnisuFrostedTopBar
import com.kestrel.core.designsystem.AtelierBackdropLayer
import com.kestrel.core.designsystem.AtelierConfigurableNavBar
import com.kestrel.core.designsystem.AtelierImmersiveModeEffect
import com.kestrel.core.designsystem.onPrimaryColor
import com.kestrel.core.designsystem.primaryColor
import com.kestrel.core.designsystem.rememberAnisuNavScrollState
import com.kestrel.core.download.HighSpeedDownloadManager
import com.kestrel.core.preferences.AtelierNavTabId
import com.kestrel.core.preferences.KestrelAtelierStore
import com.kestrel.core.preferences.KestrelSystemDeckStore
import com.kestrel.domain.model.AnisuUiRedesignSettings
import com.kestrel.domain.model.AppUpdatesOverview
import com.kestrel.domain.model.CatalogRow
import com.kestrel.domain.model.LibraryEntry
import com.kestrel.domain.model.MediaDetails
import com.kestrel.domain.model.MediaSummary
import com.kestrel.domain.model.NotificationHistoryItem
import com.kestrel.domain.model.NotificationPreferences
import com.kestrel.domain.model.ScheduleAiringItem
import com.kestrel.domain.model.SearchContentCategory
import com.kestrel.domain.model.UiLayoutMode
import com.kestrel.domain.model.UserProfile
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.outlined.Extension
import com.kestrel.domain.model.AppDeviceMode
import com.kestrel.domain.model.GenreCategory
import com.kestrel.domain.model.MangaSummary
import com.kestrel.feature.manga.MangaScreen
import com.kestrel.feature.manga.NovelCatalogScreen
import com.kestrel.feature.music.ui.AuraMusicScreen
import com.kestrel.feature.home.AnisuHomeScreen
import com.kestrel.feature.schedule.AnisuScheduleScreen
import com.kestrel.feature.search.AnisuSearchScreen
import com.kestrel.feature.search.SearchUiState
import com.kestrel.feature.settings.AnisuSettingsHubScreen
import com.kestrel.feature.settings.AuraSettingsRoute
import com.kestrel.core.designsystem.NextFramePage
import com.kestrel.domain.model.MangaProgressInfo
import com.kestrel.domain.model.NavBarStyleMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** A pick made in the Home menu that the Search tab has to open. */
data class HomeDrawerDiscovery(
    val category: SearchContentCategory,
    val genre: GenreCategory? = null,
    val query: String = ""
)

/**
 * Aura Glass shell host, active by default when `customize.uiLayoutMode == UiLayoutMode.ANISU_GLASS`
 * on phones. Keeps Settings, Extensions, Integrations, and the Notifications Inbox completely
 * inside Aura Glass so the legacy navigation bar and legacy Settings screen never appear.
 */
@Composable
fun KestrelAnisuShellHost(
    settings: AnisuUiRedesignSettings,
    currentUiLayoutMode: UiLayoutMode,
    heroItems: List<MediaSummary>,
    heroDetails: Map<String, MediaDetails>,
    catalogRows: List<CatalogRow>,
    isCatalogLoading: Boolean,
    catalogErrors: List<String>,
    searchUiState: SearchUiState,
    scheduleItems: List<ScheduleAiringItem>,
    profileName: String,
    activeProfile: UserProfile,
    connectedProviderLabel: String?,
    activeProviderName: String?,
    favorites: List<LibraryEntry>,
    watching: List<LibraryEntry>,
    planning: List<LibraryEntry>,
    completed: List<LibraryEntry>,
    dropped: List<LibraryEntry>,
    notificationPreferences: NotificationPreferences,
    notificationHistory: List<NotificationHistoryItem>,
    updatesOverview: AppUpdatesOverview?,
    isLoadingUpdatesOverview: Boolean,
    appVersionName: String,
    onUpdateSettings: ((AnisuUiRedesignSettings) -> AnisuUiRedesignSettings) -> Unit,
    onSelectUiLayoutMode: (UiLayoutMode) -> Unit,
    onOpenDetails: (MediaSummary) -> Unit,
    onPlayMedia: (MediaSummary) -> Unit = onOpenDetails,
    onRequestHeroDetails: (MediaSummary) -> Unit,
    onToggleFavorite: (MediaSummary) -> Unit,
    onUpdateProfile: (id: String, name: String, avatarColorHex: Long, avatarUrl: String?) -> Unit = { _, _, _, _ -> },
    onMusicOverlayVisibilityChanged: (Boolean) -> Unit = {},
    onOpenProviderPicker: () -> Unit,
    onRetryCatalog: () -> Unit,
    onEnableNotifications: () -> Unit,
    onClearNotifications: () -> Unit,
    onOpenNotificationTarget: (String) -> Unit,
    onEnsureScheduleLoaded: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectSearchCategory: (SearchContentCategory) -> Unit,
    onSearchSubmit: (String?) -> Unit,
    onToggleSearchProviderFilter: (String) -> Unit,
    onClearSearchProviderFilters: () -> Unit,
    onOpenSearchGenre: (GenreCategory) -> Unit,
    onCloseSearchGenre: () -> Unit,
    onClearRecentSearches: () -> Unit,
    onRemoveRecentSearch: (String) -> Unit,
    onOpenManga: (MangaSummary) -> Unit,
    onOpenNovel: (MangaSummary) -> Unit,
    onOpenMangaProvider: (sourceId: String, sourceName: String) -> Unit = { _, _ -> },
    onOpenNovelProvider: (sourceId: String, sourceName: String) -> Unit = { _, _ -> },
    onContinueNovelChapter: (extensionId: String, sourceId: String, novelUrl: String, chapterUrl: String) -> Unit,
    onToggleScheduleNotify: (String) -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenIptv: () -> Unit = {},
    onCheckForUpdates: () -> Unit,
    onRefreshUpdatesOverview: () -> Unit,
    onOpenSearchForPick: (String) -> Unit,
    onCreateBackup: () -> Unit,
    onRestoreBackup: () -> Unit,
    onClearDetailsCache: () -> Unit,
    modifier: Modifier = Modifier,
    dynamicBackgroundEnabled: Boolean = settings.dynamicPosterBackground,
    downloadManager: HighSpeedDownloadManager? = null,
    searchTabContent: (@Composable (onOpenExtensions: () -> Unit) -> Unit)? = null,
    onDrawerDiscover: (HomeDrawerDiscovery) -> Unit = {},
    isCatalogRefreshing: Boolean = false,
    isCatalogLoadingMore: Boolean = false,
    hasMoreCatalogPages: Boolean = false,
    activeDiscoverType: HomeDiscoverType? = null,
    activeDiscoverGenre: HomeGenreFilter? = null,
    tmdbConnected: Boolean = false,
    okHttpClient: OkHttpClient? = null,
    onSelectDiscoverType: (HomeDiscoverType?) -> Unit = {},
    onSelectDiscoverGenre: (HomeGenreFilter?) -> Unit = {},
    onSelectDiscoverFilter: (HomeDiscoverType?, HomeGenreFilter?) -> Unit = { _, _ -> },
    onLoadMoreCatalogs: () -> Unit = {},
    navBarStyle: NavBarStyleMode = NavBarStyleMode.ADAPTIVE,
    navBarGlassGlow: Boolean = true,
    libraryHistory: List<LibraryEntry> = emptyList(),
    mangaProgress: List<MangaProgressInfo> = emptyList()
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            KestrelAtelierStore.initialize(context)
            KestrelSystemDeckStore.initialize(context)
            KizakuLiveRecommendationsStore.refreshFromRemote(context, force = false)
        }
    }
    AtelierImmersiveModeEffect()

    // rememberSaveable so the selected tab survives opening a Details page and coming back.
    var selectedTabName by rememberSaveable { mutableStateOf(AtelierNavTabId.HOME.name) }
    val selectedTab = remember(selectedTabName) {
        runCatching { AtelierNavTabId.valueOf(selectedTabName) }.getOrDefault(AtelierNavTabId.HOME)
    }
    var showingSettings by rememberSaveable { mutableStateOf(false) }
    var settingsInitialRouteName by rememberSaveable { mutableStateOf(AuraSettingsRoute.ROOT.name) }
    var showingNotifications by rememberSaveable { mutableStateOf(false) }
    var showingMusicOverlay by rememberSaveable { mutableStateOf(false) }
    var showingDrawer by remember { mutableStateOf(false) }
    var drawerCategory by rememberSaveable { mutableStateOf(DiscoverCategory.MOVIES) }
    var drawerQuery by rememberSaveable { mutableStateOf("") }
    var profileInitialOverlay by remember { mutableStateOf<ProfileLibraryOverlay?>(null) }
    var showDrawerHelpDialog by remember { mutableStateOf(false) }

    val settingsInitialRoute = remember(settingsInitialRouteName) {
        runCatching { AuraSettingsRoute.valueOf(settingsInitialRouteName) }
            .getOrDefault(AuraSettingsRoute.ROOT)
    }

    // Notifications overlay back handling
    BackHandler(enabled = showingNotifications) {
        showingNotifications = false
    }
    // Standalone Aura Music overlay back handling
    BackHandler(enabled = showingMusicOverlay && !showingSettings && !showingNotifications) {
        showingMusicOverlay = false
    }
    // Non-Home tab back handling (when Settings is active, AnisuSettingsHubScreen handles its own BackHandler!)
    BackHandler(enabled = !showingSettings && !showingNotifications && !showingMusicOverlay && selectedTab != AtelierNavTabId.HOME) {
        selectedTabName = AtelierNavTabId.HOME.name
    }

    val scrollState = rememberAnisuNavScrollState()

    LaunchedEffect(showingMusicOverlay, showingSettings, selectedTab) {
        onMusicOverlayVisibilityChanged((showingMusicOverlay || selectedTab == AtelierNavTabId.MUSIC) && !showingSettings)
    }

    LaunchedEffect(selectedTab, showingSettings, showingNotifications, showingMusicOverlay) {
        scrollState.show()
        if (selectedTab == AtelierNavTabId.SCHEDULE) {
            onEnsureScheduleLoaded()
        }
    }

    val favoriteIds = remember(favorites) { favorites.map { it.mediaId }.toSet() }
    val unreadCount = remember(notificationPreferences.enabled, notificationHistory) {
        if (!notificationPreferences.enabled) 0 else notificationHistory.count { !it.isRead }
    }
    val trackedAnimeCount = remember(watching, completed, favorites) {
        (watching.map { it.mediaId } + completed.map { it.mediaId } + favorites.map { it.mediaId }).toSet().size
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollState.nestedScrollConnection)
    ) {
        if (showingSettings) {
            AnisuSettingsHubScreen(
                settings = settings,
                currentUiLayoutMode = currentUiLayoutMode,
                connectedAccountSummary = connectedProviderLabel,
                appVersionName = appVersionName,
                onUpdateSettings = onUpdateSettings,
                onSelectUiLayoutMode = onSelectUiLayoutMode,
                onOpenIntegrations = {
                    settingsInitialRouteName = AuraSettingsRoute.INTEGRATIONS_AUTH.name
                },
                onOpenExtensions = {
                    settingsInitialRouteName = AuraSettingsRoute.EXTENSIONS_HUB.name
                },
                onCheckForUpdates = onCheckForUpdates,
                onCreateBackup = onCreateBackup,
                onRestoreBackup = onRestoreBackup,
                onClearDetailsCache = onClearDetailsCache,
                onBack = {
                    showingSettings = false
                    settingsInitialRouteName = AuraSettingsRoute.ROOT.name
                },
                initialRoute = settingsInitialRoute,
                updatesOverview = updatesOverview,
                isLoadingUpdatesOverview = isLoadingUpdatesOverview,
                onRefreshUpdatesOverview = onRefreshUpdatesOverview,
                activeProfile = activeProfile,
                onOpenSearchForPick = onOpenSearchForPick,
                catalogRows = catalogRows,
                activeProviderName = activeProviderName,
                downloadManager = downloadManager,
                animeCount = trackedAnimeCount
            )
        } else {
            when (selectedTab) {
                AtelierNavTabId.HOME -> AnisuHomeScreen(
                    heroItems = heroItems,
                    catalogRows = catalogRows,
                    favoriteIds = favoriteIds,
                    settings = settings,
                    onOpenDetails = onOpenDetails,
                    onToggleFavorite = onToggleFavorite,
                    onOpenNotifications = { showingNotifications = true },
                    heroDetails = heroDetails,
                    onRequestHeroDetails = onRequestHeroDetails,
                    activeProviderName = activeProviderName,
                    onOpenProviderPicker = onOpenProviderPicker,
                    unreadNotificationCount = unreadCount,
                    isLoading = isCatalogLoading,
                    isRefreshing = isCatalogRefreshing,
                    isLoadingMore = isCatalogLoadingMore,
                    hasMorePages = hasMoreCatalogPages,
                    activeDiscoverType = activeDiscoverType,
                    activeDiscoverGenre = activeDiscoverGenre,
                    tmdbPersonalKeyActive = tmdbConnected,
                    onSelectDiscoverType = onSelectDiscoverType,
                    onSelectDiscoverGenre = onSelectDiscoverGenre,
                    onLoadMore = onLoadMoreCatalogs,
                    providerErrors = catalogErrors,
                    onRetryCatalog = onRetryCatalog,
                    onPlayMedia = onPlayMedia,
                    dynamicBackgroundEnabled = dynamicBackgroundEnabled,
                    onOpenMenu = { showingDrawer = true }
                )
                AtelierNavTabId.SEARCH -> {
                    val openExtensionsFromSearch = {
                        settingsInitialRouteName = AuraSettingsRoute.EXTENSIONS_HUB.name
                        showingSettings = true
                    }
                    if (searchTabContent != null) {
                        searchTabContent(openExtensionsFromSearch)
                    } else {
                        AnisuSearchScreen(
                            uiState = searchUiState,
                            settings = settings,
                            onQueryChange = onSearchQueryChange,
                            onSelectCategory = onSelectSearchCategory,
                            onSearchSubmit = onSearchSubmit,
                            onOpenDetails = onOpenDetails,
                            onToggleProviderFilter = onToggleSearchProviderFilter,
                            onClearProviderFilters = onClearSearchProviderFilters,
                            onOpenGenre = onOpenSearchGenre,
                            onCloseGenre = onCloseSearchGenre,
                            onClearRecentSearches = onClearRecentSearches,
                            onRemoveRecentSearch = onRemoveRecentSearch,
                            onOpenExtensions = openExtensionsFromSearch
                        )
                    }
                }
                AtelierNavTabId.READER -> AuraReaderHubScreen(
                    settings = settings,
                    onOpenSources = {
                        settingsInitialRouteName = AuraSettingsRoute.MANGA_NOVEL_HUB.name
                        showingSettings = true
                    },
                    onOpenManga = onOpenManga,
                    onOpenNovel = onOpenNovel,
                    onOpenMangaProvider = onOpenMangaProvider,
                    onOpenNovelProvider = onOpenNovelProvider,
                    onContinueNovelChapter = onContinueNovelChapter
                )
                AtelierNavTabId.SCHEDULE -> {
                    val newsClient = remember(okHttpClient) { okHttpClient ?: OkHttpClient() }
                    ScheduleOrNewsHostScreen(
                        okHttpClient = newsClient,
                        onOpenArticleUrl = { articleUrl ->
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(articleUrl))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }.onFailure {
                                Toast.makeText(context, "Could not open article link", Toast.LENGTH_SHORT).show()
                            }
                        }
                    ) {
                        AnisuScheduleScreen(
                            scheduleItems = scheduleItems,
                            settings = settings,
                            onToggleNotify = onToggleScheduleNotify,
                            onOpenItem = { sched ->
                                onOpenDetails(
                                    MediaSummary(
                                        id = sched.id,
                                        providerId = sched.providerId,
                                        providerName = "TMDB",
                                        title = sched.title,
                                        url = sched.url,
                                        posterUrl = sched.posterUrl,
                                        backdropUrl = sched.backdropUrl,
                                        rating = sched.rating
                                    )
                                )
                            }
                        )
                    }
                }
                AtelierNavTabId.PROFILE -> AnisuProfileScreen(
                    profileName = profileName,
                    activeProfile = activeProfile,
                    connectedProviderLabel = connectedProviderLabel,
                    appVersionName = appVersionName,
                    favorites = favorites,
                    watching = watching,
                    planning = planning,
                    completed = completed,
                    dropped = dropped,
                    settings = settings,
                    onOpenIntegrationsConnect = {
                        settingsInitialRouteName = AuraSettingsRoute.INTEGRATIONS_AUTH.name
                        showingSettings = true
                    },
                    onUpdateProfile = onUpdateProfile,
                    onOpenDownloads = onOpenDownloads,
                    onOpenMusic = { showingMusicOverlay = true },
                    onOpenIptv = onOpenIptv,
                    onOpenSettings = {
                        settingsInitialRouteName = AuraSettingsRoute.ROOT.name
                        showingSettings = true
                    },
                    onOpenUpdates = {
                        settingsInitialRouteName = AuraSettingsRoute.UPDATES.name
                        showingSettings = true
                    },
                    onOpenEntry = { entry ->
                        onOpenDetails(
                            MediaSummary(
                                id = entry.mediaId,
                                providerId = entry.providerId,
                                providerName = entry.providerName,
                                title = entry.title,
                                url = entry.url,
                                type = entry.type,
                                posterUrl = entry.posterUrl
                            )
                        )
                    },
                    catalogRows = catalogRows,
                    activeProviderName = activeProviderName,
                    onOpenCommunity = {
                        settingsInitialRouteName = AuraSettingsRoute.KIZAKU_COMMUNITY.name
                        showingSettings = true
                    },
                    initialLibraryOverlay = profileInitialOverlay,
                    onConsumeInitialLibraryOverlay = { profileInitialOverlay = null },
                    libraryHistory = libraryHistory,
                    mangaProgress = mangaProgress
                )
                AtelierNavTabId.EXTENSIONS -> AnisuSettingsHubScreen(
                    settings = settings,
                    currentUiLayoutMode = currentUiLayoutMode,
                    connectedAccountSummary = connectedProviderLabel,
                    appVersionName = appVersionName,
                    onUpdateSettings = onUpdateSettings,
                    onSelectUiLayoutMode = onSelectUiLayoutMode,
                    onOpenIntegrations = {
                        settingsInitialRouteName = AuraSettingsRoute.INTEGRATIONS_AUTH.name
                        showingSettings = true
                    },
                    onOpenExtensions = {},
                    onCheckForUpdates = onCheckForUpdates,
                    onCreateBackup = onCreateBackup,
                    onRestoreBackup = onRestoreBackup,
                    onClearDetailsCache = onClearDetailsCache,
                    onBack = { selectedTabName = AtelierNavTabId.HOME.name },
                    initialRoute = AuraSettingsRoute.EXTENSIONS_HUB,
                    updatesOverview = updatesOverview,
                    isLoadingUpdatesOverview = isLoadingUpdatesOverview,
                    onRefreshUpdatesOverview = onRefreshUpdatesOverview,
                    activeProfile = activeProfile,
                    onOpenSearchForPick = onOpenSearchForPick,
                    catalogRows = catalogRows,
                    activeProviderName = activeProviderName,
                    downloadManager = downloadManager,
                    animeCount = trackedAnimeCount
                )
                AtelierNavTabId.MUSIC -> AuraMusicScreen(
                    activeProfile = activeProfile,
                    settings = settings,
                    onClose = { selectedTabName = AtelierNavTabId.HOME.name },
                    onOpenStudioEqualizer = {
                        settingsInitialRouteName = AuraSettingsRoute.MUSIC_EQUALIZER.name
                        showingSettings = true
                    },
                    modifier = Modifier.fillMaxSize()
                )
                AtelierNavTabId.IPTV -> {
                    LaunchedEffect(Unit) {
                        onOpenIptv()
                        selectedTabName = AtelierNavTabId.HOME.name
                    }
                    AnisuHomeScreen(
                        heroItems = heroItems,
                        catalogRows = catalogRows,
                        favoriteIds = favoriteIds,
                        settings = settings,
                        onOpenDetails = onOpenDetails,
                        onToggleFavorite = onToggleFavorite,
                        onOpenNotifications = { showingNotifications = true },
                        heroDetails = heroDetails,
                        onRequestHeroDetails = onRequestHeroDetails,
                        activeProviderName = activeProviderName,
                        onOpenProviderPicker = onOpenProviderPicker,
                        unreadNotificationCount = unreadCount,
                        isLoading = isCatalogLoading,
                        providerErrors = catalogErrors,
                        onRetryCatalog = onRetryCatalog,
                        onPlayMedia = onPlayMedia,
                        dynamicBackgroundEnabled = dynamicBackgroundEnabled
                    )
                }
            }

            // Configurable Aura Glass / Dynamic Capsule / Edge Dock Bottom Navigation Bar
            // Extensions, IPTV & Music stay hidden by default and appear once enabled in Dock & Interface Forge.
            AtelierConfigurableNavBar(
                selectedTab = selectedTab,
                onSelectTab = { tapped ->
                    if (tapped == AtelierNavTabId.IPTV) {
                        onOpenIptv()
                    } else {
                        selectedTabName = tapped.name
                    }
                },
                settings = settings,
                hidden = scrollState.isNavHidden || showingNotifications || showingMusicOverlay || showingDrawer,
                modifier = Modifier.align(Alignment.BottomCenter),
                navBarStyle = navBarStyle,
                navBarGlassGlow = navBarGlassGlow
            )
        }

        // Home hamburger menu: scrim first, then the panel sliding in from the left
        val drawerVisible = showingDrawer && !showingSettings && selectedTab == AtelierNavTabId.HOME
        val openDiscovery: (HomeDrawerDiscovery) -> Unit = { request ->
            showingDrawer = false
            drawerQuery = ""
            onDrawerDiscover(request)
            selectedTabName = AtelierNavTabId.SEARCH.name
        }
        val searchCategory = when (drawerCategory) {
            DiscoverCategory.TV_SHOWS -> SearchContentCategory.SERIES
            DiscoverCategory.ANIME -> SearchContentCategory.ANIME
            DiscoverCategory.MOVIES, DiscoverCategory.FOR_YOU -> SearchContentCategory.MOVIES
        }
        BackHandler(enabled = drawerVisible) { showingDrawer = false }

        AnimatedVisibility(
            visible = drawerVisible,
            enter = fadeIn(animationSpec = tween(200)),
            exit = fadeOut(animationSpec = tween(170))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.60f))
                    .pointerInput(Unit) { detectTapGestures { showingDrawer = false } }
            )
        }
        AnimatedVisibility(
            visible = drawerVisible,
            enter = slideInHorizontally(animationSpec = tween(240)) { -it },
            exit = slideOutHorizontally(animationSpec = tween(180)) { -it }
        ) {
            val drawerSelectedCategory = when (activeDiscoverType) {
                HomeDiscoverType.MOVIES -> DiscoverCategory.MOVIES
                HomeDiscoverType.TV_SHOWS -> DiscoverCategory.TV_SHOWS
                HomeDiscoverType.ANIME -> DiscoverCategory.ANIME
                HomeDiscoverType.FOR_YOU -> DiscoverCategory.FOR_YOU
                null -> null
            }
            KestrelHomeDrawerContent(
                tmdbConnected = tmdbConnected,
                selectedCategory = drawerSelectedCategory,
                selectedGenre = activeDiscoverGenre?.name,
                availableGenres = DefaultHomeGenreFilters.map { it.name },
                searchQuery = drawerQuery,
                appVersionName = appVersionName,
                onSearchQueryChange = { drawerQuery = it },
                onSelectCategory = { cat ->
                    if (cat != null) drawerCategory = cat
                    showingDrawer = false
                    onSelectDiscoverFilter(cat?.toHomeDiscoverType(), activeDiscoverGenre)
                },
                onSelectGenre = { genreName ->
                    val matchedGenre = genreName?.let { name ->
                        DefaultHomeGenreFilters.firstOrNull { it.name.equals(name, ignoreCase = true) }
                    }
                    showingDrawer = false
                    val nextType = activeDiscoverType ?: if (matchedGenre != null) HomeDiscoverType.FOR_YOU else null
                    onSelectDiscoverFilter(nextType, matchedGenre)
                },
                onOpenLibraryDestination = { dest ->
                    showingDrawer = false
                    when (dest) {
                        DrawerLibraryDestination.CONTINUE_WATCHING -> {
                            profileInitialOverlay = ProfileLibraryOverlay.CONTINUE
                            selectedTabName = AtelierNavTabId.PROFILE.name
                        }
                        DrawerLibraryDestination.WATCHLIST -> {
                            profileInitialOverlay = ProfileLibraryOverlay.MY_LIST
                            selectedTabName = AtelierNavTabId.PROFILE.name
                        }
                        DrawerLibraryDestination.HISTORY -> {
                            profileInitialOverlay = ProfileLibraryOverlay.COLLECTION
                            selectedTabName = AtelierNavTabId.PROFILE.name
                        }
                        DrawerLibraryDestination.DOWNLOADS -> {
                            onOpenDownloads()
                        }
                    }
                },
                onOpenMusic = {
                    showingDrawer = false
                    showingMusicOverlay = true
                },
                onOpenIptv = {
                    showingDrawer = false
                    onOpenIptv()
                },
                onOpenExtensions = {
                    showingDrawer = false
                    settingsInitialRouteName = AuraSettingsRoute.EXTENSIONS_HUB.name
                    showingSettings = true
                },
                onOpenConnectApi = {
                    showingDrawer = false
                    settingsInitialRouteName = AuraSettingsRoute.INTEGRATIONS_AUTH.name
                    showingSettings = true
                },
                onOpenLibrary = {
                    showingDrawer = false
                    selectedTabName = AtelierNavTabId.PROFILE.name
                },
                onOpenProfile = {
                    showingDrawer = false
                    selectedTabName = AtelierNavTabId.PROFILE.name
                },
                onOpenSettings = {
                    showingDrawer = false
                    settingsInitialRouteName = AuraSettingsRoute.ROOT.name
                    showingSettings = true
                },
                onOpenHelp = {
                    showingDrawer = false
                    showDrawerHelpDialog = true
                },
                onOpenOfficialSite = {
                    showingDrawer = false
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/1mjoker/Kestrel"))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }.onFailure {
                        Toast.makeText(context, "Could not open official site", Toast.LENGTH_SHORT).show()
                    }
                },
                onOpenDiscord = {
                    showingDrawer = false
                    val broadcast = KizakuLiveSignalStore.state.value.payload
                    val communityUrl = broadcast?.discordUrl?.takeIf {
                        it.startsWith("http", ignoreCase = true) && !it.contains("your_discord_invite")
                    } ?: broadcast?.telegramUrl?.takeIf { it.startsWith("http", ignoreCase = true) }
                        ?: "https://t.me/KiazkuOfficials"
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse(communityUrl))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }.onFailure {
                        Toast.makeText(context, "Could not open community link", Toast.LENGTH_SHORT).show()
                    }
                },
                // Swallow taps on the panel so they do not reach the scrim behind it
                modifier = Modifier.pointerInput(Unit) { detectTapGestures { } },
                onSubmitSearch = {
                    val query = drawerQuery.trim()
                    if (query.isNotEmpty()) {
                        openDiscovery(HomeDrawerDiscovery(searchCategory, query = query))
                    }
                }
            )
        }

        // Standalone Liquid Glass Aura Music experience launched from Profile
        AnimatedVisibility(
            visible = showingMusicOverlay && !showingSettings,
            enter = fadeIn(animationSpec = tween(220)) +
                slideInVertically(
                    animationSpec = spring(
                        dampingRatio = 0.82f,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ) { it / 10 },
            exit = fadeOut(animationSpec = tween(170)) +
                slideOutVertically(animationSpec = tween(170)) { it / 10 }
        ) {
            AuraMusicScreen(
                activeProfile = activeProfile,
                settings = settings,
                onClose = { showingMusicOverlay = false },
                onOpenStudioEqualizer = {
                    showingMusicOverlay = false
                    settingsInitialRouteName = AuraSettingsRoute.MUSIC_EQUALIZER.name
                    showingSettings = true
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        if (showDrawerHelpDialog) {
            AlertDialog(
                onDismissRequest = { showDrawerHelpDialog = false },
                title = { Text("Kizaku Help") },
                text = {
                    Text(
                        "• Tap Movies, TV shows, Anime, For you, or any Genre in the drawer to load live catalogs from Stremio TMDB, Anime Kitsu & your Personal TMDB API key directly on Home.\n" +
                            "• Pull down on Home to refresh or scroll to the bottom to load more pages.\n" +
                            "• Add your Personal TMDB API Key inside Integrations Auth for unlocked TMDB rows."
                    )
                },
                confirmButton = {
                    TextButton(onClick = { showDrawerHelpDialog = false }) {
                        Text("Got it")
                    }
                }
            )
        }

        // Smooth animated Aura Notifications Inbox Overlay (NO legacy settings toggles)
        AnimatedVisibility(
            visible = showingNotifications,
            enter = fadeIn(animationSpec = tween(220)) +
                slideInVertically(
                    animationSpec = spring(
                        dampingRatio = 0.82f,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ) { it / 12 } +
                scaleIn(initialScale = 0.96f, animationSpec = tween(220)),
            exit = fadeOut(animationSpec = tween(170)) +
                slideOutVertically(animationSpec = tween(170)) { it / 14 } +
                scaleOut(targetScale = 0.97f, animationSpec = tween(170))
        ) {
            AuraNotificationsOverlay(
                settings = settings,
                preferences = notificationPreferences,
                notifications = notificationHistory,
                onEnableNotifications = onEnableNotifications,
                onClearAll = onClearNotifications,
                onOpenTarget = { route ->
                    showingNotifications = false
                    if (route.isNotBlank()) onOpenNotificationTarget(route)
                },
                onBack = { showingNotifications = false }
            )
        }
    }
}

/**
 * Clean Aura Glass Notifications Inbox:
 * - If notifications are disabled (either system permission missing on API 33+ or toggle off),
 *   prompts the user with an "Enable Notifications" action.
 * - Once enabled, displays ONLY actual notifications (or "No notifications yet" when empty) —
 *   no repo/plugin/release configuration toggles cluttering the inbox.
 */
@Composable
private fun AuraNotificationsOverlay(
    settings: AnisuUiRedesignSettings,
    preferences: NotificationPreferences,
    notifications: List<NotificationHistoryItem>,
    onEnableNotifications: () -> Unit,
    onClearAll: () -> Unit,
    onOpenTarget: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val accent = settings.colorSwatch.primaryColor()
    val onAccent = settings.colorSwatch.onPrimaryColor()

    var hasSystemPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasSystemPermission = granted
        if (granted) {
            onEnableNotifications()
        }
    }

    val notificationsActive = preferences.enabled && hasSystemPermission
    val dateFormatter = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }

    Box(modifier = Modifier.fillMaxSize()) {
        AtelierBackdropLayer(settings = settings)

        Column(modifier = Modifier.fillMaxSize()) {
            AnisuFrostedTopBar(
                title = "Notifications",
                onBack = onBack,
                blurSettings = settings.frostedBlur,
                trailing = {
                    if (notificationsActive && notifications.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(KestrelTheme.colors.surfaceHigh)
                                .clickable(onClick = onClearAll)
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteSweep,
                                    contentDescription = "Clear notifications",
                                    tint = KestrelTheme.colors.textPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Clear",
                                    color = KestrelTheme.colors.textPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            )

            if (!notificationsActive) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AnisuFrostedCard(
                        blurSettings = settings.frostedBlur,
                        shape = RoundedCornerShape(26.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(accent.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.NotificationsOff,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(30.dp)
                                )
                            }

                            Text(
                                text = "Notifications are off",
                                color = KestrelTheme.colors.textPrimary,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )

                            Text(
                                text = "Enable notifications so we can alert you when new episodes release for titles you follow.",
                                color = KestrelTheme.colors.textSecondary,
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                textAlign = TextAlign.Center
                            )

                            Spacer(Modifier.height(6.dp))

                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(accent)
                                    .clickable {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasSystemPermission) {
                                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            onEnableNotifications()
                                        }
                                    }
                                    .padding(horizontal = 28.dp, vertical = 13.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.NotificationsActive,
                                        contentDescription = null,
                                        tint = onAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Enable Notifications",
                                        color = onAccent,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (notifications.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(KestrelTheme.colors.surfaceHigh),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Notifications,
                                contentDescription = null,
                                tint = KestrelTheme.colors.textSecondary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Text(
                            text = "No notifications yet",
                            color = KestrelTheme.colors.textPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Tap Notify on any show or anime and new episode alerts will appear here.",
                            color = KestrelTheme.colors.textSecondary,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(notifications, key = { it.id }) { item ->
                        AnisuFrostedCard(
                            blurSettings = settings.frostedBlur,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = item.targetRoute.isNotBlank()) {
                                    onOpenTarget(item.targetRoute)
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (!item.imageUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = item.imageUrl,
                                        contentDescription = item.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color(0xFF1A1E26))
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(CircleShape)
                                            .background(accent.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.NotificationsActive,
                                            contentDescription = null,
                                            tint = accent,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = item.title,
                                        color = KestrelTheme.colors.textPrimary,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = item.message,
                                        color = KestrelTheme.colors.textSecondary,
                                        fontSize = 13.sp,
                                        lineHeight = 18.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = dateFormatter.format(Date(item.timestampEpochMs)),
                                        color = KestrelTheme.colors.textMuted,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}


private const val ALL_GENRES_LABEL = "All"

@Composable
private fun AuraReaderHubScreen(
    settings: AnisuUiRedesignSettings,
    onOpenSources: () -> Unit,
    onOpenManga: (MangaSummary) -> Unit,
    onOpenNovel: (MangaSummary) -> Unit,
    onOpenMangaProvider: (sourceId: String, sourceName: String) -> Unit = { _, _ -> },
    onOpenNovelProvider: (sourceId: String, sourceName: String) -> Unit = { _, _ -> },
    onContinueNovelChapter: (extensionId: String, sourceId: String, novelUrl: String, chapterUrl: String) -> Unit
) {
    var readerMode by rememberSaveable { mutableStateOf(0) } // 0 = Manga, 1 = Novel

    // Ensure ZERO purple/violet effects in Manga & Novel interfaces while respecting Kestrel's theme
    val readerSettings = remember(settings) {
        when (settings.colorSwatch) {
            AnisuColorSwatch.VIOLET,
            AnisuColorSwatch.INDIGO,
            AnisuColorSwatch.CYBER_INDIGO,
            AnisuColorSwatch.SAKURA_BLOOM -> settings.copy(colorSwatch = AnisuColorSwatch.WHITE)
            else -> settings
        }
    }
    val accent = readerSettings.colorSwatch.primaryColor()
    val onAccent = readerSettings.colorSwatch.onPrimaryColor()

    val baseColors = KestrelTheme.colors
    val syncedReaderColors = remember(baseColors, accent, onAccent) {
        val isPurpleMode = baseColors.themeMode == AppThemeMode.PURPLE
        val resolvedAccent = if (baseColors.isLightTheme && readerSettings.colorSwatch == AnisuColorSwatch.WHITE) {
            Color(0xFF0F172A)
        } else {
            accent
        }
        val resolvedOnAccent = if (baseColors.isLightTheme && readerSettings.colorSwatch == AnisuColorSwatch.WHITE) {
            Color.White
        } else {
            onAccent
        }
        baseColors.copy(
            canvas = if (isPurpleMode) Color(0xFF000000) else baseColors.canvas,
            surfaceLow = if (isPurpleMode) Color(0xFF111216) else baseColors.surfaceLow,
            surface = if (isPurpleMode) Color(0xFF181920) else baseColors.surface,
            surfaceHigh = if (isPurpleMode) Color(0xFF22242E) else baseColors.surfaceHigh,
            borderSubtle = if (isPurpleMode) Color(0xFF262834) else baseColors.borderSubtle,
            borderStrong = if (isPurpleMode) Color(0xFF3A3E50) else baseColors.borderStrong,
            accent = resolvedAccent,
            onAccent = resolvedOnAccent,
            accentDim = resolvedAccent.copy(alpha = 0.16f),
            accentBorder = resolvedAccent.copy(alpha = 0.45f),
            accentAmber = resolvedAccent,
            accentAmberDim = resolvedAccent.copy(alpha = 0.20f),
            themeMode = if (isPurpleMode) AppThemeMode.BLACK else baseColors.themeMode
        )
    }

    CompositionLocalProvider(LocalKestrelColors provides syncedReaderColors) {
        val isLight = syncedReaderColors.isLightTheme
        val pillBg = if (isLight) syncedReaderColors.surfaceLow else Color.White.copy(alpha = 0.08f)
        val pillBorder = if (isLight) syncedReaderColors.borderSubtle else Color.White.copy(alpha = 0.14f)
        val idleTextColor = if (isLight) syncedReaderColors.textSecondary else Color.White.copy(alpha = 0.78f)
        val sourcesTextColor = if (isLight) syncedReaderColors.textPrimary else Color.White

        Box(modifier = Modifier.fillMaxSize().background(syncedReaderColors.canvas)) {
            if (!isLight) {
                AnisuAmbientCirclesBackground(settings = readerSettings)
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(if (isLight) syncedReaderColors.canvas else Color.Transparent)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (isLight) syncedReaderColors.canvas else Color.Transparent)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(pillBg)
                            .border(1.dp, pillBorder, CircleShape)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf("Manga", "Novel").forEachIndexed { idx, label ->
                            val active = readerMode == idx
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (active) syncedReaderColors.accent else Color.Transparent)
                                    .clickable { readerMode = idx }
                                    .padding(horizontal = 16.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = label,
                                    color = if (active) syncedReaderColors.onAccent else idleTextColor,
                                    fontSize = 13.5.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .height(38.dp)
                            .clip(CircleShape)
                            .background(pillBg)
                            .border(1.dp, pillBorder, CircleShape)
                            .clickable(onClick = onOpenSources)
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Extension,
                                contentDescription = "Manage Extensions",
                                tint = syncedReaderColors.accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Manage",
                                color = sourcesTextColor,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    NextFramePage(key = readerMode) {
                        if (readerMode == 0) {
                            MangaScreen(
                                onOpenMangaSourceSettings = onOpenSources,
                                onOpenManga = onOpenManga,
                                onOpenProvider = onOpenMangaProvider,
                                appDeviceMode = AppDeviceMode.PHONE,
                                includeStatusBarPadding = false,
                                showTopHeader = false
                            )
                        } else {
                            NovelCatalogScreen(
                                onOpenNovelSources = onOpenSources,
                                onOpenNovel = onOpenNovel,
                                onContinueChapter = onContinueNovelChapter,
                                onOpenProvider = onOpenNovelProvider,
                                includeStatusBarPadding = false,
                                showTopHeader = false
                            )
                        }
                    }
                }
            }
        }
    }
}
