// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.settings.atelier

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kestrel.core.designsystem.AuraToggleSwitch
import com.kestrel.core.designsystem.KestrelTheme
import com.kestrel.core.designsystem.atelierIconShapeFor
import com.kestrel.core.designsystem.computeOnAccent
import com.kestrel.core.preferences.AtelierIconShape
import com.kestrel.core.preferences.AtelierSettingsTilePreset
import com.kestrel.core.preferences.KestrelAtelierStore

@Composable
fun AtelierSectionHeader(
    title: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = title.uppercase(),
        color = KestrelTheme.colors.textSecondary,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.15.sp,
        modifier = modifier.padding(start = 6.dp, top = 6.dp, bottom = 4.dp)
    )
}

/**
 * Frosted Aura Glass card container matching Kestrel's native AnisuFrostedCard aesthetic
 * while respecting radiusMultiplier and settingsTilePreset.
 */
@Composable
fun AtelierCardGroup(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val atelier by KestrelAtelierStore.state.collectAsStateWithLifecycle()
    val radius = (22f * atelier.canvasDock.radiusMultiplier).coerceIn(10f, 30f).dp
    val shape = RoundedCornerShape(radius)
    val isMinimal = atelier.canvasDock.settingsTilePreset == AtelierSettingsTilePreset.MINIMAL_OUTLINE
    val isOled = atelier.chroma.oledBlack
    // Page Stage Backdrop -> Glass Cards: translucent glass so the full-screen stage shows through.
    val isStageGlass = atelier.chroma.stageEnabled && atelier.chroma.stageGlassCards

    val colors = KestrelTheme.colors
    val isLight = colors.isLightTheme
    val baseBg = when {
        isLight && isStageGlass -> colors.surfaceLow.copy(alpha = 0.86f)
        isLight -> colors.surfaceLow.copy(alpha = 0.96f)
        isStageGlass && isOled -> Color(0xFF0A0C10).copy(alpha = 0.58f)
        isStageGlass -> Color(0xFF14121C).copy(alpha = 0.50f)
        isMinimal -> Color(0xFF101319).copy(alpha = 0.42f)
        isOled -> Color(0xFF0A0C10).copy(alpha = 0.90f)
        else -> Color(0xFF16191F).copy(alpha = 0.78f)
    }
    val borderStrokeColors = if (isLight) {
        listOf(colors.borderStrong.copy(alpha = 0.65f), colors.borderSubtle.copy(alpha = 0.55f))
    } else {
        listOf(
            Color.White.copy(alpha = if (isMinimal) 0.16f else if (isStageGlass) 0.24f else 0.18f),
            Color.White.copy(alpha = if (isStageGlass) 0.08f else 0.05f)
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(baseBg)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (isLight) 0.25f else if (isMinimal) 0.03f else 0.075f),
                        Color.Transparent
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(colors = borderStrokeColors),
                shape = shape
            ),
        content = content
    )
}

@Composable
fun AtelierRowDivider() {
    HorizontalDivider(
        color = KestrelTheme.colors.borderSubtle,
        thickness = 1.dp,
        modifier = Modifier.padding(horizontal = 16.dp)
    )
}

@Composable
fun AtelierPrefixIcon(
    icon: ImageVector,
    accent: Color,
    sizeDp: Dp = 40.dp,
    shapeOverride: AtelierIconShape? = null
) {
    val atelier by KestrelAtelierStore.state.collectAsStateWithLifecycle()
    val containerShape = atelierIconShapeFor(shapeOverride ?: atelier.canvasDock.prefixIconShape)

    Box(
        modifier = Modifier
            .size(sizeDp)
            .clip(containerShape)
            .background(accent.copy(alpha = 0.15f))
            .border(1.dp, accent.copy(alpha = 0.28f), containerShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(sizeDp * 0.50f)
        )
    }
}

@Composable
fun AtelierNavigationRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    badgeText: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AtelierPrefixIcon(icon = icon, accent = accent)
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = KestrelTheme.colors.textPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = KestrelTheme.colors.textSecondary,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = KestrelTheme.colors.textMuted,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun AtelierToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    accent: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AtelierPrefixIcon(icon = icon, accent = accent)
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = KestrelTheme.colors.textPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = KestrelTheme.colors.textSecondary,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        AuraToggleSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            accent = accent
        )
    }
}

@Composable
fun AtelierSliderRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int = 0,
    displayValue: String,
    accent: Color,
    onValueChange: (Float) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AtelierPrefixIcon(icon = icon, accent = accent)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = KestrelTheme.colors.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        color = KestrelTheme.colors.textSecondary,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.16f))
                    .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = displayValue,
                    color = accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = if (KestrelTheme.colors.isLightTheme) accent else Color.White,
                activeTrackColor = accent,
                inactiveTrackColor = KestrelTheme.colors.borderStrong.copy(alpha = 0.45f),
                activeTickColor = Color.White.copy(alpha = 0.45f),
                inactiveTickColor = KestrelTheme.colors.textMuted.copy(alpha = 0.35f)
            )
        )
    }
}

@Composable
fun <T> AtelierSegmentedBar(
    options: List<Pair<T, String>>,
    selected: T,
    accent: Color,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val onAccent = computeOnAccent(accent)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (KestrelTheme.colors.isLightTheme) KestrelTheme.colors.surface else Color.White.copy(alpha = 0.06f))
            .border(1.dp, KestrelTheme.colors.borderSubtle, RoundedCornerShape(14.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (isSelected) accent else Color.Transparent)
                    .clickable { onSelect(value) }
                    .padding(vertical = 9.dp, horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = if (isSelected) onAccent else KestrelTheme.colors.textPrimary.copy(alpha = 0.82f),
                    fontSize = 11.5.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
