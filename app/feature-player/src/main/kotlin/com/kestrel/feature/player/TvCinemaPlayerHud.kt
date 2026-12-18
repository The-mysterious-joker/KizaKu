// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.Cast
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ClosedCaption
import androidx.compose.material.icons.outlined.DisplaySettings
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Forward10
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.HighQuality
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Replay10
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.ViewList
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import coil3.compose.AsyncImage
import com.kestrel.core.designsystem.TvModalFocusScope
import com.kestrel.core.designsystem.rememberKestrelTvImageRequest
import com.kestrel.core.designsystem.tvFocusable
import com.kestrel.domain.model.Episode
import com.kestrel.domain.model.StreamSource
import com.kestrel.domain.model.TvPlayerUiStyle
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

// Shared frosted Liquid-Glass gradient brushes & rims (zero solid white boxes)
private fun tvGlassCapsuleBrush(): Brush = Brush.verticalGradient(
    colors = listOf(
        Color(0x52344256),
        Color(0x88151B26),
        Color(0x9E0D1119)
    )
)

private fun tvGlassCapsuleRimBrush(): Brush = Brush.verticalGradient(
    colors = listOf(
        Color.White.copy(alpha = 0.42f),
        Color.White.copy(alpha = 0.14f),
        Color.White.copy(alpha = 0.22f)
    )
)

private fun tvGlassOrbBrush(focused: Boolean, active: Boolean, enabled: Boolean): Brush = when {
    focused -> Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.46f),
            Color(0x9C4E627E),
            Color.White.copy(alpha = 0.24f)
        )
    )
    active -> Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.30f),
            Color(0x782C3B52),
            Color.White.copy(alpha = 0.14f)
        )
    )
    enabled -> Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.18f),
            Color(0x661B2331),
            Color.White.copy(alpha = 0.08f)
        )
    )
    else -> Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.07f),
            Color(0x40121720)
        )
    )
}

private fun tvGlassHeroSphereBrush(focused: Boolean): Brush = if (focused) {
    Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.54f),
            Color(0xA6526887),
            Color.White.copy(alpha = 0.30f)
        )
    )
} else {
    Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.34f),
            Color(0x8C2A374C),
            Color.White.copy(alpha = 0.18f)
        )
    )
}

private fun tvGlassRowBrush(focused: Boolean, selected: Boolean): Brush = when {
    focused -> Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.34f),
            Color(0x943C4E68),
            Color.White.copy(alpha = 0.18f)
        )
    )
    selected -> Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.20f),
            Color(0x75263245)
        )
    )
    else -> Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.08f),
            Color(0x4D141A24)
        )
    )
}

/**
 * TV Cinema & Liquid Glass Player HUD supporting all selectable TV player layouts:
 * - GLASS_TRIPLE_CAPSULE: Left utility capsule, center transport capsule, right controls capsule
 * - GLASS_MATRIX_CONSOLE: Left utility capsule, open transport, 2x3 glass matrix box, right capsule
 * - GLASS_SPLIT_DOCK: Left utility capsule, center glass orb transport, wide right control capsule
 * - GLASS_MINIMAL_STRIP: Centered floating frosted glass orbs separated by a dot below the seekbar
 * - CINEMA_DOCK: Minimal dock with glass bar / borderless option
 * All focused states use translucent frosted Liquid Glass (no solid white boxes).
 */
@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun TvCinemaPlayerHudOverlay(
    visible: Boolean,
    title: String,
    subtitleLabel: String?,
    isPlaying: Boolean,
    isBuffering: Boolean,
    positionMs: Long,
    durationMs: Long,
    currentSource: StreamSource,
    allSources: List<StreamSource>,
    playbackSpeed: Float,
    resizeMode: Int,
    audioGainDb: Int,
    hasPrevEpisode: Boolean,
    nextEpisode: Episode?,
    episodes: List<Episode> = emptyList(),
    currentEpisodeId: String? = null,
    fallbackBackdropUrl: String? = null,
    posterHeaders: Map<String, String> = emptyMap(),
    showGlassBar: Boolean = true,
    playerStyle: TvPlayerUiStyle = TvPlayerUiStyle.GLASS_TRIPLE_CAPSULE,
    audioTracks: List<TrackOption>,
    subtitleTracks: List<TrackOption>,
    disableSubtitles: Boolean,
    hasCustomAudioOverride: Boolean,
    activePopup: TvPlayerPopup,
    onChangePopup: (TvPlayerPopup) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onReplay10s: () -> Unit = { onSeekTo((positionMs - 10_000L).coerceAtLeast(0L)) },
    onForward10s: () -> Unit = {
        val target = if (durationMs > 0L) (positionMs + 10_000L).coerceAtMost(durationMs) else positionMs + 10_000L
        onSeekTo(target)
    },
    onPreviousEpisode: () -> Unit,
    onNextEpisode: () -> Unit,
    onSelectEpisode: (Episode) -> Unit = {},
    onSelectSource: (StreamSource) -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onSelectResizeMode: (Int) -> Unit,
    onChangeAudioGainDb: (Int) -> Unit,
    onSelectAudio: (TrackOption) -> Unit,
    onResetAudioDefault: () -> Unit,
    onSelectSubtitle: (TrackOption) -> Unit,
    onDisableSubtitles: () -> Unit,
    formatTimeFn: (Long) -> String,
    videoTracks: List<TrackOption> = emptyList(),
    hasCustomVideoOverride: Boolean = false,
    videoMaxHeightCap: Int = 0,
    onSelectVideoQuality: (TrackOption) -> Unit = {},
    onResetVideoAuto: () -> Unit = {},
    onChangeVideoQualityCap: (Int) -> Unit = {},
    uiScale: Float = 1.0f,
    showOsdClock: Boolean = true,
    showSizeBadges: Boolean = true,
    showAddonLogos: Boolean = true,
    onUserInteraction: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scale = uiScale.coerceIn(0.85f, 1.35f)
    val playPauseFocus = remember { FocusRequester() }
    val episodesFocus = remember { FocusRequester() }
    val episodeStripFirstFocus = remember { FocusRequester() }
    val overlayInitialFocus = remember { FocusRequester() }

    val showInlineEpisodes = activePopup == TvPlayerPopup.EPISODES && episodes.isNotEmpty()
    val isModalPopupOpen = activePopup != TvPlayerPopup.NONE && activePopup != TvPlayerPopup.EPISODES

    var previousPopup by remember { mutableStateOf(TvPlayerPopup.NONE) }
    var seekFocused by remember { mutableStateOf(false) }

    LaunchedEffect(visible, activePopup) {
        if (visible && activePopup == TvPlayerPopup.NONE) {
            delay(60)
            val targetFocus = if (previousPopup == TvPlayerPopup.EPISODES && episodes.isNotEmpty()) {
                episodesFocus
            } else {
                playPauseFocus
            }
            runCatching { targetFocus.requestFocus() }
        } else if (showInlineEpisodes) {
            delay(80)
            runCatching { episodeStripFirstFocus.requestFocus() }
        }
        previousPopup = activePopup
    }

    var clockNowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(visible || showInlineEpisodes) {
        if (visible || showInlineEpisodes) {
            clockNowMs = System.currentTimeMillis()
            while (true) {
                delay(15_000L)
                clockNowMs = System.currentTimeMillis()
            }
        }
    }
    val clockFormat = remember { SimpleDateFormat("h:mm a", Locale.US) }
    val clockText = remember(clockNowMs) { clockFormat.format(Date(clockNowMs)) }

    val textShadow = remember {
        Shadow(
            color = Color.Black.copy(alpha = 0.78f),
            offset = Offset(0f, 2f),
            blurRadius = 10f
        )
    }

    val currentEpisode = remember(episodes, currentEpisodeId) {
        episodes.firstOrNull { it.id == currentEpisodeId }
    }
    val previewArtUrl = currentEpisode?.posterUrl?.takeIf { it.isNotBlank() } ?: fallbackBackdropUrl

    val qualityBadgeText = remember(videoTracks, currentSource) {
        val activeLabel = videoTracks.firstOrNull { it.isSelected }?.label.orEmpty()
        val raw = activeLabel.ifBlank { currentSource.qualityLabel }.uppercase(Locale.US)
        when {
            raw.contains("2160") || raw.contains("4K") -> "4K"
            raw.contains("1440") -> "2K"
            raw.contains("1080") -> "1080P"
            raw.contains("720") -> "720P"
            raw.isNotBlank() -> raw.take(6)
            else -> "HD"
        }
    }
    val dynamicRangeBadge = remember(videoTracks, currentSource) {
        val meta = (videoTracks.firstOrNull { it.isSelected }?.subLabel.orEmpty() + " " + currentSource.qualityLabel + " " + currentSource.format.name).uppercase(Locale.US)
        when {
            meta.contains("DOLBY") || meta.contains("DV") -> "DV"
            meta.contains("HDR") || meta.contains("10BIT") -> "HDR"
            else -> currentSource.format.name.take(4)
        }
    }
    val subActiveBadge = !disableSubtitles && subtitleTracks.isNotEmpty()

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = (visible || showInlineEpisodes) && !isModalPopupOpen,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(180)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Soft top vignette for crisp Title & Clock legibility
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(145.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Black.copy(alpha = 0.74f), Color.Transparent)
                            )
                        )
                )

                // Soft bottom vignette
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(if (showInlineEpisodes) 330.dp else 255.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f))
                            )
                        )
                )

                // Subtle frosted buffering indicator
                if (isBuffering) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(tvGlassCapsuleBrush())
                            .border(1.2.dp, tvGlassCapsuleRimBrush(), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                // TOP BAR: Left Bold Title + Episode Subtitle | Right Clock + Glass Capability Pills (4K | HDR | CC)
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 36.dp, vertical = 24.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = title.uppercase(Locale.getDefault()),
                            style = TextStyle(
                                fontSize = (26f * scale.coerceAtMost(1.15f)).sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.5.sp,
                                color = Color.White,
                                shadow = textShadow
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!subtitleLabel.isNullOrBlank()) {
                            Text(
                                text = subtitleLabel,
                                style = TextStyle(
                                    fontSize = (13.5f * scale.coerceAtMost(1.15f)).sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.White.copy(alpha = 0.84f),
                                    shadow = textShadow
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(start = 24.dp, top = 2.dp)
                    ) {
                        if (showOsdClock) {
                            Text(
                                text = clockText,
                                style = TextStyle(
                                    fontSize = (17f * scale.coerceAtMost(1.15f)).sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White.copy(alpha = 0.94f),
                                    shadow = textShadow
                                )
                            )
                        }
                        if (showSizeBadges) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TvGlassStatusBadge(text = qualityBadgeText)
                                if (dynamicRangeBadge.isNotBlank()) {
                                    TvGlassStatusBadge(text = dynamicRangeBadge)
                                }
                                if (subtitleTracks.isNotEmpty()) {
                                    TvGlassStatusBadge(
                                        text = "CC",
                                        highlighted = subActiveBadge
                                    )
                                }
                            }
                        }
                    }
                }

                // BOTTOM STACK: (1) Floating Scrub Preview & Inline Episode Strip + (2) Seekbar + Selected Player Dock
                val progress = if (durationMs > 0L) {
                    (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                } else 0f

                val horizontalPad = when (playerStyle) {
                    TvPlayerUiStyle.CINEMA_DOCK -> if (showGlassBar) 28.dp else 36.dp
                    else -> 34.dp
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(
                            start = horizontalPad,
                            end = horizontalPad,
                            bottom = 22.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Floating row above scrubber: Scrub Preview Card & Inline Episode Strip
                    if (seekFocused || showInlineEpisodes) {
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(136.dp)
                        ) {
                            val totalWidthPx = with(LocalDensity.current) { maxWidth.toPx() }
                            val previewWidthDp = 178.dp
                            val previewWidthPx = with(LocalDensity.current) { previewWidthDp.toPx() }

                            if (seekFocused) {
                                val targetX = ((totalWidthPx * progress) - (previewWidthPx / 2f))
                                    .coerceIn(0f, (totalWidthPx - previewWidthPx).coerceAtLeast(0f))
                                TvScrubPreviewBubble(
                                    imageUrl = previewArtUrl,
                                    headers = posterHeaders,
                                    timestamp = formatTimeFn(positionMs),
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .offset { IntOffset(targetX.roundToInt(), 0) }
                                        .width(previewWidthDp)
                                )
                            }

                            TvInlineEpisodeStripVisibility(
                                visible = showInlineEpisodes,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .fillMaxWidth(if (seekFocused) 0.56f else 0.58f)
                            ) {
                                TvInlineEpisodeStrip(
                                    episodes = episodes,
                                    currentEpisodeId = currentEpisodeId,
                                    fallbackBackdropUrl = fallbackBackdropUrl,
                                    posterHeaders = posterHeaders,
                                    firstItemFocus = episodeStripFirstFocus,
                                    onSelectEpisode = onSelectEpisode,
                                    onDismiss = {
                                        onChangePopup(TvPlayerPopup.NONE)
                                        onUserInteraction()
                                    },
                                    onUserInteraction = onUserInteraction
                                )
                            }
                        }
                    }

                    if (playerStyle == TvPlayerUiStyle.CINEMA_DOCK) {
                        val dockModifier = if (showGlassBar) {
                            val barShape = RoundedCornerShape(22.dp)
                            Modifier
                                .fillMaxWidth()
                                .clip(barShape)
                                .background(tvGlassCapsuleBrush())
                                .border(1.dp, tvGlassCapsuleRimBrush(), barShape)
                                .padding(horizontal = 22.dp, vertical = 16.dp)
                        } else {
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        }

                        Column(
                            modifier = dockModifier,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            TvCinemaSeekbarRow(
                                positionMs = positionMs,
                                durationMs = durationMs,
                                progress = progress,
                                seekFocused = seekFocused,
                                formatTimeFn = formatTimeFn,
                                onSeekFocusedChanged = {
                                    seekFocused = it
                                    if (it) onUserInteraction()
                                },
                                onSeekTo = onSeekTo,
                                onTogglePlayPause = onTogglePlayPause,
                                onUserInteraction = onUserInteraction
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    TvCinemaDockIconButton(
                                        icon = Icons.Outlined.SkipPrevious,
                                        contentDescription = "Previous Episode",
                                        scale = scale,
                                        enabled = hasPrevEpisode,
                                        onFocused = onUserInteraction,
                                        onClick = {
                                            if (hasPrevEpisode) {
                                                onPreviousEpisode()
                                                onUserInteraction()
                                            }
                                        }
                                    )
                                    TvCinemaHeroPlayPauseButton(
                                        isPlaying = isPlaying,
                                        scale = scale,
                                        focusRequester = playPauseFocus,
                                        onFocused = onUserInteraction,
                                        onClick = {
                                            onTogglePlayPause()
                                            onUserInteraction()
                                        }
                                    )
                                    TvCinemaDockIconButton(
                                        icon = Icons.Outlined.SkipNext,
                                        contentDescription = "Next Episode",
                                        scale = scale,
                                        enabled = nextEpisode != null,
                                        onFocused = onUserInteraction,
                                        onClick = {
                                            if (nextEpisode != null) {
                                                onNextEpisode()
                                                onUserInteraction()
                                            }
                                        }
                                    )
                                    TvCinemaDockIconButton(
                                        icon = Icons.Outlined.Replay10,
                                        contentDescription = "Replay 10s",
                                        scale = scale,
                                        onFocused = onUserInteraction,
                                        onClick = {
                                            onReplay10s()
                                            onUserInteraction()
                                        }
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    TvCinemaDockIconButton(
                                        icon = Icons.Outlined.ClosedCaption,
                                        contentDescription = "Subtitles",
                                        scale = scale,
                                        active = subActiveBadge,
                                        onFocused = onUserInteraction,
                                        onClick = { onChangePopup(TvPlayerPopup.SUBTITLES) }
                                    )
                                    TvCinemaDockIconButton(
                                        icon = Icons.AutoMirrored.Rounded.VolumeUp,
                                        contentDescription = "Audio & Speed",
                                        scale = scale,
                                        onFocused = onUserInteraction,
                                        onClick = { onChangePopup(TvPlayerPopup.AUDIO) }
                                    )
                                    TvCinemaDockIconButton(
                                        icon = Icons.Outlined.HighQuality,
                                        contentDescription = "Video Quality",
                                        scale = scale,
                                        onFocused = onUserInteraction,
                                        onClick = { onChangePopup(TvPlayerPopup.VIDEO_QUALITY) }
                                    )
                                    TvCinemaDockIconButton(
                                        icon = Icons.Outlined.Dns,
                                        contentDescription = "Servers",
                                        scale = scale,
                                        onFocused = onUserInteraction,
                                        onClick = { onChangePopup(TvPlayerPopup.QUALITY) }
                                    )
                                    if (episodes.isNotEmpty()) {
                                        TvCinemaDockIconButton(
                                            icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                                            contentDescription = "Episodes",
                                            scale = scale,
                                            active = showInlineEpisodes,
                                            focusRequester = episodesFocus,
                                            onFocused = onUserInteraction,
                                            onClick = {
                                                onChangePopup(
                                                    if (showInlineEpisodes) TvPlayerPopup.NONE else TvPlayerPopup.EPISODES
                                                )
                                            }
                                        )
                                    } else {
                                        TvCinemaDockIconButton(
                                            icon = Icons.Outlined.DisplaySettings,
                                            contentDescription = "Display & Speed",
                                            scale = scale,
                                            onFocused = onUserInteraction,
                                            onClick = { onChangePopup(TvPlayerPopup.SPEED) }
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        // All 4 Liquid Glass TV Styles share the sleek floating seekbar above the dock row
                        TvCinemaSeekbarRow(
                            positionMs = positionMs,
                            durationMs = durationMs,
                            progress = progress,
                            seekFocused = seekFocused,
                            formatTimeFn = formatTimeFn,
                            onSeekFocusedChanged = {
                                seekFocused = it
                                if (it) onUserInteraction()
                            },
                            onSeekTo = onSeekTo,
                            onTogglePlayPause = onTogglePlayPause,
                            onUserInteraction = onUserInteraction
                        )

                        when (playerStyle) {
                            TvPlayerUiStyle.GLASS_TRIPLE_CAPSULE -> {
                                TvGlassTripleCapsuleDock(
                                    isPlaying = isPlaying,
                                    scale = scale,
                                    hasPrevEpisode = hasPrevEpisode,
                                    hasNextEpisode = nextEpisode != null,
                                    hasEpisodes = episodes.isNotEmpty(),
                                    episodesOpen = showInlineEpisodes,
                                    subtitlesActive = subActiveBadge,
                                    playPauseFocus = playPauseFocus,
                                    episodesFocus = episodesFocus,
                                    onTogglePlayPause = onTogglePlayPause,
                                    onReplay10s = onReplay10s,
                                    onForward10s = onForward10s,
                                    onPreviousEpisode = onPreviousEpisode,
                                    onNextEpisode = onNextEpisode,
                                    onOpenAudio = { onChangePopup(TvPlayerPopup.AUDIO) },
                                    onOpenQuality = { onChangePopup(TvPlayerPopup.VIDEO_QUALITY) },
                                    onOpenDisplay = { onChangePopup(TvPlayerPopup.SPEED) },
                                    onOpenSubtitles = { onChangePopup(TvPlayerPopup.SUBTITLES) },
                                    onOpenServers = { onChangePopup(TvPlayerPopup.QUALITY) },
                                    onToggleEpisodes = {
                                        if (episodes.isNotEmpty()) {
                                            onChangePopup(if (showInlineEpisodes) TvPlayerPopup.NONE else TvPlayerPopup.EPISODES)
                                        } else {
                                            onChangePopup(TvPlayerPopup.QUALITY)
                                        }
                                    },
                                    onUserInteraction = onUserInteraction
                                )
                            }

                            TvPlayerUiStyle.GLASS_MATRIX_CONSOLE -> {
                                TvGlassMatrixConsoleDock(
                                    isPlaying = isPlaying,
                                    scale = scale,
                                    hasPrevEpisode = hasPrevEpisode,
                                    hasNextEpisode = nextEpisode != null,
                                    hasEpisodes = episodes.isNotEmpty(),
                                    episodesOpen = showInlineEpisodes,
                                    subtitlesActive = subActiveBadge,
                                    playPauseFocus = playPauseFocus,
                                    episodesFocus = episodesFocus,
                                    onTogglePlayPause = onTogglePlayPause,
                                    onReplay10s = onReplay10s,
                                    onForward10s = onForward10s,
                                    onPreviousEpisode = onPreviousEpisode,
                                    onNextEpisode = onNextEpisode,
                                    onOpenAudio = { onChangePopup(TvPlayerPopup.AUDIO) },
                                    onOpenQuality = { onChangePopup(TvPlayerPopup.VIDEO_QUALITY) },
                                    onOpenDisplay = { onChangePopup(TvPlayerPopup.SPEED) },
                                    onOpenResize = { onChangePopup(TvPlayerPopup.RESIZE) },
                                    onOpenSubtitles = { onChangePopup(TvPlayerPopup.SUBTITLES) },
                                    onOpenServers = { onChangePopup(TvPlayerPopup.QUALITY) },
                                    onToggleEpisodes = {
                                        if (episodes.isNotEmpty()) {
                                            onChangePopup(if (showInlineEpisodes) TvPlayerPopup.NONE else TvPlayerPopup.EPISODES)
                                        } else {
                                            onChangePopup(TvPlayerPopup.QUALITY)
                                        }
                                    },
                                    onUserInteraction = onUserInteraction
                                )
                            }

                            TvPlayerUiStyle.GLASS_SPLIT_DOCK -> {
                                TvGlassSplitDock(
                                    isPlaying = isPlaying,
                                    scale = scale,
                                    hasPrevEpisode = hasPrevEpisode,
                                    hasNextEpisode = nextEpisode != null,
                                    hasEpisodes = episodes.isNotEmpty(),
                                    episodesOpen = showInlineEpisodes,
                                    subtitlesActive = subActiveBadge,
                                    playPauseFocus = playPauseFocus,
                                    episodesFocus = episodesFocus,
                                    onTogglePlayPause = onTogglePlayPause,
                                    onReplay10s = onReplay10s,
                                    onForward10s = onForward10s,
                                    onPreviousEpisode = onPreviousEpisode,
                                    onNextEpisode = onNextEpisode,
                                    onOpenAudio = { onChangePopup(TvPlayerPopup.AUDIO) },
                                    onOpenQuality = { onChangePopup(TvPlayerPopup.VIDEO_QUALITY) },
                                    onOpenDisplay = { onChangePopup(TvPlayerPopup.SPEED) },
                                    onOpenResize = { onChangePopup(TvPlayerPopup.RESIZE) },
                                    onOpenSubtitles = { onChangePopup(TvPlayerPopup.SUBTITLES) },
                                    onOpenServers = { onChangePopup(TvPlayerPopup.QUALITY) },
                                    onToggleEpisodes = {
                                        if (episodes.isNotEmpty()) {
                                            onChangePopup(if (showInlineEpisodes) TvPlayerPopup.NONE else TvPlayerPopup.EPISODES)
                                        } else {
                                            onChangePopup(TvPlayerPopup.SPEED)
                                        }
                                    },
                                    onUserInteraction = onUserInteraction
                                )
                            }

                            TvPlayerUiStyle.GLASS_MINIMAL_STRIP,
                            TvPlayerUiStyle.CLASSIC_HUD -> {
                                TvGlassFloatingOrbsDock(
                                    isPlaying = isPlaying,
                                    scale = scale,
                                    hasPrevEpisode = hasPrevEpisode,
                                    hasNextEpisode = nextEpisode != null,
                                    hasEpisodes = episodes.isNotEmpty(),
                                    episodesOpen = showInlineEpisodes,
                                    subtitlesActive = subActiveBadge,
                                    playPauseFocus = playPauseFocus,
                                    episodesFocus = episodesFocus,
                                    onTogglePlayPause = onTogglePlayPause,
                                    onReplay10s = onReplay10s,
                                    onForward10s = onForward10s,
                                    onPreviousEpisode = onPreviousEpisode,
                                    onNextEpisode = onNextEpisode,
                                    onOpenAudio = { onChangePopup(TvPlayerPopup.AUDIO) },
                                    onOpenQuality = { onChangePopup(TvPlayerPopup.VIDEO_QUALITY) },
                                    onOpenDisplay = { onChangePopup(TvPlayerPopup.SPEED) },
                                    onOpenSubtitles = { onChangePopup(TvPlayerPopup.SUBTITLES) },
                                    onOpenServers = { onChangePopup(TvPlayerPopup.QUALITY) },
                                    onToggleEpisodes = {
                                        if (episodes.isNotEmpty()) {
                                            onChangePopup(if (showInlineEpisodes) TvPlayerPopup.NONE else TvPlayerPopup.EPISODES)
                                        } else {
                                            onChangePopup(TvPlayerPopup.SPEED)
                                        }
                                    },
                                    onUserInteraction = onUserInteraction
                                )
                            }

                            TvPlayerUiStyle.CINEMA_DOCK -> Unit
                        }
                    }
                }
            }
        }

        // Full-Screen Dark Frosted Modal Overlays (Audio, Subtitles, Quality, Servers, Display/Speed)
        AnimatedVisibility(
            visible = isModalPopupOpen,
            enter = fadeIn(tween(140)),
            exit = fadeOut(tween(160)),
            modifier = Modifier.fillMaxSize()
        ) {
            TvModalFocusScope(
                modifier = Modifier.fillMaxSize(),
                initialFocus = overlayInitialFocus,
                onDismissRequest = { onChangePopup(TvPlayerPopup.NONE) },
                useDialogWindow = false
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xEB090D14))
                        .padding(horizontal = 52.dp, vertical = 38.dp)
                ) {
                    when (activePopup) {
                        TvPlayerPopup.AUDIO -> {
                            TvCinemaAudioOverlay(
                                audioTracks = audioTracks,
                                hasCustomAudioOverride = hasCustomAudioOverride,
                                audioGainDb = audioGainDb,
                                playbackSpeed = playbackSpeed,
                                scale = scale,
                                initialFocus = overlayInitialFocus,
                                onChangeAudioGainDb = {
                                    onChangeAudioGainDb(it)
                                    onUserInteraction()
                                },
                                onSelectSpeed = {
                                    onSelectSpeed(it)
                                    onUserInteraction()
                                },
                                onSelectAudio = {
                                    onSelectAudio(it)
                                    onUserInteraction()
                                },
                                onResetAudioDefault = {
                                    onResetAudioDefault()
                                    onUserInteraction()
                                },
                                onClose = { onChangePopup(TvPlayerPopup.NONE) }
                            )
                        }

                        TvPlayerPopup.SUBTITLES -> {
                            TvCinemaSubtitlesOverlay(
                                subtitleTracks = subtitleTracks,
                                disableSubtitles = disableSubtitles,
                                scale = scale,
                                initialFocus = overlayInitialFocus,
                                onDisableSubtitles = {
                                    onDisableSubtitles()
                                    onChangePopup(TvPlayerPopup.NONE)
                                },
                                onSelectSubtitle = {
                                    onSelectSubtitle(it)
                                    onChangePopup(TvPlayerPopup.NONE)
                                },
                                onClose = { onChangePopup(TvPlayerPopup.NONE) }
                            )
                        }

                        TvPlayerPopup.VIDEO_QUALITY -> {
                            TvCinemaQualityOverlay(
                                videoTracks = videoTracks,
                                hasCustomVideoOverride = hasCustomVideoOverride,
                                maxHeightCap = videoMaxHeightCap,
                                currentSource = currentSource,
                                scale = scale,
                                initialFocus = overlayInitialFocus,
                                onSelectVideoQuality = {
                                    onSelectVideoQuality(it)
                                    onUserInteraction()
                                },
                                onResetVideoAuto = {
                                    onResetVideoAuto()
                                    onUserInteraction()
                                },
                                onChangeCap = {
                                    onChangeVideoQualityCap(it)
                                    onUserInteraction()
                                },
                                onClose = { onChangePopup(TvPlayerPopup.NONE) }
                            )
                        }

                        TvPlayerPopup.QUALITY -> {
                            TvCinemaSourcesOverlay(
                                currentSource = currentSource,
                                allSources = allSources,
                                scale = scale,
                                showSizeBadges = showSizeBadges,
                                showAddonLogos = showAddonLogos,
                                initialFocus = overlayInitialFocus,
                                onSelectSource = {
                                    onSelectSource(it)
                                    onChangePopup(TvPlayerPopup.NONE)
                                },
                                onClose = { onChangePopup(TvPlayerPopup.NONE) }
                            )
                        }

                        TvPlayerPopup.RESIZE, TvPlayerPopup.SPEED, TvPlayerPopup.LANGUAGE -> {
                            TvCinemaDisplayAndSpeedOverlay(
                                resizeMode = resizeMode,
                                playbackSpeed = playbackSpeed,
                                hasPrevEpisode = hasPrevEpisode,
                                nextEpisode = nextEpisode,
                                scale = scale,
                                initialFocus = overlayInitialFocus,
                                onSelectResizeMode = {
                                    onSelectResizeMode(it)
                                    onUserInteraction()
                                },
                                onSelectSpeed = {
                                    onSelectSpeed(it)
                                    onUserInteraction()
                                },
                                onPreviousEpisode = {
                                    onPreviousEpisode()
                                    onChangePopup(TvPlayerPopup.NONE)
                                },
                                onNextEpisode = {
                                    onNextEpisode()
                                    onChangePopup(TvPlayerPopup.NONE)
                                },
                                onClose = { onChangePopup(TvPlayerPopup.NONE) }
                            )
                        }

                        TvPlayerPopup.NONE, TvPlayerPopup.EPISODES -> Unit
                    }
                }
            }
        }
    }
}

@Composable
private fun TvGlassStatusBadge(
    text: String,
    highlighted: Boolean = false
) {
    val shape = RoundedCornerShape(5.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(
                if (highlighted) Color.White.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.12f)
            )
            .border(
                width = 0.8.dp,
                color = Color.White.copy(alpha = if (highlighted) 0.55f else 0.28f),
                shape = shape
            )
            .padding(horizontal = 6.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.4.sp,
            color = Color.White.copy(alpha = 0.94f)
        )
    }
}

@Composable
private fun TvCinemaSeekbarRow(
    positionMs: Long,
    durationMs: Long,
    progress: Float,
    seekFocused: Boolean,
    formatTimeFn: (Long) -> String,
    onSeekFocusedChanged: (Boolean) -> Unit,
    onSeekTo: (Long) -> Unit,
    onTogglePlayPause: () -> Unit,
    onUserInteraction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = formatTimeFn(positionMs),
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White.copy(alpha = 0.94f)
        )

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .height(22.dp)
                .onFocusChanged { onSeekFocusedChanged(it.isFocused || it.hasFocus) }
                .tvFocusable(
                    shape = CircleShape,
                    focusedScale = 1f,
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    onClick = onTogglePlayPause
                )
                .onPreviewKeyEvent { ev ->
                    if (ev.type == KeyEventType.KeyDown && durationMs > 0L) {
                        when (ev.key) {
                            Key.DirectionLeft -> {
                                onSeekTo((positionMs - 10_000L).coerceAtLeast(0L))
                                onUserInteraction()
                                true
                            }
                            Key.DirectionRight -> {
                                onSeekTo((positionMs + 10_000L).coerceAtMost(durationMs))
                                onUserInteraction()
                                true
                            }
                            else -> false
                        }
                    } else {
                        false
                    }
                },
            contentAlignment = Alignment.CenterStart
        ) {
            val trackHeight = if (seekFocused) 6.5.dp else 4.5.dp
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(trackHeight)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.24f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(trackHeight)
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.85f),
                                    Color.White
                                )
                            )
                        )
                )
            }

            val thumbSize = if (seekFocused) 17.dp else 13.dp
            val maxOffsetPx = (
                constraints.maxWidth - with(LocalDensity.current) { thumbSize.toPx() }
            ).coerceAtLeast(0f)
            Box(
                modifier = Modifier
                    .offset { IntOffset((maxOffsetPx * progress).roundToInt(), 0) }
                    .size(thumbSize)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.96f),
                                Color(0xFFD6E0EE)
                            )
                        )
                    )
                    .border(
                        width = if (seekFocused) 2.5.dp else 1.dp,
                        color = Color.White.copy(alpha = if (seekFocused) 0.95f else 0.65f),
                        shape = CircleShape
                    )
            )
        }

        Text(
            text = formatTimeFn(durationMs),
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
            color = Color.White.copy(alpha = 0.80f)
        )
    }
}

/** Style 1: Glass Triple Capsule (Left Utility Capsule | Center Transport Capsule | Right Controls Capsule). */
@Composable
private fun TvGlassTripleCapsuleDock(
    isPlaying: Boolean,
    scale: Float,
    hasPrevEpisode: Boolean,
    hasNextEpisode: Boolean,
    hasEpisodes: Boolean,
    episodesOpen: Boolean,
    subtitlesActive: Boolean,
    playPauseFocus: FocusRequester,
    episodesFocus: FocusRequester,
    onTogglePlayPause: () -> Unit,
    onReplay10s: () -> Unit,
    onForward10s: () -> Unit,
    onPreviousEpisode: () -> Unit,
    onNextEpisode: () -> Unit,
    onOpenAudio: () -> Unit,
    onOpenQuality: () -> Unit,
    onOpenDisplay: () -> Unit,
    onOpenSubtitles: () -> Unit,
    onOpenServers: () -> Unit,
    onToggleEpisodes: () -> Unit,
    onUserInteraction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left Capsule: Replay 10s + Episodes / Servers
        TvGlassCapsuleContainer {
            TvCinemaDockIconButton(
                icon = Icons.Outlined.Replay10,
                contentDescription = "Replay 10s",
                scale = scale,
                compactInCapsule = true,
                onFocused = onUserInteraction,
                onClick = {
                    onReplay10s()
                    onUserInteraction()
                }
            )
            TvCinemaDockIconButton(
                icon = if (hasEpisodes) Icons.AutoMirrored.Rounded.PlaylistPlay else Icons.Outlined.Dns,
                contentDescription = if (hasEpisodes) "Episodes" else "Servers",
                scale = scale,
                compactInCapsule = true,
                active = episodesOpen,
                focusRequester = if (hasEpisodes) episodesFocus else null,
                onFocused = onUserInteraction,
                onClick = onToggleEpisodes
            )
        }

        // Center Transport Capsule: Prev | Rew 10s | Glass Play/Pause Sphere | Fwd 10s | Next
        TvGlassCapsuleContainer(horizontalPad = 12.dp, verticalPad = 6.dp, spacing = 8.dp) {
            TvCinemaDockIconButton(
                icon = Icons.Outlined.SkipPrevious,
                contentDescription = "Previous Episode",
                scale = scale,
                compactInCapsule = true,
                enabled = hasPrevEpisode,
                onFocused = onUserInteraction,
                onClick = { if (hasPrevEpisode) onPreviousEpisode() }
            )
            TvCinemaDockIconButton(
                icon = Icons.Outlined.Replay10,
                contentDescription = "Rewind 10s",
                scale = scale,
                compactInCapsule = true,
                onFocused = onUserInteraction,
                onClick = {
                    onReplay10s()
                    onUserInteraction()
                }
            )
            TvCinemaHeroPlayPauseButton(
                isPlaying = isPlaying,
                scale = scale * 1.04f,
                focusRequester = playPauseFocus,
                onFocused = onUserInteraction,
                onClick = {
                    onTogglePlayPause()
                    onUserInteraction()
                }
            )
            TvCinemaDockIconButton(
                icon = Icons.Outlined.Forward10,
                contentDescription = "Forward 10s",
                scale = scale,
                compactInCapsule = true,
                onFocused = onUserInteraction,
                onClick = {
                    onForward10s()
                    onUserInteraction()
                }
            )
            TvCinemaDockIconButton(
                icon = Icons.Outlined.SkipNext,
                contentDescription = "Next Episode",
                scale = scale,
                compactInCapsule = true,
                enabled = hasNextEpisode,
                onFocused = onUserInteraction,
                onClick = { if (hasNextEpisode) onNextEpisode() }
            )
        }

        // Right Capsule: Audio | Quality | Speed/Settings | Display | CC
        TvGlassCapsuleContainer {
            TvCinemaDockIconButton(
                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = "Audio",
                scale = scale,
                compactInCapsule = true,
                onFocused = onUserInteraction,
                onClick = onOpenAudio
            )
            TvCinemaDockIconButton(
                icon = Icons.Outlined.HighQuality,
                contentDescription = "Quality",
                scale = scale,
                compactInCapsule = true,
                onFocused = onUserInteraction,
                onClick = onOpenQuality
            )
            TvCinemaDockIconButton(
                icon = Icons.Outlined.Settings,
                contentDescription = "Servers & Sources",
                scale = scale,
                compactInCapsule = true,
                onFocused = onUserInteraction,
                onClick = onOpenServers
            )
            TvCinemaDockIconButton(
                icon = Icons.Outlined.DisplaySettings,
                contentDescription = "Display & Speed",
                scale = scale,
                compactInCapsule = true,
                onFocused = onUserInteraction,
                onClick = onOpenDisplay
            )
            TvCinemaDockIconButton(
                icon = Icons.Outlined.ClosedCaption,
                contentDescription = "Subtitles",
                scale = scale,
                compactInCapsule = true,
                active = subtitlesActive,
                onFocused = onUserInteraction,
                onClick = onOpenSubtitles
            )
        }
    }
}

/** Style 2: Glass Matrix Console (Left Capsule | Open Transport | 2x3 Matrix Grid Box | Right Capsule). */
@Composable
private fun TvGlassMatrixConsoleDock(
    isPlaying: Boolean,
    scale: Float,
    hasPrevEpisode: Boolean,
    hasNextEpisode: Boolean,
    hasEpisodes: Boolean,
    episodesOpen: Boolean,
    subtitlesActive: Boolean,
    playPauseFocus: FocusRequester,
    episodesFocus: FocusRequester,
    onTogglePlayPause: () -> Unit,
    onReplay10s: () -> Unit,
    onForward10s: () -> Unit,
    onPreviousEpisode: () -> Unit,
    onNextEpisode: () -> Unit,
    onOpenAudio: () -> Unit,
    onOpenQuality: () -> Unit,
    onOpenDisplay: () -> Unit,
    onOpenResize: () -> Unit,
    onOpenSubtitles: () -> Unit,
    onOpenServers: () -> Unit,
    onToggleEpisodes: () -> Unit,
    onUserInteraction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left Capsule: Replay | Speed | Episodes
        TvGlassCapsuleContainer {
            TvCinemaDockIconButton(
                icon = Icons.Outlined.Replay10,
                contentDescription = "Replay 10s",
                scale = scale,
                compactInCapsule = true,
                onFocused = onUserInteraction,
                onClick = {
                    onReplay10s()
                    onUserInteraction()
                }
            )
            TvCinemaDockIconButton(
                icon = Icons.Outlined.Speed,
                contentDescription = "Playback Speed",
                scale = scale,
                compactInCapsule = true,
                onFocused = onUserInteraction,
                onClick = onOpenDisplay
            )
            TvCinemaDockIconButton(
                icon = if (hasEpisodes) Icons.AutoMirrored.Rounded.PlaylistPlay else Icons.Outlined.ViewList,
                contentDescription = "Episodes",
                scale = scale,
                compactInCapsule = true,
                active = episodesOpen,
                focusRequester = if (hasEpisodes) episodesFocus else null,
                onFocused = onUserInteraction,
                onClick = onToggleEpisodes
            )
        }

        // Open Transport Controls + Glass Play/Pause Sphere
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TvCinemaDockIconButton(
                icon = Icons.Outlined.SkipPrevious,
                contentDescription = "Previous Episode",
                scale = scale,
                compactInCapsule = true,
                enabled = hasPrevEpisode,
                onFocused = onUserInteraction,
                onClick = { if (hasPrevEpisode) onPreviousEpisode() }
            )
            TvCinemaDockIconButton(
                icon = Icons.Outlined.Replay10,
                contentDescription = "Rewind 10s",
                scale = scale,
                compactInCapsule = true,
                onFocused = onUserInteraction,
                onClick = {
                    onReplay10s()
                    onUserInteraction()
                }
            )
            TvCinemaHeroPlayPauseButton(
                isPlaying = isPlaying,
                scale = scale * 1.08f,
                focusRequester = playPauseFocus,
                onFocused = onUserInteraction,
                onClick = {
                    onTogglePlayPause()
                    onUserInteraction()
                }
            )
            TvCinemaDockIconButton(
                icon = Icons.Outlined.Forward10,
                contentDescription = "Forward 10s",
                scale = scale,
                compactInCapsule = true,
                onFocused = onUserInteraction,
                onClick = {
                    onForward10s()
                    onUserInteraction()
                }
            )
            TvCinemaDockIconButton(
                icon = Icons.Outlined.SkipNext,
                contentDescription = "Next Episode",
                scale = scale,
                compactInCapsule = true,
                enabled = hasNextEpisode,
                onFocused = onUserInteraction,
                onClick = { if (hasNextEpisode) onNextEpisode() }
            )
        }

        // 2x3 Frosted Glass Matrix Box
        val matrixShape = RoundedCornerShape(16.dp)
        Column(
            modifier = Modifier
                .clip(matrixShape)
                .background(tvGlassCapsuleBrush())
                .border(1.1.dp, tvGlassCapsuleRimBrush(), matrixShape)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TvMatrixTileButton(
                    icon = Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = "Volume & Audio",
                    scale = scale,
                    onFocused = onUserInteraction,
                    onClick = onOpenAudio
                )
                TvMatrixTileButton(
                    icon = Icons.Outlined.HighQuality,
                    contentDescription = "Video Quality",
                    scale = scale,
                    onFocused = onUserInteraction,
                    onClick = onOpenQuality
                )
                TvMatrixTileButton(
                    icon = Icons.Outlined.Headphones,
                    contentDescription = "Audio Tracks",
                    scale = scale,
                    onFocused = onUserInteraction,
                    onClick = onOpenAudio
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TvMatrixTileButton(
                    icon = Icons.Outlined.Speed,
                    contentDescription = "Playback Speed",
                    scale = scale,
                    onFocused = onUserInteraction,
                    onClick = onOpenDisplay
                )
                TvMatrixTileButton(
                    icon = Icons.Outlined.AspectRatio,
                    contentDescription = "Aspect Ratio",
                    scale = scale,
                    onFocused = onUserInteraction,
                    onClick = onOpenResize
                )
                TvMatrixTileButton(
                    icon = Icons.Outlined.GraphicEq,
                    contentDescription = "Audio Boost",
                    scale = scale,
                    onFocused = onUserInteraction,
                    onClick = onOpenAudio
                )
            }
        }

        // Right Capsule: CC | Servers | Settings | Cast/Display
        TvGlassCapsuleContainer {
            TvCinemaDockIconButton(
                icon = Icons.Outlined.ClosedCaption,
                contentDescription = "Subtitles",
                scale = scale,
                compactInCapsule = true,
                active = subtitlesActive,
                onFocused = onUserInteraction,
                onClick = onOpenSubtitles
            )
            TvCinemaDockIconButton(
                icon = Icons.Outlined.Dns,
                contentDescription = "Servers",
                scale = scale,
                compactInCapsule = true,
                onFocused = onUserInteraction,
                onClick = onOpenServers
            )
            TvCinemaDockIconButton(
                icon = Icons.Outlined.Settings,
                contentDescription = "Display Settings",
                scale = scale,
                compactInCapsule = true,
                onFocused = onUserInteraction,
                onClick = onOpenDisplay
            )
            TvCinemaDockIconButton(
                icon = Icons.Outlined.Cast,
                contentDescription = "Stream Sources",
                scale = scale,
                compactInCapsule = true,
                onFocused = onUserInteraction,
                onClick = onOpenServers
            )
        }
    }
}

/** Style 3: Glass Split Dock (Left Compact Capsule | Center Transport | Long Right Frosted Capsule). */
@Composable
private fun TvGlassSplitDock(
    isPlaying: Boolean,
    scale: Float,
    hasPrevEpisode: Boolean,
    hasNextEpisode: Boolean,
    hasEpisodes: Boolean,
    episodesOpen: Boolean,
    subtitlesActive: Boolean,
    playPauseFocus: FocusRequester,
    episodesFocus: FocusRequester,
    onTogglePlayPause: () -> Unit,
    onReplay10s: () -> Unit,
    onForward10s: () -> Unit,
    onPreviousEpisode: () -> Unit,
    onNextEpisode: () -> Unit,
    onOpenAudio: () -> Unit,
    onOpenQuality: () -> Unit,
    onOpenDisplay: () -> Unit,
    onOpenResize: () -> Unit,
    onOpenSubtitles: () -> Unit,
    onOpenServers: () -> Unit,
    onToggleEpisodes: () -> Unit,
    onUserInteraction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left Compact Capsule
        TvGlassCapsuleContainer {
            TvCinemaDockIconButton(
                icon = Icons.Outlined.Speed,
                contentDescription = "Speed",
                scale = scale,
                compactInCapsule = true,
                onFocused = onUserInteraction,
                onClick = onOpenDisplay
            )
            TvCinemaDockIconButton(
                icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                contentDescription = "Episodes",
                scale = scale,
                compactInCapsule = true,
                active = episodesOpen,
                focusRequester = if (hasEpisodes) episodesFocus else null,
                onFocused = onUserInteraction,
                onClick = onToggleEpisodes
            )
        }

        // Center Transport Capsule
        TvGlassCapsuleContainer(horizontalPad = 10.dp, verticalPad = 5.dp, spacing = 6.dp) {
            TvCinemaDockIconButton(
                icon = Icons.Outlined.SkipPrevious,
                contentDescription = "Previous Episode",
                scale = scale,
                compactInCapsule = true,
                enabled = hasPrevEpisode,
                onFocused = onUserInteraction,
                onClick = { if (hasPrevEpisode) onPreviousEpisode() }
            )
            TvCinemaDockIconButton(
                icon = Icons.Outlined.Replay10,
                contentDescription = "Rewind 10s",
                scale = scale,
                compactInCapsule = true,
                onFocused = onUserInteraction,
                onClick = {
                    onReplay10s()
                    onUserInteraction()
                }
            )
            TvCinemaHeroPlayPauseButton(
                isPlaying = isPlaying,
                scale = scale * 1.02f,
                focusRequester = playPauseFocus,
                onFocused = onUserInteraction,
                onClick = {
                    onTogglePlayPause()
                    onUserInteraction()
                }
            )
            TvCinemaDockIconButton(
                icon = Icons.Outlined.Forward10,
                contentDescription = "Forward 10s",
                scale = scale,
                compactInCapsule = true,
                onFocused = onUserInteraction,
                onClick = {
                    onForward10s()
                    onUserInteraction()
                }
            )
            TvCinemaDockIconButton(
                icon = Icons.Outlined.SkipNext,
                contentDescription = "Next Episode",
                scale = scale,
                compactInCapsule = true,
                enabled = hasNextEpisode,
                onFocused = onUserInteraction,
                onClick = { if (hasNextEpisode) onNextEpisode() }
            )
        }

        // Wide Right Capsule with complete quick controls
        TvGlassCapsuleContainer(horizontalPad = 10.dp, verticalPad = 6.dp, spacing = 4.dp) {
            TvCinemaDockIconButton(
                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = "Volume & Audio",
                scale = scale,
                compactInCapsule = true,
                onFocused = onUserInteraction,
                onClick = onOpenAudio
            )
            TvCinemaDockIconButton(
                icon = Icons.Outlined.Dns,
                contentDescription = "Servers",
                scale = scale,
                compactInCapsule = true,
                onFocused = onUserInteraction,
                onClick = onOpenServers
            )
            TvCinemaDockIconButton(
                icon = Icons.Outlined.Headphones,
                contentDescription = "Audio Tracks",
                scale = scale,
                compactInCapsule = true,
                onFocused = onUserInteraction,
                onClick = onOpenAudio
            )
            TvCinemaDockIconButton(
                icon = Icons.Outlined.GraphicEq,
                contentDescription = "Audio Gain",
                scale = scale,
                compactInCapsule = true,
                onFocused = onUserInteraction,
                onClick = onOpenAudio
            )
            TvCinemaDockIconButton(
                icon = Icons.Outlined.ClosedCaption,
                contentDescription = "Subtitles",
                scale = scale,
                compactInCapsule = true,
                active = subtitlesActive,
                onFocused = onUserInteraction,
                onClick = onOpenSubtitles
            )
            TvCinemaDockIconButton(
                icon = Icons.Outlined.HighQuality,
                contentDescription = "Video Quality",
                scale = scale,
                compactInCapsule = true,
                onFocused = onUserInteraction,
                onClick = onOpenQuality
            )
            TvCinemaDockIconButton(
                icon = Icons.Outlined.Settings,
                contentDescription = "Playback Options",
                scale = scale,
                compactInCapsule = true,
                onFocused = onUserInteraction,
                onClick = onOpenDisplay
            )
            TvCinemaDockIconButton(
                icon = Icons.Outlined.AspectRatio,
                contentDescription = "Aspect Ratio",
                scale = scale,
                compactInCapsule = true,
                onFocused = onUserInteraction,
                onClick = onOpenResize
            )
        }
    }
}

/** Style 4: Glass Floating Orbs (Centered row of frosted glass circles separated by a subtle dot). */
@Composable
private fun TvGlassFloatingOrbsDock(
    isPlaying: Boolean,
    scale: Float,
    hasPrevEpisode: Boolean,
    hasNextEpisode: Boolean,
    hasEpisodes: Boolean,
    episodesOpen: Boolean,
    subtitlesActive: Boolean,
    playPauseFocus: FocusRequester,
    episodesFocus: FocusRequester,
    onTogglePlayPause: () -> Unit,
    onReplay10s: () -> Unit,
    onForward10s: () -> Unit,
    onPreviousEpisode: () -> Unit,
    onNextEpisode: () -> Unit,
    onOpenAudio: () -> Unit,
    onOpenQuality: () -> Unit,
    onOpenDisplay: () -> Unit,
    onOpenSubtitles: () -> Unit,
    onOpenServers: () -> Unit,
    onToggleEpisodes: () -> Unit,
    onUserInteraction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TvCinemaDockIconButton(
                icon = Icons.Outlined.SkipPrevious,
                contentDescription = "Previous Episode",
                scale = scale,
                enabled = hasPrevEpisode,
                onFocused = onUserInteraction,
                onClick = { if (hasPrevEpisode) onPreviousEpisode() }
            )
            TvCinemaDockIconButton(
                icon = Icons.Outlined.Replay10,
                contentDescription = "Rewind 10s",
                scale = scale,
                onFocused = onUserInteraction,
                onClick = {
                    onReplay10s()
                    onUserInteraction()
                }
            )
            TvCinemaHeroPlayPauseButton(
                isPlaying = isPlaying,
                scale = scale * 1.08f,
                focusRequester = playPauseFocus,
                onFocused = onUserInteraction,
                onClick = {
                    onTogglePlayPause()
                    onUserInteraction()
                }
            )
            TvCinemaDockIconButton(
                icon = Icons.Outlined.Forward10,
                contentDescription = "Forward 10s",
                scale = scale,
                onFocused = onUserInteraction,
                onClick = {
                    onForward10s()
                    onUserInteraction()
                }
            )
            TvCinemaDockIconButton(
                icon = Icons.Outlined.SkipNext,
                contentDescription = "Next Episode",
                scale = scale,
                enabled = hasNextEpisode,
                onFocused = onUserInteraction,
                onClick = { if (hasNextEpisode) onNextEpisode() }
            )

            Box(
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .size(4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.55f))
            )

            TvCinemaDockIconButton(
                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = "Audio",
                scale = scale,
                onFocused = onUserInteraction,
                onClick = onOpenAudio
            )
            TvCinemaDockIconButton(
                icon = Icons.Outlined.ClosedCaption,
                contentDescription = "Subtitles",
                scale = scale,
                active = subtitlesActive,
                onFocused = onUserInteraction,
                onClick = onOpenSubtitles
            )
            TvCinemaDockIconButton(
                icon = if (hasEpisodes) Icons.AutoMirrored.Rounded.PlaylistPlay else Icons.Outlined.HighQuality,
                contentDescription = if (hasEpisodes) "Episodes" else "Video Quality",
                scale = scale,
                active = episodesOpen,
                focusRequester = if (hasEpisodes) episodesFocus else null,
                onFocused = onUserInteraction,
                onClick = if (hasEpisodes) onToggleEpisodes else onOpenQuality
            )
            TvCinemaDockIconButton(
                icon = Icons.Outlined.Settings,
                contentDescription = "Display & Speed",
                scale = scale,
                onFocused = onUserInteraction,
                onClick = onOpenDisplay
            )
            TvCinemaDockIconButton(
                icon = Icons.Outlined.Info,
                contentDescription = "Servers & Info",
                scale = scale,
                onFocused = onUserInteraction,
                onClick = onOpenServers
            )
            TvCinemaDockIconButton(
                icon = Icons.Outlined.DisplaySettings,
                contentDescription = "Video Quality",
                scale = scale,
                onFocused = onUserInteraction,
                onClick = onOpenQuality
            )
        }
    }
}

@Composable
private fun TvGlassCapsuleContainer(
    horizontalPad: Dp = 10.dp,
    verticalPad: Dp = 6.dp,
    spacing: Dp = 6.dp,
    content: @Composable () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(tvGlassCapsuleBrush())
            .border(1.1.dp, tvGlassCapsuleRimBrush(), CircleShape)
            .padding(horizontal = horizontalPad, vertical = verticalPad),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing)
    ) {
        content()
    }
}

@Composable
private fun TvMatrixTileButton(
    icon: ImageVector,
    contentDescription: String,
    scale: Float = 1.0f,
    onFocused: () -> Unit,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = Modifier
            .width((36f * scale.coerceAtMost(1.10f)).dp)
            .height((30f * scale.coerceAtMost(1.10f)).dp)
            .onFocusChanged {
                focused = it.isFocused || it.hasFocus
                if (focused) onFocused()
            }
            .tvFocusable(
                shape = shape,
                focusedScale = 1.08f,
                focusedBorderColor = Color.White.copy(alpha = 0.96f),
                unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
                focusedBorderWidth = 1.8.dp,
                unfocusedBorderWidth = 0.8.dp,
                focusedBackground = Color.Transparent,
                unfocusedBackground = Color.Transparent,
                onClick = onClick
            )
            .background(
                if (focused) {
                    tvGlassOrbBrush(focused = true, active = false, enabled = true)
                } else {
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.10f), Color(0x40161D28))
                    )
                },
                shape
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size((17f * scale.coerceAtMost(1.10f)).dp)
        )
    }
}

@Composable
private fun TvScrubPreviewBubble(
    imageUrl: String?,
    headers: Map<String, String>,
    timestamp: String,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(tvGlassCapsuleBrush())
                .border(1.2.dp, tvGlassCapsuleRimBrush(), shape)
                .padding(5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(86.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF0E131B)),
                contentAlignment = Alignment.Center
            ) {
                val req = rememberKestrelTvImageRequest(
                    url = imageUrl,
                    headers = headers,
                    width = 360,
                    height = 202,
                    fastScroll = false
                )
                if (req != null) {
                    AsyncImage(
                        model = req,
                        contentDescription = "Scrub preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            Text(
                text = timestamp,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
        }
        Canvas(modifier = Modifier.size(width = 14.dp, height = 7.dp)) {
            val path = Path().apply {
                moveTo(0f, 0f)
                lineTo(size.width, 0f)
                lineTo(size.width / 2f, size.height)
                close()
            }
            drawPath(path = path, color = Color(0x9E171E29))
            drawPath(
                path = path,
                color = Color.White.copy(alpha = 0.36f),
                style = Stroke(width = 1.dp.toPx())
            )
        }
    }
}

@Composable
internal fun TvInlineEpisodeStrip(
    episodes: List<Episode>,
    currentEpisodeId: String?,
    fallbackBackdropUrl: String?,
    posterHeaders: Map<String, String>,
    firstItemFocus: FocusRequester,
    onSelectEpisode: (Episode) -> Unit,
    onDismiss: () -> Unit,
    onUserInteraction: () -> Unit
) {
    val listState = rememberLazyListState()
    val activeIdx = remember(episodes, currentEpisodeId) {
        episodes.indexOfFirst { it.id == currentEpisodeId }.coerceAtLeast(0)
    }
    LaunchedEffect(activeIdx) {
        if (activeIdx > 0) {
            listState.scrollToItem(activeIdx)
        }
    }

    LazyRow(
        state = listState,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(horizontal = 4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .onPreviewKeyEvent { ev ->
                if (ev.type == KeyEventType.KeyDown &&
                    (ev.key == Key.Back || ev.key == Key.Escape)
                ) {
                    onDismiss()
                    true
                } else {
                    false
                }
            }
    ) {
        itemsIndexed(episodes, key = { idx, ep -> "${ep.id}_$idx" }) { idx, ep ->
            val isCurrent = ep.id == currentEpisodeId
            var focused by remember { mutableStateOf(false) }
            val epCode = if (ep.season != null && ep.episodeNumber != null) {
                String.format(Locale.US, "S%02d E%02d", ep.season, ep.episodeNumber)
            } else if (ep.episodeNumber != null) {
                String.format(Locale.US, "E%02d", ep.episodeNumber)
            } else {
                "EP ${idx + 1}"
            }
            val thumbUrl = ep.posterUrl?.takeIf { it.isNotBlank() } ?: fallbackBackdropUrl
            val cardShape = RoundedCornerShape(14.dp)

            Box(
                modifier = Modifier
                    .width(196.dp)
                    .height(108.dp)
                    .onFocusChanged {
                        focused = it.isFocused || it.hasFocus
                        if (focused) onUserInteraction()
                    }
                    .tvFocusable(
                        shape = cardShape,
                        focusedScale = 1.04f,
                        focusedBorderColor = Color.White,
                        unfocusedBorderColor = if (isCurrent) {
                            Color.White.copy(alpha = 0.72f)
                        } else {
                            Color.White.copy(alpha = 0.22f)
                        },
                        focusedBorderWidth = 2.dp,
                        unfocusedBorderWidth = if (isCurrent) 1.5.dp else 1.dp,
                        focusedBackground = Color(0xFF141922),
                        unfocusedBackground = Color(0xFF10141C),
                        focusRequester = if (idx == activeIdx) firstItemFocus else null,
                        onClick = { onSelectEpisode(ep) }
                    )
            ) {
                val req = rememberKestrelTvImageRequest(
                    url = thumbUrl,
                    headers = posterHeaders,
                    width = 384,
                    height = 216,
                    fastScroll = false
                )
                if (req != null) {
                    AsyncImage(
                        model = req,
                        contentDescription = ep.name,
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
                                    0.42f to Color.Black.copy(alpha = 0.16f),
                                    1.0f to Color.Black.copy(alpha = 0.88f)
                                )
                            )
                        )
                )

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Text(
                            text = epCode,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White.copy(alpha = 0.78f),
                            maxLines = 1
                        )
                        Text(
                            text = ep.name.ifBlank { epCode },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (isCurrent) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 6.dp, bottom = 2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(2.5.dp)
                                    .height(9.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                            )
                            Box(
                                modifier = Modifier
                                    .width(2.5.dp)
                                    .height(13.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                            )
                            Box(
                                modifier = Modifier
                                    .width(2.5.dp)
                                    .height(7.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.85f))
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Translucent Liquid Glass Play/Pause Sphere (matches 7/18 - 12/18):
 * Frosted glass fill with white rim & crisp white icon (never an opaque white box).
 */
@Composable
private fun TvCinemaHeroPlayPauseButton(
    isPlaying: Boolean,
    scale: Float = 1.0f,
    focusRequester: FocusRequester,
    onFocused: () -> Unit,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val size = (48f * scale.coerceAtMost(1.15f)).dp
    Box(
        modifier = Modifier
            .size(size)
            .onFocusChanged {
                focused = it.isFocused || it.hasFocus
                if (focused) onFocused()
            }
            .tvFocusable(
                shape = CircleShape,
                focusedScale = 1.10f,
                focusedBorderColor = Color.White,
                unfocusedBorderColor = Color.White.copy(alpha = 0.80f),
                focusedBorderWidth = 2.4.dp,
                unfocusedBorderWidth = 1.6.dp,
                focusedBackground = Color.Transparent,
                unfocusedBackground = Color.Transparent,
                focusRequester = focusRequester,
                onClick = onClick
            )
            .background(tvGlassHeroSphereBrush(focused), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
            contentDescription = if (isPlaying) "Pause" else "Play",
            tint = Color.White,
            modifier = Modifier.size((24f * scale.coerceAtMost(1.15f)).dp)
        )
    }
}

@Composable
private fun TvCinemaDockIconButton(
    icon: ImageVector,
    contentDescription: String,
    scale: Float = 1.0f,
    compactInCapsule: Boolean = false,
    enabled: Boolean = true,
    active: Boolean = false,
    focusRequester: FocusRequester? = null,
    onFocused: () -> Unit,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val base = if (compactInCapsule) 36f else 42f
    val btnSize = (base * scale.coerceAtMost(1.12f)).dp
    val iconSize = (if (compactInCapsule) 18.5f else 20f) * scale.coerceAtMost(1.12f)
    Box(
        modifier = Modifier
            .size(btnSize)
            .onFocusChanged {
                focused = it.isFocused || it.hasFocus
                if (focused) onFocused()
            }
            .tvFocusable(
                shape = CircleShape,
                focusedScale = 1.10f,
                focusedBorderColor = Color.White,
                unfocusedBorderColor = when {
                    active -> Color.White.copy(alpha = 0.72f)
                    compactInCapsule -> Color.White.copy(alpha = 0.16f)
                    enabled -> Color.White.copy(alpha = 0.34f)
                    else -> Color.White.copy(alpha = 0.12f)
                },
                focusedBorderWidth = 2.dp,
                unfocusedBorderWidth = if (compactInCapsule && !active) 0.8.dp else 1.dp,
                focusedBackground = Color.Transparent,
                unfocusedBackground = Color.Transparent,
                focusRequester = focusRequester,
                onClick = onClick
            )
            .background(tvGlassOrbBrush(focused, active, enabled), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) Color.White else Color.White.copy(alpha = 0.38f),
            modifier = Modifier.size(iconSize.dp)
        )
    }
}

@Composable
private fun TvCinemaAudioOverlay(
    audioTracks: List<TrackOption>,
    hasCustomAudioOverride: Boolean,
    audioGainDb: Int,
    playbackSpeed: Float,
    scale: Float = 1.0f,
    initialFocus: FocusRequester,
    onChangeAudioGainDb: (Int) -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onSelectAudio: (TrackOption) -> Unit,
    onResetAudioDefault: () -> Unit,
    onClose: () -> Unit
) {
    val speedSteps = remember { listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f) }
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(20.dp * scale.coerceAtMost(1.25f))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Audio",
                fontSize = (24f * scale).sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            TvCinemaBackPill(scale = scale, onClick = onClose)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(36.dp * scale.coerceAtMost(1.25f))
        ) {
            LazyColumn(
                modifier = Modifier
                    .weight(0.54f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(10.dp * scale),
                contentPadding = PaddingValues(bottom = 16.dp * scale)
            ) {
                item(key = "cinema_audio_default") {
                    TvCinemaTrackCard(
                        title = "Auto (Original Audio)",
                        subtitle = "Default stream audio track",
                        selected = !hasCustomAudioOverride,
                        scale = scale,
                        focusRequester = initialFocus,
                        onClick = onResetAudioDefault
                    )
                }
                itemsIndexed(audioTracks, key = { idx, t -> "aud_${t.id}_$idx" }) { _, track ->
                    val meta = listOfNotNull(
                        track.subLabel?.takeIf { it.isNotBlank() },
                        track.channelTag?.takeIf { it.isNotBlank() }
                    ).joinToString(" | ")
                    TvCinemaTrackCard(
                        title = track.label,
                        subtitle = meta.ifBlank { "Audio Stream" },
                        selected = hasCustomAudioOverride && track.isSelected,
                        scale = scale,
                        onClick = { onSelectAudio(track) }
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(0.46f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(20.dp * scale)
            ) {
                TvCinemaStepperBlock(
                    label = "Amplification (PCM)",
                    valueText = "$audioGainDb dB",
                    helperText = "Range: 0 dB to 10 dB",
                    scale = scale,
                    onDecrement = { onChangeAudioGainDb((audioGainDb - 1).coerceIn(0, 10)) },
                    onIncrement = { onChangeAudioGainDb((audioGainDb + 1).coerceIn(0, 10)) }
                )

                val currentIdx = speedSteps.indexOfFirst { kotlin.math.abs(it - playbackSpeed) < 0.05f }
                    .let { if (it < 0) 2 else it }
                TvCinemaStepperBlock(
                    label = "Playback Speed",
                    valueText = String.format(Locale.US, "%.2fx", playbackSpeed),
                    helperText = "Range: 0.50x to 2.00x",
                    scale = scale,
                    onDecrement = {
                        val prev = speedSteps[(currentIdx - 1).coerceAtLeast(0)]
                        onSelectSpeed(prev)
                    },
                    onIncrement = {
                        val next = speedSteps[(currentIdx + 1).coerceAtMost(speedSteps.lastIndex)]
                        onSelectSpeed(next)
                    }
                )

                var resetFocused by remember { mutableStateOf(false) }
                val resetShape = RoundedCornerShape(12.dp * scale)
                Row(
                    modifier = Modifier
                        .onFocusChanged { resetFocused = it.isFocused || it.hasFocus }
                        .tvFocusable(
                            shape = resetShape,
                            focusedScale = 1.03f,
                            focusedBorderColor = Color.White,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.22f),
                            focusedBackground = Color.Transparent,
                            unfocusedBackground = Color.Transparent,
                            onClick = onResetAudioDefault
                        )
                        .background(tvGlassRowBrush(resetFocused, selected = false), resetShape)
                        .padding(horizontal = 18.dp * scale, vertical = 12.dp * scale),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp * scale)
                ) {
                    Text(
                        text = "Reset Audio Defaults",
                        fontSize = (13f * scale).sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun TvCinemaQualityOverlay(
    videoTracks: List<TrackOption>,
    hasCustomVideoOverride: Boolean,
    maxHeightCap: Int,
    currentSource: StreamSource,
    scale: Float = 1.0f,
    initialFocus: FocusRequester,
    onSelectVideoQuality: (TrackOption) -> Unit,
    onResetVideoAuto: () -> Unit,
    onChangeCap: (Int) -> Unit,
    onClose: () -> Unit
) {
    val capSteps = remember { listOf(0, 360, 480, 720, 1080, 1440, 2160) }
    val capIdx = capSteps.indexOf(maxHeightCap).let { idx ->
        if (idx >= 0) {
            idx
        } else {
            capSteps.indexOfFirst { it >= maxHeightCap }.let { near -> if (near < 0) capSteps.lastIndex else near }
        }
    }
    val capLabel = if (capSteps[capIdx] == 0) "Auto" else "${capSteps[capIdx]}p"
    val playingTrack = videoTracks.firstOrNull { it.isSelected }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(20.dp * scale.coerceAtMost(1.25f))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Quality",
                fontSize = (24f * scale).sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            TvCinemaBackPill(scale = scale, onClick = onClose)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(36.dp * scale.coerceAtMost(1.25f))
        ) {
            LazyColumn(
                modifier = Modifier
                    .weight(0.54f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(10.dp * scale),
                contentPadding = PaddingValues(bottom = 16.dp * scale)
            ) {
                item(key = "cinema_quality_auto") {
                    TvCinemaTrackCard(
                        title = "Auto (Adaptive)",
                        subtitle = if (maxHeightCap > 0) "Best quality up to ${maxHeightCap}p" else "Best quality for your connection",
                        selected = !hasCustomVideoOverride,
                        scale = scale,
                        focusRequester = if (!hasCustomVideoOverride || videoTracks.none { it.isSelected }) initialFocus else null,
                        onClick = onResetVideoAuto
                    )
                }
                itemsIndexed(videoTracks, key = { idx, t -> "vid_${t.id}_$idx" }) { _, track ->
                    val selectedManually = hasCustomVideoOverride && track.isSelected
                    TvCinemaTrackCard(
                        title = track.label,
                        subtitle = track.subLabel ?: "Video Stream",
                        selected = selectedManually,
                        scale = scale,
                        focusRequester = if (selectedManually) initialFocus else null,
                        onClick = { onSelectVideoQuality(track) }
                    )
                }
                if (videoTracks.size <= 1) {
                    item(key = "cinema_quality_hint") {
                        Text(
                            text = "This stream offers a single quality. Use Servers to pick another source.",
                            fontSize = (12f * scale).sp,
                            color = Color.White.copy(alpha = 0.56f),
                            modifier = Modifier.padding(horizontal = 18.dp * scale, vertical = 6.dp * scale)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(0.46f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(20.dp * scale)
            ) {
                TvCinemaStepperBlock(
                    label = "Max Quality",
                    valueText = capLabel,
                    helperText = "Limits adaptive streaming (Auto to 2160p)",
                    scale = scale,
                    onDecrement = { onChangeCap(capSteps[(capIdx - 1).coerceAtLeast(0)]) },
                    onIncrement = { onChangeCap(capSteps[(capIdx + 1).coerceAtMost(capSteps.lastIndex)]) }
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp * scale)) {
                    Text(
                        text = "Now Playing",
                        fontSize = (14f * scale).sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.90f)
                    )
                    Text(
                        text = playingTrack?.label ?: currentSource.qualityLabel.ifBlank { "Unknown" },
                        fontSize = (16f * scale).sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    val nowMeta = playingTrack?.subLabel
                        ?: currentSource.extractorName.ifBlank { currentSource.providerName }
                    if (nowMeta.isNotBlank()) {
                        Text(
                            text = nowMeta,
                            fontSize = (11f * scale).sp,
                            color = Color.White.copy(alpha = 0.56f)
                        )
                    }
                }

                var resetFocused by remember { mutableStateOf(false) }
                val resetShape = RoundedCornerShape(12.dp * scale)
                Row(
                    modifier = Modifier
                        .onFocusChanged { resetFocused = it.isFocused || it.hasFocus }
                        .tvFocusable(
                            shape = resetShape,
                            focusedScale = 1.03f,
                            focusedBorderColor = Color.White,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.22f),
                            focusedBackground = Color.Transparent,
                            unfocusedBackground = Color.Transparent,
                            onClick = onResetVideoAuto
                        )
                        .background(tvGlassRowBrush(resetFocused, selected = false), resetShape)
                        .padding(horizontal = 18.dp * scale, vertical = 12.dp * scale),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp * scale)
                ) {
                    Text(
                        text = "Reset Quality to Auto",
                        fontSize = (13f * scale).sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun TvCinemaStepperBlock(
    label: String,
    valueText: String,
    helperText: String,
    scale: Float = 1.0f,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp * scale)) {
        Text(
            text = label,
            fontSize = (14f * scale).sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White.copy(alpha = 0.90f)
        )
        Text(
            text = valueText,
            fontSize = (16f * scale).sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp * scale),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TvCinemaCircleStepButton(
                icon = Icons.Outlined.Remove,
                contentDescription = "Decrease",
                scale = scale,
                onClick = onDecrement
            )
            TvCinemaCircleStepButton(
                icon = Icons.Outlined.Add,
                contentDescription = "Increase",
                scale = scale,
                onClick = onIncrement
            )
        }
        Text(
            text = helperText,
            fontSize = (11f * scale).sp,
            color = Color.White.copy(alpha = 0.56f)
        )
    }
}

@Composable
private fun TvCinemaCircleStepButton(
    icon: ImageVector,
    contentDescription: String,
    scale: Float = 1.0f,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .width(46.dp * scale)
            .height(32.dp * scale)
            .onFocusChanged { focused = it.isFocused || it.hasFocus }
            .tvFocusable(
                shape = CircleShape,
                focusedScale = 1.08f,
                focusedBorderColor = Color.White,
                unfocusedBorderColor = Color.White.copy(alpha = 0.24f),
                focusedBackground = Color.Transparent,
                unfocusedBackground = Color.Transparent,
                onClick = onClick
            )
            .background(tvGlassOrbBrush(focused, active = false, enabled = true), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(16.dp * scale)
        )
    }
}

@Composable
private fun TvCinemaTrackCard(
    title: String,
    subtitle: String?,
    selected: Boolean,
    scale: Float = 1.0f,
    focusRequester: FocusRequester? = null,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(14.dp * scale)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { focused = it.isFocused || it.hasFocus }
            .tvFocusable(
                shape = shape,
                focusedScale = 1.015f,
                focusedBorderColor = Color.White,
                unfocusedBorderColor = if (selected) Color.White.copy(alpha = 0.42f) else Color.White.copy(alpha = 0.10f),
                focusedBackground = Color.Transparent,
                unfocusedBackground = Color.Transparent,
                focusRequester = focusRequester,
                onClick = onClick
            )
            .background(tvGlassRowBrush(focused, selected), shape)
            .padding(horizontal = 18.dp * scale, vertical = 14.dp * scale),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp * scale)
        ) {
            Text(
                text = title,
                fontSize = (15f * scale).sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    fontSize = (12f * scale).sp,
                    color = Color.White.copy(alpha = 0.76f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (selected) {
            Icon(
                imageVector = Icons.Outlined.Check,
                contentDescription = "Selected",
                tint = Color.White,
                modifier = Modifier.size(18.dp * scale)
            )
        }
    }
}

@Composable
private fun TvCinemaSubtitlesOverlay(
    subtitleTracks: List<TrackOption>,
    disableSubtitles: Boolean,
    scale: Float = 1.0f,
    initialFocus: FocusRequester,
    onDisableSubtitles: () -> Unit,
    onSelectSubtitle: (TrackOption) -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(18.dp * scale.coerceAtMost(1.25f))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Subtitles", fontSize = (24f * scale).sp, fontWeight = FontWeight.Bold, color = Color.White)
            TvCinemaBackPill(scale = scale, onClick = onClose)
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth(if (scale > 1.2f) 0.78f else 0.62f)
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp * scale),
            contentPadding = PaddingValues(bottom = 16.dp * scale)
        ) {
            item(key = "cinema_sub_off") {
                TvCinemaTrackCard(
                    title = "Off",
                    subtitle = "Hide subtitles",
                    selected = disableSubtitles,
                    scale = scale,
                    focusRequester = initialFocus,
                    onClick = onDisableSubtitles
                )
            }
            itemsIndexed(subtitleTracks, key = { idx, t -> "sub_${t.id}_$idx" }) { _, track ->
                TvCinemaTrackCard(
                    title = track.label,
                    subtitle = track.subLabel ?: "Subtitle Track",
                    selected = !disableSubtitles && track.isSelected,
                    scale = scale,
                    onClick = { onSelectSubtitle(track) }
                )
            }
        }
    }
}

@Composable
private fun TvCinemaSourcesOverlay(
    currentSource: StreamSource,
    allSources: List<StreamSource>,
    scale: Float = 1.0f,
    showSizeBadges: Boolean = true,
    showAddonLogos: Boolean = true,
    initialFocus: FocusRequester,
    onSelectSource: (StreamSource) -> Unit,
    onClose: () -> Unit
) {
    val sourcesList = allSources.ifEmpty { listOf(currentSource) }
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(18.dp * scale.coerceAtMost(1.25f))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Servers (${sourcesList.size})",
                fontSize = (24f * scale).sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            TvCinemaBackPill(scale = scale, onClick = onClose)
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth(if (scale > 1.2f) 0.86f else 0.72f)
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp * scale),
            contentPadding = PaddingValues(bottom = 16.dp * scale)
        ) {
            itemsIndexed(sourcesList, key = { idx, src -> "${src.id}_$idx" }) { idx, src ->
                val selected = src.id == currentSource.id
                val targetFirst = selected || (idx == 0 && sourcesList.none { it.id == currentSource.id })
                val srcTitle = buildList {
                    if (showSizeBadges && src.qualityLabel.isNotBlank()) add(src.qualityLabel)
                    add(src.extractorName.ifBlank { src.providerName })
                }.joinToString(" • ")
                val srcSubtitle = buildList {
                    if (showAddonLogos && src.providerName.isNotBlank()) add(src.providerName)
                    add(src.format.name)
                }.joinToString(" • ")
                TvCinemaTrackCard(
                    title = srcTitle,
                    subtitle = srcSubtitle,
                    selected = selected,
                    scale = scale,
                    focusRequester = if (targetFirst) initialFocus else null,
                    onClick = { onSelectSource(src) }
                )
            }
        }
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
private fun TvCinemaDisplayAndSpeedOverlay(
    resizeMode: Int,
    playbackSpeed: Float,
    hasPrevEpisode: Boolean,
    nextEpisode: Episode?,
    scale: Float = 1.0f,
    initialFocus: FocusRequester,
    onSelectResizeMode: (Int) -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onPreviousEpisode: () -> Unit,
    onNextEpisode: () -> Unit,
    onClose: () -> Unit
) {
    val modes = listOf(
        AspectRatioFrameLayout.RESIZE_MODE_FIT to "Fit (Original Aspect)",
        AspectRatioFrameLayout.RESIZE_MODE_FILL to "Fill Screen",
        AspectRatioFrameLayout.RESIZE_MODE_ZOOM to "Zoom / Crop"
    )
    val speeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(20.dp * scale.coerceAtMost(1.25f))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Display & Playback",
                fontSize = (24f * scale).sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            TvCinemaBackPill(scale = scale, onClick = onClose)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(32.dp * scale.coerceAtMost(1.25f))
        ) {
            Column(
                modifier = Modifier
                    .weight(0.5f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp * scale)
            ) {
                Text(
                    text = "Aspect Ratio",
                    fontSize = (14f * scale).sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = 0.76f)
                )
                modes.forEachIndexed { idx, (mode, label) ->
                    val selected = resizeMode == mode
                    TvCinemaTrackCard(
                        title = label,
                        subtitle = null,
                        selected = selected,
                        scale = scale,
                        focusRequester = if (idx == 0) initialFocus else null,
                        onClick = { onSelectResizeMode(mode) }
                    )
                }

                if (hasPrevEpisode || nextEpisode != null) {
                    Spacer(modifier = Modifier.height(10.dp * scale))
                    Text(
                        text = "Episodes",
                        fontSize = (14f * scale).sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.76f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp * scale)) {
                        if (hasPrevEpisode) {
                            TvCinemaActionChip(
                                icon = Icons.Outlined.SkipPrevious,
                                label = "Previous",
                                scale = scale,
                                onClick = onPreviousEpisode
                            )
                        }
                        if (nextEpisode != null) {
                            TvCinemaActionChip(
                                icon = Icons.Outlined.SkipNext,
                                label = "Next Episode",
                                scale = scale,
                                onClick = onNextEpisode
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(0.5f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp * scale)
            ) {
                Text(
                    text = "Playback Speed",
                    fontSize = (14f * scale).sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = 0.76f)
                )
                speeds.forEach { spd ->
                    val selected = kotlin.math.abs(playbackSpeed - spd) < 0.05f
                    TvCinemaTrackCard(
                        title = "${spd}x",
                        subtitle = null,
                        selected = selected,
                        scale = scale,
                        onClick = { onSelectSpeed(spd) }
                    )
                }
            }
        }
    }
}

@Composable
private fun TvCinemaActionChip(
    icon: ImageVector,
    label: String,
    scale: Float = 1.0f,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(12.dp * scale)
    Row(
        modifier = Modifier
            .onFocusChanged { focused = it.isFocused || it.hasFocus }
            .tvFocusable(
                shape = shape,
                focusedScale = 1.04f,
                focusedBorderColor = Color.White,
                unfocusedBorderColor = Color.White.copy(alpha = 0.20f),
                focusedBackground = Color.Transparent,
                unfocusedBackground = Color.Transparent,
                onClick = onClick
            )
            .background(tvGlassRowBrush(focused, selected = false), shape)
            .padding(horizontal = 16.dp * scale, vertical = 10.dp * scale),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp * scale)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = Color.White,
            modifier = Modifier.size(18.dp * scale)
        )
        Text(
            text = label,
            fontSize = (13f * scale).sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White
        )
    }
}

@Composable
private fun TvCinemaBackPill(
    scale: Float = 1.0f,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .onFocusChanged { focused = it.isFocused || it.hasFocus }
            .tvFocusable(
                shape = CircleShape,
                focusedScale = 1.05f,
                focusedBorderColor = Color.White,
                unfocusedBorderColor = Color.White.copy(alpha = 0.24f),
                focusedBackground = Color.Transparent,
                unfocusedBackground = Color.Transparent,
                onClick = onClick
            )
            .background(tvGlassOrbBrush(focused, active = false, enabled = true), CircleShape)
            .padding(horizontal = 16.dp * scale, vertical = 8.dp * scale),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp * scale)
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
            contentDescription = "Back",
            tint = Color.White,
            modifier = Modifier.size(16.dp * scale)
        )
        Text(
            text = "Close",
            fontSize = (13f * scale).sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White
        )
    }
}

@Composable
internal fun TvInlineEpisodeStripVisibility(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(140)) + slideInVertically(tween(160)) { it / 3 },
        exit = fadeOut(tween(120)) + slideOutVertically(tween(140)) { it / 3 },
        modifier = modifier
    ) {
        content()
    }
}
