// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.StayCurrentPortrait
import androidx.compose.material.icons.outlined.ViewQuilt
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kestrel.core.designsystem.AnisuFrostedCard
import com.kestrel.core.designsystem.AnisuFrostedTopBar
import com.kestrel.core.designsystem.KestrelTheme
import com.kestrel.core.preferences.KestrelAppUiStyleStore
import com.kestrel.core.preferences.KestrelDetailUiStyle
import com.kestrel.core.preferences.KestrelDownloadScreenStyle
import com.kestrel.core.preferences.KestrelLandscapePlayerStyle
import com.kestrel.core.preferences.KestrelPortraitPlayerStyle
import com.kestrel.core.preferences.KestrelProgressSliderStyle
import com.kestrel.domain.model.AnisuUiRedesignSettings

/**
 * Settings > Appearance > App UI Style folder screen.
 * Centralizes every new Detail Page style, Vertical Episode List toggle, Landscape Player UI style,
 * Portrait Player UI style, Progress Slider style, Separate Player Menu toggles, Download Screen style,
 * and Anime4K default profile — all synchronized with KizaKu's live theme & colors.
 */
@Composable
fun AppUiStyleSettingsPage(
    uiSettings: AnisuUiRedesignSettings,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KestrelTheme.colors
    val styleState by KestrelAppUiStyleStore.state.collectAsState()
    val topPad = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 76.dp

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = topPad, start = 16.dp, end = 16.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Detail Page Style
            item {
                FolderSectionHeader("DETAIL PAGE STYLE", Icons.Outlined.ViewQuilt)
                AnisuFrostedCard(blurSettings = uiSettings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        KestrelDetailUiStyle.entries.forEach { style ->
                            StyleRadioOptionRow(
                                title = style.displayName,
                                subtitle = style.subtitle,
                                selected = styleState.detailUiStyle == style,
                                onClick = { KestrelAppUiStyleStore.update { it.copy(detailUiStyle = style) } }
                            )
                        }
                        HorizontalDivider(color = colors.borderSubtle, modifier = Modifier.padding(vertical = 4.dp))
                        StyleToggleRow(
                            title = "Vertical Episode List",
                            subtitle = "Show stacked poster episode cards on both new detail pages",
                            checked = styleState.verticalEpisodeList,
                            onCheckedChange = { enabled ->
                                KestrelAppUiStyleStore.update { it.copy(verticalEpisodeList = enabled) }
                            }
                        )
                    }
                }
            }

            // 2. Landscape Player UI Style
            item {
                FolderSectionHeader("LANDSCAPE PLAYER UI STYLE", Icons.Outlined.PlayCircleOutline)
                AnisuFrostedCard(blurSettings = uiSettings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        KestrelLandscapePlayerStyle.entries.forEach { style ->
                            StyleRadioOptionRow(
                                title = style.displayName,
                                subtitle = style.subtitle,
                                selected = styleState.landscapePlayerStyle == style,
                                onClick = { KestrelAppUiStyleStore.update { it.copy(landscapePlayerStyle = style) } }
                            )
                        }
                        HorizontalDivider(color = colors.borderSubtle, modifier = Modifier.padding(vertical = 4.dp))
                        Text("Progress Slider Style", style = MaterialTheme.typography.labelMedium, color = colors.textMuted, modifier = Modifier.padding(horizontal = 8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)) {
                            KestrelProgressSliderStyle.entries.forEach { slider ->
                                val active = styleState.progressSliderStyle == slider
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (active) colors.accent else colors.surface,
                                    border = BorderStroke(1.dp, if (active) colors.accent else colors.borderSubtle),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { KestrelAppUiStyleStore.update { it.copy(progressSliderStyle = slider) } }
                                ) {
                                    Text(
                                        text = slider.displayName,
                                        color = if (active) colors.onAccent else colors.textSecondary,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(vertical = 9.dp),
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Portrait Player Style
            item {
                FolderSectionHeader("PORTRAIT PLAYER STYLE", Icons.Outlined.StayCurrentPortrait)
                AnisuFrostedCard(blurSettings = uiSettings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        KestrelPortraitPlayerStyle.entries.forEach { style ->
                            StyleRadioOptionRow(
                                title = style.displayName,
                                subtitle = style.subtitle,
                                selected = styleState.portraitPlayerStyle == style,
                                onClick = { KestrelAppUiStyleStore.update { it.copy(portraitPlayerStyle = style) } }
                            )
                        }
                    }
                }
            }

            // 4. Separate Player Menus
            item {
                FolderSectionHeader("DEDICATED PLAYER MENUS", Icons.Outlined.Palette)
                AnisuFrostedCard(blurSettings = uiSettings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        StyleToggleRow(
                            title = "Separate Audio Menu",
                            subtitle = "Tapping Audio opens audio tracks, Hindi Dub & volume boost only",
                            checked = styleState.separateAudioMenu,
                            onCheckedChange = { v -> KestrelAppUiStyleStore.update { it.copy(separateAudioMenu = v) } }
                        )
                        HorizontalDivider(color = colors.borderSubtle)
                        StyleToggleRow(
                            title = "Separate Subtitle Menu",
                            subtitle = "Dedicated Source / Embedded / Online subtitle search drawer",
                            checked = styleState.separateSubtitleMenu,
                            onCheckedChange = { v -> KestrelAppUiStyleStore.update { it.copy(separateSubtitleMenu = v) } }
                        )
                        HorizontalDivider(color = colors.borderSubtle)
                        StyleToggleRow(
                            title = "Poster Episode List in Player",
                            subtitle = "Show 16:9 episode thumbnails, ratings & runtime in player drawer",
                            checked = styleState.posterEpisodeListInPlayer,
                            onCheckedChange = { v -> KestrelAppUiStyleStore.update { it.copy(posterEpisodeListInPlayer = v) } }
                        )
                        HorizontalDivider(color = colors.borderSubtle)
                        StyleToggleRow(
                            title = "Enhanced Sources Drawer",
                            subtitle = "Provider filter chips & Playing badge in server picker",
                            checked = styleState.enhancedSourcesDrawer,
                            onCheckedChange = { v -> KestrelAppUiStyleStore.update { it.copy(enhancedSourcesDrawer = v) } }
                        )
                    }
                }
            }

            // 5. Download Screen Style
            item {
                FolderSectionHeader("DOWNLOAD SCREEN STYLE", Icons.Outlined.Download)
                AnisuFrostedCard(blurSettings = uiSettings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        KestrelDownloadScreenStyle.entries.forEach { style ->
                            StyleRadioOptionRow(
                                title = style.displayName,
                                subtitle = style.subtitle,
                                selected = styleState.downloadScreenStyle == style,
                                onClick = { KestrelAppUiStyleStore.update { it.copy(downloadScreenStyle = style) } }
                            )
                        }
                    }
                }
            }

            // 6. Reset Action
            item {
                OutlinedButton(
                    onClick = { KestrelAppUiStyleStore.reset() },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, colors.borderStrong),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.Refresh, null, tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                    Text("  Reset App UI Style Defaults", color = colors.textPrimary, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        AnisuFrostedTopBar(
            title = "App UI Style",
            onBack = onBack,
            blurSettings = uiSettings.frostedBlur
        )
    }
}

@Composable
private fun FolderSectionHeader(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    val colors = KestrelTheme.colors
    Row(
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(icon, null, tint = colors.accent, modifier = Modifier.size(15.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = colors.textMuted
        )
    }
}

@Composable
private fun StyleRadioOptionRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = KestrelTheme.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) colors.accentDim else colors.surface,
        border = BorderStroke(1.dp, if (selected) colors.accent else colors.borderSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = colors.textPrimary, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                Text(subtitle, color = colors.textSecondary, style = MaterialTheme.typography.labelSmall)
            }
            RadioButton(
                selected = selected,
                onClick = onClick,
                colors = RadioButtonDefaults.colors(selectedColor = colors.accent, unselectedColor = colors.textMuted)
            )
        }
    }
}

@Composable
private fun StyleToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = KestrelTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = colors.textPrimary, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
            Text(subtitle, color = colors.textSecondary, style = MaterialTheme.typography.labelSmall)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = colors.accent, checkedThumbColor = colors.onAccent)
        )
    }
}
