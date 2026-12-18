// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.settings

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.hilt.navigation.compose.hiltViewModel
import coil3.compose.AsyncImage
import com.kestrel.core.designsystem.AnisuFrostedCard
import com.kestrel.core.designsystem.AnisuFrostedTopBar
import com.kestrel.core.designsystem.KestrelTheme
import com.kestrel.core.designsystem.WithoutPlatformOverscroll
import com.kestrel.core.designsystem.kestrelNavClearance
import com.kestrel.core.designsystem.rememberKestrelFling
import com.kestrel.core.designsystem.rememberKestrelImageRequest
import com.kestrel.domain.model.DiscoveredGitHubRepo
import com.kestrel.domain.model.DiscoveredProviderPreview
import com.kestrel.domain.model.RepoEcosystemCategory
import com.kestrel.domain.repository.PluginTestResult
import java.util.Locale

@Composable
fun BrowseRepositoryPage(
    isTv: Boolean,
    onBack: () -> Unit,
    viewModel: KestrelNextViewModel = hiltViewModel()
) = RepoThemeScopeHost { _, _ ->
    val ui by viewModel.browseUi.collectAsState()
    val style = rememberAuraResolvedStyle()
    val accent = style.accent
    val onAccent = style.onAccent
    val blur = style.blurSettings
    val navClearance = kestrelNavClearance()

    LaunchedEffect(Unit) {
        if (ui.repos.isEmpty()) {
            viewModel.loadDiscoveredRepos(RepoEcosystemCategory.ALL)
        }
    }

    val inspectingRepo = ui.inspectingRepo
    if (inspectingRepo != null) {
        RepoProvidersInspectView(
            repo = inspectingRepo,
            providers = ui.inspectedProviders,
            isLoading = ui.isInspecting,
            installingIds = ui.installingProviderIds,
            testingIds = ui.testingProviderIds,
            testResults = ui.providerTestResults,
            notice = ui.notice,
            error = ui.error,
            onDismissBanner = viewModel::clearBrowseBanner,
            onBack = viewModel::closeRepoPreview,
            onAddFullRepo = { viewModel.addRepoDirectly(inspectingRepo) },
            onDownload = { prov -> viewModel.downloadProviderFromBrowser(inspectingRepo, prov) },
            onTest = { prov -> viewModel.testProviderFromBrowser(inspectingRepo, prov) }
        )
        return@RepoThemeScopeHost
    }

    val q = ui.searchQuery.trim().lowercase(Locale.US)
    val searchedRepos = remember(ui.repos, q) {
        if (q.isEmpty()) ui.repos
        else ui.repos.filter { r ->
            r.displayName.lowercase(Locale.US).contains(q) ||
                r.fullName.lowercase(Locale.US).contains(q) ||
                r.owner.lowercase(Locale.US).contains(q) ||
                r.description.lowercase(Locale.US).contains(q) ||
                r.ecosystem.label.lowercase(Locale.US).contains(q)
        }
    }

    val addedCount = remember(searchedRepos) { searchedRepos.count { it.isAdded } }
    val notAddedCount = remember(searchedRepos) { searchedRepos.count { !it.isAdded } }

    val filteredRepos = remember(searchedRepos, ui.filterMode) {
        when (ui.filterMode) {
            RepoFilterMode.ALL -> searchedRepos
            RepoFilterMode.NOT_ADDED -> searchedRepos.filterNot { it.isAdded }
            RepoFilterMode.ADDED -> searchedRepos.filter { it.isAdded }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        WithoutPlatformOverscroll {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                flingBehavior = rememberKestrelFling(),
                contentPadding = PaddingValues(
                    top = 92.dp,
                    start = if (isTv) 32.dp else 16.dp,
                    end = if (isTv) 32.dp else 16.dp,
                    bottom = navClearance + 28.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "browse_stats") {
                    AnisuFrostedCard(blurSettings = blur, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp, horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(11.dp, Alignment.CenterHorizontally)
                            ) {
                                AuraCircleIconBadge(icon = Icons.Outlined.FolderOpen, accent = accent, size = 40.dp)
                                Column {
                                    Text(
                                        searchedRepos.size.toString(),
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = style.textPrimary
                                    )
                                    Text(
                                        "Discovered",
                                        fontSize = 11.5.sp,
                                        color = style.textSecondary,
                                        maxLines = 1
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(36.dp)
                                    .background(style.divider)
                            )
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(11.dp, Alignment.CenterHorizontally)
                            ) {
                                AuraCircleIconBadge(icon = Icons.Outlined.Extension, accent = accent, size = 40.dp)
                                Column {
                                    Text(
                                        addedCount.toString(),
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = style.textPrimary
                                    )
                                    Text(
                                        "Added",
                                        fontSize = 11.5.sp,
                                        color = style.textSecondary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "browse_search") {
                    AnisuFrostedCard(blurSettings = blur, modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = ui.searchQuery,
                            onValueChange = { viewModel.setRepoSearchQuery(it) },
                            placeholder = {
                                Text(
                                    "Search GitHub repos & community addons...",
                                    color = style.textMuted,
                                    fontSize = 13.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = { Icon(Icons.Outlined.Search, null, tint = style.textSecondary) },
                            trailingIcon = {
                                if (ui.searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { viewModel.setRepoSearchQuery("") }) {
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

                item(key = "browse_filter_tabs") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AuraPillButton(
                            label = "All (${searchedRepos.size})",
                            selected = ui.filterMode == RepoFilterMode.ALL,
                            accent = accent,
                            onAccent = onAccent,
                            onClick = { viewModel.setRepoFilterMode(RepoFilterMode.ALL) },
                            modifier = Modifier.weight(1f)
                        )
                        AuraPillButton(
                            label = "Not Added ($notAddedCount)",
                            selected = ui.filterMode == RepoFilterMode.NOT_ADDED,
                            accent = accent,
                            onAccent = onAccent,
                            onClick = { viewModel.setRepoFilterMode(RepoFilterMode.NOT_ADDED) },
                            modifier = Modifier.weight(1f)
                        )
                        AuraPillButton(
                            label = "Added ($addedCount)",
                            selected = ui.filterMode == RepoFilterMode.ADDED,
                            accent = accent,
                            onAccent = onAccent,
                            onClick = { viewModel.setRepoFilterMode(RepoFilterMode.ADDED) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item(key = "browse_ecosystems") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(RepoEcosystemCategory.entries, key = { it.name }) { cat ->
                            AuraPillButton(
                                label = cat.label,
                                selected = ui.selectedEcosystem == cat,
                                accent = accent,
                                onAccent = onAccent,
                                onClick = { viewModel.loadDiscoveredRepos(cat, ui.searchQuery) }
                            )
                        }
                    }
                }

                if (!ui.notice.isNullOrBlank()) {
                    item(key = "browse_notice") {
                        BrowseBannerCard(
                            message = ui.notice!!,
                            isError = false,
                            accent = accent,
                            onDismiss = viewModel::clearBrowseBanner
                        )
                    }
                }
                if (!ui.error.isNullOrBlank()) {
                    item(key = "browse_error") {
                        BrowseBannerCard(
                            message = ui.error!!,
                            isError = true,
                            accent = accent,
                            onDismiss = viewModel::clearBrowseBanner
                        )
                    }
                }

                if (ui.isLoading && filteredRepos.isEmpty()) {
                    item(key = "browse_loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 44.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(color = accent, strokeWidth = 2.5.dp)
                                Text(
                                    "Discovering repositories from community lists & GitHub...",
                                    fontSize = 13.sp,
                                    color = style.textSecondary
                                )
                            }
                        }
                    }
                } else if (filteredRepos.isEmpty()) {
                    item(key = "browse_empty") {
                        AnisuFrostedCard(blurSettings = blur, modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    "No repositories matched \"${ui.searchQuery}\"",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = style.textPrimary
                                )
                                Text(
                                    "Tap Search GitHub below to query live GitHub repositories for this keyword.",
                                    fontSize = 12.5.sp,
                                    color = style.textSecondary
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(accent)
                                        .clickable {
                                            viewModel.loadDiscoveredRepos(
                                                ui.selectedEcosystem,
                                                ui.searchQuery,
                                                forceRefresh = true
                                            )
                                        }
                                        .padding(horizontal = 16.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        "Search Live on GitHub",
                                        color = onAccent,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }
                } else {
                    items(filteredRepos, key = { "repo_${it.id}" }) { repo ->
                        DiscoveredRepoAuraCard(
                            repo = repo,
                            isAdding = repo.id in ui.addingRepoIds,
                            onOpen = { viewModel.openRepoPreview(repo) },
                            onAdd = { viewModel.addRepoDirectly(repo) }
                        )
                    }
                }
            }
        }

        AnisuFrostedTopBar(
            title = "Browse Repository",
            onBack = onBack,
            blurSettings = blur,
            trailing = {
                AuraTopBarOrbButton(
                    icon = Icons.Outlined.Refresh,
                    contentDescription = "Refresh Repositories",
                    onClick = {
                        viewModel.loadDiscoveredRepos(ui.selectedEcosystem, ui.searchQuery, forceRefresh = true)
                    }
                )
            }
        )
    }
}

@Composable
private fun DiscoveredRepoAuraCard(
    repo: DiscoveredGitHubRepo,
    isAdding: Boolean,
    onOpen: () -> Unit,
    onAdd: () -> Unit
) {
    val style = rememberAuraResolvedStyle()
    val accent = style.accent
    val onAccent = style.onAccent

    AnisuFrostedCard(
        blurSettings = style.blurSettings,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                RepoAvatarBadge(
                    name = repo.displayName,
                    iconUrl = repo.iconUrl,
                    tint = accent,
                    size = 44.dp
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = repo.displayName,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = style.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(accent.copy(alpha = 0.14f))
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = repo.origin.label,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = accent
                            )
                        }
                    }
                    Text(
                        text = buildString {
                            append(repo.ecosystem.badge)
                            append(" • ")
                            append(repo.fullName.substringBefore('#'))
                            repo.estimatedProviderCount?.let { append(" • $it plugins") }
                        },
                        fontSize = 12.sp,
                        color = style.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (repo.stars > 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(Icons.Outlined.Star, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                        Text("${repo.stars}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = style.textSecondary)
                    }
                }
            }

            if (repo.description.isNotBlank()) {
                Text(
                    text = repo.description,
                    fontSize = 12.5.sp,
                    color = style.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 17.sp
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent)
                        .clickable(onClick = onOpen),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Outlined.FolderOpen, null, tint = onAccent, modifier = Modifier.size(16.dp))
                        Text("Open & Download", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = onAccent)
                    }
                }
                val isLight = KestrelTheme.colors.isLightTheme
                Box(
                    modifier = Modifier
                        .height(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isLight) KestrelTheme.colors.surfaceHigh else Color.White.copy(alpha = 0.08f))
                        .border(1.dp, if (isLight) KestrelTheme.colors.borderSubtle else Color.White.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
                        .clickable(enabled = !isAdding, onClick = if (repo.isAdded) onOpen else onAdd)
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (isAdding) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = accent)
                        } else {
                            Icon(
                                imageVector = if (repo.isAdded) Icons.Outlined.Check else Icons.Outlined.Add,
                                contentDescription = null,
                                tint = if (repo.isAdded) accent else style.textPrimary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Text(
                            text = when {
                                repo.isAdded -> "Added"
                                isAdding -> "Adding"
                                else -> "Add Repo"
                            },
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (repo.isAdded) accent else style.textPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RepoProvidersInspectView(
    repo: DiscoveredGitHubRepo,
    providers: List<DiscoveredProviderPreview>,
    isLoading: Boolean,
    installingIds: Set<String>,
    testingIds: Set<String> = emptySet(),
    testResults: Map<String, PluginTestResult> = emptyMap(),
    notice: String?,
    error: String?,
    onDismissBanner: () -> Unit,
    onBack: () -> Unit,
    onAddFullRepo: () -> Unit,
    onDownload: (DiscoveredProviderPreview) -> Unit,
    onTest: (DiscoveredProviderPreview) -> Unit = {}
) {
    val style = rememberAuraResolvedStyle()
    val accent = style.accent
    val onAccent = style.onAccent
    val blur = style.blurSettings
    val navClearance = kestrelNavClearance()
    var selectedProviderForInfo by remember { mutableStateOf<DiscoveredProviderPreview?>(null) }

    BackHandler(enabled = selectedProviderForInfo == null) { onBack() }

    Box(modifier = Modifier.fillMaxSize()) {
        WithoutPlatformOverscroll {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                flingBehavior = rememberKestrelFling(),
                contentPadding = PaddingValues(
                    top = 112.dp,
                    start = 16.dp,
                    end = 16.dp,
                    bottom = navClearance + 28.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!notice.isNullOrBlank()) {
                    item(key = "inspect_notice") {
                        BrowseBannerCard(notice, isError = false, accent = accent, onDismiss = onDismissBanner)
                    }
                }
                if (!error.isNullOrBlank()) {
                    item(key = "inspect_error") {
                        BrowseBannerCard(error, isError = true, accent = accent, onDismiss = onDismissBanner)
                    }
                }

                item(key = "inspect_repo_info") {
                    AuraSectionLabel("${repo.ecosystem.label.uppercase(Locale.US)} · ${providers.size} PROVIDERS")
                }

                if (isLoading) {
                    item(key = "inspect_loading") {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                CircularProgressIndicator(color = accent, strokeWidth = 2.5.dp)
                                Text("Loading providers from repository...", fontSize = 13.sp, color = style.textSecondary)
                            }
                        }
                    }
                } else if (providers.isEmpty()) {
                    item(key = "inspect_empty") {
                        AnisuFrostedCard(blurSettings = blur, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("No providers parsed yet", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = style.textPrimary)
                                Text("Source URL: ${repo.manifestUrl}", fontSize = 12.sp, color = style.textSecondary)
                            }
                        }
                    }
                } else {
                    items(providers, key = { "prov_${it.id}" }) { prov ->
                        val busy = prov.id in installingIds
                        val testRes = testResults[prov.id]
                        AnisuFrostedCard(
                            blurSettings = blur,
                            modifier = Modifier.fillMaxWidth().clickable { selectedProviderForInfo = prov }
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(accent.copy(alpha = 0.14f))
                                            .border(1.dp, accent.copy(alpha = 0.30f), RoundedCornerShape(12.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        val req = rememberKestrelImageRequest(prov.iconUrl, emptyMap(), 88, 88)
                                        if (req != null) {
                                            AsyncImage(model = req, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                        } else {
                                            Text(prov.name.take(1).uppercase(Locale.US), fontSize = 17.sp, fontWeight = FontWeight.Bold, color = accent)
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(prov.name, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = style.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(repo.ecosystem.badge, fontSize = 11.sp, color = accent, fontWeight = FontWeight.SemiBold)
                                    }
                                    val isLight = KestrelTheme.colors.isLightTheme
                                    if (!prov.isMangaOrNovel) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (isLight) KestrelTheme.colors.surfaceHigh else Color.White.copy(alpha = 0.08f))
                                                .clickable(enabled = prov.id !in testingIds) { onTest(prov) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (prov.id in testingIds) {
                                                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = accent)
                                            } else {
                                                Icon(Icons.Outlined.PlayArrow, "Test", tint = accent, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                    if (prov.isInstalled) {
                                        Box(
                                            modifier = Modifier
                                                .height(34.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(accent.copy(alpha = 0.16f))
                                                .border(1.dp, accent.copy(alpha = 0.36f), RoundedCornerShape(10.dp))
                                                .padding(horizontal = 10.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text("Installed", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = accent)
                                        }
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .height(34.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(accent)
                                                .clickable(enabled = !busy) { onDownload(prov) }
                                                .padding(horizontal = 12.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (busy) {
                                                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = onAccent)
                                            } else {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Icon(Icons.Outlined.Download, null, tint = onAccent, modifier = Modifier.size(14.dp))
                                                    Text("Install", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = onAccent)
                                                }
                                            }
                                        }
                                    }
                                }
                                if (testRes != null) {
                                    Text(
                                        text = testRes.summary,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (testRes.passed) Color(0xFF4ADE80) else Color(0xFFFB7185),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Single-line clamped header so long Stremio addon names never collide with section labels
        AnisuFrostedTopBar(
            title = repo.displayName.replace('\n', ' ').trim(),
            maxTitleLines = 1,
            onBack = onBack,
            blurSettings = blur,
            trailing = {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent.copy(alpha = 0.16f))
                        .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                        .clickable(onClick = onAddFullRepo)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text("+ Repo", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = accent)
                }
            }
        )
    }
}

@Composable
private fun BrowseBannerCard(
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
            .clickable(onClick = onDismiss)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val errColor = if (KestrelTheme.colors.isLightTheme) Color(0xFFDC2626) else Color(0xFFFCA5A5)
            Text(
                text = message,
                fontSize = 13.sp,
                color = if (isError) errColor else style.textPrimary,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = "Dismiss",
                tint = style.textSecondary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
