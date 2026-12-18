// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.core.designsystem

import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kestrel.core.preferences.KestrelAtelierStore
import kotlinx.coroutines.delay

private val CinematicStageDark = Color(0xFF060912)

val DefaultCinematicStages = listOf(
    "Preparing workspace...",
    "Connecting providers...",
    "Syncing artwork & metadata...",
    "Almost ready..."
)

@Composable
fun rememberKestrelReduceMotion(): Boolean {
    val context = LocalContext.current
    val atelier by KestrelAtelierStore.state.collectAsStateWithLifecycle()
    val systemZero = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) <= 0.01f
        }.getOrDefault(false)
    }
    return atelier.canvasDock.disableAnimations || systemZero
}

@Composable
private fun rememberMovingLineAccent(accentColor: Color? = null): Color {
    val colors = KestrelTheme.colors
    val candidate = accentColor ?: colors.accent
    return remember(candidate, colors.isLightTheme) {
        if (colors.isLightTheme && candidate.luminance() > 0.84f) {
            Color(0xFF0F172A)
        } else if (!colors.isLightTheme && candidate.luminance() < 0.14f) {
            Color(0xFF93C5FD)
        } else {
            candidate
        }
    }
}

/**
 * Sleek horizontal moving-line loading bar with a gliding luminous segment along a subtle track.
 * Respects reduced-motion settings cleanly.
 */
@Composable
fun KestrelMovingLineIndicator(
    modifier: Modifier = Modifier,
    active: Boolean = true,
    height: Dp = 3.5.dp,
    accentColor: Color? = null
) {
    val reduceMotion = rememberKestrelReduceMotion()
    val colors = KestrelTheme.colors
    val isLight = colors.isLightTheme
    val resolvedAccent = rememberMovingLineAccent(accentColor)
    val trackColor = if (isLight) {
        Color(0xFF0F172A).copy(alpha = 0.10f)
    } else {
        Color.White.copy(alpha = 0.12f)
    }

    val progressState: State<Float> = if (active && !reduceMotion) {
        val transition = rememberInfiniteTransition(label = "kestrel_moving_line")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1080, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "moving_line_progress"
        )
    } else {
        remember { mutableFloatStateOf(0.32f) }
    }

    Canvas(
        modifier = modifier
            .height(height)
            .clip(CircleShape)
    ) {
        val radius = size.height / 2f
        val corner = CornerRadius(radius, radius)
        drawRoundRect(
            color = trackColor,
            cornerRadius = corner
        )

        if (!active && !reduceMotion) return@Canvas

        val p = progressState.value
        val segWidth = if (reduceMotion) {
            size.width * 0.42f
        } else {
            val bell = kotlin.math.sin(p * Math.PI).toFloat().coerceIn(0f, 1f)
            size.width * (0.24f + 0.24f * bell)
        }
        val travelSpan = size.width + segWidth
        val startX = if (reduceMotion) (size.width - segWidth) * 0.5f else -segWidth + travelSpan * p
        val clampedLeft = startX.coerceIn(0f, size.width)
        val clampedRight = (startX + segWidth).coerceIn(0f, size.width)
        val drawWidth = (clampedRight - clampedLeft).coerceAtLeast(0f)
        if (drawWidth > 0.5f) {
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        resolvedAccent.copy(alpha = 0.45f),
                        resolvedAccent,
                        resolvedAccent.copy(alpha = 0.85f)
                    ),
                    startX = clampedLeft,
                    endX = clampedRight
                ),
                topLeft = Offset(clampedLeft, 0f),
                size = Size(drawWidth, size.height),
                cornerRadius = corner
            )
        }
    }
}

/**
 * Compact moving-line indicator kept under the existing helper name so all inline callers
 * render the sleek moving linear bar instead of a circular green spinner.
 */
@Composable
fun CinematicGreenSpinner(
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    strokeWidth: Dp = 2.6.dp,
    active: Boolean = true
) {
    val barWidth = (size * 2.25f).coerceIn(36.dp, 88.dp)
    val barHeight = (strokeWidth * 1.35f).coerceIn(3.dp, 4.5.dp)
    KestrelMovingLineIndicator(
        modifier = modifier.width(barWidth),
        active = active,
        height = barHeight
    )
}

/**
 * Animated stage anticipation headline with smooth vertical glide & fade transitions.
 */
@Composable
fun CinematicAnticipationText(
    stages: List<String> = DefaultCinematicStages,
    active: Boolean = true,
    stageIntervalMs: Long = 1350L,
    modifier: Modifier = Modifier
) {
    val safeStages = stages.ifEmpty { DefaultCinematicStages }
    val reduceMotion = rememberKestrelReduceMotion()
    val colors = KestrelTheme.colors
    var stageIndex by remember(safeStages) { mutableIntStateOf(0) }

    LaunchedEffect(active, safeStages, reduceMotion) {
        if (!active || reduceMotion || safeStages.size <= 1) return@LaunchedEffect
        while (true) {
            delay(stageIntervalMs)
            stageIndex = (stageIndex + 1) % safeStages.size
        }
    }

    val currentText = safeStages[stageIndex.coerceIn(0, safeStages.lastIndex)]
    val labelColor = if (colors.isLightTheme) colors.textSecondary else Color(0xFFD1DAE8)
    if (reduceMotion) {
        Text(
            text = currentText,
            color = labelColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = modifier
        )
    } else {
        AnimatedContent(
            targetState = currentText,
            transitionSpec = {
                (fadeIn(tween(300, easing = FastOutSlowInEasing)) +
                    slideInVertically(tween(300, easing = FastOutSlowInEasing)) { it / 3 }) togetherWith
                    (fadeOut(tween(220, easing = FastOutSlowInEasing)) +
                        slideOutVertically(tween(220, easing = FastOutSlowInEasing)) { -it / 3 })
            },
            label = "cinematic_anticipation_text",
            modifier = modifier
        ) { stage ->
            Text(
                text = stage,
                color = labelColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Pass-through layout container (replaces legacy 3D perspective tilt overhead).
 */
@Composable
fun Cinematic3DPerspectiveCard(
    active: Boolean = true,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(modifier = modifier) {
        content()
    }
}

/**
 * Clean minimal moving-line loader replacing the legacy dual-card 3D skeleton boxes.
 */
@Composable
fun CinematicCardPairSkeleton(
    active: Boolean = true,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        KestrelMovingLineIndicator(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 280.dp),
            active = active,
            height = 3.5.dp
        )
    }
}

/**
 * Full-screen/inline moving-line loading stage pairing a centered sleek moving linear track
 * with the live loading stage caption underneath.
 */
@Composable
fun CinematicLoadingOverlay(
    stages: List<String> = DefaultCinematicStages,
    active: Boolean = true,
    showBackdrop: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = KestrelTheme.colors
    val stageBg = if (!showBackdrop) {
        Color.Transparent
    } else if (colors.isLightTheme) {
        colors.canvas
    } else {
        CinematicStageDark
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(stageBg)
            .padding(horizontal = 24.dp, vertical = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 320.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            KestrelMovingLineIndicator(
                modifier = Modifier.fillMaxWidth(0.78f),
                active = active,
                height = 3.5.dp
            )
            CinematicAnticipationText(
                stages = stages,
                active = active
            )
        }
    }
}

/**
 * Progressive crossfade stage container smoothly revealing [content] once [isLoading] finishes.
 */
@Composable
fun CinematicContentReveal(
    isLoading: Boolean,
    modifier: Modifier = Modifier,
    stages: List<String> = DefaultCinematicStages,
    loadingContent: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val reduceMotion = rememberKestrelReduceMotion()
    if (reduceMotion) {
        Box(modifier = modifier) {
            if (isLoading) {
                if (loadingContent != null) loadingContent()
                else CinematicLoadingOverlay(stages = stages, active = false)
            } else {
                content()
            }
        }
        return
    }

    AnimatedContent(
        targetState = isLoading,
        transitionSpec = {
            if (targetState) {
                fadeIn(tween(180)) togetherWith fadeOut(tween(150))
            } else {
                fadeIn(tween(260, easing = FastOutSlowInEasing)) togetherWith
                    fadeOut(tween(200, easing = FastOutSlowInEasing))
            }
        },
        label = "cinematic_content_reveal",
        modifier = modifier
    ) { loading ->
        if (loading) {
            if (loadingContent != null) {
                loadingContent()
            } else {
                CinematicLoadingOverlay(stages = stages, active = true)
            }
        } else {
            content()
        }
    }
}
