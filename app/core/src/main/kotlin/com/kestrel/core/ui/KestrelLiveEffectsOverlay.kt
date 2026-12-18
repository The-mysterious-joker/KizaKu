// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.core.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.view.Choreographer
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import coil3.compose.AsyncImage
import com.kestrel.core.designsystem.KestrelColorTokens
import com.kestrel.core.designsystem.KestrelTheme
import com.kestrel.core.designsystem.computeOnAccent
import com.kestrel.core.designsystem.parseAccentHex
import com.kestrel.core.preferences.ChromaHarmonyStyle
import com.kestrel.core.preferences.ChromaSurfaceConfig
import com.kestrel.core.preferences.GrainDensity
import com.kestrel.core.preferences.KestrelSystemDeckStore
import com.kestrel.core.preferences.LuminanceMode
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Applies [ChromaSurfaceConfig] overrides (Daylight/Obsidian/System, Wallpaper Dynamic Tint,
 * Bespoke Hue, Chroma Harmony, True Pitch Black OLED, and Translucent Glass Canvas) cleanly
 * on top of Kestrel's base [KestrelColorTokens].
 */
fun resolveKestrelChromaTokens(
    baseTokens: KestrelColorTokens,
    chroma: ChromaSurfaceConfig,
    systemDark: Boolean,
    context: Context
): KestrelColorTokens {
    var tokens = baseTokens

    if (chroma.overrideGlobalTheme) {
        val wantLight = when (chroma.luminanceMode) {
            LuminanceMode.DAYLIGHT -> true
            LuminanceMode.OBSIDIAN -> false
            LuminanceMode.FOLLOW_SYSTEM -> !systemDark
        }
        tokens = if (wantLight) {
            tokens.copy(
                canvas = Color(0xFFF6F7FB),
                surfaceLow = Color(0xFFFFFFFF),
                surface = Color(0xFFEDF0F6),
                surfaceHigh = Color(0xFFE2E6F0),
                borderSubtle = Color(0xFFD5DBE8),
                borderStrong = Color(0xFFB8C1D4),
                textPrimary = Color(0xFF10131A),
                textSecondary = Color(0xFF4F5668),
                textMuted = Color(0xFF7B8296),
                amoledBlack = false,
                isLightTheme = true
            )
        } else {
            tokens.copy(
                canvas = if (chroma.truePitchBlackOled) Color(0xFF000000) else Color(0xFF0A0C12),
                surfaceLow = if (chroma.truePitchBlackOled) Color(0xFF050608) else Color(0xFF11131B),
                surface = if (chroma.truePitchBlackOled) Color(0xFF0D0F14) else Color(0xFF181B25),
                surfaceHigh = if (chroma.truePitchBlackOled) Color(0xFF161922) else Color(0xFF222634),
                borderSubtle = Color(0xFF262A38),
                borderStrong = Color(0xFF3A4054),
                textPrimary = Color(0xFFF5F6FA),
                textSecondary = Color(0xFFA0A5B8),
                textMuted = Color(0xFF6B7185),
                amoledBlack = chroma.truePitchBlackOled,
                isLightTheme = false
            )
        }
    } else if (chroma.truePitchBlackOled && !tokens.isLightTheme) {
        tokens = tokens.copy(
            canvas = Color(0xFF000000),
            surfaceLow = Color(0xFF050608),
            surface = Color(0xFF0D0F14),
            amoledBlack = true
        )
    }

    // Accent resolution: Wallpaper Dynamic Tint (Android 12+) or Bespoke Hue
    var resolvedAccent = tokens.accent
    if (chroma.wallpaperDynamicTint && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val dynamicScheme = if (tokens.isLightTheme) dynamicLightColorScheme(context) else dynamicDarkColorScheme(context)
        resolvedAccent = dynamicScheme.primary
    } else if (chroma.bespokeHueEnabled && chroma.bespokeAccentHex.isNotBlank()) {
        resolvedAccent = parseAccentHex(chroma.bespokeAccentHex, tokens.accent)
    }

    // Harmony transform
    resolvedAccent = when (chroma.chromaHarmony) {
        ChromaHarmonyStyle.TONAL -> resolvedAccent
        ChromaHarmonyStyle.EXPRESSIVE -> lerp(resolvedAccent, Color(0xFFFF6B9D), 0.16f)
        ChromaHarmonyStyle.VIVID -> lerp(resolvedAccent, Color.White, 0.08f)
        ChromaHarmonyStyle.MONOCHROME -> if (tokens.isLightTheme) Color(0xFF151820) else Color(0xFFF4F6FA)
        ChromaHarmonyStyle.MUTED -> lerp(resolvedAccent, Color(0xFF8891A5), 0.35f)
    }

    if (resolvedAccent != tokens.accent) {
        tokens = tokens.copy(
            accent = resolvedAccent,
            onAccent = computeOnAccent(resolvedAccent),
            accentDim = resolvedAccent.copy(alpha = 0.18f),
            accentBorder = resolvedAccent.copy(alpha = 0.48f),
            accentAmber = resolvedAccent,
            accentAmberDim = resolvedAccent.copy(alpha = 0.22f)
        )
    }

    // Glass canvas translucency when a custom backdrop is active
    if (chroma.translucentGlassCanvas && chroma.backdropImageUri.isNotBlank()) {
        tokens = tokens.copy(
            canvas = Color.Transparent,
            surfaceLow = tokens.surfaceLow.copy(alpha = 0.72f),
            surface = tokens.surface.copy(alpha = 0.68f),
            surfaceHigh = tokens.surfaceHigh.copy(alpha = 0.76f)
        )
    }

    return tokens
}

/**
 * Root runtime overlay hosting:
 * 1. Real Hardware Panel Cadence (`Display.Mode` refresh rate controller)
 * 2. Real Fullscreen Edge Mode (`WindowInsetsControllerCompat` system bars hide/show)
 * 3. Translucent Glass Backdrop wallpaper layer
 * 4. Ambient Halo luminous bloom layer
 * 5. Procedural Analog Film Grain texture layer (Subtle / Balanced / Cinematic)
 * 6. Draggable Choreographer Live Frame Counter pill
 */
@Composable
fun KestrelLiveEffectsOverlay(
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val deck by KestrelSystemDeckStore.state.collectAsState()
    val colors = KestrelTheme.colors

    // 1. Hardware Panel Cadence controller
    LaunchedEffect(activity, deck.telemetry.panelCadenceModeId, deck.telemetry.preferredCadenceHz) {
        val window = activity?.window ?: return@LaunchedEffect
        val params = window.attributes
        if (deck.telemetry.panelCadenceModeId > 0) {
            params.preferredDisplayModeId = deck.telemetry.panelCadenceModeId
            if (deck.telemetry.preferredCadenceHz > 0f) {
                params.preferredRefreshRate = deck.telemetry.preferredCadenceHz
            }
        } else {
            params.preferredDisplayModeId = 0
            params.preferredRefreshRate = 0f
        }
        window.attributes = params
    }

    // 2. Fullscreen Edge Mode (real system bar immersion)
    LaunchedEffect(activity, deck.interfaceCraft.fullscreenEdgeMode) {
        val window = activity?.window ?: return@LaunchedEffect
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        if (deck.interfaceCraft.fullscreenEdgeMode) {
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // 3. Translucent Glass Backdrop wallpaper layer underneath content
        if (deck.chroma.translucentGlassCanvas && deck.chroma.backdropImageUri.isNotBlank()) {
            AsyncImage(
                model = deck.chroma.backdropImageUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            val washColor = if (deck.chroma.preserveNativeColors) {
                Color.Black.copy(alpha = 0.42f)
            } else {
                colors.accent.copy(alpha = 0.24f)
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(washColor)
            )
        }

        // Main App Hierarchy
        content()

        // 4. Ambient Halo Bloom Layer
        if (deck.chroma.ambientHaloEnabled) {
            val haloAlpha = (0.24f * deck.interfaceCraft.haloStrength).coerceIn(0.05f, 0.55f)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                colors.accent.copy(alpha = haloAlpha),
                                colors.accent.copy(alpha = haloAlpha * 0.28f),
                                Color.Transparent
                            ),
                            center = Offset(320f, 180f),
                            radius = 950f
                        )
                    )
            )
        }

        // 5. Analog Film Grain Texture Overlay
        if (deck.chroma.analogGrainEnabled) {
            AnalogFilmGrainLayer(density = deck.chroma.grainDensity)
        }

        // 6. Draggable Choreographer Live Frame Counter Pill
        if (deck.telemetry.liveFrameCounterEnabled) {
            DraggableLiveFrameCounter()
        }
    }
}

@Composable
private fun AnalogFilmGrainLayer(density: GrainDensity) {
    val points = remember(density) {
        val rng = Random(20261215)
        List(density.particleCount) {
            Triple(rng.nextFloat(), rng.nextFloat(), rng.nextBoolean())
        }
    }
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .alpha(density.alpha)
    ) {
        val w = size.width
        val h = size.height
        for ((nx, ny, bright) in points) {
            drawCircle(
                color = if (bright) Color.White else Color.Black,
                radius = 1.25f,
                center = Offset(nx * w, ny * h)
            )
        }
    }
}

@Composable
private fun DraggableLiveFrameCounter() {
    var fps by remember { mutableIntStateOf(60) }
    var offsetX by remember { mutableFloatStateOf(28f) }
    var offsetY by remember { mutableFloatStateOf(124f) }

    DisposableEffect(Unit) {
        val choreographer = Choreographer.getInstance()
        var frameCount = 0
        var windowStartNs = 0L

        val callback = object : Choreographer.FrameCallback {
            override fun doFrame(frameTimeNanos: Long) {
                if (windowStartNs == 0L) {
                    windowStartNs = frameTimeNanos
                }
                frameCount++
                val elapsedNs = frameTimeNanos - windowStartNs
                if (elapsedNs >= 500_000_000L) {
                    val computed = ((frameCount * 1_000_000_000L) / elapsedNs).toInt().coerceIn(1, 240)
                    fps = computed
                    frameCount = 0
                    windowStartNs = frameTimeNanos
                }
                choreographer.postFrameCallback(this)
            }
        }
        choreographer.postFrameCallback(callback)
        onDispose { choreographer.removeFrameCallback(callback) }
    }

    val statusColor = when {
        fps >= 55 -> Color(0xFF34D399)
        fps >= 35 -> Color(0xFFFBBF24)
        else -> Color(0xFFF87171)
    }

    Box(
        modifier = Modifier
            .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    offsetX = (offsetX + dragAmount.x).coerceAtLeast(8f)
                    offsetY = (offsetY + dragAmount.y).coerceAtLeast(36f)
                }
            }
            .clip(RoundedCornerShape(50))
            .background(Color(0xD90A0D14))
            .border(1.dp, statusColor.copy(alpha = 0.65f), RoundedCornerShape(50))
            .padding(horizontal = 11.dp, vertical = 5.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .padding(end = 6.dp)
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(statusColor)
            )
            Text(
                text = "$fps FPS",
                color = statusColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
