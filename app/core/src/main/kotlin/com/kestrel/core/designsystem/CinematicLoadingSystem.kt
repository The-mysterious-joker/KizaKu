// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.core.designsystem

import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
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
private val CinematicCardDark = Color(0xFF0B101D)
private val CinematicCardBorderDark = Color(0xFF1A2438)
private val CinematicBlockDark = Color(0xFF333F52)
private val CinematicGreenPrimary = Color(0xFF22C55E)
private val CinematicGreenSecondary = Color(0xFF34D399)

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

/**
 * Smooth circular green-accented spinner that halts cleanly when [active] is false
 * or reduced-motion is enabled.
 */
@Composable
fun CinematicGreenSpinner(
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    strokeWidth: Dp = 2.6.dp,
    active: Boolean = true
) {
    val reduceMotion = rememberKestrelReduceMotion()
    val isLight = KestrelTheme.colors.isLightTheme
    val trackColor = if (isLight) Color(0xFF16A34A).copy(alpha = 0.16f) else Color.White.copy(alpha = 0.08f)
    val arcStart = if (isLight) Color(0xFF16A34A) else CinematicGreenPrimary
    val arcEnd = if (isLight) Color(0xFF10B981) else CinematicGreenSecondary

    val angleState: State<Float> = if (active && !reduceMotion) {
        val transition = rememberInfiniteTransition(label = "cinematic_green_spinner")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 980, easing = LinearEasing)
            ),
            label = "spinner_rotation"
        )
    } else {
        remember { mutableStateOf(42f) }
    }

    Canvas(modifier = modifier.size(size)) {
        val strokePx = strokeWidth.toPx()
        drawCircle(
            color = trackColor,
            style = Stroke(width = strokePx)
        )
        rotate(degrees = angleState.value) {
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        Color.Transparent,
                        arcStart.copy(alpha = 0.35f),
                        arcStart,
                        arcEnd
                    )
                ),
                startAngle = 0f,
                sweepAngle = 250f,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
    }
}

/**
 * Animated stage anticipation headline & subtitle with smooth vertical glide & fade transitions.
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
    if (reduceMotion) {
        Text(
            text = currentText,
            color = if (colors.isLightTheme) colors.textSecondary else Color(0xFFD1DAE8),
            fontSize = 13.5.sp,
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
                (fadeIn(tween(340, easing = FastOutSlowInEasing)) +
                    slideInVertically(tween(340, easing = FastOutSlowInEasing)) { it / 3 }) togetherWith
                    (fadeOut(tween(240, easing = FastOutSlowInEasing)) +
                        slideOutVertically(tween(240, easing = FastOutSlowInEasing)) { -it / 3 })
            },
            label = "cinematic_anticipation_text",
            modifier = modifier
        ) { stage ->
            Text(
                text = stage,
                color = if (colors.isLightTheme) colors.textSecondary else Color(0xFFD1DAE8),
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Lightweight 3D perspective card container using GPU [graphicsLayer] tilt & float transforms.
 * Automatically rests flat and stops frame updates when [active] is false or reduced motion is on.
 */
@Composable
fun Cinematic3DPerspectiveCard(
    active: Boolean = true,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val reduceMotion = rememberKestrelReduceMotion()
    val density = LocalDensity.current.density

    val phaseState: State<Float> = if (active && !reduceMotion) {
        val transition = rememberInfiniteTransition(label = "cinematic_3d_perspective")
        transition.animateFloat(
            initialValue = -1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "tilt_phase"
        )
    } else {
        remember { mutableStateOf(0f) }
    }

    val floatState: State<Float> = if (active && !reduceMotion) {
        val transition = rememberInfiniteTransition(label = "cinematic_3d_float")
        transition.animateFloat(
            initialValue = -4f,
            targetValue = 4f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "float_offset"
        )
    } else {
        remember { mutableStateOf(0f) }
    }

    Box(
        modifier = modifier.graphicsLayer {
            cameraDistance = 12f * density
            if (active && !reduceMotion) {
                val p = phaseState.value
                rotationY = p * 5.2f
                rotationX = 3.2f - kotlin.math.abs(p) * 2.4f
                translationY = floatState.value * density
            } else {
                rotationY = 0f
                rotationX = 0f
                translationY = 0f
            }
        }
    ) {
        content()
    }
}

@Composable
private fun rememberCinematicShimmerPhase(active: Boolean, reduceMotion: Boolean): State<Float> {
    return if (active && !reduceMotion) {
        val transition = rememberInfiniteTransition(label = "cinematic_card_shimmer")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1400, easing = LinearEasing)
            ),
            label = "cinematic_shimmer_phase"
        )
    } else {
        remember { mutableStateOf(0.5f) }
    }
}

@Composable
private fun CinematicSkeletonBlock(
    phase: State<Float>,
    reduceMotion: Boolean,
    baseColor: Color,
    highlightColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.drawWithCache {
            val w = size.width
            val band = (w * 0.72f).coerceAtLeast(1f)
            val brush = Brush.linearGradient(
                colors = listOf(Color.Transparent, highlightColor, Color.Transparent),
                start = Offset.Zero,
                end = Offset(band, size.height * 0.35f)
            )
            val bandSize = Size(band, size.height)
            onDrawBehind {
                drawRect(baseColor)
                if (!reduceMotion) {
                    val x = -band + (w + band) * phase.value
                    translate(left = x) {
                        drawRect(brush = brush, size = bandSize)
                    }
                }
            }
        }
    )
}

/**
 * Dual-card dark rounded skeleton matching the reference composition:
 * - Paired dark slate cards with subtle rounded frame & clean border
 * - Rounded top artwork block
 * - Circular avatar dot + two staggered shimmer bars at the base
 */
@Composable
fun CinematicCardPairSkeleton(
    active: Boolean = true,
    modifier: Modifier = Modifier
) {
    val reduceMotion = rememberKestrelReduceMotion()
    val colors = KestrelTheme.colors
    val isLight = colors.isLightTheme
    val cardBg = if (isLight) colors.surfaceLow else CinematicCardDark
    val cardBorder = if (isLight) colors.borderSubtle else CinematicCardBorderDark
    val blockColor = if (isLight) colors.surfaceHigh else CinematicBlockDark
    val shimmerHighlight = if (isLight) {
        Color(0xFF16A34A).copy(alpha = 0.08f)
    } else {
        Color.White.copy(alpha = 0.09f)
    }
    val phase = rememberCinematicShimmerPhase(active = active, reduceMotion = reduceMotion)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        repeat(2) { cardIdx ->
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(cardBg)
                    .border(1.dp, cardBorder, RoundedCornerShape(16.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CinematicSkeletonBlock(
                    phase = phase,
                    reduceMotion = reduceMotion,
                    baseColor = blockColor,
                    highlightColor = shimmerHighlight,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.42f)
                        .clip(RoundedCornerShape(10.dp))
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CinematicSkeletonBlock(
                        phase = phase,
                        reduceMotion = reduceMotion,
                        baseColor = blockColor,
                        highlightColor = shimmerHighlight,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CinematicSkeletonBlock(
                            phase = phase,
                            reduceMotion = reduceMotion,
                            baseColor = blockColor,
                            highlightColor = shimmerHighlight,
                            modifier = Modifier
                                .fillMaxWidth(if (cardIdx == 0) 0.92f else 0.85f)
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                        CinematicSkeletonBlock(
                            phase = phase,
                            reduceMotion = reduceMotion,
                            baseColor = blockColor,
                            highlightColor = shimmerHighlight,
                            modifier = Modifier
                                .fillMaxWidth(if (cardIdx == 0) 0.60f else 0.54f)
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                    }
                }
            }
        }
    }
}

/**
 * Full Cinematic 3D Anticipation Loading Stage combining paired dark skeleton cards inside a
 * subtle 3D perspective stage, green circular indicator, and animated loading stage text.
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
            .padding(horizontal = 16.dp, vertical = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Cinematic3DPerspectiveCard(
                active = active,
                modifier = Modifier.fillMaxWidth()
            ) {
                CinematicCardPairSkeleton(active = active)
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                CinematicGreenSpinner(
                    size = 20.dp,
                    strokeWidth = 2.2.dp,
                    active = active
                )
                Spacer(modifier = Modifier.width(10.dp))
                CinematicAnticipationText(
                    stages = stages,
                    active = active
                )
            }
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
                fadeIn(tween(220)) togetherWith fadeOut(tween(180))
            } else {
                (fadeIn(tween(340, easing = FastOutSlowInEasing)) +
                    scaleIn(initialScale = 0.985f, animationSpec = tween(340, easing = FastOutSlowInEasing))) togetherWith
                    fadeOut(tween(240, easing = FastOutSlowInEasing))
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
