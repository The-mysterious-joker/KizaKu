// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.music.ui

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PlaylistPlay
import androidx.compose.material.icons.outlined.Radio
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.kestrel.core.designsystem.KestrelTheme
import com.kestrel.core.designsystem.rememberKestrelFling
import com.kestrel.core.designsystem.rememberKestrelImageRequest
import com.kestrel.core.designsystem.tvFocusable
import com.kestrel.domain.model.DownloadStatus
import com.kestrel.domain.model.DownloadTask
import com.kestrel.domain.model.StreamMetadataParser
import com.kestrel.feature.music.model.MusicCardItem
import com.kestrel.feature.music.model.MusicCollectionDetail
import com.kestrel.feature.music.model.MusicItemType
import com.kestrel.feature.music.model.MusicMoodChip
import com.kestrel.feature.music.model.MusicPlayerUiState
import com.kestrel.feature.music.model.MusicSearchFilter
import com.kestrel.feature.music.model.MusicShelf
import com.kestrel.feature.music.model.MusicTrack
import com.kestrel.feature.music.viewmodel.MusicBrowseUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class TvMusicNavTab(val label: String) {
    HOME("Home"),
    BROWSE("Browse"),
    PLAYLISTS("Playlists"),
    RADIO("Radio"),
    LIBRARY("Library"),
    SEARCH("Search")
}

private data class TvMusicBrowseCategory(
    val title: String,
    val query: String,
    val startColor: Color,
    val endColor: Color,
    val icon: ImageVector
)

private val TvBrowseCategoryRows: List<List<TvMusicBrowseCategory>> = listOf(
    listOf(
        TvMusicBrowseCategory("All Music", "Top Hits 2025", Color(0xFF5D462C), Color(0xFF221A12), Icons.Outlined.MusicNote),
        TvMusicBrowseCategory("Hip-Hop/Rap", "Hip Hop Hits", Color(0xFF5A1E24), Color(0xFF210E12), Icons.Outlined.GraphicEq),
        TvMusicBrowseCategory("Pop", "Pop Hits", Color(0xFF2B245B), Color(0xFF14132B), Icons.Outlined.Album),
        TvMusicBrowseCategory("Electronic", "Electronic Dance Mix", Color(0xFF1A4E55), Color(0xFF0E2329), Icons.Outlined.Radio),
        TvMusicBrowseCategory("R&B/Soul", "R&B Soul Classics", Color(0xFF5C1D28), Color(0xFF220D14), Icons.Outlined.Favorite)
    ),
    listOf(
        TvMusicBrowseCategory("House", "Deep House Mix", Color(0xFF4F3823), Color(0xFF1D1712), Icons.Outlined.GraphicEq),
        TvMusicBrowseCategory("Rock", "Modern Rock Anthems", Color(0xFF2A313D), Color(0xFF12161E), Icons.Outlined.LibraryMusic),
        TvMusicBrowseCategory("Latin", "Latin Pop Top", Color(0xFF8C3F23), Color(0xFF331810), Icons.Outlined.PlaylistPlay),
        TvMusicBrowseCategory("Indie", "Indie Chill Mix", Color(0xFF3B1F54), Color(0xFF171026), Icons.Outlined.Explore),
        TvMusicBrowseCategory("Jazz & Blues", "Late Night Jazz Blues", Color(0xFF184A5E), Color(0xFF0E202C), Icons.Outlined.MusicNote)
    )
)

private val TvRecommendedSearchTags = listOf(
    "Sia",
    "Justice",
    "Lo-Fi",
    "Synthwave",
    "Anime OST",
    "Pop",
    "Electronic",
    "R&B/Soul",
    "House",
    "Rock",
    "Indie"
)

private fun tvMusicGlassPanelBrush(focused: Boolean = false): Brush = Brush.verticalGradient(
    colors = if (focused) {
        listOf(
            Color(0xFF333C49).copy(alpha = 0.88f),
            Color(0xFF1E242E).copy(alpha = 0.82f)
        )
    } else {
        listOf(
            Color(0xFF1B212A).copy(alpha = 0.78f),
            Color(0xFF10141C).copy(alpha = 0.74f)
        )
    }
)

private fun tvMusicGlassPillBrush(focused: Boolean, selected: Boolean): Brush = Brush.verticalGradient(
    colors = when {
        focused && selected -> listOf(
            Color.White.copy(alpha = 0.34f),
            Color.White.copy(alpha = 0.18f)
        )
        focused -> listOf(
            Color.White.copy(alpha = 0.26f),
            Color.White.copy(alpha = 0.12f)
        )
        selected -> listOf(
            Color.White.copy(alpha = 0.22f),
            Color.White.copy(alpha = 0.10f)
        )
        else -> listOf(
            Color(0xFF1E242F).copy(alpha = 0.76f),
            Color(0xFF131720).copy(alpha = 0.72f)
        )
    }
)

private fun tvMusicGlassSearchBarBrush(focused: Boolean): Brush = Brush.verticalGradient(
    colors = if (focused) {
        listOf(
            Color.White.copy(alpha = 0.24f),
            Color.White.copy(alpha = 0.13f)
        )
    } else {
        listOf(
            Color.White.copy(alpha = 0.14f),
            Color(0xFF141A22).copy(alpha = 0.78f)
        )
    }
)

private fun tvMusicGlassSurfaceBrush(focused: Boolean): Brush = Brush.verticalGradient(
    colors = if (focused) {
        listOf(
            Color.White.copy(alpha = 0.20f),
            Color(0xFF222A35).copy(alpha = 0.86f)
        )
    } else {
        listOf(
            Color(0xFF1A2029).copy(alpha = 0.76f),
            Color(0xFF11161E).copy(alpha = 0.72f)
        )
    }
)

@Composable
fun TvMusicScreen(
    browseState: MusicBrowseUiState,
    playerState: MusicPlayerUiState,
    onSelectChip: (MusicMoodChip) -> Unit,
    onToggleOfflineMode: () -> Unit,
    onSetSearchActive: (Boolean) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectSearchFilter: (MusicSearchFilter) -> Unit,
    onSelectSearchSuggestion: (String) -> Unit = {},
    onSubmitSearch: () -> Unit,
    onCardClick: (MusicCardItem, List<MusicCardItem>) -> Unit,
    onPlayTrack: (MusicTrack, List<MusicTrack>, String) -> Unit,
    onPlayOffline: (DownloadTask) -> Unit,
    onDownloadTrack: (MusicTrack) -> Unit,
    onDownloadCollection: (MusicCollectionDetail) -> Unit,
    onDeleteDownload: (String) -> Unit,
    onCloseDetail: () -> Unit,
    onSelectEchoProvider: (String?) -> Unit = {},
    onOpenPlayer: () -> Unit,
    onRefresh: () -> Unit,
    onLoadMoreHome: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = KestrelTheme.colors
    var currentTab by remember { mutableStateOf(TvMusicNavTab.HOME) }

    LaunchedEffect(browseState.searchActive, browseState.offlineOnlyMode) {
        currentTab = when {
            browseState.searchActive -> TvMusicNavTab.SEARCH
            browseState.offlineOnlyMode && currentTab != TvMusicNavTab.LIBRARY -> TvMusicNavTab.LIBRARY
            !browseState.searchActive && currentTab == TvMusicNavTab.SEARCH -> TvMusicNavTab.HOME
            else -> currentTab
        }
    }

    if (browseState.activeDetail != null) {
        BackHandler { onCloseDetail() }
    } else if (browseState.searchActive) {
        BackHandler {
            onSetSearchActive(false)
            currentTab = TvMusicNavTab.HOME
        }
    } else if (currentTab != TvMusicNavTab.HOME) {
        BackHandler {
            if (browseState.offlineOnlyMode) onToggleOfflineMode()
            currentTab = TvMusicNavTab.HOME
        }
    }

    val downloadedVideoIds = remember(browseState.downloadedTracks) {
        browseState.downloadedTracks.map { it.videoId }.toSet()
    }
    val downloadingVideoIds = remember(browseState.downloads) {
        browseState.downloads
            .filter { it.status == DownloadStatus.DOWNLOADING || it.status == DownloadStatus.QUEUED }
            .map { it.mediaId }
            .toSet()
    }

    var focusedHeroCard by remember { mutableStateOf<MusicCardItem?>(null) }
    val defaultHeroCard = remember(browseState.shelves) {
        browseState.shelves.firstOrNull { !it.isTwoColumnCompactList && it.items.isNotEmpty() }?.items?.firstOrNull()
            ?: browseState.shelves.firstOrNull { it.items.isNotEmpty() }?.items?.firstOrNull()
    }
    val heroCard = focusedHeroCard ?: defaultHeroCard
    val heroShelf = remember(browseState.shelves, heroCard) {
        browseState.shelves.firstOrNull { shelf ->
            heroCard != null && shelf.items.any { it.id == heroCard.id }
        }
    }

    val listState = rememberLazyListState()

    var clockText by remember {
        mutableStateOf(SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date()))
    }
    LaunchedEffect(Unit) {
        while (true) {
            clockText = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
            delay(20_000L)
        }
    }

    LaunchedEffect(
        listState,
        browseState.searchActive,
        browseState.offlineOnlyMode,
        browseState.hasMoreHome,
        browseState.isLoadingMoreHome,
        browseState.shelves.size,
        currentTab
    ) {
        if (browseState.searchActive ||
            browseState.offlineOnlyMode ||
            !browseState.hasMoreHome ||
            currentTab == TvMusicNavTab.LIBRARY
        ) {
            return@LaunchedEffect
        }
        snapshotFlow {
            val info = listState.layoutInfo
            val total = info.totalItemsCount
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 0 && lastVisible >= total - 2
        }
            .distinctUntilChanged()
            .collect { nearBottom ->
                if (nearBottom) {
                    onLoadMoreHome()
                }
            }
    }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrEmpty()) {
                if (!browseState.searchActive) onSetSearchActive(true)
                onSelectSearchSuggestion(spoken)
            }
        }
    }
    val launchVoiceSearch: () -> Unit = {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Search artists, songs & playlists")
        }
        runCatching { voiceLauncher.launch(intent) }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0A0F16))
    ) {
        // Subtle ambient atmospheric background matching screenshots (2/18 - 6/18)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF1D2939).copy(alpha = 0.55f),
                            Color(0xFF0C121A).copy(alpha = 0.92f),
                            Color(0xFF080C12)
                        )
                    )
                )
        )

        if (browseState.activeDetail == null &&
            !browseState.searchActive &&
            currentTab == TvMusicNavTab.HOME &&
            heroCard != null &&
            heroCard.thumbnailUrl.isNotBlank()
        ) {
            Crossfade(
                targetState = heroCard.thumbnailUrl,
                animationSpec = tween(360),
                label = "tvMusicBgBleed"
            ) { url ->
                AsyncImage(
                    model = rememberKestrelImageRequest(url, width = 720, height = 405),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alpha = 0.24f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(350.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF0B1118).copy(alpha = 0.62f),
                                Color(0xFF0A0F16).copy(alpha = 0.85f),
                                Color(0xFF0A0F16)
                            )
                        )
                    )
            )
        }

        val activeDetail = browseState.activeDetail
        if (activeDetail != null) {
            TvMusicCollectionDetailView(
                detail = activeDetail,
                isLoading = browseState.isLoadingDetail,
                downloadedIds = downloadedVideoIds,
                downloadingIds = downloadingVideoIds,
                onBack = onCloseDetail,
                onPlayAll = {
                    activeDetail.tracks.firstOrNull()?.let { first ->
                        onPlayTrack(first, activeDetail.tracks, activeDetail.title)
                    }
                },
                onDownloadAll = { onDownloadCollection(activeDetail) },
                onPlayTrack = { track ->
                    onPlayTrack(track, activeDetail.tracks, activeDetail.title)
                },
                onDownloadTrack = onDownloadTrack,
                onDeleteDownloadByVideoId = { videoId ->
                    browseState.downloads.firstOrNull { it.mediaId == videoId }?.let { task ->
                        onDeleteDownload(task.id)
                    }
                },
                onOpenSubCard = { card -> onCardClick(card, emptyList()) }
            )
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                flingBehavior = rememberKestrelFling(),
                contentPadding = PaddingValues(top = 18.dp, bottom = 34.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Top Navigation Bar: ♪ MUSIC  |  Home  Browse  Playlists  Radio  Library  Search 🔍  |  8:22 PM  [NowPlaying / Library / Refresh]
                item(key = "tv_music_nav_header") {
                    TvMusicTopNavBar(
                        currentTab = currentTab,
                        clockText = clockText,
                        playerState = playerState,
                        downloadedCount = browseState.downloadedTracks.size,
                        onSelectTab = { tab ->
                            currentTab = tab
                            when (tab) {
                                TvMusicNavTab.HOME -> {
                                    if (browseState.searchActive) onSetSearchActive(false)
                                    if (browseState.offlineOnlyMode) onToggleOfflineMode()
                                    browseState.chips.firstOrNull { it.id == "home" }?.let(onSelectChip)
                                }
                                TvMusicNavTab.BROWSE -> {
                                    if (browseState.searchActive) onSetSearchActive(false)
                                    if (browseState.offlineOnlyMode) onToggleOfflineMode()
                                    val browseChip = browseState.chips.firstOrNull {
                                        it.id == "explore" || it.title.equals("Explore", true)
                                    } ?: MusicMoodChip(id = "explore", title = "Explore", browseId = "FEmusic_explore")
                                    onSelectChip(browseChip)
                                }
                                TvMusicNavTab.PLAYLISTS -> {
                                    if (browseState.searchActive) onSetSearchActive(false)
                                    if (browseState.offlineOnlyMode) onToggleOfflineMode()
                                }
                                TvMusicNavTab.RADIO -> {
                                    if (browseState.searchActive) onSetSearchActive(false)
                                    if (browseState.offlineOnlyMode) onToggleOfflineMode()
                                    val chartsChip = browseState.chips.firstOrNull {
                                        it.id == "charts" || it.title.equals("Charts", true)
                                    }
                                    if (chartsChip != null) onSelectChip(chartsChip)
                                }
                                TvMusicNavTab.LIBRARY -> {
                                    if (browseState.searchActive) onSetSearchActive(false)
                                }
                                TvMusicNavTab.SEARCH -> {
                                    if (browseState.offlineOnlyMode) onToggleOfflineMode()
                                    onSetSearchActive(true)
                                }
                            }
                        },
                        onOpenPlayer = onOpenPlayer,
                        onRefresh = onRefresh
                    )
                }

                // Echo Extension Provider switcher pill row when Echo Music providers are installed
                if (browseState.echoProviders.isNotEmpty()) {
                    item(key = "tv_music_echo_providers") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 36.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            item(key = "tv_echo_ytm") {
                                TvMusicGlassChip(
                                    label = "YouTube Music",
                                    selected = browseState.selectedEchoProviderId == null,
                                    onClick = { onSelectEchoProvider(null) }
                                )
                            }
                            items(browseState.echoProviders, key = { "tv_echo_${it.id}" }) { provider ->
                                TvMusicGlassChip(
                                    label = provider.name,
                                    selected = browseState.selectedEchoProviderId == provider.id,
                                    onClick = { onSelectEchoProvider(provider.id) }
                                )
                            }
                        }
                    }
                }

                when (currentTab) {
                    TvMusicNavTab.SEARCH -> {
                        tvMusicSearchItems(
                            query = browseState.searchQuery,
                            filter = browseState.searchFilter,
                            isSearching = browseState.isSearching,
                            suggestions = browseState.searchSuggestions,
                            isShowingSuggestions = browseState.isShowingSuggestions,
                            results = browseState.searchResults,
                            downloadedIds = downloadedVideoIds,
                            onQueryChange = onSearchQueryChange,
                            onSelectSuggestion = onSelectSearchSuggestion,
                            onSelectFilter = onSelectSearchFilter,
                            onSubmit = onSubmitSearch,
                            onVoiceClick = launchVoiceSearch,
                            onFocusedCard = { focusedHeroCard = it },
                            onCardClick = onCardClick,
                            onPlayTrack = onPlayTrack,
                            onDownloadTrack = onDownloadTrack
                        )
                    }

                    TvMusicNavTab.PLAYLISTS -> {
                        tvMusicPlaylistsAndAlbumsItems(
                            browseState = browseState,
                            downloadedVideoIds = downloadedVideoIds,
                            onFocusedCard = { focusedHeroCard = it },
                            onCardClick = onCardClick,
                            onPlayTrack = onPlayTrack,
                            onRefresh = onRefresh,
                            onToggleOfflineMode = onToggleOfflineMode
                        )
                    }

                    TvMusicNavTab.LIBRARY -> {
                        tvMusicLibraryItems(
                            browseState = browseState,
                            downloadedVideoIds = downloadedVideoIds,
                            onPlayTrack = onPlayTrack,
                            onPlayOffline = onPlayOffline,
                            onDeleteDownload = onDeleteDownload,
                            onCardClick = onCardClick,
                            onFocusedCard = { focusedHeroCard = it }
                        )
                    }

                    TvMusicNavTab.BROWSE -> {
                        // Mood & Catalog Filter Chips
                        item(key = "tv_music_browse_chips") {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 36.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(browseState.chips.filterNot { it.isLocalFilter }, key = { "tv_chip_${it.id}" }) { chip ->
                                    TvMusicGlassChip(
                                        label = chip.title,
                                        selected = browseState.selectedChipId == chip.id,
                                        onClick = { onSelectChip(chip) }
                                    )
                                }
                            }
                        }

                        // Browse Categories Grid (matches 3/18 rich category cards)
                        item(key = "tv_music_browse_categories") {
                            TvMusicCategoryGrid(
                                title = "BROWSE CATEGORIES",
                                onCategoryClick = { category ->
                                    currentTab = TvMusicNavTab.SEARCH
                                    onSetSearchActive(true)
                                    onSelectSearchSuggestion(category.query)
                                }
                            )
                        }

                        tvMusicCatalogShelves(
                            browseState = browseState,
                            shelves = browseState.shelves,
                            downloadedVideoIds = downloadedVideoIds,
                            onFocusedCard = { focusedHeroCard = it },
                            onCardClick = onCardClick,
                            onPlayTrack = onPlayTrack,
                            onRefresh = onRefresh,
                            onToggleOfflineMode = onToggleOfflineMode
                        )
                    }

                    TvMusicNavTab.RADIO, TvMusicNavTab.HOME -> {
                        // Featured Spotlight Hero (matches 4/18 & 6/18)
                        if (heroCard != null) {
                            item(key = "tv_music_spotlight_hero") {
                                TvMusicSpotlightHeroCard(
                                    card = heroCard,
                                    eyebrow = buildString {
                                        append("FEATURED SPOTLIGHT")
                                        heroShelf?.title?.takeIf { it.isNotBlank() }?.let {
                                            append(" • ")
                                            append(it.uppercase(Locale.US))
                                        }
                                    },
                                    isDownloaded = heroCard.videoId != null && heroCard.videoId in downloadedVideoIds,
                                    onPlayClick = {
                                        val siblingItems = heroShelf?.items.orEmpty()
                                        onCardClick(heroCard, siblingItems)
                                    },
                                    onSecondaryClick = {
                                        val track = heroCard.toTrackOrNull()
                                        if (track != null) {
                                            onDownloadTrack(track)
                                        } else {
                                            val siblingItems = heroShelf?.items.orEmpty()
                                            onCardClick(heroCard, siblingItems)
                                        }
                                    }
                                )
                            }
                        }

                        if (browseState.isLoading && browseState.shelves.isEmpty()) {
                            item(key = "tv_music_loading") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 64.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(color = colors.accent)
                                }
                            }
                        } else if (browseState.errorMessage != null && browseState.shelves.isEmpty()) {
                            item(key = "tv_music_error") {
                                TvMusicErrorBanner(
                                    message = browseState.errorMessage.orEmpty(),
                                    hasDownloads = browseState.downloadedTracks.isNotEmpty(),
                                    onRetry = onRefresh,
                                    onOpenDownloads = { currentTab = TvMusicNavTab.LIBRARY }
                                )
                            }
                        } else {
                            val homeShelves = if (currentTab == TvMusicNavTab.RADIO) {
                                browseState.shelves.filter { shelf ->
                                    shelf.title.contains("radio", true) ||
                                        shelf.title.contains("mix", true) ||
                                        shelf.title.contains("chart", true) ||
                                        shelf.title.contains("pick", true) ||
                                        shelf.isTwoColumnCompactList
                                }.ifEmpty { browseState.shelves }
                            } else {
                                browseState.shelves
                            }

                            // 1st Wide Landscape Carousel ("MADE FOR YOU" / first visual shelf)
                            val primaryWideShelf = homeShelves.firstOrNull { !it.isTwoColumnCompactList && it.items.isNotEmpty() }
                            if (primaryWideShelf != null) {
                                item(key = "tv_home_made_for_you_${primaryWideShelf.id}") {
                                    TvMusicWideLandscapeShelf(
                                        title = primaryWideShelf.title.uppercase(Locale.US),
                                        items = primaryWideShelf.items,
                                        downloadedIds = downloadedVideoIds,
                                        onFocusedCard = { focusedHeroCard = it },
                                        onCardClick = { card -> onCardClick(card, primaryWideShelf.items) }
                                    )
                                }
                            }

                            // 2nd Compact Track Tile Shelf ("NEW RELEASES & TRENDING" / compact shelf)
                            val primaryCompactShelf = homeShelves.firstOrNull {
                                it.id != primaryWideShelf?.id && (it.isTwoColumnCompactList || it.items.any { c -> c.videoId != null })
                            }
                            if (primaryCompactShelf != null) {
                                item(key = "tv_home_compact_tracks_${primaryCompactShelf.id}") {
                                    TvMusicCompactTrackShelf(
                                        title = primaryCompactShelf.title.uppercase(Locale.US),
                                        items = primaryCompactShelf.items,
                                        downloadedIds = downloadedVideoIds,
                                        onFocusedCard = { focusedHeroCard = it },
                                        onCardClick = { card ->
                                            val track = card.toTrackOrNull()
                                            val queue = primaryCompactShelf.items.mapNotNull { it.toTrackOrNull() }
                                            if (track != null && queue.isNotEmpty()) {
                                                onPlayTrack(track, queue, primaryCompactShelf.title)
                                            } else {
                                                onCardClick(card, primaryCompactShelf.items)
                                            }
                                        }
                                    )
                                }
                            }

                            // Recently Played Compact Shelf
                            if (browseState.recentTracks.isNotEmpty()) {
                                val recentTracks = browseState.recentTracks.take(14)
                                item(key = "tv_home_recently_played") {
                                    TvMusicCompactRecentShelf(
                                        title = "RECENTLY PLAYED",
                                        tracks = recentTracks,
                                        onPlayTrack = { track ->
                                            onPlayTrack(track, recentTracks, "Recently Played")
                                        }
                                    )
                                }
                            }

                            // Remaining Shelves
                            val shownIds = setOfNotNull(primaryWideShelf?.id, primaryCompactShelf?.id)
                            val remainingShelves = homeShelves.filterNot { it.id in shownIds }
                            tvMusicCatalogShelves(
                                browseState = browseState,
                                shelves = remainingShelves,
                                downloadedVideoIds = downloadedVideoIds,
                                onFocusedCard = { focusedHeroCard = it },
                                onCardClick = onCardClick,
                                onPlayTrack = onPlayTrack,
                                onRefresh = onRefresh,
                                onToggleOfflineMode = onToggleOfflineMode,
                                skipEmptyLoading = true
                            )
                        }
                    }
                }
            }
        }

        browseState.toastMessage?.let { msg ->
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(30.dp)
                    .clip(CircleShape)
                    .background(tvMusicGlassPanelBrush(focused = true), CircleShape)
                    .border(1.dp, Color.White.copy(alpha = 0.42f), CircleShape)
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            ) {
                Text(
                    text = msg,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun TvMusicTopNavBar(
    currentTab: TvMusicNavTab,
    clockText: String,
    playerState: MusicPlayerUiState,
    downloadedCount: Int,
    onSelectTab: (TvMusicNavTab) -> Unit,
    onOpenPlayer: () -> Unit,
    onRefresh: () -> Unit
) {
    val colors = KestrelTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 36.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left Brand + Tab Navigation Strip
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.MusicNote,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.92f),
                    modifier = Modifier.size(19.dp)
                )
                Text(
                    text = "MUSIC",
                    color = Color.White,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.6.sp
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TvMusicNavTab.entries.forEach { tab ->
                    val selected = currentTab == tab
                    var focused by remember { mutableStateOf(false) }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .onFocusChanged { focused = it.isFocused || it.hasFocus }
                            .tvFocusable(
                                shape = CircleShape,
                                focusedScale = 1.04f,
                                focusedBorderColor = Color.White,
                                unfocusedBorderColor = Color.Transparent,
                                focusedBackground = Color.Transparent,
                                unfocusedBackground = Color.Transparent,
                                onClick = { onSelectTab(tab) }
                            )
                            .background(
                                brush = if (focused) {
                                    tvMusicGlassPillBrush(focused = true, selected = selected)
                                } else {
                                    SolidColor(Color.Transparent)
                                },
                                shape = CircleShape
                            )
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (tab == TvMusicNavTab.SEARCH) {
                                Icon(
                                    imageVector = Icons.Outlined.Search,
                                    contentDescription = "Search",
                                    tint = if (selected || focused) Color.White else Color.White.copy(alpha = 0.62f),
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Text(
                                text = tab.label,
                                color = if (selected || focused) Color.White else Color.White.copy(alpha = 0.64f),
                                fontSize = 13.5.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Box(
                            modifier = Modifier
                                .width(if (selected) 28.dp else 0.dp)
                                .height(2.dp)
                                .clip(CircleShape)
                                .background(if (selected) Color.White else Color.Transparent)
                        )
                    }
                }
            }
        }

        // Right Clock + Now Playing / Library / Refresh Orbs
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = clockText,
                color = Color.White.copy(alpha = 0.78f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )

            playerState.currentTrack?.let { track ->
                var npFocused by remember { mutableStateOf(false) }
                Row(
                    modifier = Modifier
                        .onFocusChanged { npFocused = it.isFocused || it.hasFocus }
                        .tvFocusable(
                            shape = CircleShape,
                            focusedScale = 1.05f,
                            focusedBorderColor = Color.White,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.24f),
                            focusedBackground = Color.Transparent,
                            unfocusedBackground = Color.Transparent,
                            onClick = onOpenPlayer
                        )
                        .background(tvMusicGlassPillBrush(npFocused, selected = true), CircleShape)
                        .padding(start = 5.dp, end = 11.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    AsyncImage(
                        model = rememberKestrelImageRequest(track.thumbnailUrl, width = 96, height = 96),
                        contentDescription = track.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1F2732))
                    )
                    Text(
                        text = track.title,
                        color = Color.White,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 120.dp)
                    )
                    Icon(
                        imageVector = Icons.Outlined.GraphicEq,
                        contentDescription = "Now Playing",
                        tint = colors.accent,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            if (downloadedCount > 0) {
                var libFocused by remember { mutableStateOf(false) }
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .onFocusChanged { libFocused = it.isFocused || it.hasFocus }
                        .tvFocusable(
                            shape = CircleShape,
                            focusedScale = 1.08f,
                            focusedBorderColor = Color.White,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.20f),
                            focusedBackground = Color.Transparent,
                            unfocusedBackground = Color.Transparent,
                            onClick = { onSelectTab(TvMusicNavTab.LIBRARY) }
                        )
                        .background(tvMusicGlassPillBrush(libFocused, currentTab == TvMusicNavTab.LIBRARY), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DownloadForOffline,
                        contentDescription = "Offline Library",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            var refFocused by remember { mutableStateOf(false) }
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .onFocusChanged { refFocused = it.isFocused || it.hasFocus }
                    .tvFocusable(
                        shape = CircleShape,
                        focusedScale = 1.08f,
                        focusedBorderColor = Color.White,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.20f),
                        focusedBackground = Color.Transparent,
                        unfocusedBackground = Color.Transparent,
                        onClick = onRefresh
                    )
                    .background(tvMusicGlassPillBrush(refFocused, selected = false), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = "Refresh Music",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun TvMusicGlassChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    leadingIcon: ImageVector? = null
) {
    var focused by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .onFocusChanged { focused = it.isFocused || it.hasFocus }
            .tvFocusable(
                shape = CircleShape,
                focusedScale = 1.05f,
                focusedBorderColor = Color.White,
                unfocusedBorderColor = if (selected) Color.White.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.18f),
                focusedBackground = Color.Transparent,
                unfocusedBackground = Color.Transparent,
                onClick = onClick
            )
            .background(tvMusicGlassPillBrush(focused = focused, selected = selected), CircleShape)
            .padding(horizontal = 15.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(14.dp)
            )
        }
        Text(
            text = label,
            color = Color.White,
            fontSize = 12.5.sp,
            fontWeight = if (selected || focused) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun TvMusicSpotlightHeroCard(
    card: MusicCardItem,
    eyebrow: String,
    isDownloaded: Boolean,
    onPlayClick: () -> Unit,
    onSecondaryClick: () -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 36.dp)
            .height(216.dp)
            .clip(shape)
            .background(tvMusicGlassPanelBrush(), shape)
            .border(1.dp, Color.White.copy(alpha = 0.16f), shape)
    ) {
        // Left-weighted full bleed hero artwork fading smoothly into frosted glass panel
        Box(
            modifier = Modifier
                .fillMaxWidth(0.58f)
                .fillMaxHeight()
                .align(Alignment.CenterStart)
        ) {
            AsyncImage(
                model = rememberKestrelImageRequest(card.thumbnailUrl, width = 900, height = 500),
                contentDescription = card.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Transparent,
                                0.55f to Color(0xFF141922).copy(alpha = 0.58f),
                                1.0f to Color(0xFF161C26).copy(alpha = 0.98f)
                            )
                        )
                    )
            )
        }

        // Right spotlight info + frosted Liquid Glass CTAs
        Column(
            modifier = Modifier
                .fillMaxWidth(0.50f)
                .fillMaxHeight()
                .align(Alignment.CenterEnd)
                .padding(horizontal = 24.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = eyebrow,
                color = Color.White.copy(alpha = 0.62f),
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.9.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = card.title,
                color = Color.White,
                fontSize = 27.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (card.subtitle.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = card.subtitle,
                    color = Color.White.copy(alpha = 0.74f),
                    fontSize = 13.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                var playFocused by remember { mutableStateOf(false) }
                Row(
                    modifier = Modifier
                        .onFocusChanged { playFocused = it.isFocused || it.hasFocus }
                        .tvFocusable(
                            shape = CircleShape,
                            focusedScale = 1.05f,
                            focusedBorderColor = Color.White,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.45f),
                            focusedBackground = Color.Transparent,
                            unfocusedBackground = Color.Transparent,
                            onClick = onPlayClick
                        )
                        .background(tvMusicGlassPillBrush(focused = playFocused, selected = true), CircleShape)
                        .padding(horizontal = 20.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (card.videoId != null) "Play" else "Open",
                        color = Color.White,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                var secFocused by remember { mutableStateOf(false) }
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .onFocusChanged { secFocused = it.isFocused || it.hasFocus }
                        .tvFocusable(
                            shape = CircleShape,
                            focusedScale = 1.08f,
                            focusedBorderColor = Color.White,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.28f),
                            focusedBackground = Color.Transparent,
                            unfocusedBackground = Color.Transparent,
                            onClick = onSecondaryClick
                        )
                        .background(tvMusicGlassPillBrush(focused = secFocused, selected = false), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when {
                            isDownloaded -> Icons.Outlined.CheckCircle
                            card.videoId != null -> Icons.Outlined.Download
                            else -> Icons.Outlined.Add
                        },
                        contentDescription = if (card.videoId != null) "Download" else "Open Mix",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TvMusicWideLandscapeShelf(
    title: String,
    items: List<MusicCardItem>,
    downloadedIds: Set<String>,
    onFocusedCard: (MusicCardItem) -> Unit,
    onCardClick: (MusicCardItem) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = title,
            color = Color.White.copy(alpha = 0.78f),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.0.sp,
            modifier = Modifier.padding(horizontal = 36.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 36.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            itemsIndexed(items, key = { idx, c -> "tv_wide_${idx}_${c.id}" }) { _, card ->
                var focused by remember { mutableStateOf(false) }
                val isDownloaded = card.videoId != null && card.videoId in downloadedIds
                Box(
                    modifier = Modifier
                        .width(214.dp)
                        .height(114.dp)
                        .onFocusChanged { focused = it.isFocused || it.hasFocus }
                        .tvFocusable(
                            shape = RoundedCornerShape(14.dp),
                            focusedScale = 1.055f,
                            focusedBorderColor = Color.White,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
                            focusedBackground = Color.Transparent,
                            unfocusedBackground = Color.Transparent,
                            onFocused = { onFocusedCard(card) },
                            onClick = { onCardClick(card) }
                        )
                        .background(tvMusicGlassSurfaceBrush(focused), RoundedCornerShape(14.dp))
                ) {
                    AsyncImage(
                        model = rememberKestrelImageRequest(card.thumbnailUrl, width = 440, height = 248),
                        contentDescription = card.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0.30f to Color.Transparent,
                                        1.0f to Color(0xFF0A0D13).copy(alpha = if (focused) 0.86f else 0.78f)
                                    )
                                )
                            )
                    )
                    if (isDownloaded) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.65f))
                                .padding(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = "Downloaded",
                                tint = KestrelTheme.colors.statusSuccess,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = card.title,
                            color = Color.White,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (card.subtitle.isNotBlank()) {
                            Text(
                                text = card.subtitle,
                                color = Color.White.copy(alpha = 0.72f),
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TvMusicCompactTrackShelf(
    title: String,
    items: List<MusicCardItem>,
    downloadedIds: Set<String>,
    onFocusedCard: (MusicCardItem) -> Unit,
    onCardClick: (MusicCardItem) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = title,
            color = Color.White.copy(alpha = 0.78f),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.0.sp,
            modifier = Modifier.padding(horizontal = 36.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 36.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            itemsIndexed(items, key = { idx, c -> "tv_compact_${idx}_${c.id}" }) { _, card ->
                var focused by remember { mutableStateOf(false) }
                val isDownloaded = card.videoId != null && card.videoId in downloadedIds
                Row(
                    modifier = Modifier
                        .width(236.dp)
                        .height(64.dp)
                        .onFocusChanged { focused = it.isFocused || it.hasFocus }
                        .tvFocusable(
                            shape = RoundedCornerShape(12.dp),
                            focusedScale = 1.045f,
                            focusedBorderColor = Color.White,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.12f),
                            focusedBackground = Color.Transparent,
                            unfocusedBackground = Color.Transparent,
                            onFocused = { onFocusedCard(card) },
                            onClick = { onCardClick(card) }
                        )
                        .background(tvMusicGlassSurfaceBrush(focused), RoundedCornerShape(12.dp))
                        .padding(horizontal = 9.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AsyncImage(
                        model = rememberKestrelImageRequest(card.thumbnailUrl, width = 180, height = 180),
                        contentDescription = card.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF1F2732))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = card.title,
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = card.subtitle.ifBlank { "Track" },
                            color = Color.White.copy(alpha = 0.68f),
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (isDownloaded) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = "Downloaded",
                            tint = KestrelTheme.colors.statusSuccess,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TvMusicCompactRecentShelf(
    title: String,
    tracks: List<MusicTrack>,
    onPlayTrack: (MusicTrack) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = title,
            color = Color.White.copy(alpha = 0.78f),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.0.sp,
            modifier = Modifier.padding(horizontal = 36.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 36.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            itemsIndexed(tracks, key = { idx, t -> "tv_rec_${idx}_${t.videoId}" }) { _, track ->
                var focused by remember { mutableStateOf(false) }
                Row(
                    modifier = Modifier
                        .width(236.dp)
                        .height(64.dp)
                        .onFocusChanged { focused = it.isFocused || it.hasFocus }
                        .tvFocusable(
                            shape = RoundedCornerShape(12.dp),
                            focusedScale = 1.045f,
                            focusedBorderColor = Color.White,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.12f),
                            focusedBackground = Color.Transparent,
                            unfocusedBackground = Color.Transparent,
                            onClick = { onPlayTrack(track) }
                        )
                        .background(tvMusicGlassSurfaceBrush(focused), RoundedCornerShape(12.dp))
                        .padding(horizontal = 9.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AsyncImage(
                        model = rememberKestrelImageRequest(track.thumbnailUrl, width = 180, height = 180),
                        contentDescription = track.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF1F2732))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = track.artist.ifBlank { "Song" },
                            color = Color.White.copy(alpha = 0.68f),
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TvMusicSquareShelf(
    title: String,
    items: List<MusicCardItem>,
    downloadedIds: Set<String>,
    onFocusedCard: (MusicCardItem) -> Unit,
    onCardClick: (MusicCardItem) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = title,
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 36.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 36.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            itemsIndexed(items, key = { idx, c -> "tv_sq_${title}_${idx}_${c.id}" }) { _, card ->
                var focused by remember { mutableStateOf(false) }
                val isDownloaded = card.videoId != null && card.videoId in downloadedIds
                Column(
                    modifier = Modifier
                        .width(156.dp)
                        .onFocusChanged { focused = it.isFocused || it.hasFocus }
                        .tvFocusable(
                            shape = RoundedCornerShape(14.dp),
                            focusedScale = 1.05f,
                            focusedBorderColor = Color.White,
                            unfocusedBorderColor = Color.Transparent,
                            focusedBackground = Color.Transparent,
                            unfocusedBackground = Color.Transparent,
                            onFocused = { onFocusedCard(card) },
                            onClick = { onCardClick(card) }
                        )
                        .background(
                            brush = if (focused) tvMusicGlassSurfaceBrush(true) else SolidColor(Color.Transparent),
                            shape = RoundedCornerShape(14.dp)
                        )
                        .padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(144.dp)
                            .clip(if (card.type == MusicItemType.ARTIST) CircleShape else RoundedCornerShape(12.dp))
                            .background(Color(0xFF1A222D))
                    ) {
                        AsyncImage(
                            model = rememberKestrelImageRequest(card.thumbnailUrl, width = 320, height = 320),
                            contentDescription = card.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (isDownloaded) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.72f))
                                    .padding(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = "Downloaded",
                                    tint = KestrelTheme.colors.statusSuccess,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = card.title,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (card.subtitle.isNotBlank()) {
                        Text(
                            text = card.subtitle,
                            color = Color.White.copy(alpha = 0.65f),
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

private fun LazyListScope.tvMusicCatalogShelves(
    browseState: MusicBrowseUiState,
    shelves: List<MusicShelf>,
    downloadedVideoIds: Set<String>,
    onFocusedCard: (MusicCardItem) -> Unit,
    onCardClick: (MusicCardItem, List<MusicCardItem>) -> Unit,
    onPlayTrack: (MusicTrack, List<MusicTrack>, String) -> Unit,
    onRefresh: () -> Unit,
    onToggleOfflineMode: () -> Unit,
    skipEmptyLoading: Boolean = false
) {
    if (!skipEmptyLoading && browseState.isLoading && shelves.isEmpty()) {
        item(key = "tv_music_cat_loading") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 64.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = KestrelTheme.colors.accent)
            }
        }
        return
    }

    if (!skipEmptyLoading && browseState.errorMessage != null && shelves.isEmpty()) {
        item(key = "tv_music_cat_error") {
            TvMusicErrorBanner(
                message = browseState.errorMessage.orEmpty(),
                hasDownloads = browseState.downloadedTracks.isNotEmpty(),
                onRetry = onRefresh,
                onOpenDownloads = onToggleOfflineMode
            )
        }
        return
    }

    itemsIndexed(shelves, key = { idx, s -> "tv_shelf_${idx}_${s.id}" }) { _, shelf ->
        if (shelf.isTwoColumnCompactList) {
            TvMusicCompactTrackShelf(
                title = shelf.title.uppercase(Locale.US),
                items = shelf.items,
                downloadedIds = downloadedVideoIds,
                onFocusedCard = onFocusedCard,
                onCardClick = { card ->
                    val track = card.toTrackOrNull()
                    val queue = shelf.items.mapNotNull { it.toTrackOrNull() }
                    if (track != null && queue.isNotEmpty()) {
                        onPlayTrack(track, queue, shelf.title)
                    } else {
                        onCardClick(card, shelf.items)
                    }
                }
            )
        } else {
            TvMusicSquareShelf(
                title = shelf.title,
                items = shelf.items,
                downloadedIds = downloadedVideoIds,
                onFocusedCard = onFocusedCard,
                onCardClick = { card -> onCardClick(card, shelf.items) }
            )
        }
    }

    if (browseState.isLoadingMoreHome) {
        item(key = "tv_home_infinite_loading") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 18.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.5.dp,
                    color = KestrelTheme.colors.accent
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Loading more music…",
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

private fun LazyListScope.tvMusicPlaylistsAndAlbumsItems(
    browseState: MusicBrowseUiState,
    downloadedVideoIds: Set<String>,
    onFocusedCard: (MusicCardItem) -> Unit,
    onCardClick: (MusicCardItem, List<MusicCardItem>) -> Unit,
    onPlayTrack: (MusicTrack, List<MusicTrack>, String) -> Unit,
    onRefresh: () -> Unit,
    onToggleOfflineMode: () -> Unit
) {
    if (browseState.isLoading && browseState.shelves.isEmpty()) {
        item(key = "tv_pl_loading") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 64.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = KestrelTheme.colors.accent)
            }
        }
        return
    }

    val allItems = browseState.shelves.flatMap { it.items }
    val playlistItems = allItems.filter { it.type == MusicItemType.PLAYLIST }.distinctBy { it.id }
    val albumItems = allItems.filter { it.type == MusicItemType.ALBUM }.distinctBy { it.id }

    if (playlistItems.isNotEmpty()) {
        item(key = "tv_playlists_row") {
            TvMusicSquareShelf(
                title = "Playlists",
                items = playlistItems,
                downloadedIds = downloadedVideoIds,
                onFocusedCard = onFocusedCard,
                onCardClick = { card -> onCardClick(card, playlistItems) }
            )
        }
    }

    if (albumItems.isNotEmpty()) {
        item(key = "tv_albums_row") {
            TvMusicSquareShelf(
                title = "Albums",
                items = albumItems,
                downloadedIds = downloadedVideoIds,
                onFocusedCard = onFocusedCard,
                onCardClick = { card -> onCardClick(card, albumItems) }
            )
        }
    }

    if (playlistItems.isEmpty() && albumItems.isEmpty()) {
        tvMusicCatalogShelves(
            browseState = browseState,
            shelves = browseState.shelves,
            downloadedVideoIds = downloadedVideoIds,
            onFocusedCard = onFocusedCard,
            onCardClick = onCardClick,
            onPlayTrack = onPlayTrack,
            onRefresh = onRefresh,
            onToggleOfflineMode = onToggleOfflineMode
        )
    } else {
        val otherShelves = browseState.shelves.filter { shelf ->
            shelf.items.any { it.type != MusicItemType.PLAYLIST && it.type != MusicItemType.ALBUM }
        }
        itemsIndexed(otherShelves, key = { idx, s -> "tv_pl_other_${idx}_${s.id}" }) { _, shelf ->
            TvMusicSquareShelf(
                title = shelf.title,
                items = shelf.items,
                downloadedIds = downloadedVideoIds,
                onFocusedCard = onFocusedCard,
                onCardClick = { card -> onCardClick(card, shelf.items) }
            )
        }
    }
}

private fun LazyListScope.tvMusicLibraryItems(
    browseState: MusicBrowseUiState,
    downloadedVideoIds: Set<String>,
    onPlayTrack: (MusicTrack, List<MusicTrack>, String) -> Unit,
    onPlayOffline: (DownloadTask) -> Unit,
    onDeleteDownload: (String) -> Unit,
    onCardClick: (MusicCardItem, List<MusicCardItem>) -> Unit,
    onFocusedCard: (MusicCardItem) -> Unit
) {
    if (browseState.recentTracks.isNotEmpty()) {
        val recentTracks = browseState.recentTracks.take(16)
        item(key = "tv_lib_recent") {
            TvMusicCompactRecentShelf(
                title = "RECENTLY PLAYED",
                tracks = recentTracks,
                onPlayTrack = { track -> onPlayTrack(track, recentTracks, "Recently Played") }
            )
        }
    }

    if (browseState.likedTracks.isNotEmpty()) {
        val liked = browseState.likedTracks
        item(key = "tv_lib_liked") {
            TvMusicCompactRecentShelf(
                title = "LIKED SONGS (${liked.size})",
                tracks = liked,
                onPlayTrack = { track -> onPlayTrack(track, liked, "Liked Songs") }
            )
        }
    }

    val playlistsAndAlbums = browseState.shelves.flatMap { it.items }
        .filter { it.type == MusicItemType.PLAYLIST || it.type == MusicItemType.ALBUM }
        .distinctBy { it.id }
    if (playlistsAndAlbums.isNotEmpty()) {
        item(key = "tv_lib_collections") {
            TvMusicSquareShelf(
                title = "Saved Mixes & Albums",
                items = playlistsAndAlbums.take(14),
                downloadedIds = downloadedVideoIds,
                onFocusedCard = onFocusedCard,
                onCardClick = { card -> onCardClick(card, playlistsAndAlbums) }
            )
        }
    }

    item(key = "tv_lib_downloads") {
        TvMusicDownloadsSection(
            downloads = browseState.downloads,
            onPlayOffline = onPlayOffline,
            onDeleteDownload = onDeleteDownload
        )
    }
}

@Composable
private fun TvMusicCategoryGrid(
    title: String,
    onCategoryClick: (TvMusicBrowseCategory) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 36.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = title,
            color = Color.White.copy(alpha = 0.72f),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.0.sp
        )
        TvBrowseCategoryRows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                rowItems.forEach { category ->
                    var focused by remember { mutableStateOf(false) }
                    val shape = RoundedCornerShape(14.dp)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(106.dp)
                            .onFocusChanged { focused = it.isFocused || it.hasFocus }
                            .tvFocusable(
                                shape = shape,
                                focusedScale = 1.05f,
                                focusedBorderColor = Color.White,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
                                focusedBackground = Color.Transparent,
                                unfocusedBackground = Color.Transparent,
                                onClick = { onCategoryClick(category) }
                            )
                            .background(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        category.startColor.copy(alpha = if (focused) 0.96f else 0.84f),
                                        category.endColor.copy(alpha = 0.92f)
                                    )
                                ),
                                shape = shape
                            )
                            .clip(shape)
                            .padding(12.dp)
                    ) {
                        Text(
                            text = category.title,
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.align(Alignment.TopStart)
                        )
                        // Stylized tilted frosted music emblem matching screenshot 3/18
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .align(Alignment.BottomEnd)
                                .graphicsLayer {
                                    rotationZ = -10f
                                    translationX = 8f
                                    translationY = 10f
                                }
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = if (focused) 0.24f else 0.14f))
                                .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = category.icon,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.92f),
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun LazyListScope.tvMusicSearchItems(
    query: String,
    filter: MusicSearchFilter,
    isSearching: Boolean,
    suggestions: List<String>,
    isShowingSuggestions: Boolean,
    results: List<MusicShelf>,
    downloadedIds: Set<String>,
    onQueryChange: (String) -> Unit,
    onSelectSuggestion: (String) -> Unit,
    onSelectFilter: (MusicSearchFilter) -> Unit,
    onSubmit: () -> Unit,
    onVoiceClick: () -> Unit,
    onFocusedCard: (MusicCardItem) -> Unit,
    onCardClick: (MusicCardItem, List<MusicCardItem>) -> Unit,
    onPlayTrack: (MusicTrack, List<MusicTrack>, String) -> Unit,
    onDownloadTrack: (MusicTrack) -> Unit
) {
    // Centered Frosted Liquid Glass Search Pill Bar (matches 3/18 & 2/18)
    item(key = "tv_search_input_bar") {
        val keyboardController = LocalSoftwareKeyboardController.current
        val inputFocusRequester = remember { FocusRequester() }
        var barFocused by remember { mutableStateOf(false) }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth(0.56f)
                    .height(48.dp)
                    .onFocusChanged { barFocused = it.isFocused || it.hasFocus }
                    .tvFocusable(
                        shape = CircleShape,
                        focusedScale = 1.02f,
                        focusedBorderColor = Color.White,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.26f),
                        focusedBackground = Color.Transparent,
                        unfocusedBackground = Color.Transparent,
                        onClick = {
                            runCatching { inputFocusRequester.requestFocus() }
                            keyboardController?.show()
                        }
                    )
                    .background(tvMusicGlassSearchBarBrush(barFocused), CircleShape)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(18.dp)
                )
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text(
                            text = "Artists, Songs, Playlists",
                            color = Color.White.copy(alpha = 0.56f),
                            fontSize = 14.sp
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            color = Color.White,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        cursorBrush = SolidColor(Color.White),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                keyboardController?.hide()
                                onSubmit()
                            },
                            onDone = {
                                keyboardController?.hide()
                                onSubmit()
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(inputFocusRequester)
                            .onPreviewKeyEvent { ev ->
                                if (ev.type == KeyEventType.KeyUp &&
                                    (ev.key == Key.Enter || ev.key == Key.NumPadEnter)
                                ) {
                                    keyboardController?.hide()
                                    onSubmit()
                                    true
                                } else {
                                    false
                                }
                            }
                    )
                }

                if (query.isNotEmpty()) {
                    var clrFocused by remember { mutableStateOf(false) }
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .onFocusChanged { clrFocused = it.isFocused || it.hasFocus }
                            .tvFocusable(
                                shape = CircleShape,
                                focusedScale = 1.08f,
                                focusedBorderColor = Color.White,
                                unfocusedBorderColor = Color.Transparent,
                                focusedBackground = Color.Transparent,
                                unfocusedBackground = Color.Transparent,
                                onClick = { onQueryChange("") }
                            )
                            .background(tvMusicGlassPillBrush(clrFocused, selected = false), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Clear",
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }

                var micFocused by remember { mutableStateOf(false) }
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .onFocusChanged { micFocused = it.isFocused || it.hasFocus }
                        .tvFocusable(
                            shape = CircleShape,
                            focusedScale = 1.08f,
                            focusedBorderColor = Color.White,
                            unfocusedBorderColor = Color.Transparent,
                            focusedBackground = Color.Transparent,
                            unfocusedBackground = Color.Transparent,
                            onClick = onVoiceClick
                        )
                        .background(tvMusicGlassPillBrush(micFocused, selected = false), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Mic,
                        contentDescription = "Voice Search",
                        tint = Color.White.copy(alpha = 0.90f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            if (query.isNotBlank() || results.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MusicSearchFilter.entries.forEach { f ->
                        TvMusicGlassChip(
                            label = if (f == MusicSearchFilter.ALL) "All" else f.label,
                            selected = filter == f,
                            onClick = { onSelectFilter(f) }
                        )
                    }
                }
            }
        }
    }

    // Idle State (Screenshot 3/18): Recommended Searches + 2x5 Browse Categories
    if (query.isBlank() && results.isEmpty() && !isSearching) {
        item(key = "tv_music_recommended_searches") {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "RECOMMENDED SEARCHES",
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.0.sp,
                    modifier = Modifier.padding(horizontal = 36.dp)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 36.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(TvRecommendedSearchTags, key = { "tv_rec_tag_$it" }) { tag ->
                        TvMusicGlassChip(
                            label = tag,
                            selected = false,
                            onClick = { onSelectSuggestion(tag) }
                        )
                    }
                }
            }
        }

        item(key = "tv_music_search_categories") {
            TvMusicCategoryGrid(
                title = "BROWSE CATEGORIES",
                onCategoryClick = { category -> onSelectSuggestion(category.query) }
            )
        }
        return
    }

    // Live Typing Suggestions
    if (isShowingSuggestions && query.trim().length >= 2 && suggestions.isNotEmpty()) {
        itemsIndexed(suggestions, key = { idx, s -> "tv_music_sug_${idx}_$s" }) { _, suggestion ->
            var sugFocused by remember { mutableStateOf(false) }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 120.dp)
                    .onFocusChanged { sugFocused = it.isFocused || it.hasFocus }
                    .tvFocusable(
                        shape = RoundedCornerShape(14.dp),
                        focusedScale = 1.02f,
                        focusedBorderColor = Color.White,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.12f),
                        focusedBackground = Color.Transparent,
                        unfocusedBackground = Color.Transparent,
                        onClick = { onSelectSuggestion(suggestion) }
                    )
                    .background(tvMusicGlassSurfaceBrush(sugFocused), RoundedCornerShape(14.dp))
                    .padding(horizontal = 16.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.75f),
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = suggestion,
                    color = Color.White,
                    fontSize = 14.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        return
    }

    if (isSearching) {
        item(key = "tv_search_loading") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 40.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = KestrelTheme.colors.accent)
            }
        }
        return
    }

    if (results.isNotEmpty()) {
        val allResultItems = results.flatMap { it.items }
        val playableSongs = allResultItems
            .filter { it.videoId != null }
            .distinctBy { it.videoId }
        val topResultItem = results.firstOrNull()?.items?.firstOrNull() ?: allResultItems.firstOrNull()
        val albumAndPlaylistItems = allResultItems
            .filter { it.type == MusicItemType.ALBUM || it.type == MusicItemType.PLAYLIST }
            .distinctBy { it.id }

        // 2-Column Showcase: TOP RESULT + TOP SONGS (matches Screenshot 2/18)
        if (topResultItem != null && playableSongs.isNotEmpty()) {
            item(key = "tv_search_top_split") {
                val topQueue = playableSongs.mapNotNull { it.toTrackOrNull() }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 36.dp),
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    // Left: TOP RESULT Card (~45%)
                    Column(
                        modifier = Modifier.weight(0.45f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "TOP RESULT",
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.0.sp
                        )
                        val cardShape = RoundedCornerShape(18.dp)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(226.dp)
                                .clip(cardShape)
                                .background(tvMusicGlassPanelBrush(), cardShape)
                                .border(1.dp, Color.White.copy(alpha = 0.16f), cardShape)
                        ) {
                            AsyncImage(
                                model = rememberKestrelImageRequest(topResultItem.thumbnailUrl, width = 560, height = 560),
                                contentDescription = topResultItem.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth(0.58f)
                                    .fillMaxHeight()
                                    .align(Alignment.CenterEnd)
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.horizontalGradient(
                                            colorStops = arrayOf(
                                                0.0f to Color(0xFF151B24).copy(alpha = 0.98f),
                                                0.45f to Color(0xFF141A22).copy(alpha = 0.88f),
                                                1.0f to Color.Transparent
                                            )
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth(0.66f)
                                    .fillMaxHeight()
                                    .align(Alignment.CenterStart)
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = topResultItem.title,
                                        color = Color.White,
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = topResultItem.subtitle.ifBlank {
                                            topResultItem.type.name.lowercase().replaceFirstChar { it.uppercase() }
                                        },
                                        color = Color.White.copy(alpha = 0.72f),
                                        fontSize = 12.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    var playFocused by remember { mutableStateOf(false) }
                                    Row(
                                        modifier = Modifier
                                            .onFocusChanged { playFocused = it.isFocused || it.hasFocus }
                                            .tvFocusable(
                                                shape = CircleShape,
                                                focusedScale = 1.05f,
                                                focusedBorderColor = Color.White,
                                                unfocusedBorderColor = Color.White.copy(alpha = 0.45f),
                                                focusedBackground = Color.Transparent,
                                                unfocusedBackground = Color.Transparent,
                                                onFocused = { onFocusedCard(topResultItem) },
                                                onClick = {
                                                    val t = topResultItem.toTrackOrNull()
                                                    if (t != null && topQueue.isNotEmpty()) {
                                                        onPlayTrack(t, topQueue, "Top Result")
                                                    } else {
                                                        onCardClick(topResultItem, allResultItems)
                                                    }
                                                }
                                            )
                                            .background(tvMusicGlassPillBrush(playFocused, selected = true), CircleShape)
                                            .padding(horizontal = 16.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                        Text("Play", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                    }

                                    var secFocused by remember { mutableStateOf(false) }
                                    Row(
                                        modifier = Modifier
                                            .onFocusChanged { secFocused = it.isFocused || it.hasFocus }
                                            .tvFocusable(
                                                shape = CircleShape,
                                                focusedScale = 1.05f,
                                                focusedBorderColor = Color.White,
                                                unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                                                focusedBackground = Color.Transparent,
                                                unfocusedBackground = Color.Transparent,
                                                onClick = {
                                                    val t = topResultItem.toTrackOrNull()
                                                    if (t != null) {
                                                        onDownloadTrack(t)
                                                    } else {
                                                        onCardClick(topResultItem, allResultItems)
                                                    }
                                                }
                                            )
                                            .background(tvMusicGlassPillBrush(secFocused, selected = false), CircleShape)
                                            .padding(horizontal = 14.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        val isDl = topResultItem.videoId != null && topResultItem.videoId in downloadedIds
                                        Icon(
                                            imageVector = if (isDl) Icons.Outlined.CheckCircle else if (topResultItem.videoId != null) Icons.Outlined.Download else Icons.Outlined.Add,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = if (isDl) "Saved" else if (topResultItem.videoId != null) "Save" else "Explore",
                                            color = Color.White,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Right: TOP SONGS Glass List Card (~55%)
                    Column(
                        modifier = Modifier.weight(0.55f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "TOP SONGS",
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.0.sp
                        )
                        val boxShape = RoundedCornerShape(18.dp)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(226.dp)
                                .clip(boxShape)
                                .background(tvMusicGlassPanelBrush(), boxShape)
                                .border(1.dp, Color.White.copy(alpha = 0.16f), boxShape)
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            playableSongs.take(4).forEach { songCard ->
                                val vid = songCard.videoId
                                val isDl = vid != null && vid in downloadedIds
                                var rowFocused by remember { mutableStateOf(false) }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .onFocusChanged { rowFocused = it.isFocused || it.hasFocus }
                                            .tvFocusable(
                                                shape = RoundedCornerShape(11.dp),
                                                focusedScale = 1.015f,
                                                focusedBorderColor = Color.White,
                                                unfocusedBorderColor = Color.Transparent,
                                                focusedBackground = Color.Transparent,
                                                unfocusedBackground = Color.Transparent,
                                                onFocused = { onFocusedCard(songCard) },
                                                onClick = {
                                                    val track = songCard.toTrackOrNull()
                                                    if (track != null && topQueue.isNotEmpty()) {
                                                        onPlayTrack(track, topQueue, "Top Songs")
                                                    } else {
                                                        onCardClick(songCard, playableSongs)
                                                    }
                                                }
                                            )
                                            .background(
                                                brush = if (rowFocused) tvMusicGlassSurfaceBrush(true) else SolidColor(Color.Transparent),
                                                shape = RoundedCornerShape(11.dp)
                                            )
                                            .padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        AsyncImage(
                                            model = rememberKestrelImageRequest(songCard.thumbnailUrl, width = 128, height = 128),
                                            contentDescription = songCard.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(RoundedCornerShape(7.dp))
                                                .background(Color(0xFF202833))
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = songCard.title,
                                                color = Color.White,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = songCard.subtitle.ifBlank { "Song" },
                                                color = Color.White.copy(alpha = 0.65f),
                                                fontSize = 11.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (songCard.durationSeconds > 0) {
                                            val mins = songCard.durationSeconds / 60
                                            val secs = songCard.durationSeconds % 60
                                            Text(
                                                text = String.format(Locale.US, "%d:%02d", mins, secs),
                                                color = Color.White.copy(alpha = 0.68f),
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }

                                    if (vid != null) {
                                        var dlFocused by remember { mutableStateOf(false) }
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .onFocusChanged { dlFocused = it.isFocused || it.hasFocus }
                                                .tvFocusable(
                                                    shape = CircleShape,
                                                    focusedScale = 1.08f,
                                                    focusedBorderColor = Color.White,
                                                    unfocusedBorderColor = Color.Transparent,
                                                    focusedBackground = Color.Transparent,
                                                    unfocusedBackground = Color.Transparent,
                                                    onClick = {
                                                        if (!isDl) songCard.toTrackOrNull()?.let(onDownloadTrack)
                                                    }
                                                )
                                                .background(tvMusicGlassPillBrush(dlFocused, selected = false), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = if (isDl) Icons.Outlined.CheckCircle else Icons.Outlined.Download,
                                                contentDescription = if (isDl) "Downloaded" else "Download",
                                                tint = if (isDl) KestrelTheme.colors.statusSuccess else Color.White.copy(alpha = 0.84f),
                                                modifier = Modifier.size(16.dp)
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

        // Bottom: ALBUMS & PLAYLISTS (matches Screenshot 2/18)
        if (albumAndPlaylistItems.isNotEmpty()) {
            item(key = "tv_search_albums_playlists") {
                TvMusicCompactTrackShelf(
                    title = "ALBUMS & PLAYLISTS",
                    items = albumAndPlaylistItems,
                    downloadedIds = downloadedIds,
                    onFocusedCard = onFocusedCard,
                    onCardClick = { card -> onCardClick(card, albumAndPlaylistItems) }
                )
            }
        }

        // Additional category shelves (Artists, Videos, More results)
        results.forEachIndexed { shelfIdx, shelf ->
            val extraItems = shelf.items.filter { item ->
                item.type == MusicItemType.ARTIST ||
                    playableSongs.none { it.id == item.id } &&
                    albumAndPlaylistItems.none { it.id == item.id }
            }
            if (extraItems.isNotEmpty()) {
                item(key = "tv_sr_extra_${shelfIdx}_${shelf.id}") {
                    TvMusicSquareShelf(
                        title = shelf.title,
                        items = extraItems,
                        downloadedIds = downloadedIds,
                        onFocusedCard = onFocusedCard,
                        onCardClick = { card -> onCardClick(card, extraItems) }
                    )
                }
            }
        }
    }
}

@Composable
private fun TvMusicErrorBanner(
    message: String,
    hasDownloads: Boolean,
    onRetry: () -> Unit,
    onOpenDownloads: () -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 36.dp, vertical = 20.dp)
            .clip(shape)
            .background(tvMusicGlassPanelBrush(), shape)
            .border(1.dp, Color.White.copy(alpha = 0.16f), shape)
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Outlined.WifiOff, contentDescription = null, tint = Color.White.copy(alpha = 0.72f))
            Text(
                text = message,
                color = Color.White,
                fontSize = 15.sp
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TvMusicGlassChip(
                label = "Retry",
                selected = true,
                onClick = onRetry
            )
            if (hasDownloads) {
                TvMusicGlassChip(
                    label = "Offline Library",
                    selected = false,
                    onClick = onOpenDownloads
                )
            }
        }
    }
}

@Composable
private fun TvMusicDownloadsSection(
    downloads: List<DownloadTask>,
    onPlayOffline: (DownloadTask) -> Unit,
    onDeleteDownload: (String) -> Unit
) {
    val colors = KestrelTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Downloaded Music (${downloads.size})",
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
        if (downloads.isEmpty()) {
            val shape = RoundedCornerShape(16.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(tvMusicGlassPanelBrush(), shape)
                    .border(1.dp, Color.White.copy(alpha = 0.14f), shape)
                    .padding(24.dp)
            ) {
                Text(
                    text = "No offline tracks downloaded yet. Open any song or album and press Download.",
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 14.sp
                )
            }
        } else {
            downloads.forEach { task ->
                val isCompleted = task.status == DownloadStatus.COMPLETED
                var rowFocused by remember { mutableStateOf(false) }
                var delFocused by remember { mutableStateOf(false) }
                val rowShape = RoundedCornerShape(16.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(rowShape)
                        .background(tvMusicGlassPanelBrush(), rowShape)
                        .border(1.dp, Color.White.copy(alpha = 0.14f), rowShape)
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .onFocusChanged { rowFocused = it.isFocused || it.hasFocus }
                            .tvFocusable(
                                shape = RoundedCornerShape(12.dp),
                                focusedScale = 1.015f,
                                focusedBorderColor = Color.White,
                                unfocusedBorderColor = Color.Transparent,
                                focusedBackground = Color.Transparent,
                                unfocusedBackground = Color.Transparent,
                                onClick = { if (isCompleted) onPlayOffline(task) }
                            )
                            .background(
                                brush = if (rowFocused) tvMusicGlassSurfaceBrush(true) else SolidColor(Color.Transparent),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .padding(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AsyncImage(
                            model = rememberKestrelImageRequest(task.posterUrl, width = 180, height = 180),
                            contentDescription = task.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF1F2732))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = task.title,
                                color = Color.White,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val subtitle = when (task.status) {
                                DownloadStatus.COMPLETED -> "${task.episodeLabel ?: "Audio"} • ${StreamMetadataParser.formatBytes(task.totalBytes.coerceAtLeast(task.downloadedBytes))}"
                                DownloadStatus.DOWNLOADING -> "Downloading ${(task.progressFraction * 100).toInt()}%"
                                DownloadStatus.QUEUED -> "Queued…"
                                DownloadStatus.PAUSED -> "Paused"
                                DownloadStatus.FAILED -> task.errorMessage ?: "Download failed"
                                DownloadStatus.CANCELLED -> "Cancelled"
                            }
                            Text(
                                text = subtitle,
                                color = if (task.status == DownloadStatus.FAILED) colors.statusError else Color.White.copy(alpha = 0.68f),
                                fontSize = 12.sp,
                                maxLines = 1
                            )
                            if (task.status == DownloadStatus.DOWNLOADING || task.status == DownloadStatus.QUEUED) {
                                Spacer(modifier = Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { task.progressFraction },
                                    color = colors.accent,
                                    trackColor = Color.White.copy(alpha = 0.14f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(3.dp)
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .onFocusChanged { delFocused = it.isFocused || it.hasFocus }
                            .tvFocusable(
                                shape = CircleShape,
                                focusedScale = 1.08f,
                                focusedBorderColor = colors.statusError,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.18f),
                                focusedBackground = Color.Transparent,
                                unfocusedBackground = Color.Transparent,
                                onClick = { onDeleteDownload(task.id) }
                            )
                            .background(tvMusicGlassPillBrush(delFocused, selected = false), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete Download",
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TvMusicCollectionDetailView(
    detail: MusicCollectionDetail,
    isLoading: Boolean,
    downloadedIds: Set<String>,
    downloadingIds: Set<String>,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onDownloadAll: () -> Unit,
    onPlayTrack: (MusicTrack) -> Unit,
    onDownloadTrack: (MusicTrack) -> Unit,
    onDeleteDownloadByVideoId: (String) -> Unit,
    onOpenSubCard: (MusicCardItem) -> Unit
) {
    val colors = KestrelTheme.colors
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        flingBehavior = rememberKestrelFling(),
        contentPadding = PaddingValues(horizontal = 36.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "tv_detail_header") {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                TvMusicGlassChip(
                    label = "Back",
                    selected = false,
                    leadingIcon = Icons.AutoMirrored.Outlined.ArrowBack,
                    onClick = onBack
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(tvMusicGlassPanelBrush(), RoundedCornerShape(20.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(20.dp))
                        .padding(20.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = rememberKestrelImageRequest(detail.thumbnailUrl, width = 480, height = 480),
                        contentDescription = detail.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(146.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF1E2631))
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = detail.itemType.name.uppercase(Locale.US),
                            color = Color.White.copy(alpha = 0.68f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.0.sp
                        )
                        Text(
                            text = detail.title,
                            color = Color.White,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (detail.subtitle.isNotBlank()) {
                            Text(
                                text = detail.subtitle,
                                color = Color.White.copy(alpha = 0.72f),
                                fontSize = 13.5.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (detail.tracks.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                TvMusicGlassChip(
                                    label = "Play All",
                                    selected = true,
                                    leadingIcon = Icons.Outlined.PlayArrow,
                                    onClick = onPlayAll
                                )
                                TvMusicGlassChip(
                                    label = "Download All",
                                    selected = false,
                                    leadingIcon = Icons.Outlined.Download,
                                    onClick = onDownloadAll
                                )
                            }
                        }
                    }
                }
            }
        }

        if (isLoading) {
            item(key = "tv_detail_loading") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(36.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = colors.accent)
                }
            }
        }

        itemsIndexed(detail.tracks, key = { idx, t -> "tv_dt_${idx}_${t.videoId}" }) { idx, track ->
            val downloaded = track.videoId in downloadedIds
            val downloading = track.videoId in downloadingIds
            var rowFocused by remember { mutableStateOf(false) }
            var dlFocused by remember { mutableStateOf(false) }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .onFocusChanged { rowFocused = it.isFocused || it.hasFocus }
                        .tvFocusable(
                            shape = RoundedCornerShape(14.dp),
                            focusedScale = 1.015f,
                            focusedBorderColor = Color.White,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
                            focusedBackground = Color.Transparent,
                            unfocusedBackground = Color.Transparent,
                            onClick = { onPlayTrack(track) }
                        )
                        .background(tvMusicGlassSurfaceBrush(rowFocused), RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "${idx + 1}",
                        color = Color.White.copy(alpha = 0.56f),
                        fontSize = 13.sp,
                        modifier = Modifier.width(28.dp)
                    )
                    AsyncImage(
                        model = rememberKestrelImageRequest(track.thumbnailUrl, width = 180, height = 180),
                        contentDescription = track.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(Color(0xFF1F2732))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = track.displaySubtitle,
                            color = Color.White.copy(alpha = 0.68f),
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .onFocusChanged { dlFocused = it.isFocused || it.hasFocus }
                        .tvFocusable(
                            shape = CircleShape,
                            focusedScale = 1.08f,
                            focusedBorderColor = Color.White,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
                            focusedBackground = Color.Transparent,
                            unfocusedBackground = Color.Transparent,
                            onClick = {
                                if (downloaded) onDeleteDownloadByVideoId(track.videoId)
                                else if (!downloading) onDownloadTrack(track)
                            }
                        )
                        .background(tvMusicGlassPillBrush(dlFocused, selected = false), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        downloaded -> Icon(Icons.Outlined.CheckCircle, contentDescription = "Downloaded", tint = colors.statusSuccess, modifier = Modifier.size(18.dp))
                        downloading -> CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = colors.accent)
                        else -> Icon(Icons.Outlined.Download, contentDescription = "Download", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        items(detail.shelves, key = { "tv_sub_${it.id}" }) { shelf ->
            TvMusicSquareShelf(
                title = shelf.title,
                items = shelf.items,
                downloadedIds = downloadedIds,
                onFocusedCard = {},
                onCardClick = { card -> onOpenSubCard(card) }
            )
        }
    }
}
