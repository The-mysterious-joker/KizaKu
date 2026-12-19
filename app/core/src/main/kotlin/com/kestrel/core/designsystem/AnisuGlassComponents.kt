// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.core.designsystem

import android.graphics.Paint
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kestrel.core.preferences.KestrelAtelierStore
import com.kestrel.domain.model.AnisuColorSwatch
import com.kestrel.domain.model.AnisuNavBarSettings
import com.kestrel.domain.model.AnisuUiRedesignSettings
import com.kestrel.domain.model.BackgroundAnimationStyle
import com.kestrel.domain.model.FrostedBlurSettings
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

fun AnisuColorSwatch.primaryColor(): Color = Color(primaryHex)
fun AnisuColorSwatch.secondaryColor(): Color = Color(secondaryHex ?: primaryHex)
fun AnisuColorSwatch.onPrimaryColor(): Color =
    if (this == AnisuColorSwatch.WHITE || this == AnisuColorSwatch.AMBER || this == AnisuColorSwatch.SOLAR_FLARE) {
        Color(0xFF0E1015)
    } else {
        Color.White
    }

fun AnisuColorSwatch.accentBrush(): Brush =
    if (isMultiColour) {
        Brush.horizontalGradient(listOf(primaryColor(), secondaryColor()))
    } else {
        Brush.horizontalGradient(listOf(primaryColor(), primaryColor()))
    }

private data class AmbientParticleSpec(
    val xFraction: Float,
    val yOffset: Float,
    val speedFactor: Float,
    val swayAmp: Float,
    val swayFreq: Float,
    val sizeScale: Float,
    val alpha: Float
)

/**
 * Ambient background layer for Aura Glass screens.
 * Supports Circles, Aurora, Soft Mesh, Ice Crystals, Custom Emoji Effect, and Off.
 * Uses cached particle specs and cached native Paint so rendering stays locked at high FPS with zero lag.
 */
@Composable
fun AnisuAmbientCirclesBackground(
    settings: AnisuUiRedesignSettings,
    modifier: Modifier = Modifier,
    dynamicTintColor: Color? = null
) {
    // Page Stage Backdrop (Appearance -> Theme & Background): when enabled, every page that
    // uses the ambient background gets the same full-screen blurred stage.
    val stageAtelier by KestrelAtelierStore.state.collectAsStateWithLifecycle()
    if (stageAtelier.chroma.stageEnabled) {
        AtelierPageStageBackdrop(
            settings = settings,
            modifier = modifier,
            dynamicTintColor = dynamicTintColor
        )
        return
    }

    val colors = KestrelTheme.colors
    val isLight = colors.isLightTheme
    val bgColor = when {
        isLight -> colors.canvas
        settings.amoledBlack -> Color.Black
        else -> Color(0xFF0A0C0F)
    }
    val accent = dynamicTintColor?.takeIf { it != Color.Transparent } ?: settings.colorSwatch.primaryColor()
    val secondary = dynamicTintColor?.takeIf { it != Color.Transparent }?.copy(alpha = 0.85f)
        ?: settings.colorSwatch.secondaryColor()

    Box(modifier = modifier.fillMaxSize().background(bgColor)) {
        if (dynamicTintColor != null && dynamicTintColor != Color.Transparent) {
            // Full-screen atmospheric dynamic poster background extending cleanly from top to bottom
            val topAlpha = if (settings.amoledBlack) 0.56f else 0.72f
            val midAlpha = if (settings.amoledBlack) 0.36f else 0.50f
            val lowAlpha = if (settings.amoledBlack) 0.24f else 0.36f
            val bottomAlpha = if (settings.amoledBlack) 0.18f else 0.28f
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to dynamicTintColor.copy(alpha = topAlpha),
                                0.36f to dynamicTintColor.copy(alpha = midAlpha),
                                0.72f to dynamicTintColor.copy(alpha = lowAlpha),
                                1.0f to dynamicTintColor.copy(alpha = bottomAlpha)
                            )
                        )
                    )
            )
        }

        when (settings.backgroundAnimation) {
            BackgroundAnimationStyle.NONE -> Unit

            BackgroundAnimationStyle.CIRCLES,
            BackgroundAnimationStyle.AURORA,
            BackgroundAnimationStyle.MESH -> {
                // PERF (>60 FPS): Keep State objects (not `by`) so animation ticks invalidate ONLY
                // the GPU Draw phase inside Canvas — ZERO Compose recompositions per frame!
                val infinite = rememberInfiniteTransition(label = "aura_ambient")
                val drift1State = infinite.animateFloat(
                    initialValue = 0f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(14_000, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "drift1"
                )
                val drift2State = infinite.animateFloat(
                    initialValue = 0f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(18_000, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "drift2"
                )

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val drift1 = drift1State.value
                    val drift2 = drift2State.value
                    val w = size.width
                    val h = size.height
                    val tintAlpha = when {
                        isLight -> 0.075f
                        settings.amoledBlack -> 0.055f
                        else -> 0.095f
                    }
                    val secondaryAlpha = when {
                        isLight -> 0.055f
                        settings.amoledBlack -> 0.045f
                        else -> 0.075f
                    }
                    when (settings.backgroundAnimation) {
                        BackgroundAnimationStyle.CIRCLES -> {
                            drawCircle(
                                color = accent.copy(alpha = tintAlpha),
                                radius = w * 0.48f,
                                center = Offset(w * (0.86f - 0.08f * drift1), h * (0.18f + 0.06f * drift2))
                            )
                            drawCircle(
                                color = secondary.copy(alpha = secondaryAlpha),
                                radius = w * 0.56f,
                                center = Offset(w * (0.12f + 0.07f * drift2), h * (0.58f - 0.05f * drift1))
                            )
                            drawCircle(
                                color = accent.copy(alpha = tintAlpha * 0.9f),
                                radius = w * 0.42f,
                                center = Offset(w * (0.88f - 0.05f * drift2), h * (0.84f - 0.04f * drift1))
                            )
                        }
                        BackgroundAnimationStyle.AURORA -> {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(accent.copy(alpha = tintAlpha * 1.6f), Color.Transparent),
                                    center = Offset(w * (0.25f + 0.3f * drift1), h * 0.22f),
                                    radius = w * 0.78f
                                ),
                                radius = w * 0.78f,
                                center = Offset(w * (0.25f + 0.3f * drift1), h * 0.22f)
                            )
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(secondary.copy(alpha = secondaryAlpha * 1.5f), Color.Transparent),
                                    center = Offset(w * (0.78f - 0.25f * drift2), h * 0.76f),
                                    radius = w * 0.85f
                                ),
                                radius = w * 0.85f,
                                center = Offset(w * (0.78f - 0.25f * drift2), h * 0.76f)
                            )
                        }
                        BackgroundAnimationStyle.MESH -> {
                            drawCircle(
                                color = accent.copy(alpha = tintAlpha * 0.75f),
                                radius = w * 0.62f,
                                center = Offset(w * 0.5f, h * (0.3f + 0.12f * drift1))
                            )
                        }
                        else -> Unit
                    }
                }
            }

            BackgroundAnimationStyle.ICE_CRYSTALS,
            BackgroundAnimationStyle.EMOJI_EFFECT -> {
                val isEmoji = settings.backgroundAnimation == BackgroundAnimationStyle.EMOJI_EFFECT
                val glyph = settings.customEffectEmoji.trim().ifBlank { "❄️" }
                val particles = remember {
                    List(22) { idx ->
                        val seed = (idx * 73 + 19) % 100
                        AmbientParticleSpec(
                            xFraction = ((idx * 37 + 11) % 96 + 2) / 100f,
                            yOffset = (idx * 0.137f) % 1f,
                            speedFactor = 0.65f + (seed % 7) * 0.12f,
                            swayAmp = 14f + (seed % 5) * 7f,
                            swayFreq = 1.0f + (idx % 3) * 0.6f,
                            sizeScale = 0.72f + (seed % 6) * 0.14f,
                            alpha = 0.32f + (seed % 5) * 0.11f
                        )
                    }
                }
                val infinite = rememberInfiniteTransition(label = "aura_particles")
                val progressState = infinite.animateFloat(
                    initialValue = 0f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(16_000, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart
                    ),
                    label = "particle_fall"
                )
                val density = LocalDensity.current
                val baseTextPx = with(density) { 18.sp.toPx() }
                val emojiPaint = remember {
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        textAlign = Paint.Align.CENTER
                    }
                }

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val progress = progressState.value
                    val w = size.width
                    val h = size.height
                    drawCircle(
                        color = accent.copy(alpha = if (settings.amoledBlack) 0.04f else 0.07f),
                        radius = w * 0.52f,
                        center = Offset(w * 0.8f, h * 0.18f)
                    )
                    if (isEmoji) {
                        drawIntoCanvas { canvas ->
                            particles.forEach { p ->
                                val yFrac = (p.yOffset + progress * p.speedFactor) % 1f
                                val x = p.xFraction * w + sin(yFrac * 2.0 * PI * p.swayFreq).toFloat() * p.swayAmp
                                val y = yFrac * (h + 120f) - 60f
                                emojiPaint.textSize = baseTextPx * p.sizeScale
                                emojiPaint.alpha = (p.alpha * 255f).toInt().coerceIn(45, 220)
                                canvas.nativeCanvas.drawText(glyph, x, y, emojiPaint)
                            }
                        }
                    } else {
                        val crystalColor = if (isLight) accent else Color(0xFFBFE9FF)
                        particles.forEach { p ->
                            val yFrac = (p.yOffset + progress * p.speedFactor) % 1f
                            val x = p.xFraction * w + sin(yFrac * 2.0 * PI * p.swayFreq).toFloat() * p.swayAmp
                            val y = yFrac * (h + 100f) - 50f
                            val r = 4.2f * p.sizeScale
                            val c = crystalColor.copy(alpha = p.alpha)
                            drawCircle(color = c.copy(alpha = p.alpha * 0.25f), radius = r * 2.1f, center = Offset(x, y))
                            drawCircle(color = c, radius = r * 0.65f, center = Offset(x, y))
                            for (arm in 0 until 3) {
                                val angle = (arm * 60.0 + progress * 90.0) * PI / 180.0
                                val dx = cos(angle).toFloat() * r * 1.45f
                                val dy = sin(angle).toFloat() * r * 1.45f
                                drawLine(
                                    color = c,
                                    start = Offset(x - dx, y - dy),
                                    end = Offset(x + dx, y + dy),
                                    strokeWidth = 1.6f
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Frosted Glass card container respecting FrostedBlurSettings sliders.
 */
@Composable
fun AnisuFrostedCard(
    blurSettings: FrostedBlurSettings,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    baseTint: Color = Color.Unspecified,
    isMenuSurface: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = KestrelTheme.colors
    val isLight = colors.isLightTheme
    val resolvedTint = if (baseTint == Color.Unspecified) {
        if (isLight) colors.surfaceLow else Color(0xFF16191F)
    } else {
        baseTint
    }

    val opacityFraction = (
        if (isMenuSurface) blurSettings.menuSheetOpacityPercent
        else blurSettings.cardFrostedOpacityPercent
    ).coerceIn(15, 100) / 100f

    // Page Stage Backdrop -> Glass Cards: let the full-screen stage show through the cards.
    val stageCfg by KestrelAtelierStore.state.collectAsStateWithLifecycle()
    val stageGlass = stageCfg.chroma.stageEnabled && stageCfg.chroma.stageGlassCards
    val glassOpacity = when {
        isLight && stageGlass -> (opacityFraction * 0.84f).coerceIn(0.68f, 0.96f)
        isLight -> opacityFraction.coerceIn(0.86f, 1.0f)
        stageGlass -> (opacityFraction * 0.62f).coerceIn(0.26f, 1f)
        else -> opacityFraction
    }

    val sheenAlpha = (blurSettings.topSpecularSheenPercent.coerceIn(0, 40) / 100f)
    val borderAlpha = (blurSettings.borderRimOpacityPercent.coerceIn(0, 50) / 100f)
        .let { if (stageGlass) (it + 0.05f).coerceAtMost(0.5f) else it }
    val borderColors = if (isLight) {
        listOf(
            Color(0xFF0F172A).copy(alpha = (borderAlpha * 0.36f).coerceIn(0.08f, 0.16f)),
            Color(0xFF0F172A).copy(alpha = (borderAlpha * 0.22f).coerceIn(0.05f, 0.12f))
        )
    } else {
        listOf(
            Color.White.copy(alpha = borderAlpha * 1.2f),
            Color.White.copy(alpha = borderAlpha * 0.45f)
        )
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(resolvedTint.copy(alpha = glassOpacity))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        if (isLight) Color.White.copy(alpha = sheenAlpha * 0.45f) else Color.White.copy(alpha = sheenAlpha),
                        Color.Transparent
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(colors = borderColors),
                shape = shape
            ),
        content = content
    )
}

/**
 * Tactile Aura Glass pill toggle switch used uniformly across all Aura Settings pages.
 */
@Composable
fun AuraToggleSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val thumbProgress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.68f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "aura_switch_thumb"
    )
    val colors = KestrelTheme.colors
    val isLight = colors.isLightTheme
    val effectiveCheckedColor = if (isLight && accent == Color.White) Color(0xFF0F172A) else accent
    val trackColor = if (checked) effectiveCheckedColor else if (isLight) Color(0xFFCBD5E1) else Color.White.copy(alpha = 0.14f)
    val borderColor = if (checked) effectiveCheckedColor.copy(alpha = 0.55f) else if (isLight) Color(0xFF94A3B8) else Color.White.copy(alpha = 0.22f)
    val thumbColor = if (checked && effectiveCheckedColor == Color.White) Color(0xFF0E1015) else Color.White

    Box(
        modifier = modifier
            .width(50.dp)
            .height(28.dp)
            .clip(CircleShape)
            .background(trackColor)
            .border(1.dp, borderColor, CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { onCheckedChange(!checked) }
            )
            .padding(3.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = (22.dp * thumbProgress))
                .size(22.dp)
                .shadow(4.dp, CircleShape, ambientColor = Color.Black, spotColor = Color.Black)
                .clip(CircleShape)
                .background(thumbColor)
        )
    }
}

/**
 * Scroll-aware controller that smoothly hides the bottom glass navigation bar when scrolling down
 * and brings it back immediately when scrolling up (or switching tabs).
 */
@Stable
class AnisuNavScrollState {
    var isNavHidden by mutableStateOf(false)
        private set
    private var accumulatedDelta by mutableFloatStateOf(0f)

    fun show() {
        isNavHidden = false
        accumulatedDelta = 0f
    }

    val nestedScrollConnection = object : NestedScrollConnection {
        private fun consumeVertical(dy: Float, dx: Float) {
            if (dy == 0f || abs(dy) < abs(dx)) return
            if ((dy < 0f) != (accumulatedDelta < 0f)) accumulatedDelta = 0f
            accumulatedDelta += dy
            if (accumulatedDelta < -34f && !isNavHidden) {
                isNavHidden = true
            } else if (accumulatedDelta > 16f && isNavHidden) {
                isNavHidden = false
            }
        }

        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            consumeVertical(available.y, available.x)
            return Offset.Zero
        }

        override fun onPostScroll(
            consumed: Offset,
            available: Offset,
            source: NestedScrollSource
        ): Offset {
            if (consumed.y != 0f) consumeVertical(consumed.y, consumed.x)
            return Offset.Zero
        }
    }
}

@Composable
fun rememberAnisuNavScrollState(): AnisuNavScrollState = remember { AnisuNavScrollState() }

data class AnisuNavTab(
    val route: String,
    val label: String,
    val icon: ImageVector
)

val DefaultAnisuNavTabs: List<AnisuNavTab> = listOf(
    AnisuNavTab("home", "Home", Icons.Rounded.Home),
    AnisuNavTab("search", "Search", Icons.Rounded.Search),
    AnisuNavTab("reader", "Reader", Icons.Rounded.AutoStories),
    AnisuNavTab("schedule", "Schedule", Icons.Rounded.CalendarMonth),
    AnisuNavTab("profile", "Profile", Icons.Rounded.Person)
)

/**
 * Liquid Frosted Glass Floating Bottom Navigation Bar with true Elastic Spring Physics:
 * - Translucent frosted glass shell with specular top highlight & luminous glass rim
 * - Large elastic jelly-physics sliding capsule (leading edge shoots ahead, trailing edge springs after)
 * - Supports BOTH tap and smooth horizontal finger scrub across tabs
 * - Auto-hides off-screen with spring slide + fade when scrolling down
 */
@Composable
fun AnisuFloatingGlassNavBar(
    tabs: List<AnisuNavTab>,
    selectedIndex: Int,
    onSelectTab: (Int) -> Unit,
    navSettings: AnisuNavBarSettings,
    blurSettings: FrostedBlurSettings,
    colorSwatch: AnisuColorSwatch,
    hidden: Boolean,
    modifier: Modifier = Modifier,
    compactMode: Boolean = false
) {
    val haptic = LocalHapticFeedback.current
    val shouldHide = hidden && navSettings.hideOnScrollDown
    val translateY by animateDpAsState(
        targetValue = if (shouldHide) 136.dp else 0.dp,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "aura_nav_hide_y"
    )
    val barAlpha by animateFloatAsState(
        targetValue = if (shouldHide) 0f else 1f,
        animationSpec = tween(210),
        label = "aura_nav_hide_alpha"
    )

    val barScale = navSettings.barScale.coerceIn(0.75f, 1.35f)
    val barHeightDp = (64f * barScale).dp
    val iconSizeDp = (23f * barScale).dp
    val cornerDp = (navSettings.roundnessPercent.coerceIn(0, 100) / 100f * 32f * barScale).dp
    val containerShape = RoundedCornerShape(cornerDp)
    val isBigBox = navSettings.bigBoxSlidingIndicator
    val indicatorCornerDp = if (isBigBox) {
        (22f * barScale).dp
    } else {
        (cornerDp.value * 0.85f).dp
    }
    val indicatorShape = RoundedCornerShape(indicatorCornerDp)

    val containerAlpha = (navSettings.opacityPercent.coerceIn(22, 92) / 100f) * 0.76f
    val sheenAlpha = (blurSettings.topSpecularSheenPercent.coerceIn(6, 40) / 100f)
    val rimAlpha = (blurSettings.borderRimOpacityPercent.coerceIn(14, 55) / 100f)
    val themeColors = KestrelTheme.colors
    val isLightTheme = themeColors.isLightTheme
    val accentColor = if (isLightTheme && colorSwatch == AnisuColorSwatch.WHITE) Color(0xFF0F172A) else colorSwatch.primaryColor()
    val secondaryAccent = if (isLightTheme && colorSwatch == AnisuColorSwatch.WHITE) Color(0xFF334155) else colorSwatch.secondaryColor()
    val activeIconColor = accentColor

    val safeCount = tabs.size.coerceAtLeast(1)
    val clampedIndex = selectedIndex.coerceIn(0, safeCount - 1)

    // Elastic dual-edge spring physics + Big Glass Box lift/expand lens during drag & tap!
    val leftEdge = remember { Animatable(clampedIndex.toFloat()) }
    val rightEdge = remember { Animatable((clampedIndex + 1).toFloat()) }
    val lensExpand = remember { Animatable(0f) } // 0f = resting inside bar, 1f = Big Glass Box popped out
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(clampedIndex.toFloat()) }
    var lastHoveredSlot by remember { mutableStateOf(clampedIndex) }
    val scope = rememberCoroutineScope()

    // Smooth spring bounce when settling into target tab on tap or drag release
    LaunchedEffect(clampedIndex, isDragging) {
        if (!isDragging) {
            val targetLeft = clampedIndex.toFloat()
            val targetRight = (clampedIndex + 1).toFloat()
            val movingRight = targetLeft >= leftEdge.value
            val fastSpec = spring<Float>(dampingRatio = 0.56f, stiffness = 440f)
            val lagSpec = spring<Float>(dampingRatio = 0.48f, stiffness = 215f)
            if (movingRight) {
                launch { rightEdge.animateTo(targetRight, fastSpec) }
                launch { leftEdge.animateTo(targetLeft, lagSpec) }
            } else {
                launch { leftEdge.animateTo(targetLeft, fastSpec) }
                launch { rightEdge.animateTo(targetRight, lagSpec) }
            }
            // Brief tactile glass pulse on tap, then spring back smoothly
            if (isBigBox && abs(targetLeft - leftEdge.value) > 0.08f) {
                launch {
                    lensExpand.animateTo(0.72f, spring(dampingRatio = 0.62f, stiffness = 620f))
                    lensExpand.animateTo(0f, spring(dampingRatio = 0.50f, stiffness = 310f))
                }
            } else {
                launch {
                    lensExpand.animateTo(0f, spring(dampingRatio = 0.52f, stiffness = 320f))
                }
            }
        }
    }

    // Whole-bar micro-bounce when releasing or switching tabs
    val barBounceScale by animateFloatAsState(
        targetValue = if (isDragging) 1.025f else 1.0f,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = 380f),
        label = "aura_nav_bar_bounce"
    )

    val bottomMarginDp by animateDpAsState(
        targetValue = navSettings.bottomMarginDp.coerceIn(0, 32).dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "aura_nav_bottom_margin"
    )

    val horizontalInset = if (compactMode) 28.dp else 14.dp
    // LocalDensity is multiplied by the App UI Scale, so a plain fillMaxWidth() bar keeps spanning the
    // whole (now wider-in-dp) screen and only its height shrinks. LocalConfiguration still reports the
    // real screen width, so capping to that keeps the bar proportionally scaled with the rest of the UI.
    val uniformScaleMaxWidth = (LocalConfiguration.current.screenWidthDp.toFloat() - horizontalInset.value * 2f)
        .coerceAtLeast(240f).dp
    Box(
        modifier = modifier
            .navigationBarsPadding()
            .padding(horizontal = horizontalInset, vertical = bottomMarginDp)
            .graphicsLayer {
                translationY = translateY.toPx()
                alpha = barAlpha
                scaleX = barBounceScale
                scaleY = barBounceScale
            }
    ) {
        // Outer container is intentionally UNCLIPPED so the Big Glass Box sliding lens can
        // expand smoothly above & below the bar edges during slide/drag just like iOS/Hikari glass!
        Box(
            modifier = Modifier
                .then(
                    if (compactMode) {
                        Modifier.widthIn(max = (284f * barScale).dp).fillMaxWidth()
                    } else {
                        Modifier.widthIn(max = uniformScaleMaxWidth).fillMaxWidth()
                    }
                )
                .height(barHeightDp)
        ) {
            val isHikariStyle = navSettings.hikariIndicatorStyle
            // Layer 1: Clipped Frosted Glass Pill Background
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .shadow(
                        elevation = 22.dp,
                        shape = containerShape,
                        ambientColor = accentColor.copy(alpha = 0.24f),
                        spotColor = Color.Black.copy(alpha = 0.72f)
                    )
                    .clip(containerShape)
                    .background(
                        Brush.verticalGradient(
                            colors = when {
                                isHikariStyle -> listOf(
                                    Color(0xFF1A1F2B).copy(alpha = (containerAlpha + 0.30f).coerceAtMost(0.95f)),
                                    Color(0xFF0E1118).copy(alpha = (containerAlpha + 0.36f).coerceAtMost(0.98f))
                                )
                                isLightTheme -> listOf(
                                    Color(0xFFFFFFFF).copy(alpha = (containerAlpha + 0.28f).coerceAtMost(0.96f)),
                                    Color(0xFFF1F5F9).copy(alpha = (containerAlpha + 0.34f).coerceAtMost(0.98f))
                                )
                                else -> listOf(
                                    Color(0xFF212632).copy(alpha = (containerAlpha + 0.14f).coerceAtMost(0.86f)),
                                    Color(0xFF0E1117).copy(alpha = (containerAlpha + 0.26f).coerceAtMost(0.94f))
                                )
                            }
                        )
                    )
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.White.copy(alpha = sheenAlpha * 2.4f + 0.09f),
                                0.38f to accentColor.copy(alpha = 0.07f),
                                1.0f to Color.Transparent
                            )
                        )
                    )
                    .border(
                        width = 1.25.dp,
                        brush = Brush.verticalGradient(
                            colors = if (isLightTheme) {
                                listOf(
                                    Color(0xFF0F172A).copy(alpha = 0.14f),
                                    accentColor.copy(alpha = 0.22f),
                                    Color(0xFF0F172A).copy(alpha = 0.10f)
                                )
                            } else {
                                listOf(
                                    Color.White.copy(alpha = rimAlpha * 2.0f + 0.15f),
                                    accentColor.copy(alpha = 0.24f),
                                    Color.White.copy(alpha = rimAlpha * 0.65f)
                                )
                            }
                        ),
                        shape = containerShape
                    )
            )

            // Layer 2: Unclipped Gesture Surface + Big Glass Box Sliding Lens + Bouncing Icons
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp)
                    .pointerInput(safeCount, isBigBox) {
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                isDragging = true
                                val slotPx = (size.width.toFloat() / safeCount).coerceAtLeast(1f)
                                val idxFloat = (offset.x / slotPx - 0.5f).coerceIn(0f, (safeCount - 1).toFloat())
                                dragFraction = idxFloat
                                lastHoveredSlot = (idxFloat + 0.5f).toInt().coerceIn(0, safeCount - 1)
                                scope.launch {
                                    launch {
                                        lensExpand.animateTo(
                                            if (isBigBox) 1f else 0.35f,
                                            spring(dampingRatio = 0.56f, stiffness = 460f)
                                        )
                                    }
                                    launch {
                                        leftEdge.animateTo(idxFloat, spring(dampingRatio = 0.68f, stiffness = 700f))
                                    }
                                    launch {
                                        rightEdge.animateTo(idxFloat + 1f, spring(dampingRatio = 0.68f, stiffness = 700f))
                                    }
                                }
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                val slotPx = (size.width.toFloat() / safeCount).coerceAtLeast(1f)
                                val idxFloat = (change.position.x / slotPx - 0.5f).coerceIn(0f, (safeCount - 1).toFloat())
                                dragFraction = idxFloat
                                val hoveredSlot = (idxFloat + 0.5f).toInt().coerceIn(0, safeCount - 1)
                                if (hoveredSlot != lastHoveredSlot) {
                                    lastHoveredSlot = hoveredSlot
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                // Subtle velocity stretch so the big glass box feels liquid & elastic as you slide
                                val stretch = (dragAmount / slotPx).coerceIn(-0.22f, 0.22f)
                                val targetLeft = (idxFloat + min(0f, stretch)).coerceIn(0f, (safeCount - 1).toFloat())
                                val targetRight = (idxFloat + 1f + max(0f, stretch)).coerceIn(0.85f, safeCount.toFloat())
                                scope.launch {
                                    leftEdge.snapTo(targetLeft)
                                    rightEdge.snapTo(targetRight)
                                }
                            },
                            onDragEnd = {
                                val target = (dragFraction + 0.5f).toInt().coerceIn(0, safeCount - 1)
                                isDragging = false
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectTab(target)
                            },
                            onDragCancel = {
                                isDragging = false
                            }
                        )
                    }
            ) {
                val slotWidth: Dp = maxWidth / safeCount
                val visualLeft = min(leftEdge.value, rightEdge.value - 0.5f).coerceIn(0f, (safeCount - 1).toFloat())
                val visualRight = max(rightEdge.value, visualLeft + 0.88f).coerceIn(0.88f, safeCount.toFloat())
                val pillStartDp = slotWidth * visualLeft
                val pillWidthDp = slotWidth * (visualRight - visualLeft)
                val expandProgress = lensExpand.value.coerceIn(0f, 1.25f)

                // Big Glass Box Sliding Lens: expands gracefully beyond the bar during slide/drag
                // with liquid specular glass refraction, crisp luminous rim & soft colored glow!
                val scaleXFactor = if (isBigBox) 1.0f + 0.22f * expandProgress else 1.0f + 0.08f * expandProgress
                val scaleYFactor = if (isBigBox) 1.0f + 0.42f * expandProgress else 1.0f + 0.14f * expandProgress

                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .zIndex(if (expandProgress > 0.12f) 2f else 0f)
                        .offset(x = if (isBigBox) pillStartDp + 2.dp else pillStartDp + 8.dp)
                        .width((if (isBigBox) pillWidthDp - 4.dp else pillWidthDp - 16.dp).coerceAtLeast(36.dp))
                        .then(
                            if (isBigBox) Modifier.fillMaxHeight().padding(vertical = 1.dp)
                            else Modifier.height((36f * barScale).dp)
                        )
                        .graphicsLayer {
                            scaleX = scaleXFactor
                            scaleY = scaleYFactor
                            shadowElevation = (6.dp + (18.dp * expandProgress)).toPx()
                            shape = indicatorShape
                            clip = false
                        }
                        .clip(indicatorShape)
                        // Translucent frosted liquid glass body
                        .background(
                            Brush.verticalGradient(
                                colorStops = if (isLightTheme && !isHikariStyle) {
                                    arrayOf(
                                        0.0f to accentColor.copy(alpha = 0.14f + 0.08f * expandProgress),
                                        0.5f to accentColor.copy(alpha = 0.20f + 0.08f * expandProgress),
                                        1.0f to secondaryAccent.copy(alpha = 0.12f)
                                    )
                                } else {
                                    arrayOf(
                                        0.0f to Color.White.copy(alpha = if (isBigBox) (0.34f + 0.14f * expandProgress) else 0.18f),
                                        0.38f to (if (colorSwatch == AnisuColorSwatch.WHITE) Color.White else accentColor)
                                            .copy(alpha = if (isBigBox) (0.28f + 0.12f * expandProgress) else 0.22f),
                                        0.78f to (if (colorSwatch == AnisuColorSwatch.WHITE) Color(0xFFD8E4FF) else secondaryAccent)
                                            .copy(alpha = if (isBigBox) (0.18f + 0.08f * expandProgress) else 0.14f),
                                        1.0f to Color.White.copy(alpha = if (isBigBox) (0.14f + 0.10f * expandProgress) else 0.06f)
                                    )
                                }
                            )
                        )
                        // Crisp specular top glass dome reflection
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color.White.copy(alpha = if (isBigBox) (0.38f + 0.16f * expandProgress) else 0.16f),
                                    0.45f to Color.Transparent,
                                    1.0f to Color.White.copy(alpha = 0.08f * expandProgress)
                                )
                            )
                        )
                        // Luminous double-tone glass border rim
                        .border(
                            width = if (isBigBox) (1.35f + 0.45f * expandProgress).dp else 0.9.dp,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = if (isBigBox) (0.68f + 0.22f * expandProgress).coerceAtMost(0.95f) else 0.34f),
                                    accentColor.copy(alpha = if (isBigBox) 0.44f else 0.22f),
                                    Color.White.copy(alpha = if (isBigBox) 0.42f else 0.18f)
                                )
                            ),
                            shape = indicatorShape
                        )
                )

                // Integrated Hikari-style crisp white indicator line anchored inside the bar along the active slot
                if (isHikariStyle) {
                    val lineWidth = (pillWidthDp * 0.44f).coerceIn(22.dp, 36.dp)
                    val lineX = pillStartDp + ((pillWidthDp - lineWidth) / 2f)
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .zIndex(4f)
                            .offset(x = lineX, y = (-4).dp)
                            .width(lineWidth)
                            .height((3f * barScale.coerceIn(0.8f, 1.25f)).dp)
                            .clip(CircleShape)
                            .background(Color.White)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(3f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val activeFocusIndex = if (isDragging) lastHoveredSlot else clampedIndex
                    tabs.forEachIndexed { index, tab ->
                        val selected = index == activeFocusIndex
                        val iconScale by animateFloatAsState(
                            targetValue = when {
                                selected && isDragging -> 1.28f
                                selected -> 1.18f
                                else -> 0.94f
                            },
                            animationSpec = spring(
                                dampingRatio = 0.46f,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "tab_scale_$index"
                        )
                        val iconOffsetY by animateDpAsState(
                            targetValue = when {
                                selected && isDragging -> (-2).dp
                                selected && isHikariStyle -> (-2).dp
                                else -> 0.dp
                            },
                            animationSpec = spring(dampingRatio = 0.52f, stiffness = 420f),
                            label = "tab_lift_$index"
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelectTab(index)
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = when {
                                    isHikariStyle && selected -> Color.White
                                    isHikariStyle -> Color.White.copy(alpha = 0.56f)
                                    selected -> activeIconColor
                                    isLightTheme -> Color(0xFF475569)
                                    else -> Color.White.copy(alpha = 0.64f)
                                },
                                modifier = Modifier
                                    .size(iconSizeDp)
                                    .graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                        translationY = iconOffsetY.toPx()
                                    }
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Frosted glass top bar for Category Grids & Aura Settings sub-pages.
 */
@Composable
fun AnisuFrostedTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    blurSettings: FrostedBlurSettings = FrostedBlurSettings.PixelOsDefault,
    maxTitleLines: Int = Int.MAX_VALUE,
    trailing: @Composable (() -> Unit)? = null
) {
    val colors = KestrelTheme.colors
    val isLight = colors.isLightTheme
    val opacity = if (isLight) 0.99f else (blurSettings.menuSheetOpacityPercent.coerceIn(78, 98) / 100f)
    val baseColor = if (isLight) colors.canvas else Color(0xFF0A0C10)
    val inkColor = if (isLight) colors.textPrimary else Color.White
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = if (isLight) {
                        listOf(
                            baseColor,
                            baseColor.copy(alpha = 0.98f),
                            baseColor.copy(alpha = 0.96f)
                        )
                    } else {
                        listOf(
                            baseColor.copy(alpha = opacity),
                            baseColor.copy(alpha = (opacity * 0.94f).coerceAtLeast(0.86f)),
                            baseColor.copy(alpha = (opacity * 0.80f).coerceAtLeast(0.72f))
                        )
                    }
                )
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f, fill = false),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (onBack != null) {
                    IconButton(onClick = onBack, modifier = Modifier.size(40.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = inkColor
                        )
                    }
                }
                Text(
                    text = title,
                    color = inkColor,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = maxTitleLines,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (trailing != null) {
                trailing()
            }
        }
        if (isLight) {
            HorizontalDivider(
                color = colors.borderSubtle,
                thickness = 0.75.dp,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}
