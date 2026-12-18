// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Forward10
import androidx.compose.material.icons.outlined.FullscreenExit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.PictureInPictureAlt
import androidx.compose.material.icons.outlined.Replay10
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.StayCurrentPortrait
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.VideoLibrary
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kestrel.core.designsystem.KestrelTheme
import com.kestrel.core.designsystem.computeOnAccent
import com.kestrel.core.designsystem.kestrelButtonSpring
import com.kestrel.core.designsystem.kestrelPlayerHudEnterTransition
import com.kestrel.core.designsystem.kestrelPlayerHudExitTransition
import com.kestrel.core.designsystem.parseHexColorOrNull
import com.kestrel.core.designsystem.transparentPlayerGlass
import com.kestrel.core.preferences.AtelierHudZone
import com.kestrel.core.preferences.AtelierPlayerHudPreset
import com.kestrel.core.preferences.AtelierSeekTrackStyle
import com.kestrel.core.preferences.KestrelAtelierStore
import com.kestrel.domain.model.PlayerCustomizationSettings
import com.kestrel.domain.playback.PlaybackSession
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * New Kestrel Fullscreen Landscape Cinema Player HUD.
 * Intentionally avoids copying reference colors, icons, or icon placements:
 * - Uses [KestrelTheme.colors.accent] / [KestrelTheme.colors.onAccent]
 * - Rearranged Top Bar: Left (Back + Portrait switch), Center (Floating Frosted Title/Stream pill), Right (Lock + Live Clock)
 * - Rearranged Split Bottom Dock: Left (Episodes, Audio & CC, Server/Quality) / Right (Speed, Aspect, PiP, Portrait)
 */
@Composable
fun KestrelCinemaPlayerHud(
    visible: Boolean,
    isLocked: Boolean,
    session: PlaybackSession,
    playerCust: PlayerCustomizationSettings,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    playbackSpeed: Float,
    aspectLabel: String,
    activeAudioLabel: String,
    activeSubtitleLabel: String,
    hasPreviousEpisode: Boolean,
    hasNextEpisode: Boolean,
    activeSkipSegment: SkipSegment?,
    onBack: () -> Unit,
    onSwitchToPortrait: () -> Unit,
    onToggleLock: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekByMs: (Long) -> Unit,
    onSeekToFraction: (Float) -> Unit,
    onSkipSegment: (SkipSegment) -> Unit,
    onPreviousEpisode: () -> Unit,
    onNextEpisode: () -> Unit,
    onOpenEpisodesSheet: () -> Unit,
    onOpenSourcesSheet: () -> Unit,
    onOpenAudioSubtitlesSheet: () -> Unit,
    hindiDubActive: Boolean = false,
    onOpenAiDubSheet: () -> Unit = {},
    onOpenSpeedSheet: () -> Unit,
    onCycleAspectRatio: () -> Unit,
    onEnterPip: () -> Unit,
    onInteract: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KestrelTheme.colors
    val atelier by KestrelAtelierStore.state.collectAsStateWithLifecycle()
    val deck = atelier.cinemaDeck
    val hudAccent = when (deck.hudPreset) {
        AtelierPlayerHudPreset.KIZAKU_AIR -> colors.accent
        AtelierPlayerHudPreset.MINIMAL_LINE -> Color(0xFFE2E8F0)
        AtelierPlayerHudPreset.THEATER_PRO -> Color(0xFFF59E0B)
        AtelierPlayerHudPreset.COMPACT_TOUCH -> Color(0xFF38BDF8)
        AtelierPlayerHudPreset.CUSTOM_JSON -> parseHexColorOrNull(deck.customAccentHex) ?: colors.accent
    }
    val hudOnAccent = computeOnAccent(hudAccent)
    val seekJumpMs = (deck.doubleTapJumpSeconds.coerceIn(3, 60) * 1_000L)
    val trackHeightDp = if (deck.overrideThemeTrack) {
        when (deck.seekTrackStyle) {
            AtelierSeekTrackStyle.CAPSULE_BAR -> 6.5f
            AtelierSeekTrackStyle.SLIM_NEEDLE -> 3.5f
            AtelierSeekTrackStyle.GLOW_WAVE -> 5.5f
            AtelierSeekTrackStyle.SEGMENTED_CHAPTER -> 7.0f
        }
    } else {
        playerCust.progressBarThicknessDp.coerceIn(3.5f, 8f)
    }
    val details = session.details
    val ep = session.selectedEpisode

    fun zoneOf(key: String, defaultZone: AtelierHudZone): AtelierHudZone =
        deck.hudButtonZones[key.uppercase()] ?: defaultZone

    var clockText by remember { mutableStateOf(currentClock24h()) }
    LaunchedEffect(Unit) {
        while (true) {
            clockText = currentClock24h()
            delay(15_000L)
        }
    }

    val progressFraction = if (durationMs > 0L) {
        (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    // Locked-state floating unlock pill
    if (isLocked) {
        AnimatedVisibility(
            visible = visible,
            enter = kestrelPlayerHudEnterTransition(),
            exit = kestrelPlayerHudExitTransition(),
            modifier = modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .height(42.dp)
                        .clip(CircleShape)
                        .transparentPlayerGlass(cornerRadius = 50.dp, elevated = true)
                        .kestrelButtonSpring(glowColor = colors.accent) {
                            onInteract()
                            onToggleLock()
                        }
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LockOpen,
                        contentDescription = "Unlock player controls",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Unlock",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
        return
    }

    AnimatedVisibility(
        visible = visible,
        enter = if (deck.animateHudOverlay) kestrelPlayerHudEnterTransition() else EnterTransition.None,
        exit = if (deck.animateHudOverlay) kestrelPlayerHudExitTransition() else ExitTransition.None,
        modifier = modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color(0xBC000000),
                        0.28f to Color(0x16000000),
                        0.70f to Color(0x1E000000),
                        1f to Color(0xDC000000)
                    )
                )
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            // 1. TOP THEATER HEADER (Rearranged Kestrel Layout + Live Zone Placement)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left: Exit + Portrait Mode Switch (when placed in TOP_BAR)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CinemaGlassCircleButton(
                        icon = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Exit player",
                        onClick = {
                            onInteract()
                            onBack()
                        }
                    )

                    if (zoneOf("portrait", AtelierHudZone.TOP_BAR) == AtelierHudZone.TOP_BAR) {
                        Row(
                            modifier = Modifier
                                .height(42.dp)
                                .clip(CircleShape)
                                .transparentPlayerGlass(cornerRadius = 50.dp)
                                .kestrelButtonSpring(glowColor = hudAccent) {
                                    onInteract()
                                    onSwitchToPortrait()
                                }
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.StayCurrentPortrait,
                                contentDescription = "Portrait player view",
                                tint = Color.White,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = "Portrait",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // Center: Floating Frosted Title + Episode + Active Stream Pill
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .padding(horizontal = 14.dp)
                        .widthIn(max = 380.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .transparentPlayerGlass(cornerRadius = 18.dp)
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = buildString {
                            append(details.title)
                            ep?.episodeNumber?.let { append(" · Ep. $it") }
                        },
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = listOfNotNull(
                            ep?.name?.takeIf { it.isNotBlank() },
                            session.selectedSource.qualityLabel.ifBlank { "Auto" },
                            activeAudioLabel
                        ).joinToString(" · "),
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Right: Lock + any controls routed to TOP_BAR + Clock
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (zoneOf("pip", AtelierHudZone.BOTTOM_RIGHT) == AtelierHudZone.TOP_BAR) {
                        CinemaGlassCircleButton(
                            icon = Icons.Outlined.PictureInPictureAlt,
                            contentDescription = "Picture in Picture",
                            onClick = {
                                onInteract()
                                onEnterPip()
                            }
                        )
                    }
                    if (zoneOf("lock", AtelierHudZone.TOP_BAR) == AtelierHudZone.TOP_BAR) {
                        CinemaGlassCircleButton(
                            icon = Icons.Outlined.Lock,
                            contentDescription = "Lock controls",
                            onClick = {
                                onInteract()
                                onToggleLock()
                            }
                        )
                    }
                    Box(
                        modifier = Modifier
                            .height(42.dp)
                            .clip(CircleShape)
                            .transparentPlayerGlass(cornerRadius = 50.dp)
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = clockText,
                            color = Color.White.copy(alpha = 0.92f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // 2. CENTER TRANSPORT CLUSTER (Honors PlayerCustomizationSettings)
            val iconScale = playerCust.iconScale.coerceIn(0.85f, 1.35f)
            Row(
                modifier = Modifier.align(Alignment.Center),
                horizontalArrangement = Arrangement.spacedBy(22.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (playerCust.showNextPrevious) {
                    CinemaGlassCircleButton(
                        icon = Icons.Outlined.ChevronLeft,
                        contentDescription = "Previous episode",
                        enabled = hasPreviousEpisode,
                        sizeDp = (44f * iconScale).toInt(),
                        onClick = {
                            onInteract()
                            onPreviousEpisode()
                        }
                    )
                }

                if (playerCust.showSkipButtons) {
                    CinemaGlassCircleButton(
                        icon = Icons.Outlined.Replay10,
                        contentDescription = "Rewind ${deck.doubleTapJumpSeconds} seconds",
                        sizeDp = (48f * iconScale).toInt(),
                        onClick = {
                            onInteract()
                            onSeekByMs(-seekJumpMs)
                        }
                    )
                }

                Box(
                    modifier = Modifier
                        .size((66f * iconScale).dp)
                        .clip(CircleShape)
                        .background(hudAccent)
                        .border(2.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                        .kestrelButtonSpring(glowColor = Color.White) {
                            onInteract()
                            onTogglePlayPause()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = hudOnAccent,
                        modifier = Modifier.size((34f * iconScale).dp)
                    )
                }

                if (playerCust.showSkipButtons) {
                    CinemaGlassCircleButton(
                        icon = Icons.Outlined.Forward10,
                        contentDescription = "Forward ${deck.doubleTapJumpSeconds} seconds",
                        sizeDp = (48f * iconScale).toInt(),
                        onClick = {
                            onInteract()
                            onSeekByMs(seekJumpMs)
                        }
                    )
                }

                if (playerCust.showNextPrevious) {
                    CinemaGlassCircleButton(
                        icon = Icons.Outlined.ChevronRight,
                        contentDescription = "Next episode",
                        enabled = hasNextEpisode,
                        sizeDp = (44f * iconScale).toInt(),
                        onClick = {
                            onInteract()
                            onNextEpisode()
                        }
                    )
                }
            }

            // 3. BOTTOM TIMELINE + REARRANGED SPLIT CONTROL DOCK
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (activeSkipSegment != null) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .clip(CircleShape)
                                .transparentPlayerGlass(cornerRadius = 50.dp, elevated = true)
                                .border(1.dp, colors.accent.copy(alpha = 0.72f), CircleShape)
                                .kestrelButtonSpring(glowColor = colors.accent) {
                                    onInteract()
                                    onSkipSegment(activeSkipSegment)
                                }
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = activeSkipSegment.label,
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Scrubber + Elapsed / Remaining Clock
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    KestrelInteractiveSeekTrack(
                        fraction = progressFraction,
                        accentColor = hudAccent,
                        trackHeightDp = trackHeightDp,
                        onSeekToFraction = { frac ->
                            onInteract()
                            onSeekToFraction(frac)
                        }
                    )

                    if (playerCust.showTimeOnSeek) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = formatKestrelClock(positionMs),
                                color = Color.White.copy(alpha = 0.90f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "-${formatKestrelClock((durationMs - positionMs).coerceAtLeast(0L))} / ${formatKestrelClock(durationMs)}",
                                color = Color.White.copy(alpha = 0.76f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                // Split Frosted Control Dock (Honors Playback HUD Studio button zone assignments)
                val renderDockZone: @Composable (AtelierHudZone) -> Unit = { targetZone ->
                    if (details.episodes.size > 1 && zoneOf("episodes", AtelierHudZone.BOTTOM_LEFT) == targetZone) {
                        CinemaDeckChip(
                            icon = Icons.Outlined.VideoLibrary,
                            label = "Episodes",
                            onClick = {
                                onInteract()
                                onOpenEpisodesSheet()
                            }
                        )
                    }
                    if (zoneOf("audio_cc", AtelierHudZone.BOTTOM_LEFT) == targetZone) {
                        CinemaDeckChip(
                            icon = Icons.Outlined.Subtitles,
                            label = if (activeSubtitleLabel.equals("Off", ignoreCase = true)) {
                                "Audio & CC"
                            } else {
                                "CC · $activeSubtitleLabel"
                            },
                            onClick = {
                                onInteract()
                                onOpenAudioSubtitlesSheet()
                            }
                        )
                    }
                    if (zoneOf("ai_dub", AtelierHudZone.BOTTOM_LEFT) == targetZone) {
                        CinemaDeckChip(
                            icon = Icons.Outlined.RecordVoiceOver,
                            label = if (hindiDubActive) "Hindi Dub · ON" else "AI Dub",
                            onClick = {
                                onInteract()
                                onOpenAiDubSheet()
                            }
                        )
                    }
                    if (zoneOf("server", AtelierHudZone.BOTTOM_LEFT) == targetZone) {
                        CinemaDeckChip(
                            icon = Icons.Outlined.Dns,
                            label = session.selectedSource.qualityLabel.ifBlank { "Server" },
                            onClick = {
                                onInteract()
                                onOpenSourcesSheet()
                            }
                        )
                    }
                    if (zoneOf("speed", AtelierHudZone.BOTTOM_RIGHT) == targetZone) {
                        CinemaDeckChip(
                            icon = Icons.Outlined.Speed,
                            label = if (playbackSpeed == 1.0f) "1.0x" else "${playbackSpeed}x",
                            onClick = {
                                onInteract()
                                onOpenSpeedSheet()
                            }
                        )
                    }
                    if (zoneOf("aspect", AtelierHudZone.BOTTOM_RIGHT) == targetZone) {
                        CinemaDeckChip(
                            icon = Icons.Outlined.AspectRatio,
                            label = aspectLabel,
                            onClick = {
                                onInteract()
                                onCycleAspectRatio()
                            }
                        )
                    }
                    if (zoneOf("lock", AtelierHudZone.TOP_BAR) == targetZone) {
                        CinemaDeckIconOnly(
                            icon = Icons.Outlined.Lock,
                            contentDescription = "Lock controls",
                            onClick = {
                                onInteract()
                                onToggleLock()
                            }
                        )
                    }
                    if (zoneOf("pip", AtelierHudZone.BOTTOM_RIGHT) == targetZone) {
                        CinemaDeckIconOnly(
                            icon = Icons.Outlined.PictureInPictureAlt,
                            contentDescription = "Picture in Picture",
                            onClick = {
                                onInteract()
                                onEnterPip()
                            }
                        )
                    }
                    if (zoneOf("portrait", AtelierHudZone.TOP_BAR) == targetZone) {
                        CinemaDeckIconOnly(
                            icon = Icons.Outlined.FullscreenExit,
                            contentDescription = "Exit to portrait player",
                            onClick = {
                                onInteract()
                                onSwitchToPortrait()
                            }
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .transparentPlayerGlass(cornerRadius = 18.dp)
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left Cluster
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        renderDockZone(AtelierHudZone.BOTTOM_LEFT)
                    }

                    // Right Cluster
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        renderDockZone(AtelierHudZone.BOTTOM_RIGHT)
                    }
                }
            }
        }
    }
}

@Composable
private fun CinemaGlassCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    sizeDp: Int = 42
) {
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .transparentPlayerGlass(cornerRadius = 50.dp)
            .kestrelButtonSpring(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White.copy(alpha = if (enabled) 0.96f else 0.34f),
            modifier = Modifier.size((sizeDp * 0.48f).dp)
        )
    }
}

@Composable
private fun CinemaDeckChip(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val colors = KestrelTheme.colors
    Row(
        modifier = Modifier
            .height(36.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.10f))
            .kestrelButtonSpring(glowColor = colors.accent, onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun CinemaDeckIconOnly(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    val colors = KestrelTheme.colors
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.10f))
            .kestrelButtonSpring(glowColor = colors.accent, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(17.dp)
        )
    }
}

private fun currentClock24h(): String =
    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
