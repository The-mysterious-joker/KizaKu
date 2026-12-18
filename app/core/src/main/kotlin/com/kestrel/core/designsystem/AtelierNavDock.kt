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
 * - Preset styles: Aura Glass (classic floating liquid dock), Dynamic Capsule (active pill with label), Edge Dock
 * - Translucent glass toggle, custom bottom margin, and corner radius multiplier
 */
@Composable
fun AtelierConfigurableNavBar(
    selectedTab: AtelierNavTabId,
    onSelectTab: (AtelierNavTabId) -> Unit,
    settings: AnisuUiRedesignSettings,
    hidden: Boolean,
    modifier: Modifier = Modifier
) {
    val atelier by KestrelAtelierStore.state.collectAsStateWithLifecycle()
    val dock = atelier.canvasDock
    val tabs = dock.visibleTabs.ifEmpty {
        listOf(
            AtelierNavTabId.HOME,
            AtelierNavTabId.SEARCH,
            AtelierNavTabId.READER,
            AtelierNavTabId.SCHEDULE,
            AtelierNavTabId.PROFILE
        )
    }
    val accent = rememberAtelierAccentColor(settings)
    val onAccent = computeOnAccent(accent)
    val haptic = LocalHapticFeedback.current

    // When using Aura Glass default preset, delegate to Kestrel's signature AnisuFloatingGlassNavBar
    // with the live user-configured tab list so Kestrel's physics glass lens works identically!
    if (dock.navBarPreset == AtelierNavBarPreset.AURA_GLASS) {
        val mappedTabs = remember(tabs) {
            tabs.map { AnisuNavTab(route = it.name.lowercase(), label = it.displayLabel, icon = it.iconVector()) }
        }
        val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)
        Box(
            modifier = modifier
                .fillMaxWidth()
                .padding(bottom = (dock.navBottomMarginDp - 14).coerceAtLeast(0).dp)
        ) {
            AnisuFloatingGlassNavBar(
                tabs = mappedTabs,
                selectedIndex = selectedIndex,
                onSelectTab = { idx ->
                    tabs.getOrNull(idx)?.let(onSelectTab)
                },
                navSettings = if (dock.translucentNav) settings.navBar else settings.navBar.copy(opacityPercent = 95),
                blurSettings = settings.frostedBlur,
                colorSwatch = settings.colorSwatch,
                hidden = hidden,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
        return
    }

    val isEdgeDock = dock.navBarPreset == AtelierNavBarPreset.EDGE_DOCK
    val cornerDp = if (isEdgeDock) {
        0.dp
    } else {
        (30f * dock.radiusMultiplier).coerceIn(14f, 38f).dp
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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(if (isEdgeDock) 0.dp else 18.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
                    .clip(shape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF171B24).copy(alpha = barAlpha),
                                Color(0xFF0E1117).copy(alpha = (barAlpha + 0.08f).coerceAtMost(0.98f))
                            )
                        )
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.24f),
                                Color.White.copy(alpha = 0.06f)
                            )
                        ),
                        shape = shape
                    )
                    .padding(horizontal = 8.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                val compactMode = tabs.size >= 6
                tabs.forEach { tab ->
                    val isSelected = tab == selectedTab
                    val interaction = remember { MutableInteractionSource() }
                    Row(
                        modifier = Modifier
                            .then(if (isSelected && !compactMode) Modifier else Modifier.weight(1f, fill = false))
                            .height(44.dp)
                            .animateContentSize(
                                animationSpec = spring(
                                    dampingRatio = 0.72f,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            )
                            .clip(CircleShape)
                            .background(if (isSelected) accent else Color.Transparent)
                            .clickable(
                                interactionSource = interaction,
                                indication = null
                            ) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectTab(tab)
                            }
                            .padding(
                                horizontal = when {
                                    isSelected && compactMode -> 11.dp
                                    isSelected -> 16.dp
                                    compactMode -> 9.dp
                                    else -> 12.dp
                                }
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = tab.iconVector(),
                            contentDescription = tab.displayLabel,
                            tint = if (isSelected) onAccent else Color.White.copy(alpha = 0.66f),
                            modifier = Modifier.size(if (compactMode) 20.dp else 22.dp)
                        )
                        if (isSelected && dock.navBarPreset == AtelierNavBarPreset.DYNAMIC_CAPSULE) {
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = tab.displayLabel,
                                color = onAccent,
                                fontSize = if (compactMode) 11.5.sp else 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Clip
                            )
                        }
                    }
                }
            }
        }
    }
}
