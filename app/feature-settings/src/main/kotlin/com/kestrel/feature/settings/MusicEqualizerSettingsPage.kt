// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SpatialAudio
import androidx.compose.material.icons.outlined.SurroundSound
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.kestrel.core.designsystem.AnisuFrostedCard
import com.kestrel.core.designsystem.AnisuFrostedTopBar
import com.kestrel.core.designsystem.AuraSectionLabel
import com.kestrel.core.designsystem.KestrelAmbientWallpaper
import com.kestrel.core.designsystem.KestrelThemeIconTile
import com.kestrel.core.designsystem.KestrelThemeSwitch
import com.kestrel.core.designsystem.WithoutPlatformOverscroll
import com.kestrel.core.designsystem.kestrelNavClearance
import com.kestrel.core.designsystem.kestrelThemeSliderColors
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kestrel.core.designsystem.rememberAuraResolvedStyle
import com.kestrel.core.preferences.MusicEqualizerPrefsStore
import com.kestrel.core.preferences.StudioEqualizerPrefs
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class MusicEqualizerState(
    val enabled: Boolean = true,
    val mode: String = "simple", // "simple" | "advanced"
    val mids: Int = 2,
    val treble: Int = 8,
    val bass: Int = 2,
    val bandsDb: List<Float> = listOf(11.4f, 10.4f, 10.7f, 11.3f, 11.5f, 11.5f, 9.2f, 8.8f, 9.6f, 10.1f),
    val activePreset: String = "Signature",
    val autoEqProfile: String? = null,
    val progenitorReverbEnabled: Boolean = false,
    val reverbMix: Float = 0.25f,
    val spatial8dEnabled: Boolean = false,
    val spatial8dSpeed: Float = 0.45f,
    val spatial8dDepth: Float = 0.72f,
    val stereoWidenerEnabled: Boolean = false,
    val stereoWidenerAmount: Float = 0.4f
)

private val BAND_LABELS = listOf("31", "62", "125", "250", "500", "1k", "2k", "4k", "8k", "16k")

private val ECHO_PRESETS = mapOf(
    "Flat" to listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f),
    "Signature" to listOf(3.2f, 2.6f, 1.5f, 0.5f, 0.8f, 1.8f, 2.4f, 3.0f, 3.5f, 3.8f),
    "Acoustic" to listOf(2.5f, 2.0f, 1.5f, 1.0f, 1.8f, 2.2f, 2.5f, 2.0f, 1.8f, 1.2f),
    "Bass Boost" to listOf(7.8f, 6.4f, 4.8f, 2.2f, 0.6f, 0f, 0f, 0.5f, 0.8f, 1.0f),
    "Pure Clarity" to listOf(-1f, -0.5f, 0f, 1.2f, 2.4f, 3.8f, 4.8f, 5.2f, 4.4f, 3.6f),
    "Soft Bass" to listOf(4.2f, 3.4f, 2.1f, 0.8f, 0f, 0.4f, 0.8f, 1.0f, 0.9f, 0.5f),
    "Electronic" to listOf(5.8f, 4.4f, 2.0f, 0f, -1.2f, 1.4f, 2.8f, 4.6f, 5.4f, 4.8f),
    "Rock" to listOf(4.6f, 3.4f, 1.8f, 0.4f, -0.8f, 1.0f, 2.6f, 3.8f, 4.2f, 3.5f),
    "Pop" to listOf(1.2f, 2.4f, 3.2f, 2.0f, 0.8f, 1.4f, 2.6f, 3.2f, 2.2f, 1.4f),
    "Jazz" to listOf(2.6f, 1.8f, 0.8f, 1.4f, 2.2f, 2.0f, 1.4f, 2.2f, 2.8f, 2.4f),
    "Voice" to listOf(-2.5f, -1.2f, 0.6f, 3.2f, 4.8f, 5.2f, 4.0f, 2.2f, 0.5f, -0.8f)
)

private val DOLBY_PRESETS = mapOf(
    "Dolby Open" to listOf(2.8f, 2.0f, 1.4f, 1.8f, 2.5f, 3.2f, 4.0f, 4.8f, 5.4f, 5.0f),
    "Dolby Rich" to listOf(6.2f, 5.0f, 3.4f, 2.0f, 1.4f, 2.4f, 3.2f, 3.6f, 2.8f, 2.2f),
    "Dolby Focused" to listOf(0.8f, 1.2f, 1.8f, 3.4f, 4.2f, 4.6f, 3.6f, 2.2f, 1.4f, 0.8f)
)

private val DIRAC_PRESETS = mapOf(
    "Dirac Music" to listOf(3.0f, 2.4f, 1.2f, 0.6f, 1.2f, 2.0f, 2.6f, 3.0f, 3.2f, 2.8f),
    "Dirac Movie" to listOf(6.8f, 5.2f, 3.0f, 1.8f, 2.4f, 3.2f, 3.0f, 2.4f, 2.0f, 1.5f),
    "Dirac Game" to listOf(5.0f, 3.8f, 1.8f, 1.0f, 2.2f, 3.8f, 5.0f, 5.4f, 4.2f, 3.0f)
)

private val AUTO_EQ_HEADPHONES = listOf(
    "Sony WH-1000XM5" to listOf(-3.2f, -2.1f, -0.5f, 1.4f, 2.2f, 3.0f, 2.4f, 3.6f, 2.8f, 1.8f),
    "Apple AirPods Pro 2" to listOf(1.2f, 0.8f, 0.4f, -0.4f, 0.8f, 1.8f, 2.2f, 1.4f, 1.8f, 2.4f),
    "Samsung Galaxy Buds2 Pro" to listOf(-1.2f, -0.6f, 0.4f, 1.6f, 1.2f, -0.8f, -1.6f, 1.2f, 2.0f, 1.2f),
    "Sennheiser HD 600" to listOf(4.2f, 2.8f, 1.2f, 0.2f, -0.4f, -0.2f, 0.4f, 1.2f, 1.8f, 2.4f),
    "Moondrop Blessing 3" to listOf(2.4f, 1.8f, 0.8f, 0f, -0.4f, 0.4f, 0.8f, -0.6f, 1.2f, 1.8f)
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MusicEqualizerSettingsPage(
    state: MusicEqualizerState,
    onStateChange: (MusicEqualizerState) -> Unit,
    onBack: () -> Unit
) {
    val style = rememberAuraResolvedStyle()
    val accent = style.accent
    val onAccent = style.onAccent
    val blur = style.blurSettings
    val navClearance = kestrelNavClearance()
    var showAutoEqModal by remember { mutableStateOf(false) }

    BackHandler { onBack() }

    KestrelAmbientWallpaper {
        Box(modifier = Modifier.fillMaxSize()) {
            WithoutPlatformOverscroll {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 96.dp, start = 16.dp, end = 16.dp, bottom = navClearance + 28.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        AnisuFrostedCard(blurSettings = blur, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                KestrelThemeIconTile(icon = Icons.Outlined.GraphicEq)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Equalizer", fontSize = 15.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                    Text(
                                        "Toggle professional 10-band audio & 8D spatial processing",
                                        fontSize = 12.sp,
                                        color = style.textSecondary
                                    )
                                }
                                KestrelThemeSwitch(
                                    checked = state.enabled,
                                    onCheckedChange = { onStateChange(state.copy(enabled = it)) }
                                )
                            }
                        }
                    }

                    item {
                        AnisuFrostedCard(
                            blurSettings = blur,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showAutoEqModal = true }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                KestrelThemeIconTile(icon = Icons.Outlined.Search)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("AutoEq Profiles", fontSize = 15.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                    Text(
                                        state.autoEqProfile ?: "Find optimal EQ curve for your headphones",
                                        fontSize = 12.sp,
                                        color = if (state.autoEqProfile != null) accent else style.textSecondary
                                    )
                                }
                            }
                        }
                    }

                    // Simple / Advanced Segmented Control
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf("simple" to "Simple", "advanced" to "Advanced").forEach { (id, label) ->
                                val selected = state.mode == id
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (selected) accent else Color.Transparent)
                                        .clickable { onStateChange(state.copy(mode = id)) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        label,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) onAccent else Color.White
                                    )
                                }
                            }
                        }
                    }

                    if (state.mode == "simple") {
                        item {
                            PolarThreeAxisDialCard(
                                mids = state.mids,
                                treble = state.treble,
                                bass = state.bass,
                                accent = accent,
                                onUpdate = { m, t, b ->
                                    val newBands = listOf(
                                        b.toFloat(), b * 0.9f, b * 0.65f,
                                        m * 0.6f, m.toFloat(), m * 0.85f, m * 0.55f,
                                        t * 0.7f, t * 0.9f, t.toFloat()
                                    ).map { it.coerceIn(-12f, 12f) }
                                    onStateChange(
                                        state.copy(
                                            mids = m,
                                            treble = t,
                                            bass = b,
                                            bandsDb = newBands,
                                            activePreset = "Custom"
                                        )
                                    )
                                }
                            )
                        }
                    } else {
                        item {
                            AnisuFrostedCard(blurSettings = blur, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        itemsIndexed(state.bandsDb) { idx, gainDb ->
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                modifier = Modifier.width(46.dp)
                                            ) {
                                                Text(
                                                    String.format("%.1f", gainDb),
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = accent
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                VerticalBandFader(
                                                    value = gainDb,
                                                    accent = accent,
                                                    onValueChange = { updatedDb ->
                                                        val updated = state.bandsDb.toMutableList()
                                                        updated[idx] = updatedDb
                                                        onStateChange(state.copy(bandsDb = updated, activePreset = "Custom"))
                                                    }
                                                )
                                                Spacer(modifier = Modifier.height(6.dp))
                                                Text(BAND_LABELS[idx], fontSize = 11.sp, color = style.textSecondary)
                                            }
                                        }
                                    }

                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.CenterHorizontally)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color.White.copy(alpha = 0.08f))
                                            .clickable {
                                                onStateChange(
                                                    state.copy(
                                                        mids = 0,
                                                        treble = 0,
                                                        bass = 0,
                                                        bandsDb = List(10) { 0f },
                                                        activePreset = "Flat",
                                                        autoEqProfile = null
                                                    )
                                                )
                                            }
                                            .padding(horizontal = 18.dp, vertical = 9.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(Icons.Outlined.RestartAlt, null, tint = accent, modifier = Modifier.size(16.dp))
                                            Text("Reset", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Echo Signature, Dolby Atmos, Dirac Audio Presets
                    item { AuraSectionLabel("ECHO SIGNATURE") }
                    item {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ECHO_PRESETS.forEach { (presetName, curve) ->
                                PresetButton(
                                    label = presetName,
                                    selected = state.activePreset == presetName,
                                    accent = accent,
                                    onAccent = onAccent,
                                    onClick = { onStateChange(state.copy(activePreset = presetName, bandsDb = curve)) }
                                )
                            }
                        }
                    }

                    item { AuraSectionLabel("DOLBY ATMOS") }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            DOLBY_PRESETS.forEach { (presetName, curve) ->
                                PresetButton(
                                    label = presetName,
                                    selected = state.activePreset == presetName,
                                    accent = accent,
                                    onAccent = onAccent,
                                    modifier = Modifier.weight(1f),
                                    onClick = { onStateChange(state.copy(activePreset = presetName, bandsDb = curve)) }
                                )
                            }
                        }
                    }

                    item { AuraSectionLabel("DIRAC AUDIO") }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            DIRAC_PRESETS.forEach { (presetName, curve) ->
                                PresetButton(
                                    label = presetName,
                                    selected = state.activePreset == presetName,
                                    accent = accent,
                                    onAccent = onAccent,
                                    modifier = Modifier.weight(1f),
                                    onClick = { onStateChange(state.copy(activePreset = presetName, bandsDb = curve)) }
                                )
                            }
                        }
                    }

                    // Audio Signal Path + Progenitor Reverb + Spatial 8D + Stereo Widener
                    item {
                        AnisuFrostedCard(blurSettings = blur, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                KestrelThemeIconTile(icon = Icons.Outlined.Tune)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Audio Signal Path", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                    Text(
                                        "View real-time DSP routing & 32-bit float sample chain",
                                        fontSize = 12.sp,
                                        color = style.textSecondary
                                    )
                                    Text(
                                        "Active Chain: Media3 32-bit -> 10-Band EQ -> 8D Spatial Pan -> Stereo Widener -> DAC",
                                        fontSize = 11.sp,
                                        color = accent
                                    )
                                }
                            }
                        }
                    }

                    item {
                        AnisuFrostedCard(blurSettings = blur, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    KestrelThemeIconTile(icon = Icons.Outlined.SurroundSound)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Progenitor Studio Reverb", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                        Text("Realistic studio spatial acoustics & depth", fontSize = 12.sp, color = style.textSecondary)
                                    }
                                    KestrelThemeSwitch(
                                        checked = state.progenitorReverbEnabled,
                                        onCheckedChange = { onStateChange(state.copy(progenitorReverbEnabled = it)) }
                                    )
                                }
                                if (state.progenitorReverbEnabled) {
                                    Slider(
                                        value = state.reverbMix,
                                        onValueChange = { onStateChange(state.copy(reverbMix = it)) },
                                        colors = kestrelThemeSliderColors()
                                    )
                                }
                            }
                        }
                    }

                    item {
                        AnisuFrostedCard(blurSettings = blur, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    KestrelThemeIconTile(icon = Icons.Outlined.SpatialAudio)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Spatial 8D Orbit", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                        Text("Continuous 360-degree binaural audio orbital pan", fontSize = 12.sp, color = style.textSecondary)
                                    }
                                    KestrelThemeSwitch(
                                        checked = state.spatial8dEnabled,
                                        onCheckedChange = { onStateChange(state.copy(spatial8dEnabled = it)) }
                                    )
                                }
                                if (state.spatial8dEnabled) {
                                    Text("Orbit Speed (${(state.spatial8dSpeed * 100).roundToInt()}%)", fontSize = 12.sp, color = style.textSecondary)
                                    Slider(
                                        value = state.spatial8dSpeed,
                                        onValueChange = { onStateChange(state.copy(spatial8dSpeed = it)) },
                                        colors = kestrelThemeSliderColors()
                                    )
                                    Text("Orbit Depth (${(state.spatial8dDepth * 100).roundToInt()}%)", fontSize = 12.sp, color = style.textSecondary)
                                    Slider(
                                        value = state.spatial8dDepth,
                                        onValueChange = { onStateChange(state.copy(spatial8dDepth = it)) },
                                        colors = kestrelThemeSliderColors()
                                    )
                                }
                            }
                        }
                    }

                    item {
                        AnisuFrostedCard(blurSettings = blur, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    KestrelThemeIconTile(icon = Icons.Outlined.Headphones)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Stereo Widener", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                        Text("Expand soundstage perception for headphones", fontSize = 12.sp, color = style.textSecondary)
                                    }
                                    KestrelThemeSwitch(
                                        checked = state.stereoWidenerEnabled,
                                        onCheckedChange = { onStateChange(state.copy(stereoWidenerEnabled = it)) }
                                    )
                                }
                                if (state.stereoWidenerEnabled) {
                                    Slider(
                                        value = state.stereoWidenerAmount,
                                        onValueChange = { onStateChange(state.copy(stereoWidenerAmount = it)) },
                                        colors = kestrelThemeSliderColors()
                                    )
                                }
                            }
                        }
                    }
                }
            }
            AnisuFrostedTopBar(title = "Music Equalizer", onBack = onBack, blurSettings = blur)
        }
    }

    if (showAutoEqModal) {
        Dialog(onDismissRequest = { showAutoEqModal = false }) {
            AnisuFrostedCard(blurSettings = blur, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("AutoEq Headphone Profiles", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    AUTO_EQ_HEADPHONES.forEach { (hpName, curve) ->
                        val selected = state.autoEqProfile == hpName
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) accent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f))
                                .border(1.dp, if (selected) accent else Color.Transparent, RoundedCornerShape(12.dp))
                                .clickable {
                                    onStateChange(
                                        state.copy(
                                            autoEqProfile = hpName,
                                            bandsDb = curve,
                                            activePreset = "AutoEq"
                                        )
                                    )
                                    showAutoEqModal = false
                                }
                                .padding(horizontal = 14.dp, vertical = 11.dp)
                        ) {
                            Text(hpName, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PresetButton(
    label: String,
    selected: Boolean,
    accent: Color,
    onAccent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) accent else Color.White.copy(alpha = 0.08f))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) onAccent else Color.White
        )
    }
}

@Composable
private fun PolarThreeAxisDialCard(
    mids: Int,
    treble: Int,
    bass: Int,
    accent: Color,
    onUpdate: (Int, Int, Int) -> Unit
) {
    val style = rememberAuraResolvedStyle()
    AnisuFrostedCard(blurSettings = style.blurSettings, modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(250.dp)
                    .pointerInput(mids, treble, bass) {
                        detectDragGestures { change, _ ->
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val dx = change.position.x - cx
                            val dy = change.position.y - cy
                            val maxR = size.width * 0.42f
                            val distRatio = (sqrt(dx * dx + dy * dy) / maxR).coerceIn(0f, 1f)
                            val value = ((distRatio * 24f) - 12f).roundToInt().coerceIn(-12, 12)
                            when {
                                dy < -15f && kotlin.math.abs(dx) < maxR * 0.55f -> onUpdate(value, treble, bass)
                                dx < 0f && dy > -15f -> onUpdate(mids, value, bass)
                                else -> onUpdate(mids, treble, value)
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = size.minDimension * 0.40f
                    drawCircle(color = Color.White.copy(alpha = 0.14f), radius = radius, center = center, style = Stroke(2f))
                    drawCircle(color = accent.copy(alpha = 0.25f), radius = radius * 0.55f, center = center, style = Stroke(1.5f))

                    val angles = listOf(-PI / 2.0, 5.0 * PI / 6.0, PI / 6.0)
                    val values = listOf(mids, treble, bass)
                    val points = angles.mapIndexed { i, ang ->
                        val frac = ((values[i] + 12f) / 24f).coerceIn(0.15f, 1f)
                        Offset(
                            x = center.x + (cos(ang) * radius * frac).toFloat(),
                            y = center.y + (sin(ang) * radius * frac).toFloat()
                        )
                    }

                    val poly = Path().apply {
                        moveTo(points[0].x, points[0].y)
                        lineTo(points[1].x, points[1].y)
                        lineTo(points[2].x, points[2].y)
                        close()
                    }
                    drawPath(poly, color = accent.copy(alpha = 0.22f))
                    drawPath(poly, color = accent, style = Stroke(3f))

                    points.forEach { pt ->
                        drawCircle(color = accent, radius = 14f, center = pt)
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                Text("Mids ${if (mids >= 0) "+$mids" else mids}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text("Treble ${if (treble >= 0) "+$treble" else treble}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text("Bass ${if (bass >= 0) "+$bass" else bass}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}

@Composable
private fun VerticalBandFader(
    value: Float,
    accent: Color,
    onValueChange: (Float) -> Unit
) {
    val fraction = ((value + 12f) / 24f).coerceIn(0f, 1f)
    Box(
        modifier = Modifier
            .width(34.dp)
            .height(170.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    val nextFrac = (1f - (change.position.y / size.height)).coerceIn(0f, 1f)
                    onValueChange(((nextFrac * 24f) - 12f).coerceIn(-12f, 12f))
                }
            },
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height((170f * fraction).dp)
                .clip(RoundedCornerShape(14.dp))
                .background(accent)
        )
    }
}


@Composable
fun StudioEqualizerHostPage(
    onBack: () -> Unit
) {
    val prefs by MusicEqualizerPrefsStore.state.collectAsStateWithLifecycle()
    val uiState = remember(prefs) {
        MusicEqualizerState(
            enabled = prefs.enabled,
            mode = prefs.mode,
            mids = prefs.mids,
            treble = prefs.treble,
            bass = prefs.bass,
            bandsDb = prefs.bandsDb,
            activePreset = prefs.activePreset,
            autoEqProfile = prefs.autoEqProfile,
            progenitorReverbEnabled = prefs.progenitorReverbEnabled,
            reverbMix = prefs.reverbMix,
            spatial8dEnabled = prefs.spatial8dEnabled,
            spatial8dSpeed = prefs.spatial8dSpeed,
            spatial8dDepth = prefs.spatial8dDepth,
            stereoWidenerEnabled = prefs.stereoWidenerEnabled,
            stereoWidenerAmount = prefs.stereoWidenerAmount
        )
    }
    MusicEqualizerSettingsPage(
        state = uiState,
        onStateChange = { updated ->
            MusicEqualizerPrefsStore.update(
                StudioEqualizerPrefs(
                    enabled = updated.enabled,
                    mode = updated.mode,
                    mids = updated.mids,
                    treble = updated.treble,
                    bass = updated.bass,
                    bandsDb = updated.bandsDb,
                    activePreset = updated.activePreset,
                    autoEqProfile = updated.autoEqProfile,
                    progenitorReverbEnabled = updated.progenitorReverbEnabled,
                    reverbMix = updated.reverbMix,
                    spatial8dEnabled = updated.spatial8dEnabled,
                    spatial8dSpeed = updated.spatial8dSpeed,
                    spatial8dDepth = updated.spatial8dDepth,
                    stereoWidenerEnabled = updated.stereoWidenerEnabled,
                    stereoWidenerAmount = updated.stereoWidenerAmount
                )
            )
        },
        onBack = onBack
    )
}
