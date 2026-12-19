// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.player

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.ClosedCaption
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.kestrel.core.designsystem.KestrelTheme
import com.kestrel.core.preferences.KestrelLandscapePlayerStyle
import com.kestrel.core.preferences.KestrelProgressSliderStyle
import com.kestrel.domain.model.Episode
import com.kestrel.domain.model.StreamMetadataParser
import com.kestrel.domain.model.StreamSource
import java.util.Locale

enum class PlayerSubtitleTab(val label: String) {
    SOURCE("Source"),
    EMBEDDED("Embedded"),
    ONLINE("Online")
}

private val OnlineSubtitleLanguages = listOf(
    "English", "Spanish", "Portuguese", "Portuguese (BR)", "French", "German",
    "Russian", "Arabic", "Indonesian", "Japanese", "Korean", "Chinese",
    "Turkish", "Vietnamese", "Thai", "Hindi", "Bengali"
)

/**
 * Separate Audio-ONLY Slide-Over Drawer (never mixes subtitles!).
 */
@Composable
fun DedicatedAudioMenuDrawer(
    audioTracks: List<TrackOption>,
    volumeBoostPercent: Int,
    audioDelayMs: Int,
    hindiDubEnabled: Boolean,
    onSelectAudio: (TrackOption) -> Unit,
    onChangeVolumeBoost: (Int) -> Unit,
    onChangeAudioDelay: (Int) -> Unit,
    onToggleHindiDub: (Boolean) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KestrelTheme.colors
    FrostedPlayerSideDrawer(title = "Audio Tracks", onClose = onClose, modifier = modifier) {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.borderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("AI Hindi Dub", fontWeight = FontWeight.Bold, color = colors.textPrimary)
                            Text("Live translated voice track overlay", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                        }
                        Switch(
                            checked = hindiDubEnabled,
                            onCheckedChange = onToggleHindiDub,
                            colors = SwitchDefaults.colors(checkedTrackColor = colors.accent, checkedThumbColor = colors.onAccent)
                        )
                    }
                }
            }

            item {
                Text("Available Audio Streams", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = colors.textSecondary)
            }

            if (audioTracks.isEmpty()) {
                item {
                    Text("Default stream audio active.", color = colors.textMuted, style = MaterialTheme.typography.bodyMedium)
                }
            } else {
                items(audioTracks, key = { it.id }) { track ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (track.isSelected) colors.accentDim else colors.surface,
                        border = BorderStroke(1.dp, if (track.isSelected) colors.accent else colors.borderSubtle),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectAudio(track) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.VolumeUp,
                                null,
                                tint = if (track.isSelected) colors.accent else colors.textSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = track.label,
                                color = colors.textPrimary,
                                fontWeight = if (track.isSelected) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                            if (track.isSelected) {
                                Icon(Icons.Outlined.Check, "Selected", tint = colors.accent)
                            }
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.borderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Volume Boost", color = colors.textPrimary, fontWeight = FontWeight.SemiBold)
                            Text("$volumeBoostPercent%", color = colors.accent, fontWeight = FontWeight.Bold)
                        }
                        Slider(
                            value = volumeBoostPercent.toFloat(),
                            onValueChange = { onChangeVolumeBoost(it.toInt()) },
                            valueRange = 100f..200f,
                            colors = SliderDefaults.colors(thumbColor = colors.accent, activeTrackColor = colors.accent)
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Audio Sync Delay", color = colors.textPrimary, fontWeight = FontWeight.SemiBold)
                            Text("${audioDelayMs}ms", color = colors.accent, fontWeight = FontWeight.Bold)
                        }
                        Slider(
                            value = audioDelayMs.toFloat(),
                            onValueChange = { onChangeAudioDelay(it.toInt()) },
                            valueRange = -2000f..2000f,
                            colors = SliderDefaults.colors(thumbColor = colors.accent, activeTrackColor = colors.accent)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Separate Subtitle-ONLY Slide-Over Drawer with Source | Embedded | Online tabs,
 * 17 language chips, online subtitle search bar, and local .srt/.vtt/.ass/.ssa import.
 * Matches Screenrecording 1 exactly while using KizaKu's dynamic [KestrelTheme.colors].
 */
@Composable
fun DedicatedSubtitleMenuDrawer(
    defaultQuery: String,
    sourceTracks: List<TrackOption>,
    embeddedTracks: List<TrackOption>,
    onlineResults: List<TrackOption>,
    isSearchingOnline: Boolean,
    showAllStreams: Boolean,
    onToggleShowAllStreams: (Boolean) -> Unit,
    onImportLocalSubtitle: () -> Unit,
    onDisableSubtitles: () -> Unit,
    onSelectSubtitle: (TrackOption) -> Unit,
    onSearchOnline: (query: String, language: String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KestrelTheme.colors
    var activeTab by remember { mutableStateOf(PlayerSubtitleTab.SOURCE) }
    var searchQuery by remember(defaultQuery) { mutableStateOf(defaultQuery) }
    var selectedLang by remember { mutableStateOf("English") }

    FrostedPlayerSideDrawer(title = "Subtitle Settings", onClose = onClose, modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Segmented Tabs: Source | Embedded | Online
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(colors.surface)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                PlayerSubtitleTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (selected) colors.accentDim else Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { activeTab = tab }
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 9.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = when (tab) {
                                    PlayerSubtitleTab.SOURCE -> Icons.Outlined.CloudQueue
                                    PlayerSubtitleTab.EMBEDDED -> Icons.Outlined.ClosedCaption
                                    PlayerSubtitleTab.ONLINE -> Icons.Outlined.Language
                                },
                                contentDescription = null,
                                tint = if (selected) colors.accent else colors.textSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = tab.label,
                                color = if (selected) colors.accent else colors.textSecondary,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            when (activeTab) {
                PlayerSubtitleTab.SOURCE -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = colors.surface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Show all streams", color = colors.textPrimary, fontWeight = FontWeight.Medium)
                                    Switch(
                                        checked = showAllStreams,
                                        onCheckedChange = onToggleShowAllStreams,
                                        colors = SwitchDefaults.colors(checkedTrackColor = colors.accent, checkedThumbColor = colors.onAccent)
                                    )
                                }
                            }
                        }
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = colors.surface,
                                border = BorderStroke(1.dp, colors.borderSubtle),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = onImportLocalSubtitle)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(Icons.Outlined.FileOpen, null, tint = colors.accent)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Import Local Subtitle", color = colors.textPrimary, fontWeight = FontWeight.Bold)
                                        Text("Choose .srt, .vtt, .ass, .ssa from device", color = colors.textSecondary, style = MaterialTheme.typography.labelSmall)
                                    }
                                    Icon(Icons.Outlined.ChevronRight, null, tint = colors.textMuted)
                                }
                            }
                        }
                        item {
                            SubtitleRadioRow(
                                label = "None",
                                subtitle = "No subtitles",
                                selected = sourceTracks.none { it.isSelected } && embeddedTracks.none { it.isSelected },
                                onClick = onDisableSubtitles
                            )
                        }
                        items(sourceTracks, key = { it.id }) { track ->
                            SubtitleRadioRow(
                                label = track.label,
                                subtitle = "Current Stream",
                                selected = track.isSelected,
                                onClick = { onSelectSubtitle(track) }
                            )
                        }
                    }
                }

                PlayerSubtitleTab.EMBEDDED -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (embeddedTracks.isEmpty()) {
                            item {
                                Text(
                                    text = "No embedded subtitle tracks detected in this container.",
                                    color = colors.textSecondary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                        } else {
                            items(embeddedTracks, key = { it.id }) { track ->
                                SubtitleRadioRow(
                                    label = track.label,
                                    subtitle = "Embedded Track",
                                    selected = track.isSelected,
                                    onClick = { onSelectSubtitle(track) }
                                )
                            }
                        }
                    }
                }

                PlayerSubtitleTab.ONLINE -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Search title & episode...", color = colors.textMuted) },
                                singleLine = true,
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(Icons.Rounded.Close, "Clear", tint = colors.textMuted)
                                        }
                                    }
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = colors.accent,
                                    unfocusedBorderColor = colors.borderSubtle,
                                    focusedTextColor = colors.textPrimary,
                                    unfocusedTextColor = colors.textPrimary
                                ),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = CircleShape,
                                color = colors.accent,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clickable { onSearchOnline(searchQuery.trim(), selectedLang) }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Outlined.Search, "Search", tint = colors.onAccent)
                                }
                            }
                        }

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(OnlineSubtitleLanguages) { lang ->
                                val active = selectedLang == lang
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (active) colors.accent else colors.surface,
                                    border = BorderStroke(1.dp, if (active) colors.accent else colors.borderSubtle),
                                    modifier = Modifier.clickable {
                                        selectedLang = lang
                                        if (searchQuery.isNotBlank()) onSearchOnline(searchQuery.trim(), lang)
                                    }
                                ) {
                                    Text(
                                        text = lang,
                                        color = if (active) colors.onAccent else colors.textSecondary,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }

                        if (isSearchingOnline) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = colors.accent)
                        }

                        if (onlineResults.isEmpty() && !isSearchingOnline) {
                            Text(
                                text = "No subtitles found. Try searching with a different title.",
                                color = colors.textSecondary,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(vertical = 12.dp)
                            )
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(onlineResults, key = { it.id }) { track ->
                                    SubtitleRadioRow(
                                        label = track.label,
                                        subtitle = selectedLang,
                                        selected = track.isSelected,
                                        onClick = { onSelectSubtitle(track) }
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
 * In-Player Episode List Drawer with 16:9 poster thumbnails, ratings, duration, and active indicator.
 */
@Composable
fun DedicatedPosterEpisodesDrawer(
    seriesTitle: String,
    episodes: List<Episode>,
    activeEpisodeId: String?,
    fallbackBackdrop: String?,
    onSelectEpisode: (Episode) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KestrelTheme.colors
    FrostedPlayerSideDrawer(title = "Episodes", subtitle = seriesTitle, onClose = onClose, modifier = modifier) {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(episodes, key = { it.id }) { ep ->
                val isPlaying = ep.id == activeEpisodeId
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isPlaying) colors.accentDim else colors.surface,
                    border = BorderStroke(1.2.dp, if (isPlaying) colors.accent else colors.borderSubtle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectEpisode(ep) }
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(116.dp)
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(11.dp))
                                .background(colors.surfaceHigh)
                        ) {
                            AsyncImage(
                                model = ep.posterUrl ?: fallbackBackdrop,
                                contentDescription = ep.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (isPlaying) colors.accent else Color.Black.copy(alpha = 0.72f),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(5.dp)
                            ) {
                                Text(
                                    text = "E${ep.episodeNumber ?: 1}",
                                    color = if (isPlaying) colors.onAccent else Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            if (isPlaying) {
                                Icon(
                                    Icons.Rounded.PlayArrow,
                                    null,
                                    tint = Color.White,
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .size(28.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = ep.name,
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
                                if (isPlaying) {
                                    Text("Playing", color = colors.accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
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
 * Enhanced In-Player Sources / Servers Drawer (matches screenshot 132323).
 */
@Composable
fun DedicatedSourcesDrawer(
    title: String,
    sources: List<StreamSource>,
    activeSourceId: String?,
    onRefresh: () -> Unit,
    onSelectSource: (StreamSource) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KestrelTheme.colors
    var filterProvider by remember { mutableStateOf<String?>(null) }
    val providerList = remember(sources) { sources.map { it.providerName }.distinct() }
    val visible = remember(sources, filterProvider) {
        if (filterProvider == null) sources else sources.filter { it.providerName == filterProvider }
    }

    FrostedPlayerSideDrawer(title = "Sources", subtitle = title, onClose = onClose, modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                item {
                    Surface(
                        shape = CircleShape,
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.borderSubtle),
                        modifier = Modifier
                            .size(36.dp)
                            .clickable(onClick = onRefresh)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.Refresh, "Refresh", tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                item {
                    SourceFilterChip("All", filterProvider == null) { filterProvider = null }
                }
                items(providerList) { prov ->
                    SourceFilterChip(prov, filterProvider == prov) { filterProvider = prov }
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(visible, key = { it.id }) { src ->
                    val playing = src.id == activeSourceId
                    val quality = StreamMetadataParser.parseQuality(src)
                    val lang = StreamMetadataParser.parseLanguage(src)
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (playing) colors.accentDim else colors.surface,
                        border = BorderStroke(1.2.dp, if (playing) colors.accent else colors.borderSubtle),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectSource(src) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "${src.providerName} · ${src.format.name} $quality",
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 2
                                )
                                Text(
                                    text = "${src.extractorName} · $lang${src.fileSizeLabel?.let { " · $it" } ?: ""}",
                                    color = colors.textSecondary,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (playing) {
                                Surface(shape = RoundedCornerShape(50), color = colors.accent) {
                                    Text(
                                        text = "Playing",
                                        color = colors.onAccent,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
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
 * Collapsible Accordion Player Settings Drawer (matches screenshot 130236 & video 2).
 */
@Composable
fun DedicatedPlayerSettingsDrawer(
    playerStyle: KestrelLandscapePlayerStyle,
    sliderStyle: KestrelProgressSliderStyle,
    playbackSpeed: Float,
    resizeModeLabel: String,
    orientationLabel: String,
    onOpenThemePicker: () -> Unit,
    onCycleSliderStyle: () -> Unit,
    onCycleSpeed: () -> Unit,
    onCycleResizeMode: () -> Unit,
    onCycleOrientation: () -> Unit,
    onOpenSubtitleSettings: () -> Unit,
    onOpenColorShaders: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KestrelTheme.colors
    var expandQuick by remember { mutableStateOf(true) }
    var expandControls by remember { mutableStateOf(true) }

    FrostedPlayerSideDrawer(title = "Player Settings", onClose = onClose, modifier = modifier) {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                AccordionSettingsCard(
                    title = "Quick Defaults",
                    subtitle = "Orientation, speed & resize mode",
                    expanded = expandQuick,
                    onToggle = { expandQuick = !expandQuick }
                ) {
                    SettingsActionRow("Default Orientation", orientationLabel, onCycleOrientation)
                    SettingsActionRow("Playback Speed", String.format(Locale.US, "%.2fx", playbackSpeed), onCycleSpeed)
                    SettingsActionRow("Resize Mode", resizeModeLabel, onCycleResizeMode)
                }
            }
            item {
                AccordionSettingsCard(
                    title = "Controls & Gestures",
                    subtitle = "Player theme, seekbar style & gestures",
                    expanded = expandControls,
                    onToggle = { expandControls = !expandControls }
                ) {
                    SettingsActionRow("Player Theme", playerStyle.displayName, onOpenThemePicker)
                    SettingsActionRow("Progress Slider Style", sliderStyle.displayName, onCycleSliderStyle)
                }
            }
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.borderSubtle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenSubtitleSettings)
                ) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Subtitles, null, tint = colors.accent)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Subtitles & Translation", color = colors.textPrimary, fontWeight = FontWeight.Bold)
                            Text("Source, embedded & online search", color = colors.textSecondary, style = MaterialTheme.typography.labelSmall)
                        }
                        Icon(Icons.Outlined.ChevronRight, null, tint = colors.textMuted)
                    }
                }
            }
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.borderSubtle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenColorShaders)
                ) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Palette, null, tint = colors.accent)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Anime4K & Color Presets", color = colors.textPrimary, fontWeight = FontWeight.Bold)
                            Text("26 color grades, upscaler & visual tuning", color = colors.textSecondary, style = MaterialTheme.typography.labelSmall)
                        }
                        Icon(Icons.Outlined.ChevronRight, null, tint = colors.textMuted)
                    }
                }
            }
        }
    }
}

@Composable
private fun FrostedPlayerSideDrawer(
    title: String,
    subtitle: String? = null,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val colors = KestrelTheme.colors
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.42f))
    ) {
        Surface(
            shape = RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp),
            color = colors.surfaceLow.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, colors.borderSubtle),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .width(380.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                        if (!subtitle.isNullOrBlank()) {
                            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = colors.surfaceHigh,
                        modifier = Modifier.clickable(onClick = onClose)
                    ) {
                        Text("Close", color = colors.textPrimary, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp))
                    }
                }
                content()
            }
        }
    }
}

@Composable
private fun SubtitleRadioRow(
    label: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = KestrelTheme.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) colors.accentDim else colors.surface,
        border = BorderStroke(1.dp, if (selected) colors.accent else colors.borderSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(label, color = colors.textPrimary, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, color = colors.textMuted, style = MaterialTheme.typography.labelSmall)
            }
            RadioButton(
                selected = selected,
                onClick = onClick,
                colors = RadioButtonDefaults.colors(selectedColor = colors.accent, unselectedColor = colors.textMuted)
            )
        }
    }
}

@Composable
private fun SourceFilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = KestrelTheme.colors
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) colors.accent else colors.surface,
        border = BorderStroke(1.dp, if (selected) colors.accent else colors.borderSubtle),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            color = if (selected) colors.onAccent else colors.textSecondary,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun AccordionSettingsCard(
    title: String,
    subtitle: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit
) {
    val colors = KestrelTheme.colors
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.borderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, color = colors.textPrimary, fontWeight = FontWeight.Bold)
                    Text(subtitle, color = colors.textSecondary, style = MaterialTheme.typography.labelSmall)
                }
                Icon(
                    if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    null,
                    tint = colors.accent
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    content()
                }
            }
        }
    }
}

@Composable
private fun SettingsActionRow(title: String, value: String, onClick: () -> Unit) {
    val colors = KestrelTheme.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.surfaceLow,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = colors.textPrimary, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                Text(value, color = colors.textSecondary, style = MaterialTheme.typography.labelSmall)
            }
            Icon(Icons.Outlined.ChevronRight, null, tint = colors.textMuted)
        }
    }
}
