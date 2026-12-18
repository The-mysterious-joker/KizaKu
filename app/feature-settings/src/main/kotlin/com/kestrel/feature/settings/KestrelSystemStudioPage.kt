// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.settings

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.os.Build
import android.view.Display
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Animation
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BlurOn
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.ColorLens
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.Grain
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.ViewCarousel
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.kestrel.core.designsystem.KestrelTheme
import com.kestrel.core.designsystem.kestrelNavClearance
import com.kestrel.core.designsystem.kestrelSettingsGlass
import com.kestrel.core.designsystem.parseAccentHex
import com.kestrel.core.designsystem.rememberKestrelFling
import com.kestrel.core.network.KestrelCookieJar
import com.kestrel.core.network.KestrelNetShieldRuntime
import com.kestrel.core.preferences.BrowserAgentProfile
import com.kestrel.core.preferences.CardFrameRatio
import com.kestrel.core.preferences.ChromaHarmonyStyle
import com.kestrel.core.preferences.ChromaSurfaceConfig
import com.kestrel.core.preferences.DetailArtSource
import com.kestrel.core.preferences.DetailFrostCoverage
import com.kestrel.core.preferences.DetailFrostEngine
import com.kestrel.core.preferences.DetailFrostTint
import com.kestrel.core.preferences.DetailRenderPipeline
import com.kestrel.core.preferences.DockArchitecture
import com.kestrel.core.preferences.DockChromeStyle
import com.kestrel.core.preferences.DockTabItemConfig
import com.kestrel.core.preferences.DohUpstreamProvider
import com.kestrel.core.preferences.EmblemMotionStyle
import com.kestrel.core.preferences.GrainDensity
import com.kestrel.core.preferences.InterfaceCraftConfig
import com.kestrel.core.preferences.KestrelSystemDeckConfig
import com.kestrel.core.preferences.KestrelSystemDeckStore
import com.kestrel.core.preferences.LeadingGlyphFrame
import com.kestrel.core.preferences.LuminanceMode
import com.kestrel.core.preferences.NetShieldConfig
import com.kestrel.core.preferences.PosterCardPreset
import com.kestrel.core.preferences.PreferenceRowStyle
import com.kestrel.core.preferences.ResumeShelfStyle
import com.kestrel.core.preferences.SpotlightBannerStyle
import com.kestrel.core.preferences.TelemetryDeckConfig
import com.kestrel.core.preferences.TransferVaultConfig
import com.kestrel.core.preferences.TunnelProtocol
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

enum class SystemStudioDeck(
    val title: String,
    val subtitle: String,
    val icon: ImageVector
) {
    HUB("System & Surface Studio", "Performance, network, downloads, chroma & layout", Icons.Outlined.Tune),
    TELEMETRY("Telemetry & Display Deck", "Frame counter, panel cadence & resolution modes", Icons.Outlined.Speed),
    NETSHIELD("NetShield & Tunnel Proxy", "Browser agent, TLS guard, encrypted DNS & proxy", Icons.Outlined.Security),
    TRANSFER_VAULT("Transfer Vault Engine", "Save vault, parallel queue, HLS lanes & alerts", Icons.Outlined.CloudDownload),
    CHROMA_SURFACE("Chroma Surface & Emblem", "Palette engine, bloom, grain, glass backdrop & intro", Icons.Outlined.Palette),
    INTERFACE_CRAFT("Interface Craft Studio", "Components, card forge, detail frost & dock layout", Icons.Outlined.GridView)
}

private enum class InterfaceCraftSubPage(val label: String) {
    ROOT("Interface Craft"),
    COMPONENT_GALLERY("Component Gallery"),
    POSTER_CARD_FORGE("Poster Card Forge"),
    DETAIL_STAGE("Detail Stage Studio")
}

private val BESPOKE_ACCENT_SWATCHES = listOf(
    "#22C55E" to "Emerald",
    "#EF4444" to "Crimson",
    "#EC4899" to "Blossom",
    "#A855F7" to "Amethyst",
    "#38BDF8" to "Glacier",
    "#F59E0B" to "Solar",
    "#14B8A6" to "Lagoon",
    "#6366F1" to "Indigo",
    "#FB7185" to "Coral",
    "#FFFFFF" to "Pure Frost"
)

@Composable
fun KestrelSystemStudioPage(
    onBack: () -> Unit,
    initialDeck: SystemStudioDeck = SystemStudioDeck.HUB
) {
    val context = LocalContext.current
    LaunchedEffect(context) {
        KestrelSystemDeckStore.initialize(context)
    }

    val config by KestrelSystemDeckStore.state.collectAsState()
    var activeDeck by remember { mutableStateOf(initialDeck) }
    var craftSubPage by remember { mutableStateOf(InterfaceCraftSubPage.ROOT) }

    val handleBack: () -> Unit = {
        when {
            activeDeck == SystemStudioDeck.INTERFACE_CRAFT && craftSubPage != InterfaceCraftSubPage.ROOT -> {
                craftSubPage = InterfaceCraftSubPage.ROOT
            }
            activeDeck != SystemStudioDeck.HUB && initialDeck == SystemStudioDeck.HUB -> {
                activeDeck = SystemStudioDeck.HUB
            }
            else -> onBack()
        }
    }

    AnimatedContent(
        targetState = activeDeck to craftSubPage,
        label = "kestrel_system_studio_nav"
    ) { (deck, sub) ->
        when (deck) {
            SystemStudioDeck.HUB -> SystemStudioHubView(
                config = config,
                onBack = handleBack,
                onOpenDeck = { target ->
                    craftSubPage = InterfaceCraftSubPage.ROOT
                    activeDeck = target
                }
            )
            SystemStudioDeck.TELEMETRY -> TelemetryDisplayDeckView(
                config = config.telemetry,
                onBack = handleBack
            )
            SystemStudioDeck.NETSHIELD -> NetShieldDeckView(
                config = config.netShield,
                onBack = handleBack
            )
            SystemStudioDeck.TRANSFER_VAULT -> TransferVaultDeckView(
                config = config.transferVault,
                onBack = handleBack
            )
            SystemStudioDeck.CHROMA_SURFACE -> ChromaSurfaceDeckView(
                config = config.chroma,
                onBack = handleBack
            )
            SystemStudioDeck.INTERFACE_CRAFT -> when (sub) {
                InterfaceCraftSubPage.ROOT -> InterfaceCraftRootView(
                    config = config.interfaceCraft,
                    onBack = handleBack,
                    onOpenSub = { craftSubPage = it }
                )
                InterfaceCraftSubPage.COMPONENT_GALLERY -> ComponentGalleryView(
                    config = config.interfaceCraft,
                    onBack = handleBack
                )
                InterfaceCraftSubPage.POSTER_CARD_FORGE -> PosterCardForgeView(
                    config = config.interfaceCraft,
                    onBack = handleBack
                )
                InterfaceCraftSubPage.DETAIL_STAGE -> DetailStageStudioView(
                    config = config.interfaceCraft,
                    onBack = handleBack
                )
            }
        }
    }
}

// ============================================================================
// HUB PAGE
// ============================================================================

@Composable
private fun SystemStudioHubView(
    config: KestrelSystemDeckConfig,
    onBack: () -> Unit,
    onOpenDeck: (SystemStudioDeck) -> Unit
) {
    val colors = KestrelTheme.colors
    val liquid = KestrelTheme.liquidGlass
    val navClearance = kestrelNavClearance()
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = navClearance + 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        flingBehavior = rememberKestrelFling()
    ) {
        item {
            StudioPageHeader(
                title = "System & Surface Studio",
                subtitle = "Hardware cadence, NetShield, transfers, chroma & craft",
                onBack = onBack
            )
        }

        item {
            StudioDeckEntryCard(
                icon = SystemStudioDeck.TELEMETRY.icon,
                title = SystemStudioDeck.TELEMETRY.title,
                subtitle = buildString {
                    append(if (config.telemetry.liveFrameCounterEnabled) "Frame Counter ON" else "Frame Counter OFF")
                    append(" · ")
                    append(
                        if (config.telemetry.preferredCadenceHz > 0f) {
                            "${config.telemetry.preferredCadenceHz.roundToInt()} Hz"
                        } else {
                            "Adaptive Auto"
                        }
                    )
                },
                accentTint = Color(0xFF34D399),
                onClick = { onOpenDeck(SystemStudioDeck.TELEMETRY) }
            )
        }

        item {
            StudioDeckEntryCard(
                icon = SystemStudioDeck.NETSHIELD.icon,
                title = SystemStudioDeck.NETSHIELD.title,
                subtitle = buildString {
                    append(if (config.netShield.encryptedDnsEnabled) "DoH: ${config.netShield.dnsUpstream.label}" else "System DNS")
                    append(" · ")
                    append(
                        if (config.netShield.isTunnelActive()) {
                            "${config.netShield.tunnelProtocol.label} ${config.netShield.tunnelHost}:${config.netShield.tunnelPort}"
                        } else {
                            "Direct Route"
                        }
                    )
                },
                accentTint = Color(0xFF38BDF8),
                onClick = { onOpenDeck(SystemStudioDeck.NETSHIELD) }
            )
        }

        item {
            StudioDeckEntryCard(
                icon = SystemStudioDeck.TRANSFER_VAULT.icon,
                title = SystemStudioDeck.TRANSFER_VAULT.title,
                subtitle = "${config.transferVault.parallelQueueCap} active · ${config.transferVault.hlsStreamLanes} HLS lanes · ${config.transferVault.fileSplitStreams} splits",
                accentTint = Color(0xFFF59E0B),
                onClick = { onOpenDeck(SystemStudioDeck.TRANSFER_VAULT) }
            )
        }

        item {
            StudioDeckEntryCard(
                icon = SystemStudioDeck.CHROMA_SURFACE.icon,
                title = SystemStudioDeck.CHROMA_SURFACE.title,
                subtitle = "${config.chroma.luminanceMode.label} · ${config.chroma.emblemMotionStyle.label} · ${if (config.chroma.analogGrainEnabled) "Grain ON" else "Clean Surface"}",
                accentTint = Color(0xFFA855F7),
                onClick = { onOpenDeck(SystemStudioDeck.CHROMA_SURFACE) }
            )
        }

        item {
            StudioDeckEntryCard(
                icon = SystemStudioDeck.INTERFACE_CRAFT.icon,
                title = SystemStudioDeck.INTERFACE_CRAFT.title,
                subtitle = "${config.interfaceCraft.cardPreset.label} · ${config.interfaceCraft.dockArchitecture.label} · ${config.interfaceCraft.detailFrostEngine.label}",
                accentTint = Color(0xFFEC4899),
                onClick = { onOpenDeck(SystemStudioDeck.INTERFACE_CRAFT) }
            )
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .kestrelSettingsGlass(liquid, cornerRadius = 18.dp)
                    .clickable {
                        KestrelSystemDeckStore.resetAll()
                        KestrelNetShieldRuntime.syncFromStore()
                        Toast.makeText(context, "System & Surface Studio reset to defaults", Toast.LENGTH_SHORT).show()
                    }
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.RestartAlt,
                        contentDescription = null,
                        tint = colors.statusWarning,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Reset All Studio Decks",
                            color = colors.textPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Restore factory values for Display, NetShield, Transfers, Chroma & Craft",
                            color = colors.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

// ============================================================================
// 1. TELEMETRY & DISPLAY DECK
// ============================================================================

@Composable
private fun TelemetryDisplayDeckView(
    config: TelemetryDeckConfig,
    onBack: () -> Unit
) {
    val colors = KestrelTheme.colors
    val liquid = KestrelTheme.liquidGlass
    val navClearance = kestrelNavClearance()
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val displayMetrics = context.resources.displayMetrics
    val detectedModes = remember(activity) {
        val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            activity?.display
        } else {
            @Suppress("DEPRECATION")
            activity?.windowManager?.defaultDisplay
        }
        display?.supportedModes?.sortedByDescending { it.refreshRate } ?: emptyList()
    }
    val currentDisplayMode: Display.Mode? = remember(activity, config.panelCadenceModeId) {
        val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            activity?.display
        } else {
            @Suppress("DEPRECATION")
            activity?.windowManager?.defaultDisplay
        }
        display?.mode
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = navClearance + 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        flingBehavior = rememberKestrelFling()
    ) {
        item {
            StudioPageHeader(
                title = "Telemetry & Display Deck",
                subtitle = "Live frame pacing, screen geometry & hardware Hz modes",
                onBack = onBack
            )
        }

        item {
            StudioSectionLabel("LIVE FRAME TELEMETRY")
            StudioToggleRow(
                icon = Icons.Outlined.Speed,
                title = "Live Frame Counter",
                subtitle = "Show a draggable floating FPS meter powered by Choreographer",
                checked = config.liveFrameCounterEnabled,
                onCheckedChange = { enabled ->
                    KestrelSystemDeckStore.updateTelemetry { it.copy(liveFrameCounterEnabled = enabled) }
                }
            )
        }

        item {
            StudioSectionLabel("PANEL GEOMETRY & CADENCE")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .kestrelSettingsGlass(liquid, cornerRadius = 20.dp)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Panel Resolution",
                            color = colors.textPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Active surface dimensions & density",
                            color = colors.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                    StudioValueBadge(
                        text = "${displayMetrics.widthPixels} × ${displayMetrics.heightPixels} · ${displayMetrics.densityDpi}dpi"
                    )
                }

                HorizontalDivider(color = colors.borderSubtle.copy(alpha = 0.5f))

                Text(
                    text = "Panel Cadence Switcher",
                    color = colors.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Lock display output to a supported hardware refresh mode or leave on Adaptive Auto.",
                    color = colors.textSecondary,
                    fontSize = 12.sp
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StudioFilterChip(
                        label = "Adaptive Auto",
                        selected = config.panelCadenceModeId == 0,
                        onClick = {
                            KestrelSystemDeckStore.updateTelemetry {
                                it.copy(panelCadenceModeId = 0, preferredCadenceHz = 0f)
                            }
                        }
                    )
                    val uniqueRates = detectedModes.distinctBy { it.refreshRate.roundToInt() }
                    uniqueRates.forEach { mode ->
                        val hz = mode.refreshRate.roundToInt()
                        StudioFilterChip(
                            label = "$hz Hz",
                            selected = config.panelCadenceModeId == mode.modeId,
                            onClick = {
                                KestrelSystemDeckStore.updateTelemetry {
                                    it.copy(
                                        panelCadenceModeId = mode.modeId,
                                        preferredCadenceHz = mode.refreshRate
                                    )
                                }
                            }
                        )
                    }
                }
            }
        }

        item {
            StudioSectionLabel("HARDWARE DISPLAY MODES")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .kestrelSettingsGlass(liquid, cornerRadius = 20.dp)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Active Hardware Mode",
                        color = colors.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    val activeText = currentDisplayMode?.let {
                        "${it.physicalWidth}×${it.physicalHeight} @ ${it.refreshRate.roundToInt()}Hz"
                    } ?: "${displayMetrics.widthPixels}×${displayMetrics.heightPixels}"
                    StudioValueBadge(text = activeText)
                }

                Text(
                    text = "Detected Modes (${detectedModes.size})",
                    color = colors.textSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )

                detectedModes.forEach { mode ->
                    val isSelected = config.panelCadenceModeId == mode.modeId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isSelected) colors.accent.copy(alpha = 0.14f)
                                else colors.surface.copy(alpha = 0.55f)
                            )
                            .border(
                                width = 1.dp,
                                color = if (isSelected) colors.accent.copy(alpha = 0.5f) else colors.borderSubtle.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                KestrelSystemDeckStore.updateTelemetry {
                                    it.copy(
                                        panelCadenceModeId = mode.modeId,
                                        preferredCadenceHz = mode.refreshRate
                                    )
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Mode #${mode.modeId} · ${mode.physicalWidth} × ${mode.physicalHeight}",
                            color = colors.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "${String.format(java.util.Locale.US, "%.1f", mode.refreshRate)} Hz",
                            color = if (isSelected) colors.accent else colors.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

// ============================================================================
// 2. NETSHIELD & TUNNEL PROXY DECK
// ============================================================================

@Composable
private fun NetShieldDeckView(
    config: NetShieldConfig,
    onBack: () -> Unit
) {
    val colors = KestrelTheme.colors
    val liquid = KestrelTheme.liquidGlass
    val navClearance = kestrelNavClearance()
    val context = LocalContext.current
    var showProxyDialog by remember { mutableStateOf(false) }
    var customUaDraft by remember(config.customAgentString) { mutableStateOf(config.customAgentString) }
    var customDohDraft by remember(config.customDohEndpoint) { mutableStateOf(config.customDohEndpoint) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = navClearance + 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        flingBehavior = rememberKestrelFling()
    ) {
        item {
            StudioPageHeader(
                title = "NetShield & Tunnel Proxy",
                subtitle = "Live OkHttp identity, TLS verification, DoH resolver & routing",
                onBack = onBack
            )
        }

        // Browser Identity Profile
        item {
            StudioSectionLabel("BROWSER IDENTITY PROFILE")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .kestrelSettingsGlass(liquid, cornerRadius = 20.dp)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Outlined.Public, null, tint = colors.accent, modifier = Modifier.size(20.dp))
                    Column {
                        Text(
                            text = "Browser Identity Agent",
                            color = colors.textPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Applied across all OkHttp provider, catalog & metadata calls",
                            color = colors.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BrowserAgentProfile.entries.forEach { profile ->
                        StudioFilterChip(
                            label = profile.label,
                            selected = config.agentProfile == profile,
                            onClick = {
                                KestrelSystemDeckStore.updateNetShield { it.copy(agentProfile = profile) }
                                KestrelNetShieldRuntime.syncFromStore()
                            }
                        )
                    }
                }

                if (config.agentProfile == BrowserAgentProfile.CUSTOM) {
                    OutlinedTextField(
                        value = customUaDraft,
                        onValueChange = { customUaDraft = it },
                        label = { Text("Custom User-Agent Header") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = studioTextFieldColors()
                    )
                    Button(
                        onClick = {
                            KestrelSystemDeckStore.updateNetShield { it.copy(customAgentString = customUaDraft.trim()) }
                            KestrelNetShieldRuntime.syncFromStore()
                            Toast.makeText(context, "Custom Browser Identity applied", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Apply Custom Agent", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Strict TLS Guard
        item {
            StudioSectionLabel("TRANSPORT SECURITY")
            StudioToggleRow(
                icon = Icons.Outlined.Security,
                title = "Strict TLS Guard",
                subtitle = if (config.strictTlsGuard) {
                    "Standard certificate chain & hostname verification enforced"
                } else {
                    "Relaxed TLS active — allows self-signed or legacy host certificates"
                },
                checked = config.strictTlsGuard,
                onCheckedChange = { enabled ->
                    KestrelSystemDeckStore.updateNetShield { it.copy(strictTlsGuard = enabled) }
                    KestrelNetShieldRuntime.syncFromStore()
                }
            )
        }

        // Encrypted DNS Shield
        item {
            StudioSectionLabel("ENCRYPTED DNS SHIELD (DoH)")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .kestrelSettingsGlass(liquid, cornerRadius = 20.dp)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Outlined.Dns, null, tint = colors.accent, modifier = Modifier.size(20.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Encrypted DNS-over-HTTPS",
                            color = colors.textPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Bypass ISP DNS poisoning with encrypted HTTPS resolution",
                            color = colors.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                    Switch(
                        checked = config.encryptedDnsEnabled,
                        onCheckedChange = { enabled ->
                            KestrelSystemDeckStore.updateNetShield { it.copy(encryptedDnsEnabled = enabled) }
                            KestrelNetShieldRuntime.syncFromStore()
                        },
                        colors = studioSwitchColors()
                    )
                }

                if (config.encryptedDnsEnabled) {
                    HorizontalDivider(color = colors.borderSubtle.copy(alpha = 0.5f))
                    Text(
                        text = "Resolver Upstream",
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DohUpstreamProvider.entries.forEach { provider ->
                            StudioFilterChip(
                                label = provider.label,
                                selected = config.dnsUpstream == provider,
                                onClick = {
                                    KestrelSystemDeckStore.updateNetShield { it.copy(dnsUpstream = provider) }
                                    KestrelNetShieldRuntime.syncFromStore()
                                }
                            )
                        }
                    }

                    if (config.dnsUpstream == DohUpstreamProvider.CUSTOM) {
                        OutlinedTextField(
                            value = customDohDraft,
                            onValueChange = { customDohDraft = it },
                            label = { Text("Custom DoH Resolver URL") },
                            placeholder = { Text("https://dns.example.com/dns-query") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = studioTextFieldColors()
                        )
                        Button(
                            onClick = {
                                KestrelSystemDeckStore.updateNetShield { it.copy(customDohEndpoint = customDohDraft.trim()) }
                                KestrelNetShieldRuntime.syncFromStore()
                                Toast.makeText(context, "Custom DoH upstream saved", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Save DoH Endpoint", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // Tunnel Proxy Routing
        item {
            StudioSectionLabel("TUNNEL PROXY ROUTING")
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .kestrelSettingsGlass(liquid, cornerRadius = 20.dp)
                    .clickable { showProxyDialog = true }
                    .padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.accent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.VpnKey, null, tint = colors.accent, modifier = Modifier.size(20.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Tunnel Proxy Gate",
                            color = colors.textPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (config.isTunnelActive()) {
                                "${config.tunnelProtocol.label} · ${config.tunnelHost}:${config.tunnelPort}" +
                                    if (config.tunnelUsername.isNotBlank()) " (Authenticated)" else ""
                            } else {
                                "Not configured — tap to route traffic over HTTP or SOCKS5"
                            },
                            color = if (config.isTunnelActive()) colors.accent else colors.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                    Icon(Icons.Outlined.ChevronRight, null, tint = colors.textMuted)
                }
            }
        }

        // Purge Session Cookies
        item {
            StudioSectionLabel("SESSION HYGIENE")
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .kestrelSettingsGlass(liquid, cornerRadius = 20.dp)
                    .clickable {
                        KestrelCookieJar.clearAllCookies()
                        Toast.makeText(context, "WebView & OkHttp session cookies purged", Toast.LENGTH_SHORT).show()
                    }
                    .padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.statusError.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.DeleteSweep, null, tint = colors.statusError, modifier = Modifier.size(20.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Purge Session Cookies",
                            color = colors.textPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Wipe Cloudflare clearances, WebView cookies & cached host tokens",
                            color = colors.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }

    if (showProxyDialog) {
        TunnelProxyConfigDialog(
            initial = config,
            onDismiss = { showProxyDialog = false },
            onSave = { updated ->
                KestrelSystemDeckStore.updateNetShield { updated }
                KestrelNetShieldRuntime.syncFromStore()
                showProxyDialog = false
                Toast.makeText(
                    context,
                    if (updated.isTunnelActive()) "Tunnel Proxy active (${updated.tunnelProtocol.label})" else "Tunnel Proxy cleared",
                    Toast.LENGTH_SHORT
                ).show()
            }
        )
    }
}

@Composable
private fun TunnelProxyConfigDialog(
    initial: NetShieldConfig,
    onDismiss: () -> Unit,
    onSave: (NetShieldConfig) -> Unit
) {
    val colors = KestrelTheme.colors
    val scope = rememberCoroutineScope()
    var protocol by remember { mutableStateOf(initial.tunnelProtocol) }
    var host by remember { mutableStateOf(initial.tunnelHost) }
    var portText by remember { mutableStateOf(if (initial.tunnelPort > 0) initial.tunnelPort.toString() else "8080") }
    var username by remember { mutableStateOf(initial.tunnelUsername) }
    var password by remember { mutableStateOf(initial.tunnelPassword) }
    var showPassword by remember { mutableStateOf(false) }
    var isProbing by remember { mutableStateOf(false) }
    var probeResult by remember { mutableStateOf<String?>(null) }
    var probeSuccess by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceLow,
        title = {
            Text(
                text = "Tunnel Proxy Gate",
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Protocol",
                    color = colors.textSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TunnelProtocol.entries.forEach { proto ->
                        StudioFilterChip(
                            label = proto.label,
                            selected = protocol == proto,
                            onClick = { protocol = proto }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = host,
                        onValueChange = { host = it },
                        label = { Text("Server Host") },
                        placeholder = { Text("127.0.0.1") },
                        singleLine = true,
                        modifier = Modifier.weight(1.7f),
                        colors = studioTextFieldColors()
                    )
                    OutlinedTextField(
                        value = portText,
                        onValueChange = { portText = it.filter(Char::isDigit).take(5) },
                        label = { Text("Port") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        colors = studioTextFieldColors()
                    )
                }

                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("Username (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = studioTextFieldColors()
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password (Optional)") },
                    singleLine = true,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                imageVector = if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = "Toggle password",
                                tint = colors.textSecondary
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = studioTextFieldColors()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            val cleanHost = host.trim()
                            val cleanPort = portText.toIntOrNull() ?: 0
                            if (cleanHost.isBlank() || cleanPort !in 1..65535) {
                                probeSuccess = false
                                probeResult = "Enter a valid host and port (1–65535)"
                                return@OutlinedButton
                            }
                            isProbing = true
                            probeResult = null
                            scope.launch {
                                val res = withContext(Dispatchers.IO) {
                                    KestrelNetShieldRuntime.probeProxyLatency(cleanHost, cleanPort)
                                }
                                isProbing = false
                                probeSuccess = res.isSuccess
                                probeResult = res.fold(
                                    onSuccess = { ms -> "Reachable in ${ms}ms" },
                                    onFailure = { err -> err.message ?: "Connection refused" }
                                )
                            }
                        },
                        enabled = !isProbing,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (isProbing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = colors.accent
                            )
                            Spacer(Modifier.width(6.dp))
                        }
                        Text("Probe Latency", fontSize = 12.sp)
                    }

                    TextButton(
                        onClick = {
                            onSave(
                                initial.copy(
                                    tunnelEnabled = false,
                                    tunnelHost = "",
                                    tunnelUsername = "",
                                    tunnelPassword = ""
                                )
                            )
                        }
                    ) {
                        Text("Clear Tunnel", color = colors.statusError, fontSize = 12.sp)
                    }
                }

                probeResult?.let { msg ->
                    Text(
                        text = msg,
                        color = if (probeSuccess) colors.statusSuccess else colors.statusError,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.textSecondary)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanHost = host.trim()
                    val cleanPort = portText.toIntOrNull()?.coerceIn(1, 65535) ?: 8080
                    onSave(
                        initial.copy(
                            tunnelEnabled = cleanHost.isNotBlank(),
                            tunnelProtocol = protocol,
                            tunnelHost = cleanHost,
                            tunnelPort = cleanPort,
                            tunnelUsername = username.trim(),
                            tunnelPassword = password
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Apply Tunnel", fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

// ============================================================================
// 3. TRANSFER VAULT ENGINE DECK
// ============================================================================

@Composable
private fun TransferVaultDeckView(
    config: TransferVaultConfig,
    onBack: () -> Unit
) {
    val colors = KestrelTheme.colors
    val liquid = KestrelTheme.liquidGlass
    val navClearance = kestrelNavClearance()
    val context = LocalContext.current

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            val friendly = uri.lastPathSegment?.substringAfter(':')?.ifBlank { uri.toString() } ?: uri.toString()
            KestrelSystemDeckStore.updateTransferVault {
                it.copy(
                    vaultDirectoryUri = uri.toString(),
                    vaultDisplayLabel = friendly
                )
            }
            Toast.makeText(context, "Vault folder updated: $friendly", Toast.LENGTH_SHORT).show()
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = navClearance + 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        flingBehavior = rememberKestrelFling()
    ) {
        item {
            StudioPageHeader(
                title = "Transfer Vault Engine",
                subtitle = "Storage vault, queue concurrency, HLS workers & alerts",
                onBack = onBack
            )
        }

        item {
            StudioSectionLabel("STORAGE LOCATION")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .kestrelSettingsGlass(liquid, cornerRadius = 20.dp)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { folderPicker.launch(null) },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.accent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.FolderOpen, null, tint = colors.accent, modifier = Modifier.size(20.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Vault Storage Folder",
                            color = colors.textPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = config.vaultDisplayLabel.ifBlank { "Default (Internal Vault)" },
                            color = colors.textSecondary,
                            fontSize = 12.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(Icons.Outlined.ChevronRight, null, tint = colors.textMuted)
                }

                if (config.vaultDirectoryUri.isNotBlank()) {
                    TextButton(
                        onClick = {
                            KestrelSystemDeckStore.updateTransferVault {
                                it.copy(
                                    vaultDirectoryUri = "",
                                    vaultDisplayLabel = "Default (Internal Vault)"
                                )
                            }
                        }
                    ) {
                        Text("Restore Default Internal Vault", color = colors.accent, fontSize = 12.sp)
                    }
                }
            }
        }

        item {
            StudioSectionLabel("HIGH-SPEED THROUGHPUT TUNING")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .kestrelSettingsGlass(liquid, cornerRadius = 20.dp)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                StudioSliderBlock(
                    title = "Parallel Queue Cap",
                    subtitle = "Maximum simultaneous downloads running at once",
                    valueLabel = "${config.parallelQueueCap}",
                    value = config.parallelQueueCap.toFloat(),
                    valueRange = 1f..8f,
                    steps = 6,
                    onValueChange = { v ->
                        KestrelSystemDeckStore.updateTransferVault {
                            it.copy(parallelQueueCap = v.roundToInt().coerceIn(1, 8))
                        }
                    }
                )

                HorizontalDivider(color = colors.borderSubtle.copy(alpha = 0.45f))

                StudioSliderBlock(
                    title = "HLS Stream Lanes",
                    subtitle = "Concurrent media segment workers for M3U8 playlists",
                    valueLabel = "${config.hlsStreamLanes}",
                    value = config.hlsStreamLanes.toFloat(),
                    valueRange = 1f..16f,
                    steps = 14,
                    onValueChange = { v ->
                        KestrelSystemDeckStore.updateTransferVault {
                            it.copy(hlsStreamLanes = v.roundToInt().coerceIn(1, 16))
                        }
                    }
                )

                HorizontalDivider(color = colors.borderSubtle.copy(alpha = 0.45f))

                StudioSliderBlock(
                    title = "File Split Streams",
                    subtitle = "Parallel HTTP byte-range connections per direct video file",
                    valueLabel = "${config.fileSplitStreams}",
                    value = config.fileSplitStreams.toFloat(),
                    valueRange = 1f..12f,
                    steps = 10,
                    onValueChange = { v ->
                        KestrelSystemDeckStore.updateTransferVault {
                            it.copy(fileSplitStreams = v.roundToInt().coerceIn(1, 12))
                        }
                    }
                )
            }
        }

        item {
            StudioSectionLabel("COMPLETION FEEDBACK")
            StudioToggleRow(
                icon = Icons.Outlined.NotificationsActive,
                title = "Rich Completion Alerts",
                subtitle = "Post system notifications with cover artwork when transfers finish",
                checked = config.richCompletionAlerts,
                onCheckedChange = { enabled ->
                    KestrelSystemDeckStore.updateTransferVault { it.copy(richCompletionAlerts = enabled) }
                }
            )
        }
    }
}

// ============================================================================
// 4. CHROMA SURFACE & EMBLEM STAGE DECK
// ============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChromaSurfaceDeckView(
    config: ChromaSurfaceConfig,
    onBack: () -> Unit
) {
    val colors = KestrelTheme.colors
    val liquid = KestrelTheme.liquidGlass
    val navClearance = kestrelNavClearance()
    val context = LocalContext.current
    var hexInput by remember(config.bespokeAccentHex) { mutableStateOf(config.bespokeAccentHex) }
    var showEmblemDialog by remember { mutableStateOf(false) }

    val backdropPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            KestrelSystemDeckStore.updateChroma {
                it.copy(backdropImageUri = uri.toString(), translucentGlassCanvas = true)
            }
            Toast.makeText(context, "Glass backdrop updated", Toast.LENGTH_SHORT).show()
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = navClearance + 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        flingBehavior = rememberKestrelFling()
    ) {
        item {
            StudioPageHeader(
                title = "Chroma Surface & Emblem",
                subtitle = "Luminance cards, dynamic tint, atmosphere FX & launch animation",
                onBack = onBack
            )
        }

        // Luminance Mode Cards
        item {
            StudioSectionLabel("LUMINANCE MODE")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LuminanceMode.entries.forEach { mode ->
                    val selected = config.luminanceMode == mode
                    val previewBg = when (mode) {
                        LuminanceMode.DAYLIGHT -> Color(0xFFF3F4F8)
                        LuminanceMode.OBSIDIAN -> Color(0xFF0A0C12)
                        LuminanceMode.FOLLOW_SYSTEM -> Color(0xFF1A1E2A)
                    }
                    val previewCard = when (mode) {
                        LuminanceMode.DAYLIGHT -> Color(0xFFFFFFFF)
                        LuminanceMode.OBSIDIAN -> Color(0xFF171A24)
                        LuminanceMode.FOLLOW_SYSTEM -> Color(0xFF2B3042)
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(colors.surfaceLow)
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) colors.accent else colors.borderSubtle,
                                shape = RoundedCornerShape(18.dp)
                            )
                            .clickable {
                                KestrelSystemDeckStore.updateChroma {
                                    it.copy(luminanceMode = mode, overrideGlobalTheme = true)
                                }
                            }
                            .padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(previewBg)
                                .padding(8.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.65f)
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(colors.accent.copy(alpha = 0.85f))
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(16.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(previewCard)
                                )
                            }
                        }
                        Text(
                            text = mode.label,
                            color = if (selected) colors.accent else colors.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Spectrum Engine
        item {
            StudioSectionLabel("SPECTRUM ENGINE")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .kestrelSettingsGlass(liquid, cornerRadius = 20.dp)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                InlineToggleRow(
                    title = "Baseline Palette",
                    subtitle = "Use Kestrel's calibrated default spectrum",
                    checked = config.baselinePaletteEnabled,
                    onCheckedChange = { checked ->
                        KestrelSystemDeckStore.updateChroma {
                            it.copy(
                                baselinePaletteEnabled = checked,
                                wallpaperDynamicTint = if (checked) false else it.wallpaperDynamicTint,
                                bespokeHueEnabled = if (checked) false else it.bespokeHueEnabled,
                                overrideGlobalTheme = !checked || it.overrideGlobalTheme
                            )
                        }
                    }
                )
                HorizontalDivider(color = colors.borderSubtle.copy(alpha = 0.45f))
                InlineToggleRow(
                    title = "Wallpaper Dynamic Tint",
                    subtitle = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        "Extract live accent tokens from your Android wallpaper"
                    } else {
                        "Requires Android 12+ (falls back to Kestrel accent)"
                    },
                    checked = config.wallpaperDynamicTint,
                    onCheckedChange = { checked ->
                        KestrelSystemDeckStore.updateChroma {
                            it.copy(
                                wallpaperDynamicTint = checked,
                                baselinePaletteEnabled = if (checked) false else it.baselinePaletteEnabled,
                                bespokeHueEnabled = if (checked) false else it.bespokeHueEnabled,
                                overrideGlobalTheme = true
                            )
                        }
                    }
                )
                HorizontalDivider(color = colors.borderSubtle.copy(alpha = 0.45f))
                InlineToggleRow(
                    title = "Bespoke Hue Picker",
                    subtitle = "Choose a signature swatch or exact #RRGGBB accent",
                    checked = config.bespokeHueEnabled,
                    onCheckedChange = { checked ->
                        KestrelSystemDeckStore.updateChroma {
                            it.copy(
                                bespokeHueEnabled = checked,
                                baselinePaletteEnabled = if (checked) false else it.baselinePaletteEnabled,
                                wallpaperDynamicTint = if (checked) false else it.wallpaperDynamicTint,
                                overrideGlobalTheme = true
                            )
                        }
                    }
                )

                if (config.bespokeHueEnabled) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BESPOKE_ACCENT_SWATCHES.forEach { (hex, _) ->
                            val swatchColor = parseAccentHex(hex, colors.accent)
                            val isChosen = config.bespokeAccentHex.equals(hex, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .border(
                                        width = if (isChosen) 2.5.dp else 1.dp,
                                        color = if (isChosen) Color.White else Color.White.copy(alpha = 0.25f),
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        hexInput = hex
                                        KestrelSystemDeckStore.updateChroma {
                                            it.copy(
                                                bespokeAccentHex = hex,
                                                bespokeHueEnabled = true,
                                                baselinePaletteEnabled = false,
                                                overrideGlobalTheme = true
                                            )
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (isChosen) {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = null,
                                        tint = if (hex == "#FFFFFF") Color.Black else Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = hexInput,
                            onValueChange = { hexInput = it.take(9) },
                            label = { Text("Hex Accent (#A855F7)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            colors = studioTextFieldColors()
                        )
                        Button(
                            onClick = {
                                val normalized = if (hexInput.startsWith("#")) hexInput else "#$hexInput"
                                KestrelSystemDeckStore.updateChroma {
                                    it.copy(
                                        bespokeAccentHex = normalized,
                                        bespokeHueEnabled = true,
                                        baselinePaletteEnabled = false,
                                        overrideGlobalTheme = true
                                    )
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Apply")
                        }
                    }
                }
            }
        }

        // Atmosphere Layers
        item {
            StudioSectionLabel("ATMOSPHERE LAYERS")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .kestrelSettingsGlass(liquid, cornerRadius = 20.dp)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                InlineToggleRow(
                    title = "Ambient Halo",
                    subtitle = "Project a soft luminous radial glow behind the main canvas",
                    checked = config.ambientHaloEnabled,
                    onCheckedChange = { v -> KestrelSystemDeckStore.updateChroma { it.copy(ambientHaloEnabled = v) } }
                )

                HorizontalDivider(color = colors.borderSubtle.copy(alpha = 0.45f))

                Text(
                    text = "Chroma Harmony",
                    color = colors.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ChromaHarmonyStyle.entries.forEach { harmony ->
                        StudioFilterChip(
                            label = harmony.label,
                            selected = config.chromaHarmony == harmony,
                            onClick = {
                                KestrelSystemDeckStore.updateChroma {
                                    it.copy(chromaHarmony = harmony, overrideGlobalTheme = true)
                                }
                            }
                        )
                    }
                }

                HorizontalDivider(color = colors.borderSubtle.copy(alpha = 0.45f))

                InlineToggleRow(
                    title = "Analog Film Grain",
                    subtitle = "Render an organic cinema grain texture across surfaces",
                    checked = config.analogGrainEnabled,
                    onCheckedChange = { v -> KestrelSystemDeckStore.updateChroma { it.copy(analogGrainEnabled = v) } }
                )

                if (config.analogGrainEnabled) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GrainDensity.entries.forEach { density ->
                            StudioFilterChip(
                                label = density.label,
                                selected = config.grainDensity == density,
                                onClick = {
                                    KestrelSystemDeckStore.updateChroma { it.copy(grainDensity = density) }
                                }
                            )
                        }
                    }
                }

                HorizontalDivider(color = colors.borderSubtle.copy(alpha = 0.45f))

                InlineToggleRow(
                    title = "True Pitch Black (OLED)",
                    subtitle = "Zero-emission #000000 backdrop for AMOLED panels",
                    checked = config.truePitchBlackOled,
                    onCheckedChange = { v ->
                        KestrelSystemDeckStore.updateChroma {
                            it.copy(truePitchBlackOled = v, overrideGlobalTheme = true)
                        }
                    }
                )
            }
        }

        // Glass Backdrop Studio
        item {
            StudioSectionLabel("GLASS BACKDROP STUDIO")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .kestrelSettingsGlass(liquid, cornerRadius = 20.dp)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                InlineToggleRow(
                    title = "Translucent Glass Canvas",
                    subtitle = "Display a custom frosted wallpaper behind app surfaces",
                    checked = config.translucentGlassCanvas,
                    onCheckedChange = { v -> KestrelSystemDeckStore.updateChroma { it.copy(translucentGlassCanvas = v) } }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { backdropPicker.launch(arrayOf("image/*")) },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Wallpaper, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pick Backdrop", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(
                        onClick = {
                            KestrelSystemDeckStore.updateChroma {
                                it.copy(backdropImageUri = "", translucentGlassCanvas = false)
                            }
                            Toast.makeText(context, "Stock backdrop restored", Toast.LENGTH_SHORT).show()
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Restore Stock", fontSize = 12.sp, color = colors.textPrimary)
                    }
                }

                if (config.backdropImageUri.isNotBlank()) {
                    AsyncImage(
                        model = config.backdropImageUri,
                        contentDescription = "Selected glass backdrop",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(92.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, colors.borderSubtle, RoundedCornerShape(14.dp))
                    )
                }

                InlineToggleRow(
                    title = "Preserve Native Colors",
                    subtitle = "Keep original backdrop hues without theme color wash",
                    checked = config.preserveNativeColors,
                    onCheckedChange = { v -> KestrelSystemDeckStore.updateChroma { it.copy(preserveNativeColors = v) } }
                )
            }
        }

        // Launch Emblem Animator
        item {
            StudioSectionLabel("LAUNCH EMBLEM STAGE")
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .kestrelSettingsGlass(liquid, cornerRadius = 20.dp)
                    .clickable { showEmblemDialog = true }
                    .padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.accent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.Animation, null, tint = colors.accent, modifier = Modifier.size(22.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Launch Emblem Animator",
                            color = colors.textPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${config.emblemMotionStyle.label} · ${config.emblemMotionStyle.tagline}",
                            color = colors.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                    Icon(Icons.Outlined.ChevronRight, null, tint = colors.textMuted)
                }
            }
        }
    }

    if (showEmblemDialog) {
        LaunchEmblemAnimatorDialog(
            config = config,
            onDismiss = { showEmblemDialog = false }
        )
    }
}

@Composable
private fun LaunchEmblemAnimatorDialog(
    config: ChromaSurfaceConfig,
    onDismiss: () -> Unit
) {
    val colors = KestrelTheme.colors
    val context = LocalContext.current
    var replayToken by remember { mutableIntStateOf(0) }
    val progress = remember { Animatable(0f) }

    val customEmblemPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            KestrelSystemDeckStore.updateChroma { it.copy(customEmblemUri = uri.toString()) }
            replayToken++
            Toast.makeText(context, "Custom emblem loaded", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(config.emblemMotionStyle, replayToken) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1250, easing = FastOutSlowInEasing)
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceLow,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Launch Emblem Stage",
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
                TextButton(onClick = { replayToken++ }) {
                    Icon(Icons.Outlined.Refresh, null, tint = colors.accent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Replay", color = colors.accent, fontSize = 12.sp)
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Live Animated Preview Stage
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(132.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF070910))
                        .border(1.dp, colors.borderSubtle, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    val p = progress.value
                    EmblemStagePreviewGlyph(
                        style = config.emblemMotionStyle,
                        progress = p,
                        accent = colors.accent,
                        customUri = config.customEmblemUri
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { customEmblemPicker.launch(arrayOf("image/gif", "image/webp", "image/png", "image/*")) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Image, null, tint = colors.accent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Import Emblem (.gif/.webp)", fontSize = 11.sp, color = colors.textPrimary)
                    }
                    if (config.customEmblemUri.isNotBlank()) {
                        TextButton(
                            onClick = {
                                KestrelSystemDeckStore.updateChroma { it.copy(customEmblemUri = "") }
                                replayToken++
                            }
                        ) {
                            Text("Clear", color = colors.statusError, fontSize = 12.sp)
                        }
                    }
                }

                // 8 Selectable Animation Cards (2 columns)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    EmblemMotionStyle.entries.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { style ->
                                val selected = config.emblemMotionStyle == style
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (selected) colors.accent.copy(alpha = 0.16f)
                                            else colors.surface.copy(alpha = 0.65f)
                                        )
                                        .border(
                                            width = 1.dp,
                                            color = if (selected) colors.accent else colors.borderSubtle,
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable {
                                            KestrelSystemDeckStore.updateChroma { it.copy(emblemMotionStyle = style) }
                                            replayToken++
                                        }
                                        .padding(horizontal = 10.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = style.label,
                                        color = if (selected) colors.accent else colors.textPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Done", fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@Composable
private fun EmblemStagePreviewGlyph(
    style: EmblemMotionStyle,
    progress: Float,
    accent: Color,
    customUri: String
) {
    val p = progress.coerceIn(0f, 1f)
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        if (style == EmblemMotionStyle.CIPHER_CASCADE) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cols = 14
                for (i in 0 until cols) {
                    val x = (size.width / cols) * (i + 0.5f)
                    val dropY = ((p * 1.4f + (i % 4) * 0.18f) % 1.2f) * size.height
                    drawLine(
                        color = accent.copy(alpha = (1f - p * 0.55f).coerceIn(0.15f, 0.7f)),
                        start = Offset(x, (dropY - 36f).coerceAtLeast(0f)),
                        end = Offset(x, dropY),
                        strokeWidth = 2.4f
                    )
                }
            }
        } else if (style == EmblemMotionStyle.HOLO_SCANLINE) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val scanY = p * size.height
                drawLine(
                    color = accent.copy(alpha = 0.8f),
                    start = Offset(0f, scanY),
                    end = Offset(size.width, scanY),
                    strokeWidth = 3f
                )
            }
        }

        val modifier = Modifier.graphicsLayer {
            when (style) {
                EmblemMotionStyle.RISING_TIDE -> {
                    translationY = (1f - p) * 52f
                    alpha = p
                }
                EmblemMotionStyle.DRIFT_VAPOR -> {
                    alpha = p
                    scaleX = 1.25f - 0.25f * p
                    scaleY = 1.25f - 0.25f * p
                    translationY = (1f - p) * -18f
                }
                EmblemMotionStyle.SILK_DISSOLVE -> {
                    alpha = p
                }
                EmblemMotionStyle.PULSE_BLOOM -> {
                    val s = 0.45f + 0.55f * p
                    scaleX = s
                    scaleY = s
                    alpha = p
                }
                EmblemMotionStyle.CIPHER_CASCADE -> {
                    alpha = ((p - 0.15f) / 0.85f).coerceIn(0f, 1f)
                    translationY = (1f - p) * -28f
                }
                EmblemMotionStyle.PRISM_FRACTURE -> {
                    val spread = 1f - p
                    rotationZ = spread * 24f
                    scaleX = 0.6f + 0.4f * p
                    scaleY = 0.6f + 0.4f * p
                    alpha = p
                }
                EmblemMotionStyle.HOLO_SCANLINE -> {
                    val flicker = if (p < 0.7f && ((p * 20).toInt() % 2 == 0)) 0.65f else 1f
                    alpha = p * flicker
                    translationX = sin(p * 18f) * (1f - p) * 10f
                }
                EmblemMotionStyle.ORBITAL_SWIRL -> {
                    rotationZ = (1f - p) * 320f
                    scaleX = 0.35f + 0.65f * p
                    scaleY = 0.35f + 0.65f * p
                    alpha = p
                }
            }
        }

        if (customUri.isNotBlank()) {
            AsyncImage(
                model = customUri,
                contentDescription = "Custom Emblem",
                contentScale = ContentScale.Fit,
                modifier = modifier
                    .size(74.dp)
                    .clip(RoundedCornerShape(16.dp))
            )
        } else {
            Row(modifier = modifier, verticalAlignment = Alignment.Bottom) {
                Text(
                    text = "K",
                    color = accent,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "estrel",
                    color = Color.White,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.2.sp
                )
            }
        }
    }
}

// ============================================================================
// 5. INTERFACE CRAFT STUDIO (ROOT + 3 SUBPAGES + TAB REORDER MODAL)
// ============================================================================

@Composable
private fun InterfaceCraftRootView(
    config: InterfaceCraftConfig,
    onBack: () -> Unit,
    onOpenSub: (InterfaceCraftSubPage) -> Unit
) {
    val colors = KestrelTheme.colors
    val liquid = KestrelTheme.liquidGlass
    val navClearance = kestrelNavClearance()
    var showTabOrderDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = navClearance + 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        flingBehavior = rememberKestrelFling()
    ) {
        item {
            StudioPageHeader(
                title = "Interface Craft Studio",
                subtitle = "Sculpt cards, detail frost, dock navigation & shader curves",
                onBack = onBack
            )
        }

        // 3 Sub-studios
        item {
            StudioSectionLabel("VISUAL BUILDERS")
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                StudioDeckEntryCard(
                    icon = Icons.Outlined.ViewCarousel,
                    title = "Component Gallery",
                    subtitle = "${config.resumeShelfStyle.label} · ${config.spotlightBannerStyle.label} · ${config.leadingGlyphFrame.label}",
                    accentTint = Color(0xFF38BDF8),
                    onClick = { onOpenSub(InterfaceCraftSubPage.COMPONENT_GALLERY) }
                )
                StudioDeckEntryCard(
                    icon = Icons.Outlined.Style,
                    title = "Poster Card Forge",
                    subtitle = "${config.cardPreset.label} · ${(config.cardScaleFactor * 100).roundToInt()}% · ${config.cardFrameRatio.label}",
                    accentTint = Color(0xFFA855F7),
                    onClick = { onOpenSub(InterfaceCraftSubPage.POSTER_CARD_FORGE) }
                )
                StudioDeckEntryCard(
                    icon = Icons.Outlined.BlurOn,
                    title = "Detail Stage Studio",
                    subtitle = "${config.detailFrostEngine.label} · ${config.detailFrostCoverage.label} · ${config.detailFrostRadiusPx.roundToInt()}px",
                    accentTint = Color(0xFFEC4899),
                    onClick = { onOpenSub(InterfaceCraftSubPage.DETAIL_STAGE) }
                )
            }
        }

        // Dock & Home Deck
        item {
            StudioSectionLabel("DOCK & HOME ARCHITECTURE")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .kestrelSettingsGlass(liquid, cornerRadius = 20.dp)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Dock Architecture",
                    color = colors.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DockArchitecture.entries.forEach { arch ->
                        StudioFilterChip(
                            label = arch.label,
                            selected = config.dockArchitecture == arch,
                            onClick = {
                                KestrelSystemDeckStore.updateInterfaceCraft { it.copy(dockArchitecture = arch) }
                            }
                        )
                    }
                }

                HorizontalDivider(color = colors.borderSubtle.copy(alpha = 0.45f))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface.copy(alpha = 0.55f))
                        .clickable { showTabOrderDialog = true }
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Arrange Dock Tabs",
                            color = colors.textPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${config.dockTabs.count { it.visible }} active tabs · tap to reorder or hide",
                            color = colors.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                    Icon(Icons.Outlined.ChevronRight, null, tint = colors.textMuted)
                }

                InlineToggleRow(
                    title = "Frosted Dock Chrome",
                    subtitle = "Apply translucent glass fill beneath navigation items",
                    checked = config.frostedDockEnabled,
                    onCheckedChange = { v -> KestrelSystemDeckStore.updateInterfaceCraft { it.copy(frostedDockEnabled = v) } }
                )

                StudioSliderBlock(
                    title = "Dock Edge Inset",
                    subtitle = "Horizontal breathing room around the floating dock",
                    valueLabel = "${config.dockEdgeInsetDp.roundToInt()} dp",
                    value = config.dockEdgeInsetDp,
                    valueRange = 0f..32f,
                    onValueChange = { v -> KestrelSystemDeckStore.updateInterfaceCraft { it.copy(dockEdgeInsetDp = v) } }
                )

                HorizontalDivider(color = colors.borderSubtle.copy(alpha = 0.45f))

                InlineToggleRow(
                    title = "Classic Top Header",
                    subtitle = "Switch home top bar to traditional fixed header chrome",
                    checked = config.classicTopHeader,
                    onCheckedChange = { v -> KestrelSystemDeckStore.updateInterfaceCraft { it.copy(classicTopHeader = v) } }
                )

                InlineToggleRow(
                    title = "Home Resume Shelf",
                    subtitle = "Pin active Continue Watching cards near the top of Home",
                    checked = config.showHomeResumeShelf,
                    onCheckedChange = { v -> KestrelSystemDeckStore.updateInterfaceCraft { it.copy(showHomeResumeShelf = v) } }
                )
            }
        }

        // Motion & Edge-to-Edge
        item {
            StudioSectionLabel("MOTION & DISPLAY IMMERSION")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .kestrelSettingsGlass(liquid, cornerRadius = 20.dp)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                InlineToggleRow(
                    title = "Fluid UI Motion",
                    subtitle = "Enable spring transitions and micro-animations across screens",
                    checked = config.fluidMotionEnabled,
                    onCheckedChange = { v -> KestrelSystemDeckStore.updateInterfaceCraft { it.copy(fluidMotionEnabled = v) } }
                )
                HorizontalDivider(color = colors.borderSubtle.copy(alpha = 0.45f))
                InlineToggleRow(
                    title = "Fullscreen Edge Mode",
                    subtitle = "Hide Android status & gesture bars for true edge-to-edge browsing",
                    checked = config.fullscreenEdgeMode,
                    onCheckedChange = { v -> KestrelSystemDeckStore.updateInterfaceCraft { it.copy(fullscreenEdgeMode = v) } }
                )
            }
        }

        // Shader & Curve Multipliers
        item {
            StudioSectionLabel("SHADER & CURVE MULTIPLIERS")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .kestrelSettingsGlass(liquid, cornerRadius = 20.dp)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                StudioSliderBlock(
                    title = "Halo Strength",
                    subtitle = "Intensity multiplier for ambient glow and highlights",
                    valueLabel = String.format(java.util.Locale.US, "%.2fx", config.haloStrength),
                    value = config.haloStrength,
                    valueRange = 0f..2f,
                    onValueChange = { v -> KestrelSystemDeckStore.updateInterfaceCraft { it.copy(haloStrength = v) } }
                )
                StudioSliderBlock(
                    title = "Corner Scale",
                    subtitle = "Global rounding multiplier for cards and glass panels",
                    valueLabel = String.format(java.util.Locale.US, "%.2fx", config.cornerScale),
                    value = config.cornerScale,
                    valueRange = 0f..2f,
                    onValueChange = { v -> KestrelSystemDeckStore.updateInterfaceCraft { it.copy(cornerScale = v) } }
                )
                StudioSliderBlock(
                    title = "Frost Scale",
                    subtitle = "Global backdrop blur multiplier across frosted layers",
                    valueLabel = String.format(java.util.Locale.US, "%.2fx", config.frostScale),
                    value = config.frostScale,
                    valueRange = 0f..2f,
                    onValueChange = { v -> KestrelSystemDeckStore.updateInterfaceCraft { it.copy(frostScale = v) } }
                )
                StudioSliderBlock(
                    title = "Poster Roundness",
                    subtitle = "Corner curvature specifically for media poster artwork",
                    valueLabel = String.format(java.util.Locale.US, "%.2fx", config.posterRoundness),
                    value = config.posterRoundness,
                    valueRange = 0f..2f,
                    onValueChange = { v -> KestrelSystemDeckStore.updateInterfaceCraft { it.copy(posterRoundness = v) } }
                )
                StudioSliderBlock(
                    title = "Card Transition Speed",
                    subtitle = "Duration for card reveal and focus hover animations",
                    valueLabel = "${config.cardTransitionMs} ms",
                    value = config.cardTransitionMs.toFloat(),
                    valueRange = 50f..600f,
                    onValueChange = { v ->
                        KestrelSystemDeckStore.updateInterfaceCraft { it.copy(cardTransitionMs = v.roundToInt()) }
                    }
                )
            }
        }
    }

    if (showTabOrderDialog) {
        DockTabOrderDialog(
            initialTabs = config.dockTabs,
            onDismiss = { showTabOrderDialog = false },
            onSave = { reordered ->
                KestrelSystemDeckStore.updateInterfaceCraft { it.copy(dockTabs = reordered) }
                showTabOrderDialog = false
            }
        )
    }
}

@Composable
private fun ComponentGalleryView(
    config: InterfaceCraftConfig,
    onBack: () -> Unit
) {
    val colors = KestrelTheme.colors
    val liquid = KestrelTheme.liquidGlass
    val navClearance = kestrelNavClearance()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = navClearance + 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        flingBehavior = rememberKestrelFling()
    ) {
        item {
            StudioPageHeader(
                title = "Component Gallery",
                subtitle = "Preview and switch core UI surface archetypes",
                onBack = onBack
            )
        }

        // Resume Shelf Style Carousel
        item {
            StudioSectionLabel("RESUME SHELF CARD STYLE")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ResumeShelfStyle.entries.forEach { style ->
                    val selected = config.resumeShelfStyle == style
                    Column(
                        modifier = Modifier
                            .width(210.dp)
                            .kestrelSettingsGlass(liquid, cornerRadius = 18.dp)
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) colors.accent else colors.borderSubtle,
                                shape = RoundedCornerShape(18.dp)
                            )
                            .clickable {
                                KestrelSystemDeckStore.updateInterfaceCraft { it.copy(resumeShelfStyle = style) }
                            }
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(62.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(colors.accent.copy(alpha = 0.35f), colors.surfaceHigh)
                                    )
                                )
                                .padding(10.dp),
                            contentAlignment = Alignment.BottomStart
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.68f)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(colors.accent)
                            )
                        }
                        Text(style.label, color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text(style.subtitle, color = colors.textSecondary, fontSize = 11.sp, maxLines = 2)
                        Text(
                            text = if (selected) "Active Style" else "Use This Style",
                            color = if (selected) colors.accent else colors.textMuted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // Spotlight Banner Style
        item {
            StudioSectionLabel("SPOTLIGHT BANNER ARCHETYPE")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .kestrelSettingsGlass(liquid, cornerRadius = 20.dp)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SpotlightBannerStyle.entries.forEach { style ->
                    StudioOptionRadioRow(
                        title = style.label,
                        subtitle = style.subtitle,
                        selected = config.spotlightBannerStyle == style,
                        onClick = { KestrelSystemDeckStore.updateInterfaceCraft { it.copy(spotlightBannerStyle = style) } }
                    )
                }
            }
        }

        // Dock Chrome & Preference Row Styles
        item {
            StudioSectionLabel("DOCK & SETTINGS CHROME")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .kestrelSettingsGlass(liquid, cornerRadius = 20.dp)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Dock Chrome Style", color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DockChromeStyle.entries.forEach { style ->
                        StudioFilterChip(
                            label = style.label,
                            selected = config.dockChromeStyle == style,
                            onClick = { KestrelSystemDeckStore.updateInterfaceCraft { it.copy(dockChromeStyle = style) } }
                        )
                    }
                }
                HorizontalDivider(color = colors.borderSubtle.copy(alpha = 0.45f))
                Text("Preference Row Style", color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PreferenceRowStyle.entries.forEach { style ->
                        StudioFilterChip(
                            label = style.label,
                            selected = config.preferenceRowStyle == style,
                            onClick = { KestrelSystemDeckStore.updateInterfaceCraft { it.copy(preferenceRowStyle = style) } }
                        )
                    }
                }
                HorizontalDivider(color = colors.borderSubtle.copy(alpha = 0.45f))
                Text("Leading Glyph Frame", color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LeadingGlyphFrame.entries.forEach { frame ->
                        StudioFilterChip(
                            label = frame.label,
                            selected = config.leadingGlyphFrame == frame,
                            onClick = { KestrelSystemDeckStore.updateInterfaceCraft { it.copy(leadingGlyphFrame = frame) } }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PosterCardForgeView(
    config: InterfaceCraftConfig,
    onBack: () -> Unit
) {
    val colors = KestrelTheme.colors
    val liquid = KestrelTheme.liquidGlass
    val navClearance = kestrelNavClearance()
    val effectiveRatio = if (config.widescreenShowcase) 16f / 9f else config.cardFrameRatio.ratioValue
    val baseWidthDp = (if (config.widescreenShowcase) 156f else 104f) * config.cardScaleFactor
    val cornerDp = (14f * config.posterRoundness).coerceIn(2f, 28f).dp

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = navClearance + 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        flingBehavior = rememberKestrelFling()
    ) {
        item {
            StudioPageHeader(
                title = "Poster Card Forge",
                subtitle = "Live-tune card scale, aspect geometry & headline wrap",
                onBack = onBack
            )
        }

        // Live Preview Strip
        item {
            StudioSectionLabel("LIVE STAGE PREVIEW")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .kestrelSettingsGlass(liquid, cornerRadius = 20.dp)
                    .horizontalScroll(rememberScrollState())
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val samples = listOf(
                    "Starlight Horizon: Extended Cut" to listOf(Color(0xFF3B1D6E), Color(0xFF0EA5E9)),
                    "Crimson Drifter Chronicles" to listOf(Color(0xFF7F1D1D), Color(0xFFF59E0B)),
                    "Echoes Beyond the Neon Sea" to listOf(Color(0xFF064E3B), Color(0xFF14B8A6))
                )
                samples.forEach { (title, grad) ->
                    Column(
                        modifier = Modifier.width(baseWidthDp.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(effectiveRatio)
                                .clip(RoundedCornerShape(cornerDp))
                                .background(Brush.linearGradient(grad))
                                .border(
                                    width = if (config.cardPreset == PosterCardPreset.NEON_EDGE) 1.5.dp else 1.dp,
                                    color = if (config.cardPreset == PosterCardPreset.NEON_EDGE) colors.accent else Color.White.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(cornerDp)
                                )
                                .padding(8.dp),
                            contentAlignment = Alignment.TopEnd
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.Black.copy(alpha = 0.55f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text("HD", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Text(
                            text = title,
                            color = colors.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = config.headlineLineCap,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Presets + Controls
        item {
            StudioSectionLabel("CURATED PRESETS")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PosterCardPreset.entries.forEach { preset ->
                    StudioFilterChip(
                        label = preset.label,
                        selected = config.cardPreset == preset,
                        onClick = {
                            KestrelSystemDeckStore.updateInterfaceCraft {
                                it.copy(
                                    cardPreset = preset,
                                    cardScaleFactor = preset.defaultScale,
                                    widescreenShowcase = preset.widescreen,
                                    cardFrameRatio = preset.ratio,
                                    headlineLineCap = preset.titleLines
                                )
                            }
                        }
                    )
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .kestrelSettingsGlass(liquid, cornerRadius = 20.dp)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                StudioSliderBlock(
                    title = "Card Scale",
                    subtitle = "Scale poster width across Home, Search & Library rails",
                    valueLabel = "${(config.cardScaleFactor * 100).roundToInt()}%",
                    value = config.cardScaleFactor,
                    valueRange = 0.70f..1.40f,
                    onValueChange = { v -> KestrelSystemDeckStore.updateInterfaceCraft { it.copy(cardScaleFactor = v) } }
                )

                HorizontalDivider(color = colors.borderSubtle.copy(alpha = 0.45f))

                InlineToggleRow(
                    title = "Widescreen Showcase (16:9)",
                    subtitle = "Render media cards as horizontal cinema frames",
                    checked = config.widescreenShowcase,
                    onCheckedChange = { v -> KestrelSystemDeckStore.updateInterfaceCraft { it.copy(widescreenShowcase = v) } }
                )

                if (!config.widescreenShowcase) {
                    Text("Frame Ratio", color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CardFrameRatio.entries.forEach { ratio ->
                            StudioFilterChip(
                                label = ratio.label,
                                selected = config.cardFrameRatio == ratio,
                                onClick = { KestrelSystemDeckStore.updateInterfaceCraft { it.copy(cardFrameRatio = ratio) } }
                            )
                        }
                    }
                }

                HorizontalDivider(color = colors.borderSubtle.copy(alpha = 0.45f))

                Text("Headline Lines", color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1, 2, 3).forEach { lines ->
                        StudioFilterChip(
                            label = "$lines ${if (lines == 1) "Line" else "Lines"}",
                            selected = config.headlineLineCap == lines,
                            onClick = { KestrelSystemDeckStore.updateInterfaceCraft { it.copy(headlineLineCap = lines) } }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailStageStudioView(
    config: InterfaceCraftConfig,
    onBack: () -> Unit
) {
    val colors = KestrelTheme.colors
    val liquid = KestrelTheme.liquidGlass
    val navClearance = kestrelNavClearance()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = navClearance + 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        flingBehavior = rememberKestrelFling()
    ) {
        item {
            StudioPageHeader(
                title = "Detail Stage Studio",
                subtitle = "Configure backdrop frost, tint pipeline & exposure",
                onBack = onBack
            )
        }

        // Live Frosted Preview Box
        item {
            StudioSectionLabel("LIVE DETAIL BACKDROP PREVIEW")
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(if (config.detailPitchBlack) Color.Black else Color(0xFF0E1220))
                    .border(1.dp, colors.borderSubtle, RoundedCornerShape(20.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(
                            if (config.detailFrostCoverage == DetailFrostCoverage.HEADER_ONLY) 0.58f else 1f
                        )
                        .blur((config.detailFrostRadiusPx * 0.45f).dp)
                        .alpha(config.detailBackdropExposure.coerceIn(0.2f, 1f))
                        .background(
                            Brush.linearGradient(
                                colors = if (config.detailFrostTint == DetailFrostTint.TINTED) {
                                    listOf(colors.accent.copy(alpha = 0.72f), Color(0xFF1E1B4B), Color(0xFF0F172A))
                                } else {
                                    listOf(Color(0xFF2563EB), Color(0xFF7C3AED), Color(0xFF0F172A))
                                }
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("Kestrel Original Series", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "${config.detailFrostEngine.label} · ${config.detailFrostCoverage.label} · ${config.detailFrostRadiusPx.roundToInt()}px",
                        color = Color.White.copy(alpha = 0.76f),
                        fontSize = 11.sp
                    )
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .kestrelSettingsGlass(liquid, cornerRadius = 20.dp)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Frost Engine", color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DetailFrostEngine.entries.forEach { engine ->
                        StudioFilterChip(
                            label = engine.label,
                            selected = config.detailFrostEngine == engine,
                            onClick = { KestrelSystemDeckStore.updateInterfaceCraft { it.copy(detailFrostEngine = engine) } }
                        )
                    }
                }

                Text("Render Pipeline", color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DetailRenderPipeline.entries.forEach { pipe ->
                        StudioFilterChip(
                            label = pipe.label,
                            selected = config.detailRenderPipeline == pipe,
                            onClick = { KestrelSystemDeckStore.updateInterfaceCraft { it.copy(detailRenderPipeline = pipe) } }
                        )
                    }
                }

                Text("Frost Coverage", color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DetailFrostCoverage.entries.forEach { cov ->
                        StudioFilterChip(
                            label = cov.label,
                            selected = config.detailFrostCoverage == cov,
                            onClick = { KestrelSystemDeckStore.updateInterfaceCraft { it.copy(detailFrostCoverage = cov) } }
                        )
                    }
                }

                Text("Art Source", color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DetailArtSource.entries.forEach { src ->
                        StudioFilterChip(
                            label = src.label,
                            selected = config.detailArtSource == src,
                            onClick = { KestrelSystemDeckStore.updateInterfaceCraft { it.copy(detailArtSource = src) } }
                        )
                    }
                }

                Text("Frost Tint", color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DetailFrostTint.entries.forEach { tint ->
                        StudioFilterChip(
                            label = tint.label,
                            selected = config.detailFrostTint == tint,
                            onClick = { KestrelSystemDeckStore.updateInterfaceCraft { it.copy(detailFrostTint = tint) } }
                        )
                    }
                }

                HorizontalDivider(color = colors.borderSubtle.copy(alpha = 0.45f))

                InlineToggleRow(
                    title = "Adaptive Poster Hue",
                    subtitle = "Sample dominant color from poster art to tint action controls",
                    checked = config.detailAdaptivePosterHue,
                    onCheckedChange = { v -> KestrelSystemDeckStore.updateInterfaceCraft { it.copy(detailAdaptivePosterHue = v) } }
                )

                InlineToggleRow(
                    title = "Pitch Black Detail Canvas",
                    subtitle = "Force true #000000 backdrop beneath details sheets",
                    checked = config.detailPitchBlack,
                    onCheckedChange = { v -> KestrelSystemDeckStore.updateInterfaceCraft { it.copy(detailPitchBlack = v) } }
                )

                StudioSliderBlock(
                    title = "Frost Radius",
                    subtitle = "Optical blur softness in pixels",
                    valueLabel = "${config.detailFrostRadiusPx.roundToInt()} px",
                    value = config.detailFrostRadiusPx,
                    valueRange = 0f..40f,
                    onValueChange = { v -> KestrelSystemDeckStore.updateInterfaceCraft { it.copy(detailFrostRadiusPx = v) } }
                )

                StudioSliderBlock(
                    title = "Backdrop Exposure",
                    subtitle = "Luminance gain of the background hero art",
                    valueLabel = "${(config.detailBackdropExposure * 100).roundToInt()}%",
                    value = config.detailBackdropExposure,
                    valueRange = 0.20f..1.30f,
                    onValueChange = { v -> KestrelSystemDeckStore.updateInterfaceCraft { it.copy(detailBackdropExposure = v) } }
                )
            }
        }
    }
}

@Composable
private fun DockTabOrderDialog(
    initialTabs: List<DockTabItemConfig>,
    onDismiss: () -> Unit,
    onSave: (List<DockTabItemConfig>) -> Unit
) {
    val colors = KestrelTheme.colors
    var draft by remember { mutableStateOf(initialTabs) }

    val activeTabs = draft.filter { it.visible }
    val hiddenTabs = draft.filterNot { it.visible }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceLow,
        title = {
            Text(
                text = "Arrange Dock Tabs",
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Active Tabs (${activeTabs.size})",
                    color = colors.accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                activeTabs.forEachIndexed { idx, tab ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surface)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${idx + 1}.",
                            color = colors.accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.width(22.dp)
                        )
                        Text(
                            text = tab.label,
                            color = colors.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                if (idx > 0) {
                                    val mutable = activeTabs.toMutableList()
                                    val moved = mutable.removeAt(idx)
                                    mutable.add(idx - 1, moved)
                                    draft = mutable + hiddenTabs
                                }
                            },
                            enabled = idx > 0
                        ) {
                            Icon(Icons.Outlined.ArrowUpward, "Move up", tint = colors.textSecondary, modifier = Modifier.size(16.dp))
                        }
                        IconButton(
                            onClick = {
                                if (idx < activeTabs.lastIndex) {
                                    val mutable = activeTabs.toMutableList()
                                    val moved = mutable.removeAt(idx)
                                    mutable.add(idx + 1, moved)
                                    draft = mutable + hiddenTabs
                                }
                            },
                            enabled = idx < activeTabs.lastIndex
                        ) {
                            Icon(Icons.Outlined.ArrowDownward, "Move down", tint = colors.textSecondary, modifier = Modifier.size(16.dp))
                        }
                        IconButton(
                            onClick = {
                                if (activeTabs.size > 2) {
                                    draft = draft.map {
                                        if (it.routeKey == tab.routeKey) it.copy(visible = false) else it
                                    }
                                }
                            },
                            enabled = activeTabs.size > 2
                        ) {
                            Icon(Icons.Outlined.VisibilityOff, "Hide tab", tint = colors.textMuted, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                if (hiddenTabs.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Hidden Tabs (${hiddenTabs.size})",
                        color = colors.textMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    hiddenTabs.forEach { tab ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.surface.copy(alpha = 0.55f))
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tab.label,
                                color = colors.textSecondary,
                                fontSize = 13.sp,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    draft = draft.map {
                                        if (it.routeKey == tab.routeKey) it.copy(visible = true) else it
                                    }
                                }
                            ) {
                                Icon(Icons.Outlined.Visibility, "Show tab", tint = colors.accent, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.textSecondary)
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(draft) },
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Apply Order", fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

// ============================================================================
// SHARED STUDIO PRIMITIVES
// ============================================================================

@Composable
private fun StudioPageHeader(
    title: String,
    subtitle: String,
    onBack: () -> Unit
) {
    val colors = KestrelTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(colors.surface)
                .border(1.dp, colors.borderSubtle, CircleShape)
                .clickable(onClick = onBack),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = "Back",
                tint = colors.textPrimary,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = colors.textPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                color = colors.textSecondary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StudioSectionLabel(label: String) {
    val colors = KestrelTheme.colors
    Text(
        text = label,
        color = colors.textMuted,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.1.sp,
        modifier = Modifier.padding(start = 4.dp, top = 4.dp, bottom = 6.dp)
    )
}

@Composable
private fun StudioDeckEntryCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentTint: Color,
    onClick: () -> Unit
) {
    val colors = KestrelTheme.colors
    val liquid = KestrelTheme.liquidGlass
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .kestrelSettingsGlass(liquid, cornerRadius = 20.dp)
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(accentTint.copy(alpha = 0.16f))
                .border(1.dp, accentTint.copy(alpha = 0.35f), RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = accentTint, modifier = Modifier.size(22.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                color = colors.textPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                color = colors.textSecondary,
                fontSize = 12.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(Icons.Outlined.ChevronRight, null, tint = colors.textMuted)
    }
}

@Composable
private fun StudioToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = KestrelTheme.colors
    val liquid = KestrelTheme.liquidGlass
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .kestrelSettingsGlass(liquid, cornerRadius = 20.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = colors.accent, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = colors.textSecondary, fontSize = 12.sp)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange, colors = studioSwitchColors())
    }
}

@Composable
private fun InlineToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = KestrelTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = colors.textSecondary, fontSize = 12.sp)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange, colors = studioSwitchColors())
    }
}

@Composable
private fun StudioSliderBlock(
    title: String,
    subtitle: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int = 0,
    onValueChange: (Float) -> Unit
) {
    val colors = KestrelTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = colors.textSecondary, fontSize = 11.sp)
            }
            StudioValueBadge(text = valueLabel)
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = colors.accent,
                activeTrackColor = colors.accent,
                inactiveTrackColor = colors.borderSubtle
            )
        )
    }
}

@Composable
private fun StudioOptionRadioRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = KestrelTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) colors.accent.copy(alpha = 0.14f) else colors.surface.copy(alpha = 0.5f))
            .border(
                width = 1.dp,
                color = if (selected) colors.accent.copy(alpha = 0.55f) else colors.borderSubtle.copy(alpha = 0.4f),
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = if (selected) colors.accent else colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = colors.textSecondary, fontSize = 11.sp)
        }
        if (selected) {
            Icon(Icons.Outlined.Check, null, tint = colors.accent, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun StudioFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = KestrelTheme.colors
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) colors.accent else colors.surface)
            .border(
                width = 1.dp,
                color = if (selected) colors.accent else colors.borderSubtle,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            color = if (selected) colors.onAccent else colors.textPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun StudioValueBadge(text: String) {
    val colors = KestrelTheme.colors
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(colors.accent.copy(alpha = 0.14f))
            .border(1.dp, colors.accent.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            color = colors.accent,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
    }
}

@Composable
private fun studioSwitchColors() = SwitchDefaults.colors(
    checkedThumbColor = KestrelTheme.colors.onAccent,
    checkedTrackColor = KestrelTheme.colors.accent,
    uncheckedThumbColor = KestrelTheme.colors.textSecondary,
    uncheckedTrackColor = KestrelTheme.colors.surfaceHigh,
    uncheckedBorderColor = KestrelTheme.colors.borderSubtle
)

@Composable
private fun studioTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = KestrelTheme.colors.accent,
    unfocusedBorderColor = KestrelTheme.colors.borderSubtle,
    focusedTextColor = KestrelTheme.colors.textPrimary,
    unfocusedTextColor = KestrelTheme.colors.textPrimary,
    focusedLabelColor = KestrelTheme.colors.accent,
    unfocusedLabelColor = KestrelTheme.colors.textSecondary,
    cursorColor = KestrelTheme.colors.accent
)

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
