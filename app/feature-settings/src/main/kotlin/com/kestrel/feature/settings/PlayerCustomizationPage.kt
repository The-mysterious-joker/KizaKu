// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.Cast
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Forward10
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PictureInPictureAlt
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Replay10
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kestrel.core.designsystem.AnisuFrostedTopBar
import com.kestrel.core.designsystem.KestrelTheme
import com.kestrel.domain.model.FrostedBlurSettings
import com.kestrel.domain.model.PlayerCustomizationSettings
import com.kestrel.domain.model.PlayerIconSlot
import kotlin.math.roundToInt

/**
 * Dedicated Aura Glass Icon Lab / Player UI Customizer page.
 * Cinema Console and Reading Studio now have their own top-level rows in Playback & Player.
 * Uses Kestrel's transparent canvas over AnisuAmbientCirclesBackground, AnisuFrostedTopBar,
 * AnisuFrostedCard, and dynamic Kestrel theme accent.
 */
@Composable
fun PlayerCustomizationPage(
    initialSettings: PlayerCustomizationSettings,
    onBack: () -> Unit,
    onApplyChanges: (PlayerCustomizationSettings) -> Unit,
    onResetToDefault: () -> Unit,
    onOpenIconCreator: (PlayerIconSlot, PlayerCustomizationSettings) -> Unit,
    blurSettings: FrostedBlurSettings = FrostedBlurSettings.PixelOsDefault,
    accent: Color = KestrelTheme.colors.accent,
    onAccent: Color = Color.Black
) {
    var draft by remember(initialSettings) { mutableStateOf(initialSettings) }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 92.dp, start = 16.dp, end = 16.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                StudioSectionCaption("PLAYER HUD & GESTURE OVERLAY")
                StudioSurfaceCard(blurSettings = blurSettings) {
                    StudioSliderTile(
                        icon = Icons.Outlined.Tune,
                        title = "HUD Icon Scale",
                        valueLabel = "Resize player overlay icons cleanly",
                        badgeText = "${(draft.iconScale * 100f).roundToInt()}%",
                        value = draft.iconScale,
                        range = 0.75f..1.45f,
                        accent = accent,
                        onValueChange = { v -> draft = draft.copy(iconScale = v) }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioSwitchTile(
                        icon = Icons.Outlined.VolumeUp,
                        title = "Audio Gain Booster (200%)",
                        subtitle = "Allow right-edge swipe to boost audio up to 200%",
                        checked = draft.volumeBoosterEnabled,
                        accent = accent,
                        onCheckedChange = { v -> draft = draft.copy(volumeBoosterEnabled = v) }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioSwitchTile(
                        icon = Icons.Outlined.Subtitles,
                        title = "Auto-Enable Captions Track",
                        subtitle = "Automatically select preferred captions on playback start",
                        checked = draft.subtitlesOnByDefault,
                        accent = accent,
                        onCheckedChange = { v -> draft = draft.copy(subtitlesOnByDefault = v) }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioSwitchTile(
                        icon = Icons.Outlined.WbSunny,
                        title = "Swap Brightness & Volume Edges",
                        subtitle = "Flip left and right edge vertical sliders",
                        checked = draft.swapSideBars,
                        accent = accent,
                        onCheckedChange = { v -> draft = draft.copy(swapSideBars = v) }
                    )
                }
            }

            item {
                StudioSectionCaption("CUSTOM PLAYER VECTOR ICONS")
                StudioSurfaceCard(blurSettings = blurSettings) {
                    PlayerIconSlot.entries.forEachIndexed { idx, slot ->
                        if (idx > 0) HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                        val hasCustom = draft.customIcons.containsKey(slot)
                        StudioNavTile(
                            icon = defaultMaterialIconFor(slot),
                            title = slot.displayName,
                            subtitle = if (hasCustom) "Custom vector assigned" else "Tap to draw or customize icon",
                            accent = accent,
                            onClick = { onOpenIconCreator(slot, draft) }
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onResetToDefault()
                            draft = PlayerCustomizationSettings()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Reset Defaults", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                    }
                    Button(
                        onClick = { onApplyChanges(draft) },
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Apply Changes", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                    }
                }
            }
        }

        AnisuFrostedTopBar(
            title = "Icon Lab",
            onBack = onBack,
            blurSettings = blurSettings
        )
    }
}

internal fun defaultMaterialIconFor(slot: PlayerIconSlot): ImageVector = when (slot) {
    PlayerIconSlot.PLAY -> Icons.Outlined.PlayArrow
    PlayerIconSlot.PAUSE -> Icons.Outlined.Pause
    PlayerIconSlot.NEXT -> Icons.Outlined.SkipNext
    PlayerIconSlot.PREVIOUS -> Icons.Outlined.SkipPrevious
    PlayerIconSlot.REWIND_10 -> Icons.Outlined.Replay10
    PlayerIconSlot.FORWARD_10 -> Icons.Outlined.Forward10
    PlayerIconSlot.VOLUME -> Icons.Outlined.VolumeUp
    PlayerIconSlot.MUTE -> Icons.Outlined.VolumeOff
    PlayerIconSlot.BRIGHTNESS -> Icons.Outlined.WbSunny
    PlayerIconSlot.SUBTITLES -> Icons.Outlined.Subtitles
    PlayerIconSlot.SETTINGS -> Icons.Outlined.Settings
    PlayerIconSlot.SERVER -> Icons.Outlined.Dns
    PlayerIconSlot.CAST -> Icons.Outlined.Cast
    PlayerIconSlot.PIP -> Icons.Outlined.PictureInPictureAlt
    PlayerIconSlot.FULLSCREEN -> Icons.Outlined.Fullscreen
    PlayerIconSlot.LOCK -> Icons.Outlined.Lock
    PlayerIconSlot.WATCH_PARTY -> Icons.Outlined.Group
    PlayerIconSlot.MORE -> Icons.Outlined.MoreVert
}
