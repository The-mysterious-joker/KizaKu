// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.manga

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import com.kestrel.core.designsystem.KestrelColorTokens
import com.kestrel.core.designsystem.KestrelTheme
import com.kestrel.core.designsystem.computeOnAccent
import com.kestrel.domain.model.AppThemeMode

/**
 * Resolves Kestrel's intended non-purple theme tokens for all Manga and Novel screens
 * (Home, Provider Browsing, Details, Manga Reader, Novel Reader, and Translation sheets).
 *
 * Guarantees zero purple/violet/plum highlights, gradients, backgrounds, focus effects,
 * or reader controls while staying faithful to Kestrel's active light/dark/AMOLED theme.
 */
@Composable
internal fun rememberMangaThemeColors(): KestrelColorTokens {
    val base = KestrelTheme.colors
    return remember(base) {
        val isPurpleMode = base.themeMode == AppThemeMode.PURPLE
        val isPurpleAccent = isPurpleHue(base.accent)
        val isWhiteAccentOnLight = base.isLightTheme &&
            base.accent.red > 0.85f &&
            base.accent.green > 0.85f &&
            base.accent.blue > 0.85f
        if (!isPurpleMode && !isPurpleAccent && !isWhiteAccentOnLight) {
            base
        } else {
            val cleanAccent = if (base.isLightTheme) Color(0xFF0F172A) else Color(0xFFF5F5F7)
            val cleanOnAccent = computeOnAccent(cleanAccent)
            base.copy(
                canvas = if (isPurpleMode) Color(0xFF000000) else base.canvas,
                surfaceLow = if (isPurpleMode) Color(0xFF111216) else base.surfaceLow,
                surface = if (isPurpleMode) Color(0xFF181920) else base.surface,
                surfaceHigh = if (isPurpleMode) Color(0xFF22242E) else base.surfaceHigh,
                borderSubtle = if (isPurpleMode) Color(0xFF262834) else base.borderSubtle,
                borderStrong = if (isPurpleMode) Color(0xFF3A3E50) else base.borderStrong,
                textPrimary = if (isPurpleMode) Color(0xFFF5F5F7) else base.textPrimary,
                textSecondary = if (isPurpleMode) Color(0xFFA0A4B4) else base.textSecondary,
                textMuted = if (isPurpleMode) Color(0xFF6B7082) else base.textMuted,
                accent = cleanAccent,
                onAccent = cleanOnAccent,
                accentDim = cleanAccent.copy(alpha = 0.16f),
                accentBorder = cleanAccent.copy(alpha = 0.45f),
                accentAmber = cleanAccent,
                accentAmberDim = cleanAccent.copy(alpha = 0.20f),
                themeMode = if (isPurpleMode) AppThemeMode.BLACK else base.themeMode
            )
        }
    }
}

private fun isPurpleHue(color: Color): Boolean {
    val r = color.red
    val g = color.green
    val b = color.blue
    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)
    val delta = max - min
    if (delta < 0.08f) return false
    val hue = when (max) {
        r -> 60f * (((g - b) / delta) % 6f)
        g -> 60f * (((b - r) / delta) + 2f)
        else -> 60f * (((r - g) / delta) + 4f)
    }.let { if (it < 0f) it + 360f else it }
    // Detect violet / purple / lavender / magenta range (250°..315°)
    return hue in 250f..315f
}
