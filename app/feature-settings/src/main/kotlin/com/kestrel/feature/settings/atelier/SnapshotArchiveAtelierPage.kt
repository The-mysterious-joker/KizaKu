// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.settings.atelier

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kestrel.core.designsystem.AnisuFrostedTopBar
import com.kestrel.core.designsystem.WithoutPlatformOverscroll
import com.kestrel.core.designsystem.computeOnAccent
import com.kestrel.core.designsystem.rememberAtelierAccentColor
import com.kestrel.core.preferences.KestrelAtelierStore
import com.kestrel.domain.model.AnisuUiRedesignSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayInputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.zip.GZIPInputStream
import java.util.zip.ZipInputStream

@Composable
fun SnapshotArchiveAtelierPage(
    settings: AnisuUiRedesignSettings,
    animeCount: Int = 0,
    mangaCount: Int = 0,
    novelCount: Int = 0,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onClearCache: (() -> Unit)? = null,
    vaultViewModel: VaultSnapshotViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val atelier by KestrelAtelierStore.state.collectAsStateWithLifecycle()
    val metrics by vaultViewModel.metrics.collectAsStateWithLifecycle()
    val archive = atelier.archiveSync
    val accent = rememberAtelierAccentColor(settings)
    val onAccent = computeOnAccent(accent)
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        vaultViewModel.refreshMetrics()
    }

    var showExportDialog by remember { mutableStateOf(false) }
    var showGistDialog by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf<String?>(null) }
    var statusIsError by remember { mutableStateOf(false) }
    var busyCloud by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            busyCloud = true
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val payload = vaultViewModel.buildFullSnapshotJson(
                        animeCount = animeCount,
                        mangaCount = mangaCount,
                        novelCount = novelCount
                    )
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(payload.toByteArray(Charsets.UTF_8))
                    } ?: error("Unable to open output stream for destination file.")
                }
            }
            busyCloud = false
            result.onSuccess {
                val stamp = SimpleDateFormat("MMM dd, HH:mm", Locale.US).format(Date())
                val name = uri.lastPathSegment?.substringAfterLast('/') ?: "kestrel_backup.kestrel"
                KestrelAtelierStore.updateArchiveSync {
                    it.copy(lastBackupTimestampLabel = stamp, lastBackupFileName = name)
                }
                statusIsError = false
                statusBanner = "Full Vault Snapshot exported to $name"
            }.onFailure { err ->
                statusIsError = true
                statusBanner = "Export failed: ${err.message ?: "Write error"}"
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            busyCloud = true
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: error("Unable to read selected archive.")
                    val fileName = uri.lastPathSegment?.substringAfterLast('/') ?: "archive"
                    val text = extractArchiveTextPayload(bytes, fileName)
                    vaultViewModel.restoreFromPayload(text, fileName).getOrThrow()
                }
            }
            busyCloud = false
            result.onSuccess { msg ->
                statusIsError = false
                statusBanner = msg
            }.onFailure { err ->
                statusIsError = true
                statusBanner = "Restore failed: ${err.message ?: "Invalid archive"}"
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
            title = "Vault Snapshot Sync",
            subtitle = "Export & restore watch history, enabled settings & installed repositories",
            onBack = onBack,
            blurSettings = settings.frostedBlur
        )

        WithoutPlatformOverscroll {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Live Vault Inventory Overview
                item {
                    AtelierCardGroup {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Ready to Snapshot",
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                if (archive.lastBackupTimestampLabel.isNotBlank()) {
                                    Text(
                                        text = "Last: ${archive.lastBackupTimestampLabel}",
                                        color = accent,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                VaultStatChip(
                                    label = "History",
                                    value = "${metrics.watchHistoryCount}",
                                    accent = accent,
                                    modifier = Modifier.weight(1f)
                                )
                                VaultStatChip(
                                    label = "Library",
                                    value = "${metrics.favoriteTitlesCount + metrics.mangaLibraryCount}",
                                    accent = accent,
                                    modifier = Modifier.weight(1f)
                                )
                                VaultStatChip(
                                    label = "Repos",
                                    value = "${metrics.streamRepoCount + metrics.mangaRepoCount}",
                                    accent = accent,
                                    modifier = Modifier.weight(1f)
                                )
                                VaultStatChip(
                                    label = "Plugins",
                                    value = "${metrics.installedPluginsCount}",
                                    accent = accent,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // Status Feedback Banner
                if (statusBanner != null) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (statusIsError) Color(0x33FF5252) else accent.copy(alpha = 0.16f)
                                )
                                .border(
                                    1.dp,
                                    if (statusIsError) Color(0x88FF5252) else accent.copy(alpha = 0.45f),
                                    RoundedCornerShape(16.dp)
                                )
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (statusIsError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = if (statusIsError) Color(0xFFFF8A80) else accent,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = statusBanner!!,
                                color = Color.White,
                                fontSize = 12.5.sp,
                                lineHeight = 17.sp,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Local File Export & Restore
                item { AtelierSectionHeader("Portable Backup & Restore") }

                item {
                    AtelierCardGroup {
                        AtelierNavigationRow(
                            icon = Icons.Rounded.FileUpload,
                            title = "Export Vault Snapshot",
                            subtitle = if (busyCloud) "Preparing vault archive..." else "Save watch history, favorites, all settings & installed repositories to a .kestrel file",
                            accent = accent,
                            onClick = { showExportDialog = true }
                        )
                        AtelierRowDivider()
                        AtelierNavigationRow(
                            icon = Icons.Rounded.FileDownload,
                            title = "Import & Restore Archive",
                            subtitle = "Restore .kestrel, .json, .zip, or .gz backup directly into your library, settings & repos",
                            accent = accent,
                            onClick = { importLauncher.launch(arrayOf("*/*")) }
                        )
                        if (onClearCache != null) {
                            AtelierRowDivider()
                            AtelierNavigationRow(
                                icon = Icons.Rounded.History,
                                title = "Clear Image & Details Cache",
                                subtitle = "Free cached thumbnails and provider metadata without touching your data",
                                accent = accent,
                                onClick = onClearCache
                            )
                        }
                    }
                }

                // Selective Sections Included
                item { AtelierSectionHeader("Included Snapshot Sections") }

                item {
                    AtelierCardGroup {
                        AtelierToggleRow(
                            icon = Icons.Rounded.History,
                            title = "Watch & Reading History",
                            subtitle = "Resume timestamps, last watched episodes & read manga/novel chapters",
                            checked = archive.includeHistory,
                            accent = accent,
                            onCheckedChange = { enabled ->
                                KestrelAtelierStore.updateArchiveSync { it.copy(includeHistory = enabled) }
                            }
                        )
                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Rounded.CollectionsBookmark,
                            title = "Library & Favorites",
                            subtitle = "Saved anime, movies, shows, manga & novel library shelves",
                            checked = archive.includeLibrary,
                            accent = accent,
                            onCheckedChange = { enabled ->
                                KestrelAtelierStore.updateArchiveSync { it.copy(includeLibrary = enabled) }
                            }
                        )
                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Rounded.Settings,
                            title = "All Enabled App Settings",
                            subtitle = "Theme, Aura Glass, Player HUD, Reader prefs, Proxy, Downloads, Badges & Circle options",
                            checked = archive.includeSettings,
                            accent = accent,
                            onCheckedChange = { enabled ->
                                KestrelAtelierStore.updateArchiveSync { it.copy(includeSettings = enabled) }
                            }
                        )
                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Rounded.Extension,
                            title = "Installed Repositories & Extensions",
                            subtitle = "All added stream repos, manga/novel repos, installed plugins & custom scrapers",
                            checked = archive.includeExtensions,
                            accent = accent,
                            onCheckedChange = { enabled ->
                                KestrelAtelierStore.updateArchiveSync { it.copy(includeExtensions = enabled) }
                            }
                        )
                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Rounded.Layers,
                            title = "Detail Stage Studio Layout",
                            subtitle = "Custom dragged button positions, tab order, icon size & backdrop blur",
                            checked = archive.includeDetailStudio,
                            accent = accent,
                            onCheckedChange = { enabled ->
                                KestrelAtelierStore.updateArchiveSync { it.copy(includeDetailStudio = enabled) }
                            }
                        )
                    }
                }

                // Private GitHub Gist Cloud Sync
                item { AtelierSectionHeader("Private Cloud Vault (GitHub Gist)") }

                item {
                    val isConnected = archive.githubUserLogin.isNotBlank() &&
                        KestrelAtelierStore.readGithubGistToken().isNotBlank()
                    AtelierCardGroup {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(accent.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isConnected) Icons.Rounded.CloudDone else Icons.Rounded.Key,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isConnected) "Connected as @${archive.githubUserLogin}" else "Connect Private GitHub Gist",
                                        color = Color.White,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = if (isConnected && archive.lastGistSyncLabel.isNotBlank()) {
                                            "Last cloud sync: ${archive.lastGistSyncLabel}"
                                        } else {
                                            "Push & pull full Vault Snapshots across devices using your own secret Gist"
                                        },
                                        color = Color.White.copy(alpha = 0.60f),
                                        fontSize = 11.5.sp
                                    )
                                }
                                TextButton(onClick = { showGistDialog = true }) {
                                    Text(if (isConnected) "Manage" else "Connect", color = accent, fontWeight = FontWeight.Bold)
                                }
                            }

                            if (isConnected) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            scope.launch {
                                                busyCloud = true
                                                val token = KestrelAtelierStore.readGithubGistToken()
                                                val payload = vaultViewModel.buildFullSnapshotJson(
                                                    animeCount = animeCount,
                                                    mangaCount = mangaCount,
                                                    novelCount = novelCount
                                                )
                                                val res = pushSnapshotToGithubGist(
                                                    token = token,
                                                    existingGistId = archive.githubGistId,
                                                    snapshotJson = payload
                                                )
                                                busyCloud = false
                                                res.onSuccess { newGistId ->
                                                    val stamp = SimpleDateFormat("MMM dd, HH:mm", Locale.US).format(Date())
                                                    KestrelAtelierStore.updateArchiveSync {
                                                        it.copy(githubGistId = newGistId, lastGistSyncLabel = stamp)
                                                    }
                                                    statusIsError = false
                                                    statusBanner = "Pushed full Vault Snapshot to private Gist ($newGistId)."
                                                }.onFailure { err ->
                                                    statusIsError = true
                                                    statusBanner = "Cloud push failed: ${err.message}"
                                                }
                                            }
                                        },
                                        enabled = !busyCloud,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent)
                                    ) {
                                        if (busyCloud) {
                                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = onAccent)
                                        } else {
                                            Icon(Icons.Rounded.CloudUpload, null, modifier = Modifier.size(17.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Push", fontWeight = FontWeight.Bold)
                                        }
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            scope.launch {
                                                val gistId = archive.githubGistId
                                                if (gistId.isBlank()) {
                                                    statusIsError = true
                                                    statusBanner = "Push a snapshot first or enter a Gist ID in Manage."
                                                    return@launch
                                                }
                                                busyCloud = true
                                                val token = KestrelAtelierStore.readGithubGistToken()
                                                val pullRes = pullSnapshotFromGithubGist(token = token, gistId = gistId)
                                                val restoreRes = pullRes.mapCatching { jsonStr ->
                                                    vaultViewModel.restoreFromPayload(jsonStr, "GitHub Gist").getOrThrow()
                                                }
                                                busyCloud = false
                                                restoreRes.onSuccess { msg ->
                                                    statusIsError = false
                                                    statusBanner = msg
                                                }.onFailure { err ->
                                                    statusIsError = true
                                                    statusBanner = "Cloud restore failed: ${err.message}"
                                                }
                                            }
                                        },
                                        enabled = !busyCloud,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Icon(Icons.Rounded.CloudDownload, null, tint = Color.White, modifier = Modifier.size(17.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Pull", color = Color.White, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showExportDialog) {
        Dialog(onDismissRequest = { showExportDialog = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.90f)
                    .clip(RoundedCornerShape(26.dp))
                    .background(Color(0xF6101319))
                    .border(1.dp, accent.copy(alpha = 0.30f), RoundedCornerShape(26.dp))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Rounded.Backup, null, tint = accent, modifier = Modifier.size(24.dp))
                    Text("Create Vault Snapshot", color = Color.White, fontSize = 17.5.sp, fontWeight = FontWeight.Bold)
                }
                Text(
                    text = "Exports your selected Watch History (${metrics.watchHistoryCount}), Library (${metrics.favoriteTitlesCount + metrics.mangaLibraryCount}), Repositories (${metrics.streamRepoCount + metrics.mangaRepoCount}), Plugins (${metrics.installedPluginsCount}), and all enabled settings into one portable .kestrel file.",
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { showExportDialog = false },
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Cancel", color = Color.White)
                    }
                    Button(
                        onClick = {
                            showExportDialog = false
                            val dateStamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                            exportLauncher.launch("kestrel_vault_$dateStamp.kestrel")
                        },
                        modifier = Modifier
                            .weight(1.2f)
                            .height(44.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent)
                    ) {
                        Text("Choose Folder", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showGistDialog) {
        GithubGistConfigDialog(
            connectedLogin = archive.githubUserLogin,
            existingGistId = archive.githubGistId,
            accent = accent,
            onConnected = { login, token, gistId ->
                KestrelAtelierStore.saveGithubGistToken(token)
                KestrelAtelierStore.updateArchiveSync {
                    it.copy(githubUserLogin = login, githubGistId = gistId)
                }
                showGistDialog = false
                statusIsError = false
                statusBanner = "Connected private GitHub Gist as @$login"
            },
            onDisconnect = {
                KestrelAtelierStore.clearGithubGistToken()
                showGistDialog = false
                statusIsError = false
                statusBanner = "Disconnected GitHub Gist account."
            },
            onDismiss = { showGistDialog = false }
        )
    }
}

@Composable
private fun VaultStatChip(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.verticalGradient(
                    listOf(accent.copy(alpha = 0.14f), Color.White.copy(alpha = 0.05f))
                )
            )
            .border(
                1.dp,
                Brush.verticalGradient(listOf(accent.copy(alpha = 0.40f), Color.White.copy(alpha = 0.08f))),
                RoundedCornerShape(16.dp)
            )
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, color = accent, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(2.dp))
        Text(label, color = Color.White.copy(alpha = 0.64f), fontSize = 10.5.sp)
    }
}

@Composable
private fun GithubGistConfigDialog(
    connectedLogin: String,
    existingGistId: String,
    accent: Color,
    onConnected: (login: String, token: String, gistId: String) -> Unit,
    onDisconnect: () -> Unit,
    onDismiss: () -> Unit
) {
    val onAccent = computeOnAccent(accent)
    val scope = rememberCoroutineScope()
    var tokenInput by remember { mutableStateOf(KestrelAtelierStore.readGithubGistToken()) }
    var gistIdInput by remember { mutableStateOf(existingGistId) }
    var verifying by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .clip(RoundedCornerShape(26.dp))
                .background(Color(0xF6101319))
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(26.dp))
                .padding(20.dp)
        ) {
            Text("Private GitHub Gist Sync", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Paste a GitHub Personal Access Token with 'gist' scope. Stored locally on your device only.",
                color = Color.White.copy(alpha = 0.64f),
                fontSize = 12.sp
            )
            Spacer(Modifier.height(14.dp))
            OutlinedTextField(
                value = tokenInput,
                onValueChange = {
                    tokenInput = it
                    errorMsg = null
                },
                label = { Text("GitHub PAT (gist scope)") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accent,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                )
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = gistIdInput,
                onValueChange = { gistIdInput = it },
                label = { Text("Existing Gist ID (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accent,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                )
            )
            if (errorMsg != null) {
                Spacer(Modifier.height(8.dp))
                Text(errorMsg!!, color = Color(0xFFFF7A7A), fontSize = 12.sp)
            }
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (connectedLogin.isNotBlank()) {
                    TextButton(onClick = onDisconnect) {
                        Text("Disconnect", color = Color(0xFFFF8A80))
                    }
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = Color.White.copy(alpha = 0.7f))
                }
                Button(
                    onClick = {
                        val trimmedToken = tokenInput.trim()
                        if (trimmedToken.length < 10) {
                            errorMsg = "Enter a valid GitHub Personal Access Token."
                            return@Button
                        }
                        verifying = true
                        errorMsg = null
                        scope.launch {
                            val res = verifyGithubUser(trimmedToken)
                            verifying = false
                            res.onSuccess { login ->
                                onConnected(login, trimmedToken, gistIdInput.trim())
                            }.onFailure { err ->
                                errorMsg = err.message ?: "Authentication failed"
                            }
                        }
                    },
                    enabled = !verifying,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent)
                ) {
                    if (verifying) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = onAccent)
                    } else {
                        Text("Connect", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

private fun extractArchiveTextPayload(bytes: ByteArray, fileName: String): String {
    if (bytes.size >= 2 && bytes[0] == 0x1F.toByte() && bytes[1] == 0x8B.toByte()) {
        return GZIPInputStream(ByteArrayInputStream(bytes)).bufferedReader(Charsets.UTF_8).use { it.readText() }
    }
    if (bytes.size >= 2 && bytes[0] == 'P'.code.toByte() && bytes[1] == 'K'.code.toByte()) {
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory && (entry.name.endsWith(".json") || entry.name.endsWith(".kestrel"))) {
                    return zis.readBytes().toString(Charsets.UTF_8)
                }
                entry = zis.nextEntry
            }
        }
        error("No JSON or .kestrel manifest found inside ZIP archive ($fileName).")
    }
    return bytes.toString(Charsets.UTF_8)
}

private fun buildGistHttpClient(): OkHttpClient = OkHttpClient.Builder()
    .connectTimeout(8, TimeUnit.SECONDS)
    .readTimeout(12, TimeUnit.SECONDS)
    .build()

private suspend fun verifyGithubUser(token: String): Result<String> = withContext(Dispatchers.IO) {
    runCatching {
        val request = Request.Builder()
            .url("https://api.github.com/user")
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/vnd.github+json")
            .get()
            .build()
        buildGistHttpClient().newCall(request).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error("GitHub API rejected token (HTTP ${resp.code}).")
            val obj = Json.parseToJsonElement(body).jsonObject
            obj["login"]?.jsonPrimitive?.content ?: error("Could not read GitHub username.")
        }
    }
}

private suspend fun pushSnapshotToGithubGist(
    token: String,
    existingGistId: String,
    snapshotJson: String
): Result<String> = withContext(Dispatchers.IO) {
    runCatching {
        val payloadObj: JsonObject = buildJsonObject {
            put("description", "Kestrel Full Vault Snapshot")
            put("public", false)
            put("files", buildJsonObject {
                put("kestrel_vault_snapshot.json", buildJsonObject {
                    put("content", snapshotJson)
                })
            })
        }
        val mediaType = "application/json; charset=utf-8".toMediaType()
        val body = payloadObj.toString().toRequestBody(mediaType)
        val url = if (existingGistId.isNotBlank()) {
            "https://api.github.com/gists/$existingGistId"
        } else {
            "https://api.github.com/gists"
        }
        val reqBuilder = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/vnd.github+json")
        val request = if (existingGistId.isNotBlank()) reqBuilder.patch(body).build() else reqBuilder.post(body).build()

        buildGistHttpClient().newCall(request).execute().use { resp ->
            val respBody = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            val obj = Json.parseToJsonElement(respBody).jsonObject
            obj["id"]?.jsonPrimitive?.content ?: error("Missing Gist ID in response.")
        }
    }
}

private suspend fun pullSnapshotFromGithubGist(
    token: String,
    gistId: String
): Result<String> = withContext(Dispatchers.IO) {
    runCatching {
        val request = Request.Builder()
            .url("https://api.github.com/gists/$gistId")
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/vnd.github+json")
            .get()
            .build()
        buildGistHttpClient().newCall(request).execute().use { resp ->
            val respBody = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            val obj = Json.parseToJsonElement(respBody).jsonObject
            val files = obj["files"]?.jsonObject ?: error("No files found in Gist.")
            val target = files["kestrel_vault_snapshot.json"]?.jsonObject
                ?: files["kestrel_atelier_snapshot.json"]?.jsonObject
                ?: files.values.firstOrNull()?.jsonObject
                ?: error("Gist contains no readable snapshot file.")
            target["content"]?.jsonPrimitive?.content ?: error("Snapshot file content is empty.")
        }
    }
}

