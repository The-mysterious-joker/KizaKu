// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.player.upscale

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Compare
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VideoSettings
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.kestrel.core.designsystem.KestrelTheme

private enum class ColorShadersTab(val label: String, val icon: ImageVector) {
    SHADERS("Shaders", Icons.Outlined.Visibility),
    PRESETS("Presets", Icons.Outlined.GridView),
    CUSTOM("Custom", Icons.Outlined.Tune),
    VISUAL("Visual", Icons.Outlined.VideoSettings)
}

/**
 * Full Color & Shaders Panel matching Screenrecording 1 (`124338`):
 * - Left vertical icon rail (Shaders | Presets | Custom | Visual)
 * - Anime4K multi-profile GLSL shader engine (8 modes + Eco/Mid-range/High-end tiers)
 * - 26 Color Grading Presets in a crisp 2-column preview grid
 * - 11 Custom Sliders (Brightness, Contrast, Saturation, Gamma, Hue, Warmth, Sharpness, Shadow Lift, Black Crush, Grain, Vignette)
 * - Full Visual MPV Tuning (Experimental toggle, Debanding + passes/sensitivity, Luma/Chroma/Downscale pickers,
 *   Sigmoid, Correct Downscaling, Interpolation, Temporal Dither, Dither Depth, Tone Mapping, mpv.conf toggle)
 * - Persistent bottom Reset + Compare split-screen toggle
 * Strictly themed with KizaKu's [KestrelTheme.colors].
 */
@Composable
fun ColorAndShadersPanel(
    state: AdvancedVideoTuningState,
    onUpdate: (AdvancedVideoTuningState) -> Unit,
    onDownloadShaders: () -> Unit,
    onReset: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KestrelTheme.colors
    var activeTab by remember { mutableStateOf(ColorShadersTab.SHADERS) }
    var pickerTitle by remember { mutableStateOf<String?>(null) }
    var pickerOptions by remember { mutableStateOf<List<String>>(emptyList()) }
    var pickerSelected by remember { mutableStateOf("") }
    var pickerOnSelect by remember { mutableStateOf<(String) -> Unit>({}) }

    fun openChoiceDialog(title: String, options: List<String>, selected: String, onSelect: (String) -> Unit) {
        pickerTitle = title
        pickerOptions = options
        pickerSelected = selected
        pickerOnSelect = onSelect
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.40f))
    ) {
        Surface(
            shape = RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp),
            color = colors.surfaceLow.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, colors.borderSubtle),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .width(440.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Color & Shaders", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                        Text(
                            text = if (state.shadersDownloaded) "${state.anime4kProfile.displayName} · ${state.performanceTier.displayName}" else "Not installed",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (state.shadersDownloaded) colors.accent else colors.statusError
                        )
                    }
                    Surface(shape = CircleShape, color = colors.surfaceHigh, modifier = Modifier.size(38.dp)) {
                        IconButton(onClick = onToggleFullscreen) {
                            Icon(Icons.Outlined.Fullscreen, "Expand", tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Surface(shape = CircleShape, color = colors.surfaceHigh, modifier = Modifier.size(38.dp)) {
                        IconButton(onClick = onClose) {
                            Icon(Icons.Rounded.Close, "Close", tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                // Body: Left vertical icon rail + Right scrollable tab body
                Row(modifier = Modifier.weight(1f)) {
                    Column(
                        modifier = Modifier
                            .width(74.dp)
                            .fillMaxHeight()
                            .padding(vertical = 8.dp, horizontal = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        ColorShadersTab.entries.forEach { tab ->
                            val selected = tab == activeTab
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (selected) colors.accent else Color.Transparent,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { activeTab = tab }
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        tab.icon,
                                        tab.label,
                                        tint = if (selected) colors.onAccent else colors.textSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        tab.label,
                                        fontSize = 10.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) colors.onAccent else colors.textSecondary
                                    )
                                }
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(end = 14.dp, bottom = 8.dp)
                    ) {
                        when (activeTab) {
                            ColorShadersTab.SHADERS -> ShadersTabBody(state, onUpdate, onDownloadShaders)
                            ColorShadersTab.PRESETS -> PresetsTabBody(state, onUpdate)
                            ColorShadersTab.CUSTOM -> CustomAdjustmentsTabBody(state, onUpdate)
                            ColorShadersTab.VISUAL -> VisualTuningTabBody(state, onUpdate, ::openChoiceDialog)
                        }
                    }
                }

                // Persistent Bottom Action Bar: Reset | Compare
                HorizontalDivider(color = colors.borderSubtle)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onReset,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, colors.borderStrong),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                    ) {
                        Icon(Icons.Outlined.Refresh, null, tint = colors.textPrimary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Reset", color = colors.textPrimary, fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = { onUpdate(state.copy(compareModeActive = !state.compareModeActive)) },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (state.compareModeActive) colors.accent else colors.surfaceHigh,
                            contentColor = if (state.compareModeActive) colors.onAccent else colors.textPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                    ) {
                        Icon(Icons.Outlined.Compare, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (state.compareModeActive) "Comparing" else "Compare", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (pickerTitle != null) {
        Dialog(onDismissRequest = { pickerTitle = null }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = colors.surfaceLow,
                border = BorderStroke(1.dp, colors.borderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(pickerTitle!!, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                    pickerOptions.forEach { option ->
                        val active = option == pickerSelected
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) colors.accentDim else Color.Transparent)
                                .clickable {
                                    pickerOnSelect(option)
                                    pickerTitle = null
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(option, color = colors.textPrimary, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium)
                            RadioButton(
                                selected = active,
                                onClick = {
                                    pickerOnSelect(option)
                                    pickerTitle = null
                                },
                                colors = RadioButtonDefaults.colors(selectedColor = colors.accent)
                            )
                        }
                    }
                    Button(
                        onClick = { pickerTitle = null },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Close", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ShadersTabBody(
    state: AdvancedVideoTuningState,
    onUpdate: (AdvancedVideoTuningState) -> Unit,
    onDownloadShaders: () -> Unit
) {
    val colors = KestrelTheme.colors
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 12.dp)) {
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.borderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.accentDim),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.AutoAwesome, null, tint = colors.accent)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Anime4K Shaders", fontWeight = FontWeight.Bold, color = colors.textPrimary)
                            Text("Real-time GLSL upscaling & line reconstruction", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                        }
                    }
                    if (!state.shadersDownloaded) {
                        Button(
                            onClick = onDownloadShaders,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Outlined.Download, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Download GLSL Shaders (~2.2 MB)", fontWeight = FontWeight.Bold)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        UpscalerPerformanceTier.entries.forEach { tier ->
                            val selected = state.performanceTier == tier
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (selected) colors.accent else colors.surfaceLow,
                                border = BorderStroke(1.dp, if (selected) colors.accent else colors.borderSubtle),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onUpdate(state.copy(performanceTier = tier)) }
                            ) {
                                Text(
                                    tier.displayName,
                                    color = if (selected) colors.onAccent else colors.textSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Text("SELECT ANIME4K MODE (${Anime4kShaderProfile.entries.size})", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = colors.textMuted)
        }

        items(Anime4kShaderProfile.entries) { profile ->
            val selected = state.anime4kProfile == profile
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (selected) colors.accentDim else colors.surface,
                border = BorderStroke(1.2.dp, if (selected) colors.accent else colors.borderSubtle),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onUpdate(state.copy(anime4kProfile = profile)) }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(profile.displayName, fontWeight = FontWeight.Bold, color = colors.textPrimary, style = MaterialTheme.typography.bodyMedium)
                        Text(profile.description, color = colors.textSecondary, style = MaterialTheme.typography.labelSmall, maxLines = 2)
                    }
                    if (selected) {
                        Icon(Icons.Outlined.CheckCircle, "Active", tint = colors.accent, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun PresetsTabBody(
    state: AdvancedVideoTuningState,
    onUpdate: (AdvancedVideoTuningState) -> Unit
) {
    val colors = KestrelTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "COLOR PRESETS (${KestrelColorPresets26.size})",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = colors.textMuted
        )
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 12.dp)
        ) {
            items(KestrelColorPresets26, key = { it.id }) { preset ->
                val selected = state.activePresetId == preset.id
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surface,
                    border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) colors.accent else colors.borderSubtle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onUpdate(state.applyPreset(preset)) }
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(preset.swatchA), Color(preset.swatchB), Color(preset.swatchC))
                                    )
                                )
                        ) {
                            if (selected) {
                                Icon(
                                    Icons.Outlined.CheckCircle,
                                    "Selected",
                                    tint = Color.White,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                        .size(18.dp)
                                )
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                preset.name,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(preset.category, color = colors.textMuted, fontSize = 10.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomAdjustmentsTabBody(
    state: AdvancedVideoTuningState,
    onUpdate: (AdvancedVideoTuningState) -> Unit
) {
    val colors = KestrelTheme.colors
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 12.dp)) {
        item {
            Text("CUSTOM ADJUSTMENTS", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = colors.textMuted)
        }
        item { TuningSlider("Brightness", state.brightness, -50..50) { onUpdate(state.copy(brightness = it, activePresetId = "custom")) } }
        item { TuningSlider("Contrast", state.contrast, -50..50) { onUpdate(state.copy(contrast = it, activePresetId = "custom")) } }
        item { TuningSlider("Saturation", state.saturation, -50..50) { onUpdate(state.copy(saturation = it, activePresetId = "custom")) } }
        item { TuningSlider("Gamma", state.gamma, -50..50) { onUpdate(state.copy(gamma = it, activePresetId = "custom")) } }
        item { TuningSlider("Hue", state.hue, -180..180) { onUpdate(state.copy(hue = it, activePresetId = "custom")) } }
        item { TuningSlider("Warmth", state.warmth, -50..50) { onUpdate(state.copy(warmth = it, activePresetId = "custom")) } }
        item { TuningSlider("Sharpness", state.sharpness, 0..100) { onUpdate(state.copy(sharpness = it, activePresetId = "custom")) } }
        item { TuningSlider("Shadow Lift", state.shadowLift, 0..50) { onUpdate(state.copy(shadowLift = it, activePresetId = "custom")) } }
        item { TuningSlider("Black Crush", state.blackCrush, 0..50) { onUpdate(state.copy(blackCrush = it, activePresetId = "custom")) } }
        item { TuningSlider("Film Grain", state.grain, 0..50) { onUpdate(state.copy(grain = it, activePresetId = "custom")) } }
        item { TuningSlider("Vignette", state.vignette, 0..50) { onUpdate(state.copy(vignette = it, activePresetId = "custom")) } }
    }
}

@Composable
private fun VisualTuningTabBody(
    state: AdvancedVideoTuningState,
    onUpdate: (AdvancedVideoTuningState) -> Unit,
    openChoiceDialog: (String, List<String>, String, (String) -> Unit) -> Unit
) {
    val colors = KestrelTheme.colors
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 12.dp)) {
        item {
            Text("EXPERIMENTAL MPV TUNING", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = colors.textMuted)
            Spacer(Modifier.height(6.dp))
            VisualSwitchRow(
                title = "Enable Experimental Tuning",
                subtitle = "Required for MPV visual & core tuning",
                checked = state.experimentalMpvTuning,
                onCheckedChange = { onUpdate(state.copy(experimentalMpvTuning = it)) }
            )
        }
        item {
            Text("DEBANDING", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = colors.textMuted)
            Spacer(Modifier.height(6.dp))
            VisualSwitchRow(
                title = "Debanding filter",
                subtitle = "Smooths gradient lines & eliminates banding",
                checked = state.debandingEnabled,
                onCheckedChange = { onUpdate(state.copy(debandingEnabled = it)) }
            )
            if (state.debandingEnabled) {
                TuningSlider("Passes", state.debandingPasses, 1..4) { onUpdate(state.copy(debandingPasses = it)) }
                TuningSlider("Sensitivity", state.debandingSensitivity, 16..128) { onUpdate(state.copy(debandingSensitivity = it)) }
            }
        }
        item {
            Text("SCALING & ALGORITHMS", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = colors.textMuted)
            Spacer(Modifier.height(6.dp))
            VisualChoiceRow("Scaling (Luma)", state.lumaScaler.mpvName) {
                openChoiceDialog("Scaling Algorithm", ScalerAlgorithm.entries.map { it.mpvName }, state.lumaScaler.mpvName) { chosen ->
                    ScalerAlgorithm.entries.firstOrNull { it.mpvName == chosen }?.let { onUpdate(state.copy(lumaScaler = it)) }
                }
            }
            Spacer(Modifier.height(6.dp))
            VisualChoiceRow("Chroma Scaler", state.chromaScaler.mpvName) {
                openChoiceDialog("Chroma Scaler", ScalerAlgorithm.entries.map { it.mpvName }, state.chromaScaler.mpvName) { chosen ->
                    ScalerAlgorithm.entries.firstOrNull { it.mpvName == chosen }?.let { onUpdate(state.copy(chromaScaler = it)) }
                }
            }
            Spacer(Modifier.height(6.dp))
            VisualChoiceRow("Downscaling Algorithm", state.downscaler.mpvName) {
                openChoiceDialog("Downscaling Algorithm", ScalerAlgorithm.entries.map { it.mpvName }, state.downscaler.mpvName) { chosen ->
                    ScalerAlgorithm.entries.firstOrNull { it.mpvName == chosen }?.let { onUpdate(state.copy(downscaler = it)) }
                }
            }
        }
        item {
            VisualSwitchRow("Sigmoid Upscaling", "Reduces color ringing artifacts", state.sigmoidUpscaling) {
                onUpdate(state.copy(sigmoidUpscaling = it))
            }
            Spacer(Modifier.height(6.dp))
            VisualSwitchRow("Correct Downscaling", "Downscales in linear light space", state.correctDownscaling) {
                onUpdate(state.copy(correctDownscaling = it))
            }
            Spacer(Modifier.height(6.dp))
            VisualSwitchRow("Motion Interpolation", "Smooth motion between video frames", state.interpolationEnabled) {
                onUpdate(state.copy(interpolationEnabled = it))
            }
            Spacer(Modifier.height(6.dp))
            VisualSwitchRow("Temporal Dither", "Reduces banding with subtle noise", state.temporalDither) {
                onUpdate(state.copy(temporalDither = it))
            }
        }
        item {
            VisualChoiceRow("Dither Depth", state.ditherDepth.mpvValue) {
                openChoiceDialog("Dither Depth", DitherDepthOption.entries.map { it.mpvValue }, state.ditherDepth.mpvValue) { chosen ->
                    DitherDepthOption.entries.firstOrNull { it.mpvValue == chosen }?.let { onUpdate(state.copy(ditherDepth = it)) }
                }
            }
            Spacer(Modifier.height(6.dp))
            VisualChoiceRow("Tone Mapping", state.toneMapping.mpvValue) {
                openChoiceDialog("Tone Mapping", ToneMappingOption.entries.map { it.mpvValue }, state.toneMapping.mpvValue) { chosen ->
                    ToneMappingOption.entries.firstOrNull { it.mpvValue == chosen }?.let { onUpdate(state.copy(toneMapping = it)) }
                }
            }
            Spacer(Modifier.height(6.dp))
            VisualSwitchRow("Use mpv.conf", "Apply custom mpv.conf flags on playback start", state.useMpvConf) {
                onUpdate(state.copy(useMpvConf = it))
            }
        }
    }
}

@Composable
private fun TuningSlider(label: String, value: Int, range: IntRange, onChange: (Int) -> Unit) {
    val colors = KestrelTheme.colors
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = colors.textPrimary, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
            Surface(shape = RoundedCornerShape(50), color = colors.accentDim) {
                Text(
                    text = if (value > 0 && range.first < 0) "+$value" else value.toString(),
                    color = colors.accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.toInt()) },
            valueRange = range.first.toFloat()..range.last.toFloat(),
            colors = SliderDefaults.colors(thumbColor = colors.accent, activeTrackColor = colors.accent, inactiveTrackColor = colors.surfaceHigh)
        )
    }
}

@Composable
private fun VisualSwitchRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val colors = KestrelTheme.colors
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.borderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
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
}

@Composable
private fun VisualChoiceRow(title: String, value: String, onClick: () -> Unit) {
    val colors = KestrelTheme.colors
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.borderSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = colors.textPrimary, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                Text(value, color = colors.accent, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium)
            }
            Icon(Icons.Outlined.ChevronRight, null, tint = colors.textMuted)
        }
    }
}
