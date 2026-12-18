// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.settings.atelier

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CropLandscape
import androidx.compose.material.icons.rounded.FeaturedVideo
import com.kestrel.core.designsystem.KestrelTheme
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.PhotoSizeSelectLarge
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.kestrel.core.R
import com.kestrel.core.designsystem.AnisuFrostedTopBar
import com.kestrel.core.designsystem.WithoutPlatformOverscroll
import com.kestrel.core.designsystem.rememberAtelierAccentColor
import com.kestrel.core.designsystem.rememberKestrelImageRequest
import com.kestrel.core.preferences.AtelierCardPreset
import com.kestrel.core.preferences.AtelierPosterAspectRatio
import com.kestrel.core.preferences.KestrelAtelierStore
import com.kestrel.core.preferences.PosterShowcaseConfig
import com.kestrel.domain.model.AnisuUiRedesignSettings
import com.kestrel.domain.model.CatalogRow
import com.kestrel.domain.model.MediaSummary
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Poster Frame Tuner:
 * Live preview pulling real posters directly from the user's active Provider catalogRows.
 * Every adjustment (5 presets, card scale %, 16:9 landscape cards, aspect ratio, title lines,
 * badges) updates live both here and across Kestrel's Home screen.
 */
@Composable
fun PosterShowcaseTunerPage(
    settings: AnisuUiRedesignSettings,
    catalogRows: List<CatalogRow>,
    activeProviderName: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val atelier by KestrelAtelierStore.state.collectAsStateWithLifecycle()
    val showcase = atelier.posterShowcase
    val cardRoundness = atelier.canvasDock.cardRoundnessDp.coerceIn(4, 28)
    val accent = rememberAtelierAccentColor(settings)

    val liveItems = remember(catalogRows) {
        catalogRows.flatMap { it.items }
            .filter { !it.posterUrl.isNullOrBlank() || !it.backdropUrl.isNullOrBlank() }
            .distinctBy { it.id }
            .take(10)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        AnisuFrostedTopBar(
            title = "Poster Frame Tuner",
            subtitle = "Live preview from $activeProviderName",
            onBack = onBack,
            blurSettings = settings.frostedBlur
        )

        WithoutPlatformOverscroll {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    AtelierSectionHeader(
                        if (liveItems.isNotEmpty()) {
                            "Live Provider Preview · $activeProviderName (${liveItems.size} titles)"
                        } else {
                            "Live Preview · Install or load a Provider for catalog art"
                        }
                    )
                }

                item {
                    AtelierCardGroup {
                        LazyRow(
                            contentPadding = PaddingValues(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (liveItems.isNotEmpty()) {
                                items(liveItems, key = { it.id }) { item ->
                                    LiveTunedPosterCardPreview(
                                        item = item,
                                        showcase = showcase,
                                        roundnessDp = cardRoundness,
                                        accent = accent
                                    )
                                }
                            } else {
                                val fallbackSamples = listOf(
                                    "Horizon Drift" to 8.9,
                                    "Starlight Echo" to 8.6,
                                    "Crimson Meridian" to 8.4
                                )
                                items(fallbackSamples) { (title, score) ->
                                    LiveTunedPosterCardPreview(
                                        item = MediaSummary(
                                            id = title,
                                            providerId = "preview",
                                            providerName = activeProviderName,
                                            title = title,
                                            url = "",
                                            rating = score
                                        ),
                                        showcase = showcase,
                                        roundnessDp = cardRoundness,
                                        accent = accent
                                    )
                                }
                            }
                        }
                    }
                }

                item { AtelierSectionHeader("Card Frame Presets (5 Styles)") }

                item {
                    AtelierCardGroup {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AtelierCardPreset.entries.forEach { preset ->
                                val selected = preset == showcase.cardPreset
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (selected) accent.copy(alpha = 0.16f) else KestrelTheme.colors.surface.copy(alpha = 0.6f))
                                        .border(
                                            1.dp,
                                            if (selected) accent else KestrelTheme.colors.borderSubtle,
                                            RoundedCornerShape(14.dp)
                                        )
                                        .clickable {
                                            KestrelAtelierStore.updatePosterShowcase { it.copy(cardPreset = preset) }
                                        }
                                        .padding(horizontal = 14.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(preset.displayLabel, color = KestrelTheme.colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                        Text(preset.caption, color = KestrelTheme.colors.textSecondary, fontSize = 11.5.sp)
                                    }
                                    if (selected) {
                                        Icon(Icons.Rounded.CheckCircle, null, tint = accent, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                item { AtelierSectionHeader("Geometry, Aspect Ratio & Labels") }

                item {
                    AtelierCardGroup {
                        AtelierSliderRow(
                            icon = Icons.Rounded.PhotoSizeSelectLarge,
                            title = "Poster Card Size",
                            subtitle = "Scale catalog card width on Home & Category shelves",
                            value = showcase.cardScalePercent.toFloat(),
                            valueRange = 75f..135f,
                            displayValue = "${showcase.cardScalePercent}%",
                            accent = accent,
                            onValueChange = { v ->
                                KestrelAtelierStore.updatePosterShowcase { it.copy(cardScalePercent = v.roundToInt()) }
                            }
                        )
                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Rounded.CropLandscape,
                            title = "Widescreen 16:9 Cards",
                            subtitle = "Switch catalog shelves to horizontal backdrop thumbnails",
                            checked = showcase.landscapeCards,
                            accent = accent,
                            onCheckedChange = { v ->
                                KestrelAtelierStore.updatePosterShowcase { it.copy(landscapeCards = v) }
                            }
                        )
                        if (!showcase.landscapeCards) {
                            AtelierRowDivider()
                            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    AtelierPrefixIcon(Icons.Rounded.AspectRatio, accent)
                                    Spacer(Modifier.width(12.dp))
                                    Text("Portrait Aspect Ratio", color = KestrelTheme.colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                }
                                Spacer(Modifier.height(10.dp))
                                AtelierSegmentedBar(
                                    options = AtelierPosterAspectRatio.entries.map { it to it.displayLabel },
                                    selected = showcase.aspectRatio,
                                    accent = accent,
                                    onSelect = { ratio ->
                                        KestrelAtelierStore.updatePosterShowcase { it.copy(aspectRatio = ratio) }
                                    }
                                )
                            }
                        }
                        AtelierRowDivider()
                        AtelierSliderRow(
                            icon = Icons.Rounded.FormatSize,
                            title = "Title Line Limit",
                            subtitle = "Maximum title lines shown under or inside each poster",
                            value = showcase.titleMaxLines.toFloat(),
                            valueRange = 1f..3f,
                            steps = 1,
                            displayValue = "${showcase.titleMaxLines} lines",
                            accent = accent,
                            onValueChange = { v ->
                                KestrelAtelierStore.updatePosterShowcase { it.copy(titleMaxLines = v.roundToInt().coerceIn(1, 3)) }
                            }
                        )
                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Rounded.Star,
                            title = "Show Rating Badge",
                            subtitle = "Display star score chip on poster artwork",
                            checked = showcase.showRatingBadge,
                            accent = accent,
                            onCheckedChange = { v ->
                                KestrelAtelierStore.updatePosterShowcase { it.copy(showRatingBadge = v) }
                            }
                        )
                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Rounded.Widgets,
                            title = "Show Provider Source Tag",
                            subtitle = "Display subtle provider pill on catalog cards",
                            checked = showcase.showProviderBadge,
                            accent = accent,
                            onCheckedChange = { v ->
                                KestrelAtelierStore.updatePosterShowcase { it.copy(showProviderBadge = v) }
                            }
                        )
                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Rounded.FeaturedVideo,
                            title = "Highlighted Poster Carousel (Hikari Style)",
                            subtitle = "Disabled by default · Show centered Hikari spotlight poster card with peeking neighbors & View Details on Home",
                            checked = showcase.highlightedPosterCarousel,
                            accent = accent,
                            onCheckedChange = { v ->
                                KestrelAtelierStore.updatePosterShowcase { it.copy(highlightedPosterCarousel = v) }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveTunedPosterCardPreview(
    item: MediaSummary,
    showcase: PosterShowcaseConfig,
    roundnessDp: Int,
    accent: Color
) {
    val scale = showcase.cardScalePercent.coerceIn(75, 135) / 100f
    val widthDp = if (showcase.landscapeCards) (178f * scale).dp else (118f * scale).dp
    val ratio = if (showcase.landscapeCards) 16f / 9f else showcase.aspectRatio.ratio
    val shape = RoundedCornerShape(roundnessDp.dp)
    val imageUrl = if (showcase.landscapeCards) {
        item.backdropUrl?.takeIf { it.isNotBlank() } ?: item.posterUrl
    } else {
        item.posterUrl?.takeIf { it.isNotBlank() } ?: item.backdropUrl
    }
    val req = rememberKestrelImageRequest(url = imageUrl, headers = item.posterHeaders, width = 420, height = 600)
    val insideTitle = showcase.cardPreset == AtelierCardPreset.LUMEN_GLASS ||
        showcase.cardPreset == AtelierCardPreset.EDGE_SLEEK
    val showBorder = showcase.cardPreset == AtelierCardPreset.KIZAKU_TALL ||
        showcase.cardPreset == AtelierCardPreset.LUMEN_GLASS

    Column(modifier = Modifier.width(widthDp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(ratio)
                .clip(shape)
                .background(Color(0xFF1A1E27))
                .then(
                    if (showBorder) {
                        Modifier.border(
                            1.2.dp,
                            if (showcase.cardPreset == AtelierCardPreset.KIZAKU_TALL) accent.copy(alpha = 0.65f)
                            else Color.White.copy(alpha = 0.16f),
                            shape
                        )
                    } else Modifier
                )
        ) {
            if (!imageUrl.isNullOrBlank()) {
                AsyncImage(
                    model = req,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Image(
                    painter = painterResource(id = R.drawable.kestrel_sky_backdrop),
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            if (showcase.showRatingBadge && showcase.cardPreset != AtelierCardPreset.CURATOR_MINIMAL) {
                val score = item.rating?.takeIf { it > 0.0 }?.let { "★ ${String.format(Locale.US, "%.1f", it)}" }
                if (score != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(Color.Black.copy(alpha = 0.70f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(score, color = Color(0xFFFACC15), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (showcase.showProviderBadge && item.providerName.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(accent.copy(alpha = 0.85f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = item.providerName.take(10),
                        color = Color(0xFF0E1015),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (insideTitle) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f))
                            )
                        )
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = item.title,
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = showcase.titleMaxLines,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 15.sp
                    )
                }
            }
        }

        if (!insideTitle) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = item.title,
                color = KestrelTheme.colors.textPrimary,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = showcase.titleMaxLines,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 15.sp
            )
        }
    }
}
