// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.core.designsystem

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kestrel.domain.model.AnisuColorSwatch
import com.kestrel.domain.model.AnisuUiRedesignSettings
import com.kestrel.domain.model.FrostedBlurSettings

/**
 * Core-level (module-agnostic) Aura / Appearance style resolver.
 *
 * Screens outside `feature-settings` (home drawer, anime news, subtitle sheet, theme sync primitives)
 * resolve the active Appearance theme through this API. The Settings hub provides the live
 * [AnisuUiRedesignSettings] through [LocalKestrelAuraSettings]; outside the hub the style falls back
 * to the active [KestrelTheme] colors.
 */
val LocalKestrelAuraSettings = compositionLocalOf<AnisuUiRedesignSettings?> { null }

@Immutable
data class AuraResolvedStyle(
    val settings: AnisuUiRedesignSettings,
    val accent: Color,
    val accentSecondary: Color,
    val onAccent: Color,
    val backgroundPrimary: Color,
    val blurSettings: FrostedBlurSettings,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val divider: Color,
    val isInsideAuraHost: Boolean
)

@Composable
fun rememberAuraResolvedStyle(): AuraResolvedStyle {
    val provided = LocalKestrelAuraSettings.current
    val outer = KestrelTheme.colors
    val isLight = outer.isLightTheme
    val whiteOnLight = isLight && provided?.colorSwatch == AnisuColorSwatch.WHITE
    val accent = if (whiteOnLight) Color(0xFF0F172A) else provided?.colorSwatch?.primaryColor() ?: outer.accent
    val accentSecondary = if (whiteOnLight) Color(0xFF334155) else provided?.colorSwatch?.secondaryColor() ?: outer.accent
    val onAccent = if (whiteOnLight) Color.White else provided?.colorSwatch?.onPrimaryColor() ?: outer.onAccent
    return AuraResolvedStyle(
        settings = provided ?: AnisuUiRedesignSettings(amoledBlack = outer.amoledBlack),
        accent = accent,
        accentSecondary = accentSecondary,
        onAccent = onAccent,
        backgroundPrimary = outer.canvas,
        blurSettings = provided?.frostedBlur ?: FrostedBlurSettings.PixelOsDefault,
        textPrimary = if (isLight) outer.textPrimary else Color.White,
        textSecondary = if (isLight) outer.textSecondary else Color.White.copy(alpha = 0.66f),
        textMuted = if (isLight) outer.textMuted else Color.White.copy(alpha = 0.48f),
        divider = if (isLight) outer.borderSubtle else Color.White.copy(alpha = 0.08f),
        isInsideAuraHost = provided != null
    )
}

@Composable
fun AuraSectionLabel(text: String) {
    Text(
        text = text,
        color = KestrelTheme.colors.textMuted,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.9.sp,
        modifier = Modifier.padding(start = 6.dp, bottom = 6.dp)
    )
}
