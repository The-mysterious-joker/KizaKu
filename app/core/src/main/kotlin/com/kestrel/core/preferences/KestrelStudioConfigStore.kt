// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.core.preferences

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.json.JSONObject

// =============================================================================================
// READING STUDIO MODELS (All Original Kestrel Names)
// =============================================================================================

@Serializable
enum class ReadingChromeSkin(val displayName: String, val summary: String) {
    KESTREL_CORE("Kestrel Core", "Clean floating bar with balanced scrubber"),
    FROST_GLASS("Frost Glass", "Translucent capsule bars with centered pill counter")
}

@Serializable
enum class TouchGridMode(val displayName: String) {
    FLIP_SHEET("Flip Sheet"),
    SCROLL_STRIP("Scroll Strip")
}

@Serializable
enum class TouchGridAxis(val displayName: String) {
    HORIZONTAL_SPLIT("Horizontal"),
    VERTICAL_SPLIT("Vertical")
}

@Serializable
enum class TouchZoneCommand(val displayName: String) {
    NEXT_FOLIO("Next Folio"),
    PREV_FOLIO("Previous Folio"),
    TOGGLE_CHROME("Toggle Chrome"),
    GLIDE_UP("Glide Up"),
    GLIDE_DOWN("Glide Down"),
    NEXT_ISSUE("Next Issue"),
    PREV_ISSUE("Previous Issue"),
    NO_ACTION("No Action")
}

@Serializable
enum class CanvasFlowMode(val displayName: String) {
    ENDLESS_ROLL("Endless Roll"),
    FLIP_SHEET("Flip Sheet")
}

@Serializable
enum class ReadingAxisDirection(val displayName: String) {
    BOTTOM_TO_TOP("Bottom-Up"),
    TOP_TO_BOTTOM("Top-Down"),
    RIGHT_TO_LEFT("Right-to-Left"),
    LEFT_TO_RIGHT("Left-to-Right")
}

@Serializable
enum class SpreadPairingMode(val displayName: String) {
    SINGLE_FOLIO("Single Folio"),
    SMART_TABLET_SPREAD("Smart Tablet / Wide"),
    ALWAYS_SPREAD("Always Paired")
}

@Serializable
enum class ImageResampleMode(val displayName: String) {
    PIXEL_CRISP("Pixel Crisp (Nearest)"),
    SMOOTH_FAST("Smooth Fast (Linear)"),
    BALANCED_CORE("Balanced Core (Default)"),
    STUDIO_SHARP("Studio Sharp (Cubic)"),
    ULTRA_PRESCALE("Ultra Pre-Scale (Highest detail)")
}

@Serializable
enum class IssueRowDensity(val displayName: String) {
    SLIM_ROW("Slim Row"),
    CLASSIC_CARD("Classic Card")
}

@Serializable
enum class ProseThemePalette(
    val displayName: String,
    val bgHex: Long,
    val textHex: Long,
    val panelHex: Long
) {
    PAPER_DAY("Paper Day", 0xFFF7F5F0L, 0xFF1A1B20L, 0xFFEAE6DCL),
    OBSIDIAN_NIGHT("Obsidian Night", 0xFF0E0D14L, 0xFFF3F1FAL, 0xFF191724L),
    PARCHMENT_WARM("Parchment Warm", 0xFFF2E5CBL, 0xFF2E2216L, 0xFFE4D1AFL),
    FOLLOW_SYSTEM("Follow Device", 0xFF111018L, 0xFFF4F3F8L, 0xFF1C1A26L)
}

@Serializable
enum class ProseTypeface(val displayName: String) {
    DEVICE_DEFAULT("Device Default"),
    EDITORIAL_SERIF("Editorial Serif"),
    CLEAN_SANS("Clean Sans"),
    STUDIO_MONO("Studio Mono"),
    INK_SCRIPT("Literary Cursive")
}

@Serializable
data class ReadingStudioConfig(
    // Chrome & Touch Grid
    val chromeSkin: ReadingChromeSkin = ReadingChromeSkin.KESTREL_CORE,
    val touchGridEnabled: Boolean = true,
    val activeGridMode: TouchGridMode = TouchGridMode.FLIP_SHEET,
    val activeGridAxis: TouchGridAxis = TouchGridAxis.HORIZONTAL_SPLIT,
    val touchGridMap: Map<String, List<TouchZoneCommand>> = defaultTouchGridMap(),

    // Comic / Manga Studio — Flow & Axis
    val canvasFlow: CanvasFlowMode = CanvasFlowMode.ENDLESS_ROLL,
    val readingAxis: ReadingAxisDirection = ReadingAxisDirection.TOP_TO_BOTTOM,
    val spreadPairing: SpreadPairingMode = SpreadPairingMode.SINGLE_FOLIO,
    val smartStripDetection: Boolean = false,

    // Comic / Manga Studio — Optics & Canvas
    val resampleMode: ImageResampleMode = ImageResampleMode.BALANCED_CORE,
    val fillViewportWidth: Boolean = false,
    val trimOuterMargins: Boolean = false,
    val sheetGapSpacing: Boolean = true,

    // Comic / Manga Studio — Chrome & Session
    val issueRowDensity: IssueRowDensity = IssueRowDensity.SLIM_ROW,
    val alwaysShowPageCounter: Boolean = false,
    val seamlessIssueDivider: Boolean = true,
    val comicKeepAwake: Boolean = true,

    // Comic / Manga Studio — Touch & Hardware Keys
    val edgePullIssueSwitch: Boolean = true,
    val longPressSheetMenu: Boolean = true,
    val comicHandsFreeCruise: Boolean = false,
    val comicCruiseSpeed: Float = 1.0f,
    val comicRockerPageTurn: Boolean = false,
    val comicReverseRocker: Boolean = false,

    // Prose / Novel Studio — Palette & Typography
    val prosePalette: ProseThemePalette = ProseThemePalette.FOLLOW_SYSTEM,
    val canvasBackdropOpacity: Float = 1.0f,
    val proseTypeface: ProseTypeface = ProseTypeface.DEVICE_DEFAULT,
    val proseTypeScalePt: Float = 16f,
    val proseLineLeading: Float = 1.6f,
    val proseCharTracking: Float = 0.0f,
    val proseWordSeparation: Float = 0.0f,
    val proseBlockGapPx: Float = 16f,

    // Prose / Novel Studio — Reading Mode & Bar
    val paginatedFolioMode: Boolean = false,
    val proseKeepAwake: Boolean = true,
    val showCompletionMeter: Boolean = true,
    val showClockAndBattery: Boolean = true,

    // Prose / Novel Studio — Touch & Navigation
    val edgeTapScroll: Boolean = false,
    val horizontalIssueSwipe: Boolean = true,
    val proseRockerScroll: Boolean = false,
    val proseHandsFreeGlide: Boolean = false,
    val proseGlideSpeed: Float = 1.0f,

    // Prose / Novel Studio — Voice Narration (TTS)
    val voiceNarrationEnabled: Boolean = false,
    val voiceNarrationPace: Float = 1.0f,
    val voiceNarrationPitch: Float = 1.0f
) {
    fun zonesFor(mode: TouchGridMode, axis: TouchGridAxis): List<TouchZoneCommand> {
        val key = gridKey(mode, axis)
        val stored = touchGridMap[key]
        return if (stored != null && stored.size == 3) stored else defaultZonesFor(mode, axis)
    }

    fun withZoneAction(
        mode: TouchGridMode,
        axis: TouchGridAxis,
        regionIndex: Int,
        action: TouchZoneCommand
    ): ReadingStudioConfig {
        val key = gridKey(mode, axis)
        val current = zonesFor(mode, axis).toMutableList()
        if (regionIndex in 0..2) {
            current[regionIndex] = action
        }
        val nextMap = touchGridMap.toMutableMap().apply { put(key, current) }
        return copy(touchGridMap = nextMap)
    }

    fun resetZonesFor(mode: TouchGridMode, axis: TouchGridAxis): ReadingStudioConfig {
        val key = gridKey(mode, axis)
        val nextMap = touchGridMap.toMutableMap().apply { put(key, defaultZonesFor(mode, axis)) }
        return copy(touchGridMap = nextMap)
    }

    fun resetProseDefaults(): ReadingStudioConfig = copy(
        prosePalette = ProseThemePalette.FOLLOW_SYSTEM,
        canvasBackdropOpacity = 1.0f,
        proseTypeface = ProseTypeface.DEVICE_DEFAULT,
        proseTypeScalePt = 16f,
        proseLineLeading = 1.6f,
        proseCharTracking = 0.0f,
        proseWordSeparation = 0.0f,
        proseBlockGapPx = 16f,
        paginatedFolioMode = false,
        proseKeepAwake = true,
        showCompletionMeter = true,
        showClockAndBattery = true,
        edgeTapScroll = false,
        horizontalIssueSwipe = true,
        proseRockerScroll = false,
        proseHandsFreeGlide = false,
        proseGlideSpeed = 1.0f,
        voiceNarrationEnabled = false,
        voiceNarrationPace = 1.0f,
        voiceNarrationPitch = 1.0f
    )

    companion object {
        fun gridKey(mode: TouchGridMode, axis: TouchGridAxis): String = "${mode.name}_${axis.name}"

        fun defaultZonesFor(mode: TouchGridMode, axis: TouchGridAxis): List<TouchZoneCommand> {
            return when {
                mode == TouchGridMode.SCROLL_STRIP && axis == TouchGridAxis.VERTICAL_SPLIT ->
                    listOf(TouchZoneCommand.GLIDE_UP, TouchZoneCommand.TOGGLE_CHROME, TouchZoneCommand.GLIDE_DOWN)
                mode == TouchGridMode.SCROLL_STRIP ->
                    listOf(TouchZoneCommand.GLIDE_UP, TouchZoneCommand.TOGGLE_CHROME, TouchZoneCommand.GLIDE_DOWN)
                axis == TouchGridAxis.VERTICAL_SPLIT ->
                    listOf(TouchZoneCommand.PREV_FOLIO, TouchZoneCommand.TOGGLE_CHROME, TouchZoneCommand.NEXT_FOLIO)
                else ->
                    listOf(TouchZoneCommand.PREV_FOLIO, TouchZoneCommand.TOGGLE_CHROME, TouchZoneCommand.NEXT_FOLIO)
            }
        }

        fun defaultTouchGridMap(): Map<String, List<TouchZoneCommand>> = buildMap {
            TouchGridMode.entries.forEach { m ->
                TouchGridAxis.entries.forEach { a ->
                    put(gridKey(m, a), defaultZonesFor(m, a))
                }
            }
        }
    }
}

// =============================================================================================
// CINEMA CONSOLE MODELS (All Original Kestrel Names)
// =============================================================================================

@Serializable
enum class CinemaOrientationLock(val displayName: String) {
    SMART_LANDSCAPE("Smart Landscape"),
    FULL_SENSOR("Full Sensor"),
    LANDSCAPE_PRIMARY("Landscape Primary"),
    LANDSCAPE_FLIPPED("Landscape Flipped"),
    VERTICAL_LOCK("Vertical Lock")
}

@Serializable
enum class CinemaFrameFit(val displayName: String) {
    LETTERBOX_FIT("Letterbox Fit"),
    CINEMA_CROP("Cinema Crop"),
    STRETCH_FILL("Stretch Fill"),
    MATCH_WIDTH("Match Width"),
    MATCH_HEIGHT("Match Height")
}

@Serializable
enum class CinemaOverlaySkin(val displayName: String, val accentHex: Long) {
    KESTREL_CORE("Kestrel Core", 0xFFD9B6FCL),
    CRYSTAL_GLASS("Crystal Glass", 0xFF93C5FDL),
    FROSTED_CLASSIC("Frosted Classic", 0xFFE2E8F0L),
    THEATER_WIDE("Theater Wide", 0xFFEF4444L),
    POCKET_CINEMA("Pocket Cinema", 0xFFF43F5EL)
}

@Serializable
data class CinemaSkinBlueprint(
    val id: String,
    val name: String,
    val author: String = "Custom",
    val accentHex: Long = 0xFFD9B6FCL,
    val panelHex: Long = 0xCC14111CL,
    val cornerRadiusDp: Int = 18,
    val scrimAlpha: Float = 0.55f
)

@Serializable
enum class GestureMeterSkin(val displayName: String) {
    KESTREL_CAPSULE("Kestrel Capsule"),
    GLASS_PILL("Glass Meter"),
    WHISPER_BAR("Whisper Line")
}

@Serializable
enum class TimelineRailStyle(val displayName: String) {
    PULSE_WAVE("Pulse Wave"),
    MATERIAL_TRACK("Material Bar"),
    CAPSULE_RAIL("Pill Rail"),
    HAIRLINE_GLOW("Hairline Glow")
}

@Serializable
enum class HudControlAction(val displayName: String) {
    LOCK_CHROME("Lock Chrome"),
    FLOATING_WINDOW("Floating Window"),
    CONSOLE_SETTINGS("Console Settings"),
    CAPTIONS_DECK("Captions Deck"),
    TEMPO_DIAL("Tempo Dial"),
    FRAME_FIT("Frame Fit"),
    BURST_JUMP("Burst Jump"),
    SUPERSCALE_FX("SuperScale FX")
}

@Serializable
enum class HudDockSlot(val displayName: String) {
    TOP_DOCK("Top Dock"),
    BOTTOM_START("Bottom Start"),
    BOTTOM_END("Bottom End"),
    CONCEALED("Concealed")
}

@Serializable
data class HudControlPlacement(
    val action: HudControlAction,
    val slot: HudDockSlot
)

@Serializable
enum class CaptionTypeface(val displayName: String) {
    ROUNDED_CLEAN("Rounded Clean"),
    EDITORIAL_SANS("Editorial Sans"),
    CINEMA_SERIF("Cinema Serif"),
    MONO_TIMECODE("Mono Timecode"),
    BOLD_THEATER("Bold Theater")
}

@Serializable
enum class CaptionEdgeStyle(val displayName: String) {
    NONE("None"),
    STROKE_OUTLINE("Crisp Stroke"),
    DROP_SHADOW("Soft Shadow"),
    RAISED_BEVEL("Raised Edge"),
    DEPRESSED_BEVEL("Carved Edge")
}

@Serializable
enum class GpuPerformanceTier(val displayName: String, val summary: String) {
    BALANCED_MOBILE(
        "Balanced Mobile",
        "Balanced: Tuned for everyday phones, integrated GPUs, and sustained thermals."
    ),
    FLAGSHIP_GPU(
        "Flagship GPU",
        "Flagship: Multi-pass high-precision shader reconstruction for high-end silicon."
    )
}

@Serializable
enum class SuperScalePipelineMode(val displayName: String, val summary: String) {
    BYPASS_RAW("Bypass — Raw Source", "Original source frame with zero upscaling"),
    LINE_CRISP_A("Line Crisp I", "Tighten soft outlines"),
    GRAIN_GUARD_B("Grain Guard II", "Gentle lift, preserves grain"),
    CLEAN_UPSCALE_C("Clean Upscale III", "Denoise & smooth upscale"),
    DUAL_CRISP_AA("Dual Crisp I+", "Sharper — heavier pass"),
    CINEMA_SOFT_BB("Cinema Soft II+", "Gentle — deeper pass"),
    RESTORE_SHARP_CA("Restore Sharp III+", "Clean pass, then crisp edge")
}

@Serializable
enum class CinemaTonePalette(
    val displayName: String,
    val swatchA: Long,
    val swatchB: Long,
    val swatchC: Long,
    val contrast: Float,
    val saturation: Float,
    val brightness: Int,
    val redGain: Float = 1.0f,
    val greenGain: Float = 1.0f,
    val blueGain: Float = 1.0f
) {
    TRUE_NEUTRAL("True Neutral", 0xFF6B859EL, 0xFFE3D5C1L, 0xFF476078L, 1.00f, 1.00f, 0),
    POP_CHROMA("Pop Chroma", 0xFFFF5E7EL, 0xFFFFD166L, 0xFF38E8D6L, 1.12f, 1.28f, 2),
    SILVER_SCREEN("Silver Screen", 0xFF2A4D69L, 0xFFC57B37L, 0xFF1B2A38L, 1.14f, 0.96f, -2, 1.04f, 1.00f, 0.94f),
    VELVET_PASTEL("Velvet Pastel", 0xFFC5BCE5L, 0xFFF2C6C2L, 0xFFA2D2E2L, 0.92f, 0.90f, 5),
    GOLDEN_AMBER("Golden Amber", 0xFFE38B39L, 0xFFF4C563L, 0xFF9C5426L, 1.04f, 1.08f, 2, 1.08f, 1.01f, 0.90f),
    ARCTIC_FROST("Arctic Frost", 0xFF4D88C4L, 0xFF8AB8E6L, 0xFF2E5485L, 1.06f, 1.03f, 0, 0.92f, 0.99f, 1.09f),
    CEL_SHARP("Cel Studio", 0xFFA864FDL, 0xFFFF4D94L, 0xFF2AD4C8L, 1.16f, 1.22f, 3),
    DYNAMIC_MASTER("Dynamic Master", 0xFF1F3B5CL, 0xFFFFA93AL, 0xFFEF476FL, 1.20f, 1.32f, 2)
}

@Serializable
enum class HardwareDecodeMode(val displayName: String, val badge: String) {
    HYBRID_PLUS("Hybrid+", "mediacodec-copy"),
    HARDWARE_STRICT("Hardware Strict", "mediacodec-hw"),
    SOFTWARE_SAFE("Software Safe", "ffmpeg-sw")
}

@Serializable
enum class FrameCompositorEngine(val displayName: String, val summary: String) {
    AUTO_GPU("Auto (GPU)", "Automatic optimal GPU compositor"),
    OPENGL_SURFACE("OpenGL GPU", "Standard GPU rendering"),
    VULKAN_NEXT("Vulkan Next", "Next-gen low-overhead GPU pipeline"),
    MEDIACODEC_DIRECT("Direct Surface", "Zero-copy MediaCodec surface embed")
}

@Serializable
enum class AudioOutputDriver(val displayName: String, val summary: String) {
    AUTO_TRACK("Auto (AudioTrack)", "Default Android AudioTrack API"),
    ANDROID_AUDIOTRACK("AudioTrack PCM", "Standard Android AudioTrack path"),
    LOW_LATENCY_OPENSL("OpenSL Low-Latency", "Low-latency native audio sink")
}

@Serializable
data class CinemaConsoleConfig(
    // Quick Defaults
    val screenLockMode: CinemaOrientationLock = CinemaOrientationLock.SMART_LANDSCAPE,
    val baseTempo: Float = 1.0f,
    val frameFitStyle: CinemaFrameFit = CinemaFrameFit.LETTERBOX_FIT,
    val handoffExternalApp: Boolean = false,

    // Controls & Gestures -> Skins & Overlay
    val overlaySkin: CinemaOverlaySkin = CinemaOverlaySkin.KESTREL_CORE,
    val importedBlueprints: List<CinemaSkinBlueprint> = emptyList(),
    val activeBlueprintId: String? = null,
    val gestureMeterSkin: GestureMeterSkin = GestureMeterSkin.KESTREL_CAPSULE,
    val timelineRailStyle: TimelineRailStyle = TimelineRailStyle.MATERIAL_TRACK,
    val forceCustomTimelineRail: Boolean = false,
    val smoothOverlayMotion: Boolean = true,

    // Controls & Gestures -> Touch & Seeking
    val luminanceZonePercent: Int = 35,
    val topChromeZonePercent: Int = 30,
    val acousticZonePercent: Int = 35,
    val verticalEdgeSliders: Boolean = true,
    val pressHoldTurbo: Boolean = true,
    val horizontalScrubSwipe: Boolean = true,
    val quickHopSeconds: Int = 10,
    val burstJumpSeconds: Int = 85,
    val liveFrameScrubPreview: Boolean = true,

    // Controls & Gestures -> Smart Segment Skip & Completion
    val smartBypassEnabled: Boolean = true,
    val autoBypassOpening: Boolean = false,
    val autoBypassEnding: Boolean = false,
    val autoBypassRecap: Boolean = false,
    val bypassOncePerRun: Boolean = false,
    val autoBypassFillerEpisodes: Boolean = false,
    val completionThresholdPercent: Int = 90,

    // Controls & Gestures -> HUD Control Placement
    val controlPlacements: List<HudControlPlacement> = defaultControlPlacements(),

    // Captions & Live Localization
    val preferredCaptionLang: String = "none",
    val liveCaptionTranslate: Boolean = false,
    val translateTargetLang: String = "en",
    val enhancedStyledCaptions: Boolean = false,
    val captionCrossfade: Boolean = false,
    val captionTypeface: CaptionTypeface = CaptionTypeface.ROUNDED_CLEAN,
    val captionSizeSp: Float = 16f,
    val captionEdgeStyle: CaptionEdgeStyle = CaptionEdgeStyle.STROKE_OUTLINE,
    val captionEdgeWidth: Float = 1f,
    val captionTextColorHex: Long = 0xFFFFFFFFL,
    val captionEdgeColorHex: Long = 0xFF000000L,
    val captionBackdropColorHex: Long = 0xFF000000L,
    val captionOpacity: Float = 1.0f,
    val captionBottomOffsetDp: Int = 10,

    // SuperScale & Tone Grading
    val superScalePackInstalled: Boolean = false,
    val gpuTierProfile: GpuPerformanceTier = GpuPerformanceTier.BALANCED_MOBILE,
    val shaderPipelineMode: SuperScalePipelineMode = SuperScalePipelineMode.BYPASS_RAW,
    val tonePalette: CinemaTonePalette = CinemaTonePalette.TRUE_NEUTRAL,

    // Core Pipeline & Hardware
    val decodeStrategy: HardwareDecodeMode = HardwareDecodeMode.HYBRID_PLUS,
    val frameCompositor: FrameCompositorEngine = FrameCompositorEngine.OPENGL_SURFACE,
    val audioOutputRoute: AudioOutputDriver = AudioOutputDriver.AUTO_TRACK,
    val captureExitFrame: Boolean = false,
    val headsetMediaSession: Boolean = false,
    val labTuningUnlocked: Boolean = false,
    val customPipelineDirectives: String = "joining-time-ms=5000\nasync-queueing=true\nfloat-audio=false"
) {
    fun resolvedAccentHex(): Long {
        val bp = activeBlueprintId?.let { id -> importedBlueprints.firstOrNull { it.id == id } }
        return bp?.accentHex ?: overlaySkin.accentHex
    }

    fun resolvedTimelineStyle(): TimelineRailStyle {
        if (forceCustomTimelineRail) return timelineRailStyle
        return when (overlaySkin) {
            CinemaOverlaySkin.KESTREL_CORE -> timelineRailStyle
            CinemaOverlaySkin.CRYSTAL_GLASS -> TimelineRailStyle.CAPSULE_RAIL
            CinemaOverlaySkin.FROSTED_CLASSIC -> TimelineRailStyle.HAIRLINE_GLOW
            CinemaOverlaySkin.THEATER_WIDE -> TimelineRailStyle.MATERIAL_TRACK
            CinemaOverlaySkin.POCKET_CINEMA -> TimelineRailStyle.PULSE_WAVE
        }
    }

    fun parseDirectives(): Map<String, String> {
        if (!labTuningUnlocked) return emptyMap()
        return customPipelineDirectives.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") && it.contains("=") }
            .associate { line ->
                val idx = line.indexOf('=')
                line.substring(0, idx).trim().lowercase() to line.substring(idx + 1).trim()
            }
    }

    companion object {
        val AVAILABLE_TEMPOS: List<Float> = listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)

        val CAPTION_LANGUAGES: List<Pair<String, String>> = listOf(
            "none" to "None (Disabled)",
            "en" to "English",
            "bn" to "Bengali",
            "hi" to "Hindi",
            "ja" to "Japanese",
            "ko" to "Korean",
            "es" to "Spanish",
            "fr" to "French",
            "de" to "German",
            "ar" to "Arabic",
            "pt" to "Portuguese",
            "id" to "Indonesian"
        )

        fun defaultControlPlacements(): List<HudControlPlacement> = listOf(
            HudControlPlacement(HudControlAction.LOCK_CHROME, HudDockSlot.TOP_DOCK),
            HudControlPlacement(HudControlAction.FLOATING_WINDOW, HudDockSlot.TOP_DOCK),
            HudControlPlacement(HudControlAction.CONSOLE_SETTINGS, HudDockSlot.TOP_DOCK),
            HudControlPlacement(HudControlAction.CAPTIONS_DECK, HudDockSlot.BOTTOM_START),
            HudControlPlacement(HudControlAction.TEMPO_DIAL, HudDockSlot.BOTTOM_START),
            HudControlPlacement(HudControlAction.FRAME_FIT, HudDockSlot.BOTTOM_START),
            HudControlPlacement(HudControlAction.BURST_JUMP, HudDockSlot.BOTTOM_END),
            HudControlPlacement(HudControlAction.SUPERSCALE_FX, HudDockSlot.BOTTOM_END)
        )
    }
}

// =============================================================================================
// REACTIVE PERSISTENT STORE (Shared Across :core, :feature-settings, :feature-player, :feature-manga)
// =============================================================================================

class KestrelStudioConfigStore private constructor(context: Context) {

    private val appContext = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val upscalePrefs: SharedPreferences =
        appContext.getSharedPreferences(UPSCALE_PREFS_NAME, Context.MODE_PRIVATE)

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    private val _readingConfig = MutableStateFlow(loadReadingConfig())
    val readingConfig: StateFlow<ReadingStudioConfig> = _readingConfig.asStateFlow()

    private val _cinemaConfig = MutableStateFlow(loadCinemaConfig())
    val cinemaConfig: StateFlow<CinemaConsoleConfig> = _cinemaConfig.asStateFlow()

    @Synchronized
    fun updateReading(transform: (ReadingStudioConfig) -> ReadingStudioConfig) {
        val next = transform(_readingConfig.value)
        _readingConfig.value = next
        runCatching {
            prefs.edit().putString(KEY_READING, json.encodeToString(ReadingStudioConfig.serializer(), next)).apply()
        }
    }

    @Synchronized
    fun updateCinema(transform: (CinemaConsoleConfig) -> CinemaConsoleConfig) {
        val next = transform(_cinemaConfig.value)
        _cinemaConfig.value = next
        runCatching {
            prefs.edit().putString(KEY_CINEMA, json.encodeToString(CinemaConsoleConfig.serializer(), next)).apply()
        }
        mirrorSuperScaleToUpscaleStore(next)
    }

    fun exportSkinBlueprintJson(blueprint: CinemaSkinBlueprint): String =
        json.encodeToString(CinemaSkinBlueprint.serializer(), blueprint)

    fun importSkinBlueprintJson(rawJson: String): Result<CinemaSkinBlueprint> = runCatching {
        val decoded = json.decodeFromString(CinemaSkinBlueprint.serializer(), rawJson.trim())
        val normalized = decoded.copy(
            id = decoded.id.ifBlank { "bp_${System.currentTimeMillis()}" },
            name = decoded.name.ifBlank { "Imported Skin" },
            cornerRadiusDp = decoded.cornerRadiusDp.coerceIn(4, 32),
            scrimAlpha = decoded.scrimAlpha.coerceIn(0.15f, 0.90f)
        )
        updateCinema { cur ->
            val filtered = cur.importedBlueprints.filterNot { it.id == normalized.id }
            cur.copy(
                importedBlueprints = listOf(normalized) + filtered,
                activeBlueprintId = normalized.id
            )
        }
        normalized
    }

    private fun mirrorSuperScaleToUpscaleStore(cfg: CinemaConsoleConfig) {
        runCatching {
            val presetName = when (cfg.tonePalette) {
                CinemaTonePalette.TRUE_NEUTRAL -> "STANDARD"
                CinemaTonePalette.POP_CHROMA -> "PUNCHY"
                CinemaTonePalette.SILVER_SCREEN -> "THEATER"
                CinemaTonePalette.VELVET_PASTEL -> "SOFT_MATTE"
                CinemaTonePalette.GOLDEN_AMBER -> "GOLDEN_WARM"
                CinemaTonePalette.ARCTIC_FROST -> "CRISP_COOL"
                CinemaTonePalette.CEL_SHARP -> "PAINTERLY"
                CinemaTonePalette.DYNAMIC_MASTER -> "HYPER_GLOW"
            }
            val upscaleOn = cfg.superScalePackInstalled && cfg.shaderPipelineMode != SuperScalePipelineMode.BYPASS_RAW
            val qualityProfile = when {
                cfg.gpuTierProfile == GpuPerformanceTier.FLAGSHIP_GPU -> "ULTRA_4K"
                cfg.shaderPipelineMode == SuperScalePipelineMode.DUAL_CRISP_AA ||
                    cfg.shaderPipelineMode == SuperScalePipelineMode.RESTORE_SHARP_CA -> "SHARP"
                else -> "BALANCED"
            }
            val enhanceStyle = when (cfg.shaderPipelineMode) {
                SuperScalePipelineMode.LINE_CRISP_A, SuperScalePipelineMode.DUAL_CRISP_AA -> "CRISP_EDGE"
                SuperScalePipelineMode.GRAIN_GUARD_B, SuperScalePipelineMode.CINEMA_SOFT_BB -> "SOFT_NATURAL"
                else -> "BALANCED"
            }
            val passes = when (cfg.shaderPipelineMode) {
                SuperScalePipelineMode.DUAL_CRISP_AA,
                SuperScalePipelineMode.CINEMA_SOFT_BB,
                SuperScalePipelineMode.RESTORE_SHARP_CA -> 2
                else -> 1
            }
            val payload = JSONObject().apply {
                put("picturePreset", presetName)
                put("depthPercent", if (upscaleOn) 24 else 0)
                put("contrast", cfg.tonePalette.contrast.toDouble())
                put("brightness", cfg.tonePalette.brightness)
                put("saturation", cfg.tonePalette.saturation.toDouble())
                put("gamma", 1.0)
                put("hueDegrees", 0)
                put("colorFilter", "OFF")
                put("upscaleEnabled", upscaleOn)
                put("maxResolution", if (cfg.gpuTierProfile == GpuPerformanceTier.FLAGSHIP_GPU) "UHD_4K" else "FHD_1080P")
                put("stylizeLook", "CLEAN")
                put("pixelBlockSizePx", 12)
                put("passes", passes)
                put("edgeThresholdPercent", 20)
                put("detailRangePercent", 35)
                put("filmGrainPercent", if (cfg.shaderPipelineMode == SuperScalePipelineMode.GRAIN_GUARD_B) 12 else 0)
                put("engineMode", "PRO_V2")
                put("hardwareTier", if (cfg.gpuTierProfile == GpuPerformanceTier.FLAGSHIP_GPU) "FLAGSHIP" else "STANDARD")
                put("qualityProfile", qualityProfile)
                put("enhanceStyle", enhanceStyle)
                put("customRestorePercent", 85)
                put("customLineDarkeningPercent", 60)
                put("customDenoisePercent", if (cfg.shaderPipelineMode == SuperScalePipelineMode.CLEAN_UPSCALE_C) 65 else 35)
                put("customWideReach", true)
                put("customDiagonalSamples", cfg.gpuTierProfile == GpuPerformanceTier.FLAGSHIP_GPU)
            }
            upscalePrefs.edit().putString(KEY_UPSCALE_GLOBAL, payload.toString()).apply()
        }
    }

    private fun loadReadingConfig(): ReadingStudioConfig {
        val raw = prefs.getString(KEY_READING, null) ?: return ReadingStudioConfig()
        return runCatching {
            json.decodeFromString(ReadingStudioConfig.serializer(), raw)
        }.getOrDefault(ReadingStudioConfig())
    }

    private fun loadCinemaConfig(): CinemaConsoleConfig {
        val raw = prefs.getString(KEY_CINEMA, null) ?: return CinemaConsoleConfig()
        return runCatching {
            json.decodeFromString(CinemaConsoleConfig.serializer(), raw)
        }.getOrDefault(CinemaConsoleConfig())
    }

    companion object {
        private const val PREFS_NAME = "kestrel_studio_deck_v1"
        private const val KEY_READING = "reading_studio_config_json"
        private const val KEY_CINEMA = "cinema_console_config_json"
        private const val UPSCALE_PREFS_NAME = "kestrel_video_upscale_prefs"
        private const val KEY_UPSCALE_GLOBAL = "global_upscale_settings_v1"

        @Volatile
        private var INSTANCE: KestrelStudioConfigStore? = null

        fun get(context: Context): KestrelStudioConfigStore {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: KestrelStudioConfigStore(context).also { INSTANCE = it }
            }
        }
    }
}

@Composable
fun rememberReadingStudioConfig(): ReadingStudioConfig {
    val context = LocalContext.current
    val store = remember(context) { KestrelStudioConfigStore.get(context) }
    val state by store.readingConfig.collectAsState()
    return state
}

@Composable
fun rememberCinemaConsoleConfig(): CinemaConsoleConfig {
    val context = LocalContext.current
    val store = remember(context) { KestrelStudioConfigStore.get(context) }
    val state by store.cinemaConfig.collectAsState()
    return state
}
