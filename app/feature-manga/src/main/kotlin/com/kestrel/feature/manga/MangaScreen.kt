// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.manga

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.SubcomposeAsyncImage
import coil3.compose.SubcomposeAsyncImageContent
import com.kestrel.core.designsystem.GlassSearchField
import com.kestrel.core.designsystem.KestrelImageLoading
import com.kestrel.core.designsystem.kestrelNavClearance
import com.kestrel.core.designsystem.rememberIsTvLayout
import com.kestrel.core.designsystem.rememberKestrelFling
import com.kestrel.domain.model.AppDeviceMode
import com.kestrel.domain.model.MangaSummary
import java.net.URI
import java.util.Locale

private data class MangaSourceOption(
    val id: String,
    val name: String,
    val lang: String,
    val iconUrl: String? = null,
    val baseUrl: String = ""
)

private fun resolveFaviconFallback(iconUrl: String?, baseUrl: String): String? {
    KestrelImageLoading.normalizeImageUrl(iconUrl)?.let { return it }
    val cleanBase = baseUrl.trim().takeIf { it.startsWith("http", ignoreCase = true) } ?: return null
    val host = runCatching { URI(cleanBase).host }.getOrNull()?.takeIf { it.isNotBlank() } ?: return null
    return "https://www.google.com/s2/favicons?sz=128&domain=$host"
}

/**
 * Direct Manga Provider Selection Page.
 *
 * - Displays all installed Manga providers directly on the page as lazy, individually
 *   selectable cards without pre-loading provider catalogs simultaneously.
 * - Clicking any provider opens its dedicated [MangaProviderBrowseScreen].
 * - Zero purple/multicolor accents (uses [rememberMangaThemeColors]).
 */
@Composable
fun MangaScreen(
    onOpenMangaSourceSettings: () -> Unit,
    onOpenManga: (MangaSummary) -> Unit,
    onOpenProvider: (sourceId: String, sourceName: String) -> Unit = { _, _ -> },
    appDeviceMode: AppDeviceMode = AppDeviceMode.AUTO,
    tvPosterScale: Float = 1.2f,
    includeStatusBarPadding: Boolean = true,
    showTopHeader: Boolean = true,
    @Suppress("UNUSED_PARAMETER") providerPickerNonce: Int = 0,
    modifier: Modifier = Modifier,
    viewModel: MangaViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    if (rememberIsTvLayout(appDeviceMode)) {
        TvMangaScreen(
            state = state,
            onSelectSource = viewModel::selectSource,
            onSelectBrowseMode = viewModel::selectBrowseMode,
            onOpenMangaSourceSettings = onOpenMangaSourceSettings,
            onOpenManga = onOpenManga,
            posterScale = tvPosterScale,
            modifier = modifier
        )
        return
    }

    val colors = rememberMangaThemeColors()
    val navClearance = kestrelNavClearance()
    var filterQuery by rememberSaveable { mutableStateOf("") }

    val sources = remember(state.installedExtensions) {
        state.installedExtensions.flatMap { ext ->
            if (ext.sources.isNotEmpty()) {
                ext.sources
                    .filter { !it.isVideo }
                    .map { s ->
                        MangaSourceOption(
                            id = s.id,
                            name = s.name,
                            lang = s.lang,
                            iconUrl = ext.iconUrl,
                            baseUrl = s.baseUrl
                        )
                    }
            } else {
                listOf(
                    MangaSourceOption(
                        id = ext.id,
                        name = ext.name,
                        lang = ext.lang,
                        iconUrl = ext.iconUrl,
                        baseUrl = ext.sources.firstOrNull()?.baseUrl.orEmpty()
                    )
                )
            }
        }
    }
    val duplicateSourceNames = remember(sources) {
        sources.groupingBy { it.name }.eachCount()
    }
    val filteredSources = remember(sources, filterQuery) {
        val q = filterQuery.trim().lowercase(Locale.US)
        if (q.isEmpty()) sources
        else sources.filter {
            it.name.lowercase(Locale.US).contains(q) || it.lang.lowercase(Locale.US).contains(q)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas)
            .then(if (includeStatusBarPadding) Modifier.statusBarsPadding() else Modifier)
    ) {
        if (showTopHeader) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surfaceLow)
                            .border(1.dp, colors.borderSubtle, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoStories,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Manga",
                            color = colors.textPrimary,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${sources.size} provider${if (sources.size == 1) "" else "s"} ready",
                            color = colors.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.surfaceLow)
                        .border(1.dp, colors.borderSubtle, CircleShape)
                        .clickable(onClick = onOpenMangaSourceSettings)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Tune,
                        contentDescription = "Manage Sources",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Manage",
                        color = colors.textPrimary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        if (sources.isEmpty()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = navClearance + 24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(colors.surfaceLow)
                        .border(1.dp, colors.borderSubtle, RoundedCornerShape(20.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoStories,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "No Manga Providers Configured",
                    color = colors.textPrimary,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Add manga plugins in Extension Settings. Available providers will appear here for one-tap access.",
                    color = colors.textSecondary,
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(20.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.accent)
                        .clickable(onClick = onOpenMangaSourceSettings)
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Tune,
                        contentDescription = null,
                        tint = colors.onAccent,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = "Manage Sources in Settings",
                        color = colors.onAccent,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        } else {
            if (sources.size > 3) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    GlassSearchField(
                        value = filterQuery,
                        onValueChange = { filterQuery = it },
                        placeholder = "Filter ${sources.size} manga providers…",
                        onSearch = {},
                        onClear = { filterQuery = "" }
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                flingBehavior = rememberKestrelFling(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = navClearance + 24.dp
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = "manga_providers_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Manga Providers",
                            color = colors.textPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${filteredSources.size} shown",
                            color = colors.textMuted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                if (filteredSources.isEmpty()) {
                    item(key = "manga_filter_empty") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No providers match \"$filterQuery\"",
                                color = colors.textSecondary,
                                fontSize = 13.5.sp
                            )
                        }
                    }
                } else {
                    items(filteredSources, key = { it.id }) { src ->
                        val label = if ((duplicateSourceNames[src.name] ?: 0) > 1 && src.lang.isNotBlank()) {
                            "${src.name} (${src.lang.uppercase(Locale.US)})"
                        } else {
                            src.name
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(colors.surfaceLow)
                                .border(1.dp, colors.borderSubtle, RoundedCornerShape(16.dp))
                                .clickable { onOpenProvider(src.id, src.name) }
                                .padding(horizontal = 14.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            val resolvedLogo = remember(src.iconUrl, src.baseUrl) {
                                resolveFaviconFallback(src.iconUrl, src.baseUrl)
                            }
                            val iconFallback: @Composable () -> Unit = {
                                Icon(
                                    imageVector = Icons.Outlined.AutoStories,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(colors.surface)
                                    .border(1.dp, colors.borderSubtle, RoundedCornerShape(11.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (resolvedLogo != null) {
                                    SubcomposeAsyncImage(
                                        model = resolvedLogo,
                                        contentDescription = src.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                        loading = { iconFallback() },
                                        error = { iconFallback() },
                                        success = { SubcomposeAsyncImageContent() }
                                    )
                                } else {
                                    iconFallback()
                                }
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = label,
                                        color = colors.textPrimary,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (src.lang.isNotBlank()) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(colors.surfaceHigh)
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = src.lang.uppercase(Locale.US),
                                                color = colors.textSecondary,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "Tap to open provider catalog",
                                    color = colors.textSecondary,
                                    fontSize = 12.sp,
                                    maxLines = 1
                                )
                            }

                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                contentDescription = "Open ${src.name}",
                                tint = colors.textSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
