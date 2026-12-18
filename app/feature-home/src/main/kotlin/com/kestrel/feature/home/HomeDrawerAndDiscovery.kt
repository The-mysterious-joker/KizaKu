// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kestrel.core.designsystem.AnisuFrostedCard
import com.kestrel.core.designsystem.KestrelThemeIconTile
import com.kestrel.core.designsystem.rememberAuraResolvedStyle
import com.kestrel.domain.model.HomeDiscoverType

enum class DiscoverCategory(val label: String) {
    MOVIES("Movies"),
    TV_SHOWS("TV shows"),
    ANIME("Anime"),
    FOR_YOU("For you");

    fun toHomeDiscoverType(): HomeDiscoverType = when (this) {
        MOVIES -> HomeDiscoverType.MOVIES
        TV_SHOWS -> HomeDiscoverType.TV_SHOWS
        ANIME -> HomeDiscoverType.ANIME
        FOR_YOU -> HomeDiscoverType.FOR_YOU
    }
}

enum class DrawerLibraryDestination {
    CONTINUE_WATCHING,
    WATCHLIST,
    HISTORY,
    DOWNLOADS
}

/**
 * Full-featured Kizaku Navigation Drawer inspired by the reference layout:
 * - Library shortcuts (Continue watching, Watchlist, History, Downloads)
 * - Discover types (All Providers, Movies, TV shows, Anime, For you) that filter Home immediately
 * - 3-column [][][] Genres discovery grid powered by Stremio TMDB + Anime Kitsu + Personal TMDB API key
 * - Media destinations (Music, IPTV, Extensions)
 * - General (Profile, Settings) & Help (Help, Official site, Discord)
 */
@Composable
fun KestrelHomeDrawerContent(
    tmdbConnected: Boolean,
    selectedCategory: DiscoverCategory?,
    selectedGenre: String?,
    availableGenres: List<String>,
    searchQuery: String,
    appVersionName: String = "",
    onSearchQueryChange: (String) -> Unit,
    onSelectCategory: (DiscoverCategory?) -> Unit,
    onSelectGenre: (String?) -> Unit,
    onOpenLibraryDestination: (DrawerLibraryDestination) -> Unit = { _ -> },
    onOpenMusic: () -> Unit,
    onOpenIptv: () -> Unit,
    onOpenExtensions: () -> Unit = {},
    onOpenConnectApi: () -> Unit,
    onOpenLibrary: () -> Unit = {},
    onOpenProfile: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHelp: () -> Unit = {},
    onOpenOfficialSite: () -> Unit = {},
    onOpenDiscord: () -> Unit = {},
    modifier: Modifier = Modifier,
    onSubmitSearch: () -> Unit = {}
) {
    val style = rememberAuraResolvedStyle()
    val accent = style.accent
    val onAccent = style.onAccent
    val genreRows = availableGenres.chunked(3)

    Column(
        modifier = modifier
            .fillMaxHeight()
            .width(316.dp)
            .background(Color(0xF6111319))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Brand Row + TMDB Status Pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Brush.linearGradient(listOf(accent, accent.copy(alpha = 0.55f)))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = onAccent,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Text(
                    text = "Kizaku",
                    fontSize = 21.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
            }
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(
                        if (tmdbConnected) Color(0xFF10B981).copy(alpha = 0.18f)
                        else accent.copy(alpha = 0.14f)
                    )
                    .border(
                        1.dp,
                        if (tmdbConnected) Color(0xFF10B981).copy(alpha = 0.45f)
                        else accent.copy(alpha = 0.40f),
                        CircleShape
                    )
                    .clickable { onOpenConnectApi() }
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (tmdbConnected) Icons.Rounded.CheckCircle else Icons.Rounded.Key,
                        contentDescription = null,
                        tint = if (tmdbConnected) Color(0xFF34D399) else accent,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = if (tmdbConnected) "TMDB Key" else "Add TMDB",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (tmdbConnected) Color(0xFF6EE7B7) else accent
                    )
                }
            }
        }

        // Quick Search Bar inside Drawer
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            leadingIcon = { Icon(Icons.Rounded.Search, null, tint = accent) },
            placeholder = { Text("Search movies, shows, anime...", fontSize = 13.sp) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSubmitSearch() }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = accent,
                unfocusedBorderColor = Color.White.copy(alpha = 0.20f),
                focusedPlaceholderColor = Color.White.copy(alpha = 0.55f),
                unfocusedPlaceholderColor = Color.White.copy(alpha = 0.55f),
                cursorColor = accent
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        if (!tmdbConnected) {
            AnisuFrostedCard(
                blurSettings = style.blurSettings,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenConnectApi() }
            ) {
                Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Connect Personal TMDB API Key", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = accent)
                    Text(
                        "Tap to add your TMDB key in Integrations for personal catalogs alongside Stremio TMDB & Anime Kitsu.",
                        fontSize = 11.5.sp,
                        color = style.textSecondary,
                        lineHeight = 15.sp
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // 1. LIBRARY
            item {
                DrawerSectionTitle("Library", style.textSecondary)
            }
            item {
                DrawerNavItem(
                    icon = Icons.Rounded.PlayCircleOutline,
                    label = "Continue watching",
                    selected = false,
                    accent = accent,
                    onAccent = onAccent
                ) { onOpenLibraryDestination(DrawerLibraryDestination.CONTINUE_WATCHING) }
            }
            item {
                DrawerNavItem(
                    icon = Icons.Rounded.BookmarkAdded,
                    label = "Watchlist",
                    selected = false,
                    accent = accent,
                    onAccent = onAccent
                ) { onOpenLibraryDestination(DrawerLibraryDestination.WATCHLIST) }
            }
            item {
                DrawerNavItem(
                    icon = Icons.Rounded.History,
                    label = "History",
                    selected = false,
                    accent = accent,
                    onAccent = onAccent
                ) { onOpenLibraryDestination(DrawerLibraryDestination.HISTORY) }
            }
            item {
                DrawerNavItem(
                    icon = Icons.Rounded.DownloadForOffline,
                    label = "Downloads",
                    selected = false,
                    accent = accent,
                    onAccent = onAccent
                ) { onOpenLibraryDestination(DrawerLibraryDestination.DOWNLOADS) }
            }

            item {
                HorizontalDivider(
                    color = Color.White.copy(alpha = 0.08f),
                    modifier = Modifier.padding(vertical = 6.dp)
                )
            }

            // 2. DISCOVER
            item {
                DrawerSectionTitle("Discover", style.textSecondary)
            }
            item {
                DrawerNavItem(
                    icon = Icons.Rounded.DashboardCustomize,
                    label = "All Providers",
                    selected = selectedCategory == null && selectedGenre == null,
                    accent = accent,
                    onAccent = onAccent
                ) { onSelectCategory(null) }
            }
            item {
                DrawerNavItem(
                    icon = Icons.Rounded.MovieCreation,
                    label = "Movies",
                    selected = selectedCategory == DiscoverCategory.MOVIES,
                    accent = accent,
                    onAccent = onAccent
                ) { onSelectCategory(DiscoverCategory.MOVIES) }
            }
            item {
                DrawerNavItem(
                    icon = Icons.Rounded.LiveTv,
                    label = "TV shows",
                    selected = selectedCategory == DiscoverCategory.TV_SHOWS,
                    accent = accent,
                    onAccent = onAccent
                ) { onSelectCategory(DiscoverCategory.TV_SHOWS) }
            }
            item {
                DrawerNavItem(
                    icon = Icons.Rounded.AutoAwesome,
                    label = "Anime",
                    selected = selectedCategory == DiscoverCategory.ANIME,
                    accent = accent,
                    onAccent = onAccent
                ) { onSelectCategory(DiscoverCategory.ANIME) }
            }
            item {
                DrawerNavItem(
                    icon = Icons.Rounded.Bolt,
                    label = "For you",
                    selected = selectedCategory == DiscoverCategory.FOR_YOU,
                    accent = accent,
                    onAccent = onAccent
                ) { onSelectCategory(DiscoverCategory.FOR_YOU) }
            }

            // 3-COLUMN [][][] GENRES GRID
            item {
                Spacer(modifier = Modifier.height(4.dp))
                DrawerSectionTitle("Genres", style.textSecondary)
            }
            items(genreRows.size, key = { idx -> "drawer_genre_row_$idx" }) { rowIdx ->
                val trio = genreRows[rowIdx]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    trio.forEach { genre ->
                        val active = if (genre.equals("All", ignoreCase = true)) {
                            selectedGenre == null
                        } else {
                            selectedGenre.equals(genre, ignoreCase = true)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (active) accent else Color.White.copy(alpha = 0.08f)
                                )
                                .border(
                                    1.dp,
                                    if (active) accent else Color.White.copy(alpha = 0.12f),
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable {
                                    onSelectGenre(
                                        if (genre.equals("All", ignoreCase = true) || active) null else genre
                                    )
                                }
                                .padding(horizontal = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = genre,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (active) onAccent else Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    repeat((3 - trio.size).coerceAtLeast(0)) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            item {
                HorizontalDivider(
                    color = Color.White.copy(alpha = 0.08f),
                    modifier = Modifier.padding(vertical = 6.dp)
                )
            }

            // 3. MEDIA & EXTENSIONS
            item { DrawerSectionTitle("Media & Addons", style.textSecondary) }
            item {
                DrawerNavItem(
                    icon = Icons.Rounded.LibraryMusic,
                    label = "Music",
                    selected = false,
                    accent = accent,
                    onAccent = onAccent,
                    onClick = onOpenMusic
                )
            }
            item {
                DrawerNavItem(
                    icon = Icons.Rounded.Sensors,
                    label = "IPTV",
                    selected = false,
                    accent = accent,
                    onAccent = onAccent,
                    onClick = onOpenIptv
                )
            }
            item {
                DrawerNavItem(
                    icon = Icons.Rounded.Extension,
                    label = "Extensions",
                    selected = false,
                    accent = accent,
                    onAccent = onAccent,
                    onClick = onOpenExtensions
                )
            }

            item {
                HorizontalDivider(
                    color = Color.White.copy(alpha = 0.08f),
                    modifier = Modifier.padding(vertical = 6.dp)
                )
            }

            // 4. GENERAL
            item { DrawerSectionTitle("General", style.textSecondary) }
            item {
                DrawerNavItem(
                    icon = Icons.Rounded.AccountCircle,
                    label = "Profile",
                    selected = false,
                    accent = accent,
                    onAccent = onAccent,
                    onClick = onOpenProfile
                )
            }
            item {
                DrawerNavItem(
                    icon = Icons.Rounded.Tune,
                    label = "Settings",
                    selected = false,
                    accent = accent,
                    onAccent = onAccent,
                    onClick = onOpenSettings
                )
            }

            item {
                HorizontalDivider(
                    color = Color.White.copy(alpha = 0.08f),
                    modifier = Modifier.padding(vertical = 6.dp)
                )
            }

            // 5. HELP
            item { DrawerSectionTitle("Help", style.textSecondary) }
            item {
                DrawerNavItem(
                    icon = Icons.AutoMirrored.Rounded.HelpOutline,
                    label = "Help",
                    selected = false,
                    accent = accent,
                    onAccent = onAccent,
                    onClick = onOpenHelp
                )
            }
            item {
                DrawerNavItem(
                    icon = Icons.Rounded.Language,
                    label = "Official site",
                    selected = false,
                    accent = accent,
                    onAccent = onAccent,
                    onClick = onOpenOfficialSite
                )
            }
            item {
                DrawerNavItem(
                    icon = Icons.Rounded.Forum,
                    label = "Discord",
                    selected = false,
                    accent = accent,
                    onAccent = onAccent,
                    onClick = onOpenDiscord
                )
            }
        }

        if (appVersionName.isNotBlank()) {
            Text(
                text = "Kizaku $appVersionName",
                fontSize = 11.5.sp,
                color = style.textSecondary.copy(alpha = 0.72f),
                modifier = Modifier.padding(top = 2.dp, start = 4.dp)
            )
        }
    }
}

@Composable
private fun DrawerSectionTitle(title: String, color: Color) {
    Text(
        text = title,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.Bold,
        color = color.copy(alpha = 0.85f),
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
    )
}

@Composable
private fun DrawerNavItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    accent: Color,
    onAccent: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) accent else Color.Transparent)
            .border(1.dp, if (selected) accent else Color.Transparent, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (selected) {
            Icon(icon, null, tint = onAccent, modifier = Modifier.size(20.dp))
        } else {
            KestrelThemeIconTile(icon = icon, size = 30.dp)
        }
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            color = if (selected) onAccent else Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
