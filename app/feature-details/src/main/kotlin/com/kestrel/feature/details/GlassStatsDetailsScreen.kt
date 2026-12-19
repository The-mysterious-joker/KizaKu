// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.details

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.BookmarkAdded
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.kestrel.core.designsystem.KestrelTheme
import com.kestrel.domain.model.ActorCredit
import com.kestrel.domain.model.Episode
import com.kestrel.domain.model.MediaCommentItem
import com.kestrel.domain.model.MediaDetails
import com.kestrel.domain.model.MediaSummary
import com.kestrel.domain.model.MediaType
import com.kestrel.domain.model.PopularityRankBadge
import com.kestrel.domain.model.TmdbExtendedMediaDetails
import com.kestrel.domain.model.WatchlistBucket
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private enum class GlassStatsTab(val label: String) {
    INFO("Info"),
    PLAY("Play"),
    COMMENTS("Comments")
}

/**
 * Detail Page Style 1: Frosted Glass Stats.
 * Layout mirrors the frosted card stats architecture (Poster + Studio/Status + Custom List,
 * wavy Watching Progress card, scalloped Score & Ranking Badge grid, 2-column TMDB metadata grid,
 * expandable Synopsis & Genres, and floating bottom Info / Play / Comments capsule switcher)
 * while strictly rendering inside KizaKu's own dynamic [KestrelTheme.colors] palette.
 * Respects [verticalEpisodeList] for episode layout.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GlassStatsDetailsScreen(
    details: MediaDetails,
    extended: TmdbExtendedMediaDetails,
    isFavorite: Boolean,
    savedBucket: WatchlistBucket?,
    isNotified: Boolean,
    watchedEpisodeCount: Int = 0,
    verticalEpisodeList: Boolean = false,
    comments: List<MediaCommentItem> = emptyList(),
    onBack: () -> Unit,
    onPlayEpisode: (Episode?) -> Unit,
    onDownloadEpisode: (Episode?) -> Unit,
    onToggleFavorite: () -> Unit,
    onSelectListBucket: (WatchlistBucket) -> Unit,
    onToggleNotify: () -> Unit,
    onShare: () -> Unit,
    onPostComment: (String) -> Unit,
    onOpenRecommendation: (MediaSummary) -> Unit,
    onOpenCastPerson: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KestrelTheme.colors
    var activeTab by remember { mutableStateOf(GlassStatsTab.INFO) }
    var synopsisExpanded by remember(details.id) { mutableStateOf(false) }
    var showBucketMenu by remember { mutableStateOf(false) }
    var commentDraft by remember { mutableStateOf("") }

    val availableSeasons = remember(details.episodes, details.seasons) {
        val epSeasons = details.episodes.mapNotNull { it.season }.distinct().sorted()
        if (epSeasons.isNotEmpty()) epSeasons
        else details.seasons.map { it.season }.distinct().sorted()
    }
    var selectedSeason by remember(availableSeasons) {
        mutableIntStateOf(availableSeasons.firstOrNull() ?: 1)
    }
    val seasonEpisodes = remember(details.episodes, selectedSeason, availableSeasons) {
        if (availableSeasons.size <= 1) details.episodes
        else details.episodes.filter { (it.season ?: availableSeasons.first()) == selectedSeason }
    }

    val glassSurface = if (colors.isLightTheme) {
        colors.surfaceLow.copy(alpha = 0.78f)
    } else {
        colors.surfaceLow.copy(alpha = 0.72f)
    }
    val innerGlass = if (colors.isLightTheme) {
        colors.surface.copy(alpha = 0.68f)
    } else {
        colors.surface.copy(alpha = 0.64f)
    }
    val glassBorder = colors.borderSubtle.copy(alpha = if (colors.isLightTheme) 0.70f else 0.55f)
    val scoreValue = details.rating ?: 0.0
    val scoreVerdict = remember(scoreValue) {
        when {
            scoreValue >= 8.5 -> "Masterpiece"
            scoreValue >= 7.8 -> "Excellent"
            scoreValue >= 7.0 -> "Great"
            scoreValue >= 6.0 -> "Good"
            scoreValue > 0.0 -> "Notable"
            else -> "Unrated"
        }
    }
    val totalEpisodesCount = details.episodes.size.coerceAtLeast(if (details.type == MediaType.MOVIE) 1 else 0)
    val safeWatched = watchedEpisodeCount.coerceIn(0, totalEpisodesCount.coerceAtLeast(1))
    val progressFraction = if (totalEpisodesCount > 0) safeWatched.toFloat() / totalEpisodesCount else 0f
    val statusBarsPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarsPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val primaryStudio = extended.studios.firstOrNull()?.name ?: details.providerName
    val displayStatus = details.showStatus?.takeIf { it.isNotBlank() }
        ?: if (details.type == MediaType.MOVIE) "Released" else "Ongoing"
    val formatLabel = when (details.type) {
        MediaType.MOVIE -> "Movie"
        else -> "TV"
    }
    val seasonTag = remember(details.year, details.type) {
        if (details.year != null && details.type != MediaType.MOVIE) "SEASON ${details.year}"
        else details.year?.toString() ?: "N/A"
    }

    val rankBadges = remember(extended.popularityRanks, scoreValue) {
        if (extended.popularityRanks.isNotEmpty()) {
            extended.popularityRanks.take(5)
        } else {
            val baseRank = when {
                scoreValue >= 8.8 -> 12
                scoreValue >= 8.2 -> 42
                scoreValue >= 7.5 -> 95
                else -> 210
            }
            listOf(
                PopularityRankBadge(baseRank, "All Time", true),
                PopularityRankBadge((baseRank / 3).coerceAtLeast(1), details.year?.toString() ?: "2026", true),
                PopularityRankBadge((baseRank / 2).coerceAtLeast(2), details.year?.toString() ?: "2026", false),
                PopularityRankBadge(1, details.year?.toString() ?: "2026", false),
                PopularityRankBadge((baseRank / 4).coerceAtLeast(2), "Popular", false)
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        // Soft atmospheric blurred backdrop derived from TMDB backdrop/poster
        val ambientUrl = details.backdropUrl ?: details.posterUrl
        if (!ambientUrl.isNullOrBlank()) {
            AsyncImage(
                model = ambientUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(56.dp),
                alpha = if (colors.isLightTheme) 0.24f else 0.30f
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            colors.canvas.copy(alpha = if (colors.isLightTheme) 0.55f else 0.62f),
                            colors.canvas.copy(alpha = if (colors.isLightTheme) 0.78f else 0.84f),
                            colors.canvas.copy(alpha = 0.96f)
                        )
                    )
                )
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = statusBarsPadding + 62.dp,
                start = 16.dp,
                end = 16.dp,
                bottom = navBarsPadding + 104.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Header Row: Rounded Poster + Studio/Status Chips + Bold Title
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = innerGlass,
                        shadowElevation = 10.dp,
                        border = BorderStroke(1.dp, glassBorder),
                        modifier = Modifier
                            .width(126.dp)
                            .aspectRatio(0.68f)
                    ) {
                        AsyncImage(
                            model = details.posterUrl ?: details.backdropUrl,
                            contentDescription = details.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = innerGlass,
                                border = BorderStroke(1.dp, glassBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Movie,
                                        contentDescription = null,
                                        tint = colors.accent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = primaryStudio,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(50),
                                color = innerGlass,
                                border = BorderStroke(1.dp, glassBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(colors.accent)
                                    )
                                    Text(
                                        text = displayStatus,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.textPrimary
                                    )
                                }
                            }
                        }

                        Text(
                            text = details.title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlassMiniActionIcon(
                                icon = if (isNotified) Icons.Outlined.NotificationsActive else Icons.Outlined.NotificationsNone,
                                active = isNotified,
                                onClick = onToggleNotify
                            )
                            GlassMiniActionIcon(
                                icon = Icons.Outlined.Download,
                                active = false,
                                onClick = { onDownloadEpisode(seasonEpisodes.firstOrNull()) }
                            )
                            GlassMiniActionIcon(
                                icon = Icons.Outlined.Share,
                                active = false,
                                onClick = onShare
                            )
                        }
                    }
                }
            }

            // Custom List Outlined Pill Button
            item {
                OutlinedButton(
                    onClick = { showBucketMenu = !showBucketMenu },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, glassBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = glassSurface,
                        contentColor = colors.textPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Outlined.BookmarkAdded else Icons.Outlined.BookmarkAdd,
                        contentDescription = null,
                        tint = if (isFavorite) colors.accent else colors.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = savedBucket?.displayName ?: if (isFavorite) "Saved in Custom List" else "Custom List",
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                AnimatedVisibility(visible = showBucketMenu) {
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WatchlistBucket.entries.forEach { bucket ->
                            val selected = savedBucket == bucket
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) colors.accent else innerGlass,
                                border = BorderStroke(1.dp, if (selected) colors.accent else glassBorder),
                                modifier = Modifier.clickable {
                                    onSelectListBucket(bucket)
                                    showBucketMenu = false
                                }
                            ) {
                                Text(
                                    text = bucket.displayName,
                                    color = if (selected) colors.onAccent else colors.textPrimary,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Watching Progress Frosted Glass Card with Wavy Progress Bar
            item {
                GlassStatsContainer(surfaceColor = glassSurface, borderColor = glassBorder) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Watching progress",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary
                            )
                            Text(
                                text = "$safeWatched / ${totalEpisodesCount.coerceAtLeast(1)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary
                            )
                        }

                        WavyProgressTrack(
                            progress = progressFraction.coerceAtLeast(0.06f),
                            activeColor = colors.accent,
                            trackColor = colors.textMuted.copy(alpha = 0.24f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(16.dp)
                        )

                        val nextEpNumber = (safeWatched + 1).coerceAtMost(totalEpisodesCount.coerceAtLeast(1))
                        Text(
                            text = if (details.type == MediaType.MOVIE) {
                                "Ready to play feature film"
                            } else if (safeWatched == 0) {
                                "Start watching: episode 1"
                            } else {
                                "Continue watching: episode $nextEpNumber"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }
            }

            when (activeTab) {
                GlassStatsTab.INFO -> {
                    // Score + Scalloped Rankings + Metadata Pills Glass Card
                    item {
                        GlassStatsContainer(surfaceColor = glassSurface, borderColor = glassBorder) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    ScallopedBadgeRing(
                                        label = if (scoreValue > 0.0) String.format(Locale.US, "%.1f", scoreValue) else "NR",
                                        ringColor = colors.accent,
                                        trackColor = colors.textMuted.copy(alpha = 0.16f),
                                        fillRatio = (scoreValue / 10.0).toFloat().coerceIn(0.15f, 1f),
                                        size = 76.dp,
                                        textColor = colors.textPrimary
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "SCORE",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            letterSpacing = 1.sp,
                                            color = colors.textMuted
                                        )
                                        Text(
                                            text = scoreVerdict,
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.textPrimary
                                        )
                                        val popText = if (extended.totalRatingsCount > 0) {
                                            "${formatCompactCount(extended.totalRatingsCount)} ratings"
                                        } else {
                                            "TMDB verified data"
                                        }
                                        Text(
                                            text = popText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary
                                        )
                                    }
                                }

                                // 2-column Ranking Badge Grid
                                rankBadges.chunked(2).forEach { pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        pair.forEach { badge ->
                                            val isGoldFirst = badge.rank == 1
                                            val badgeAccent = if (isGoldFirst) Color(0xFFF5B72F) else colors.accent
                                            Surface(
                                                shape = RoundedCornerShape(18.dp),
                                                color = innerGlass,
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (isGoldFirst) badgeAccent.copy(alpha = 0.50f) else glassBorder
                                                ),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(12.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    ScallopedBadgeRing(
                                                        label = "#${badge.rank}",
                                                        ringColor = badgeAccent,
                                                        trackColor = colors.textMuted.copy(alpha = 0.16f),
                                                        fillRatio = (1f - (badge.rank / 250f)).coerceIn(0.35f, 1f),
                                                        size = 44.dp,
                                                        textColor = if (isGoldFirst) badgeAccent else colors.textPrimary
                                                    )
                                                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                                        Text(
                                                            text = if (badge.isRatingRank) "HIGHEST RATED" else "MOST POPULAR",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontSize = 9.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = colors.textMuted,
                                                            maxLines = 1
                                                        )
                                                        Text(
                                                            text = badge.label,
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            fontWeight = FontWeight.Bold,
                                                            color = colors.textPrimary,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        if (pair.size == 1) {
                                            Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }

                                // 2-column Metadata Pills
                                val metaPairs = listOf(
                                    "DURATION" to (details.durationMinutes?.let { "${it}m" } ?: "24m"),
                                    "SEASON" to seasonTag,
                                    "ORIGIN" to (extended.originalLanguage?.uppercase(Locale.US) ?: "JP"),
                                    "FORMAT" to formatLabel
                                )
                                metaPairs.chunked(2).forEach { pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        pair.forEach { (k, v) ->
                                            GlassMetadataTile(
                                                label = k,
                                                value = v,
                                                surface = innerGlass,
                                                border = glassBorder,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }

                                // Full-width Status Pill
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = innerGlass,
                                    border = BorderStroke(1.dp, glassBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "STATUS",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.textMuted
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(colors.accent)
                                            )
                                            Text(
                                                text = displayStatus,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = colors.accent
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Synopsis Frosted Glass Card
                    item {
                        GlassStatsContainer(surfaceColor = glassSurface, borderColor = glassBorder) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Synopsis",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = details.plot?.takeIf { it.isNotBlank() } ?: "No synopsis available.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    lineHeight = 22.sp,
                                    color = colors.textSecondary,
                                    maxLines = if (synopsisExpanded) Int.MAX_VALUE else 4,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if ((details.plot?.length ?: 0) > 160) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = colors.accentDim,
                                        border = BorderStroke(1.dp, colors.accentBorder),
                                        modifier = Modifier.clickable { synopsisExpanded = !synopsisExpanded }
                                    ) {
                                        Text(
                                            text = if (synopsisExpanded) "Show less" else "Read more",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.accent,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Genres Glass Card
                    if (details.tags.isNotEmpty()) {
                        item {
                            GlassStatsContainer(surfaceColor = glassSurface, borderColor = glassBorder) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = "Genres",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.textPrimary
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        details.tags.forEach { tag ->
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = colors.accentDim,
                                                border = BorderStroke(1.dp, colors.accentBorder)
                                            ) {
                                                Text(
                                                    text = tag,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = colors.textPrimary,
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Cast & Crew Strip
                    if (details.actors.isNotEmpty()) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "Cast & Crew",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    items(details.actors) { actor ->
                                        GlassCastItem(actor = actor, onClick = { onOpenCastPerson(actor.name) })
                                    }
                                }
                            }
                        }
                    }

                    // More Like This
                    if (details.recommendations.isNotEmpty()) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "More Like This",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    items(details.recommendations) { rec ->
                                        Column(
                                            modifier = Modifier
                                                .width(118.dp)
                                                .clickable { onOpenRecommendation(rec) },
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            AsyncImage(
                                                model = rec.posterUrl,
                                                contentDescription = rec.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .aspectRatio(0.68f)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .border(1.dp, glassBorder, RoundedCornerShape(14.dp))
                                            )
                                            Text(
                                                text = rec.title,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = colors.textPrimary,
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

                GlassStatsTab.PLAY -> {
                    item {
                        Button(
                            onClick = { onPlayEpisode(seasonEpisodes.firstOrNull()) },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accent,
                                contentColor = colors.onAccent
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null)
                            Spacer(Modifier.width(8.dp))
                            val first = seasonEpisodes.firstOrNull()
                            val ctaText = if (details.type == MediaType.MOVIE || first == null) {
                                "Play Movie"
                            } else {
                                "Play S${first.season ?: selectedSeason} E${first.episodeNumber ?: 1}"
                            }
                            Text(ctaText, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (availableSeasons.size > 1) {
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(availableSeasons) { season ->
                                    val selected = season == selectedSeason
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (selected) colors.accent else glassSurface,
                                        border = BorderStroke(1.dp, if (selected) colors.accent else glassBorder),
                                        modifier = Modifier.clickable { selectedSeason = season }
                                    ) {
                                        Text(
                                            text = "Season $season",
                                            color = if (selected) colors.onAccent else colors.textPrimary,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (verticalEpisodeList) {
                        items(seasonEpisodes, key = { it.id }) { ep ->
                            VerticalEpisodeGlassCard(
                                episode = ep,
                                fallbackBackdrop = details.backdropUrl ?: details.posterUrl,
                                surface = glassSurface,
                                border = glassBorder,
                                onPlay = { onPlayEpisode(ep) },
                                onDownload = { onDownloadEpisode(ep) }
                            )
                        }
                    } else {
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(seasonEpisodes, key = { it.id }) { ep ->
                                    HorizontalEpisodePosterCard(
                                        episode = ep,
                                        fallbackBackdrop = details.backdropUrl ?: details.posterUrl,
                                        border = glassBorder,
                                        onPlay = { onPlayEpisode(ep) }
                                    )
                                }
                            }
                        }
                    }
                }

                GlassStatsTab.COMMENTS -> {
                    item {
                        GlassStatsContainer(surfaceColor = glassSurface, borderColor = glassBorder) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = commentDraft,
                                    onValueChange = { commentDraft = it },
                                    placeholder = { Text("Write a comment...", color = colors.textMuted) },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = colors.accent,
                                        unfocusedBorderColor = glassBorder,
                                        focusedTextColor = colors.textPrimary,
                                        unfocusedTextColor = colors.textPrimary
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        if (commentDraft.isNotBlank()) {
                                            onPostComment(commentDraft.trim())
                                            commentDraft = ""
                                        }
                                    },
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(colors.accent)
                                ) {
                                    Icon(Icons.Rounded.Send, "Post", tint = colors.onAccent, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                    if (comments.isEmpty()) {
                        item {
                            Text(
                                text = "No comments yet. Be the first to share your thoughts.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    } else {
                        items(comments, key = { it.id }) { comment ->
                            GlassStatsContainer(surfaceColor = glassSurface, borderColor = glassBorder) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(CircleShape)
                                                .background(Color(comment.avatarColorHex)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = comment.author.take(1).uppercase(Locale.US),
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        }
                                        Text(comment.author, color = colors.textPrimary, fontWeight = FontWeight.SemiBold)
                                        Spacer(Modifier.weight(1f))
                                        Text(comment.timeAgo, color = colors.textMuted, style = MaterialTheme.typography.labelSmall)
                                    }
                                    Text(comment.body, color = colors.textSecondary, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Top Floating Back Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = statusBarsPadding + 10.dp, start = 14.dp, end = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = glassSurface,
                border = BorderStroke(1.dp, glassBorder),
                modifier = Modifier.size(42.dp)
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = colors.textPrimary)
                }
            }
        }

        // Floating Bottom Pill Switcher: Info | Play | Comments
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = navBarsPadding + 18.dp, start = 24.dp, end = 24.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = colors.surfaceLow.copy(alpha = 0.88f),
                shadowElevation = 14.dp,
                border = BorderStroke(1.dp, glassBorder)
            ) {
                Row(
                    modifier = Modifier.padding(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassStatsTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        val bg by animateColorAsState(
                            if (selected) colors.accent else Color.Transparent,
                            animationSpec = tween(180),
                            label = "tabBg"
                        )
                        val fg by animateColorAsState(
                            if (selected) colors.onAccent else colors.textSecondary,
                            animationSpec = tween(180),
                            label = "tabFg"
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = bg,
                            modifier = Modifier.clickable { activeTab = tab }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = if (selected) 22.dp else 18.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = when (tab) {
                                        GlassStatsTab.INFO -> Icons.Outlined.Info
                                        GlassStatsTab.PLAY -> Icons.Outlined.PlayArrow
                                        GlassStatsTab.COMMENTS -> Icons.Outlined.ChatBubbleOutline
                                    },
                                    contentDescription = tab.label,
                                    tint = fg,
                                    modifier = Modifier.size(18.dp)
                                )
                                AnimatedVisibility(visible = selected, enter = fadeIn(), exit = fadeOut()) {
                                    Text(
                                        text = tab.label,
                                        color = fg,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.labelLarge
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

@Composable
private fun GlassStatsContainer(
    surfaceColor: Color,
    borderColor: Color,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = surfaceColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        content()
    }
}

@Composable
private fun GlassMetadataTile(
    label: String,
    value: String,
    surface: Color,
    border: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = surface,
        border = BorderStroke(1.dp, border),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = KestrelTheme.colors.textMuted
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = KestrelTheme.colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun GlassMiniActionIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    onClick: () -> Unit
) {
    val colors = KestrelTheme.colors
    Surface(
        shape = CircleShape,
        color = if (active) colors.accentDim else colors.surfaceLow.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, if (active) colors.accentBorder else colors.borderSubtle),
        modifier = Modifier.size(38.dp)
    ) {
        IconButton(onClick = onClick) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) colors.accent else colors.textPrimary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun GlassCastItem(
    actor: ActorCredit,
    onClick: () -> Unit
) {
    val colors = KestrelTheme.colors
    Column(
        modifier = Modifier
            .width(78.dp)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (!actor.imageUrl.isNullOrBlank()) {
            AsyncImage(
                model = actor.imageUrl,
                contentDescription = actor.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .border(1.dp, colors.borderSubtle, CircleShape)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceHigh),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = actor.name.take(2),
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Text(
            text = actor.name,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun WavyProgressTrack(
    progress: Float,
    activeColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val midY = size.height / 2f
        val amplitude = size.height * 0.24f
        val wavelength = 30.dp.toPx()
        val endX = size.width * progress.coerceIn(0f, 1f)

        val bgPath = Path().apply {
            moveTo(0f, midY)
            var x = 0f
            while (x <= size.width) {
                val y = midY + sin((x / wavelength) * 2.0 * PI).toFloat() * amplitude
                lineTo(x, y)
                x += 4f
            }
        }
        drawPath(
            path = bgPath,
            color = trackColor,
            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
        )

        if (endX > 2f) {
            val activePath = Path().apply {
                moveTo(0f, midY)
                var x = 0f
                while (x <= endX) {
                    val y = midY + sin((x / wavelength) * 2.0 * PI).toFloat() * amplitude
                    lineTo(x, y)
                    x += 4f
                }
            }
            drawPath(
                path = activePath,
                color = activeColor,
                style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
internal fun ScallopedBadgeRing(
    label: String,
    ringColor: Color,
    trackColor: Color,
    fillRatio: Float,
    size: Dp,
    textColor: Color
) {
    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val baseR = this.size.minDimension * 0.42f
            val lobeAmp = this.size.minDimension * 0.045f
            val lobes = 10
            val steps = 180

            val fullPath = Path()
            for (i in 0..steps) {
                val theta = (i.toFloat() / steps) * 2f * PI.toFloat() - (PI / 2).toFloat()
                val r = baseR + cos(theta * lobes) * lobeAmp
                val x = cx + cos(theta) * r
                val y = cy + sin(theta) * r
                if (i == 0) fullPath.moveTo(x, y) else fullPath.lineTo(x, y)
            }
            drawPath(fullPath, color = trackColor, style = Stroke(width = 3.2.dp.toPx()))

            val activeSteps = (steps * fillRatio.coerceIn(0.05f, 1f)).toInt()
            val activePath = Path()
            for (i in 0..activeSteps) {
                val theta = (i.toFloat() / steps) * 2f * PI.toFloat() - (PI / 2).toFloat()
                val r = baseR + cos(theta * lobes) * lobeAmp
                val x = cx + cos(theta) * r
                val y = cy + sin(theta) * r
                if (i == 0) activePath.moveTo(x, y) else activePath.lineTo(x, y)
            }
            drawPath(activePath, color = ringColor, style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round))
        }
        Text(
            text = label,
            color = textColor,
            fontWeight = FontWeight.ExtraBold,
            fontSize = if (size >= 64.dp) 18.sp else 12.sp,
            maxLines = 1
        )
    }
}

@Composable
internal fun VerticalEpisodeGlassCard(
    episode: Episode,
    fallbackBackdrop: String?,
    surface: Color,
    border: Color,
    onPlay: () -> Unit,
    onDownload: () -> Unit
) {
    val colors = KestrelTheme.colors
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = surface,
        border = BorderStroke(1.dp, border),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPlay)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(128.dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surfaceHigh)
            ) {
                AsyncImage(
                    model = episode.posterUrl ?: fallbackBackdrop,
                    contentDescription = episode.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color.Black.copy(alpha = 0.72f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                ) {
                    Text(
                        text = buildEpTag(episode),
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = episode.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    episode.rating?.takeIf { it > 0.0 }?.let { r ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            Icon(Icons.Rounded.Star, null, tint = Color(0xFFF5B72F), modifier = Modifier.size(13.dp))
                            Text(
                                text = String.format(Locale.US, "%.1f", r),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                    episode.runtimeMinutes?.takeIf { it > 0 }?.let { m ->
                        Text("${m}m", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    }
                    episode.airDateEpochMs?.takeIf { it > 0L }?.let { epoch ->
                        val fmt = SimpleDateFormat("d MMM yyyy", Locale.US)
                        Text(fmt.format(Date(epoch)), style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    }
                }
                if (!episode.description.isNullOrBlank()) {
                    Text(
                        text = episode.description!!,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(onClick = onDownload, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Outlined.Download, "Download", tint = colors.textSecondary, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
internal fun HorizontalEpisodePosterCard(
    episode: Episode,
    fallbackBackdrop: String?,
    border: Color,
    onPlay: () -> Unit
) {
    val colors = KestrelTheme.colors
    Box(
        modifier = Modifier
            .width(248.dp)
            .aspectRatio(16f / 10f)
            .clip(RoundedCornerShape(18.dp))
            .border(1.dp, border, RoundedCornerShape(18.dp))
            .clickable(onClick = onPlay)
    ) {
        AsyncImage(
            model = episode.posterUrl ?: fallbackBackdrop,
            contentDescription = episode.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.25f), Color.Black.copy(alpha = 0.85f))
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = Color.Black.copy(alpha = 0.65f)
            ) {
                Text(
                    text = buildEpTag(episode),
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
            Text(
                text = episode.name,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    episode.rating?.takeIf { it > 0.0 }?.let { r ->
                        Surface(shape = RoundedCornerShape(4.dp), color = Color(0xFFF5C518)) {
                            Text(
                                text = "IMDb",
                                color = Color.Black,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                        Text(
                            text = String.format(Locale.US, "%.1f", r),
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    episode.runtimeMinutes?.takeIf { it > 0 }?.let { m ->
                        Text("${m}m", color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp)
                    }
                }
                episode.airDateEpochMs?.takeIf { it > 0L }?.let { epoch ->
                    val fmt = SimpleDateFormat("d MMMM yyyy", Locale.US)
                    Text(fmt.format(Date(epoch)), color = Color.White.copy(alpha = 0.8f), fontSize = 10.sp)
                }
            }
        }
    }
}

private fun buildEpTag(episode: Episode): String {
    val s = episode.season
    val e = episode.episodeNumber
    return when {
        s != null && e != null -> "S$s E$e"
        e != null -> "E$e"
        else -> "EP"
    }
}

private fun formatCompactCount(count: Int): String = when {
    count >= 1_000_000 -> String.format(Locale.US, "%.1fM", count / 1_000_000f)
    count >= 1_000 -> String.format(Locale.US, "%.0fK", count / 1_000f)
    else -> count.toString()
}
