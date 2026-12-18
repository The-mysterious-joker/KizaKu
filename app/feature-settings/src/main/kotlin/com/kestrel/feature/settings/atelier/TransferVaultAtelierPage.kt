// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.settings.atelier

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Splitscreen
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kestrel.core.designsystem.AnisuFrostedTopBar
import com.kestrel.core.designsystem.WithoutPlatformOverscroll
import com.kestrel.core.designsystem.rememberAtelierAccentColor
import com.kestrel.domain.model.DownloadStatus
import com.kestrel.domain.model.DownloadTask
import com.kestrel.core.download.HighSpeedDownloadManager
import com.kestrel.core.preferences.KestrelAtelierStore
import com.kestrel.core.preferences.KestrelSystemDeckStore
import com.kestrel.domain.model.AnisuUiRedesignSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.math.roundToInt

/**
 * Download Customization & Transfer Vault Manager integrated directly with
 * KestrelSystemDeckStore.transferVault and Kestrel's HighSpeedDownloadManager.
 */
@Composable
fun TransferVaultAtelierPage(
    settings: AnisuUiRedesignSettings,
    downloadManager: HighSpeedDownloadManager? = null,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val systemDeck by KestrelSystemDeckStore.state.collectAsStateWithLifecycle()
    val vault = systemDeck.transferVault
    val atelier by KestrelAtelierStore.state.collectAsStateWithLifecycle()
    val extras = atelier.downloadExtras
    val accent = rememberAtelierAccentColor(settings)

    val emptyFlow = remember { MutableStateFlow<List<DownloadTask>>(emptyList()) }
    val activeTasks by (downloadManager?.downloads ?: emptyFlow).collectAsStateWithLifecycle()

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri: Uri? ->
        if (treeUri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    treeUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            val friendlyLabel = treeUri.lastPathSegment
                ?.substringAfter(':', treeUri.lastPathSegment ?: "Selected Folder")
                ?.ifBlank { "Selected Folder" }
                ?: "Selected Folder"
            KestrelSystemDeckStore.updateTransferVault {
                it.copy(
                    vaultDirectoryUri = treeUri.toString(),
                    vaultDisplayLabel = friendlyLabel
                )
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        AnisuFrostedTopBar(
            title = "Parallel Vault Engine",
            subtitle = "Multi-lane downloads, SAF vault storage & live transfer queue",
            onBack = onBack,
            blurSettings = settings.frostedBlur
        )

        WithoutPlatformOverscroll {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item { AtelierSectionHeader("Storage & Quality Policy") }

                item {
                    AtelierCardGroup {
                        AtelierNavigationRow(
                            icon = Icons.Rounded.FolderOpen,
                            title = "Vault Storage Location",
                            subtitle = vault.vaultDisplayLabel.ifBlank { "App Private Storage (Default)" },
                            accent = accent,
                            onClick = { folderPicker.launch(null) }
                        )
                        if (vault.vaultDirectoryUri.isNotBlank()) {
                            AtelierRowDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(
                                    onClick = {
                                        KestrelSystemDeckStore.updateTransferVault {
                                            it.copy(vaultDirectoryUri = "", vaultDisplayLabel = "App Private Storage")
                                        }
                                    }
                                ) {
                                    Text("Reset to Default Storage", color = accent, fontSize = 12.sp)
                                }
                            }
                        }
                        AtelierRowDivider()
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AtelierPrefixIcon(icon = Icons.Rounded.HighQuality, accent = accent)
                                Spacer(Modifier.width(14.dp))
                                Column {
                                    Text(
                                        text = "Preferred Offline Quality",
                                        color = Color.White,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Target stream resolution when multiple tracks exist",
                                        color = Color.White.copy(alpha = 0.58f),
                                        fontSize = 12.sp
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            AtelierSegmentedBar(
                                options = listOf("Auto" to "Auto", "1080p" to "1080p", "720p" to "720p", "480p" to "480p"),
                                selected = extras.preferredQuality,
                                accent = accent,
                                onSelect = { quality ->
                                    KestrelAtelierStore.updateDownloadExtras { it.copy(preferredQuality = quality) }
                                }
                            )
                        }
                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Rounded.Wifi,
                            title = "Wi-Fi Only Transfers",
                            subtitle = "Pause active episode & chapter transfers on metered cellular data",
                            checked = extras.wifiOnly,
                            accent = accent,
                            onCheckedChange = { enabled ->
                                KestrelAtelierStore.updateDownloadExtras { it.copy(wifiOnly = enabled) }
                            }
                        )
                    }
                }

                item { AtelierSectionHeader("Parallel Engine & Multi-Thread Lanes") }

                item {
                    AtelierCardGroup {
                        AtelierSliderRow(
                            icon = Icons.Rounded.DownloadForOffline,
                            title = "Parallel Queue Cap",
                            subtitle = "Simultaneous downloads processed by HighSpeedDownloadManager",
                            value = vault.parallelQueueCap.toFloat(),
                            valueRange = 1f..8f,
                            steps = 6,
                            displayValue = "${vault.parallelQueueCap} tasks",
                            accent = accent,
                            onValueChange = { raw ->
                                val cap = raw.roundToInt().coerceIn(1, 8)
                                KestrelSystemDeckStore.updateTransferVault { it.copy(parallelQueueCap = cap) }
                            }
                        )
                        AtelierRowDivider()
                        AtelierSliderRow(
                            icon = Icons.Rounded.Speed,
                            title = "HLS Stream Lanes",
                            subtitle = "Concurrent M3U8 segment workers per episode",
                            value = vault.hlsStreamLanes.toFloat(),
                            valueRange = 1f..16f,
                            steps = 14,
                            displayValue = "${vault.hlsStreamLanes} lanes",
                            accent = accent,
                            onValueChange = { raw ->
                                val lanes = raw.roundToInt().coerceIn(1, 16)
                                KestrelSystemDeckStore.updateTransferVault { it.copy(hlsStreamLanes = lanes) }
                            }
                        )
                        AtelierRowDivider()
                        AtelierSliderRow(
                            icon = Icons.Rounded.Splitscreen,
                            title = "File Split Streams",
                            subtitle = "HTTP byte-range connections for direct MP4/MKV files",
                            value = vault.fileSplitStreams.toFloat(),
                            valueRange = 1f..12f,
                            steps = 10,
                            displayValue = "${vault.fileSplitStreams} splits",
                            accent = accent,
                            onValueChange = { raw ->
                                val splits = raw.roundToInt().coerceIn(1, 12)
                                KestrelSystemDeckStore.updateTransferVault { it.copy(fileSplitStreams = splits) }
                            }
                        )
                    }
                }

                item { AtelierSectionHeader("Completion & Resilience") }

                item {
                    AtelierCardGroup {
                        AtelierToggleRow(
                            icon = Icons.Rounded.NotificationsActive,
                            title = "Rich Completion Alerts",
                            subtitle = "Show notification banner with artwork when downloads finish",
                            checked = vault.richCompletionAlerts,
                            accent = accent,
                            onCheckedChange = { enabled ->
                                KestrelSystemDeckStore.updateTransferVault { it.copy(richCompletionAlerts = enabled) }
                            }
                        )
                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Rounded.Refresh,
                            title = "Auto-Retry Interrupted Chunks",
                            subtitle = "Automatically resume dropped segments after network recovery",
                            checked = extras.autoRetryInterrupted,
                            accent = accent,
                            onCheckedChange = { enabled ->
                                KestrelAtelierStore.updateDownloadExtras { it.copy(autoRetryInterrupted = enabled) }
                            }
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AtelierSectionHeader("Live Transfer Queue (${activeTasks.size})")
                        if (activeTasks.any { it.status == DownloadStatus.COMPLETED || it.status == DownloadStatus.FAILED }) {
                            TextButton(onClick = { downloadManager?.clearFinishedTasks() }) {
                                Icon(Icons.Rounded.DeleteSweep, null, tint = accent, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Clear Finished", color = accent, fontSize = 12.sp)
                            }
                        }
                    }
                }

                item {
                    AtelierCardGroup {
                        if (activeTasks.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Transfer Vault is idle",
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Queued episodes and chapters from Kestrel will appear here with real-time progress controls.",
                                    color = Color.White.copy(alpha = 0.56f),
                                    fontSize = 12.sp
                                )
                            }
                        } else {
                            activeTasks.forEachIndexed { idx, task ->
                                if (idx > 0) AtelierRowDivider()
                                DownloadTaskQueueRow(
                                    task = task,
                                    accent = accent,
                                    onPause = { downloadManager?.pauseDownload(task.id) },
                                    onResume = { downloadManager?.resumeDownload(task.id) },
                                    onCancel = { downloadManager?.cancelDownload(task.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadTaskQueueRow(
    task: DownloadTask,
    accent: Color,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit
) {
    val pct = (task.progressFraction * 100f).roundToInt().coerceIn(0, 100)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${task.status.name} · $pct%",
                    color = Color.White.copy(alpha = 0.60f),
                    fontSize = 11.5.sp
                )
            }
            if (task.status == DownloadStatus.DOWNLOADING) {
                IconButton(onClick = onPause) {
                    Icon(Icons.Rounded.Pause, "Pause", tint = Color.White)
                }
            } else if (task.status == DownloadStatus.PAUSED || task.status == DownloadStatus.FAILED) {
                IconButton(onClick = onResume) {
                    Icon(Icons.Rounded.PlayArrow, "Resume", tint = accent)
                }
            }
            IconButton(onClick = onCancel) {
                Icon(Icons.Rounded.Cancel, "Cancel", tint = Color(0xFFFF8A80))
            }
        }
        Spacer(Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { task.progressFraction.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape),
            color = accent,
            trackColor = Color.White.copy(alpha = 0.14f)
        )
    }
}
