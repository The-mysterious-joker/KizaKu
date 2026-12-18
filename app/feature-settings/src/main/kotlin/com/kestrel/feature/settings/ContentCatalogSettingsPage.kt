// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.settings

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.ListAlt
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.DragIndicator
import androidx.compose.material.icons.outlined.Explicit
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.kestrel.core.designsystem.AnisuFrostedCard
import com.kestrel.core.designsystem.AnisuFrostedTopBar
import com.kestrel.core.designsystem.AuraSectionLabel
import com.kestrel.core.designsystem.KestrelAmbientWallpaper
import com.kestrel.core.designsystem.KestrelThemeCheckbox
import com.kestrel.core.designsystem.KestrelThemeIconTile
import com.kestrel.core.designsystem.KestrelThemeSwitch
import com.kestrel.core.designsystem.WithoutPlatformOverscroll
import com.kestrel.core.designsystem.kestrelNavClearance
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kestrel.core.designsystem.rememberAuraResolvedStyle
import com.kestrel.core.preferences.ContentCatalogPrefs
import com.kestrel.core.preferences.ContentCatalogPrefsStore
import com.kestrel.core.preferences.MetadataSourcePref

data class EpisodeMetadataSourcePref(
    val id: String,
    val title: String,
    val subtitle: String,
    val enabled: Boolean = true
)

data class ContentCatalogState(
    val languageCode: String = "en",
    val languageDisplay: String = "English",
    val episodeMetadataMode: String = "auto",
    val metadataSources: List<EpisodeMetadataSourcePref> = listOf(
        EpisodeMetadataSourcePref("ani_zip", "ani.zip", "Rich episode titles, overviews, thumbnails, and mappings from an...", true),
        EpisodeMetadataSourcePref("kitsu", "Kitsu", "Canonical titles, descriptions, and high-res thumbnails via Kitsu Grap...", true),
        EpisodeMetadataSourcePref("simkl", "Simkl", "Episode metadata, descriptions, air dates, and thumbnails via Simkl API", true),
        EpisodeMetadataSourcePref("anilist", "AniList", "Streaming episode titles, thumbnails, and airing schedules di...", true),
        EpisodeMetadataSourcePref("tenrai", "Tenrai", "MyAnimeList episode titles, air dates, scores, and filler/recap flags", true),
        EpisodeMetadataSourcePref("anify", "Anify", "Legacy Anify episode titles, descriptions, and thumbnails", true)
    ),
    val unifiedLibrary: Boolean = true,
    val hideAdultContent: Boolean = true,
    val showCommunityRecommendations: Boolean = true,
    val hideNsfwRecommendations: Boolean = true,
    val hideByListStatus: Boolean = true,
    val hideCompleted: Boolean = true,
    val hideWatchingReading: Boolean = true,
    val hideDropped: Boolean = true,
    val hidePlanning: Boolean = true,
    val hideOnHoldPaused: Boolean = true,
    val hideRewatching: Boolean = true,
    val anilistHomeCards: Set<String> = setOf("Recommended Animes", "Recommended Mangas"),
    val malHomeCards: Set<String> = setOf("Continue Reading", "Recommended Animes", "Recommended Mangas"),
    val simklHomeCards: Set<String> = setOf("Continue Watching (Movies)", "Continue Watching (Shows)")
)

private val LANGUAGE_OPTIONS = listOf(
    "en" to "English" to "English",
    "am" to "አማርኛ" to "Amharic",
    "ar" to "العربية" to "Arabic",
    "as" to "অসমীয়া" to "Assamese",
    "bn" to "বাংলা" to "Bengali",
    "hr" to "Hrvatski" to "Croatian",
    "da" to "Dansk" to "Danish",
    "nl" to "Nederlands" to "Dutch",
    "fil" to "Filipino" to "Filipino",
    "fr" to "Français" to "French",
    "de" to "Deutsch" to "German",
    "hi" to "हिन्दी" to "Hindi",
    "id" to "Bahasa Indonesia" to "Indonesian",
    "ja" to "日本語" to "Japanese",
    "ko" to "한국어" to "Korean",
    "es" to "Español" to "Spanish"
)

private val ANILIST_LIST_CHOICES = listOf(
    "Completed TV", "Completed Manga", "Completed Movie",
    "Paused Animes", "Paused Manga", "Dropped Animes", "Dropped Manga",
    "Rewatching Animes", "Rewatching Manga", "Recommended Animes", "Recommended Mangas"
)

private val MAL_LIST_CHOICES = listOf(
    "Continue Reading", "Planning Animes", "Planning Manga",
    "Completed TV", "Completed Manga", "Paused Animes", "Paused Manga",
    "Dropped Animes", "Dropped Manga", "Recommended Animes", "Recommended Mangas"
)

private val SIMKL_LIST_CHOICES = listOf(
    "Continue Watching (Movies)", "Continue Watching (Shows)",
    "Planning Movies", "Planning Shows", "Completed Movies", "Completed Shows",
    "Paused Movies", "Paused Shows", "Dropped Movies", "Dropped Shows"
)

/**
 * Full-screen "Content & Catalog" settings folder for Kestrel.
 * Includes full-screen ambient background, Language picker, Episode Metadata priority reordering,
 * Unified Library, real NSFW/Adult Blocker, Community Recommendations filters, and Home Page Card selectors.
 */
@Composable
fun ContentCatalogSettingsPage(
    state: ContentCatalogState,
    onStateChange: (ContentCatalogState) -> Unit,
    onBack: () -> Unit
) {
    val style = rememberAuraResolvedStyle()
    val accent = style.accent
    val onAccent = style.onAccent
    val blur = style.blurSettings
    val navClearance = kestrelNavClearance()

    var showEpisodeMetadataSubPage by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var activeHomeCardsModal by remember { mutableStateOf<String?>(null) }

    if (showEpisodeMetadataSubPage) {
        EpisodeMetadataPriorityPage(
            state = state,
            onStateChange = onStateChange,
            onBack = { showEpisodeMetadataSubPage = false }
        )
        return
    }

    BackHandler { onBack() }

    KestrelAmbientWallpaper {
        Box(modifier = Modifier.fillMaxSize()) {
            WithoutPlatformOverscroll {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 96.dp, start = 16.dp, end = 16.dp, bottom = navClearance + 28.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item { AuraSectionLabel("LIBRARY & CONTENT SAFETY") }

                    item {
                        AnisuFrostedCard(blurSettings = blur, modifier = Modifier.fillMaxWidth()) {
                            Column {
                                ContentNavRow(
                                    icon = Icons.Outlined.Language,
                                    title = "Language",
                                    subtitle = "${state.languageDisplay} (${state.languageDisplay})",
                                    badge = "NEW",
                                    onClick = { showLanguageDialog = true }
                                )
                                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                                ContentNavRow(
                                    icon = Icons.Outlined.Layers,
                                    title = "Episode Metadata",
                                    subtitle = "Configure ani.zip, Kitsu, Simkl, AniList, Tenrai & fallback order",
                                    badge = "NEW",
                                    onClick = { showEpisodeMetadataSubPage = true }
                                )
                                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                                ContentToggleRow(
                                    icon = Icons.Outlined.CollectionsBookmark,
                                    title = "Unified Library",
                                    subtitle = "If enabled, all library items will be shared across all tracking services.",
                                    checked = state.unifiedLibrary,
                                    onCheckedChange = { onStateChange(state.copy(unifiedLibrary = it)) }
                                )
                                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                                ContentToggleRow(
                                    icon = Icons.Outlined.Explicit,
                                    title = "Hide Adult Content",
                                    subtitle = "If enabled, real adult/NSFW entries and Hentai catalogs are blocked across AniList, MAL, TMDB & providers.",
                                    checked = state.hideAdultContent,
                                    onCheckedChange = { onStateChange(state.copy(hideAdultContent = it)) }
                                )
                            }
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(6.dp))
                        AuraSectionLabel("COMMUNITY RECOMMENDATIONS")
                    }

                    item {
                        AnisuFrostedCard(blurSettings = blur, modifier = Modifier.fillMaxWidth()) {
                            Column {
                                ContentToggleRow(
                                    icon = Icons.Outlined.Groups,
                                    title = "Show Community Recommendations",
                                    subtitle = "Display anime, manga, movies and shows recommended by real community users on the home page.",
                                    checked = state.showCommunityRecommendations,
                                    onCheckedChange = { onStateChange(state.copy(showCommunityRecommendations = it)) }
                                )
                                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                                ContentToggleRow(
                                    icon = Icons.Outlined.VisibilityOff,
                                    title = "Hide NSFW Recommendations",
                                    subtitle = "Filter out adult/NSFW entries from community recommendations.",
                                    checked = state.hideNsfwRecommendations,
                                    onCheckedChange = { onStateChange(state.copy(hideNsfwRecommendations = it)) }
                                )
                                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                                ContentToggleRow(
                                    icon = Icons.Outlined.FilterList,
                                    title = "Hide by List Status",
                                    subtitle = "Filter out entries already in your list based on watching/reading status.",
                                    checked = state.hideByListStatus,
                                    onCheckedChange = { onStateChange(state.copy(hideByListStatus = it)) }
                                )
                                if (state.hideByListStatus) {
                                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                                    ContentToggleRow(
                                        icon = Icons.Outlined.CheckCircle,
                                        title = "Hide Completed",
                                        subtitle = "Hide entries that are marked as completed in your list.",
                                        checked = state.hideCompleted,
                                        onCheckedChange = { onStateChange(state.copy(hideCompleted = it)) }
                                    )
                                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                                    ContentToggleRow(
                                        icon = Icons.Outlined.Visibility,
                                        title = "Hide Watching / Reading",
                                        subtitle = "Hide entries that you are currently watching or reading.",
                                        checked = state.hideWatchingReading,
                                        onCheckedChange = { onStateChange(state.copy(hideWatchingReading = it)) }
                                    )
                                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                                    ContentToggleRow(
                                        icon = Icons.Outlined.Cancel,
                                        title = "Hide Dropped",
                                        subtitle = "Hide entries that you have dropped.",
                                        checked = state.hideDropped,
                                        onCheckedChange = { onStateChange(state.copy(hideDropped = it)) }
                                    )
                                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                                    ContentToggleRow(
                                        icon = Icons.Outlined.BookmarkBorder,
                                        title = "Hide Planning",
                                        subtitle = "Hide entries that are in your plan list.",
                                        checked = state.hidePlanning,
                                        onCheckedChange = { onStateChange(state.copy(hidePlanning = it)) }
                                    )
                                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                                    ContentToggleRow(
                                        icon = Icons.Outlined.PauseCircle,
                                        title = "Hide On Hold / Paused",
                                        subtitle = "Hide entries that you have put on hold.",
                                        checked = state.hideOnHoldPaused,
                                        onCheckedChange = { onStateChange(state.copy(hideOnHoldPaused = it)) }
                                    )
                                    HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                                    ContentToggleRow(
                                        icon = Icons.Outlined.Replay,
                                        title = "Hide Rewatching",
                                        subtitle = "Hide entries that you are rewatching.",
                                        checked = state.hideRewatching,
                                        onCheckedChange = { onStateChange(state.copy(hideRewatching = it)) }
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(6.dp))
                        AuraSectionLabel("HOME PAGE LISTS")
                    }

                    item {
                        AnisuFrostedCard(blurSettings = blur, modifier = Modifier.fillMaxWidth()) {
                            Column {
                                ContentNavRow(
                                    icon = Icons.AutoMirrored.Rounded.ListAlt,
                                    title = "Manage Anilist Lists",
                                    subtitle = "Choose which lists to show on home page",
                                    onClick = { activeHomeCardsModal = "ANILIST" }
                                )
                                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                                ContentNavRow(
                                    icon = Icons.AutoMirrored.Rounded.ListAlt,
                                    title = "Manage MyAnimeList Lists",
                                    subtitle = "Choose which lists to show on home page",
                                    onClick = { activeHomeCardsModal = "MAL" }
                                )
                                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                                ContentNavRow(
                                    icon = Icons.AutoMirrored.Rounded.ListAlt,
                                    title = "Manage Simkl Lists",
                                    subtitle = "Choose which lists to show on home page",
                                    onClick = { activeHomeCardsModal = "SIMKL" }
                                )
                            }
                        }
                    }
                }
            }

            AnisuFrostedTopBar(
                title = "Content & Catalog",
                onBack = onBack,
                blurSettings = blur
            )
        }
    }

    if (showLanguageDialog) {
        Dialog(onDismissRequest = { showLanguageDialog = false }) {
            AnisuFrostedCard(
                blurSettings = blur,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(520.dp)
            ) {
                Column(modifier = Modifier.fillMaxSize().padding(18.dp)) {
                    Text("Language", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Spacer(modifier = Modifier.height(12.dp))
                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        itemsIndexed(LANGUAGE_OPTIONS) { _, (codePair, engName) ->
                            val (code, nativeName) = codePair
                            val selected = state.languageCode == code
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        onStateChange(state.copy(languageCode = code, languageDisplay = engName))
                                    }
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(nativeName, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                                    Text(engName, fontSize = 12.sp, color = style.textSecondary)
                                }
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(if (selected) accent else Color.Transparent)
                                        .border(1.5.dp, if (selected) accent else Color.White.copy(alpha = 0.35f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(Icons.Rounded.Check, null, tint = onAccent, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(accent)
                            .clickable { showLanguageDialog = false },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Close", fontWeight = FontWeight.Bold, color = onAccent)
                    }
                }
            }
        }
    }

    activeHomeCardsModal?.let { provider ->
        val (title, options, initialSelected) = when (provider) {
            "ANILIST" -> Triple("Home Page Cards (ANILIST)", ANILIST_LIST_CHOICES, state.anilistHomeCards)
            "MAL" -> Triple("Home Page Cards (MAL)", MAL_LIST_CHOICES, state.malHomeCards)
            else -> Triple("Home Page Cards (SIMKL)", SIMKL_LIST_CHOICES, state.simklHomeCards)
        }
        var draftSelection by remember(provider) { mutableStateOf(initialSelected) }

        Dialog(onDismissRequest = { activeHomeCardsModal = null }) {
            AnisuFrostedCard(blurSettings = blur, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Spacer(modifier = Modifier.height(12.dp))
                    LazyColumn(
                        modifier = Modifier.height(360.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        itemsIndexed(options) { _, label ->
                            val isChecked = label in draftSelection
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        draftSelection = if (isChecked) draftSelection - label else draftSelection + label
                                    }
                                    .padding(horizontal = 8.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(label, fontSize = 14.5.sp, color = Color.White, modifier = Modifier.weight(1f))
                                KestrelThemeCheckbox(
                                    checked = isChecked,
                                    onToggle = {
                                        draftSelection = if (isChecked) draftSelection - label else draftSelection + label
                                    }
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                                .clickable { activeHomeCardsModal = null },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Cancel", fontWeight = FontWeight.SemiBold, color = Color.White)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(accent)
                                .clickable {
                                    val updated = when (provider) {
                                        "ANILIST" -> state.copy(anilistHomeCards = draftSelection)
                                        "MAL" -> state.copy(malHomeCards = draftSelection)
                                        else -> state.copy(simklHomeCards = draftSelection)
                                    }
                                    onStateChange(updated)
                                    activeHomeCardsModal = null
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Confirm", fontWeight = FontWeight.Bold, color = onAccent)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EpisodeMetadataPriorityPage(
    state: ContentCatalogState,
    onStateChange: (ContentCatalogState) -> Unit,
    onBack: () -> Unit
) {
    val style = rememberAuraResolvedStyle()
    val accent = style.accent
    val onAccent = style.onAccent
    val blur = style.blurSettings
    val navClearance = kestrelNavClearance()
    BackHandler { onBack() }

    KestrelAmbientWallpaper {
        Box(modifier = Modifier.fillMaxSize()) {
            WithoutPlatformOverscroll {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 96.dp, start = 16.dp, end = 16.dp, bottom = navClearance + 28.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item { AuraSectionLabel("METADATA FALLBACK STRATEGY") }
                    item {
                        AnisuFrostedCard(blurSettings = blur, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Active Source Mode", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                                Text(
                                    "Choose whether to merge providers or force a specific service",
                                    fontSize = 12.5.sp,
                                    color = style.textSecondary
                                )
                                val modes = listOf("auto" to "Auto (Merged)", "ani_zip" to "ani.zip", "kitsu" to "Kitsu", "simkl" to "Simkl", "anilist" to "AniList")
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    modes.forEach { (id, label) ->
                                        val selected = state.episodeMetadataMode == id
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (selected) accent else Color.White.copy(alpha = 0.08f))
                                                .clickable { onStateChange(state.copy(episodeMetadataMode = id)) }
                                                .padding(horizontal = 11.dp, vertical = 7.dp)
                                        ) {
                                            Text(
                                                text = label,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (selected) onAccent else Color.White,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item { AuraSectionLabel("PROVIDER PRIORITY & TOGGLES") }
                    item {
                        Text(
                            "Reorder handles to change fetch priority. Top sources take precedence when resolving episode titles & thumbnails.",
                            fontSize = 12.sp,
                            color = style.textSecondary,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }

                    itemsIndexed(state.metadataSources, key = { _, item -> item.id }) { idx, source ->
                        AnisuFrostedCard(blurSettings = blur, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Outlined.DragIndicator, null, tint = style.textSecondary, modifier = Modifier.size(20.dp))
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(source.title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                    Text(
                                        source.subtitle,
                                        fontSize = 12.sp,
                                        color = style.textSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (idx > 0) {
                                    IconButton(
                                        onClick = {
                                            val mutable = state.metadataSources.toMutableList()
                                            val moved = mutable.removeAt(idx)
                                            mutable.add(idx - 1, moved)
                                            onStateChange(state.copy(metadataSources = mutable))
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Rounded.ArrowUpward, "Move up", tint = accent, modifier = Modifier.size(16.dp))
                                    }
                                }
                                if (idx < state.metadataSources.lastIndex) {
                                    IconButton(
                                        onClick = {
                                            val mutable = state.metadataSources.toMutableList()
                                            val moved = mutable.removeAt(idx)
                                            mutable.add(idx + 1, moved)
                                            onStateChange(state.copy(metadataSources = mutable))
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Rounded.ArrowDownward, "Move down", tint = accent, modifier = Modifier.size(16.dp))
                                    }
                                }
                                KestrelThemeSwitch(
                                    checked = source.enabled,
                                    onCheckedChange = { enabled ->
                                        val updated = state.metadataSources.map {
                                            if (it.id == source.id) it.copy(enabled = enabled) else it
                                        }
                                        onStateChange(state.copy(metadataSources = updated))
                                    }
                                )
                            }
                        }
                    }
                }
            }
            AnisuFrostedTopBar(title = "Episode Metadata", onBack = onBack, blurSettings = blur)
        }
    }
}

@Composable
private fun ContentNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badge: String? = null,
    onClick: () -> Unit
) {
    val style = rememberAuraResolvedStyle()
    val accent = style.accent
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        KestrelThemeIconTile(icon = icon)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                if (badge != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(accent.copy(alpha = 0.20f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(badge, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = accent)
                    }
                }
            }
            Text(subtitle, fontSize = 12.sp, color = style.textSecondary, lineHeight = 16.sp)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = style.textSecondary)
    }
}

@Composable
private fun ContentToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val style = rememberAuraResolvedStyle()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        KestrelThemeIconTile(icon = icon)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
            Text(subtitle, fontSize = 12.sp, color = style.textSecondary, lineHeight = 16.sp)
        }
        KestrelThemeSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}


@Composable
fun ContentCatalogHostPage(
    onBack: () -> Unit
) {
    val prefs by ContentCatalogPrefsStore.state.collectAsStateWithLifecycle()
    val uiState = remember(prefs) {
        ContentCatalogState(
            languageCode = prefs.languageCode,
            languageDisplay = prefs.languageDisplay,
            metadataSources = prefs.metadataSources.map {
                EpisodeMetadataSourcePref(
                    id = it.id,
                    title = it.title,
                    subtitle = it.subtitle,
                    enabled = it.enabled
                )
            },
            unifiedLibrary = prefs.unifiedLibrary,
            hideAdultContent = prefs.hideAdultContent,
            showCommunityRecommendations = prefs.showCommunityRecommendations,
            hideNsfwRecommendations = prefs.hideNsfwRecommendations,
            hideByListStatus = prefs.filterByLibraryStatus,
            anilistHomeCards = prefs.anilistHomeCards,
            malHomeCards = prefs.malHomeCards,
            simklHomeCards = prefs.simklHomeCards
        )
    }
    ContentCatalogSettingsPage(
        state = uiState,
        onStateChange = { updated ->
            ContentCatalogPrefsStore.update(
                ContentCatalogPrefs(
                    languageCode = updated.languageCode,
                    languageDisplay = updated.languageDisplay,
                    metadataSources = updated.metadataSources.map {
                        MetadataSourcePref(
                            id = it.id,
                            title = it.title,
                            subtitle = it.subtitle,
                            enabled = it.enabled
                        )
                    },
                    unifiedLibrary = updated.unifiedLibrary,
                    hideAdultContent = updated.hideAdultContent,
                    showCommunityRecommendations = updated.showCommunityRecommendations,
                    hideNsfwRecommendations = updated.hideNsfwRecommendations,
                    filterByLibraryStatus = updated.hideByListStatus,
                    anilistHomeCards = updated.anilistHomeCards,
                    malHomeCards = updated.malHomeCards,
                    simklHomeCards = updated.simklHomeCards
                )
            )
        },
        onBack = onBack
    )
}
