// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.home

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Widgets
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.kestrel.core.designsystem.KestrelTheme
import com.kestrel.core.designsystem.hikariPosterGlow
import com.kestrel.core.designsystem.rememberHikariPosterGlowColor
import com.kestrel.core.designsystem.rememberKestrelImageRequest
import com.kestrel.core.designsystem.rememberKestrelTvImageRequest
import com.kestrel.core.designsystem.tvFocusable
import com.kestrel.domain.model.HomeDiscoverType
import com.kestrel.domain.model.MediaDetails
import com.kestrel.domain.model.MediaSummary
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.roundToInt

private val ShowcaseCardShape = RoundedCornerShape(24.dp)

/**
 * Showcase phone header featuring:
 * - Compact top bar with menu orb, horizontally scrollable category pills (`All`, `Movies`, `TV Shows`, `Anime`, `For You`), and action orb
 * - Tall rounded (24.dp) hero showcase card with bottom scrim gradient
 * - Centered bold title, star rating + match percentage + release year row, 2-line muted overview
 * - Dual action pills: filled accent `▶ Play` + dark/light-aware bordered `+ My List`
 */
@Composable
fun ShiopaShowcaseHeader(
    items: List<MediaSummary>,
    heroDetails: Map<String, MediaDetails>,
    favoriteIds: Set<String>,
    activeProviderName: String?,
    unreadNotificationCount: Int,
    accent: Color,
    onAccent: Color,
    activeDiscoverType: HomeDiscoverType? = null,
    onSelectDiscoverType: ((HomeDiscoverType?) -> Unit)? = null,
    onOpenMenu: (() -> Unit)? = null,
    onOpenProviderPicker: () -> Unit,
    onOpenNotifications: () -> Unit,
    onActiveHeroChanged: (MediaSummary, String?) -> Unit = { _, _ -> },
    onRequestHeroDetails: (MediaSummary) -> Unit = {},
    onPlayMedia: (MediaSummary) -> Unit,
    onOpenDetails: (MediaSummary) -> Unit,
    onToggleFavorite: (MediaSummary) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KestrelTheme.colors
    val isLight = colors.isLightTheme
    val posterDisplay = KestrelTheme.posterDisplay
    val topOrbBg = if (isLight) colors.surfaceHigh else Color(0xCC16181F)
    val topOrbBorder = if (isLight) colors.borderStrong else Color.White.copy(alpha = 0.16f)
    val topOrbTint = if (isLight) colors.textPrimary else Color.White

    Column(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 10.dp, bottom = 6.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top strip: Menu orb + Category pills + Provider / Notifications orb
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (onOpenMenu != null) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(topOrbBg)
                        .border(1.dp, topOrbBorder, CircleShape)
                        .clickable(onClick = onOpenMenu),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Menu,
                        contentDescription = "Open menu",
                        tint = topOrbTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            val categories = remember {
                listOf<Pair<String, HomeDiscoverType?>>(
                    "All" to null,
                    "Movies" to HomeDiscoverType.MOVIES,
                    "TV Shows" to HomeDiscoverType.TV_SHOWS,
                    "Anime" to HomeDiscoverType.ANIME,
                    "For You" to HomeDiscoverType.FOR_YOU
                )
            }
            LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 2.dp)
            ) {
                itemsIndexed(categories, key = { _, pair -> pair.first }) { _, (label, type) ->
                    val selected = activeDiscoverType == type
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (selected) accent else topOrbBg)
                            .border(
                                1.dp,
                                if (selected) accent else topOrbBorder,
                                CircleShape
                            )
                            .clickable {
                                if (onSelectDiscoverType != null) {
                                    onSelectDiscoverType(type)
                                } else {
                                    onOpenProviderPicker()
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (selected) onAccent else topOrbTint,
                            fontSize = 12.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(topOrbBg)
                    .border(1.dp, topOrbBorder, CircleShape)
                    .clickable(onClick = onOpenProviderPicker),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Widgets,
                    contentDescription = activeProviderName ?: "Providers",
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(topOrbBg)
                    .border(1.dp, topOrbBorder, CircleShape)
                    .clickable(onClick = onOpenNotifications),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Notifications,
                    contentDescription = "Notifications",
                    tint = topOrbTint,
                    modifier = Modifier.size(19.dp)
                )
                if (unreadNotificationCount > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 8.dp, end = 8.dp)
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(accent)
                    )
                }
            }
        }

        if (items.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .aspectRatio(0.78f)
                    .clip(ShowcaseCardShape)
                    .background(colors.surfaceLow)
                    .border(1.dp, colors.borderSubtle, ShowcaseCardShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Select a catalog source to preview featured titles",
                    color = colors.textSecondary,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(24.dp)
                )
            }
            return@Column
        }

        val pagerState = rememberPagerState(pageCount = { items.size })
        LaunchedEffect(pagerState.currentPage, items) {
            val cur = items.getOrNull(pagerState.currentPage)
            if (cur != null) {
                onRequestHeroDetails(cur)
                onActiveHeroChanged(
                    cur,
                    cur.posterUrl?.takeIf { it.isNotBlank() } ?: cur.backdropUrl
                )
            }
        }
        LaunchedEffect(items.size) {
            while (items.size > 1) {
                delay(7_000L)
                val next = (pagerState.currentPage + 1) % items.size
                pagerState.animateScrollToPage(next)
            }
        }

        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 16.dp),
            pageSpacing = 12.dp,
            beyondViewportPageCount = 1,
            modifier = Modifier.fillMaxWidth()
        ) { page ->
            val media = items[page]
            val details = heroDetails["${media.providerId}:${media.id}"]
            val artworkUrl = media.posterUrl?.takeIf { it.isNotBlank() }
                ?: details?.posterUrl?.takeIf { it.isNotBlank() }
                ?: media.backdropUrl
            val isFav = media.id in favoriteIds
            val req = rememberKestrelImageRequest(
                url = artworkUrl,
                headers = media.posterHeaders,
                width = 960,
                height = 1280
            )
            val glowColor by rememberHikariPosterGlowColor(
                imageUrl = artworkUrl,
                enabled = posterDisplay.hikariGlow,
                headers = media.posterHeaders
            )
            val ratingValue = (details?.rating ?: media.rating)?.takeIf { it > 0.0 }
            val matchPercent = ratingValue?.let { ((it / 10.0) * 100.0).roundToInt().coerceIn(50, 99) }
            val yearValue = details?.year ?: media.year
            val overviewText = details?.plot?.takeIf { it.isNotBlank() }
                ?: media.genres.take(3).joinToString(" • ").takeIf { it.isNotBlank() }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.76f)
                    .hikariPosterGlow(
                        glowColor = glowColor,
                        cornerRadius = 24.dp,
                        enabled = posterDisplay.hikariGlow
                    )
                    .clip(ShowcaseCardShape)
                    .background(colors.surfaceLow)
                    .border(1.dp, colors.borderSubtle, ShowcaseCardShape)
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
                                    0.42f to Color.Black.copy(alpha = 0.14f),
                                    0.72f to Color.Black.copy(alpha = 0.72f),
                                    1.0f to Color.Black.copy(alpha = 0.94f)
                                )
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = media.title,
                        color = Color.White,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        lineHeight = 27.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (ratingValue != null) {
                            val starCount = (ratingValue / 2.0).roundToInt().coerceIn(1, 5)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                repeat(starCount) {
                                    Icon(
                                        imageVector = Icons.Filled.Star,
                                        contentDescription = null,
                                        tint = Color(0xFFFACC15),
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.width(6.dp))
                        }
                        val metaLabel = listOfNotNull(
                            matchPercent?.let { "$it% Match" },
                            yearValue?.toString()
                        ).joinToString("  •  ")
                        if (metaLabel.isNotBlank()) {
                            Text(
                                text = metaLabel,
                                color = Color.White.copy(alpha = 0.88f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }

                    if (!overviewText.isNullOrBlank()) {
                        Text(
                            text = overviewText,
                            color = Color.White.copy(alpha = 0.74f),
                            fontSize = 12.5.sp,
                            lineHeight = 17.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth(0.94f)
                        )
                    }

                    Spacer(Modifier.height(4.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .height(42.dp)
                                .clip(CircleShape)
                                .background(accent)
                                .clickable { onPlayMedia(media) }
                                .padding(horizontal = 24.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = onAccent,
                                modifier = Modifier.size(19.dp)
                            )
                            Text(
                                text = "Play",
                                color = onAccent,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Row(
                            modifier = Modifier
                                .height(42.dp)
                                .clip(CircleShape)
                                .background(Color(0xB814161D))
                                .border(1.dp, Color.White.copy(alpha = 0.24f), CircleShape)
                                .clickable { onToggleFavorite(media) }
                                .padding(horizontal = 18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (isFav) Icons.Rounded.Check else Icons.Rounded.Add,
                                contentDescription = null,
                                tint = if (isFav) accent else Color.White,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = if (isFav) "In List" else "My List",
                                color = Color.White,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Android TV Showcase Header variant rendered inside [TvHeaderDesignGallery]
 * when [com.kestrel.domain.model.TvHomeHeaderStyle.SHIOPA_SHOWCASE] is selected.
 */
@Composable
internal fun ShiopaShowcaseTvHeader(
    activeItem: MediaSummary,
    enrichedDetails: MediaDetails?,
    headerScale: Float,
    inWatchlist: Boolean,
    playFocusRequester: FocusRequester?,
    firstRowFocusRequester: FocusRequester?,
    onStepSpotlight: (Int) -> Unit,
    onPlayClick: () -> Unit,
    onToggleWatchlist: () -> Unit,
    onInfoClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KestrelTheme.colors
    val posterDisplay = KestrelTheme.posterDisplay
    val artUrl = enrichedDetails?.backdropUrl?.takeIf { it.isNotBlank() }
        ?: activeItem.backdropUrl?.takeIf { it.isNotBlank() }
        ?: enrichedDetails?.posterUrl
        ?: activeItem.posterUrl
    val glowColor by rememberHikariPosterGlowColor(
        imageUrl = artUrl,
        enabled = posterDisplay.hikariGlow,
        headers = activeItem.posterHeaders
    )
    var cardFocused by remember { mutableStateOf(false) }

    val ratingVal = (enrichedDetails?.rating ?: activeItem.rating)?.takeIf { it > 0.0 }
    val matchPct = ratingVal?.let { ((it / 10.0) * 100.0).roundToInt().coerceIn(50, 99) }
    val yearVal = enrichedDetails?.year ?: activeItem.year
    val overview = enrichedDetails?.plot?.trim().takeUnless { it.isNullOrBlank() }
        ?: activeItem.genres.take(3).joinToString(" • ")

    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Rounded Showcase Card
        Box(
            modifier = Modifier
                .weight(0.56f)
                .fillMaxHeight(0.92f)
                .hikariPosterGlow(
                    glowColor = glowColor,
                    cornerRadius = 24.dp,
                    enabled = posterDisplay.hikariGlow
                )
                .onFocusChanged { cardFocused = it.isFocused || it.hasFocus }
                .onPreviewKeyEvent { ev ->
                    if (ev.type == KeyEventType.KeyDown) {
                        when (ev.key) {
                            Key.DirectionLeft -> { onStepSpotlight(-1); true }
                            Key.DirectionRight -> { onStepSpotlight(1); true }
                            Key.DirectionDown -> firstRowFocusRequester?.let {
                                runCatching { it.requestFocus() }.isSuccess
                            } ?: false
                            else -> false
                        }
                    } else false
                }
                .tvFocusable(
                    shape = ShowcaseCardShape,
                    focusedScale = 1.02f,
                    focusedBorderColor = colors.accent,
                    unfocusedBorderColor = if (colors.isLightTheme) colors.borderSubtle else Color.White.copy(alpha = 0.24f),
                    focusedBackground = colors.surfaceLow,
                    unfocusedBackground = colors.surfaceLow,
                    onClick = onPlayClick
                )
        ) {
            Crossfade(
                targetState = artUrl,
                animationSpec = tween(380),
                label = "shiopa_tv_art"
            ) { url ->
                val req = rememberKestrelTvImageRequest(url, activeItem.posterHeaders, 1280, 720)
                AsyncImage(
                    model = req,
                    contentDescription = activeItem.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Transparent,
                                0.55f to Color.Black.copy(alpha = 0.16f),
                                1.0f to Color.Black.copy(alpha = 0.78f)
                            )
                        )
                    )
            )
            if (activeItem.providerName.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(14.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.62f))
                        .border(1.dp, Color.White.copy(alpha = 0.20f), CircleShape)
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = activeItem.providerName,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }

        // Right Showcase Info & Focusable Actions
        Column(
            modifier = Modifier
                .weight(0.44f)
                .padding(end = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = activeItem.title,
                color = colors.textPrimary,
                fontSize = (30f * headerScale.coerceIn(0.85f, 1.15f)).sp,
                lineHeight = (34f * headerScale.coerceIn(0.85f, 1.15f)).sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (ratingVal != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = Color(0xFFFACC15),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = String.format(Locale.US, "%.1f", ratingVal),
                            color = colors.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                val meta = listOfNotNull(
                    matchPct?.let { "$it% Match" },
                    yearVal?.toString()
                ).joinToString(" • ")
                if (meta.isNotBlank()) {
                    Text(
                        text = meta,
                        color = colors.textSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }

            if (overview.isNotBlank()) {
                Text(
                    text = overview,
                    color = colors.textSecondary,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.height(4.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                var playFocused by remember { mutableStateOf(false) }
                Row(
                    modifier = Modifier
                        .onFocusChanged { playFocused = it.isFocused || it.hasFocus }
                        .onPreviewKeyEvent { ev ->
                            if (ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionDown && firstRowFocusRequester != null) {
                                runCatching { firstRowFocusRequester.requestFocus() }.isSuccess
                            } else false
                        }
                        .tvFocusable(
                            shape = CircleShape,
                            focusedScale = 1.06f,
                            focusedBorderColor = colors.textPrimary,
                            unfocusedBorderColor = colors.accent,
                            focusedBackground = colors.accent,
                            unfocusedBackground = colors.accent,
                            focusRequester = playFocusRequester,
                            onClick = onPlayClick
                        )
                        .padding(horizontal = 22.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = colors.onAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Play",
                        color = colors.onAccent,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(
                    modifier = Modifier
                        .onPreviewKeyEvent { ev ->
                            if (ev.type == KeyEventType.KeyDown && ev.key == Key.DirectionDown && firstRowFocusRequester != null) {
                                runCatching { firstRowFocusRequester.requestFocus() }.isSuccess
                            } else false
                        }
                        .tvFocusable(
                            shape = CircleShape,
                            focusedScale = 1.06f,
                            focusedBorderColor = colors.accent,
                            unfocusedBorderColor = colors.borderSubtle,
                            focusedBackground = colors.surfaceHigh,
                            unfocusedBackground = colors.surfaceLow,
                            onClick = onToggleWatchlist
                        )
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (inWatchlist) Icons.Rounded.Check else Icons.Rounded.Add,
                        contentDescription = null,
                        tint = if (inWatchlist) colors.accent else colors.textPrimary,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = if (inWatchlist) "In List" else "My List",
                        color = colors.textPrimary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
