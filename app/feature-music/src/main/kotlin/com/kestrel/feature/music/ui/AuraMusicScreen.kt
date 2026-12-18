// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.music.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.rounded.ArrowCircleDown
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.kestrel.core.designsystem.AnisuAmbientCirclesBackground
import com.kestrel.core.designsystem.onPrimaryColor
import com.kestrel.core.designsystem.primaryColor
import com.kestrel.core.designsystem.rememberKestrelImageRequest
import com.kestrel.domain.model.AnisuColorSwatch
import com.kestrel.domain.model.AnisuUiRedesignSettings
import com.kestrel.domain.model.UserProfile
import com.kestrel.feature.music.model.MusicCardItem
import com.kestrel.feature.music.model.MusicCollectionDetail
import com.kestrel.feature.music.model.MusicItemType
import com.kestrel.feature.music.model.MusicMoodChip
import com.kestrel.feature.music.model.MusicPlayerUiState
import com.kestrel.feature.music.model.MusicSearchFilter
import com.kestrel.feature.music.model.MusicTrack
import com.kestrel.feature.music.model.upgradeMusicArtworkUrl
import com.kestrel.feature.music.viewmodel.MusicBrowseUiState
import com.kestrel.feature.music.viewmodel.MusicViewModel
import kotlinx.coroutines.flow.distinctUntilChanged

private enum class AuraLibrarySubPage(val title: String) {
    FAVORITES("Favorite Songs"),
    RECENT("Recently Played"),
    PLAYLISTS("Playlists"),
    DOWNLOADS("Offline Downloads")
}

private data class MusicBrowseCategorySpec(
    val title: String,
    val query: String,
    val startColor: Color,
    val endColor: Color
)

private val DefaultMusicBrowseCategories = listOf(
    MusicBrowseCategorySpec("All Music", "top music hits", Color(0xFF5A5247), Color(0xFF2B2721)),
    MusicBrowseCategorySpec("Hip-Hop/Rap", "hip hop rap hits", Color(0xFF7D2421), Color(0xFF3A0F0E)),
    MusicBrowseCategorySpec("Pop", "pop music hits", Color(0xFF47515E), Color(0xFF1F242D)),
    MusicBrowseCategorySpec("Electronic", "electronic dance hits", Color(0xFF7A5643), Color(0xFF33231C)),
    MusicBrowseCategorySpec("R&B/Soul", "r&b soul music", Color(0xFF58181F), Color(0xFF280A0E)),
    MusicBrowseCategorySpec("House", "house music mix", Color(0xFF63534A), Color(0xFF28211E)),
    MusicBrowseCategorySpec("Rock", "rock essentials", Color(0xFF334155), Color(0xFF151C26)),
    MusicBrowseCategorySpec("Indie", "indie alternative", Color(0xFF3B2E58), Color(0xFF181229))
)

/**
 * Standalone Aura Music Experience opened from Profile -> Music:
 * - Dark AMOLED / Liquid Frosted Glass aesthetic
 * - 4 Dedicated screens: Home ("Listen Now"), New, Library, and Search
 * - Floating Frosted Mini-Player pill above a detached 3-tab glass pill + circular Search orb
 * - Powered 100% by real [MusicViewModel] & [MusicPlaybackController]
 */
@Composable
fun AuraMusicScreen(
    activeProfile: UserProfile,
    settings: AnisuUiRedesignSettings,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenStudioEqualizer: (() -> Unit)? = null,
    viewModel: MusicViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val browseState by viewModel.browseState.collectAsStateWithLifecycle()
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()

    var activeTab by rememberSaveable { mutableIntStateOf(0) } // 0=Home, 1=New, 2=Library, 3=Search
    var librarySubPage by rememberSaveable { mutableStateOf<AuraLibrarySubPage?>(null) }
    var optionsTargetTrack by remember { mutableStateOf<MusicTrack?>(null) }
    val recentSearchQueries = remember { mutableStateListOf<String>() }

    // Emerald active highlight on monochrome theme; otherwise follows user's Aura accent swatch.
    val activeNavColor = if (settings.colorSwatch == AnisuColorSwatch.WHITE) {
        Color(0xFF1ED760)
    } else {
        settings.colorSwatch.primaryColor()
    }
    val accent = settings.colorSwatch.primaryColor()
    val onAccent = settings.colorSwatch.onPrimaryColor()

    LaunchedEffect(browseState.toastMessage) {
        val msg = browseState.toastMessage ?: return@LaunchedEffect
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        viewModel.dismissToast()
    }

    // Load appropriate YouTube Music feed when switching between Home and New
    LaunchedEffect(activeTab) {
        when (activeTab) {
            0 -> {
                if (browseState.selectedChipId == "new_releases") {
                    viewModel.selectChip(MusicMoodChip(id = "home", title = "Home", browseId = "FEmusic_home"))
                } else {
                    viewModel.ensureHomeLoaded()
                }
            }
            1 -> {
                if (browseState.selectedChipId != "new_releases") {
                    viewModel.selectChip(
                        MusicMoodChip(
                            id = "new_releases",
                            title = "New releases",
                            browseId = "FEmusic_new_releases"
                        )
                    )
                }
            }
        }
    }

    // Back navigation hierarchy inside standalone Music experience
    BackHandler {
        when {
            browseState.activeDetail != null -> viewModel.closeCollection()
            librarySubPage != null -> librarySubPage = null
            activeTab != 0 -> activeTab = 0
            else -> onClose()
        }
    }

    val downloadedIds = remember(browseState.downloadedTracks) {
        browseState.downloadedTracks.map { it.videoId }.toSet()
    }

    val playlistCards = remember(browseState.shelves) {
        browseState.shelves
            .flatMap { it.items }
            .filter { it.type == MusicItemType.PLAYLIST || it.type == MusicItemType.ALBUM }
            .distinctBy { it.browseId ?: it.id }
    }

    val artistCards = remember(browseState.shelves, browseState.recentTracks, browseState.likedTracks) {
        val explicitArtists = browseState.shelves
            .flatMap { it.items }
            .filter { it.type == MusicItemType.ARTIST && it.thumbnailUrl.isNotBlank() }
        val derivedFromTracks = (browseState.recentTracks + browseState.likedTracks + browseState.shelves.flatMap { shelf ->
            shelf.items.mapNotNull { it.toTrackOrNull() }
        })
            .filter { it.artist.isNotBlank() && !it.artist.equals("Unknown Artist", true) && it.thumbnailUrl.isNotBlank() }
            .map { tr ->
                MusicCardItem(
                    id = "artist_${tr.artist.lowercase()}",
                    title = tr.artist,
                    subtitle = "Artist",
                    thumbnailUrl = tr.thumbnailUrl,
                    type = MusicItemType.ARTIST,
                    browseId = tr.artistId,
                    artistId = tr.artistId
                )
            }
        (explicitArtists + derivedFromTracks)
            .distinctBy { it.title.trim().lowercase() }
            .take(15)
    }

    val bottomClearance = if (playerState.currentTrack != null) 166.dp else 100.dp

    Box(modifier = modifier.fillMaxSize()) {
        AnisuAmbientCirclesBackground(settings = settings)

        val activeDetail = browseState.activeDetail
        if (activeDetail != null) {
            AuraMusicCollectionDetailView(
                detail = activeDetail,
                isLoading = browseState.isLoadingDetail,
                downloadedIds = downloadedIds,
                accent = accent,
                onAccent = onAccent,
                bottomClearance = bottomClearance,
                onBack = viewModel::closeCollection,
                onPlayAll = {
                    activeDetail.tracks.firstOrNull()?.let { first ->
                        viewModel.playTrack(
                            track = first,
                            queue = activeDetail.tracks,
                            playlistTitle = activeDetail.title,
                            sourceLabel = if (activeDetail.itemType == MusicItemType.ALBUM) {
                                "Playing from Album"
                            } else {
                                "Playing from Playlist"
                            },
                            openPlayer = true
                        )
                    }
                },
                onDownloadAll = { viewModel.downloadAllInCollection(activeDetail) },
                onPlayTrack = { track ->
                    viewModel.playTrack(
                        track = track,
                        queue = activeDetail.tracks,
                        playlistTitle = activeDetail.title,
                        sourceLabel = if (activeDetail.itemType == MusicItemType.ALBUM) {
                            "Playing from Album"
                        } else {
                            "Playing from Playlist"
                        },
                        openPlayer = true
                    )
                },
                onDownloadTrack = { viewModel.downloadTrack(it) },
                onMoreTrack = { optionsTargetTrack = it },
                onOpenSubCard = { card -> viewModel.onCardClick(card, emptyList(), activeDetail.title) }
            )
        } else {
            when (activeTab) {
                0 -> AuraMusicListenNowTab(
                    browseState = browseState,
                    activeProfile = activeProfile,
                    accent = activeNavColor,
                    bottomClearance = bottomClearance,
                    onAvatarClick = onClose,
                    onOpenStudioEqualizer = onOpenStudioEqualizer,
                    onCardClick = { card, shelfItems, title ->
                        viewModel.onCardClick(card, shelfItems, title)
                    },
                    onPlayTrack = { track, queue, sourceTitle ->
                        viewModel.playTrack(
                            track = track,
                            queue = queue,
                            playlistTitle = sourceTitle,
                            sourceLabel = "Playing from $sourceTitle",
                            openPlayer = true
                        )
                    },
                    onMoreTrack = { optionsTargetTrack = it },
                    onSelectEchoProvider = viewModel::selectEchoProvider,
                    onRetry = { viewModel.ensureHomeLoaded(force = true) },
                    onLoadMore = viewModel::loadMoreHome
                )

                1 -> AuraMusicNewTab(
                    browseState = browseState,
                    activeProfile = activeProfile,
                    accent = activeNavColor,
                    bottomClearance = bottomClearance,
                    onAvatarClick = onClose,
                    onCardClick = { card, shelfItems, title ->
                        viewModel.onCardClick(card, shelfItems, title)
                    },
                    onPlayTrack = { track, queue, sourceTitle ->
                        viewModel.playTrack(
                            track = track,
                            queue = queue,
                            playlistTitle = sourceTitle,
                            sourceLabel = "Playing from $sourceTitle",
                            openPlayer = true
                        )
                    },
                    onMoreTrack = { optionsTargetTrack = it },
                    onRetry = {
                        viewModel.selectChip(
                            MusicMoodChip(
                                id = "new_releases",
                                title = "New releases",
                                browseId = "FEmusic_new_releases"
                            )
                        )
                    }
                )

                2 -> AuraMusicLibraryTab(
                    browseState = browseState,
                    artists = artistCards,
                    playlists = playlistCards,
                    activeProfile = activeProfile,
                    activeSubPage = librarySubPage,
                    accent = activeNavColor,
                    bottomClearance = bottomClearance,
                    onAvatarClick = onClose,
                    onOpenSubPage = { librarySubPage = it },
                    onBackSubPage = { librarySubPage = null },
                    onPlayTrack = { track, queue, sourceTitle ->
                        viewModel.playTrack(
                            track = track,
                            queue = queue,
                            playlistTitle = sourceTitle,
                            sourceLabel = sourceTitle,
                            openPlayer = true
                        )
                    },
                    onOpenArtist = { artist ->
                        if (!artist.browseId.isNullOrBlank()) {
                            viewModel.openCollection(
                                browseId = artist.browseId,
                                params = artist.params,
                                fallbackTitle = artist.title,
                                fallbackThumb = artist.thumbnailUrl
                            )
                        } else {
                            viewModel.onSearchQueryChanged(artist.title)
                            viewModel.submitSearch()
                            activeTab = 3
                        }
                    },
                    onOpenPlaylist = { card ->
                        viewModel.onCardClick(card, playlistCards, "Playlists")
                    },
                    onMoreTrack = { optionsTargetTrack = it }
                )

                3 -> AuraMusicSearchTab(
                    browseState = browseState,
                    artists = artistCards,
                    recentQueries = recentSearchQueries,
                    activeProfile = activeProfile,
                    downloadedIds = downloadedIds,
                    accent = activeNavColor,
                    bottomClearance = bottomClearance,
                    onAvatarClick = onClose,
                    onQueryChange = viewModel::onSearchQueryChanged,
                    onSubmitSearch = { rawQuery ->
                        val clean = rawQuery.trim()
                        if (clean.isNotEmpty()) {
                            recentSearchQueries.removeAll { it.equals(clean, ignoreCase = true) }
                            recentSearchQueries.add(0, clean)
                            if (recentSearchQueries.size > 10) {
                                recentSearchQueries.removeAt(recentSearchQueries.lastIndex)
                            }
                        }
                        if (clean.isNotEmpty() && clean != browseState.searchQuery.trim()) {
                            viewModel.onSelectSearchSuggestion(clean)
                        } else {
                            viewModel.submitSearch()
                        }
                    },
                    onSelectSuggestion = { sug ->
                        val clean = sug.trim()
                        if (clean.isNotEmpty()) {
                            recentSearchQueries.removeAll { it.equals(clean, ignoreCase = true) }
                            recentSearchQueries.add(0, clean)
                        }
                        viewModel.onSelectSearchSuggestion(clean)
                    },
                    onSelectFilter = viewModel::selectSearchFilter,
                    onClearRecent = { recentSearchQueries.clear() },
                    onCardClick = { card, items, title ->
                        viewModel.onCardClick(card, items, title)
                    },
                    onDownloadTrack = { viewModel.downloadTrack(it) },
                    onMoreTrack = { optionsTargetTrack = it }
                )
            }
        }

        // Bottom Frosted Mini-Player + Detached 3-Tab Pill & Circular Search Orb
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AnimatedVisibility(
                visible = playerState.currentTrack != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                playerState.currentTrack?.let { currentTrack ->
                    AuraMusicMiniPlayerPill(
                        playerState = playerState,
                        trackTitle = currentTrack.title,
                        artistName = currentTrack.artist,
                        artworkUrl = upgradeMusicArtworkUrl(currentTrack.thumbnailUrl, 240),
                        isPlaying = playerState.isPlaying,
                        onExpandPlayer = { viewModel.playbackController.openPlayerOverlay() },
                        onTogglePlayPause = { viewModel.playbackController.togglePlayPause() },
                        onForward10s = { viewModel.playbackController.seekBy(10_000L) }
                    )
                }
            }

            AuraMusicDetachedBottomBar(
                activeTab = activeTab,
                activeColor = activeNavColor,
                onSelectTab = { nextTab ->
                    if (browseState.activeDetail != null) viewModel.closeCollection()
                    if (nextTab != 2) librarySubPage = null
                    activeTab = nextTab
                }
            )
        }
    }

    // Track context options dialog
    optionsTargetTrack?.let { target ->
        val isDownloaded = target.videoId in downloadedIds
        AlertDialog(
            onDismissRequest = { optionsTargetTrack = null },
            containerColor = Color(0xFF14171F),
            titleContentColor = Color.White,
            textContentColor = Color.White.copy(alpha = 0.85f),
            title = {
                Text(
                    text = target.title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    AuraMusicActionOption(Icons.Rounded.QueueMusic, "Play Next") {
                        viewModel.playNext(target)
                        optionsTargetTrack = null
                    }
                    AuraMusicActionOption(Icons.Rounded.MusicNote, "Add to Queue") {
                        viewModel.addToQueue(target)
                        optionsTargetTrack = null
                    }
                    AuraMusicActionOption(Icons.Rounded.Radio, "Start Radio Mix") {
                        viewModel.startMix(target)
                        optionsTargetTrack = null
                    }
                    AuraMusicActionOption(Icons.Rounded.SmartDisplay, "Watch Music Video") {
                        viewModel.watchTrackVideo(target)
                        optionsTargetTrack = null
                    }
                    if (isDownloaded) {
                        AuraMusicActionOption(Icons.Rounded.DeleteOutline, "Remove Offline Download") {
                            viewModel.deleteDownloadByVideoId(target.videoId)
                            optionsTargetTrack = null
                        }
                    } else {
                        AuraMusicActionOption(Icons.Outlined.Download, "Download Hi-Res Audio") {
                            viewModel.downloadTrack(target)
                            optionsTargetTrack = null
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { optionsTargetTrack = null }) {
                    Text("Close", color = activeNavColor)
                }
            }
        )
    }
}

@Composable
private fun AuraMusicHeaderBar(
    title: String,
    activeProfile: UserProfile,
    onAvatarClick: () -> Unit,
    onOpenStudioEqualizer: (() -> Unit)? = null,
    leadingAction: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leadingAction != null) {
            leadingAction()
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = title,
            color = Color.White,
            fontSize = 32.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.5).sp,
            modifier = Modifier.weight(1f)
        )
        if (onOpenStudioEqualizer != null) {
            Box(
                modifier = Modifier
                    .padding(end = 10.dp)
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.10f))
                    .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                    .clickable(onClick = onOpenStudioEqualizer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = "Studio Equalizer",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(Color(activeProfile.avatarColorHex))
                .border(1.5.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                .clickable(onClick = onAvatarClick),
            contentAlignment = Alignment.Center
        ) {
            if (!activeProfile.avatarUrl.isNullOrBlank()) {
                AsyncImage(
                    model = rememberKestrelImageRequest(activeProfile.avatarUrl, width = 128, height = 128),
                    contentDescription = "Return to Profile",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = activeProfile.name.firstOrNull()?.uppercase() ?: "G",
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun AuraMusicListenNowTab(
    browseState: MusicBrowseUiState,
    activeProfile: UserProfile,
    accent: Color,
    bottomClearance: androidx.compose.ui.unit.Dp,
    onAvatarClick: () -> Unit,
    onOpenStudioEqualizer: (() -> Unit)? = null,
    onCardClick: (MusicCardItem, List<MusicCardItem>, String) -> Unit,
    onPlayTrack: (MusicTrack, List<MusicTrack>, String) -> Unit,
    onMoreTrack: (MusicTrack) -> Unit,
    onSelectEchoProvider: (String?) -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit
) {
    val listState = rememberLazyListState()

    LaunchedEffect(listState, browseState.shelves.size, browseState.hasMoreHome, browseState.isLoadingMoreHome) {
        if (!browseState.hasMoreHome) return@LaunchedEffect
        snapshotFlow {
            val info = listState.layoutInfo
            val total = info.totalItemsCount
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 0 && last >= total - 2
        }.distinctUntilChanged().collect { nearBottom ->
            if (nearBottom) onLoadMore()
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        item(key = "listen_now_header") {
            AuraMusicHeaderBar(
                title = "Listen Now",
                activeProfile = activeProfile,
                onAvatarClick = onAvatarClick,
                onOpenStudioEqualizer = onOpenStudioEqualizer
            )
        }

        if (browseState.echoProviders.isNotEmpty()) {
            item(key = "echo_provider_strip") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item(key = "echo_ytm") {
                        val active = browseState.selectedEchoProviderId == null
                        AuraMusicSourceChip(
                            label = "YouTube Music",
                            selected = active,
                            accent = accent,
                            onClick = { onSelectEchoProvider(null) }
                        )
                    }
                    items(browseState.echoProviders, key = { it.id }) { ep ->
                        val active = browseState.selectedEchoProviderId == ep.id
                        AuraMusicSourceChip(
                            label = ep.name,
                            selected = active,
                            accent = accent,
                            onClick = { onSelectEchoProvider(ep.id) }
                        )
                    }
                }
            }
        }

        if (browseState.isLoading && browseState.shelves.isEmpty()) {
            item(key = "listen_loading") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = accent)
                }
            }
        } else if (browseState.shelves.isEmpty() && browseState.errorMessage != null) {
            item(key = "listen_error") {
                AuraMusicErrorCard(
                    message = browseState.errorMessage,
                    accent = accent,
                    onRetry = onRetry
                )
            }
        } else {
            browseState.shelves.forEachIndexed { idx, shelf ->
                val tracksInShelf = shelf.items.mapNotNull { it.toTrackOrNull() }
                val isStackedTrackShelf = tracksInShelf.size >= 4 &&
                    (idx == 0 || shelf.isTwoColumnCompactList || shelf.title.contains("pick", true) || shelf.title.contains("trend", true))

                if (isStackedTrackShelf) {
                    item(key = "stacked_${idx}_${shelf.id}") {
                        AuraMusicFourRowTrackShelf(
                            title = shelf.title,
                            tracks = tracksInShelf,
                            onPlayTrack = { track -> onPlayTrack(track, tracksInShelf, shelf.title) },
                            onMoreTrack = onMoreTrack
                        )
                    }
                } else if (idx == 2 && shelf.items.isNotEmpty()) {
                    item(key = "made_for_you_${idx}_${shelf.id}") {
                        AuraMusicMadeForYouShelf(
                            cards = shelf.items,
                            onCardClick = { card -> onCardClick(card, shelf.items, shelf.title) }
                        )
                    }
                } else if (shelf.items.isNotEmpty()) {
                    item(key = "carousel_${idx}_${shelf.id}") {
                        AuraMusicSquareShelf(
                            title = shelf.title,
                            cards = shelf.items,
                            onCardClick = { card -> onCardClick(card, shelf.items, shelf.title) }
                        )
                    }
                }
            }

            if (browseState.isLoadingMoreHome) {
                item(key = "listen_loading_more") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = accent, modifier = Modifier.size(26.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun AuraMusicNewTab(
    browseState: MusicBrowseUiState,
    activeProfile: UserProfile,
    accent: Color,
    bottomClearance: androidx.compose.ui.unit.Dp,
    onAvatarClick: () -> Unit,
    onCardClick: (MusicCardItem, List<MusicCardItem>, String) -> Unit,
    onPlayTrack: (MusicTrack, List<MusicTrack>, String) -> Unit,
    onMoreTrack: (MusicTrack) -> Unit,
    onRetry: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        item(key = "new_header") {
            AuraMusicHeaderBar(
                title = "New",
                activeProfile = activeProfile,
                onAvatarClick = onAvatarClick
            )
        }

        if (browseState.isLoading && browseState.shelves.isEmpty()) {
            item(key = "new_loading") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = accent)
                }
            }
        } else if (browseState.shelves.isEmpty() && browseState.errorMessage != null) {
            item(key = "new_error") {
                AuraMusicErrorCard(
                    message = browseState.errorMessage,
                    accent = accent,
                    onRetry = onRetry
                )
            }
        } else {
            val allTracks = browseState.shelves
                .flatMap { shelf -> shelf.items.mapNotNull { it.toTrackOrNull() } }
                .distinctBy { it.videoId }

            if (allTracks.size >= 4) {
                item(key = "new_songs_4row") {
                    AuraMusicFourRowTrackShelf(
                        title = "New Songs",
                        tracks = allTracks.take(16),
                        onPlayTrack = { track -> onPlayTrack(track, allTracks, "New Songs") },
                        onMoreTrack = onMoreTrack
                    )
                }
            }

            val featuredCollections = browseState.shelves
                .flatMap { shelf -> shelf.items.filter { it.type == MusicItemType.ALBUM || it.type == MusicItemType.PLAYLIST } }
                .distinctBy { it.browseId ?: it.id }

            if (featuredCollections.isNotEmpty()) {
                item(key = "featured_playlists") {
                    AuraMusicSquareShelf(
                        title = "Featured Playlists",
                        cards = featuredCollections,
                        onCardClick = { card -> onCardClick(card, featuredCollections, "Featured Playlists") }
                    )
                }
            }

            browseState.shelves.forEachIndexed { idx, shelf ->
                if (shelf.items.isNotEmpty()) {
                    item(key = "new_shelf_${idx}_${shelf.id}") {
                        AuraMusicSquareShelf(
                            title = shelf.title,
                            cards = shelf.items,
                            onCardClick = { card -> onCardClick(card, shelf.items, shelf.title) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuraMusicLibraryTab(
    browseState: MusicBrowseUiState,
    artists: List<MusicCardItem>,
    playlists: List<MusicCardItem>,
    activeProfile: UserProfile,
    activeSubPage: AuraLibrarySubPage?,
    accent: Color,
    bottomClearance: androidx.compose.ui.unit.Dp,
    onAvatarClick: () -> Unit,
    onOpenSubPage: (AuraLibrarySubPage) -> Unit,
    onBackSubPage: () -> Unit,
    onPlayTrack: (MusicTrack, List<MusicTrack>, String) -> Unit,
    onOpenArtist: (MusicCardItem) -> Unit,
    onOpenPlaylist: (MusicCardItem) -> Unit,
    onMoreTrack: (MusicTrack) -> Unit
) {
    if (activeSubPage != null) {
        val tracks = when (activeSubPage) {
            AuraLibrarySubPage.FAVORITES -> browseState.likedTracks
            AuraLibrarySubPage.RECENT -> browseState.recentTracks
            AuraLibrarySubPage.DOWNLOADS -> browseState.downloadedTracks
            AuraLibrarySubPage.PLAYLISTS -> emptyList()
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(bottom = bottomClearance),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "lib_sub_header") {
                AuraMusicHeaderBar(
                    title = activeSubPage.title,
                    activeProfile = activeProfile,
                    onAvatarClick = onAvatarClick,
                    leadingAction = {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.08f))
                                .clickable(onClick = onBackSubPage),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = Color.White
                            )
                        }
                    }
                )
            }
            if (activeSubPage == AuraLibrarySubPage.PLAYLISTS) {
                if (playlists.isEmpty()) {
                    item(key = "playlists_empty") {
                        AuraMusicEmptyHint("Open playlists or albums from Listen Now and they will appear here.")
                    }
                } else {
                    items(playlists, key = { it.id }) { pl ->
                        AuraMusicPlaylistListRow(card = pl, onClick = { onOpenPlaylist(pl) })
                    }
                }
            } else if (tracks.isEmpty()) {
                item(key = "tracks_empty") {
                    val hint = when (activeSubPage) {
                        AuraLibrarySubPage.FAVORITES -> "Tap the star or heart on any song while playing to keep it here."
                        AuraLibrarySubPage.RECENT -> "Songs you listen to will show up in Recently Played."
                        AuraLibrarySubPage.DOWNLOADS -> "Download any track for instant offline playback."
                        else -> ""
                    }
                    AuraMusicEmptyHint(hint)
                }
            } else {
                items(tracks, key = { "${activeSubPage.name}_${it.videoId}" }) { tr ->
                    AuraMusicTrackListRow(
                        track = tr,
                        onClick = { onPlayTrack(tr, tracks, activeSubPage.title) },
                        onMore = { onMoreTrack(tr) }
                    )
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        item(key = "library_header") {
            AuraMusicHeaderBar(
                title = "Library",
                activeProfile = activeProfile,
                onAvatarClick = onAvatarClick
            )
        }

        // Apple-Music style summary list: Favorite Songs, Recently Played, Playlists (+ Downloads)
        item(key = "library_summary_rows") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
            ) {
                AuraLibrarySummaryRow(
                    icon = Icons.Rounded.Star,
                    label = "Favorite Songs",
                    count = browseState.likedTracks.size,
                    onClick = { onOpenSubPage(AuraLibrarySubPage.FAVORITES) }
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                AuraLibrarySummaryRow(
                    icon = Icons.Rounded.Schedule,
                    label = "Recently Played",
                    count = browseState.recentTracks.size,
                    onClick = { onOpenSubPage(AuraLibrarySubPage.RECENT) }
                )
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                AuraLibrarySummaryRow(
                    icon = Icons.Rounded.ArrowCircleDown,
                    label = "Playlists",
                    count = playlists.size,
                    onClick = { onOpenSubPage(AuraLibrarySubPage.PLAYLISTS) }
                )
                if (browseState.downloadedTracks.isNotEmpty()) {
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    AuraLibrarySummaryRow(
                        icon = Icons.Rounded.OfflinePin,
                        label = "Downloaded",
                        count = browseState.downloadedTracks.size,
                        onClick = { onOpenSubPage(AuraLibrarySubPage.DOWNLOADS) }
                    )
                }
            }
        }

        if (artists.isNotEmpty()) {
            item(key = "library_artists") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Artists",
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 18.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(artists, key = { it.id }) { artist ->
                            Column(
                                modifier = Modifier
                                    .width(104.dp)
                                    .clickable { onOpenArtist(artist) },
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                AsyncImage(
                                    model = rememberKestrelImageRequest(
                                        upgradeMusicArtworkUrl(artist.thumbnailUrl, 360),
                                        width = 300,
                                        height = 300
                                    ),
                                    contentDescription = artist.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(100.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF1A1D24))
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = artist.title,
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "library_favorites_header") {
            Text(
                text = "Favorite Songs",
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 18.dp)
            )
        }

        if (browseState.likedTracks.isEmpty()) {
            item(key = "library_favorites_empty") {
                Text(
                    text = "Tap the star on any song to keep it here.",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 15.sp,
                    modifier = Modifier.padding(horizontal = 18.dp)
                )
            }
        } else {
            items(browseState.likedTracks, key = { "fav_${it.videoId}" }) { track ->
                AuraMusicTrackListRow(
                    track = track,
                    onClick = { onPlayTrack(track, browseState.likedTracks, "Favorite Songs") },
                    onMore = { onMoreTrack(track) }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AuraMusicSearchTab(
    browseState: MusicBrowseUiState,
    artists: List<MusicCardItem>,
    recentQueries: List<String>,
    activeProfile: UserProfile,
    downloadedIds: Set<String>,
    accent: Color,
    bottomClearance: androidx.compose.ui.unit.Dp,
    onAvatarClick: () -> Unit,
    onQueryChange: (String) -> Unit,
    onSubmitSearch: (String) -> Unit,
    onSelectSuggestion: (String) -> Unit,
    onSelectFilter: (MusicSearchFilter) -> Unit,
    onClearRecent: () -> Unit,
    onCardClick: (MusicCardItem, List<MusicCardItem>, String) -> Unit,
    onDownloadTrack: (MusicTrack) -> Unit,
    onMoreTrack: (MusicTrack) -> Unit
) {
    val keyboard = LocalSoftwareKeyboardController.current

    val categoryThumbnails = remember(browseState.shelves) {
        browseState.shelves
            .flatMap { it.items }
            .mapNotNull { it.thumbnailUrl.takeIf { url -> url.isNotBlank() } }
            .distinct()
    }

    val recommendedTags = remember(artists) {
        buildList {
            artists.take(3).forEach { add(it.title) }
            addAll(listOf("Hip-Hop/Rap", "Pop", "Electronic", "R&B/Soul", "House", "Rock", "Latin", "Indie"))
        }.distinct().take(11)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item(key = "music_search_header") {
            AuraMusicHeaderBar(
                title = "Search",
                activeProfile = activeProfile,
                onAvatarClick = onAvatarClick
            )
        }

        // Rounded Pill Search Bar ("Artists, Songs, Playlists")
        item(key = "music_search_bar") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .height(48.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF1D1F24))
                    .border(1.dp, Color.White.copy(alpha = 0.08f), CircleShape)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.55f),
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (browseState.searchQuery.isEmpty()) {
                        Text(
                            text = "Artists, Songs, Playlists",
                            color = Color.White.copy(alpha = 0.5f),
                            fontSize = 15.sp
                        )
                    }
                    BasicTextField(
                        value = browseState.searchQuery,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
                        cursorBrush = SolidColor(accent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                keyboard?.hide()
                                onSubmitSearch(browseState.searchQuery)
                            }
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (browseState.searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { onQueryChange("") },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear",
                            tint = Color.White.copy(alpha = 0.65f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        if (browseState.searchQuery.isBlank()) {
            // Recent searches section
            if (recentQueries.isNotEmpty()) {
                item(key = "recent_searches_section") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Recent searches",
                                color = Color.White,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Clear",
                                color = Color.White.copy(alpha = 0.65f),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.clickable(onClick = onClearRecent)
                            )
                        }
                        recentQueries.forEach { query ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        keyboard?.hide()
                                        onSelectSuggestion(query)
                                    }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.History,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.65f),
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = query,
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Recommended Searches Chips
            item(key = "recommended_searches_section") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Recommended Searches",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        recommendedTags.forEachIndexed { idx, tag ->
                            val hasBorder = idx < 7
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (hasBorder) Color(0xFF0E1015) else Color.Transparent)
                                    .then(
                                        if (hasBorder) {
                                            Modifier.border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape)
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .clickable {
                                        keyboard?.hide()
                                        onSelectSuggestion(tag)
                                    }
                                    .padding(horizontal = 16.dp, vertical = 9.dp)
                            ) {
                                Text(
                                    text = tag,
                                    color = Color.White.copy(alpha = 0.92f),
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            // Browse Categories 2-Column Tinted Cards with tilted bottom-right artwork
            item(key = "browse_categories_header") {
                Text(
                    text = "Browse Categories",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 18.dp)
                )
            }

            val rows = DefaultMusicBrowseCategories.chunked(2)
            itemsIndexed(rows, key = { rIdx, _ -> "cat_row_$rIdx" }) { rIdx, pair ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEachIndexed { cIdx, cat ->
                        val artIndex = rIdx * 2 + cIdx
                        val thumb = categoryThumbnails.getOrNull(artIndex % categoryThumbnails.size.coerceAtLeast(1))
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(106.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    Brush.linearGradient(listOf(cat.startColor, cat.endColor))
                                )
                                .clickable {
                                    keyboard?.hide()
                                    onSelectSuggestion(cat.query)
                                }
                        ) {
                            if (!thumb.isNullOrBlank()) {
                                AsyncImage(
                                    model = rememberKestrelImageRequest(upgradeMusicArtworkUrl(thumb, 320), width = 260, height = 260),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .offset(x = 8.dp, y = 10.dp)
                                        .size(68.dp)
                                        .rotate(-10f)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                            }
                            Text(
                                text = cat.title,
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(14.dp)
                            )
                        }
                    }
                    if (pair.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        } else {
            // Filter Pills
            item(key = "search_filter_row") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(MusicSearchFilter.entries, key = { it.name }) { filter ->
                        val active = filter == browseState.searchFilter
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (active) accent else Color(0xFF1A1E26))
                                .clickable { onSelectFilter(filter) }
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = filter.label,
                                color = if (active) Color.Black else Color.White.copy(alpha = 0.85f),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Autocomplete Suggestions
            if (browseState.isShowingSuggestions && browseState.searchSuggestions.isNotEmpty()) {
                items(browseState.searchSuggestions, key = { "sug_$it" }) { sug ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                keyboard?.hide()
                                onSelectSuggestion(sug)
                            }
                            .padding(horizontal = 20.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.55f),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = sug,
                            color = Color.White,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (browseState.isSearching) {
                item(key = "music_searching_spinner") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = accent)
                    }
                }
            } else {
                browseState.searchResults.forEachIndexed { sIdx, shelf ->
                    if (shelf.items.isNotEmpty()) {
                        item(key = "sr_hdr_${sIdx}_${shelf.id}") {
                            Text(
                                text = shelf.title,
                                color = Color.White,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 18.dp)
                            )
                        }
                        itemsIndexed(shelf.items, key = { cIdx, c -> "sr_${sIdx}_${cIdx}_${c.id}" }) { _, card ->
                            val track = card.toTrackOrNull()
                            val isDownloaded = card.videoId != null && card.videoId in downloadedIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        keyboard?.hide()
                                        onCardClick(card, shelf.items, shelf.title)
                                    }
                                    .padding(horizontal = 18.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val thumbShape = if (card.type == MusicItemType.ARTIST) CircleShape else RoundedCornerShape(10.dp)
                                AsyncImage(
                                    model = rememberKestrelImageRequest(
                                        upgradeMusicArtworkUrl(card.thumbnailUrl, 240), width = 180, height = 180
                                    ),
                                    contentDescription = card.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(thumbShape)
                                        .background(Color(0xFF1A1E26))
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = card.title,
                                        color = Color.White,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = card.subtitle,
                                        color = Color.White.copy(alpha = 0.6f),
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (isDownloaded) {
                                    Icon(
                                        imageVector = Icons.Rounded.OfflinePin,
                                        contentDescription = "Downloaded",
                                        tint = accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else if (track != null) {
                                    IconButton(onClick = { onDownloadTrack(track) }) {
                                        Icon(
                                            imageVector = Icons.Outlined.Download,
                                            contentDescription = "Download",
                                            tint = Color.White.copy(alpha = 0.6f),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                if (track != null) {
                                    IconButton(onClick = { onMoreTrack(track) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.MoreVert,
                                            contentDescription = "Options",
                                            tint = Color.White.copy(alpha = 0.6f),
                                            modifier = Modifier.size(20.dp)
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
}

@Composable
private fun AuraMusicFourRowTrackShelf(
    title: String,
    tracks: List<MusicTrack>,
    onPlayTrack: (MusicTrack) -> Unit,
    onMoreTrack: (MusicTrack) -> Unit
) {
    val columns = remember(tracks) { tracks.chunked(4) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = title,
            color = Color.White,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 18.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            itemsIndexed(columns, key = { idx, _ -> "${title}_col_$idx" }) { _, columnTracks ->
                Column(modifier = Modifier.width(308.dp)) {
                    columnTracks.forEachIndexed { rIdx, tr ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPlayTrack(tr) }
                                .padding(vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AsyncImage(
                                model = rememberKestrelImageRequest(
                                    upgradeMusicArtworkUrl(tr.thumbnailUrl, 200), width = 160, height = 160
                                ),
                                contentDescription = tr.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(Color(0xFF1A1E26))
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tr.title,
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = tr.artist.ifBlank { "Unknown Artist" },
                                    color = Color.White.copy(alpha = 0.6f),
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { onMoreTrack(tr) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = "More",
                                    tint = Color.White.copy(alpha = 0.45f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        if (rIdx < columnTracks.lastIndex) {
                            HorizontalDivider(
                                color = Color.White.copy(alpha = 0.08f),
                                modifier = Modifier.padding(start = 62.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuraMusicMadeForYouShelf(
    cards: List<MusicCardItem>,
    onCardClick: (MusicCardItem) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        itemsIndexed(cards, key = { idx, c -> "mfy_${idx}_${c.id}" }) { idx, card ->
            val gradientEnd = when (idx % 3) {
                0 -> Color(0xFF845546)
                1 -> Color(0xFF54524C)
                else -> Color(0xFF34485E)
            }
            Box(
                modifier = Modifier
                    .width(214.dp)
                    .height(256.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF191C22))
                    .clickable { onCardClick(card) }
            ) {
                AsyncImage(
                    model = rememberKestrelImageRequest(
                        upgradeMusicArtworkUrl(card.thumbnailUrl, 600), width = 420, height = 420
                    ),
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
                                    0.0f to Color.Transparent,
                                    0.55f to Color.Transparent,
                                    0.82f to gradientEnd.copy(alpha = 0.9f),
                                    1.0f to gradientEnd
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(14.dp)
                ) {
                    Text(
                        text = "Made for You",
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = card.title,
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = card.subtitle,
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun AuraMusicSquareShelf(
    title: String,
    cards: List<MusicCardItem>,
    onCardClick: (MusicCardItem) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = title,
            color = Color.White,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 18.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            itemsIndexed(cards, key = { idx, c -> "${title}_sq_${idx}_${c.id}" }) { _, card ->
                val shape = if (card.type == MusicItemType.ARTIST) CircleShape else RoundedCornerShape(14.dp)
                Column(
                    modifier = Modifier
                        .width(166.dp)
                        .clickable { onCardClick(card) }
                ) {
                    AsyncImage(
                        model = rememberKestrelImageRequest(
                            upgradeMusicArtworkUrl(card.thumbnailUrl, 600), width = 360, height = 360
                        ),
                        contentDescription = card.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(166.dp)
                            .clip(shape)
                            .background(Color(0xFF1A1E26))
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = card.title,
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (card.subtitle.isNotBlank()) {
                        Text(
                            text = card.subtitle,
                            color = Color.White.copy(alpha = 0.6f),
                            fontSize = 12.5.sp,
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
private fun AuraLibrarySummaryRow(
    icon: ImageVector,
    label: String,
    count: Int,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = Color.White,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(16.dp))
        Text(
            text = label,
            color = Color.White,
            fontSize = 17.sp,
            fontWeight = FontWeight.Normal,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = count.toString(),
            color = Color.White.copy(alpha = 0.56f),
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(Modifier.width(6.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.35f),
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun AuraMusicMiniPlayerPill(
    playerState: MusicPlayerUiState,
    trackTitle: String,
    artistName: String,
    artworkUrl: String,
    isPlaying: Boolean,
    onExpandPlayer: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onForward10s: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .shadow(16.dp, CircleShape, ambientColor = Color.Black, spotColor = Color.Black)
            .clip(CircleShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF23262E).copy(alpha = 0.90f),
                        Color(0xFF121419).copy(alpha = 0.95f)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.24f),
                        Color.White.copy(alpha = 0.08f)
                    )
                ),
                shape = CircleShape
            )
            .clickable(onClick = onExpandPlayer)
            .padding(start = 10.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = rememberKestrelImageRequest(artworkUrl, width = 128, height = 128),
            contentDescription = trackTitle,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Color(0xFF282C34))
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = trackTitle,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = artistName.ifBlank { "Unknown Artist" },
                color = Color.White.copy(alpha = 0.68f),
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (playerState.isBuffering || playerState.isResolvingStream) {
            CircularProgressIndicator(
                color = Color.White,
                strokeWidth = 2.dp,
                modifier = Modifier
                    .padding(horizontal = 10.dp)
                    .size(20.dp)
            )
        } else {
            IconButton(onClick = onTogglePlayPause) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
        IconButton(onClick = onForward10s) {
            Icon(
                imageVector = Icons.Rounded.Forward10,
                contentDescription = "Forward 10s",
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun AuraMusicDetachedBottomBar(
    activeTab: Int,
    activeColor: Color,
    onSelectTab: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Left Frosted Glass Pill: Home | New | Library
        Row(
            modifier = Modifier
                .weight(1f)
                .height(64.dp)
                .shadow(18.dp, CircleShape, ambientColor = Color.Black, spotColor = Color.Black)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF252830).copy(alpha = 0.88f),
                            Color(0xFF12141A).copy(alpha = 0.94f)
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.28f),
                            Color.White.copy(alpha = 0.08f)
                        )
                    ),
                    shape = CircleShape
                )
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val items = listOf(
                Triple(0, "Home", Icons.Rounded.Home),
                Triple(1, "New", Icons.Rounded.GridView),
                Triple(2, "Library", Icons.Rounded.LibraryMusic)
            )
            items.forEach { (idx, label, icon) ->
                val selected = activeTab == idx
                val scale by animateFloatAsState(
                    targetValue = if (selected) 1.08f else 1f,
                    animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
                    label = "music_nav_$idx"
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onSelectTab(idx) }
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = if (selected) activeColor else Color.White.copy(alpha = 0.86f),
                        modifier = Modifier
                            .size(24.dp)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            }
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = label,
                        color = if (selected) activeColor else Color.White.copy(alpha = 0.72f),
                        fontSize = 10.5.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                    )
                }
            }
        }

        // Right Separate Circular Frosted Search Orb
        val searchSelected = activeTab == 3
        Box(
            modifier = Modifier
                .size(64.dp)
                .shadow(18.dp, CircleShape, ambientColor = Color.Black, spotColor = Color.Black)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF252830).copy(alpha = 0.88f),
                            Color(0xFF12141A).copy(alpha = 0.94f)
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.28f),
                            Color.White.copy(alpha = 0.08f)
                        )
                    ),
                    shape = CircleShape
                )
                .clickable { onSelectTab(3) },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = "Search Music",
                tint = if (searchSelected) activeColor else Color.White,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

@Composable
private fun AuraMusicCollectionDetailView(
    detail: MusicCollectionDetail,
    isLoading: Boolean,
    downloadedIds: Set<String>,
    accent: Color,
    onAccent: Color,
    bottomClearance: androidx.compose.ui.unit.Dp,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onDownloadAll: () -> Unit,
    onPlayTrack: (MusicTrack) -> Unit,
    onDownloadTrack: (MusicTrack) -> Unit,
    onMoreTrack: (MusicTrack) -> Unit,
    onOpenSubCard: (MusicCardItem) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "col_detail_hdr") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.08f))
                            .clickable(onClick = onBack),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                    Text(
                        text = detail.itemType.name.lowercase().replaceFirstChar { it.uppercase() },
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.width(40.dp))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = rememberKestrelImageRequest(
                            upgradeMusicArtworkUrl(detail.thumbnailUrl, 600), width = 420, height = 420
                        ),
                        contentDescription = detail.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(118.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xFF1A1E26))
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = detail.title,
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (detail.subtitle.isNotBlank()) {
                            Text(
                                text = detail.subtitle,
                                color = Color.White.copy(alpha = 0.65f),
                                fontSize = 13.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (detail.tracks.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(accent)
                                .clickable(onClick = onPlayAll)
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null, tint = onAccent, modifier = Modifier.size(18.dp))
                            Text("Play All", color = onAccent, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                        }
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.1f))
                                .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                                .clickable(onClick = onDownloadAll)
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Outlined.Download, null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Text("Download All", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                        }
                    }
                }
            }
        }

        if (isLoading) {
            item(key = "col_loading") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = accent)
                }
            }
        }

        itemsIndexed(detail.tracks, key = { idx, t -> "dt_${idx}_${t.videoId}" }) { idx, tr ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onPlayTrack(tr) }
                    .padding(horizontal = 18.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${idx + 1}",
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 13.sp,
                    modifier = Modifier.width(26.dp)
                )
                AsyncImage(
                    model = rememberKestrelImageRequest(upgradeMusicArtworkUrl(tr.thumbnailUrl, 200), width = 140, height = 140),
                    contentDescription = tr.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF1A1E26))
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr.title,
                        color = Color.White,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = tr.artist,
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (tr.videoId in downloadedIds) {
                    Icon(Icons.Rounded.OfflinePin, "Downloaded", tint = accent, modifier = Modifier.size(18.dp))
                } else {
                    IconButton(onClick = { onDownloadTrack(tr) }) {
                        Icon(Icons.Outlined.Download, "Download", tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(19.dp))
                    }
                }
                IconButton(onClick = { onMoreTrack(tr) }) {
                    Icon(Icons.Rounded.MoreVert, "Options", tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(19.dp))
                }
            }
        }

        detail.shelves.forEachIndexed { sIdx, shelf ->
            if (shelf.items.isNotEmpty()) {
                item(key = "col_sub_${sIdx}_${shelf.id}") {
                    AuraMusicSquareShelf(
                        title = shelf.title,
                        cards = shelf.items,
                        onCardClick = onOpenSubCard
                    )
                }
            }
        }
    }
}

@Composable
private fun AuraMusicTrackListRow(
    track: MusicTrack,
    onClick: () -> Unit,
    onMore: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = rememberKestrelImageRequest(upgradeMusicArtworkUrl(track.thumbnailUrl, 200), width = 160, height = 160),
            contentDescription = track.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF1A1E26))
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = track.artist.ifBlank { "Unknown Artist" },
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = onMore) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = "Options",
                tint = Color.White.copy(alpha = 0.55f),
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
private fun AuraMusicPlaylistListRow(
    card: MusicCardItem,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = rememberKestrelImageRequest(upgradeMusicArtworkUrl(card.thumbnailUrl, 220), width = 180, height = 180),
            contentDescription = card.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(54.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF1A1E26))
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = card.title,
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = card.subtitle.ifBlank { "Playlist" },
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.45f)
        )
    }
}

@Composable
private fun AuraMusicSourceChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) accent else Color(0xFF171A21))
            .border(1.dp, if (selected) accent else Color.White.copy(alpha = 0.14f), CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            color = if (selected) Color.Black else Color.White,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun AuraMusicErrorCard(
    message: String,
    accent: Color,
    onRetry: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF12151C))
            .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(18.dp))
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = message,
            color = Color.White.copy(alpha = 0.8f),
            fontSize = 14.sp,
            textAlign = TextAlign.Center
        )
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(accent)
                .clickable(onClick = onRetry)
                .padding(horizontal = 18.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(Icons.Rounded.Refresh, null, tint = Color.Black, modifier = Modifier.size(16.dp))
            Text("Retry", color = Color.Black, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun AuraMusicEmptyHint(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = Color.White.copy(alpha = 0.6f),
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            lineHeight = 20.sp
        )
    }
}

@Composable
private fun AuraMusicActionOption(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(20.dp))
        Text(label, color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
    }
}
