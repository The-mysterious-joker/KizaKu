// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.details

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.kestrel.core.designsystem.KestrelTheme
import com.kestrel.domain.model.ActorCredit
import com.kestrel.domain.model.Episode
import com.kestrel.domain.model.MediaDetails
import com.kestrel.domain.model.MediaSummary
import com.kestrel.domain.model.MediaType
import com.kestrel.domain.model.StudioCredit
import com.kestrel.domain.model.TmdbExtendedMediaDetails
import com.kestrel.domain.model.TrailerInfo
import java.util.Locale

/**
 * Detail Page Style 2: Cinema 3D Logo.
 * Full-bleed hero artwork with parallax 3D layered TMDB title logo, collapsing sticky top header
 * (Back orb + compact logo + Play pill + Add orb), centered format/rating badges, full-width Play pill,
 * expandable synopsis, Networks/Studios chips, circular Cast & Crew, Trailers & Extras strip,
 * Seasons & Episodes (switches cleanly between vertical poster list and horizontal 16:9 cards via
 * [verticalEpisodeList]), Show Details key-value table, and More Like This carousel.
 * Strictly themed with KizaKu's own [KestrelTheme.colors].
 */
@Composable
fun CinemaLogoDetailsScreen(
    details: MediaDetails,
    extended: TmdbExtendedMediaDetails,
    isFavorite: Boolean,
    verticalEpisodeList: Boolean = false,
    onBack: () -> Unit,
    onPlayEpisode: (Episode?) -> Unit,
    onDownloadEpisode: (Episode?) -> Unit,
    onToggleFavorite: () -> Unit,
    onMoreActions: () -> Unit,
    onOpenTrailer: (TrailerInfo) -> Unit,
    onOpenRecommendation: (MediaSummary) -> Unit,
    onOpenCastPerson: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KestrelTheme.colors
    val listState = rememberLazyListState()
    var synopsisExpanded by remember(details.id) { mutableStateOf(false) }
    var heroMuted by remember { mutableStateOf(true) }
    var trailerFilterLabel by remember { mutableStateOf("Trailers") }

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
    val primaryEpisode = seasonEpisodes.firstOrNull()
    val playCtaLabel = remember(details.type, primaryEpisode, selectedSeason) {
        if (details.type == MediaType.MOVIE || primaryEpisode == null) {
            "Play"
        } else {
            "Play S${primaryEpisode.season ?: selectedSeason} E${primaryEpisode.episodeNumber ?: 1}"
        }
    }

    val showStickyHeader by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 420
        }
    }
    val scrollOffsetPx by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex == 0) listState.firstVisibleItemScrollOffset.toFloat() else 600f
        }
    }
    val statusBarsPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarsPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val qualityBadges = remember(details.tags, details.contentRating) {
        buildList {
            add("4K")
            add("Dolby Vision")
            add("Atmos")
            if (!details.contentRating.isNullOrBlank()) add(details.contentRating!!) else add("SDH")
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = navBarsPadding + 36.dp)
        ) {
            // Full-bleed Hero with 3D Title Logo & Primary CTAs
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(540.dp)
                ) {
                    AsyncImage(
                        model = details.backdropUrl ?: details.posterUrl,
                        contentDescription = details.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                translationY = scrollOffsetPx * 0.25f
                                scaleX = 1f + (scrollOffsetPx / 4500f).coerceIn(0f, 0.08f)
                                scaleY = 1f + (scrollOffsetPx / 4500f).coerceIn(0f, 0.08f)
                            }
                    )

                    // Gradient scrim smoothly fading into KizaKu's theme canvas
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0.0f to colors.canvas.copy(alpha = 0.28f),
                                        0.42f to Color.Transparent,
                                        0.72f to colors.canvas.copy(alpha = 0.78f),
                                        1.0f to colors.canvas
                                    )
                                )
                            )
                    )

                    // Floating top controls inside hero
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = statusBarsPadding + 10.dp, start = 16.dp, end = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HeroOrbButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = Color.White)
                        }
                        HeroOrbButton(onClick = { heroMuted = !heroMuted }) {
                            Icon(
                                if (heroMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                "Audio",
                                tint = Color.White
                            )
                        }
                    }

                    // Bottom-aligned 3D Logo + Metadata + Format Badges + CTA
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // 3D Layered TMDB Title Logo with tilt & depth glow
                        TitleLogo3D(
                            logoUrl = details.logoUrl,
                            title = details.title,
                            scrollOffset = scrollOffsetPx,
                            accentColor = colors.accent,
                            fallbackTextColor = colors.textPrimary
                        )

                        // Metadata line
                        val metaParts = buildList {
                            details.year?.let { add(it.toString()) }
                            if (details.tags.isNotEmpty()) add(details.tags.take(3).joinToString(" · "))
                            details.durationMinutes?.takeIf { it > 0 }?.let { mins ->
                                val h = mins / 60
                                val m = mins % 60
                                add(if (h > 0) "${h}h ${m}m" else "${m}m")
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = metaParts.joinToString("  •  "),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            details.rating?.takeIf { it > 0.0 }?.let { r ->
                                Spacer(Modifier.width(8.dp))
                                Icon(Icons.Rounded.Star, null, tint = Color(0xFFF5C518), modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = String.format(Locale.US, "%.1f", r),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary
                                )
                            }
                        }

                        // Compact format badges row
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            qualityBadges.forEachIndexed { idx, badge ->
                                Surface(
                                    shape = RoundedCornerShape(5.dp),
                                    color = if (idx == 0) colors.textPrimary else Color.Transparent,
                                    border = if (idx == 0) null else BorderStroke(1.dp, colors.borderStrong)
                                ) {
                                    Text(
                                        text = badge,
                                        color = if (idx == 0) colors.canvas else colors.textSecondary,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(4.dp))

                        // Full-width Play Pill + (+) Save + (↓) Download / (•••) More
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = { onPlayEpisode(primaryEpisode) },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.accent,
                                    contentColor = colors.onAccent
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(22.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = playCtaLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            CircleActionTile(
                                icon = if (isFavorite) Icons.Outlined.Check else Icons.Outlined.Add,
                                active = isFavorite,
                                onClick = onToggleFavorite
                            )
                            CircleActionTile(
                                icon = Icons.Outlined.Download,
                                active = false,
                                onClick = { onDownloadEpisode(primaryEpisode) }
                            )
                            CircleActionTile(
                                icon = Icons.Outlined.MoreHoriz,
                                active = false,
                                onClick = onMoreActions
                            )
                        }
                    }
                }
            }

            // Year / Cert / IMDb / Writer + Expandable Synopsis
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        details.year?.let {
                            Text(
                                text = "$it-",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, colors.borderStrong),
                            color = Color.Transparent
                        ) {
                            Text(
                                text = details.contentRating?.takeIf { it.isNotBlank() } ?: "NR",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                        details.rating?.takeIf { it > 0.0 }?.let { r ->
                            Surface(shape = RoundedCornerShape(4.dp), color = Color(0xFFF5C518)) {
                                Text(
                                    text = "IMDb",
                                    color = Color.Black,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = String.format(Locale.US, "%.1f", r),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFF5C518)
                            )
                        }
                    }

                    val creditLine = extended.writer?.takeIf { it.isNotBlank() }
                        ?: extended.director?.takeIf { it.isNotBlank() }
                        ?: details.director
                    if (!creditLine.isNullOrBlank()) {
                        Text(
                            text = "Writer: $creditLine",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Text(
                        text = details.plot?.takeIf { it.isNotBlank() } ?: "No synopsis available.",
                        style = MaterialTheme.typography.bodyMedium,
                        lineHeight = 22.sp,
                        color = colors.textSecondary,
                        maxLines = if (synopsisExpanded) Int.MAX_VALUE else 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    if ((details.plot?.length ?: 0) > 130) {
                        Text(
                            text = if (synopsisExpanded) "Show Less ▴" else "Show More ▾",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.accent,
                            modifier = Modifier.clickable { synopsisExpanded = !synopsisExpanded }
                        )
                    }
                }
            }

            // Networks / Studios Row
            if (extended.studios.isNotEmpty()) {
                item {
                    Column(
                        modifier = Modifier.padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Networks",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 18.dp)
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 18.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(extended.studios, key = { it.id }) { studio ->
                                StudioChipCard(studio = studio)
                            }
                        }
                    }
                }
            }

            // Cast & Crew Circular Strip
            if (details.actors.isNotEmpty()) {
                item {
                    Column(
                        modifier = Modifier.padding(top = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Cast & Crew",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 18.dp)
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 18.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(details.actors) { actor ->
                                CinemaCastCircle(actor = actor, onClick = { onOpenCastPerson(actor.name) })
                            }
                        }
                    }
                }
            }

            // Trailers & Extras
            if (details.trailers.isNotEmpty()) {
                item {
                    Column(
                        modifier = Modifier.padding(top = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Trailers & Extras",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = colors.surfaceHigh,
                                border = BorderStroke(1.dp, colors.borderSubtle),
                                modifier = Modifier.clickable {
                                    trailerFilterLabel = if (trailerFilterLabel == "Trailers") "Opening Credits" else "Trailers"
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(trailerFilterLabel, style = MaterialTheme.typography.labelSmall, color = colors.textPrimary)
                                    Icon(Icons.Outlined.KeyboardArrowDown, null, tint = colors.textSecondary, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 18.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(details.trailers) { trailer ->
                                Column(
                                    modifier = Modifier
                                        .width(220.dp)
                                        .clickable { onOpenTrailer(trailer) },
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(16f / 9f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(colors.surfaceHigh)
                                            .border(1.dp, colors.borderSubtle, RoundedCornerShape(14.dp))
                                    ) {
                                        AsyncImage(
                                            model = trailer.thumbnailUrl ?: details.backdropUrl,
                                            contentDescription = trailer.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.Center)
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(Color.Black.copy(alpha = 0.62f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Rounded.PlayArrow, null, tint = Color.White)
                                        }
                                    }
                                    Text(
                                        text = trailer.title,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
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

            // Seasons & Episodes — respects verticalEpisodeList toggle!
            if (seasonEpisodes.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 18.dp, end = 18.dp, top = 22.dp, bottom = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (availableSeasons.size > 1) "Season $selectedSeason" else "Episodes",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        if (availableSeasons.size > 1) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(availableSeasons) { s ->
                                    val selected = s == selectedSeason
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (selected) colors.accent else colors.surfaceHigh,
                                        modifier = Modifier.clickable { selectedSeason = s }
                                    ) {
                                        Text(
                                            text = "S$s",
                                            color = if (selected) colors.onAccent else colors.textSecondary,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (verticalEpisodeList) {
                    items(seasonEpisodes, key = { it.id }) { ep ->
                        Box(modifier = Modifier.padding(horizontal = 18.dp, vertical = 5.dp)) {
                            VerticalEpisodeGlassCard(
                                episode = ep,
                                fallbackBackdrop = details.backdropUrl ?: details.posterUrl,
                                surface = colors.surfaceLow.copy(alpha = 0.85f),
                                border = colors.borderSubtle,
                                onPlay = { onPlayEpisode(ep) },
                                onDownload = { onDownloadEpisode(ep) }
                            )
                        }
                    }
                } else {
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 18.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(seasonEpisodes, key = { it.id }) { ep ->
                                HorizontalEpisodePosterCard(
                                    episode = ep,
                                    fallbackBackdrop = details.backdropUrl ?: details.posterUrl,
                                    border = colors.borderSubtle,
                                    onPlay = { onPlayEpisode(ep) }
                                )
                            }
                        }
                    }
                }
            }

            // Show Details Key-Value Table
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Show Details",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )
                    val rows = listOf(
                        "Status" to (details.showStatus?.takeIf { it.isNotBlank() } ?: "Released"),
                        "Release Info" to (details.year?.let { "$it-" } ?: "N/A"),
                        "Certification" to (details.contentRating?.takeIf { it.isNotBlank() } ?: "NR"),
                        "Origin Country" to (extended.studios.firstOrNull()?.originCountry ?: "JP"),
                        "Original Language" to (extended.originalLanguage?.uppercase(Locale.US) ?: "JA")
                    )
                    rows.forEachIndexed { idx, (label, value) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 13.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(label, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                            Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                        }
                        if (idx < rows.lastIndex) {
                            HorizontalDivider(color = colors.borderSubtle)
                        }
                    }
                }
            }

            // More Like This Poster Carousel + TMDB Attribution
            if (details.recommendations.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "More Like This",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            modifier = Modifier.padding(horizontal = 18.dp)
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 18.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(details.recommendations) { rec ->
                                Column(
                                    modifier = Modifier
                                        .width(126.dp)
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
                                            .border(1.dp, colors.borderSubtle, RoundedCornerShape(14.dp))
                                    )
                                    Text(
                                        text = rec.title,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    rec.year?.let {
                                        Text(it.toString(), style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                                    }
                                }
                            }
                        }
                        Text(
                            text = "Powered by TMDB",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted,
                            modifier = Modifier
                                .align(Alignment.End)
                                .padding(horizontal = 18.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Collapsing Sticky Top Header Bar (Back + compact Logo + Play pill + Add orb)
        AnimatedVisibility(
            visible = showStickyHeader,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Surface(
                color = colors.surfaceLow.copy(alpha = 0.90f),
                shadowElevation = 8.dp,
                border = BorderStroke(0.5.dp, colors.borderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = statusBarsPadding + 8.dp, bottom = 10.dp, start = 14.dp, end = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HeroOrbButton(onClick = onBack, size = 38.dp) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!details.logoUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = details.logoUrl,
                                contentDescription = details.title,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.height(30.dp)
                            )
                        } else {
                            Text(
                                text = details.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Button(
                        onClick = { onPlayEpisode(primaryEpisode) },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor = colors.onAccent
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Text("Play", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                    }
                    HeroOrbButton(onClick = onToggleFavorite, size = 38.dp) {
                        Icon(
                            if (isFavorite) Icons.Outlined.Check else Icons.Outlined.Add,
                            "Save",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TitleLogo3D(
    logoUrl: String?,
    title: String,
    scrollOffset: Float,
    accentColor: Color,
    fallbackTextColor: Color
) {
    val tiltX = (-scrollOffset / 45f).coerceIn(-14f, 6f)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                cameraDistance = 14f * density
                rotationX = tiltX
                shadowElevation = 20f
            },
        contentAlignment = Alignment.Center
    ) {
        if (!logoUrl.isNullOrBlank()) {
            // Back glow layer for crisp 3D depth separation
            AsyncImage(
                model = logoUrl,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .height(82.dp)
                    .fillMaxWidth(0.76f)
                    .offset(y = 5.dp)
                    .alpha(0.38f)
                    .blur(12.dp)
            )
            // Secondary extrusion shadow layer
            AsyncImage(
                model = logoUrl,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .height(82.dp)
                    .fillMaxWidth(0.76f)
                    .offset(y = 3.dp)
                    .alpha(0.55f)
            )
            // Crisp primary TMDB transparent PNG logo
            AsyncImage(
                model = logoUrl,
                contentDescription = title,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .height(82.dp)
                    .fillMaxWidth(0.76f)
            )
        } else {
            // Extruded 3D fallback typography when no TMDB PNG logo exists
            Text(
                text = title.uppercase(Locale.US),
                textAlign = TextAlign.Center,
                fontSize = 32.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 2.sp,
                color = accentColor.copy(alpha = 0.45f),
                modifier = Modifier.offset(x = 2.dp, y = 3.dp),
                maxLines = 2
            )
            Text(
                text = title.uppercase(Locale.US),
                textAlign = TextAlign.Center,
                fontSize = 32.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 2.sp,
                color = fallbackTextColor,
                style = MaterialTheme.typography.displaySmall.copy(
                    shadow = Shadow(color = Color.Black.copy(alpha = 0.7f), blurRadius = 14f)
                ),
                maxLines = 2
            )
        }
    }
}

@Composable
private fun HeroOrbButton(
    onClick: () -> Unit,
    size: androidx.compose.ui.unit.Dp = 42.dp,
    content: @Composable () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = Color.Black.copy(alpha = 0.48f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
        modifier = Modifier.size(size)
    ) {
        IconButton(onClick = onClick) { content() }
    }
}

@Composable
private fun CircleActionTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    onClick: () -> Unit
) {
    val colors = KestrelTheme.colors
    Surface(
        shape = CircleShape,
        color = if (active) colors.accentDim else colors.surfaceHigh.copy(alpha = 0.82f),
        border = BorderStroke(1.dp, if (active) colors.accentBorder else colors.borderSubtle),
        modifier = Modifier.size(50.dp)
    ) {
        IconButton(onClick = onClick) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) colors.accent else colors.textPrimary,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

@Composable
private fun StudioChipCard(studio: StudioCredit) {
    val colors = KestrelTheme.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.92f),
        modifier = Modifier.height(48.dp)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            if (!studio.logoUrl.isNullOrBlank()) {
                AsyncImage(
                    model = studio.logoUrl,
                    contentDescription = studio.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.height(26.dp)
                )
            } else {
                Text(
                    text = studio.name,
                    color = Color(0xFF141418),
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun CinemaCastCircle(
    actor: ActorCredit,
    onClick: () -> Unit
) {
    val colors = KestrelTheme.colors
    Column(
        modifier = Modifier
            .width(82.dp)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (!actor.imageUrl.isNullOrBlank()) {
            AsyncImage(
                model = actor.imageUrl,
                contentDescription = actor.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(70.dp)
                    .clip(CircleShape)
                    .border(1.dp, colors.borderSubtle, CircleShape)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(70.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceHigh),
                contentAlignment = Alignment.Center
            ) {
                Text(actor.name.take(2), color = colors.textPrimary, fontWeight = FontWeight.Bold)
            }
        }
        Text(
            text = actor.name,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        if (!actor.role.isNullOrBlank()) {
            Text(
                text = actor.role!!,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}
