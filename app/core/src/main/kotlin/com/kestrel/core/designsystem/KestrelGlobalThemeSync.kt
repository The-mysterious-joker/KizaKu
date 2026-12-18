// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.core.designsystem

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Shared theme-reactive primitives ensuring EVERY icon container, toggle switch,
 * checkbox, slider, and ambient background inherits the active Appearance theme accent
 * without hardcoded purple/sky-blue overrides.
 */
@Composable
fun KestrelAmbientWallpaper(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val style = rememberAuraResolvedStyle()
    val accent by animateColorAsState(targetValue = style.accent, animationSpec = tween(320), label = "ambientAccent")
    val secondary by animateColorAsState(targetValue = style.accentSecondary, animationSpec = tween(320), label = "ambientSecondary")

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(style.backgroundPrimary)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.24f),
                            secondary.copy(alpha = 0.12f),
                            Color.Transparent
                        )
                    )
                )
        )
        content()
    }
}

@Composable
fun KestrelThemeIconTile(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    tintOverride: Color? = null
) {
    val style = rememberAuraResolvedStyle()
    val accent = style.accent
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(accent.copy(alpha = 0.16f))
            .border(1.dp, accent.copy(alpha = 0.34f), RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tintOverride ?: accent,
            modifier = Modifier.size(size * 0.5f)
        )
    }
}

@Composable
fun KestrelThemeSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val style = rememberAuraResolvedStyle()
    val themeColors = KestrelTheme.colors
    val accent = style.accent
    val onAccent = style.onAccent
    val inactiveTrack = if (themeColors.isLightTheme) themeColors.surfaceHigh else Color.White.copy(alpha = 0.14f)
    val inactiveBorder = if (themeColors.isLightTheme) themeColors.borderStrong else Color.White.copy(alpha = 0.16f)
    val inactiveThumb = if (themeColors.isLightTheme) themeColors.surfaceLow else Color.White
    val trackColor by animateColorAsState(
        targetValue = if (checked) accent else inactiveTrack,
        animationSpec = tween(220),
        label = "switchTrack"
    )
    val thumbOffset = if (checked) 22.dp else 2.dp

    Box(
        modifier = modifier
            .width(50.dp)
            .height(28.dp)
            .clip(CircleShape)
            .background(trackColor)
            .border(
                width = 1.dp,
                color = if (checked) accent.copy(alpha = 0.7f) else inactiveBorder,
                shape = CircleShape
            )
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(24.dp)
                .clip(CircleShape)
                .background(if (checked) onAccent else inactiveThumb),
            contentAlignment = Alignment.Center
        ) {
            if (checked) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
fun KestrelThemeCheckbox(
    checked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val style = rememberAuraResolvedStyle()
    val themeColors = KestrelTheme.colors
    val accent = style.accent
    val onAccent = style.onAccent
    val uncheckedBorder = if (themeColors.isLightTheme) themeColors.borderStrong else Color.White.copy(alpha = 0.35f)

    Box(
        modifier = modifier
            .size(22.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (checked) accent else Color.Transparent)
            .border(
                width = 1.5.dp,
                color = if (checked) accent else uncheckedBorder,
                shape = RoundedCornerShape(6.dp)
            )
            .clickable { onToggle() },
        contentAlignment = Alignment.Center
    ) {
        if (checked) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = onAccent,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
fun kestrelThemeSliderColors() = with(rememberAuraResolvedStyle()) {
    val themeColors = KestrelTheme.colors
    SliderDefaults.colors(
        thumbColor = accent,
        activeTrackColor = accent,
        inactiveTrackColor = if (themeColors.isLightTheme) themeColors.surfaceHigh else Color.White.copy(alpha = 0.16f)
    )
}

@Composable
fun kestrelThemeSwitchColors() = with(rememberAuraResolvedStyle()) {
    val themeColors = KestrelTheme.colors
    SwitchDefaults.colors(
        checkedThumbColor = onAccent,
        checkedTrackColor = accent,
        uncheckedThumbColor = if (themeColors.isLightTheme) themeColors.textSecondary else Color.White,
        uncheckedTrackColor = if (themeColors.isLightTheme) themeColors.surfaceHigh else Color.White.copy(alpha = 0.14f),
        uncheckedBorderColor = if (themeColors.isLightTheme) themeColors.borderStrong else Color.White.copy(alpha = 0.22f)
    )
}
