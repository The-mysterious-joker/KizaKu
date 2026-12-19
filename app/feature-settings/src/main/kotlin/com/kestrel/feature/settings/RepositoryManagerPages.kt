// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.settings

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.compose.SubcomposeAsyncImage
import coil3.compose.SubcomposeAsyncImageContent
import com.kestrel.core.designsystem.KestrelDeleteConfirmDialog
import com.kestrel.core.designsystem.KestrelImageLoading
import com.kestrel.core.designsystem.AnisuAmbientCirclesBackground
import com.kestrel.core.designsystem.AnisuFrostedCard
import com.kestrel.core.designsystem.AnisuFrostedTopBar
import com.kestrel.core.designsystem.AuraToggleSwitch
import com.kestrel.core.designsystem.KestrelTheme
import com.kestrel.core.designsystem.kestrelNavClearance
import com.kestrel.core.designsystem.onPrimaryColor
import com.kestrel.core.designsystem.primaryColor
import com.kestrel.core.designsystem.rememberKestrelFling
import com.kestrel.core.designsystem.rememberKestrelImageRequest
import com.kestrel.domain.model.AnisuUiRedesignSettings
import com.kestrel.domain.model.FrostedBlurSettings
import com.kestrel.domain.model.PluginInstallState
import com.kestrel.domain.model.PluginMetadata
import com.kestrel.domain.model.RepoConfig
import com.kestrel.domain.model.RepoType
import java.util.Locale

internal val LocalAuraDesignSettings = compositionLocalOf<AnisuUiRedesignSettings?> { null }

@Immutable
internal data class AuraResolvedStyle(
    val settings: AnisuUiRedesignSettings,
    val accent: Color,
    val onAccent: Color,
    val blurSettings: FrostedBlurSettings,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val divider: Color,
    val isInsideAuraHost: Boolean
)

@Composable
internal fun rememberAuraResolvedStyle(): AuraResolvedStyle {
    val provided = LocalAuraDesignSettings.current
    val outer = KestrelTheme.colors
    val isLight = outer.isLightTheme
    val resolvedAccent = if (isLight && provided?.colorSwatch == com.kestrel.domain.model.AnisuColorSwatch.WHITE) {
        Color(0xFF0F172A)
    } else {
        provided?.colorSwatch?.primaryColor() ?: outer.accent
    }
    val resolvedOnAccent = if (isLight && provided?.colorSwatch == com.kestrel.domain.model.AnisuColorSwatch.WHITE) {
        Color.White
    } else {
        provided?.colorSwatch?.onPrimaryColor() ?: outer.onAccent
    }
    return AuraResolvedStyle(
        settings = provided ?: AnisuUiRedesignSettings(amoledBlack = outer.amoledBlack),
        accent = resolvedAccent,
        onAccent = resolvedOnAccent,
        blurSettings = provided?.frostedBlur ?: FrostedBlurSettings.PixelOsDefault,
        textPrimary = if (isLight) outer.textPrimary else Color.White,
        textSecondary = if (isLight) outer.textSecondary else Color.White.copy(alpha = 0.66f),
        textMuted = if (isLight) outer.textMuted else Color.White.copy(alpha = 0.48f),
        divider = if (isLight) outer.borderSubtle else Color.White.copy(alpha = 0.08f),
        isInsideAuraHost = provided != null
    )
}

@Immutable
private data class SourceEcosystemSpec(
    val type: RepoType,
    val title: String,
    val subtitle: String,
    val group: String,
    val icon: ImageVector
)

private val SOURCE_ECOSYSTEM_SPECS: List<SourceEcosystemSpec> = listOf(
    SourceEcosystemSpec(
        type = RepoType.CLOUDSTREAM,
        title = "CloudStream",
        subtitle = "CS3 extensions for movies, anime & series",
        group = "STREAMING ECOSYSTEMS",
        icon = Icons.Outlined.CloudQueue
    ),
    SourceEcosystemSpec(
        type = RepoType.NUVIO,
        title = "Nuvio",
        subtitle = "JavaScript streaming scrapers & direct hosts",
        group = "STREAMING ECOSYSTEMS",
        icon = Icons.Outlined.Bolt
    ),
    SourceEcosystemSpec(
        type = RepoType.VEGA,
        title = "Vega",
        subtitle = "Vega manifest providers & multi-host mirrors",
        group = "STREAMING ECOSYSTEMS",
        icon = Icons.Outlined.PlayCircleOutline
    ),
    SourceEcosystemSpec(
        type = RepoType.ANYMEX,
        title = "AnymeX · Sora & Mangayomi",
        subtitle = "Sora JS modules, Mangayomi & anime sources",
        group = "STREAMING ECOSYSTEMS",
        icon = Icons.Outlined.Widgets
    ),
    SourceEcosystemSpec(
        type = RepoType.SEANIME,
        title = "Seanime",
        subtitle = "Seanime Go/JS anime & torrent extensions",
        group = "STREAMING ECOSYSTEMS",
        icon = Icons.Outlined.Explore
    ),
    SourceEcosystemSpec(
        type = RepoType.SKYSTREAM,
        title = "SkyStream",
        subtitle = "SkyStream native plugin repositories",
        group = "COMPATIBLE SCRIPT ENGINES",
        icon = Icons.Outlined.Terminal
    ),
    SourceEcosystemSpec(
        type = RepoType.ZANGETSU,
        title = "Zangetsu",
        subtitle = "Zangetsu compatible stream bundles",
        group = "COMPATIBLE SCRIPT ENGINES",
        icon = Icons.Outlined.Speed
    ),
    SourceEcosystemSpec(
        type = RepoType.HIKARI,
        title = "Hikari",
        subtitle = "Hikari legacy script repositories",
        group = "COMPATIBLE SCRIPT ENGINES",
        icon = Icons.Outlined.VideoLibrary
    ),
    SourceEcosystemSpec(
        type = RepoType.ECHO,
        title = "Echo Music & Radio",
        subtitle = "Audio, lyrics & music streaming extensions",
        group = "MEDIA & SELF-HOSTED",
        icon = Icons.Outlined.LibraryMusic
    ),
    SourceEcosystemSpec(
        type = RepoType.LEGADO,
        title = "Legado",
        subtitle = "Rule-based book & light novel repositories",
        group = "MEDIA & SELF-HOSTED",
        icon = Icons.Outlined.AutoStories
    ),
    SourceEcosystemSpec(
        type = RepoType.HOME_SERVER,
        title = "Home Server",
        subtitle = "Self-hosted Jellyfin, Plex & LAN media endpoints",
        group = "MEDIA & SELF-HOSTED",
        icon = Icons.Outlined.Dns
    ),
    SourceEcosystemSpec(
        type = RepoType.STREMIO,
        title = "Stremio Addons",
        subtitle = "Manifest v3 community streaming addons",
        group = "MEDIA & SELF-HOSTED",
        icon = Icons.Outlined.Extension
    )
)

@Composable
internal fun RepoThemeScopeHost(
    content: @Composable (headerTextColor: Color, headerSubtextColor: Color) -> Unit
) {
    val style = rememberAuraResolvedStyle()
    val colors = KestrelTheme.colors
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        if (!style.isInsideAuraHost && !colors.isLightTheme) {
            AnisuAmbientCirclesBackground(settings = style.settings)
        }
        content(style.textPrimary, style.textSecondary)
    }
}

/**
 * 3-Level Categorized Stream Repository Hub matching Kestrel's Aura Glass UI:
 * - Level 1: Source Ecosystems Directory (unified dynamic accent & clean minimalist icons)
 * - Level 2: Clicking any Source opens ONLY that Source's Repositories
 * - Level 3: Clicking any Repository calls [onOpenRepoDetail] -> opens [RepoDetailPage]
 * - Tapping any plugin card opens the Plugin Information screen; tapping Install/Update/Remove acts directly.
 */
@Composable
internal fun RepoInstallsPage(
    state: SettingsUiState,
    onBack: () -> Unit,
    onOpenPluginDownload: () -> Unit,
    onOpenRepoDetail: (String) -> Unit,
    onRepoInputChanged: (String) -> Unit,
    onAddRepo: () -> Unit,
    onRefreshAll: () -> Unit,
    onUpdateAll: () -> Unit,
    onUninstallAll: () -> Unit,
    onRefreshRepo: (String) -> Unit,
    onInstallAllInRepo: (String) -> Unit,
    onDeleteRepo: (String) -> Unit,
    onInstallOrUpdatePlugin: (PluginMetadata) -> Unit,
    onUninstallPlugin: (String) -> Unit,
    onTogglePluginEnabled: (String, Boolean) -> Unit,
    onOpenPluginSettings: (PluginMetadata) -> Unit,
    onDismissBanner: () -> Unit
) = RepoThemeScopeHost { _, _ ->
    var selectedEcosystem by remember { mutableStateOf<RepoType?>(null) }
    var showAddRepoDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = selectedEcosystem != null) {
        selectedEcosystem = null
    }

    AnimatedContent(
        targetState = selectedEcosystem,
        label = "kestrel_repo_ecosystem_drilldown"
    ) { activeType ->
        if (activeType == null) {
            SourceEcosystemsHubContent(
                state = state,
                onBack = onBack,
                onSelectEcosystem = { selectedEcosystem = it },
                onOpenAddRepo = { showAddRepoDialog = true },
                onOpenPluginDownload = onOpenPluginDownload,
                onOpenRepoDetail = onOpenRepoDetail,
                onRefreshAll = onRefreshAll,
                onUpdateAll = onUpdateAll,
                onUninstallAll = onUninstallAll,
                onDismissBanner = onDismissBanner
            )
        } else {
            val spec = SOURCE_ECOSYSTEM_SPECS.firstOrNull { it.type == activeType }
                ?: SourceEcosystemSpec(
                    type = activeType,
                    title = activeType.ecosystemAppName,
                    subtitle = "Installed ${activeType.ecosystemAppName} repositories",
                    group = "SOURCES",
                    icon = Icons.Outlined.Extension
                )
            EcosystemRepositoriesContent(
                spec = spec,
                state = state,
                onBack = { selectedEcosystem = null },
                onOpenAddRepo = { showAddRepoDialog = true },
                onOpenRepoDetail = onOpenRepoDetail,
                onRefreshRepo = onRefreshRepo,
                onInstallAllInRepo = onInstallAllInRepo,
                onDeleteRepo = onDeleteRepo,
                onInstallOrUpdatePlugin = onInstallOrUpdatePlugin,
                onUninstallPlugin = onUninstallPlugin,
                onTogglePluginEnabled = onTogglePluginEnabled,
                onOpenPluginSettings = onOpenPluginSettings,
                onDismissBanner = onDismissBanner
            )
        }
    }

    if (showAddRepoDialog) {
        AddRepositoryModal(
            input = state.actions.pluginRepoInput,
            isAdding = state.actions.isAddingPluginRepo,
            ecosystemHint = selectedEcosystem?.ecosystemAppName,
            onInputChanged = onRepoInputChanged,
            onDismiss = { showAddRepoDialog = false },
            onConfirm = {
                onAddRepo()
                showAddRepoDialog = false
            }
        )
    }
}

// ============================================================================
// LEVEL 1: SOURCE ECOSYSTEMS DIRECTORY (AURA GLASS UI)
// ============================================================================

@Composable
private fun SourceEcosystemsHubContent(
    state: SettingsUiState,
    onBack: () -> Unit,
    onSelectEcosystem: (RepoType) -> Unit,
    onOpenAddRepo: () -> Unit,
    onOpenPluginDownload: () -> Unit,
    onOpenRepoDetail: (String) -> Unit,
    onRefreshAll: () -> Unit,
    onUpdateAll: () -> Unit,
    onUninstallAll: () -> Unit,
    onDismissBanner: () -> Unit
) {
    val style = rememberAuraResolvedStyle()
    val accent = style.accent
    val blur = style.blurSettings
    val navClearance = kestrelNavClearance()
    var showOverflowMenu by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showSearch by remember { mutableStateOf(false) }

    val allRepos = remember(state.pluginRepos, state.stremioRepos) {
        (state.pluginRepos + state.stremioRepos).distinctBy { it.id }
    }
    val allPlugins = remember(state.allNonStremioPlugins, state.stremioAddons) {
        (state.allNonStremioPlugins + state.stremioAddons).distinctBy { it.id }
    }

    val reposByType = remember(allRepos) { allRepos.groupBy { it.type } }
    val pluginsByType = remember(allPlugins) { allPlugins.groupBy { it.repoType } }
    val q = searchQuery.trim().lowercase(Locale.US)

    val matchingRepos = remember(allRepos, q) {
        if (q.isEmpty()) emptyList()
        else allRepos.filter {
            it.name.lowercase(Locale.US).contains(q) ||
                it.url.lowercase(Locale.US).contains(q) ||
                it.type.ecosystemAppName.lowercase(Locale.US).contains(q)
        }
    }

    val groupedSpecs = remember(q) {
        SOURCE_ECOSYSTEM_SPECS
            .filter { spec ->
                q.isEmpty() ||
                    spec.title.lowercase(Locale.US).contains(q) ||
                    spec.subtitle.lowercase(Locale.US).contains(q)
            }
            .groupBy { it.group }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 92.dp, start = 16.dp, end = 16.dp, bottom = navClearance + 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            flingBehavior = rememberKestrelFling()
        ) {
            if (!state.bannerMessage.isNullOrBlank()) {
                item(key = "hub_banner") {
                    RepoBannerCard(
                        message = state.bannerMessage.orEmpty(),
                        isError = state.actions.bannerIsError,
                        blurSettings = blur,
                        accent = accent,
                        onDismiss = onDismissBanner
                    )
                }
            }

            if (showSearch) {
                item(key = "hub_search") {
                    AnisuFrostedCard(blurSettings = blur, modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = {
                                Text(
                                    "Search source ecosystems or repositories...",
                                    color = style.textMuted,
                                    fontSize = 13.5.sp
                                )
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

            // Summary + Quick Actions Card
            item(key = "hub_quick_bar") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AuraSectionLabel("OVERVIEW · ${allRepos.size} REPOS · ${state.installedPluginsCount} INSTALLED")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AnisuFrostedCard(
                            blurSettings = blur,
                            modifier = Modifier
                                .weight(1f)
                                .clickable(onClick = onOpenPluginDownload)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AuraCircleIconBadge(icon = Icons.Outlined.Explore, accent = accent, size = 38.dp)
                                Column {
                                    Text(
                                        "Explore Plugins",
                                        color = style.textPrimary,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                    Text(
                                        "Browse every source",
                                        color = style.textSecondary,
                                        fontSize = 11.5.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        AnisuFrostedCard(
                            blurSettings = blur,
                            modifier = Modifier
                                .weight(1f)
                                .clickable(enabled = !state.actions.isRefreshingAllRepos, onClick = onRefreshAll)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(accent.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (state.actions.isRefreshingAllRepos) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = accent
                                        )
                                    } else {
                                        Icon(
                                            Icons.Outlined.Refresh,
                                            null,
                                            tint = accent,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        "Sync All",
                                        color = style.textPrimary,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                    Text(
                                        "Check repo updates",
                                        color = style.textSecondary,
                                        fontSize = 11.5.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Direct search hits for repos
            if (q.isNotEmpty() && matchingRepos.isNotEmpty()) {
                item(key = "hub_search_hits_title") {
                    AuraSectionLabel("MATCHING REPOSITORIES (${matchingRepos.size})")
                }
                item(key = "hub_search_hits_card") {
                    AnisuFrostedCard(blurSettings = blur, modifier = Modifier.fillMaxWidth()) {
                        Column {
                            matchingRepos.forEachIndexed { idx, repo ->
                                val count = state.pluginCountByRepo[repo.id] ?: allPlugins.count { it.repoId == repo.id }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenRepoDetail(repo.id) }
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    RepoAvatarBadge(name = repo.name, iconUrl = repo.iconUrl, tint = accent)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            repo.name,
                                            color = style.textPrimary,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            "${repo.type.ecosystemAppName} · $count providers",
                                            color = style.textSecondary,
                                            fontSize = 12.sp
                                        )
                                    }
                                    Icon(
                                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        null,
                                        tint = style.textMuted
                                    )
                                }
                                if (idx < matchingRepos.lastIndex) {
                                    HorizontalDivider(color = style.divider)
                                }
                            }
                        }
                    }
                }
            }

            // Categorized Source Ecosystem Cards — Single Dynamic App Accent + Aura Frosted Card Groups
            groupedSpecs.forEach { (groupTitle, specs) ->
                item(key = "group_$groupTitle") {
                    Spacer(Modifier.height(2.dp))
                    AuraSectionLabel(groupTitle)
                    AnisuFrostedCard(blurSettings = blur, modifier = Modifier.fillMaxWidth()) {
                        Column {
                            specs.forEachIndexed { index, spec ->
                                val ecoRepos = reposByType[spec.type].orEmpty()
                                val ecoPlugins = pluginsByType[spec.type].orEmpty()
                                val installedCount = ecoPlugins.count {
                                    it.installState == PluginInstallState.INSTALLED ||
                                        it.installState == PluginInstallState.UPDATE_AVAILABLE
                                }
                                val statusLabel = when {
                                    ecoRepos.isEmpty() && installedCount == 0 -> spec.subtitle
                                    installedCount > 0 -> "${ecoRepos.size} ${if (ecoRepos.size == 1) "repo" else "repos"} · $installedCount installed"
                                    else -> "${ecoRepos.size} ${if (ecoRepos.size == 1) "repo" else "repos"} · ${ecoPlugins.size} available"
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSelectEcosystem(spec.type) }
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    AuraCircleIconBadge(icon = spec.icon, accent = accent, size = 40.dp)
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = spec.title,
                                                color = style.textPrimary,
                                                fontSize = 15.5.sp,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (ecoRepos.isNotEmpty()) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(accent.copy(alpha = 0.16f))
                                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        text = "${ecoRepos.size}",
                                                        color = accent,
                                                        fontSize = 10.5.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = statusLabel,
                                            color = if (ecoRepos.isNotEmpty()) accent.copy(alpha = 0.88f) else style.textSecondary,
                                            fontSize = 12.5.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = "Open ${spec.title}",
                                        tint = style.textMuted
                                    )
                                }
                                if (index < specs.lastIndex) {
                                    HorizontalDivider(color = style.divider)
                                }
                            }
                        }
                    }
                }
            }
        }

        AnisuFrostedTopBar(
            title = "Stream Sources",
            onBack = onBack,
            blurSettings = blur,
            trailing = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AuraTopBarOrbButton(
                        icon = if (showSearch) Icons.Outlined.Close else Icons.Outlined.Search,
                        contentDescription = "Search sources",
                        onClick = {
                            showSearch = !showSearch
                            if (!showSearch) searchQuery = ""
                        }
                    )
                    AuraTopBarOrbButton(
                        icon = Icons.Outlined.Add,
                        contentDescription = "Add repository",
                        accentTint = accent,
                        onAccent = style.onAccent,
                        highlighted = true,
                        onClick = onOpenAddRepo
                    )
                    Box {
                        AuraTopBarOrbButton(
                            icon = Icons.Outlined.MoreVert,
                            contentDescription = "More actions",
                            onClick = { showOverflowMenu = true }
                        )
                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false },
                            containerColor = KestrelTheme.colors.surfaceLow
                        ) {
                            DropdownMenuItem(
                                text = { Text("Explore All Plugins", color = style.textPrimary) },
                                leadingIcon = { Icon(Icons.Outlined.Explore, null, tint = accent) },
                                onClick = {
                                    showOverflowMenu = false
                                    onOpenPluginDownload()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Refresh All Repos", color = style.textPrimary) },
                                leadingIcon = { Icon(Icons.Outlined.Refresh, null, tint = accent) },
                                onClick = {
                                    showOverflowMenu = false
                                    onRefreshAll()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Update All Installed", color = style.textPrimary) },
                                leadingIcon = { Icon(Icons.Outlined.SystemUpdate, null, tint = accent) },
                                onClick = {
                                    showOverflowMenu = false
                                    onUpdateAll()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Uninstall All Plugins", color = Color(0xFFFB7185)) },
                                leadingIcon = { Icon(Icons.Outlined.DeleteOutline, null, tint = Color(0xFFFB7185)) },
                                onClick = {
                                    showOverflowMenu = false
                                    onUninstallAll()
                                }
                            )
                        }
                    }
                }
            }
        )
    }
}

// ============================================================================
// LEVEL 2: SELECTED ECOSYSTEM REPOSITORIES SCREEN
// ============================================================================

@Composable
private fun EcosystemRepositoriesContent(
    spec: SourceEcosystemSpec,
    state: SettingsUiState,
    onBack: () -> Unit,
    onOpenAddRepo: () -> Unit,
    onOpenRepoDetail: (String) -> Unit,
    onRefreshRepo: (String) -> Unit,
    onInstallAllInRepo: (String) -> Unit,
    onDeleteRepo: (String) -> Unit,
    onInstallOrUpdatePlugin: (PluginMetadata) -> Unit,
    onUninstallPlugin: (String) -> Unit,
    onTogglePluginEnabled: (String, Boolean) -> Unit,
    onOpenPluginSettings: (PluginMetadata) -> Unit,
    onDismissBanner: () -> Unit
) {
    val style = rememberAuraResolvedStyle()
    val accent = style.accent
    val onAccent = style.onAccent
    val blur = style.blurSettings
    val navClearance = kestrelNavClearance()
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf("All") }
    var selectedPluginForInfo by remember { mutableStateOf<PluginMetadata?>(null) }
    var pendingDeleteRepo by remember { mutableStateOf<RepoConfig?>(null) }
    var pendingUninstallPlugin by remember { mutableStateOf<PluginMetadata?>(null) }

    val ecoRepos = remember(state.pluginRepos, state.stremioRepos, spec.type) {
        (state.pluginRepos + state.stremioRepos)
            .distinctBy { it.id }
            .filter { it.type == spec.type }
    }
    val ecoPlugins = remember(state.allNonStremioPlugins, state.stremioAddons, spec.type) {
        (state.allNonStremioPlugins + state.stremioAddons)
            .distinctBy { it.id }
            .filter { it.repoType == spec.type }
    }
    val installedEcoPlugins = remember(ecoPlugins) {
        ecoPlugins.filter {
            it.installState == PluginInstallState.INSTALLED || it.installState == PluginInstallState.UPDATE_AVAILABLE
        }
    }

    val q = searchQuery.trim().lowercase(Locale.US)
    val visibleRepos = remember(ecoRepos, q, filterMode) {
        ecoRepos.filter { repo ->
            val matchesQuery = q.isEmpty() ||
                repo.name.lowercase(Locale.US).contains(q) ||
                repo.url.lowercase(Locale.US).contains(q) ||
                repo.description.lowercase(Locale.US).contains(q)
            val matchesFilter = when (filterMode) {
                "Healthy" -> repo.isHealthy && repo.lastError.isNullOrBlank()
                "Issues" -> !repo.isHealthy || !repo.lastError.isNullOrBlank()
                else -> true
            }
            matchesQuery && matchesFilter
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 92.dp, start = 16.dp, end = 16.dp, bottom = navClearance + 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            flingBehavior = rememberKestrelFling()
        ) {
            if (!state.bannerMessage.isNullOrBlank()) {
                item(key = "eco_banner") {
                    RepoBannerCard(
                        message = state.bannerMessage.orEmpty(),
                        isError = state.actions.bannerIsError,
                        blurSettings = blur,
                        accent = accent,
                        onDismiss = onDismissBanner
                    )
                }
            }

            item(key = "eco_search_filters") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AnisuFrostedCard(blurSettings = blur, modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search ${spec.title} repositories...", color = style.textMuted, fontSize = 13.5.sp) },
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
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("All", "Healthy", "Issues").forEach { mode ->
                            val selected = filterMode == mode
                            AuraPillButton(
                                label = mode,
                                selected = selected,
                                accent = accent,
                                onAccent = onAccent,
                                onClick = { filterMode = mode }
                            )
                        }
                    }
                }
            }

            item(key = "eco_repos_label") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "REPOSITORIES (${visibleRepos.size})",
                        color = style.textMuted,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "${installedEcoPlugins.size} installed",
                        color = style.textSecondary,
                        fontSize = 11.5.sp
                    )
                }
            }

            if (visibleRepos.isEmpty()) {
                item(key = "eco_empty") {
                    AnisuFrostedCard(blurSettings = blur, modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AuraCircleIconBadge(icon = spec.icon, accent = accent, size = 48.dp)
                            Text(
                                text = "No ${spec.title} repositories yet",
                                color = style.textPrimary,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Add a repository URL or shortcode to load providers from ${spec.title}.",
                                color = style.textSecondary,
                                fontSize = 12.5.sp
                            )
                            Button(
                                onClick = onOpenAddRepo,
                                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Outlined.Add, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add ${spec.title} Repo", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                items(visibleRepos, key = { "eco_repo_${it.id}" }) { repo ->
                    val pluginCount = state.pluginCountByRepo[repo.id]
                        ?: ecoPlugins.count { it.repoId == repo.id }
                    val isRefreshing = repo.id in state.actions.refreshingRepoIds
                    val isInstallingAll = repo.id in state.actions.installingRepoIds
                    val hasError = !repo.isHealthy || !repo.lastError.isNullOrBlank()

                    AnisuFrostedCard(
                        blurSettings = blur,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenRepoDetail(repo.id) }
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                RepoAvatarBadge(name = repo.name, iconUrl = repo.iconUrl, tint = accent)
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = repo.name.ifBlank { repo.url },
                                            color = style.textPrimary,
                                            fontSize = 15.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(accent.copy(alpha = 0.16f))
                                                .padding(horizontal = 7.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = spec.type.ecosystemAppName,
                                                color = accent,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    if (hasError) {
                                        Text(
                                            text = repo.lastError?.take(72) ?: "Load failed — tap refresh to retry",
                                            color = Color(0xFFFB7185),
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    } else {
                                        Text(
                                            text = "$pluginCount ${if (pluginCount == 1) "provider" else "providers"} available",
                                            color = style.textSecondary,
                                            fontSize = 12.5.sp
                                        )
                                    }
                                }
                                Icon(
                                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    null,
                                    tint = style.textMuted
                                )
                            }

                            HorizontalDivider(color = style.divider)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    IconButton(
                                        onClick = {
                                            copyToClipboard(context, repo.name, repo.url)
                                            Toast.makeText(context, "Repository URL copied", Toast.LENGTH_SHORT).show()
                                        }
                                    ) {
                                        Icon(
                                            Icons.Outlined.ContentCopy,
                                            "Copy URL",
                                            tint = style.textSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onRefreshRepo(repo.id) },
                                        enabled = !isRefreshing
                                    ) {
                                        if (isRefreshing) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                                color = accent
                                            )
                                        } else {
                                            Icon(
                                                Icons.Outlined.Refresh,
                                                "Refresh repo",
                                                tint = accent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    IconButton(onClick = { pendingDeleteRepo = repo }) {
                                        Icon(
                                            Icons.Outlined.DeleteOutline,
                                            "Remove repo",
                                            tint = Color(0xFFFB7185),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(KestrelTheme.colors.surfaceHigh)
                                        .border(1.dp, KestrelTheme.colors.borderSubtle, RoundedCornerShape(12.dp))
                                        .clickable(enabled = !isInstallingAll && pluginCount > 0) {
                                            onInstallAllInRepo(repo.id)
                                        }
                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (isInstallingAll) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(13.dp),
                                                strokeWidth = 2.dp,
                                                color = accent
                                            )
                                        }
                                        Text(
                                            "Install All",
                                            fontSize = 12.5.sp,
                                            color = style.textPrimary,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "eco_add_more_btn") {
                    AnisuFrostedCard(
                        blurSettings = blur,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenAddRepo)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 14.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.Add, null, tint = accent, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Add ${spec.title} Repository",
                                color = style.textPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }

            if (installedEcoPlugins.isNotEmpty()) {
                item(key = "eco_installed_header") {
                    Spacer(Modifier.height(4.dp))
                    AuraSectionLabel("INSTALLED ${spec.title.uppercase(Locale.US)} PROVIDERS (${installedEcoPlugins.size})")
                }
                items(installedEcoPlugins, key = { "inst_${it.id}" }) { plugin ->
                    ProviderPluginCard(
                        plugin = plugin,
                        repoName = state.repoNameById[plugin.repoId] ?: spec.title,
                        isBusy = plugin.id in state.actions.busyPluginIds,
                        isConfigurable = plugin.id in state.configurablePluginIds,
                        showEnableToggle = true,
                        onOpenInfo = { selectedPluginForInfo = plugin },
                        onInstallOrUpdate = { onInstallOrUpdatePlugin(plugin) },
                        onUninstall = { onUninstallPlugin(plugin.id) },
                        onToggleEnabled = { onTogglePluginEnabled(plugin.id, it) },
                        onOpenSettings = { onOpenPluginSettings(plugin) }
                    )
                }
            }
        }

        AnisuFrostedTopBar(
            title = spec.title,
            onBack = onBack,
            blurSettings = blur,
            trailing = {
                AuraTopBarOrbButton(
                    icon = Icons.Outlined.Add,
                    contentDescription = "Add ${spec.title} repo",
                    accentTint = accent,
                    onAccent = onAccent,
                    highlighted = true,
                    onClick = onOpenAddRepo
                )
            }
        )

        selectedPluginForInfo?.let { activePlugin ->
            val livePlugin = state.allNonStremioPlugins.firstOrNull { it.id == activePlugin.id }
                ?: state.stremioAddons.firstOrNull { it.id == activePlugin.id }
                ?: activePlugin
            val repoTitle = state.repoNameById[livePlugin.repoId] ?: spec.title
            AuraPluginInfoOverlay(
                info = livePlugin.toAuraPluginInfo(repoTitle),
                isBusy = livePlugin.id in state.actions.busyPluginIds,
                isInstalled = livePlugin.installState == PluginInstallState.INSTALLED,
                hasUpdate = livePlugin.installState == PluginInstallState.UPDATE_AVAILABLE,
                isConfigurable = livePlugin.id in state.configurablePluginIds,
                onDismiss = { selectedPluginForInfo = null },
                onPrimaryAction = {
                    if (livePlugin.installState == PluginInstallState.INSTALLED) {
                        pendingUninstallPlugin = livePlugin
                    } else {
                        onInstallOrUpdatePlugin(livePlugin)
                    }
                },
                onConfigure = if (livePlugin.id in state.configurablePluginIds) {
                    { onOpenPluginSettings(livePlugin) }
                } else null
            )
        }

        pendingDeleteRepo?.let { target ->
            KestrelDeleteConfirmDialog(
                title = "Delete repository?",
                message = "Are you sure you want to delete ${target.name}?",
                onConfirm = {
                    pendingDeleteRepo = null
                    onDeleteRepo(target.id)
                },
                onDismiss = { pendingDeleteRepo = null }
            )
        }

        pendingUninstallPlugin?.let { target ->
            KestrelDeleteConfirmDialog(
                title = "Delete plugin?",
                message = "Are you sure you want to delete ${target.displayName}?",
                onConfirm = {
                    pendingUninstallPlugin = null
                    onUninstallPlugin(target.id)
                },
                onDismiss = { pendingUninstallPlugin = null }
            )
        }
    }
}

// ============================================================================
// LEVEL 3: REPOSITORY DETAIL (ALL PROVIDERS INSIDE SELECTED REPOSITORY)
// ============================================================================

@Composable
internal fun RepoDetailPage(
    state: SettingsUiState,
    repo: RepoConfig,
    onBack: () -> Unit,
    onRefreshRepo: () -> Unit,
    onInstallAll: () -> Unit,
    onInstallOrUpdatePlugin: (PluginMetadata) -> Unit,
    onUninstallPlugin: (String) -> Unit,
    onOpenPluginSettings: (PluginMetadata) -> Unit,
    onDismissBanner: () -> Unit,
    onTestPlugin: (PluginMetadata) -> Unit = {}
) = RepoThemeScopeHost { _, _ ->
    val style = rememberAuraResolvedStyle()
    val accent = style.accent
    val onAccent = style.onAccent
    val blur = style.blurSettings
    val navClearance = kestrelNavClearance()
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var selectedPluginForInfo by remember { mutableStateOf<PluginMetadata?>(null) }
    var pendingUninstallPlugin by remember { mutableStateOf<PluginMetadata?>(null) }

    val repoPlugins = remember(state.allNonStremioPlugins, state.stremioAddons, repo.id) {
        (state.allNonStremioPlugins + state.stremioAddons)
            .distinctBy { it.id }
            .filter { it.repoId == repo.id }
    }

    val categories = remember(repoPlugins) {
        val dynamic = repoPlugins.flatMap { it.tvTypes }.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        listOf("All", "Installed") + dynamic.take(6)
    }

    val q = searchQuery.trim().lowercase(Locale.US)
    val filteredPlugins = remember(repoPlugins, q, selectedCategory) {
        repoPlugins.filter { plugin ->
            val matchesQuery = q.isEmpty() ||
                plugin.displayName.lowercase(Locale.US).contains(q) ||
                plugin.description.lowercase(Locale.US).contains(q) ||
                plugin.language.lowercase(Locale.US).contains(q)
            val matchesCat = when (selectedCategory) {
                "All" -> true
                "Installed" -> plugin.installState == PluginInstallState.INSTALLED ||
                    plugin.installState == PluginInstallState.UPDATE_AVAILABLE
                else -> plugin.tvTypes.any { it.equals(selectedCategory, ignoreCase = true) }
            }
            matchesQuery && matchesCat
        }
    }

    val isRefreshing = repo.id in state.actions.refreshingRepoIds
    val isInstallingAll = repo.id in state.actions.installingRepoIds

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 92.dp, start = 16.dp, end = 16.dp, bottom = navClearance + 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            flingBehavior = rememberKestrelFling()
        ) {
            if (!state.bannerMessage.isNullOrBlank()) {
                item(key = "rd_banner") {
                    RepoBannerCard(
                        message = state.bannerMessage.orEmpty(),
                        isError = state.actions.bannerIsError,
                        blurSettings = blur,
                        accent = accent,
                        onDismiss = onDismissBanner
                    )
                }
            }

            item(key = "rd_summary") {
                AnisuFrostedCard(blurSettings = blur, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        RepoAvatarBadge(name = repo.name, iconUrl = repo.iconUrl, tint = accent)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "${repo.type.ecosystemAppName} · ${repoPlugins.size} providers",
                                color = style.textPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                            Text(
                                text = repo.description.ifBlank { repo.url },
                                color = style.textSecondary,
                                fontSize = 12.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Button(
                            onClick = onInstallAll,
                            enabled = !isInstallingAll && !isRefreshing && repoPlugins.isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            if (isInstallingAll) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                    color = onAccent
                                )
                            } else {
                                Text("Install All", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            item(key = "rd_search") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AnisuFrostedCard(blurSettings = blur, modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = {
                                Text("Search providers in ${repo.name}...", color = style.textMuted, fontSize = 13.5.sp)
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
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        categories.forEach { cat ->
                            AuraPillButton(
                                label = cat,
                                selected = selectedCategory == cat,
                                accent = accent,
                                onAccent = onAccent,
                                onClick = { selectedCategory = cat }
                            )
                        }
                    }
                }
            }

            if (filteredPlugins.isEmpty()) {
                item(key = "rd_empty") {
                    AnisuFrostedCard(blurSettings = blur, modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isRefreshing) "Refreshing repository..." else "No matching providers found",
                                color = style.textSecondary,
                                fontSize = 13.5.sp
                            )
                        }
                    }
                }
            } else {
                items(filteredPlugins, key = { "rd_plugin_${it.id}" }) { plugin ->
                    ProviderPluginCard(
                        plugin = plugin,
                        repoName = repo.name,
                        isBusy = plugin.id in state.actions.busyPluginIds,
                        isConfigurable = plugin.id in state.configurablePluginIds,
                        showEnableToggle = false,
                        onOpenInfo = { selectedPluginForInfo = plugin },
                        onInstallOrUpdate = { onInstallOrUpdatePlugin(plugin) },
                        onUninstall = { onUninstallPlugin(plugin.id) },
                        onToggleEnabled = {},
                        onOpenSettings = { onOpenPluginSettings(plugin) },
                        onTest = { onTestPlugin(plugin) }
                    )
                }
            }
        }

        AnisuFrostedTopBar(
            title = repo.name.ifBlank { repo.type.ecosystemAppName },
            onBack = onBack,
            blurSettings = blur,
            trailing = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AuraTopBarOrbButton(
                        icon = Icons.Outlined.ContentCopy,
                        contentDescription = "Copy repo URL",
                        onClick = {
                            copyToClipboard(context, repo.name, repo.url)
                            Toast.makeText(context, "Repository URL copied", Toast.LENGTH_SHORT).show()
                        }
                    )
                    AuraTopBarOrbButton(
                        icon = Icons.Outlined.Refresh,
                        contentDescription = "Refresh repository",
                        onClick = onRefreshRepo
                    )
                }
            }
        )

        selectedPluginForInfo?.let { activePlugin ->
            val livePlugin = repoPlugins.firstOrNull { it.id == activePlugin.id } ?: activePlugin
            AuraPluginInfoOverlay(
                info = livePlugin.toAuraPluginInfo(repo.name),
                isBusy = livePlugin.id in state.actions.busyPluginIds,
                isInstalled = livePlugin.installState == PluginInstallState.INSTALLED,
                hasUpdate = livePlugin.installState == PluginInstallState.UPDATE_AVAILABLE,
                isConfigurable = livePlugin.id in state.configurablePluginIds,
                onDismiss = { selectedPluginForInfo = null },
                onPrimaryAction = {
                    if (livePlugin.installState == PluginInstallState.INSTALLED) {
                        pendingUninstallPlugin = livePlugin
                    } else {
                        onInstallOrUpdatePlugin(livePlugin)
                    }
                },
                onTest = { onTestPlugin(livePlugin) },
                onConfigure = if (livePlugin.id in state.configurablePluginIds) {
                    { onOpenPluginSettings(livePlugin) }
                } else null
            )
        }

        pendingUninstallPlugin?.let { target ->
            KestrelDeleteConfirmDialog(
                title = "Delete plugin?",
                message = "Are you sure you want to delete ${target.displayName}?",
                onConfirm = {
                    pendingUninstallPlugin = null
                    onUninstallPlugin(target.id)
                },
                onDismiss = { pendingUninstallPlugin = null }
            )
        }
    }
}

// ============================================================================
// GLOBAL PLUGIN EXPLORE / DOWNLOAD PAGE (AURA GLASS UI + PLUGIN INFO)
// ============================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PluginDownloadPage(
    state: SettingsUiState,
    onBack: () -> Unit,
    onSearchChanged: (String) -> Unit,
    onSelectCategory: (String) -> Unit,
    onSelectLanguage: (String?) -> Unit,
    onSelectRepoFilter: (String?) -> Unit,
    onInstallOrUpdatePlugin: (PluginMetadata) -> Unit,
    onUninstallPlugin: (String) -> Unit,
    onOpenPluginSettings: (PluginMetadata) -> Unit,
    onDismissBanner: () -> Unit,
    onTestPlugin: (PluginMetadata) -> Unit = {}
) = RepoThemeScopeHost { _, _ ->
    val style = rememberAuraResolvedStyle()
    val accent = style.accent
    val onAccent = style.onAccent
    val blur = style.blurSettings
    val navClearance = kestrelNavClearance()
    var showFilterSheet by remember { mutableStateOf(false) }
    var selectedPluginForInfo by remember { mutableStateOf<PluginMetadata?>(null) }
    var pendingUninstallPlugin by remember { mutableStateOf<PluginMetadata?>(null) }

    val categories = remember { listOf("All", "Anime", "Movie", "Series", "Music") }
    val selectedCategory = state.actions.pluginDownloadCategory
    val selectedLanguage = state.actions.pluginDownloadLanguage
    val rows = state.pluginDownloadRows
    val listState = rememberLazyListState()
    var visibleLimit by remember(
        state.actions.pluginSearchQuery,
        selectedCategory,
        selectedLanguage,
        state.actions.selectedPluginRepoId
    ) { mutableIntStateOf(30) }

    val visibleRows = remember(rows, visibleLimit) {
        if (rows.size <= visibleLimit) rows else rows.take(visibleLimit)
    }
    val shouldLoadMore by remember {
        derivedStateOf {
            val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            last >= (visibleLimit - 8)
        }
    }
    LaunchedEffect(shouldLoadMore, rows.size) {
        if (shouldLoadMore && visibleLimit < rows.size) {
            visibleLimit += 30
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 92.dp, start = 16.dp, end = 16.dp, bottom = navClearance + 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            flingBehavior = rememberKestrelFling()
        ) {
            if (!state.bannerMessage.isNullOrBlank()) {
                item(key = "pd_banner") {
                    RepoBannerCard(
                        message = state.bannerMessage.orEmpty(),
                        isError = state.actions.bannerIsError,
                        blurSettings = blur,
                        accent = accent,
                        onDismiss = onDismissBanner
                    )
                }
            }

            item(key = "pd_search") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AnisuFrostedCard(blurSettings = blur, modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = state.actions.pluginSearchQuery,
                            onValueChange = onSearchChanged,
                            placeholder = {
                                Text("Search across all ecosystems & repos...", color = style.textMuted, fontSize = 13.5.sp)
                            },
                            leadingIcon = { Icon(Icons.Outlined.Search, null, tint = style.textSecondary) },
                            trailingIcon = {
                                if (state.actions.pluginSearchQuery.isNotEmpty()) {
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
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        categories.forEach { cat ->
                            AuraPillButton(
                                label = cat,
                                selected = selectedCategory.equals(cat, ignoreCase = true),
                                accent = accent,
                                onAccent = onAccent,
                                onClick = { onSelectCategory(cat) }
                            )
                        }
                    }
                }
            }

            items(visibleRows, key = { "pd_${it.plugin.id}" }) { row ->
                ProviderPluginCard(
                    plugin = row.plugin,
                    repoName = row.repoName,
                    isBusy = row.plugin.id in state.actions.busyPluginIds,
                    isConfigurable = row.plugin.id in state.configurablePluginIds,
                    showEnableToggle = false,
                    onOpenInfo = { selectedPluginForInfo = row.plugin },
                    onInstallOrUpdate = { onInstallOrUpdatePlugin(row.plugin) },
                    onUninstall = { onUninstallPlugin(row.plugin.id) },
                    onToggleEnabled = {},
                    onOpenSettings = { onOpenPluginSettings(row.plugin) },
                    onTest = { onTestPlugin(row.plugin) }
                )
            }
        }

        AnisuFrostedTopBar(
            title = "Explore Providers",
            onBack = onBack,
            blurSettings = blur,
            trailing = {
                AuraTopBarOrbButton(
                    icon = Icons.Outlined.FilterList,
                    contentDescription = "Filter providers",
                    onClick = { showFilterSheet = true }
                )
            }
        )

        selectedPluginForInfo?.let { activePlugin ->
            val liveRow = rows.firstOrNull { it.plugin.id == activePlugin.id }
            val livePlugin = liveRow?.plugin
                ?: state.allNonStremioPlugins.firstOrNull { it.id == activePlugin.id }
                ?: activePlugin
            val repoName = liveRow?.repoName
                ?: state.repoNameById[livePlugin.repoId]
                ?: livePlugin.repoType.ecosystemAppName
            AuraPluginInfoOverlay(
                info = livePlugin.toAuraPluginInfo(repoName),
                isBusy = livePlugin.id in state.actions.busyPluginIds,
                isInstalled = livePlugin.installState == PluginInstallState.INSTALLED,
                hasUpdate = livePlugin.installState == PluginInstallState.UPDATE_AVAILABLE,
                isConfigurable = livePlugin.id in state.configurablePluginIds,
                onDismiss = { selectedPluginForInfo = null },
                onPrimaryAction = {
                    if (livePlugin.installState == PluginInstallState.INSTALLED) {
                        pendingUninstallPlugin = livePlugin
                    } else {
                        onInstallOrUpdatePlugin(livePlugin)
                    }
                },
                onTest = { onTestPlugin(livePlugin) },
                onConfigure = if (livePlugin.id in state.configurablePluginIds) {
                    { onOpenPluginSettings(livePlugin) }
                } else null
            )
        }

        pendingUninstallPlugin?.let { target ->
            KestrelDeleteConfirmDialog(
                title = "Delete plugin?",
                message = "Are you sure you want to delete ${target.displayName}?",
                onConfirm = {
                    pendingUninstallPlugin = null
                    onUninstallPlugin(target.id)
                },
                onDismiss = { pendingUninstallPlugin = null }
            )
        }
    }

    if (showFilterSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            sheetState = sheetState,
            containerColor = KestrelTheme.colors.surfaceLow
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Filter by Language", color = style.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val allLangs = listOf<String?>(null) + state.availablePluginLanguages
                    allLangs.forEach { lang ->
                        AuraPillButton(
                            label = lang?.uppercase(Locale.US) ?: "All Languages",
                            selected = selectedLanguage == lang,
                            accent = accent,
                            onAccent = onAccent,
                            onClick = { onSelectLanguage(lang) }
                        )
                    }
                }
                Text("Filter by Repository", color = style.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AuraPillButton(
                        label = "All Repos",
                        selected = state.actions.selectedPluginRepoId == null,
                        accent = accent,
                        onAccent = onAccent,
                        onClick = { onSelectRepoFilter(null) }
                    )
                    state.pluginRepos.forEach { repo ->
                        AuraPillButton(
                            label = repo.name,
                            selected = state.actions.selectedPluginRepoId == repo.id,
                            accent = accent,
                            onAccent = onAccent,
                            onClick = { onSelectRepoFilter(repo.id) }
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

// ============================================================================
// SHARED AURA GLASS PLUGIN INFORMATION SCREEN (MATCHING VIDEO LAYOUT)
// ============================================================================

@Immutable
internal data class AuraPluginInfoModel(
    val name: String,
    val ecosystem: String,
    val version: String,
    val tags: List<String>,
    val language: String,
    val description: String,
    val repoName: String,
    val sourceUrl: String?,
    val iconUrl: String?,
    val authors: List<String> = emptyList(),
    val isReaderSource: Boolean = false,
    val isAudioSource: Boolean = false
)

internal fun PluginMetadata.toAuraPluginInfo(repoName: String): AuraPluginInfoModel = AuraPluginInfoModel(
    name = displayName,
    ecosystem = repoType.ecosystemAppName,
    version = version.toString(),
    tags = tvTypes.ifEmpty { listOf("Movies", "Series") },
    language = language.uppercase(Locale.US).ifBlank { "EN" },
    description = description,
    repoName = repoName.ifBlank { repoType.ecosystemAppName },
    sourceUrl = repositoryUrl,
    iconUrl = iconUrl,
    authors = authors,
    isReaderSource = repoType == RepoType.LEGADO,
    isAudioSource = isEchoMusicPlugin
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AuraPluginInfoOverlay(
    info: AuraPluginInfoModel,
    isBusy: Boolean,
    isInstalled: Boolean,
    hasUpdate: Boolean = false,
    isConfigurable: Boolean = false,
    onDismiss: () -> Unit,
    onPrimaryAction: () -> Unit,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
    onTest: (() -> Unit)? = null,
    testStatusText: String? = null,
    testPassed: Boolean? = null,
    onConfigure: (() -> Unit)? = null
) {
    val style = rememberAuraResolvedStyle()
    val accent = style.accent
    val onAccent = style.onAccent
    val blur = style.blurSettings
    val context = LocalContext.current

    BackHandler(enabled = true, onBack = onDismiss)

    val placementTitle = when {
        info.isReaderSource -> "A source on Reader"
        info.isAudioSource -> "A source in Music"
        else -> "A source on Home"
    }
    val placementTag = when {
        info.isReaderSource -> "On Reader"
        info.isAudioSource -> "In Music"
        else -> "On Home"
    }
    val placementDescription = when {
        info.isReaderSource -> "Pick it in Reader to browse its chapters, search titles, and read them directly inside Kestrel."
        info.isAudioSource -> "Pick it in Music to browse tracks, search albums, and stream inside Kestrel."
        else -> "Pick it on Home to browse its own rows, search across it, and play its titles directly inside Kestrel."
    }
    val kindsText = info.tags.joinToString(", ").ifBlank {
        if (info.isReaderSource) "Manga, Novels" else "Drama, Series, Movie"
    }

    val colors = KestrelTheme.colors
    Box(modifier = Modifier.fillMaxSize().background(colors.canvas)) {
        if (!colors.isLightTheme) {
            AnisuAmbientCirclesBackground(settings = style.settings)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 92.dp, start = 16.dp, end = 16.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            flingBehavior = rememberKestrelFling()
        ) {
            // Hero Header: Icon + Name + Ecosystem • Version + Chips + Home/Ecosystem line
            item(key = "info_hero") {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(accent.copy(alpha = 0.14f))
                                .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(18.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            val req = rememberKestrelImageRequest(info.iconUrl, emptyMap(), 136, 136)
                            if (req != null) {
                                AsyncImage(
                                    model = req,
                                    contentDescription = info.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    imageVector = if (info.isReaderSource) Icons.Outlined.AutoStories else Icons.Outlined.Extension,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = info.name,
                                color = style.textPrimary,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 28.sp
                            )
                            Text(
                                text = "${info.ecosystem} • Version ${info.version}",
                                color = style.textSecondary,
                                fontSize = 13.5.sp
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                info.tags.take(4).forEach { tag ->
                                    AuraInfoTagChip(label = tag)
                                }
                                AuraInfoTagChip(label = info.language)
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(top = 2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (info.isReaderSource) Icons.Outlined.MenuBook else Icons.Outlined.Home,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = placementTag,
                                        color = style.textPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                                Text(
                                    text = info.ecosystem,
                                    color = style.textSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }

                    // Primary + Secondary Action Buttons Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val primaryLabel = when {
                            isBusy -> "Working..."
                            hasUpdate -> "Update"
                            isInstalled -> "Uninstall"
                            else -> "+ Install"
                        }
                        val primaryBg = when {
                            isInstalled && !hasUpdate -> Color(0xFFF43F5E).copy(alpha = 0.16f)
                            else -> accent
                        }
                        val primaryFg = when {
                            isInstalled && !hasUpdate -> Color(0xFFFCA5A5)
                            else -> onAccent
                        }
                        Box(
                            modifier = Modifier
                                .height(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(primaryBg)
                                .then(
                                    if (isInstalled && !hasUpdate) {
                                        Modifier.border(1.dp, Color(0xFFF43F5E).copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable(enabled = !isBusy, onClick = onPrimaryAction)
                                .padding(horizontal = 20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (isBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = primaryFg
                                    )
                                } else {
                                    Icon(
                                        imageVector = when {
                                            hasUpdate -> Icons.Outlined.SystemUpdate
                                            isInstalled -> Icons.Outlined.DeleteOutline
                                            else -> Icons.Outlined.Download
                                        },
                                        contentDescription = null,
                                        tint = primaryFg,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                Text(
                                    text = primaryLabel,
                                    color = primaryFg,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        if (onSecondaryAction != null && !secondaryActionLabel.isNullOrBlank()) {
                            AuraSecondaryActionPill(
                                label = secondaryActionLabel,
                                blurSettings = blur,
                                onClick = onSecondaryAction
                            )
                        } else if (isConfigurable && isInstalled && onConfigure != null) {
                            AuraSecondaryActionPill(
                                label = "Configure",
                                blurSettings = blur,
                                onClick = onConfigure
                            )
                        } else if (onTest != null) {
                            AuraSecondaryActionPill(
                                label = "Test Source",
                                blurSettings = blur,
                                onClick = onTest
                            )
                        } else if (!info.sourceUrl.isNullOrBlank()) {
                            AuraSecondaryActionPill(
                                label = "Copy Link",
                                blurSettings = blur,
                                onClick = {
                                    copyToClipboard(context, info.name, info.sourceUrl)
                                    Toast.makeText(context, "Source link copied", Toast.LENGTH_SHORT).show()
                                }
                            )
                        }
                    }

                    if (!testStatusText.isNullOrBlank()) {
                        AnisuFrostedCard(blurSettings = blur, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = testStatusText,
                                color = if (testPassed == true) Color(0xFF4ADE80) else Color(0xFFFCA5A5),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }
            }

            // Highlighted Callout Card ("A source on Home" / "A source on Reader")
            item(key = "info_callout") {
                AnisuFrostedCard(
                    blurSettings = blur,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        AuraCircleIconBadge(
                            icon = if (info.isReaderSource) Icons.Outlined.AutoStories else Icons.Outlined.Home,
                            accent = accent,
                            size = 42.dp
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = placementTitle,
                                color = style.textPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = placementDescription,
                                color = style.textSecondary,
                                fontSize = 13.sp,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }
            }

            // WHAT IT'S FOR
            item(key = "info_what_for") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AuraSectionLabel("WHAT IT'S FOR")
                    AnisuFrostedCard(blurSettings = blur, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = info.description.ifBlank {
                                "${info.name} is a ${info.ecosystem} plugin from ${info.repoName} providing $kindsText in ${info.language}. Browse curated catalogs, search titles, and stream or read directly inside Kestrel."
                            },
                            color = style.textPrimary,
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }

            // HOW IT WORKS (1 - 2 - 3)
            item(key = "info_how_it_works") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AuraSectionLabel("HOW IT WORKS")
                    AnisuFrostedCard(blurSettings = blur, modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            val step1 = if (info.isReaderSource) {
                                "Pick it as a source in Reader, or let global Search query it automatically."
                            } else {
                                "Pick it as the source on Home, or let Search query it automatically."
                            }
                            val step2 = "Its curated rows appear on discovery screens, and Search indexes its catalog."
                            val step3 = if (info.isReaderSource) {
                                "Tap Read: Kestrel loads pages or chapters right inside the native reader."
                            } else {
                                "Press Play: Kestrel resolves the links and plays them in the native player."
                            }
                            listOf(step1, step2, step3).forEachIndexed { idx, stepText ->
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(accent.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${idx + 1}",
                                            color = accent,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = stepText,
                                        color = style.textPrimary,
                                        fontSize = 13.5.sp,
                                        lineHeight = 19.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // WHAT YOU GET (3 Capability Cards)
            item(key = "info_what_you_get") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AuraSectionLabel("WHAT YOU GET")
                    AuraPluginCapabilityCard(
                        icon = if (info.isReaderSource) Icons.Outlined.AutoStories else Icons.Outlined.Category,
                        title = "Kinds",
                        subtitle = kindsText,
                        accent = accent,
                        blurSettings = blur
                    )
                    AuraPluginCapabilityCard(
                        icon = Icons.Outlined.Search,
                        title = "Search",
                        subtitle = "Find titles by name",
                        accent = accent,
                        blurSettings = blur
                    )
                    AuraPluginCapabilityCard(
                        icon = if (info.isReaderSource) Icons.Outlined.MenuBook else Icons.Outlined.PlayArrow,
                        title = if (info.isReaderSource) "Chapters" else "Streams",
                        subtitle = if (info.isReaderSource) "Reads inside Kestrel" else "Plays inside Kestrel",
                        accent = accent,
                        blurSettings = blur
                    )
                }
            }

            // GOOD TO KNOW (Metadata Table)
            item(key = "info_good_to_know") {
                val rows = buildList {
                    add("From" to info.repoName)
                    add("Version" to info.version)
                    add("Ecosystem" to info.ecosystem)
                    add("Language" to info.language)
                    if (info.authors.isNotEmpty()) {
                        add("Author" to info.authors.joinToString(", "))
                    }
                    add("Runs on" to "Android Phone, Tablet & Android TV")
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AuraSectionLabel("GOOD TO KNOW")
                    AnisuFrostedCard(blurSettings = blur, modifier = Modifier.fillMaxWidth()) {
                        Column {
                            rows.forEachIndexed { idx, (label, value) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = label,
                                        color = style.textSecondary,
                                        fontSize = 13.5.sp
                                    )
                                    Spacer(Modifier.width(16.dp))
                                    Text(
                                        text = value,
                                        color = style.textPrimary,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (idx < rows.lastIndex) {
                                    HorizontalDivider(color = style.divider)
                                }
                            }
                        }
                    }
                }
            }
        }

        AnisuFrostedTopBar(
            title = info.name,
            onBack = onDismiss,
            blurSettings = blur
        )
    }
}

@Composable
private fun AuraPluginCapabilityCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    blurSettings: FrostedBlurSettings
) {
    AnisuFrostedCard(blurSettings = blurSettings, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            AuraCircleIconBadge(icon = icon, accent = accent, size = 38.dp)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    color = KestrelTheme.colors.textPrimary,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    color = KestrelTheme.colors.textSecondary,
                    fontSize = 13.sp
                )
            }
        }
    }
}

@Composable
private fun AuraSecondaryActionPill(
    label: String,
    blurSettings: FrostedBlurSettings,
    onClick: () -> Unit
) {
    AnisuFrostedCard(
        blurSettings = blurSettings,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .height(44.dp)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .padding(horizontal = 18.dp)
                .height(44.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = KestrelTheme.colors.textPrimary,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun AuraInfoTagChip(label: String) {
    val colors = KestrelTheme.colors
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(colors.surfaceHigh)
            .border(0.75.dp, colors.borderSubtle, RoundedCornerShape(8.dp))
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            color = colors.textPrimary,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

// ============================================================================
// SHARED AURA GLASS REPO UI COMPONENTS
// ============================================================================

@Composable
private fun ProviderPluginCard(
    plugin: PluginMetadata,
    repoName: String,
    isBusy: Boolean,
    isConfigurable: Boolean,
    showEnableToggle: Boolean,
    onOpenInfo: () -> Unit,
    onInstallOrUpdate: () -> Unit,
    onUninstall: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onTest: (() -> Unit)? = null
) {
    val style = rememberAuraResolvedStyle()
    val accent = style.accent
    val isInstalled = plugin.installState == PluginInstallState.INSTALLED
    val hasUpdate = plugin.installState == PluginInstallState.UPDATE_AVAILABLE
    var showUninstallConfirm by remember { mutableStateOf(false) }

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
            RepoAvatarBadge(name = plugin.displayName, iconUrl = plugin.iconUrl, tint = accent)

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = plugin.displayName,
                        color = style.textPrimary,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isInstalled || hasUpdate) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    if (hasUpdate) Color(0xFFFBBF24).copy(alpha = 0.18f)
                                    else accent.copy(alpha = 0.16f)
                                )
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (hasUpdate) "Update" else "Installed",
                                color = if (hasUpdate) Color(0xFFFBBF24) else accent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                val meta = buildList {
                    add(plugin.language.uppercase(Locale.US).ifBlank { "EN" })
                    if (plugin.tvTypes.isNotEmpty()) add(plugin.tvTypes.take(2).joinToString(" · "))
                    add("v${plugin.version}")
                    if (repoName.isNotBlank()) add(repoName)
                }.joinToString(" • ")
                Text(
                    text = meta,
                    color = style.textSecondary,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (plugin.description.isNotBlank()) {
                    Text(
                        text = plugin.description,
                        color = style.textMuted,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (isConfigurable && (isInstalled || hasUpdate)) {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Outlined.Settings, "Plugin settings", tint = style.textSecondary, modifier = Modifier.size(18.dp))
                    }
                }
                if (onTest != null && (isInstalled || hasUpdate)) {
                    IconButton(onClick = onTest) {
                        Icon(Icons.Outlined.PlayArrow, "Test provider", tint = accent, modifier = Modifier.size(18.dp))
                    }
                }
                if (showEnableToggle && (isInstalled || hasUpdate)) {
                    AuraToggleSwitch(
                        checked = plugin.isEnabled,
                        onCheckedChange = onToggleEnabled,
                        accent = accent
                    )
                    Spacer(Modifier.width(4.dp))
                }
                when {
                    isBusy -> {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .padding(8.dp)
                                .size(18.dp),
                            strokeWidth = 2.dp,
                            color = accent
                        )
                    }
                    isInstalled -> {
                        IconButton(onClick = { showUninstallConfirm = true }) {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                "Uninstall",
                                tint = Color(0xFFFB7185),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    else -> {
                        IconButton(onClick = onInstallOrUpdate) {
                            Icon(
                                imageVector = if (hasUpdate) Icons.Outlined.SystemUpdate else Icons.Outlined.Download,
                                contentDescription = if (hasUpdate) "Update" else "Install",
                                tint = accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showUninstallConfirm) {
        KestrelDeleteConfirmDialog(
            title = "Delete plugin?",
            message = "Are you sure you want to delete ${plugin.displayName}?",
            onConfirm = {
                showUninstallConfirm = false
                onUninstall()
            },
            onDismiss = { showUninstallConfirm = false }
        )
    }
}

@Composable
internal fun RepoAvatarBadge(
    name: String,
    iconUrl: String?,
    tint: Color,
    size: Dp = 42.dp
) {
    val initial = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "K"
    val normalized = remember(iconUrl) { KestrelImageLoading.normalizeImageUrl(iconUrl) }
    val fallback: @Composable () -> Unit = {
        Text(
            text = initial,
            color = tint,
            fontSize = 16.sp,
            fontWeight = FontWeight.Black
        )
    }
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(13.dp))
            .background(tint.copy(alpha = 0.14f))
            .border(1.dp, tint.copy(alpha = 0.30f), RoundedCornerShape(13.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (normalized != null) {
            SubcomposeAsyncImage(
                model = normalized,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                loading = { fallback() },
                error = { fallback() },
                success = { SubcomposeAsyncImageContent() }
            )
        } else {
            fallback()
        }
    }
}

@Composable
internal fun AuraCircleIconBadge(
    icon: ImageVector,
    accent: Color,
    size: Dp = 40.dp
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(accent.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(size * 0.5f)
        )
    }
}

@Composable
internal fun AuraTopBarOrbButton(
    icon: ImageVector,
    contentDescription: String,
    highlighted: Boolean = false,
    accentTint: Color = Color.White,
    onAccent: Color = Color.Black,
    onClick: () -> Unit
) {
    val colors = KestrelTheme.colors
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(if (highlighted) accentTint else colors.surfaceHigh)
            .border(
                width = 0.85.dp,
                color = if (highlighted) accentTint else colors.borderSubtle,
                shape = CircleShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (highlighted) onAccent else colors.textPrimary,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
internal fun AuraPillButton(
    label: String,
    selected: Boolean,
    accent: Color,
    onAccent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KestrelTheme.colors
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) accent else colors.surfaceHigh)
            .border(
                1.dp,
                if (selected) accent else colors.borderSubtle,
                RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) onAccent else colors.textSecondary,
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
internal fun AuraSectionLabel(text: String) {
    Text(
        text = text,
        color = KestrelTheme.colors.textMuted,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.9.sp,
        modifier = Modifier.padding(start = 6.dp, bottom = 6.dp)
    )
}

@Composable
private fun RepoBannerCard(
    message: String,
    isError: Boolean,
    blurSettings: FrostedBlurSettings,
    accent: Color,
    onDismiss: () -> Unit
) {
    val tone = if (isError) Color(0xFFFB7185) else accent
    AnisuFrostedCard(
        blurSettings = blurSettings,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, tone.copy(alpha = 0.5f), RoundedCornerShape(22.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = if (isError) Icons.Outlined.ErrorOutline else Icons.Outlined.CheckCircle,
                contentDescription = null,
                tint = tone,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = message,
                color = if (isError) Color(0xFFDC2626) else KestrelTheme.colors.textPrimary,
                fontSize = 13.sp,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDismiss, modifier = Modifier.size(26.dp)) {
                Icon(Icons.Outlined.Close, "Dismiss", tint = KestrelTheme.colors.textSecondary, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun AddRepositoryModal(
    input: String,
    isAdding: Boolean,
    ecosystemHint: String?,
    onInputChanged: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val style = rememberAuraResolvedStyle()
    val accent = style.accent
    val onAccent = style.onAccent
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = KestrelTheme.colors.surfaceLow,
        title = {
            Text(
                text = if (ecosystemHint != null) "Add $ecosystemHint Repository" else "Add Stream Repository",
                color = style.textPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Paste a repository JSON URL, manifest URL, or supported shortcode. Kestrel automatically detects its source ecosystem.",
                    color = style.textSecondary,
                    fontSize = 12.5.sp
                )
                OutlinedTextField(
                    value = input,
                    onValueChange = onInputChanged,
                    label = { Text("Repository URL or Shortcode") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = auraTextFieldColors(accent)
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = style.textSecondary)
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = input.isNotBlank() && !isAdding,
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent),
                shape = RoundedCornerShape(12.dp)
            ) {
                if (isAdding) {
                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = onAccent)
                    Spacer(Modifier.width(6.dp))
                }
                Text("Add Repo", fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
internal fun auraTextFieldColors(accent: Color) = OutlinedTextFieldDefaults.colors(
    focusedTextColor = KestrelTheme.colors.textPrimary,
    unfocusedTextColor = KestrelTheme.colors.textPrimary,
    focusedBorderColor = accent,
    unfocusedBorderColor = KestrelTheme.colors.borderSubtle,
    focusedContainerColor = KestrelTheme.colors.surfaceHigh,
    unfocusedContainerColor = KestrelTheme.colors.surface,
    focusedLabelColor = accent,
    unfocusedLabelColor = KestrelTheme.colors.textSecondary,
    cursorColor = accent
)
