// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kestrel.core.designsystem.KestrelTheme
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
 * Clean single-page navigation drawer matching the minimalist full-height reference layout:
 * - Library (Continue watching, Watchlist, History, Downloads)
 * - Discover (Movies, TV shows, Anime, For you)
 * - General (Profile, Settings)
 * - Help (Help, Official site, Discord)
 * - Centered version footer anchored at the bottom without scrolling
 */
@Composable
fun KestrelHomeDrawerContent(
    tmdbConnected: Boolean = false,
    selectedCategory: DiscoverCategory?,
    selectedGenre: String? = null,
    availableGenres: List<String> = emptyList(),
    searchQuery: String = "",
    appVersionName: String = "",
    onSearchQueryChange: (String) -> Unit = {},
    onSelectCategory: (DiscoverCategory?) -> Unit,
    onSelectGenre: (String?) -> Unit = {},
    onOpenLibraryDestination: (DrawerLibraryDestination) -> Unit = { _ -> },
    onOpenMusic: () -> Unit = {},
    onOpenIptv: () -> Unit = {},
    onOpenExtensions: () -> Unit = {},
    onOpenConnectApi: () -> Unit = {},
    onOpenLibrary: () -> Unit = {},
    onOpenProfile: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHelp: () -> Unit = {},
    onOpenOfficialSite: () -> Unit = {},
    onOpenDiscord: () -> Unit = {},
    modifier: Modifier = Modifier,
    onSubmitSearch: () -> Unit = {}
) {
    val colors = KestrelTheme.colors
    val style = rememberAuraResolvedStyle()
    val accent = style.accent
    val onAccent = style.onAccent
    val drawerBg = if (colors.isLightTheme) colors.canvas else Color(0xFF0A0D13)
    val sectionColor = if (colors.isLightTheme) colors.textSecondary else Color(0xFF8B95A7)
    val itemInk = if (colors.isLightTheme) colors.textPrimary else Color(0xFFE5EAF3)
    val iconInk = if (colors.isLightTheme) colors.textSecondary else Color(0xFFB4BECE)
    val dividerColor = if (colors.isLightTheme) colors.borderSubtle else Color.White.copy(alpha = 0.08f)

    Column(
        modifier = modifier
            .fillMaxHeight()
            .width(272.dp)
            .background(drawerBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        DrawerSectionTitle("Library", sectionColor)
        DrawerNavItem(
            icon = Icons.Outlined.PlayCircleOutline,
            label = "Continue watching",
            selected = false,
            accent = accent,
            onAccent = onAccent,
            itemInk = itemInk,
            iconInk = iconInk
        ) { onOpenLibraryDestination(DrawerLibraryDestination.CONTINUE_WATCHING) }
        DrawerNavItem(
            icon = Icons.Outlined.StarOutline,
            label = "Watchlist",
            selected = false,
            accent = accent,
            onAccent = onAccent,
            itemInk = itemInk,
            iconInk = iconInk
        ) { onOpenLibraryDestination(DrawerLibraryDestination.WATCHLIST) }
        DrawerNavItem(
            icon = Icons.Outlined.History,
            label = "History",
            selected = false,
            accent = accent,
            onAccent = onAccent,
            itemInk = itemInk,
            iconInk = iconInk
        ) { onOpenLibraryDestination(DrawerLibraryDestination.HISTORY) }
        DrawerNavItem(
            icon = Icons.Outlined.DownloadForOffline,
            label = "Downloads",
            selected = false,
            accent = accent,
            onAccent = onAccent,
            itemInk = itemInk,
            iconInk = iconInk
        ) { onOpenLibraryDestination(DrawerLibraryDestination.DOWNLOADS) }

        HorizontalDivider(
            color = dividerColor,
            modifier = Modifier.padding(vertical = 8.dp)
        )

        DrawerSectionTitle("Discover", sectionColor)
        DrawerNavItem(
            icon = Icons.Outlined.Movie,
            label = "Movies",
            selected = selectedCategory == DiscoverCategory.MOVIES,
            accent = accent,
            onAccent = onAccent,
            itemInk = itemInk,
            iconInk = iconInk
        ) {
            onSelectCategory(
                if (selectedCategory == DiscoverCategory.MOVIES) null else DiscoverCategory.MOVIES
            )
        }
        DrawerNavItem(
            icon = Icons.Outlined.Tv,
            label = "TV shows",
            selected = selectedCategory == DiscoverCategory.TV_SHOWS,
            accent = accent,
            onAccent = onAccent,
            itemInk = itemInk,
            iconInk = iconInk
        ) {
            onSelectCategory(
                if (selectedCategory == DiscoverCategory.TV_SHOWS) null else DiscoverCategory.TV_SHOWS
            )
        }
        DrawerNavItem(
            icon = Icons.Outlined.AutoAwesome,
            label = "Anime",
            selected = selectedCategory == DiscoverCategory.ANIME,
            accent = accent,
            onAccent = onAccent,
            itemInk = itemInk,
            iconInk = iconInk
        ) {
            onSelectCategory(
                if (selectedCategory == DiscoverCategory.ANIME) null else DiscoverCategory.ANIME
            )
        }
        DrawerNavItem(
            icon = Icons.Outlined.Bolt,
            label = "For you",
            selected = selectedCategory == DiscoverCategory.FOR_YOU,
            accent = accent,
            onAccent = onAccent,
            itemInk = itemInk,
            iconInk = iconInk
        ) {
            onSelectCategory(
                if (selectedCategory == DiscoverCategory.FOR_YOU) null else DiscoverCategory.FOR_YOU
            )
        }

        HorizontalDivider(
            color = dividerColor,
            modifier = Modifier.padding(vertical = 8.dp)
        )

        DrawerSectionTitle("General", sectionColor)
        DrawerNavItem(
            icon = Icons.Outlined.PersonOutline,
            label = "Profile",
            selected = false,
            accent = accent,
            onAccent = onAccent,
            itemInk = itemInk,
            iconInk = iconInk,
            onClick = onOpenProfile
        )
        DrawerNavItem(
            icon = Icons.Outlined.Settings,
            label = "Settings",
            selected = false,
            accent = accent,
            onAccent = onAccent,
            itemInk = itemInk,
            iconInk = iconInk,
            onClick = onOpenSettings
        )

        HorizontalDivider(
            color = dividerColor,
            modifier = Modifier.padding(vertical = 8.dp)
        )

        DrawerSectionTitle("Help", sectionColor)
        DrawerNavItem(
            icon = Icons.AutoMirrored.Outlined.HelpOutline,
            label = "Help",
            selected = false,
            accent = accent,
            onAccent = onAccent,
            itemInk = itemInk,
            iconInk = iconInk,
            onClick = onOpenHelp
        )
        DrawerNavItem(
            icon = Icons.Outlined.Language,
            label = "Official site",
            selected = false,
            accent = accent,
            onAccent = onAccent,
            itemInk = itemInk,
            iconInk = iconInk,
            onClick = onOpenOfficialSite
        )
        DrawerNavItem(
            icon = Icons.AutoMirrored.Outlined.Chat,
            label = "Discord",
            selected = false,
            accent = accent,
            onAccent = onAccent,
            itemInk = itemInk,
            iconInk = iconInk,
            onClick = onOpenDiscord
        )

        Spacer(modifier = Modifier.weight(1f))

        Text(
            text = if (appVersionName.isNotBlank()) "Kizaku v$appVersionName" else "Kizaku",
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = sectionColor,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 4.dp)
        )
    }
}

@Composable
private fun DrawerSectionTitle(title: String, color: Color) {
    Text(
        text = title,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        color = color,
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
    )
}

@Composable
private fun DrawerNavItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    accent: Color,
    onAccent: Color,
    itemInk: Color,
    iconInk: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) accent else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) onAccent else iconInk,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            fontSize = 14.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) onAccent else itemInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
