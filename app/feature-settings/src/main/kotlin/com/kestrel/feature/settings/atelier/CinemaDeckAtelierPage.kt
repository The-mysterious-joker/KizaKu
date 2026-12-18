// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.settings.atelier

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Preview
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kestrel.core.designsystem.AnisuFrostedTopBar
import com.kestrel.core.designsystem.WithoutPlatformOverscroll
import com.kestrel.core.designsystem.computeOnAccent
import com.kestrel.core.designsystem.parseHexColorOrNull
import com.kestrel.core.designsystem.rememberAtelierAccentColor
import com.kestrel.core.preferences.AtelierCustomPlayerTheme
import com.kestrel.core.preferences.AtelierHudZone
import com.kestrel.core.preferences.AtelierPlayerHudPreset
import com.kestrel.core.preferences.AtelierSeekTrackStyle
import com.kestrel.core.preferences.AtelierSwipeIndicatorStyle
import com.kestrel.core.preferences.KestrelAtelierStore
import com.kestrel.core.preferences.defaultHudButtonZones
import com.kestrel.domain.model.AnisuUiRedesignSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

private val HudControlCatalog = listOf(
    "PORTRAIT" to "Portrait Switch",
    "LOCK" to "Screen Lock",
    "EPISODES" to "Episodes Drawer",
    "AUDIO_CC" to "Audio & Subtitles",
    "AI_DUB" to "AI Dubbing",
    "SERVER" to "Server & Quality",
    "SPEED" to "Playback Speed",
    "ASPECT" to "Aspect Fit",
    "PIP" to "Picture-in-Picture"
)

/**
 * Playback HUD Studio:
 * - 5 uniquely named Player HUD presets + Custom JSON Theme Manager (file / paste / URL)
 * - Swipe Indicator Theme, Seek Track Style + Override Theme Track, Animate Overlay
 * - Interactive 3-Zone Touch Gesture Areas (Brightness / Tap / Volume + Reset)
 * - Hold-to-Boost Speed, Horizontal Seek, Double-Tap Jump, Burst Jump, Seek Preview
 * - Smart Chapter Skip (Prompts, Auto OP/ED/Recap, Once, Filler Tagging, Mark-Watched %)
 * - HUD Button Placement Editor (Top Bar / Bottom Left / Bottom Right / Hidden)
 */
@Composable
fun CinemaDeckAtelierPage(
    settings: AnisuUiRedesignSettings,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val atelier by KestrelAtelierStore.state.collectAsStateWithLifecycle()
    val deck = atelier.cinemaDeck
    val accent = rememberAtelierAccentColor(settings)
    val onAccent = computeOnAccent(accent)

    val effectiveHudAccent = remember(deck.hudPreset, deck.customAccentHex, accent) {
        if (deck.hudPreset == AtelierPlayerHudPreset.CUSTOM_JSON) {
            parseHexColorOrNull(deck.customAccentHex) ?: accent
        } else {
            accent
        }
    }

    var showJsonDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        AnisuFrostedTopBar(
            title = "Playback HUD Studio",
            subtitle = "HUD themes, JSON skins, touch zones, auto-skip & button layout",
            onBack = onBack,
            blurSettings = settings.frostedBlur
        )

        WithoutPlatformOverscroll {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Live HUD Theme Preview Card
                item {
                    AtelierSectionHeader("Live Player HUD Preview")
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(164.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF0A0D14), effectiveHudAccent.copy(alpha = 0.24f), Color(0xFF0A0C10))
                                )
                            )
                            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
                            .padding(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = deck.hudPreset.displayLabel,
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.50f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                            Text(
                                text = deck.seekTrackStyle.displayLabel,
                                color = effectiveHudAccent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .align(Alignment.Center)
                                .clip(CircleShape)
                                .background(effectiveHudAccent),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null, tint = computeOnAccent(effectiveHudAccent), modifier = Modifier.size(28.dp))
                        }

                        Column(modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(
                                        when (deck.seekTrackStyle) {
                                            AtelierSeekTrackStyle.SLIM_NEEDLE -> 3.dp
                                            AtelierSeekTrackStyle.CAPSULE_BAR -> 7.dp
                                            else -> 5.dp
                                        }
                                    )
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.20f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.58f)
                                        .height(7.dp)
                                        .clip(CircleShape)
                                        .background(effectiveHudAccent)
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("08:14", color = Color.White.copy(alpha = 0.85f), fontSize = 10.5.sp)
                                Text(
                                    text = "Zones ${deck.brightnessZonePercent}% / ${deck.centerTapZonePercent}% / ${deck.volumeZonePercent}%",
                                    color = Color.White.copy(alpha = 0.62f),
                                    fontSize = 10.5.sp
                                )
                                Text("24:00", color = Color.White.copy(alpha = 0.85f), fontSize = 10.5.sp)
                            }
                        }
                    }
                }

                // 5 HUD Presets + JSON Theme Manager
                item { AtelierSectionHeader("HUD Presets & JSON Skin Manager") }

                item {
                    AtelierCardGroup {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AtelierPlayerHudPreset.entries.forEach { preset ->
                                val selected = preset == deck.hudPreset
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (selected) accent.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.04f))
                                        .border(
                                            1.dp,
                                            if (selected) accent else Color.White.copy(alpha = 0.08f),
                                            RoundedCornerShape(14.dp)
                                        )
                                        .clickable {
                                            KestrelAtelierStore.updateCinemaDeck { it.copy(hudPreset = preset) }
                                        }
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(preset.displayLabel, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                        Text(preset.caption, color = Color.White.copy(alpha = 0.56f), fontSize = 11.5.sp)
                                    }
                                    if (selected) {
                                        Icon(Icons.Rounded.CheckCircle, null, tint = accent, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }
                        AtelierRowDivider()
                        AtelierNavigationRow(
                            icon = Icons.Rounded.Code,
                            title = "Import Custom JSON Player Theme",
                            subtitle = if (deck.customThemeName.isNotBlank()) {
                                "Active JSON: ${deck.customThemeName} (${deck.customAccentHex})"
                            } else {
                                "Load .json file, paste JSON payload, or fetch from URL"
                            },
                            accent = accent,
                            badgeText = if (deck.savedJsonThemes.isNotEmpty()) "${deck.savedJsonThemes.size} Saved" else "Add",
                            onClick = { showJsonDialog = true }
                        )
                        if (deck.savedJsonThemes.isNotEmpty()) {
                            deck.savedJsonThemes.forEach { saved ->
                                AtelierRowDivider()
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            KestrelAtelierStore.updateCinemaDeck {
                                                it.copy(
                                                    hudPreset = AtelierPlayerHudPreset.CUSTOM_JSON,
                                                    customThemeName = saved.name,
                                                    customAccentHex = saved.accentHex,
                                                    customThemeJson = saved.rawJson
                                                )
                                            }
                                        }
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(parseHexColorOrNull(saved.accentHex) ?: accent)
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(saved.name, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                                        Text(saved.accentHex, color = Color.White.copy(alpha = 0.54f), fontSize = 11.sp)
                                    }
                                    IconButton(
                                        onClick = {
                                            KestrelAtelierStore.updateCinemaDeck { cfg ->
                                                cfg.copy(savedJsonThemes = cfg.savedJsonThemes.filterNot { it.id == saved.id })
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Rounded.DeleteOutline, "Delete theme", tint = Color(0xFFFF8A80), modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                // Swipe Indicator, Seek Track & Overlay Animation
                item { AtelierSectionHeader("Indicators, Seek Track & Overlay Motion") }

                item {
                    AtelierCardGroup {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Swipe HUD Indicator Style", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(8.dp))
                            AtelierSegmentedBar(
                                options = AtelierSwipeIndicatorStyle.entries.map { it to it.displayLabel },
                                selected = deck.swipeIndicatorStyle,
                                accent = accent,
                                onSelect = { st -> KestrelAtelierStore.updateCinemaDeck { it.copy(swipeIndicatorStyle = st) } }
                            )
                            Spacer(Modifier.height(14.dp))
                            Text("Timeline Seek Track Style", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(8.dp))
                            AtelierSegmentedBar(
                                options = AtelierSeekTrackStyle.entries.map { it to it.displayLabel },
                                selected = deck.seekTrackStyle,
                                accent = accent,
                                onSelect = { tr -> KestrelAtelierStore.updateCinemaDeck { it.copy(seekTrackStyle = tr) } }
                            )
                        }
                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Rounded.Tune,
                            title = "Override Preset Track Style",
                            subtitle = "Force selected timeline scrubber across all HUD presets",
                            checked = deck.overrideThemeTrack,
                            accent = accent,
                            onCheckedChange = { v -> KestrelAtelierStore.updateCinemaDeck { it.copy(overrideThemeTrack = v) } }
                        )
                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Rounded.Animation,
                            title = "Animate Controls Overlay",
                            subtitle = "Smooth fade & spring transition when toggling player controls",
                            checked = deck.animateHudOverlay,
                            accent = accent,
                            onCheckedChange = { v -> KestrelAtelierStore.updateCinemaDeck { it.copy(animateHudOverlay = v) } }
                        )
                    }
                }

                // Touch Gesture Zones
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AtelierSectionHeader("Touch Gesture Zones")
                        TextButton(
                            onClick = {
                                KestrelAtelierStore.updateCinemaDeck {
                                    it.copy(brightnessZonePercent = 35, centerTapZonePercent = 30, volumeZonePercent = 35)
                                }
                            }
                        ) {
                            Icon(Icons.Rounded.RestartAlt, null, tint = accent, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Reset Zones", color = accent, fontSize = 12.sp)
                        }
                    }
                }

                item {
                    AtelierCardGroup {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(deck.brightnessZonePercent.coerceAtLeast(10).toFloat())
                                        .fillMaxSize()
                                        .background(accent.copy(alpha = 0.28f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("Bright ${deck.brightnessZonePercent}%", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(deck.centerTapZonePercent.coerceAtLeast(10).toFloat())
                                        .fillMaxSize()
                                        .background(Color.White.copy(alpha = 0.08f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("Tap ${deck.centerTapZonePercent}%", color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(deck.volumeZonePercent.coerceAtLeast(10).toFloat())
                                        .fillMaxSize()
                                        .background(accent.copy(alpha = 0.42f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("Vol ${deck.volumeZonePercent}%", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        AtelierRowDivider()
                        AtelierSliderRow(
                            icon = Icons.Rounded.TouchApp,
                            title = "Left Edge · Brightness Zone",
                            subtitle = "Width of left-side vertical brightness swipe region",
                            value = deck.brightnessZonePercent.toFloat(),
                            valueRange = 15f..45f,
                            displayValue = "${deck.brightnessZonePercent}%",
                            accent = accent,
                            onValueChange = { raw ->
                                val b = raw.roundToInt().coerceIn(15, 45)
                                val v = deck.volumeZonePercent.coerceIn(15, 85 - b)
                                val c = (100 - b - v).coerceAtLeast(10)
                                KestrelAtelierStore.updateCinemaDeck {
                                    it.copy(brightnessZonePercent = b, centerTapZonePercent = c, volumeZonePercent = v)
                                }
                            }
                        )
                        AtelierRowDivider()
                        AtelierSliderRow(
                            icon = Icons.Rounded.TouchApp,
                            title = "Right Edge · Volume Zone",
                            subtitle = "Width of right-side vertical volume swipe region",
                            value = deck.volumeZonePercent.toFloat(),
                            valueRange = 15f..45f,
                            displayValue = "${deck.volumeZonePercent}%",
                            accent = accent,
                            onValueChange = { raw ->
                                val v = raw.roundToInt().coerceIn(15, 45)
                                val b = deck.brightnessZonePercent.coerceIn(15, 85 - v)
                                val c = (100 - b - v).coerceAtLeast(10)
                                KestrelAtelierStore.updateCinemaDeck {
                                    it.copy(brightnessZonePercent = b, centerTapZonePercent = c, volumeZonePercent = v)
                                }
                            }
                        )
                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Rounded.Swipe,
                            title = "Vertical Edge Brightness & Volume",
                            subtitle = "Slide up or down on screen edges during playback",
                            checked = deck.verticalEdgeSwipe,
                            accent = accent,
                            onCheckedChange = { v -> KestrelAtelierStore.updateCinemaDeck { it.copy(verticalEdgeSwipe = v) } }
                        )
                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Rounded.FastForward,
                            title = "Horizontal Swipe-to-Seek",
                            subtitle = "Drag horizontally anywhere to scrub timeline",
                            checked = deck.horizontalSeekSwipe,
                            accent = accent,
                            onCheckedChange = { v -> KestrelAtelierStore.updateCinemaDeck { it.copy(horizontalSeekSwipe = v) } }
                        )
                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Rounded.Speed,
                            title = "Long-Press Boost Speed",
                            subtitle = "Press and hold player canvas to temporarily speed up",
                            checked = deck.holdBoostEnabled,
                            accent = accent,
                            onCheckedChange = { v -> KestrelAtelierStore.updateCinemaDeck { it.copy(holdBoostEnabled = v) } }
                        )
                        if (deck.holdBoostEnabled) {
                            AtelierRowDivider()
                            AtelierSliderRow(
                                icon = Icons.Rounded.Speed,
                                title = "Boost Speed Multiplier",
                                subtitle = "Playback rate while holding the screen",
                                value = deck.holdBoostSpeed,
                                valueRange = 1.5f..3.0f,
                                steps = 5,
                                displayValue = String.format("%.2fx", deck.holdBoostSpeed),
                                accent = accent,
                                onValueChange = { v -> KestrelAtelierStore.updateCinemaDeck { it.copy(holdBoostSpeed = v) } }
                            )
                        }
                        AtelierRowDivider()
                        AtelierSliderRow(
                            icon = Icons.Rounded.Forward10,
                            title = "Double-Tap Jump Duration",
                            subtitle = "Seconds jumped on left/right double-tap",
                            value = deck.doubleTapJumpSeconds.toFloat(),
                            valueRange = 5f..30f,
                            steps = 4,
                            displayValue = "${deck.doubleTapJumpSeconds}s",
                            accent = accent,
                            onValueChange = { v ->
                                KestrelAtelierStore.updateCinemaDeck { it.copy(doubleTapJumpSeconds = v.roundToInt()) }
                            }
                        )
                        AtelierRowDivider()
                        AtelierSliderRow(
                            icon = Icons.Rounded.SkipNext,
                            title = "Burst Jump Duration",
                            subtitle = "Long-skip interval (ideal for openings & recaps)",
                            value = deck.burstJumpSeconds.toFloat(),
                            valueRange = 30f..120f,
                            displayValue = "${deck.burstJumpSeconds}s",
                            accent = accent,
                            onValueChange = { v ->
                                KestrelAtelierStore.updateCinemaDeck { it.copy(burstJumpSeconds = v.roundToInt()) }
                            }
                        )
                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Rounded.Preview,
                            title = "Timeline Seek Preview",
                            subtitle = "Show floating timecode preview while scrubbing",
                            checked = deck.timelineSeekPreview,
                            accent = accent,
                            onCheckedChange = { v -> KestrelAtelierStore.updateCinemaDeck { it.copy(timelineSeekPreview = v) } }
                        )
                    }
                }

                // Smart Chapter Skip & Completion
                item { AtelierSectionHeader("Smart Chapter Skip & Watch Tracking") }

                item {
                    AtelierCardGroup {
                        AtelierToggleRow(
                            icon = Icons.Rounded.SkipNext,
                            title = "Smart Chapter Skip Prompts",
                            subtitle = "Detect Intro, Ending & Recap markers automatically",
                            checked = deck.smartChapterSkip,
                            accent = accent,
                            onCheckedChange = { v -> KestrelAtelierStore.updateCinemaDeck { it.copy(smartChapterSkip = v) } }
                        )
                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Rounded.SkipNext,
                            title = "Auto-Bypass Opening Theme",
                            subtitle = "Automatically skip detected OP segments",
                            checked = deck.autoSkipOpening,
                            accent = accent,
                            onCheckedChange = { v -> KestrelAtelierStore.updateCinemaDeck { it.copy(autoSkipOpening = v) } }
                        )
                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Rounded.SkipNext,
                            title = "Auto-Bypass Ending Credits",
                            subtitle = "Automatically skip detected ED & credit segments",
                            checked = deck.autoSkipEnding,
                            accent = accent,
                            onCheckedChange = { v -> KestrelAtelierStore.updateCinemaDeck { it.copy(autoSkipEnding = v) } }
                        )
                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Rounded.SkipNext,
                            title = "Auto-Bypass Recap",
                            subtitle = "Skip previously-on recaps automatically",
                            checked = deck.autoSkipRecap,
                            accent = accent,
                            onCheckedChange = { v -> KestrelAtelierStore.updateCinemaDeck { it.copy(autoSkipRecap = v) } }
                        )
                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Rounded.CheckCircle,
                            title = "Auto-Skip Once Per Episode",
                            subtitle = "Allow rewinding into an intro without re-triggering skip",
                            checked = deck.skipOncePerEpisode,
                            accent = accent,
                            onCheckedChange = { v -> KestrelAtelierStore.updateCinemaDeck { it.copy(skipOncePerEpisode = v) } }
                        )
                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Rounded.MovieFilter,
                            title = "Highlight Filler Episodes",
                            subtitle = "Badge non-canon episodes in episode lists",
                            checked = deck.highlightFillerEpisodes,
                            accent = accent,
                            onCheckedChange = { v -> KestrelAtelierStore.updateCinemaDeck { it.copy(highlightFillerEpisodes = v) } }
                        )
                        AtelierRowDivider()
                        AtelierSliderRow(
                            icon = Icons.Rounded.CheckCircle,
                            title = "Mark-Watched Threshold",
                            subtitle = "Progress percentage required to mark an episode completed",
                            value = deck.completionThresholdPercent.toFloat(),
                            valueRange = 60f..98f,
                            displayValue = "${deck.completionThresholdPercent}%",
                            accent = accent,
                            onValueChange = { v ->
                                KestrelAtelierStore.updateCinemaDeck { it.copy(completionThresholdPercent = v.roundToInt()) }
                            }
                        )
                    }
                }

                // HUD Button Placement Editor
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AtelierSectionHeader("HUD Button Placement Editor")
                        TextButton(
                            onClick = {
                                KestrelAtelierStore.updateCinemaDeck { it.copy(hudButtonZones = defaultHudButtonZones()) }
                            }
                        ) {
                            Icon(Icons.Rounded.RestartAlt, null, tint = accent, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Reset Layout", color = accent, fontSize = 12.sp)
                        }
                    }
                }

                item {
                    AtelierCardGroup {
                        HudControlCatalog.forEachIndexed { idx, (key, label) ->
                            if (idx > 0) AtelierRowDivider()
                            val currentZone = deck.hudButtonZones[key] ?: AtelierHudZone.BOTTOM_LEFT
                            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                                Text(label, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                                Spacer(Modifier.height(7.dp))
                                AtelierSegmentedBar(
                                    options = AtelierHudZone.entries.map { it to it.displayLabel },
                                    selected = currentZone,
                                    accent = accent,
                                    onSelect = { zone ->
                                        KestrelAtelierStore.updateCinemaDeck { cfg ->
                                            val updated = cfg.hudButtonZones.toMutableMap().apply { put(key, zone) }
                                            cfg.copy(hudButtonZones = updated)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showJsonDialog) {
        CustomJsonPlayerThemeDialog(
            accent = accent,
            onImportTheme = { theme ->
                KestrelAtelierStore.updateCinemaDeck { cfg ->
                    cfg.copy(
                        hudPreset = AtelierPlayerHudPreset.CUSTOM_JSON,
                        customThemeName = theme.name,
                        customAccentHex = theme.accentHex,
                        customThemeJson = theme.rawJson,
                        savedJsonThemes = (cfg.savedJsonThemes.filterNot { it.name == theme.name } + theme)
                    )
                }
                showJsonDialog = false
            },
            onDismiss = { showJsonDialog = false }
        )
    }
}

@Composable
private fun CustomJsonPlayerThemeDialog(
    accent: Color,
    onImportTheme: (AtelierCustomPlayerTheme) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val onAccent = computeOnAccent(accent)

    var jsonInput by remember { mutableStateOf("") }
    var urlInput by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val content = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                }.getOrDefault("")
            }
            if (content.isNotBlank()) {
                jsonInput = content
                errorMsg = null
            }
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .clip(RoundedCornerShape(26.dp))
                .background(Color(0xFF101319))
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(26.dp))
                .padding(20.dp)
        ) {
            Text("Import Custom JSON HUD Skin", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Load a JSON file, fetch from URL, or paste JSON containing \"name\" and \"accent\" (#RRGGBB).",
                color = Color.White.copy(alpha = 0.60f),
                fontSize = 12.sp
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it; errorMsg = null },
                    label = { Text("Theme JSON URL (optional)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )
                OutlinedButton(
                    onClick = {
                        val target = urlInput.trim()
                        if (!target.startsWith("http://") && !target.startsWith("https://")) {
                            errorMsg = "URL must start with https:// or http://"
                            return@OutlinedButton
                        }
                        scope.launch {
                            val fetched = withContext(Dispatchers.IO) {
                                runCatching {
                                    val client = OkHttpClient.Builder().callTimeout(8, TimeUnit.SECONDS).build()
                                    val req = Request.Builder().url(target).get().build()
                                    client.newCall(req).execute().use { resp ->
                                        if (!resp.isSuccessful) error("HTTP ${resp.code}")
                                        resp.body?.string().orEmpty()
                                    }
                                }
                            }
                            fetched.onSuccess { text ->
                                jsonInput = text
                                errorMsg = null
                            }.onFailure { err ->
                                errorMsg = "Fetch failed: ${err.message}"
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Fetch", color = Color.White, fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = jsonInput,
                onValueChange = { jsonInput = it; errorMsg = null },
                label = { Text("JSON Theme Payload") },
                placeholder = { Text("{\"name\":\"Midnight Ice\",\"accent\":\"#38BDF8\"}", fontSize = 12.sp) },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accent,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                )
            )
            if (errorMsg != null) {
                Spacer(Modifier.height(6.dp))
                Text(errorMsg!!, color = Color(0xFFFF7A7A), fontSize = 11.5.sp)
            }
            Spacer(Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { filePicker.launch(arrayOf("application/json", "text/*")) },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.FileOpen, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("File", color = Color.White, fontSize = 12.sp)
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = Color.White.copy(alpha = 0.72f))
                }
                Button(
                    onClick = {
                        val raw = jsonInput.trim()
                        val parsed = runCatching { Json.parseToJsonElement(raw).jsonObject }.getOrNull()
                        if (parsed == null) {
                            errorMsg = "Invalid JSON object."
                            return@Button
                        }
                        val name = parsed["name"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() } ?: "Custom Skin"
                        val hex = parsed["accent"]?.jsonPrimitive?.content
                            ?: parsed["primaryColor"]?.jsonPrimitive?.content
                            ?: "#5AB8FF"
                        val surface = parsed["surface"]?.jsonPrimitive?.content ?: "#141821"
                        onImportTheme(
                            AtelierCustomPlayerTheme(
                                id = UUID.randomUUID().toString().take(8),
                                name = name,
                                accentHex = hex,
                                surfaceHex = surface,
                                rawJson = raw
                            )
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent)
                ) {
                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Apply", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
