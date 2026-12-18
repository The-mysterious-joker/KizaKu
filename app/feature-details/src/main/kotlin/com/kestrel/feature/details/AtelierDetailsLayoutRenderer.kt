// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.details

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Theaters
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.kestrel.core.R
import com.kestrel.core.designsystem.atelierIconShapeFor
import com.kestrel.core.designsystem.computeOnAccent
import com.kestrel.core.designsystem.rememberAtelierAccentColor
import com.kestrel.core.preferences.AtelierDetailBackdropSource
import com.kestrel.core.preferences.AtelierDetailBlurScope
import com.kestrel.core.preferences.AtelierDetailBlurStyle
import com.kestrel.core.preferences.AtelierDetailBlurTint
import com.kestrel.core.preferences.DetailStudioElementId
import com.kestrel.core.preferences.KestrelAtelierStore
import com.kestrel.domain.model.AnisuUiRedesignSettings
import com.kestrel.domain.model.MediaDetails
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Runtime renderer for the Detail Page Edit Studio (TitleStageStudioPage).
 * Reads persisted DetailStudioPlacement coordinates and Backdrop Blur/Scope/Tint/OLED settings
 * from KestrelAtelierStore and renders interactive Details Page elements directly at user-chosen
 * positions inside AnisuStreamingDetailsScreen.
 */
@Composable
fun AtelierDetailsBackdropLayer(
    details: MediaDetails,
    settings: AnisuUiRedesignSettings,
    modifier: Modifier = Modifier
) {
    val atelier by KestrelAtelierStore.state.collectAsStateWithLifecycle()
    val stage = atelier.titleStage
    val accent = rememberAtelierAccentColor(settings)

    val imageUrl = when (stage.backdropSource) {
        AtelierDetailBackdropSource.COVER -> details.backdropUrl?.takeIf { it.isNotBlank() } ?: details.posterUrl
        AtelierDetailBackdropSource.POSTER -> details.posterUrl?.takeIf { it.isNotBlank() } ?: details.backdropUrl
    }

    val configuredBlur = stage.blurAmountPx.coerceIn(0, 40).toFloat()
    val blurDp = when (stage.blurStyle) {
        AtelierDetailBlurStyle.GAUSSIAN -> (configuredBlur * atelier.canvasDock.blurMultiplier).coerceIn(0f, 36f).dp
        AtelierDetailBlurStyle.PRISM_AURORA -> ((configuredBlur + 6f) * atelier.canvasDock.blurMultiplier).coerceIn(0f, 44f).dp
    }
    val brightnessAlpha = (stage.backdropBrightnessPercent.coerceIn(20, 100) / 100f)
    val baseColor = if (stage.oledDetails || atelier.chroma.oledBlack) Color.Black else Color(0xFF0A0D14)

    Box(modifier = modifier.fillMaxSize().background(baseColor)) {
        val imageModifier = when (stage.blurScope) {
            AtelierDetailBlurScope.HEADER_ONLY -> Modifier
                .fillMaxWidth()
                .height(340.dp)
                .then(if (blurDp > 0.dp) Modifier.blur(blurDp) else Modifier)
            AtelierDetailBlurScope.FULL_SCREEN,
            AtelierDetailBlurScope.GRADIENT -> Modifier
                .fillMaxSize()
                .then(if (blurDp > 0.dp) Modifier.blur(blurDp) else Modifier)
        }

        if (!imageUrl.isNullOrBlank()) {
            AsyncImage(
                model = imageUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = brightnessAlpha,
                modifier = imageModifier
            )
        } else {
            Image(
                painter = painterResource(id = R.drawable.kestrel_sky_backdrop),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = brightnessAlpha,
                modifier = imageModifier
            )
        }

        // Natural vs Tinted blur glaze
        if (stage.blurTint == AtelierDetailBlurTint.TINTED || stage.usePosterColor) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                accent.copy(alpha = 0.24f),
                                baseColor.copy(alpha = if (stage.blurScope == AtelierDetailBlurScope.FULL_SCREEN) 0.56f else 0.88f),
                                baseColor
                            )
                        )
                    )
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.30f),
                                baseColor.copy(alpha = 0.85f),
                                baseColor
                            )
                        )
                    )
            )
        }
    }
}

/**
 * Interactive Detail Page Stage that renders every control at the exact coordinates
 * the user dragged in Title Stage Studio -> Detail Page Edit Studio.
 */
@Composable
fun AtelierCustomDetailsStage(
    details: MediaDetails,
    settings: AnisuUiRedesignSettings,
    isSavedInWatchlist: Boolean,
    isNotified: Boolean,
    episodeLabels: List<String>,
    onPlay: () -> Unit,
    onToggleWatchlist: () -> Unit,
    onDownload: () -> Unit,
    onOpenTrailer: () -> Unit,
    onToggleNotify: () -> Unit,
    onShare: () -> Unit,
    onOpenWeb: () -> Unit,
    onSelectEpisodeIndex: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val atelier by KestrelAtelierStore.state.collectAsStateWithLifecycle()
    val stage = atelier.titleStage
    val accent = rememberAtelierAccentColor(settings)
    val onAccent = computeOnAccent(accent)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(540.dp)
            .padding(horizontal = 6.dp)
    ) {
        val stageW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val stageH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val density = androidx.compose.ui.platform.LocalDensity.current

        stage.placements.values
            .filter { it.visible }
            .forEach { placement ->
                val xPx = (placement.xFraction.coerceIn(0f, 0.88f) * stageW).roundToInt()
                val yPx = (placement.yFraction.coerceIn(0f, 0.90f) * stageH).roundToInt()
                val widthDp = with(density) { (placement.widthFraction.coerceIn(0.18f, 0.96f) * stageW).toDp() }
                val radiusDp = (16f * atelier.canvasDock.radiusMultiplier).coerceIn(8f, 24f).dp

                Box(
                    modifier = Modifier
                        .offset { IntOffset(xPx, yPx) }
                        .width(widthDp)
                        .graphicsLayer {
                            scaleX = placement.scale
                            scaleY = placement.scale
                        }
                ) {
                    when (placement.id) {
                        DetailStudioElementId.SCORE_BADGE -> {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(radiusDp))
                                    .background(Color.Black.copy(alpha = 0.62f))
                                    .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(radiusDp))
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Star, null, tint = accent, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = details.rating?.let { String.format(Locale.US, "%.1f", it) } ?: "8.8",
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        DetailStudioElementId.TRAILER_BUTTON -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(radiusDp))
                                    .background(Color.White.copy(alpha = 0.14f))
                                    .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(radiusDp))
                                    .clickable(onClick = onOpenTrailer)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Theaters, null, tint = Color.White, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Trailer", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        DetailStudioElementId.TITLE_SYNOPSIS -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(radiusDp))
                                    .background(Color.Black.copy(alpha = 0.45f))
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = details.title,
                                    color = Color.White,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!details.plot.isNullOrBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = details.plot.orEmpty(),
                                        color = Color.White.copy(alpha = 0.78f),
                                        fontSize = 12.sp,
                                        lineHeight = 16.sp,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        DetailStudioElementId.PLAY_BUTTON -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                                    .clip(RoundedCornerShape(radiusDp))
                                    .background(accent)
                                    .clickable(onClick = onPlay)
                                    .padding(horizontal = 14.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.PlayArrow,
                                    null,
                                    tint = onAccent,
                                    modifier = Modifier.size(stage.actionIconSizeDp.coerceIn(16, 28).dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Watch Now", color = onAccent, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        DetailStudioElementId.WATCHLIST_BUTTON -> {
                            val actionShape = atelierIconShapeFor(stage.actionIconShape)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                                    .clip(actionShape)
                                    .background(if (isSavedInWatchlist) accent.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.13f))
                                    .border(1.dp, Color.White.copy(alpha = 0.18f), actionShape)
                                    .clickable(onClick = onToggleWatchlist),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isSavedInWatchlist) Icons.Rounded.BookmarkAdded else Icons.Rounded.BookmarkAdd,
                                    contentDescription = "Watchlist",
                                    tint = if (isSavedInWatchlist) accent else Color.White,
                                    modifier = Modifier.size(stage.actionIconSizeDp.coerceIn(16, 28).dp)
                                )
                            }
                        }

                        DetailStudioElementId.DOWNLOAD_BUTTON -> {
                            val actionShape = atelierIconShapeFor(stage.actionIconShape)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                                    .clip(actionShape)
                                    .background(Color.White.copy(alpha = 0.13f))
                                    .border(1.dp, Color.White.copy(alpha = 0.18f), actionShape)
                                    .clickable(onClick = onDownload),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.Download,
                                    "Download",
                                    tint = Color.White,
                                    modifier = Modifier.size(stage.actionIconSizeDp.coerceIn(16, 28).dp)
                                )
                            }
                        }

                        DetailStudioElementId.SPECS_GRID -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(radiusDp))
                                    .background(Color.Black.copy(alpha = 0.50f))
                                    .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(radiusDp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                SpecBadgeItem("Year", details.year?.toString() ?: "—")
                                SpecBadgeItem("Status", details.showStatus ?: "Ongoing")
                                SpecBadgeItem("Type", details.type.name)
                                SpecBadgeItem("Genres", details.tags.firstOrNull() ?: "Anime")
                            }
                        }

                        DetailStudioElementId.UTILITY_BAR -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(radiusDp))
                                    .background(Color.Black.copy(alpha = 0.48f))
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                StageUtilityAction(
                                    icon = if (isNotified) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsNone,
                                    label = "Alert",
                                    tint = if (isNotified) accent else Color.White,
                                    onClick = onToggleNotify
                                )
                                StageUtilityAction(Icons.Rounded.Share, "Share", Color.White, onShare)
                                StageUtilityAction(Icons.Rounded.Language, "Web", Color.White, onOpenWeb)
                            }
                        }

                        DetailStudioElementId.EPISODES_SECTION -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val labels = episodeLabels.ifEmpty { listOf("EP 1", "EP 2", "EP 3", "EP 4") }
                                labels.take(12).forEachIndexed { idx, epLabel ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color.Black.copy(alpha = 0.56f))
                                            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
                                            .clickable { onSelectEpisodeIndex(idx) }
                                            .padding(horizontal = 14.dp, vertical = 9.dp)
                                    ) {
                                        Text(epLabel, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
    }
}

@Composable
private fun SpecBadgeItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = Color.White.copy(alpha = 0.50f), fontSize = 10.sp)
        Text(value, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun StageUtilityAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(5.dp))
        Text(label, color = tint, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}
