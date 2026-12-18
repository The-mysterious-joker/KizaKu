// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.settings.atelier

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Brightness2
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kestrel.core.preferences.AtelierDetailBlurPipeline
import com.kestrel.core.preferences.AtelierDetailBlurScope
import com.kestrel.core.preferences.AtelierDetailBlurStyle
import com.kestrel.core.preferences.AtelierDetailBlurTint
import com.kestrel.core.preferences.AtelierStageArtSource
import com.kestrel.core.preferences.KestrelAtelierStore

/**
 * Page Stage Backdrop controls (Appearance -> Theme & Background and Chroma & Sky Studio).
 * Same option set as the Details Page backdrop: Blur Style, Blur Mechanism, Stage Scope,
 * Backdrop Source, Blur Color Tint, Use Accent Color, OLED, Blur Amount, Backdrop Brightness.
 */
@Composable
fun PageStageControlsGroup(
    accent: Color,
    modifier: Modifier = Modifier
) {
    val atelier by KestrelAtelierStore.state.collectAsStateWithLifecycle()
    val chroma = atelier.chroma

    AtelierCardGroup(modifier = modifier) {
        AtelierToggleRow(
            icon = Icons.Rounded.Fullscreen,
            title = "Full-Screen Page Stage",
            subtitle = "Blurred glass background behind every page, just like the Details page",
            checked = chroma.stageEnabled,
            accent = accent,
            onCheckedChange = { v -> KestrelAtelierStore.updateChroma { it.copy(stageEnabled = v) } }
        )

        if (chroma.stageEnabled) {
            AtelierRowDivider()
            StageOptionBlock(Icons.Rounded.BlurOn, "Blur Style", "Smooth frosted blur or animated fluid mesh glow.", accent) {
                AtelierSegmentedBar(
                    options = AtelierDetailBlurStyle.entries.map { it to it.displayLabel },
                    selected = chroma.stageBlurStyle,
                    accent = accent,
                    onSelect = { v -> KestrelAtelierStore.updateChroma { it.copy(stageBlurStyle = v) } }
                )
            }
            AtelierRowDivider()
            StageOptionBlock(Icons.Rounded.Layers, "Blur Mechanism", "GPU Render blurs live, Compat Blend works on every device.", accent) {
                AtelierSegmentedBar(
                    options = AtelierDetailBlurPipeline.entries.map { it to it.displayLabel },
                    selected = chroma.stageBlurPipeline,
                    accent = accent,
                    onSelect = { v -> KestrelAtelierStore.updateChroma { it.copy(stageBlurPipeline = v) } }
                )
            }
            AtelierRowDivider()
            StageOptionBlock(Icons.Rounded.Fullscreen, "Stage Scope", "Header band only, full page, or a soft fade toward the bottom.", accent) {
                AtelierSegmentedBar(
                    options = AtelierDetailBlurScope.entries.map { it to it.displayLabel },
                    selected = chroma.stageBlurScope,
                    accent = accent,
                    onSelect = { v -> KestrelAtelierStore.updateChroma { it.copy(stageBlurScope = v) } }
                )
            }
            AtelierRowDivider()
            StageOptionBlock(Icons.Rounded.Image, "Backdrop Source", "Mesh Glow uses your accent. Wallpaper Art uses the Sky / Gallery photo above.", accent) {
                AtelierSegmentedBar(
                    options = AtelierStageArtSource.entries.map { it to it.displayLabel },
                    selected = chroma.stageArtSource,
                    accent = accent,
                    onSelect = { v -> KestrelAtelierStore.updateChroma { it.copy(stageArtSource = v) } }
                )
            }
            AtelierRowDivider()
            StageOptionBlock(Icons.Rounded.Palette, "Blur Color Tint", "Blend your accent color into the blurred stage.", accent) {
                AtelierSegmentedBar(
                    options = AtelierDetailBlurTint.entries.map { it to it.displayLabel },
                    selected = chroma.stageBlurTint,
                    accent = accent,
                    onSelect = { v -> KestrelAtelierStore.updateChroma { it.copy(stageBlurTint = v) } }
                )
            }
            AtelierRowDivider()
            AtelierToggleRow(
                icon = Icons.Rounded.ColorLens,
                title = "Use Accent Color",
                subtitle = "Glow follows your theme accent, off gives neutral silver glass",
                checked = chroma.stageUseAccentColor,
                accent = accent,
                onCheckedChange = { v -> KestrelAtelierStore.updateChroma { it.copy(stageUseAccentColor = v) } }
            )
            AtelierRowDivider()
            AtelierToggleRow(
                icon = Icons.Rounded.AutoAwesome,
                title = "Glass Cards",
                subtitle = "Make cards, tiles and stats translucent so the stage shows through",
                checked = chroma.stageGlassCards,
                accent = accent,
                onCheckedChange = { v -> KestrelAtelierStore.updateChroma { it.copy(stageGlassCards = v) } }
            )
            AtelierRowDivider()
            AtelierToggleRow(
                icon = Icons.Rounded.Brightness2,
                title = "OLED Mode",
                subtitle = "Pure black base behind the stage without gradients",
                checked = chroma.oledBlack,
                accent = accent,
                onCheckedChange = { v -> KestrelAtelierStore.updateChroma { it.copy(oledBlack = v) } }
            )
            AtelierRowDivider()
            AtelierSliderRow(
                icon = Icons.Rounded.Tune,
                title = "Blur Amount",
                subtitle = "Adjust frosted blur intensity",
                value = chroma.stageBlurAmountPx.toFloat(),
                valueRange = 0f..40f,
                displayValue = "${chroma.stageBlurAmountPx} px",
                accent = accent,
                onValueChange = { v -> KestrelAtelierStore.updateChroma { it.copy(stageBlurAmountPx = v.toInt()) } }
            )
            AtelierRowDivider()
            AtelierSliderRow(
                icon = Icons.Rounded.WbSunny,
                title = "Backdrop Brightness",
                subtitle = "Adjust stage exposure",
                value = chroma.stageBrightnessPercent.toFloat(),
                valueRange = 20f..100f,
                displayValue = "${chroma.stageBrightnessPercent}%",
                accent = accent,
                onValueChange = { v -> KestrelAtelierStore.updateChroma { it.copy(stageBrightnessPercent = v.toInt()) } }
            )
        }
    }
}

@Composable
private fun StageOptionBlock(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    control: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AtelierPrefixIcon(icon = icon, accent = accent)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = Color.White.copy(alpha = 0.58f), fontSize = 12.sp, lineHeight = 16.sp)
            }
        }
        Spacer(Modifier.height(10.dp))
        control()
    }
}
