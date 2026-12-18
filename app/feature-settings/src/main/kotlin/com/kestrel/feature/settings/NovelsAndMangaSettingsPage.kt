// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.settings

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kestrel.core.designsystem.KestrelTheme
import coil3.compose.AsyncImage
import com.kestrel.core.designsystem.AnisuFrostedCard
import com.kestrel.core.designsystem.AnisuFrostedTopBar
import com.kestrel.core.designsystem.WithoutPlatformOverscroll
import com.kestrel.core.designsystem.kestrelNavClearance
import com.kestrel.core.designsystem.rememberKestrelFling
import com.kestrel.core.designsystem.rememberKestrelImageRequest
import com.kestrel.domain.model.MangaExtensionInstallState
import com.kestrel.domain.model.MangaExtensionMetadata
import com.kestrel.domain.model.MangaPluginKind
import com.kestrel.domain.model.MangaRepoConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

enum class SourceCatalogScope {
    ALL,
    MANGA_ONLY,
    NOVELS_ONLY
}

private enum class NovelsMangaFilterChip(val label: String) {
    ALL("All"),
    MANGA("Manga"),
    NOVELS("Novels"),
    ANIYOMI("Aniyomi"),
    SUWATTE("Suwatte"),
    PAPERBACK("Paperback"),
    AIDOKU("Aidoku"),
    SEANIME("Seanime"),
    LNREADER("LNReader"),
    IREADER("IReader"),
    TSUNDOKU("Tsundoku"),
    KOTATSU("Kotatsu")
}

private fun MangaExtensionMetadata.matchesScope(scope: SourceCatalogScope): Boolean = when (scope) {
    SourceCatalogScope.ALL -> true
    SourceCatalogScope.MANGA_ONLY -> !isNovelExtension
    SourceCatalogScope.NOVELS_ONLY -> isNovelExtension
}

private fun MangaRepoConfig.matchesScope(
    scope: SourceCatalogScope,
    extensionsInRepo: List<MangaExtensionMetadata>
): Boolean = when (scope) {
    SourceCatalogScope.ALL -> true
    SourceCatalogScope.MANGA_ONLY -> {
        if (extensionsInRepo.isNotEmpty()) {
            extensionsInRepo.any { !it.isNovelExtension }
        } else {
            val u = (url + " " + resolvedUrl + " " + name).lowercase(Locale.US)
            !u.contains("lnreader") && !u.contains("novel_index") && !u.contains("shuyuan") &&
                !u.contains("ireader") && !u.contains("novelsourcery") && !u.contains("tsundoku")
        }
    }
    SourceCatalogScope.NOVELS_ONLY -> {
        if (extensionsInRepo.isNotEmpty()) {
            extensionsInRepo.any { it.isNovelExtension }
        } else {
            val u = (url + " " + resolvedUrl + " " + name).lowercase(Locale.US)
            u.contains("lnreader") || u.contains("ireader") || u.contains("tsundoku") ||
                u.contains("novelsourcery") || u.contains("novel") || u.contains("legado") ||
                u.contains("shuyuan") || u.contains("booksource") || u.contains("suwatte") ||
                u.contains("paperback")
        }
    }
}

private fun MangaExtensionMetadata.toAuraPluginInfo(repoName: String): AuraPluginInfoModel {
    val cleanDomain = sources.firstOrNull { it.baseUrl.isNotBlank() }?.baseUrl
    return AuraPluginInfoModel(
        name = name,
        ecosystem = pluginKind.appGroupName,
        version = versionName.ifBlank { "1.0" },
        tags = buildList {
            add(if (isNovelExtension) "Light Novels" else "Manga")
            add(pluginKind.badge)
            if (isNsfw) add("18+")
        },
        language = lang.uppercase(Locale.US).ifBlank { "EN" },
        description = buildString {
            append("$name provides ")
            append(if (isNovelExtension) "light novels and web fiction" else "manga, manhwa and comics")
            append(" via ${pluginKind.badge} inside Kestrel's native reader.")
            if (!cleanDomain.isNullOrBlank()) {
                append(" Primary source: $cleanDomain")
            }
        },
        repoName = repoName.ifBlank { pluginKind.badge },
        sourceUrl = cleanDomain ?: apkUrl,
        iconUrl = iconUrl,
        isReaderSource = true
    )
}

/**
 * Settings -> Novels & Manga ("Installs" screen) supporting LNReader v3, Kotatsu Parsers,
 * and Aniyomi / Keiyoushi repositories. Styled in Kestrel Aura Glass UI with a unified dynamic accent,
 * minimalist icons, and clickable plugin cards opening the Plugin Information sheet.
 */
@Composable
internal fun NovelsAndMangaInstallsPage(
    state: MangaSourceUiState,
    scope: SourceCatalogScope = SourceCatalogScope.ALL,
    onBack: () -> Unit,
    onOpenPluginDownload: (repoId: String?) -> Unit,
    onRepoInputChanged: (String) -> Unit,
    onAddRepo: () -> Unit,
    onRefreshAll: () -> Unit,
    onUpdateAll: () -> Unit,
    onUninstallAll: () -> Unit,
    onRefreshRepo: (String) -> Unit,
    onInstallAllInRepo: (String) -> Unit,
    onDeleteRepo: (String) -> Unit,
    onRestoreDefaults: () -> Unit,
    onInstallExtension: (MangaExtensionMetadata) -> Unit,
    onUninstallExtension: (String) -> Unit,
    onDismissBanner: () -> Unit
) = RepoThemeScopeHost { _, _ ->
    val style = rememberAuraResolvedStyle()
    val accent = style.accent
    val onAccent = style.onAccent
    val blur = style.blurSettings
    val navClearance = kestrelNavClearance()

    var showSearchBar by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showHeaderMenu by remember { mutableStateOf(false) }
    var showAddRepoDialog by remember { mutableStateOf(false) }
    var selectedExtensionForInfo by remember { mutableStateOf<MangaExtensionMetadata?>(null) }

    val q = remember(searchQuery) { searchQuery.trim().lowercase(Locale.US) }
    val derived by produceState(
        initialValue = NovelsMangaInstallsDerived(),
        state.extensions,
        state.repos,
        scope,
        q
    ) {
        value = withContext(Dispatchers.Default) {
            val scopedExtensions = state.extensions.filter { it.matchesScope(scope) }
            val extensionsByRepoAll = state.extensions.groupBy { it.repoId }
            val scopedRepos = state.repos.filter { repo ->
                repo.matchesScope(scope, extensionsByRepoAll[repo.id].orEmpty())
            }
            val installedPlugins = scopedExtensions.filter {
                it.installState == MangaExtensionInstallState.INSTALLED
            }
            val filteredRepos = if (q.isEmpty()) {
                scopedRepos
            } else {
                scopedRepos.filter {
                    it.name.lowercase(Locale.US).contains(q) || it.url.lowercase(Locale.US).contains(q)
                }
            }
            val filteredInstalled = if (q.isEmpty()) {
                installedPlugins
            } else {
                installedPlugins.filter {
                    it.name.lowercase(Locale.US).contains(q) || it.lang.lowercase(Locale.US).contains(q)
                }
            }
            val countByRepo = scopedExtensions.groupingBy { it.repoId }.eachCount()
            NovelsMangaInstallsDerived(
                scopedRepos = scopedRepos,
                installedPlugins = installedPlugins,
                filteredRepos = filteredRepos,
                filteredInstalled = filteredInstalled,
                countByRepo = countByRepo
            )
        }
    }
    val scopedRepos = derived.scopedRepos
    val installedPlugins = derived.installedPlugins
    val filteredRepos = derived.filteredRepos
    val filteredInstalled = derived.filteredInstalled
    val countByRepo = derived.countByRepo
    val repoNameById = remember(state.repos) { state.repos.associate { it.id to it.name } }

    val pageTitle = when (scope) {
        SourceCatalogScope.MANGA_ONLY -> "Manga Sources"
        SourceCatalogScope.NOVELS_ONLY -> "Novel Sources"
        SourceCatalogScope.ALL -> "Novels & Manga"
    }

    Box(modifier = Modifier.fillMaxSize()) {
        WithoutPlatformOverscroll {
            LazyColumn(
                state = rememberLazyListState(),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = 92.dp,
                    start = 16.dp,
                    end = 16.dp,
                    bottom = navClearance + 28.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                flingBehavior = rememberKestrelFling(1.24f)
            ) {
                state.bannerMessage?.let { msg ->
                    item(key = "nm_banner") {
                        NovelsBannerCard(
                            message = msg,
                            isError = state.bannerIsError,
                            accent = accent,
                            onDismiss = onDismissBanner
                        )
                    }
                }

                if (showSearchBar) {
                    item(key = "nm_search") {
                        AnisuFrostedCard(blurSettings = blur, modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = {
                                    Text("Search repos or installed plugins...", color = style.textMuted, fontSize = 13.5.sp)
                                },
                                leadingIcon = { Icon(Icons.Outlined.Search, null, tint = style.textSecondary) },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(Icons.Outlined.Close, "Clear", tint = style.textSecondary)
                                        }
                                    }
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(6.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = auraTextFieldColors(accent)
                            )
                        }
                    }
                }

                // Overview Split Card
                item(key = "nm_summary_card") {
                    AuraSectionLabel("OVERVIEW")
                    AnisuFrostedCard(blurSettings = blur, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                AuraCircleIconBadge(icon = Icons.Outlined.FolderOpen, accent = accent, size = 42.dp)
                                Column {
                                    Text(
                                        text = "${scopedRepos.size}",
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = style.textPrimary
                                    )
                                    Text(
                                        text = "Repositories",
                                        fontSize = 12.sp,
                                        color = style.textSecondary
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(38.dp)
                                    .background(style.divider)
                            )
                            Spacer(Modifier.width(16.dp))
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onOpenPluginDownload(null) },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                AuraCircleIconBadge(icon = Icons.Outlined.Extension, accent = accent, size = 42.dp)
                                Column {
                                    Text(
                                        text = "${installedPlugins.size}",
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = style.textPrimary
                                    )
                                    Text(
                                        text = "Installed",
                                        fontSize = 12.sp,
                                        color = style.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                // Action Pills Row: Refresh | Update All | Uninstall All
                item(key = "nm_action_pills") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NovelsAuraActionCard(
                            icon = Icons.Outlined.Refresh,
                            label = "Refresh",
                            accent = accent,
                            onClick = onRefreshAll,
                            modifier = Modifier.weight(1f)
                        )
                        NovelsAuraActionCard(
                            icon = Icons.Outlined.Download,
                            label = "Update All",
                            accent = accent,
                            onClick = onUpdateAll,
                            modifier = Modifier.weight(1.1f)
                        )
                        NovelsAuraActionCard(
                            icon = Icons.Outlined.DeleteOutline,
                            label = "Uninstall",
                            accent = Color(0xFFFB7185),
                            onClick = onUninstallAll,
                            modifier = Modifier.weight(1.1f)
                        )
                    }
                }

                // Repositories Section Header
                item(key = "nm_repos_header") {
                    Spacer(Modifier.height(2.dp))
                    AuraSectionLabel("REPOSITORIES (${filteredRepos.size})")
                }

                items(filteredRepos, key = { "nm_repo_${it.id}" }) { repo ->
                    val pluginCount = countByRepo[repo.id] ?: 0
                    val isRefreshing = repo.id in state.refreshingRepoIds
                    NovelsRepoRowCard(
                        repo = repo,
                        pluginCount = pluginCount,
                        isRefreshing = isRefreshing,
                        onClick = { onOpenPluginDownload(repo.id) },
                        onRefresh = { onRefreshRepo(repo.id) },
                        onInstallAll = { onInstallAllInRepo(repo.id) },
                        onDelete = { onDeleteRepo(repo.id) }
                    )
                }

                // Installed Plugins Section Header + "See All ->" button
                item(key = "nm_installed_header") {
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "INSTALLED PLUGINS (${installedPlugins.size})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.9.sp,
                            color = style.textMuted
                        )
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(accent.copy(alpha = 0.14f))
                                .clickable { onOpenPluginDownload(null) }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "See All",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = accent
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                if (filteredInstalled.isEmpty()) {
                    item(key = "nm_installed_empty") {
                        AnisuFrostedCard(
                            blurSettings = blur,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenPluginDownload(null) }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "No Novel or Manga plugins installed yet",
                                    color = style.textPrimary,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Tap any repository above or 'See All' to install Suwatte, Paperback, Aidoku, Aniyomi, LNReader, or IReader plugins.",
                                    color = style.textSecondary,
                                    fontSize = 12.5.sp
                                )
                            }
                        }
                    }
                } else {
                    items(filteredInstalled.take(12), key = { "nm_inst_${it.id}" }) { ext ->
                        InstalledNovelMangaRowCard(
                            extension = ext,
                            busy = ext.id in state.busyIds,
                            onOpenInfo = { selectedExtensionForInfo = ext },
                            onReinstall = { onInstallExtension(ext) },
                            onUninstall = { onUninstallExtension(ext.id) }
                        )
                    }
                }

                // Bottom Full-Width "+ Add Repository" Pill Button
                item(key = "nm_add_repo_btn") {
                    Spacer(Modifier.height(4.dp))
                    AnisuFrostedCard(
                        blurSettings = blur,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showAddRepoDialog = true }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 15.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Add Repository",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = style.textPrimary
                            )
                        }
                    }
                }
            }
        }

        AnisuFrostedTopBar(
            title = pageTitle,
            onBack = onBack,
            blurSettings = blur,
            trailing = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AuraTopBarOrbButton(
                        icon = if (showSearchBar) Icons.Outlined.Close else Icons.Outlined.Search,
                        contentDescription = "Search repos",
                        onClick = { showSearchBar = !showSearchBar }
                    )
                    Box {
                        AuraTopBarOrbButton(
                            icon = Icons.Outlined.MoreVert,
                            contentDescription = "More options",
                            onClick = { showHeaderMenu = true }
                        )
                        val isLight = KestrelTheme.colors.isLightTheme
                        DropdownMenu(
                            expanded = showHeaderMenu,
                            onDismissRequest = { showHeaderMenu = false },
                            containerColor = if (isLight) KestrelTheme.colors.surfaceLow else Color(0xFF16191F)
                        ) {
                            DropdownMenuItem(
                                text = { Text("Explore & Download Plugins", color = style.textPrimary) },
                                onClick = {
                                    showHeaderMenu = false
                                    onOpenPluginDownload(null)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Restore Default Repos", color = style.textPrimary) },
                                onClick = {
                                    showHeaderMenu = false
                                    onRestoreDefaults()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Add Custom Repository", color = style.textPrimary) },
                                onClick = {
                                    showHeaderMenu = false
                                    showAddRepoDialog = true
                                }
                            )
                        }
                    }
                }
            }
        )

        selectedExtensionForInfo?.let { activeExt ->
            val liveExt = state.extensions.firstOrNull { it.id == activeExt.id } ?: activeExt
            val installed = liveExt.installState == MangaExtensionInstallState.INSTALLED
            AuraPluginInfoOverlay(
                info = liveExt.toAuraPluginInfo(repoNameById[liveExt.repoId].orEmpty()),
                isBusy = liveExt.id in state.busyIds,
                isInstalled = installed,
                onDismiss = { selectedExtensionForInfo = null },
                onPrimaryAction = {
                    if (installed) onUninstallExtension(liveExt.id) else onInstallExtension(liveExt)
                },
                secondaryActionLabel = if (installed) "Update / Reinstall" else null,
                onSecondaryAction = if (installed) {
                    { onInstallExtension(liveExt) }
                } else null
            )
        }
    }

    if (showAddRepoDialog) {
        val isLight = KestrelTheme.colors.isLightTheme
        AlertDialog(
            onDismissRequest = { showAddRepoDialog = false },
            containerColor = if (isLight) KestrelTheme.colors.surfaceLow else Color(0xFF16191F),
            title = {
                Text(
                    text = "Add Novels or Manga Repository",
                    color = style.textPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Paste a Suwatte, Paperback, Aidoku, Aniyomi/Mihon, LNReader, IReader, or Kotatsu URL.",
                        color = style.textSecondary,
                        fontSize = 13.sp
                    )
                    OutlinedTextField(
                        value = state.repoInput,
                        onValueChange = onRepoInputChanged,
                        singleLine = true,
                        placeholder = { Text("https://raw.githubusercontent.com/...", fontSize = 13.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = auraTextFieldColors(accent)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddRepo()
                        showAddRepoDialog = false
                    },
                    enabled = state.repoInput.isNotBlank() && !state.isAddingRepo,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = onAccent
                    )
                ) {
                    Text("Add Repo", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddRepoDialog = false }) {
                    Text("Cancel", color = style.textSecondary)
                }
            }
        )
    }
}

/**
 * Settings -> Novels & Manga -> Plugin Download screen ("Explore & Install Plugins")
 * matching Kestrel Aura Glass UI with single dynamic accent and Plugin Info sheet on card tap.
 */
@Composable
internal fun NovelsAndMangaDownloadPage(
    state: MangaSourceUiState,
    initialRepoId: String?,
    scope: SourceCatalogScope = SourceCatalogScope.ALL,
    onBack: () -> Unit,
    onSearchChanged: (String) -> Unit,
    onInstall: (MangaExtensionMetadata) -> Unit,
    onUninstall: (String) -> Unit,
    onTest: (String) -> Unit,
    onInstallAll: (String) -> Unit,
    onDismissBanner: () -> Unit
) = RepoThemeScopeHost { _, _ ->
    val style = rememberAuraResolvedStyle()
    val accent = style.accent
    val onAccent = style.onAccent
    val blur = style.blurSettings
    val navClearance = kestrelNavClearance()

    var selectedFilter by remember(scope) {
        mutableStateOf(
            when (scope) {
                SourceCatalogScope.MANGA_ONLY -> NovelsMangaFilterChip.MANGA
                SourceCatalogScope.NOVELS_ONLY -> NovelsMangaFilterChip.NOVELS
                SourceCatalogScope.ALL -> NovelsMangaFilterChip.ALL
            }
        )
    }
    var activeRepoId by remember(initialRepoId) { mutableStateOf(initialRepoId?.takeIf { it.isNotBlank() }) }
    var selectedExtensionForInfo by remember { mutableStateOf<MangaExtensionMetadata?>(null) }
    val listState = rememberLazyListState()
    var visibleLimit by remember(state.searchQuery, selectedFilter, activeRepoId) { mutableIntStateOf(40) }

    val repoNameById = remember(state.repos) { state.repos.associate { it.id to it.name } }
    val activeRepo = remember(state.repos, activeRepoId) {
        activeRepoId?.let { id -> state.repos.firstOrNull { it.id == id } }
    }

    val filteredPlugins by produceState(
        initialValue = emptyList<MangaExtensionMetadata>(),
        state.extensions,
        state.searchQuery,
        selectedFilter,
        activeRepoId,
        scope
    ) {
        value = withContext(Dispatchers.Default) {
            val q = state.searchQuery.trim().lowercase(Locale.US)
            state.extensions.filter { ext ->
                val scopeOk = ext.matchesScope(scope)
                val repoOk = activeRepoId == null || ext.repoId == activeRepoId
                val catOk = when (selectedFilter) {
                    NovelsMangaFilterChip.ALL -> true
                    NovelsMangaFilterChip.MANGA -> !ext.isNovelExtension
                    NovelsMangaFilterChip.NOVELS -> ext.isNovelExtension
                    NovelsMangaFilterChip.ANIYOMI -> ext.pluginKind == MangaPluginKind.ANIYOMI
                    NovelsMangaFilterChip.SUWATTE -> ext.pluginKind == MangaPluginKind.SUWATTE || ext.pluginKind == MangaPluginKind.SUWATTE_NOVEL
                    NovelsMangaFilterChip.PAPERBACK -> ext.pluginKind == MangaPluginKind.PAPERBACK || ext.pluginKind == MangaPluginKind.PAPERBACK_NOVEL
                    NovelsMangaFilterChip.AIDOKU -> ext.pluginKind == MangaPluginKind.AIDOKU
                    NovelsMangaFilterChip.SEANIME -> ext.pluginKind == MangaPluginKind.SEANIME_MANGA
                    NovelsMangaFilterChip.LNREADER -> ext.pluginKind == MangaPluginKind.LNREADER
                    NovelsMangaFilterChip.IREADER -> ext.pluginKind == MangaPluginKind.IREADER
                    NovelsMangaFilterChip.TSUNDOKU -> ext.pluginKind == MangaPluginKind.TSUNDOKU
                    NovelsMangaFilterChip.KOTATSU -> ext.pluginKind == MangaPluginKind.KOTATSU
                }
                val qOk = q.isEmpty() ||
                    ext.name.lowercase(Locale.US).contains(q) ||
                    ext.lang.lowercase(Locale.US).contains(q) ||
                    ext.packageName.lowercase(Locale.US).contains(q) ||
                    ext.sources.any { it.baseUrl.lowercase(Locale.US).contains(q) }
                scopeOk && repoOk && catOk && qOk
            }
        }
    }

    val groupedVisiblePlugins by produceState(
        initialValue = emptyList<Map.Entry<Pair<String, String>, List<MangaExtensionMetadata>>>(),
        filteredPlugins,
        visibleLimit,
        repoNameById
    ) {
        value = withContext(Dispatchers.Default) {
            val visible = if (filteredPlugins.size <= visibleLimit) filteredPlugins else filteredPlugins.take(visibleLimit)
            visible.groupBy { ext ->
                val appName = ext.pluginKind.appGroupName
                val repoName = repoNameById[ext.repoId].orEmpty().ifBlank { ext.pluginKind.badge }
                appName to repoName
            }.entries.sortedWith(
                compareBy<Map.Entry<Pair<String, String>, List<MangaExtensionMetadata>>>(
                    { it.key.first.lowercase(Locale.US) },
                    { it.key.second.lowercase(Locale.US) }
                )
            )
        }
    }

    val shouldLoadMore by remember {
        derivedStateOf {
            val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            last >= (visibleLimit - 8)
        }
    }
    LaunchedEffect(shouldLoadMore, filteredPlugins.size) {
        if (shouldLoadMore && visibleLimit < filteredPlugins.size) {
            visibleLimit = (visibleLimit + 40).coerceAtMost(filteredPlugins.size)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        WithoutPlatformOverscroll {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = 92.dp,
                    start = 16.dp,
                    end = 16.dp,
                    bottom = navClearance + 28.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                flingBehavior = rememberKestrelFling(1.24f)
            ) {
                // Explore & Install Banner styled in Aura Frosted Glass (no hardcoded purple gradient)
                item(key = "nmd_hero_banner") {
                    AnisuFrostedCard(blurSettings = blur, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            AuraCircleIconBadge(
                                icon = Icons.Outlined.AutoStories,
                                accent = accent,
                                size = 48.dp
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Explore & Install Plugins",
                                    color = style.textPrimary,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Suwatte, Paperback, Aidoku, Aniyomi, LNReader & IReader sources",
                                    color = style.textSecondary,
                                    fontSize = 12.5.sp,
                                    lineHeight = 17.sp
                                )
                            }
                        }
                    }
                }

                state.bannerMessage?.let { msg ->
                    item(key = "nmd_banner") {
                        NovelsBannerCard(
                            message = msg,
                            isError = state.bannerIsError,
                            accent = accent,
                            onDismiss = onDismissBanner
                        )
                    }
                }

                // Search Bar + Clear Repo Filter
                item(key = "nmd_search_row") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AnisuFrostedCard(blurSettings = blur, modifier = Modifier.weight(1f)) {
                            OutlinedTextField(
                                value = state.searchQuery,
                                onValueChange = onSearchChanged,
                                placeholder = {
                                    Text("Search plugins...", color = style.textMuted, fontSize = 13.5.sp)
                                },
                                leadingIcon = { Icon(Icons.Outlined.Search, null, tint = style.textSecondary) },
                                trailingIcon = {
                                    if (state.searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { onSearchChanged("") }) {
                                            Icon(Icons.Outlined.Close, "Clear", tint = style.textSecondary)
                                        }
                                    }
                                },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(6.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = auraTextFieldColors(accent)
                            )
                        }
                        if (activeRepoId != null) {
                            AuraTopBarOrbButton(
                                icon = Icons.Outlined.Tune,
                                contentDescription = "Show all repos",
                                onClick = { activeRepoId = null }
                            )
                        }
                    }
                }

                // Category Filter Chips
                item(key = "nmd_category_chips") {
                    val visibleChips = remember(scope) {
                        when (scope) {
                            SourceCatalogScope.ALL -> NovelsMangaFilterChip.entries
                            SourceCatalogScope.MANGA_ONLY -> listOf(
                                NovelsMangaFilterChip.MANGA,
                                NovelsMangaFilterChip.ANIYOMI,
                                NovelsMangaFilterChip.SUWATTE,
                                NovelsMangaFilterChip.PAPERBACK,
                                NovelsMangaFilterChip.AIDOKU,
                                NovelsMangaFilterChip.SEANIME,
                                NovelsMangaFilterChip.KOTATSU
                            )
                            SourceCatalogScope.NOVELS_ONLY -> listOf(
                                NovelsMangaFilterChip.NOVELS,
                                NovelsMangaFilterChip.LNREADER,
                                NovelsMangaFilterChip.IREADER,
                                NovelsMangaFilterChip.TSUNDOKU,
                                NovelsMangaFilterChip.SUWATTE,
                                NovelsMangaFilterChip.PAPERBACK
                            )
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(visibleChips, key = { it.name }) { chip ->
                            AuraPillButton(
                                label = chip.label,
                                selected = selectedFilter == chip,
                                accent = accent,
                                onAccent = onAccent,
                                onClick = { selectedFilter = chip }
                            )
                        }
                    }
                }

                // Plugin Download Cards grouped by App Name + Repo Name
                groupedVisiblePlugins.forEach { (groupKey, groupExts) ->
                    val (appName, repoName) = groupKey
                    item(key = "nmd_group_${appName}_${repoName}") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 4.dp, end = 4.dp, top = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = appName,
                                    color = style.textPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (repoName.isNotBlank() && !repoName.equals(appName, ignoreCase = true)) {
                                    Text(
                                        text = repoName,
                                        color = style.textSecondary,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(accent.copy(alpha = 0.16f))
                                    .padding(horizontal = 9.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = groupExts.size.toString(),
                                    color = accent,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    items(groupExts, key = { "nmd_ext_${it.id}" }) { ext ->
                        NovelsPluginDownloadCard(
                            extension = ext,
                            repoName = repoNameById[ext.repoId].orEmpty(),
                            busy = ext.id in state.busyIds,
                            onOpenInfo = { selectedExtensionForInfo = ext },
                            onInstall = { onInstall(ext) },
                            onUninstall = { onUninstall(ext.id) }
                        )
                    }
                }
            }
        }

        AnisuFrostedTopBar(
            title = activeRepo?.name ?: "Plugin Download",
            onBack = onBack,
            blurSettings = blur,
            trailing = {
                if (activeRepo != null) {
                    AuraTopBarOrbButton(
                        icon = Icons.Outlined.Download,
                        contentDescription = "Install all in repo",
                        accentTint = accent,
                        onAccent = onAccent,
                        highlighted = true,
                        onClick = { onInstallAll(activeRepo.id) }
                    )
                }
            }
        )

        selectedExtensionForInfo?.let { activeExt ->
            val liveExt = state.extensions.firstOrNull { it.id == activeExt.id } ?: activeExt
            val installed = liveExt.installState == MangaExtensionInstallState.INSTALLED
            val testRes = state.testResults[liveExt.id]
            AuraPluginInfoOverlay(
                info = liveExt.toAuraPluginInfo(repoNameById[liveExt.repoId].orEmpty()),
                isBusy = liveExt.id in state.busyIds || liveExt.id in state.testingIds,
                isInstalled = installed,
                onDismiss = { selectedExtensionForInfo = null },
                onPrimaryAction = {
                    if (installed) onUninstall(liveExt.id) else onInstall(liveExt)
                },
                onTest = { onTest(liveExt.id) },
                testStatusText = testRes?.let { res ->
                    if (res.isReachable) {
                        "Verified (${res.latencyMs}ms) · ${res.catalogCount} titles found"
                    } else {
                        res.error ?: "Source test failed"
                    }
                },
                testPassed = testRes?.isReachable
            )
        }
    }
}

@Composable
private fun NovelsAuraActionCard(
    icon: ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val style = rememberAuraResolvedStyle()
    AnisuFrostedCard(
        blurSettings = style.blurSettings,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .height(44.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                color = style.textPrimary,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun NovelsRepoRowCard(
    repo: MangaRepoConfig,
    pluginCount: Int,
    isRefreshing: Boolean,
    onClick: () -> Unit,
    onRefresh: () -> Unit,
    onInstallAll: () -> Unit,
    onDelete: () -> Unit
) {
    val style = rememberAuraResolvedStyle()
    val accent = style.accent
    var menuExpanded by remember { mutableStateOf(false) }

    val (badgeLabel, kindLabel) = when {
        repo.url.contains("ireader", ignoreCase = true) || repo.name.contains("IReader", ignoreCase = true) ->
            "IR" to "IReader Novels"
        repo.url.contains("novelsourcery", ignoreCase = true) ||
            repo.url.contains("tsundoku", ignoreCase = true) ||
            repo.name.contains("Tsundoku", ignoreCase = true) ||
            repo.name.contains("NovelSourcery", ignoreCase = true) ->
            "TSU" to "Tsundoku Novels"
        repo.url.contains("lnreader", ignoreCase = true) || repo.name.contains("LNReader", ignoreCase = true) ->
            "LN" to "LNReader Novels"
        repo.url.contains("legado", ignoreCase = true) || repo.url.contains("yuedu", ignoreCase = true) ||
            repo.name.contains("Legado", ignoreCase = true) || repo.name.contains("Yuedu", ignoreCase = true) ->
            "LG" to "Legado"
        repo.url.contains("anymex", ignoreCase = true) || repo.name.contains("AnymeX", ignoreCase = true) ->
            "AX" to "AnymeX"
        repo.url.contains("suwatte", ignoreCase = true) || repo.url.contains("mantton.com", ignoreCase = true) ||
            repo.name.contains("Suwatte", ignoreCase = true) ->
            "SW" to "Suwatte Runner"
        repo.url.contains("paperback", ignoreCase = true) || repo.url.contains("inkdex", ignoreCase = true) ||
            repo.url.contains("kodama", ignoreCase = true) || repo.name.contains("Paperback", ignoreCase = true) ->
            "PB" to "Paperback Source"
        repo.url.contains("aidoku", ignoreCase = true) || repo.name.contains("Aidoku", ignoreCase = true) ->
            "AD" to "Aidoku Manga"
        repo.url.contains("seanime", ignoreCase = true) || repo.name.contains("Seanime", ignoreCase = true) ->
            "SN" to "Seanime Manga"
        repo.url.contains("echo", ignoreCase = true) || repo.name.contains("Echo", ignoreCase = true) ->
            "EC" to "Echo Reader"
        repo.url.contains("kotatsu", ignoreCase = true) || repo.name.contains("Kotatsu", ignoreCase = true) ->
            "KT" to "Kotatsu Manga"
        else ->
            "AN" to "Aniyomi Manga"
    }

    AnisuFrostedCard(
        blurSettings = style.blurSettings,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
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
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.14f))
                    .border(1.dp, accent.copy(alpha = 0.30f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = badgeLabel,
                    color = accent,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Black
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = repo.name,
                    color = style.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = repo.url,
                    color = style.textSecondary,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$pluginCount plugins • $kindLabel",
                    color = accent.copy(alpha = 0.85f),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Box {
                if (isRefreshing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = accent
                    )
                } else {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            imageVector = Icons.Outlined.MoreVert,
                            contentDescription = "Repo options",
                            tint = style.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                val isLight = KestrelTheme.colors.isLightTheme
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = if (isLight) KestrelTheme.colors.surfaceLow else Color(0xFF16191F)
                ) {
                    DropdownMenuItem(
                        text = { Text("Browse Plugins", color = style.textPrimary) },
                        onClick = { menuExpanded = false; onClick() }
                    )
                    DropdownMenuItem(
                        text = { Text("Refresh Repository", color = style.textPrimary) },
                        onClick = { menuExpanded = false; onRefresh() }
                    )
                    DropdownMenuItem(
                        text = { Text("Install All", color = style.textPrimary) },
                        onClick = { menuExpanded = false; onInstallAll() }
                    )
                    DropdownMenuItem(
                        text = { Text("Remove Repository", color = if (isLight) Color(0xFFDC2626) else Color(0xFFFB7185)) },
                        onClick = { menuExpanded = false; onDelete() }
                    )
                }
            }
        }
    }
}

@Composable
private fun InstalledNovelMangaRowCard(
    extension: MangaExtensionMetadata,
    busy: Boolean,
    onOpenInfo: () -> Unit,
    onReinstall: () -> Unit,
    onUninstall: () -> Unit
) {
    val style = rememberAuraResolvedStyle()
    val accent = style.accent
    var menuExpanded by remember { mutableStateOf(false) }

    AnisuFrostedCard(
        blurSettings = style.blurSettings,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenInfo)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PluginMonogramIcon(extension = extension, sizeDp = 42, accent = accent)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = extension.name,
                    color = style.textPrimary,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${extension.pluginKind.badge} • ${extension.lang.uppercase(Locale.US)}",
                    color = style.textSecondary,
                    fontSize = 11.5.sp,
                    maxLines = 1
                )
            }
            val isLight = KestrelTheme.colors.isLightTheme
            Text(
                text = "v${extension.versionName.ifBlank { "1.0" }}",
                color = style.textSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (isLight) KestrelTheme.colors.surfaceHigh else Color.White.copy(alpha = 0.08f))
                    .border(0.75.dp, if (isLight) KestrelTheme.colors.borderSubtle else Color.White.copy(alpha = 0.14f), CircleShape)
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            )
            Box {
                if (busy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = accent
                    )
                } else {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            imageVector = Icons.Outlined.MoreVert,
                            contentDescription = "Plugin actions",
                            tint = style.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = if (isLight) KestrelTheme.colors.surfaceLow else Color(0xFF16191F)
                ) {
                    DropdownMenuItem(
                        text = { Text("Update / Reinstall", color = style.textPrimary) },
                        onClick = { menuExpanded = false; onReinstall() }
                    )
                    DropdownMenuItem(
                        text = { Text("Uninstall", color = if (isLight) Color(0xFFDC2626) else Color(0xFFFB7185)) },
                        onClick = { menuExpanded = false; onUninstall() }
                    )
                }
            }
        }
    }
}

@Composable
private fun NovelsPluginDownloadCard(
    extension: MangaExtensionMetadata,
    repoName: String,
    busy: Boolean,
    onOpenInfo: () -> Unit,
    onInstall: () -> Unit,
    onUninstall: () -> Unit
) {
    val style = rememberAuraResolvedStyle()
    val accent = style.accent
    val installed = extension.installState == MangaExtensionInstallState.INSTALLED

    AnisuFrostedCard(
        blurSettings = style.blurSettings,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenInfo)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PluginMonogramIcon(extension = extension, sizeDp = 46, accent = accent)

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = extension.name,
                    color = style.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = extension.sources.firstOrNull { it.baseUrl.isNotBlank() }?.baseUrl
                        ?.removePrefix("https://")?.removePrefix("http://")
                        ?: repoName.ifBlank { extension.pluginKind.badge },
                    color = style.textSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${extension.lang.uppercase(Locale.US)} • v${extension.versionName.ifBlank { "1.0" }} • ${extension.pluginKind.badge}",
                    color = style.textMuted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            val isLight = KestrelTheme.colors.isLightTheme
            Column(
                modifier = Modifier
                    .width(72.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (installed) accent.copy(alpha = 0.16f)
                        else if (isLight) KestrelTheme.colors.surfaceHigh
                        else Color.White.copy(alpha = 0.08f)
                    )
                    .border(
                        1.dp,
                        if (installed) accent.copy(alpha = 0.45f)
                        else if (isLight) KestrelTheme.colors.borderSubtle
                        else Color.White.copy(alpha = 0.14f),
                        RoundedCornerShape(14.dp)
                    )
                    .clickable(enabled = !busy) {
                        if (installed) onUninstall() else onInstall()
                    }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                when {
                    busy -> {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = accent
                        )
                    }
                    installed -> {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = "Installed",
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Installed",
                            color = accent,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    else -> {
                        Icon(
                            imageVector = Icons.Outlined.Download,
                            contentDescription = "Install",
                            tint = style.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Install",
                            color = style.textPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PluginMonogramIcon(
    extension: MangaExtensionMetadata,
    sizeDp: Int,
    accent: Color
) {
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(accent.copy(alpha = 0.14f))
            .border(1.dp, accent.copy(alpha = 0.30f), RoundedCornerShape(13.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (!extension.iconUrl.isNullOrBlank()) {
            val iconReq = rememberKestrelImageRequest(
                url = extension.iconUrl,
                headers = emptyMap(),
                width = 96,
                height = 96
            )
            AsyncImage(
                model = iconReq,
                contentDescription = extension.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = if (extension.isNovelExtension) Icons.Outlined.MenuBook else Icons.Outlined.AutoStories,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size((sizeDp * 0.48f).dp)
            )
        }
    }
}

@Composable
private fun NovelsBannerCard(
    message: String,
    isError: Boolean,
    accent: Color,
    onDismiss: () -> Unit
) {
    val style = rememberAuraResolvedStyle()
    val tone = if (isError) Color(0xFFFB7185) else accent
    AnisuFrostedCard(
        blurSettings = style.blurSettings,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, tone.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val errorInk = if (KestrelTheme.colors.isLightTheme) Color(0xFFDC2626) else Color(0xFFFCA5A5)
            Text(
                text = message,
                color = if (isError) errorInk else style.textPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDismiss, modifier = Modifier.size(26.dp)) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Dismiss",
                    tint = style.textSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

private data class NovelsMangaInstallsDerived(
    val scopedRepos: List<MangaRepoConfig> = emptyList(),
    val installedPlugins: List<MangaExtensionMetadata> = emptyList(),
    val filteredRepos: List<MangaRepoConfig> = emptyList(),
    val filteredInstalled: List<MangaExtensionMetadata> = emptyList(),
    val countByRepo: Map<String, Int> = emptyMap()
)
