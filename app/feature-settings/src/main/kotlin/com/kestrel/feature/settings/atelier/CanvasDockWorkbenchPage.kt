// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.settings.atelier

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.RoundedCorner
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.ViewDay
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kestrel.core.designsystem.AnisuFrostedTopBar
import com.kestrel.core.designsystem.KestrelTheme
import com.kestrel.core.designsystem.WithoutPlatformOverscroll
import com.kestrel.core.designsystem.atelierIconShapeFor
import com.kestrel.core.designsystem.computeOnAccent
import com.kestrel.core.designsystem.iconVector
import com.kestrel.core.designsystem.rememberAtelierAccentColor
import com.kestrel.core.preferences.AtelierCarouselPreset
import com.kestrel.core.preferences.AtelierHistoryCardPreset
import com.kestrel.core.preferences.AtelierIconShape
import com.kestrel.core.preferences.AtelierNavBarPreset
import com.kestrel.core.preferences.AtelierNavTabId
import com.kestrel.core.preferences.AtelierSettingsTilePreset
import com.kestrel.core.preferences.KestrelAtelierStore
import com.kestrel.core.preferences.defaultAtelierHiddenTabs
import com.kestrel.core.preferences.defaultAtelierVisibleTabs
import com.kestrel.domain.model.AnisuUiRedesignSettings
import kotlin.math.roundToInt

/**
 * Dock & Interface Forge:
 * - Bottom Navigation Bar Tab Manager: enable/disable optional Extensions, IPTV, and Music tabs
 *   (all 3 hidden by default until user adds them!), plus reorder visible tabs live.
 * - Dock Style (Aura Glass / Dynamic Capsule / Edge Dock), Translucency & Bottom Margin.
 * - Resume Shelf, Hero Carousel Style & Motion, Settings Surface Style & 14 Icon Shapes.
 * - Immersive Fullscreen, Reduce Motion, Glow/Radius/Blur/Roundness/Speed multipliers.
 */
@Composable
fun CanvasDockWorkbenchPage(
    settings: AnisuUiRedesignSettings,
    onOpenPosterShowcase: () -> Unit,
    onOpenTitleStage: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val atelier by KestrelAtelierStore.state.collectAsStateWithLifecycle()
    val dock = atelier.canvasDock
    val accent = rememberAtelierAccentColor(settings)
    val onAccent = computeOnAccent(accent)

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        AnisuFrostedTopBar(
            title = "Dock & Interface Forge",
            subtitle = "Navigation tabs (Extensions, IPTV, Music), shapes & glass depth",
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AtelierSectionHeader("Active Bottom Dock Tabs (${dock.visibleTabs.size})")
                        TextButton(
                            onClick = {
                                KestrelAtelierStore.updateCanvasDock {
                                    it.copy(
                                        visibleTabs = defaultAtelierVisibleTabs(),
                                        hiddenTabs = defaultAtelierHiddenTabs()
                                    )
                                }
                            }
                        ) {
                            Icon(Icons.Rounded.RestartAlt, null, tint = accent, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Reset", color = accent, fontSize = 12.sp)
                        }
                    }
                }

                item {
                    AtelierCardGroup {
                        dock.visibleTabs.forEachIndexed { idx, tab ->
                            if (idx > 0) AtelierRowDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AtelierPrefixIcon(icon = tab.iconVector(), accent = accent, sizeDp = 36.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(tab.displayLabel, color = KestrelTheme.colors.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = if (tab.isOptionalExtra) "Optional quick tab · Direct access" else "Core navigation tab",
                                        color = KestrelTheme.colors.textSecondary,
                                        fontSize = 11.5.sp
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (idx > 0) {
                                            KestrelAtelierStore.updateCanvasDock { cfg ->
                                                val list = cfg.visibleTabs.toMutableList()
                                                val moved = list.removeAt(idx)
                                                list.add(idx - 1, moved)
                                                cfg.copy(visibleTabs = list)
                                            }
                                        }
                                    },
                                    enabled = idx > 0
                                ) {
                                    Icon(
                                        Icons.Rounded.ArrowUpward,
                                        "Move up",
                                        tint = if (idx > 0) KestrelTheme.colors.textPrimary else KestrelTheme.colors.textMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (idx < dock.visibleTabs.lastIndex) {
                                            KestrelAtelierStore.updateCanvasDock { cfg ->
                                                val list = cfg.visibleTabs.toMutableList()
                                                val moved = list.removeAt(idx)
                                                list.add(idx + 1, moved)
                                                cfg.copy(visibleTabs = list)
                                            }
                                        }
                                    },
                                    enabled = idx < dock.visibleTabs.lastIndex
                                ) {
                                    Icon(
                                        Icons.Rounded.ArrowDownward,
                                        "Move down",
                                        tint = if (idx < dock.visibleTabs.lastIndex) KestrelTheme.colors.textPrimary else KestrelTheme.colors.textMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                if (tab != AtelierNavTabId.HOME && dock.visibleTabs.size > 2) {
                                    IconButton(
                                        onClick = {
                                            KestrelAtelierStore.updateCanvasDock { cfg ->
                                                cfg.copy(
                                                    visibleTabs = cfg.visibleTabs - tab,
                                                    hiddenTabs = (cfg.hiddenTabs + tab).distinct()
                                                )
                                            }
                                        }
                                    ) {
                                        Icon(
                                            Icons.Rounded.RemoveCircleOutline,
                                            "Hide tab",
                                            tint = Color(0xFFFF8A80),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (dock.hiddenTabs.isNotEmpty()) {
                    item { AtelierSectionHeader("Available Optional Tabs (Hidden by Default)") }

                    item {
                        AtelierCardGroup {
                            dock.hiddenTabs.forEachIndexed { idx, tab ->
                                if (idx > 0) AtelierRowDivider()
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            KestrelAtelierStore.updateCanvasDock { cfg ->
                                                cfg.copy(
                                                    visibleTabs = (cfg.visibleTabs + tab).distinct(),
                                                    hiddenTabs = cfg.hiddenTabs - tab
                                                )
                                            }
                                        }
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AtelierPrefixIcon(icon = tab.iconVector(), accent = accent, sizeDp = 36.dp)
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(tab.displayLabel, color = KestrelTheme.colors.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            text = when (tab) {
                                                AtelierNavTabId.EXTENSIONS -> "Pin Extensions & Repositories directly to bottom dock"
                                                AtelierNavTabId.IPTV -> "Pin live IPTV channels directly from Profile to dock"
                                                AtelierNavTabId.MUSIC -> "Pin Aura Music player directly from Profile to dock"
                                                else -> "Tap to add back to bottom dock"
                                            },
                                            color = KestrelTheme.colors.textSecondary,
                                            fontSize = 11.5.sp
                                        )
                                    }
                                    Icon(Icons.Rounded.AddCircleOutline, "Add tab", tint = accent, modifier = Modifier.size(22.dp))
                                }
                            }
                        }
                    }
                }

                item { AtelierSectionHeader("Dock Style & Layout Studios") }

                item {
                    AtelierCardGroup {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Navigation Bar Style", color = KestrelTheme.colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(8.dp))
                            AtelierSegmentedBar(
                                options = AtelierNavBarPreset.entries.map { it to it.displayLabel },
                                selected = dock.navBarPreset,
                                accent = accent,
                                onSelect = { preset ->
                                    KestrelAtelierStore.updateCanvasDock { it.copy(navBarPreset = preset) }
                                }
                            )
                        }
                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Rounded.BlurOn,
                            title = "Translucent Glass Dock",
                            subtitle = "Blend floating bottom dock softly over artwork",
                            checked = dock.translucentNav,
                            accent = accent,
                            onCheckedChange = { v -> KestrelAtelierStore.updateCanvasDock { it.copy(translucentNav = v) } }
                        )
                        AtelierRowDivider()
                        AtelierSliderRow(
                            icon = Icons.Rounded.ViewDay,
                            title = "Dock Bottom Lift",
                            subtitle = "Vertical margin above system gesture bar",
                            value = dock.navBottomMarginDp.toFloat(),
                            valueRange = 0f..32f,
                            displayValue = "${dock.navBottomMarginDp} dp",
                            accent = accent,
                            onValueChange = { raw ->
                                KestrelAtelierStore.updateCanvasDock { it.copy(navBottomMarginDp = raw.roundToInt()) }
                            }
                        )
                        AtelierRowDivider()
                        AtelierNavigationRow(
                            icon = Icons.Rounded.Style,
                            title = "Poster Frame Tuner",
                            subtitle = "Live provider posters, card presets, scale & aspect ratio",
                            accent = accent,
                            onClick = onOpenPosterShowcase
                        )
                        AtelierRowDivider()
                        AtelierNavigationRow(
                            icon = Icons.Rounded.Layers,
                            title = "Detail Stage Designer",
                            subtitle = "Drag layout, tab order, action icon size & shape, backdrop blur",
                            accent = accent,
                            onClick = onOpenTitleStage
                        )
                    }
                }

                item { AtelierSectionHeader("Components & 14 Icon Shapes") }

                item {
                    AtelierCardGroup {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Resume Shelf Card Style", color = KestrelTheme.colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(8.dp))
                            AtelierSegmentedBar(
                                options = AtelierHistoryCardPreset.entries.map { it to it.displayLabel },
                                selected = dock.resumeCardPreset,
                                accent = accent,
                                onSelect = { p -> KestrelAtelierStore.updateCanvasDock { it.copy(resumeCardPreset = p) } }
                            )
                            Spacer(Modifier.height(14.dp))
                            Text("Featured Hero Stage Style", color = KestrelTheme.colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(8.dp))
                            AtelierSegmentedBar(
                                options = AtelierCarouselPreset.entries.map { it to it.displayLabel },
                                selected = dock.carouselPreset,
                                accent = accent,
                                onSelect = { p -> KestrelAtelierStore.updateCanvasDock { it.copy(carouselPreset = p) } }
                            )
                            Spacer(Modifier.height(14.dp))
                            Text("Settings Surface Style", color = KestrelTheme.colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(8.dp))
                            AtelierSegmentedBar(
                                options = AtelierSettingsTilePreset.entries.map { it to it.displayLabel },
                                selected = dock.settingsTilePreset,
                                accent = accent,
                                onSelect = { p -> KestrelAtelierStore.updateCanvasDock { it.copy(settingsTilePreset = p) } }
                            )
                            Spacer(Modifier.height(14.dp))
                            Text("Prefix Icon Container Shape", color = KestrelTheme.colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AtelierIconShape.entries.forEach { shapeOption ->
                                    val selected = shapeOption == dock.prefixIconShape
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (selected) accent.copy(alpha = 0.18f) else KestrelTheme.colors.surface)
                                            .border(
                                                1.dp,
                                                if (selected) accent else KestrelTheme.colors.borderSubtle,
                                                RoundedCornerShape(12.dp)
                                            )
                                            .clickable {
                                                KestrelAtelierStore.updateCanvasDock { it.copy(prefixIconShape = shapeOption) }
                                            }
                                            .padding(horizontal = 10.dp, vertical = 8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(atelierIconShapeFor(shapeOption))
                                                .background(if (selected) accent else KestrelTheme.colors.surfaceHigh),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(if (selected) onAccent else KestrelTheme.colors.textPrimary)
                                            )
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = shapeOption.displayLabel,
                                            color = KestrelTheme.colors.textPrimary,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Rounded.History,
                            title = "Show Continue Watching Shelf",
                            subtitle = "Display quick resume strip on Home screen",
                            checked = dock.showResumeShelf,
                            accent = accent,
                            onCheckedChange = { v -> KestrelAtelierStore.updateCanvasDock { it.copy(showResumeShelf = v) } }
                        )
                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Rounded.ViewCarousel,
                            title = "Hero Auto-Scroll Motion",
                            subtitle = "Smoothly advance featured titles in hero carousel",
                            checked = dock.carouselMotion,
                            accent = accent,
                            onCheckedChange = { v -> KestrelAtelierStore.updateCanvasDock { it.copy(carouselMotion = v) } }
                        )
                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Rounded.Fullscreen,
                            title = "Immersive Fullscreen Mode",
                            subtitle = "Hide system status and navigation bars edge-to-edge",
                            checked = dock.immersiveFullscreen,
                            accent = accent,
                            onCheckedChange = { v -> KestrelAtelierStore.updateCanvasDock { it.copy(immersiveFullscreen = v) } }
                        )
                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Rounded.Animation,
                            title = "Reduce Interface Animations",
                            subtitle = "Snappier transitions with minimal motion overhead",
                            checked = dock.disableAnimations,
                            accent = accent,
                            onCheckedChange = { v -> KestrelAtelierStore.updateCanvasDock { it.copy(disableAnimations = v) } }
                        )
                    }
                }

                item { AtelierSectionHeader("Glass, Geometry & Tempo Multipliers") }

                item {
                    AtelierCardGroup {
                        AtelierSliderRow(
                            icon = Icons.Rounded.BrightnessHigh,
                            title = "Ambient Glow Multiplier",
                            subtitle = "Intensity of Aura Glass highlight bloom",
                            value = dock.glowMultiplier,
                            valueRange = 0f..1.6f,
                            displayValue = "${(dock.glowMultiplier * 100).roundToInt()}%",
                            accent = accent,
                            onValueChange = { v -> KestrelAtelierStore.updateCanvasDock { it.copy(glowMultiplier = v) } }
                        )
                        AtelierRowDivider()
                        AtelierSliderRow(
                            icon = Icons.Rounded.RoundedCorner,
                            title = "Corner Radius Multiplier",
                            subtitle = "Global curve scale for panels, pills & sheets",
                            value = dock.radiusMultiplier,
                            valueRange = 0.5f..1.5f,
                            displayValue = "${(dock.radiusMultiplier * 100).roundToInt()}%",
                            accent = accent,
                            onValueChange = { v -> KestrelAtelierStore.updateCanvasDock { it.copy(radiusMultiplier = v) } }
                        )
                        AtelierRowDivider()
                        AtelierSliderRow(
                            icon = Icons.Rounded.BlurOn,
                            title = "Backdrop Blur Multiplier",
                            subtitle = "Strength of frosted blur across detail stages",
                            value = dock.blurMultiplier,
                            valueRange = 0.5f..1.6f,
                            displayValue = "${(dock.blurMultiplier * 100).roundToInt()}%",
                            accent = accent,
                            onValueChange = { v -> KestrelAtelierStore.updateCanvasDock { it.copy(blurMultiplier = v) } }
                        )
                        AtelierRowDivider()
                        AtelierSliderRow(
                            icon = Icons.Rounded.CropSquare,
                            title = "Poster Card Roundness",
                            subtitle = "Corner curvature of catalog poster frames",
                            value = dock.cardRoundnessDp.toFloat(),
                            valueRange = 4f..28f,
                            displayValue = "${dock.cardRoundnessDp} dp",
                            accent = accent,
                            onValueChange = { v -> KestrelAtelierStore.updateCanvasDock { it.copy(cardRoundnessDp = v.roundToInt()) } }
                        )
                        AtelierRowDivider()
                        AtelierSliderRow(
                            icon = Icons.Rounded.Speed,
                            title = "Transition Tempo",
                            subtitle = "Animation duration scale across screens",
                            value = dock.animationSpeedMultiplier,
                            valueRange = 0.5f..1.5f,
                            displayValue = String.format("%.2fx", dock.animationSpeedMultiplier),
                            accent = accent,
                            onValueChange = { v -> KestrelAtelierStore.updateCanvasDock { it.copy(animationSpeedMultiplier = v) } }
                        )
                    }
                }
            }
        }
    }
}
