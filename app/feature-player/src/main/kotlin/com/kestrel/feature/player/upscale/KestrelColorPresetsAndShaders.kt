// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.player.upscale

import androidx.compose.ui.graphics.Color

enum class Anime4kShaderProfile(
    val displayName: String,
    val description: String,
    val shaderSizeLabel: String,
    val tierTag: String,
    val restoreStrength: Float,
    val sharpenStrength: Float,
    val denoiseStrength: Float
) {
    OFF("Off", "Original untouched video stream", "0 KB", "Bypass", 0f, 0f, 0f),
    MODE_A_HQ("Anime4K Mode A (HQ)", "Best for clean 1080p anime line restoration & sharpening", "1.2 MB", "High-end", 0.90f, 0.72f, 0.15f),
    MODE_B_SOFT("Anime4K Mode B (Soft)", "Balances soft upscale with gentle anti-ringing for 720p", "1.2 MB", "Mid-range", 0.65f, 0.45f, 0.35f),
    MODE_C_DENOISE("Anime4K Mode C (Denoise)", "Strong compression artifact removal before upscale", "1.4 MB", "Mid-range", 0.55f, 0.38f, 0.75f),
    MODE_AA_ULTRA("Anime4K Mode A+A (Ultra)", "Double-pass line reconstruction for 480p / classic anime", "2.1 MB", "High-end", 1.00f, 0.92f, 0.25f),
    MODE_BB_SMOOTH("Anime4K Mode B+B (Smooth 2x)", "Silky gradients & smooth cel-shaded edges", "2.0 MB", "High-end", 0.78f, 0.52f, 0.55f),
    MODE_CA_LINEART("Anime4K Mode C+A (Line Art)", "Denoises low-bitrate streams then restores ink outlines", "2.2 MB", "High-end", 0.85f, 0.80f, 0.65f),
    FAST_ECO("Anime4K Fast (Eco)", "Lightweight single-pass edge crispness for battery saver", "480 KB", "Low-end", 0.45f, 0.35f, 0.10f)
}

enum class UpscalerPerformanceTier(val displayName: String) {
    LOW_END("Eco"),
    MID_RANGE("Mid-range"),
    HIGH_END("High-end")
}

enum class ScalerAlgorithm(val mpvName: String) {
    SPLINE36("spline36"),
    EWA_LANCZOSSHARP("ewa_lanczossharp"),
    BILINEAR("bilinear"),
    BICUBIC("bicubic"),
    CATMULL_ROM("catmull_rom"),
    MITCHELL("mitchell"),
    HERMITE("hermite"),
    LANCZOS("lanczos")
}

enum class DitherDepthOption(val mpvValue: String) {
    AUTO("auto"),
    BIT_8("8"),
    BIT_10("10"),
    OFF("no")
}

enum class ToneMappingOption(val mpvValue: String) {
    AUTO("auto"),
    CLIP("clip"),
    MOBIUS("mobius"),
    REINHARD("reinhard"),
    HABLE("hable"),
    BT_2390("bt.2390"),
    SPLINE("spline")
}

/**
 * 26 Hand-tuned SDR/HDR Video Color Grading Presets with exact OpenGL / ColorMatrix parameters
 * and swatch preview colors (for Color & Shaders > Presets grid).
 */
data class KestrelColorPreset(
    val id: String,
    val name: String,
    val category: String,
    val brightness: Int = 0,          // -50..50
    val contrast: Int = 0,            // -50..50
    val saturation: Int = 0,          // -50..50
    val gamma: Int = 0,               // -50..50
    val hue: Int = 0,                 // -180..180
    val warmth: Int = 0,              // -50..50
    val sharpness: Int = 0,           // 0..100
    val shadowLift: Int = 0,          // 0..50
    val blackCrush: Int = 0,          // 0..50
    val grain: Int = 0,               // 0..50
    val vignette: Int = 0,            // 0..50
    val swatchA: Long,
    val swatchB: Long,
    val swatchC: Long
) {
    fun tintOverlayColor(): Color {
        val alpha = when {
            id == "grayscale" -> 0f
            warmth > 8 -> (warmth / 260f).coerceIn(0f, 0.24f)
            warmth < -8 -> (-warmth / 260f).coerceIn(0f, 0.24f)
            else -> 0.04f
        }
        return Color(swatchB).copy(alpha = alpha)
    }
}

val KestrelColorPresets26: List<KestrelColorPreset> = listOf(
    KestrelColorPreset("natural", "Natural", "Base", 0, 0, 0, 0, 0, 0, 0, swatchA = 0xFF3A4F7A, swatchB = 0xFF6B7FA3, swatchC = 0xFFD9C7A8),
    KestrelColorPreset("anime", "Anime", "Anime", 4, 14, 22, -4, 0, 4, 28, swatchA = 0xFFEF476F, swatchB = 0xFFFFD166, swatchC = 0xFF06D6A0),
    KestrelColorPreset("vivid_pop", "Vivid Pop", "Vibrant", 6, 22, 34, -6, 0, 2, 24, swatchA = 0xFFFF006E, swatchB = 0xFFFFBE0B, swatchC = 0xFF00F5D4),
    KestrelColorPreset("cinema", "Cinema", "Film", -4, 16, -6, 6, 0, 8, 12, blackCrush = 14, swatchA = 0xFF1D2D44, swatchB = 0xFFD68C45, swatchC = 0xFF0F172A),
    KestrelColorPreset("soft", "Soft", "Gentle", 8, -12, -10, 8, 0, 2, 0, shadowLift = 18, swatchA = 0xFFD8B4E2, swatchB = 0xFFEDE0D4, swatchC = 0xFFA2D2FF),
    KestrelColorPreset("warm", "Warm", "Tone", 4, 6, 8, 0, 0, 26, 8, swatchA = 0xFFE76F51, swatchB = 0xFFF4A261, swatchC = 0xFF8D5524),
    KestrelColorPreset("cool", "Cool", "Tone", 2, 8, 4, -2, 0, -24, 10, swatchA = 0xFF219EBC, swatchB = 0xFF8ECAE6, swatchC = 0xFF023047),
    KestrelColorPreset("grayscale", "Grayscale", "Mono", 0, 12, -50, 2, 0, 0, 14, swatchA = 0xFF1F2937, swatchB = 0xFF6B7280, swatchC = 0xFFD1D5DB),
    KestrelColorPreset("dark_oled", "OLED Deep", "Contrast", -10, 26, 12, 8, 0, 0, 18, blackCrush = 32, swatchA = 0xFF050508, swatchB = 0xFF1E293B, swatchC = 0xFF64748B),
    KestrelColorPreset("sunset_gold", "Sunset Gold", "Mood", 6, 10, 18, -2, 4, 34, 10, swatchA = 0xFFEA580C, swatchB = 0xFFFACC15, swatchC = 0xFF7C2D12),
    KestrelColorPreset("cyberpunk", "Cyberpunk", "Neon", 4, 24, 36, -6, -12, -18, 30, swatchA = 0xFFFF00A8, swatchB = 0xFF00F0FF, swatchC = 0xFF1E1B4B),
    KestrelColorPreset("ghibli", "Ghibli Sky", "Anime", 6, 8, 20, -2, 2, 10, 16, shadowLift = 12, swatchA = 0xFF3B82F6, swatchB = 0xFF4ADE80, swatchC = 0xFFFDE047),
    KestrelColorPreset("shonen_punch", "Shonen Punch", "Anime", 4, 20, 28, -5, 0, 6, 40, blackCrush = 10, swatchA = 0xFFDC2626, swatchB = 0xFFF59E0B, swatchC = 0xFF111827),
    KestrelColorPreset("noir", "Noir Film", "Mono", -8, 34, -50, 8, 0, 0, 20, blackCrush = 28, grain = 18, swatchA = 0xFF09090B, swatchB = 0xFF3F3F46, swatchC = 0xFFE4E4E7),
    KestrelColorPreset("teal_orange", "Teal & Orange", "Film", 2, 18, 16, 0, -4, 14, 16, blackCrush = 10, swatchA = 0xFF0D9488, swatchB = 0xFFF97316, swatchC = 0xFF134E4A),
    KestrelColorPreset("pastel_dream", "Pastel Dream", "Gentle", 10, -10, -4, 10, 4, 6, 0, shadowLift = 22, swatchA = 0xFFF9A8D4, swatchB = 0xFFC4B5FD, swatchC = 0xFFA5F3FC),
    KestrelColorPreset("sepia_vintage", "Sepia Vintage", "Film", 2, 8, -28, 6, 12, 38, 0, grain = 22, vignette = 24, swatchA = 0xFF78350F, swatchB = 0xFFB45309, swatchC = 0xFFFDE68A),
    KestrelColorPreset("night_owl", "Night Owl", "Comfort", -18, -4, -10, 12, 0, 22, 0, swatchA = 0xFF1C1917, swatchB = 0xFF78350F, swatchC = 0xFFD6D3D1),
    KestrelColorPreset("arctic", "Arctic Crisp", "Cool", 8, 14, -4, -2, 0, -32, 26, swatchA = 0xFFE0F2FE, swatchB = 0xFF38BDF8, swatchC = 0xFF0C4A6E),
    KestrelColorPreset("emerald", "Emerald Woods", "Mood", 2, 12, 18, 0, 8, -6, 18, swatchA = 0xFF065F46, swatchB = 0xFF10B981, swatchC = 0xFFA7F3D0),
    KestrelColorPreset("crimson_drama", "Crimson Drama", "Mood", -4, 22, 14, 2, -6, 18, 18, blackCrush = 18, vignette = 18, swatchA = 0xFF450A0A, swatchB = 0xFFDC2626, swatchC = 0xFFFCA5A5),
    KestrelColorPreset("hdr_boost", "HDR Boost", "Contrast", 6, 26, 24, -8, 0, 2, 36, blackCrush = 12, swatchA = 0xFF0EA5E9, swatchB = 0xFFFAF089, swatchC = 0xFFF43F5E),
    KestrelColorPreset("retro_vhs", "Retro VHS", "Film", 4, 6, 10, 8, 6, 14, 0, shadowLift = 14, grain = 34, vignette = 28, swatchA = 0xFF6D28D9, swatchB = 0xFFEC4899, swatchC = 0xFF93C5FD),
    KestrelColorPreset("moonlight", "Moonlight Blue", "Mood", -8, 14, -8, 4, 0, -30, 14, blackCrush = 16, swatchA = 0xFF0F172A, swatchB = 0xFF3B82F6, swatchC = 0xFFCBD5E1),
    KestrelColorPreset("sakura", "Sakura Bloom", "Anime", 6, 6, 12, 2, -4, 14, 10, shadowLift = 10, swatchA = 0xFFFB7185, swatchB = 0xFFFECDD3, swatchC = 0xFF881337),
    KestrelColorPreset("studio_matte", "Studio Matte", "Film", 2, -8, -14, 10, 0, 4, 14, shadowLift = 24, swatchA = 0xFF334155, swatchB = 0xFF94A3B8, swatchC = 0xFFE2E8F0)
)

data class AdvancedVideoTuningState(
    val anime4kProfile: Anime4kShaderProfile = Anime4kShaderProfile.MODE_A_HQ,
    val shadersDownloaded: Boolean = true,
    val performanceTier: UpscalerPerformanceTier = UpscalerPerformanceTier.MID_RANGE,
    val activePresetId: String = "natural",
    val brightness: Int = 0,
    val contrast: Int = 0,
    val saturation: Int = 0,
    val gamma: Int = 0,
    val hue: Int = 0,
    val warmth: Int = 0,
    val sharpness: Int = 0,
    val shadowLift: Int = 0,
    val blackCrush: Int = 0,
    val grain: Int = 0,
    val vignette: Int = 0,
    val experimentalMpvTuning: Boolean = true,
    val debandingEnabled: Boolean = true,
    val debandingPasses: Int = 2,
    val debandingSensitivity: Int = 64,
    val lumaScaler: ScalerAlgorithm = ScalerAlgorithm.SPLINE36,
    val chromaScaler: ScalerAlgorithm = ScalerAlgorithm.SPLINE36,
    val downscaler: ScalerAlgorithm = ScalerAlgorithm.MITCHELL,
    val sigmoidUpscaling: Boolean = true,
    val correctDownscaling: Boolean = true,
    val interpolationEnabled: Boolean = false,
    val temporalDither: Boolean = true,
    val ditherDepth: DitherDepthOption = DitherDepthOption.AUTO,
    val toneMapping: ToneMappingOption = ToneMappingOption.AUTO,
    val useMpvConf: Boolean = false,
    val compareModeActive: Boolean = false
) {
    fun applyPreset(preset: KestrelColorPreset): AdvancedVideoTuningState = copy(
        activePresetId = preset.id,
        brightness = preset.brightness,
        contrast = preset.contrast,
        saturation = preset.saturation,
        gamma = preset.gamma,
        hue = preset.hue,
        warmth = preset.warmth,
        sharpness = preset.sharpness,
        shadowLift = preset.shadowLift,
        blackCrush = preset.blackCrush,
        grain = preset.grain,
        vignette = preset.vignette
    )

    companion object {
        val DEFAULT = AdvancedVideoTuningState()
    }
}
