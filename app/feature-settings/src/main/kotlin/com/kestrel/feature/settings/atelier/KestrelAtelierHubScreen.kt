// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.settings.atelier

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kestrel.core.designsystem.AnisuFrostedTopBar
import com.kestrel.core.designsystem.AtelierBackdropLayer
import com.kestrel.core.designsystem.WithoutPlatformOverscroll
import com.kestrel.core.designsystem.rememberAtelierAccentColor
import com.kestrel.core.download.HighSpeedDownloadManager
import com.kestrel.core.preferences.KestrelAtelierStore
import com.kestrel.core.preferences.KestrelSystemDeckStore
import com.kestrel.domain.model.AnisuUiRedesignSettings
import com.kestrel.domain.model.CatalogRow

enum class KestrelAtelierRoute {
    HUB,
    CHROMA_SKY,
    DOCK_FORGE,
    POSTER_FRAME_TUNER,
    DETAIL_STAGE_DESIGNER,
    PLAYBACK_HUD_STUDIO,
    NET_TUNNEL_PRIVACY,
    PARALLEL_VAULT,
    KIZAKU_CIRCLE,
    VAULT_SNAPSHOT_SYNC
}

/**
 * Dedicated Settings Folder: "Kizaku Craft & Engine"
 * Houses all 9 100%-workable customization & engine suites styled natively in Aura Glass.
 */
@Composable
fun KestrelAtelierHubScreen(
    settings: AnisuUiRedesignSettings,
    catalogRows: List<CatalogRow> = emptyList(),
    activeProviderName: String = "Active Provider",
    downloadManager: HighSpeedDownloadManager? = null,
    profileDisplayName: String = "Kestrel Pilot",
    profileAvatarUrl: String? = null,
    animeCount: Int = 0,
    mangaCount: Int = 0,
    novelCount: Int = 0,
    initialRoute: KestrelAtelierRoute = KestrelAtelierRoute.HUB,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        KestrelAtelierStore.initialize(context)
        KestrelSystemDeckStore.initialize(context)
    }

    var routeName by rememberSaveable(initialRoute) { mutableStateOf(initialRoute.name) }
    val activeRoute = remember(routeName) {
        runCatching { KestrelAtelierRoute.valueOf(routeName) }.getOrDefault(KestrelAtelierRoute.HUB)
    }

    fun navigateUp() {
        if (activeRoute == KestrelAtelierRoute.HUB) {
            onBack()
        } else {
            routeName = KestrelAtelierRoute.HUB.name
        }
    }

    BackHandler(enabled = true) {
        navigateUp()
    }

    val providerItems = remember(catalogRows) {
        catalogRows.flatMap { it.items }
            .filter { !it.posterUrl.isNullOrBlank() || !it.backdropUrl.isNullOrBlank() }
            .distinctBy { it.id }
            .take(12)
    }

    Box(modifier = modifier.fillMaxSize()) {
        AtelierBackdropLayer(settings = settings)

        AnimatedContent(
            targetState = activeRoute,
            transitionSpec = {
                (fadeIn() + slideInHorizontally { it / 12 }) togetherWith
                    (fadeOut() + slideOutHorizontally { -it / 14 })
            },
            label = "kizaku_craft_route"
        ) { target ->
            when (target) {
                KestrelAtelierRoute.HUB -> CraftHubRoot(
                    settings = settings,
                    activeProviderName = activeProviderName,
                    onOpenRoute = { routeName = it.name },
                    onBack = onBack
                )

                KestrelAtelierRoute.CHROMA_SKY -> ChromaBackdropAtelierPage(
                    settings = settings,
                    onBack = ::navigateUp
                )

                KestrelAtelierRoute.DOCK_FORGE -> CanvasDockWorkbenchPage(
                    settings = settings,
                    onOpenPosterShowcase = { routeName = KestrelAtelierRoute.POSTER_FRAME_TUNER.name },
                    onOpenTitleStage = { routeName = KestrelAtelierRoute.DETAIL_STAGE_DESIGNER.name },
                    onBack = ::navigateUp
                )

                KestrelAtelierRoute.POSTER_FRAME_TUNER -> PosterShowcaseTunerPage(
                    settings = settings,
                    catalogRows = catalogRows,
                    activeProviderName = activeProviderName,
                    onBack = ::navigateUp
                )

                KestrelAtelierRoute.DETAIL_STAGE_DESIGNER -> TitleStageStudioPage(
                    settings = settings,
                    providerMedia = providerItems,
                    activeProviderName = activeProviderName,
                    onBack = ::navigateUp
                )

                KestrelAtelierRoute.PLAYBACK_HUD_STUDIO -> CinemaDeckAtelierPage(
                    settings = settings,
                    onBack = ::navigateUp
                )

                KestrelAtelierRoute.NET_TUNNEL_PRIVACY -> RelayGatewayAtelierPage(
                    settings = settings,
                    onBack = ::navigateUp
                )

                KestrelAtelierRoute.PARALLEL_VAULT -> TransferVaultAtelierPage(
                    settings = settings,
                    downloadManager = downloadManager,
                    onBack = ::navigateUp
                )

                KestrelAtelierRoute.KIZAKU_CIRCLE -> GuildHallAtelierPage(
                    settings = settings,
                    catalogRows = catalogRows,
                    profileDisplayName = profileDisplayName,
                    profileAvatarUrl = profileAvatarUrl,
                    onBack = ::navigateUp
                )

                KestrelAtelierRoute.VAULT_SNAPSHOT_SYNC -> SnapshotArchiveAtelierPage(
                    settings = settings,
                    animeCount = animeCount,
                    mangaCount = mangaCount,
                    novelCount = novelCount,
                    onBack = ::navigateUp
                )
            }
        }
    }
}

@Composable
private fun CraftHubRoot(
    settings: AnisuUiRedesignSettings,
    activeProviderName: String,
    onOpenRoute: (KestrelAtelierRoute) -> Unit,
    onBack: () -> Unit
) {
    val atelier by KestrelAtelierStore.state.collectAsStateWithLifecycle()
    val deck by KestrelSystemDeckStore.state.collectAsStateWithLifecycle()
    val accent = rememberAtelierAccentColor(settings)

    val optionalTabCount = atelier.canvasDock.visibleTabs.count { it.isOptionalExtra }
    val proxyStatus = if (deck.netShield.isTunnelActive()) {
        "${deck.netShield.tunnelProtocol.label} Active"
    } else if (deck.netShield.encryptedDnsEnabled) {
        "DoH Shield"
    } else {
        "Direct"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        AnisuFrostedTopBar(
            title = "Kizaku Craft & Engine",
            subtitle = "Atmosphere, Dock Tabs, Live Detail Studio, HUD, Proxy & Vault",
            onBack = onBack,
            blurSettings = settings.frostedBlur
        )

        WithoutPlatformOverscroll {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        accent.copy(alpha = 0.22f),
                                        Color(0xFF16191F).copy(alpha = 0.84f)
                                    )
                                )
                            )
                            .border(1.dp, accent.copy(alpha = 0.34f), RoundedCornerShape(22.dp))
                            .padding(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(accent.copy(alpha = 0.20f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, null, tint = accent, modifier = Modifier.size(24.dp))
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Live Aura Customization Engine",
                                    color = Color.White,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = "Live previews synced with $activeProviderName · ${atelier.canvasDock.visibleTabs.size} dock tabs active",
                                    color = Color.White.copy(alpha = 0.68f),
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }

                item { AtelierSectionHeader("Atmosphere & Interface Forge") }

                item {
                    AtelierCardGroup {
                        AtelierNavigationRow(
                            icon = Icons.Rounded.Palette,
                            title = "Chroma & Sky Studio",
                            subtitle = "Sky backdrop, gallery wallpaper, OLED, bloom, film grain & launch emblem motion",
                            accent = accent,
                            badgeText = if (atelier.chroma.useBundledSkyBackdrop) "Sky" else atelier.chroma.themePolarity.displayLabel,
                            onClick = { onOpenRoute(KestrelAtelierRoute.CHROMA_SKY) }
                        )
                        AtelierRowDivider()
                        AtelierNavigationRow(
                            icon = Icons.Rounded.DashboardCustomize,
                            title = "Dock & Interface Forge",
                            subtitle = "Add Extensions, IPTV & Music nav tabs, icon shapes, capsule dock & fullscreen",
                            accent = accent,
                            badgeText = if (optionalTabCount > 0) "+$optionalTabCount Tabs" else "5 Tabs",
                            onClick = { onOpenRoute(KestrelAtelierRoute.DOCK_FORGE) }
                        )
                        AtelierRowDivider()
                        AtelierNavigationRow(
                            icon = Icons.Rounded.Style,
                            title = "Poster Frame Tuner",
                            subtitle = "Live $activeProviderName poster cards, 5 presets, aspect ratio, 16:9 & title lines",
                            accent = accent,
                            badgeText = atelier.posterShowcase.cardPreset.displayLabel,
                            onClick = { onOpenRoute(KestrelAtelierRoute.POSTER_FRAME_TUNER) }
                        )
                        AtelierRowDivider()
                        AtelierNavigationRow(
                            icon = Icons.Rounded.Layers,
                            title = "Detail Stage Designer",
                            subtitle = "Live provider title studio: drag layout, tab order, icon size & shape, backdrop blur",
                            accent = accent,
                            badgeText = if (atelier.titleStage.customStageActive) "Custom" else "${atelier.titleStage.blurAmountPx}px",
                            onClick = { onOpenRoute(KestrelAtelierRoute.DETAIL_STAGE_DESIGNER) }
                        )
                    }
                }

                item { AtelierSectionHeader("Playback, Network & Parallel Vault") }

                item {
                    AtelierCardGroup {
                        AtelierNavigationRow(
                            icon = Icons.Rounded.SlowMotionVideo,
                            title = "Playback HUD Studio",
                            subtitle = "HUD themes, JSON skins, touch zones, swipe indicators, auto-skip & button layout",
                            accent = accent,
                            badgeText = atelier.cinemaDeck.hudPreset.displayLabel,
                            onClick = { onOpenRoute(KestrelAtelierRoute.PLAYBACK_HUD_STUDIO) }
                        )
                        AtelierRowDivider()
                        AtelierNavigationRow(
                            icon = Icons.Rounded.Security,
                            title = "NetTunnel & Privacy",
                            subtitle = "User-Agent, TLS verification, encrypted DNS resolver, HTTP/SOCKS5 proxy & cookies",
                            accent = accent,
                            badgeText = proxyStatus,
                            onClick = { onOpenRoute(KestrelAtelierRoute.NET_TUNNEL_PRIVACY) }
                        )
                        AtelierRowDivider()
                        AtelierNavigationRow(
                            icon = Icons.Rounded.CloudDownload,
                            title = "Parallel Vault Engine",
                            subtitle = "Custom SAF folder, concurrency cap, HLS lanes, file chunks & artwork alerts",
                            accent = accent,
                            badgeText = "${deck.transferVault.parallelQueueCap}x · ${deck.transferVault.hlsStreamLanes} HLS",
                            onClick = { onOpenRoute(KestrelAtelierRoute.PARALLEL_VAULT) }
                        )
                    }
                }

                item { AtelierSectionHeader("Circle, Badges & Cloud Snapshots") }

                item {
                    AtelierCardGroup {
                        val badgeCount = atelier.guildProfile.equippedBadgeIds.size +
                            if (atelier.guildProfile.userRole.isNotBlank()) 1 else 0
                        AtelierNavigationRow(
                            icon = Icons.Rounded.Groups,
                            title = "Kizaku Circle & Badges",
                            subtitle = "User sigil badges, linked tracker chips, Community Recommendations, standings & discussion options",
                            accent = accent,
                            badgeText = "$badgeCount Badges",
                            onClick = { onOpenRoute(KestrelAtelierRoute.KIZAKU_CIRCLE) }
                        )
                        AtelierRowDivider()
                        AtelierNavigationRow(
                            icon = Icons.Rounded.Backup,
                            title = "Vault Snapshot Sync",
                            subtitle = "Selective .kestrel exports, multi-format restore & private GitHub Gist sync",
                            accent = accent,
                            badgeText = if (atelier.archiveSync.githubUserLogin.isNotBlank()) "Gist" else "Local",
                            onClick = { onOpenRoute(KestrelAtelierRoute.VAULT_SNAPSHOT_SYNC) }
                        )
                    }
                }
            }
        }
    }
}
