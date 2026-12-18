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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kestrel.core.designsystem.GlassSearchField
import com.kestrel.core.designsystem.kestrelNavClearance
import com.kestrel.core.designsystem.rememberIsTvLayout
import com.kestrel.domain.model.AppDeviceMode
import com.kestrel.domain.model.MangaSummary
import java.util.Locale

private data class MangaSourceOption(
    val id: String,
    val name: String,
    val lang: String
)

/**
 * Redesigned, clean Manga Home Page.
 *
 * Strictly follows Kestrel's clean design language:
 * - Zero purple theme accents, gradients, or controls (uses [rememberMangaThemeColors]).
 * - Does NOT display manga/novel content feeds directly on the Manga home page.
 * - Does NOT display source/provider directories directly on the Manga home page.
 * - Provider selection lives in the separate Sources picker modal; selecting any provider
 *   opens its dedicated [MangaProviderBrowseScreen] via [onOpenProvider].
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
    providerPickerNonce: Int = 0,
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
    var showProviderSheet by remember { mutableStateOf(false) }

    LaunchedEffect(providerPickerNonce) {
        if (providerPickerNonce > 0) {
            showProviderSheet = true
        }
    }

    val sources = remember(state.installedExtensions) {
        state.installedExtensions.flatMap { ext ->
            if (ext.sources.isNotEmpty()) {
                ext.sources.map { s -> MangaSourceOption(id = s.id, name = s.name, lang = s.lang) }
            } else {
                listOf(MangaSourceOption(id = ext.id, name = ext.name, lang = ext.lang))
            }
        }
    }
    val duplicateSourceNames = remember(sources) {
        sources.groupingBy { it.name }.eachCount()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(if (includeStatusBarPadding) Modifier.statusBarsPadding() else Modifier)
                .padding(horizontal = 20.dp)
                .padding(bottom = navClearance + 24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Minimal, clean Kestrel Manga Home Hub — no direct catalog dump, no source directory
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(colors.surfaceLow)
                    .border(1.dp, colors.borderSubtle, RoundedCornerShape(22.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoStories,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(34.dp)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "Manga Reader",
                color = colors.textPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = if (sources.isNotEmpty()) {
                    "Choose a provider from Sources to browse Popular, Latest, or Search titles."
                } else {
                    "Install a manga source in Settings to start browsing and reading."
                },
                color = colors.textSecondary,
                fontSize = 13.5.sp,
                lineHeight = 20.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Primary CTA: Open Sources Picker -> opens dedicated Provider Browsing Page
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.accent)
                    .clickable {
                        if (sources.isNotEmpty()) {
                            showProviderSheet = true
                        } else {
                            onOpenMangaSourceSettings()
                        }
                    }
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Extension,
                    contentDescription = null,
                    tint = colors.onAccent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (sources.isNotEmpty()) "Browse Providers" else "Install Manga Sources",
                    color = colors.onAccent,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            if (sources.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surfaceLow)
                        .border(1.dp, colors.borderSubtle, RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenMangaSourceSettings)
                        .padding(horizontal = 18.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Tune,
                        contentDescription = null,
                        tint = colors.textPrimary,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Manage Manga Sources",
                        color = colors.textPrimary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        if (showProviderSheet) {
            MangaProviderSelectorDialog(
                sources = sources,
                duplicateSourceNames = duplicateSourceNames,
                onSelectProvider = { src ->
                    showProviderSheet = false
                    onOpenProvider(src.id, src.name)
                },
                onManageSources = {
                    showProviderSheet = false
                    onOpenMangaSourceSettings()
                },
                onDismiss = { showProviderSheet = false }
            )
        }
    }
}

@Composable
private fun MangaProviderSelectorDialog(
    sources: List<MangaSourceOption>,
    duplicateSourceNames: Map<String, Int>,
    onSelectProvider: (MangaSourceOption) -> Unit,
    onManageSources: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = rememberMangaThemeColors()
    var filterQuery by remember { mutableStateOf("") }
    val filteredSources = remember(sources, filterQuery) {
        val q = filterQuery.trim().lowercase(Locale.US)
        if (q.isEmpty()) sources
        else sources.filter {
            it.name.lowercase(Locale.US).contains(q) || it.lang.lowercase(Locale.US).contains(q)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(colors.surface)
                .border(1.dp, colors.borderSubtle, RoundedCornerShape(22.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Select Manga Provider",
                        color = colors.textPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${sources.size} installed provider${if (sources.size == 1) "" else "s"}",
                        color = colors.textSecondary,
                        fontSize = 12.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceLow)
                        .border(1.dp, colors.borderSubtle, CircleShape)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (sources.size > 5) {
                GlassSearchField(
                    value = filterQuery,
                    onValueChange = { filterQuery = it },
                    placeholder = "Filter providers…",
                    onSearch = {},
                    onClear = { filterQuery = "" }
                )
            }

            if (filteredSources.isEmpty()) {
                Text(
                    text = if (sources.isEmpty()) "No manga providers installed yet." else "No matching providers.",
                    color = colors.textSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    items(filteredSources, key = { it.id }) { src ->
                        val label = if ((duplicateSourceNames[src.name] ?: 0) > 1) {
                            "${src.name} (${src.lang.uppercase(Locale.US)})"
                        } else {
                            src.name
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.surfaceLow)
                                .border(1.dp, colors.borderSubtle, RoundedCornerShape(14.dp))
                                .clickable { onSelectProvider(src) }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = label,
                                    color = colors.textPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (src.lang.isNotBlank()) {
                                    Text(
                                        text = src.lang.uppercase(Locale.US),
                                        color = colors.textMuted,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.accentDim)
                    .border(1.dp, colors.accentBorder, RoundedCornerShape(14.dp))
                    .clickable(onClick = onManageSources)
                    .padding(vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Tune,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Manage Manga Sources",
                    color = colors.accent,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
