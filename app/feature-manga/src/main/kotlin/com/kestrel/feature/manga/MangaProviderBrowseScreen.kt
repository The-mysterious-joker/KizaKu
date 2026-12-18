// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.manga

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import coil3.compose.SubcomposeAsyncImage
import coil3.compose.SubcomposeAsyncImageContent
import com.kestrel.core.designsystem.CinematicContentReveal
import com.kestrel.core.designsystem.CinematicLoadingOverlay
import com.kestrel.core.designsystem.EmptyStateView
import com.kestrel.core.designsystem.GlassSearchField
import com.kestrel.core.designsystem.KestrelTheme
import com.kestrel.core.designsystem.hikariPosterGlow
import com.kestrel.core.designsystem.rememberHikariPosterGlowColor
import com.kestrel.core.designsystem.rememberKestrelFling
import com.kestrel.core.designsystem.rememberKestrelImageRequest
import com.kestrel.domain.model.MangaBrowseMode
import com.kestrel.domain.model.MangaSummary
import com.kestrel.domain.repository.MangaRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.net.URLDecoder
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject

data class MangaProviderBrowseUiState(
    val sourceId: String = "",
    val sourceName: String = "",
    val isNovel: Boolean = false,
    val browseMode: MangaBrowseMode = MangaBrowseMode.POPULAR,
    val query: String = "",
    val items: List<MangaSummary> = emptyList(),
    val currentPage: Int = 1,
    val hasNextPage: Boolean = false,
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class MangaProviderBrowseViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val mangaRepository: MangaRepository
) : ViewModel() {

    private val sourceId: String =
        URLDecoder.decode(savedStateHandle.get<String>("sourceId").orEmpty(), "UTF-8")
    private val sourceName: String =
        URLDecoder.decode(savedStateHandle.get<String>("sourceName").orEmpty(), "UTF-8")
    private val isNovel: Boolean = savedStateHandle.get<Boolean>("isNovel") ?: false

    private val _uiState = MutableStateFlow(
        MangaProviderBrowseUiState(
            sourceId = sourceId,
            sourceName = sourceName.ifBlank { "Provider" },
            isNovel = isNovel
        )
    )
    val uiState: StateFlow<MangaProviderBrowseUiState> = _uiState.asStateFlow()

    private val requestSeq = AtomicInteger(0)
    private var loadJob: Job? = null
    private var loadMoreJob: Job? = null

    init {
        loadCatalog()
    }

    fun onQueryChanged(value: String) {
        _uiState.update { it.copy(query = value) }
    }

    fun selectBrowseMode(mode: MangaBrowseMode) {
        if (_uiState.value.browseMode == mode && _uiState.value.query.isBlank()) return
        _uiState.update { it.copy(browseMode = mode, query = "") }
        loadCatalog()
    }

    fun submitSearch() {
        loadCatalog()
    }

    fun clearSearch() {
        _uiState.update { it.copy(query = "") }
        loadCatalog()
    }

    fun loadCatalog() {
        loadJob?.cancel()
        loadMoreJob?.cancel()
        val reqId = requestSeq.incrementAndGet()
        val snap = _uiState.value
        val trimmedQuery = snap.query.trim()
        val targetSourceId = snap.sourceId.ifBlank { null }

        loadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    items = emptyList(),
                    currentPage = 1,
                    hasNextPage = false,
                    isLoading = true,
                    isLoadingMore = false,
                    error = null
                )
            }
            val result = if (snap.isNovel) {
                if (trimmedQuery.isNotBlank()) {
                    mangaRepository.searchNovels(trimmedQuery, targetSourceId, 1)
                } else {
                    mangaRepository.browseNovelsPopular(targetSourceId, 1)
                }
            } else {
                when {
                    trimmedQuery.isNotBlank() ->
                        mangaRepository.searchManga(trimmedQuery, targetSourceId, 1)
                    snap.browseMode == MangaBrowseMode.LATEST ->
                        mangaRepository.browseLatest(targetSourceId, 1)
                    else ->
                        mangaRepository.browsePopular(targetSourceId, 1)
                }
            }

            if (requestSeq.get() != reqId) return@launch
            result.onSuccess { page ->
                _uiState.update {
                    it.copy(
                        items = page.items.distinctBy { m -> m.id },
                        currentPage = 1,
                        hasNextPage = page.hasNextPage,
                        isLoading = false,
                        error = null
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        items = emptyList(),
                        currentPage = 1,
                        hasNextPage = false,
                        isLoading = false,
                        error = err.message ?: "Failed to load titles from ${snap.sourceName}"
                    )
                }
            }
        }
    }

    fun loadNextPage() {
        val snap = _uiState.value
        if (snap.isLoading || snap.isLoadingMore || !snap.hasNextPage) return
        val reqId = requestSeq.get()
        val nextPage = snap.currentPage + 1
        val trimmedQuery = snap.query.trim()
        val targetSourceId = snap.sourceId.ifBlank { null }

        loadMoreJob?.cancel()
        loadMoreJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true) }
            val result = if (snap.isNovel) {
                if (trimmedQuery.isNotBlank()) {
                    mangaRepository.searchNovels(trimmedQuery, targetSourceId, nextPage)
                } else {
                    mangaRepository.browseNovelsPopular(targetSourceId, nextPage)
                }
            } else {
                when {
                    trimmedQuery.isNotBlank() ->
                        mangaRepository.searchManga(trimmedQuery, targetSourceId, nextPage)
                    snap.browseMode == MangaBrowseMode.LATEST ->
                        mangaRepository.browseLatest(targetSourceId, nextPage)
                    else ->
                        mangaRepository.browsePopular(targetSourceId, nextPage)
                }
            }
            if (requestSeq.get() != reqId) return@launch
            result.onSuccess { page ->
                _uiState.update { cur ->
                    val existing = cur.items.asSequence().map { it.id }.toHashSet()
                    val added = page.items.filter { it.id !in existing }
                    cur.copy(
                        items = cur.items + added,
                        currentPage = nextPage,
                        hasNextPage = page.hasNextPage && added.isNotEmpty(),
                        isLoadingMore = false
                    )
                }
            }.onFailure {
                _uiState.update { it.copy(isLoadingMore = false, hasNextPage = false) }
            }
        }
    }
}

/**
 * Dedicated per-provider Manga/Novel browsing page.
 *
 * Strictly focused and clean — contains ONLY:
 * - Back navigation + selected provider title
 * - Popular button
 * - Latest button
 * - Search button + functional search bar scoped to the selected provider
 * - Paginated 3-column manga/novel title listing with real artwork from the selected provider
 *
 * Uses Kestrel's intended non-purple theme tokens via [rememberMangaThemeColors].
 */
@Composable
fun MangaProviderBrowseScreen(
    onBack: () -> Unit,
    onOpenManga: (MangaSummary) -> Unit,
    onOpenNovel: (MangaSummary) -> Unit = onOpenManga,
    modifier: Modifier = Modifier,
    viewModel: MangaProviderBrowseViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = rememberMangaThemeColors()

    val activeTitle = when {
        state.query.isNotBlank() -> "Search"
        state.browseMode == MangaBrowseMode.LATEST -> "Latest"
        else -> "Popular"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Maximized compact top bar: Back button + ONE inline Search bar (no duplicate header/search!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceLow)
                    .border(1.dp, colors.borderSubtle, CircleShape)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Back",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }

            GlassSearchField(
                value = state.query,
                onValueChange = viewModel::onQueryChanged,
                placeholder = "Search ${state.sourceName}…",
                onSearch = viewModel::submitSearch,
                onClear = viewModel::clearSearch,
                modifier = Modifier.weight(1f)
            )
        }

        // Compact Popular & Latest chips right above the maximized manga grid
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProviderBrowseTabButton(
                label = "Popular",
                selected = state.query.isBlank() && state.browseMode == MangaBrowseMode.POPULAR,
                accent = colors.accent,
                onAccent = colors.onAccent,
                surface = colors.surfaceLow,
                border = colors.borderSubtle,
                textSecondary = colors.textSecondary,
                onClick = { viewModel.selectBrowseMode(MangaBrowseMode.POPULAR) }
            )
            if (!state.isNovel) {
                ProviderBrowseTabButton(
                    label = "Latest",
                    selected = state.query.isBlank() && state.browseMode == MangaBrowseMode.LATEST,
                    accent = colors.accent,
                    onAccent = colors.onAccent,
                    surface = colors.surfaceLow,
                    border = colors.borderSubtle,
                    textSecondary = colors.textSecondary,
                    onClick = { viewModel.selectBrowseMode(MangaBrowseMode.LATEST) }
                )
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = state.sourceName,
                color = colors.textMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Content listing: Cinematic 3D Anticipation Loading -> Error / Empty / 3-column grid
        CinematicContentReveal(
            isLoading = state.isLoading,
            stages = listOf(
                "Connecting to ${state.sourceName}...",
                "Loading ${activeTitle.lowercase(Locale.US)} titles...",
                "Syncing cover artwork..."
            ),
            loadingContent = {
                CinematicLoadingOverlay(
                    stages = listOf(
                        "Connecting to ${state.sourceName}...",
                        "Loading ${activeTitle.lowercase(Locale.US)} titles...",
                        "Syncing cover artwork..."
                    ),
                    active = state.isLoading
                )
            },
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                when {
                    state.error != null && state.items.isEmpty() -> {
                        EmptyStateView(
                            icon = Icons.Outlined.ErrorOutline,
                            title = "Failed to load ${state.sourceName}",
                            description = state.error.orEmpty(),
                            actionLabel = "Retry",
                            onAction = viewModel::loadCatalog
                        )
                    }
                    state.items.isEmpty() -> {
                        EmptyStateView(
                            icon = Icons.Outlined.AutoStories,
                            title = "No titles found",
                            description = if (state.query.isNotBlank()) {
                                "No matches for \"${state.query}\" on ${state.sourceName}."
                            } else {
                                "${state.sourceName} returned no titles for $activeTitle."
                            },
                            actionLabel = "Retry",
                            onAction = viewModel::loadCatalog
                        )
                    }
                    else -> {
                        ProviderMangaGrid(
                            items = state.items,
                            hasNextPage = state.hasNextPage,
                            isLoadingMore = state.isLoadingMore,
                            accent = colors.accent,
                            surface = colors.surfaceLow,
                            border = colors.borderSubtle,
                            textPrimary = colors.textPrimary,
                            textMuted = colors.textMuted,
                            onLoadMore = viewModel::loadNextPage,
                            onOpenItem = { item ->
                                if (state.isNovel) onOpenNovel(item) else onOpenManga(item)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProviderBrowseTabButton(
    label: String,
    selected: Boolean,
    accent: Color,
    onAccent: Color,
    surface: Color,
    border: Color,
    textSecondary: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) accent else surface)
            .border(1.dp, if (selected) accent else border, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) onAccent else textSecondary,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
private fun ProviderMangaGrid(
    items: List<MangaSummary>,
    hasNextPage: Boolean,
    isLoadingMore: Boolean,
    accent: Color,
    surface: Color,
    border: Color,
    textPrimary: Color,
    textMuted: Color,
    onLoadMore: () -> Unit,
    onOpenItem: (MangaSummary) -> Unit
) {
    val gridState = rememberLazyGridState()
    val distinctItems = remember(items) { items.distinctBy { it.id } }
    val posterDisplay = KestrelTheme.posterDisplay

    LaunchedEffect(gridState, distinctItems.size, hasNextPage, isLoadingMore) {
        snapshotFlow {
            val info = gridState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            lastVisible to info.totalItemsCount
        }
            .distinctUntilChanged()
            .collect { (lastVisible, total) ->
                if (total > 0 && lastVisible >= total - 6 && hasNextPage && !isLoadingMore) {
                    onLoadMore()
                }
            }
    }

    LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Fixed(3),
        flingBehavior = rememberKestrelFling(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 2.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(distinctItems, key = { it.id }) { item ->
            val glowColor by rememberHikariPosterGlowColor(
                imageUrl = item.coverUrl,
                enabled = posterDisplay.hikariGlow,
                headers = item.coverHeaders
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenItem(item) },
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.68f)
                        .hikariPosterGlow(
                            glowColor = glowColor,
                            cornerRadius = 12.dp,
                            enabled = posterDisplay.hikariGlow
                        )
                        .clip(RoundedCornerShape(12.dp))
                        .background(surface)
                        .border(
                            1.dp,
                            if (posterDisplay.hikariGlow) glowColor.copy(alpha = 0.55f) else border,
                            RoundedCornerShape(12.dp)
                        )
                ) {
                    val req = rememberKestrelImageRequest(
                        url = item.coverUrl,
                        headers = item.coverHeaders,
                        width = 300,
                        height = 440
                    )
                    SubcomposeAsyncImage(
                        model = req,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                        loading = {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(surface)
                            )
                        },
                        error = {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(surface),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AutoStories,
                                    contentDescription = null,
                                    tint = textMuted.copy(alpha = 0.5f),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        },
                        success = { SubcomposeAsyncImageContent() }
                    )

                    item.rating?.takeIf { it > 0.0 }?.let { rating ->
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(5.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color.Black.copy(alpha = 0.72f))
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = String.format(Locale.US, "%.1f", rating),
                                color = Color(0xFFFBBF24),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (posterDisplay.showTitles) {
                    Text(
                        text = item.title,
                        color = textPrimary,
                        fontSize = 12.5.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (isLoadingMore || (!hasNextPage && distinctItems.isNotEmpty())) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "provider_grid_footer") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isLoadingMore) {
                        CircularProgressIndicator(
                            color = accent,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(24.dp)
                        )
                    } else {
                        Text(
                            text = "End of list",
                            color = textMuted,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}
