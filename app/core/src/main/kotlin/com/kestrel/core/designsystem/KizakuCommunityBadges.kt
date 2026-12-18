// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.core.designsystem

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class KizakuBadgeArt {
    ICON,
    KONOHA_SWIRL,
    AKATSUKI_CLOUD,
    SHARINGAN,
    RINNEGAN,
    UCHIHA_FAN,
    STRAW_HAT,
    GOJO_INFINITY,
    NEKO_SPIRIT,
    AZURE_DRAGON,
    ONI_MASK,
    VERIFIED_SKY,
    VERIFIED_GOLD_CROWN,
    VERIFIED_CYBER_FLAME,
    VERIFIED_SAKURA,
    VERIFIED_DIAMOND,
    VERIFIED_MECHA_WING,
    VERIFIED_SATURN,
    VERIFIED_PLAY_CROWN
}

/**
 * Shared Kizaku Circle User Role & Achievement Sigil Badge model.
 * Rendered across Profile Header, Circle Standings, Member Dossiers, Circle Picks, and Title Comments.
 */
data class KizakuUserBadge(
    val id: String,
    val codeLabel: String,
    val title: String,
    val tierLabel: String,
    val description: String,
    val unlockHint: String,
    val tint: Color,
    val secondaryTint: Color,
    val icon: ImageVector,
    val isRoleBadge: Boolean = false,
    val priority: Int = 50,
    val costPoints: Int = 0,
    val artVariant: KizakuBadgeArt = KizakuBadgeArt.ICON
)

object KizakuBadgeCatalog {
    val roleBadges: List<KizakuUserBadge> = listOf(
        KizakuUserBadge(
            id = "founder",
            codeLabel = "FOUNDER",
            title = "Circle Founder",
            tierLabel = "Founder Role",
            description = "Creator and founding steward of the Kizaku Circle ecosystem, guiding platform vision and community standards.",
            unlockHint = "Reserved for Kizaku Circle founders",
            tint = Color(0xFFFACC15),
            secondaryTint = Color(0xFFD97706),
            icon = Icons.Rounded.WorkspacePremium,
            isRoleBadge = true,
            priority = 100
        ),
        KizakuUserBadge(
            id = "architect",
            codeLabel = "ARCHITECT",
            title = "Kizaku Architect",
            tierLabel = "Core Maintainer",
            description = "Core contributor building streaming engines, Aura Glass layouts, and extension tooling for the Kizaku community.",
            unlockHint = "Awarded to core engineers & plugin authors",
            tint = Color(0xFFF59E0B),
            secondaryTint = Color(0xFFB45309),
            icon = Icons.Rounded.Code,
            isRoleBadge = true,
            priority = 95
        ),
        KizakuUserBadge(
            id = "lead_steward",
            codeLabel = "LEAD_STEWARD",
            title = "Lead Steward",
            tierLabel = "Senior Steward",
            description = "Senior Circle administrator overseeing curated shelves, community events, and member support.",
            unlockHint = "Appointed senior community steward",
            tint = Color(0xFF38BDF8),
            secondaryTint = Color(0xFF1D4ED8),
            icon = Icons.Rounded.AdminPanelSettings,
            isRoleBadge = true,
            priority = 90
        ),
        KizakuUserBadge(
            id = "warden",
            codeLabel = "WARDEN",
            title = "Circle Warden",
            tierLabel = "Discussion Moderator",
            description = "Trusted moderator who keeps episode discussions spoiler-safe, welcoming, and constructive.",
            unlockHint = "Appointed Circle discussion moderator",
            tint = Color(0xFFFB7185),
            secondaryTint = Color(0xFFBE123C),
            icon = Icons.Rounded.Shield,
            isRoleBadge = true,
            priority = 85
        ),
        KizakuUserBadge(
            id = "curator",
            codeLabel = "CURATOR",
            title = "Verified Curator",
            tierLabel = "Curator Role",
            description = "Recognized Circle member whose curated recommendations and reviews consistently guide fellow viewers.",
            unlockHint = "Active contributor in Circle Picks",
            tint = Color(0xFF34D399),
            secondaryTint = Color(0xFF047857),
            icon = Icons.Rounded.Verified,
            isRoleBadge = true,
            priority = 80
        )
    )

    val achievementBadges: List<KizakuUserBadge> = listOf(
        KizakuUserBadge(
            id = "pioneer",
            codeLabel = "PIONEER",
            title = "Early Pioneer",
            tierLabel = "Achievement Sigil",
            description = "Early adopter who joined Kizaku Craft & Engine and helped shape Aura Glass customization from the beginning.",
            unlockHint = "Joined during the Kizaku Aura Glass era",
            tint = Color(0xFFA78BFA),
            secondaryTint = Color(0xFF6D28D9),
            icon = Icons.Rounded.RocketLaunch,
            isRoleBadge = false,
            priority = 70
        ),
        KizakuUserBadge(
            id = "top_rank",
            codeLabel = "TOP_1_PERCENT",
            title = "Season Top 1%",
            tierLabel = "Standing Sigil",
            description = "Ranked among the highest-scoring watchers and readers on the seasonal Kizaku Circle Standings board.",
            unlockHint = "Reach Top 1% in Circle Standings",
            tint = Color(0xFFFDE047),
            secondaryTint = Color(0xFFCA8A04),
            icon = Icons.Rounded.EmojiEvents,
            isRoleBadge = false,
            priority = 75
        ),
        KizakuUserBadge(
            id = "archivist",
            codeLabel = "ARCHIVIST",
            title = "Vault Archivist",
            tierLabel = "Collection Sigil",
            description = "Dedicated collector maintaining a rich synced library across anime, manga, shows, and cloud snapshots.",
            unlockHint = "Curate 100+ titles or create a Vault Snapshot",
            tint = Color(0xFF2DD4BF),
            secondaryTint = Color(0xFF0F766E),
            icon = Icons.Rounded.CollectionsBookmark,
            isRoleBadge = false,
            priority = 65
        ),
        KizakuUserBadge(
            id = "linguist",
            codeLabel = "LINGUIST",
            title = "Subtitle Linguist",
            tierLabel = "Community Sigil",
            description = "Multilingual fan recognized for crafting clean translations, timing notes, and spoiler-free episode guides.",
            unlockHint = "Share multilingual notes or subtitle picks",
            tint = Color(0xFFF472B6),
            secondaryTint = Color(0xFFBE185D),
            icon = Icons.Rounded.Translate,
            isRoleBadge = false,
            priority = 60
        )
    )

    val threadAuthorBadge = KizakuUserBadge(
        id = "op",
        codeLabel = "OP",
        title = "Thread Author",
        tierLabel = "Discussion Marker",
        description = "Marks your own comment or recommendation entry inside this title's Circle discussion thread.",
        unlockHint = "Automatically displayed on your own posts",
        tint = Color(0xFF60A5FA),
        secondaryTint = Color(0xFF1D4ED8),
        icon = Icons.Rounded.AutoAwesome,
        isRoleBadge = false,
        priority = 110
    )

    val shopBadges: List<KizakuUserBadge> = listOf(
        KizakuUserBadge(
            id = "konoha_leaf",
            codeLabel = "LEAF_CREST",
            title = "Hidden Leaf Swirl",
            tierLabel = "Anime Emblem",
            description = "Spiraled shinobi crest forged in emerald wind chakra — unlockable in the Kizaku Badge Shop.",
            unlockHint = "Unlock for 30 Watching Points",
            tint = Color(0xFF4ADE80),
            secondaryTint = Color(0xFF15803D),
            icon = Icons.Rounded.AutoAwesome,
            priority = 68,
            costPoints = 30,
            artVariant = KizakuBadgeArt.KONOHA_SWIRL
        ),
        KizakuUserBadge(
            id = "crimson_cloud",
            codeLabel = "CRIMSON_CLOUD",
            title = "Akatsuki Dawn Cloud",
            tierLabel = "Anime Emblem",
            description = "Scarlet dusk cloud with silver rim worn by rogue nocturnal marathoners.",
            unlockHint = "Unlock for 30 Watching Points",
            tint = Color(0xFFEF4444),
            secondaryTint = Color(0xFF7F1D1D),
            icon = Icons.Rounded.AutoAwesome,
            priority = 69,
            costPoints = 30,
            artVariant = KizakuBadgeArt.AKATSUKI_CLOUD
        ),
        KizakuUserBadge(
            id = "crimson_iris",
            codeLabel = "TOMOE_EYE",
            title = "Scarlet Tomoe Iris",
            tierLabel = "Anime Emblem",
            description = "Three-tomoe crimson ocular crest symbolizing razor focus on every frame.",
            unlockHint = "Unlock for 30 Watching Points",
            tint = Color(0xFFF87171),
            secondaryTint = Color(0xFF991B1B),
            icon = Icons.Rounded.AutoAwesome,
            priority = 71,
            costPoints = 30,
            artVariant = KizakuBadgeArt.SHARINGAN
        ),
        KizakuUserBadge(
            id = "violet_ripple",
            codeLabel = "RIPPLE_EYE",
            title = "Six-Ring Rinne",
            tierLabel = "Anime Emblem",
            description = "Concentric amethyst wave sigil resonating across every dimension of your watchlist.",
            unlockHint = "Unlock for 30 Watching Points",
            tint = Color(0xFFC084FC),
            secondaryTint = Color(0xFF6B21A8),
            icon = Icons.Rounded.AutoAwesome,
            priority = 70,
            costPoints = 30,
            artVariant = KizakuBadgeArt.RINNEGAN
        ),
        KizakuUserBadge(
            id = "war_fan_crest",
            codeLabel = "FLAME_FAN",
            title = "Crimson War Fan",
            tierLabel = "Anime Emblem",
            description = "Dual-tone clan war fan symbolizing storied anime battles and timeless classics.",
            unlockHint = "Unlock for 30 Watching Points",
            tint = Color(0xFFFB7185),
            secondaryTint = Color(0xFF881337),
            icon = Icons.Rounded.AutoAwesome,
            priority = 64,
            costPoints = 30,
            artVariant = KizakuBadgeArt.UCHIHA_FAN
        ),
        KizakuUserBadge(
            id = "grand_line_hat",
            codeLabel = "VOYAGER_HAT",
            title = "Sunlit Straw Hat",
            tierLabel = "Anime Emblem",
            description = "Golden horizon straw hat with a crimson band for fearless long-runner navigators.",
            unlockHint = "Unlock for 30 Watching Points",
            tint = Color(0xFFFACC15),
            secondaryTint = Color(0xFFB45309),
            icon = Icons.Rounded.AutoAwesome,
            priority = 67,
            costPoints = 30,
            artVariant = KizakuBadgeArt.STRAW_HAT
        ),
        KizakuUserBadge(
            id = "limitless_void",
            codeLabel = "LIMITLESS",
            title = "Azure Limitless Six",
            tierLabel = "Anime Emblem",
            description = "Luminous infinity loop sigil charged with sapphire hollow-blue brilliance.",
            unlockHint = "Unlock for 30 Watching Points",
            tint = Color(0xFF38BDF8),
            secondaryTint = Color(0xFF1E3A8A),
            icon = Icons.Rounded.AutoAwesome,
            priority = 72,
            costPoints = 30,
            artVariant = KizakuBadgeArt.GOJO_INFINITY
        ),
        KizakuUserBadge(
            id = "neko_spirit",
            codeLabel = "NEKO_MASK",
            title = "Astral Neko Spirit",
            tierLabel = "Anime Emblem",
            description = "Playful fox-cat spirit silhouette with neon teal whiskers for slice-of-life connoisseurs.",
            unlockHint = "Unlock for 30 Watching Points",
            tint = Color(0xFF2DD4BF),
            secondaryTint = Color(0xFF115E59),
            icon = Icons.Rounded.AutoAwesome,
            priority = 63,
            costPoints = 30,
            artVariant = KizakuBadgeArt.NEKO_SPIRIT
        ),
        KizakuUserBadge(
            id = "azure_dragon",
            codeLabel = "SEIRYU_CREST",
            title = "Celestial Dragon Seal",
            tierLabel = "Anime Emblem",
            description = "Sinuous azure dragon emblem coiled around an amber pearl of endurance.",
            unlockHint = "Unlock for 30 Watching Points",
            tint = Color(0xFF60A5FA),
            secondaryTint = Color(0xFF1D4ED8),
            icon = Icons.Rounded.AutoAwesome,
            priority = 66,
            costPoints = 30,
            artVariant = KizakuBadgeArt.AZURE_DRAGON
        ),
        KizakuUserBadge(
            id = "oni_visage",
            codeLabel = "ONI_MASK",
            title = "Crimson Oni Mask",
            tierLabel = "Anime Emblem",
            description = "Fierce horned festival mask crafted for dark fantasy and seinen devotees.",
            unlockHint = "Unlock for 30 Watching Points",
            tint = Color(0xFFF97316),
            secondaryTint = Color(0xFF7C2D12),
            icon = Icons.Rounded.AutoAwesome,
            priority = 65,
            costPoints = 30,
            artVariant = KizakuBadgeArt.ONI_MASK
        ),
        KizakuUserBadge(
            id = "verified_sky",
            codeLabel = "VERIFIED_BLUE",
            title = "Sky Verified Check",
            tierLabel = "Verified Badge",
            description = "Crisp sky-blue scalloped verification check recognized across Kizaku Community.",
            unlockHint = "Unlock for 30 Watching Points",
            tint = Color(0xFF38BDF8),
            secondaryTint = Color(0xFF0284C7),
            icon = Icons.Rounded.Verified,
            priority = 76,
            costPoints = 30,
            artVariant = KizakuBadgeArt.VERIFIED_SKY
        ),
        KizakuUserBadge(
            id = "verified_gold_crown",
            codeLabel = "CROWN_CHECK",
            title = "Royal Gold Check",
            tierLabel = "Verified Badge",
            description = "Gilded sovereign seal crowned with three royal spires and an engraved check.",
            unlockHint = "Unlock for 30 Watching Points",
            tint = Color(0xFFFDE047),
            secondaryTint = Color(0xFFA16207),
            icon = Icons.Rounded.Verified,
            priority = 79,
            costPoints = 30,
            artVariant = KizakuBadgeArt.VERIFIED_GOLD_CROWN
        ),
        KizakuUserBadge(
            id = "verified_cyber_flame",
            codeLabel = "CYBER_CHECK",
            title = "Neon Glitch Check",
            tierLabel = "Verified Badge",
            description = "Cyberpunk cyan-magenta prism seal for nocturnal binge streamers.",
            unlockHint = "Unlock for 30 Watching Points",
            tint = Color(0xFF22D3EE),
            secondaryTint = Color(0xFFEC4899),
            icon = Icons.Rounded.Verified,
            priority = 77,
            costPoints = 30,
            artVariant = KizakuBadgeArt.VERIFIED_CYBER_FLAME
        ),
        KizakuUserBadge(
            id = "verified_sakura",
            codeLabel = "SAKURA_CHECK",
            title = "Sakura Petal Check",
            tierLabel = "Verified Badge",
            description = "Blossom-pink five-petal seal centered with an ivory verification checkmark.",
            unlockHint = "Unlock for 30 Watching Points",
            tint = Color(0xFFF472B6),
            secondaryTint = Color(0xFFBE185D),
            icon = Icons.Rounded.Verified,
            priority = 74,
            costPoints = 30,
            artVariant = KizakuBadgeArt.VERIFIED_SAKURA
        ),
        KizakuUserBadge(
            id = "verified_diamond",
            codeLabel = "PRISM_DIAMOND",
            title = "Ice Diamond Check",
            tierLabel = "Verified Badge",
            description = "Crystalline hexagonal diamond seal gleaming with glacier-blue highlights.",
            unlockHint = "Unlock for 30 Watching Points",
            tint = Color(0xFF67E8F9),
            secondaryTint = Color(0xFF0E7490),
            icon = Icons.Rounded.Verified,
            priority = 78,
            costPoints = 30,
            artVariant = KizakuBadgeArt.VERIFIED_DIAMOND
        ),
        KizakuUserBadge(
            id = "verified_mecha_wing",
            codeLabel = "MECHA_WING",
            title = "Winged Pilot Check",
            tierLabel = "Verified Badge",
            description = "Dual-winged orbital insignia awarded to seasoned mecha & sci-fi curators.",
            unlockHint = "Unlock for 30 Watching Points",
            tint = Color(0xFFA78BFA),
            secondaryTint = Color(0xFF4C1D95),
            icon = Icons.Rounded.Verified,
            priority = 73,
            costPoints = 30,
            artVariant = KizakuBadgeArt.VERIFIED_MECHA_WING
        ),
        KizakuUserBadge(
            id = "verified_saturn",
            codeLabel = "ORBIT_CHECK",
            title = "Astral Orbit Check",
            tierLabel = "Verified Badge",
            description = "Ringed planetary medallion with tilted orbital arc around a crisp checkmark.",
            unlockHint = "Unlock for 30 Watching Points",
            tint = Color(0xFF34D399),
            secondaryTint = Color(0xFF065F46),
            icon = Icons.Rounded.Verified,
            priority = 74,
            costPoints = 30,
            artVariant = KizakuBadgeArt.VERIFIED_SATURN
        ),
        KizakuUserBadge(
            id = "verified_play_crown",
            codeLabel = "STREAM_STAR",
            title = "Starlight Play Seal",
            tierLabel = "Verified Badge",
            description = "Cinema play-star crest framed by starburst rays for active episode reviewers.",
            unlockHint = "Unlock for 30 Watching Points",
            tint = Color(0xFFFB923C),
            secondaryTint = Color(0xFF9A3412),
            icon = Icons.Rounded.Verified,
            priority = 75,
            costPoints = 30,
            artVariant = KizakuBadgeArt.VERIFIED_PLAY_CROWN
        )
    )

    val allEquippableSigils: List<KizakuUserBadge> = achievementBadges + shopBadges + roleBadges

    fun findById(id: String?): KizakuUserBadge? {
        if (id.isNullOrBlank()) return null
        if (id.equals("op", ignoreCase = true)) return threadAuthorBadge
        return (roleBadges + achievementBadges + shopBadges).firstOrNull { it.id.equals(id, ignoreCase = true) }
    }

    fun resolveForMember(
        roleId: String?,
        equippedBadgeIds: List<String>,
        isOp: Boolean = false
    ): List<KizakuUserBadge> {
        val result = linkedMapOf<String, KizakuUserBadge>()
        if (isOp) result[threadAuthorBadge.id] = threadAuthorBadge
        findById(roleId)?.let { result[it.id] = it }
        equippedBadgeIds.forEach { badgeId ->
            findById(badgeId)?.let { result[it.id] = it }
        }
        return result.values.sortedByDescending { it.priority }
    }
}

/**
 * Compact row of glowing Kizaku User Role & Achievement Sigil medallions.
 * Tapping any medallion opens the Aura Glass [KizakuBadgeDetailDialog].
 */
@Composable
fun KizakuUserBadgesRow(
    roleId: String?,
    equippedBadgeIds: List<String>,
    modifier: Modifier = Modifier,
    isOp: Boolean = false,
    badgeSize: Dp = 22.dp,
    spacing: Dp = 5.dp,
    interactive: Boolean = true,
    showRolePill: Boolean = false
) {
    val badges = remember(roleId, equippedBadgeIds, isOp) {
        KizakuBadgeCatalog.resolveForMember(
            roleId = roleId,
            equippedBadgeIds = equippedBadgeIds,
            isOp = isOp
        )
    }
    if (badges.isEmpty()) return

    var inspectedBadge by remember { mutableStateOf<KizakuUserBadge?>(null) }

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(spacing),
        verticalAlignment = Alignment.CenterVertically
    ) {
        badges.forEach { badge ->
            if (showRolePill && badge.isRoleBadge) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(badge.tint.copy(alpha = 0.16f))
                        .border(1.dp, badge.tint.copy(alpha = 0.48f), RoundedCornerShape(8.dp))
                        .then(
                            if (interactive) Modifier.clickable { inspectedBadge = badge } else Modifier
                        )
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = badge.icon,
                        contentDescription = badge.title,
                        tint = badge.tint,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = badge.title,
                        color = badge.tint,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                KizakuSigilMedallion(
                    badge = badge,
                    size = badgeSize,
                    onClick = if (interactive) {
                        { inspectedBadge = badge }
                    } else null
                )
            }
        }
    }

    inspectedBadge?.let { active ->
        KizakuBadgeDetailDialog(
            badge = active,
            onDismiss = { inspectedBadge = null }
        )
    }
}

@Composable
fun KizakuSigilMedallion(
    badge: KizakuUserBadge,
    size: Dp = 22.dp,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    listOf(
                        badge.tint.copy(alpha = 0.28f),
                        badge.secondaryTint.copy(alpha = 0.22f)
                    )
                )
            )
            .border(1.dp, badge.tint.copy(alpha = 0.65f), CircleShape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        if (badge.artVariant == KizakuBadgeArt.ICON) {
            Icon(
                imageVector = badge.icon,
                contentDescription = badge.title,
                tint = badge.tint,
                modifier = Modifier.size(size * 0.60f)
            )
        } else {
            KizakuBadgeCanvasArt(
                badge = badge,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(size * 0.14f)
            )
        }
    }
}

@Composable
fun KizakuBadgeCanvasArt(
    badge: KizakuUserBadge,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val r = size.minDimension * 0.5f
        val cx = w / 2f
        val cy = h / 2f
        val primary = badge.tint
        val secondary = badge.secondaryTint
        val strokeW = (size.minDimension * 0.11f).coerceAtLeast(1.4f)

        fun DrawScope.drawCheckmark(color: Color, scale: Float = 1f) {
            val path = Path().apply {
                moveTo(cx - r * 0.40f * scale, cy + r * 0.04f * scale)
                lineTo(cx - r * 0.08f * scale, cy + r * 0.36f * scale)
                lineTo(cx + r * 0.46f * scale, cy - r * 0.30f * scale)
            }
            drawPath(
                path = path,
                color = color,
                style = Stroke(width = strokeW * 1.15f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        when (badge.artVariant) {
            KizakuBadgeArt.ICON -> Unit
            KizakuBadgeArt.KONOHA_SWIRL -> {
                val spiral = Path()
                val turns = 2.1f
                val steps = 36
                for (i in 0..steps) {
                    val t = i / steps.toFloat()
                    val ang = t * turns * 2f * PI.toFloat() - 0.5f
                    val rad = t * r * 0.82f
                    val px = cx + cos(ang) * rad
                    val py = cy + sin(ang) * rad
                    if (i == 0) spiral.moveTo(px, py) else spiral.lineTo(px, py)
                }
                spiral.lineTo(cx + r * 0.92f, cy - r * 0.12f)
                drawPath(spiral, primary, style = Stroke(strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round))
                val tail = Path().apply {
                    moveTo(cx - r * 0.62f, cy + r * 0.52f)
                    lineTo(cx - r * 0.88f, cy + r * 0.80f)
                }
                drawPath(tail, secondary, style = Stroke(strokeW, cap = StrokeCap.Round))
            }
            KizakuBadgeArt.AKATSUKI_CLOUD -> {
                val cloud = Path().apply {
                    moveTo(cx - r * 0.72f, cy + r * 0.25f)
                    cubicTo(cx - r * 0.90f, cy - r * 0.22f, cx - r * 0.35f, cy - r * 0.52f, cx - r * 0.06f, cy - r * 0.24f)
                    cubicTo(cx + r * 0.18f, cy - r * 0.65f, cx + r * 0.85f, cy - r * 0.35f, cx + r * 0.74f, cy + r * 0.24f)
                    cubicTo(cx + r * 0.86f, cy + r * 0.45f, cx + r * 0.32f, cy + r * 0.52f, cx, cy + r * 0.38f)
                    cubicTo(cx - r * 0.32f, cy + r * 0.54f, cx - r * 0.78f, cy + r * 0.44f, cx - r * 0.72f, cy + r * 0.25f)
                    close()
                }
                drawPath(cloud, primary)
                drawPath(cloud, Color.White.copy(alpha = 0.82f), style = Stroke(strokeW * 0.7f))
            }
            KizakuBadgeArt.SHARINGAN -> {
                drawCircle(primary, radius = r * 0.90f, style = Stroke(strokeW))
                drawCircle(primary.copy(alpha = 0.85f), radius = r * 0.52f, style = Stroke(strokeW * 0.7f))
                drawCircle(Color.White, radius = r * 0.18f)
                for (k in 0 until 3) {
                    val ang = (k * 120f - 90f) * PI.toFloat() / 180f
                    drawCircle(
                        color = Color.White,
                        radius = r * 0.14f,
                        center = Offset(cx + cos(ang) * r * 0.52f, cy + sin(ang) * r * 0.52f)
                    )
                }
            }
            KizakuBadgeArt.RINNEGAN -> {
                listOf(0.92f, 0.66f, 0.40f).forEachIndexed { idx, frac ->
                    drawCircle(
                        color = if (idx == 0) primary else Color.White.copy(alpha = 0.85f),
                        radius = r * frac,
                        style = Stroke(strokeW * 0.78f)
                    )
                }
                drawCircle(primary, radius = r * 0.15f)
            }
            KizakuBadgeArt.UCHIHA_FAN -> {
                drawArc(
                    color = primary,
                    startAngle = 190f,
                    sweepAngle = 160f,
                    useCenter = true,
                    topLeft = Offset(cx - r * 0.76f, cy - r * 0.84f),
                    size = Size(r * 1.52f, r * 1.32f)
                )
                drawArc(
                    color = Color.White,
                    startAngle = 10f,
                    sweepAngle = 160f,
                    useCenter = true,
                    topLeft = Offset(cx - r * 0.76f, cy - r * 0.52f),
                    size = Size(r * 1.52f, r * 1.05f)
                )
                drawLine(
                    color = secondary,
                    start = Offset(cx, cy + r * 0.30f),
                    end = Offset(cx, cy + r * 0.92f),
                    strokeWidth = strokeW * 1.2f,
                    cap = StrokeCap.Round
                )
            }
            KizakuBadgeArt.STRAW_HAT -> {
                drawArc(
                    color = primary,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(cx - r * 0.56f, cy - r * 0.56f),
                    size = Size(r * 1.12f, r * 0.90f)
                )
                drawLine(
                    color = Color(0xFFEF4444),
                    start = Offset(cx - r * 0.55f, cy - r * 0.08f),
                    end = Offset(cx + r * 0.55f, cy - r * 0.08f),
                    strokeWidth = strokeW * 1.25f,
                    cap = StrokeCap.Round
                )
                drawOval(
                    color = primary,
                    topLeft = Offset(cx - r * 0.94f, cy - r * 0.02f),
                    size = Size(r * 1.88f, r * 0.40f)
                )
            }
            KizakuBadgeArt.GOJO_INFINITY -> {
                val loop = Path().apply {
                    moveTo(cx, cy)
                    cubicTo(cx - r * 0.38f, cy - r * 0.58f, cx - r * 0.94f, cy - r * 0.36f, cx - r * 0.86f, cy)
                    cubicTo(cx - r * 0.94f, cy + r * 0.36f, cx - r * 0.38f, cy + r * 0.58f, cx, cy)
                    cubicTo(cx + r * 0.38f, cy - r * 0.58f, cx + r * 0.94f, cy - r * 0.36f, cx + r * 0.86f, cy)
                    cubicTo(cx + r * 0.94f, cy + r * 0.36f, cx + r * 0.38f, cy + r * 0.58f, cx, cy)
                }
                drawPath(loop, primary, style = Stroke(strokeW * 1.15f, cap = StrokeCap.Round))
                drawCircle(Color.White, radius = r * 0.14f, center = Offset(cx - r * 0.48f, cy))
                drawCircle(Color(0xFFF472B6), radius = r * 0.14f, center = Offset(cx + r * 0.48f, cy))
            }
            KizakuBadgeArt.NEKO_SPIRIT -> {
                val head = Path().apply {
                    moveTo(cx - r * 0.68f, cy - r * 0.15f)
                    lineTo(cx - r * 0.68f, cy - r * 0.78f)
                    lineTo(cx - r * 0.22f, cy - r * 0.44f)
                    lineTo(cx + r * 0.22f, cy - r * 0.44f)
                    lineTo(cx + r * 0.68f, cy - r * 0.78f)
                    lineTo(cx + r * 0.68f, cy - r * 0.15f)
                    cubicTo(cx + r * 0.74f, cy + r * 0.52f, cx + r * 0.34f, cy + r * 0.76f, cx, cy + r * 0.76f)
                    cubicTo(cx - r * 0.34f, cy + r * 0.76f, cx - r * 0.74f, cy + r * 0.52f, cx - r * 0.68f, cy - r * 0.15f)
                    close()
                }
                drawPath(head, primary, style = Stroke(strokeW, join = StrokeJoin.Round))
                drawCircle(Color.White, r * 0.10f, Offset(cx - r * 0.26f, cy + r * 0.05f))
                drawCircle(Color.White, r * 0.10f, Offset(cx + r * 0.26f, cy + r * 0.05f))
            }
            KizakuBadgeArt.AZURE_DRAGON -> {
                val dragonArc = Path().apply {
                    moveTo(cx - r * 0.65f, cy + r * 0.52f)
                    cubicTo(cx - r * 0.90f, cy - r * 0.40f, cx + r * 0.30f, cy - r * 0.96f, cx + r * 0.76f, cy - r * 0.20f)
                    cubicTo(cx + r * 0.95f, cy + r * 0.30f, cx + r * 0.22f, cy + r * 0.84f, cx - r * 0.18f, cy + r * 0.40f)
                }
                drawPath(dragonArc, primary, style = Stroke(strokeW * 1.3f, cap = StrokeCap.Round))
                drawCircle(Color(0xFFFACC15), radius = r * 0.20f, center = Offset(cx, cy + r * 0.06f))
            }
            KizakuBadgeArt.ONI_MASK -> {
                val hornL = Path().apply {
                    moveTo(cx - r * 0.46f, cy - r * 0.30f)
                    lineTo(cx - r * 0.64f, cy - r * 0.86f)
                    lineTo(cx - r * 0.20f, cy - r * 0.48f)
                    close()
                }
                val hornR = Path().apply {
                    moveTo(cx + r * 0.46f, cy - r * 0.30f)
                    lineTo(cx + r * 0.64f, cy - r * 0.86f)
                    lineTo(cx + r * 0.20f, cy - r * 0.48f)
                    close()
                }
                drawPath(hornL, Color(0xFFFDE047))
                drawPath(hornR, Color(0xFFFDE047))
                drawOval(primary, topLeft = Offset(cx - r * 0.64f, cy - r * 0.46f), size = Size(r * 1.28f, r * 1.18f))
                drawLine(Color.White, Offset(cx - r * 0.36f, cy - r * 0.05f), Offset(cx - r * 0.14f, cy + r * 0.05f), strokeW)
                drawLine(Color.White, Offset(cx + r * 0.36f, cy - r * 0.05f), Offset(cx + r * 0.14f, cy + r * 0.05f), strokeW)
            }
            KizakuBadgeArt.VERIFIED_SKY -> {
                drawCircle(primary, radius = r * 0.88f)
                drawCircle(Color.White.copy(alpha = 0.45f), radius = r * 0.88f, style = Stroke(strokeW * 0.6f))
                drawCheckmark(Color.White, scale = 0.92f)
            }
            KizakuBadgeArt.VERIFIED_GOLD_CROWN -> {
                val crown = Path().apply {
                    moveTo(cx - r * 0.62f, cy - r * 0.36f)
                    lineTo(cx - r * 0.56f, cy - r * 0.82f)
                    lineTo(cx - r * 0.22f, cy - r * 0.52f)
                    lineTo(cx, cy - r * 0.90f)
                    lineTo(cx + r * 0.22f, cy - r * 0.52f)
                    lineTo(cx + r * 0.56f, cy - r * 0.82f)
                    lineTo(cx + r * 0.62f, cy - r * 0.36f)
                    close()
                }
                drawPath(crown, primary)
                drawCircle(secondary, radius = r * 0.62f, center = Offset(cx, cy + r * 0.16f))
                drawCircle(primary, radius = r * 0.62f, center = Offset(cx, cy + r * 0.16f), style = Stroke(strokeW * 0.8f))
                val cPath = Path().apply {
                    moveTo(cx - r * 0.28f, cy + r * 0.18f)
                    lineTo(cx - r * 0.04f, cy + r * 0.40f)
                    lineTo(cx + r * 0.32f, cy - r * 0.06f)
                }
                drawPath(cPath, Color.White, style = Stroke(strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            KizakuBadgeArt.VERIFIED_CYBER_FLAME -> {
                val hex = Path()
                for (i in 0 until 6) {
                    val ang = (i * 60f - 30f) * PI.toFloat() / 180f
                    val px = cx + cos(ang) * r * 0.90f
                    val py = cy + sin(ang) * r * 0.90f
                    if (i == 0) hex.moveTo(px, py) else hex.lineTo(px, py)
                }
                hex.close()
                drawPath(hex, Brush.linearGradient(listOf(primary, secondary)))
                drawCheckmark(Color.White, scale = 0.88f)
            }
            KizakuBadgeArt.VERIFIED_SAKURA -> {
                for (i in 0 until 5) {
                    val ang = (i * 72f - 90f) * PI.toFloat() / 180f
                    drawCircle(
                        color = primary.copy(alpha = 0.88f),
                        radius = r * 0.42f,
                        center = Offset(cx + cos(ang) * r * 0.44f, cy + sin(ang) * r * 0.44f)
                    )
                }
                drawCircle(secondary, radius = r * 0.42f)
                drawCheckmark(Color.White, scale = 0.76f)
            }
            KizakuBadgeArt.VERIFIED_DIAMOND -> {
                val diamond = Path().apply {
                    moveTo(cx, cy - r * 0.92f)
                    lineTo(cx + r * 0.84f, cy)
                    lineTo(cx, cy + r * 0.92f)
                    lineTo(cx - r * 0.84f, cy)
                    close()
                }
                drawPath(diamond, Brush.linearGradient(listOf(primary, secondary)))
                drawPath(diamond, Color.White.copy(alpha = 0.65f), style = Stroke(strokeW * 0.65f))
                drawCheckmark(Color.White, scale = 0.80f)
            }
            KizakuBadgeArt.VERIFIED_MECHA_WING -> {
                val wings = Path().apply {
                    moveTo(cx - r * 0.25f, cy)
                    lineTo(cx - r * 0.95f, cy - r * 0.56f)
                    lineTo(cx - r * 0.72f, cy + r * 0.22f)
                    lineTo(cx, cy + r * 0.40f)
                    lineTo(cx + r * 0.72f, cy + r * 0.22f)
                    lineTo(cx + r * 0.95f, cy - r * 0.56f)
                    lineTo(cx + r * 0.25f, cy)
                    close()
                }
                drawPath(wings, primary.copy(alpha = 0.78f))
                drawCircle(secondary, radius = r * 0.48f)
                drawCheckmark(Color.White, scale = 0.76f)
            }
            KizakuBadgeArt.VERIFIED_SATURN -> {
                drawCircle(primary, radius = r * 0.54f)
                drawOval(
                    color = Color.White.copy(alpha = 0.88f),
                    topLeft = Offset(cx - r * 0.94f, cy - r * 0.24f),
                    size = Size(r * 1.88f, r * 0.48f),
                    style = Stroke(strokeW * 0.85f)
                )
                drawCheckmark(secondary, scale = 0.72f)
            }
            KizakuBadgeArt.VERIFIED_PLAY_CROWN -> {
                drawCircle(primary, radius = r * 0.82f, style = Stroke(strokeW * 0.9f))
                val tri = Path().apply {
                    moveTo(cx - r * 0.30f, cy - r * 0.42f)
                    lineTo(cx + r * 0.48f, cy)
                    lineTo(cx - r * 0.30f, cy + r * 0.42f)
                    close()
                }
                drawPath(tri, Color.White)
            }
        }
    }
}

/**
 * Frosted Aura Glass modal inspecting a tapped Kizaku Sigil Badge (emblem, title, uppercase ID pill,
 * unlock hint, and full description).
 */
@Composable
fun KizakuBadgeDetailDialog(
    badge: KizakuUserBadge,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .clip(RoundedCornerShape(26.dp))
                .background(Color(0xF510141C))
                .border(1.dp, badge.tint.copy(alpha = 0.34f), RoundedCornerShape(26.dp))
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                badge.tint.copy(alpha = 0.30f),
                                badge.secondaryTint.copy(alpha = 0.12f)
                            )
                        )
                    )
                    .border(2.dp, badge.tint.copy(alpha = 0.72f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (badge.artVariant == KizakuBadgeArt.ICON) {
                    Icon(
                        imageVector = badge.icon,
                        contentDescription = badge.title,
                        tint = badge.tint,
                        modifier = Modifier.size(38.dp)
                    )
                } else {
                    KizakuBadgeCanvasArt(
                        badge = badge,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = badge.title,
                color = Color.White,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(8.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(badge.tint.copy(alpha = 0.16f))
                        .border(1.dp, badge.tint.copy(alpha = 0.42f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = badge.codeLabel,
                        color = badge.tint,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = badge.tierLabel,
                        color = Color.White.copy(alpha = 0.76f),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = badge.description,
                color = Color.White.copy(alpha = 0.82f),
                fontSize = 13.5.sp,
                lineHeight = 19.sp,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.05f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = badge.unlockHint,
                    color = Color.White.copy(alpha = 0.60f),
                    fontSize = 11.5.sp,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(Modifier.height(18.dp))

            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = badge.tint,
                    contentColor = Color(0xFF0A0D12)
                )
            ) {
                Text("Got it", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        }
    }
}

private data class LinkedTrackerBadgeEntry(
    val shortCode: String,
    val serviceName: String,
    val handle: String,
    val profileUrl: String,
    val accent: Color
)

/**
 * Compact bordered Linked Tracker Chips (AL / MAL / SIMKL / TRK).
 * Tapping any chip launches the member's external tracker profile in the browser.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KizakuLinkedTrackersRow(
    anilistHandle: String = "",
    malHandle: String = "",
    simklHandle: String = "",
    traktHandle: String = "",
    modifier: Modifier = Modifier,
    interactive: Boolean = true,
    compact: Boolean = false
) {
    val context = LocalContext.current
    val entries = remember(anilistHandle, malHandle, simklHandle, traktHandle) {
        buildList {
            val al = anilistHandle.trim().removePrefix("@")
            if (al.isNotBlank()) {
                add(LinkedTrackerBadgeEntry("AL", "AniList", al, "https://anilist.co/user/$al", Color(0xFF02A9FF)))
            }
            val mal = malHandle.trim().removePrefix("@")
            if (mal.isNotBlank()) {
                add(LinkedTrackerBadgeEntry("MAL", "MyAnimeList", mal, "https://myanimelist.net/profile/$mal", Color(0xFF4C75D6)))
            }
            val simkl = simklHandle.trim().removePrefix("@")
            if (simkl.isNotBlank()) {
                add(LinkedTrackerBadgeEntry("SIMKL", "Simkl", simkl, "https://simkl.com/$simkl", Color(0xFFFFAE19)))
            }
            val trk = traktHandle.trim().removePrefix("@")
            if (trk.isNotBlank()) {
                add(LinkedTrackerBadgeEntry("TRK", "Trakt", trk, "https://trakt.tv/users/$trk", Color(0xFFED1C24)))
            }
        }
    }
    if (entries.isEmpty()) return

    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        entries.forEach { entry ->
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(entry.accent.copy(alpha = 0.14f))
                    .border(1.dp, entry.accent.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                    .then(
                        if (interactive) {
                            Modifier.clickable {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(entry.profileUrl))
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }.onFailure {
                                    Toast.makeText(context, "Could not open ${entry.serviceName}", Toast.LENGTH_SHORT).show()
                                }
                            }
                        } else Modifier
                    )
                    .padding(horizontal = if (compact) 6.dp else 8.dp, vertical = if (compact) 2.5.dp else 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = entry.shortCode,
                    color = entry.accent,
                    fontSize = if (compact) 9.5.sp else 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.4.sp
                )
                if (!compact) {
                    Text(
                        text = entry.handle,
                        color = Color.White.copy(alpha = 0.86f),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Icon(
                        imageVector = Icons.Rounded.OpenInNew,
                        contentDescription = "Open ${entry.serviceName}",
                        tint = entry.accent.copy(alpha = 0.85f),
                        modifier = Modifier.size(10.dp)
                    )
                }
            }
        }
    }
}

