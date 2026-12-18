// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.core.designsystem

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kestrel.core.preferences.AtelierNavBarPreset
import com.kestrel.core.preferences.AtelierNavTabId
import com.kestrel.core.preferences.KestrelAtelierStore
import com.kestrel.domain.model.AnisuUiRedesignSettings
import com.kestrel.domain.model.NavBarStyleMode

fun AtelierNavTabId.iconVector(): ImageVector = when (this) {
    AtelierNavTabId.HOME -> Icons.Rounded.Home
    AtelierNavTabId.SEARCH -> Icons.Rounded.Search
    AtelierNavTabId.READER -> Icons.Rounded.AutoStories
    AtelierNavTabId.SCHEDULE -> Icons.Rounded.CalendarMonth
    AtelierNavTabId.PROFILE -> Icons.Rounded.Person
    AtelierNavTabId.EXTENSIONS -> Icons.Rounded.Extension
    AtelierNavTabId.IPTV -> Icons.Rounded.LiveTv
    AtelierNavTabId.MUSIC -> Icons.Rounded.MusicNote
}

/**
 * Live configurable Aura Glass bottom navigation dock honoring:
 * - User-enabled & reordered tabs (Home, Search, Reader, Schedule, Profile + optional Extensions, IPTV, Music)
 * - Global [NavBarStyleMode] presets (Always Compact, Classic, Hikari, Dark Neon Lens, Bounce, Neon Wave, Spotlight, Floating Button, Adaptive)
 * - Dock Forge presets (Dynamic Capsule, Edge Dock) when using liquid glass styles
 * - Translucent glass toggle, custom bottom margin, and corner radius multiplier
 */
@Composable
fun AtelierConfigurableNavBar(
    selectedTab: AtelierNavTabId,
    onSelectTab: (AtelierNavTabId) -> Unit,
    settings: AnisuUiRedesignSettings,
    hidden: Boolean,
    modifier: Modifier = Modifier,
    navBarStyle: NavBarStyleMode = NavBarStyleMode.ADAPTIVE,
    navBarGlassGlow: Boolean = true
) {
    val atelier by KestrelAtelierStore.state.collectAsStateWithLifecycle()
    val dock = atelier.canvasDock
    val themeColors = KestrelTheme.colors
    val isLight = themeColors.isLightTheme
    val barScale = dock.navBarScale.coerceIn(0.75f, 1.35f)
    val tabs = dock.visibleTabs.ifEmpty {
        listOf(
            AtelierNavTabId.HOME,
            AtelierNavTabId.SEARCH,
            AtelierNavTabId.READER,
            AtelierNavTabId.SCHEDULE,
            AtelierNavTabId.PROFILE
        )
    }
    val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)
    val accent = rememberAtelierAccentColor(settings)
    val onAccent = computeOnAccent(accent)
    val haptic = LocalHapticFeedback.current

    // Route custom stylized nav bar modes (Classic, Dark Neon Lens, Bounce, Neon Wave, Spotlight, Floating Button)
    if (navBarStyle == NavBarStyleMode.CLASSIC ||
        navBarStyle == NavBarStyleMode.DARK_NEON_LENS ||
        navBarStyle == NavBarStyleMode.BOUNCE ||
        navBarStyle == NavBarStyleMode.NEON_WAVE ||
        navBarStyle == NavBarStyleMode.SPOTLIGHT ||
        navBarStyle == NavBarStyleMode.FLOATING_BUTTON
    ) {
        val dockItems = remember(tabs) {
            tabs.map { tab ->
                val icon = tab.iconVector()
                GlassDockItem(
                    id = tab.name.lowercase(),
                    label = tab.displayLabel,
                    icon = icon,
                    selectedIcon = icon
                )
            }
        }
        val shouldHide = hidden && settings.navBar.hideOnScrollDown && navBarStyle != NavBarStyleMode.CLASSIC
        AnimatedVisibility(
            visible = !shouldHide,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = modifier
        ) {
            StyledBottomNavBar(
                items = dockItems,
                selectedIndex = selectedIndex,
                onSelect = { idx -> tabs.getOrNull(idx)?.let(onSelectTab) },
                style = navBarStyle,
                glassGlow = navBarGlassGlow,
                barScale = barScale,
                bottomPadding = dock.navBottomMarginDp.coerceIn(0, 32).dp,
                modifier = Modifier.navigationBarsPadding()
            )
        }
        return
    }

    // Floating liquid glass pill (Aura Glass, Always Compact, Always Expanded, Adaptive, or Hikari)
    val useFloatingLiquidGlass = navBarStyle == NavBarStyleMode.ALWAYS_COMPACT ||
        navBarStyle == NavBarStyleMode.ALWAYS_EXPANDED ||
        navBarStyle == NavBarStyleMode.ADAPTIVE ||
        dock.navBarPreset == AtelierNavBarPreset.AURA_GLASS

    if (useFloatingLiquidGlass &&
        dock.navBarPreset != AtelierNavBarPreset.DYNAMIC_CAPSULE &&
        dock.navBarPreset != AtelierNavBarPreset.EDGE_DOCK
    ) {
        val mappedTabs = remember(tabs) {
            tabs.map { AnisuNavTab(route = it.name.lowercase(), label = it.displayLabel, icon = it.iconVector()) }
        }
        val effectiveHidden = if (navBarStyle == NavBarStyleMode.ALWAYS_EXPANDED || navBarStyle == NavBarStyleMode.ALWAYS_COMPACT) {
            false
        } else {
            hidden
        }
        val mergedNavSettings = settings.navBar.copy(
            barScale = if (navBarStyle == NavBarStyleMode.ALWAYS_COMPACT) (barScale * 0.90f).coerceAtLeast(0.75f) else barScale,
            bottomMarginDp = dock.navBottomMarginDp.coerceIn(0, 32),
            opacityPercent = if (dock.translucentNav) settings.navBar.opacityPercent else 95,
            hikariIndicatorStyle = settings.navBar.hikariIndicatorStyle ||
                navBarStyle == NavBarStyleMode.HIKARI ||
                dock.navBarPreset == AtelierNavBarPreset.HIKARI
        )
        Box(modifier = modifier.fillMaxWidth()) {
            AnisuFloatingGlassNavBar(
                tabs = mappedTabs,
                selectedIndex = selectedIndex,
                onSelectTab = { idx ->
                    tabs.getOrNull(idx)?.let(onSelectTab)
                },
                navSettings = mergedNavSettings,
                blurSettings = settings.frostedBlur,
                colorSwatch = settings.colorSwatch,
                hidden = effectiveHidden,
                compactMode = navBarStyle == NavBarStyleMode.ALWAYS_COMPACT,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
        return
    }

    val isHikari = navBarStyle == NavBarStyleMode.HIKARI || dock.navBarPreset == AtelierNavBarPreset.HIKARI
    val isEdgeDock = !isHikari && dock.navBarPreset == AtelierNavBarPreset.EDGE_DOCK
    val cornerDp = if (isEdgeDock) {
        0.dp
    } else {
        (30f * dock.radiusMultiplier * barScale).coerceIn(14f, 38f).dp
    }
    val barAlpha = if (dock.translucentNav) {
        (settings.navBar.opacityPercent.coerceIn(55, 92) / 100f)
    } else {
        0.96f
    }
    val bottomPadding by animateDpAsState(
        targetValue = if (isEdgeDock) 0.dp else dock.navBottomMarginDp.coerceIn(0, 32).dp,
        label = "nav_margin"
    )

    AnimatedVisibility(
        visible = !hidden,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(
                    horizontal = if (isEdgeDock) 0.dp else 14.dp,
                    vertical = bottomPadding
                ),
            contentAlignment = Alignment.Center
        ) {
            val shape = if (isEdgeDock) {
                RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
            } else {
                RoundedCornerShape(cornerDp)
            }
            val barGradientColors = when {
                isHikari -> listOf(
                    Color(0xFF151924).copy(alpha = (barAlpha + 0.08f).coerceAtMost(0.96f)),
                    Color(0xFF0B0E15).copy(alpha = (barAlpha + 0.12f).coerceAtMost(0.98f))
                )
                isLight -> listOf(
                    themeColors.surfaceLow.copy(alpha = (barAlpha + 0.12f).coerceAtMost(0.98f)),
                    themeColors.surface.copy(alpha = (barAlpha + 0.14f).coerceAtMost(0.98f))
                )
                else -> listOf(
                    Color(0xFF171B24).copy(alpha = barAlpha),
                    Color(0xFF0E1117).copy(alpha = (barAlpha + 0.08f).coerceAtMost(0.98f))
                )
            }
            val borderColors = if (isLight && !isHikari) {
                listOf(themeColors.borderStrong, themeColors.borderSubtle)
            } else {
                listOf(Color.White.copy(alpha = 0.24f), Color.White.copy(alpha = 0.06f))
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(if (isEdgeDock) 0.dp else 18.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
                    .clip(shape)
                    .background(Brush.verticalGradient(colors = barGradientColors))
                    .border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(colors = borderColors),
                        shape = shape
                    )
                    .padding(horizontal = (8f * barScale).dp, vertical = (7f * barScale).dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                val compactMode = tabs.size >= 6
                val itemHeightDp = (44f * barScale).dp
                val iconSizeDp = ((if (compactMode) 20f else 22f) * barScale).dp
                tabs.forEach { tab ->
                    val isSelected = tab == selectedTab
                    val interaction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .then(if (isSelected && !compactMode && dock.navBarPreset == AtelierNavBarPreset.DYNAMIC_CAPSULE && !isHikari) Modifier else Modifier.weight(1f))
                            .height(itemHeightDp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isHikari && isSelected -> Color.White.copy(alpha = 0.10f)
                                    isSelected -> accent
                                    else -> Color.Transparent
                                }
                            )
                            .clickable(
                                interactionSource = interaction,
                                indication = null
                            ) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectTab(tab)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            modifier = Modifier
                                .animateContentSize(
                                    animationSpec = spring(
                                        dampingRatio = 0.72f,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )
                                .padding(
                                    horizontal = when {
                                        isSelected && compactMode -> (11f * barScale).dp
                                        isSelected -> (14f * barScale).dp
                                        compactMode -> (8f * barScale).dp
                                        else -> (10f * barScale).dp
                                    }
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = tab.iconVector(),
                                contentDescription = tab.displayLabel,
                                tint = when {
                                    isHikari && isSelected -> Color.White
                                    isHikari -> Color.White.copy(alpha = 0.56f)
                                    isSelected -> onAccent
                                    isLight -> themeColors.textSecondary
                                    else -> Color.White.copy(alpha = 0.66f)
                                },
                                modifier = Modifier.size(iconSizeDp)
                            )
                            if (isSelected && dock.navBarPreset == AtelierNavBarPreset.DYNAMIC_CAPSULE && !isHikari) {
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = tab.displayLabel,
                                    color = onAccent,
                                    fontSize = ((if (compactMode) 11.5f else 13f) * barScale.coerceIn(0.85f, 1.15f)).sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Clip
                                )
                            }
                        }
                        if (isHikari && isSelected) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = (3f * barScale).dp)
                                    .width((24f * barScale).dp)
                                    .height((3f * barScale.coerceIn(0.85f, 1.2f)).dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                            )
                        }
                    }
                }
            }
        }
    }
}
