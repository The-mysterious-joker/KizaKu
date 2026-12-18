// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.app.navigation

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import com.kestrel.core.designsystem.KizakuLiveRecommendationsStore
import kotlinx.coroutines.launch
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.kestrel.core.R
import com.kestrel.core.designsystem.AtelierBackdropLayer
import com.kestrel.core.designsystem.KestrelTheme
import com.kestrel.core.designsystem.KizakuBadgeCatalog
import com.kestrel.core.designsystem.KizakuBadgeDetailDialog
import com.kestrel.core.designsystem.KizakuLinkedTrackersRow
import com.kestrel.core.designsystem.KizakuSigilMedallion
import com.kestrel.core.designsystem.KizakuUserBadge
import com.kestrel.core.designsystem.KizakuUserBadgesRow
import com.kestrel.core.designsystem.onPrimaryColor
import com.kestrel.core.designsystem.primaryColor
import com.kestrel.core.designsystem.rememberKestrelImageRequest
import com.kestrel.core.preferences.CircleMediaCategory
import com.kestrel.core.preferences.KestrelAtelierStore
import com.kestrel.domain.model.AnisuUiRedesignSettings
import com.kestrel.domain.model.CatalogRow
import com.kestrel.domain.model.LibraryEntry
import com.kestrel.domain.model.MediaSummary
import com.kestrel.domain.model.MangaProgressInfo
import com.kestrel.domain.model.MediaType
import com.kestrel.domain.model.UserProfile
import com.kestrel.domain.model.WatchlistBucket
import com.kestrel.feature.home.AnisuPosterCard
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt
import kotlin.math.sin

enum class ProfileLibraryOverlay {
    MY_LIST,
    CONTINUE,
    COLLECTION
}

private val ProfileAvatarColorOptions = listOf(
    0xFF1976D2L,
    0xFF7C3AEDL,
    0xFF0D9488L,
    0xFFDB2777L,
    0xFFEA580CL,
    0xFF2563EBL
)

/**
 * Clean Aura Glass Profile Hub:
 * - Top-right Settings button
 * - Avatar + Profile Name + "Local account" + Edit Pencil (rename / color / Integrations Connect)
 * - 5-item Quick Action Strip: Downloads, My List, Continue, Collection, Music
 * - Single Rounded Menu Card: Settings, Help center, Telegram, Report a bug, Update
 * - Centered version footer
 */
@Composable
fun AnisuProfileScreen(
    profileName: String,
    activeProfile: UserProfile,
    connectedProviderLabel: String?,
    appVersionName: String,
    favorites: List<LibraryEntry>,
    watching: List<LibraryEntry>,
    planning: List<LibraryEntry>,
    completed: List<LibraryEntry>,
    dropped: List<LibraryEntry>,
    settings: AnisuUiRedesignSettings,
    onOpenIntegrationsConnect: () -> Unit,
    onUpdateProfile: (id: String, name: String, avatarColorHex: Long, avatarUrl: String?) -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenMusic: () -> Unit,
    onOpenIptv: () -> Unit = {},
    onOpenSettings: () -> Unit,
    onOpenUpdates: () -> Unit,
    onOpenEntry: (LibraryEntry) -> Unit,
    modifier: Modifier = Modifier,
    catalogRows: List<CatalogRow> = emptyList(),
    activeProviderName: String? = null,
    onOpenCommunity: () -> Unit = {},
    initialLibraryOverlay: ProfileLibraryOverlay? = null,
    onConsumeInitialLibraryOverlay: () -> Unit = {},
    libraryHistory: List<LibraryEntry> = emptyList(),
    mangaProgress: List<MangaProgressInfo> = emptyList()
) {
    val context = LocalContext.current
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

    var libraryOverlay by rememberSaveable { mutableStateOf<ProfileLibraryOverlay?>(null) }
    LaunchedEffect(initialLibraryOverlay) {
        if (initialLibraryOverlay != null) {
            libraryOverlay = initialLibraryOverlay
            onConsumeInitialLibraryOverlay()
        }
    }
    var selectedBucket by rememberSaveable { mutableStateOf(WatchlistBucket.FAVOURITES) }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showHelpDialog by remember { mutableStateOf(false) }
    var showRecommendDialog by remember { mutableStateOf(false) }
    var showStatsDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = libraryOverlay != null) {
        libraryOverlay = null
    }

    val openBrowser: (String) -> Unit = { url ->
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }.onFailure {
            Toast.makeText(context, "Could not open browser", Toast.LENGTH_SHORT).show()
        }
    }

    val atelier by KestrelAtelierStore.state.collectAsStateWithLifecycle()
    val guild = atelier.guildProfile

    Box(modifier = modifier.fillMaxSize()) {
        AtelierBackdropLayer(settings = settings)

        AnimatedContent(
            targetState = libraryOverlay,
            label = "profile_overlay_transition"
        ) { activeOverlay ->
            if (activeOverlay != null) {
                val (overlayTitle, entries) = when (activeOverlay) {
                    ProfileLibraryOverlay.MY_LIST -> {
                        val bucketEntries = when (selectedBucket) {
                            WatchlistBucket.FAVOURITES -> favorites
                            WatchlistBucket.WATCHING -> watching
                            WatchlistBucket.PLANNING -> planning
                            WatchlistBucket.COMPLETED -> completed
                            WatchlistBucket.DROPPED -> dropped
                        }
                        "My List" to bucketEntries
                    }
                    ProfileLibraryOverlay.CONTINUE -> "Continue" to watching
                    ProfileLibraryOverlay.COLLECTION -> {
                        val all = (completed + watching + favorites + planning).distinctBy { it.mediaId }
                        "Collection" to all
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp)
                ) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(colors.surfaceHigh)
                                .border(1.dp, colors.borderSubtle, CircleShape)
                                .clickable { libraryOverlay = null },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = colors.textPrimary
                            )
                        }
                        Text(
                            text = overlayTitle,
                            color = KestrelTheme.colors.textPrimary,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (activeOverlay == ProfileLibraryOverlay.MY_LIST) {
                        Spacer(Modifier.height(14.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(WatchlistBucket.entries) { bucket ->
                                val active = bucket == selectedBucket
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (active) accent else colors.surfaceLow)
                                        .clickable { selectedBucket = bucket }
                                        .padding(horizontal = 16.dp, vertical = 9.dp)
                                ) {
                                    Text(
                                        text = bucket.displayName,
                                        color = if (active) onAccent else colors.textSecondary,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    if (entries.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(horizontal = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Nothing in $overlayTitle yet. Open any movie or show and tap + or Watch to see it here.",
                                color = KestrelTheme.colors.textSecondary,
                                fontSize = 14.sp,
                                textAlign = TextAlign.Center,
                                lineHeight = 20.sp
                            )
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            contentPadding = PaddingValues(bottom = 112.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(entries, key = { it.mediaId }) { entry ->
                                AnisuPosterCard(
                                    item = MediaSummary(
                                        id = entry.mediaId,
                                        providerId = entry.providerId,
                                        providerName = entry.providerName,
                                        title = entry.title,
                                        url = entry.url,
                                        type = entry.type,
                                        posterUrl = entry.posterUrl
                                    ),
                                    onClick = { onOpenEntry(entry) }
                                )
                            }
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp)
                ) {
                    Spacer(Modifier.height(8.dp))

                    // Top-Right Settings Icon
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        IconButton(onClick = onOpenSettings) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = "Settings",
                                tint = KestrelTheme.colors.textPrimary,
                                modifier = Modifier.size(25.dp)
                            )
                        }
                    }

                    // Equipped Kizaku Circle & Wardrobe Identity Card
                    val frameColors = if (guild.showAvatarFrames) {
                        when (guild.equippedDecorationId) {
                            "leafy_halo" -> Color(0xFF8EE596) to Color(0xFF1F7A4D)
                            "sky_crescent" -> Color(0xFF38BDF8) to Color(0xFF1D4ED8)
                            "amber_forager" -> Color(0xFFF59E0B) to Color(0xFF92400E)
                            "frost_prism" -> Color(0xFFE0F2FE) to Color(0xFF64748B)
                            "crimson_crest" -> Color(0xFFF43F5E) to Color(0xFF881337)
                            else -> null
                        }
                    } else null
                    val nameplateSpec = if (guild.showNameplates) {
                        when (guild.equippedNameplateId) {
                            "emerald_drift" -> Triple("Emerald Drift", Color(0xFF1E3A2F), Color(0xFF8EE596))
                            "azure_horizon" -> Triple("Azure Horizon", Color(0xFF122B4A), Color(0xFF7DD3FC))
                            "golden_dusk" -> Triple("Golden Dusk", Color(0xFF3B2314), Color(0xFFFBBF24))
                            "obsidian_gold" -> Triple("Obsidian Gold", Color(0xFF18181B), Color(0xFFFDE047))
                            else -> null
                        }
                    } else null
                    val effectColors = if (guild.showProfileEffects) {
                        when (guild.equippedEffectId) {
                            "autumn_drift" -> Color(0xFFFBBF24) to Color(0xFFF97316)
                            "sky_glint" -> Color(0xFF7DD3FC) to Color(0xFFFFFFFF)
                            "emerald_spores" -> Color(0xFF8EE596) to Color(0xFF34D399)
                            "starlight_rain" -> Color(0xFFE2E8F0) to Color(0xFF94A3B8)
                            else -> null
                        }
                    } else null
                    val hasBanner = guild.showCustomBanners && (guild.customBannerUrl.isNotBlank() || guild.equippedBannerId != null)
                    val effectTransition = rememberInfiniteTransition(label = "profile_effect")
                    val effectPhase by effectTransition.animateFloat(
                        initialValue = 0f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
                        label = "profile_effect_phase"
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .then(
                                if (hasBanner || effectColors != null) {
                                    Modifier.border(1.dp, colors.borderSubtle, RoundedCornerShape(22.dp))
                                } else {
                                    Modifier
                                }
                            )
                    ) {
                        if (hasBanner) {
                            Box(modifier = Modifier.matchParentSize()) {
                                when {
                                    guild.customBannerUrl.isNotBlank() -> {
                                        AsyncImage(
                                            model = guild.customBannerUrl,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    guild.equippedBannerId == "sky_observatory" -> {
                                        Image(
                                            painter = painterResource(id = R.drawable.kestrel_sky_backdrop),
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    else -> {
                                        val bannerGradient = when (guild.equippedBannerId) {
                                            "midnight_fjord" -> listOf(Color(0xFF0F172A), Color(0xFF1E3A8A))
                                            "autumn_grove" -> listOf(Color(0xFF451A03), Color(0xFFD97706))
                                            "emerald_canopy" -> listOf(Color(0xFF064E3B), Color(0xFF10B981))
                                            "velvet_dusk" -> listOf(Color(0xFF31102F), Color(0xFFEC4899))
                                            else -> listOf(Color(0xFF121620), Color(0xFF1E293B))
                                        }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(Brush.linearGradient(bannerGradient))
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(Color.Black.copy(alpha = 0.62f), Color.Black.copy(alpha = 0.34f))
                                            )
                                        )
                                )
                            }
                        }

                        if (effectColors != null) {
                            Canvas(modifier = Modifier.matchParentSize()) {
                                for (i in 0 until 14) {
                                    val xNorm = ((i * 0.173f) + effectPhase * 0.25f) % 1f
                                    val yNorm = ((i * 0.291f) + effectPhase * (0.4f + (i % 3) * 0.15f)) % 1f
                                    val pulse = 0.4f + 0.5f * sin((effectPhase * 6.28f) + i)
                                    drawCircle(
                                        color = (if (i % 2 == 0) effectColors.first else effectColors.second)
                                            .copy(alpha = (0.22f + 0.42f * pulse).coerceIn(0f, 0.78f)),
                                        radius = 3.2f + (i % 4) * 1.4f,
                                        center = Offset(xNorm * size.width, yNorm * size.height)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = if (hasBanner) 14.dp else 4.dp, vertical = if (hasBanner) 14.dp else 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(66.dp)
                                    .clip(CircleShape)
                                    .then(
                                        if (frameColors != null) {
                                            Modifier.border(
                                                width = 3.dp,
                                                brush = Brush.sweepGradient(listOf(frameColors.first, frameColors.second, frameColors.first)),
                                                shape = CircleShape
                                            )
                                        } else {
                                            Modifier.border(1.5.dp, colors.borderSubtle, CircleShape)
                                        }
                                    )
                                    .padding(if (frameColors != null) 3.dp else 0.dp)
                                    .clip(CircleShape)
                                    .background(Color(activeProfile.avatarColorHex))
                                    .clickable { showEditProfileDialog = true },
                                contentAlignment = Alignment.Center
                            ) {
                                if (!activeProfile.avatarUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = rememberKestrelImageRequest(
                                            activeProfile.avatarUrl,
                                            width = 200,
                                            height = 200
                                        ),
                                        contentDescription = profileName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Text(
                                        text = profileName.firstOrNull()?.uppercase() ?: "G",
                                        color = Color.White,
                                        fontSize = 26.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Spacer(Modifier.width(16.dp))

                            val bannerPrimaryInk = if (hasBanner) Color.White else colors.textPrimary
                            val bannerSecondaryInk = if (hasBanner) Color.White.copy(alpha = 0.85f) else colors.textSecondary

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = profileName.ifBlank { "Guest" },
                                        color = bannerPrimaryInk,
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (guild.showUserBadges) {
                                        KizakuUserBadgesRow(
                                            roleId = guild.userRole,
                                            equippedBadgeIds = guild.equippedBadgeIds,
                                            badgeSize = 21.dp,
                                            spacing = 4.dp
                                        )
                                    }
                                }
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = connectedProviderLabel ?: activeProfile.subtitle.ifBlank { "Local account" },
                                    color = bannerSecondaryInk,
                                    fontSize = 13.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (nameplateSpec != null) {
                                    Spacer(Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Brush.horizontalGradient(listOf(nameplateSpec.second, nameplateSpec.third.copy(alpha = 0.42f))))
                                            .border(1.dp, nameplateSpec.third.copy(alpha = 0.60f), RoundedCornerShape(10.dp))
                                            .padding(horizontal = 9.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.AutoAwesome, null, tint = nameplateSpec.third, modifier = Modifier.size(11.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(nameplateSpec.first, color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                                if (guild.showTrackerBadges && (
                                        guild.linkedAnilistHandle.isNotBlank() ||
                                        guild.linkedMalHandle.isNotBlank() ||
                                        guild.linkedSimklHandle.isNotBlank() ||
                                        guild.linkedTraktHandle.isNotBlank()
                                    )
                                ) {
                                    Spacer(Modifier.height(7.dp))
                                    KizakuLinkedTrackersRow(
                                        anilistHandle = guild.linkedAnilistHandle,
                                        malHandle = guild.linkedMalHandle,
                                        simklHandle = guild.linkedSimklHandle,
                                        traktHandle = guild.linkedTraktHandle
                                    )
                                }
                            }

                            IconButton(onClick = { showEditProfileDialog = true }) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "Edit profile",
                                    tint = if (hasBanner) Color.White else colors.textSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(24.dp))

                    // 5-Item Quick Actions Strip: Downloads | My List | Continue | Collection | Music
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ProfileQuickActionButton(
                            icon = Icons.Outlined.Download,
                            label = "Downloads",
                            onClick = onOpenDownloads,
                            modifier = Modifier.weight(1f)
                        )
                        ProfileQuickActionButton(
                            icon = Icons.Outlined.StarOutline,
                            label = "My List",
                            onClick = {
                                selectedBucket = WatchlistBucket.FAVOURITES
                                libraryOverlay = ProfileLibraryOverlay.MY_LIST
                            },
                            modifier = Modifier.weight(1f)
                        )
                        ProfileQuickActionButton(
                            icon = Icons.Outlined.PlayCircleOutline,
                            label = "Continue",
                            onClick = { libraryOverlay = ProfileLibraryOverlay.CONTINUE },
                            modifier = Modifier.weight(1f)
                        )
                        ProfileQuickActionButton(
                            icon = Icons.Outlined.CollectionsBookmark,
                            label = "Collection",
                            onClick = { libraryOverlay = ProfileLibraryOverlay.COLLECTION },
                            modifier = Modifier.weight(1f)
                        )
                        ProfileQuickActionButton(
                            icon = Icons.Rounded.MusicNote,
                            label = "Music",
                            onClick = onOpenMusic,
                            modifier = Modifier.weight(1f)
                        )
                        ProfileQuickActionButton(
                            icon = Icons.Outlined.LiveTv,
                            label = "IPTV",
                            onClick = onOpenIptv,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    // Kizaku Community Quick Actions: Recommend (+), Stats & Badge Shop, Community
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1.24f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(accent.copy(alpha = 0.16f))
                                .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                .clickable { showRecommendDialog = true }
                                .padding(horizontal = 6.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Recommend", tint = accent, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Recommend",
                                color = KestrelTheme.colors.textPrimary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Row(
                            modifier = Modifier
                                .weight(0.84f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.surfaceLow)
                                .border(1.dp, colors.borderSubtle, RoundedCornerShape(14.dp))
                                .clickable { showStatsDialog = true }
                                .padding(horizontal = 6.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Rounded.BarChart, contentDescription = "Stats", tint = accent, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Stats",
                                color = KestrelTheme.colors.textPrimary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Row(
                            modifier = Modifier
                                .weight(1.04f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.surfaceLow)
                                .border(1.dp, colors.borderSubtle, RoundedCornerShape(14.dp))
                                .clickable(onClick = onOpenCommunity)
                                .padding(horizontal = 6.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Rounded.Groups, contentDescription = "Community", tint = accent, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Community",
                                color = KestrelTheme.colors.textPrimary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    // Single Dark Rounded Menu Card
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(colors.surfaceLow)
                            .border(1.dp, colors.borderSubtle, RoundedCornerShape(22.dp))
                    ) {
                        ProfileMenuCardRow(
                            icon = Icons.Outlined.Settings,
                            title = "Settings",
                            onClick = onOpenSettings
                        )
                        ProfileMenuCardRow(
                            icon = Icons.Outlined.HelpOutline,
                            title = "Help center",
                            onClick = { showHelpDialog = true }
                        )
                        ProfileMenuCardRow(
                            icon = Icons.AutoMirrored.Rounded.Send,
                            title = "Telegram",
                            onClick = { openBrowser("https://t.me/KiazkuOfficials") }
                        )
                        ProfileMenuCardRow(
                            icon = Icons.Outlined.BugReport,
                            title = "Report a bug",
                            onClick = { openBrowser("https://t.me/KiazkuOfficials") }
                        )
                        ProfileMenuCardRow(
                            icon = Icons.Rounded.Sync,
                            title = "Update",
                            subtitle = "v$appVersionName",
                            onClick = onOpenUpdates
                        )
                    }

                    Spacer(Modifier.height(22.dp))

                    Text(
                        text = "Kestrel · v$appVersionName · Aura Glass",
                        color = colors.textMuted,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(114.dp))
                }
            }
        }
    }

    if (showEditProfileDialog) {
        var draftName by remember(activeProfile.id) { mutableStateOf(activeProfile.name) }
        var draftColor by remember(activeProfile.id) { mutableLongStateOf(activeProfile.avatarColorHex) }
        var draftAvatarUrl by remember(activeProfile.id) { mutableStateOf(activeProfile.avatarUrl.orEmpty()) }

        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            containerColor = colors.surfaceLow,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = { Text("Edit Profile", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = draftName,
                        onValueChange = { draftName = it },
                        label = { Text("Display Name") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary,
                            focusedBorderColor = accent,
                            unfocusedBorderColor = colors.borderSubtle
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = draftAvatarUrl,
                        onValueChange = { draftAvatarUrl = it },
                        label = { Text("Avatar Image URL (optional)") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary,
                            focusedBorderColor = accent,
                            unfocusedBorderColor = colors.borderSubtle
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        ProfileAvatarColorOptions.forEach { hex ->
                            val selected = draftColor == hex
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .then(
                                        if (selected) Modifier.border(2.5.dp, colors.textPrimary, CircleShape)
                                        else Modifier
                                    )
                                    .clickable { draftColor = hex }
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surfaceHigh)
                            .clickable {
                                showEditProfileDialog = false
                                onOpenIntegrationsConnect()
                            }
                            .padding(horizontal = 14.dp, vertical = 11.dp)
                    ) {
                        Text(
                            text = if (connectedProviderLabel != null) {
                                "Manage Trackers ($connectedProviderLabel)"
                            } else {
                                "Connect AniList / Simkl / Trakt Account"
                            },
                            color = accent,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onUpdateProfile(
                        activeProfile.id,
                        draftName,
                        draftColor,
                        draftAvatarUrl.trim().ifBlank { null }
                    )
                    showEditProfileDialog = false
                }) {
                    Text("Save", color = accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfileDialog = false }) {
                    Text("Cancel", color = colors.textSecondary)
                }
            }
        )
    }

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            containerColor = colors.surfaceLow,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = { Text("Help Center", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "• Extensions & Sources: Open Settings -> Extensions & Sources to install CloudStream plugins, Stremio add-ons, or Manga & Novel repos.",
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp
                    )
                    Text(
                        "• Notifications: Tap the bell on Home or Notify on any title to enable release alerts when new episodes arrive.",
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp
                    )
                    Text(
                        "• Aura Music: Open Music from your Profile quick strip for Listen Now, New Releases, Library, and Search.",
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showHelpDialog = false
                    openBrowser("https://github.com/1mjoker/Kestrel#readme")
                }) {
                    Text("Open Docs", color = accent)
                }
            },
            dismissButton = {
                TextButton(onClick = { showHelpDialog = false }) {
                    Text("Close", color = colors.textSecondary)
                }
            }
        )
    }

    if (showRecommendDialog) {
        ProfileRecommendPickDialog(
            catalogRows = catalogRows,
            activeProviderName = activeProviderName,
            authorHandle = profileName.ifBlank { "Guest" },
            accent = accent,
            onAccent = onAccent,
            onDismiss = { showRecommendDialog = false },
            onPublished = {
                showRecommendDialog = false
                Toast.makeText(context, "Published to Home & Kizaku Community (+25 pts)", Toast.LENGTH_SHORT).show()
            }
        )
    }

    if (showStatsDialog) {
        val totalTracked = (libraryHistory + watching + completed + planning + favorites + dropped)
            .distinctBy { it.mediaId }.size + mangaProgress.size
        val postedRecommendations = atelier.circleCommunity.recommendations.count { rec ->
            rec.createdByMe || rec.curatorNotes.any { it.isMine }
        }
        ProfileStatsAndBadgeShopDialog(
            profileName = profileName.ifBlank { "Guest" },
            watchingCount = watching.size,
            completedCount = completed.size,
            planningCount = planning.size,
            favoritesCount = favorites.size,
            totalTracked = totalTracked,
            recommendationsCount = postedRecommendations,
            points = guild.points,
            purchasedBadgeIds = guild.purchasedBadgeIds,
            equippedBadgeIds = guild.equippedBadgeIds,
            libraryHistory = (libraryHistory + watching + completed).distinctBy { it.mediaId },
            mangaProgress = mangaProgress,
            accent = accent,
            onAccent = onAccent,
            onDismiss = { showStatsDialog = false }
        )
    }
}

@Composable
private fun ProfileQuickActionButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = KestrelTheme.colors.textPrimary,
            modifier = Modifier.size(23.dp)
        )
        Text(
            text = label,
            color = KestrelTheme.colors.textPrimary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ProfileMenuCardRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    subtitle: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = KestrelTheme.colors.textPrimary,
            modifier = Modifier.size(21.dp)
        )
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = KestrelTheme.colors.textPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Normal
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = KestrelTheme.colors.textSecondary,
                    fontSize = 13.sp
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = KestrelTheme.colors.textMuted,
            modifier = Modifier.size(20.dp)
        )
    }

}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfileRecommendPickDialog(
    catalogRows: List<CatalogRow>,
    activeProviderName: String?,
    authorHandle: String,
    accent: Color,
    onAccent: Color,
    onDismiss: () -> Unit,
    onPublished: () -> Unit
) {
    val providerItems = remember(catalogRows) {
        catalogRows.flatMap { it.items }
            .filter { it.title.isNotBlank() }
            .distinctBy { it.id }
            .take(36)
    }
    var searchFilter by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(CircleMediaCategory.ANIME) }
    var reason by remember { mutableStateOf("") }
    var customTagInput by remember { mutableStateOf("") }
    var selectedTags by remember { mutableStateOf<List<String>>(emptyList()) }
    var posterUrl by remember { mutableStateOf("") }
    var mediaUrl by remember { mutableStateOf("") }
    var providerId by remember { mutableStateOf("") }
    var providerName by remember { mutableStateOf(activeProviderName ?: "Community") }
    var rating by remember { mutableStateOf(8.6) }
    var year by remember { mutableIntStateOf(2025) }
    var isMature by remember { mutableStateOf(false) }

    val filteredItems = remember(providerItems, searchFilter) {
        if (searchFilter.isBlank()) providerItems
        else providerItems.filter { it.title.contains(searchFilter.trim(), ignoreCase = true) }
    }
    val presetTags = remember {
        listOf("Must Watch", "Hidden Gem", "Peak Animation", "Story Driven", "Action", "Romance", "Sci-Fi", "Mystery")
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .clip(RoundedCornerShape(26.dp))
                .background(KestrelTheme.colors.surfaceLow)
                .border(1.dp, KestrelTheme.colors.borderSubtle, RoundedCornerShape(26.dp))
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Recommend to Community", color = KestrelTheme.colors.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(
                text = "Posting as $authorHandle · Shown on Home & Community (+25 pts)",
                color = accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )

            if (providerItems.isNotEmpty()) {
                OutlinedTextField(
                    value = searchFilter,
                    onValueChange = { searchFilter = it },
                    leadingIcon = { Icon(Icons.Rounded.Search, null, tint = accent, modifier = Modifier.size(18.dp)) },
                    label = {
                        Text(
                            text = if (!activeProviderName.isNullOrBlank()) "Search $activeProviderName catalog" else "Search provider catalog",
                            fontSize = 12.sp
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = KestrelTheme.colors.borderSubtle,
                        focusedTextColor = KestrelTheme.colors.textPrimary,
                        unfocusedTextColor = KestrelTheme.colors.textPrimary
                    )
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filteredItems, key = { it.id }) { item ->
                        val picked = title == item.title && posterUrl == item.posterUrl.orEmpty()
                        Column(
                            modifier = Modifier
                                .width(86.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (picked) accent.copy(alpha = 0.22f) else KestrelTheme.colors.surfaceHigh)
                                .border(
                                    1.dp,
                                    if (picked) accent else Color.Transparent,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    title = item.title
                                    posterUrl = item.posterUrl.orEmpty()
                                    mediaUrl = item.url
                                    providerId = item.providerId
                                    providerName = item.providerName
                                    rating = item.rating ?: 8.5
                                    year = item.year ?: 2025
                                    category = when (item.type.name) {
                                        "ANIME", "OVA" -> CircleMediaCategory.ANIME
                                        "MOVIE" -> CircleMediaCategory.MOVIES
                                        "TV_SERIES" -> CircleMediaCategory.SHOWS
                                        else -> CircleMediaCategory.ANIME
                                    }
                                }
                                .padding(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(0.72f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(KestrelTheme.colors.surfaceHigh)
                            ) {
                                if (!item.posterUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = item.posterUrl,
                                        contentDescription = item.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = item.title,
                                color = KestrelTheme.colors.textPrimary,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title Name", fontSize = 12.sp) },
                placeholder = { Text("Pick from provider above or type title...", fontSize = 12.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accent,
                    unfocusedBorderColor = KestrelTheme.colors.borderSubtle,
                    focusedTextColor = KestrelTheme.colors.textPrimary,
                    unfocusedTextColor = KestrelTheme.colors.textPrimary
                )
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CircleMediaCategory.entries.forEach { cat ->
                    val selected = cat == category
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) accent else KestrelTheme.colors.surfaceHigh)
                            .clickable { category = cat }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = cat.displayLabel,
                            color = if (selected) onAccent else KestrelTheme.colors.textSecondary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Text("Tags (up to 5)", color = KestrelTheme.colors.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                presetTags.forEach { tag ->
                    val active = tag in selectedTags
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) accent.copy(alpha = 0.24f) else KestrelTheme.colors.surfaceHigh)
                            .border(1.dp, if (active) accent else KestrelTheme.colors.borderSubtle, RoundedCornerShape(10.dp))
                            .clickable {
                                selectedTags = if (active) selectedTags - tag else (selectedTags + tag).take(5)
                            }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "#$tag",
                            color = if (active) accent else KestrelTheme.colors.textSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = customTagInput,
                    onValueChange = { customTagInput = it },
                    label = { Text("Add custom tag", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = KestrelTheme.colors.borderSubtle,
                        focusedTextColor = KestrelTheme.colors.textPrimary,
                        unfocusedTextColor = KestrelTheme.colors.textPrimary
                    )
                )
                Button(
                    onClick = {
                        val cleaned = customTagInput.trim().removePrefix("#")
                        if (cleaned.isNotBlank() && cleaned !in selectedTags && selectedTags.size < 5) {
                            selectedTags = selectedTags + cleaned
                            customTagInput = ""
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent)
                ) {
                    Text("Add", fontWeight = FontWeight.Bold)
                }
            }

            OutlinedTextField(
                value = reason,
                onValueChange = { reason = it },
                label = { Text("Why recommend this title?", fontSize = 12.sp) },
                placeholder = { Text("Write a spoiler-free review for users...", fontSize = 12.sp) },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accent,
                    unfocusedBorderColor = KestrelTheme.colors.borderSubtle,
                    focusedTextColor = KestrelTheme.colors.textPrimary,
                    unfocusedTextColor = KestrelTheme.colors.textPrimary
                )
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(KestrelTheme.colors.surfaceHigh)
                    .clickable { isMature = !isMature }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Tag as Mature / 18+ content", color = KestrelTheme.colors.textPrimary, fontSize = 13.sp)
                Text(
                    text = if (isMature) "Mature" else "Standard",
                    color = if (isMature) Color(0xFFFB7185) else accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Cancel", color = KestrelTheme.colors.textPrimary)
                }
                val dialogContext = LocalContext.current
                val dialogScope = rememberCoroutineScope()
                Button(
                    onClick = {
                        KestrelAtelierStore.submitCircleRecommendation(
                            title = title,
                            category = category,
                            reason = reason,
                            authorHandle = authorHandle,
                            posterUrl = posterUrl,
                            mediaUrl = mediaUrl,
                            providerId = providerId,
                            providerName = providerName,
                            rating = rating,
                            year = year,
                            isMature = isMature,
                            tags = selectedTags
                        )
                        val created = KestrelAtelierStore.state.value.circleCommunity.recommendations
                            .firstOrNull { it.title.equals(title.trim(), ignoreCase = true) }
                        if (created != null) {
                            dialogScope.launch {
                                KizakuLiveRecommendationsStore.publishLiveRecommendation(dialogContext, created)
                            }
                        }
                        onPublished()
                    },
                    enabled = title.isNotBlank() && reason.isNotBlank(),
                    modifier = Modifier
                        .weight(1.3f)
                        .height(44.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent)
                ) {
                    Text("Upload Pick", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

private data class KizakuFavoriteStat(
    val title: String,
    val coverUrl: String?,
    val metricLabel: String,
    val badgeLabel: String
)

private data class KizakuRankTier(
    val level: Int,
    val title: String,
    val prevThreshold: Int,
    val nextThreshold: Int,
    val nextLabel: String
)

private data class KizakuUsageStats(
    val timeSpentLabel: String,
    val itemsConsumed: Int,
    val daysActive: Int,
    val rankLevel: Int,
    val rankTitle: String,
    val rankProgress: Float,
    val xpTotal: Int,
    val nextRankText: String,
    val avgEpisodesPerDay: Float,
    val avgChaptersPerDay: Float,
    val currentStreakDays: Int,
    val longestStreakDays: Int,
    val favoriteTitle: KizakuFavoriteStat?,
    val heatmapLevels: List<Int>
)

private fun epochMsToDayNumber(epochMs: Long): Long {
    val cal = Calendar.getInstance()
    cal.timeInMillis = epochMs
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return TimeUnit.MILLISECONDS.toDays(cal.timeInMillis)
}

private fun formatDurationCompact(totalMs: Long): String {
    val totalMinutes = (totalMs / 60_000L).coerceAtLeast(0L)
    if (totalMinutes < 60L) return "${totalMinutes}m"
    val hours = totalMinutes / 60L
    val mins = totalMinutes % 60L
    return if (hours >= 24L || mins == 0L) "${hours}h" else "${hours}h ${mins}m"
}

private fun computeRealUsageStats(
    libraryHistory: List<LibraryEntry>,
    mangaProgress: List<MangaProgressInfo>,
    points: Int
): KizakuUsageStats {
    val mediaWatchMsMap = LinkedHashMap<String, Long>()
    libraryHistory.forEach { entry ->
        val effectiveMs = when {
            entry.lastPositionMs > 0L -> entry.lastPositionMs
            entry.durationMs > 0L -> entry.durationMs
            else -> 0L
        }
        mediaWatchMsMap[entry.mediaId] = effectiveMs
    }
    val videoWatchMs = mediaWatchMsMap.values.sum()
    val watchedVideoTitles = libraryHistory.count { it.lastPositionMs > 0L || it.durationMs > 0L }
    val watchedEpisodesEst = libraryHistory.sumOf { entry ->
        val parsedEp = entry.lastEpisodeLabel?.let { label ->
            Regex("""(\d+)""").find(label)?.groupValues?.getOrNull(1)?.toIntOrNull()
        }
        when {
            parsedEp != null && parsedEp > 0 -> parsedEp
            entry.lastPositionMs > 0L -> 1
            else -> 0
        }
    }

    val readChaptersTotal = mangaProgress.sumOf { progress ->
        val explicitCount = progress.readChapterIds.size
        if (explicitCount > 0) explicitCount else if (!progress.lastChapterId.isNullOrBlank()) 1 else 0
    }
    val readingMs = readChaptersTotal * 6L * 60_000L
    val totalMs = videoWatchMs + readingMs
    val totalHours = (totalMs / 3_600_000L).toInt()

    val dayCounts = HashMap<Long, Int>()
    libraryHistory.forEach { entry ->
        if (entry.updatedAtEpochMs > 0L) {
            val day = epochMsToDayNumber(entry.updatedAtEpochMs)
            dayCounts[day] = (dayCounts[day] ?: 0) + 1
        }
    }
    mangaProgress.forEach { progress ->
        if (progress.updatedAtEpochMs > 0L) {
            val day = epochMsToDayNumber(progress.updatedAtEpochMs)
            val weight = progress.readChapterIds.size.coerceIn(1, 3)
            dayCounts[day] = (dayCounts[day] ?: 0) + weight
        }
    }

    val daysActive = dayCounts.size
    val todayDay = epochMsToDayNumber(System.currentTimeMillis())
    val sortedDays = dayCounts.keys.sorted()

    var longestStreak = 0
    var run = 0
    var prevDay: Long? = null
    for (day in sortedDays) {
        if (prevDay != null && day == prevDay + 1L) {
            run++
        } else {
            run = 1
        }
        if (run > longestStreak) longestStreak = run
        prevDay = day
    }

    var currentStreak = 0
    var cursor = if (dayCounts.containsKey(todayDay)) todayDay else todayDay - 1L
    while (dayCounts.containsKey(cursor)) {
        currentStreak++
        cursor--
    }

    val itemsConsumed = watchedVideoTitles + readChaptersTotal
    val activeDivisor = daysActive.coerceAtLeast(1).toFloat()
    val avgEpisodes = watchedEpisodesEst.toFloat() / activeDivisor
    val avgChapters = readChaptersTotal.toFloat() / activeDivisor

    val xpTotal = (totalHours * 120) + (readChaptersTotal * 25) + (watchedVideoTitles * 60) + (daysActive * 40) + (points * 2)
    val tier = when {
        xpTotal < 300 -> KizakuRankTier(1, "Casual Viewer", 0, 300, "Night Binger")
        xpTotal < 900 -> KizakuRankTier(2, "Night Binger", 300, 900, "Seasoned Otaku")
        xpTotal < 2200 -> KizakuRankTier(3, "Seasoned Otaku", 900, 2200, "Archive Keeper")
        xpTotal < 5000 -> KizakuRankTier(4, "Archive Keeper", 2200, 5000, "Mythic Curator")
        else -> KizakuRankTier(5, "Mythic Curator", 5000, 5000, "Max")
    }
    val span = (tier.nextThreshold - tier.prevThreshold).coerceAtLeast(1)
    val rankProgress = if (tier.level >= 5) 1f else ((xpTotal - tier.prevThreshold).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    val nextRankText = if (tier.level >= 5) {
        "Max rank reached"
    } else {
        "${(tier.nextThreshold - xpTotal).coerceAtLeast(0)} XP to ${tier.nextLabel}"
    }

    val topVideo = libraryHistory
        .filter { it.lastPositionMs > 0L || it.durationMs > 0L }
        .maxByOrNull { it.lastPositionMs.coerceAtLeast(it.durationMs) }
    val topManga = mangaProgress.maxByOrNull { it.readChapterIds.size }
    val favoriteTitle = when {
        topVideo != null && (topVideo.lastPositionMs >= 60_000L || topManga == null) -> {
            val ms = topVideo.lastPositionMs.coerceAtLeast(topVideo.durationMs)
            val badge = when (topVideo.type) {
                MediaType.ANIME, MediaType.OVA -> "Anime"
                MediaType.MOVIE -> "Movie"
                MediaType.TV_SERIES -> "TV Show"
                else -> "Stream"
            }
            KizakuFavoriteStat(
                title = topVideo.title,
                coverUrl = topVideo.posterUrl,
                metricLabel = "${formatDurationCompact(ms)} watched",
                badgeLabel = badge
            )
        }
        topManga != null -> {
            val chapters = topManga.readChapterIds.size.coerceAtLeast(if (!topManga.lastChapterId.isNullOrBlank()) 1 else 0)
            KizakuFavoriteStat(
                title = topManga.title,
                coverUrl = topManga.coverUrl,
                metricLabel = "$chapters chapter${if (chapters == 1) "" else "s"} read",
                badgeLabel = "Manga"
            )
        }
        else -> null
    }

    // Build 13 columns x 7 rows (91 days)
    val heatmapLevels = (90 downTo 0).map { daysAgo ->
        val count = dayCounts[todayDay - daysAgo] ?: 0
        when {
            count <= 0 -> 0
            count == 1 -> 1
            count == 2 -> 2
            count <= 4 -> 3
            else -> 4
        }
    }

    return KizakuUsageStats(
        timeSpentLabel = formatDurationCompact(totalMs),
        itemsConsumed = itemsConsumed,
        daysActive = daysActive,
        rankLevel = tier.level,
        rankTitle = tier.title,
        rankProgress = rankProgress,
        xpTotal = xpTotal,
        nextRankText = nextRankText,
        avgEpisodesPerDay = avgEpisodes,
        avgChaptersPerDay = avgChapters,
        currentStreakDays = currentStreak,
        longestStreakDays = longestStreak,
        favoriteTitle = favoriteTitle,
        heatmapLevels = heatmapLevels
    )
}

@Composable
private fun ProfileStatsAndBadgeShopDialog(
    profileName: String,
    watchingCount: Int,
    completedCount: Int,
    planningCount: Int,
    favoritesCount: Int,
    totalTracked: Int,
    recommendationsCount: Int,
    points: Int,
    purchasedBadgeIds: Set<String>,
    equippedBadgeIds: List<String>,
    libraryHistory: List<LibraryEntry>,
    mangaProgress: List<MangaProgressInfo>,
    accent: Color,
    onAccent: Color,
    onDismiss: () -> Unit
) {
    var inspectedBadge by remember { mutableStateOf<KizakuUserBadge?>(null) }
    val stats = remember(libraryHistory, mangaProgress, points) {
        computeRealUsageStats(libraryHistory, mangaProgress, points)
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .clip(RoundedCornerShape(26.dp))
                .background(KestrelTheme.colors.surfaceLow)
                .border(1.dp, KestrelTheme.colors.borderSubtle, RoundedCornerShape(26.dp))
                .padding(18.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("$profileName Stats & Badges", color = KestrelTheme.colors.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("Real watch time, reading streaks & XP rank", color = KestrelTheme.colors.textSecondary, fontSize = 11.5.sp)
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(accent.copy(alpha = 0.18f))
                        .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.EmojiEvents, null, tint = accent, modifier = Modifier.size(14.dp))
                    Text("$points pts", color = accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Primary Real Activity KPIs
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ProfileStatBox("TIME SPENT", stats.timeSpentLabel, accent, Modifier.weight(1f))
                ProfileStatBox("CONSUMED", stats.itemsConsumed.toString(), Color(0xFF34D399), Modifier.weight(1f))
                ProfileStatBox("DAYS ACTIVE", stats.daysActive.toString(), Color(0xFF60A5FA), Modifier.weight(1f))
            }

            // Otaku Rank Card with progress ring & XP bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(KestrelTheme.colors.surfaceHigh)
                    .border(1.dp, KestrelTheme.colors.borderSubtle, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val trackColor = KestrelTheme.colors.borderSubtle
                Box(
                    modifier = Modifier.size(52.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokePx = 4.5.dp.toPx()
                        drawArc(
                            color = trackColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round),
                            size = Size(size.width, size.height)
                        )
                        drawArc(
                            color = accent,
                            startAngle = -90f,
                            sweepAngle = 360f * stats.rankProgress,
                            useCenter = false,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round),
                            size = Size(size.width, size.height)
                        )
                    }
                    Text(
                        text = "${(stats.rankProgress * 100f).roundToInt()}%",
                        color = KestrelTheme.colors.textPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Lv. ${stats.rankLevel} — ${stats.rankTitle}",
                            color = KestrelTheme.colors.textPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "${stats.xpTotal} XP",
                            color = accent,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(KestrelTheme.colors.borderSubtle)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(stats.rankProgress.coerceAtLeast(0.03f))
                                .height(5.dp)
                                .clip(CircleShape)
                                .background(accent)
                        )
                    }
                    Text(
                        text = stats.nextRankText,
                        color = KestrelTheme.colors.textSecondary,
                        fontSize = 11.sp
                    )
                }
            }

            // Daily Averages Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(KestrelTheme.colors.surfaceHigh)
                    .border(1.dp, KestrelTheme.colors.borderSubtle, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Daily averages", color = KestrelTheme.colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("AVG EPISODES", color = KestrelTheme.colors.textMuted, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold)
                        Text(String.format(Locale.US, "%.1f /day", stats.avgEpisodesPerDay), color = KestrelTheme.colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("AVG CHAPTERS", color = KestrelTheme.colors.textMuted, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold)
                        Text(String.format(Locale.US, "%.1f /day", stats.avgChaptersPerDay), color = KestrelTheme.colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("STREAK", color = KestrelTheme.colors.textMuted, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold)
                        Text("${stats.currentStreakDays}d / ${stats.longestStreakDays}d", color = KestrelTheme.colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Favorite Title Card
            stats.favoriteTitle?.let { fav ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(KestrelTheme.colors.surfaceHigh)
                        .border(1.dp, KestrelTheme.colors.borderSubtle, RoundedCornerShape(16.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(48.dp)
                            .height(66.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(KestrelTheme.colors.surface)
                    ) {
                        if (!fav.coverUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = fav.coverUrl,
                                contentDescription = fav.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("FAVORITE TITLE", color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = fav.title,
                            color = KestrelTheme.colors.textPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(fav.metricLabel, color = KestrelTheme.colors.textSecondary, fontSize = 11.5.sp)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(accent.copy(alpha = 0.16f))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(fav.badgeLabel, color = accent, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            // 13 x 7 Activity Heatmap (Last 91 Days)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(KestrelTheme.colors.surfaceHigh)
                    .border(1.dp, KestrelTheme.colors.borderSubtle, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Activity Heatmap", color = KestrelTheme.colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text("Last 91 days", color = KestrelTheme.colors.textMuted, fontSize = 10.5.sp)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (col in 0 until 13) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            for (row in 0 until 7) {
                                val cellIndex = col * 7 + row
                                val level = stats.heatmapLevels.getOrElse(cellIndex) { 0 }
                                val cellColor = when (level) {
                                    0 -> KestrelTheme.colors.surface
                                    1 -> accent.copy(alpha = 0.28f)
                                    2 -> accent.copy(alpha = 0.52f)
                                    3 -> accent.copy(alpha = 0.76f)
                                    else -> accent
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(cellColor)
                                        .border(
                                            width = 0.5.dp,
                                            color = if (level == 0) KestrelTheme.colors.borderSubtle else Color.Transparent,
                                            shape = RoundedCornerShape(3.dp)
                                        )
                                )
                            }
                        }
                    }
                }
                Text(
                    text = "Time is counted while a video plays or a chapter is open.",
                    color = KestrelTheme.colors.textMuted,
                    fontSize = 10.sp
                )
            }

            // Library Counts Row
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ProfileStatBox("Watching", watchingCount.toString(), accent, Modifier.weight(1f))
                ProfileStatBox("Completed", completedCount.toString(), Color(0xFF34D399), Modifier.weight(1f))
                ProfileStatBox("Planning", planningCount.toString(), Color(0xFF60A5FA), Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ProfileStatBox("Favorites", favoritesCount.toString(), Color(0xFFF472B6), Modifier.weight(1f))
                ProfileStatBox("Total Tracked", totalTracked.toString(), Color(0xFFFACC15), Modifier.weight(1f))
                ProfileStatBox("Picks Shared", recommendationsCount.toString(), accent, Modifier.weight(1f))
            }

            Text(
                text = "Badge Shop · 30 Watching Points Each (${equippedBadgeIds.size}/3 Equipped)",
                color = KestrelTheme.colors.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 4.dp)
            )

            KizakuBadgeCatalog.shopBadges.forEach { badge ->
                val owned = badge.id in purchasedBadgeIds
                val equipped = badge.id in equippedBadgeIds
                val canAfford = points >= badge.costPoints
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            when {
                                equipped -> badge.tint.copy(alpha = 0.16f)
                                owned -> KestrelTheme.colors.surfaceHigh
                                else -> KestrelTheme.colors.surface
                            }
                        )
                        .border(
                            1.dp,
                            if (equipped) badge.tint.copy(alpha = 0.72f) else KestrelTheme.colors.borderSubtle,
                            RoundedCornerShape(14.dp)
                        )
                        .clickable {
                            if (owned) {
                                KestrelAtelierStore.toggleEquippedBadge(badge.id)
                            } else if (canAfford) {
                                KestrelAtelierStore.purchaseBadge(badge.id, badge.costPoints)
                            } else {
                                inspectedBadge = badge
                            }
                        }
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    KizakuSigilMedallion(
                        badge = badge,
                        size = 36.dp,
                        onClick = { inspectedBadge = badge }
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(badge.title, color = KestrelTheme.colors.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = badge.tierLabel + " · " + if (owned) (if (equipped) "Equipped" else "Owned · Tap to equip") else "${badge.costPoints} pts",
                            color = if (owned) badge.tint else KestrelTheme.colors.textMuted,
                            fontSize = 11.sp
                        )
                    }
                    if (owned) {
                        if (equipped) {
                            Icon(Icons.Rounded.CheckCircle, "Equipped", tint = badge.tint, modifier = Modifier.size(19.dp))
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (canAfford) accent else KestrelTheme.colors.surface)
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = if (canAfford) "Buy ${badge.costPoints}p" else "30 pts",
                                color = if (canAfford) onAccent else KestrelTheme.colors.textMuted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent)
            ) {
                Text("Done", fontWeight = FontWeight.Bold)
            }
        }
    }

    inspectedBadge?.let { active ->
        KizakuBadgeDetailDialog(badge = active, onDismiss = { inspectedBadge = null })
    }
}

@Composable
private fun ProfileStatBox(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(KestrelTheme.colors.surfaceHigh)
            .border(1.dp, KestrelTheme.colors.borderSubtle, RoundedCornerShape(14.dp))
            .padding(vertical = 10.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, color = accent, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(2.dp))
        Text(label, color = KestrelTheme.colors.textSecondary, fontSize = 10.5.sp, maxLines = 1)
    }
}
