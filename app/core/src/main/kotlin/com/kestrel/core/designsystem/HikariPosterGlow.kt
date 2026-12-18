// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.core.designsystem

import android.graphics.Color as AndroidColor
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Normalizes a sampled poster color for Hikari-style soft outer poster illumination:
 * - Preserves authentic warm/cool tones from the poster artwork.
 * - Filters out unintended artificial purple/magenta glow artifacts unless strongly native,
 *   shifting neutral or clipped hues toward a balanced soft warm-slate/amber ambient tone.
 */
internal fun sanitizeHikariGlowColor(
    sampled: Color?,
    isLightTheme: Boolean
): Color {
    if (sampled == null || sampled == Color.Transparent) {
        return if (isLightTheme) Color(0xFF475569) else Color(0xFF94A3B8)
    }
    val hsv = FloatArray(3)
    AndroidColor.colorToHSV(sampled.toArgb(), hsv)
    val hue = hsv[0]
    val sat = hsv[1]
    val bri = hsv[2]

    // Avoid unintended purple/magenta tint (255..325 deg) unless it's genuinely deep artwork color;
    // shift mild/artificial violet drift toward clean cool slate-cyan or warm ivory.
    if (hue in 252f..325f && sat < 0.72f) {
        hsv[0] = 208f
        hsv[1] = (sat * 0.55f).coerceIn(0.14f, 0.42f)
    } else {
        hsv[1] = sat.coerceIn(0.12f, 0.62f)
    }
    hsv[2] = if (isLightTheme) bri.coerceIn(0.32f, 0.62f) else bri.coerceIn(0.48f, 0.84f)
    return Color(AndroidColor.HSVToColor(hsv))
}

/**
 * Extracts and smoothly animates the Hikari-style highlighted poster glow color around a poster.
 * Lightweight: reads cached 36x36 thumbnails via [PosterColorExtractor] off the main thread.
 */
@Composable
fun rememberHikariPosterGlowColor(
    imageUrl: String?,
    enabled: Boolean,
    headers: Map<String, String> = emptyMap(),
    fallbackImageUrl: String? = null
): State<Color> {
    val context = LocalContext.current
    val isLightTheme = KestrelTheme.colors.isLightTheme
    val defaultNeutral = remember(isLightTheme) {
        if (isLightTheme) Color(0xFF475569) else Color(0xFFCBD5E1)
    }

    var targetColor by remember(imageUrl, fallbackImageUrl, enabled, isLightTheme) {
        mutableStateOf(
            if (enabled) {
                val cached = PosterColorExtractor.getCached(imageUrl)
                    ?: PosterColorExtractor.getCached(fallbackImageUrl)
                sanitizeHikariGlowColor(cached, isLightTheme)
            } else {
                Color.Transparent
            }
        )
    }

    LaunchedEffect(imageUrl, fallbackImageUrl, headers, enabled, isLightTheme) {
        if (!enabled) {
            targetColor = Color.Transparent
            return@LaunchedEffect
        }
        if (imageUrl.isNullOrBlank() && fallbackImageUrl.isNullOrBlank()) {
            targetColor = defaultNeutral
            return@LaunchedEffect
        }
        val extracted = PosterColorExtractor.extractDominantColor(
            context = context,
            imageUrl = imageUrl,
            headers = headers,
            fallbackImageUrl = fallbackImageUrl
        )
        targetColor = sanitizeHikariGlowColor(extracted, isLightTheme)
    }

    return animateColorAsState(
        targetValue = targetColor,
        animationSpec = tween(durationMillis = 360),
        label = "hikari_poster_glow_color"
    )
}

/**
 * Draws a smooth, lightweight soft ambient halo *around* a poster container without tinting or
 * obscuring the artwork inside, inspired by Hikari highlighted posters.
 */
fun Modifier.hikariPosterGlow(
    glowColor: Color,
    cornerRadius: Dp = 14.dp,
    enabled: Boolean = true,
    intensity: Float = 1f
): Modifier {
    if (!enabled || glowColor == Color.Transparent || glowColor.alpha <= 0.01f) {
        return this
    }
    return this.drawBehind {
        val alphaScale = intensity.coerceIn(0.4f, 1.35f)
        val outerSpread = 12.dp.toPx()
        val midSpread = 6.dp.toPx()
        val cornerPx = cornerRadius.toPx()

        // Outer soft radial ambient bloom behind & around the poster bounds
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    glowColor.copy(alpha = (0.30f * alphaScale).coerceAtMost(0.40f)),
                    glowColor.copy(alpha = (0.12f * alphaScale).coerceAtMost(0.18f)),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.5f, size.height * 0.54f),
                radius = (maxOf(size.width, size.height) * 0.72f) + outerSpread
            ),
            radius = (maxOf(size.width, size.height) * 0.72f) + outerSpread,
            center = Offset(size.width * 0.5f, size.height * 0.54f)
        )

        // Subtle outer soft-edge contour halo strictly around the poster perimeter
        drawRoundRect(
            color = glowColor.copy(alpha = (0.16f * alphaScale).coerceAtMost(0.24f)),
            topLeft = Offset(-midSpread, -midSpread),
            size = Size(size.width + midSpread * 2f, size.height + midSpread * 2f),
            cornerRadius = CornerRadius(cornerPx + midSpread, cornerPx + midSpread)
        )
        drawRoundRect(
            color = glowColor.copy(alpha = (0.24f * alphaScale).coerceAtMost(0.32f)),
            topLeft = Offset(-2.dp.toPx(), -2.dp.toPx()),
            size = Size(size.width + 4.dp.toPx(), size.height + 4.dp.toPx()),
            cornerRadius = CornerRadius(cornerPx + 2.dp.toPx(), cornerPx + 2.dp.toPx())
        )
    }
}
