// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.player

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kestrel.core.designsystem.parseAccentHex
import com.kestrel.core.icons.CustomVectorIconCanvas
import com.kestrel.core.preferences.GestureMeterSkin
import com.kestrel.core.preferences.TimelineRailStyle
import com.kestrel.core.preferences.rememberCinemaConsoleConfig
import com.kestrel.domain.model.ContentAdvisoryItem
import com.kestrel.domain.model.PlayerCustomizationSettings
import com.kestrel.domain.model.PlayerIconSlot
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Renders either the user's custom drawn/library vector icon for [slot] or [fallbackIcon],
 * automatically applying [customization.iconScale] and [customization.iconColorHex].
 */
@Composable
fun CustomPlayerSlotIcon(
    slot: PlayerIconSlot,
    fallbackIcon: ImageVector,
    contentDescription: String?,
    customization: PlayerCustomizationSettings,
    baseSize: Dp,
    defaultTint: Color = Color.White,
    modifier: Modifier = Modifier
) {
    val scaledSize = (baseSize.value * customization.iconScale).coerceIn(14f, 64f).dp
    val tint = if (customization.iconColorHex.isNotBlank()) {
        parseAccentHex(customization.iconColorHex, defaultTint)
    } else {
        defaultTint
    }
    val customIcon = customization.customIcons[slot]
    if (customIcon != null) {
        CustomVectorIconCanvas(
            icon = customIcon,
            tint = tint,
            modifier = modifier.size(scaledSize)
        )
    } else {
        Icon(
            imageVector = fallbackIcon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = modifier.size(scaledSize)
        )
    }
}

/**
 * Vertical Luminance / Acoustic Gesture Meter honoring Kestrel Cinema Console's [GestureMeterSkin]
 * (Kestrel Capsule / Glass Meter / Whisper Line) + active skin accent + 200% booster badge.
 */
@Composable
fun CustomSideBarMeter(
    slot: PlayerIconSlot,
    fallbackIcon: ImageVector,
    level: Float,
    customization: PlayerCustomizationSettings,
    defaultAccent: Color,
    modifier: Modifier = Modifier,
    maxLevel: Float = 1f
) {
    val cinemaConfig = rememberCinemaConsoleConfig()
    val safeMax = maxLevel.coerceAtLeast(1f)
    val clampedLevel = level.coerceIn(0f, safeMax)
    val clamped = (clampedLevel / safeMax).coerceIn(0f, 1f)
    val isBoosted = clampedLevel > 1.005f
    val skinAccent = Color(cinemaConfig.resolvedAccentHex())
    val baseBarColor = if (customization.sideBarColorHex.isNotBlank()) {
        parseAccentHex(customization.sideBarColorHex, skinAccent)
    } else {
        skinAccent
    }
    val barColor = if (isBoosted) Color(0xFFF59E0B) else baseBarColor

    val containerModifier = when (cinemaConfig.gestureMeterSkin) {
        GestureMeterSkin.KESTREL_CAPSULE -> modifier
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xCC181324))
            .border(1.dp, barColor.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
            .padding(horizontal = 10.dp, vertical = 12.dp)
        GestureMeterSkin.GLASS_PILL -> modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.16f))
            .border(1.dp, Color.White.copy(alpha = 0.32f), RoundedCornerShape(18.dp))
            .padding(horizontal = 10.dp, vertical = 12.dp)
        GestureMeterSkin.WHISPER_BAR -> modifier.padding(horizontal = 4.dp, vertical = 6.dp)
    }

    Column(
        modifier = containerModifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CustomPlayerSlotIcon(
            slot = slot,
            fallbackIcon = fallbackIcon,
            contentDescription = slot.displayName,
            customization = customization,
            baseSize = 19.dp,
            defaultTint = if (cinemaConfig.gestureMeterSkin == GestureMeterSkin.KESTREL_CAPSULE) barColor else Color.White
        )
        Canvas(modifier = Modifier.size(width = 24.dp, height = 152.dp)) {
            val cx = size.width / 2f
            val topY = 8.dp.toPx()
            val botY = size.height - 8.dp.toPx()
            val span = (botY - topY).coerceAtLeast(1f)
            val thumbY = botY - clamped * span

            when (cinemaConfig.gestureMeterSkin) {
                GestureMeterSkin.KESTREL_CAPSULE -> {
                    val w = 10.dp.toPx()
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.18f),
                        topLeft = Offset(cx - w / 2f, topY),
                        size = Size(w, span),
                        cornerRadius = CornerRadius(w / 2f)
                    )
                    drawRoundRect(
                        color = barColor,
                        topLeft = Offset(cx - w / 2f, thumbY),
                        size = Size(w, botY - thumbY),
                        cornerRadius = CornerRadius(w / 2f)
                    )
                    drawCircle(color = Color.White, radius = 6.dp.toPx(), center = Offset(cx, thumbY))
                }
                GestureMeterSkin.GLASS_PILL -> {
                    val w = 6.dp.toPx()
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.25f),
                        topLeft = Offset(cx - w / 2f, topY),
                        size = Size(w, span),
                        cornerRadius = CornerRadius(w / 2f)
                    )
                    drawRoundRect(
                        color = Color.White,
                        topLeft = Offset(cx - w / 2f, thumbY),
                        size = Size(w, botY - thumbY),
                        cornerRadius = CornerRadius(w / 2f)
                    )
                }
                GestureMeterSkin.WHISPER_BAR -> {
                    drawLine(
                        color = Color.White.copy(alpha = 0.28f),
                        start = Offset(cx, topY),
                        end = Offset(cx, botY),
                        strokeWidth = 2.8.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = barColor,
                        start = Offset(cx, thumbY),
                        end = Offset(cx, botY),
                        strokeWidth = 3.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawCircle(color = barColor, radius = 4.5.dp.toPx(), center = Offset(cx, thumbY))
                }
            }
        }
        Text(
            text = "${(clampedLevel * 100f).roundToInt()}%",
            fontSize = 11.sp,
            fontWeight = if (isBoosted) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = if (isBoosted) Color(0xFFFBBF24) else Color.White.copy(alpha = 0.9f)
        )
        if (isBoosted) {
            Text(
                text = "BOOST",
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.8.sp,
                color = Color(0xFFFBBF24)
            )
        }
    }
}

/**
 * Interactive seekbar honoring Kestrel Cinema Console's [TimelineRailStyle]
 * (Pulse Wave / Material Bar / Pill Rail / Hairline Glow), [CinemaConsoleConfig.forceCustomTimelineRail],
 * active Overlay Skin / JSON Skin Blueprint accent, and [CinemaConsoleConfig.liveFrameScrubPreview].
 */
@Composable
fun CustomPlayerProgressBar(
    progress: Float,
    customization: PlayerCustomizationSettings,
    defaultAccent: Color,
    onSeekFraction: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val cinemaConfig = rememberCinemaConsoleConfig()
    val railStyle = cinemaConfig.resolvedTimelineStyle()
    val clamped = progress.coerceIn(0f, 1f)
    val skinAccent = Color(cinemaConfig.resolvedAccentHex())
    val activeColor = if (customization.accentColorHex.isNotBlank()) {
        parseAccentHex(customization.accentColorHex, skinAccent)
    } else {
        skinAccent
    }

    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFrac by remember { mutableFloatStateOf(clamped) }

    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        if (isScrubbing && cinemaConfig.liveFrameScrubPreview) {
            Box(
                modifier = Modifier
                    .padding(bottom = 4.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xDD171324))
                    .border(1.dp, activeColor.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "Scrub ${(scrubFrac * 100f).roundToInt()}%",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .pointerInput(Unit) {
                    detectTapGestures { pos ->
                        if (size.width > 0) {
                            val f = (pos.x / size.width).coerceIn(0f, 1f)
                            scrubFrac = f
                            onSeekFraction(f)
                        }
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { pos ->
                            isScrubbing = true
                            if (size.width > 0) scrubFrac = (pos.x / size.width).coerceIn(0f, 1f)
                        },
                        onDragEnd = { isScrubbing = false },
                        onDragCancel = { isScrubbing = false },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            if (size.width > 0) {
                                val f = (change.position.x / size.width).coerceIn(0f, 1f)
                                scrubFrac = f
                                onSeekFraction(f)
                            }
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxWidth().height(20.dp)) {
                val y = size.height / 2f
                val activeX = size.width * (if (isScrubbing) scrubFrac else clamped)

                when (railStyle) {
                    TimelineRailStyle.PULSE_WAVE -> {
                        drawLine(
                            color = Color.White.copy(alpha = 0.24f),
                            start = Offset(activeX, y),
                            end = Offset(size.width, y),
                            strokeWidth = 3.5.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        val wavePath = Path().apply {
                            moveTo(0f, y)
                            var x = 0f
                            val amp = 3.6.dp.toPx()
                            while (x <= activeX) {
                                val wy = y + sin((x / 20f) * PI).toFloat() * amp
                                lineTo(x, wy)
                                x += 4f
                            }
                        }
                        drawPath(
                            path = wavePath,
                            color = activeColor,
                            style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                        )
                        drawCircle(color = activeColor, radius = 6.dp.toPx(), center = Offset(activeX, y))
                    }
                    TimelineRailStyle.MATERIAL_TRACK -> {
                        drawLine(
                            color = Color.White.copy(alpha = 0.26f),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 5.5.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = activeColor,
                            start = Offset(0f, y),
                            end = Offset(activeX, y),
                            strokeWidth = 5.5.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawRoundRect(
                            color = Color.White,
                            topLeft = Offset(activeX - 2.5.dp.toPx(), y - 8.dp.toPx()),
                            size = Size(5.dp.toPx(), 16.dp.toPx()),
                            cornerRadius = CornerRadius(2.5.dp.toPx())
                        )
                    }
                    TimelineRailStyle.CAPSULE_RAIL -> {
                        val h = 9.dp.toPx()
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.22f),
                            topLeft = Offset(0f, y - h / 2f),
                            size = Size(size.width, h),
                            cornerRadius = CornerRadius(h / 2f)
                        )
                        drawRoundRect(
                            brush = Brush.horizontalGradient(listOf(activeColor, Color.White.copy(alpha = 0.9f))),
                            topLeft = Offset(0f, y - h / 2f),
                            size = Size(activeX.coerceAtLeast(h), h),
                            cornerRadius = CornerRadius(h / 2f)
                        )
                    }
                    TimelineRailStyle.HAIRLINE_GLOW -> {
                        drawLine(
                            color = Color.White.copy(alpha = 0.25f),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 2.4.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = Color.White,
                            start = Offset(0f, y),
                            end = Offset(activeX, y),
                            strokeWidth = 2.8.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawCircle(color = activeColor.copy(alpha = 0.4f), radius = 8.dp.toPx(), center = Offset(activeX, y))
                        drawCircle(color = Color.White, radius = 4.5.dp.toPx(), center = Offset(activeX, y))
                    }
                }
            }
        }
    }
}

/**
 * Top-left Content Advisory rating overlay (vertical white accent line + bold category · muted severity).
 */
@Composable
fun ContentAdvisoryOverlay(
    items: List<ContentAdvisoryItem>,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return
    Row(
        modifier = modifier.padding(horizontal = 24.dp, vertical = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height((items.size * 24).dp)
                .background(Color.White)
        )
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            items.forEach { advisory ->
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Bold)) {
                            append(advisory.category)
                        }
                        withStyle(SpanStyle(color = Color.White.copy(alpha = 0.70f), fontWeight = FontWeight.Normal)) {
                            append(" · ${advisory.severity}")
                        }
                    },
                    fontSize = 14.sp
                )
            }
        }
    }
}
