// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.settings

import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.ChromeReaderMode
import androidx.compose.material.icons.outlined.Crop
import androidx.compose.material.icons.outlined.FormatLineSpacing
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.HighQuality
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SpaceBar
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.SwipeVertical
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.outlined.ViewColumn
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kestrel.core.designsystem.AnisuFrostedCard
import com.kestrel.core.designsystem.AnisuFrostedTopBar
import com.kestrel.core.designsystem.KestrelTheme
import com.kestrel.core.preferences.CanvasFlowMode
import com.kestrel.core.preferences.ImageResampleMode
import com.kestrel.core.preferences.IssueRowDensity
import com.kestrel.core.preferences.KestrelStudioConfigStore
import com.kestrel.core.preferences.ProseThemePalette
import com.kestrel.core.preferences.ProseTypeface
import com.kestrel.core.preferences.ReadingAxisDirection
import com.kestrel.core.preferences.ReadingChromeSkin
import com.kestrel.core.preferences.ReadingStudioConfig
import com.kestrel.core.preferences.SpreadPairingMode
import com.kestrel.core.preferences.TouchGridAxis
import com.kestrel.core.preferences.TouchGridMode
import com.kestrel.core.preferences.TouchZoneCommand
import com.kestrel.core.preferences.rememberReadingStudioConfig
import com.kestrel.domain.model.FrostedBlurSettings
import java.util.Locale
import kotlin.math.roundToInt

private enum class ReadingPickerDialog {
    NONE,
    CHROME_SKIN,
    TOUCH_GRID,
    CANVAS_FLOW,
    READING_AXIS,
    SPREAD_PAIRING,
    RESAMPLE_MODE,
    ISSUE_DENSITY,
    PROSE_PALETTE,
    PROSE_TYPEFACE
}

/**
 * Native Aura Glass Reading Studio screen for Manga & Novel readers.
 * Uses Kestrel's transparent canvas over AnisuAmbientCirclesBackground, AnisuFrostedCard,
 * AnisuFrostedTopBar, and dynamic Kestrel accent colors.
 */
@Composable
fun KestrelReadingStudioPage(
    onBack: (() -> Unit)? = null,
    blurSettings: FrostedBlurSettings = FrostedBlurSettings.PixelOsDefault,
    accent: Color = KestrelTheme.colors.accent,
    onAccent: Color = Color.Black,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val store = remember(context) { KestrelStudioConfigStore.get(context) }
    val config = rememberReadingStudioConfig()

    var activeDialog by remember { mutableStateOf(ReadingPickerDialog.NONE) }
    var expandComicFlow by remember { mutableStateOf(true) }
    var expandComicOptics by remember { mutableStateOf(false) }
    var expandComicChrome by remember { mutableStateOf(false) }
    var expandComicInput by remember { mutableStateOf(false) }
    var expandProseStyle by remember { mutableStateOf(true) }
    var expandProseMode by remember { mutableStateOf(false) }
    var expandProseNav by remember { mutableStateOf(false) }
    var expandProseTts by remember { mutableStateOf(false) }

    var ttsReady by remember { mutableStateOf(false) }
    val ttsEngine = remember(context) {
        TextToSpeech(context.applicationContext) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
        }
    }
    DisposableEffect(ttsEngine) {
        onDispose {
            runCatching {
                ttsEngine.stop()
                ttsEngine.shutdown()
            }
        }
    }

    val topPadding = if (onBack != null) 92.dp else 12.dp

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = topPadding, start = 16.dp, end = 16.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. READER CHROME & TOUCH GRID
            item {
                StudioSectionCaption("READER CHROME & TOUCH GRID")
                StudioSurfaceCard(blurSettings = blurSettings) {
                    StudioNavTile(
                        icon = Icons.Outlined.ChromeReaderMode,
                        title = "Chrome Aesthetic",
                        subtitle = config.chromeSkin.displayName,
                        accent = accent,
                        onClick = { activeDialog = ReadingPickerDialog.CHROME_SKIN }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioNavTile(
                        icon = Icons.Outlined.GridView,
                        title = "Touch Grid Mapper",
                        subtitle = if (config.touchGridEnabled) {
                            "${config.activeGridMode.displayName} · ${config.activeGridAxis.displayName}"
                        } else {
                            "Disabled (Tap toggles HUD)"
                        },
                        accent = accent,
                        onClick = { activeDialog = ReadingPickerDialog.TOUCH_GRID }
                    )
                }
            }

            // 2. COMIC / MANGA STUDIO
            item {
                StudioSectionCaption("COMIC & MANGA READER")
                StudioAccordionCard(
                    icon = Icons.Outlined.AutoStories,
                    title = "Flow & Axis",
                    subtitle = "${config.canvasFlow.displayName} · ${config.readingAxis.displayName}",
                    expanded = expandComicFlow,
                    accent = accent,
                    blurSettings = blurSettings,
                    onToggle = { expandComicFlow = !expandComicFlow }
                ) {
                    StudioNavTile(
                        icon = Icons.Outlined.SwipeVertical,
                        title = "Canvas Flow",
                        subtitle = config.canvasFlow.displayName,
                        accent = accent,
                        onClick = { activeDialog = ReadingPickerDialog.CANVAS_FLOW }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioNavTile(
                        icon = Icons.Outlined.ViewColumn,
                        title = "Reading Axis",
                        subtitle = config.readingAxis.displayName,
                        accent = accent,
                        onClick = { activeDialog = ReadingPickerDialog.READING_AXIS }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioNavTile(
                        icon = Icons.AutoMirrored.Outlined.MenuBook,
                        title = "Spread Pairing",
                        subtitle = config.spreadPairing.displayName,
                        accent = accent,
                        onClick = { activeDialog = ReadingPickerDialog.SPREAD_PAIRING }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioSwitchTile(
                        icon = Icons.Outlined.ViewAgenda,
                        title = "Smart Strip Detection",
                        subtitle = "Automatically switch to vertical flow for webtoon strips",
                        checked = config.smartStripDetection,
                        accent = accent,
                        onCheckedChange = { v -> store.updateReading { it.copy(smartStripDetection = v) } }
                    )
                }
            }

            item {
                StudioAccordionCard(
                    icon = Icons.Outlined.HighQuality,
                    title = "Optics & Canvas",
                    subtitle = "${config.resampleMode.displayName} · Fit, margins & gaps",
                    expanded = expandComicOptics,
                    accent = accent,
                    blurSettings = blurSettings,
                    onToggle = { expandComicOptics = !expandComicOptics }
                ) {
                    StudioNavTile(
                        icon = Icons.Outlined.HighQuality,
                        title = "Resampling Engine",
                        subtitle = config.resampleMode.displayName,
                        accent = accent,
                        onClick = { activeDialog = ReadingPickerDialog.RESAMPLE_MODE }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioSwitchTile(
                        icon = Icons.Outlined.Crop,
                        title = "Fill Viewport Width",
                        subtitle = "Scale manga sheets edge-to-edge across the viewport",
                        checked = config.fillViewportWidth,
                        accent = accent,
                        onCheckedChange = { v -> store.updateReading { it.copy(fillViewportWidth = v) } }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioSwitchTile(
                        icon = Icons.Outlined.Crop,
                        title = "Trim Outer Margins",
                        subtitle = "Reduce white or dark borders around pages",
                        checked = config.trimOuterMargins,
                        accent = accent,
                        onCheckedChange = { v -> store.updateReading { it.copy(trimOuterMargins = v) } }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioSwitchTile(
                        icon = Icons.Outlined.SpaceBar,
                        title = "Sheet Gap Spacing",
                        subtitle = "Add clean spacing between vertical pages",
                        checked = config.sheetGapSpacing,
                        accent = accent,
                        onCheckedChange = { v -> store.updateReading { it.copy(sheetGapSpacing = v) } }
                    )
                }
            }

            item {
                StudioAccordionCard(
                    icon = Icons.Outlined.ChromeReaderMode,
                    title = "Chrome & Session",
                    subtitle = "Issue density, folio counter & display wake lock",
                    expanded = expandComicChrome,
                    accent = accent,
                    blurSettings = blurSettings,
                    onToggle = { expandComicChrome = !expandComicChrome }
                ) {
                    StudioNavTile(
                        icon = Icons.Outlined.ViewAgenda,
                        title = "Issue Row Density",
                        subtitle = config.issueRowDensity.displayName,
                        accent = accent,
                        onClick = { activeDialog = ReadingPickerDialog.ISSUE_DENSITY }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioSwitchTile(
                        icon = Icons.Outlined.ChromeReaderMode,
                        title = "Always Show Page Counter",
                        subtitle = "Keep a compact folio badge visible while reading",
                        checked = config.alwaysShowPageCounter,
                        accent = accent,
                        onCheckedChange = { v -> store.updateReading { it.copy(alwaysShowPageCounter = v) } }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioSwitchTile(
                        icon = Icons.Outlined.ViewAgenda,
                        title = "Seamless Issue Divider",
                        subtitle = "Display chapter transition marker between chapters",
                        checked = config.seamlessIssueDivider,
                        accent = accent,
                        onCheckedChange = { v -> store.updateReading { it.copy(seamlessIssueDivider = v) } }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioSwitchTile(
                        icon = Icons.Outlined.LightMode,
                        title = "Keep Display Awake",
                        subtitle = "Prevent device screen timeout during manga reading",
                        checked = config.comicKeepAwake,
                        accent = accent,
                        onCheckedChange = { v -> store.updateReading { it.copy(comicKeepAwake = v) } }
                    )
                }
            }

            item {
                StudioAccordionCard(
                    icon = Icons.Outlined.TouchApp,
                    title = "Touch & Hardware Keys",
                    subtitle = "Hands-free cruise & volume rocker page turn",
                    expanded = expandComicInput,
                    accent = accent,
                    blurSettings = blurSettings,
                    onToggle = { expandComicInput = !expandComicInput }
                ) {
                    StudioSwitchTile(
                        icon = Icons.Outlined.SwipeVertical,
                        title = "Hands-Free Cruise",
                        subtitle = "Continuously advance pages automatically (pauses on touch)",
                        checked = config.comicHandsFreeCruise,
                        accent = accent,
                        onCheckedChange = { v -> store.updateReading { it.copy(comicHandsFreeCruise = v) } }
                    )
                    if (config.comicHandsFreeCruise) {
                        HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                        StudioSliderTile(
                            icon = Icons.Outlined.Speed,
                            title = "Cruise Speed",
                            valueLabel = "Automatic vertical glide pace",
                            badgeText = String.format(Locale.US, "%.1fx", config.comicCruiseSpeed),
                            value = config.comicCruiseSpeed,
                            range = 0.4f..3.0f,
                            accent = accent,
                            onValueChange = { v -> store.updateReading { it.copy(comicCruiseSpeed = v) } }
                        )
                    }
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioSwitchTile(
                        icon = Icons.Outlined.VolumeUp,
                        title = "Volume Rocker Page Turn",
                        subtitle = "Step through pages using hardware volume keys",
                        checked = config.comicRockerPageTurn,
                        accent = accent,
                        onCheckedChange = { v -> store.updateReading { it.copy(comicRockerPageTurn = v) } }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioSwitchTile(
                        icon = Icons.Outlined.Tune,
                        title = "Reverse Rocker Direction",
                        subtitle = "Swap volume up and volume down direction",
                        checked = config.comicReverseRocker,
                        accent = accent,
                        onCheckedChange = { v -> store.updateReading { it.copy(comicReverseRocker = v) } }
                    )
                }
            }

            // 3. PROSE / NOVEL STUDIO
            item {
                StudioSectionCaption("PROSE & NOVEL READER")
                StudioSurfaceCard(blurSettings = blurSettings) {
                    LiveProseCanvasPreview(config = config)
                }
            }

            item {
                StudioAccordionCard(
                    icon = Icons.Outlined.Palette,
                    title = "Palette & Typography",
                    subtitle = "${config.prosePalette.displayName} · ${config.proseTypeface.displayName} · ${config.proseTypeScalePt.roundToInt()}sp",
                    expanded = expandProseStyle,
                    accent = accent,
                    blurSettings = blurSettings,
                    onToggle = { expandProseStyle = !expandProseStyle }
                ) {
                    StudioNavTile(
                        icon = Icons.Outlined.Palette,
                        title = "Prose Palette",
                        subtitle = config.prosePalette.displayName,
                        accent = accent,
                        onClick = { activeDialog = ReadingPickerDialog.PROSE_PALETTE }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioNavTile(
                        icon = Icons.Outlined.FormatSize,
                        title = "Prose Typeface",
                        subtitle = config.proseTypeface.displayName,
                        accent = accent,
                        onClick = { activeDialog = ReadingPickerDialog.PROSE_TYPEFACE }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioSliderTile(
                        icon = Icons.Outlined.FormatSize,
                        title = "Type Scale",
                        valueLabel = "Base novel body text size",
                        badgeText = "${config.proseTypeScalePt.roundToInt()}sp",
                        value = config.proseTypeScalePt,
                        range = 12f..30f,
                        accent = accent,
                        onValueChange = { v -> store.updateReading { it.copy(proseTypeScalePt = v) } }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioSliderTile(
                        icon = Icons.Outlined.FormatLineSpacing,
                        title = "Line Leading",
                        valueLabel = "Vertical spacing between lines",
                        badgeText = String.format(Locale.US, "%.2fx", config.proseLineLeading),
                        value = config.proseLineLeading,
                        range = 1.2f..2.4f,
                        accent = accent,
                        onValueChange = { v -> store.updateReading { it.copy(proseLineLeading = v) } }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioSliderTile(
                        icon = Icons.Outlined.SpaceBar,
                        title = "Paragraph Gap",
                        valueLabel = "Space between novel paragraphs",
                        badgeText = "${config.proseBlockGapPx.roundToInt()}dp",
                        value = config.proseBlockGapPx,
                        range = 8f..36f,
                        accent = accent,
                        onValueChange = { v -> store.updateReading { it.copy(proseBlockGapPx = v) } }
                    )
                }
            }

            item {
                StudioAccordionCard(
                    icon = Icons.Outlined.ChromeReaderMode,
                    title = "Reading Mode & Bar",
                    subtitle = "Wake lock, completion meter & clock strip",
                    expanded = expandProseMode,
                    accent = accent,
                    blurSettings = blurSettings,
                    onToggle = { expandProseMode = !expandProseMode }
                ) {
                    StudioSwitchTile(
                        icon = Icons.Outlined.LightMode,
                        title = "Keep Display Awake",
                        subtitle = "Prevent screen sleep while reading novels",
                        checked = config.proseKeepAwake,
                        accent = accent,
                        onCheckedChange = { v -> store.updateReading { it.copy(proseKeepAwake = v) } }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioSwitchTile(
                        icon = Icons.Outlined.ChromeReaderMode,
                        title = "Completion Percentage Meter",
                        subtitle = "Show chapter progress indicator in reader footer",
                        checked = config.showCompletionMeter,
                        accent = accent,
                        onCheckedChange = { v -> store.updateReading { it.copy(showCompletionMeter = v) } }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioSwitchTile(
                        icon = Icons.Outlined.BatteryChargingFull,
                        title = "Clock & Battery Strip",
                        subtitle = "Show system clock and battery percentage in novel bar",
                        checked = config.showClockAndBattery,
                        accent = accent,
                        onCheckedChange = { v -> store.updateReading { it.copy(showClockAndBattery = v) } }
                    )
                }
            }

            item {
                StudioAccordionCard(
                    icon = Icons.Outlined.TouchApp,
                    title = "Navigation & Auto-Glide",
                    subtitle = "Volume rocker scroll & hands-free glide",
                    expanded = expandProseNav,
                    accent = accent,
                    blurSettings = blurSettings,
                    onToggle = { expandProseNav = !expandProseNav }
                ) {
                    StudioSwitchTile(
                        icon = Icons.Outlined.VolumeUp,
                        title = "Volume Rocker Scroll",
                        subtitle = "Smoothly scroll paragraphs using hardware volume keys",
                        checked = config.proseRockerScroll,
                        accent = accent,
                        onCheckedChange = { v -> store.updateReading { it.copy(proseRockerScroll = v) } }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioSwitchTile(
                        icon = Icons.Outlined.SwipeVertical,
                        title = "Hands-Free Prose Glide",
                        subtitle = "Auto-scroll novel chapters smoothly (pauses on touch)",
                        checked = config.proseHandsFreeGlide,
                        accent = accent,
                        onCheckedChange = { v -> store.updateReading { it.copy(proseHandsFreeGlide = v) } }
                    )
                    if (config.proseHandsFreeGlide) {
                        HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                        StudioSliderTile(
                            icon = Icons.Outlined.Speed,
                            title = "Prose Glide Speed",
                            valueLabel = "Hands-free scroll rate",
                            badgeText = String.format(Locale.US, "%.1fx", config.proseGlideSpeed),
                            value = config.proseGlideSpeed,
                            range = 0.4f..3.0f,
                            accent = accent,
                            onValueChange = { v -> store.updateReading { it.copy(proseGlideSpeed = v) } }
                        )
                    }
                }
            }

            item {
                StudioAccordionCard(
                    icon = Icons.Outlined.RecordVoiceOver,
                    title = "Voice Narration (TTS)",
                    subtitle = if (config.voiceNarrationEnabled) "Enabled · ${String.format(Locale.US, "%.1fx", config.voiceNarrationPace)}" else "Disabled",
                    expanded = expandProseTts,
                    accent = accent,
                    blurSettings = blurSettings,
                    onToggle = { expandProseTts = !expandProseTts }
                ) {
                    StudioSwitchTile(
                        icon = Icons.Outlined.RecordVoiceOver,
                        title = "Enable Voice Narration",
                        subtitle = "Read novel chapters aloud with on-device TTS",
                        checked = config.voiceNarrationEnabled,
                        accent = accent,
                        onCheckedChange = { v -> store.updateReading { it.copy(voiceNarrationEnabled = v) } }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioSliderTile(
                        icon = Icons.Outlined.Speed,
                        title = "Narration Pace",
                        valueLabel = "Speech rate multiplier",
                        badgeText = String.format(Locale.US, "%.2fx", config.voiceNarrationPace),
                        value = config.voiceNarrationPace,
                        range = 0.5f..2.2f,
                        accent = accent,
                        onValueChange = { v -> store.updateReading { it.copy(voiceNarrationPace = v) } }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioSliderTile(
                        icon = Icons.Outlined.Tune,
                        title = "Voice Pitch",
                        valueLabel = "TTS pitch adjustment",
                        badgeText = String.format(Locale.US, "%.2f", config.voiceNarrationPitch),
                        value = config.voiceNarrationPitch,
                        range = 0.6f..1.6f,
                        accent = accent,
                        onValueChange = { v -> store.updateReading { it.copy(voiceNarrationPitch = v) } }
                    )
                    HorizontalDivider(color = Color.White.copy(alpha = 0.07f))
                    StudioNavTile(
                        icon = Icons.Outlined.PlayArrow,
                        title = "Test Narration Sample",
                        subtitle = if (ttsReady) "Tap to preview current TTS pace & pitch" else "Initializing TTS engine...",
                        accent = accent,
                        onClick = {
                            if (ttsReady) {
                                ttsEngine.setSpeechRate(config.voiceNarrationPace)
                                ttsEngine.setPitch(config.voiceNarrationPitch)
                                ttsEngine.speak(
                                    "Kestrel Reading Studio voice narration is ready.",
                                    TextToSpeech.QUEUE_FLUSH,
                                    null,
                                    "kestrel_tts_preview"
                                )
                            } else {
                                Toast.makeText(context, "TTS engine is still warming up", Toast.LENGTH_SHORT).show()
                            }
                        }
                    )
                }
            }

            item {
                StudioSurfaceCard(blurSettings = blurSettings) {
                    StudioNavTile(
                        icon = Icons.Outlined.Refresh,
                        title = "Restore Prose Defaults",
                        subtitle = "Reset all novel styling, palette, and narration settings",
                        accent = accent,
                        onClick = {
                            store.updateReading { it.resetProseDefaults() }
                            Toast.makeText(context, "Prose defaults restored", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }
        }

        if (onBack != null) {
            AnisuFrostedTopBar(
                title = "Reading Studio",
                onBack = onBack,
                blurSettings = blurSettings
            )
        }
    }

    when (activeDialog) {
        ReadingPickerDialog.NONE -> Unit
        ReadingPickerDialog.CHROME_SKIN -> StudioRadioPickerDialog(
            title = "Chrome Aesthetic",
            options = ReadingChromeSkin.entries,
            selected = config.chromeSkin,
            labelOf = { "${it.displayName} — ${it.summary}" },
            accent = accent,
            onAccent = onAccent,
            onSelect = { v ->
                store.updateReading { it.copy(chromeSkin = v) }
                activeDialog = ReadingPickerDialog.NONE
            },
            onDismiss = { activeDialog = ReadingPickerDialog.NONE }
        )
        ReadingPickerDialog.TOUCH_GRID -> TouchGridMapperDialog(
            config = config,
            accent = accent,
            onAccent = onAccent,
            onUpdate = { fn -> store.updateReading(fn) },
            onDismiss = { activeDialog = ReadingPickerDialog.NONE }
        )
        ReadingPickerDialog.CANVAS_FLOW -> StudioRadioPickerDialog(
            title = "Canvas Flow",
            options = CanvasFlowMode.entries,
            selected = config.canvasFlow,
            labelOf = { it.displayName },
            accent = accent,
            onAccent = onAccent,
            onSelect = { v ->
                store.updateReading { it.copy(canvasFlow = v) }
                activeDialog = ReadingPickerDialog.NONE
            },
            onDismiss = { activeDialog = ReadingPickerDialog.NONE }
        )
        ReadingPickerDialog.READING_AXIS -> StudioRadioPickerDialog(
            title = "Reading Axis",
            options = ReadingAxisDirection.entries,
            selected = config.readingAxis,
            labelOf = { it.displayName },
            accent = accent,
            onAccent = onAccent,
            onSelect = { v ->
                store.updateReading { it.copy(readingAxis = v) }
                activeDialog = ReadingPickerDialog.NONE
            },
            onDismiss = { activeDialog = ReadingPickerDialog.NONE }
        )
        ReadingPickerDialog.SPREAD_PAIRING -> StudioRadioPickerDialog(
            title = "Spread Pairing",
            options = SpreadPairingMode.entries,
            selected = config.spreadPairing,
            labelOf = { it.displayName },
            accent = accent,
            onAccent = onAccent,
            onSelect = { v ->
                store.updateReading { it.copy(spreadPairing = v) }
                activeDialog = ReadingPickerDialog.NONE
            },
            onDismiss = { activeDialog = ReadingPickerDialog.NONE }
        )
        ReadingPickerDialog.RESAMPLE_MODE -> StudioRadioPickerDialog(
            title = "Resampling Engine",
            options = ImageResampleMode.entries,
            selected = config.resampleMode,
            labelOf = { it.displayName },
            accent = accent,
            onAccent = onAccent,
            onSelect = { v ->
                store.updateReading { it.copy(resampleMode = v) }
                activeDialog = ReadingPickerDialog.NONE
            },
            onDismiss = { activeDialog = ReadingPickerDialog.NONE }
        )
        ReadingPickerDialog.ISSUE_DENSITY -> StudioRadioPickerDialog(
            title = "Issue Row Density",
            options = IssueRowDensity.entries,
            selected = config.issueRowDensity,
            labelOf = { it.displayName },
            accent = accent,
            onAccent = onAccent,
            onSelect = { v ->
                store.updateReading { it.copy(issueRowDensity = v) }
                activeDialog = ReadingPickerDialog.NONE
            },
            onDismiss = { activeDialog = ReadingPickerDialog.NONE }
        )
        ReadingPickerDialog.PROSE_PALETTE -> StudioRadioPickerDialog(
            title = "Prose Palette",
            options = ProseThemePalette.entries,
            selected = config.prosePalette,
            labelOf = { it.displayName },
            accent = accent,
            onAccent = onAccent,
            onSelect = { v ->
                store.updateReading { it.copy(prosePalette = v) }
                activeDialog = ReadingPickerDialog.NONE
            },
            onDismiss = { activeDialog = ReadingPickerDialog.NONE }
        )
        ReadingPickerDialog.PROSE_TYPEFACE -> StudioRadioPickerDialog(
            title = "Prose Typeface",
            options = ProseTypeface.entries,
            selected = config.proseTypeface,
            labelOf = { it.displayName },
            accent = accent,
            onAccent = onAccent,
            onSelect = { v ->
                store.updateReading { it.copy(proseTypeface = v) }
                activeDialog = ReadingPickerDialog.NONE
            },
            onDismiss = { activeDialog = ReadingPickerDialog.NONE }
        )
    }
}

@Composable
private fun LiveProseCanvasPreview(config: ReadingStudioConfig) {
    val bg = Color(config.prosePalette.bgHex)
    val fg = Color(config.prosePalette.textHex)
    val family = when (config.proseTypeface) {
        ProseTypeface.EDITORIAL_SERIF -> FontFamily.Serif
        ProseTypeface.CLEAN_SANS, ProseTypeface.DEVICE_DEFAULT -> FontFamily.SansSerif
        ProseTypeface.STUDIO_MONO -> FontFamily.Monospace
        ProseTypeface.INK_SCRIPT -> FontFamily.Cursive
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(bg)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(config.proseBlockGapPx.coerceIn(6f, 22f).dp)
    ) {
        Text(
            text = "Chapter Preview · ${config.prosePalette.displayName}",
            color = fg.copy(alpha = 0.65f),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = "Lanterns flickered along the stone ridge as the midnight train climbed out of the mist.",
            color = fg,
            fontFamily = family,
            fontSize = config.proseTypeScalePt.coerceIn(12f, 24f).sp,
            lineHeight = (config.proseTypeScalePt.coerceIn(12f, 24f) * config.proseLineLeading).sp
        )
    }
}

@Composable
private fun TouchGridMapperDialog(
    config: ReadingStudioConfig,
    accent: Color,
    onAccent: Color,
    onUpdate: ((ReadingStudioConfig) -> ReadingStudioConfig) -> Unit,
    onDismiss: () -> Unit
) {
    var editingRegion by remember { mutableIntStateOf(-1) }
    val zones = config.zonesFor(config.activeGridMode, config.activeGridAxis)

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
                Text("Touch Grid Mapper", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                StudioSwitchTile(
                    icon = Icons.Outlined.TouchApp,
                    title = "Enable Touch Grid",
                    subtitle = "Tap regions control page turns and HUD",
                    checked = config.touchGridEnabled,
                    accent = accent,
                    onCheckedChange = { v -> onUpdate { it.copy(touchGridEnabled = v) } }
                )
                StudioSegmentedPair(
                    leftLabel = TouchGridMode.FLIP_SHEET.displayName,
                    rightLabel = TouchGridMode.SCROLL_STRIP.displayName,
                    leftSelected = config.activeGridMode == TouchGridMode.FLIP_SHEET,
                    accent = accent,
                    onAccent = onAccent,
                    onSelectLeft = { onUpdate { it.copy(activeGridMode = TouchGridMode.FLIP_SHEET) } },
                    onSelectRight = { onUpdate { it.copy(activeGridMode = TouchGridMode.SCROLL_STRIP) } },
                    modifier = Modifier.fillMaxWidth()
                )
                StudioSegmentedPair(
                    leftLabel = TouchGridAxis.HORIZONTAL_SPLIT.displayName,
                    rightLabel = TouchGridAxis.VERTICAL_SPLIT.displayName,
                    leftSelected = config.activeGridAxis == TouchGridAxis.HORIZONTAL_SPLIT,
                    accent = accent,
                    onAccent = onAccent,
                    onSelectLeft = { onUpdate { it.copy(activeGridAxis = TouchGridAxis.HORIZONTAL_SPLIT) } },
                    onSelectRight = { onUpdate { it.copy(activeGridAxis = TouchGridAxis.VERTICAL_SPLIT) } },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Region 1", "Center", "Region 3").forEachIndexed { idx, label ->
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.07f))
                                .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                                .clickable { editingRegion = idx }
                                .padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(label, color = Color.White.copy(alpha = 0.65f), fontSize = 11.sp)
                            Text(
                                zones.getOrElse(idx) { TouchZoneCommand.TOGGLE_CHROME }.displayName,
                                color = Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                maxLines = 2
                            )
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = { onUpdate { it.resetZonesFor(it.activeGridMode, it.activeGridAxis) } }) {
                        Text("Reset", color = accent)
                    }
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent)
                    ) { Text("Done") }
                }
            }
        }
    }

    if (editingRegion in 0..2) {
        StudioRadioPickerDialog(
            title = "Assign Region ${editingRegion + 1}",
            options = TouchZoneCommand.entries,
            selected = zones[editingRegion],
            labelOf = { it.displayName },
            accent = accent,
            onAccent = onAccent,
            onSelect = { cmd ->
                onUpdate { it.withZoneAction(it.activeGridMode, it.activeGridAxis, editingRegion, cmd) }
                editingRegion = -1
            },
            onDismiss = { editingRegion = -1 }
        )
    }
}

// =============================================================================================
// SHARED AURA GLASS STUDIO PRIMITIVES (100% Native Kestrel Glass Styling — Zero Purple!)
// =============================================================================================

@Composable
internal fun StudioSectionCaption(text: String) {
    Text(
        text = text.uppercase(Locale.US),
        color = Color.White.copy(alpha = 0.56f),
        fontSize = 11.5.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.2.sp,
        modifier = Modifier.padding(start = 6.dp, bottom = 8.dp)
    )
}

@Composable
internal fun StudioSurfaceCard(
    blurSettings: FrostedBlurSettings = FrostedBlurSettings.PixelOsDefault,
    content: @Composable ColumnScope.() -> Unit
) {
    AnisuFrostedCard(
        blurSettings = blurSettings,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            content = content
        )
    }
}

@Composable
internal fun StudioAccordionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    expanded: Boolean,
    accent: Color,
    blurSettings: FrostedBlurSettings = FrostedBlurSettings.PixelOsDefault,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    AnisuFrostedCard(
        blurSettings = blurSettings,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.5.sp)
                    Text(
                        subtitle,
                        color = Color.White.copy(alpha = 0.62f),
                        fontSize = 12.5.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.55f),
                    modifier = Modifier.size(22.dp)
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    content()
                }
            }
        }
    }
}

@Composable
internal fun StudioNavTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(19.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Text(
                subtitle,
                color = Color.White.copy(alpha = 0.62f),
                fontSize = 12.5.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.42f),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
internal fun StudioSwitchTile(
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
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(19.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Text(
                subtitle,
                color = Color.White.copy(alpha = 0.62f),
                fontSize = 12.5.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = accent,
                uncheckedThumbColor = Color.White.copy(alpha = 0.85f),
                uncheckedTrackColor = Color.White.copy(alpha = 0.16f),
                uncheckedBorderColor = Color.White.copy(alpha = 0.24f)
            )
        )
    }
}

@Composable
internal fun StudioSliderTile(
    icon: ImageVector,
    title: String,
    valueLabel: String,
    badgeText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    accent: Color,
    onValueChange: (Float) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp)
                Text(valueLabel, color = Color.White.copy(alpha = 0.62f), fontSize = 12.sp)
            }
            Text(
                text = badgeText,
                color = Color.White.copy(alpha = 0.88f),
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = accent,
                inactiveTrackColor = Color.White.copy(alpha = 0.16f)
            )
        )
    }
}

@Composable
internal fun StudioSegmentedPair(
    leftLabel: String,
    rightLabel: String,
    leftSelected: Boolean,
    accent: Color,
    onAccent: Color = Color.Black,
    onSelectLeft: () -> Unit,
    onSelectRight: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(14.dp))
            .padding(3.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(11.dp))
                .background(if (leftSelected) accent else Color.Transparent)
                .clickable(onClick = onSelectLeft)
                .padding(vertical = 8.dp, horizontal = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                leftLabel,
                color = if (leftSelected) onAccent else Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(11.dp))
                .background(if (!leftSelected) accent else Color.Transparent)
                .clickable(onClick = onSelectRight)
                .padding(vertical = 8.dp, horizontal = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                rightLabel,
                color = if (!leftSelected) onAccent else Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun <T> StudioRadioPickerDialog(
    title: String,
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
    accent: Color,
    onAccent: Color,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit
) {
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
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    title,
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height((options.size * 50).coerceIn(120, 340).dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(options.size) { idx ->
                        val item = options[idx]
                        val isSelected = item == selected
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) accent.copy(alpha = 0.16f) else Color.Transparent)
                                .clickable { onSelect(item) }
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = { onSelect(item) },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = accent,
                                    unselectedColor = Color.White.copy(alpha = 0.45f)
                                )
                            )
                            Text(
                                text = labelOf(item),
                                color = if (isSelected) Color.White else Color.White.copy(alpha = 0.82f),
                                fontSize = 13.5.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) {
                        Text("Close", color = accent, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
