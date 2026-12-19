// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.Cast
import androidx.compose.material.icons.outlined.ClosedCaption
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.FastForward
import androidx.compose.material.icons.outlined.Forward10
import androidx.compose.material.icons.outlined.Forward30
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.HighQuality
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.PictureInPictureAlt
import androidx.compose.material.icons.outlined.Replay10
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.StayCurrentPortrait
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.kestrel.core.designsystem.KestrelTheme
import com.kestrel.core.preferences.KestrelLandscapePlayerStyle
import com.kestrel.core.preferences.KestrelProgressSliderStyle
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin

data class PlayerHudActions(
    val onBack: () -> Unit,
    val onTogglePlayPause: () -> Unit,
    val onPreviousEpisode: () -> Unit,
    val onNextEpisode: () -> Unit,
    val onSeekByMs: (Long) -> Unit,
    val onSeekToFraction: (Float) -> Unit,
    val onMegaSkip: () -> Unit,
    val onToggleLock: () -> Unit,
    val onOpenSettings: () -> Unit,
    val onEnterPip: () -> Unit,
    val onOpenExternal: () -> Unit,
    val onSwitchToPortrait: () -> Unit,
    val onCycleResize: () -> Unit,
    val onOpenEpisodes: () -> Unit,
    val onOpenAudioMenu: () -> Unit,
    val onOpenSubtitleMenu: () -> Unit,
    val onOpenServers: () -> Unit,
    val onOpenQuality: () -> Unit,
    val onOpenColorShaders: () -> Unit,
    val onOpenSpeed: () -> Unit,
    val onToggleWatchParty: () -> Unit = {}
)

/**
 * Unified multi-style landscape HUD supporting:
 * - [KestrelLandscapePlayerStyle.CAPSULE_GLASS]: Floating top-left/top-right pill islands, center Prev/Play/Next orbs,
 *   labeled bottom pills (Episodes, Audio, Subtitles, +85, Servers, Quality) + right capsule toolbar.
 * - [KestrelLandscapePlayerStyle.PILL_BAR_MODERN]: Top title + metadata badge chips, 5-button center transport,
 *   floating +85 skip chip, bottom rounded dock with progress track + quick icon buttons.
 * - [KestrelLandscapePlayerStyle.CINEMA_MINIMAL]: Ultra-clean floating icons, -10 / || / +10 center,
 *   clean seekbar + minimal bottom icon row + right clock counter.
 */
@Composable
fun KestrelMultiStylePlayerHud(
    style: KestrelLandscapePlayerStyle,
    sliderStyle: KestrelProgressSliderStyle,
    visible: Boolean,
    locked: Boolean,
    seriesTitle: String,
    episodeTitle: String,
    episodeNumberLabel: String,
    qualityLabel: String,
    decoderBadge: String,
    yearLabel: String?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    introRangeFraction: ClosedFloatingPointRange<Float>? = null,
    outroRangeFraction: ClosedFloatingPointRange<Float>? = null,
    megaSkipSeconds: Int = 85,
    actions: PlayerHudActions,
    modifier: Modifier = Modifier
) {
    val colors = KestrelTheme.colors
    val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier.fillMaxSize()
    ) {
        if (locked) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.TopEnd
            ) {
                PlayerGlassCircleButton(
                    icon = Icons.Outlined.Lock,
                    contentDescription = "Unlock",
                    onClick = actions.onToggleLock
                )
            }
            return@AnimatedVisibility
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.68f),
                            Color.Black.copy(alpha = 0.16f),
                            Color.Black.copy(alpha = 0.78f)
                        )
                    )
                )
        ) {
            when (style) {
                KestrelLandscapePlayerStyle.CAPSULE_GLASS -> CapsuleGlassHudLayout(
                    sliderStyle = sliderStyle,
                    seriesTitle = seriesTitle,
                    episodeTitle = episodeTitle,
                    decoderBadge = decoderBadge,
                    isPlaying = isPlaying,
                    positionMs = positionMs,
                    durationMs = durationMs,
                    progress = progress,
                    introRangeFraction = introRangeFraction,
                    outroRangeFraction = outroRangeFraction,
                    megaSkipSeconds = megaSkipSeconds,
                    accent = colors.accent,
                    onAccent = colors.onAccent,
                    actions = actions
                )

                KestrelLandscapePlayerStyle.PILL_BAR_MODERN -> ModernPillBarHudLayout(
                    sliderStyle = sliderStyle,
                    seriesTitle = seriesTitle,
                    episodeTitle = episodeTitle,
                    episodeNumberLabel = episodeNumberLabel,
                    qualityLabel = qualityLabel,
                    decoderBadge = decoderBadge,
                    isPlaying = isPlaying,
                    progress = progress,
                    introRangeFraction = introRangeFraction,
                    outroRangeFraction = outroRangeFraction,
                    megaSkipSeconds = megaSkipSeconds,
                    accent = colors.accent,
                    onAccent = colors.onAccent,
                    actions = actions
                )

                KestrelLandscapePlayerStyle.CINEMA_MINIMAL,
                KestrelLandscapePlayerStyle.KIZAKU_DEFAULT -> CinemaMinimalHudLayout(
                    sliderStyle = sliderStyle,
                    title = episodeTitle.ifBlank { seriesTitle },
                    yearLabel = yearLabel ?: seriesTitle,
                    isPlaying = isPlaying,
                    positionMs = positionMs,
                    durationMs = durationMs,
                    progress = progress,
                    accent = colors.accent,
                    actions = actions
                )
            }
        }
    }
}

@Composable
private fun CapsuleGlassHudLayout(
    sliderStyle: KestrelProgressSliderStyle,
    seriesTitle: String,
    episodeTitle: String,
    decoderBadge: String,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    progress: Float,
    introRangeFraction: ClosedFloatingPointRange<Float>?,
    outroRangeFraction: ClosedFloatingPointRange<Float>?,
    megaSkipSeconds: Int,
    accent: Color,
    onAccent: Color,
    actions: PlayerHudActions
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top Floating Capsules
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlayerGlassCapsule {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PlayerIconBtn(Icons.AutoMirrored.Rounded.ArrowBack, "Back", actions.onBack)
                    PlayerIconBtn(Icons.Outlined.LockOpen, "Lock", actions.onToggleLock)
                    PlayerIconBtn(Icons.Outlined.Settings, "Settings", actions.onOpenSettings)
                    PlayerIconBtn(Icons.Outlined.PictureInPictureAlt, "PiP", actions.onEnterPip)
                    PlayerIconBtn(Icons.Outlined.OpenInNew, "External", actions.onOpenExternal)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                PlayerGlassCapsule {
                    Text(
                        text = decoderBadge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
                PlayerGlassCapsule {
                    Row(modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)) {
                        PlayerIconBtn(Icons.Outlined.StayCurrentPortrait, "Portrait", actions.onSwitchToPortrait)
                        PlayerIconBtn(Icons.Outlined.AspectRatio, "Resize", actions.onCycleResize)
                    }
                }
            }
        }

        // Center Transport
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlayerGlassCircleButton(Icons.Outlined.SkipPrevious, "Previous", actions.onPreviousEpisode, size = 56.dp)
            Spacer(Modifier.width(24.dp))
            PlayerGlassCircleButton(
                icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) "Pause" else "Play",
                onClick = actions.onTogglePlayPause,
                size = 78.dp,
                iconSize = 36.dp
            )
            Spacer(Modifier.width(24.dp))
            PlayerGlassCircleButton(Icons.Outlined.SkipNext, "Next", actions.onNextEpisode, size = 56.dp)
        }

        // Bottom Metadata + Progress + Action Pills
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(seriesTitle, color = Color.White.copy(alpha = 0.72f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(episodeTitle, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                PlayerGlassCapsule {
                    Text(
                        text = "${formatHudTime(positionMs)} / ${formatHudTime(durationMs)}",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }

            StyledProgressSeekBar(
                style = sliderStyle,
                progress = progress,
                activeColor = accent,
                introRange = introRangeFraction,
                outroRange = outroRangeFraction,
                onSeekFraction = actions.onSeekToFraction
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    PlayerPillButton("Episodes", actions.onOpenEpisodes)
                    PlayerPillButton("Audio", actions.onOpenAudioMenu)
                    PlayerPillButton("Subtitles", actions.onOpenSubtitleMenu)
                    PlayerPillButton("+$megaSkipSeconds", actions.onMegaSkip)
                    PlayerPillButton("Servers", actions.onOpenServers)
                    PlayerPillButton("Quality", actions.onOpenQuality)
                }

                PlayerGlassCapsule {
                    Row(modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)) {
                        PlayerIconBtn(Icons.Outlined.Speed, "Speed", actions.onOpenSpeed)
                        PlayerIconBtn(Icons.AutoMirrored.Rounded.VolumeUp, "Audio", actions.onOpenAudioMenu)
                        PlayerIconBtn(Icons.Outlined.Subtitles, "Subtitles", actions.onOpenSubtitleMenu)
                        PlayerIconBtn(Icons.Outlined.Cast, "Servers", actions.onOpenServers)
                        PlayerIconBtn(Icons.Outlined.Tune, "Color & Shaders", actions.onOpenColorShaders)
                    }
                }
            }
        }
    }
}

@Composable
private fun ModernPillBarHudLayout(
    sliderStyle: KestrelProgressSliderStyle,
    seriesTitle: String,
    episodeTitle: String,
    episodeNumberLabel: String,
    qualityLabel: String,
    decoderBadge: String,
    isPlaying: Boolean,
    progress: Float,
    introRangeFraction: ClosedFloatingPointRange<Float>?,
    outroRangeFraction: ClosedFloatingPointRange<Float>?,
    megaSkipSeconds: Int,
    accent: Color,
    onAccent: Color,
    actions: PlayerHudActions
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 22.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top Header with Chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                PlayerGlassCircleButton(Icons.AutoMirrored.Rounded.ArrowBack, "Back", actions.onBack, size = 44.dp)
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(episodeTitle, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SmallMetaChip(episodeNumberLabel)
                        SmallMetaChip(seriesTitle)
                        SmallMetaChip(qualityLabel)
                        SmallMetaChip(decoderBadge)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PlayerGlassCircleButton(Icons.Outlined.LockOpen, "Lock", actions.onToggleLock, size = 42.dp)
                PlayerGlassCircleButton(Icons.Outlined.AspectRatio, "Resize", actions.onCycleResize, size = 42.dp)
                PlayerGlassCircleButton(Icons.Outlined.Settings, "Settings", actions.onOpenSettings, size = 42.dp)
            }
        }

        // Center 5-Orb Transport
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlayerGlassCircleButton(Icons.Outlined.SkipPrevious, "Previous", actions.onPreviousEpisode, size = 48.dp)
            Spacer(Modifier.width(14.dp))
            PlayerGlassCircleButton(Icons.Outlined.Replay10, "Back 15s", { actions.onSeekByMs(-15_000L) }, size = 48.dp)
            Spacer(Modifier.width(18.dp))
            PlayerGlassCircleButton(
                icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = "Play/Pause",
                onClick = actions.onTogglePlayPause,
                size = 76.dp,
                iconSize = 36.dp
            )
            Spacer(Modifier.width(18.dp))
            PlayerGlassCircleButton(Icons.Outlined.Forward10, "Forward 15s", { actions.onSeekByMs(15_000L) }, size = 48.dp)
            Spacer(Modifier.width(14.dp))
            PlayerGlassCircleButton(Icons.Outlined.SkipNext, "Next", actions.onNextEpisode, size = 48.dp)
        }

        // Floating Skip Chip + Bottom Rounded Deck
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(modifier = Modifier.fillMaxWidth()) {
                PlayerGlassCapsule(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .clickable { actions.onMegaSkip() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Outlined.FastForward, null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Text("+$megaSkipSeconds", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color.Black.copy(alpha = 0.62f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StyledProgressSeekBar(
                        style = sliderStyle,
                        progress = progress,
                        activeColor = accent,
                        introRange = introRangeFraction,
                        outroRange = outroRangeFraction,
                        onSeekFraction = actions.onSeekToFraction
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SquareAccentActionButton(Icons.AutoMirrored.Rounded.PlaylistPlay, "Episodes", accent, onAccent, actions.onOpenEpisodes)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SquareAccentActionButton(Icons.Outlined.Tune, "Color & Shaders", accent, onAccent, actions.onOpenColorShaders)
                            SquareAccentActionButton(Icons.Outlined.HighQuality, "Quality", accent, onAccent, actions.onOpenQuality)
                            SquareAccentActionButton(Icons.Outlined.ClosedCaption, "Subtitles", accent, onAccent, actions.onOpenSubtitleMenu)
                            SquareAccentActionButton(Icons.AutoMirrored.Rounded.VolumeUp, "Audio", accent, onAccent, actions.onOpenAudioMenu)
                            SquareAccentActionButton(Icons.Outlined.CloudQueue, "Servers", accent, onAccent, actions.onOpenServers)
                            SquareAccentActionButton(Icons.Outlined.Speed, "Speed", accent, onAccent, actions.onOpenSpeed)
                            SquareAccentActionButton(Icons.Outlined.ScreenRotation, "Portrait", accent, onAccent, actions.onSwitchToPortrait)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CinemaMinimalHudLayout(
    sliderStyle: KestrelProgressSliderStyle,
    title: String,
    yearLabel: String,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    progress: Float,
    accent: Color,
    actions: PlayerHudActions
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 26.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Minimal Top Right Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = actions.onOpenServers) { Icon(Icons.Outlined.SwapHoriz, "Servers", tint = Color.White) }
            IconButton(onClick = actions.onToggleWatchParty) { Icon(Icons.Outlined.Groups, "Party", tint = Color.White) }
            IconButton(onClick = actions.onToggleLock) { Icon(Icons.Outlined.LockOpen, "Lock", tint = Color.White) }
            IconButton(onClick = actions.onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = Color.White) }
        }

        // Center -10 / Pause / +10
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { actions.onSeekByMs(-10_000L) }, modifier = Modifier.size(64.dp)) {
                Icon(Icons.Outlined.Replay10, "Back 10", tint = Color.White, modifier = Modifier.size(34.dp))
            }
            Spacer(Modifier.width(44.dp))
            IconButton(onClick = actions.onTogglePlayPause, modifier = Modifier.size(76.dp)) {
                Icon(
                    if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    "Play/Pause",
                    tint = Color.White,
                    modifier = Modifier.size(48.dp)
                )
            }
            Spacer(Modifier.width(44.dp))
            IconButton(onClick = { actions.onSeekByMs(10_000L) }, modifier = Modifier.size(64.dp)) {
                Icon(Icons.Outlined.Forward30, "Forward 10", tint = Color.White, modifier = Modifier.size(34.dp))
            }
        }

        // Bottom Title + Clean Seekbar + Minimal Action Row
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Column {
                Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 22.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(yearLabel, color = Color.White.copy(alpha = 0.72f), fontSize = 13.sp)
            }
            StyledProgressSeekBar(
                style = sliderStyle,
                progress = progress,
                activeColor = Color.White,
                introRange = null,
                outroRange = null,
                onSeekFraction = actions.onSeekToFraction
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(onClick = actions.onOpenSubtitleMenu) { Icon(Icons.Outlined.ClosedCaption, "Subtitles", tint = Color.White) }
                    IconButton(onClick = actions.onOpenAudioMenu) { Icon(Icons.AutoMirrored.Rounded.VolumeUp, "Audio", tint = Color.White) }
                    IconButton(onClick = actions.onOpenServers) { Icon(Icons.Outlined.CloudQueue, "Servers", tint = Color.White) }
                    IconButton(onClick = actions.onOpenSpeed) { Icon(Icons.Outlined.Timer, "Speed", tint = Color.White) }
                    IconButton(onClick = actions.onEnterPip) { Icon(Icons.Outlined.PictureInPictureAlt, "PiP", tint = Color.White) }
                    IconButton(onClick = actions.onOpenColorShaders) { Icon(Icons.Outlined.Tune, "Shaders", tint = accent) }
                }
                Text(
                    text = "${formatHudTime(positionMs)} / ${formatHudTime(durationMs)}",
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun StyledProgressSeekBar(
    style: KestrelProgressSliderStyle,
    progress: Float,
    activeColor: Color,
    introRange: ClosedFloatingPointRange<Float>?,
    outroRange: ClosedFloatingPointRange<Float>?,
    onSeekFraction: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val safeProgress = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(24.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    onSeekFraction((offset.x / size.width.toFloat()).coerceIn(0f, 1f))
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    onSeekFraction((change.position.x / size.width.toFloat()).coerceIn(0f, 1f))
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val midY = size.height / 2f
            val trackH = when (style) {
                KestrelProgressSliderStyle.CAPSULE -> 8.dp.toPx()
                KestrelProgressSliderStyle.DEFAULT_M3 -> 5.dp.toPx()
                KestrelProgressSliderStyle.LINEAR_WAVY -> 4.dp.toPx()
            }

            if (style == KestrelProgressSliderStyle.LINEAR_WAVY) {
                val wavelength = 28.dp.toPx()
                val amp = 4.5.dp.toPx()
                val endX = size.width * safeProgress
                drawLine(Color.White.copy(alpha = 0.25f), Offset(endX, midY), Offset(size.width, midY), trackH, StrokeCap.Round)
                if (endX > 2f) {
                    val path = Path().apply {
                        moveTo(0f, midY)
                        var x = 0f
                        while (x <= endX) {
                            val y = midY + sin((x / wavelength) * 2.0 * PI).toFloat() * amp
                            lineTo(x, y)
                            x += 4f
                        }
                    }
                    drawPath(path, activeColor, style = Stroke(width = 3.8.dp.toPx(), cap = StrokeCap.Round))
                }
                drawCircle(activeColor, radius = 6.dp.toPx(), center = Offset(endX, midY))
            } else {
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.26f),
                    topLeft = Offset(0f, midY - trackH / 2f),
                    size = Size(size.width, trackH),
                    cornerRadius = CornerRadius(trackH, trackH)
                )
                listOfNotNull(introRange, outroRange).forEach { seg ->
                    val sX = seg.start.coerceIn(0f, 1f) * size.width
                    val eX = seg.endInclusive.coerceIn(0f, 1f) * size.width
                    if (eX > sX) {
                        drawRoundRect(
                            color = Color(0xFFF5B72F),
                            topLeft = Offset(sX, midY - trackH / 2f),
                            size = Size(eX - sX, trackH),
                            cornerRadius = CornerRadius(trackH, trackH)
                        )
                    }
                }
                drawRoundRect(
                    color = activeColor,
                    topLeft = Offset(0f, midY - trackH / 2f),
                    size = Size((size.width * safeProgress).coerceAtLeast(2f), trackH),
                    cornerRadius = CornerRadius(trackH, trackH)
                )
                drawCircle(
                    color = activeColor,
                    radius = if (style == KestrelProgressSliderStyle.CAPSULE) 7.dp.toPx() else 6.5.dp.toPx(),
                    center = Offset(size.width * safeProgress, midY)
                )
            }
        }
    }
}

/**
 * Interactive Player Theme Picker Modal with Live Preview (matches video 2 & screenshot 130307).
 */
@Composable
fun PlayerThemePickerDialog(
    selectedStyle: KestrelLandscapePlayerStyle,
    onSelect: (KestrelLandscapePlayerStyle) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = KestrelTheme.colors
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = colors.surfaceLow.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, colors.borderSubtle),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Player Theme", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = colors.textPrimary)

                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.height(260.dp)) {
                    items(KestrelLandscapePlayerStyle.entries) { style ->
                        val active = style == selectedStyle
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (active) colors.accentDim else colors.surface,
                            border = BorderStroke(1.dp, if (active) colors.accent else colors.borderSubtle),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(style) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(style.displayName, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                                    Text(style.subtitle, style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                }
                                RadioButton(
                                    selected = active,
                                    onClick = { onSelect(style) },
                                    colors = RadioButtonDefaults.colors(selectedColor = colors.accent, unselectedColor = colors.textMuted)
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Done", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun PlayerGlassCapsule(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = Color.Black.copy(alpha = 0.56f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
        modifier = modifier
    ) {
        content()
    }
}

@Composable
private fun PlayerGlassCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    size: Dp = 46.dp,
    iconSize: Dp = 22.dp
) {
    Surface(
        shape = CircleShape,
        color = Color.Black.copy(alpha = 0.56f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
        modifier = Modifier.size(size)
    ) {
        IconButton(onClick = onClick) {
            Icon(icon, contentDescription, tint = Color.White, modifier = Modifier.size(iconSize))
        }
    }
}

@Composable
private fun PlayerIconBtn(icon: ImageVector, contentDescription: String, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(38.dp)) {
        Icon(icon, contentDescription, tint = Color.White, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun PlayerPillButton(label: String, onClick: () -> Unit) {
    PlayerGlassCapsule(modifier = Modifier.clickable(onClick = onClick)) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun SmallMetaChip(label: String) {
    Surface(
        shape = RoundedCornerShape(50),
        color = Color.Black.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
    ) {
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.9f),
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun SquareAccentActionButton(
    icon: ImageVector,
    contentDescription: String,
    accent: Color,
    onAccent: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = accent,
        modifier = Modifier
            .size(38.dp)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription, tint = onAccent, modifier = Modifier.size(20.dp))
        }
    }
}

internal fun formatHudTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val hours = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return if (hours > 0L) String.format(Locale.US, "%d:%02d:%02d", hours, mins, secs)
    else String.format(Locale.US, "%02d:%02d", mins, secs)
}
