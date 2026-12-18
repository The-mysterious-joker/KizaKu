package com.kestrel.pluginhost.kizaku

import android.view.TextureView
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import coil3.compose.AsyncImage

/** Repo / provider / developer icon: fallback image first, optional muted looping video on top. */
@OptIn(UnstableApi::class)
@Composable
fun AnimatedRepoIcon(
    media: ZakuIconMediaConfig?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    allowVideoPlayback: Boolean = true,
    showMuteToggle: Boolean = true
) {
    val context = LocalContext.current
    val shape: Shape = when (media?.shapeName) {
        "circle" -> CircleShape
        "rounded" -> RoundedCornerShape(12.dp)
        else -> RoundedCornerShape(18.dp)
    }

    val videoUrl = media?.videoUrl
    var isVideoReady by remember(videoUrl) { mutableStateOf(false) }
    var hasVideoError by remember(videoUrl) { mutableStateOf(false) }
    var isMuted by remember(media?.startMuted) { mutableStateOf(media?.startMuted ?: true) }

    val shouldPlayVideo = allowVideoPlayback && !videoUrl.isNullOrBlank() && !hasVideoError

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(Color(0xFF121824))
            .border(1.dp, Color(0xFF1E293B), shape),
        contentAlignment = Alignment.Center
    ) {
        if (!media?.imageUrl.isNullOrBlank()) {
            AsyncImage(
                model = media?.imageUrl,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        if (shouldPlayVideo && videoUrl != null) {
            val exoPlayer = remember(videoUrl) {
                ExoPlayer.Builder(context).build().apply {
                    setMediaItem(MediaItem.fromUri(videoUrl.toUri()))
                    repeatMode = if (media?.shouldLoop != false) Player.REPEAT_MODE_ALL else Player.REPEAT_MODE_OFF
                    volume = 0f
                    playWhenReady = true
                    prepare()
                }
            }

            DisposableEffect(exoPlayer) {
                val listener = object : Player.Listener {
                    override fun onRenderedFirstFrame() {
                        isVideoReady = true
                    }

                    override fun onPlayerError(error: PlaybackException) {
                        hasVideoError = true
                    }
                }
                exoPlayer.addListener(listener)
                onDispose {
                    exoPlayer.removeListener(listener)
                    exoPlayer.release()
                }
            }

            AndroidView(
                factory = { ctx ->
                    TextureView(ctx).also { exoPlayer.setVideoTextureView(it) }
                },
                update = {
                    exoPlayer.volume = if (isMuted) 0f else 1f
                },
                modifier = Modifier.fillMaxSize()
            )

            if (showMuteToggle && isVideoReady) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.6f))
                        .clickable { isMuted = !isMuted },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = if (isMuted) "Unmute repo video" else "Mute repo video",
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
    }
}
