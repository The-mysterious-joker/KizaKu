// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.core.designsystem

import android.os.Build
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.kestrel.core.R
import com.kestrel.core.preferences.AtelierDetailBlurPipeline
import com.kestrel.core.preferences.AtelierDetailBlurScope
import com.kestrel.core.preferences.AtelierDetailBlurStyle
import com.kestrel.core.preferences.AtelierDetailBlurTint
import com.kestrel.core.preferences.AtelierStageArtSource
import com.kestrel.core.preferences.AtelierThemePolarity
import com.kestrel.core.preferences.KestrelAtelierStore
import com.kestrel.domain.model.AnisuUiRedesignSettings

/**
 * Page Stage Backdrop.
 *
 * A full-screen blurred / glowing background that sits behind every page (Home, Search,
 * Settings, Profile, Atelier pages...) exactly like the Details Page backdrop:
 *  - Blur Style      : Soft Gaussian / Prism Aurora (animated fluid mesh)
 *  - Blur Mechanism  : GPU Render (live blur) / Compat Blend (frost blend, no live blur)
 *  - Stage Scope     : Header Band / Full Canvas / Vignette Fade
 *  - Backdrop Source : Mesh Glow / Wallpaper Art
 *  - Blur Color Tint : Natural Glass / Accent Glaze
 *  - Use Accent Color, OLED Pitch Black, Blur Amount, Backdrop Brightness
 */
@Composable
fun AtelierPageStageBackdrop(
    settings: AnisuUiRedesignSettings,
    modifier: Modifier = Modifier,
    dynamicTintColor: Color? = null
) {
    val atelier by KestrelAtelierStore.state.collectAsStateWithLifecycle()
    val chroma = atelier.chroma
    val baseAccent = rememberAtelierAccentColor(settings)
    val dynamicTint = dynamicTintColor?.takeIf { it != Color.Transparent }

    val accent = when {
        dynamicTint != null -> dynamicTint
        chroma.stageUseAccentColor -> baseAccent
        else -> Color(0xFF9AA4B8)
    }
    val secondary = if (chroma.stageUseAccentColor) {
        settings.colorSwatch.secondaryColor()
    } else {
        Color(0xFF6B7488)
    }

    val colors = KestrelTheme.colors
    val isLight = colors.isLightTheme || chroma.themePolarity == AtelierThemePolarity.LIGHT
    val isOled = !isLight && (chroma.oledBlack || settings.amoledBlack)
    val base = when {
        isLight -> colors.canvas
        isOled -> Color.Black
        else -> Color(0xFF080A10)
    }
    val brightness = (chroma.stageBrightnessPercent.coerceIn(20, 100) / 100f)
    val amount = chroma.stageBlurAmountPx.coerceIn(0, 40)
    val blurMultiplier = atelier.canvasDock.blurMultiplier

    val blurDp = when (chroma.stageBlurStyle) {
        AtelierDetailBlurStyle.GAUSSIAN -> (amount * blurMultiplier).coerceIn(0f, 40f)
        AtelierDetailBlurStyle.PRISM_AURORA -> ((amount + 6f) * blurMultiplier).coerceIn(0f, 46f)
    }.dp
    val liveBlur = chroma.stageBlurPipeline == AtelierDetailBlurPipeline.GPU_RENDER &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        blurDp > 0.dp

    val hasWallpaper = chroma.customWallpaperUri.isNotBlank() || chroma.useBundledSkyBackdrop
    val showArt = chroma.stageArtSource == AtelierStageArtSource.WALLPAPER && hasWallpaper
    val scope = chroma.stageBlurScope

    Box(modifier = modifier.fillMaxSize().background(base)) {
        // ---- 1. Wallpaper art (blurred) ----
        if (showArt) {
            val artModifier = when (scope) {
                AtelierDetailBlurScope.HEADER_ONLY -> Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .fillMaxHeight(0.46f)
                AtelierDetailBlurScope.FULL_SCREEN,
                AtelierDetailBlurScope.GRADIENT -> Modifier.fillMaxSize()
            }.then(if (liveBlur) Modifier.blur(blurDp) else Modifier)

            val artAlpha = if (liveBlur) brightness else brightness * 0.72f

            if (chroma.customWallpaperUri.isNotBlank()) {
                AsyncImage(
                    model = chroma.customWallpaperUri,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alpha = artAlpha,
                    modifier = artModifier
                )
            } else {
                Image(
                    painter = painterResource(id = R.drawable.kestrel_sky_backdrop),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alpha = artAlpha,
                    modifier = artModifier
                )
            }

            // Compat Blend: no live blur, so add a milky frost veil instead.
            if (!liveBlur && amount > 0) {
                Box(
                    modifier = artModifier
                        .background(base.copy(alpha = 0.16f + (amount / 40f) * 0.30f))
                )
            }

            // Header Band: fade the art band into the page colour.
            if (scope == AtelierDetailBlurScope.HEADER_ONLY) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .fillMaxHeight(0.46f)
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color.Transparent,
                                    0.62f to base.copy(alpha = 0.55f),
                                    1.0f to base
                                )
                            )
                        )
                )
            }
        }

        // ---- 2. Mesh glow (Prism Aurora always; also the art-less look) ----
        if (!showArt || chroma.stageBlurStyle == AtelierDetailBlurStyle.PRISM_AURORA) {
            val strength = (0.34f * brightness).coerceAtMost(0.36f) * (if (showArt) 0.60f else 1f)
            StageMeshGlow(
                accent = accent,
                secondary = secondary,
                strength = strength,
                animated = chroma.stageBlurStyle == AtelierDetailBlurStyle.PRISM_AURORA,
                spread = 0.70f + amount / 80f,
                headerOnly = scope == AtelierDetailBlurScope.HEADER_ONLY
            )
        }

        // ---- 3. Tint / vignette overlay ----
        val tinted = chroma.stageBlurTint == AtelierDetailBlurTint.TINTED
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (tinted) {
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to accent.copy(alpha = 0.20f * brightness),
                                0.50f to Color.Transparent,
                                1.0f to base.copy(alpha = if (scope == AtelierDetailBlurScope.GRADIENT) 0.78f else 0.45f)
                            )
                        )
                    } else {
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to if (isLight) Color.White.copy(alpha = 0.30f) else Color.Black.copy(alpha = 0.30f),
                                0.50f to Color.Transparent,
                                1.0f to base.copy(alpha = if (scope == AtelierDetailBlurScope.GRADIENT) 0.82f else 0.50f)
                            )
                        )
                    }
                )
        )
    }
}

@Composable
private fun StageMeshGlow(
    accent: Color,
    secondary: Color,
    strength: Float,
    animated: Boolean,
    spread: Float,
    headerOnly: Boolean
) {
    // State objects (not `by`) so animation ticks only invalidate the Draw phase.
    val drift1: State<Float>
    val drift2: State<Float>
    if (animated) {
        val infinite = rememberInfiniteTransition(label = "stage_mesh")
        drift1 = infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(15_000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "stage_drift1"
        )
        drift2 = infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(21_000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "stage_drift2"
        )
    } else {
        drift1 = remember { mutableFloatStateOf(0.40f) }
        drift2 = remember { mutableFloatStateOf(0.55f) }
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val a = drift1.value
        val b = drift2.value
        val lowerScale = if (headerOnly) 0.35f else 1f

        fun blob(color: Color, cx: Float, cy: Float, r: Float, alpha: Float) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(color.copy(alpha = alpha.coerceIn(0f, 1f)), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = r
                ),
                radius = r,
                center = Offset(cx, cy)
            )
        }

        blob(accent, w * (0.50f + 0.18f * (a - 0.5f)), h * (0.05f + 0.04f * b), w * 1.10f * spread, strength * 1.20f)
        blob(secondary, w * (0.08f + 0.12f * b), h * (0.52f + 0.06f * a), w * 0.95f * spread, strength * 0.85f * lowerScale)
        blob(accent, w * (0.94f - 0.14f * a), h * (0.88f - 0.05f * b), w * 0.90f * spread, strength * 0.70f * lowerScale)
    }
}
