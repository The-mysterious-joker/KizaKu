// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.core.designsystem

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.kestrel.core.R
import com.kestrel.core.preferences.AtelierPaletteSource
import com.kestrel.core.preferences.AtelierThemePolarity
import com.kestrel.core.preferences.KestrelAtelierStore
import com.kestrel.domain.model.AnisuUiRedesignSettings
import kotlin.random.Random

/**
 * Resolves the active accent color across Kestrel while honoring Chroma & Sky Studio
 * (Kizaku Native Accent, Android 12+ Wallpaper Adaptive, or Custom Hex Seed).
 */
@Composable
fun rememberAtelierAccentColor(settings: AnisuUiRedesignSettings): Color {
    val atelier by KestrelAtelierStore.state.collectAsStateWithLifecycle()
    val chroma = atelier.chroma
    val context = LocalContext.current

    return when (chroma.paletteSource) {
        AtelierPaletteSource.NATIVE -> settings.colorSwatch.primaryColor()
        AtelierPaletteSource.WALLPAPER_DYNAMIC -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val scheme = if (chroma.themePolarity == AtelierThemePolarity.LIGHT) {
                    dynamicLightColorScheme(context)
                } else {
                    dynamicDarkColorScheme(context)
                }
                scheme.primary
            } else {
                settings.colorSwatch.primaryColor()
            }
        }
        AtelierPaletteSource.CUSTOM_SEED -> {
            parseHexColorOrNull(chroma.customSeedHex) ?: settings.colorSwatch.primaryColor()
        }
    }
}

/**
 * Full-screen atmospheric backdrop combining Kestrel's Aura Glass ambient engine with
 * Chroma & Sky Studio: Bundled Sky Horizon Wallpaper, Custom Gallery Wallpaper,
 * Retain Original Color, OLED True Black, Ambient Bloom, and Film Grain Overlay.
 */
@Composable
fun AtelierBackdropLayer(
    settings: AnisuUiRedesignSettings,
    modifier: Modifier = Modifier,
    dynamicTintColor: Color? = null
) {
    val atelier by KestrelAtelierStore.state.collectAsStateWithLifecycle()
    val chroma = atelier.chroma
    val accent = rememberAtelierAccentColor(settings)
    val isLight = KestrelTheme.colors.isLightTheme || chroma.themePolarity == AtelierThemePolarity.LIGHT
    val isOled = !isLight && (chroma.oledBlack || settings.amoledBlack)

    val hasWallpaper = chroma.customWallpaperUri.isNotBlank() || chroma.useBundledSkyBackdrop

    Box(modifier = modifier.fillMaxSize()) {
        if (chroma.stageEnabled) {
            // Page Stage Backdrop: full-screen blurred / mesh glow background for the whole page.
            AtelierPageStageBackdrop(
                settings = settings,
                dynamicTintColor = dynamicTintColor
            )
        } else if (!hasWallpaper) {
            if (isLight) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFFF4F7FB), Color(0xFFE9EFF8))
                            )
                        )
                )
            } else {
                AnisuAmbientCirclesBackground(
                    settings = settings.copy(amoledBlack = isOled),
                    dynamicTintColor = dynamicTintColor
                )
            }
        } else {
            val baseColor = when {
                isLight -> Color(0xFFF4F6FA)
                isOled -> Color.Black
                else -> Color(0xFF0A0C0F)
            }
            Box(modifier = Modifier.fillMaxSize().background(baseColor))

            if (chroma.customWallpaperUri.isNotBlank()) {
                AsyncImage(
                    model = chroma.customWallpaperUri,
                    contentDescription = "Custom Wallpaper",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Image(
                    painter = painterResource(id = R.drawable.kestrel_sky_backdrop),
                    contentDescription = "Sky Horizon Backdrop",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Scrim preserving legibility while honoring Retain Original Color
            val topScrimAlpha = when {
                chroma.retainWallpaperOriginalColor && isLight -> 0.08f
                chroma.retainWallpaperOriginalColor -> 0.16f
                isOled -> 0.56f
                else -> 0.38f
            }
            val bottomScrimAlpha = when {
                chroma.retainWallpaperOriginalColor && isLight -> 0.24f
                chroma.retainWallpaperOriginalColor -> 0.48f
                isOled -> 0.88f
                else -> 0.72f
            }
            val scrimBase = if (isLight) Color(0xFFF6F8FC) else Color(0xFF07090D)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to scrimBase.copy(alpha = topScrimAlpha),
                                0.55f to scrimBase.copy(alpha = (topScrimAlpha + bottomScrimAlpha) * 0.5f),
                                1.0f to scrimBase.copy(alpha = bottomScrimAlpha)
                            )
                        )
                    )
            )
        }

        // Ambient Bloom Radial Glow
        val bloom = (chroma.ambientBloomIntensity * atelier.canvasDock.glowMultiplier).coerceIn(0f, 1.25f)
        if (bloom > 0.05f && !isOled) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val glowAlpha = (0.14f * bloom).coerceAtMost(0.28f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = glowAlpha), Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.14f),
                        radius = size.width * 0.72f
                    ),
                    radius = size.width * 0.72f,
                    center = Offset(size.width * 0.85f, size.height * 0.14f)
                )
            }
        }

        // Deterministic Film Grain Texture Overlay
        if (chroma.filmGrainOverlay && !isLight) {
            val grainPoints = remember {
                val rng = Random(42069)
                List(260) {
                    Triple(rng.nextFloat(), rng.nextFloat(), 0.4f + rng.nextFloat() * 0.6f)
                }
            }
            val grainAlpha = chroma.filmGrainLevel.alpha
            Canvas(modifier = Modifier.fillMaxSize()) {
                grainPoints.forEach { (xf, yf, weight) ->
                    drawCircle(
                        color = Color.White.copy(alpha = grainAlpha * weight),
                        radius = 1.25f,
                        center = Offset(xf * size.width, yf * size.height)
                    )
                }
            }
        }
    }
}

/**
 * Applies Immersive Fullscreen Mode (edge-to-edge hidden system bars with swipe-to-reveal)
 * whenever the user toggles it in Dock & Interface Forge.
 */
@Composable
fun AtelierImmersiveModeEffect() {
    val atelier by KestrelAtelierStore.state.collectAsStateWithLifecycle()
    val immersive = atelier.canvasDock.immersiveFullscreen
    val view = LocalView.current
    val context = LocalContext.current

    DisposableEffect(immersive, view) {
        val activity = context.findAtelierActivity()
        val window = activity?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (immersive) {
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose { }
    }
}

private tailrec fun Context.findAtelierActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findAtelierActivity()
    else -> null
}
