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

// ============================================================================
// 1. TELEMETRY & DISPLAY DECK
// ============================================================================

@Serializable
data class TelemetryDeckConfig(
    val liveFrameCounterEnabled: Boolean = false,
    /** 0 = Adaptive Auto (highest smooth mode); > 0 = explicit Display.Mode.modeId */
    val panelCadenceModeId: Int = 0,
    val preferredCadenceHz: Float = 0f
)

// ============================================================================
// 2. NETSHIELD & TUNNEL PROXY DECK
// ============================================================================

@Serializable
enum class BrowserAgentProfile(val label: String, val uaString: String?) {
    DEFAULT_WEBVIEW("Native WebView", null),
    DESKTOP_CHROME(
        "Chrome Desktop",
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/133.0.0.0 Safari/537.36"
    ),
    FIREFOX_ESR(
        "Firefox Desktop",
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:134.0) Gecko/20100101 Firefox/134.0"
    ),
    SAFARI_MAC(
        "Safari macOS",
        "Mozilla/5.0 (Macintosh; Intel Mac OS X 14_7) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.1 Safari/605.1.15"
    ),
    CUSTOM("Custom Agent", null)
}

@Serializable
enum class DohUpstreamProvider(val label: String, val endpointUrl: String) {
    CLOUDFLARE("Cloudflare 1.1.1.1", "https://cloudflare-dns.com/dns-query"),
    GOOGLE("Google DNS", "https://dns.google/resolve"),
    QUAD9("Quad9 Secure", "https://dns.quad9.net:5053/dns-query"),
    ADGUARD("AdGuard Shield", "https://dns.adguard-dns.com/resolve"),
    NEXTDNS("NextDNS Edge", "https://dns.nextdns.io/dns-query"),
    CUSTOM("Custom DoH Server", "")
}

@Serializable
enum class TunnelProtocol(val label: String) {
    HTTP("HTTP"),
    SOCKS5("SOCKS5")
}

@Serializable
data class NetShieldConfig(
    val agentProfile: BrowserAgentProfile = BrowserAgentProfile.DEFAULT_WEBVIEW,
    val customAgentString: String = "",
    val strictTlsGuard: Boolean = true,
    val encryptedDnsEnabled: Boolean = false,
    val dnsUpstream: DohUpstreamProvider = DohUpstreamProvider.CLOUDFLARE,
    val customDohEndpoint: String = "",
    val tunnelEnabled: Boolean = false,
    val tunnelProtocol: TunnelProtocol = TunnelProtocol.HTTP,
    val tunnelHost: String = "",
    val tunnelPort: Int = 8080,
    val tunnelUsername: String = "",
    val tunnelPassword: String = ""
) {
    fun resolveOverrideUserAgent(): String? = when (agentProfile) {
        BrowserAgentProfile.DEFAULT_WEBVIEW -> null
        BrowserAgentProfile.CUSTOM -> customAgentString.trim().takeIf { it.isNotBlank() }
        else -> agentProfile.uaString
    }

    fun resolveDohEndpoint(): String {
        return if (dnsUpstream == DohUpstreamProvider.CUSTOM) {
            customDohEndpoint.trim().ifBlank { DohUpstreamProvider.CLOUDFLARE.endpointUrl }
        } else {
            dnsUpstream.endpointUrl
        }
    }

    fun isTunnelActive(): Boolean =
        tunnelEnabled && tunnelHost.trim().isNotBlank() && tunnelPort in 1..65535
}

// ============================================================================
// 3. TRANSFER VAULT ENGINE DECK
// ============================================================================

@Serializable
data class TransferVaultConfig(
    /** Empty = app internal KestrelDownloads folder; otherwise absolute directory path or SAF tree URI */
    val vaultDirectoryUri: String = "",
    val vaultDisplayLabel: String = "Default (Internal Vault)",
    val parallelQueueCap: Int = 2,
    val hlsStreamLanes: Int = 8,
    val fileSplitStreams: Int = 6,
    val richCompletionAlerts: Boolean = true
)

// ============================================================================
// 4. CHROMA SURFACE & EMBLEM STAGE DECK
// ============================================================================

@Serializable
enum class LuminanceMode(val label: String) {
    DAYLIGHT("Daylight"),
    OBSIDIAN("Obsidian"),
    FOLLOW_SYSTEM("Follow System")
}

@Serializable
enum class ChromaHarmonyStyle(val label: String, val subtitle: String) {
    TONAL("Tonal Balance", "Balanced accent saturation and clean card contrast"),
    EXPRESSIVE("Expressive Surge", "Bolder highlights with warm chromatic elevation"),
    VIVID("Vivid Pulse", "High-energy neon accents across buttons and chips"),
    MONOCHROME("Monochrome Studio", "Crisp editorial grayscale with pure white focus"),
    MUTED("Muted Velvet", "Low-glare desaturated tones for late-night viewing")
}

@Serializable
enum class GrainDensity(val label: String, val alpha: Float, val particleCount: Int) {
    SUBTLE("Subtle", 0.032f, 420),
    BALANCED("Balanced", 0.062f, 780),
    CINEMATIC("Cinematic", 0.105f, 1280)
}

@Serializable
enum class EmblemMotionStyle(val label: String, val tagline: String) {
    RISING_TIDE("Rising Tide", "Liquid bottom-up mask reveal"),
    DRIFT_VAPOR("Drift Vapor", "Atmospheric mist bloom and settle"),
    SILK_DISSOLVE("Silk Dissolve", "Smooth luminous opacity fade"),
    PULSE_BLOOM("Pulse Bloom", "Elastic spring expansion from center"),
    CIPHER_CASCADE("Cipher Cascade", "Digital rain streams resolving the emblem"),
    PRISM_FRACTURE("Prism Fracture", "Converging geometric shards snap into place"),
    HOLO_SCANLINE("Holo Scanline", "Projected scan-beam flicker and chromatic lock"),
    ORBITAL_SWIRL("Orbital Swirl", "Rotational vortex pulling emblem into focus")
}

@Serializable
data class ChromaSurfaceConfig(
    val luminanceMode: LuminanceMode = LuminanceMode.OBSIDIAN,
    val overrideGlobalTheme: Boolean = false,
    val baselinePaletteEnabled: Boolean = true,
    val wallpaperDynamicTint: Boolean = false,
    val bespokeHueEnabled: Boolean = false,
    val bespokeAccentHex: String = "#A855F7",
    val ambientHaloEnabled: Boolean = false,
    val chromaHarmony: ChromaHarmonyStyle = ChromaHarmonyStyle.TONAL,
    val analogGrainEnabled: Boolean = false,
    val grainDensity: GrainDensity = GrainDensity.SUBTLE,
    val truePitchBlackOled: Boolean = false,
    val translucentGlassCanvas: Boolean = false,
    val backdropImageUri: String = "",
    val preserveNativeColors: Boolean = true,
    val emblemMotionStyle: EmblemMotionStyle = EmblemMotionStyle.RISING_TIDE,
    val customEmblemUri: String = ""
)

// ============================================================================
// 5. INTERFACE CRAFT STUDIO DECK
// ============================================================================

@Serializable
enum class ResumeShelfStyle(val label: String, val subtitle: String) {
    SLEEK_BANNER("Sleek Banner", "Wide glass backdrop with progress rail"),
    COMPACT_STRIP("Compact Strip", "Dense landscape tiles with crisp episode badges"),
    CINEMA_CARD("Cinema Card", "Elevated poster spotlight with play pill")
}

@Serializable
enum class SpotlightBannerStyle(val label: String, val subtitle: String) {
    CLASSIC("Classic Framed", "Rounded banner with balanced margins"),
    EDITORIAL("Editorial Split", "Magazine typography with subtle backdrop vignette"),
    FULL_BLEED("Full-Bleed Cinema", "Edge-to-edge hero art fading seamlessly into canvas")
}

@Serializable
enum class DockChromeStyle(val label: String, val subtitle: String) {
    CLASSIC_RAIL("Classic Rail", "Anchored full-width bottom bar"),
    FLOATING_CAPSULE("Floating Capsule", "Detached frosted pill hovering above content")
}

@Serializable
enum class PreferenceRowStyle(val label: String, val subtitle: String) {
    CLASSIC_ROWS("Classic List", "Clean flat rows with subtle hairline dividers"),
    EXPRESSIVE_CARDS("Expressive Capsules", "Individually sculpted rounded glass cards")
}

@Serializable
enum class LeadingGlyphFrame(val label: String) {
    NONE("No Frame"),
    CIRCLE("Circle"),
    ROUNDED("Rounded"),
    SQUIRCLE("Squircle"),
    DIAMOND("Diamond")
}

@Serializable
enum class PosterCardPreset(
    val label: String,
    val defaultScale: Float,
    val widescreen: Boolean,
    val ratio: CardFrameRatio,
    val titleLines: Int
) {
    KESTREL_CLEAN("Kestrel Clean", 1.0f, false, CardFrameRatio.POSTER_2_3, 2),
    CINEMA_FRAME("Cinema Frame", 1.08f, true, CardFrameRatio.CLASSIC_3_4, 1),
    NEON_EDGE("Neon Edge", 1.0f, false, CardFrameRatio.POSTER_2_3, 2),
    COMPACT_RAIL("Compact Rail", 0.86f, false, CardFrameRatio.CLASSIC_3_4, 1),
    EDITORIAL_PRINT("Editorial Print", 1.12f, false, CardFrameRatio.TALL_9_16, 3)
}

@Serializable
enum class CardFrameRatio(val label: String, val ratioValue: Float) {
    POSTER_2_3("2:3", 2f / 3f),
    CLASSIC_3_4("3:4", 3f / 4f),
    SQUARE_1_1("1:1", 1f),
    TALL_9_16("9:16", 9f / 16f)
}

@Serializable
enum class DetailFrostEngine(val label: String) {
    GAUSSIAN("Gaussian Optical"),
    FLUID_MESH("Fluid Mesh")
}

@Serializable
enum class DetailRenderPipeline(val label: String) {
    LIVE_FROST("Live GPU Frost"),
    BAKED_FROST("Pre-Baked Cache")
}

@Serializable
enum class DetailFrostCoverage(val label: String) {
    HEADER_ONLY("Header Only"),
    FULL_CANVAS("Full Canvas"),
    GRADIENT_FADE("Gradient Fade")
}

@Serializable
enum class DetailArtSource(val label: String) {
    BACKDROP("Backdrop Banner"),
    POSTER("Vertical Poster")
}

@Serializable
enum class DetailFrostTint(val label: String) {
    NATURAL("Natural Light"),
    TINTED("Accent Tinted")
}

@Serializable
enum class DockArchitecture(val label: String) {
    FLOATING_MODERN("Floating Modern"),
    CLASSIC_BAR("Classic Bar")
}

@Serializable
data class DockTabItemConfig(
    val routeKey: String,
    val label: String,
    val visible: Boolean = true
)

fun defaultDockTabs(): List<DockTabItemConfig> = listOf(
    DockTabItemConfig("home", "Home", true),
    DockTabItemConfig("discover", "Discover", true),
    DockTabItemConfig("manga", "Read", true),
    DockTabItemConfig("music", "Music", true),
    DockTabItemConfig("library", "Vault", true),
    DockTabItemConfig("settings", "Settings", true)
)

@Serializable
data class InterfaceCraftConfig(
    val resumeShelfStyle: ResumeShelfStyle = ResumeShelfStyle.SLEEK_BANNER,
    val spotlightBannerStyle: SpotlightBannerStyle = SpotlightBannerStyle.EDITORIAL,
    val dockChromeStyle: DockChromeStyle = DockChromeStyle.FLOATING_CAPSULE,
    val preferenceRowStyle: PreferenceRowStyle = PreferenceRowStyle.EXPRESSIVE_CARDS,
    val leadingGlyphFrame: LeadingGlyphFrame = LeadingGlyphFrame.ROUNDED,
    val cardPreset: PosterCardPreset = PosterCardPreset.KESTREL_CLEAN,
    val cardScaleFactor: Float = 1.0f,
    val widescreenShowcase: Boolean = false,
    val cardFrameRatio: CardFrameRatio = CardFrameRatio.POSTER_2_3,
    val headlineLineCap: Int = 2,
    val detailFrostEngine: DetailFrostEngine = DetailFrostEngine.GAUSSIAN,
    val detailRenderPipeline: DetailRenderPipeline = DetailRenderPipeline.LIVE_FROST,
    val detailFrostCoverage: DetailFrostCoverage = DetailFrostCoverage.HEADER_ONLY,
    val detailArtSource: DetailArtSource = DetailArtSource.BACKDROP,
    val detailFrostTint: DetailFrostTint = DetailFrostTint.NATURAL,
    val detailAdaptivePosterHue: Boolean = true,
    val detailPitchBlack: Boolean = false,
    val detailFrostRadiusPx: Float = 18f,
    val detailBackdropExposure: Float = 0.78f,
    val dockArchitecture: DockArchitecture = DockArchitecture.FLOATING_MODERN,
    val dockTabs: List<DockTabItemConfig> = defaultDockTabs(),
    val frostedDockEnabled: Boolean = true,
    val dockEdgeInsetDp: Float = 14f,
    val classicTopHeader: Boolean = false,
    val showHomeResumeShelf: Boolean = true,
    val fluidMotionEnabled: Boolean = true,
    val fullscreenEdgeMode: Boolean = false,
    val haloStrength: Float = 1.0f,
    val cornerScale: Float = 1.0f,
    val frostScale: Float = 1.0f,
    val posterRoundness: Float = 1.0f,
    val cardTransitionMs: Int = 220
)

// ============================================================================
// UNIFIED ROOT CONFIGURATION + PERSISTENT SINGLETON STORE
// ============================================================================

@Serializable
data class KestrelSystemDeckConfig(
    val telemetry: TelemetryDeckConfig = TelemetryDeckConfig(),
    val netShield: NetShieldConfig = NetShieldConfig(),
    val transferVault: TransferVaultConfig = TransferVaultConfig(),
    val chroma: ChromaSurfaceConfig = ChromaSurfaceConfig(),
    val interfaceCraft: InterfaceCraftConfig = InterfaceCraftConfig()
)

object KestrelSystemDeckStore {
    private const val PREFS_NAME = "kestrel_system_deck_v1"
    private const val KEY_JSON = "config_json"

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
        coerceInputValues = true
    }

    @Volatile
    private var prefs: SharedPreferences? = null

    private val _state = MutableStateFlow(KestrelSystemDeckConfig())
    val state: StateFlow<KestrelSystemDeckConfig> = _state.asStateFlow()

    val current: KestrelSystemDeckConfig
        get() = _state.value

    fun initialize(context: Context) {
        if (prefs != null) return
        synchronized(this) {
            if (prefs != null) return
            val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs = sp
            val raw = sp.getString(KEY_JSON, null)
            if (!raw.isNullOrBlank()) {
                val parsed = runCatching { json.decodeFromString<KestrelSystemDeckConfig>(raw) }.getOrNull()
                if (parsed != null) {
                    _state.value = parsed
                }
            }
        }
    }

    fun update(transform: (KestrelSystemDeckConfig) -> KestrelSystemDeckConfig) {
        val next = transform(_state.value)
        _state.value = next
        persist(next)
    }

    fun updateTelemetry(transform: (TelemetryDeckConfig) -> TelemetryDeckConfig) {
        update { it.copy(telemetry = transform(it.telemetry)) }
    }

    fun updateNetShield(transform: (NetShieldConfig) -> NetShieldConfig) {
        update { it.copy(netShield = transform(it.netShield)) }
    }

    fun updateTransferVault(transform: (TransferVaultConfig) -> TransferVaultConfig) {
        update { it.copy(transferVault = transform(it.transferVault)) }
    }

    fun updateChroma(transform: (ChromaSurfaceConfig) -> ChromaSurfaceConfig) {
        update { it.copy(chroma = transform(it.chroma)) }
    }

    fun updateInterfaceCraft(transform: (InterfaceCraftConfig) -> InterfaceCraftConfig) {
        update { it.copy(interfaceCraft = transform(it.interfaceCraft)) }
    }

    fun resetAll() {
        val fresh = KestrelSystemDeckConfig()
        _state.value = fresh
        persist(fresh)
    }

    private fun persist(config: KestrelSystemDeckConfig) {
        val sp = prefs ?: return
        runCatching {
            val encoded = json.encodeToString(config)
            sp.edit().putString(KEY_JSON, encoded).apply()
        }
    }
}
