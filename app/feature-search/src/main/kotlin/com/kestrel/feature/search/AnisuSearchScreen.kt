// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.search

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.kestrel.core.designsystem.AnisuAmbientCirclesBackground
import com.kestrel.core.designsystem.AnisuFrostedCard
import com.kestrel.core.designsystem.KestrelTheme
import com.kestrel.core.designsystem.EmptyStateView
import com.kestrel.core.designsystem.KizakuBadgeCatalog
import com.kestrel.core.designsystem.KizakuLinkedTrackersRow
import com.kestrel.core.designsystem.KizakuUserBadgesRow
import com.kestrel.core.designsystem.onPrimaryColor
import com.kestrel.core.designsystem.primaryColor
import com.kestrel.core.designsystem.rememberKestrelFling
import com.kestrel.core.designsystem.rememberKestrelImageRequest
import com.kestrel.core.preferences.KestrelAtelierStore
import com.kestrel.domain.model.AnisuUiRedesignSettings
import com.kestrel.domain.model.GenreCategory
import com.kestrel.domain.model.MediaSummary
import com.kestrel.domain.model.SearchContentCategory
import com.kestrel.feature.home.AnisuPosterCard
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AnisuSearchScreen(
    uiState: SearchUiState,
    settings: AnisuUiRedesignSettings,
    onQueryChange: (String) -> Unit,
    onSelectCategory: (SearchContentCategory) -> Unit,
    onSearchSubmit: (String?) -> Unit,
    onOpenDetails: (MediaSummary) -> Unit,
    onToggleProviderFilter: (String) -> Unit = {},
    onClearProviderFilters: () -> Unit = {},
    onOpenGenre: (GenreCategory) -> Unit = {},
    onCloseGenre: () -> Unit = {},
    onClearRecentSearches: () -> Unit = {},
    onRemoveRecentSearch: (String) -> Unit = {},
    onOpenExtensions: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    var showProviderFilterSheet by remember { mutableStateOf(false) }
    var isUserSearchMode by rememberSaveable { mutableStateOf(false) }
    var selectedUserProfile by remember { mutableStateOf<SearchCommunityMember?>(null) }
    val atelier by KestrelAtelierStore.state.collectAsStateWithLifecycle()

    val colors = KestrelTheme.colors
    val isLight = colors.isLightTheme
    val accent = if (isLight && settings.colorSwatch == com.kestrel.domain.model.AnisuColorSwatch.WHITE) {
        Color(0xFF0F172A)
    } else {
        settings.colorSwatch.primaryColor()
    }
    val onAccent = if (isLight && settings.colorSwatch == com.kestrel.domain.model.AnisuColorSwatch.WHITE) {
        Color.White
    } else {
        settings.colorSwatch.onPrimaryColor()
    }

    BackHandler(enabled = uiState.activeGenre != null) {
        onCloseGenre()
    }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (spoken.isNotEmpty()) {
                onSearchSubmit(spoken)
            }
        }
    }

    val launchVoiceSearch: () -> Unit = {
        runCatching {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Search movies, series, anime...")
            }
            voiceLauncher.launch(intent)
        }
    }

    val filteredCount = uiState.selectedProviderFilterIds.size
    val activeFilterNames = remember(uiState.providers, uiState.selectedProviderFilterIds) {
        uiState.providers
            .filter { it.providerId in uiState.selectedProviderFilterIds }
            .joinToString(", ") { it.name }
    }

    Box(modifier = modifier.fillMaxSize().background(colors.canvas)) {
        if (!isLight) {
            AnisuAmbientCirclesBackground(settings = settings)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            Spacer(Modifier.height(10.dp))

            // 160Hz Provider-Select Search Bar + Mic + Provider Filter Orb in Aura Glass
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AnisuFrostedCard(
                    blurSettings = settings.frostedBlur,
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    TextField(
                        value = uiState.query,
                        onValueChange = onQueryChange,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        textStyle = TextStyle(fontSize = 15.sp, color = KestrelTheme.colors.textPrimary),
                        placeholder = {
                            Text(
                                text = when {
                                    isUserSearchMode -> "Search Kizaku users, badges, AL / MAL..."
                                    filteredCount > 0 -> "Search ${activeFilterNames.ifBlank { "filtered" }}..."
                                    else -> "Search movies, series, anime..."
                                },
                                color = KestrelTheme.colors.textSecondary,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = "Search",
                                tint = colors.textSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (uiState.query.isNotEmpty()) {
                                    IconButton(
                                        onClick = { onQueryChange("") },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = "Clear",
                                            tint = colors.textSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = launchVoiceSearch,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Mic,
                                        contentDescription = "Voice search",
                                        tint = KestrelTheme.colors.textPrimary,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                keyboardController?.hide()
                                onSearchSubmit(null)
                            }
                        ),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            cursorColor = accent
                        )
                    )
                }

                // Provider Filter Orb with Active Count Badge
                Box(contentAlignment = Alignment.TopEnd) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(
                                if (filteredCount > 0) accent.copy(alpha = 0.22f)
                                else colors.surfaceHigh
                            )
                            .border(
                                1.dp,
                                if (filteredCount > 0) accent else colors.borderSubtle,
                                CircleShape
                            )
                            .clickable { showProviderFilterSheet = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = "Filter providers",
                            tint = if (filteredCount > 0) accent else colors.textPrimary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    if (filteredCount > 0) {
                        Box(
                            modifier = Modifier
                                .offset(x = (-2).dp, y = 2.dp)
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(accent),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = filteredCount.toString(),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = onAccent
                            )
                        }
                    }
                }
            }

            // Provider Scope Pill (when filtered to specific providers)
            if (filteredCount > 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.16f))
                            .border(1.dp, accent.copy(alpha = 0.5f), CircleShape)
                            .clickable(onClick = onClearProviderFilters)
                            .padding(start = 12.dp, end = 8.dp, top = 5.dp, bottom = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Scoped: $activeFilterNames",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = KestrelTheme.colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Clear provider filter",
                            tint = accent,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Media Category Segmented Chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(SearchContentCategory.entries) { cat ->
                    val active = !isUserSearchMode && cat == uiState.selectedCategory
                    val chipBg by animateColorAsState(
                        targetValue = if (active) accent else colors.surfaceLow,
                        animationSpec = tween(180),
                        label = "aura_search_cat"
                    )
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(chipBg)
                            .border(
                                1.dp,
                                if (active) accent else colors.borderSubtle,
                                CircleShape
                            )
                            .clickable {
                                isUserSearchMode = false
                                onSelectCategory(cat)
                            }
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = cat.displayName,
                            color = if (active) onAccent else colors.textSecondary,
                            fontSize = 13.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
                item(key = "users_tab_chip") {
                    val chipBg by animateColorAsState(
                        targetValue = if (isUserSearchMode) accent else colors.surfaceLow,
                        animationSpec = tween(180),
                        label = "aura_search_users"
                    )
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(chipBg)
                            .border(
                                1.dp,
                                if (isUserSearchMode) accent else colors.borderSubtle,
                                CircleShape
                            )
                            .clickable { isUserSearchMode = true }
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "Users",
                            color = if (isUserSearchMode) onAccent else colors.textSecondary,
                            fontSize = 13.sp,
                            fontWeight = if (isUserSearchMode) FontWeight.Bold else FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Main Search Body (Users + 4 media states)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when {
                    // 0. Kizaku Community Users Search
                    isUserSearchMode -> {
                        AuraUsersSearchContent(
                            query = uiState.query,
                            guild = atelier.guildProfile,
                            recommendations = atelier.circleCommunity.recommendations,
                            blurSettings = settings.frostedBlur,
                            accent = accent,
                            onAccent = onAccent,
                            onSelectMember = { selectedUserProfile = it }
                        )
                    }
                    // 1. Active Genre Grid
                    uiState.activeGenre != null -> {
                        val activeGenre = uiState.activeGenre
                        Column(modifier = Modifier.fillMaxSize()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(colors.surfaceHigh)
                                        .border(1.dp, colors.borderSubtle, CircleShape)
                                        .clickable(onClick = onCloseGenre),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                        contentDescription = "Back to genres",
                                        tint = KestrelTheme.colors.textPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Text(
                                    text = "${activeGenre.name.replaceFirstChar { it.uppercase() }} • ${uiState.selectedCategory.displayName}",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary
                                )
                            }

                            when {
                                uiState.isLoadingGenre -> {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(bottom = 112.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(color = accent)
                                    }
                                }
                                !uiState.genreError.isNullOrBlank() && uiState.genreItems.isEmpty() -> {
                                    EmptyStateView(
                                        icon = Icons.Outlined.ErrorOutline,
                                        title = "Couldn't load ${activeGenre.name}",
                                        description = uiState.genreError,
                                        actionLabel = "Retry",
                                        onAction = { onOpenGenre(activeGenre) },
                                        modifier = Modifier.padding(bottom = 112.dp)
                                    )
                                }
                                uiState.genreItems.isEmpty() -> {
                                    EmptyStateView(
                                        icon = Icons.Outlined.Search,
                                        title = "No titles found",
                                        description = "No titles matched ${activeGenre.name} in ${uiState.selectedCategory.displayName}.",
                                        modifier = Modifier.padding(bottom = 112.dp)
                                    )
                                }
                                else -> {
                                    LazyVerticalGrid(
                                        columns = GridCells.Fixed(3),
                                        flingBehavior = rememberKestrelFling(),
                                        contentPadding = PaddingValues(
                                            start = 16.dp,
                                            end = 16.dp,
                                            top = 8.dp,
                                            bottom = 120.dp
                                        ),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(14.dp),
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        gridItemsIndexed(
                                            uiState.genreItems,
                                            key = { idx, item -> "ag_${item.id}_$idx" }
                                        ) { _, item ->
                                            AnisuPosterCard(
                                                item = item,
                                                onClick = { onOpenDetails(item) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 2. Live Typing Suggestions (before explicit Submit)
                    uiState.query.isNotBlank() && !uiState.hasSearched -> {
                        val matchingRecents = remember(uiState.recentSearches, uiState.query) {
                            val q = uiState.query.trim().lowercase(Locale.US)
                            uiState.recentSearches.filter { it.lowercase(Locale.US).contains(q) }
                        }
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            flingBehavior = rememberKestrelFling(),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 4.dp,
                                bottom = 120.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item(key = "run_explicit_search") {
                                AnisuFrostedCard(
                                    blurSettings = settings.frostedBlur,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                                        .clickable {
                                            keyboardController?.hide()
                                            onSearchSubmit(null)
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 13.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Search,
                                            contentDescription = null,
                                            tint = accent,
                                            modifier = Modifier.size(19.dp)
                                        )
                                        Text(
                                            text = if (filteredCount > 0) {
                                                "Search \"${uiState.query.trim()}\" in $activeFilterNames"
                                            } else {
                                                "Search \"${uiState.query.trim()}\" in installed providers"
                                            },
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = KestrelTheme.colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            items(matchingRecents, key = { "sr_$it" }) { recent ->
                                AnisuFrostedCard(
                                    blurSettings = settings.frostedBlur,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            keyboardController?.hide()
                                            onSearchSubmit(recent)
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 11.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = recent,
                                            fontSize = 14.sp,
                                            color = KestrelTheme.colors.textPrimary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "Recent",
                                            fontSize = 11.sp,
                                            color = colors.textMuted
                                        )
                                    }
                                }
                            }

                            if (uiState.isLoadingSuggestions && uiState.phoneSuggestions.isEmpty()) {
                                item(key = "sug_loading") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 22.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(
                                            color = accent,
                                            modifier = Modifier.size(24.dp),
                                            strokeWidth = 2.dp
                                        )
                                    }
                                }
                            }

                            itemsIndexed(
                                uiState.phoneSuggestions,
                                key = { idx, item -> "ps_${item.id}_$idx" }
                            ) { _, item ->
                                AnisuFrostedCard(
                                    blurSettings = settings.frostedBlur,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            keyboardController?.hide()
                                            onSearchSubmit(item.title)
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(44.dp)
                                                .height(62.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(colors.surfaceHigh)
                                        ) {
                                            val req = rememberKestrelImageRequest(item.posterUrl, item.posterHeaders, 88, 124)
                                            if (req != null) {
                                                AsyncImage(
                                                    model = req,
                                                    contentDescription = item.title,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = item.title,
                                                fontSize = 14.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = KestrelTheme.colors.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val sub = listOfNotNull(
                                                item.year?.toString(),
                                                item.type.name.lowercase(Locale.US).replaceFirstChar { it.uppercase() }
                                            ).joinToString(" • ")
                                            if (sub.isNotBlank()) {
                                                Text(
                                                    text = sub,
                                                    fontSize = 12.sp,
                                                    color = colors.textSecondary
                                                )
                                            }
                                        }
                                        Icon(
                                            imageVector = Icons.Outlined.Search,
                                            contentDescription = null,
                                            tint = accent.copy(alpha = 0.85f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3. Discovery Home (Recent Searches, For You Tags, 2-Col Genre Discovery Cards)
                    uiState.query.isBlank() -> {
                        val genreRows = remember(uiState.genreCategories) {
                            uiState.genreCategories.chunked(3)
                        }
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            flingBehavior = rememberKestrelFling(),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 6.dp,
                                bottom = 120.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            if (uiState.recentSearches.isNotEmpty()) {
                                item(key = "recent_section") {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Recent searches",
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = colors.textPrimary
                                            )
                                            Text(
                                                text = "Clear",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = colors.textSecondary,
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .clickable(onClick = onClearRecentSearches)
                                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            uiState.recentSearches.forEach { recent ->
                                                AuraOutlineSearchChip(
                                                    label = recent,
                                                    showRemove = true,
                                                    onRemove = { onRemoveRecentSearch(recent) },
                                                    onClick = { onSearchSubmit(recent) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (uiState.forYouTags.isNotEmpty()) {
                                item(key = "for_you_section") {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text(
                                            text = "For you",
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.textPrimary
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            uiState.forYouTags.forEach { tag ->
                                                AuraOutlineSearchChip(
                                                    label = tag,
                                                    showRemove = false,
                                                    onRemove = {},
                                                    onClick = { onSearchSubmit(tag) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            items(genreRows.size, key = { idx -> "aura_genre_row_$idx" }) { rowIndex ->
                                val trio = genreRows[rowIndex]
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    trio.forEach { genre ->
                                        AuraGenreDiscoveryCard(
                                            genre = genre,
                                            artworkUrl = uiState.genreArtwork[genre.id],
                                            onClick = { onOpenGenre(genre) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    repeat((3 - trio.size).coerceAtLeast(0)) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }

                            if (genreRows.isEmpty() && uiState.discoveryItems.isNotEmpty()) {
                                item(key = "fallback_discovery_row") {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text(
                                            text = "Trending Now",
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.textPrimary
                                        )
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                            itemsIndexed(
                                                uiState.discoveryItems,
                                                key = { idx, item -> "disc_${item.id}_$idx" }
                                            ) { _, item ->
                                                AnisuPosterCard(
                                                    item = item,
                                                    modifier = Modifier.width(122.dp),
                                                    onClick = { onOpenDetails(item) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 4. Submitted Provider-Grouped Search Results
                    uiState.isSearching && uiState.groups.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(bottom = 112.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = accent)
                        }
                    }

                    uiState.groups.isEmpty() -> {
                        EmptyStateView(
                            icon = Icons.Outlined.Search,
                            title = if (uiState.providers.isEmpty()) "No providers enabled" else "No results",
                            description = if (uiState.providers.isEmpty()) {
                                "Install or enable providers in Extensions to search streams."
                            } else {
                                "Try a shorter title or enable more sources."
                            },
                            actionLabel = "Open Extensions",
                            onAction = onOpenExtensions,
                            modifier = Modifier.padding(bottom = 112.dp)
                        )
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            flingBehavior = rememberKestrelFling(),
                            contentPadding = PaddingValues(top = 6.dp, bottom = 120.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            itemsIndexed(
                                uiState.groups,
                                key = { idx, g -> "grp_${g.providerId}_$idx" }
                            ) { _, group ->
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = group.providerName,
                                                color = KestrelTheme.colors.textPrimary,
                                                fontSize = 18.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(accent.copy(alpha = 0.18f))
                                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = group.items.size.toString(),
                                                    color = accent,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                        val groupErrorText = group.errorMessage
                                        if (groupErrorText != null) {
                                            Text(
                                                text = groupErrorText,
                                                fontSize = 11.5.sp,
                                                color = Color(0xFFFCA5A5),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(start = 12.dp)
                                            )
                                        }
                                    }

                                    if (group.items.isEmpty()) {
                                        Text(
                                            text = "No matches found on ${group.providerName}.",
                                            color = colors.textMuted,
                                            fontSize = 13.sp,
                                            modifier = Modifier.padding(horizontal = 16.dp)
                                        )
                                    } else {
                                        LazyRow(
                                            contentPadding = PaddingValues(horizontal = 16.dp),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            itemsIndexed(
                                                group.items,
                                                key = { idx, item -> "${group.providerId}_${item.id}_$idx" }
                                            ) { _, item ->
                                                AnisuPosterCard(
                                                    item = item,
                                                    modifier = Modifier.width(122.dp),
                                                    onClick = { onOpenDetails(item) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // 160Hz Filter Search Providers Bottom Sheet
    if (showProviderFilterSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showProviderFilterSheet = false },
            sheetState = sheetState,
            containerColor = colors.surfaceLow,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Filter Search Providers",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Select 1 provider for strict isolation or multiple to compare",
                            fontSize = 12.sp,
                            color = colors.textSecondary
                        )
                    }
                    if (uiState.selectedProviderFilterIds.isNotEmpty()) {
                        Text(
                            text = "All",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable(onClick = onClearProviderFilters)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                if (uiState.providers.isEmpty()) {
                    Text(
                        text = "No providers installed or enabled yet.",
                        color = colors.textSecondary,
                        fontSize = 13.5.sp,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(uiState.providers, key = { "apf_${it.providerId}" }) { prov ->
                            val selected = prov.providerId in uiState.selectedProviderFilterIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selected) accent.copy(alpha = 0.16f) else colors.surfaceHigh)
                                    .border(
                                        1.dp,
                                        if (selected) accent else colors.borderSubtle,
                                        RoundedCornerShape(14.dp)
                                    )
                                    .clickable { onToggleProviderFilter(prov.providerId) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Checkbox(
                                    checked = selected,
                                    onCheckedChange = { onToggleProviderFilter(prov.providerId) },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = accent,
                                        checkmarkColor = onAccent,
                                        uncheckedColor = colors.textMuted
                                    )
                                )
                                Text(
                                    text = prov.name,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = KestrelTheme.colors.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                if (prov.language.isNotBlank()) {
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(colors.surfaceLow)
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = prov.language.uppercase(Locale.US),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.textPrimary.copy(alpha = 0.72f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = { showProviderFilterSheet = false },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = onAccent
                    )
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Apply Scope", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    selectedUserProfile?.let { member ->
        SearchMemberDossierDialog(
            member = member,
            isFollowing = member.id in atelier.guildProfile.followedMemberIds,
            accent = accent,
            onAccent = onAccent,
            onToggleFollow = {
                KestrelAtelierStore.updateGuildProfile { g ->
                    val next = if (member.id in g.followedMemberIds) g.followedMemberIds - member.id else g.followedMemberIds + member.id
                    g.copy(followedMemberIds = next)
                }
            },
            onDismiss = { selectedUserProfile = null }
        )
    }
}

@Composable
private fun AuraOutlineSearchChip(
    label: String,
    showRemove: Boolean,
    onRemove: () -> Unit,
    onClick: () -> Unit
) {
    val colors = KestrelTheme.colors
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(colors.surfaceLow)
            .border(1.dp, colors.borderSubtle, CircleShape)
            .clickable(onClick = onClick)
            .padding(
                start = 14.dp,
                end = if (showRemove) 8.dp else 14.dp,
                top = 8.dp,
                bottom = 8.dp
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (showRemove) {
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = "Remove $label",
                tint = colors.textMuted,
                modifier = Modifier
                    .size(14.dp)
                    .clickable(onClick = onRemove)
            )
        }
    }
}

@Composable
private fun AuraGenreDiscoveryCard(
    genre: GenreCategory,
    artworkUrl: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tint = Color(genre.tintHex)
    Box(
        modifier = modifier
            .height(92.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        tint.copy(alpha = 0.85f),
                        tint.copy(alpha = 0.45f)
                    )
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = genre.name,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = KestrelTheme.colors.textPrimary,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 14.dp, top = 12.dp)
        )

        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 8.dp, y = 10.dp)
                .width(74.dp)
                .aspectRatio(0.78f)
                .rotate(9f)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.Black.copy(alpha = 0.35f))
                .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(12.dp))
        ) {
            val req = rememberKestrelImageRequest(artworkUrl, emptyMap(), 148, 190)
            if (req != null) {
                AsyncImage(
                    model = req,
                    contentDescription = genre.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

private data class SearchCommunityMember(
    val id: String,
    val handle: String,
    val subtitle: String,
    val roleId: String,
    val badgeIds: List<String>,
    val points: Int,
    val watchedCount: Int,
    val picksCount: Int,
    val anilist: String = "",
    val mal: String = "",
    val simkl: String = "",
    val trakt: String = "",
    val isSelf: Boolean = false
)

@Composable
private fun AuraUsersSearchContent(
    query: String,
    guild: com.kestrel.core.preferences.GuildProfileConfig,
    recommendations: List<com.kestrel.core.preferences.CircleRecommendationRecord>,
    blurSettings: com.kestrel.domain.model.FrostedBlurSettings,
    accent: Color,
    onAccent: Color,
    onSelectMember: (SearchCommunityMember) -> Unit
) {
    val allMembers = remember(guild, recommendations) {
        val base = mutableListOf(
            SearchCommunityMember(
                id = "self_user",
                handle = "You",
                subtitle = "Active Local Profile",
                roleId = guild.userRole,
                badgeIds = guild.equippedBadgeIds,
                points = guild.points,
                watchedCount = 0,
                picksCount = recommendations.count { it.createdByMe || it.curatorNotes.any { n -> n.isMine } },
                anilist = guild.linkedAnilistHandle,
                mal = guild.linkedMalHandle,
                simkl = guild.linkedSimklHandle,
                trakt = guild.linkedTraktHandle,
                isSelf = true
            )
        )
        recommendations.flatMap { it.curatorNotes }.forEach { note ->
            if (!note.isMine && base.none { it.handle.equals(note.authorHandle, ignoreCase = true) }) {
                base += SearchCommunityMember(
                    id = "member_${note.authorHandle.lowercase(Locale.US)}",
                    handle = note.authorHandle,
                    subtitle = "Kizaku Community Curator",
                    roleId = note.authorRole,
                    badgeIds = note.authorBadgeIds,
                    points = 4200,
                    watchedCount = 96,
                    picksCount = 1,
                    anilist = note.linkedAnilist,
                    mal = note.linkedMal,
                    simkl = note.linkedSimkl
                )
            }
        }
        base
    }

    val filtered = remember(allMembers, query) {
        val q = query.trim().lowercase(Locale.US)
        if (q.isBlank()) allMembers
        else allMembers.filter { m ->
            val roleTitle = KizakuBadgeCatalog.findById(m.roleId)?.title.orEmpty()
            m.handle.lowercase(Locale.US).contains(q) ||
                m.subtitle.lowercase(Locale.US).contains(q) ||
                roleTitle.lowercase(Locale.US).contains(q) ||
                m.anilist.lowercase(Locale.US).contains(q) ||
                m.mal.lowercase(Locale.US).contains(q) ||
                m.simkl.lowercase(Locale.US).contains(q) ||
                m.trakt.lowercase(Locale.US).contains(q)
        }
    }

    if (filtered.isEmpty()) {
        EmptyStateView(
            icon = Icons.Outlined.Search,
            title = "No matching users",
            description = "No Kizaku Community user matched \"$query\". Try another handle or badge role.",
            modifier = Modifier.padding(bottom = 112.dp)
        )
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        flingBehavior = rememberKestrelFling(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(filtered, key = { it.id }) { member ->
            val isFollowing = member.id in guild.followedMemberIds
            AnisuFrostedCard(
                blurSettings = blurSettings,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectMember(member) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.35f), KestrelTheme.colors.surfaceHigh)))
                            .border(1.dp, accent.copy(alpha = 0.55f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = member.handle.take(1).uppercase(),
                            color = KestrelTheme.colors.textPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = member.handle,
                                color = KestrelTheme.colors.textPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            KizakuUserBadgesRow(
                                roleId = member.roleId,
                                equippedBadgeIds = member.badgeIds,
                                badgeSize = 17.dp,
                                spacing = 3.dp
                            )
                        }
                        Text(
                            text = "${member.subtitle} · ${member.points} pts",
                            color = KestrelTheme.colors.textSecondary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (member.anilist.isNotBlank() || member.mal.isNotBlank() || member.simkl.isNotBlank() || member.trakt.isNotBlank()) {
                            Spacer(Modifier.height(5.dp))
                            KizakuLinkedTrackersRow(
                                anilistHandle = member.anilist,
                                malHandle = member.mal,
                                simklHandle = member.simkl,
                                traktHandle = member.trakt,
                                compact = true
                            )
                        }
                    }
                    if (!member.isSelf) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isFollowing) KestrelTheme.colors.surfaceHigh else accent)
                                .clickable {
                                    KestrelAtelierStore.updateGuildProfile { g ->
                                        val next = if (isFollowing) g.followedMemberIds - member.id else g.followedMemberIds + member.id
                                        g.copy(followedMemberIds = next)
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = if (isFollowing) Icons.Rounded.PersonRemove else Icons.Rounded.PersonAdd,
                                contentDescription = if (isFollowing) "Unfollow" else "Follow",
                                tint = if (isFollowing) KestrelTheme.colors.textPrimary else onAccent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchMemberDossierDialog(
    member: SearchCommunityMember,
    isFollowing: Boolean,
    accent: Color,
    onAccent: Color,
    onToggleFollow: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = KestrelTheme.colors
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .clip(RoundedCornerShape(24.dp))
                .background(colors.surfaceLow)
                .border(1.dp, colors.borderSubtle, RoundedCornerShape(24.dp))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.24f))
                    .border(1.5.dp, accent, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(member.handle.take(1).uppercase(), color = KestrelTheme.colors.textPrimary, fontSize = 24.sp, fontWeight = FontWeight.Black)
            }
            Text(member.handle, color = KestrelTheme.colors.textPrimary, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Text(member.subtitle, color = colors.textSecondary, fontSize = 12.5.sp)

            KizakuUserBadgesRow(
                roleId = member.roleId,
                equippedBadgeIds = member.badgeIds,
                badgeSize = 26.dp,
                spacing = 6.dp,
                showRolePill = true
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surfaceHigh)
                        .padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("${member.points}", color = accent, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text("Points", color = colors.textSecondary, fontSize = 11.sp)
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surfaceHigh)
                        .padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("${member.watchedCount}", color = KestrelTheme.colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text("Tracked", color = colors.textSecondary, fontSize = 11.sp)
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surfaceHigh)
                        .padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("${member.picksCount}", color = KestrelTheme.colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text("Picks", color = colors.textSecondary, fontSize = 11.sp)
                }
            }

            KizakuLinkedTrackersRow(
                anilistHandle = member.anilist,
                malHandle = member.mal,
                simklHandle = member.simkl,
                traktHandle = member.trakt
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!member.isSelf) {
                    Button(
                        onClick = onToggleFollow,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isFollowing) colors.surfaceHigh else accent,
                            contentColor = if (isFollowing) colors.textPrimary else onAccent
                        )
                    ) {
                        Text(if (isFollowing) "Following" else "Follow", fontWeight = FontWeight.Bold)
                    }
                }
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.surfaceHigh, contentColor = colors.textPrimary)
                ) {
                    Text("Close", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
