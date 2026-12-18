// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.home

import androidx.compose.material.icons.rounded.Menu
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.snapshotFlow
import com.kestrel.core.designsystem.KizakuLiveRecommendationsStore
import com.kestrel.domain.model.DefaultHomeGenreFilters
import com.kestrel.domain.model.HomeDiscoverType
import com.kestrel.domain.model.HomeGenreFilter
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import com.kestrel.core.designsystem.rememberDynamicPosterColor
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.util.lerp
import androidx.compose.foundation.pager.PageSize
import com.kestrel.core.designsystem.KestrelTheme
import kotlin.math.absoluteValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import androidx.compose.material.icons.rounded.ThumbUp
import com.kestrel.core.designsystem.AnisuFrostedCard
import com.kestrel.core.designsystem.AnisuFrostedTopBar
import com.kestrel.core.designsystem.AtelierBackdropLayer
import com.kestrel.core.designsystem.Cinematic3DPerspectiveCard
import com.kestrel.core.designsystem.CinematicAnticipationText
import com.kestrel.core.designsystem.CinematicCardPairSkeleton
import com.kestrel.core.designsystem.CinematicGreenSpinner
import com.kestrel.core.designsystem.KizakuLiveSignalOverlay
import com.kestrel.core.designsystem.KizakuLiveSignalStore
import com.kestrel.core.designsystem.KizakuUserBadgesRow
import com.kestrel.core.designsystem.POSTER_REQUEST_HEIGHT
import com.kestrel.core.designsystem.POSTER_REQUEST_WIDTH
import com.kestrel.core.designsystem.WithoutPlatformOverscroll
import com.kestrel.core.designsystem.hikariPosterGlow
import com.kestrel.core.designsystem.kestrelPressScale
import com.kestrel.core.designsystem.onPrimaryColor
import com.kestrel.core.designsystem.primaryColor
import com.kestrel.core.designsystem.rememberHikariPosterGlowColor
import com.kestrel.core.designsystem.rememberKestrelFling
import com.kestrel.core.designsystem.rememberKestrelImageRequest
import com.kestrel.core.preferences.AtelierCardPreset
import com.kestrel.core.preferences.CircleMediaCategory
import com.kestrel.core.preferences.CircleRecommendationRecord
import com.kestrel.core.preferences.KestrelAtelierStore
import kotlinx.coroutines.launch
import com.kestrel.domain.model.AnisuUiRedesignSettings
import com.kestrel.domain.model.CatalogRow
import com.kestrel.domain.model.MediaDetails
import com.kestrel.domain.model.MediaSummary
import com.kestrel.domain.model.MediaType
import com.kestrel.domain.model.PhoneHeaderStyle
import kotlinx.coroutines.delay
import java.util.Locale

/**
 * Aura Glass full-bleed Home Screen with:
 * - Full-bleed hero pager with top-right Provider Selector Pill + Notification Bell button
 * - Official transparent Title Logo (or centered drop-shadow title), Genre pills, animated Rating & Year
 * - Dynamic Home rows driven by Settings -> Home Layout order and visibility toggles
 * - Tap any row header ">" to open the 3-column frosted-header category grid
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnisuHomeScreen(
    heroItems: List<MediaSummary>,
    catalogRows: List<CatalogRow>,
    favoriteIds: Set<String>,
    settings: AnisuUiRedesignSettings,
    onOpenDetails: (MediaSummary) -> Unit,
    onToggleFavorite: (MediaSummary) -> Unit,
    onOpenNotifications: () -> Unit,
    modifier: Modifier = Modifier,
    heroDetails: Map<String, MediaDetails> = emptyMap(),
    onRequestHeroDetails: (MediaSummary) -> Unit = {},
    activeProviderName: String? = null,
    onOpenProviderPicker: () -> Unit = {},
    unreadNotificationCount: Int = 0,
    isLoading: Boolean = false,
    isRefreshing: Boolean = false,
    isLoadingMore: Boolean = false,
    hasMorePages: Boolean = false,
    activeDiscoverType: HomeDiscoverType? = null,
    activeDiscoverGenre: HomeGenreFilter? = null,
    tmdbPersonalKeyActive: Boolean = false,
    onSelectDiscoverType: (HomeDiscoverType?) -> Unit = {},
    onSelectDiscoverGenre: (HomeGenreFilter?) -> Unit = {},
    onLoadMore: () -> Unit = {},
    providerErrors: List<String> = emptyList(),
    onRetryCatalog: () -> Unit = {},
    onPlayMedia: (MediaSummary) -> Unit = onOpenDetails,
    dynamicBackgroundEnabled: Boolean = settings.dynamicPosterBackground,
    onOpenMenu: (() -> Unit)? = null
) {
    var expandedCategoryRow by remember { mutableStateOf<CatalogRow?>(null) }

    val heroSlice = remember(heroItems) { heroItems.take(8) }
    var activeHeroMedia by remember(heroSlice) { mutableStateOf(heroSlice.firstOrNull()) }
    var activeHeroPosterUrl by remember(heroSlice) {
        mutableStateOf(
            heroSlice.firstOrNull()?.let {
                it.posterUrl?.takeIf { u -> u.isNotBlank() } ?: it.backdropUrl
            }
        )
    }
    val activeHeroFallbackUrl = activeHeroMedia?.backdropUrl?.takeIf { it.isNotBlank() }
        ?: activeHeroMedia?.posterUrl?.takeIf { it.isNotBlank() }
        ?: heroSlice.firstOrNull()?.backdropUrl
    val activeHeroHeaders = activeHeroMedia?.posterHeaders ?: heroSlice.firstOrNull()?.posterHeaders.orEmpty()
    val effectiveDynamicBg = dynamicBackgroundEnabled || settings.dynamicPosterBackground
    val dynamicBgColor by rememberDynamicPosterColor(
        imageUrl = activeHeroPosterUrl ?: heroSlice.firstOrNull()?.let { it.posterUrl ?: it.backdropUrl },
        enabled = effectiveDynamicBg,
        fallback = Color.Transparent,
        headers = activeHeroHeaders,
        fallbackImageUrl = activeHeroFallbackUrl
    )

    Box(modifier = modifier.fillMaxSize()) {
        AtelierBackdropLayer(
            settings = settings,
            dynamicTintColor = if (effectiveDynamicBg && dynamicBgColor != Color.Transparent) {
                dynamicBgColor
            } else {
                null
            }
        )

        if (expandedCategoryRow != null) {
            AnisuCategoryGridScreen(
                row = expandedCategoryRow!!,
                settings = settings,
                onBack = { expandedCategoryRow = null },
                onOpenDetails = onOpenDetails
            )
            return@Box
        }

        // Prioritize configured Home Layout rows, then preserve all other rows returned by the provider
        val orderedRows = remember(catalogRows, settings.homeRows) {
            val disabledIds = settings.homeRows.filterNot { it.enabled }.map { it.id.lowercase() }.toSet()
            val disabledTitles = settings.homeRows.filterNot { it.enabled }.map { it.title.lowercase() }.toSet()
            val enabledConfigs = settings.homeRows.filter { it.enabled }
            val remaining = catalogRows.toMutableList()
            val prioritized = mutableListOf<CatalogRow>()
            for (cfg in enabledConfigs) {
                val cfgId = cfg.id.lowercase()
                val cfgTitle = cfg.title.lowercase()
                val idx = remaining.indexOfFirst {
                    it.id.lowercase() == cfgId || it.title.lowercase() == cfgTitle
                }
                if (idx >= 0) {
                    prioritized += remaining.removeAt(idx)
                }
            }
            val extraRows = remaining.filterNot { row ->
                row.id.lowercase() in disabledIds || row.title.lowercase() in disabledTitles
            }
            prioritized + extraRows
        }

        val context = LocalContext.current
        val lifecycleOwner = LocalLifecycleOwner.current
        val liveSignalScope = rememberCoroutineScope()
        var homeVisitTrigger by remember { mutableIntStateOf(0) }

        LaunchedEffect(Unit) {
            homeVisitTrigger++
            KizakuLiveSignalStore.refreshFromGithub(context, force = true)
            KizakuLiveRecommendationsStore.refreshFromRemote(context, force = true)
        }

        DisposableEffect(lifecycleOwner) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    homeVisitTrigger++
                    liveSignalScope.launch {
                        KizakuLiveSignalStore.refreshFromGithub(context, force = false)
                        KizakuLiveRecommendationsStore.refreshFromRemote(context, force = false)
                    }
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }

        val atelier by KestrelAtelierStore.state.collectAsStateWithLifecycle()
        val showcase = atelier.posterShowcase
        val circleConfig = atelier.circleCommunity
        val visibleCirclePicks = remember(circleConfig, favoriteIds) {
            if (!circleConfig.showCirclePicks) {
                emptyList()
            } else {
                circleConfig.recommendations
                    .filter { rec ->
                        val nsfwAllowed = !circleConfig.hideNsfwPicks || !rec.isMature
                        val libraryAllowed = !circleConfig.filterByLibraryStatus || rec.id !in favoriteIds
                        nsfwAllowed && libraryAllowed
                    }
                    .sortedByDescending { rec -> rec.baseVotes + (circleConfig.userVotes[rec.id] ?: 0) }
            }
        }
        val themeColors = KestrelTheme.colors
        val isLightTheme = themeColors.isLightTheme
        val accent = if (isLightTheme && settings.colorSwatch == com.kestrel.domain.model.AnisuColorSwatch.WHITE) {
            Color(0xFF0F172A)
        } else {
            settings.colorSwatch.primaryColor()
        }
        val onAccent = if (isLightTheme && settings.colorSwatch == com.kestrel.domain.model.AnisuColorSwatch.WHITE) {
            Color.White
        } else {
            settings.colorSwatch.onPrimaryColor()
        }
        val pullRefreshState = rememberPullToRefreshState()
        val effectiveRefreshing = isRefreshing || (isLoading && orderedRows.isEmpty())
        val homeListState = rememberLazyListState()
        val baseCardWidth = if (showcase.landscapeCards) 196f else 122f
        val posterScale = (showcase.cardScalePercent.coerceIn(75, 140) / 100f) *
            settings.posterSizeScale.coerceIn(0.75f, 1.40f)
        val posterWidthDp = (baseCardWidth * posterScale).coerceIn(88f, 260f).dp

        LaunchedEffect(homeListState, orderedRows.size, hasMorePages, isLoadingMore, effectiveRefreshing) {
            snapshotFlow {
                val info = homeListState.layoutInfo
                val total = info.totalItemsCount
                val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
                total > 2 && lastVisible >= total - 2
            }
                .distinctUntilChanged()
                .collect { nearEnd ->
                    if (nearEnd && hasMorePages && !isLoadingMore && !effectiveRefreshing && orderedRows.isNotEmpty()) {
                        onLoadMore()
                    }
                }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            PullToRefreshBox(
                isRefreshing = effectiveRefreshing,
                onRefresh = {
                    liveSignalScope.launch {
                        KizakuLiveRecommendationsStore.refreshFromRemote(context, force = true)
                    }
                    onRetryCatalog()
                },
                state = pullRefreshState,
                indicator = {
                    PullToRefreshDefaults.Indicator(
                        state = pullRefreshState,
                        isRefreshing = effectiveRefreshing,
                        containerColor = if (isLightTheme) themeColors.surfaceLow else Color(0xE8161922),
                        color = if (dynamicBgColor != Color.Transparent) dynamicBgColor else accent,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .statusBarsPadding()
                            .padding(top = 8.dp)
                    )
                },
                modifier = Modifier.fillMaxSize()
            ) {
                val effectiveHeaderStyle = remember(settings.phoneHeaderStyle, showcase.highlightedPosterCarousel) {
                    if (settings.phoneHeaderStyle == PhoneHeaderStyle.AURA_CLASSIC && showcase.highlightedPosterCarousel) {
                        PhoneHeaderStyle.SPOTLIGHT
                    } else {
                        settings.phoneHeaderStyle
                    }
                }
                WithoutPlatformOverscroll {
                    LazyColumn(
                        state = homeListState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 120.dp),
                        flingBehavior = rememberKestrelFling(1.26f)
                    ) {
                        item(key = "aura_hero_banner", contentType = "hero") {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                when (effectiveHeaderStyle) {
                                    PhoneHeaderStyle.SHIOPA_SHOWCASE -> ShiopaShowcaseHeader(
                                        items = heroSlice,
                                        heroDetails = heroDetails,
                                        favoriteIds = favoriteIds,
                                        activeProviderName = activeProviderName,
                                        unreadNotificationCount = unreadNotificationCount,
                                        accent = accent,
                                        onAccent = onAccent,
                                        activeDiscoverType = activeDiscoverType,
                                        onSelectDiscoverType = onSelectDiscoverType,
                                        onOpenMenu = onOpenMenu,
                                        onOpenProviderPicker = onOpenProviderPicker,
                                        onOpenNotifications = onOpenNotifications,
                                        onActiveHeroChanged = { media, url ->
                                            activeHeroMedia = media
                                            activeHeroPosterUrl = url
                                        },
                                        onRequestHeroDetails = onRequestHeroDetails,
                                        onPlayMedia = onPlayMedia,
                                        onOpenDetails = onOpenDetails,
                                        onToggleFavorite = onToggleFavorite
                                    )
                                    PhoneHeaderStyle.SPOTLIGHT -> AnisuHighlightedPosterCarousel(
                                        items = heroSlice,
                                        settings = settings,
                                        activeProviderName = activeProviderName,
                                        unreadNotificationCount = unreadNotificationCount,
                                        onActiveHeroChanged = { media, url ->
                                            activeHeroMedia = media
                                            activeHeroPosterUrl = url
                                        },
                                        onOpenDetails = onOpenDetails,
                                        onOpenNotifications = onOpenNotifications,
                                        onOpenProviderPicker = onOpenProviderPicker
                                    )
                                    PhoneHeaderStyle.AURA_CLASSIC -> AnisuHeroCarouselBanner(
                                        items = heroSlice,
                                        heroDetails = heroDetails,
                                        favoriteIds = favoriteIds,
                                        settings = settings,
                                        dynamicBackgroundEnabled = effectiveDynamicBg,
                                        dynamicTintColor = dynamicBgColor,
                                        activeProviderName = activeProviderName,
                                        unreadNotificationCount = unreadNotificationCount,
                                        onActiveHeroChanged = { media, url ->
                                            activeHeroMedia = media
                                            activeHeroPosterUrl = url
                                        },
                                        onRequestHeroDetails = onRequestHeroDetails,
                                        onOpenDetails = onOpenDetails,
                                        onPlayMedia = onPlayMedia,
                                        onToggleFavorite = onToggleFavorite,
                                        onOpenNotifications = onOpenNotifications,
                                        onOpenProviderPicker = onOpenProviderPicker
                                    )
                                }

                                if (onOpenMenu != null && effectiveHeaderStyle != PhoneHeaderStyle.SHIOPA_SHOWCASE) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .statusBarsPadding()
                                            .padding(
                                                top = if (effectiveHeaderStyle == PhoneHeaderStyle.SPOTLIGHT) 10.dp else 12.dp,
                                                start = 16.dp
                                            )
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .background(if (isLightTheme) themeColors.surfaceHigh else Color.Black.copy(alpha = 0.42f))
                                            .border(1.dp, if (isLightTheme) themeColors.borderSubtle else Color.White.copy(alpha = 0.18f), CircleShape)
                                            .clickable(onClick = onOpenMenu),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Menu,
                                            contentDescription = "Open menu",
                                            tint = if (isLightTheme) themeColors.textPrimary else Color.White,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                        }

            item(key = "aura_home_discover_strip", contentType = "discover_strip") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp, bottom = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item(key = "type_all") {
                            val active = activeDiscoverType == null && activeDiscoverGenre == null
                            HomeFilterPill(
                                label = "All",
                                selected = active,
                                accent = accent,
                                onAccent = onAccent,
                                onClick = { onSelectDiscoverType(null) }
                            )
                        }
                        itemsIndexed(HomeDiscoverType.entries, key = { _, t -> "type_${t.name}" }) { _, t ->
                            val active = activeDiscoverType == t
                            HomeFilterPill(
                                label = t.label,
                                selected = active,
                                accent = accent,
                                onAccent = onAccent,
                                onClick = { onSelectDiscoverType(if (active && activeDiscoverGenre == null) null else t) }
                            )
                        }
                        itemsIndexed(DefaultHomeGenreFilters, key = { _, g -> "genre_${g.id}" }) { _, g ->
                            val active = activeDiscoverGenre?.id == g.id
                            HomeFilterPill(
                                label = g.name,
                                selected = active,
                                accent = accent,
                                onAccent = onAccent,
                                onClick = { onSelectDiscoverGenre(if (active) null else g) }
                            )
                        }
                    }

                    if (activeDiscoverType != null || activeDiscoverGenre != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val sourceText = buildString {
                                append(activeDiscoverType?.label ?: "Discover")
                                activeDiscoverGenre?.let { append(" · ${it.name}") }
                                append(" · ")
                                append(if (tmdbPersonalKeyActive) "Personal TMDB API" else "TMDB")
                                append(" + Stremio TMDB")
                                if (activeDiscoverType == HomeDiscoverType.ANIME || activeDiscoverType == HomeDiscoverType.FOR_YOU) {
                                    append(" + Anime Kitsu")
                                }
                            }
                            Text(
                                text = sourceText,
                                color = themeColors.textSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "Reset",
                                color = accent,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { onSelectDiscoverType(null) }
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            if (orderedRows.isEmpty()) {
                item(key = "aura_home_empty_state") {
                    AnisuFrostedCard(
                        blurSettings = settings.frostedBlur,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 20.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            if (isLoading || isRefreshing) {
                                val loadingStages = remember(activeProviderName) {
                                    listOf(
                                        if (!activeProviderName.isNullOrBlank()) "Connecting to $activeProviderName..." else "Connecting providers...",
                                        "Fetching curated rows...",
                                        "Loading artwork & metadata...",
                                        "Almost ready..."
                                    )
                                }
                                Cinematic3DPerspectiveCard(
                                    active = true,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    CinematicCardPairSkeleton(active = true)
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    CinematicGreenSpinner(
                                        size = 20.dp,
                                        strokeWidth = 2.2.dp,
                                        active = true
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    CinematicAnticipationText(
                                        stages = loadingStages,
                                        active = true
                                    )
                                }
                            } else {
                                Text(
                                    text = if (!activeProviderName.isNullOrBlank()) {
                                        "$activeProviderName returned no catalog rows"
                                    } else {
                                        "No catalog rows available"
                                    },
                                    color = themeColors.textPrimary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                if (providerErrors.isNotEmpty()) {
                                    Text(
                                        text = providerErrors.first(),
                                        color = themeColors.textSecondary,
                                        fontSize = 12.5.sp,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(accent)
                                            .clickable(onClick = onRetryCatalog)
                                            .padding(horizontal = 16.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = null,
                                            tint = onAccent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Retry",
                                            color = onAccent,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(if (isLightTheme) themeColors.surfaceHigh else Color.White.copy(alpha = 0.1f))
                                            .border(1.dp, if (isLightTheme) themeColors.borderSubtle else Color.White.copy(alpha = 0.16f), CircleShape)
                                            .clickable(onClick = onOpenProviderPicker)
                                            .padding(horizontal = 16.dp, vertical = 9.dp)
                                    ) {
                                        Text(
                                            text = "Switch Provider",
                                            color = themeColors.textPrimary,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                if (visibleCirclePicks.isNotEmpty()) {
                    item(key = "kizaku_circle_picks_row", contentType = "circle_picks") {
                        HomeCirclePicksRow(
                            picks = visibleCirclePicks,
                            userVotes = circleConfig.userVotes,
                            showUserBadges = atelier.guildProfile.showUserBadges,
                            accent = accent,
                            onOpenDetails = onOpenDetails
                        )
                    }
                }

                itemsIndexed(
                    orderedRows,
                    key = { idx, row -> "${row.providerId}_${row.id}_$idx" },
                    contentType = { _, _ -> "catalog_row" }
                ) { _, row ->
                    AnisuHomePosterRow(
                        row = row,
                        posterWidthDp = posterWidthDp,
                        onSeeAll = { expandedCategoryRow = row },
                        onOpenDetails = onOpenDetails
                    )
                }

                if (isLoadingMore || hasMorePages) {
                    item(key = "aura_home_load_more", contentType = "footer") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 18.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isLoadingMore) {
                                CinematicGreenSpinner(
                                    size = 24.dp,
                                    strokeWidth = 2.2.dp,
                                    active = true
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (isLightTheme) themeColors.surfaceLow else Color.White.copy(alpha = 0.08f))
                                        .border(1.dp, if (isLightTheme) themeColors.borderSubtle else Color.White.copy(alpha = 0.16f), CircleShape)
                                        .clickable(onClick = onLoadMore)
                                        .padding(horizontal = 18.dp, vertical = 9.dp)
                                ) {
                                    Text(
                                        text = "Load More Titles",
                                        color = themeColors.textPrimary,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold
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

            // Owner-controlled GitHub Live Signal floating bar cleanly raised above Navigation Dock
            KizakuLiveSignalOverlay(
                accent = accent,
                homeVisitTrigger = homeVisitTrigger,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 114.dp)
            )
        }
    }
}

@Composable
private fun HomeCirclePicksRow(
    picks: List<CircleRecommendationRecord>,
    userVotes: Map<String, Int>,
    showUserBadges: Boolean,
    accent: Color,
    onOpenDetails: (MediaSummary) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 18.dp, bottom = 6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Community Recommendations",
                    color = KestrelTheme.colors.textPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(accent.copy(alpha = 0.16f))
                        .border(1.dp, accent.copy(alpha = 0.40f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "LIVE COMMUNITY",
                        color = accent,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.6.sp
                    )
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            itemsIndexed(picks, key = { _, rec -> rec.id }) { _, rec ->
                val lead = rec.curatorNotes.firstOrNull()
                val netVotes = rec.baseVotes + (userVotes[rec.id] ?: 0)
                val mappedType = when (rec.category) {
                    CircleMediaCategory.ANIME -> MediaType.ANIME
                    CircleMediaCategory.MOVIES -> MediaType.MOVIE
                    CircleMediaCategory.SHOWS -> MediaType.TV_SERIES
                    CircleMediaCategory.MANGA -> MediaType.OTHER
                }
                val circleColors = KestrelTheme.colors
                Column(
                    modifier = Modifier
                        .width(142.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (circleColors.isLightTheme) circleColors.surfaceLow else Color(0xCC151821))
                        .border(1.dp, circleColors.borderSubtle, RoundedCornerShape(18.dp))
                        .clickable {
                            onOpenDetails(
                                MediaSummary(
                                    id = rec.id,
                                    providerId = rec.providerId.ifBlank { "circle_curated" },
                                    providerName = rec.providerName.ifBlank { "Community Recommendations" },
                                    title = rec.title,
                                    url = rec.mediaUrl.ifBlank { "kestrel://circle/${rec.id}" },
                                    type = mappedType,
                                    posterUrl = rec.posterUrl.ifBlank { null },
                                    year = rec.year,
                                    rating = rec.rating
                                )
                            )
                        }
                        .padding(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(0.72f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        accent.copy(alpha = 0.28f),
                                        if (circleColors.isLightTheme) circleColors.surfaceHigh else Color(0xFF1A1F2C)
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = rec.title.trim().take(2).uppercase(),
                            color = circleColors.textPrimary.copy(alpha = 0.72f),
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Black
                        )
                        if (rec.posterUrl.isNotBlank()) {
                            AsyncImage(
                                model = rememberKestrelImageRequest(
                                    rec.posterUrl,
                                    width = POSTER_REQUEST_WIDTH,
                                    height = POSTER_REQUEST_HEIGHT
                                ),
                                contentDescription = rec.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(6.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.Black.copy(alpha = 0.72f))
                                .padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ThumbUp,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = "$netVotes",
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    if (KestrelTheme.posterDisplay.showTitles) {
                        Spacer(Modifier.height(7.dp))
                        Text(
                            text = rec.title,
                            color = circleColors.textPrimary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (rec.tags.isNotEmpty()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = rec.tags.take(2).joinToString(" · ") { "#$it" },
                            color = accent.copy(alpha = 0.88f),
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (lead != null) {
                        Spacer(Modifier.height(3.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = lead.authorHandle,
                                color = circleColors.textSecondary,
                                fontSize = 10.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (showUserBadges) {
                                KizakuUserBadgesRow(
                                    roleId = lead.authorRole,
                                    equippedBadgeIds = lead.authorBadgeIds.take(2),
                                    badgeSize = 14.dp,
                                    spacing = 2.dp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnisuHeroCarouselBanner(
    items: List<MediaSummary>,
    heroDetails: Map<String, MediaDetails>,
    favoriteIds: Set<String>,
    settings: AnisuUiRedesignSettings,
    dynamicBackgroundEnabled: Boolean,
    dynamicTintColor: Color,
    activeProviderName: String?,
    unreadNotificationCount: Int,
    onActiveHeroChanged: (MediaSummary, String?) -> Unit,
    onRequestHeroDetails: (MediaSummary) -> Unit,
    onOpenDetails: (MediaSummary) -> Unit,
    onPlayMedia: (MediaSummary) -> Unit,
    onToggleFavorite: (MediaSummary) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenProviderPicker: () -> Unit
) {
    val heroColors = KestrelTheme.colors
    val ctaBg = if (heroColors.isLightTheme && settings.colorSwatch == com.kestrel.domain.model.AnisuColorSwatch.WHITE) {
        Color(0xFF0F172A)
    } else {
        settings.colorSwatch.primaryColor()
    }

    if (items.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
        ) {
            HeroTopRightControls(
                activeProviderName = activeProviderName,
                unreadNotificationCount = unreadNotificationCount,
                accentColor = ctaBg,
                onOpenProviderPicker = onOpenProviderPicker,
                onOpenNotifications = onOpenNotifications,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 12.dp, end = 16.dp)
            )
        }
        return
    }

    val pagerState = rememberPagerState(pageCount = { items.size })

    LaunchedEffect(pagerState.currentPage, items) {
        val cur = items.getOrNull(pagerState.currentPage)
        if (cur != null) onRequestHeroDetails(cur)
        if (items.size > 1) {
            val next = items[(pagerState.currentPage + 1) % items.size]
            onRequestHeroDetails(next)
        }
    }

    LaunchedEffect(items.size) {
        while (items.size > 1) {
            delay(6500L)
            val next = (pagerState.currentPage + 1) % items.size
            pagerState.animateScrollToPage(next)
        }
    }

    val currentItem = items[pagerState.currentPage.coerceIn(0, items.lastIndex)]
    val enriched = heroDetails[heroKey(currentItem)]
    val isFav = currentItem.id in favoriteIds

    val resolvedLogoUrl = enriched?.logoUrl?.takeIf { it.isNotBlank() }
        ?: currentItem.logoUrl?.takeIf { it.isNotBlank() }
    val resolvedGenres = remember(enriched, currentItem) {
        val raw = enriched?.tags?.takeIf { it.isNotEmpty() } ?: currentItem.genres
        raw.filter { it.isNotBlank() }.distinct().take(2)
    }
    val resolvedYear = enriched?.year ?: currentItem.year
    val resolvedRating = enriched?.rating?.takeIf { it > 0.0 } ?: currentItem.rating?.takeIf { it > 0.0 }
    val resolvedOverview = enriched?.plot?.takeIf { it.isNotBlank() }
    val typeLabel = when (enriched?.type ?: currentItem.type) {
        MediaType.TV_SERIES -> "Series"
        MediaType.ANIME -> "Anime"
        MediaType.MOVIE -> "Movie"
        else -> currentItem.type.name.lowercase(Locale.US).replaceFirstChar { it.uppercase() }
    }
    val qualityText = currentItem.qualityLabel
        ?.trim()
        ?.takeIf { it.isNotBlank() && !it.equals("HD", ignoreCase = true) }
    val statusBadgeLabel = when {
        enriched?.showStatus?.contains("air", ignoreCase = true) == true ||
            enriched?.showStatus?.contains("ongoing", ignoreCase = true) == true -> "ONGOING SERIES"
        resolvedYear != null && resolvedYear >= 2025 -> "NOW STREAMING"
        else -> "FEATURED"
    }

    val activePosterForColor = currentItem.posterUrl?.takeIf { it.isNotBlank() }
        ?: enriched?.posterUrl?.takeIf { it.isNotBlank() }
        ?: enriched?.backdropUrl?.takeIf { it.isNotBlank() }
        ?: currentItem.backdropUrl
    LaunchedEffect(currentItem.id, activePosterForColor) {
        onActiveHeroChanged(currentItem, activePosterForColor)
    }

    val scaledHeroHeightDp = (565f * settings.heroHeaderScale.coerceIn(0.75f, 1.35f)).dp

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(scaledHeroHeightDp)
    ) {
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val media = items[page]
            val slideDetails = heroDetails[heroKey(media)]
            val imageModel = slideDetails?.backdropUrl?.takeIf { it.isNotBlank() }
                ?: media.backdropUrl?.takeIf { it.isNotBlank() }
                ?: media.posterUrl
            val heroRequest = rememberKestrelImageRequest(
                url = imageModel,
                headers = media.posterHeaders,
                width = 1080,
                height = 1440
            )
            AsyncImage(
                model = heroRequest,
                contentDescription = media.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Deep atmospheric gradient fade blending smoothly into full-screen dynamic poster background
        val baseCanvas = when { KestrelTheme.colors.isLightTheme -> KestrelTheme.colors.canvas; settings.amoledBlack -> Color.Black; else -> Color(0xFF0A0C0F) }
        val isDynamic = dynamicBackgroundEnabled && dynamicTintColor != Color.Transparent
        val bottomCanvas = if (isDynamic) {
            Color(
                red = (baseCanvas.red * 0.42f + dynamicTintColor.red * 0.58f).coerceIn(0f, 1f),
                green = (baseCanvas.green * 0.42f + dynamicTintColor.green * 0.58f).coerceIn(0f, 1f),
                blue = (baseCanvas.blue * 0.42f + dynamicTintColor.blue * 0.58f).coerceIn(0f, 1f),
                alpha = 1f
            )
        } else {
            baseCanvas
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Black.copy(alpha = 0.42f),
                            0.24f to Color.Transparent,
                            0.50f to bottomCanvas.copy(alpha = if (isDynamic) 0.30f else 0.36f),
                            0.78f to bottomCanvas.copy(alpha = if (isDynamic) 0.72f else 0.88f),
                            1.0f to if (isDynamic) bottomCanvas.copy(alpha = 0.88f) else bottomCanvas
                        )
                    )
                )
        )

        // Top-right controls: Provider Picker + Notification Bell
        HeroTopRightControls(
            activeProviderName = activeProviderName,
            unreadNotificationCount = unreadNotificationCount,
            accentColor = ctaBg,
            onOpenProviderPicker = onOpenProviderPicker,
            onOpenNotifications = onOpenNotifications,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 12.dp, end = 16.dp)
        )

        // Bottom Centered Editorial Overlay (Status Pill -> Logo -> Metadata -> 2-line Plot -> Play/+ /i -> Indicator)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Centered Status Badge Pill
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.14f))
                    .border(0.75.dp, Color.White.copy(alpha = 0.2f), CircleShape)
                    .padding(horizontal = 14.dp, vertical = 5.dp)
            ) {
                Text(
                    text = statusBadgeLabel,
                    color = Color.White,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.9.sp
                )
            }

            Spacer(Modifier.height(10.dp))

            // Title Logo or Clean Drop-Shadowed Display Title
            AnimatedContent(
                targetState = currentItem.id to resolvedLogoUrl,
                transitionSpec = {
                    (fadeIn(tween(240)) + scaleIn(initialScale = 0.94f, animationSpec = tween(240))) togetherWith
                        fadeOut(tween(170))
                },
                label = "hero_logo_or_title"
            ) { (_, logoUrl) ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (!logoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = logoUrl,
                            contentDescription = currentItem.title,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth(0.78f)
                                .height(80.dp)
                        )
                    } else {
                        Text(
                            text = currentItem.title,
                            color = Color.White,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            lineHeight = 32.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(
                                shadow = Shadow(
                                    color = Color.Black.copy(alpha = 0.78f),
                                    offset = Offset(0f, 3f),
                                    blurRadius = 12f
                                )
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Compact Metadata Line: Type • Genre1 • Genre2 • Year (• ★ Rating)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
            ) {
                if (qualityText != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color.White.copy(alpha = 0.16f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = qualityText,
                            color = Color.White,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Spacer(Modifier.width(7.dp))
                }
                val metaParts = buildList {
                    add(typeLabel)
                    resolvedGenres.forEach { add(it) }
                    resolvedYear?.let { add(it.toString()) }
                    if (resolvedRating != null) {
                        add("★ ${String.format(Locale.US, "%.1f", resolvedRating)}")
                    }
                }
                Text(
                    text = metaParts.joinToString(" • "),
                    color = Color.White.copy(alpha = 0.88f),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!resolvedOverview.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = resolvedOverview,
                    color = Color.White.copy(alpha = 0.70f),
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(0.94f)
                )
            }

            Spacer(Modifier.height(14.dp))

            // Action Row: [ ▶ Play ] [ + ] [ ⓘ ]
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .height(46.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                        .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                        .clickable { onPlayMedia(currentItem) }
                        .padding(horizontal = 28.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(21.dp)
                    )
                    Text(
                        text = "Play",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                        .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                        .clickable { onToggleFavorite(currentItem) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isFav) Icons.Rounded.Check else Icons.Rounded.Add,
                        contentDescription = if (isFav) "Saved in My List" else "Add to My List",
                        tint = if (isFav) ctaBg else Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                        .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                        .clickable { onOpenDetails(currentItem) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = "Details",
                        tint = Color.White,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Pager Dots inside Dark Translucent Pill
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .border(0.75.dp, Color.White.copy(alpha = 0.1f), CircleShape)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.indices.forEach { idx ->
                    val active = idx == pagerState.currentPage
                    val dotWidth by animateDpAsState(
                        targetValue = if (active) 18.dp else 5.dp,
                        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
                        label = "pager_dot_$idx"
                    )
                    Box(
                        modifier = Modifier
                            .height(5.dp)
                            .width(dotWidth)
                            .clip(CircleShape)
                            .background(
                                if (active) Color.White else Color.White.copy(alpha = 0.4f)
                            )
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroTopRightControls(
    activeProviderName: String?,
    unreadNotificationCount: Int,
    accentColor: Color,
    onOpenProviderPicker: () -> Unit,
    onOpenNotifications: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Provider Selector Pill right next to Notification Bell
        Row(
            modifier = Modifier
                .height(42.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.42f))
                .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                .clickable(onClick = onOpenProviderPicker)
                .padding(horizontal = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Widgets,
                contentDescription = "Select Provider",
                tint = accentColor,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = activeProviderName?.takeIf { it.isNotBlank() } ?: "Providers",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 128.dp)
            )
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.75f),
                modifier = Modifier.size(16.dp)
            )
        }

        // Notification Bell Circle
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.42f))
                .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                .clickable(onClick = onOpenNotifications),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Notifications,
                contentDescription = "Notifications",
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
            if (unreadNotificationCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 9.dp, end = 9.dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
            }
        }
    }
}

@Composable
private fun HeroMetaChip(label: String) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.11f))
            .border(0.75.dp, Color.White.copy(alpha = 0.15f), CircleShape)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.9f),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AnisuHomePosterRow(
    row: CatalogRow,
    posterWidthDp: androidx.compose.ui.unit.Dp = 122.dp,
    onSeeAll: () -> Unit,
    onOpenDetails: (MediaSummary) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().padding(top = 18.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onSeeAll)
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = row.title,
                color = KestrelTheme.colors.textPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "See all ${row.title}",
                tint = KestrelTheme.colors.textSecondary
            )
        }

        WithoutPlatformOverscroll {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                flingBehavior = rememberKestrelFling(1.26f)
            ) {
                itemsIndexed(
                    items = row.items,
                    key = { idx, item -> "${row.providerId}_${row.id}_${item.id}_$idx" },
                    contentType = { _, _ -> "poster_card" }
                ) { _, item ->
                    AnisuPosterCard(
                        item = item,
                        modifier = Modifier.width(posterWidthDp),
                        onClick = { onOpenDetails(item) }
                    )
                }
            }
        }
    }
}

@Composable
fun AnisuPosterCard(
    item: MediaSummary,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = KestrelTheme.colors
    val posterDisplay = KestrelTheme.posterDisplay
    val atelier by KestrelAtelierStore.state.collectAsStateWithLifecycle()
    val showcase = atelier.posterShowcase
    val radiusDp = atelier.canvasDock.cardRoundnessDp.coerceIn(4, 28).dp
    val effectiveRatio = if (showcase.landscapeCards) {
        1.77f
    } else {
        showcase.aspectRatio.ratio.coerceIn(0.55f, 1.85f)
    }
    val cardShape = RoundedCornerShape(radiusDp)
    val interactionSource = remember { MutableInteractionSource() }
    val imageUrl = if (showcase.landscapeCards) {
        item.backdropUrl?.takeIf { it.isNotBlank() } ?: item.posterUrl
    } else {
        item.posterUrl?.takeIf { it.isNotBlank() } ?: item.backdropUrl
    }
    val glowEnabled = posterDisplay.hikariGlow || showcase.hikariPosterGlow
    val glowColor by rememberHikariPosterGlowColor(
        imageUrl = imageUrl,
        enabled = glowEnabled,
        headers = item.posterHeaders
    )
    val showTitle = posterDisplay.showTitles && showcase.showPosterTitles && showcase.titleMaxLines > 0
    val imageRequest = rememberKestrelImageRequest(
        url = imageUrl,
        headers = item.posterHeaders,
        width = POSTER_REQUEST_WIDTH,
        height = POSTER_REQUEST_HEIGHT
    )
    val ratingBadge = if (showcase.showRatingBadge) {
        item.rating?.takeIf { it > 0.0 }?.let { "★ ${String.format(Locale.US, "%.1f", it)}" }
    } else {
        null
    }
    val isOverlayTitle = showcase.cardPreset == AtelierCardPreset.LUMEN_GLASS ||
        showcase.cardPreset == AtelierCardPreset.EDGE_SLEEK

    Column(
        modifier = modifier
            .kestrelPressScale(interactionSource = interactionSource, pressedScale = 0.94f)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .then(
                if (showcase.cardPreset == AtelierCardPreset.KIZAKU_TALL) {
                    Modifier
                        .clip(cardShape)
                        .background(if (colors.isLightTheme) colors.surfaceLow else Color(0xFF141822).copy(alpha = 0.82f))
                        .border(1.dp, colors.borderSubtle, cardShape)
                        .padding(6.dp)
                } else {
                    Modifier
                }
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(effectiveRatio)
                .hikariPosterGlow(
                    glowColor = glowColor,
                    cornerRadius = radiusDp,
                    enabled = glowEnabled
                )
                .clip(cardShape)
                .background(colors.surfaceLow)
                .then(
                    if (showcase.cardPreset == AtelierCardPreset.LUMEN_GLASS) {
                        Modifier.border(1.dp, colors.borderSubtle, cardShape)
                    } else {
                        Modifier
                    }
                )
        ) {
            AsyncImage(
                model = imageRequest,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (isOverlayTitle && showTitle) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Transparent, Color.Black.copy(alpha = 0.86f))
                            )
                        )
                )
            }
            if (ratingBadge != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(7.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.68f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = ratingBadge,
                        color = Color(0xFFFACC15),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            if (showcase.showProviderBadge && item.providerName.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(7.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.68f))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = item.providerName.take(10),
                        color = Color.White.copy(alpha = 0.88f),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
            if (isOverlayTitle && showTitle) {
                Text(
                    text = item.title,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = showcase.titleMaxLines.coerceIn(1, 3),
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 15.sp,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 8.dp, vertical = 7.dp)
                )
            }
        }
        if (!isOverlayTitle && showTitle) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = item.title,
                color = colors.textPrimary,
                fontSize = 13.sp,
                fontWeight = if (showcase.cardPreset == AtelierCardPreset.GALLERY_CLASSIC) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = showcase.titleMaxLines.coerceIn(1, 3),
                overflow = TextOverflow.Ellipsis,
                lineHeight = 16.sp
            )
        }
    }
}

/**
 * Full 3-column Category Grid Screen with frosted glass blurred header overlay.
 */
@Composable
fun AnisuCategoryGridScreen(
    row: CatalogRow,
    settings: AnisuUiRedesignSettings,
    onBack: () -> Unit,
    onOpenDetails: (MediaSummary) -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        val gridCols = when {
            settings.posterSizeScale >= 1.25f -> 2
            settings.posterSizeScale <= 0.84f -> 4
            else -> 3
        }
        WithoutPlatformOverscroll {
            LazyVerticalGrid(
                columns = GridCells.Fixed(gridCols),
                contentPadding = PaddingValues(
                    top = 96.dp,
                    start = 14.dp,
                    end = 14.dp,
                    bottom = 112.dp
                ),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                flingBehavior = rememberKestrelFling(1.26f),
                modifier = Modifier.fillMaxSize()
            ) {
                gridItemsIndexed(
                    row.items,
                    key = { idx, item -> "${row.providerId}_${row.id}_${item.id}_$idx" },
                    contentType = { _, _ -> "poster_card" }
                ) { _, item ->
                    AnisuPosterCard(
                        item = item,
                        onClick = { onOpenDetails(item) }
                    )
                }
            }
        }

        AnisuFrostedTopBar(
            title = row.title,
            onBack = onBack,
            blurSettings = settings.frostedBlur
        )
    }
}


@Composable
private fun AnisuHighlightedPosterCarousel(
    items: List<MediaSummary>,
    settings: AnisuUiRedesignSettings,
    activeProviderName: String?,
    unreadNotificationCount: Int,
    onActiveHeroChanged: (MediaSummary, String?) -> Unit,
    onOpenDetails: (MediaSummary) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenProviderPicker: () -> Unit
) {
    val colors = KestrelTheme.colors
    val ctaBg = if (colors.isLightTheme && settings.colorSwatch == com.kestrel.domain.model.AnisuColorSwatch.WHITE) {
        Color(0xFF0F172A)
    } else {
        settings.colorSwatch.primaryColor()
    }
    val screenWidth = LocalConfiguration.current.screenWidthDp.dp
    val cardWidth = (screenWidth * 0.73f).coerceIn(248.dp, 326.dp)
    val sidePadding = ((screenWidth - cardWidth) / 2f).coerceAtLeast(16.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 10.dp, bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.End
        ) {
            HeroTopRightControls(
                activeProviderName = activeProviderName,
                unreadNotificationCount = unreadNotificationCount,
                accentColor = ctaBg,
                onOpenProviderPicker = onOpenProviderPicker,
                onOpenNotifications = onOpenNotifications
            )
        }

        if (items.isEmpty()) {
            Spacer(Modifier.height(140.dp))
            return
        }

        val pagerState = rememberPagerState(pageCount = { items.size })
        val current = items[pagerState.currentPage.coerceIn(0, items.lastIndex)]
        val activeArt = current.backdropUrl?.takeIf { it.isNotBlank() } ?: current.posterUrl
        LaunchedEffect(current.id, activeArt) {
            onActiveHeroChanged(current, activeArt)
        }

        Spacer(Modifier.height(14.dp))

        HorizontalPager(
            state = pagerState,
            pageSize = PageSize.Fixed(cardWidth),
            contentPadding = PaddingValues(horizontal = sidePadding),
            pageSpacing = 14.dp,
            beyondViewportPageCount = 1,
            modifier = Modifier.fillMaxWidth()
        ) { page ->
            val media = items[page]
            val artUrl = media.backdropUrl?.takeIf { it.isNotBlank() } ?: media.posterUrl
            val req = rememberKestrelImageRequest(
                url = artUrl,
                headers = media.posterHeaders,
                width = 820,
                height = 615
            )
            val posterDisplay = KestrelTheme.posterDisplay
            val glowColor by rememberHikariPosterGlowColor(
                imageUrl = artUrl,
                enabled = posterDisplay.hikariGlow,
                headers = media.posterHeaders
            )
            Box(
                modifier = Modifier
                    .width(cardWidth)
                    .aspectRatio(4f / 3f)
                    .graphicsLayer {
                        val pageOffset = ((pagerState.currentPage - page) +
                            pagerState.currentPageOffsetFraction).absoluteValue.coerceIn(0f, 1f)
                        val scale = lerp(1f, 0.86f, pageOffset)
                        scaleX = scale
                        scaleY = scale
                        alpha = lerp(1f, 0.54f, pageOffset)
                    }
                    .hikariPosterGlow(
                        glowColor = glowColor,
                        cornerRadius = 24.dp,
                        enabled = posterDisplay.hikariGlow
                    )
                    .clip(RoundedCornerShape(24.dp))
                    .background(colors.surfaceLow)
                    .border(1.dp, colors.borderSubtle, RoundedCornerShape(24.dp))
                    .clickable { onOpenDetails(media) }
            ) {
                AsyncImage(
                    model = req,
                    contentDescription = media.title,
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
                                    0.42f to Color.Transparent,
                                    1.0f to Color.Black.copy(alpha = 0.88f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = media.title,
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 24.sp
                    )
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.White)
                            .clickable { onOpenDetails(media) }
                            .padding(horizontal = 20.dp, vertical = 9.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = Color(0xFF0E1015),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "View Details",
                                color = Color(0xFF0E1015),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(items.size) { index ->
                val selected = index == pagerState.currentPage
                Box(
                    modifier = Modifier
                        .height(6.dp)
                        .width(if (selected) 20.dp else 6.dp)
                        .clip(CircleShape)
                        .background(if (selected) ctaBg else colors.textMuted.copy(alpha = 0.45f))
                )
            }
        }
    }
}

@Composable
private fun HomeFilterPill(
    label: String,
    selected: Boolean,
    accent: Color,
    onAccent: Color,
    onClick: () -> Unit
) {
    val colors = KestrelTheme.colors
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(
                when {
                    selected -> accent
                    colors.isLightTheme -> colors.surfaceLow
                    else -> Color.White.copy(alpha = 0.10f)
                }
            )
            .border(
                1.dp,
                when {
                    selected -> accent
                    colors.isLightTheme -> colors.borderSubtle
                    else -> Color.White.copy(alpha = 0.18f)
                },
                CircleShape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = when {
                selected -> onAccent
                colors.isLightTheme -> colors.textPrimary
                else -> Color.White
            },
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            maxLines = 1
        )
    }
}
