// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.music.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Lyrics
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.OndemandVideo
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.RepeatOne
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.media3.common.util.UnstableApi
import coil3.compose.AsyncImage
import com.kestrel.core.designsystem.TvModalFocusScope
import com.kestrel.core.designsystem.rememberKestrelTvImageRequest
import com.kestrel.core.designsystem.tvFocusable
import com.kestrel.feature.music.model.EqPreset
import com.kestrel.feature.music.model.LyricsState
import com.kestrel.feature.music.model.MusicPlayerUiState
import com.kestrel.feature.music.model.MusicRepeatMode
import com.kestrel.feature.music.model.MusicTrack
import com.kestrel.feature.music.model.upgradeMusicArtworkUrl
import com.kestrel.feature.music.player.MusicPlaybackController
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class TvMusicOverlayMode {
    NONE,
    QUEUE,
    VOLUME_EQ
}

/**
 * TV Music Player UI:
 * 1) Coverflow Now Playing Stage:
 *    - Top floating glass segmented pill: [((•)) NOW PLAYING | 🎵 Audio / Video]
 *    - 5-card 3D perspective Coverflow carousel centered on the playing track
 *    - Bottom frosted glass pill bar: Prev/Play-Pause/Next, inset track capsule + scrubber, Lyrics/Queue/Volume
 * 2) Synced Lyrics Stage (toggled cleanly by the Lyrics icon):
 *    - Left large rounded album cover + Title + Artist + Album + LYRICS SYNCED badge
 *    - Right auto-scrolling synchronized lyrics with luminous active lines & click-to-seek
 *    - Bottom frosted glass pill bar with "Title — Artist" + flanked time scrubber
 * Heavily optimized for Android TV: zero Modifier.blur(), GPU-only transforms.
 */
@OptIn(UnstableApi::class)
@Composable
fun TvMusicPlayerScreen(
    controller: MusicPlaybackController,
    playerState: MusicPlayerUiState,
    lyricsState: LyricsState,
    onDismiss: () -> Unit
) {
    val track = playerState.currentTrack ?: return
    var showLyricsStage by remember { mutableStateOf(false) }
    var overlayMode by remember { mutableStateOf(TvMusicOverlayMode.NONE) }

    val playPauseFocus = remember { FocusRequester() }
    val overlayInitialFocus = remember { FocusRequester() }

    val highResArtworkUrl = remember(track.thumbnailUrl) {
        upgradeMusicArtworkUrl(track.thumbnailUrl, 900)
    }

    LaunchedEffect(playerState.statusNotice) {
        if (playerState.statusNotice != null) {
            delay(2_400L)
            controller.clearStatusNotice()
        }
    }

    LaunchedEffect(overlayMode) {
        if (overlayMode == TvMusicOverlayMode.NONE) {
            delay(50L)
            runCatching { playPauseFocus.requestFocus() }
        }
    }

    BackHandler {
        when {
            overlayMode != TvMusicOverlayMode.NONE -> overlayMode = TvMusicOverlayMode.NONE
            showLyricsStage -> showLyricsStage = false
            else -> onDismiss()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0E1013))
            .onPreviewKeyEvent { ev ->
                if (ev.type == KeyEventType.KeyDown && overlayMode == TvMusicOverlayMode.NONE) {
                    when (ev.key) {
                        Key.MediaPlayPause, Key.MediaPlay, Key.MediaPause -> {
                            controller.togglePlayPause()
                            true
                        }
                        Key.MediaNext -> {
                            controller.skipNext()
                            true
                        }
                        Key.MediaPrevious -> {
                            controller.skipPrevious()
                            true
                        }
                        else -> false
                    }
                } else {
                    false
                }
            }
    ) {
        // 1. Atmospheric TV-safe Backdrop (low-res downsampled art + radial dark scrim — ZERO Modifier.blur)
        if (playerState.isVideoMode && !showLyricsStage) {
            MusicVideoSurface(
                exoPlayer = controller.exoPlayer,
                centerCrop = true,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Black.copy(alpha = 0.56f),
                                0.30f to Color.Black.copy(alpha = 0.12f),
                                0.72f to Color.Black.copy(alpha = 0.24f),
                                1.0f to Color.Black.copy(alpha = 0.88f)
                            )
                        )
                    )
            )
        } else {
            val ambientReq = rememberKestrelTvImageRequest(
                url = highResArtworkUrl,
                headers = emptyMap(),
                width = 180,
                height = 180,
                fastScroll = false
            )
            if (ambientReq != null) {
                AsyncImage(
                    model = ambientReq,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alpha = 0.24f,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color(0x66272B30),
                                Color(0xD9111317),
                                Color(0xF5090B0E)
                            )
                        )
                    )
            )
        }

        // 2. Main Foreground Stage (Coverflow Now Playing <-> Synced Lyrics)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 36.dp, vertical = 26.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            if (!showLyricsStage) {
                // TOP CENTERED PILL: [((•)) NOW PLAYING | 🎵 Audio]
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TvMusicTopModePill(
                        isVideoMode = playerState.isVideoMode,
                        hasVideoStream = playerState.hasVideoStream,
                        onSelectAudio = {
                            if (playerState.isVideoMode) controller.setVideoMode(false)
                        },
                        onToggleMode = {
                            if (playerState.hasVideoStream || playerState.isVideoMode) {
                                controller.toggleVideoMode()
                            } else {
                                overlayMode = TvMusicOverlayMode.VOLUME_EQ
                            }
                        }
                    )
                }

                // CENTER 3D COVERFLOW CAROUSEL (or clean video view when in Video mode)
                if (playerState.isVideoMode) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        if (playerState.isResolvingVideo || playerState.isBuffering) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                } else {
                    TvMusicCoverflowStage(
                        currentTrack = track,
                        queue = playerState.queue,
                        queueIndex = playerState.queueIndex,
                        onSelectQueueIndex = { idx ->
                            if (idx != playerState.queueIndex) {
                                controller.playFromQueueIndex(idx)
                            } else {
                                controller.togglePlayPause()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                }
            } else {
                // SYNCED LYRICS STAGE (Left large cover + metadata + LYRICS SYNCED | Right auto-scrolling lyrics)
                TvMusicSyncedLyricsStage(
                    track = track,
                    highResArtworkUrl = highResArtworkUrl,
                    positionMs = playerState.positionMs,
                    lyricsState = lyricsState,
                    onSeekTo = controller::seekTo,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 14.dp)
                )
            }

            // 3. BOTTOM FLOATING FROSTED GLASS PILL BAR (matches both screenshots)
            TvMusicBottomGlassDock(
                track = track,
                artworkUrl = highResArtworkUrl,
                isPlaying = playerState.isPlaying,
                isBuffering = playerState.isBuffering || playerState.isResolvingStream,
                positionMs = playerState.positionMs,
                durationMs = playerState.durationMs,
                isLyricsMode = showLyricsStage,
                isQueueOpen = overlayMode == TvMusicOverlayMode.QUEUE,
                isVolumeOpen = overlayMode == TvMusicOverlayMode.VOLUME_EQ,
                playPauseFocus = playPauseFocus,
                onPrevious = controller::skipPrevious,
                onTogglePlayPause = controller::togglePlayPause,
                onNext = controller::skipNext,
                onSeekTo = controller::seekTo,
                onToggleLyrics = { showLyricsStage = !showLyricsStage },
                onOpenQueue = { overlayMode = TvMusicOverlayMode.QUEUE },
                onOpenVolumeEq = { overlayMode = TvMusicOverlayMode.VOLUME_EQ }
            )
        }

        // Subtle floating notice toast if controller emits a status notice
        AnimatedVisibility(
            visible = !playerState.statusNotice.isNullOrBlank(),
            enter = fadeIn(tween(140)),
            exit = fadeOut(tween(180)),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 26.dp, end = 36.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0xCC181B22))
                    .border(1.dp, Color.White.copy(alpha = 0.24f), CircleShape)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = playerState.statusNotice.orEmpty(),
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // 4. Right-Side Glass Overlays for Queue & Volume/EQ
        AnimatedVisibility(
            visible = overlayMode != TvMusicOverlayMode.NONE,
            enter = fadeIn(tween(140)),
            exit = fadeOut(tween(150)),
            modifier = Modifier.fillMaxSize()
        ) {
            TvModalFocusScope(
                modifier = Modifier.fillMaxSize(),
                initialFocus = overlayInitialFocus,
                onDismissRequest = { overlayMode = TvMusicOverlayMode.NONE },
                useDialogWindow = false
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.54f))
                        .padding(28.dp),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    when (overlayMode) {
                        TvMusicOverlayMode.QUEUE -> TvMusicQueueGlassPanel(
                            queue = playerState.queue,
                            queueIndex = playerState.queueIndex,
                            shuffleEnabled = playerState.shuffleEnabled,
                            repeatMode = playerState.repeatMode,
                            initialFocus = overlayInitialFocus,
                            onSelectTrack = { idx ->
                                controller.playFromQueueIndex(idx)
                                overlayMode = TvMusicOverlayMode.NONE
                            },
                            onToggleShuffle = controller::toggleShuffle,
                            onCycleRepeat = controller::cycleRepeatMode,
                            onClose = { overlayMode = TvMusicOverlayMode.NONE }
                        )

                        TvMusicOverlayMode.VOLUME_EQ -> TvMusicVolumeEqGlassPanel(
                            volumeLevel = playerState.volumeLevel,
                            eqPreset = playerState.eqPreset,
                            initialFocus = overlayInitialFocus,
                            onChangeVolume = controller::setVolumeLevel,
                            onSelectPreset = controller::selectEqPreset,
                            onClose = { overlayMode = TvMusicOverlayMode.NONE }
                        )

                        TvMusicOverlayMode.NONE -> Unit
                    }
                }
            }
        }
    }
}

@Composable
private fun TvMusicTopModePill(
    isVideoMode: Boolean,
    hasVideoStream: Boolean,
    onSelectAudio: () -> Unit,
    onToggleMode: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(Color(0x8C23252A))
            .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        var nowFocused by remember { mutableStateOf(false) }
        Row(
            modifier = Modifier
                .onFocusChanged { nowFocused = it.isFocused || it.hasFocus }
                .tvFocusable(
                    shape = CircleShape,
                    focusedScale = 1.03f,
                    focusedBorderColor = Color.White,
                    unfocusedBorderColor = Color.Transparent,
                    focusedBackground = Color.White,
                    unfocusedBackground = if (!isVideoMode) Color.White.copy(alpha = 0.16f) else Color.Transparent,
                    onClick = onSelectAudio
                )
                .padding(horizontal = 16.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.GraphicEq,
                contentDescription = null,
                tint = if (nowFocused) Color.Black else Color.White,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "NOW PLAYING",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                color = if (nowFocused) Color.Black else Color.White
            )
        }

        var audioFocused by remember { mutableStateOf(false) }
        Row(
            modifier = Modifier
                .onFocusChanged { audioFocused = it.isFocused || it.hasFocus }
                .tvFocusable(
                    shape = CircleShape,
                    focusedScale = 1.03f,
                    focusedBorderColor = Color.White,
                    unfocusedBorderColor = Color.Transparent,
                    focusedBackground = Color.White,
                    unfocusedBackground = if (isVideoMode) Color.White.copy(alpha = 0.16f) else Color.Transparent,
                    onClick = onToggleMode
                )
                .padding(horizontal = 16.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = if (isVideoMode) Icons.Outlined.OndemandVideo else Icons.Outlined.MusicNote,
                contentDescription = null,
                tint = when {
                    audioFocused -> Color.Black
                    isVideoMode -> Color.White
                    else -> Color.White.copy(alpha = 0.78f)
                },
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = if (isVideoMode) "Video" else if (hasVideoStream) "Audio" else "Audio",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = when {
                    audioFocused -> Color.Black
                    isVideoMode -> Color.White
                    else -> Color.White.copy(alpha = 0.80f)
                }
            )
        }
    }
}

@Composable
private fun TvMusicCoverflowStage(
    currentTrack: MusicTrack,
    queue: List<MusicTrack>,
    queueIndex: Int,
    onSelectQueueIndex: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val safeQueue = remember(queue, currentTrack) {
        if (queue.isNotEmpty()) queue else listOf(currentTrack)
    }
    val safeCenter = remember(safeQueue, queueIndex, currentTrack) {
        when {
            queueIndex in safeQueue.indices -> queueIndex
            else -> safeQueue.indexOfFirst { it.videoId == currentTrack.videoId }.coerceAtLeast(0)
        }
    }
    val density = LocalDensity.current.density

    // Build visible 5-slot carousel (-2, -1, 0, +1, +2)
    val slots = remember(safeQueue, safeCenter) {
        listOf(-2, -1, 0, 1, 2).mapNotNull { offset ->
            val idx = safeCenter + offset
            if (idx in safeQueue.indices) offset to (idx to safeQueue[idx]) else null
        }
    }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        slots.forEach { (offset, pair) ->
            val (idx, item) = pair
            val absOffset = abs(offset)
            val isCenter = offset == 0
            val cardWidth = when (absOffset) {
                0 -> 252.dp
                1 -> 212.dp
                else -> 178.dp
            }
            val cardHeight = when (absOffset) {
                0 -> 318.dp
                1 -> 270.dp
                else -> 230.dp
            }
            val xShift = when (offset) {
                -2 -> (-344).dp
                -1 -> (-196).dp
                0 -> 0.dp
                1 -> 196.dp
                else -> 344.dp
            }
            val rotY = when (offset) {
                -2 -> 24f
                -1 -> 14f
                0 -> 0f
                1 -> -14f
                else -> -24f
            }
            val cardAlpha = when (absOffset) {
                0 -> 1f
                1 -> 0.88f
                else -> 0.68f
            }
            val zOrder = when (absOffset) {
                0 -> 3f
                1 -> 2f
                else -> 1f
            }

            var focused by remember(item.videoId, idx) { mutableStateOf(false) }
            val shape = RoundedCornerShape(18.dp)
            val artUrl = remember(item.thumbnailUrl) {
                upgradeMusicArtworkUrl(item.thumbnailUrl, if (isCenter) 720 else 420)
            }

            Column(
                modifier = Modifier
                    .zIndex(if (focused) 5f else zOrder)
                    .offset(x = xShift)
                    .width(cardWidth)
                    .height(cardHeight)
                    .graphicsLayer {
                        rotationY = if (focused) 0f else rotY
                        cameraDistance = 14f * density
                        alpha = if (focused) 1f else cardAlpha
                    }
                    .onFocusChanged { focused = it.isFocused || it.hasFocus }
                    .tvFocusable(
                        shape = shape,
                        focusedScale = 1.05f,
                        focusedBorderColor = Color.White,
                        unfocusedBorderColor = if (isCenter) {
                            Color.White.copy(alpha = 0.44f)
                        } else {
                            Color.White.copy(alpha = 0.22f)
                        },
                        focusedBorderWidth = 2.dp,
                        unfocusedBorderWidth = 1.dp,
                        focusedBackground = Color(0xD6262931),
                        unfocusedBackground = Color(0xB81B1D23),
                        onClick = { onSelectQueueIndex(idx) }
                    )
                    .padding(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF12141A)),
                    contentAlignment = Alignment.Center
                ) {
                    val req = rememberKestrelTvImageRequest(
                        url = artUrl,
                        headers = emptyMap(),
                        width = if (isCenter) 600 else 360,
                        height = if (isCenter) 600 else 360,
                        fastScroll = false
                    )
                    if (req != null) {
                        AsyncImage(
                            model = req,
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.MusicNote,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.4f),
                            modifier = Modifier.size(44.dp)
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = item.title,
                        fontSize = if (isCenter) 16.sp else 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = item.artist,
                        fontSize = if (isCenter) 12.sp else 10.sp,
                        fontWeight = FontWeight.Normal,
                        color = Color.White.copy(alpha = 0.72f),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun TvMusicSyncedLyricsStage(
    track: MusicTrack,
    highResArtworkUrl: String,
    positionMs: Long,
    lyricsState: LyricsState,
    onSeekTo: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val synced = lyricsState.syncedLines
    val activeLineIndex = remember(synced, positionMs) {
        if (synced.isEmpty()) -1
        else {
            var idx = -1
            for (i in synced.indices) {
                if (synced[i].timestampMs <= positionMs + 250L) {
                    idx = i
                } else {
                    break
                }
            }
            idx.coerceAtLeast(0)
        }
    }
    val lyricsListState = rememberLazyListState()

    LaunchedEffect(activeLineIndex) {
        if (activeLineIndex >= 0 && synced.isNotEmpty()) {
            val target = (activeLineIndex - 2).coerceAtLeast(0)
            lyricsListState.animateScrollToItem(target)
        }
    }

    val activeGlow = remember {
        Shadow(
            color = Color.White.copy(alpha = 0.45f),
            offset = Offset.Zero,
            blurRadius = 14f
        )
    }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(44.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // LEFT COLUMN: Large Square Album Art + Track Metadata + LYRICS SYNCED badge
        Column(
            modifier = Modifier
                .width(292.dp)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.Start
        ) {
            Box(
                modifier = Modifier
                    .size(274.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFF171A20))
                    .border(1.5.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(22.dp))
                    .padding(6.dp)
            ) {
                val artReq = rememberKestrelTvImageRequest(
                    url = highResArtworkUrl,
                    headers = emptyMap(),
                    width = 640,
                    height = 640,
                    fastScroll = false
                )
                if (artReq != null) {
                    AsyncImage(
                        model = artReq,
                        contentDescription = track.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(17.dp))
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = track.title,
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = track.artist,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White.copy(alpha = 0.82f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!track.albumTitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "Album • ${track.albumTitle}",
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.56f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            val badgeText = when {
                lyricsState.isLoading -> "SYNCING LYRICS"
                synced.isNotEmpty() -> "LYRICS SYNCED"
                !lyricsState.plainLyrics.isNullOrBlank() -> "LYRICS"
                else -> "AUDIO ONLY"
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(1.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = badgeText,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.9.sp,
                    color = Color.White.copy(alpha = 0.86f)
                )
            }
        }

        // RIGHT COLUMN: Auto-Scrolling Synchronized Lyrics
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            contentAlignment = Alignment.CenterStart
        ) {
            when {
                lyricsState.isLoading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "Loading synced lyrics...",
                            fontSize = 18.sp,
                            color = Color.White.copy(alpha = 0.72f)
                        )
                    }
                }

                synced.isNotEmpty() -> {
                    LazyColumn(
                        state = lyricsListState,
                        contentPadding = PaddingValues(vertical = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(synced, key = { idx, line -> "${line.timestampMs}_$idx" }) { idx, line ->
                            val isActive = idx == activeLineIndex
                            val isNearActive = idx == activeLineIndex + 1 && line.text.length < 44
                            var focused by remember { mutableStateOf(false) }

                            Text(
                                text = line.text.ifBlank { "•••" },
                                style = TextStyle(
                                    fontSize = if (isActive) 26.sp else 20.sp,
                                    lineHeight = if (isActive) 34.sp else 27.sp,
                                    fontWeight = if (isActive || focused) FontWeight.Bold else FontWeight.Medium,
                                    color = when {
                                        focused -> Color.White
                                        isActive -> Color.White
                                        idx < activeLineIndex -> Color.White.copy(alpha = 0.42f)
                                        isNearActive -> Color.White.copy(alpha = 0.68f)
                                        else -> Color.White.copy(alpha = 0.54f)
                                    },
                                    shadow = if (isActive) activeGlow else null
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged { focused = it.isFocused || it.hasFocus }
                                    .tvFocusable(
                                        shape = RoundedCornerShape(10.dp),
                                        focusedScale = 1.01f,
                                        focusedBorderColor = Color.White.copy(alpha = 0.45f),
                                        unfocusedBorderColor = Color.Transparent,
                                        focusedBackground = Color.White.copy(alpha = 0.08f),
                                        unfocusedBackground = Color.Transparent,
                                        onClick = { onSeekTo(line.timestampMs) }
                                    )
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                !lyricsState.plainLyrics.isNullOrBlank() -> {
                    val plainLines = remember(lyricsState.plainLyrics) {
                        lyricsState.plainLyrics.lines().filter { it.isNotBlank() }
                    }
                    LazyColumn(
                        contentPadding = PaddingValues(vertical = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(plainLines) { _, line ->
                            Text(
                                text = line,
                                fontSize = 20.sp,
                                lineHeight = 28.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White.copy(alpha = 0.82f)
                            )
                        }
                    }
                }

                else -> {
                    Text(
                        text = "No lyrics available for this track",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.52f)
                    )
                }
            }
        }
    }
}

@Composable
private fun TvMusicBottomGlassDock(
    track: MusicTrack,
    artworkUrl: String,
    isPlaying: Boolean,
    isBuffering: Boolean,
    positionMs: Long,
    durationMs: Long,
    isLyricsMode: Boolean,
    isQueueOpen: Boolean,
    isVolumeOpen: Boolean,
    playPauseFocus: FocusRequester,
    onPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleLyrics: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenVolumeEq: () -> Unit
) {
    val progress = if (durationMs > 0L) {
        (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(78.dp)
            .clip(CircleShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0x9E26282F), Color(0xCC14161C))
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // LEFT TRANSPORT BUTTONS: Rewind/Prev | Play/Pause | Forward/Next
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TvMusicCircleButton(
                icon = Icons.Filled.FastRewind,
                contentDescription = "Previous",
                onClick = onPrevious
            )

            TvMusicCircleButton(
                icon = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = if (isPlaying) "Pause" else "Play",
                isLoading = isBuffering,
                emphasized = true,
                focusRequester = playPauseFocus,
                onClick = onTogglePlayPause
            )

            TvMusicCircleButton(
                icon = Icons.Filled.FastForward,
                contentDescription = "Next",
                onClick = onNext
            )
        }

        // CENTER: Inset Mini Track Capsule (Coverflow mode) OR Title — Artist + Flanked Scrubber (Lyrics mode)
        AnimatedContent(
            targetState = isLyricsMode,
            transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(120)) },
            label = "tvMusicDockCenter",
            modifier = Modifier.weight(1f)
        ) { lyricsActive ->
            if (!lyricsActive) {
                // Now Playing Inset Track Capsule + bottom integrated progress bar
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth(0.76f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0x96111318))
                            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val thumbReq = rememberKestrelTvImageRequest(
                            url = artworkUrl,
                            headers = emptyMap(),
                            width = 96,
                            height = 96,
                            fastScroll = false
                        )
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(Color(0xFF1D2028))
                        ) {
                            if (thumbReq != null) {
                                AsyncImage(
                                    model = thumbReq,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = track.title,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = track.artist,
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.68f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "${formatTvMusicMs(positionMs)} / ${formatTvMusicMs(durationMs)}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                    }

                    TvMusicSeekBar(
                        progress = progress,
                        positionMs = positionMs,
                        durationMs = durationMs,
                        onSeekTo = onSeekTo,
                        onTogglePlayPause = onTogglePlayPause,
                        modifier = Modifier.fillMaxWidth(0.76f)
                    )
                }
            } else {
                // Lyrics Stage Center: "Title — Artist" above flanked 2:45 ———— 4:18 scrubber
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = track.title,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "  —  ${track.artist}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Normal,
                            color = Color.White.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = formatTvMusicMs(positionMs),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                        TvMusicSeekBar(
                            progress = progress,
                            positionMs = positionMs,
                            durationMs = durationMs,
                            onSeekTo = onSeekTo,
                            onTogglePlayPause = onTogglePlayPause,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = formatTvMusicMs(durationMs),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                    }
                }
            }
        }

        // RIGHT UTILITY BUTTONS: Lyrics | Queue | Volume & EQ
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TvMusicCircleButton(
                icon = Icons.Outlined.Lyrics,
                contentDescription = "Lyrics",
                active = isLyricsMode,
                onClick = onToggleLyrics
            )

            TvMusicCircleButton(
                icon = Icons.AutoMirrored.Rounded.QueueMusic,
                contentDescription = "Up Next Queue",
                active = isQueueOpen,
                onClick = onOpenQueue
            )

            TvMusicCircleButton(
                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = "Volume & Equalizer",
                active = isVolumeOpen,
                onClick = onOpenVolumeEq
            )
        }
    }
}

@Composable
private fun TvMusicSeekBar(
    progress: Float,
    positionMs: Long,
    durationMs: Long,
    onSeekTo: (Long) -> Unit,
    onTogglePlayPause: () -> Unit,
    modifier: Modifier = Modifier
) {
    var focused by remember { mutableStateOf(false) }
    BoxWithConstraints(
        modifier = modifier
            .height(16.dp)
            .onFocusChanged { focused = it.isFocused || it.hasFocus }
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
                            true
                        }
                        Key.DirectionRight -> {
                            onSeekTo((positionMs + 10_000L).coerceAtMost(durationMs))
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
        val trackHeight = if (focused) 5.dp else 3.5.dp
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
                    .background(Color.White)
            )
        }

        val thumbSize = if (focused) 14.dp else 10.dp
        val maxOffsetPx = (
            constraints.maxWidth - with(LocalDensity.current) { thumbSize.toPx() }
        ).coerceAtLeast(0f)
        Box(
            modifier = Modifier
                .offset { IntOffset((maxOffsetPx * progress).roundToInt(), 0) }
                .size(thumbSize)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

@Composable
private fun TvMusicCircleButton(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean = false,
    emphasized: Boolean = false,
    isLoading: Boolean = false,
    focusRequester: FocusRequester? = null,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .size(46.dp)
            .onFocusChanged { focused = it.isFocused || it.hasFocus }
            .tvFocusable(
                shape = CircleShape,
                focusedScale = 1.09f,
                focusedBorderColor = Color.White,
                unfocusedBorderColor = when {
                    active || emphasized -> Color.White.copy(alpha = 0.42f)
                    else -> Color.White.copy(alpha = 0.22f)
                },
                focusedBorderWidth = 2.dp,
                unfocusedBorderWidth = 1.dp,
                focusedBackground = Color.White,
                unfocusedBackground = when {
                    active -> Color.White.copy(alpha = 0.30f)
                    emphasized -> Color.White.copy(alpha = 0.22f)
                    else -> Color.White.copy(alpha = 0.14f)
                },
                focusRequester = focusRequester,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                color = if (focused) Color.Black else Color.White,
                strokeWidth = 2.2.dp,
                modifier = Modifier.size(20.dp)
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (focused) Color.Black else Color.White,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun TvMusicQueueGlassPanel(
    queue: List<MusicTrack>,
    queueIndex: Int,
    shuffleEnabled: Boolean,
    repeatMode: MusicRepeatMode,
    initialFocus: FocusRequester,
    onSelectTrack: (Int) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onClose: () -> Unit
) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .width(420.dp)
            .clip(shape)
            .background(Color(0xEB151820))
            .border(1.dp, Color.White.copy(alpha = 0.18f), shape)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Up Next (${queue.size})",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TvMusicSmallPanelButton(
                    icon = Icons.Outlined.Shuffle,
                    contentDescription = "Shuffle",
                    active = shuffleEnabled,
                    onClick = onToggleShuffle
                )
                TvMusicSmallPanelButton(
                    icon = if (repeatMode == MusicRepeatMode.ONE) Icons.Outlined.RepeatOne else Icons.Outlined.Repeat,
                    contentDescription = "Repeat",
                    active = repeatMode != MusicRepeatMode.OFF,
                    onClick = onCycleRepeat
                )
                TvMusicSmallPanelButton(
                    icon = Icons.Outlined.Close,
                    contentDescription = "Close",
                    focusRequester = if (queue.isEmpty()) initialFocus else null,
                    onClick = onClose
                )
            }
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            itemsIndexed(queue, key = { idx, t -> "${t.videoId}_$idx" }) { idx, item ->
                val isCurrent = idx == queueIndex
                var focused by remember { mutableStateOf(false) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focused = it.isFocused || it.hasFocus }
                        .tvFocusable(
                            shape = RoundedCornerShape(14.dp),
                            focusedScale = 1.02f,
                            focusedBorderColor = Color.White,
                            unfocusedBorderColor = if (isCurrent) Color.White.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.08f),
                            focusedBackground = Color.White,
                            unfocusedBackground = if (isCurrent) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.05f),
                            focusRequester = if (idx == queueIndex.coerceAtLeast(0)) initialFocus else null,
                            onClick = { onSelectTrack(idx) }
                        )
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val req = rememberKestrelTvImageRequest(
                        url = upgradeMusicArtworkUrl(item.thumbnailUrl, 160),
                        headers = emptyMap(),
                        width = 96,
                        height = 96,
                        fastScroll = false
                    )
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF1F232C))
                    ) {
                        if (req != null) {
                            AsyncImage(
                                model = req,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.title,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (focused) Color.Black else Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = item.artist,
                            fontSize = 12.sp,
                            color = if (focused) Color.Black.copy(alpha = 0.70f) else Color.White.copy(alpha = 0.65f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TvMusicVolumeEqGlassPanel(
    volumeLevel: Float,
    eqPreset: EqPreset,
    initialFocus: FocusRequester,
    onChangeVolume: (Float) -> Unit,
    onSelectPreset: (EqPreset) -> Unit,
    onClose: () -> Unit
) {
    val shape = RoundedCornerShape(22.dp)
    val volumePct = (volumeLevel.coerceIn(0f, 1f) * 100f).roundToInt()
    Column(
        modifier = Modifier
            .width(390.dp)
            .clip(shape)
            .background(Color(0xEB151820))
            .border(1.dp, Color.White.copy(alpha = 0.18f), shape)
            .padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Volume & Audio",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            TvMusicSmallPanelButton(
                icon = Icons.Outlined.Close,
                contentDescription = "Close",
                onClick = onClose
            )
        }

        // Volume Stepper Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White.copy(alpha = 0.06f))
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TvMusicSmallPanelButton(
                icon = Icons.Outlined.Remove,
                contentDescription = "Volume Down",
                focusRequester = initialFocus,
                onClick = { onChangeVolume((volumeLevel - 0.1f).coerceIn(0f, 1f)) }
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "$volumePct%",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "Playback Volume",
                    fontSize = 11.sp,
                    color = Color.White.copy(alpha = 0.62f)
                )
            }
            TvMusicSmallPanelButton(
                icon = Icons.Outlined.Add,
                contentDescription = "Volume Up",
                onClick = { onChangeVolume((volumeLevel + 0.1f).coerceIn(0f, 1f)) }
            )
        }

        Text(
            text = "Equalizer Presets",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White.copy(alpha = 0.72f)
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            EqPreset.entries.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pair.forEach { preset ->
                        val selected = preset == eqPreset
                        var focused by remember { mutableStateOf(false) }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .onFocusChanged { focused = it.isFocused || it.hasFocus }
                                .tvFocusable(
                                    shape = RoundedCornerShape(12.dp),
                                    focusedScale = 1.03f,
                                    focusedBorderColor = Color.White,
                                    unfocusedBorderColor = if (selected) Color.White.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.12f),
                                    focusedBackground = Color.White,
                                    unfocusedBackground = if (selected) Color.White.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.05f),
                                    onClick = { onSelectPreset(preset) }
                                )
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = preset.label,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (focused) Color.Black else Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TvMusicSmallPanelButton(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean = false,
    focusRequester: FocusRequester? = null,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .size(36.dp)
            .onFocusChanged { focused = it.isFocused || it.hasFocus }
            .tvFocusable(
                shape = CircleShape,
                focusedScale = 1.08f,
                focusedBorderColor = Color.White,
                unfocusedBorderColor = if (active) Color.White.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.18f),
                focusedBackground = Color.White,
                unfocusedBackground = if (active) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f),
                focusRequester = focusRequester,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (focused) Color.Black else Color.White,
            modifier = Modifier.size(18.dp)
        )
    }
}

private fun formatTvMusicMs(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val totalSec = ms / 1000L
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%d:%02d", mins, secs)
}
