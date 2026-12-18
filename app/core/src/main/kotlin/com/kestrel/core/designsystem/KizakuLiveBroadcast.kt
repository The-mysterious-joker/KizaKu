// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.core.designsystem

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kestrel.core.preferences.CircleRecommendationRecord
import com.kestrel.core.preferences.KestrelAtelierStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.CacheControl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

/**
 * Schema for `live_broadcast.json` hosted in the owner's GitHub repository (`1mjoker/Kestrel`).
 * Only the repository owner can edit this file on GitHub; all app users receive updates live
 * on app launch and whenever returning to Home without needing to install a new APK.
 */
@Serializable
data class KizakuLiveSignalPayload(
    val id: String = "",
    val enabled: Boolean = false,
    val title: String = "Message from Kestrel Dev",
    val tag: String = "LIVE",
    val message: String = "",
    val telegramUrl: String = "",
    val telegramLabel: String = "Join Telegram",
    val discordUrl: String = "",
    val discordLabel: String = "Join Discord",
    val actionLabel: String = "",
    val actionUrl: String = "",
    val autoHideSeconds: Int = 10,
    val repeatOnHomeReturn: Boolean = true
) {
    /** Unique signature so editing either `id` or `message` on GitHub immediately re-surfaces to all users. */
    fun contentFingerprint(): String = "${id.trim()}|${message.trim().hashCode()}|${telegramUrl.trim()}|${discordUrl.trim()}"
}

data class KizakuLiveSignalUiState(
    val payload: KizakuLiveSignalPayload? = null,
    val dismissedFingerprint: String = "",
    val fetchEpoch: Int = 0
) {
    val activeBroadcast: KizakuLiveSignalPayload?
        get() {
            val p = payload ?: return null
            if (!p.enabled || p.message.isBlank()) return null
            if (dismissedFingerprint == p.contentFingerprint()) return null
            return p
        }
}

/**
 * Owner-controlled GitHub Live Signal manager.
 * Fetches `live_broadcast.json` directly from GitHub (`1mjoker/Kestrel` main branch) with
 * jsDelivr CDN fallback and cache-busting so owner edits go live immediately for every user.
 */
object KizakuLiveSignalStore {
    private const val PREFS_NAME = "kestrel_live_signal_prefs"
    private const val KEY_DISMISSED_FP = "dismissed_fingerprint"
    private const val KEY_CACHED_JSON = "cached_live_signal_json"

    private const val GITHUB_RAW_URL =
        "https://raw.githubusercontent.com/1mjoker/Kestrel/main/live_broadcast.json"
    private const val JSDELIVR_FALLBACK_URL =
        "https://cdn.jsdelivr.net/gh/1mjoker/Kestrel@main/live_broadcast.json"

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(7, TimeUnit.SECONDS)
            .readTimeout(9, TimeUnit.SECONDS)
            .build()
    }

    @Volatile
    private var lastNetworkFetchMs: Long = 0L

    private val _state = MutableStateFlow(KizakuLiveSignalUiState())
    val state: StateFlow<KizakuLiveSignalUiState> = _state.asStateFlow()

    fun loadCached(context: Context) {
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val dismissed = sp.getString(KEY_DISMISSED_FP, "").orEmpty()
        val cachedRaw = sp.getString(KEY_CACHED_JSON, null)
        val cachedPayload = cachedRaw?.let {
            runCatching { json.decodeFromString<KizakuLiveSignalPayload>(it) }.getOrNull()
        }
        _state.value = _state.value.copy(
            payload = _state.value.payload ?: cachedPayload,
            dismissedFingerprint = dismissed
        )
    }

    suspend fun refreshFromGithub(context: Context, force: Boolean = false) {
        loadCached(context)
        val now = System.currentTimeMillis()
        if (!force && (now - lastNetworkFetchMs) < 18_000L && _state.value.payload != null) {
            return
        }
        lastNetworkFetchMs = now

        val fetchedRaw = withContext(Dispatchers.IO) {
            fetchUrlText("$GITHUB_RAW_URL?t=$now")
                ?: fetchUrlText("$JSDELIVR_FALLBACK_URL?t=$now")
        } ?: return

        val parsed = runCatching {
            json.decodeFromString<KizakuLiveSignalPayload>(fetchedRaw)
        }.getOrNull() ?: return

        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        sp.edit().putString(KEY_CACHED_JSON, fetchedRaw).apply()

        _state.value = _state.value.copy(
            payload = parsed,
            fetchEpoch = _state.value.fetchEpoch + 1
        )
    }

    fun dismissCurrent(context: Context) {
        val active = _state.value.payload ?: return
        val fp = active.contentFingerprint()
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        sp.edit().putString(KEY_DISMISSED_FP, fp).apply()
        _state.value = _state.value.copy(dismissedFingerprint = fp)
    }

    private fun fetchUrlText(url: String): String? = runCatching {
        val request = Request.Builder()
            .url(url)
            .cacheControl(CacheControl.FORCE_NETWORK)
            .header("Accept", "application/json")
            .header("User-Agent", "Kestrel-LiveSignal/1.0")
            .get()
            .build()
        httpClient.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) return@runCatching null
            resp.body?.string()?.takeIf { it.isNotBlank() }
        }
    }.getOrNull()
}

/**
 * Floating Aura Glass Live Broadcast bar matching Kestrel's theme:
 * - Appears automatically when the app opens and whenever the user returns to Home after watching.
 * - Collapsed state displays a sleek floating dark frosted toast with circular countdown ring
 *   and bottom progress sweep bar.
 * - Tapping anywhere on the bar pauses auto-hide and expands it smoothly to reveal the full message,
 *   Telegram Channel button, Discord Server button, optional custom link, and Dismiss control.
 * - After auto-hide finishes (if not dismissed), tucks into a compact "Live Msg" pill so users can
 *   re-open your broadcast anytime.
 */
@Composable
fun KizakuLiveSignalOverlay(
    accent: Color,
    homeVisitTrigger: Int,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val signalState by KizakuLiveSignalStore.state.collectAsStateWithLifecycle()
    val broadcast = signalState.activeBroadcast ?: return

    val fingerprint = remember(broadcast) { broadcast.contentFingerprint() }
    var isExpanded by remember(fingerprint) { mutableStateOf(false) }
    var isTucked by remember(fingerprint) { mutableStateOf(false) }
    var timerResetKey by remember(fingerprint) { mutableIntStateOf(0) }
    var progressFraction by remember(fingerprint, timerResetKey) { mutableFloatStateOf(1f) }

    // Re-pop the floating bar cleanly whenever the user returns to Home (if enabled by owner)
    LaunchedEffect(homeVisitTrigger, fingerprint) {
        if (broadcast.repeatOnHomeReturn && homeVisitTrigger > 0) {
            isTucked = false
            isExpanded = false
            timerResetKey++
        }
    }

    // Smooth circular + bottom-bar countdown while collapsed and visible
    LaunchedEffect(fingerprint, isExpanded, isTucked, timerResetKey) {
        if (isExpanded || isTucked) return@LaunchedEffect
        val totalSeconds = broadcast.autoHideSeconds.coerceIn(5, 30)
        val totalMs = totalSeconds * 1000L
        val stepMs = 50L
        var elapsed = 0L
        progressFraction = 1f
        while (elapsed < totalMs) {
            delay(stepMs)
            elapsed += stepMs
            progressFraction = (1f - (elapsed.toFloat() / totalMs.toFloat())).coerceIn(0f, 1f)
        }
        isTucked = true
    }

    val openExternalUrl: (String, String) -> Unit = { url, label ->
        val trimmed = url.trim()
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            runCatching {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse(trimmed))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }.onFailure {
                Toast.makeText(context, "Could not open $label", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "live_signal_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(950, easing = LinearEasing), RepeatMode.Reverse),
        label = "pulse_alpha"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        AnimatedVisibility(
            visible = !isTucked,
            enter = fadeIn(tween(240)) + slideInVertically(tween(260)) { it / 2 },
            exit = fadeOut(tween(200)) + slideOutVertically(tween(220)) { it / 2 },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            val containerShape = RoundedCornerShape(22.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(containerShape)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xF2141822),
                                Color(0xF60E1118)
                            )
                        )
                    )
                    .border(
                        width = 1.dp,
                        color = if (isExpanded) accent.copy(alpha = 0.48f) else Color.White.copy(alpha = 0.14f),
                        shape = containerShape
                    )
                    .clickable {
                        isExpanded = !isExpanded
                    }
            ) {
                AnimatedContent(
                    targetState = isExpanded,
                    transitionSpec = {
                        (fadeIn(tween(180)) + expandVertically(tween(220))) togetherWith
                            (fadeOut(tween(140)) + shrinkVertically(tween(180)))
                    },
                    label = "live_signal_expand"
                ) { expanded ->
                    if (!expanded) {
                        // COLLAPSED FLOATING BAR (matches attached toast bar with circular timer + bottom sweep)
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(accent.copy(alpha = 0.16f))
                                        .border(1.dp, accent.copy(alpha = 0.40f), RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Campaign,
                                        contentDescription = "Live message",
                                        tint = accent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(accent.copy(alpha = pulseAlpha))
                                        )
                                        Text(
                                            text = broadcast.title.ifBlank { "Live Update" },
                                            color = accent,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        Text(
                                            text = "· Tap to expand",
                                            color = Color.White.copy(alpha = 0.56f),
                                            fontSize = 10.5.sp,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        text = broadcast.message,
                                        color = Color.White.copy(alpha = 0.94f),
                                        fontSize = 13.sp,
                                        lineHeight = 17.5.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                // Circular animated countdown ring (like attached screenshots)
                                Box(
                                    modifier = Modifier.size(32.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Canvas(modifier = Modifier.size(30.dp)) {
                                        val stroke = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                                        drawArc(
                                            color = Color.White.copy(alpha = 0.12f),
                                            startAngle = 0f,
                                            sweepAngle = 360f,
                                            useCenter = false,
                                            style = stroke
                                        )
                                        drawArc(
                                            color = accent,
                                            startAngle = -90f,
                                            sweepAngle = 360f * progressFraction,
                                            useCenter = false,
                                            style = stroke
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.ExpandLess,
                                        contentDescription = "Expand message",
                                        tint = Color.White.copy(alpha = 0.85f),
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }

                            // Thin bottom countdown sweep bar
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .background(Color.White.copy(alpha = 0.08f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(progressFraction)
                                        .height(3.dp)
                                        .background(accent)
                                )
                            }
                        }
                    } else {
                        // EXPANDED AURA GLASS MESSAGE CARD WITH TELEGRAM & DISCORD LINKS
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(accent.copy(alpha = 0.18f))
                                        .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Campaign,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = broadcast.title.ifBlank { "Message from Kestrel Dev" },
                                            color = Color.White,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (broadcast.tag.isNotBlank()) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(accent.copy(alpha = 0.18f))
                                                    .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = broadcast.tag.uppercase(),
                                                    color = accent,
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    letterSpacing = 0.6.sp
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = "Live Creator Broadcast",
                                        color = Color.White.copy(alpha = 0.56f),
                                        fontSize = 11.5.sp
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.08f))
                                        .clickable { isExpanded = false },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ExpandMore,
                                        contentDescription = "Collapse",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            Text(
                                text = broadcast.message,
                                color = Color.White.copy(alpha = 0.92f),
                                fontSize = 13.5.sp,
                                lineHeight = 20.sp
                            )

                            val hasTelegram = broadcast.telegramUrl.trim().startsWith("http")
                            val hasDiscord = broadcast.discordUrl.trim().startsWith("http")
                            val hasAction = broadcast.actionUrl.trim().startsWith("http") &&
                                broadcast.actionLabel.isNotBlank()

                            if (hasTelegram || hasDiscord) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (hasTelegram) {
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(13.dp))
                                                .background(Color(0xFF229ED9).copy(alpha = 0.20f))
                                                .border(1.dp, Color(0xFF229ED9).copy(alpha = 0.55f), RoundedCornerShape(13.dp))
                                                .clickable {
                                                    openExternalUrl(broadcast.telegramUrl, "Telegram")
                                                }
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                                contentDescription = null,
                                                tint = Color(0xFF38BDF8),
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = broadcast.telegramLabel.ifBlank { "Telegram" },
                                                color = Color.White,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    if (hasDiscord) {
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(13.dp))
                                                .background(Color(0xFF5865F2).copy(alpha = 0.22f))
                                                .border(1.dp, Color(0xFF5865F2).copy(alpha = 0.58f), RoundedCornerShape(13.dp))
                                                .clickable {
                                                    openExternalUrl(broadcast.discordUrl, "Discord")
                                                }
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Forum,
                                                contentDescription = null,
                                                tint = Color(0xFF818CF8),
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = broadcast.discordLabel.ifBlank { "Discord" },
                                                color = Color.White,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }

                            if (hasAction) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(accent.copy(alpha = 0.18f))
                                        .border(1.dp, accent.copy(alpha = 0.50f), RoundedCornerShape(13.dp))
                                        .clickable {
                                            openExternalUrl(broadcast.actionUrl, broadcast.actionLabel)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.OpenInNew,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = broadcast.actionLabel,
                                        color = Color.White,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Minimize",
                                    color = Color.White.copy(alpha = 0.62f),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            isExpanded = false
                                            isTucked = true
                                        }
                                        .padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color.White.copy(alpha = 0.08f))
                                        .clickable {
                                            KizakuLiveSignalStore.dismissCurrent(context)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.80f),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Dismiss",
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Subtle tucked re-open pill after auto-hide so users returning to Home can always tap to read
        AnimatedVisibility(
            visible = isTucked,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(150)),
            modifier = Modifier.align(Alignment.BottomEnd)
        ) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0xE8131720))
                    .border(1.dp, accent.copy(alpha = 0.45f), CircleShape)
                    .clickable {
                        isTucked = false
                        isExpanded = true
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = pulseAlpha))
                )
                Icon(
                    imageVector = Icons.Rounded.Campaign,
                    contentDescription = "Open live developer message",
                    tint = accent,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = broadcast.tag.ifBlank { "Live" },
                    color = Color.White,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}



@Serializable
data class KizakuLiveRecommendationsFeed(
    val version: Int = 1,
    val recommendations: List<CircleRecommendationRecord> = emptyList()
)

data class KizakuLiveRecommendationsUiState(
    val isRefreshing: Boolean = false,
    val lastUpdatedMs: Long = 0L,
    val lastError: String? = null,
    val liveCount: Int = 0
)

/**
 * Live Community Recommendations sync engine.
 * - Fetches live recommendations from `1mjoker/Kestrel` (`live_recommendations.json` + jsDelivr CDN
 *   cache-busted) and any optional shared WatchParty / Community relay URL configured by the user.
 * - Publishes user-submitted Circle Recommendations to the live community relay (or public Gist if
 *   configured) so recommendations are visible live across users on Home and Community Standings.
 */
object KizakuLiveRecommendationsStore {
    private const val PREFS_NAME = "kestrel_live_recommendations_prefs"
    private const val KEY_CACHED_JSON = "cached_live_recommendations_json"
    private const val KEY_CUSTOM_FEED_URL = "custom_live_recommendations_feed_url"

    private const val GITHUB_RAW_URL =
        "https://raw.githubusercontent.com/1mjoker/Kestrel/main/live_recommendations.json"
    private const val JSDELIVR_FALLBACK_URL =
        "https://cdn.jsdelivr.net/gh/1mjoker/Kestrel@main/live_recommendations.json"

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
        encodeDefaults = true
    }

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(7, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()
    }

    @Volatile
    private var lastFetchMs: Long = 0L

    private val _state = MutableStateFlow(KizakuLiveRecommendationsUiState())
    val state: StateFlow<KizakuLiveRecommendationsUiState> = _state.asStateFlow()

    fun getCustomFeedUrl(context: Context): String {
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return sp.getString(KEY_CUSTOM_FEED_URL, "").orEmpty().trim()
    }

    fun setCustomFeedUrl(context: Context, url: String) {
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        sp.edit().putString(KEY_CUSTOM_FEED_URL, url.trim()).apply()
    }

    fun loadCached(context: Context) {
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val cachedRaw = sp.getString(KEY_CACHED_JSON, null) ?: return
        val parsed = parseFeed(cachedRaw)
        if (parsed.isNotEmpty()) {
            KestrelAtelierStore.mergeRemoteCircleRecommendations(parsed)
            _state.value = _state.value.copy(liveCount = parsed.size)
        }
    }

    suspend fun refreshFromRemote(context: Context, force: Boolean = false) {
        loadCached(context)
        val now = System.currentTimeMillis()
        if (!force && (now - lastFetchMs) < 12_000L) return
        lastFetchMs = now
        _state.value = _state.value.copy(isRefreshing = true, lastError = null)

        val customUrl = getCustomFeedUrl(context)
        val candidates = buildList {
            if (customUrl.startsWith("http://", true) || customUrl.startsWith("https://", true)) {
                val sep = if ('?' in customUrl) "&" else "?"
                add("${customUrl}${sep}t=$now")
            }
            add("$GITHUB_RAW_URL?t=$now")
            add("$JSDELIVR_FALLBACK_URL?t=$now")
        }

        val collected = mutableListOf<CircleRecommendationRecord>()
        withContext(Dispatchers.IO) {
            for (url in candidates) {
                val raw = fetchUrlText(url) ?: continue
                val items = parseFeed(raw)
                if (items.isNotEmpty()) {
                    collected.addAll(items)
                    if (url.contains("raw.githubusercontent.com") || url.contains("cdn.jsdelivr.net")) {
                        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                        sp.edit().putString(KEY_CACHED_JSON, raw).apply()
                    }
                    if (collected.size >= 3) break
                }
            }
        }

        val unique = collected.distinctBy { "${it.id}|${it.title.lowercase()}|${it.category.name}" }
        if (unique.isNotEmpty()) {
            KestrelAtelierStore.mergeRemoteCircleRecommendations(unique)
        }
        _state.value = _state.value.copy(
            isRefreshing = false,
            lastUpdatedMs = System.currentTimeMillis(),
            liveCount = unique.size
        )
    }

    /**
     * Broadcasts a newly created recommendation to the user's configured shared live feed endpoint
     * (when it ends with `/recommendations` or similar POST-capable relay) so other users see it live.
     */
    suspend fun publishLiveRecommendation(
        context: Context,
        record: CircleRecommendationRecord
    ): Boolean = withContext(Dispatchers.IO) {
        val customUrl = getCustomFeedUrl(context).trimEnd('/')
        if (customUrl.isBlank() || (!customUrl.startsWith("http://", true) && !customUrl.startsWith("https://", true))) {
            return@withContext false
        }
        if (customUrl.contains("raw.githubusercontent.com") || customUrl.contains("cdn.jsdelivr.net")) {
            return@withContext false
        }
        runCatching {
            val payload = json.encodeToString(record)
            val body = payload.toRequestBody("application/json; charset=utf-8".toMediaType())
            val req = Request.Builder()
                .url(customUrl)
                .header("Accept", "application/json")
                .header("User-Agent", "Kestrel-LiveRecs/1.0")
                .post(body)
                .build()
            httpClient.newCall(req).execute().use { it.isSuccessful }
        }.getOrDefault(false)
    }

    private fun parseFeed(raw: String): List<CircleRecommendationRecord> {
        val fromWrapper = runCatching {
            json.decodeFromString<KizakuLiveRecommendationsFeed>(raw).recommendations
        }.getOrNull()
        if (!fromWrapper.isNullOrEmpty()) return fromWrapper
        return runCatching {
            json.decodeFromString<List<CircleRecommendationRecord>>(raw)
        }.getOrDefault(emptyList())
    }

    private fun fetchUrlText(url: String): String? = runCatching {
        val request = Request.Builder()
            .url(url)
            .cacheControl(CacheControl.FORCE_NETWORK)
            .header("Accept", "application/json")
            .header("User-Agent", "Kestrel-LiveRecs/1.0")
            .get()
            .build()
        httpClient.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) return@runCatching null
            resp.body?.string()?.takeIf { it.isNotBlank() }
        }
    }.getOrNull()
}
