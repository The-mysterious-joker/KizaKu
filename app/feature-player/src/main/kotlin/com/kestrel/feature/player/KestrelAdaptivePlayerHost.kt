// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.player

import android.app.Activity
import android.content.pm.ActivityInfo
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.kestrel.domain.model.Episode
import com.kestrel.domain.model.PlayerCustomizationSettings
import com.kestrel.domain.playback.PlaybackSession

/**
 * Adaptive Portrait ("Unlandscape") <-> Landscape Cinema Player host.
 * Manages system bars, Activity orientation lock, and smooth animated transitions
 * between [KestrelPortraitPlayerUi] and [KestrelCinemaPlayerHud] while sharing a single
 * Media3 ExoPlayer [videoSurface].
 */
@Composable
fun KestrelAdaptivePlayerHost(
    activity: Activity?,
    session: PlaybackSession,
    playerCust: PlayerCustomizationSettings,
    initialLandscape: Boolean,
    isPlaying: Boolean,
    isBuffering: Boolean,
    isMuted: Boolean,
    controlsVisible: Boolean,
    isControlsLocked: Boolean,
    positionMs: Long,
    durationMs: Long,
    playbackSpeed: Float,
    aspectLabel: String,
    activeAudioLabel: String,
    activeSubtitleLabel: String,
    previousEpisode: Episode?,
    nextEpisode: Episode?,
    autoPlayNext: Boolean,
    activeSkipSegment: SkipSegment?,
    videoSurface: @Composable () -> Unit,
    onToggleControls: () -> Unit,
    onToggleLock: () -> Unit,
    onBack: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onToggleMute: () -> Unit,
    onSeekByMs: (Long) -> Unit,
    onSeekToFraction: (Float) -> Unit,
    onSkipSegment: (SkipSegment) -> Unit,
    onSelectEpisode: (Episode) -> Unit,
    onOpenEpisodesSheet: () -> Unit,
    onOpenSourcesSheet: () -> Unit,
    onOpenAudioSubtitlesSheet: () -> Unit,
    hindiDubActive: Boolean = false,
    onOpenAiDubSheet: () -> Unit = {},
    onOpenSpeedSheet: () -> Unit,
    onCycleAspectRatio: () -> Unit,
    onToggleAutoPlayNext: (Boolean) -> Unit,
    onEnterPip: () -> Unit,
    onInteract: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isLandscapeMode by remember(initialLandscape) { mutableStateOf(initialLandscape) }

    // Synchronize Activity orientation and immersive system bars with the active mode
    DisposableEffect(activity, isLandscapeMode) {
        val window = activity?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        controller?.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        if (isLandscapeMode) {
            controller?.hide(WindowInsetsCompat.Type.systemBars())
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            controller?.show(WindowInsetsCompat.Type.systemBars())
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }

        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    AnimatedContent(
        targetState = isLandscapeMode,
        transitionSpec = {
            (fadeIn(tween(220, easing = FastOutSlowInEasing)) + scaleIn(initialScale = 0.97f))
                .togetherWith(fadeOut(tween(170, easing = FastOutSlowInEasing)) + scaleOut(targetScale = 0.98f))
        },
        label = "kestrelPlayerOrientationMode",
        modifier = modifier.fillMaxSize()
    ) { landscape ->
        if (landscape) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .pointerInput(Unit) {
                        detectTapGestures(onTap = { onToggleControls() })
                    }
            ) {
                videoSurface()

                KestrelCinemaPlayerHud(
                    visible = controlsVisible,
                    isLocked = isControlsLocked,
                    session = session,
                    playerCust = playerCust,
                    isPlaying = isPlaying,
                    positionMs = positionMs,
                    durationMs = durationMs,
                    playbackSpeed = playbackSpeed,
                    aspectLabel = aspectLabel,
                    activeAudioLabel = activeAudioLabel,
                    activeSubtitleLabel = activeSubtitleLabel,
                    hasPreviousEpisode = previousEpisode != null,
                    hasNextEpisode = nextEpisode != null,
                    activeSkipSegment = activeSkipSegment,
                    onBack = onBack,
                    onSwitchToPortrait = { isLandscapeMode = false },
                    onToggleLock = onToggleLock,
                    onTogglePlayPause = onTogglePlayPause,
                    onSeekByMs = onSeekByMs,
                    onSeekToFraction = onSeekToFraction,
                    onSkipSegment = onSkipSegment,
                    onPreviousEpisode = { previousEpisode?.let(onSelectEpisode) },
                    onNextEpisode = { nextEpisode?.let(onSelectEpisode) },
                    onOpenEpisodesSheet = onOpenEpisodesSheet,
                    onOpenSourcesSheet = onOpenSourcesSheet,
                    onOpenAudioSubtitlesSheet = onOpenAudioSubtitlesSheet,
                    hindiDubActive = hindiDubActive,
                    onOpenAiDubSheet = onOpenAiDubSheet,
                    onOpenSpeedSheet = onOpenSpeedSheet,
                    onCycleAspectRatio = onCycleAspectRatio,
                    onEnterPip = onEnterPip,
                    onInteract = onInteract
                )
            }
        } else {
            KestrelPortraitPlayerUi(
                session = session,
                isPlaying = isPlaying,
                isBuffering = isBuffering,
                isMuted = isMuted,
                controlsVisible = controlsVisible,
                positionMs = positionMs,
                durationMs = durationMs,
                playbackSpeed = playbackSpeed,
                aspectLabel = aspectLabel,
                activeAudioLabel = activeAudioLabel,
                activeSubtitleLabel = activeSubtitleLabel,
                nextEpisode = nextEpisode,
                autoPlayNext = autoPlayNext,
                videoSurface = videoSurface,
                onToggleControls = onToggleControls,
                onBack = onBack,
                onEnterLandscape = { isLandscapeMode = true },
                onTogglePlayPause = onTogglePlayPause,
                onToggleMute = onToggleMute,
                onSeekByMs = onSeekByMs,
                onSeekToFraction = onSeekToFraction,
                onOpenSourcesSheet = onOpenSourcesSheet,
                onOpenAudioSubtitlesSheet = onOpenAudioSubtitlesSheet,
                onOpenSpeedSheet = onOpenSpeedSheet,
                onCycleAspectRatio = onCycleAspectRatio,
                onToggleAutoPlayNext = onToggleAutoPlayNext,
                onSelectEpisode = onSelectEpisode
            )
        }
    }
}
