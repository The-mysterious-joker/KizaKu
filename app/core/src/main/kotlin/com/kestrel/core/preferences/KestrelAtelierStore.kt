// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.core.preferences

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

// ==================== 1. CHROMA & SKY STUDIO ====================

@Serializable
enum class AtelierThemePolarity(val displayLabel: String) {
    DARK("Midnight"),
    LIGHT("Daylight"),
    SYSTEM("System Sync")
}

@Serializable
enum class AtelierPaletteSource(val displayLabel: String) {
    NATIVE("Kizaku Palette"),
    WALLPAPER_DYNAMIC("Wallpaper Adaptive"),
    CUSTOM_SEED("Custom Accent")
}

@Serializable
enum class AtelierTonalHarmony(val displayLabel: String) {
    BALANCED("Balanced Glass"),
    VIBRANT("Vivid Prism"),
    EXPRESSIVE("Expressive Mist"),
    MONOCHROME("Monochrome Ink"),
    FIDELITY("True Fidelity")
}

@Serializable
enum class AtelierFilmGrainLevel(val displayLabel: String, val alpha: Float) {
    LOW("Subtle", 0.045f),
    MEDIUM("Balanced", 0.09f),
    HIGH("Cinema", 0.15f)
}

@Serializable
enum class AtelierLogoMotionStyle(val displayLabel: String, val description: String) {
    NONE("Static Emblem", "No launch animation"),
    ORBIT_PULSE("Orbit Pulse", "Breathing halo ring expansion"),
    PRISM_SHIMMER("Prism Shimmer", "Diagonal light sweep across emblem"),
    SKY_FLOAT("Sky Float", "Weightless vertical hover drift"),
    KINETIC_RING("Kinetic Ring", "Rotating aura orbit stroke"),
    AURORA_SWEEP("Aurora Sweep", "Dual-tone radial crest glow"),
    GLASS_FLIP("Glass Flip", "Smooth 3D perspective turn"),
    HALO_BLOOM("Halo Bloom", "Luminous radial burst pulse"),
    HEARTBEAT_GLOW("Heartbeat Glow", "Double-beat rhythmic luminance"),
    CUSTOM_MEDIA("Custom GIF / Image", "Use your own animated GIF, WebP or logo")
}

@Serializable
data class ChromaBackdropConfig(
    val themePolarity: AtelierThemePolarity = AtelierThemePolarity.DARK,
    val paletteSource: AtelierPaletteSource = AtelierPaletteSource.NATIVE,
    val customSeedHex: String = "#5AB8FF",
    val oledBlack: Boolean = false,
    val tonalHarmony: AtelierTonalHarmony = AtelierTonalHarmony.BALANCED,
    val ambientBloomIntensity: Float = 0.45f,
    val filmGrainOverlay: Boolean = false,
    val filmGrainLevel: AtelierFilmGrainLevel = AtelierFilmGrainLevel.MEDIUM,
    val useBundledSkyBackdrop: Boolean = false,
    val customWallpaperUri: String = "",
    val retainWallpaperOriginalColor: Boolean = false,
    val logoMotionStyle: AtelierLogoMotionStyle = AtelierLogoMotionStyle.ORBIT_PULSE,
    val customLogoUri: String = "",
    // ---- Page Stage Backdrop (full-screen blurred page background + glass cards) ----
    val stageEnabled: Boolean = false,
    val stageBlurStyle: AtelierDetailBlurStyle = AtelierDetailBlurStyle.PRISM_AURORA,
    val stageBlurPipeline: AtelierDetailBlurPipeline = AtelierDetailBlurPipeline.GPU_RENDER,
    val stageBlurScope: AtelierDetailBlurScope = AtelierDetailBlurScope.FULL_SCREEN,
    val stageArtSource: AtelierStageArtSource = AtelierStageArtSource.MESH_GLOW,
    val stageBlurTint: AtelierDetailBlurTint = AtelierDetailBlurTint.TINTED,
    val stageUseAccentColor: Boolean = true,
    val stageGlassCards: Boolean = true,
    val stageBlurAmountPx: Int = 24,
    val stageBrightnessPercent: Int = 78
)

@Serializable
enum class AtelierStageArtSource(val displayLabel: String) {
    MESH_GLOW("Mesh Glow"),
    WALLPAPER("Wallpaper Art")
}

// ==================== 2. DOCK & INTERFACE FORGE ====================

@Serializable
enum class AtelierNavTabId(val displayLabel: String, val isOptionalExtra: Boolean = false) {
    HOME("Home", false),
    SEARCH("Search", false),
    READER("Reader", false),
    SCHEDULE("Schedule", false),
    PROFILE("Profile", false),
    EXTENSIONS("Extensions", true),
    IPTV("IPTV", true),
    MUSIC("Music", true)
}

fun defaultAtelierVisibleTabs(): List<AtelierNavTabId> = listOf(
    AtelierNavTabId.HOME,
    AtelierNavTabId.SEARCH,
    AtelierNavTabId.READER,
    AtelierNavTabId.SCHEDULE,
    AtelierNavTabId.PROFILE
)

fun defaultAtelierHiddenTabs(): List<AtelierNavTabId> = listOf(
    AtelierNavTabId.EXTENSIONS,
    AtelierNavTabId.IPTV,
    AtelierNavTabId.MUSIC
)

@Serializable
enum class AtelierNavBarPreset(val displayLabel: String) {
    AURA_GLASS("Aura Glass"),
    DYNAMIC_CAPSULE("Dynamic Capsule"),
    EDGE_DOCK("Edge Dock"),
    HIKARI("Hikari")
}

@Serializable
enum class AtelierHistoryCardPreset(val displayLabel: String) {
    CLASSIC_STRIP("Classic Strip"),
    PROGRESS_RING("Progress Ring"),
    FROSTED_TILE("Frosted Tile")
}

@Serializable
enum class AtelierCarouselPreset(val displayLabel: String) {
    AIR_PARALLAX("Air Parallax"),
    WIDE_THEATER("Wide Theater"),
    STACKED_DECK("Stacked Deck")
}

@Serializable
enum class AtelierSettingsTilePreset(val displayLabel: String) {
    FROSTED_STACK("Frosted Stack"),
    COMPACT_GRID("Compact Grid"),
    MINIMAL_OUTLINE("Minimal Outline")
}

@Serializable
enum class AtelierIconShape(val displayLabel: String) {
    CIRCLE("Circle"),
    SQUIRCLE("Squircle"),
    SOFT_SQUARE("Soft Square"),
    DIAMOND("Diamond"),
    HEXAGON("Hexagon"),
    OCTAGON("Octagon"),
    LEAF("Leaf"),
    DROPLET("Droplet"),
    PILL_HORIZONTAL("Wide Pill"),
    PILL_VERTICAL("Tall Pill"),
    ARCH("Arch"),
    CLOVER("Clover"),
    SHIELD("Shield"),
    BEVEL("Bevel")
}

@Serializable
data class CanvasDockConfig(
    val visibleTabs: List<AtelierNavTabId> = defaultAtelierVisibleTabs(),
    val hiddenTabs: List<AtelierNavTabId> = defaultAtelierHiddenTabs(),
    val navBarPreset: AtelierNavBarPreset = AtelierNavBarPreset.AURA_GLASS,
    val translucentNav: Boolean = true,
    val navBottomMarginDp: Int = 14,
    val navBarScale: Float = 1.0f,
    val classicHeaderBar: Boolean = false,
    val showResumeShelf: Boolean = true,
    val resumeCardPreset: AtelierHistoryCardPreset = AtelierHistoryCardPreset.CLASSIC_STRIP,
    val carouselPreset: AtelierCarouselPreset = AtelierCarouselPreset.AIR_PARALLAX,
    val carouselMotion: Boolean = true,
    val settingsTilePreset: AtelierSettingsTilePreset = AtelierSettingsTilePreset.FROSTED_STACK,
    val prefixIconShape: AtelierIconShape = AtelierIconShape.SQUIRCLE,
    val immersiveFullscreen: Boolean = false,
    val disableAnimations: Boolean = false,
    val glowMultiplier: Float = 1.0f,
    val radiusMultiplier: Float = 1.0f,
    val blurMultiplier: Float = 1.0f,
    val cardRoundnessDp: Int = 16,
    val animationSpeedMultiplier: Float = 1.0f
)

// ==================== 3. POSTER FRAME TUNER ====================

@Serializable
enum class AtelierCardPreset(val displayLabel: String, val caption: String) {
    GALLERY_CLASSIC("Gallery Classic", "Clean poster art with title below"),
    LUMEN_GLASS("Lumen Glass", "Frosted lower glass band with title inside"),
    EDGE_SLEEK("Edge Sleek", "Borderless cinema frame with corner score badge"),
    KIZAKU_TALL("Kizaku Tall", "Tall editorial poster with accent rim"),
    CURATOR_MINIMAL("Curator Minimal", "Pure artwork frame without badges")
}

@Serializable
enum class AtelierPosterAspectRatio(val displayLabel: String, val ratio: Float) {
    PORTRAIT_2_3("2:3", 2f / 3f),
    CLASSIC_3_4("3:4", 3f / 4f),
    SQUARE_1_1("1:1", 1f),
    TALL_9_16("9:16", 9f / 16f)
}

@Serializable
data class PosterShowcaseConfig(
    val cardPreset: AtelierCardPreset = AtelierCardPreset.GALLERY_CLASSIC,
    val cardScalePercent: Int = 100,
    val landscapeCards: Boolean = false,
    val aspectRatio: AtelierPosterAspectRatio = AtelierPosterAspectRatio.PORTRAIT_2_3,
    val titleMaxLines: Int = 2,
    val showRatingBadge: Boolean = true,
    val showProviderBadge: Boolean = false,
    val highlightedPosterCarousel: Boolean = false,
    val showPosterTitles: Boolean = true,
    val hikariPosterGlow: Boolean = false
)

// ==================== 4. DETAIL STAGE DESIGNER ====================

@Serializable
enum class AtelierDetailBlurStyle(val displayLabel: String) {
    GAUSSIAN("Soft Gaussian"),
    PRISM_AURORA("Prism Aurora")
}

@Serializable
enum class AtelierDetailBlurPipeline(val displayLabel: String) {
    GPU_RENDER("GPU Render"),
    COMPAT_BLEND("Compat Blend")
}

@Serializable
enum class AtelierDetailBlurScope(val displayLabel: String) {
    HEADER_ONLY("Header Band"),
    FULL_SCREEN("Full Canvas"),
    GRADIENT("Vignette Fade")
}

@Serializable
enum class AtelierDetailBackdropSource(val displayLabel: String) {
    COVER("Banner Art"),
    POSTER("Poster Art")
}

@Serializable
enum class AtelierDetailBlurTint(val displayLabel: String) {
    NATURAL("Natural Glass"),
    TINTED("Accent Glaze")
}

@Serializable
enum class DetailStudioElementId(val displayLabel: String) {
    SCORE_BADGE("Rating Badge"),
    TRAILER_BUTTON("Trailer Action"),
    TITLE_SYNOPSIS("Title & Synopsis"),
    PLAY_BUTTON("Primary Play CTA"),
    WATCHLIST_BUTTON("Watchlist Action"),
    DOWNLOAD_BUTTON("Download Action"),
    SPECS_GRID("Metadata Strip"),
    UTILITY_BAR("Quick Utility Bar"),
    EPISODES_SECTION("Episode Strip")
}

@Serializable
data class DetailStudioPlacement(
    val id: DetailStudioElementId,
    val xFraction: Float,
    val yFraction: Float,
    val widthFraction: Float,
    val scale: Float = 1f,
    val visible: Boolean = true
)

fun defaultDetailStudioPlacements(): Map<String, DetailStudioPlacement> = linkedMapOf(
    DetailStudioElementId.SCORE_BADGE.name to DetailStudioPlacement(DetailStudioElementId.SCORE_BADGE, 0.04f, 0.04f, 0.28f),
    DetailStudioElementId.TRAILER_BUTTON.name to DetailStudioPlacement(DetailStudioElementId.TRAILER_BUTTON, 0.64f, 0.04f, 0.32f),
    DetailStudioElementId.TITLE_SYNOPSIS.name to DetailStudioPlacement(DetailStudioElementId.TITLE_SYNOPSIS, 0.04f, 0.17f, 0.92f),
    DetailStudioElementId.PLAY_BUTTON.name to DetailStudioPlacement(DetailStudioElementId.PLAY_BUTTON, 0.04f, 0.43f, 0.56f),
    DetailStudioElementId.WATCHLIST_BUTTON.name to DetailStudioPlacement(DetailStudioElementId.WATCHLIST_BUTTON, 0.63f, 0.43f, 0.16f),
    DetailStudioElementId.DOWNLOAD_BUTTON.name to DetailStudioPlacement(DetailStudioElementId.DOWNLOAD_BUTTON, 0.81f, 0.43f, 0.15f),
    DetailStudioElementId.SPECS_GRID.name to DetailStudioPlacement(DetailStudioElementId.SPECS_GRID, 0.04f, 0.57f, 0.92f),
    DetailStudioElementId.UTILITY_BAR.name to DetailStudioPlacement(DetailStudioElementId.UTILITY_BAR, 0.04f, 0.71f, 0.92f),
    DetailStudioElementId.EPISODES_SECTION.name to DetailStudioPlacement(DetailStudioElementId.EPISODES_SECTION, 0.04f, 0.84f, 0.92f)
)

@Serializable
data class TitleStageConfig(
    val customStageActive: Boolean = false,
    val blurStyle: AtelierDetailBlurStyle = AtelierDetailBlurStyle.GAUSSIAN,
    val blurPipeline: AtelierDetailBlurPipeline = AtelierDetailBlurPipeline.GPU_RENDER,
    val blurScope: AtelierDetailBlurScope = AtelierDetailBlurScope.GRADIENT,
    val backdropSource: AtelierDetailBackdropSource = AtelierDetailBackdropSource.COVER,
    val blurTint: AtelierDetailBlurTint = AtelierDetailBlurTint.NATURAL,
    val usePosterColor: Boolean = false,
    val oledDetails: Boolean = false,
    val blurAmountPx: Int = 18,
    val backdropBrightnessPercent: Int = 78,
    val actionIconSizeDp: Int = 22,
    val actionIconShape: AtelierIconShape = AtelierIconShape.CIRCLE,
    val tabOrder: List<String> = listOf("EPISODES", "OVERVIEW", "COMMENTS"),
    val detailSectionOrder: List<String> = listOf("METADATA", "PRIMARY_CTAS", "UTILITY_BAR", "SYNOPSIS", "TABS"),
    val hiddenDetailSections: Set<String> = emptySet(),
    val placements: Map<String, DetailStudioPlacement> = defaultDetailStudioPlacements()
)

// ==================== 5. PLAYBACK HUD STUDIO ====================

@Serializable
enum class AtelierPlayerHudPreset(val displayLabel: String, val caption: String) {
    KIZAKU_AIR("Kizaku Air", "Translucent floating glass capsules"),
    THEATER_PRO("Theater Pro", "Wide cinema dock with prominent timeline"),
    COMPACT_TOUCH("Compact Touch", "Condensed edge controls for one-hand reach"),
    MINIMAL_LINE("Minimal Line", "Ultra-clean frameless playback HUD"),
    CUSTOM_JSON("Custom JSON Theme", "Apply imported community JSON palette")
}

@Serializable
enum class AtelierSwipeIndicatorStyle(val displayLabel: String) {
    GLASS_PILL("Glass Pill"),
    ARC_GAUGE("Arc Gauge"),
    MINIMAL_BAR("Minimal Bar")
}

@Serializable
enum class AtelierSeekTrackStyle(val displayLabel: String) {
    GLOW_WAVE("Glow Wave"),
    CAPSULE_BAR("Capsule Bar"),
    SLIM_NEEDLE("Slim Needle"),
    SEGMENTED_CHAPTER("Chapter Ticks")
}

@Serializable
enum class AtelierHudZone(val displayLabel: String) {
    TOP_BAR("Top Bar"),
    BOTTOM_LEFT("Bottom Left"),
    BOTTOM_RIGHT("Bottom Right"),
    HIDDEN("Hidden")
}

@Serializable
data class AtelierCustomPlayerTheme(
    val id: String,
    val name: String,
    val accentHex: String = "#5AB8FF",
    val surfaceHex: String = "#141821",
    val rawJson: String = ""
)

fun defaultHudButtonZones(): Map<String, AtelierHudZone> = linkedMapOf(
    "PORTRAIT" to AtelierHudZone.TOP_BAR,
    "LOCK" to AtelierHudZone.TOP_BAR,
    "EPISODES" to AtelierHudZone.BOTTOM_LEFT,
    "AUDIO_CC" to AtelierHudZone.BOTTOM_LEFT,
    "AI_DUB" to AtelierHudZone.BOTTOM_LEFT,
    "SERVER" to AtelierHudZone.BOTTOM_LEFT,
    "SPEED" to AtelierHudZone.BOTTOM_RIGHT,
    "ASPECT" to AtelierHudZone.BOTTOM_RIGHT,
    "PIP" to AtelierHudZone.BOTTOM_RIGHT
)

@Serializable
data class CinemaDeckConfig(
    val hudPreset: AtelierPlayerHudPreset = AtelierPlayerHudPreset.KIZAKU_AIR,
    val customThemeName: String = "",
    val customThemeJson: String = "",
    val customAccentHex: String = "#5AB8FF",
    val savedJsonThemes: List<AtelierCustomPlayerTheme> = emptyList(),
    val swipeIndicatorStyle: AtelierSwipeIndicatorStyle = AtelierSwipeIndicatorStyle.GLASS_PILL,
    val seekTrackStyle: AtelierSeekTrackStyle = AtelierSeekTrackStyle.CAPSULE_BAR,
    val overrideThemeTrack: Boolean = false,
    val animateHudOverlay: Boolean = true,
    val brightnessZonePercent: Int = 35,
    val centerTapZonePercent: Int = 30,
    val volumeZonePercent: Int = 35,
    val verticalEdgeSwipe: Boolean = true,
    val holdBoostEnabled: Boolean = true,
    val holdBoostSpeed: Float = 2.0f,
    val horizontalSeekSwipe: Boolean = true,
    val doubleTapJumpSeconds: Int = 10,
    val burstJumpSeconds: Int = 85,
    val timelineSeekPreview: Boolean = true,
    val smartChapterSkip: Boolean = true,
    val autoSkipOpening: Boolean = false,
    val autoSkipEnding: Boolean = false,
    val autoSkipRecap: Boolean = false,
    val skipOncePerEpisode: Boolean = true,
    val highlightFillerEpisodes: Boolean = true,
    val completionThresholdPercent: Int = 85,
    val hudButtonZones: Map<String, AtelierHudZone> = defaultHudButtonZones()
)

// ==================== 6. TRANSFER EXTRAS, CIRCLE & SNAPSHOT SYNC ====================

@Serializable
data class DownloadExtrasConfig(
    val wifiOnly: Boolean = false,
    val preferredQuality: String = "Auto",
    val autoRetryInterrupted: Boolean = true
)

@Serializable
data class GuildProfileConfig(
    val equippedDecorationId: String? = "sky_crescent",
    val equippedNameplateId: String? = "azure_horizon",
    val equippedBannerId: String? = "sky_observatory",
    val customBannerUrl: String = "",
    val equippedEffectId: String? = "sky_glint",
    val userRole: String = "curator",
    val equippedBadgeIds: List<String> = listOf("pioneer", "archivist"),
    val showAvatarFrames: Boolean = true,
    val showNameplates: Boolean = true,
    val showProfileEffects: Boolean = true,
    val showCustomBanners: Boolean = true,
    val showUserBadges: Boolean = true,
    val showTrackerBadges: Boolean = true,
    val linkedAnilistHandle: String = "",
    val linkedMalHandle: String = "",
    val linkedSimklHandle: String = "",
    val linkedTraktHandle: String = "",
    val points: Int = 2450,
    val purchasedBadgeIds: Set<String> = emptySet(),
    val followedMemberIds: Set<String> = emptySet()
)

@Serializable
enum class CircleMediaCategory(val displayLabel: String) {
    ANIME("Anime"),
    MANGA("Manga"),
    SHOWS("Shows"),
    MOVIES("Movies")
}

@Serializable
data class CircleCuratorNote(
    val authorHandle: String,
    val authorRole: String = "curator",
    val authorBadgeIds: List<String> = listOf("curator"),
    val linkedAnilist: String = "",
    val linkedMal: String = "",
    val linkedSimkl: String = "",
    val reason: String,
    val isMine: Boolean = false
)

@Serializable
data class CircleRecommendationRecord(
    val id: String,
    val title: String,
    val category: CircleMediaCategory = CircleMediaCategory.ANIME,
    val posterUrl: String = "",
    val mediaUrl: String = "",
    val providerId: String = "",
    val providerName: String = "Community",
    val rating: Double = 8.8,
    val year: Int = 2024,
    val isMature: Boolean = false,
    val baseVotes: Int = 18,
    val tags: List<String> = emptyList(),
    val curatorNotes: List<CircleCuratorNote> = emptyList(),
    val createdByMe: Boolean = false,
    val isRemoteLive: Boolean = false
)

// Ships empty: the list only holds recommendations the person adds themselves.
fun defaultCircleRecommendations(): List<CircleRecommendationRecord> = emptyList()

// Sample entries that older builds saved to the device; removed when the config is loaded.
private val LEGACY_SAMPLE_PICK_IDS = setOf(
    "pick_frieren",
    "pick_apothecary",
    "pick_vagabond",
    "pick_severance",
    "pick_lookback"
)

@Serializable
data class CircleCommunityConfig(
    val showCirclePicks: Boolean = true,
    val hideNsfwPicks: Boolean = true,
    val filterByLibraryStatus: Boolean = true,
    val hideCompleted: Boolean = true,
    val hideWatching: Boolean = true,
    val hideDropped: Boolean = true,
    val hidePlanning: Boolean = false,
    val hidePaused: Boolean = false,
    val hideRewatching: Boolean = false,
    val gridLayout: Boolean = true,
    val notifyOnReply: Boolean = true,
    val notifyOnMention: Boolean = true,
    val notifyOnAnnouncement: Boolean = true,
    val notifyOnNewDiscussion: Boolean = false,
    val notifyOnVote: Boolean = true,
    val notifyOnRemovedPost: Boolean = true,
    val notifyOnStewardAction: Boolean = true,
    val recommendations: List<CircleRecommendationRecord> = defaultCircleRecommendations(),
    val userVotes: Map<String, Int> = emptyMap(),
    val commentVotes: Map<String, Int> = emptyMap()
)

@Serializable
data class ArchiveSyncConfig(
    val includeLibrary: Boolean = true,
    val includeSettings: Boolean = true,
    val includeExtensions: Boolean = true,
    val includeHistory: Boolean = true,
    val includeDetailStudio: Boolean = true,
    val lastBackupTimestampLabel: String = "",
    val lastBackupFileName: String = "",
    val githubUserLogin: String = "",
    val githubGistId: String = "",
    val lastGistSyncLabel: String = ""
)

@Serializable
data class KestrelAtelierConfig(
    val chroma: ChromaBackdropConfig = ChromaBackdropConfig(),
    val canvasDock: CanvasDockConfig = CanvasDockConfig(),
    val posterShowcase: PosterShowcaseConfig = PosterShowcaseConfig(),
    val titleStage: TitleStageConfig = TitleStageConfig(),
    val cinemaDeck: CinemaDeckConfig = CinemaDeckConfig(),
    val downloadExtras: DownloadExtrasConfig = DownloadExtrasConfig(),
    val guildProfile: GuildProfileConfig = GuildProfileConfig(),
    val circleCommunity: CircleCommunityConfig = CircleCommunityConfig(),
    val archiveSync: ArchiveSyncConfig = ArchiveSyncConfig()
)

/**
 * Unified persistent store backing Kizaku Craft & Engine settings with instant StateFlow updates
 * across Home, Details, Profile, Player, Downloads, Network, Circle Badges, and Navigation Dock.
 */
object KestrelAtelierStore {
    private const val PREFS_NAME = "kestrel_atelier_craft_prefs"
    private const val KEY_CONFIG_JSON = "atelier_config_json_v2"
    private const val KEY_GIST_TOKEN = "atelier_gist_pat_secret"

    val json: Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = false
        isLenient = true
    }

    @Volatile
    private var prefs: SharedPreferences? = null

    private val _state = MutableStateFlow(KestrelAtelierConfig())
    val state: StateFlow<KestrelAtelierConfig> = _state.asStateFlow()

    val current: KestrelAtelierConfig
        get() = _state.value

    fun initialize(context: Context) {
        if (prefs != null) return
        synchronized(this) {
            if (prefs != null) return
            val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs = sp
            val raw = sp.getString(KEY_CONFIG_JSON, null)
            if (!raw.isNullOrBlank()) {
                runCatching { json.decodeFromString<KestrelAtelierConfig>(raw) }
                    .getOrNull()
                    ?.let { loaded ->
                        _state.value = sanitizeConfig(loaded)
                    }
            }
            TmdbUserKeyStore.initialize(context)
            MusicEqualizerPrefsStore.initialize(context)
            ContentCatalogPrefsStore.initialize(context)
            SubtitlePrefsStore.initialize(context)
        }
    }

    private fun sanitizeConfig(cfg: KestrelAtelierConfig): KestrelAtelierConfig {
        val allTabs = AtelierNavTabId.entries.toSet()
        val vis = cfg.canvasDock.visibleTabs.distinct().filter { it in allTabs }.ifEmpty { defaultAtelierVisibleTabs() }
        val hid = (cfg.canvasDock.hiddenTabs.distinct().filter { it in allTabs && it !in vis } +
            allTabs.filter { it !in vis && it !in cfg.canvasDock.hiddenTabs })
        val mergedPlacements = defaultDetailStudioPlacements().toMutableMap().apply {
            putAll(cfg.titleStage.placements)
        }
        val mergedZones = defaultHudButtonZones().toMutableMap().apply {
            putAll(cfg.cinemaDeck.hudButtonZones)
        }
        val validTabs = cfg.titleStage.tabOrder
            .filter { it in setOf("EPISODES", "OVERVIEW", "COMMENTS") }
            .distinct()
            .let { existing ->
                val missing = listOf("EPISODES", "OVERVIEW", "COMMENTS").filterNot { it in existing }
                existing + missing
            }
        val allSections = listOf("METADATA", "PRIMARY_CTAS", "UTILITY_BAR", "SYNOPSIS", "TABS")
        val validSectionOrder = cfg.titleStage.detailSectionOrder
            .filter { it in allSections }
            .distinct()
            .let { existing ->
                val missing = allSections.filterNot { it in existing }
                existing + missing
            }
        val validHiddenSections = cfg.titleStage.hiddenDetailSections.filter { it in allSections }.toSet()
        val cleanBadges = cfg.guildProfile.equippedBadgeIds.distinct().take(3)
        val picks = cfg.circleCommunity.recommendations.mapNotNull { rec ->
            if (rec.id !in LEGACY_SAMPLE_PICK_IDS) {
                rec
            } else {
                // Keep a sample title only if the person added their own note to it
                val ownNotes = rec.curatorNotes.filter { it.isMine }
                if (ownNotes.isEmpty()) null else rec.copy(curatorNotes = ownNotes, baseVotes = 1)
            }
        }
        return cfg.copy(
            canvasDock = cfg.canvasDock.copy(visibleTabs = vis, hiddenTabs = hid),
            titleStage = cfg.titleStage.copy(
                placements = mergedPlacements,
                tabOrder = validTabs,
                detailSectionOrder = validSectionOrder,
                hiddenDetailSections = validHiddenSections
            ),
            cinemaDeck = cfg.cinemaDeck.copy(hudButtonZones = mergedZones),
            guildProfile = cfg.guildProfile.copy(equippedBadgeIds = cleanBadges),
            circleCommunity = cfg.circleCommunity.copy(recommendations = picks)
        )
    }

    fun update(transform: (KestrelAtelierConfig) -> KestrelAtelierConfig) {
        val next = sanitizeConfig(transform(_state.value))
        _state.value = next
        persist(next)
    }

    fun updateChroma(transform: (ChromaBackdropConfig) -> ChromaBackdropConfig) =
        update { it.copy(chroma = transform(it.chroma)) }

    fun updateCanvasDock(transform: (CanvasDockConfig) -> CanvasDockConfig) =
        update { it.copy(canvasDock = transform(it.canvasDock)) }

    fun updatePosterShowcase(transform: (PosterShowcaseConfig) -> PosterShowcaseConfig) =
        update { it.copy(posterShowcase = transform(it.posterShowcase)) }

    fun updateTitleStage(transform: (TitleStageConfig) -> TitleStageConfig) =
        update { it.copy(titleStage = transform(it.titleStage)) }

    fun updateCinemaDeck(transform: (CinemaDeckConfig) -> CinemaDeckConfig) =
        update { it.copy(cinemaDeck = transform(it.cinemaDeck)) }

    fun updateDownloadExtras(transform: (DownloadExtrasConfig) -> DownloadExtrasConfig) =
        update { it.copy(downloadExtras = transform(it.downloadExtras)) }

    fun updateGuildProfile(transform: (GuildProfileConfig) -> GuildProfileConfig) =
        update { it.copy(guildProfile = transform(it.guildProfile)) }

    fun updateCircleCommunity(transform: (CircleCommunityConfig) -> CircleCommunityConfig) =
        update { it.copy(circleCommunity = transform(it.circleCommunity)) }

    fun purchaseBadge(badgeId: String, cost: Int): Boolean {
        val currentProfile = _state.value.guildProfile
        if (badgeId in currentProfile.purchasedBadgeIds) return true
        if (currentProfile.points < cost) return false
        updateGuildProfile { profile ->
            if (badgeId in profile.purchasedBadgeIds || profile.points < cost) {
                profile
            } else {
                val updatedEquipped = if (profile.equippedBadgeIds.size < 3 && badgeId !in profile.equippedBadgeIds) {
                    profile.equippedBadgeIds + badgeId
                } else {
                    profile.equippedBadgeIds
                }
                profile.copy(
                    points = (profile.points - cost).coerceAtLeast(0),
                    purchasedBadgeIds = profile.purchasedBadgeIds + badgeId,
                    equippedBadgeIds = updatedEquipped
                )
            }
        }
        return true
    }

    fun toggleEquippedBadge(badgeId: String) {
        updateGuildProfile { profile ->
            val currentList = profile.equippedBadgeIds
            val next = if (badgeId in currentList) {
                currentList - badgeId
            } else if (currentList.size < 3) {
                currentList + badgeId
            } else {
                currentList.drop(1) + badgeId
            }
            profile.copy(equippedBadgeIds = next)
        }
    }

    fun castCircleVote(pickId: String, direction: Int) {
        val clamped = when {
            direction > 0 -> 1
            direction < 0 -> -1
            else -> 0
        }
        updateCircleCommunity { community ->
            val currentVote = community.userVotes[pickId] ?: 0
            val nextMap = community.userVotes.toMutableMap()
            if (currentVote == clamped || clamped == 0) {
                nextMap.remove(pickId)
            } else {
                nextMap[pickId] = clamped
            }
            community.copy(userVotes = nextMap)
        }
    }

    fun castCommentVote(commentId: String, direction: Int) {
        val clamped = when {
            direction > 0 -> 1
            direction < 0 -> -1
            else -> 0
        }
        updateCircleCommunity { community ->
            val currentVote = community.commentVotes[commentId] ?: 0
            val nextMap = community.commentVotes.toMutableMap()
            if (currentVote == clamped || clamped == 0) {
                nextMap.remove(commentId)
            } else {
                nextMap[commentId] = clamped
            }
            community.copy(commentVotes = nextMap)
        }
    }

    fun submitCircleRecommendation(
        title: String,
        category: CircleMediaCategory,
        reason: String,
        authorHandle: String,
        posterUrl: String = "",
        mediaUrl: String = "",
        providerId: String = "",
        providerName: String = "Circle Curated",
        rating: Double = 8.5,
        year: Int = 2025,
        isMature: Boolean = false,
        tags: List<String> = emptyList()
    ) {
        val cleanTitle = title.trim()
        val cleanReason = reason.trim()
        if (cleanTitle.isBlank() || cleanReason.isBlank()) return
        val cleanTags = tags.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(5)
        val guild = _state.value.guildProfile
        val myNote = CircleCuratorNote(
            authorHandle = authorHandle.ifBlank { "Kestrel Pilot" },
            authorRole = guild.userRole,
            authorBadgeIds = guild.equippedBadgeIds,
            linkedAnilist = guild.linkedAnilistHandle,
            linkedMal = guild.linkedMalHandle,
            reason = cleanReason,
            isMine = true
        )
        update { cfg ->
            val existingIdx = cfg.circleCommunity.recommendations.indexOfFirst {
                it.title.equals(cleanTitle, ignoreCase = true) && it.category == category
            }
            val nextPicks = cfg.circleCommunity.recommendations.toMutableList()
            if (existingIdx >= 0) {
                val existing = nextPicks[existingIdx]
                val filteredNotes = existing.curatorNotes.filterNot { it.isMine }
                nextPicks[existingIdx] = existing.copy(
                    posterUrl = posterUrl.ifBlank { existing.posterUrl },
                    mediaUrl = mediaUrl.ifBlank { existing.mediaUrl },
                    providerId = providerId.ifBlank { existing.providerId },
                    providerName = providerName.ifBlank { existing.providerName },
                    isMature = isMature,
                    tags = (existing.tags + cleanTags).distinct().take(5),
                    curatorNotes = listOf(myNote) + filteredNotes
                )
            } else {
                val newId = "pick_user_${System.currentTimeMillis()}"
                nextPicks.add(
                    0,
                    CircleRecommendationRecord(
                        id = newId,
                        title = cleanTitle,
                        category = category,
                        posterUrl = posterUrl,
                        mediaUrl = mediaUrl,
                        providerId = providerId,
                        providerName = providerName.ifBlank { "Community" },
                        rating = rating,
                        year = year,
                        isMature = isMature,
                        baseVotes = 1,
                        tags = cleanTags,
                        curatorNotes = listOf(myNote),
                        createdByMe = true
                    )
                )
            }
            cfg.copy(
                guildProfile = cfg.guildProfile.copy(points = cfg.guildProfile.points + 25),
                circleCommunity = cfg.circleCommunity.copy(recommendations = nextPicks)
            )
        }
    }

    fun mergeRemoteCircleRecommendations(remotePicks: List<CircleRecommendationRecord>) {
        if (remotePicks.isEmpty()) return
        val remoteIds = remotePicks.map { it.id }.toSet()
        updateCircleCommunity { community ->
            // Keep user's own local picks or local picks with user's own notes, plus fresh live remote picks
            val localKept = community.recommendations.filter { existing ->
                existing.id !in remoteIds && (existing.createdByMe || existing.curatorNotes.any { it.isMine })
            }
            val merged = (localKept + remotePicks.map { it.copy(isRemoteLive = true) })
                .distinctBy { "${it.id}|${it.title.lowercase()}|${it.category.name}" }
            community.copy(recommendations = merged)
        }
    }

    fun deleteCircleRecommendation(pickId: String) {
        updateCircleCommunity { community ->
            val updated = community.recommendations.mapNotNull { rec ->
                if (rec.id != pickId) {
                    rec
                } else if (rec.createdByMe) {
                    null
                } else {
                    val remaining = rec.curatorNotes.filterNot { it.isMine }
                    if (remaining.isEmpty()) null else rec.copy(curatorNotes = remaining)
                }
            }
            community.copy(
                recommendations = updated.ifEmpty { defaultCircleRecommendations() },
                userVotes = community.userVotes - pickId
            )
        }
    }

    fun updateArchiveSync(transform: (ArchiveSyncConfig) -> ArchiveSyncConfig) =
        update { it.copy(archiveSync = transform(it.archiveSync)) }

    fun exportConfigJson(): String = json.encodeToString(_state.value)

    fun importConfigJson(raw: String): Result<Unit> = runCatching {
        val decoded = json.decodeFromString<KestrelAtelierConfig>(raw)
        val clean = sanitizeConfig(decoded)
        _state.value = clean
        persist(clean)
    }

    fun saveGithubGistToken(token: String) {
        prefs?.edit()?.putString(KEY_GIST_TOKEN, token.trim())?.apply()
    }

    fun readGithubGistToken(): String = prefs?.getString(KEY_GIST_TOKEN, "").orEmpty()

    fun clearGithubGistToken() {
        prefs?.edit()?.remove(KEY_GIST_TOKEN)?.apply()
        updateArchiveSync { it.copy(githubUserLogin = "", githubGistId = "", lastGistSyncLabel = "") }
    }

    private fun persist(cfg: KestrelAtelierConfig) {
        val encoded = runCatching { json.encodeToString(cfg) }.getOrNull() ?: return
        prefs?.edit()?.putString(KEY_CONFIG_JSON, encoded)?.apply()
    }
}
