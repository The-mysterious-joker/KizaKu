// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.core.designsystem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kestrel.core.preferences.AtelierIconShape
import com.kestrel.domain.model.FrostedBlurSettings
import kotlin.math.cos
import kotlin.math.sin

/** Parses #RRGGBB / #AARRGGBB (with or without '#'); returns null when the text is not a valid hex colour. */
fun parseHexColorOrNull(hex: String): Color? {
    val clean = hex.trim().removePrefix("#")
    if (clean.length != 6 && clean.length != 8) return null
    val value = clean.toLongOrNull(16) ?: return null
    val argb = if (clean.length == 6) (0xFF000000L or value) else value
    return Color(argb)
}

/** Shared Compose [Shape] mapper for all 14 Kizaku Forge icon container shapes. */
fun atelierIconShapeFor(shape: AtelierIconShape): Shape = when (shape) {
    AtelierIconShape.CIRCLE -> CircleShape
    AtelierIconShape.SQUIRCLE -> RoundedCornerShape(13.dp)
    AtelierIconShape.SOFT_SQUARE -> RoundedCornerShape(8.dp)
    AtelierIconShape.DIAMOND -> GenericShape { size, _ ->
        moveTo(size.width / 2f, 0f)
        lineTo(size.width, size.height / 2f)
        lineTo(size.width / 2f, size.height)
        lineTo(0f, size.height / 2f)
        close()
    }
    AtelierIconShape.HEXAGON -> atelierPolygonShape(6)
    AtelierIconShape.OCTAGON -> atelierPolygonShape(8)
    AtelierIconShape.LEAF -> RoundedCornerShape(topStart = 18.dp, topEnd = 4.dp, bottomStart = 4.dp, bottomEnd = 18.dp)
    AtelierIconShape.DROPLET -> RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 4.dp)
    AtelierIconShape.PILL_HORIZONTAL -> RoundedCornerShape(50)
    AtelierIconShape.PILL_VERTICAL -> RoundedCornerShape(42)
    AtelierIconShape.ARCH -> RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
    AtelierIconShape.CLOVER -> RoundedCornerShape(16.dp)
    AtelierIconShape.SHIELD -> CutCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp, topStart = 6.dp, topEnd = 6.dp)
    AtelierIconShape.BEVEL -> CutCornerShape(9.dp)
}

private fun atelierPolygonShape(sides: Int): Shape = GenericShape { size, _ ->
    val cx = size.width / 2f
    val cy = size.height / 2f
    val r = minOf(cx, cy)
    for (i in 0 until sides) {
        val angle = (2.0 * Math.PI * i / sides) - Math.PI / 2.0
        val x = (cx + r * cos(angle)).toFloat()
        val y = (cy + r * sin(angle)).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

/**
 * Frosted top bar with a subtitle line (overload of the existing [AnisuFrostedTopBar]; the
 * subtitle is mandatory here so calls without a subtitle keep resolving to the original).
 */
@Composable
fun AnisuFrostedTopBar(
    title: String,
    subtitle: String?,
    onBack: (() -> Unit)? = null,
    blurSettings: FrostedBlurSettings = FrostedBlurSettings.PixelOsDefault,
    trailing: @Composable (() -> Unit)? = null
) {
    val colors = KestrelTheme.colors
    val isLight = colors.isLightTheme
    val opacity = (blurSettings.menuSheetOpacityPercent.coerceIn(78, 98) / 100f)
    val baseColor = if (isLight) colors.canvas else Color(0xFF0A0C10)
    val inkPrimary = if (isLight) colors.textPrimary else Color.White
    val inkSecondary = if (isLight) colors.textSecondary else Color.White.copy(alpha = 0.66f)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        baseColor.copy(alpha = opacity),
                        baseColor.copy(alpha = (opacity * 0.94f).coerceAtLeast(0.86f)),
                        baseColor.copy(alpha = (opacity * 0.80f).coerceAtLeast(0.72f))
                    )
                )
            )
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (onBack != null) {
                    IconButton(onClick = onBack, modifier = Modifier.size(40.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = inkPrimary
                        )
                    }
                }
                Column {
                    Text(
                        text = title,
                        color = inkPrimary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            color = inkSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }
            if (trailing != null) {
                trailing()
            }
        }
    }
}
