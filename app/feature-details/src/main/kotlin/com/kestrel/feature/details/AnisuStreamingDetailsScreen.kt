// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.details

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PlaylistAdd
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.blur
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.kestrel.core.designsystem.onPrimaryColor
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.VisibilityOff
import com.kestrel.core.designsystem.KizakuLinkedTrackersRow
import com.kestrel.core.designsystem.KizakuUserBadgesRow
import com.kestrel.core.designsystem.WithoutPlatformOverscroll
import com.kestrel.core.designsystem.atelierIconShapeFor
import com.kestrel.core.designsystem.primaryColor
import com.kestrel.core.designsystem.rememberDynamicPosterColor
import com.kestrel.core.designsystem.rememberKestrelFling
import com.kestrel.core.designsystem.rememberKestrelImageRequest
import com.kestrel.core.preferences.AtelierDetailBackdropSource
import com.kestrel.core.preferences.AtelierDetailBlurScope
import com.kestrel.core.preferences.AtelierDetailBlurTint
import com.kestrel.core.preferences.KestrelAtelierStore
import com.kestrel.domain.model.CastFilmographyItem
import com.kestrel.domain.model.CastPersonFilmography
import com.kestrel.domain.model.ActorCredit
import com.kestrel.domain.model.AnisuUiRedesignSettings
import com.kestrel.domain.model.Episode
import com.kestrel.domain.model.MediaCommentItem
import com.kestrel.domain.model.MediaDetails
import com.kestrel.domain.model.MediaSummary
import com.kestrel.domain.model.MediaType
import com.kestrel.domain.model.MediaTagPercent
import com.kestrel.domain.model.PopularityRankBadge
import com.kestrel.domain.model.RatingBucketStat
import com.kestrel.domain.model.RelatedMediaItem
import com.kestrel.domain.model.StaffCredit
import com.kestrel.domain.model.StudioCredit
import com.kestrel.domain.model.TmdbExtendedMediaDetails
import com.kestrel.domain.model.TrailerInfo
import com.kestrel.domain.model.WatchlistBucket
import kotlinx.coroutines.delay
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

private val StreamingYellowCta = Color(0xFFFFD60A)
private val StreamingYellowOnCta = Color(0xFF141414)

private enum class AnisuDetailsSectionTab(val label: String) {
    EPISODES("Episodes"),
    OVERVIEW("Overview"),
    COMMENTS("Comments")
}

/**
 * Streaming Details Screen:
 * - Floating Sticky Top Header: Back orb + centered Title Logo & Play pill + Save (+) & More menu
 * - Full-bleed hero artwork fading cleanly into AMOLED Black (or Light surface if toggled)
 * - Primary "Play S1 E1" CTA pill + circular (+) Save + circular Download buttons
 * - Compact Frosted Utility Pill Strip (List, Notify, Share, Web)
 * - Expandable Synopsis with inline "More" / "Less" toggle
 * - Season selector pills + clean 16:9 Episode cards (without play icon overlays)
 * - Complete TMDB Overview (Cast, Staff, Trailers, Ratings, Tags, Studios) & Comments tabs
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnisuStreamingDetailsScreen(
    details: MediaDetails,
    extended: TmdbExtendedMediaDetails,
    isFavorite: Boolean,
    savedBucket: WatchlistBucket?,
    isNotified: Boolean,
    comments: List<MediaCommentItem>,
    settings: AnisuUiRedesignSettings,
    onBack: () -> Unit,
    onPlayEpisode: (Episode?) -> Unit,
    onDownload: () -> Unit,
    onToggleFavorite: () -> Unit,
    onSelectListBucket: (WatchlistBucket) -> Unit,
    onToggleNotify: () -> Unit,
    onShare: () -> Unit,
    onOpenWeb: () -> Unit,
    onOpenTrailer: (TrailerInfo) -> Unit,
    onSubmitUserRating: (Int) -> Unit,
    onPostComment: (String) -> Unit = {},
    onOpenRelated: (String, String) -> Unit,
    onOpenRecommendation: (MediaSummary) -> Unit,
    onOpenCastPerson: (String) -> Unit = {},
    modifier: Modifier = Modifier,
    dynamicBackgroundEnabled: Boolean = settings.dynamicPosterBackground
) {
    val atelier by KestrelAtelierStore.state.collectAsStateWithLifecycle()
    val stage = atelier.titleStage
    val isLight = settings.whiteYellowDetailsTheme && !stage.oledDetails
    val themeAccent = settings.colorSwatch.primaryColor()
    val onThemeAccent = settings.colorSwatch.onPrimaryColor()
    val bg = when {
        stage.oledDetails || atelier.chroma.oledBlack -> Color(0xFF000000)
        isLight -> Color(0xFFFFFFFF)
        else -> Color(0xFF000000)
    }
    val surface = if (isLight) Color(0xFFF3F4F6) else Color(0xFF111319)
    val cardBorder = if (isLight) Color(0xFFE2E5EC) else Color(0xFF232732)
    val textPrimary = if (isLight) Color(0xFF111318) else Color(0xFFF5F6FA)
    val textSecondary = if (isLight) Color(0xFF555B68) else Color(0xFFA0A7B8)
    val ctaColor = if (isLight) StreamingYellowCta else Color.White
    val onCtaColor = if (isLight) StreamingYellowOnCta else Color(0xFF0E1015)
    val detailAccent = if (isLight) Color(0xFF2563EB) else themeAccent
    val accentBar = themeAccent
    val actionIconShape = atelierIconShapeFor(stage.actionIconShape)
    val actionIconDp = stage.actionIconSizeDp.coerceIn(16, 28).dp

    val hasEpisodes = details.episodes.isNotEmpty()
    val seasons = remember(details.episodes) {
        details.episodes.map { it.season ?: 1 }.distinct().sorted()
    }
    var selectedSeason by rememberSaveable(details.id, seasons) {
        mutableIntStateOf(seasons.firstOrNull() ?: 1)
    }
    val seasonEpisodes = remember(details.episodes, selectedSeason) {
        details.episodes.filter { (it.season ?: 1) == selectedSeason }
    }

    val orderedTabs = remember(stage.tabOrder) {
        val mapped = stage.tabOrder.mapNotNull { tabId ->
            when (tabId.uppercase()) {
                "EPISODES" -> AnisuDetailsSectionTab.EPISODES
                "OVERVIEW" -> AnisuDetailsSectionTab.OVERVIEW
                "COMMENTS" -> AnisuDetailsSectionTab.COMMENTS
                else -> null
            }
        }
        (mapped + AnisuDetailsSectionTab.entries).distinct()
    }

    var activeTab by remember(details.id, hasEpisodes) {
        mutableStateOf(
            if (hasEpisodes) AnisuDetailsSectionTab.EPISODES else AnisuDetailsSectionTab.OVERVIEW
        )
    }
    var showFullPlot by remember { mutableStateOf(false) }
    var showSpoilerTags by remember { mutableStateOf(false) }
    var showAllTags by remember { mutableStateOf(false) }
    var showListDialog by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var commentDraft by remember { mutableStateOf("") }
    var showRatingDialog by remember { mutableStateOf(false) }
    var userStars by remember { mutableIntStateOf(5) }

    val primaryEpisode = details.episodes.firstOrNull()
    val ctaLabel = if (primaryEpisode != null) {
        val sNum = primaryEpisode.season ?: 1
        val eNum = primaryEpisode.episodeNumber ?: 1
        "Play S$sNum E$eNum"
    } else {
        "Play Now"
    }

    val listState = rememberLazyListState()
    val isHeaderSticky by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 190
        }
    }

    val effectiveDynamicBg = !isLight && (dynamicBackgroundEnabled || settings.dynamicPosterBackground || stage.usePosterColor)
    val dynamicPosterColor by rememberDynamicPosterColor(
        imageUrl = details.posterUrl?.takeIf { it.isNotBlank() } ?: details.backdropUrl,
        enabled = effectiveDynamicBg,
        fallback = Color.Transparent,
        headers = details.posterHeaders,
        fallbackImageUrl = details.backdropUrl?.takeIf { it.isNotBlank() } ?: details.posterUrl
    )
    val isDynamicActive = effectiveDynamicBg && dynamicPosterColor != Color.Transparent
    val heroBlendColor = if (isDynamicActive) {
        Color(
            red = (bg.red * 0.48f + dynamicPosterColor.red * 0.52f).coerceIn(0f, 1f),
            green = (bg.green * 0.48f + dynamicPosterColor.green * 0.52f).coerceIn(0f, 1f),
            blue = (bg.blue * 0.48f + dynamicPosterColor.blue * 0.52f).coerceIn(0f, 1f),
            alpha = 1f
        )
    } else {
        bg
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bg)
    ) {
        if (stage.customStageActive || stage.blurAmountPx > 0 || stage.backdropSource == AtelierDetailBackdropSource.POSTER || stage.blurTint == AtelierDetailBlurTint.TINTED) {
            AtelierDetailsBackdropLayer(
                details = details,
                settings = settings,
                modifier = Modifier.fillMaxSize()
            )
        }
        if (isDynamicActive) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to dynamicPosterColor.copy(alpha = 0.62f),
                                0.36f to dynamicPosterColor.copy(alpha = 0.40f),
                                0.72f to dynamicPosterColor.copy(alpha = 0.24f),
                                1.0f to dynamicPosterColor.copy(alpha = 0.16f)
                            )
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                dynamicPosterColor.copy(alpha = 0.26f),
                                Color.Transparent
                            ),
                            radius = 1200f
                        )
                    )
            )
        }
        WithoutPlatformOverscroll {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 72.dp),
                flingBehavior = rememberKestrelFling(1.24f)
            ) {
                // 1. Clean Unified Vertical Hero Artwork + Logo Overlay
                item(key = "hero") {
                    val heroPreferredUrl = when (stage.backdropSource) {
                        AtelierDetailBackdropSource.POSTER -> details.posterUrl?.takeIf { it.isNotBlank() } ?: details.backdropUrl
                        AtelierDetailBackdropSource.COVER -> details.backdropUrl?.takeIf { it.isNotBlank() } ?: details.posterUrl
                    }
                    val heroImageReq = rememberKestrelImageRequest(
                        url = heroPreferredUrl,
                        headers = details.posterHeaders,
                        width = 1080,
                        height = 1080
                    )
                    val heroBlurDp = when (stage.blurScope) {
                        AtelierDetailBlurScope.HEADER_ONLY -> (stage.blurAmountPx.coerceIn(0, 40) * 0.28f).dp
                        AtelierDetailBlurScope.FULL_SCREEN -> (stage.blurAmountPx.coerceIn(0, 40) * 0.35f).dp
                        AtelierDetailBlurScope.GRADIENT -> (stage.blurAmountPx.coerceIn(0, 40) * 0.18f).dp
                    }
                    val heroBrightness = (stage.backdropBrightnessPercent.coerceIn(20, 100) / 100f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(380.dp)
                    ) {
                        AsyncImage(
                            model = heroImageReq,
                            contentDescription = details.title,
                            contentScale = ContentScale.Crop,
                            alpha = heroBrightness,
                            modifier = Modifier
                                .fillMaxSize()
                                .then(if (heroBlurDp > 0.dp) Modifier.blur(heroBlurDp) else Modifier)
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colorStops = arrayOf(
                                            0.0f to Color.Black.copy(alpha = 0.45f),
                                            0.38f to if (stage.blurTint == AtelierDetailBlurTint.TINTED) {
                                                detailAccent.copy(alpha = 0.14f)
                                            } else {
                                                Color.Transparent
                                            },
                                            0.76f to heroBlendColor.copy(alpha = if (isDynamicActive) 0.74f else 0.80f),
                                            1.0f to if (isDynamicActive) heroBlendColor.copy(alpha = 0.88f) else bg
                                        )
                                    )
                                )
                        )

                        // Centered Title Logo / Display Title
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (!details.logoUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = details.logoUrl,
                                    contentDescription = details.title,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .height(74.dp)
                                        .fillMaxWidth(0.76f)
                                )
                            } else {
                                Text(
                                    text = details.title,
                                    color = textPrimary,
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.Black,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

            // 2. Reorderable Real Details Sections (Metadata, Primary CTAs, Utility Bar, Synopsis, Segmented Tabs)
            item(key = "metadata_and_ctas") {
                val visibleSections = stage.detailSectionOrder.filterNot { it in stage.hiddenDetailSections }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    visibleSections.forEach { sectionId ->
                        when (sectionId) {
                            "METADATA" -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    val ratingStr = details.rating?.takeIf { it > 0.0 }?.let { String.format(Locale.US, "%.1f", it) }
                                    val typeStr = if (details.episodes.isNotEmpty()) "TV" else "Movie"
                                    val seasonCountStr = when {
                                        seasons.size > 1 -> "${seasons.size} Seasons"
                                        details.episodes.isNotEmpty() -> "${details.episodes.size} Episodes"
                                        else -> null
                                    }
                                    val genreStr = details.tags.take(2).joinToString(" • ")
                                    val meta = listOfNotNull(
                                        details.year?.toString(),
                                        genreStr.takeIf { it.isNotBlank() },
                                        seasonCountStr ?: typeStr
                                    ).joinToString("  •  ")

                                    Text(
                                        text = meta,
                                        color = textSecondary,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (ratingStr != null) {
                                        Spacer(Modifier.width(8.dp))
                                        Icon(
                                            imageVector = Icons.Rounded.Star,
                                            contentDescription = null,
                                            tint = Color(0xFFFACC15),
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(3.dp))
                                        Text(
                                            text = ratingStr,
                                            color = textPrimary,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            "PRIMARY_CTAS" -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clip(CircleShape)
                                            .background(ctaColor)
                                            .clickable { onPlayEpisode(primaryEpisode) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PlayArrow,
                                                contentDescription = null,
                                                tint = onCtaColor,
                                                modifier = Modifier.size(21.dp)
                                            )
                                            Text(
                                                text = ctaLabel,
                                                color = onCtaColor,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }

                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(actionIconShape)
                                            .background(surface)
                                            .border(1.dp, cardBorder, actionIconShape)
                                            .clickable(onClick = onToggleFavorite),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (isFavorite) Icons.Rounded.Check else Icons.Rounded.Add,
                                            contentDescription = if (isFavorite) "Saved" else "Save",
                                            tint = if (isFavorite) detailAccent else textPrimary,
                                            modifier = Modifier.size(actionIconDp)
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(actionIconShape)
                                            .background(surface)
                                            .border(1.dp, cardBorder, actionIconShape)
                                            .clickable(onClick = onDownload),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Download,
                                            contentDescription = "Download",
                                            tint = textPrimary,
                                            modifier = Modifier.size(actionIconDp)
                                        )
                                    }
                                }
                            }
                            "UTILITY_BAR" -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    UtilityCompactChip(
                                        icon = Icons.Outlined.PlaylistAdd,
                                        label = savedBucket?.displayName ?: "List",
                                        active = savedBucket != null,
                                        surface = surface,
                                        borderColor = cardBorder,
                                        textColor = textPrimary,
                                        accent = detailAccent,
                                        onClick = { showListDialog = true },
                                        modifier = Modifier.weight(1f)
                                    )
                                    UtilityCompactChip(
                                        icon = if (isNotified) Icons.Rounded.NotificationsActive else Icons.Outlined.Notifications,
                                        label = "Notify",
                                        active = isNotified,
                                        surface = surface,
                                        borderColor = cardBorder,
                                        textColor = textPrimary,
                                        accent = detailAccent,
                                        onClick = onToggleNotify,
                                        modifier = Modifier.weight(1f)
                                    )
                                    UtilityCompactChip(
                                        icon = Icons.Outlined.Share,
                                        label = "Share",
                                        active = false,
                                        surface = surface,
                                        borderColor = cardBorder,
                                        textColor = textPrimary,
                                        accent = detailAccent,
                                        onClick = onShare,
                                        modifier = Modifier.weight(1f)
                                    )
                                    UtilityCompactChip(
                                        icon = Icons.Outlined.Public,
                                        label = "Web",
                                        active = false,
                                        surface = surface,
                                        borderColor = cardBorder,
                                        textColor = textPrimary,
                                        accent = detailAccent,
                                        onClick = onOpenWeb,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            "SYNOPSIS" -> {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = details.plot ?: "No synopsis available yet.",
                                        color = textPrimary.copy(alpha = 0.88f),
                                        fontSize = 14.5.sp,
                                        lineHeight = 21.sp,
                                        maxLines = if (showFullPlot) Int.MAX_VALUE else 4,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = if (showFullPlot) "Less" else "More",
                                        color = Color(0xFF38BDF8),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.clickable { showFullPlot = !showFullPlot }
                                    )
                                }
                            }
                            "TABS" -> {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(CircleShape)
                                        .background(surface)
                                        .border(1.dp, cardBorder, CircleShape)
                                        .padding(4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    orderedTabs.forEach { tab ->
                                        val active = tab == activeTab
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(36.dp)
                                                .clip(CircleShape)
                                                .background(if (active) textPrimary else Color.Transparent)
                                                .clickable { activeTab = tab },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = tab.label,
                                                color = if (active) bg else textSecondary,
                                                fontSize = 13.sp,
                                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                }
            }

            // TAB 0: EPISODES (Default for Series/Anime — Season Pills + Clean Thumbnail Episode Cards)
            if (activeTab == AnisuDetailsSectionTab.EPISODES) {
                if (seasons.isNotEmpty() && details.episodes.isNotEmpty()) {
                    item(key = "season_selector_pills") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(seasons, key = { "season_$it" }) { seasonNum ->
                                val active = seasonNum == selectedSeason
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (active) Color.White else surface)
                                        .border(
                                            width = 1.dp,
                                            color = if (active) Color.White else cardBorder,
                                            shape = CircleShape
                                        )
                                        .clickable { selectedSeason = seasonNum }
                                        .padding(horizontal = 18.dp, vertical = 9.dp)
                                ) {
                                    Text(
                                        text = "Season $seasonNum",
                                        color = if (active) Color(0xFF0E1015) else textPrimary,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                if (seasonEpisodes.isEmpty()) {
                    item(key = "episodes_empty") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No episodes listed for this source. Use Play Now above to watch directly.",
                                color = textSecondary,
                                fontSize = 14.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    items(seasonEpisodes, key = { "ep_${it.id}_${it.season}_${it.episodeNumber}" }) { ep ->
                        // Clean Episode Card — NO round play icon overlay on thumbnail!
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 6.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(surface.copy(alpha = 0.72f))
                                .border(0.75.dp, cardBorder.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                                .clickable { onPlayEpisode(ep) }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AsyncImage(
                                model = ep.posterUrl ?: details.backdropUrl ?: details.posterUrl,
                                contentDescription = ep.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .width(136.dp)
                                    .height(78.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF1B1F28))
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${ep.episodeNumber ?: 1}. ${ep.name}",
                                    color = textPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val epDescription = ep.description
                                if (!epDescription.isNullOrBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = epDescription,
                                        color = textSecondary,
                                        fontSize = 12.5.sp,
                                        lineHeight = 17.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                ep.runtimeMinutes?.let { mins ->
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "${mins}m",
                                        color = textSecondary.copy(alpha = 0.75f),
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // TAB 1: OVERVIEW — Complete TMDB & Anisu Detail Sections
            if (activeTab == AnisuDetailsSectionTab.OVERVIEW) {
                val directorName = extended.director ?: details.director
                val writerName = extended.writer
                if (!directorName.isNullOrBlank() || !writerName.isNullOrBlank() || details.tags.isNotEmpty()) {
                    item(key = "credits_genres_section") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 10.dp)
                        ) {
                            if (!directorName.isNullOrBlank() || !writerName.isNullOrBlank()) {
                                Text(
                                    text = "CREDITS",
                                    color = textSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp
                                )
                                Spacer(Modifier.height(6.dp))
                                if (!directorName.isNullOrBlank()) {
                                    Text(text = "Director: $directorName", color = textPrimary, fontSize = 14.sp)
                                }
                                if (!writerName.isNullOrBlank()) {
                                    Text(text = "Writer: $writerName", color = textSecondary, fontSize = 13.5.sp)
                                }
                            }
                            if (details.tags.isNotEmpty()) {
                                Spacer(Modifier.height(12.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    details.tags.forEach { genre ->
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(surface)
                                                .border(1.dp, cardBorder, CircleShape)
                                                .padding(horizontal = 14.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = genre,
                                                color = textPrimary,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            // Percentage Tags + Show Spoiler + More
            if (extended.weightedTags.isNotEmpty()) {
                item(key = "tags_section") {
                    val visibleTags = extended.weightedTags
                        .filter { showSpoilerTags || !it.isSpoiler }
                        .let { if (showAllTags) it else it.take(8) }

                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Tags",
                                color = textPrimary,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (showSpoilerTags) "Hide Spoiler" else "Show Spoiler",
                                color = detailAccent,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable { showSpoilerTags = !showSpoilerTags }
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            visibleTags.forEach { tag: MediaTagPercent ->
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(surface)
                                        .border(1.dp, cardBorder, RoundedCornerShape(12.dp))
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${tag.rankPercent}%",
                                        color = detailAccent,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = tag.name,
                                        color = textPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                        if (extended.weightedTags.size > 8) {
                            Row(
                                modifier = Modifier
                                    .padding(top = 10.dp)
                                    .clickable { showAllTags = !showAllTags },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ExpandMore,
                                    contentDescription = null,
                                    tint = detailAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (showAllTags) "Less" else "More",
                                    color = detailAccent,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            // Trailers
            if (details.trailers.isNotEmpty()) {
                item(key = "trailers_section") {
                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp)) {
                        Text(
                            text = "Trailers",
                            color = textPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 18.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 18.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(details.trailers) { trailer ->
                                Column(
                                    modifier = Modifier
                                        .width(248.dp)
                                        .clickable { onOpenTrailer(trailer) }
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(140.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(surface),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        AsyncImage(
                                            model = trailer.thumbnailUrl ?: details.backdropUrl,
                                            contentDescription = trailer.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .background(Color.Black.copy(alpha = 0.56f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.PlayArrow,
                                                contentDescription = "Play trailer",
                                                tint = Color.White,
                                                modifier = Modifier.size(28.dp)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = trailer.title,
                                        color = textPrimary,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Ratings Distribution (5★ down to 1★) + Add your rating
            item(key = "ratings_section") {
                val buckets = extended.ratingDistribution.ifEmpty {
                    listOf(
                        RatingBucketStat(5, 46),
                        RatingBucketStat(4, 40),
                        RatingBucketStat(3, 9),
                        RatingBucketStat(2, 3),
                        RatingBucketStat(1, 2)
                    )
                }
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp)) {
                    Text(
                        text = "Ratings",
                        color = textPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(12.dp))
                    var ratingsRevealed by remember(details.id, buckets) { mutableStateOf(false) }
                    LaunchedEffect(details.id, buckets) {
                        delay(80L)
                        ratingsRevealed = true
                    }
                    buckets.forEachIndexed { idx, bucket ->
                        val targetFraction = if (ratingsRevealed) (bucket.percent.coerceIn(2, 100) / 100f) else 0.02f
                        val animatedFraction by animateFloatAsState(
                            targetValue = targetFraction,
                            animationSpec = spring(
                                dampingRatio = 0.76f,
                                stiffness = (Spring.StiffnessLow * (1f + idx * 0.08f))
                            ),
                            label = "rating_bar_${bucket.stars}"
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = bucket.stars.toString(),
                                color = textPrimary,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.width(12.dp)
                            )
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = ctaColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(8.dp)
                                    .clip(CircleShape)
                                    .background(surface)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(animatedFraction)
                                        .height(8.dp)
                                        .clip(CircleShape)
                                        .background(accentBar)
                                )
                            }
                            Text(
                                text = "${(animatedFraction * 100f).toInt().coerceIn(0, bucket.percent)}%",
                                color = textSecondary,
                                fontSize = 13.sp,
                                modifier = Modifier.width(38.dp),
                                textAlign = TextAlign.End
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    val formattedCount = NumberFormat.getIntegerInstance(Locale.US)
                        .format(extended.totalRatingsCount.coerceAtLeast(1240))
                    Text(
                        text = "$formattedCount ratings",
                        color = textSecondary,
                        fontSize = 13.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, cardBorder, RoundedCornerShape(14.dp))
                            .clickable { showRatingDialog = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.StarOutline,
                                contentDescription = null,
                                tint = textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Add your rating",
                                color = textPrimary,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Popularity Rankings Card
            if (extended.popularityRanks.isNotEmpty()) {
                item(key = "popularity_section") {
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp)) {
                        Text(
                            text = "Popularity",
                            color = textPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(10.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(surface)
                                .border(1.dp, cardBorder, RoundedCornerShape(16.dp))
                        ) {
                            extended.popularityRanks.forEachIndexed { idx, badge: PopularityRankBadge ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        imageVector = if (badge.isRatingRank) Icons.Rounded.Star else Icons.Rounded.Favorite,
                                        contentDescription = null,
                                        tint = if (badge.isRatingRank) ctaColor else Color(0xFFF43F5E),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "#${badge.rank} ${badge.label}",
                                        color = textPrimary,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                if (idx < extended.popularityRanks.lastIndex) {
                                    HorizontalDivider(color = cardBorder)
                                }
                            }
                        }
                    }
                }
            }

            // More from this Show (Related / Franchise)
            if (extended.relatedFranchise.isNotEmpty()) {
                item(key = "related_section") {
                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp)) {
                        Text(
                            text = "More from this Show",
                            color = textPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 18.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 18.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(extended.relatedFranchise, key = { it.id }) { rel: RelatedMediaItem ->
                                Column(
                                    modifier = Modifier
                                        .width(126.dp)
                                        .clickable { onOpenRelated(rel.providerId, rel.url) }
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(0.68f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(surface)
                                    ) {
                                        AsyncImage(
                                            model = rel.posterUrl,
                                            contentDescription = rel.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomCenter)
                                                .padding(6.dp)
                                                .clip(CircleShape)
                                                .background(Color.Black.copy(alpha = 0.68f))
                                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                        ) {
                                            Text(
                                                text = "${rel.relationLabel} · ${rel.formatLabel}",
                                                color = Color.White,
                                                fontSize = 10.sp,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = rel.title,
                                        color = textPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Characters / Cast (Circular Portraits)
            if (details.actors.isNotEmpty()) {
                item(key = "characters_cast_section") {
                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp)) {
                        Text(
                            text = "Characters & Cast",
                            color = textPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 18.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 18.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(details.actors) { actor: ActorCredit ->
                                Column(
                                    modifier = Modifier
                                        .width(88.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onOpenCastPerson(actor.name) }
                                        .padding(vertical = 2.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    val initials = (actor.role?.takeIf { it.isNotBlank() } ?: actor.name)
                                        .split(" ")
                                        .take(2)
                                        .mapNotNull { it.firstOrNull()?.uppercaseChar() }
                                        .joinToString("")
                                        .ifBlank { "?" }
                                    val fallbackTint = Color(
                                        listOf(0xFF334155L, 0xFF3F3F46L, 0xFF312E81L, 0xFF4C1D95L, 0xFF1E3A5FL)[abs(actor.name.hashCode()) % 5]
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(82.dp)
                                            .clip(CircleShape)
                                            .background(fallbackTint),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = initials,
                                            color = Color.White.copy(alpha = 0.85f),
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (!actor.imageUrl.isNullOrBlank()) {
                                            AsyncImage(
                                                model = actor.imageUrl,
                                                contentDescription = actor.name,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = actor.role?.takeIf { it.isNotBlank() } ?: actor.name,
                                        color = textPrimary,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = actor.name,
                                        color = textSecondary,
                                        fontSize = 11.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Staff & Production Crew (Rounded Square Portraits)
            val allStaff = (extended.staff + extended.productionCrew).distinctBy { "${it.name}_${it.role}" }
            if (allStaff.isNotEmpty()) {
                item(key = "staff_production_section") {
                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp)) {
                        Text(
                            text = "Staff & Production",
                            color = textPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 18.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 18.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(allStaff, key = { "${it.id}_${it.role}" }) { member: StaffCredit ->
                                Column(
                                    modifier = Modifier
                                        .width(96.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onOpenCastPerson(member.name) }
                                        .padding(vertical = 2.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    val staffInitials = member.name
                                        .split(" ")
                                        .take(2)
                                        .mapNotNull { it.firstOrNull()?.uppercaseChar() }
                                        .joinToString("")
                                        .ifBlank { "?" }
                                    val staffTint = Color(
                                        listOf(0xFF1E293BL, 0xFF27272AL, 0xFF3B1D5AL, 0xFF172554L, 0xFF1F2937L)[abs(member.name.hashCode()) % 5]
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(92.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(staffTint),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = staffInitials,
                                            color = Color.White.copy(alpha = 0.85f),
                                            fontSize = 22.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (!member.imageUrl.isNullOrBlank()) {
                                            AsyncImage(
                                                model = member.imageUrl,
                                                contentDescription = member.name,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = member.name,
                                        color = textPrimary,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = member.role,
                                        color = textSecondary,
                                        fontSize = 11.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // More Like This
            if (details.recommendations.isNotEmpty()) {
                item(key = "more_like_this") {
                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp)) {
                        Text(
                            text = "More Like This",
                            color = textPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 18.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 18.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(details.recommendations, key = { it.id }) { rec ->
                                Column(
                                    modifier = Modifier
                                        .width(120.dp)
                                        .clickable { onOpenRecommendation(rec) }
                                ) {
                                    AsyncImage(
                                        model = rec.posterUrl,
                                        contentDescription = rec.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(0.68f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(surface)
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = rec.title,
                                        color = textPrimary,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Studio & Production Companies
            if (extended.studios.isNotEmpty()) {
                item(key = "studio_section") {
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp)) {
                        Text(
                            text = "Studio",
                            color = textPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(12.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(extended.studios, key = { it.id }) { studio: StudioCredit ->
                                Column(modifier = Modifier.width(106.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(96.dp)
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(surface)
                                            .border(1.dp, cardBorder, RoundedCornerShape(18.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (!studio.logoUrl.isNullOrBlank()) {
                                            AsyncImage(
                                                model = studio.logoUrl,
                                                contentDescription = studio.name,
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier.padding(14.dp).fillMaxSize()
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.Apartment,
                                                contentDescription = studio.name,
                                                tint = textSecondary,
                                                modifier = Modifier.size(34.dp)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = studio.name,
                                        color = textPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
                    }

        // TAB 2: COMMENTS (Kizaku Circle Discussion with User Sigil Badges, Trackers, Voting & Spoilers)
        if (activeTab == AnisuDetailsSectionTab.COMMENTS) {
            item(key = "comment_composer") {
                val guildProfile = atelier.guildProfile
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = commentDraft,
                            onValueChange = { commentDraft = it },
                            placeholder = {
                                Text(
                                    "Join the Circle thread... (use ||spoiler|| for twists)",
                                    color = textSecondary,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = textPrimary,
                                unfocusedTextColor = textPrimary,
                                focusedBorderColor = ctaColor,
                                unfocusedBorderColor = cardBorder,
                                focusedContainerColor = surface,
                                unfocusedContainerColor = surface
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(ctaColor)
                                .clickable {
                                    if (commentDraft.isNotBlank()) {
                                        onPostComment(commentDraft.trim())
                                        commentDraft = ""
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Post comment",
                                tint = onCtaColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (guildProfile.showUserBadges) {
                                Text("Posting with badges:", color = textSecondary, fontSize = 11.sp)
                                KizakuUserBadgesRow(
                                    roleId = guildProfile.userRole,
                                    equippedBadgeIds = guildProfile.equippedBadgeIds,
                                    badgeSize = 17.dp,
                                    spacing = 3.dp
                                )
                            }
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(surface)
                                .border(1.dp, cardBorder, RoundedCornerShape(8.dp))
                                .clickable {
                                    commentDraft = if (commentDraft.isBlank()) {
                                        "||spoiler||"
                                    } else {
                                        "$commentDraft ||spoiler||"
                                    }
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VisibilityOff,
                                contentDescription = "Insert spoiler tag",
                                tint = ctaColor,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Spoiler",
                                color = textPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
            if (comments.isEmpty()) {
                item(key = "comments_empty") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No Circle discussions loaded yet. Be the first to post above!",
                            color = textSecondary,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
            items(comments, key = { it.id }) { c ->
                val guildProfile = atelier.guildProfile
                val commentVote = atelier.circleCommunity.commentVotes[c.id] ?: 0
                val netLikes = (c.likes + commentVote).coerceAtLeast(0)
                val isUserPost = c.timeAgo.equals("Just now", ignoreCase = true) ||
                    c.id.startsWith("local_", ignoreCase = true) ||
                    c.id.startsWith("user_", ignoreCase = true)
                val inferredRole = remember(c.author, isUserPost, guildProfile.userRole) {
                    if (isUserPost) {
                        guildProfile.userRole
                    } else {
                        when (abs(c.author.hashCode()) % 4) {
                            0 -> "curator"
                            1 -> "warden"
                            2 -> "lead_steward"
                            else -> "architect"
                        }
                    }
                }
                val inferredBadges = remember(c.author, isUserPost, guildProfile.equippedBadgeIds) {
                    if (isUserPost) {
                        guildProfile.equippedBadgeIds
                    } else {
                        when (abs(c.author.hashCode()) % 3) {
                            0 -> listOf("pioneer")
                            1 -> listOf("top_rank", "archivist")
                            else -> listOf("linguist")
                        }
                    }
                }
                val hasSpoilerTag = c.body.contains("||")
                var spoilerRevealed by remember(c.id) { mutableStateOf(false) }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 8.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(surface)
                        .border(1.dp, cardBorder, RoundedCornerShape(18.dp))
                        .padding(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(c.avatarColorHex))
                                .border(1.5.dp, Color.White.copy(alpha = 0.22f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = c.author.take(1).uppercase(),
                                color = Color.White,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = c.author,
                                    color = textPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (guildProfile.showUserBadges) {
                                    KizakuUserBadgesRow(
                                        roleId = inferredRole,
                                        equippedBadgeIds = inferredBadges,
                                        isOp = isUserPost,
                                        badgeSize = 18.dp,
                                        spacing = 3.dp
                                    )
                                }
                            }
                            Text(
                                text = c.timeAgo,
                                color = textSecondary,
                                fontSize = 11.5.sp
                            )
                        }
                    }

                    if (isUserPost && guildProfile.showTrackerBadges && (
                            guildProfile.linkedAnilistHandle.isNotBlank() ||
                            guildProfile.linkedMalHandle.isNotBlank() ||
                            guildProfile.linkedSimklHandle.isNotBlank() ||
                            guildProfile.linkedTraktHandle.isNotBlank()
                        )
                    ) {
                        Spacer(Modifier.height(6.dp))
                        KizakuLinkedTrackersRow(
                            anilistHandle = guildProfile.linkedAnilistHandle,
                            malHandle = guildProfile.linkedMalHandle,
                            simklHandle = guildProfile.linkedSimklHandle,
                            traktHandle = guildProfile.linkedTraktHandle,
                            compact = true
                        )
                    }

                    Spacer(Modifier.height(8.dp))

                    if (hasSpoilerTag && !spoilerRevealed) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                                .border(1.dp, ctaColor.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                .clickable { spoilerRevealed = true }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VisibilityOff,
                                contentDescription = null,
                                tint = ctaColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Contains spoiler · Tap to reveal",
                                color = textPrimary.copy(alpha = 0.85f),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    } else {
                        Text(
                            text = c.body.replace("||", ""),
                            color = textPrimary,
                            fontSize = 14.sp,
                            lineHeight = 20.sp
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.06f))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ThumbUp,
                                contentDescription = "Upvote comment",
                                tint = if (commentVote > 0) ctaColor else textSecondary,
                                modifier = Modifier
                                    .size(15.dp)
                                    .clickable { KestrelAtelierStore.castCommentVote(c.id, 1) }
                            )
                            Text(
                                text = "$netLikes",
                                color = textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Icon(
                                imageVector = Icons.Rounded.ThumbDown,
                                contentDescription = "Downvote comment",
                                tint = if (commentVote < 0) Color(0xFFFB7185) else textSecondary,
                                modifier = Modifier
                                    .size(15.dp)
                                    .clickable { KestrelAtelierStore.castCommentVote(c.id, -1) }
                            )
                        }
                        if (hasSpoilerTag && spoilerRevealed) {
                            Text(
                                text = "Hide spoiler",
                                color = ctaColor,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable { spoilerRevealed = false }
                            )
                        }
                    }
                }
            }
        }
    }
        }


        // Sticky Floating Top Header matching Screenshot 7: [ ← ]  [ Logo + Play ]  [ + ] [ ⋮ ]
        val stickyBgAlpha by animateFloatAsState(
            targetValue = if (isHeaderSticky) 0.92f else 0f,
            label = "details_sticky_bg"
        )
        val topOrbBg = if (isLight) Color.White.copy(alpha = 0.86f) else Color.Black.copy(alpha = 0.56f)
        val topOrbTint = if (isLight) Color(0xFF141414) else Color.White
        val topOrbBorder = if (isLight) Color.Black.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.18f)

        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            heroBlendColor.copy(alpha = stickyBgAlpha),
                            heroBlendColor.copy(alpha = stickyBgAlpha * 0.72f),
                            Color.Transparent
                        )
                    )
                )
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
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
                        .background(topOrbBg)
                        .border(1.dp, topOrbBorder, CircleShape)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = topOrbTint,
                        modifier = Modifier.size(20.dp)
                    )
                }

                AnimatedVisibility(
                    visible = isHeaderSticky,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (!details.logoUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = details.logoUrl,
                                contentDescription = details.title,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .height(26.dp)
                                    .widthIn(max = 136.dp)
                            )
                        } else {
                            Text(
                                text = details.title,
                                color = textPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 140.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(ctaColor)
                                .clickable { onPlayEpisode(primaryEpisode) }
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "Play",
                                color = onCtaColor,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(topOrbBg)
                            .border(1.dp, topOrbBorder, CircleShape)
                            .clickable(onClick = onToggleFavorite),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Check else Icons.Rounded.Add,
                            contentDescription = "Save",
                            tint = if (isFavorite) detailAccent else topOrbTint,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Box {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(topOrbBg)
                                .border(1.dp, topOrbBorder, CircleShape)
                                .clickable { showMoreMenu = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "More options",
                                tint = topOrbTint,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = showMoreMenu,
                            onDismissRequest = { showMoreMenu = false },
                            containerColor = if (isLight) Color.White else Color(0xFF12161F)
                        ) {
                            DropdownMenuItem(
                                text = { Text("Open in Web Browser", color = textPrimary) },
                                leadingIcon = {
                                    Icon(Icons.Outlined.Public, null, tint = textPrimary, modifier = Modifier.size(18.dp))
                                },
                                onClick = {
                                    showMoreMenu = false
                                    onOpenWeb()
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (isNotified) "Disable Episode Alerts" else "Notify New Episodes",
                                        color = textPrimary
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        if (isNotified) Icons.Rounded.NotificationsActive else Icons.Outlined.Notifications,
                                        null,
                                        tint = if (isNotified) detailAccent else textPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    showMoreMenu = false
                                    onToggleNotify()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Share", color = textPrimary) },
                                leadingIcon = {
                                    Icon(Icons.Outlined.Share, null, tint = textPrimary, modifier = Modifier.size(18.dp))
                                },
                                onClick = {
                                    showMoreMenu = false
                                    onShare()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
    // Add to List Status Picker Dialog
    if (showListDialog) {
        AlertDialog(
            onDismissRequest = { showListDialog = false },
            containerColor = if (isLight) Color.White else Color(0xFF11151E),
            titleContentColor = textPrimary,
            textContentColor = textPrimary,
            title = { Text("Save to My List") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    WatchlistBucket.entries.forEach { bucket ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (bucket == savedBucket) ctaColor.copy(alpha = 0.22f)
                                    else Color.Transparent
                                )
                                .clickable {
                                    onSelectListBucket(bucket)
                                    showListDialog = false
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = bucket.displayName,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showListDialog = false }) { Text("Close") }
            }
        )
    }

    // Add Your Rating Dialog
    if (showRatingDialog) {
        AlertDialog(
            onDismissRequest = { showRatingDialog = false },
            containerColor = if (isLight) Color.White else Color(0xFF11151E),
            titleContentColor = textPrimary,
            textContentColor = textPrimary,
            title = { Text("Rate ${details.title}") },
            text = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    (1..5).forEach { star ->
                        IconButton(onClick = { userStars = star }) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = "$star stars",
                                tint = if (star <= userStars) ctaColor else Color.Gray.copy(alpha = 0.4f),
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onSubmitUserRating(userStars)
                    showRatingDialog = false
                }) { Text("Submit") }
            },
            dismissButton = {
                TextButton(onClick = { showRatingDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun UtilityCompactChip(
    icon: ImageVector,
    label: String,
    active: Boolean,
    surface: Color,
    borderColor: Color,
    textColor: Color,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (active) accent.copy(alpha = 0.16f) else surface)
            .border(
                width = 1.dp,
                color = if (active) accent.copy(alpha = 0.45f) else borderColor,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) accent else textColor.copy(alpha = 0.85f),
            modifier = Modifier.size(15.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            color = if (active) accent else textColor.copy(alpha = 0.9f),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}


/**
 * TMDB Cast & Creator Filmography Modal Sheet: opens whenever the user taps any cast or staff
 * image on the Details screen, listing all Movies & TV/Anime titles created by or starring them.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CastFilmographySheet(
    personName: String,
    isLoading: Boolean,
    filmography: CastPersonFilmography?,
    errorMessage: String?,
    originProviderId: String,
    accentColor: Color,
    onDismiss: () -> Unit,
    onRetry: () -> Unit,
    onOpenCredit: (MediaSummary) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var filterTab by remember(personName) { mutableIntStateOf(0) } // 0=All, 1=Movies, 2=Series/Anime
    var bioExpanded by remember(personName) { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF10131B),
        contentColor = Color.White,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 340.dp, max = 660.dp)
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header: Cast Portrait + Name + Known For + Count
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1E2433))
                        .border(1.5.dp, accentColor.copy(alpha = 0.5f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    val initials = personName.split(" ").take(2)
                        .mapNotNull { it.firstOrNull()?.uppercaseChar() }
                        .joinToString("").ifBlank { "?" }
                    Text(
                        text = initials,
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    val profileUrl = filmography?.profileUrl
                    if (!profileUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = profileUrl,
                            contentDescription = personName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = filmography?.name ?: personName,
                        color = Color.White,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val sub = buildList {
                        filmography?.knownForDepartment?.let { add(it) }
                        if (filmography != null) add("${filmography.credits.size} TMDB titles")
                    }.joinToString(" • ")
                    if (sub.isNotBlank()) {
                        Text(
                            text = sub,
                            color = Color.White.copy(alpha = 0.68f),
                            fontSize = 12.5.sp
                        )
                    }
                }
            }

            // Optional collapsible TMDB biography
            val bio = filmography?.biography?.takeIf { it.isNotBlank() }
            if (bio != null) {
                Text(
                    text = bio,
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp,
                    maxLines = if (bioExpanded) 10 else 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { bioExpanded = !bioExpanded }
                )
            }

            when {
                isLoading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(color = accentColor, strokeWidth = 2.5.dp)
                            Text(
                                text = "Loading TMDB titles for $personName…",
                                color = Color.White.copy(alpha = 0.72f),
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                errorMessage != null || filmography == null -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = errorMessage ?: "No TMDB titles found.",
                                color = Color.White.copy(alpha = 0.75f),
                                fontSize = 13.5.sp
                            )
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(accentColor)
                                    .clickable(onClick = onRetry)
                                    .padding(horizontal = 18.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = "Retry",
                                    color = if (accentColor == Color.White) Color(0xFF0E1015) else Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                else -> {
                    val movieCount = filmography.credits.count { it.mediaType == "movie" }
                    val tvCount = filmography.credits.count { it.mediaType == "tv" }
                    val filteredCredits = remember(filmography.credits, filterTab) {
                        when (filterTab) {
                            1 -> filmography.credits.filter { it.mediaType == "movie" }
                            2 -> filmography.credits.filter { it.mediaType == "tv" }
                            else -> filmography.credits
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            0 to "All (${filmography.credits.size})",
                            1 to "Movies ($movieCount)",
                            2 to "Series / Anime ($tvCount)"
                        ).forEach { (idx, label) ->
                            val active = filterTab == idx
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (active) accentColor else Color.White.copy(alpha = 0.08f))
                                    .clickable { filterTab = idx }
                                    .padding(horizontal = 13.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = label,
                                    color = if (active) {
                                        if (accentColor == Color.White) Color(0xFF0E1015) else Color.White
                                    } else {
                                        Color.White.copy(alpha = 0.78f)
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        gridItems(
                            items = filteredCredits,
                            key = { "${it.mediaType}_${it.tmdbId}" }
                        ) { credit: CastFilmographyItem ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        onDismiss()
                                        onOpenCredit(
                                            MediaSummary(
                                                id = "tmdb:${credit.tmdbId}",
                                                providerId = originProviderId.ifBlank { "tmdb" },
                                                providerName = "TMDB",
                                                title = credit.title,
                                                url = "tmdb:${credit.mediaType}:${credit.tmdbId}",
                                                type = if (credit.mediaType == "movie") MediaType.MOVIE else MediaType.TV_SERIES,
                                                posterUrl = credit.posterUrl,
                                                backdropUrl = credit.backdropUrl,
                                                year = credit.year,
                                                rating = credit.rating
                                            )
                                        )
                                    }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(0.68f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFF1A1E29))
                                ) {
                                    if (!credit.posterUrl.isNullOrBlank()) {
                                        AsyncImage(
                                            model = credit.posterUrl,
                                            contentDescription = credit.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    val badge = credit.rating?.let { "★ ${String.format(Locale.US, "%.1f", it)}" }
                                        ?: credit.year?.toString()
                                    if (!badge.isNullOrBlank()) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(6.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(Color.Black.copy(alpha = 0.72f))
                                                .padding(horizontal = 5.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = badge,
                                                color = if (badge.startsWith("★")) Color(0xFFFACC15) else Color.White,
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(5.dp))
                                Text(
                                    text = credit.title,
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    lineHeight = 15.sp
                                )
                                if (!credit.role.isNullOrBlank()) {
                                    Text(
                                        text = credit.role.orEmpty(),
                                        color = Color.White.copy(alpha = 0.56f),
                                        fontSize = 10.5.sp,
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
    }
}

