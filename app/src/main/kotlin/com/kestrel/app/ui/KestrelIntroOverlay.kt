// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.app.ui

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.kestrel.app.BuildConfig
import com.kestrel.core.designsystem.KestrelTheme
import com.kestrel.core.preferences.EmblemMotionStyle
import com.kestrel.core.preferences.KestrelSystemDeckStore
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

private val KESTREL_LETTERS = listOf("K", "e", "s", "t", "r", "e", "l")

/**
 * Multi-style Launch Emblem Overlay powered by [KestrelSystemDeckStore.current.chroma]:
 * Supports all 8 Launch Emblem Animations (`Rising Tide`, `Drift Vapor`, `Silk Dissolve`,
 * `Pulse Bloom`, `Cipher Cascade`, `Prism Fracture`, `Holo Scanline`, `Orbital Swirl`)
 * plus custom imported `.gif` / `.webp` emblems.
 */
@Composable
fun KestrelIntroOverlay(
    isTvLayout: Boolean,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KestrelTheme.colors
    val accent = colors.accent
    val canvasColor = if (colors.amoledBlack) Color(0xFF000000) else Color(0xFF090B10)
    val context = LocalContext.current
    val versionLabel = remember(context) { resolveInstalledVersionLabel(context) }
    val deck by KestrelSystemDeckStore.state.collectAsState()
    val motionStyle = deck.chroma.emblemMotionStyle
    val customEmblemUri = deck.chroma.customEmblemUri

    val density = LocalDensity.current
    val masterProgress = remember { Animatable(0f) }
    val glowAlpha = remember { Animatable(0f) }
    val accentBarProgress = remember { Animatable(0f) }
    val versionAlpha = remember { Animatable(0f) }
    val overlayAlpha = remember { Animatable(1f) }

    LaunchedEffect(motionStyle, customEmblemUri) {
        coroutineScope {
            launch {
                glowAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 850, easing = LinearOutSlowInEasing)
                )
            }
            launch {
                val spec = if (motionStyle == EmblemMotionStyle.PULSE_BLOOM) {
                    spring<Float>(dampingRatio = 0.58f, stiffness = Spring.StiffnessLow)
                } else {
                    tween<Float>(durationMillis = 1280, easing = FastOutSlowInEasing)
                }
                masterProgress.animateTo(targetValue = 1f, animationSpec = spec)
            }
            launch {
                delay(780L)
                accentBarProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing)
                )
            }
            launch {
                delay(960L)
                versionAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 420, easing = LinearOutSlowInEasing)
                )
            }
        }

        delay(1_450L)

        overlayAlpha.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 420, easing = FastOutLinearInEasing)
        )
        onFinished()
    }

    val p = masterProgress.value.coerceIn(0f, 1f)
    val titleSize = if (isTvLayout) 76.sp else 52.sp
    val accentKSize = if (isTvLayout) 84.sp else 58.sp
    val versionSize = if (isTvLayout) 16.sp else 13.sp
    val barWidth = if (isTvLayout) 164.dp else 118.dp
    val barHeight = if (isTvLayout) 3.5.dp else 3.dp
    val glowRadiusPx = with(density) { (if (isTvLayout) 380.dp else 240.dp).toPx() }
    val accentShadow = remember(accent) {
        Shadow(color = accent.copy(alpha = 0.65f), offset = Offset.Zero, blurRadius = 28f)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = overlayAlpha.value }
            .background(canvasColor),
        contentAlignment = Alignment.Center
    ) {
        // Ambient radial aura
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = glowAlpha.value * 0.34f }
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.48f),
                            accent.copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        radius = glowRadiusPx
                    )
                )
        )

        // Special animated stage backdrop for Cipher Cascade, Holo Scanline, Prism Fracture & Drift Vapor
        when (motionStyle) {
            EmblemMotionStyle.CIPHER_CASCADE -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cols = 22
                    for (i in 0 until cols) {
                        val x = (size.width / cols) * (i + 0.5f)
                        val dropY = ((p * 1.6f + (i % 5) * 0.17f) % 1.25f) * size.height
                        drawLine(
                            color = accent.copy(alpha = (0.72f * (1f - p * 0.55f)).coerceIn(0.12f, 0.72f)),
                            start = Offset(x, (dropY - 120f).coerceAtLeast(0f)),
                            end = Offset(x, dropY),
                            strokeWidth = 3f
                        )
                    }
                }
            }
            EmblemMotionStyle.HOLO_SCANLINE -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val scanY = p * size.height
                    drawLine(
                        color = accent.copy(alpha = 0.78f * (1f - p * 0.35f)),
                        start = Offset(0f, scanY),
                        end = Offset(size.width, scanY),
                        strokeWidth = 4f
                    )
                    for (line in 0 until 24) {
                        val y = (size.height / 24f) * line
                        drawLine(
                            color = Color.White.copy(alpha = 0.03f),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1f
                        )
                    }
                }
            }
            EmblemMotionStyle.DRIFT_VAPOR -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val radius = (180f + 220f * p)
                    drawCircle(
                        color = accent.copy(alpha = (0.22f * (1f - p * 0.5f)).coerceAtLeast(0.05f)),
                        radius = radius,
                        center = Offset(size.width * 0.5f + (1f - p) * 60f, size.height * 0.48f)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = (0.10f * (1f - p * 0.6f)).coerceAtLeast(0.02f)),
                        radius = radius * 0.7f,
                        center = Offset(size.width * 0.5f - (1f - p) * 70f, size.height * 0.52f)
                    )
                }
            }
            else -> Unit
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (customEmblemUri.isNotBlank()) {
                AsyncImage(
                    model = customEmblemUri,
                    contentDescription = "Custom launch emblem",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(if (isTvLayout) 176.dp else 132.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .graphicsLayer {
                            applyEmblemTransform(motionStyle, p, 0)
                        }
                )
            } else {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.Center
                ) {
                    KESTREL_LETTERS.forEachIndexed { index, letter ->
                        val isLeadingK = index == 0
                        val letterProgress = ((p * 1.45f) - (index * 0.075f)).coerceIn(0f, 1f)
                        Text(
                            text = letter,
                            style = if (isLeadingK) {
                                TextStyle(
                                    color = accent,
                                    fontSize = accentKSize,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.5.sp,
                                    shadow = accentShadow
                                )
                            } else {
                                TextStyle(
                                    color = Color.White,
                                    fontSize = titleSize,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 1.6.sp
                                )
                            },
                            maxLines = 1,
                            modifier = Modifier.graphicsLayer {
                                applyEmblemTransform(motionStyle, letterProgress, index)
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(if (isTvLayout) 16.dp else 12.dp))

            Box(
                modifier = Modifier
                    .width(barWidth)
                    .height(barHeight)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.12f))
                    .graphicsLayer { alpha = p }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = accentBarProgress.value.coerceIn(0f, 1f)
                            transformOrigin = TransformOrigin(0f, 0.5f)
                        }
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    accent.copy(alpha = 0.65f),
                                    accent,
                                    Color.White.copy(alpha = 0.88f)
                                )
                            )
                        )
                )
            }

            Spacer(modifier = Modifier.height(if (isTvLayout) 18.dp else 14.dp))

            Text(
                text = versionLabel,
                color = Color.White.copy(alpha = 0.68f),
                fontSize = versionSize,
                fontWeight = FontWeight.Medium,
                letterSpacing = 2.0.sp,
                maxLines = 1,
                modifier = Modifier.graphicsLayer { alpha = versionAlpha.value }
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = if (isTvLayout) 44.dp else 40.dp)
                .graphicsLayer { alpha = versionAlpha.value * 0.78f },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CircularProgressIndicator(
                color = accent,
                trackColor = Color.White.copy(alpha = 0.14f),
                strokeWidth = if (isTvLayout) 2.6.dp else 2.2.dp,
                modifier = Modifier.size(if (isTvLayout) 24.dp else 20.dp)
            )
        }
    }
}

private fun androidx.compose.ui.graphics.GraphicsLayerScope.applyEmblemTransform(
    style: EmblemMotionStyle,
    p: Float,
    index: Int
) {
    val inv = 1f - p
    when (style) {
        EmblemMotionStyle.RISING_TIDE -> {
            translationY = inv * 130f
            alpha = p
        }
        EmblemMotionStyle.DRIFT_VAPOR -> {
            translationY = inv * -42f
            scaleX = 1.28f - 0.28f * p
            scaleY = 1.28f - 0.28f * p
            alpha = p
        }
        EmblemMotionStyle.SILK_DISSOLVE -> {
            alpha = p
        }
        EmblemMotionStyle.PULSE_BLOOM -> {
            val s = 0.42f + 0.58f * p
            scaleX = s
            scaleY = s
            alpha = p
        }
        EmblemMotionStyle.CIPHER_CASCADE -> {
            translationY = inv * -140f
            alpha = p
        }
        EmblemMotionStyle.PRISM_FRACTURE -> {
            val angle = (index + 1) * 0.9f
            translationX = cos(angle) * inv * 160f
            translationY = sin(angle) * inv * 140f
            rotationZ = inv * (if (index % 2 == 0) 32f else -32f)
            alpha = p
        }
        EmblemMotionStyle.HOLO_SCANLINE -> {
            val flicker = if (p < 0.75f && ((p * 24).toInt() % 2 == 0)) 0.62f else 1f
            translationX = sin(p * 22f + index) * inv * 14f
            alpha = p * flicker
        }
        EmblemMotionStyle.ORBITAL_SWIRL -> {
            rotationZ = inv * 340f
            scaleX = 0.3f + 0.7f * p
            scaleY = 0.3f + 0.7f * p
            alpha = p
        }
    }
}

private fun resolveInstalledVersionLabel(context: Context): String {
    val pkgVersion = runCatching {
        val pm = context.packageManager
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(context.packageName, 0)
        }
        info.versionName?.trim().orEmpty()
    }.getOrDefault("")
    val resolved = pkgVersion.ifBlank { BuildConfig.VERSION_NAME.trim() }
    return if (resolved.isBlank()) "" else "v$resolved"
}
