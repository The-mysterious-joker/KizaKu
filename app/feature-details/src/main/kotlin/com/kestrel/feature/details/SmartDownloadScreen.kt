// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.details

import android.os.Environment
import android.os.StatFs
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ClosedCaption
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SdStorage
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.kestrel.core.designsystem.KestrelTheme
import com.kestrel.domain.model.Episode
import com.kestrel.domain.model.ProviderServerProgress
import com.kestrel.domain.model.StreamMetadataParser
import com.kestrel.domain.model.StreamSource
import java.util.Locale

enum class DownloadRetentionMode(val label: String) {
    TEMPORARY("Temporary"),
    PERMANENT("Keep Forever")
}

enum class DownloadSubtitleBundle(val label: String) {
    NONE("None"),
    ENGLISH("English"),
    PREFERRED("Preferred"),
    ALL("Bundle All")
}

/**
 * Brand-new original KizaKu Smart Download Screen.
 * Designed as a clean, full-featured Transfer Builder (not a copy of any reference sheet)
 * with live device storage gauge, retention timer, quality selector grid with stream counts,
 * multi-provider server picker with format/audio/size tags, subtitle bundling, and turbo multi-thread options.
 * Matches KizaKu's dynamic [KestrelTheme.colors] palette.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SmartDownloadScreen(
    title: String,
    posterUrl: String?,
    episode: Episode?,
    streams: List<StreamSource>,
    providers: List<ProviderServerProgress>,
    isResolving: Boolean,
    completedCount: Int,
    totalCount: Int,
    errorMessage: String?,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onOpenDownloadsManager: () -> Unit,
    onStartDownload: (
        source: StreamSource,
        qualityLabel: String,
        languageLabel: String,
        retentionDays: Int?,
        subtitleBundle: DownloadSubtitleBundle,
        threads: Int,
        wifiOnly: Boolean
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KestrelTheme.colors
    var retentionMode by remember { mutableStateOf(DownloadRetentionMode.PERMANENT) }
    var autoDeleteDays by remember { mutableIntStateOf(7) }
    var selectedQuality by remember { mutableStateOf("Best") }
    var selectedProviderFilter by remember { mutableStateOf<String?>(null) }
    var selectedStreamId by remember { mutableStateOf<String?>(null) }
    var subtitleBundle by remember { mutableStateOf(DownloadSubtitleBundle.ENGLISH) }
    var showTurboOptions by remember { mutableStateOf(false) }
    var threadCount by remember { mutableIntStateOf(4) }
    var wifiOnly by remember { mutableStateOf(false) }

    val (freeBytes, totalBytes) = remember { readDeviceStorageBytes() }
    val usedFraction = if (totalBytes > 0L) ((totalBytes - freeBytes).toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0.5f

    val qualityOptions = remember(streams) {
        val detected = streams.map { StreamMetadataParser.parseQuality(it) }.distinct()
            .sortedByDescending { StreamMetadataParser.qualityRank(it) }
        listOf("Best") + detected.ifEmpty { listOf("1080p", "720p", "480p", "360p") }
    }

    val providerNames = remember(streams) {
        streams.map { it.providerName }.distinct().sorted()
    }

    val filteredStreams = remember(streams, selectedQuality, selectedProviderFilter) {
        streams.filter { src ->
            val matchProvider = selectedProviderFilter == null || src.providerName == selectedProviderFilter
            val matchQuality = selectedQuality == "Best" ||
                StreamMetadataParser.parseQuality(src).equals(selectedQuality, ignoreCase = true)
            matchProvider && matchQuality
        }.sortedByDescending { StreamMetadataParser.qualityRank(StreamMetadataParser.parseQuality(it)) }
    }

    val activeStream = remember(filteredStreams, selectedStreamId) {
        filteredStreams.firstOrNull { it.id == selectedStreamId } ?: filteredStreams.firstOrNull()
    }

    val statusBarsPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarsPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = statusBarsPadding + 68.dp,
                start = 16.dp,
                end = 16.dp,
                bottom = navBarsPadding + 116.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Media Hero Transfer Summary Card + Storage Meter
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = colors.surfaceLow,
                    border = BorderStroke(1.dp, colors.borderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AsyncImage(
                                model = episode?.posterUrl ?: posterUrl,
                                contentDescription = title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .width(72.dp)
                                    .aspectRatio(0.72f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.surfaceHigh)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                val epBadge = episode?.let {
                                    when {
                                        it.season != null && it.episodeNumber != null -> "S${it.season} · E${it.episodeNumber}"
                                        it.episodeNumber != null -> "Episode ${it.episodeNumber}"
                                        else -> it.name
                                    }
                                } ?: "Feature Film"
                                Text(
                                    text = epBadge,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.accent
                                )
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isResolving) {
                                        "Scanning servers ($completedCount/$totalCount)..."
                                    } else {
                                        "${streams.size} downloadable stream${if (streams.size == 1) "" else "s"} ready"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary
                                )
                            }
                        }

                        // Storage Gauge Bar
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Outlined.SdStorage, null, tint = colors.textSecondary, modifier = Modifier.size(15.dp))
                                    Text("Device Storage", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                                }
                                Text(
                                    text = "${StreamMetadataParser.formatBytes(freeBytes)} free",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary
                                )
                            }
                            LinearProgressIndicator(
                                progress = { usedFraction },
                                color = colors.accent,
                                trackColor = colors.surfaceHigh,
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(50))
                            )
                        }
                    }
                }
            }

            // Retention Mode Segmented Control
            item {
                DownloadSectionCard(title = "Storage Retention", icon = Icons.Outlined.Folder) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.surfaceHigh)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        DownloadRetentionMode.entries.forEach { mode ->
                            val selected = retentionMode == mode
                            Surface(
                                shape = RoundedCornerShape(11.dp),
                                color = if (selected) colors.accent else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { retentionMode = mode }
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (mode == DownloadRetentionMode.PERMANENT) {
                                            Icons.Outlined.PushPin
                                        } else {
                                            Icons.Outlined.DeleteSweep
                                        },
                                        contentDescription = null,
                                        tint = if (selected) colors.onAccent else colors.textSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (selected) colors.onAccent else colors.textSecondary
                                    )
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = retentionMode == DownloadRetentionMode.TEMPORARY) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(1 to "24h", 3 to "3d", 7 to "7d", 14 to "14d", 30 to "30d").forEach { (days, label) ->
                                val active = autoDeleteDays == days
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (active) colors.accentDim else colors.surface,
                                    border = BorderStroke(1.dp, if (active) colors.accent else colors.borderSubtle),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { autoDeleteDays = days }
                                ) {
                                    Text(
                                        text = label,
                                        color = if (active) colors.accent else colors.textSecondary,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        maxLines = 1,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Quality Selector Grid
            item {
                DownloadSectionCard(title = "Video Quality", icon = Icons.Outlined.CloudDownload) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        qualityOptions.forEach { q ->
                            val selected = selectedQuality == q
                            val count = if (q == "Best") streams.size else streams.count {
                                StreamMetadataParser.parseQuality(it).equals(q, ignoreCase = true)
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) colors.accent else colors.surface,
                                border = BorderStroke(1.dp, if (selected) colors.accent else colors.borderSubtle),
                                modifier = Modifier.clickable {
                                    selectedQuality = q
                                    selectedStreamId = null
                                }
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = q,
                                        color = if (selected) colors.onAccent else colors.textPrimary,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text(
                                        text = "$count src",
                                        color = if (selected) colors.onAccent.copy(alpha = 0.8f) else colors.textMuted,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Subtitle Bundling
            item {
                DownloadSectionCard(title = "Bundle Subtitles", icon = Icons.Outlined.ClosedCaption) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(DownloadSubtitleBundle.entries) { opt ->
                            val selected = subtitleBundle == opt
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) colors.accentDim else colors.surface,
                                border = BorderStroke(1.dp, if (selected) colors.accent else colors.borderSubtle),
                                modifier = Modifier.clickable { subtitleBundle = opt }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Outlined.Subtitles, null, tint = if (selected) colors.accent else colors.textMuted, modifier = Modifier.size(15.dp))
                                    Text(
                                        text = opt.label,
                                        color = if (selected) colors.accent else colors.textPrimary,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Server & Source Selection
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Outlined.Dns, null, tint = colors.accent, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Select Server",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                    }
                    IconButton(onClick = onRefresh) {
                        if (isResolving) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = colors.accent)
                        } else {
                            Icon(Icons.Outlined.Refresh, "Refresh", tint = colors.textSecondary)
                        }
                    }
                }

                if (providerNames.isNotEmpty()) {
                    LazyRow(
                        modifier = Modifier.padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            ProviderFilterChip(
                                label = "All (${streams.size})",
                                selected = selectedProviderFilter == null,
                                onClick = { selectedProviderFilter = null }
                            )
                        }
                        items(providerNames) { pName ->
                            val c = streams.count { it.providerName == pName }
                            ProviderFilterChip(
                                label = "$pName ($c)",
                                selected = selectedProviderFilter == pName,
                                onClick = { selectedProviderFilter = pName }
                            )
                        }
                    }
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.statusErrorDim,
                        border = BorderStroke(1.dp, colors.statusError.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMessage,
                            color = colors.statusError,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            if (filteredStreams.isEmpty() && !isResolving) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = colors.surfaceLow,
                        border = BorderStroke(1.dp, colors.borderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No servers match the selected filter. Try switching quality to Best or tap Refresh.",
                            color = colors.textSecondary,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            } else {
                items(filteredStreams, key = { it.id }) { stream ->
                    val isSelected = activeStream?.id == stream.id
                    val quality = StreamMetadataParser.parseQuality(stream)
                    val language = StreamMetadataParser.parseLanguage(stream)
                    val sizeText = stream.fileSizeLabel
                        ?: stream.fileSizeBytes?.takeIf { it > 0L }?.let { StreamMetadataParser.formatBytes(it) }
                        ?: "Est. stream"
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isSelected) colors.accentDim else colors.surfaceLow,
                        border = BorderStroke(1.2.dp, if (isSelected) colors.accent else colors.borderSubtle),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedStreamId = stream.id }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSelected) colors.accent else colors.surfaceHigh),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = quality.take(4),
                                    color = if (isSelected) colors.onAccent else colors.textPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = stream.extractorName.ifBlank { stream.providerName },
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${stream.providerName} · ${stream.format.name} · $language · $sizeText",
                                    color = colors.textSecondary,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isSelected) {
                                Icon(Icons.Outlined.CheckCircle, "Selected", tint = colors.accent, modifier = Modifier.size(22.dp))
                            }
                        }
                    }
                }
            }

            // Collapsible Turbo Engine Settings
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.surfaceLow,
                    border = BorderStroke(1.dp, colors.borderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showTurboOptions = !showTurboOptions },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Outlined.Bolt, null, tint = colors.accent, modifier = Modifier.size(18.dp))
                                Text("Turbo Engine Options", fontWeight = FontWeight.Bold, color = colors.textPrimary)
                            }
                            Icon(
                                if (showTurboOptions) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                null,
                                tint = colors.textSecondary
                            )
                        }
                        AnimatedVisibility(visible = showTurboOptions) {
                            Column(
                                modifier = Modifier.padding(top = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Parallel download threads ($threadCount×)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.textSecondary
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(1, 2, 4, 8).forEach { t ->
                                        val active = threadCount == t
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (active) colors.accent else colors.surfaceHigh,
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable { threadCount = t }
                                        ) {
                                            Text(
                                                text = "${t}x",
                                                color = if (active) colors.onAccent else colors.textPrimary,
                                                fontWeight = FontWeight.Bold,
                                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                                modifier = Modifier.padding(vertical = 8.dp)
                                            )
                                        }
                                    }
                                }
                                HorizontalDivider(color = colors.borderSubtle)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Outlined.Wifi, null, tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                                        Text("Wi-Fi only", color = colors.textPrimary, style = MaterialTheme.typography.bodyMedium)
                                    }
                                    Switch(
                                        checked = wifiOnly,
                                        onCheckedChange = { wifiOnly = it },
                                        colors = SwitchDefaults.colors(checkedTrackColor = colors.accent, checkedThumbColor = colors.onAccent)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Top App Bar
        Surface(
            color = colors.surfaceLow.copy(alpha = 0.94f),
            border = BorderStroke(0.5.dp, colors.borderSubtle),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = statusBarsPadding + 8.dp, bottom = 10.dp, start = 8.dp, end = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = colors.textPrimary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Download Options", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                    Text("Choose quality, server & offline retention", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = colors.surfaceHigh,
                    modifier = Modifier.clickable(onClick = onOpenDownloadsManager)
                ) {
                    Text(
                        text = "Queue",
                        color = colors.textPrimary,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }
        }

        // Sticky Bottom Start Download Bar
        Surface(
            color = colors.surfaceLow.copy(alpha = 0.96f),
            shadowElevation = 14.dp,
            border = BorderStroke(0.5.dp, colors.borderSubtle),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = navBarsPadding + 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    enabled = activeStream != null,
                    onClick = {
                        activeStream?.let { src ->
                            onStartDownload(
                                src,
                                StreamMetadataParser.parseQuality(src),
                                StreamMetadataParser.parseLanguage(src),
                                if (retentionMode == DownloadRetentionMode.TEMPORARY) autoDeleteDays else null,
                                subtitleBundle,
                                threadCount,
                                wifiOnly
                            )
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Icon(Icons.Outlined.CloudDownload, null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    val qLabel = activeStream?.let { StreamMetadataParser.parseQuality(it) } ?: selectedQuality
                    Text(
                        text = if (activeStream != null) "Start Download · $qLabel (${threadCount}x)" else "Waiting for servers...",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleSmall
                    )
                }
            }
        }
    }
}

@Composable
private fun DownloadSectionCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable () -> Unit
) {
    val colors = KestrelTheme.colors
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colors.surfaceLow,
        border = BorderStroke(1.dp, colors.borderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(icon, null, tint = colors.accent, modifier = Modifier.size(18.dp))
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colors.textPrimary)
            }
            content()
        }
    }
}

@Composable
private fun ProviderFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = KestrelTheme.colors
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) colors.accent else colors.surfaceLow,
        border = BorderStroke(1.dp, if (selected) colors.accent else colors.borderSubtle),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            color = if (selected) colors.onAccent else colors.textSecondary,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
        )
    }
}

private fun readDeviceStorageBytes(): Pair<Long, Long> {
    return runCatching {
        val stat = StatFs(Environment.getDataDirectory().path)
        val free = stat.availableBlocksLong * stat.blockSizeLong
        val total = stat.blockCountLong * stat.blockSizeLong
        free to total
    }.getOrDefault(10_800_000_000L to 128_000_000_000L)
}
