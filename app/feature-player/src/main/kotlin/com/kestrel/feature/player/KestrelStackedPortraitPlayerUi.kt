// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.ClosedCaption
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FastForward
import androidx.compose.material.icons.outlined.FastRewind
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SdStorage
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.kestrel.core.designsystem.KestrelTheme
import com.kestrel.core.preferences.KestrelProgressSliderStyle
import com.kestrel.domain.model.Episode
import com.kestrel.domain.model.MediaType
import com.kestrel.domain.model.StreamMetadataParser
import com.kestrel.domain.model.StreamSource
import com.kestrel.domain.playback.PlaybackSession
import java.util.Locale

/**
 * New Portrait Player Style: Stacked Stream Portrait.
 * Layout matches the modern vertical watch screen:
 * - Compact top app header (collapse chevron + brand title + close X)
 * - 16:9 inline video player with top/center/bottom overlay controls + fullscreen toggle
 * - 5-slot rounded action bar (Details, Subtitles, Download, Like, More)
 * - Media title + metadata chips (Type, Year, Rating, Runtime) + technical stream pills (Res, Duration, Audio, Size)
 * - Now Playing card with Audio Language filter pills & collapsible server source accordions
 * - Expandable Synopsis card + Poster Episode List for series
 * Uses KizaKu's own dynamic [KestrelTheme.colors] (no hardcoded colors).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KestrelStackedPortraitPlayerUi(
    session: PlaybackSession,
    sliderStyle: KestrelProgressSliderStyle,
    isPlaying: Boolean,
    controlsVisible: Boolean,
    isLiked: Boolean,
    positionMs: Long,
    durationMs: Long,
    videoSurface: @Composable () -> Unit,
    onToggleControls: () -> Unit,
    onBack: () -> Unit,
    onEnterLandscape: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekByMs: (Long) -> Unit,
    onSeekToFraction: (Float) -> Unit,
    onOpenDetails: () -> Unit,
    onOpenAudioMenu: () -> Unit,
    onOpenSubtitleMenu: () -> Unit,
    onDownload: () -> Unit,
    onToggleLike: () -> Unit,
    onOpenMore: () -> Unit,
    onSelectSource: (StreamSource) -> Unit,
    onSelectEpisode: (Episode) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KestrelTheme.colors
    val details = session.details
    val activeSource = session.selectedSource
    val activeEp = session.selectedEpisode
    val sources = session.links.streams
    val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    var audioFilter by remember { mutableStateOf("All") }
    var expandPrimarySources by remember { mutableStateOf(true) }
    var expandMoreSources by remember { mutableStateOf(false) }
    var expandSynopsis by remember { mutableStateOf(false) }

    val multiAudioSources = remember(sources) {
        sources.filter {
            val lang = StreamMetadataParser.parseLanguage(it).lowercase(Locale.US)
            lang.contains("dual") || lang.contains("multi")
        }
    }
    val otherSources = remember(sources, multiAudioSources) {
        val multiIds = multiAudioSources.map { it.id }.toSet()
        sources.filterNot { it.id in multiIds }
    }
    val filterOptions = listOf(
        "All (${sources.size})",
        "Multi audio (${multiAudioSources.size})",
        "Unlabelled (${otherSources.size})"
    )

    val visiblePrimary = when {
        audioFilter.startsWith("Unlabelled") -> emptyList()
        else -> multiAudioSources.ifEmpty { listOf(activeSource) }
    }
    val visibleMore = when {
        audioFilter.startsWith("Multi") -> emptyList()
        else -> otherSources
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding()
    ) {
        // Top Compact App Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = onBack, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Outlined.KeyboardArrowDown, "Minimize", tint = colors.textPrimary)
                }
                Text("KizaKu", color = colors.textPrimary, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
            IconButton(onClick = onBack, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Rounded.Close, "Close", tint = colors.textPrimary)
            }
        }

        // Inline 16:9 Video Frame
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(Color.Black)
                .clickable(onClick = onToggleControls)
        ) {
            videoSurface()

            if (controlsVisible) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.65f), Color.Transparent, Color.Black.copy(alpha = 0.72f))
                            )
                        )
                ) {
                    // Video Top Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                        Text(
                            text = activeEp?.name ?: details.title,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(shape = RoundedCornerShape(8.dp), color = Color.Black.copy(alpha = 0.6f)) {
                            Text(
                                text = StreamMetadataParser.parseQuality(activeSource),
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        IconButton(onClick = onOpenAudioMenu, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Outlined.MusicNote, "Audio Menu", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = onOpenMore, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Outlined.MoreVert, "More", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }

                    // Video Center Controls
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.52f), modifier = Modifier.size(44.dp)) {
                            IconButton(onClick = { onSeekByMs(-10_000L) }) {
                                Icon(Icons.Outlined.FastRewind, "Rewind", tint = Color.White, modifier = Modifier.size(22.dp))
                            }
                        }
                        Surface(shape = CircleShape, color = Color.White, modifier = Modifier.size(58.dp)) {
                            IconButton(onClick = onTogglePlayPause) {
                                Icon(
                                    if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    "Play/Pause",
                                    tint = Color.Black,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                        Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.52f), modifier = Modifier.size(44.dp)) {
                            IconButton(onClick = { onSeekByMs(10_000L) }) {
                                Icon(Icons.Outlined.FastForward, "Forward", tint = Color.White, modifier = Modifier.size(22.dp))
                            }
                        }
                    }

                    // Video Bottom Bar + Timestamp + Fullscreen
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(formatHudTime(positionMs), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        StyledProgressSeekBar(
                            style = sliderStyle,
                            progress = progress,
                            activeColor = colors.accent,
                            introRange = null,
                            outroRange = null,
                            onSeekFraction = onSeekToFraction,
                            modifier = Modifier.weight(1f)
                        )
                        Text(formatHudTime(durationMs), color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp)
                        IconButton(onClick = onEnterLandscape, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Outlined.Fullscreen, "Landscape", tint = Color.White, modifier = Modifier.size(22.dp))
                        }
                    }
                }
            }
        }

        // Scrollable Portrait Content Feed
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 5-Action Pill Bar
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = colors.surfaceLow,
                    border = BorderStroke(1.dp, colors.borderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        PortraitActionSlot(Icons.Outlined.Info, "Details", true, onOpenDetails, Modifier.weight(1f))
                        PortraitActionSlot(Icons.Outlined.ClosedCaption, "Subtitles", false, onOpenSubtitleMenu, Modifier.weight(1f))
                        PortraitActionSlot(Icons.Outlined.Download, "Download", false, onDownload, Modifier.weight(1f))
                        PortraitActionSlot(Icons.Outlined.ThumbUp, "Like", isLiked, onToggleLike, Modifier.weight(1f))
                        PortraitActionSlot(Icons.Outlined.MoreHoriz, "More", false, onOpenMore, Modifier.weight(1f))
                    }
                }
            }

            // Title + Metadata Badges + Technical Stream Pills
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = details.providerName.uppercase(Locale.US),
                        color = colors.accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = details.title,
                        color = colors.textPrimary,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MetaPill(if (details.type == MediaType.MOVIE) "Movie" else "Series")
                        details.year?.let { MetaPill(it.toString()) }
                        details.rating?.takeIf { it > 0.0 }?.let {
                            MetaPill(String.format(Locale.US, "★ %.1f", it))
                        }
                        details.durationMinutes?.takeIf { it > 0 }?.let { MetaPill("${it}m") }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TechSpecPill(Icons.Outlined.GraphicEq, StreamMetadataParser.parseQuality(activeSource))
                        TechSpecPill(Icons.Outlined.Schedule, formatHudTime(durationMs))
                        TechSpecPill(Icons.Outlined.Translate, StreamMetadataParser.parseLanguage(activeSource))
                        TechSpecPill(
                            Icons.Outlined.SdStorage,
                            activeSource.fileSizeLabel ?: activeSource.fileSizeBytes?.let { StreamMetadataParser.formatBytes(it) } ?: "Auto"
                        )
                    }
                }
            }

            // Now Playing + Audio Language Filter + Collapsible Source Accordions
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = colors.surfaceLow,
                    border = BorderStroke(1.dp, colors.borderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(42.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(colors.accent)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Now playing", color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text(details.title, color = colors.textPrimary, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                            }
                        }
                        Text(
                            text = "Stuck loading? Tap another server below for an instant switch.",
                            color = colors.textSecondary,
                            style = MaterialTheme.typography.bodySmall
                        )

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Outlined.Translate, null, tint = colors.textSecondary, modifier = Modifier.size(16.dp))
                            Text("Audio language", color = colors.textPrimary, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelLarge)
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(filterOptions) { opt ->
                                val prefix = opt.substringBefore(" (")
                                val selected = audioFilter == prefix
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) colors.accent else colors.surface,
                                    border = BorderStroke(1.dp, if (selected) colors.accent else colors.borderSubtle),
                                    modifier = Modifier.clickable { audioFilter = prefix }
                                ) {
                                    Text(
                                        text = opt,
                                        color = if (selected) colors.onAccent else colors.textSecondary,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }

                        // Primary / Dub Accordion
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { expandPrimarySources = !expandPrimarySources }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Primary · Multi audio", color = colors.textPrimary, fontWeight = FontWeight.Bold)
                                Text("${visiblePrimary.size} source(s)", color = colors.textMuted, style = MaterialTheme.typography.labelSmall)
                            }
                            Icon(if (expandPrimarySources) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, null, tint = colors.textSecondary)
                        }
                        AnimatedVisibility(visible = expandPrimarySources) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                visiblePrimary.forEach { src ->
                                    PortraitSourceCard(src, src.id == activeSource.id) { onSelectSource(src) }
                                }
                            }
                        }

                        // More Sources Accordion
                        if (visibleMore.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { expandMoreSources = !expandMoreSources }
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("More sources", color = colors.textPrimary, fontWeight = FontWeight.Bold)
                                    Text("${visibleMore.size} source(s)", color = colors.textMuted, style = MaterialTheme.typography.labelSmall)
                                }
                                Icon(if (expandMoreSources) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, null, tint = colors.textSecondary)
                            }
                            AnimatedVisibility(visible = expandMoreSources) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    visibleMore.forEach { src ->
                                        PortraitSourceCard(src, src.id == activeSource.id) { onSelectSource(src) }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Expandable Genre + Synopsis Card
            if (!details.plot.isNullOrBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = colors.surfaceLow,
                        border = BorderStroke(1.dp, colors.borderSubtle),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandSynopsis = !expandSynopsis }
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = details.tags.take(3).joinToString(" · ").ifBlank { "Overview" },
                                color = colors.textPrimary,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = details.plot!!,
                                color = colors.textSecondary,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = if (expandSynopsis) Int.MAX_VALUE else 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Episodes with Posters (for TV/Anime)
            if (details.episodes.isNotEmpty()) {
                item {
                    Text(
                        text = "Episodes",
                        color = colors.textPrimary,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(details.episodes, key = { it.id }) { ep ->
                    val current = ep.id == activeEp?.id
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (current) colors.accentDim else colors.surfaceLow,
                        border = BorderStroke(1.dp, if (current) colors.accent else colors.borderSubtle),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectEpisode(ep) }
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AsyncImage(
                                model = ep.posterUrl ?: details.backdropUrl ?: details.posterUrl,
                                contentDescription = ep.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .width(108.dp)
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.surfaceHigh)
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = "E${ep.episodeNumber ?: 1} · ${ep.name}",
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    ep.rating?.takeIf { it > 0.0 }?.let {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.Star, null, tint = Color(0xFFF5B72F), modifier = Modifier.size(12.dp))
                                            Text(String.format(Locale.US, "%.1f", it), color = colors.textSecondary, fontSize = 11.sp)
                                        }
                                    }
                                    ep.runtimeMinutes?.takeIf { it > 0 }?.let {
                                        Text("${it}m", color = colors.textMuted, fontSize = 11.sp)
                                    }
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
private fun PortraitActionSlot(
    icon: ImageVector,
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KestrelTheme.colors
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (highlighted) colors.accentDim else Color.Transparent,
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, label, tint = if (highlighted) colors.accent else colors.textSecondary, modifier = Modifier.size(20.dp))
            Text(label, color = if (highlighted) colors.accent else colors.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun MetaPill(text: String) {
    val colors = KestrelTheme.colors
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = colors.surfaceLow,
        border = BorderStroke(1.dp, colors.borderSubtle)
    ) {
        Text(
            text = text,
            color = colors.textPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun TechSpecPill(icon: ImageVector, text: String) {
    val colors = KestrelTheme.colors
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.borderSubtle)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(icon, null, tint = colors.accent, modifier = Modifier.size(13.dp))
            Text(text, color = colors.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun PortraitSourceCard(
    source: StreamSource,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = KestrelTheme.colors
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) colors.accent else colors.surface,
        border = BorderStroke(1.dp, if (selected) colors.accent else colors.borderSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                Icons.Rounded.PlayArrow,
                null,
                tint = if (selected) colors.onAccent else colors.textSecondary,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = source.extractorName.ifBlank { source.providerName },
                    color = if (selected) colors.onAccent else colors.textPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${StreamMetadataParser.parseQuality(source)} · ${source.format.name} · ${StreamMetadataParser.parseLanguage(source)} · from ${source.providerName}",
                    color = if (selected) colors.onAccent.copy(alpha = 0.85f) else colors.textSecondary,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
