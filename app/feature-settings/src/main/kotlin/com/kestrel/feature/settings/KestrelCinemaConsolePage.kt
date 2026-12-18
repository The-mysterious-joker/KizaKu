// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ClosedCaption
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ColorLens
import androidx.compose.material.icons.outlined.FastForward
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.HighQuality
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.LinearScale
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.Speaker
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VideoSettings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kestrel.core.designsystem.AnisuFrostedTopBar
import com.kestrel.core.designsystem.KestrelTheme
import com.kestrel.core.preferences.AudioOutputDriver
import com.kestrel.core.preferences.CaptionEdgeStyle
import com.kestrel.core.preferences.CaptionTypeface
import com.kestrel.core.preferences.CinemaConsoleConfig
import com.kestrel.core.preferences.CinemaFrameFit
import com.kestrel.core.preferences.CinemaOrientationLock
import com.kestrel.core.preferences.CinemaOverlaySkin
import com.kestrel.core.preferences.CinemaSkinBlueprint
import com.kestrel.core.preferences.CinemaTonePalette
import com.kestrel.core.preferences.FrameCompositorEngine
import com.kestrel.core.preferences.GestureMeterSkin
import com.kestrel.core.preferences.GpuPerformanceTier
import com.kestrel.core.preferences.HardwareDecodeMode
import com.kestrel.core.preferences.KestrelStudioConfigStore
import com.kestrel.core.preferences.SuperScalePipelineMode
import com.kestrel.core.preferences.TimelineRailStyle
import com.kestrel.core.preferences.rememberCinemaConsoleConfig
import com.kestrel.domain.model.FrostedBlurSettings
import java.util.Locale
import kotlin.math.roundToInt

private enum class CinemaPickerDialog {
    NONE,
    SCREEN_LOCK,
    BASE_TEMPO,
    FRAME_FIT,
    OVERLAY_SKIN,
    BLUEPRINT_VAULT,
    GESTURE_METER,
    TIMELINE_RAIL,
    TOUCH_ZONES,
    CAPTION_LANG,
    TRANSLATE_TARGET,
    CAPTION_TYPEFACE,
    CAPTION_EDGE,
    CAPTION_TEXT_COLOR,
    CAPTION_EDGE_COLOR,
    CAPTION_BG_COLOR,
    GPU_TIER,
    SHADER_PIPELINE,
    DECODE_STRATEGY,
    FRAME_COMPOSITOR,
    AUDIO_DRIVER,
    LAB_DIRECTIVES
}

private val KestrelCaptionColorSwatches = listOf(
    0xFFFFFFFFL to "Pure White",
    0xFFFFF176L to "Cinema Gold",
    0xFF64FFDAL to "Mint Glow",
    0xFF82B1FFL to "Sky Blue",
    0xFFFF8A65L to "Warm Coral",
    0xFF000000L to "Obsidian Black",
    0xFF141820L to "Charcoal"
)

/**
 * Native Aura Glass Cinema Console settings screen.
 * Uses transparent canvas so Kestrel's existing AnisuAmbientCirclesBackground, dynamic theme swatch,
 * and AnisuFrostedCard / AnisuFrostedTopBar render identically to Playback & Player and Server Search.
 */
@Composable
fun KestrelCinemaConsolePage(
    onBack: (() -> Unit)? = null,
    blurSettings: FrostedBlurSettings = FrostedBlurSettings.PixelOsDefault,
    accent: Color = KestrelTheme.colors.accent,
    onAccent: Color = Color.Black,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val store = remember(context) { KestrelStudioConfigStore.get(context) }
    val config = rememberCinemaConsoleConfig()

    var activeDialog by remember { mutableStateOf(CinemaPickerDialog.NONE) }
    var expandSkin by remember { mutableStateOf(false) }
    var expandTouch by remember { mutableStateOf(true) }
    var expandSkip by remember { mutableStateOf(false) }
    var expandCaptions by remember { mutableStateOf(false) }
    var expandSuperScale by remember { mutableStateOf(false) }
    var expandHardware by remember { mutableStateOf(false) }

    val topPadding = if (onBack != null) 92.dp else 12.dp

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = topPadding, start = 16.dp, end = 16.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. QUICK DEFAULTS
            item {
                StudioSectionCaption("QUICK PLAYBACK DEFAULTS")
                StudioSurfaceCard(blurSettings = blurSettings) {
                    StudioNavTile(
                        icon = Icons.Outlined.ScreenRotation,
                        title = "Screen Orientation Lock",
                        subtitle = config.screenLockMode.displayName,
                        accent = accent,
                        onClick = { activeDialog = CinemaPickerDialog.SCREEN_LOCK }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioNavTile(
                        icon = Icons.Outlined.Speed,
                        title = "Base Playback Tempo",
                        subtitle = String.format(Locale.US, "%.2fx default speed", config.baseTempo),
                        accent = accent,
                        onClick = { activeDialog = CinemaPickerDialog.BASE_TEMPO }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioNavTile(
                        icon = Icons.Outlined.AspectRatio,
                        title = "Default Frame Fit",
                        subtitle = config.frameFitStyle.displayName,
                        accent = accent,
                        onClick = { activeDialog = CinemaPickerDialog.FRAME_FIT }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioSwitchTile(
                        icon = Icons.Outlined.OpenInNew,
                        title = "External Player Handoff",
                        subtitle = "Launch resolved streams in an external video player app",
                        checked = config.handoffExternalApp,
                        accent = accent,
                        onCheckedChange = { v -> store.updateCinema { it.copy(handoffExternalApp = v) } }
                    )
                }
            }

            // 2. TOUCH, SEEKING & GESTURES
            item {
                StudioSectionCaption("CONTROLS & GESTURES")
                StudioAccordionCard(
                    icon = Icons.Outlined.TouchApp,
                    title = "Touch Zones & Seeking",
                    subtitle = "Quick hop ${config.quickHopSeconds}s · Burst jump +${config.burstJumpSeconds}s",
                    expanded = expandTouch,
                    accent = accent,
                    blurSettings = blurSettings,
                    onToggle = { expandTouch = !expandTouch }
                ) {
                    StudioNavTile(
                        icon = Icons.Outlined.Tune,
                        title = "Touch Zone Partitions",
                        subtitle = "Brightness ${config.luminanceZonePercent}% · Chrome ${config.topChromeZonePercent}% · Volume ${config.acousticZonePercent}%",
                        accent = accent,
                        onClick = { activeDialog = CinemaPickerDialog.TOUCH_ZONES }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioSwitchTile(
                        icon = Icons.Outlined.LinearScale,
                        title = "Vertical Edge Sliders",
                        subtitle = "Swipe left edge for brightness and right edge for volume",
                        checked = config.verticalEdgeSliders,
                        accent = accent,
                        onCheckedChange = { v -> store.updateCinema { it.copy(verticalEdgeSliders = v) } }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioSwitchTile(
                        icon = Icons.Outlined.FastForward,
                        title = "Press & Hold 2.0x Turbo",
                        subtitle = "Hold anywhere on the player viewport to boost speed temporarily",
                        checked = config.pressHoldTurbo,
                        accent = accent,
                        onCheckedChange = { v -> store.updateCinema { it.copy(pressHoldTurbo = v) } }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioSwitchTile(
                        icon = Icons.Outlined.TouchApp,
                        title = "Horizontal Scrub Swipe",
                        subtitle = "Drag horizontally across the video to seek timeline smoothly",
                        checked = config.horizontalScrubSwipe,
                        accent = accent,
                        onCheckedChange = { v -> store.updateCinema { it.copy(horizontalScrubSwipe = v) } }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioSwitchTile(
                        icon = Icons.Outlined.PhotoCamera,
                        title = "Live Frame Scrub Preview",
                        subtitle = "Show timestamp preview pill while scrubbing",
                        checked = config.liveFrameScrubPreview,
                        accent = accent,
                        onCheckedChange = { v -> store.updateCinema { it.copy(liveFrameScrubPreview = v) } }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioSliderTile(
                        icon = Icons.Outlined.FastForward,
                        title = "Double-Tap Quick Hop",
                        valueLabel = "Seek jump per double-tap gesture",
                        badgeText = "${config.quickHopSeconds}s",
                        value = config.quickHopSeconds.toFloat(),
                        range = 5f..30f,
                        accent = accent,
                        onValueChange = { v -> store.updateCinema { it.copy(quickHopSeconds = v.roundToInt()) } }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioSliderTile(
                        icon = Icons.Outlined.SkipNext,
                        title = "Burst Jump Interval (More Drawer)",
                        valueLabel = "Instant skip distance triggered from Player → More",
                        badgeText = "+${config.burstJumpSeconds}s",
                        value = config.burstJumpSeconds.toFloat(),
                        range = 30f..120f,
                        accent = accent,
                        onValueChange = { v -> store.updateCinema { it.copy(burstJumpSeconds = v.roundToInt()) } }
                    )
                }
            }

            // 3. OVERLAY STYLE & BLUEPRINTS
            item {
                StudioAccordionCard(
                    icon = Icons.Outlined.Layers,
                    title = "HUD Skin & Timeline Style",
                    subtitle = "${config.overlaySkin.displayName} · ${config.timelineRailStyle.displayName}",
                    expanded = expandSkin,
                    accent = accent,
                    blurSettings = blurSettings,
                    onToggle = { expandSkin = !expandSkin }
                ) {
                    StudioNavTile(
                        icon = Icons.Outlined.Palette,
                        title = "Overlay Aesthetic",
                        subtitle = config.overlaySkin.displayName,
                        accent = accent,
                        onClick = { activeDialog = CinemaPickerDialog.OVERLAY_SKIN }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioNavTile(
                        icon = Icons.Outlined.Code,
                        title = "Skin Blueprint Vault",
                        subtitle = "${config.importedBlueprints.size} saved JSON blueprint(s)",
                        accent = accent,
                        onClick = { activeDialog = CinemaPickerDialog.BLUEPRINT_VAULT }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioNavTile(
                        icon = Icons.Outlined.Tune,
                        title = "Gesture Meter Style",
                        subtitle = config.gestureMeterSkin.displayName,
                        accent = accent,
                        onClick = { activeDialog = CinemaPickerDialog.GESTURE_METER }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioNavTile(
                        icon = Icons.Outlined.LinearScale,
                        title = "Timeline Rail Style",
                        subtitle = config.timelineRailStyle.displayName,
                        accent = accent,
                        onClick = { activeDialog = CinemaPickerDialog.TIMELINE_RAIL }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioSwitchTile(
                        icon = Icons.Outlined.AutoAwesome,
                        title = "Smooth Overlay Transitions",
                        subtitle = "Animate player chrome fade-in and fade-out",
                        checked = config.smoothOverlayMotion,
                        accent = accent,
                        onCheckedChange = { v -> store.updateCinema { it.copy(smoothOverlayMotion = v) } }
                    )
                }
            }

            // 4. SMART SEGMENT BYPASS
            item {
                StudioSectionCaption("SMART SEGMENT SKIP & PROGRESS")
                StudioAccordionCard(
                    icon = Icons.Outlined.SkipNext,
                    title = "Auto-Skip & Completion",
                    subtitle = if (config.smartBypassEnabled) "Active · Complete at ${config.completionThresholdPercent}%" else "Disabled",
                    expanded = expandSkip,
                    accent = accent,
                    blurSettings = blurSettings,
                    onToggle = { expandSkip = !expandSkip }
                ) {
                    StudioSwitchTile(
                        icon = Icons.Outlined.SkipNext,
                        title = "Smart Segment Bypass",
                        subtitle = "Automatically skip detected OP, ED, and recap segments",
                        checked = config.smartBypassEnabled,
                        accent = accent,
                        onCheckedChange = { v -> store.updateCinema { it.copy(smartBypassEnabled = v) } }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioSwitchTile(
                        icon = Icons.Outlined.FastForward,
                        title = "Auto-Bypass Opening (OP)",
                        subtitle = "Jump past opening theme automatically with Undo chip",
                        checked = config.autoBypassOpening,
                        accent = accent,
                        onCheckedChange = { v -> store.updateCinema { it.copy(autoBypassOpening = v) } }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioSwitchTile(
                        icon = Icons.Outlined.FastForward,
                        title = "Auto-Bypass Ending (ED)",
                        subtitle = "Jump past ending credits automatically",
                        checked = config.autoBypassEnding,
                        accent = accent,
                        onCheckedChange = { v -> store.updateCinema { it.copy(autoBypassEnding = v) } }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioSwitchTile(
                        icon = Icons.Outlined.FastForward,
                        title = "Auto-Bypass Recap",
                        subtitle = "Skip previous-episode recap markers when present",
                        checked = config.autoBypassRecap,
                        accent = accent,
                        onCheckedChange = { v -> store.updateCinema { it.copy(autoBypassRecap = v) } }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioSwitchTile(
                        icon = Icons.Outlined.Tune,
                        title = "Skip Once Per Session",
                        subtitle = "Do not re-trigger auto-skip if you manually seek back",
                        checked = config.bypassOncePerRun,
                        accent = accent,
                        onCheckedChange = { v -> store.updateCinema { it.copy(bypassOncePerRun = v) } }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioSliderTile(
                        icon = Icons.Outlined.SkipNext,
                        title = "Episode Completion Threshold",
                        valueLabel = "Mark watched once playback crosses this point",
                        badgeText = "${config.completionThresholdPercent}%",
                        value = config.completionThresholdPercent.toFloat(),
                        range = 70f..98f,
                        accent = accent,
                        onValueChange = { v -> store.updateCinema { it.copy(completionThresholdPercent = v.roundToInt()) } }
                    )
                }
            }

            // 5. CAPTIONS & LIVE TRANSLATION
            item {
                StudioSectionCaption("CAPTIONS & LIVE TRANSLATION")
                StudioAccordionCard(
                    icon = Icons.Outlined.Subtitles,
                    title = "Caption Styling & Translation",
                    subtitle = if (config.liveCaptionTranslate) "Live translate → ${labelForLang(config.translateTargetLang)}" else "${config.captionTypeface.displayName} · ${config.captionSizeSp.roundToInt()}sp",
                    expanded = expandCaptions,
                    accent = accent,
                    blurSettings = blurSettings,
                    onToggle = { expandCaptions = !expandCaptions }
                ) {
                    // Live Caption Preview Strip
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.Black.copy(alpha = 0.55f))
                            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 14.dp, vertical = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val previewBg = Color(config.captionBackdropColorHex).copy(alpha = (config.captionOpacity * 0.65f).coerceIn(0f, 1f))
                        val previewFont = when (config.captionTypeface) {
                            CaptionTypeface.ROUNDED_CLEAN, CaptionTypeface.EDITORIAL_SANS -> FontFamily.SansSerif
                            CaptionTypeface.CINEMA_SERIF -> FontFamily.Serif
                            CaptionTypeface.MONO_TIMECODE -> FontFamily.Monospace
                            CaptionTypeface.BOLD_THEATER -> FontFamily.SansSerif
                        }
                        Text(
                            text = "“The wind rises across the quiet harbor.”",
                            color = Color(config.captionTextColorHex).copy(alpha = config.captionOpacity),
                            fontFamily = previewFont,
                            fontWeight = if (config.captionTypeface == CaptionTypeface.BOLD_THEATER) FontWeight.Bold else FontWeight.Medium,
                            fontSize = config.captionSizeSp.coerceIn(12f, 24f).sp,
                            textAlign = TextAlign.Center,
                            style = TextStyle(
                                shadow = if (config.captionEdgeStyle != CaptionEdgeStyle.NONE) {
                                    Shadow(
                                        color = Color(config.captionEdgeColorHex),
                                        offset = Offset(1.5f, 1.5f),
                                        blurRadius = 3f
                                    )
                                } else null
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(previewBg)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioNavTile(
                        icon = Icons.Outlined.ClosedCaption,
                        title = "Preferred Caption Track",
                        subtitle = labelForLang(config.preferredCaptionLang),
                        accent = accent,
                        onClick = { activeDialog = CinemaPickerDialog.CAPTION_LANG }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioSwitchTile(
                        icon = Icons.Outlined.Translate,
                        title = "Live On-Device Caption Translation",
                        subtitle = "Translate subtitle cues in real time via ML Kit",
                        checked = config.liveCaptionTranslate,
                        accent = accent,
                        onCheckedChange = { v -> store.updateCinema { it.copy(liveCaptionTranslate = v) } }
                    )
                    if (config.liveCaptionTranslate) {
                        HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                        StudioNavTile(
                            icon = Icons.Outlined.Translate,
                            title = "Translation Target Language",
                            subtitle = labelForLang(config.translateTargetLang),
                            accent = accent,
                            onClick = { activeDialog = CinemaPickerDialog.TRANSLATE_TARGET }
                        )
                    }
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioSwitchTile(
                        icon = Icons.Outlined.AutoAwesome,
                        title = "Enhanced Styled Captions",
                        subtitle = "Apply custom Kestrel typeface, outline & safe margin",
                        checked = config.enhancedStyledCaptions,
                        accent = accent,
                        onCheckedChange = { v -> store.updateCinema { it.copy(enhancedStyledCaptions = v) } }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioSwitchTile(
                        icon = Icons.Outlined.Subtitles,
                        title = "Smooth Caption Crossfade",
                        subtitle = "Gently crossfade translated subtitle lines",
                        checked = config.captionCrossfade,
                        accent = accent,
                        onCheckedChange = { v -> store.updateCinema { it.copy(captionCrossfade = v) } }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioNavTile(
                        icon = Icons.Outlined.FormatSize,
                        title = "Caption Typeface",
                        subtitle = config.captionTypeface.displayName,
                        accent = accent,
                        onClick = { activeDialog = CinemaPickerDialog.CAPTION_TYPEFACE }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioNavTile(
                        icon = Icons.Outlined.Tune,
                        title = "Caption Edge Style",
                        subtitle = config.captionEdgeStyle.displayName,
                        accent = accent,
                        onClick = { activeDialog = CinemaPickerDialog.CAPTION_EDGE }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioNavTile(
                        icon = Icons.Outlined.ColorLens,
                        title = "Caption Text Color",
                        subtitle = nameForSwatch(config.captionTextColorHex),
                        accent = accent,
                        onClick = { activeDialog = CinemaPickerDialog.CAPTION_TEXT_COLOR }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioNavTile(
                        icon = Icons.Outlined.ColorLens,
                        title = "Caption Outline & Backdrop Color",
                        subtitle = "Edge: ${nameForSwatch(config.captionEdgeColorHex)} · Bg: ${nameForSwatch(config.captionBackdropColorHex)}",
                        accent = accent,
                        onClick = { activeDialog = CinemaPickerDialog.CAPTION_BG_COLOR }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioSliderTile(
                        icon = Icons.Outlined.FormatSize,
                        title = "Caption Font Size",
                        valueLabel = "Text scale rendered over video",
                        badgeText = "${config.captionSizeSp.roundToInt()}sp",
                        value = config.captionSizeSp,
                        range = 12f..32f,
                        accent = accent,
                        onValueChange = { v -> store.updateCinema { it.copy(captionSizeSp = v) } }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioSliderTile(
                        icon = Icons.Outlined.Tune,
                        title = "Caption Opacity",
                        valueLabel = "Overall caption visibility",
                        badgeText = "${(config.captionOpacity * 100f).roundToInt()}%",
                        value = config.captionOpacity,
                        range = 0.35f..1.0f,
                        accent = accent,
                        onValueChange = { v -> store.updateCinema { it.copy(captionOpacity = v) } }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioSliderTile(
                        icon = Icons.Outlined.AspectRatio,
                        title = "Bottom Safe Margin",
                        valueLabel = "Vertical lift above the bottom screen edge",
                        badgeText = "${config.captionBottomOffsetDp}dp",
                        value = config.captionBottomOffsetDp.toFloat(),
                        range = 0f..80f,
                        accent = accent,
                        onValueChange = { v -> store.updateCinema { it.copy(captionBottomOffsetDp = v.roundToInt()) } }
                    )
                }
            }

            // 6. SUPERSCALE & TONE GRADING
            item {
                StudioSectionCaption("SUPERSCALE & TONE GRADING")
                StudioAccordionCard(
                    icon = Icons.Outlined.HighQuality,
                    title = "SuperScale & Color Grading FX",
                    subtitle = "${config.shaderPipelineMode.displayName} · ${config.tonePalette.displayName}",
                    expanded = expandSuperScale,
                    accent = accent,
                    blurSettings = blurSettings,
                    onToggle = { expandSuperScale = !expandSuperScale }
                ) {
                    StudioSwitchTile(
                        icon = Icons.Outlined.AutoAwesome,
                        title = "Enable SuperScale Shader Pipeline",
                        subtitle = "Activate GPU reconstruction & tone grading passes",
                        checked = config.superScalePackInstalled,
                        accent = accent,
                        onCheckedChange = { v -> store.updateCinema { it.copy(superScalePackInstalled = v) } }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioNavTile(
                        icon = Icons.Outlined.Memory,
                        title = "GPU Performance Tier",
                        subtitle = config.gpuTierProfile.displayName,
                        accent = accent,
                        onClick = { activeDialog = CinemaPickerDialog.GPU_TIER }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioNavTile(
                        icon = Icons.Outlined.HighQuality,
                        title = "SuperScale Reconstruction Mode",
                        subtitle = "${config.shaderPipelineMode.displayName} — ${config.shaderPipelineMode.summary}",
                        accent = accent,
                        onClick = { activeDialog = CinemaPickerDialog.SHADER_PIPELINE }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Tone Grading Palette",
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CinemaTonePalette.entries.forEach { palette ->
                                val selected = config.tonePalette == palette
                                Column(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (selected) accent.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.06f))
                                        .border(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) accent else Color.White.copy(alpha = 0.12f),
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .clickable { store.updateCinema { it.copy(tonePalette = palette) } }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Box(Modifier.size(12.dp).clip(CircleShape).background(Color(palette.swatchA)))
                                        Box(Modifier.size(12.dp).clip(CircleShape).background(Color(palette.swatchB)))
                                        Box(Modifier.size(12.dp).clip(CircleShape).background(Color(palette.swatchC)))
                                    }
                                    Text(
                                        text = palette.displayName,
                                        color = if (selected) Color.White else Color.White.copy(alpha = 0.78f),
                                        fontSize = 11.5.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 7. HARDWARE & PIPELINE
            item {
                StudioSectionCaption("CORE PIPELINE & HARDWARE")
                StudioAccordionCard(
                    icon = Icons.Outlined.VideoSettings,
                    title = "Decoder, Audio & MediaSession",
                    subtitle = "${config.decodeStrategy.displayName} · ${config.audioOutputRoute.displayName}",
                    expanded = expandHardware,
                    accent = accent,
                    blurSettings = blurSettings,
                    onToggle = { expandHardware = !expandHardware }
                ) {
                    StudioNavTile(
                        icon = Icons.Outlined.Memory,
                        title = "Hardware Decode Strategy",
                        subtitle = "${config.decodeStrategy.displayName} (${config.decodeStrategy.badge})",
                        accent = accent,
                        onClick = { activeDialog = CinemaPickerDialog.DECODE_STRATEGY }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioNavTile(
                        icon = Icons.Outlined.VideoSettings,
                        title = "Frame Compositor Engine",
                        subtitle = config.frameCompositor.displayName,
                        accent = accent,
                        onClick = { activeDialog = CinemaPickerDialog.FRAME_COMPOSITOR }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioNavTile(
                        icon = Icons.Outlined.Speaker,
                        title = "Audio Output Driver",
                        subtitle = config.audioOutputRoute.displayName,
                        accent = accent,
                        onClick = { activeDialog = CinemaPickerDialog.AUDIO_DRIVER }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioSwitchTile(
                        icon = Icons.Outlined.PhotoCamera,
                        title = "Capture Exit Frame",
                        subtitle = "Snapshot the last watched frame on player close",
                        checked = config.captureExitFrame,
                        accent = accent,
                        onCheckedChange = { v -> store.updateCinema { it.copy(captureExitFrame = v) } }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioSwitchTile(
                        icon = Icons.Outlined.Headphones,
                        title = "Headset & Lockscreen MediaSession",
                        subtitle = "Enable Bluetooth play/pause/skip controls via Media3",
                        checked = config.headsetMediaSession,
                        accent = accent,
                        onCheckedChange = { v -> store.updateCinema { it.copy(headsetMediaSession = v) } }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioSwitchTile(
                        icon = Icons.Outlined.Code,
                        title = "Unlock Lab Pipeline Directives",
                        subtitle = "Enable custom decoder key=value overrides",
                        checked = config.labTuningUnlocked,
                        accent = accent,
                        onCheckedChange = { v -> store.updateCinema { it.copy(labTuningUnlocked = v) } }
                    )
                    if (config.labTuningUnlocked) {
                        HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                        StudioNavTile(
                            icon = Icons.Outlined.Code,
                            title = "Edit Custom Directives",
                            subtitle = "${config.parseDirectives().size} active directive(s)",
                            accent = accent,
                            onClick = { activeDialog = CinemaPickerDialog.LAB_DIRECTIVES }
                        )
                    }
                }
            }
        }

        if (onBack != null) {
            AnisuFrostedTopBar(
                title = "Cinema Console",
                onBack = onBack,
                blurSettings = blurSettings
            )
        }
    }

    // PICKER DIALOGS
    when (activeDialog) {
        CinemaPickerDialog.NONE -> Unit
        CinemaPickerDialog.SCREEN_LOCK -> StudioRadioPickerDialog(
            title = "Screen Orientation Lock",
            options = CinemaOrientationLock.entries,
            selected = config.screenLockMode,
            labelOf = { it.displayName },
            accent = accent,
            onAccent = onAccent,
            onSelect = { v ->
                store.updateCinema { it.copy(screenLockMode = v) }
                activeDialog = CinemaPickerDialog.NONE
            },
            onDismiss = { activeDialog = CinemaPickerDialog.NONE }
        )
        CinemaPickerDialog.BASE_TEMPO -> StudioRadioPickerDialog(
            title = "Base Playback Tempo",
            options = CinemaConsoleConfig.AVAILABLE_TEMPOS,
            selected = config.baseTempo,
            labelOf = { String.format(Locale.US, "%.2fx", it) },
            accent = accent,
            onAccent = onAccent,
            onSelect = { v ->
                store.updateCinema { it.copy(baseTempo = v) }
                activeDialog = CinemaPickerDialog.NONE
            },
            onDismiss = { activeDialog = CinemaPickerDialog.NONE }
        )
        CinemaPickerDialog.FRAME_FIT -> StudioRadioPickerDialog(
            title = "Default Frame Fit",
            options = CinemaFrameFit.entries,
            selected = config.frameFitStyle,
            labelOf = { it.displayName },
            accent = accent,
            onAccent = onAccent,
            onSelect = { v ->
                store.updateCinema { it.copy(frameFitStyle = v) }
                activeDialog = CinemaPickerDialog.NONE
            },
            onDismiss = { activeDialog = CinemaPickerDialog.NONE }
        )
        CinemaPickerDialog.OVERLAY_SKIN -> StudioRadioPickerDialog(
            title = "Overlay Aesthetic",
            options = CinemaOverlaySkin.entries,
            selected = config.overlaySkin,
            labelOf = { it.displayName },
            accent = accent,
            onAccent = onAccent,
            onSelect = { v ->
                store.updateCinema { it.copy(overlaySkin = v, activeBlueprintId = null) }
                activeDialog = CinemaPickerDialog.NONE
            },
            onDismiss = { activeDialog = CinemaPickerDialog.NONE }
        )
        CinemaPickerDialog.GESTURE_METER -> StudioRadioPickerDialog(
            title = "Gesture Meter Style",
            options = GestureMeterSkin.entries,
            selected = config.gestureMeterSkin,
            labelOf = { it.displayName },
            accent = accent,
            onAccent = onAccent,
            onSelect = { v ->
                store.updateCinema { it.copy(gestureMeterSkin = v) }
                activeDialog = CinemaPickerDialog.NONE
            },
            onDismiss = { activeDialog = CinemaPickerDialog.NONE }
        )
        CinemaPickerDialog.TIMELINE_RAIL -> StudioRadioPickerDialog(
            title = "Timeline Rail Style",
            options = TimelineRailStyle.entries,
            selected = config.timelineRailStyle,
            labelOf = { it.displayName },
            accent = accent,
            onAccent = onAccent,
            onSelect = { v ->
                store.updateCinema { it.copy(timelineRailStyle = v, forceCustomTimelineRail = true) }
                activeDialog = CinemaPickerDialog.NONE
            },
            onDismiss = { activeDialog = CinemaPickerDialog.NONE }
        )
        CinemaPickerDialog.CAPTION_LANG -> StudioRadioPickerDialog(
            title = "Preferred Caption Track",
            options = CinemaConsoleConfig.CAPTION_LANGUAGES,
            selected = CinemaConsoleConfig.CAPTION_LANGUAGES.firstOrNull { it.first == config.preferredCaptionLang }
                ?: CinemaConsoleConfig.CAPTION_LANGUAGES.first(),
            labelOf = { it.second },
            accent = accent,
            onAccent = onAccent,
            onSelect = { v ->
                store.updateCinema { it.copy(preferredCaptionLang = v.first) }
                activeDialog = CinemaPickerDialog.NONE
            },
            onDismiss = { activeDialog = CinemaPickerDialog.NONE }
        )
        CinemaPickerDialog.TRANSLATE_TARGET -> StudioRadioPickerDialog(
            title = "Translation Target Language",
            options = CinemaConsoleConfig.CAPTION_LANGUAGES.filter { it.first != "none" },
            selected = CinemaConsoleConfig.CAPTION_LANGUAGES.firstOrNull { it.first == config.translateTargetLang }
                ?: ("en" to "English"),
            labelOf = { it.second },
            accent = accent,
            onAccent = onAccent,
            onSelect = { v ->
                store.updateCinema { it.copy(translateTargetLang = v.first) }
                activeDialog = CinemaPickerDialog.NONE
            },
            onDismiss = { activeDialog = CinemaPickerDialog.NONE }
        )
        CinemaPickerDialog.CAPTION_TYPEFACE -> StudioRadioPickerDialog(
            title = "Caption Typeface",
            options = CaptionTypeface.entries,
            selected = config.captionTypeface,
            labelOf = { it.displayName },
            accent = accent,
            onAccent = onAccent,
            onSelect = { v ->
                store.updateCinema { it.copy(captionTypeface = v) }
                activeDialog = CinemaPickerDialog.NONE
            },
            onDismiss = { activeDialog = CinemaPickerDialog.NONE }
        )
        CinemaPickerDialog.CAPTION_EDGE -> StudioRadioPickerDialog(
            title = "Caption Edge Style",
            options = CaptionEdgeStyle.entries,
            selected = config.captionEdgeStyle,
            labelOf = { it.displayName },
            accent = accent,
            onAccent = onAccent,
            onSelect = { v ->
                store.updateCinema { it.copy(captionEdgeStyle = v) }
                activeDialog = CinemaPickerDialog.NONE
            },
            onDismiss = { activeDialog = CinemaPickerDialog.NONE }
        )
        CinemaPickerDialog.CAPTION_TEXT_COLOR -> StudioRadioPickerDialog(
            title = "Caption Text Color",
            options = KestrelCaptionColorSwatches,
            selected = KestrelCaptionColorSwatches.firstOrNull { it.first == config.captionTextColorHex }
                ?: KestrelCaptionColorSwatches.first(),
            labelOf = { it.second },
            accent = accent,
            onAccent = onAccent,
            onSelect = { v ->
                store.updateCinema { it.copy(captionTextColorHex = v.first) }
                activeDialog = CinemaPickerDialog.NONE
            },
            onDismiss = { activeDialog = CinemaPickerDialog.NONE }
        )
        CinemaPickerDialog.CAPTION_EDGE_COLOR, CinemaPickerDialog.CAPTION_BG_COLOR -> StudioRadioPickerDialog(
            title = "Caption Backdrop Color",
            options = KestrelCaptionColorSwatches,
            selected = KestrelCaptionColorSwatches.firstOrNull { it.first == config.captionBackdropColorHex }
                ?: KestrelCaptionColorSwatches.last(),
            labelOf = { it.second },
            accent = accent,
            onAccent = onAccent,
            onSelect = { v ->
                store.updateCinema { it.copy(captionBackdropColorHex = v.first) }
                activeDialog = CinemaPickerDialog.NONE
            },
            onDismiss = { activeDialog = CinemaPickerDialog.NONE }
        )
        CinemaPickerDialog.GPU_TIER -> StudioRadioPickerDialog(
            title = "GPU Performance Tier",
            options = GpuPerformanceTier.entries,
            selected = config.gpuTierProfile,
            labelOf = { "${it.displayName} — ${it.summary}" },
            accent = accent,
            onAccent = onAccent,
            onSelect = { v ->
                store.updateCinema { it.copy(gpuTierProfile = v) }
                activeDialog = CinemaPickerDialog.NONE
            },
            onDismiss = { activeDialog = CinemaPickerDialog.NONE }
        )
        CinemaPickerDialog.SHADER_PIPELINE -> StudioRadioPickerDialog(
            title = "SuperScale Reconstruction Mode",
            options = SuperScalePipelineMode.entries,
            selected = config.shaderPipelineMode,
            labelOf = { "${it.displayName} — ${it.summary}" },
            accent = accent,
            onAccent = onAccent,
            onSelect = { v ->
                store.updateCinema { it.copy(shaderPipelineMode = v) }
                activeDialog = CinemaPickerDialog.NONE
            },
            onDismiss = { activeDialog = CinemaPickerDialog.NONE }
        )
        CinemaPickerDialog.DECODE_STRATEGY -> StudioRadioPickerDialog(
            title = "Hardware Decode Strategy",
            options = HardwareDecodeMode.entries,
            selected = config.decodeStrategy,
            labelOf = { "${it.displayName} (${it.badge})" },
            accent = accent,
            onAccent = onAccent,
            onSelect = { v ->
                store.updateCinema { it.copy(decodeStrategy = v) }
                activeDialog = CinemaPickerDialog.NONE
            },
            onDismiss = { activeDialog = CinemaPickerDialog.NONE }
        )
        CinemaPickerDialog.FRAME_COMPOSITOR -> StudioRadioPickerDialog(
            title = "Frame Compositor Engine",
            options = FrameCompositorEngine.entries,
            selected = config.frameCompositor,
            labelOf = { "${it.displayName} — ${it.summary}" },
            accent = accent,
            onAccent = onAccent,
            onSelect = { v ->
                store.updateCinema { it.copy(frameCompositor = v) }
                activeDialog = CinemaPickerDialog.NONE
            },
            onDismiss = { activeDialog = CinemaPickerDialog.NONE }
        )
        CinemaPickerDialog.AUDIO_DRIVER -> StudioRadioPickerDialog(
            title = "Audio Output Driver",
            options = AudioOutputDriver.entries,
            selected = config.audioOutputRoute,
            labelOf = { "${it.displayName} — ${it.summary}" },
            accent = accent,
            onAccent = onAccent,
            onSelect = { v ->
                store.updateCinema { it.copy(audioOutputRoute = v) }
                activeDialog = CinemaPickerDialog.NONE
            },
            onDismiss = { activeDialog = CinemaPickerDialog.NONE }
        )
        CinemaPickerDialog.TOUCH_ZONES -> TouchZonePartitionDialog(
            config = config,
            accent = accent,
            onAccent = onAccent,
            onApply = { l, c, r ->
                store.updateCinema {
                    it.copy(
                        luminanceZonePercent = l,
                        topChromeZonePercent = c,
                        acousticZonePercent = r
                    )
                }
                activeDialog = CinemaPickerDialog.NONE
            },
            onDismiss = { activeDialog = CinemaPickerDialog.NONE }
        )
        CinemaPickerDialog.BLUEPRINT_VAULT -> SkinBlueprintVaultDialog(
            store = store,
            config = config,
            accent = accent,
            onAccent = onAccent,
            onDismiss = { activeDialog = CinemaPickerDialog.NONE }
        )
        CinemaPickerDialog.LAB_DIRECTIVES -> LabDirectivesDialog(
            initial = config.customPipelineDirectives,
            accent = accent,
            onAccent = onAccent,
            onSave = { raw ->
                store.updateCinema { it.copy(customPipelineDirectives = raw) }
                activeDialog = CinemaPickerDialog.NONE
            },
            onDismiss = { activeDialog = CinemaPickerDialog.NONE }
        )
    }
}

private fun labelForLang(code: String): String =
    CinemaConsoleConfig.CAPTION_LANGUAGES.firstOrNull { it.first == code }?.second ?: code

private fun nameForSwatch(hex: Long): String =
    KestrelCaptionColorSwatches.firstOrNull { it.first == hex }?.second ?: String.format("#%08X", hex)

@Composable
private fun TouchZonePartitionDialog(
    config: CinemaConsoleConfig,
    accent: Color,
    onAccent: Color,
    onApply: (Int, Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    var leftPct by remember { mutableFloatStateOf(config.luminanceZonePercent.toFloat()) }
    var rightPct by remember { mutableFloatStateOf(config.acousticZonePercent.toFloat()) }
    val centerPct = (100 - leftPct.roundToInt() - rightPct.roundToInt()).coerceAtLeast(10)

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .clip(RoundedCornerShape(24.dp))
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(24.dp)),
            color = Color(0xFF14171D)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Touch Zone Partitions",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                ) {
                    Box(
                        modifier = Modifier
                            .weight(leftPct.coerceAtLeast(10f))
                            .fillMaxSize()
                            .background(accent.copy(alpha = 0.35f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("${leftPct.roundToInt()}%", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    Box(
                        modifier = Modifier
                            .weight(centerPct.toFloat())
                            .fillMaxSize()
                            .background(Color.White.copy(alpha = 0.10f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("${centerPct}%", color = Color.White, fontSize = 11.sp)
                    }
                    Box(
                        modifier = Modifier
                            .weight(rightPct.coerceAtLeast(10f))
                            .fillMaxSize()
                            .background(accent.copy(alpha = 0.55f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("${rightPct.roundToInt()}%", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Text("Left Brightness Zone (${leftPct.roundToInt()}%)", color = Color.White.copy(alpha = 0.8f), fontSize = 12.5.sp)
                Slider(
                    value = leftPct,
                    onValueChange = { leftPct = it.coerceIn(15f, 45f) },
                    valueRange = 15f..45f,
                    colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent, inactiveTrackColor = Color.White.copy(alpha = 0.16f))
                )
                Text("Right Volume Zone (${rightPct.roundToInt()}%)", color = Color.White.copy(alpha = 0.8f), fontSize = 12.5.sp)
                Slider(
                    value = rightPct,
                    onValueChange = { rightPct = it.coerceIn(15f, 45f) },
                    valueRange = 15f..45f,
                    colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent, inactiveTrackColor = Color.White.copy(alpha = 0.16f))
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel", color = Color.White.copy(alpha = 0.7f)) }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { onApply(leftPct.roundToInt(), centerPct, rightPct.roundToInt()) },
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent)
                    ) { Text("Save") }
                }
            }
        }
    }
}

@Composable
private fun SkinBlueprintVaultDialog(
    store: KestrelStudioConfigStore,
    config: CinemaConsoleConfig,
    accent: Color,
    onAccent: Color,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var jsonInput by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .clip(RoundedCornerShape(24.dp))
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(24.dp)),
            color = Color(0xFF14171D)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Skin Blueprint Vault", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Export your current player skin JSON or paste a blueprint JSON to import.",
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 12.5.sp
                )
                OutlinedTextField(
                    value = jsonInput,
                    onValueChange = { jsonInput = it },
                    placeholder = { Text("Paste blueprint JSON...", color = Color.White.copy(alpha = 0.4f)) },
                    modifier = Modifier.fillMaxWidth().height(110.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = accent,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.18f)
                    )
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val bp = CinemaSkinBlueprint(
                                id = "kestrel_export",
                                name = config.overlaySkin.displayName,
                                accentHex = config.resolvedAccentHex()
                            )
                            val payload = store.exportSkinBlueprintJson(bp)
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("Kestrel Skin Blueprint", payload))
                            Toast.makeText(context, "Blueprint JSON copied", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Copy Current", color = Color.White, fontSize = 12.sp) }
                    Button(
                        onClick = {
                            val res = store.importSkinBlueprintJson(jsonInput)
                            if (res.isSuccess) {
                                Toast.makeText(context, "Imported ${res.getOrNull()?.name}", Toast.LENGTH_SHORT).show()
                                onDismiss()
                            } else {
                                Toast.makeText(context, "Invalid blueprint JSON", Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent),
                        modifier = Modifier.weight(1f)
                    ) { Text("Import JSON", fontSize = 12.sp) }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Close", color = Color.White.copy(alpha = 0.72f)) }
                }
            }
        }
    }
}

@Composable
private fun LabDirectivesDialog(
    initial: String,
    accent: Color,
    onAccent: Color,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember { mutableStateOf(initial) }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .clip(RoundedCornerShape(24.dp))
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(24.dp)),
            color = Color(0xFF14171D)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Custom Pipeline Directives", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier.fillMaxWidth().height(150.dp),
                    textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.5.sp, color = Color.White),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = accent,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.18f)
                    )
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel", color = Color.White.copy(alpha = 0.7f)) }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { onSave(text) },
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent)
                    ) { Text("Save") }
                }
            }
        }
    }
}
