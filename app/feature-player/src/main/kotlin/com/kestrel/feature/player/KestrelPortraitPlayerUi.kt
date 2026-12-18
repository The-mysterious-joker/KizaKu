// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Forward10
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material.icons.outlined.Replay10
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.kestrel.core.designsystem.KestrelTheme
import com.kestrel.core.designsystem.iosLiquidGlass
import com.kestrel.core.designsystem.kestrelButtonSpring
import com.kestrel.core.designsystem.kestrelPlayerHudEnterTransition
import com.kestrel.core.designsystem.kestrelPlayerHudExitTransition
import com.kestrel.core.designsystem.rememberKestrelImageRequest
import com.kestrel.domain.model.Episode
import com.kestrel.domain.playback.PlaybackSession
import java.util.Locale

/**
 * New Kestrel Unlandscape (Portrait) inline watch screen.
 * Uses Kestrel's own dynamic [KestrelTheme.colors] & [KestrelTheme.liquidGlass] tokens,
 * rearranged ergonomic action cards, and fresh Material icons.
 */
@Composable
fun KestrelPortraitPlayerUi(
    session: PlaybackSession,
    isPlaying: Boolean,
    isBuffering: Boolean,
    isMuted: Boolean,
    controlsVisible: Boolean,
    positionMs: Long,
    durationMs: Long,
    playbackSpeed: Float,
    aspectLabel: String,
    activeAudioLabel: String,
    activeSubtitleLabel: String,
    nextEpisode: Episode?,
    autoPlayNext: Boolean,
    videoSurface: @Composable () -> Unit,
    onToggleControls: () -> Unit,
    onBack: () -> Unit,
    onEnterLandscape: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onToggleMute: () -> Unit,
    onSeekByMs: (Long) -> Unit,
    onSeekToFraction: (Float) -> Unit,
    onOpenSourcesSheet: () -> Unit,
    onOpenAudioSubtitlesSheet: () -> Unit,
    onOpenSpeedSheet: () -> Unit,
    onCycleAspectRatio: () -> Unit,
    onToggleAutoPlayNext: (Boolean) -> Unit,
    onSelectEpisode: (Episode) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KestrelTheme.colors
    val liquid = KestrelTheme.liquidGlass
    val details = session.details
    val selectedEpisode = session.selectedEpisode
    var aboutExpanded by remember(details.id, selectedEpisode?.id) { mutableStateOf(false) }

    val progressFraction = if (durationMs > 0L) {
        (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    val episodeKicker = remember(selectedEpisode) {
        when {
            selectedEpisode == null -> "Feature Presentation"
            selectedEpisode.season != null && selectedEpisode.episodeNumber != null ->
                "Season ${selectedEpisode.season} · Episode ${selectedEpisode.episodeNumber} — ${selectedEpisode.name}"
            selectedEpisode.episodeNumber != null ->
                "Episode ${selectedEpisode.episodeNumber} — ${selectedEpisode.name}"
            else -> selectedEpisode.name
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // 1. STICKY 16:9 VIDEO VIEWPORT WITH INLINE GLASS HUD
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(Color.Black)
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { onToggleControls() })
                }
        ) {
            videoSurface()

            if (isBuffering) {
                CircularProgressIndicator(
                    color = colors.accent,
                    strokeWidth = 3.dp,
                    modifier = Modifier
                        .size(38.dp)
                        .align(Alignment.Center)
                )
            }

            PortraitHudVisibility(
                visible = controlsVisible,
                enter = kestrelPlayerHudEnterTransition(),
                exit = kestrelPlayerHudExitTransition(),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color(0xA6000000),
                                0.35f to Color(0x14000000),
                                0.68f to Color(0x1C000000),
                                1f to Color(0xCC000000)
                            )
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    // Top bar inside 16:9 viewport
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PortraitVideoOrbButton(
                            icon = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back",
                            onClick = onBack
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PortraitVideoOrbButton(
                                icon = if (isMuted) Icons.Outlined.VolumeOff else Icons.Outlined.VolumeUp,
                                contentDescription = if (isMuted) "Unmute" else "Mute",
                                onClick = onToggleMute
                            )
                            PortraitVideoOrbButton(
                                icon = Icons.Outlined.OpenInFull,
                                contentDescription = "Cinema Fullscreen",
                                onClick = onEnterLandscape
                            )
                        }
                    }

                    // Center transport controls
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalArrangement = Arrangement.spacedBy(22.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PortraitVideoOrbButton(
                            icon = Icons.Outlined.Replay10,
                            contentDescription = "Rewind 10 seconds",
                            onClick = { onSeekByMs(-10_000L) },
                            sizeDp = 42
                        )

                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(colors.accent)
                                .kestrelButtonSpring(glowColor = Color.White, onClick = onTogglePlayPause),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = colors.onAccent,
                                modifier = Modifier.size(30.dp)
                            )
                        }

                        PortraitVideoOrbButton(
                            icon = Icons.Outlined.Forward10,
                            contentDescription = "Forward 10 seconds",
                            onClick = { onSeekByMs(10_000L) },
                            sizeDp = 42
                        )
                    }

                    // Bottom timestamps + interactive scrubber
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = formatKestrelClock(positionMs),
                                color = Color.White.copy(alpha = 0.92f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = formatKestrelClock(durationMs),
                                color = Color.White.copy(alpha = 0.78f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        KestrelInteractiveSeekTrack(
                            fraction = progressFraction,
                            accentColor = colors.accent,
                            onSeekToFraction = onSeekToFraction
                        )
                    }
                }
            }
        }

        // 2. SCROLLABLE UNLANDSCAPE WATCH DECK
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Title + Episode Kicker + Cinema Fullscreen CTA + Clean Metadata Line
            item(key = "header") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = episodeKicker,
                                color = colors.accent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = details.title,
                                color = colors.textPrimary,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 27.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Row(
                            modifier = Modifier
                                .height(40.dp)
                                .clip(CircleShape)
                                .background(colors.accent)
                                .kestrelButtonSpring(glowColor = Color.White, onClick = onEnterLandscape)
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.OpenInFull,
                                contentDescription = null,
                                tint = colors.onAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Cinema",
                                color = colors.onAccent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Clean unboxed typographic metadata strip
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        details.rating?.let { rating ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Star,
                                    contentDescription = null,
                                    tint = colors.statusWarning,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = String.format(Locale.US, "%.1f", rating),
                                    color = colors.textPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            MetadataDot(colors.textMuted)
                        }

                        details.year?.let { year ->
                            Text(text = year.toString(), color = colors.textSecondary, fontSize = 12.sp)
                            MetadataDot(colors.textMuted)
                        }

                        val runtime = selectedEpisode?.runtimeMinutes ?: details.durationMinutes
                        if (runtime != null && runtime > 0) {
                            Text(text = "${runtime}m", color = colors.textSecondary, fontSize = 12.sp)
                            MetadataDot(colors.textMuted)
                        }

                        Text(
                            text = session.selectedSource.extractorName.ifBlank { details.providerName },
                            color = colors.textSecondary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Rearranged 3-Card Kestrel Action Deck (Stream, Audio & CC, Speed / Fit)
            item(key = "action_deck") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PortraitActionCard(
                        icon = Icons.Outlined.Dns,
                        label = "Stream",
                        value = session.selectedSource.qualityLabel.ifBlank { "Auto" },
                        onClick = onOpenSourcesSheet,
                        modifier = Modifier.weight(1f)
                    )
                    PortraitActionCard(
                        icon = Icons.Outlined.Headphones,
                        label = "Audio & CC",
                        value = "$activeAudioLabel · $activeSubtitleLabel",
                        onClick = onOpenAudioSubtitlesSheet,
                        modifier = Modifier.weight(1f)
                    )
                    PortraitActionCard(
                        icon = Icons.Outlined.Speed,
                        label = "Playback",
                        value = "${playbackSpeed}x · $aspectLabel",
                        onClick = onOpenSpeedSheet,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Up Next Card + Autoplay Switch
            if (nextEpisode != null) {
                item(key = "up_next_${nextEpisode.id}") {
                    val thumbReq = rememberKestrelImageRequest(
                        url = nextEpisode.posterUrl ?: details.backdropUrl ?: details.posterUrl,
                        headers = details.posterHeaders,
                        width = 360,
                        height = 204
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .then(
                                if (liquid.enabled) {
                                    Modifier.iosLiquidGlass(tokens = liquid, cornerRadius = 20.dp)
                                } else {
                                    Modifier
                                        .background(colors.surfaceLow)
                                        .border(1.dp, colors.borderSubtle, RoundedCornerShape(20.dp))
                                }
                            )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .kestrelButtonSpring(glowColor = colors.accent) {
                                    onSelectEpisode(nextEpisode)
                                }
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(116.dp)
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.surfaceHigh),
                                contentAlignment = Alignment.Center
                            ) {
                                if (thumbReq != null) {
                                    AsyncImage(
                                        model = thumbReq,
                                        contentDescription = nextEpisode.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = 0.36f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PlayArrow,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = buildString {
                                        append("Up Next")
                                        nextEpisode.episodeNumber?.let { append(" · Ep. $it") }
                                    },
                                    color = colors.accent,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = nextEpisode.name,
                                    color = colors.textPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                nextEpisode.runtimeMinutes?.let { mins ->
                                    Text(
                                        text = "${mins} min",
                                        color = colors.textMuted,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = colors.borderSubtle)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Autoplay next episode",
                                    color = colors.textPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Continues seamlessly when this episode finishes",
                                    color = colors.textMuted,
                                    fontSize = 11.sp
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Switch(
                                checked = autoPlayNext,
                                onCheckedChange = onToggleAutoPlayNext,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = colors.onAccent,
                                    checkedTrackColor = colors.accent,
                                    uncheckedThumbColor = colors.textSecondary,
                                    uncheckedTrackColor = colors.surfaceHigh
                                )
                            )
                        }
                    }
                }
            }

            // About / Synopsis Card
            val synopsis = listOfNotNull(
                selectedEpisode?.description?.takeIf { it.isNotBlank() },
                details.plot?.takeIf { it.isNotBlank() }
            ).joinToString("\n\n")

            if (synopsis.isNotBlank()) {
                item(key = "about") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .then(
                                if (liquid.enabled) {
                                    Modifier.iosLiquidGlass(tokens = liquid, cornerRadius = 20.dp)
                                } else {
                                    Modifier
                                        .background(colors.surfaceLow)
                                        .border(1.dp, colors.borderSubtle, RoundedCornerShape(20.dp))
                                }
                            )
                            .kestrelButtonSpring(glowColor = colors.accent) {
                                aboutExpanded = !aboutExpanded
                            }
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "About",
                                color = colors.textPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Fit: $aspectLabel",
                                color = colors.accent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .kestrelButtonSpring(onClick = onCycleAspectRatio)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = synopsis,
                            color = colors.textSecondary,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            maxLines = if (aboutExpanded) Int.MAX_VALUE else 3,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (aboutExpanded) "Show less" else "Read full overview",
                            color = colors.accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Horizontal Episodes Quick Rail
            if (details.episodes.size > 1) {
                item(key = "episodes_rail") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Episodes (${details.episodes.size})",
                            color = colors.textPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(details.episodes, key = { it.id }) { ep ->
                                val isCurrent = ep.id == selectedEpisode?.id
                                Column(
                                    modifier = Modifier
                                        .width(178.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(if (isCurrent) colors.accent else colors.surfaceLow)
                                        .border(
                                            1.dp,
                                            if (isCurrent) colors.accent else colors.borderSubtle,
                                            RoundedCornerShape(16.dp)
                                        )
                                        .kestrelButtonSpring(glowColor = colors.accent) {
                                            onSelectEpisode(ep)
                                        }
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = buildString {
                                                ep.season?.let { append("S$it · ") }
                                                append("Ep. ${ep.episodeNumber ?: "—"}")
                                            },
                                            color = if (isCurrent) colors.onAccent.copy(alpha = 0.85f) else colors.textMuted,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        ep.runtimeMinutes?.let { mins ->
                                            Text(
                                                text = "${mins}m",
                                                color = if (isCurrent) colors.onAccent.copy(alpha = 0.85f) else colors.textMuted,
                                                fontSize = 11.sp
                                            )
                                        }
                                    }
                                    Text(
                                        text = ep.name,
                                        color = if (isCurrent) colors.onAccent else colors.textPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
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

/**
 * Scope-free wrapper around [AnimatedVisibility]. Calling AnimatedVisibility directly from a Box
 * nested inside a Column resolves to the ColumnScope overload and fails to compile
 * ("cannot be called in this context with an implicit receiver"); a top-level wrapper has no
 * implicit layout receiver, so the plain overload is used.
 */
@Composable
private fun PortraitHudVisibility(
    visible: Boolean,
    enter: EnterTransition,
    exit: ExitTransition,
    modifier: Modifier = Modifier,
    content: @Composable AnimatedVisibilityScope.() -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = enter,
        exit = exit,
        content = content
    )
}

@Composable
private fun PortraitVideoOrbButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    sizeDp: Int = 38
) {
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.56f))
            .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
            .kestrelButtonSpring(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
private fun PortraitActionCard(
    icon: ImageVector,
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KestrelTheme.colors
    val liquid = KestrelTheme.liquidGlass

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .then(
                if (liquid.enabled) {
                    Modifier.iosLiquidGlass(tokens = liquid, cornerRadius = 16.dp)
                } else {
                    Modifier
                        .background(colors.surfaceLow)
                        .border(1.dp, colors.borderSubtle, RoundedCornerShape(16.dp))
                }
            )
            .kestrelButtonSpring(glowColor = colors.accent, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                color = colors.textMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
        Text(
            text = value,
            color = colors.textPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MetadataDot(color: Color) {
    Text(text = "·", color = color, fontSize = 12.sp, fontWeight = FontWeight.Bold)
}

@Composable
internal fun KestrelInteractiveSeekTrack(
    fraction: Float,
    accentColor: Color,
    onSeekToFraction: (Float) -> Unit,
    modifier: Modifier = Modifier,
    trackHeightDp: Float = 4.5f
) {
    var widthPx by remember { mutableFloatStateOf(1f) }
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    val displayFraction = (dragFraction ?: fraction).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(24.dp)
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    onSeekToFraction((offset.x / widthPx).coerceIn(0f, 1f))
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        dragFraction?.let(onSeekToFraction)
                        dragFraction = null
                    },
                    onDragCancel = { dragFraction = null },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        dragFraction = (change.position.x / widthPx).coerceIn(0f, 1f)
                    }
                )
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(trackHeightDp.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.26f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(displayFraction)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(accentColor)
            )
        }
    }
}

internal fun formatKestrelClock(ms: Long): String {
    val totalSeconds = (ms.coerceAtLeast(0L) / 1000L).toInt()
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}
