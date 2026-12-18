// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.settings.atelier

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PlaylistAdd
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Brightness2
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.kestrel.core.R
import com.kestrel.core.designsystem.AnisuFrostedTopBar
import com.kestrel.core.designsystem.WithoutPlatformOverscroll
import com.kestrel.core.designsystem.atelierIconShapeFor
import com.kestrel.core.designsystem.computeOnAccent
import com.kestrel.core.designsystem.rememberAtelierAccentColor
import com.kestrel.core.designsystem.rememberKestrelImageRequest
import com.kestrel.core.preferences.AtelierDetailBackdropSource
import com.kestrel.core.preferences.AtelierDetailBlurPipeline
import com.kestrel.core.preferences.AtelierDetailBlurScope
import com.kestrel.core.preferences.AtelierDetailBlurStyle
import com.kestrel.core.preferences.AtelierDetailBlurTint
import com.kestrel.core.preferences.AtelierIconShape
import com.kestrel.core.preferences.KestrelAtelierStore
import com.kestrel.domain.model.AnisuUiRedesignSettings
import com.kestrel.domain.model.MediaSummary
import java.util.Locale

private val DEFAULT_STAGE_SECTION_ORDER = listOf(
    "METADATA",
    "PRIMARY_CTAS",
    "UTILITY_BAR",
    "SYNOPSIS",
    "TABS"
)

private data class StageSectionMeta(
    val id: String,
    val label: String,
    val subtitle: String
)

private val STAGE_SECTION_METADATA = mapOf(
    "METADATA" to StageSectionMeta("METADATA", "Metadata & Rating Row", "Release year, episode count, rating star"),
    "PRIMARY_CTAS" to StageSectionMeta("PRIMARY_CTAS", "Play, Save & Download Bar", "Main Play CTA with Save and Download buttons"),
    "UTILITY_BAR" to StageSectionMeta("UTILITY_BAR", "Utility Strip", "List, Notify, Share & Web quick actions"),
    "SYNOPSIS" to StageSectionMeta("SYNOPSIS", "Synopsis Block", "Expandable plot description below utility strip"),
    "TABS" to StageSectionMeta("TABS", "Section Switch Bar", "Episodes, Overview & Comments segmented pill")
)

/**
 * Detail Stage Designer:
 * - Authentic live replica preview of the real Details screen synced to active Provider titles
 * - Clean Up/Down section ordering + Show/Hide toggles (zero overlapping controls)
 * - Move / Reorder Details tabs (Episodes, Overview, Comments)
 * - Customize Action Icon Size (16..28 dp) and Action Icon Shape (14 shapes)
 * - Backdrop Blur Style, Pipeline, Scope, Source, Tint, Poster Color, OLED, Blur px & Brightness %
 */
@Composable
fun TitleStageStudioPage(
    settings: AnisuUiRedesignSettings,
    providerMedia: List<MediaSummary>,
    activeProviderName: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val atelier by KestrelAtelierStore.state.collectAsStateWithLifecycle()
    val stage = atelier.titleStage
    val accent = rememberAtelierAccentColor(settings)
    val onAccent = computeOnAccent(accent)

    val previewPool = remember(providerMedia) {
        if (providerMedia.isNotEmpty()) {
            providerMedia.take(12)
        } else {
            listOf(
                MediaSummary(
                    id = "preview_frieren",
                    providerId = "preview",
                    providerName = "Preview",
                    url = "",
                    title = "Frieren: Beyond Journey's End",
                    posterUrl = "https://image.tmdb.org/t/p/w500/dqZENchTd7lp5zht7BdlqM7RBhD.jpg",
                    backdropUrl = "https://image.tmdb.org/t/p/w780/g8i3eP6J8f5k5K3pC7oQ1hN9V2.jpg",
                    rating = 9.2,
                    year = 2023
                ),
                MediaSummary(
                    id = "preview_severance",
                    providerId = "preview",
                    providerName = "Preview",
                    url = "",
                    title = "Severance",
                    posterUrl = "https://image.tmdb.org/t/p/w500/pPHpeI2X1qEd1CS1SeyrdhZ4qnT.jpg",
                    backdropUrl = "https://image.tmdb.org/t/p/w780/tW0q9C0x5bU4P6G2S6B4Y0B6E7D.jpg",
                    rating = 8.7,
                    year = 2022
                )
            )
        }
    }

    var previewIndex by remember(previewPool.size) { mutableIntStateOf(0) }
    val activePreview = previewPool.getOrNull(previewIndex.coerceIn(0, (previewPool.size - 1).coerceAtLeast(0)))
    var previewActiveTab by remember { mutableStateOf(stage.tabOrder.firstOrNull() ?: "EPISODES") }

    val previewTitle = activePreview?.title?.ifBlank { "Untitled" } ?: "Frieren: Beyond Journey's End"
    val previewArtUrl = when (stage.backdropSource) {
        AtelierDetailBackdropSource.POSTER -> activePreview?.posterUrl?.takeIf { it.isNotBlank() } ?: activePreview?.backdropUrl
        AtelierDetailBackdropSource.COVER -> activePreview?.backdropUrl?.takeIf { it.isNotBlank() } ?: activePreview?.posterUrl
    }
    val previewReq = rememberKestrelImageRequest(
        url = previewArtUrl,
        headers = activePreview?.posterHeaders ?: emptyMap(),
        width = 720,
        height = 960
    )
    val previewBg = if (stage.oledDetails || atelier.chroma.oledBlack) Color.Black else Color(0xFF0A0D12)
    val previewSurface = Color(0xFF131722)
    val actionShape = atelierIconShapeFor(stage.actionIconShape)
    val actionIconSize = (stage.actionIconSizeDp * 0.78f).coerceIn(14f, 22f).dp

    Box(modifier = modifier.fillMaxSize().statusBarsPadding()) {
        WithoutPlatformOverscroll {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 110.dp)
            ) {
                item {
                    AnisuFrostedTopBar(
                        title = "Detail Stage Designer",
                        subtitle = if (activeProviderName.isNotBlank()) "Live from $activeProviderName" else "Real Details screen preview",
                        onBack = onBack,
                        blurSettings = settings.frostedBlur,
                        trailing = {
                            TextButton(
                                onClick = {
                                    KestrelAtelierStore.updateTitleStage {
                                        it.copy(
                                            customStageActive = false,
                                            tabOrder = listOf("EPISODES", "OVERVIEW", "COMMENTS"),
                                            detailSectionOrder = DEFAULT_STAGE_SECTION_ORDER,
                                            hiddenDetailSections = emptySet(),
                                            actionIconSizeDp = 22,
                                            actionIconShape = AtelierIconShape.CIRCLE
                                        )
                                    }
                                }
                            ) {
                                Icon(Icons.Rounded.RestartAlt, null, tint = accent, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Reset", color = accent, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    )
                }

                // Title switcher from active Provider
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(previewPool, key = { idx, item -> "prev_${idx}_${item.id}" }) { idx, item ->
                            val selected = idx == previewIndex
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selected) accent else Color(0xCC121620))
                                    .border(
                                        1.dp,
                                        if (selected) accent else Color.White.copy(alpha = 0.10f),
                                        RoundedCornerShape(14.dp)
                                    )
                                    .clickable { previewIndex = idx }
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = item.title,
                                    color = if (selected) onAccent else Color.White.copy(alpha = 0.85f),
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }

                // Authentic Live Details Screen Replica Preview
                item {
                    AtelierCardGroup(
                        modifier = Modifier.padding(horizontal = 16.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(previewBg)
                        ) {
                            // Top Hero Banner Replica
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(215.dp)
                            ) {
                                if (!previewArtUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = previewReq,
                                        contentDescription = previewTitle,
                                        contentScale = ContentScale.Crop,
                                        alpha = stage.backdropBrightnessPercent / 100f,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .blur((stage.blurAmountPx * 0.25f).dp)
                                    )
                                } else {
                                    Image(
                                        painter = painterResource(R.drawable.kestrel_sky_backdrop),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        alpha = stage.backdropBrightnessPercent / 100f,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .blur((stage.blurAmountPx * 0.25f).dp)
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                colorStops = arrayOf(
                                                    0.0f to Color.Black.copy(alpha = 0.30f),
                                                    0.45f to if (stage.blurTint == AtelierDetailBlurTint.TINTED) {
                                                        accent.copy(alpha = 0.22f)
                                                    } else {
                                                        Color.Transparent
                                                    },
                                                    0.82f to previewBg.copy(alpha = 0.84f),
                                                    1.0f to previewBg
                                                )
                                            )
                                        )
                                )

                                Row(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(12.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.45f))
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = if (activeProviderName.isNotBlank()) activeProviderName else "Provider Preview",
                                        color = Color.White.copy(alpha = 0.85f),
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }

                                Text(
                                    text = previewTitle,
                                    color = Color.White,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Black,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(horizontal = 18.dp, vertical = 8.dp)
                                )
                            }

                            // Stacked Non-Overlapping Real Detail Sections Replica
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                val visibleSections = stage.detailSectionOrder.filterNot { it in stage.hiddenDetailSections }
                                visibleSections.forEach { sectionId ->
                                    when (sectionId) {
                                        "METADATA" -> {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center
                                            ) {
                                                Text(
                                                    text = "${activePreview?.year ?: 2024}  •  Action • Drama  •  24 Episodes",
                                                    color = Color.White.copy(alpha = 0.65f),
                                                    fontSize = 11.sp
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Icon(Icons.Rounded.Star, null, tint = Color(0xFFFACC15), modifier = Modifier.size(12.dp))
                                                Spacer(Modifier.width(2.dp))
                                                Text(
                                                    text = String.format(Locale.US, "%.1f", activePreview?.rating ?: 8.9),
                                                    color = Color.White,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                        "PRIMARY_CTAS" -> {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(38.dp)
                                                        .clip(CircleShape)
                                                        .background(Color.White),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                    ) {
                                                        Icon(Icons.Rounded.PlayArrow, null, tint = Color(0xFF0E1015), modifier = Modifier.size(17.dp))
                                                        Text("Play S1 E1", color = Color(0xFF0E1015), fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .size(38.dp)
                                                        .clip(actionShape)
                                                        .background(previewSurface)
                                                        .border(1.dp, Color.White.copy(alpha = 0.14f), actionShape),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(Icons.Rounded.Add, null, tint = Color.White, modifier = Modifier.size(actionIconSize))
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .size(38.dp)
                                                        .clip(actionShape)
                                                        .background(previewSurface)
                                                        .border(1.dp, Color.White.copy(alpha = 0.14f), actionShape),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(Icons.Outlined.Download, null, tint = Color.White, modifier = Modifier.size(actionIconSize))
                                                }
                                            }
                                        }
                                        "UTILITY_BAR" -> {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                listOf(
                                                    Icons.Outlined.PlaylistAdd to "List",
                                                    Icons.Outlined.Notifications to "Notify",
                                                    Icons.Outlined.Share to "Share",
                                                    Icons.Outlined.Public to "Web"
                                                ).forEach { (icon, label) ->
                                                    Row(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .background(previewSurface)
                                                            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(10.dp))
                                                            .padding(vertical = 7.dp),
                                                        horizontalArrangement = Arrangement.Center,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Icon(icon, null, tint = Color.White.copy(alpha = 0.78f), modifier = Modifier.size(13.dp))
                                                        Spacer(Modifier.width(3.dp))
                                                        Text(label, color = Color.White.copy(alpha = 0.85f), fontSize = 10.5.sp, maxLines = 1)
                                                    }
                                                }
                                            }
                                        }
                                        "SYNOPSIS" -> {
                                            Text(
                                                text = "Live authentic preview of $previewTitle. Customize section sequence, action button geometry, tabs, and backdrop atmosphere below without overlapping controls.",
                                                color = Color.White.copy(alpha = 0.74f),
                                                fontSize = 11.5.sp,
                                                lineHeight = 16.sp,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                        "TABS" -> {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(CircleShape)
                                                    .background(previewSurface)
                                                    .border(1.dp, Color.White.copy(alpha = 0.10f), CircleShape)
                                                    .padding(3.dp),
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                stage.tabOrder.forEach { tab ->
                                                    val active = tab == previewActiveTab
                                                    Box(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .height(28.dp)
                                                            .clip(CircleShape)
                                                            .background(if (active) Color.White else Color.Transparent)
                                                            .clickable { previewActiveTab = tab },
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            text = tab.lowercase().replaceFirstChar { it.uppercase() },
                                                            color = if (active) Color(0xFF0E1015) else Color.White.copy(alpha = 0.65f),
                                                            fontSize = 11.sp,
                                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // Miniature Episode Card strip preview
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(previewSurface.copy(alpha = 0.75f))
                                        .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                                        .padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(72.dp)
                                            .height(42.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(accent.copy(alpha = 0.20f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (previewActiveTab == "EPISODES") "1. Opening Chapter" else if (previewActiveTab == "OVERVIEW") "Cast & Recommendations" else "Community Circle Notes",
                                            color = Color.White,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = "24m · Synchronized cleanly below sections",
                                            color = Color.White.copy(alpha = 0.56f),
                                            fontSize = 10.5.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Detail Sections Order & Visibility
                item { AtelierSectionHeader("Detail Sections Sequence & Visibility") }

                item {
                    AtelierCardGroup {
                        stage.detailSectionOrder.forEachIndexed { idx, sectionId ->
                            val meta = STAGE_SECTION_METADATA[sectionId] ?: StageSectionMeta(sectionId, sectionId, "")
                            val isHidden = sectionId in stage.hiddenDetailSections
                            if (idx > 0) AtelierRowDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = meta.label,
                                        color = if (isHidden) Color.White.copy(alpha = 0.45f) else Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (meta.subtitle.isNotBlank()) {
                                        Text(
                                            text = meta.subtitle,
                                            color = Color.White.copy(alpha = 0.52f),
                                            fontSize = 11.5.sp
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        if (idx > 0) {
                                            val updated = stage.detailSectionOrder.toMutableList()
                                            val cur = updated.removeAt(idx)
                                            updated.add(idx - 1, cur)
                                            KestrelAtelierStore.updateTitleStage { it.copy(detailSectionOrder = updated) }
                                        }
                                    },
                                    enabled = idx > 0
                                ) {
                                    Icon(
                                        Icons.Rounded.ArrowUpward,
                                        "Move up",
                                        tint = if (idx > 0) accent else Color.White.copy(alpha = 0.22f)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (idx < stage.detailSectionOrder.lastIndex) {
                                            val updated = stage.detailSectionOrder.toMutableList()
                                            val cur = updated.removeAt(idx)
                                            updated.add(idx + 1, cur)
                                            KestrelAtelierStore.updateTitleStage { it.copy(detailSectionOrder = updated) }
                                        }
                                    },
                                    enabled = idx < stage.detailSectionOrder.lastIndex
                                ) {
                                    Icon(
                                        Icons.Rounded.ArrowDownward,
                                        "Move down",
                                        tint = if (idx < stage.detailSectionOrder.lastIndex) accent else Color.White.copy(alpha = 0.22f)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        KestrelAtelierStore.updateTitleStage { cfg ->
                                            val nextHidden = if (sectionId in cfg.hiddenDetailSections) {
                                                cfg.hiddenDetailSections - sectionId
                                            } else {
                                                cfg.hiddenDetailSections + sectionId
                                            }
                                            cfg.copy(hiddenDetailSections = nextHidden)
                                        }
                                    }
                                ) {
                                    Icon(
                                        if (isHidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        "Toggle visibility",
                                        tint = if (isHidden) Color.White.copy(alpha = 0.4f) else accent
                                    )
                                }
                            }
                        }
                    }
                }

                // Tab Order Controls
                item { AtelierSectionHeader("Details Tab Bar Order") }

                item {
                    AtelierCardGroup {
                        stage.tabOrder.forEachIndexed { idx, tab ->
                            if (idx > 0) AtelierRowDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${idx + 1}.  ${tab.lowercase().replaceFirstChar { it.uppercase() }}",
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        if (idx > 0) {
                                            val next = stage.tabOrder.toMutableList()
                                            val cur = next.removeAt(idx)
                                            next.add(idx - 1, cur)
                                            KestrelAtelierStore.updateTitleStage { it.copy(tabOrder = next) }
                                        }
                                    },
                                    enabled = idx > 0
                                ) {
                                    Icon(
                                        Icons.Rounded.ArrowBack,
                                        "Move Earlier",
                                        tint = if (idx > 0) accent else Color.White.copy(alpha = 0.2f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (idx < stage.tabOrder.lastIndex) {
                                            val next = stage.tabOrder.toMutableList()
                                            val cur = next.removeAt(idx)
                                            next.add(idx + 1, cur)
                                            KestrelAtelierStore.updateTitleStage { it.copy(tabOrder = next) }
                                        }
                                    },
                                    enabled = idx < stage.tabOrder.lastIndex
                                ) {
                                    Icon(
                                        Icons.Rounded.ArrowDownward,
                                        "Move Later",
                                        tint = if (idx < stage.tabOrder.lastIndex) accent else Color.White.copy(alpha = 0.2f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Action Icon Size & Shape
                item { AtelierSectionHeader("Action Icon Shape & Size") }

                item {
                    AtelierCardGroup {
                        AtelierSliderRow(
                            icon = Icons.Rounded.FormatSize,
                            title = "Action Icon Size",
                            subtitle = "Size of the action buttons on the Details screen (16-28 dp)",
                            value = stage.actionIconSizeDp.toFloat(),
                            valueRange = 16f..28f,
                            displayValue = "${stage.actionIconSizeDp}dp",
                            accent = accent,
                            onValueChange = { v ->
                                KestrelAtelierStore.updateTitleStage { it.copy(actionIconSizeDp = v.toInt()) }
                            }
                        )
                        AtelierRowDivider()
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Button Container Shape", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AtelierIconShape.entries.forEach { shapeEntry ->
                                    val selected = shapeEntry == stage.actionIconShape
                                    val composedShape = atelierIconShapeFor(shapeEntry)
                                    Column(
                                        modifier = Modifier
                                            .width(74.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (selected) accent.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.04f))
                                            .border(
                                                1.dp,
                                                if (selected) accent else Color.White.copy(alpha = 0.08f),
                                                RoundedCornerShape(12.dp)
                                            )
                                            .clickable {
                                                KestrelAtelierStore.updateTitleStage { it.copy(actionIconShape = shapeEntry) }
                                            }
                                            .padding(vertical = 8.dp, horizontal = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(composedShape)
                                                .background(if (selected) accent else Color.White.copy(alpha = 0.14f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Rounded.Add,
                                                null,
                                                tint = if (selected) onAccent else Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        Spacer(Modifier.height(5.dp))
                                        Text(
                                            text = shapeEntry.displayLabel,
                                            color = if (selected) accent else Color.White.copy(alpha = 0.72f),
                                            fontSize = 10.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Backdrop & Blur Studio
                item { AtelierSectionHeader("Backdrop, Blur & Theme Mood") }

                item {
                    AtelierCardGroup {
                        AtelierToggleRow(
                            icon = Icons.Rounded.ColorLens,
                            title = "Use Poster Dominant Color",
                            subtitle = "Blend gradient backdrop smoothly with title poster palette",
                            checked = stage.usePosterColor,
                            accent = accent,
                            onCheckedChange = { checked ->
                                KestrelAtelierStore.updateTitleStage { it.copy(usePosterColor = checked) }
                            }
                        )
                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Rounded.Brightness2,
                            title = "Pure OLED Details Canvas",
                            subtitle = "True #000000 background beneath hero banner fade",
                            checked = stage.oledDetails,
                            accent = accent,
                            onCheckedChange = { checked ->
                                KestrelAtelierStore.updateTitleStage { it.copy(oledDetails = checked) }
                            }
                        )
                        AtelierRowDivider()
                        AtelierChoiceChipsRow(
                            title = "Backdrop Artwork Source",
                            items = AtelierDetailBackdropSource.entries.toList(),
                            selected = stage.backdropSource,
                            labelFor = { it.displayLabel },
                            accent = accent,
                            onAccent = onAccent,
                            onSelect = { source ->
                                KestrelAtelierStore.updateTitleStage { it.copy(backdropSource = source) }
                            }
                        )
                        AtelierRowDivider()
                        AtelierChoiceChipsRow(
                            title = "Blur Style",
                            items = AtelierDetailBlurStyle.entries.toList(),
                            selected = stage.blurStyle,
                            labelFor = { it.displayLabel },
                            accent = accent,
                            onAccent = onAccent,
                            onSelect = { style ->
                                KestrelAtelierStore.updateTitleStage { it.copy(blurStyle = style) }
                            }
                        )
                        AtelierRowDivider()
                        AtelierChoiceChipsRow(
                            title = "Render Pipeline",
                            items = AtelierDetailBlurPipeline.entries.toList(),
                            selected = stage.blurPipeline,
                            labelFor = { it.displayLabel },
                            accent = accent,
                            onAccent = onAccent,
                            onSelect = { pipe ->
                                KestrelAtelierStore.updateTitleStage { it.copy(blurPipeline = pipe) }
                            }
                        )
                        AtelierRowDivider()
                        AtelierChoiceChipsRow(
                            title = "Blur Coverage Scope",
                            items = AtelierDetailBlurScope.entries.toList(),
                            selected = stage.blurScope,
                            labelFor = { it.displayLabel },
                            accent = accent,
                            onAccent = onAccent,
                            onSelect = { scope ->
                                KestrelAtelierStore.updateTitleStage { it.copy(blurScope = scope) }
                            }
                        )
                        AtelierRowDivider()
                        AtelierChoiceChipsRow(
                            title = "Backdrop Tint",
                            items = AtelierDetailBlurTint.entries.toList(),
                            selected = stage.blurTint,
                            labelFor = { it.displayLabel },
                            accent = accent,
                            onAccent = onAccent,
                            onSelect = { tint ->
                                KestrelAtelierStore.updateTitleStage { it.copy(blurTint = tint) }
                            }
                        )
                        AtelierRowDivider()
                        AtelierSliderRow(
                            icon = Icons.Rounded.BlurOn,
                            title = "Blur Strength",
                            subtitle = "How strongly the backdrop artwork is blurred",
                            value = stage.blurAmountPx.toFloat(),
                            valueRange = 0f..40f,
                            displayValue = "${stage.blurAmountPx}px",
                            accent = accent,
                            onValueChange = { v ->
                                KestrelAtelierStore.updateTitleStage { it.copy(blurAmountPx = v.toInt()) }
                            }
                        )
                        AtelierRowDivider()
                        AtelierSliderRow(
                            icon = Icons.Rounded.Brightness6,
                            title = "Backdrop Brightness",
                            subtitle = "Dim or brighten the backdrop behind the title",
                            value = stage.backdropBrightnessPercent.toFloat(),
                            valueRange = 20f..100f,
                            displayValue = "${stage.backdropBrightnessPercent}%",
                            accent = accent,
                            onValueChange = { v ->
                                KestrelAtelierStore.updateTitleStage { it.copy(backdropBrightnessPercent = v.toInt()) }
                            }
                        )
                    }
                }
            }
        }
        Spacer(Modifier.navigationBarsPadding())
    }
}

/** Titled, horizontally scrolling single-choice chip row used by the Detail Stage Designer. */
@Composable
private fun <T> AtelierChoiceChipsRow(
    title: String,
    items: List<T>,
    selected: T,
    labelFor: (T) -> String,
    accent: Color,
    onAccent: Color,
    onSelect: (T) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
        Text(title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items.forEach { item ->
                val isSelected = item == selected
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) accent else Color.White.copy(alpha = 0.06f))
                        .border(
                            1.dp,
                            if (isSelected) accent else Color.White.copy(alpha = 0.10f),
                            RoundedCornerShape(12.dp)
                        )
                        .clickable { onSelect(item) }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = labelFor(item),
                        color = if (isSelected) onAccent else Color.White.copy(alpha = 0.80f),
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
