// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.settings.atelier

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brightness2
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Flare
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.InvertColors
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.kestrel.core.R
import com.kestrel.core.designsystem.AnisuFrostedTopBar
import com.kestrel.core.designsystem.KestrelTheme
import com.kestrel.core.designsystem.WithoutPlatformOverscroll
import com.kestrel.core.designsystem.computeOnAccent
import com.kestrel.core.designsystem.parseHexColorOrNull
import com.kestrel.core.designsystem.rememberAtelierAccentColor
import com.kestrel.core.preferences.AtelierFilmGrainLevel
import com.kestrel.core.preferences.AtelierLogoMotionStyle
import com.kestrel.core.preferences.AtelierPaletteSource
import com.kestrel.core.preferences.AtelierThemePolarity
import com.kestrel.core.preferences.AtelierTonalHarmony
import com.kestrel.core.preferences.KestrelAtelierStore
import com.kestrel.domain.model.AnisuUiRedesignSettings
import kotlin.math.roundToInt

private val AccentSeedSwatches = listOf(
    "#5AB8FF", "#38BDF8", "#34D399", "#FACC15", "#FB923C", "#F43F5E", "#E2E8F0", "#22D3EE"
)

/**
 * Chroma & Sky Studio:
 * - Polarity (Midnight / Daylight / System Sync) & OLED True Black
 * - Palette Source (Kizaku Palette / Wallpaper Adaptive / Custom Accent Hex)
 * - Tonal Harmonies, Ambient Bloom & Film Grain Overlay
 * - Sky Horizon Backdrop (bundled user image) + Custom Gallery Wallpaper + Retain Original Color
 * - Launch Emblem Motion (10 live-animated styles + Replay + Custom GIF/WebP/Image picker)
 */
@Composable
fun ChromaBackdropAtelierPage(
    settings: AnisuUiRedesignSettings,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val atelier by KestrelAtelierStore.state.collectAsStateWithLifecycle()
    val chroma = atelier.chroma
    val accent = rememberAtelierAccentColor(settings)
    val onAccent = computeOnAccent(accent)

    var hexDraft by remember(chroma.customSeedHex) { mutableStateOf(chroma.customSeedHex) }
    var replayEpoch by remember { mutableIntStateOf(0) }

    val wallpaperPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            KestrelAtelierStore.updateChroma {
                it.copy(customWallpaperUri = uri.toString(), useBundledSkyBackdrop = false)
            }
        }
    }

    val customEmblemPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            KestrelAtelierStore.updateChroma {
                it.copy(
                    customLogoUri = uri.toString(),
                    logoMotionStyle = AtelierLogoMotionStyle.CUSTOM_MEDIA
                )
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        AnisuFrostedTopBar(
            title = "Chroma & Sky Studio",
            subtitle = "Sky backdrop, palette, bloom, grain & launch emblem motion",
            onBack = onBack,
            blurSettings = settings.frostedBlur
        )

        WithoutPlatformOverscroll {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item { AtelierSectionHeader("Canvas Backdrop & Sky Horizon") }

                item {
                    AtelierCardGroup {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(148.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(18.dp))
                            ) {
                                when {
                                    chroma.customWallpaperUri.isNotBlank() -> {
                                        AsyncImage(
                                            model = chroma.customWallpaperUri,
                                            contentDescription = "Selected Wallpaper",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    chroma.useBundledSkyBackdrop -> {
                                        Image(
                                            painter = painterResource(id = R.drawable.kestrel_sky_backdrop),
                                            contentDescription = "Sky Horizon",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    else -> {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(
                                                    Brush.linearGradient(
                                                        listOf(Color(0xFF0E121B), accent.copy(alpha = 0.32f), Color(0xFF0A0C0F))
                                                    )
                                                )
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(
                                                    Color.Transparent,
                                                    Color.Black.copy(alpha = if (chroma.retainWallpaperOriginalColor) 0.35f else 0.72f)
                                                )
                                            )
                                        )
                                )
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(14.dp)
                                ) {
                                    Text(
                                        text = when {
                                            chroma.customWallpaperUri.isNotBlank() -> "Custom Gallery Backdrop"
                                            chroma.useBundledSkyBackdrop -> "Sky Horizon Wallpaper Active"
                                            else -> "Aura Glass Ambient Default"
                                        },
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (chroma.retainWallpaperOriginalColor) {
                                            "Original photo vibrancy preserved"
                                        } else {
                                            "Tuned with Aura dark scrim for contrast"
                                        },
                                        color = Color.White.copy(alpha = 0.72f),
                                        fontSize = 11.5.sp
                                    )
                                }
                            }

                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        KestrelAtelierStore.updateChroma {
                                            it.copy(useBundledSkyBackdrop = true, customWallpaperUri = "")
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent)
                                ) {
                                    Icon(Icons.Rounded.Landscape, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("Sky Backdrop", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { wallpaperPicker.launch(arrayOf("image/*")) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Rounded.Image, null, tint = KestrelTheme.colors.textPrimary, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("Gallery", color = KestrelTheme.colors.textPrimary, fontSize = 12.sp)
                                }
                            }
                            if (chroma.useBundledSkyBackdrop || chroma.customWallpaperUri.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                OutlinedButton(
                                    onClick = {
                                        KestrelAtelierStore.updateChroma {
                                            it.copy(useBundledSkyBackdrop = false, customWallpaperUri = "")
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Rounded.RestartAlt, null, tint = accent, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Reset to Aura Ambient Backdrop", color = accent, fontSize = 12.sp)
                                }
                            }
                        }

                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Rounded.InvertColors,
                            title = "Preserve Original Photo Tone",
                            subtitle = "Keep full wallpaper luminance instead of heavy dark tinting",
                            checked = chroma.retainWallpaperOriginalColor,
                            accent = accent,
                            onCheckedChange = { v ->
                                KestrelAtelierStore.updateChroma { it.copy(retainWallpaperOriginalColor = v) }
                            }
                        )
                    }
                }

                item { AtelierSectionHeader("Page Stage Backdrop") }

                item { PageStageControlsGroup(accent = accent) }

                item { AtelierSectionHeader("Theme Polarity & Palette") }

                item {
                    AtelierCardGroup {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Surface Polarity", color = KestrelTheme.colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(8.dp))
                            AtelierSegmentedBar(
                                options = AtelierThemePolarity.entries.map { it to it.displayLabel },
                                selected = chroma.themePolarity,
                                accent = accent,
                                onSelect = { p -> KestrelAtelierStore.updateChroma { it.copy(themePolarity = p) } }
                            )
                            Spacer(Modifier.height(14.dp))
                            Text("Accent Source", color = KestrelTheme.colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(8.dp))
                            AtelierSegmentedBar(
                                options = AtelierPaletteSource.entries.map { it to it.displayLabel },
                                selected = chroma.paletteSource,
                                accent = accent,
                                onSelect = { src -> KestrelAtelierStore.updateChroma { it.copy(paletteSource = src) } }
                            )

                            if (chroma.paletteSource == AtelierPaletteSource.CUSTOM_SEED) {
                                Spacer(Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    AccentSeedSwatches.forEach { hex ->
                                        val swatch = parseHexColorOrNull(hex) ?: accent
                                        val selected = chroma.customSeedHex.equals(hex, ignoreCase = true)
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(swatch)
                                                .border(
                                                    width = if (selected) 2.5.dp else 1.dp,
                                                    color = if (selected) KestrelTheme.colors.textPrimary else KestrelTheme.colors.borderStrong,
                                                    shape = CircleShape
                                                )
                                                .clickable {
                                                    hexDraft = hex
                                                    KestrelAtelierStore.updateChroma { it.copy(customSeedHex = hex) }
                                                }
                                        )
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = hexDraft,
                                    onValueChange = { raw ->
                                        hexDraft = raw
                                        if (parseHexColorOrNull(raw) != null) {
                                            KestrelAtelierStore.updateChroma { it.copy(customSeedHex = raw.trim()) }
                                        }
                                    },
                                    label = { Text("Custom Accent Hex (#RRGGBB)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = accent,
                                        unfocusedBorderColor = KestrelTheme.colors.borderSubtle,
                                        focusedTextColor = KestrelTheme.colors.textPrimary,
                                        unfocusedTextColor = KestrelTheme.colors.textPrimary
                                    )
                                )
                            }
                        }

                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Rounded.Brightness2,
                            title = "OLED Pitch Black",
                            subtitle = "Pure #000000 canvas for zero-glow dark screens",
                            checked = chroma.oledBlack,
                            accent = accent,
                            onCheckedChange = { v -> KestrelAtelierStore.updateChroma { it.copy(oledBlack = v) } }
                        )
                    }
                }

                item { AtelierSectionHeader("Atmosphere, Bloom & Film Grain") }

                item {
                    AtelierCardGroup {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AtelierPrefixIcon(Icons.Rounded.ColorLens, accent)
                                Spacer(Modifier.width(12.dp))
                                Text("Tonal Harmony", color = KestrelTheme.colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AtelierTonalHarmony.entries.forEach { harmony ->
                                    val selected = harmony == chroma.tonalHarmony
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (selected) accent else KestrelTheme.colors.surfaceHigh)
                                            .clickable {
                                                KestrelAtelierStore.updateChroma { it.copy(tonalHarmony = harmony) }
                                            }
                                            .padding(horizontal = 13.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = harmony.displayLabel,
                                            color = if (selected) onAccent else KestrelTheme.colors.textPrimary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                        AtelierRowDivider()
                        AtelierSliderRow(
                            icon = Icons.Rounded.Flare,
                            title = "Ambient Bloom Glow",
                            subtitle = "Soft top-corner radiance blended over canvas",
                            value = chroma.ambientBloomIntensity,
                            valueRange = 0f..1f,
                            displayValue = "${(chroma.ambientBloomIntensity * 100).roundToInt()}%",
                            accent = accent,
                            onValueChange = { v -> KestrelAtelierStore.updateChroma { it.copy(ambientBloomIntensity = v) } }
                        )
                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Rounded.Grain,
                            title = "Cinema Film Grain",
                            subtitle = "Subtle analog texture across dark translucent cards",
                            checked = chroma.filmGrainOverlay,
                            accent = accent,
                            onCheckedChange = { v -> KestrelAtelierStore.updateChroma { it.copy(filmGrainOverlay = v) } }
                        )
                        if (chroma.filmGrainOverlay) {
                            AtelierRowDivider()
                            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                                AtelierSegmentedBar(
                                    options = AtelierFilmGrainLevel.entries.map { it to it.displayLabel },
                                    selected = chroma.filmGrainLevel,
                                    accent = accent,
                                    onSelect = { lvl -> KestrelAtelierStore.updateChroma { it.copy(filmGrainLevel = lvl) } }
                                )
                            }
                        }
                    }
                }

                item { AtelierSectionHeader("Launch Emblem Motion (10 Styles)") }

                item {
                    AtelierCardGroup {
                        Column(modifier = Modifier.padding(16.dp)) {
                            EmblemMotionLiveStage(
                                style = chroma.logoMotionStyle,
                                customLogoUri = chroma.customLogoUri,
                                accent = accent,
                                replayEpoch = replayEpoch
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { replayEpoch++ },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent)
                                ) {
                                    Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("Replay Motion", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { customEmblemPicker.launch(arrayOf("image/*")) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Rounded.PlayCircle, null, tint = KestrelTheme.colors.textPrimary, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("Pick GIF / Logo", color = KestrelTheme.colors.textPrimary, fontSize = 12.sp)
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                AtelierLogoMotionStyle.entries.forEach { motion ->
                                    val selected = motion == chroma.logoMotionStyle
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (selected) accent.copy(alpha = 0.16f) else KestrelTheme.colors.surface)
                                            .border(
                                                1.dp,
                                                if (selected) accent else KestrelTheme.colors.borderSubtle,
                                                RoundedCornerShape(12.dp)
                                            )
                                            .clickable {
                                                KestrelAtelierStore.updateChroma { it.copy(logoMotionStyle = motion) }
                                                replayEpoch++
                                            }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (motion == AtelierLogoMotionStyle.CUSTOM_MEDIA) Icons.Rounded.Image else Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = if (selected) accent else KestrelTheme.colors.textSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(motion.displayLabel, color = KestrelTheme.colors.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                                            Text(motion.description, color = KestrelTheme.colors.textSecondary, fontSize = 11.sp)
                                        }
                                        if (selected) {
                                            Icon(Icons.Rounded.Tune, null, tint = accent, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmblemMotionLiveStage(
    style: AtelierLogoMotionStyle,
    customLogoUri: String,
    accent: Color,
    replayEpoch: Int
) {
    val transition = rememberInfiniteTransition(label = "emblem_motion_$replayEpoch")
    val pulse by transition.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )
    val spin by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(3800, easing = LinearEasing), RepeatMode.Restart),
        label = "spin"
    )
    val floatY by transition.animateFloat(
        initialValue = -8f,
        targetValue = 8f,
        animationSpec = infiniteRepeatable(tween(1900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "floatY"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(126.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF0D1017))
            .border(1.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(18.dp)),
        contentAlignment = Alignment.Center
    ) {
        val motionModifier = when (style) {
            AtelierLogoMotionStyle.NONE -> Modifier
            AtelierLogoMotionStyle.ORBIT_PULSE, AtelierLogoMotionStyle.HALO_BLOOM, AtelierLogoMotionStyle.HEARTBEAT_GLOW ->
                Modifier.graphicsLayer { scaleX = pulse; scaleY = pulse }
            AtelierLogoMotionStyle.KINETIC_RING, AtelierLogoMotionStyle.PRISM_SHIMMER ->
                Modifier.graphicsLayer { rotationZ = spin }
            AtelierLogoMotionStyle.SKY_FLOAT, AtelierLogoMotionStyle.AURORA_SWEEP ->
                Modifier.graphicsLayer { translationY = floatY }
            AtelierLogoMotionStyle.GLASS_FLIP ->
                Modifier.graphicsLayer { rotationY = spin * 0.5f }
            AtelierLogoMotionStyle.CUSTOM_MEDIA ->
                Modifier.graphicsLayer { scaleX = 0.96f + (pulse - 0.9f) * 0.35f; scaleY = 0.96f + (pulse - 0.9f) * 0.35f }
        }

        Box(
            modifier = Modifier
                .size(72.dp)
                .then(motionModifier)
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.linearGradient(
                        listOf(accent.copy(alpha = 0.35f), Color(0xFF1A202E))
                    )
                )
                .border(2.dp, accent, RoundedCornerShape(22.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (style == AtelierLogoMotionStyle.CUSTOM_MEDIA && customLogoUri.isNotBlank()) {
                AsyncImage(
                    model = customLogoUri,
                    contentDescription = "Custom Emblem",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = "K",
                    color = Color.White,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
        Text(
            text = style.displayLabel,
            color = Color.White.copy(alpha = 0.60f),
            fontSize = 11.sp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp)
        )
    }
}
