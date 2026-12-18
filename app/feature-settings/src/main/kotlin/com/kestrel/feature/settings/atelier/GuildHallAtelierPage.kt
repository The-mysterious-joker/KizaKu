// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.settings.atelier

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FilterFrames
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Panorama
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Reply
import androidx.compose.material.icons.rounded.Report
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.kestrel.core.R
import com.kestrel.core.designsystem.AnisuFrostedTopBar
import com.kestrel.core.designsystem.KizakuBadgeCatalog
import com.kestrel.core.designsystem.KizakuBadgeDetailDialog
import com.kestrel.core.designsystem.KizakuLinkedTrackersRow
import com.kestrel.core.designsystem.KizakuSigilMedallion
import com.kestrel.core.designsystem.KizakuUserBadge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.kestrel.core.designsystem.KizakuLiveRecommendationsStore
import com.kestrel.core.designsystem.KizakuUserBadgesRow
import kotlinx.coroutines.launch
import com.kestrel.core.designsystem.WithoutPlatformOverscroll
import com.kestrel.core.designsystem.computeOnAccent
import com.kestrel.core.designsystem.rememberAtelierAccentColor
import com.kestrel.core.preferences.CircleMediaCategory
import com.kestrel.core.preferences.CircleRecommendationRecord
import com.kestrel.core.preferences.KestrelAtelierStore
import com.kestrel.domain.model.AnisuUiRedesignSettings
import com.kestrel.domain.model.CatalogRow
import com.kestrel.domain.model.MediaSummary
import java.util.Locale
import kotlin.math.sin
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingBag

private enum class GuildHallSection(val label: String) {
    WARDROBE("Wardrobe & Badges"),
    PICKS("Recommendations"),
    STANDINGS("Standings"),
    OPTIONS("Circle Options")
}

private enum class CosmeticSlot(val label: String) {
    BADGES("Badges"),
    FRAMES("Frames"),
    NAMEPLATES("Nameplates"),
    BANNERS("Banners"),
    EFFECTS("Effects")
}

private data class CosmeticItem(
    val id: String,
    val title: String,
    val collection: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val useSkyDrawable: Boolean = false
)

private data class GuildMemberEntry(
    val id: String,
    val handle: String,
    val title: String,
    val roleId: String?,
    val badgeIds: List<String>,
    val anilistHandle: String = "",
    val malHandle: String = "",
    val simklHandle: String = "",
    val traktHandle: String = "",
    val points: Int,
    val animeCount: Int,
    val episodesWatched: Int,
    val minutesWatched: Int,
    val meanAnimeScore: Float,
    val mangaCount: Int,
    val chaptersRead: Int,
    val volumesRead: Int,
    val meanMangaScore: Float,
    val accentHex: Color,
    val recentActivity: List<String>
)

private val AvatarFramesCatalog = listOf(
    CosmeticItem("leafy_halo", "Emerald Canopy", "Kestrel Exclusives", Color(0xFF8EE596), Color(0xFF1F7A4D)),
    CosmeticItem("sky_crescent", "Crescent Horizon", "Sky & Sea", Color(0xFF38BDF8), Color(0xFF1D4ED8)),
    CosmeticItem("amber_forager", "Amber Lantern", "Autumn Lore", Color(0xFFF59E0B), Color(0xFF92400E)),
    CosmeticItem("frost_prism", "Crystal Prism", "Sky & Sea", Color(0xFFE0F2FE), Color(0xFF64748B)),
    CosmeticItem("crimson_crest", "Scarlet Crest", "Kestrel Exclusives", Color(0xFFF43F5E), Color(0xFF881337))
)

private val NameplatesCatalog = listOf(
    CosmeticItem("emerald_drift", "Emerald Drift", "Kestrel Exclusives", Color(0xFF1E3A2F), Color(0xFF8EE596)),
    CosmeticItem("azure_horizon", "Azure Horizon", "Sky & Sea", Color(0xFF122B4A), Color(0xFF7DD3FC)),
    CosmeticItem("golden_dusk", "Golden Dusk", "Autumn Lore", Color(0xFF3B2314), Color(0xFFFBBF24)),
    CosmeticItem("obsidian_gold", "Obsidian Gold", "Kestrel Exclusives", Color(0xFF18181B), Color(0xFFFDE047))
)

private val BannersCatalog = listOf(
    CosmeticItem("sky_observatory", "Sky Observatory", "Sky & Sea", Color(0xFF0284C7), Color(0xFF0C4A6E), useSkyDrawable = true),
    CosmeticItem("midnight_fjord", "Midnight Fjord", "Sky & Sea", Color(0xFF0F172A), Color(0xFF1E3A8A)),
    CosmeticItem("autumn_grove", "Autumn Grove", "Autumn Lore", Color(0xFF451A03), Color(0xFFD97706)),
    CosmeticItem("emerald_canopy", "Emerald Mist", "Kestrel Exclusives", Color(0xFF064E3B), Color(0xFF10B981)),
    CosmeticItem("velvet_dusk", "Velvet Dusk", "Autumn Lore", Color(0xFF31102F), Color(0xFFEC4899))
)

private val EffectsCatalog = listOf(
    CosmeticItem("autumn_drift", "Drifting Embers", "Autumn Lore", Color(0xFFFBBF24), Color(0xFFF97316)),
    CosmeticItem("sky_glint", "Skyline Glint", "Sky & Sea", Color(0xFF7DD3FC), Color(0xFFFFFFFF)),
    CosmeticItem("emerald_spores", "Forest Spores", "Kestrel Exclusives", Color(0xFF8EE596), Color(0xFF34D399)),
    CosmeticItem("starlight_rain", "Starlight Mist", "Sky & Sea", Color(0xFFE2E8F0), Color(0xFF94A3B8))
)

@Composable
fun GuildHallAtelierPage(
    settings: AnisuUiRedesignSettings,
    catalogRows: List<CatalogRow> = emptyList(),
    profileDisplayName: String = "Kestrel Pilot",
    profileAvatarUrl: String? = null,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val liveRecState by KizakuLiveRecommendationsStore.state.collectAsStateWithLifecycle()
    val atelier by KestrelAtelierStore.state.collectAsStateWithLifecycle()
    val guild = atelier.guildProfile

    LaunchedEffect(Unit) {
        KizakuLiveRecommendationsStore.refreshFromRemote(context, force = false)
    }
    val community = atelier.circleCommunity
    val accent = rememberAtelierAccentColor(settings)
    val onAccent = computeOnAccent(accent)

    var activeSection by remember { mutableStateOf(GuildHallSection.WARDROBE) }
    var activeSlot by remember { mutableStateOf(CosmeticSlot.BADGES) }
    var bannerCategory by remember { mutableStateOf("All") }
    var customBannerInput by remember(guild.customBannerUrl) { mutableStateOf(guild.customBannerUrl) }
    var customUrlError by remember { mutableStateOf<String?>(null) }

    var draftFrameId by remember(guild.equippedDecorationId) { mutableStateOf(guild.equippedDecorationId) }
    var draftNameplateId by remember(guild.equippedNameplateId) { mutableStateOf(guild.equippedNameplateId) }
    var draftBannerId by remember(guild.equippedBannerId) { mutableStateOf(guild.equippedBannerId) }
    var draftCustomBanner by remember(guild.customBannerUrl) { mutableStateOf(guild.customBannerUrl) }
    var draftEffectId by remember(guild.equippedEffectId) { mutableStateOf(guild.equippedEffectId) }
    var savedFeedback by remember { mutableStateOf(false) }

    var anilistInput by remember(guild.linkedAnilistHandle) { mutableStateOf(guild.linkedAnilistHandle) }
    var malInput by remember(guild.linkedMalHandle) { mutableStateOf(guild.linkedMalHandle) }
    var simklInput by remember(guild.linkedSimklHandle) { mutableStateOf(guild.linkedSimklHandle) }
    var traktInput by remember(guild.linkedTraktHandle) { mutableStateOf(guild.linkedTraktHandle) }
    var trackersSavedFeedback by remember { mutableStateOf(false) }

    var inspectedBadge by remember { mutableStateOf<KizakuUserBadge?>(null) }

    // Community Recommendations state
    var selectedPickCategory by remember { mutableStateOf<CircleMediaCategory?>(null) }
    var showSubmitPickDialog by remember { mutableStateOf(false) }
    var selectedPickForNotes by remember { mutableStateOf<CircleRecommendationRecord?>(null) }

    // Standings & Dialogs
    var refreshEpoch by remember { mutableIntStateOf(0) }
    var selectedMember by remember { mutableStateOf<GuildMemberEntry?>(null) }
    var showFormattingGuide by remember { mutableStateOf(false) }
    var showPrivacyGuide by remember { mutableStateOf(false) }

    val providerQuickPicks = remember(catalogRows) {
        catalogRows.flatMap { it.items }
            .filter { it.title.isNotBlank() }
            .distinctBy { it.id }
            .take(16)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        AnisuFrostedTopBar(
            title = "Kizaku Community",
            subtitle = "Badges, Badge Shop, Recommendations, Standings & Community Options",
            onBack = onBack,
            blurSettings = settings.frostedBlur
        )

        WithoutPlatformOverscroll {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 4-tab Aura Glass Top Navigation Strip
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GuildHallSection.entries.forEach { section ->
                            val selected = section == activeSection
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selected) accent else Color(0xFF171A21).copy(alpha = 0.85f))
                                    .border(
                                        1.dp,
                                        if (selected) accent else Color.White.copy(alpha = 0.12f),
                                        RoundedCornerShape(14.dp)
                                    )
                                    .clickable { activeSection = section }
                                    .padding(horizontal = 15.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = section.label,
                                    color = if (selected) onAccent else Color.White.copy(alpha = 0.80f),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                when (activeSection) {
                    GuildHallSection.WARDROBE -> {
                        // Live Equipped Profile Card Preview with Badges & Linked Trackers
                        item {
                            GuildProfileLivePreviewCard(
                                displayName = profileDisplayName,
                                avatarUrl = profileAvatarUrl,
                                points = guild.points,
                                roleId = if (guild.showUserBadges) guild.userRole else null,
                                equippedBadgeIds = if (guild.showUserBadges) guild.equippedBadgeIds else emptyList(),
                                showTrackerBadges = guild.showTrackerBadges,
                                anilistHandle = anilistInput,
                                malHandle = malInput,
                                simklHandle = simklInput,
                                traktHandle = traktInput,
                                frame = if (guild.showAvatarFrames) AvatarFramesCatalog.find { it.id == draftFrameId } else null,
                                nameplate = if (guild.showNameplates) NameplatesCatalog.find { it.id == draftNameplateId } else null,
                                banner = if (guild.showCustomBanners) BannersCatalog.find { it.id == draftBannerId } else null,
                                customBannerUrl = if (guild.showCustomBanners) draftCustomBanner else "",
                                effect = if (guild.showProfileEffects) EffectsCatalog.find { it.id == draftEffectId } else null,
                                accent = accent
                            )
                        }

                        // 5 Cosmetic Slot Tabs (Badges, Frames, Nameplates, Banners, Effects)
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CosmeticSlot.entries.forEach { slot ->
                                    val selected = slot == activeSlot
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (selected) accent else Color.White.copy(alpha = 0.08f))
                                            .clickable {
                                                activeSlot = slot
                                                savedFeedback = false
                                            }
                                            .padding(horizontal = 14.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = slot.label,
                                            color = if (selected) onAccent else Color.White.copy(alpha = 0.82f),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }

                        if (activeSlot == CosmeticSlot.BADGES) {
                            // Circle Role Selector
                            item { AtelierSectionHeader("Circle Role Emblem") }
                            item {
                                AtelierCardGroup {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "Tap a role to display beside your handle across Profile, Standings, Community Recommendations & Comments. Tap the info icon to inspect details.",
                                            color = Color.White.copy(alpha = 0.62f),
                                            fontSize = 11.5.sp,
                                            lineHeight = 16.sp
                                        )
                                        KizakuBadgeCatalog.roleBadges.forEach { roleBadge ->
                                            val isSelected = guild.userRole.equals(roleBadge.id, ignoreCase = true)
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(
                                                        if (isSelected) roleBadge.tint.copy(alpha = 0.14f)
                                                        else Color.White.copy(alpha = 0.05f)
                                                    )
                                                    .border(
                                                        1.dp,
                                                        if (isSelected) roleBadge.tint.copy(alpha = 0.72f)
                                                        else Color.White.copy(alpha = 0.08f),
                                                        RoundedCornerShape(14.dp)
                                                    )
                                                    .clickable {
                                                        KestrelAtelierStore.updateGuildProfile {
                                                            it.copy(userRole = if (isSelected) "" else roleBadge.id)
                                                        }
                                                    }
                                                    .padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                KizakuSigilMedallion(badge = roleBadge, size = 36.dp)
                                                Spacer(Modifier.width(12.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Text(
                                                            text = roleBadge.title,
                                                            color = Color.White,
                                                            fontSize = 14.sp,
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                        Box(
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(6.dp))
                                                                .background(roleBadge.tint.copy(alpha = 0.16f))
                                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                                        ) {
                                                            Text(
                                                                text = roleBadge.codeLabel,
                                                                color = roleBadge.tint,
                                                                fontSize = 9.5.sp,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                        }
                                                    }
                                                    Text(
                                                        text = roleBadge.tierLabel,
                                                        color = Color.White.copy(alpha = 0.56f),
                                                        fontSize = 11.5.sp
                                                    )
                                                }
                                                IconButton(onClick = { inspectedBadge = roleBadge }) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Info,
                                                        contentDescription = "Inspect badge",
                                                        tint = Color.White.copy(alpha = 0.65f),
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                if (isSelected) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.CheckCircle,
                                                        contentDescription = "Equipped",
                                                        tint = roleBadge.tint,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Equippable Achievement Sigil Badges (up to 3)
                            item {
                                AtelierSectionHeader("Achievement Sigil Badges (${guild.equippedBadgeIds.size}/3 Equipped)")
                            }
                            item {
                                AtelierCardGroup {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        KizakuBadgeCatalog.achievementBadges.forEach { badge ->
                                            val equipped = badge.id in guild.equippedBadgeIds
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(
                                                        if (equipped) badge.tint.copy(alpha = 0.14f)
                                                        else Color.White.copy(alpha = 0.05f)
                                                    )
                                                    .border(
                                                        1.dp,
                                                        if (equipped) badge.tint.copy(alpha = 0.72f)
                                                        else Color.White.copy(alpha = 0.08f),
                                                        RoundedCornerShape(14.dp)
                                                    )
                                                    .clickable { KestrelAtelierStore.toggleEquippedBadge(badge.id) }
                                                    .padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                KizakuSigilMedallion(badge = badge, size = 36.dp)
                                                Spacer(Modifier.width(12.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = badge.title,
                                                        color = Color.White,
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                    Text(
                                                        text = badge.unlockHint,
                                                        color = Color.White.copy(alpha = 0.56f),
                                                        fontSize = 11.5.sp,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                IconButton(onClick = { inspectedBadge = badge }) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Info,
                                                        contentDescription = "Inspect badge",
                                                        tint = Color.White.copy(alpha = 0.65f),
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                if (equipped) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.CheckCircle,
                                                        contentDescription = "Equipped",
                                                        tint = badge.tint,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // 30-pt Anime & Verified Badge Shop (Unlocked via Watching Points)
                            item {
                                AtelierSectionHeader("Badge Shop · 30 Watching Points Each (${guild.points} pts available)")
                            }
                            item {
                                AtelierCardGroup {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        KizakuBadgeCatalog.shopBadges.forEach { badge ->
                                            val owned = badge.id in guild.purchasedBadgeIds
                                            val equipped = badge.id in guild.equippedBadgeIds
                                            val canAfford = guild.points >= badge.costPoints
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(
                                                        when {
                                                            equipped -> badge.tint.copy(alpha = 0.16f)
                                                            owned -> Color.White.copy(alpha = 0.08f)
                                                            else -> Color.White.copy(alpha = 0.04f)
                                                        }
                                                    )
                                                    .border(
                                                        1.dp,
                                                        if (equipped) badge.tint.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.08f),
                                                        RoundedCornerShape(14.dp)
                                                    )
                                                    .clickable {
                                                        if (owned) {
                                                            KestrelAtelierStore.toggleEquippedBadge(badge.id)
                                                        } else if (canAfford) {
                                                            KestrelAtelierStore.purchaseBadge(badge.id, badge.costPoints)
                                                        }
                                                    }
                                                    .padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                KizakuSigilMedallion(badge = badge, size = 38.dp)
                                                Spacer(Modifier.width(12.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = badge.title,
                                                        color = Color.White,
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                    Text(
                                                        text = badge.tierLabel + " · " + if (owned) (if (equipped) "Equipped" else "Owned · Tap to equip") else "${badge.costPoints} pts",
                                                        color = if (owned) badge.tint else Color.White.copy(alpha = 0.56f),
                                                        fontSize = 11.5.sp
                                                    )
                                                }
                                                IconButton(onClick = { inspectedBadge = badge }) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Info,
                                                        contentDescription = "Inspect badge",
                                                        tint = Color.White.copy(alpha = 0.65f),
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                if (owned) {
                                                    if (equipped) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.CheckCircle,
                                                            contentDescription = "Equipped",
                                                            tint = badge.tint,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                    }
                                                } else {
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .background(if (canAfford) accent else Color.White.copy(alpha = 0.10f))
                                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                                    ) {
                                                        Text(
                                                            text = if (canAfford) "Buy ${badge.costPoints}p" else "Need ${badge.costPoints}p",
                                                            color = if (canAfford) onAccent else Color.White.copy(alpha = 0.45f),
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Linked Tracker Handles Editor (AL / MAL / SIMKL / TRK)
                            item { AtelierSectionHeader("Linked Tracker Chips (AL · MAL · SIMKL · TRK)") }
                            item {
                                AtelierCardGroup {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = "Attach your tracker usernames to show clickable AL, MAL, SIMKL & TRK chips on your Profile and Circle posts.",
                                            color = Color.White.copy(alpha = 0.64f),
                                            fontSize = 11.5.sp,
                                            lineHeight = 16.sp
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedTextField(
                                                value = anilistInput,
                                                onValueChange = {
                                                    anilistInput = it
                                                    trackersSavedFeedback = false
                                                },
                                                label = { Text("AniList", fontSize = 11.sp) },
                                                placeholder = { Text("username", fontSize = 12.sp) },
                                                singleLine = true,
                                                modifier = Modifier.weight(1f),
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedBorderColor = Color(0xFF02A9FF),
                                                    unfocusedBorderColor = Color.White.copy(alpha = 0.18f),
                                                    focusedTextColor = Color.White,
                                                    unfocusedTextColor = Color.White,
                                                    focusedLabelColor = Color(0xFF02A9FF),
                                                    unfocusedLabelColor = Color.White.copy(alpha = 0.6f)
                                                )
                                            )
                                            OutlinedTextField(
                                                value = malInput,
                                                onValueChange = {
                                                    malInput = it
                                                    trackersSavedFeedback = false
                                                },
                                                label = { Text("MAL", fontSize = 11.sp) },
                                                placeholder = { Text("username", fontSize = 12.sp) },
                                                singleLine = true,
                                                modifier = Modifier.weight(1f),
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedBorderColor = Color(0xFF4C75D6),
                                                    unfocusedBorderColor = Color.White.copy(alpha = 0.18f),
                                                    focusedTextColor = Color.White,
                                                    unfocusedTextColor = Color.White,
                                                    focusedLabelColor = Color(0xFF4C75D6),
                                                    unfocusedLabelColor = Color.White.copy(alpha = 0.6f)
                                                )
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedTextField(
                                                value = simklInput,
                                                onValueChange = {
                                                    simklInput = it
                                                    trackersSavedFeedback = false
                                                },
                                                label = { Text("SIMKL", fontSize = 11.sp) },
                                                placeholder = { Text("username", fontSize = 12.sp) },
                                                singleLine = true,
                                                modifier = Modifier.weight(1f),
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedBorderColor = Color(0xFFFFAE19),
                                                    unfocusedBorderColor = Color.White.copy(alpha = 0.18f),
                                                    focusedTextColor = Color.White,
                                                    unfocusedTextColor = Color.White,
                                                    focusedLabelColor = Color(0xFFFFAE19),
                                                    unfocusedLabelColor = Color.White.copy(alpha = 0.6f)
                                                )
                                            )
                                            OutlinedTextField(
                                                value = traktInput,
                                                onValueChange = {
                                                    traktInput = it
                                                    trackersSavedFeedback = false
                                                },
                                                label = { Text("Trakt", fontSize = 11.sp) },
                                                placeholder = { Text("username", fontSize = 12.sp) },
                                                singleLine = true,
                                                modifier = Modifier.weight(1f),
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedBorderColor = Color(0xFFED1C24),
                                                    unfocusedBorderColor = Color.White.copy(alpha = 0.18f),
                                                    focusedTextColor = Color.White,
                                                    unfocusedTextColor = Color.White,
                                                    focusedLabelColor = Color(0xFFED1C24),
                                                    unfocusedLabelColor = Color.White.copy(alpha = 0.6f)
                                                )
                                            )
                                        }
                                        Button(
                                            onClick = {
                                                KestrelAtelierStore.updateGuildProfile {
                                                    it.copy(
                                                        linkedAnilistHandle = anilistInput.trim(),
                                                        linkedMalHandle = malInput.trim(),
                                                        linkedSimklHandle = simklInput.trim(),
                                                        linkedTraktHandle = traktInput.trim()
                                                    )
                                                }
                                                trackersSavedFeedback = true
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(44.dp),
                                            shape = RoundedCornerShape(14.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = accent,
                                                contentColor = onAccent
                                            )
                                        ) {
                                            Text(
                                                text = if (trackersSavedFeedback) "Linked Chips Saved" else "Save Linked Trackers",
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            if (activeSlot == CosmeticSlot.BANNERS) {
                                item {
                                    val categories = listOf("All", "Sky & Sea", "Autumn Lore", "Kestrel Exclusives")
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        categories.forEach { cat ->
                                            val selected = cat == bannerCategory
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(if (selected) accent else Color.White.copy(alpha = 0.08f))
                                                    .clickable { bannerCategory = cat }
                                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                                            ) {
                                                Text(
                                                    text = cat,
                                                    color = if (selected) onAccent else Color.White.copy(alpha = 0.80f),
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                }

                                // Custom Banner URL Input
                                item {
                                    AtelierCardGroup {
                                        Column(modifier = Modifier.padding(14.dp)) {
                                            Text(
                                                text = "Custom Banner Image URL",
                                                color = Color.White,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Spacer(Modifier.height(8.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                OutlinedTextField(
                                                    value = customBannerInput,
                                                    onValueChange = {
                                                        customBannerInput = it
                                                        customUrlError = null
                                                    },
                                                    placeholder = { Text("https://images.../banner.jpg", fontSize = 12.sp) },
                                                    singleLine = true,
                                                    modifier = Modifier.weight(1f),
                                                    colors = OutlinedTextFieldDefaults.colors(
                                                        focusedBorderColor = accent,
                                                        unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                                                        focusedTextColor = Color.White,
                                                        unfocusedTextColor = Color.White
                                                    )
                                                )
                                                Button(
                                                    onClick = {
                                                        val trimmed = customBannerInput.trim()
                                                        if (trimmed.isBlank()) {
                                                            draftCustomBanner = ""
                                                            customUrlError = null
                                                        } else if (!trimmed.startsWith("https://") && !trimmed.startsWith("http://")) {
                                                            customUrlError = "URL must begin with https:// or http://"
                                                        } else {
                                                            draftCustomBanner = trimmed
                                                            customUrlError = null
                                                            savedFeedback = false
                                                        }
                                                    },
                                                    shape = RoundedCornerShape(12.dp),
                                                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent)
                                                ) {
                                                    Text("Apply", fontWeight = FontWeight.Bold)
                                                }
                                            }
                                            if (customUrlError != null) {
                                                Spacer(Modifier.height(6.dp))
                                                Text(customUrlError!!, color = Color(0xFFFF7A7A), fontSize = 11.5.sp)
                                            }
                                        }
                                    }
                                }
                            }

                            // Active Slot Catalog Items
                            item {
                                val items = when (activeSlot) {
                                    CosmeticSlot.FRAMES -> AvatarFramesCatalog
                                    CosmeticSlot.NAMEPLATES -> NameplatesCatalog
                                    CosmeticSlot.BANNERS -> BannersCatalog.filter {
                                        bannerCategory == "All" || it.collection == bannerCategory
                                    }
                                    CosmeticSlot.EFFECTS -> EffectsCatalog
                                    CosmeticSlot.BADGES -> emptyList()
                                }
                                val equippedId = when (activeSlot) {
                                    CosmeticSlot.FRAMES -> draftFrameId
                                    CosmeticSlot.NAMEPLATES -> draftNameplateId
                                    CosmeticSlot.BANNERS -> if (draftCustomBanner.isBlank()) draftBannerId else null
                                    CosmeticSlot.EFFECTS -> draftEffectId
                                    CosmeticSlot.BADGES -> null
                                }

                                AtelierCardGroup {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        items.forEach { item ->
                                            val selected = item.id == equippedId
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(if (selected) accent.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.05f))
                                                    .border(
                                                        1.dp,
                                                        if (selected) accent else Color.White.copy(alpha = 0.08f),
                                                        RoundedCornerShape(14.dp)
                                                    )
                                                    .clickable {
                                                        savedFeedback = false
                                                        when (activeSlot) {
                                                            CosmeticSlot.FRAMES -> draftFrameId = item.id
                                                            CosmeticSlot.NAMEPLATES -> draftNameplateId = item.id
                                                            CosmeticSlot.BANNERS -> {
                                                                draftBannerId = item.id
                                                                draftCustomBanner = ""
                                                                customBannerInput = ""
                                                            }
                                                            CosmeticSlot.EFFECTS -> draftEffectId = item.id
                                                            CosmeticSlot.BADGES -> Unit
                                                        }
                                                    }
                                                    .padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(42.dp)
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(Brush.linearGradient(listOf(item.primaryColor, item.secondaryColor)))
                                                ) {
                                                    if (item.useSkyDrawable) {
                                                        Image(
                                                            painter = painterResource(id = R.drawable.kestrel_sky_backdrop),
                                                            contentDescription = null,
                                                            contentScale = ContentScale.Crop,
                                                            modifier = Modifier.fillMaxSize()
                                                        )
                                                    }
                                                }
                                                Spacer(Modifier.width(12.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(item.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                                    Text(item.collection, color = Color.White.copy(alpha = 0.56f), fontSize = 11.5.sp)
                                                }
                                                if (selected) {
                                                    Icon(Icons.Rounded.CheckCircle, null, tint = accent, modifier = Modifier.size(20.dp))
                                                }
                                            }
                                        }

                                        Spacer(Modifier.height(4.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = {
                                                    savedFeedback = false
                                                    when (activeSlot) {
                                                        CosmeticSlot.FRAMES -> draftFrameId = null
                                                        CosmeticSlot.NAMEPLATES -> draftNameplateId = null
                                                        CosmeticSlot.BANNERS -> {
                                                            draftBannerId = null
                                                            draftCustomBanner = ""
                                                            customBannerInput = ""
                                                        }
                                                        CosmeticSlot.EFFECTS -> draftEffectId = null
                                                        CosmeticSlot.BADGES -> Unit
                                                    }
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(44.dp),
                                                shape = RoundedCornerShape(14.dp)
                                            ) {
                                                Text("Remove", color = Color.White)
                                            }
                                            Button(
                                                onClick = {
                                                    KestrelAtelierStore.updateGuildProfile {
                                                        it.copy(
                                                            equippedDecorationId = draftFrameId,
                                                            equippedNameplateId = draftNameplateId,
                                                            equippedBannerId = draftBannerId,
                                                            customBannerUrl = draftCustomBanner,
                                                            equippedEffectId = draftEffectId
                                                        )
                                                    }
                                                    savedFeedback = true
                                                },
                                                modifier = Modifier
                                                    .weight(1.3f)
                                                    .height(44.dp),
                                                shape = RoundedCornerShape(14.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent)
                                            ) {
                                                Text(
                                                    text = if (savedFeedback) "Equipped" else "Save & Equip",
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Wardrobe & Badge Display Visibility Controls
                        item { AtelierSectionHeader("Badge & Wardrobe Visibility") }
                        item {
                            AtelierCardGroup {
                                AtelierToggleRow(
                                    icon = Icons.Rounded.WorkspacePremium,
                                    title = "Display User Sigil Badges",
                                    subtitle = "Show role emblems & achievement sigils on Profile, Standings & Comments",
                                    checked = guild.showUserBadges,
                                    accent = accent,
                                    onCheckedChange = { enabled ->
                                        KestrelAtelierStore.updateGuildProfile { it.copy(showUserBadges = enabled) }
                                    }
                                )
                                AtelierRowDivider()
                                AtelierToggleRow(
                                    icon = Icons.Rounded.Link,
                                    title = "Display Linked Tracker Chips",
                                    subtitle = "Show clickable AL, MAL, SIMKL & TRK chips beside usernames",
                                    checked = guild.showTrackerBadges,
                                    accent = accent,
                                    onCheckedChange = { enabled ->
                                        KestrelAtelierStore.updateGuildProfile { it.copy(showTrackerBadges = enabled) }
                                    }
                                )
                                AtelierRowDivider()
                                AtelierToggleRow(
                                    icon = Icons.Rounded.FilterFrames,
                                    title = "Display Avatar Frames",
                                    subtitle = "Show animated halo borders around your profile avatar",
                                    checked = guild.showAvatarFrames,
                                    accent = accent,
                                    onCheckedChange = { enabled ->
                                        KestrelAtelierStore.updateGuildProfile { it.copy(showAvatarFrames = enabled) }
                                    }
                                )
                                AtelierRowDivider()
                                AtelierToggleRow(
                                    icon = Icons.Rounded.Badge,
                                    title = "Display Nameplates",
                                    subtitle = "Show equipped collector badge beneath your handle",
                                    checked = guild.showNameplates,
                                    accent = accent,
                                    onCheckedChange = { enabled ->
                                        KestrelAtelierStore.updateGuildProfile { it.copy(showNameplates = enabled) }
                                    }
                                )
                                AtelierRowDivider()
                                AtelierToggleRow(
                                    icon = Icons.Rounded.AutoAwesome,
                                    title = "Display Profile Effects",
                                    subtitle = "Animate drifting particles over your profile header",
                                    checked = guild.showProfileEffects,
                                    accent = accent,
                                    onCheckedChange = { enabled ->
                                        KestrelAtelierStore.updateGuildProfile { it.copy(showProfileEffects = enabled) }
                                    }
                                )
                                AtelierRowDivider()
                                AtelierToggleRow(
                                    icon = Icons.Rounded.Panorama,
                                    title = "Display Custom Banners",
                                    subtitle = "Render equipped backdrop artwork or custom banner URL",
                                    checked = guild.showCustomBanners,
                                    accent = accent,
                                    onCheckedChange = { enabled ->
                                        KestrelAtelierStore.updateGuildProfile { it.copy(showCustomBanners = enabled) }
                                    }
                                )
                            }
                        }
                    }

                    GuildHallSection.PICKS -> {
                        // Community Recommendations Header & Controls
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Community Recommendations",
                                        color = Color.White,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Curated by Kizaku members · Upvote or share your own pick",
                                        color = Color.White.copy(alpha = 0.60f),
                                        fontSize = 11.5.sp
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color.White.copy(alpha = 0.08f))
                                            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
                                            .clickable(enabled = !liveRecState.isRefreshing) {
                                                scope.launch {
                                                    KizakuLiveRecommendationsStore.refreshFromRemote(context, force = true)
                                                }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = "Sync live picks",
                                            tint = if (liveRecState.isRefreshing) accent else Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color.White.copy(alpha = 0.08f))
                                            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
                                            .clickable {
                                                KestrelAtelierStore.updateCircleCommunity {
                                                    it.copy(gridLayout = !it.gridLayout)
                                                }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (community.gridLayout) Icons.Rounded.ViewAgenda else Icons.Rounded.GridView,
                                            contentDescription = "Switch layout",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(accent)
                                            .clickable { showSubmitPickDialog = true }
                                            .padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Rounded.Add, null, tint = onAccent, modifier = Modifier.size(16.dp))
                                        Text("Recommend", color = onAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        // Category Filter Strip
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val allSelected = selectedPickCategory == null
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (allSelected) accent else Color.White.copy(alpha = 0.08f))
                                        .clickable { selectedPickCategory = null }
                                        .padding(horizontal = 14.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        text = "All",
                                        color = if (allSelected) onAccent else Color.White.copy(alpha = 0.80f),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                CircleMediaCategory.entries.forEach { cat ->
                                    val selected = selectedPickCategory == cat
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (selected) accent else Color.White.copy(alpha = 0.08f))
                                            .clickable { selectedPickCategory = cat }
                                            .padding(horizontal = 14.dp, vertical = 7.dp)
                                    ) {
                                        Text(
                                            text = cat.displayLabel,
                                            color = if (selected) onAccent else Color.White.copy(alpha = 0.80f),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }

                        val filteredPicks = community.recommendations
                            .filter { rec ->
                                (!community.hideNsfwPicks || !rec.isMature) &&
                                    (selectedPickCategory == null || rec.category == selectedPickCategory)
                            }
                            .sortedByDescending { rec ->
                                rec.baseVotes + (community.userVotes[rec.id] ?: 0)
                            }

                        if (filteredPicks.isEmpty()) {
                            item {
                                AtelierCardGroup {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "No Community Recommendations match your filters",
                                            color = Color.White,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "Tap Recommend above to share your favorite title or adjust Mature filters in Circle Options.",
                                            color = Color.White.copy(alpha = 0.62f),
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        } else if (community.gridLayout) {
                            val pairs = filteredPicks.chunked(2)
                            items(pairs.size) { rowIdx ->
                                val rowPicks = pairs[rowIdx]
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowPicks.forEach { rec ->
                                        CirclePickGridCard(
                                            record = rec,
                                            userVote = community.userVotes[rec.id] ?: 0,
                                            showUserBadges = guild.showUserBadges,
                                            accent = accent,
                                            onUpvote = { KestrelAtelierStore.castCircleVote(rec.id, 1) },
                                            onDownvote = { KestrelAtelierStore.castCircleVote(rec.id, -1) },
                                            onOpenNotes = { selectedPickForNotes = rec },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (rowPicks.size == 1) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        } else {
                            items(filteredPicks, key = { it.id }) { rec ->
                                CirclePickListCard(
                                    record = rec,
                                    userVote = community.userVotes[rec.id] ?: 0,
                                    showUserBadges = guild.showUserBadges,
                                    showTrackerBadges = guild.showTrackerBadges,
                                    accent = accent,
                                    onUpvote = { KestrelAtelierStore.castCircleVote(rec.id, 1) },
                                    onDownvote = { KestrelAtelierStore.castCircleVote(rec.id, -1) },
                                    onOpenNotes = { selectedPickForNotes = rec }
                                )
                            }
                        }
                    }

                    GuildHallSection.STANDINGS -> {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AtelierSectionHeader("Season Circle Standings")
                                IconButton(onClick = {
                                    refreshEpoch++
                                    scope.launch {
                                        KizakuLiveRecommendationsStore.refreshFromRemote(context, force = true)
                                    }
                                }) {
                                    Icon(Icons.Rounded.Refresh, "Refresh live standings", tint = accent)
                                }
                            }
                        }

                        item {
                            val members = remember(
                                refreshEpoch,
                                guild.points,
                                guild.userRole,
                                guild.equippedBadgeIds,
                                guild.linkedAnilistHandle,
                                guild.linkedMalHandle,
                                guild.linkedSimklHandle,
                                guild.linkedTraktHandle,
                                community.recommendations,
                                community.userVotes
                            ) {
                                val selfEntry = GuildMemberEntry(
                                    id = "self",
                                    handle = profileDisplayName,
                                    title = "You · Kizaku Member",
                                    roleId = guild.userRole,
                                    badgeIds = guild.equippedBadgeIds,
                                    anilistHandle = guild.linkedAnilistHandle,
                                    malHandle = guild.linkedMalHandle,
                                    simklHandle = guild.linkedSimklHandle,
                                    traktHandle = guild.linkedTraktHandle,
                                    points = guild.points + (refreshEpoch * 15),
                                    animeCount = community.recommendations.count { it.createdByMe },
                                    episodesWatched = 0,
                                    minutesWatched = 0,
                                    meanAnimeScore = 0f,
                                    mangaCount = 0,
                                    chaptersRead = 0,
                                    volumesRead = 0,
                                    meanMangaScore = 0f,
                                    accentHex = accent,
                                    recentActivity = community.recommendations
                                        .filter { it.createdByMe }
                                        .take(3)
                                        .map { "Recommended ${it.title}" }
                                        .ifEmpty { listOf("Active in Kizaku Circle") }
                                )
                                val liveCurators = community.recommendations
                                    .flatMap { rec -> rec.curatorNotes.map { note -> rec to note } }
                                    .filterNot { (_, note) -> note.authorHandle.equals(profileDisplayName, ignoreCase = true) }
                                    .groupBy { (_, note) -> note.authorHandle.lowercase(Locale.US) }
                                    .map { (key, entries) ->
                                        val firstNote = entries.first().second
                                        val votesTotal = entries.sumOf { (rec, _) ->
                                            (rec.baseVotes + (community.userVotes[rec.id] ?: 0)).coerceAtLeast(1)
                                        }
                                        GuildMemberEntry(
                                            id = "live_$key",
                                            handle = firstNote.authorHandle,
                                            title = "Live Circle Curator · ${entries.size} pick(s)",
                                            roleId = firstNote.authorRole,
                                            badgeIds = firstNote.authorBadgeIds,
                                            anilistHandle = firstNote.linkedAnilist,
                                            malHandle = firstNote.linkedMal,
                                            points = (entries.size * 120) + (votesTotal * 10),
                                            animeCount = entries.count { it.first.category == CircleMediaCategory.ANIME },
                                            episodesWatched = 0,
                                            minutesWatched = 0,
                                            meanAnimeScore = entries.map { it.first.rating.toFloat() }.average().toFloat(),
                                            mangaCount = entries.count { it.first.category == CircleMediaCategory.MANGA },
                                            chaptersRead = 0,
                                            volumesRead = 0,
                                            meanMangaScore = 0f,
                                            accentHex = Color(0xFF38BDF8),
                                            recentActivity = entries.take(3).map { (rec, _) -> "Recommended: ${rec.title}" }
                                        )
                                    }
                                (liveCurators + selfEntry).sortedByDescending { it.points }
                            }

                            AtelierCardGroup {
                                members.forEachIndexed { idx, member ->
                                    if (idx > 0) AtelierRowDivider()
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { selectedMember = member }
                                            .padding(horizontal = 14.dp, vertical = 13.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    when (idx) {
                                                        0 -> Color(0xFFFACC15).copy(alpha = 0.22f)
                                                        1 -> Color(0xFFE2E8F0).copy(alpha = 0.18f)
                                                        2 -> Color(0xFFFB923C).copy(alpha = 0.20f)
                                                        else -> Color.White.copy(alpha = 0.08f)
                                                    }
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "#${idx + 1}",
                                                color = when (idx) {
                                                    0 -> Color(0xFFFACC15)
                                                    1 -> Color(0xFFE2E8F0)
                                                    2 -> Color(0xFFFB923C)
                                                    else -> Color.White.copy(alpha = 0.72f)
                                                },
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(member.accentHex.copy(alpha = 0.20f))
                                                .border(2.dp, member.accentHex, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = member.handle.take(1).uppercase(),
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = member.handle,
                                                    color = Color.White,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                if (guild.showUserBadges) {
                                                    KizakuUserBadgesRow(
                                                        roleId = member.roleId,
                                                        equippedBadgeIds = member.badgeIds,
                                                        badgeSize = 18.dp,
                                                        spacing = 3.dp
                                                    )
                                                }
                                            }
                                            Text(
                                                text = member.title,
                                                color = Color.White.copy(alpha = 0.56f),
                                                fontSize = 11.5.sp
                                            )
                                            if (guild.showTrackerBadges) {
                                                Spacer(Modifier.height(4.dp))
                                                KizakuLinkedTrackersRow(
                                                    anilistHandle = member.anilistHandle,
                                                    malHandle = member.malHandle,
                                                    simklHandle = member.simklHandle,
                                                    traktHandle = member.traktHandle,
                                                    compact = true
                                                )
                                            }
                                        }
                                        Spacer(Modifier.width(6.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.EmojiEvents, null, tint = member.accentHex, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(3.dp))
                                            Text(
                                                text = "${member.points}",
                                                color = Color.White,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    GuildHallSection.OPTIONS -> {
                        item { AtelierSectionHeader("Live Community Recommendations Relay") }
                        item {
                            var relayUrlInput by remember {
                                mutableStateOf(KizakuLiveRecommendationsStore.getCustomFeedUrl(context))
                            }
                            AtelierCardGroup {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "Live picks synced: ${liveRecState.liveCount}",
                                        color = Color.White,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    OutlinedTextField(
                                        value = relayUrlInput,
                                        onValueChange = { relayUrlInput = it },
                                        singleLine = true,
                                        label = { Text("Shared Live Recommendations Feed / Relay URL") },
                                        placeholder = { Text("https://.../recommendations") },
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = accent,
                                            unfocusedBorderColor = Color.White.copy(alpha = 0.22f),
                                            focusedTextColor = Color.White,
                                            unfocusedTextColor = Color.White
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Button(
                                            onClick = {
                                                KizakuLiveRecommendationsStore.setCustomFeedUrl(context, relayUrlInput)
                                                scope.launch {
                                                    KizakuLiveRecommendationsStore.refreshFromRemote(context, force = true)
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent)
                                        ) {
                                            Text("Save & Sync Live")
                                        }
                                    }
                                }
                            }
                        }

                        // Community Recommendations Feed & Library Filter Settings
                        item { AtelierSectionHeader("Community Recommendations & Discovery Filters") }
                        item {
                            AtelierCardGroup {
                                AtelierToggleRow(
                                    icon = Icons.Rounded.Verified,
                                    title = "Show Community Recommendations Shelf",
                                    subtitle = "Display curated community picks on Home and inside Kizaku Circle",
                                    checked = community.showCirclePicks,
                                    accent = accent,
                                    onCheckedChange = { enabled ->
                                        KestrelAtelierStore.updateCircleCommunity { it.copy(showCirclePicks = enabled) }
                                    }
                                )
                                AtelierRowDivider()
                                AtelierToggleRow(
                                    icon = Icons.Rounded.VisibilityOff,
                                    title = "Hide Mature / 18+ Picks",
                                    subtitle = "Filter mature-tagged community picks out of Circle shelves",
                                    checked = community.hideNsfwPicks,
                                    accent = accent,
                                    onCheckedChange = { enabled ->
                                        KestrelAtelierStore.updateCircleCommunity { it.copy(hideNsfwPicks = enabled) }
                                    }
                                )
                                AtelierRowDivider()
                                AtelierToggleRow(
                                    icon = Icons.Rounded.FilterList,
                                    title = "Filter Titles Already In Library",
                                    subtitle = "Automatically skip titles you already track on your watch/read lists",
                                    checked = community.filterByLibraryStatus,
                                    accent = accent,
                                    onCheckedChange = { enabled ->
                                        KestrelAtelierStore.updateCircleCommunity { it.copy(filterByLibraryStatus = enabled) }
                                    }
                                )

                                AnimatedVisibility(visible = community.filterByLibraryStatus) {
                                    Column {
                                        AtelierRowDivider()
                                        AtelierToggleRow(
                                            icon = Icons.Rounded.CheckCircle,
                                            title = "Hide Completed Titles",
                                            subtitle = "Skip entries marked Completed in your library",
                                            checked = community.hideCompleted,
                                            accent = accent,
                                            onCheckedChange = { v ->
                                                KestrelAtelierStore.updateCircleCommunity { it.copy(hideCompleted = v) }
                                            }
                                        )
                                        AtelierRowDivider()
                                        AtelierToggleRow(
                                            icon = Icons.Rounded.AutoAwesome,
                                            title = "Hide Watching / Reading",
                                            subtitle = "Skip active titles you are currently watching or reading",
                                            checked = community.hideWatching,
                                            accent = accent,
                                            onCheckedChange = { v ->
                                                KestrelAtelierStore.updateCircleCommunity { it.copy(hideWatching = v) }
                                            }
                                        )
                                        AtelierRowDivider()
                                        AtelierToggleRow(
                                            icon = Icons.Rounded.DeleteOutline,
                                            title = "Hide Dropped Titles",
                                            subtitle = "Exclude titles you previously dropped",
                                            checked = community.hideDropped,
                                            accent = accent,
                                            onCheckedChange = { v ->
                                                KestrelAtelierStore.updateCircleCommunity { it.copy(hideDropped = v) }
                                            }
                                        )
                                        AtelierRowDivider()
                                        AtelierToggleRow(
                                            icon = Icons.Rounded.Stars,
                                            title = "Hide Planning List",
                                            subtitle = "Exclude titles already queued in your Plan to Watch list",
                                            checked = community.hidePlanning,
                                            accent = accent,
                                            onCheckedChange = { v ->
                                                KestrelAtelierStore.updateCircleCommunity { it.copy(hidePlanning = v) }
                                            }
                                        )
                                        AtelierRowDivider()
                                        AtelierToggleRow(
                                            icon = Icons.Rounded.Info,
                                            title = "Hide On Hold / Paused",
                                            subtitle = "Exclude titles currently paused in your tracker",
                                            checked = community.hidePaused,
                                            accent = accent,
                                            onCheckedChange = { v ->
                                                KestrelAtelierStore.updateCircleCommunity { it.copy(hidePaused = v) }
                                            }
                                        )
                                        AtelierRowDivider()
                                        AtelierToggleRow(
                                            icon = Icons.Rounded.Refresh,
                                            title = "Hide Rewatching / Rereading",
                                            subtitle = "Exclude titles you are actively revisiting",
                                            checked = community.hideRewatching,
                                            accent = accent,
                                            onCheckedChange = { v ->
                                                KestrelAtelierStore.updateCircleCommunity { it.copy(hideRewatching = v) }
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // Discussion & Community Alerts
                        item { AtelierSectionHeader("Discussion & Circle Alerts") }
                        item {
                            AtelierCardGroup {
                                AtelierToggleRow(
                                    icon = Icons.Rounded.Reply,
                                    title = "Comment Replies",
                                    subtitle = "Alert when someone replies to your episode comment",
                                    checked = community.notifyOnReply,
                                    accent = accent,
                                    onCheckedChange = { v ->
                                        KestrelAtelierStore.updateCircleCommunity { it.copy(notifyOnReply = v) }
                                    }
                                )
                                AtelierRowDivider()
                                AtelierToggleRow(
                                    icon = Icons.Rounded.AlternateEmail,
                                    title = "Handle Mentions",
                                    subtitle = "Alert when a member tags your @handle in a thread",
                                    checked = community.notifyOnMention,
                                    accent = accent,
                                    onCheckedChange = { v ->
                                        KestrelAtelierStore.updateCircleCommunity { it.copy(notifyOnMention = v) }
                                    }
                                )
                                AtelierRowDivider()
                                AtelierToggleRow(
                                    icon = Icons.Rounded.Campaign,
                                    title = "Circle Bulletins",
                                    subtitle = "Receive seasonal standings & steward announcements",
                                    checked = community.notifyOnAnnouncement,
                                    accent = accent,
                                    onCheckedChange = { v ->
                                        KestrelAtelierStore.updateCircleCommunity { it.copy(notifyOnAnnouncement = v) }
                                    }
                                )
                                AtelierRowDivider()
                                AtelierToggleRow(
                                    icon = Icons.Rounded.Forum,
                                    title = "New Title Discussions",
                                    subtitle = "Notify when fresh discussions open on favorited titles",
                                    checked = community.notifyOnNewDiscussion,
                                    accent = accent,
                                    onCheckedChange = { v ->
                                        KestrelAtelierStore.updateCircleCommunity { it.copy(notifyOnNewDiscussion = v) }
                                    }
                                )
                                AtelierRowDivider()
                                AtelierToggleRow(
                                    icon = Icons.Rounded.ThumbUp,
                                    title = "Upvotes & Reactions",
                                    subtitle = "Notify when members upvote your picks or reviews",
                                    checked = community.notifyOnVote,
                                    accent = accent,
                                    onCheckedChange = { v ->
                                        KestrelAtelierStore.updateCircleCommunity { it.copy(notifyOnVote = v) }
                                    }
                                )
                                AtelierRowDivider()
                                AtelierToggleRow(
                                    icon = Icons.Rounded.Report,
                                    title = "Moderated Post Notices",
                                    subtitle = "Show status notice if a post is trimmed for spoiler rules",
                                    checked = community.notifyOnRemovedPost,
                                    accent = accent,
                                    onCheckedChange = { v ->
                                        KestrelAtelierStore.updateCircleCommunity { it.copy(notifyOnRemovedPost = v) }
                                    }
                                )
                                AtelierRowDivider()
                                AtelierToggleRow(
                                    icon = Icons.Rounded.Shield,
                                    title = "Steward & Badge Updates",
                                    subtitle = "Alert when new sigil badges or role honors are unlocked",
                                    checked = community.notifyOnStewardAction,
                                    accent = accent,
                                    onCheckedChange = { v ->
                                        KestrelAtelierStore.updateCircleCommunity { it.copy(notifyOnStewardAction = v) }
                                    }
                                )
                            }
                        }

                        // Discussion Guides & Safety
                        item { AtelierSectionHeader("Guides & Circle Safety") }
                        item {
                            AtelierCardGroup {
                                AtelierNavigationRow(
                                    icon = Icons.Rounded.FormatQuote,
                                    title = "Text Formatting & Spoiler Guide",
                                    subtitle = "Bold, italic, quotes, inline code & ||tap-to-reveal spoilers||",
                                    accent = accent,
                                    onClick = { showFormattingGuide = true }
                                )
                                AtelierRowDivider()
                                AtelierNavigationRow(
                                    icon = Icons.Rounded.PrivacyTip,
                                    title = "Circle Safety & Privacy",
                                    subtitle = "Local-first storage, badge inspection & spoiler etiquette",
                                    accent = accent,
                                    onClick = { showPrivacyGuide = true }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    inspectedBadge?.let { badge ->
        KizakuBadgeDetailDialog(
            badge = badge,
            onDismiss = { inspectedBadge = null }
        )
    }

    selectedMember?.let { member ->
        val isFollowing = member.id in guild.followedMemberIds
        MemberDossierDialog(
            member = member,
            isSelf = member.id == "self",
            isFollowing = isFollowing,
            showUserBadges = guild.showUserBadges,
            showTrackerBadges = guild.showTrackerBadges,
            accent = accent,
            onToggleFollow = {
                KestrelAtelierStore.updateGuildProfile { profile ->
                    val next = if (member.id in profile.followedMemberIds) {
                        profile.followedMemberIds - member.id
                    } else {
                        profile.followedMemberIds + member.id
                    }
                    profile.copy(followedMemberIds = next)
                }
            },
            onDismiss = { selectedMember = null }
        )
    }

    if (showSubmitPickDialog) {
        SubmitCirclePickDialog(
            providerQuickPicks = providerQuickPicks,
            authorHandle = profileDisplayName,
            accent = accent,
            onDismiss = { showSubmitPickDialog = false },
            onSubmit = { title, category, reason, posterUrl, mediaUrl, providerId, providerName, rating, year, isMature, tags ->
                KestrelAtelierStore.submitCircleRecommendation(
                    title = title,
                    category = category,
                    reason = reason,
                    authorHandle = profileDisplayName,
                    posterUrl = posterUrl,
                    mediaUrl = mediaUrl,
                    providerId = providerId,
                    providerName = providerName,
                    rating = rating,
                    year = year,
                    isMature = isMature,
                    tags = tags
                )
                val published = KestrelAtelierStore.state.value.circleCommunity.recommendations
                    .firstOrNull { it.title.equals(title.trim(), ignoreCase = true) }
                if (published != null) {
                    scope.launch {
                        KizakuLiveRecommendationsStore.publishLiveRecommendation(context, published)
                    }
                }
                showSubmitPickDialog = false
            }
        )
    }

    selectedPickForNotes?.let { rec ->
        val latest = community.recommendations.find { it.id == rec.id } ?: rec
        CirclePickNotesDialog(
            record = latest,
            showUserBadges = guild.showUserBadges,
            showTrackerBadges = guild.showTrackerBadges,
            accent = accent,
            onDeleteMine = {
                KestrelAtelierStore.deleteCircleRecommendation(latest.id)
                selectedPickForNotes = null
            },
            onDismiss = { selectedPickForNotes = null }
        )
    }

    if (showFormattingGuide) {
        CircleFormattingGuideDialog(
            accent = accent,
            onDismiss = { showFormattingGuide = false }
        )
    }

    if (showPrivacyGuide) {
        CirclePrivacyDialog(
            accent = accent,
            onDismiss = { showPrivacyGuide = false }
        )
    }
}

@Composable
private fun GuildProfileLivePreviewCard(
    displayName: String,
    avatarUrl: String?,
    points: Int,
    roleId: String?,
    equippedBadgeIds: List<String>,
    showTrackerBadges: Boolean,
    anilistHandle: String,
    malHandle: String,
    simklHandle: String,
    traktHandle: String,
    frame: CosmeticItem?,
    nameplate: CosmeticItem?,
    banner: CosmeticItem?,
    customBannerUrl: String,
    effect: CosmeticItem?,
    accent: Color
) {
    val transition = rememberInfiniteTransition(label = "guild_effect")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "effect_phase"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(24.dp))
    ) {
        Box(modifier = Modifier.matchParentSize()) {
            when {
                customBannerUrl.isNotBlank() -> {
                    AsyncImage(
                        model = customBannerUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                banner?.useSkyDrawable == true -> {
                    Image(
                        painter = painterResource(id = R.drawable.kestrel_sky_backdrop),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                banner != null -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.linearGradient(listOf(banner.primaryColor, banner.secondaryColor)))
                    )
                }
                else -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFF121620))
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Black.copy(alpha = 0.22f), Color.Black.copy(alpha = 0.82f))
                        )
                    )
            )

            if (effect != null) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    for (i in 0 until 18) {
                        val xNorm = ((i * 0.173f) + phase * 0.25f) % 1f
                        val yNorm = ((i * 0.291f) + phase * (0.4f + (i % 3) * 0.15f)) % 1f
                        val pulse = 0.4f + 0.5f * sin((phase * 6.28f) + i)
                        drawCircle(
                            color = (if (i % 2 == 0) effect.primaryColor else effect.secondaryColor)
                                .copy(alpha = (0.25f + 0.45f * pulse).coerceIn(0f, 0.8f)),
                            radius = 3.5f + (i % 4) * 1.5f,
                            center = Offset(xNorm * size.width, yNorm * size.height)
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "LIVE CIRCLE CARD",
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black.copy(alpha = 0.55f))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Stars, null, tint = Color(0xFFFACC15), modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("$points pts", color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .then(
                            if (frame != null) {
                                Modifier.border(
                                    width = 3.dp,
                                    brush = Brush.sweepGradient(listOf(frame.primaryColor, frame.secondaryColor, frame.primaryColor)),
                                    shape = CircleShape
                                )
                            } else {
                                Modifier.border(1.5.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                            }
                        )
                        .padding(4.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1D2433)),
                    contentAlignment = Alignment.Center
                ) {
                    if (!avatarUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = avatarUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(
                            text = displayName.take(1).uppercase(),
                            color = Color.White,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = displayName,
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        KizakuUserBadgesRow(
                            roleId = roleId,
                            equippedBadgeIds = equippedBadgeIds,
                            badgeSize = 21.dp,
                            spacing = 4.dp
                        )
                    }
                    Spacer(Modifier.height(5.dp))
                    if (nameplate != null) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Brush.horizontalGradient(listOf(nameplate.primaryColor, nameplate.secondaryColor.copy(alpha = 0.45f))))
                                .border(1.dp, nameplate.secondaryColor.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, null, tint = nameplate.secondaryColor, modifier = Modifier.size(12.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = nameplate.title,
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    } else {
                        Text("No nameplate equipped", color = Color.White.copy(alpha = 0.55f), fontSize = 11.5.sp)
                    }
                }
            }

            if (showTrackerBadges && (anilistHandle.isNotBlank() || malHandle.isNotBlank() || simklHandle.isNotBlank() || traktHandle.isNotBlank())) {
                Spacer(Modifier.height(10.dp))
                KizakuLinkedTrackersRow(
                    anilistHandle = anilistHandle,
                    malHandle = malHandle,
                    simklHandle = simklHandle,
                    traktHandle = traktHandle
                )
            }
        }
    }
}

@Composable
private fun CirclePickGridCard(
    record: CircleRecommendationRecord,
    userVote: Int,
    showUserBadges: Boolean,
    accent: Color,
    onUpvote: () -> Unit,
    onDownvote: () -> Unit,
    onOpenNotes: () -> Unit,
    modifier: Modifier = Modifier
) {
    val netVotes = record.baseVotes + userVote
    val leadCurator = record.curatorNotes.firstOrNull()

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xD8151821))
            .border(1.dp, Color.White.copy(alpha = 0.11f), RoundedCornerShape(20.dp))
            .clickable(onClick = onOpenNotes)
            .padding(10.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.72f)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF1F2430))
        ) {
            if (record.posterUrl.isNotBlank()) {
                AsyncImage(
                    model = record.posterUrl,
                    contentDescription = record.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.35f), Color(0xFF131722)))),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = record.title.take(2).uppercase(),
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(7.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.68f))
                    .padding(horizontal = 6.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = record.category.displayLabel,
                    color = accent,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(7.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.68f))
                    .padding(horizontal = 6.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Icon(Icons.Rounded.Stars, null, tint = Color(0xFFFACC15), modifier = Modifier.size(11.dp))
                Text(
                    text = String.format(Locale.US, "%.1f", record.rating),
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        Text(
            text = record.title,
            color = Color.White,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            lineHeight = 17.sp
        )

        if (record.tags.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = record.tags.take(3).joinToString(" · ") { "#$it" },
                color = accent.copy(alpha = 0.90f),
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (leadCurator != null) {
            Spacer(Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = leadCurator.authorHandle,
                    color = Color.White.copy(alpha = 0.66f),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (showUserBadges) {
                    KizakuUserBadgesRow(
                        roleId = leadCurator.authorRole,
                        equippedBadgeIds = leadCurator.authorBadgeIds.take(2),
                        badgeSize = 15.dp,
                        spacing = 2.dp
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White.copy(alpha = 0.06f))
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ThumbUp,
                    contentDescription = "Upvote",
                    tint = if (userVote > 0) accent else Color.White.copy(alpha = 0.64f),
                    modifier = Modifier
                        .size(15.dp)
                        .clickable(onClick = onUpvote)
                )
                Text(
                    text = "$netVotes",
                    color = Color.White,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold
                )
                Icon(
                    imageVector = Icons.Rounded.ThumbDown,
                    contentDescription = "Downvote",
                    tint = if (userVote < 0) Color(0xFFFB7185) else Color.White.copy(alpha = 0.54f),
                    modifier = Modifier
                        .size(15.dp)
                        .clickable(onClick = onDownvote)
                )
            }

            Text(
                text = "${record.curatorNotes.size} note${if (record.curatorNotes.size == 1) "" else "s"}",
                color = accent,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun CirclePickListCard(
    record: CircleRecommendationRecord,
    userVote: Int,
    showUserBadges: Boolean,
    showTrackerBadges: Boolean,
    accent: Color,
    onUpvote: () -> Unit,
    onDownvote: () -> Unit,
    onOpenNotes: () -> Unit
) {
    val netVotes = record.baseVotes + userVote
    val leadCurator = record.curatorNotes.firstOrNull()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xD8151821))
            .border(1.dp, Color.White.copy(alpha = 0.11f), RoundedCornerShape(20.dp))
            .clickable(onClick = onOpenNotes)
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .width(82.dp)
                .height(116.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF1F2430))
        ) {
            if (record.posterUrl.isNotBlank()) {
                AsyncImage(
                    model = record.posterUrl,
                    contentDescription = record.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(accent.copy(alpha = 0.16f))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(record.category.displayLabel, color = accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                Text(
                    text = "${record.year} · ★ ${String.format(Locale.US, "%.1f", record.rating)}",
                    color = Color.White.copy(alpha = 0.64f),
                    fontSize = 11.sp
                )
            }

            Spacer(Modifier.height(5.dp))
            Text(
                text = record.title,
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (leadCurator != null) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = leadCurator.reason,
                    color = Color.White.copy(alpha = 0.74f),
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = "Curated by ${leadCurator.authorHandle}",
                        color = Color.White.copy(alpha = 0.62f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                    if (showUserBadges) {
                        KizakuUserBadgesRow(
                            roleId = leadCurator.authorRole,
                            equippedBadgeIds = leadCurator.authorBadgeIds,
                            badgeSize = 16.dp,
                            spacing = 3.dp
                        )
                    }
                }
                if (showTrackerBadges && (leadCurator.linkedAnilist.isNotBlank() || leadCurator.linkedMal.isNotBlank())) {
                    Spacer(Modifier.height(4.dp))
                    KizakuLinkedTrackersRow(
                        anilistHandle = leadCurator.linkedAnilist,
                        malHandle = leadCurator.linkedMal,
                        compact = true
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.06f))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ThumbUp,
                        contentDescription = "Upvote",
                        tint = if (userVote > 0) accent else Color.White.copy(alpha = 0.64f),
                        modifier = Modifier
                            .size(15.dp)
                            .clickable(onClick = onUpvote)
                    )
                    Text("$netVotes", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Icon(
                        imageVector = Icons.Rounded.ThumbDown,
                        contentDescription = "Downvote",
                        tint = if (userVote < 0) Color(0xFFFB7185) else Color.White.copy(alpha = 0.54f),
                        modifier = Modifier
                            .size(15.dp)
                            .clickable(onClick = onDownvote)
                    )
                }
                Text(
                    text = "Read ${record.curatorNotes.size} curator note${if (record.curatorNotes.size == 1) "" else "s"}",
                    color = accent,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun CirclePickNotesDialog(
    record: CircleRecommendationRecord,
    showUserBadges: Boolean,
    showTrackerBadges: Boolean,
    accent: Color,
    onDeleteMine: () -> Unit,
    onDismiss: () -> Unit
) {
    val hasMyNote = record.createdByMe || record.curatorNotes.any { it.isMine }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .clip(RoundedCornerShape(26.dp))
                .background(Color(0xF6101319))
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(26.dp))
                .padding(20.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text(record.title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(
                text = "${record.category.displayLabel} · ${record.year} · ★ ${String.format(Locale.US, "%.1f", record.rating)}",
                color = accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(14.dp))

            record.curatorNotes.forEach { note ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.06f))
                        .border(1.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(16.dp))
                        .padding(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = note.authorHandle,
                            color = Color.White,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (showUserBadges) {
                            KizakuUserBadgesRow(
                                roleId = note.authorRole,
                                equippedBadgeIds = note.authorBadgeIds,
                                isOp = note.isMine,
                                badgeSize = 18.dp,
                                spacing = 4.dp
                            )
                        }
                    }
                    if (showTrackerBadges && (note.linkedAnilist.isNotBlank() || note.linkedMal.isNotBlank())) {
                        Spacer(Modifier.height(5.dp))
                        KizakuLinkedTrackersRow(
                            anilistHandle = note.linkedAnilist,
                            malHandle = note.linkedMal,
                            compact = false
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = note.reason,
                        color = Color.White.copy(alpha = 0.86f),
                        fontSize = 13.sp,
                        lineHeight = 18.5.sp
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (hasMyNote) {
                    TextButton(onClick = onDeleteMine) {
                        Icon(Icons.Rounded.DeleteOutline, null, tint = Color(0xFFFB7185), modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Remove My Pick", color = Color(0xFFFB7185), fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    Spacer(Modifier.width(1.dp))
                }
                TextButton(onClick = onDismiss) {
                    Text("Close", color = accent, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SubmitCirclePickDialog(
    providerQuickPicks: List<MediaSummary>,
    authorHandle: String,
    accent: Color,
    onDismiss: () -> Unit,
    onSubmit: (
        title: String,
        category: CircleMediaCategory,
        reason: String,
        posterUrl: String,
        mediaUrl: String,
        providerId: String,
        providerName: String,
        rating: Double,
        year: Int,
        isMature: Boolean,
        tags: List<String>
    ) -> Unit
) {
    val onAccent = computeOnAccent(accent)
    var searchFilter by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(CircleMediaCategory.ANIME) }
    var reason by remember { mutableStateOf("") }
    var customTagInput by remember { mutableStateOf("") }
    var selectedTags by remember { mutableStateOf<List<String>>(emptyList()) }
    var posterUrl by remember { mutableStateOf("") }
    var mediaUrl by remember { mutableStateOf("") }
    var providerId by remember { mutableStateOf("") }
    var providerName by remember { mutableStateOf("Community") }
    var rating by remember { mutableStateOf(8.8) }
    var year by remember { mutableIntStateOf(2025) }
    var isMature by remember { mutableStateOf(false) }

    val filteredPicks = remember(providerQuickPicks, searchFilter) {
        if (searchFilter.isBlank()) providerQuickPicks
        else providerQuickPicks.filter { it.title.contains(searchFilter.trim(), ignoreCase = true) }
    }
    val presetTags = remember {
        listOf("Must Watch", "Hidden Gem", "Peak Animation", "Story Driven", "Action", "Romance", "Sci-Fi", "Mystery")
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .clip(RoundedCornerShape(26.dp))
                .background(Color(0xF6101319))
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(26.dp))
                .padding(20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Recommend to Kizaku Community", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(
                text = "Posting as $authorHandle · Awards +25 Watching Points",
                color = accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )

            if (providerQuickPicks.isNotEmpty()) {
                OutlinedTextField(
                    value = searchFilter,
                    onValueChange = { searchFilter = it },
                    leadingIcon = { Icon(Icons.Rounded.Search, null, tint = accent, modifier = Modifier.size(18.dp)) },
                    label = { Text("Search Active Provider Titles", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filteredPicks, key = { it.id }) { item ->
                        Column(
                            modifier = Modifier
                                .width(84.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.06f))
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
                                    .background(Color(0xFF1D2230))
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
                                color = Color.White,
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
                placeholder = { Text("e.g. Dungeon Meshi", fontSize = 12.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accent,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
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
                            .background(if (selected) accent else Color.White.copy(alpha = 0.08f))
                            .clickable { category = cat }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = cat.displayLabel,
                            color = if (selected) onAccent else Color.White.copy(alpha = 0.80f),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Text("Tags (up to 5)", color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                presetTags.forEach { tag ->
                    val active = tag in selectedTags
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) accent.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.06f))
                            .border(1.dp, if (active) accent else Color.White.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                            .clickable {
                                selectedTags = if (active) selectedTags - tag else (selectedTags + tag).take(5)
                            }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "#$tag",
                            color = if (active) accent else Color.White.copy(alpha = 0.80f),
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
                        unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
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
                label = { Text("Why should community members watch/read this?", fontSize = 12.sp) },
                placeholder = { Text("Share a spoiler-free pitch...", fontSize = 12.sp) },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accent,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                )
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.05f))
                    .clickable { isMature = !isMature }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Tag as Mature / 18+ content", color = Color.White, fontSize = 13.sp)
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
                    Text("Cancel", color = Color.White)
                }
                Button(
                    onClick = {
                        if (title.isNotBlank() && reason.isNotBlank()) {
                            onSubmit(title, category, reason, posterUrl, mediaUrl, providerId, providerName, rating, year, isMature, selectedTags)
                        }
                    },
                    enabled = title.isNotBlank() && reason.isNotBlank(),
                    modifier = Modifier
                        .weight(1.3f)
                        .height(44.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent)
                ) {
                    Text("Publish Pick", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun MemberDossierDialog(
    member: GuildMemberEntry,
    isSelf: Boolean,
    isFollowing: Boolean,
    showUserBadges: Boolean,
    showTrackerBadges: Boolean,
    accent: Color,
    onToggleFollow: () -> Unit,
    onDismiss: () -> Unit
) {
    var tab by remember { mutableStateOf("Stats") }
    val onAccent = computeOnAccent(accent)

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .clip(RoundedCornerShape(28.dp))
                .background(Color(0xF6101319))
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(28.dp))
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(member.accentHex.copy(alpha = 0.22f))
                        .border(2.dp, member.accentHex, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(member.handle.take(1).uppercase(), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(member.handle, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text("${member.title} · ${member.points} pts", color = Color.White.copy(alpha = 0.62f), fontSize = 12.sp)
                }
                if (!isSelf) {
                    Button(
                        onClick = onToggleFollow,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isFollowing) Color.White.copy(alpha = 0.14f) else accent,
                            contentColor = if (isFollowing) Color.White else onAccent
                        )
                    ) {
                        Icon(
                            imageVector = if (isFollowing) Icons.Rounded.PersonRemove else Icons.Rounded.PersonAdd,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(if (isFollowing) "Following" else "Follow", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (showUserBadges) {
                Spacer(Modifier.height(10.dp))
                KizakuUserBadgesRow(
                    roleId = member.roleId,
                    equippedBadgeIds = member.badgeIds,
                    badgeSize = 24.dp,
                    spacing = 6.dp,
                    showRolePill = true
                )
            }

            if (showTrackerBadges && (member.anilistHandle.isNotBlank() || member.malHandle.isNotBlank() || member.simklHandle.isNotBlank() || member.traktHandle.isNotBlank())) {
                Spacer(Modifier.height(10.dp))
                KizakuLinkedTrackersRow(
                    anilistHandle = member.anilistHandle,
                    malHandle = member.malHandle,
                    simklHandle = member.simklHandle,
                    traktHandle = member.traktHandle
                )
            }

            Spacer(Modifier.height(14.dp))
            AtelierSegmentedBar(
                options = listOf("Stats" to "Stats", "Overview" to "Overview", "Activity" to "Activity"),
                selected = tab,
                accent = accent,
                onSelect = { tab = it }
            )
            Spacer(Modifier.height(14.dp))

            when (tab) {
                "Stats" -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        DossierStatPair("Anime Completed", "${member.animeCount}", "Episodes Watched", "${member.episodesWatched}")
                        DossierStatPair("Watch Time", "${member.minutesWatched / 60} hrs", "Mean Anime Score", "${member.meanAnimeScore}")
                        DossierStatPair("Manga Read", "${member.mangaCount}", "Chapters Read", "${member.chaptersRead}")
                        DossierStatPair("Volumes Read", "${member.volumesRead}", "Mean Manga Score", "${member.meanMangaScore}")
                    }
                }
                "Overview" -> {
                    Text(
                        text = "${member.handle} has logged ${member.episodesWatched} anime episodes and ${member.chaptersRead} manga chapters across Kestrel sync trackers with an overall mean rating of ${(member.meanAnimeScore + member.meanMangaScore) / 2f}. Tap any badge above to inspect how it is earned.",
                        color = Color.White.copy(alpha = 0.80f),
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                }
                else -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        member.recentActivity.forEach { entry ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White.copy(alpha = 0.06f))
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Text(entry, color = Color.White.copy(alpha = 0.88f), fontSize = 12.5.sp)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) {
                    Text("Close", color = accent, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun CircleFormattingGuideDialog(
    accent: Color,
    onDismiss: () -> Unit
) {
    val rows = listOf(
        "**Bold Text**" to "Emphasize titles or key points",
        "*Italic Text*" to "Subtle commentary or tone",
        "||Hidden Spoiler||" to "Blurred tap-to-reveal spoiler block",
        "`Inline Code`" to "Highlight timestamps or episode numbers",
        "> Quoted Line" to "Quote dialogue or another member",
        "@MemberHandle" to "Mention a Circle member in a thread"
    )
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .clip(RoundedCornerShape(26.dp))
                .background(Color(0xF6101319))
                .border(1.dp, accent.copy(alpha = 0.30f), RoundedCornerShape(26.dp))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Text Formatting & Spoiler Guide", color = Color.White, fontSize = 17.5.sp, fontWeight = FontWeight.Bold)
            Text(
                text = "Use these shortcuts in Title Comments and Circle Pick pitches:",
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 12.sp
            )
            rows.forEach { (syntax, desc) ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.05f))
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                ) {
                    Text(syntax, color = accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text(desc, color = Color.White.copy(alpha = 0.72f), fontSize = 11.5.sp)
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) {
                    Text("Done", color = accent, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun CirclePrivacyDialog(
    accent: Color,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .clip(RoundedCornerShape(26.dp))
                .background(Color(0xF6101319))
                .border(1.dp, accent.copy(alpha = 0.30f), RoundedCornerShape(26.dp))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Circle Safety & Privacy", color = Color.White, fontSize = 17.5.sp, fontWeight = FontWeight.Bold)
            Text(
                text = "• All equipped Sigil Badges, Linked Tracker handles, Community Recommendations, votes, and discussion alert preferences are stored locally inside your Kestrel Vault and included when you create a Vault Snapshot.",
                color = Color.White.copy(alpha = 0.80f),
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
            Text(
                text = "• Wrap plot twists in ||spoiler tags|| so fellow members can tap to reveal at their own pace.",
                color = Color.White.copy(alpha = 0.80f),
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
            Text(
                text = "• Tapping any Linked Tracker chip opens the official AniList, MyAnimeList, Simkl, or Trakt profile page directly in your browser without sharing credentials.",
                color = Color.White.copy(alpha = 0.80f),
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) {
                    Text("Understood", color = accent, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun DossierStatPair(
    leftLabel: String,
    leftValue: String,
    rightLabel: String,
    rightValue: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White.copy(alpha = 0.05f))
                .padding(12.dp)
        ) {
            Text(leftLabel, color = Color.White.copy(alpha = 0.56f), fontSize = 11.sp)
            Spacer(Modifier.height(2.dp))
            Text(leftValue, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White.copy(alpha = 0.05f))
                .padding(12.dp)
        ) {
            Text(rightLabel, color = Color.White.copy(alpha = 0.56f), fontSize = 11.sp)
            Spacer(Modifier.height(2.dp))
            Text(rightValue, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}

