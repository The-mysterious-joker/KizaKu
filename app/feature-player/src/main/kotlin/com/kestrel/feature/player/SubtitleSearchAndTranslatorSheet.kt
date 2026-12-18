// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kestrel.core.designsystem.AnisuFrostedCard
import com.kestrel.core.designsystem.KestrelTheme
import com.kestrel.core.designsystem.kestrelThemeSliderColors
import com.kestrel.core.designsystem.rememberAuraResolvedStyle
import com.kestrel.core.preferences.SubtitlePrefsStore
import com.kestrel.domain.model.MediaType
import com.kestrel.domain.playback.PlaybackSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale

data class SubtitleStylingConfig(
    val fontSizeSp: Int = 20,
    val textColorHex: Long = 0xFFFFFFFF,
    val backgroundOpacity: Float = 0.55f,
    val bottomOffsetDp: Int = 36
)

data class SubtitleApiKeysConfig(
    val defaultLanguage: String = "en",
    val openSubtitlesApiKey: String = "",
    val subDlApiKey: String = "",
    val subSourceApiKey: String = "",
    val autoFetchOnPlay: Boolean = true
)

data class SubtitleCue(
    val startMs: Long,
    val endMs: Long,
    val text: String
)

data class OnlineSubtitleTrack(
    val id: String,
    val label: String,
    val language: String,
    val url: String,
    val source: String,
    val headers: Map<String, String> = emptyMap()
)

private val SRT_VTT_TIMECODE_REGEX = Regex(
    """(?:(\d+):)?(\d{1,2}):(\d{2})[.,](\d{1,3})\s*-->\s*(?:(\d+):)?(\d{1,2}):(\d{2})[.,](\d{1,3})"""
)
private val HTML_TAG_REGEX = Regex("<[^>]+>")
private val IMDB_ID_REGEX = Regex("""tt\d{5,10}""")

fun parseSubtitleCues(rawText: String): List<SubtitleCue> {
    if (rawText.isBlank()) return emptyList()
    val cleaned = rawText
        .removePrefix("\uFEFF")
        .replace("\r\n", "\n")
        .replace('\r', '\n')
    val blocks = cleaned.split(Regex("\n\\s*\n"))
    val parsed = mutableListOf<SubtitleCue>()
    for (block in blocks) {
        val lines = block.lines().map { it.trimEnd() }.filter { it.isNotBlank() }
        if (lines.isEmpty()) continue
        var timeIdx = -1
        var matchResult: MatchResult? = null
        for (i in lines.indices) {
            val match = SRT_VTT_TIMECODE_REGEX.find(lines[i])
            if (match != null) {
                timeIdx = i
                matchResult = match
                break
            }
        }
        if (timeIdx == -1 || matchResult == null) continue
        val startMs = parseTimeMatchToMs(
            hours = matchResult.groupValues[1],
            minutes = matchResult.groupValues[2],
            seconds = matchResult.groupValues[3],
            millis = matchResult.groupValues[4]
        )
        val endMs = parseTimeMatchToMs(
            hours = matchResult.groupValues[5],
            minutes = matchResult.groupValues[6],
            seconds = matchResult.groupValues[7],
            millis = matchResult.groupValues[8]
        )
        if (endMs <= startMs) continue
        val cueText = lines.drop(timeIdx + 1)
            .joinToString("\n") { line ->
                line.replace(HTML_TAG_REGEX, "").trim()
            }
            .trim()
        if (cueText.isNotBlank()) {
            parsed += SubtitleCue(startMs = startMs, endMs = endMs, text = cueText)
        }
    }
    return parsed.sortedBy { it.startMs }
}

private fun parseTimeMatchToMs(
    hours: String,
    minutes: String,
    seconds: String,
    millis: String
): Long {
    val h = hours.toLongOrNull() ?: 0L
    val m = minutes.toLongOrNull() ?: 0L
    val s = seconds.toLongOrNull() ?: 0L
    val msPadded = millis.padEnd(3, '0').take(3).toLongOrNull() ?: 0L
    return (h * 3600L + m * 60L + s) * 1000L + msPadded
}

class KestrelOnlineSubtitleRepository(
    private val okHttpClient: OkHttpClient
) {
    suspend fun searchOnlineSubtitles(
        session: PlaybackSession,
        customQuery: String = ""
    ): List<OnlineSubtitleTrack> = withContext(Dispatchers.IO) {
        val results = mutableListOf<OnlineSubtitleTrack>()
        val seenUrls = mutableSetOf<String>()

        fun addTrack(track: OnlineSubtitleTrack) {
            if (track.url.startsWith("http", ignoreCase = true) && seenUrls.add(track.url)) {
                results += track
            }
        }

        // 1. Subtitles directly attached by stream/addon links
        (session.links.subtitles + session.selectedSource.subtitles).forEachIndexed { idx, sub ->
            addTrack(
                OnlineSubtitleTrack(
                    id = "addon_${idx}_${sub.language}",
                    label = sub.label?.takeIf { it.isNotBlank() } ?: sub.language.uppercase(Locale.US),
                    language = sub.language,
                    url = sub.url,
                    source = "Addon",
                    headers = sub.headers
                )
            )
        }

        // 2. Query Stremio OpenSubtitles v3 catalog (no API key required)
        runCatching {
            val stremioType = when (session.details.type) {
                MediaType.TV_SERIES, MediaType.ANIME, MediaType.OVA -> if (session.selectedEpisode != null) "series" else "movie"
                else -> "movie"
            }
            val imdbId = resolveImdbId(session, stremioType, customQuery)
            if (!imdbId.isNullOrBlank()) {
                val ep = session.selectedEpisode
                val videoId = if (stremioType == "series" && ep != null) {
                    val s = ep.season ?: 1
                    val e = ep.episodeNumber ?: 1
                    "$imdbId:$s:$e"
                } else {
                    imdbId
                }
                val endpoint = "https://opensubtitles-v3.strem.io/subtitles/$stremioType/$videoId.json"
                val body = okHttpClient.newCall(
                    Request.Builder()
                        .url(endpoint)
                        .header("User-Agent", "Mozilla/5.0 (Android) Kestrel/1.0")
                        .get()
                        .build()
                ).execute().use { resp ->
                    if (resp.isSuccessful) resp.body?.string().orEmpty() else ""
                }
                if (body.isNotBlank()) {
                    val subsArr = JSONObject(body).optJSONArray("subtitles")
                    if (subsArr != null) {
                        for (i in 0 until subsArr.length().coerceAtMost(35)) {
                            val obj = subsArr.optJSONObject(i) ?: continue
                            val subUrl = obj.optString("url").trim()
                            val lang = obj.optString("lang", "eng").trim().ifBlank { "eng" }
                            val subId = obj.optString("id", "os_$i").trim()
                            val displayLang = Locale.forLanguageTag(lang.take(2)).displayLanguage
                                .takeIf { it.isNotBlank() } ?: lang.uppercase(Locale.US)
                            addTrack(
                                OnlineSubtitleTrack(
                                    id = "os_$subId",
                                    label = "$displayLang ($lang)",
                                    language = lang,
                                    url = subUrl,
                                    source = "OpenSubtitles"
                                )
                            )
                        }
                    }
                }
            }
        }

        results
    }

    suspend fun downloadAndParseSubtitle(
        url: String,
        headers: Map<String, String> = emptyMap()
    ): List<SubtitleCue> = withContext(Dispatchers.IO) {
        val reqBuilder = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Android) Kestrel/1.0")
        headers.forEach { (k, v) ->
            if (k.isNotBlank() && v.isNotBlank()) {
                reqBuilder.header(k, v)
            }
        }
        val raw = okHttpClient.newCall(reqBuilder.get().build()).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            resp.body?.string().orEmpty()
        }
        parseSubtitleCues(raw)
    }

    private fun resolveImdbId(
        session: PlaybackSession,
        stremioType: String,
        customQuery: String = ""
    ): String? {
        val cleanQuery = customQuery.trim()
        if (cleanQuery.isNotBlank()) {
            IMDB_ID_REGEX.find(cleanQuery)?.value?.let { return it }
        } else {
            IMDB_ID_REGEX.find(session.details.url)?.value?.let { return it }
            IMDB_ID_REGEX.find(session.details.id)?.value?.let { return it }
        }
        val queryTitle = cleanQuery.ifBlank { session.details.title.trim() }
        val encodedTitle = URLEncoder.encode(queryTitle, "UTF-8")
        val searchUrl = "https://v3-cinemeta.strem.io/catalog/$stremioType/top/search=$encodedTitle.json"
        val body = runCatching {
            okHttpClient.newCall(Request.Builder().url(searchUrl).get().build()).execute().use { resp ->
                if (resp.isSuccessful) resp.body?.string().orEmpty() else ""
            }
        }.getOrNull().orEmpty()
        if (body.isBlank()) return null
        val metas = JSONObject(body).optJSONArray("metas") ?: return null
        val targetYear = session.details.year
        var bestMatch: String? = null
        for (i in 0 until metas.length().coerceAtMost(8)) {
            val meta = metas.optJSONObject(i) ?: continue
            val candidateId = meta.optString("imdb_id").ifBlank { meta.optString("id") }
            if (!candidateId.startsWith("tt")) continue
            if (bestMatch == null) bestMatch = candidateId
            val releaseYear = meta.optString("releaseInfo").take(4).toIntOrNull()
            if (targetYear != null && releaseYear == targetYear) {
                return candidateId
            }
        }
        return bestMatch
    }
}

/**
 * High-speed Google Translator SRT/VTT pipeline (< 12 seconds total budget).
 * Pipeline: Source Sub -> Parsed Text Chunks -> Parallel Google Translate GTX API -> Rebuilt Cues -> Player.
 */
class KestrelSubtitleTranslatorEngine(
    private val okHttpClient: OkHttpClient
) {
    suspend fun translateSrtOrVttWithin12s(
        cues: List<SubtitleCue>,
        targetLanguageCode: String
    ): List<SubtitleCue> = withContext(Dispatchers.IO) {
        withTimeout(11_500L) {
            val batchSize = 16
            val separator = " ||K_SEP|| "
            val batches = cues.chunked(batchSize)
            val translatedBatches = coroutineScope {
                batches.map { batch ->
                    async {
                        val joined = batch.joinToString("\n$separator\n") {
                            it.text.replace('\n', ' ').trim()
                        }
                        val encoded = URLEncoder.encode(joined, "UTF-8")
                        val url = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=$targetLanguageCode&dt=t&q=$encoded"
                        val req = Request.Builder()
                            .url(url)
                            .header("User-Agent", "Mozilla/5.0 (Android) Kestrel/1.0")
                            .get()
                            .build()
                        val body = okHttpClient.newCall(req).execute().use { resp ->
                            if (!resp.isSuccessful) "" else resp.body?.string().orEmpty()
                        }
                        if (body.isBlank()) return@async batch
                        val outer = JSONArray(body)
                        val sentenceArray = outer.getJSONArray(0)
                        val fullTranslated = buildString {
                            for (i in 0 until sentenceArray.length()) {
                                append(sentenceArray.getJSONArray(i).optString(0))
                            }
                        }
                        val parts = fullTranslated.split(Regex("""\|\|\s*K_SEP\s*\|\|"""))
                            .map { it.trim() }
                        batch.mapIndexed { idx, cue ->
                            cue.copy(text = parts.getOrNull(idx)?.takeIf { it.isNotBlank() } ?: cue.text)
                        }
                    }
                }.awaitAll()
            }
            translatedBatches.flatten()
        }
    }
}

private val TRANSLATION_LANGUAGE_OPTIONS = listOf(
    "bn" to "Bengali",
    "hi" to "Hindi",
    "es" to "Spanish",
    "ar" to "Arabic",
    "en" to "English",
    "ja" to "Japanese",
    "fr" to "French",
    "id" to "Indonesian"
)

@Composable
fun InPlayerSubtitleAndTranslatorDrawer(
    okHttpClient: OkHttpClient,
    session: PlaybackSession,
    activeCues: List<SubtitleCue>,
    activeCustomLabel: String?,
    onOnlineCuesLoaded: (String, List<SubtitleCue>) -> Unit,
    onTranslatedCuesReady: (String, List<SubtitleCue>) -> Unit,
    onClearCustomCues: () -> Unit
) {
    val style = rememberAuraResolvedStyle()
    val accent = style.accent
    val onAccent = style.onAccent
    val scope = rememberCoroutineScope()

    val subPrefs by SubtitlePrefsStore.state.collectAsStateWithLifecycle()
    var targetLang by remember(subPrefs.targetTranslationLang) {
        mutableStateOf(subPrefs.targetTranslationLang)
    }
    val themeColors = KestrelTheme.colors
    val isLight = themeColors.isLightTheme
    val cardInnerBg = if (isLight) themeColors.surfaceHigh else Color.White.copy(alpha = 0.08f)
    val cardInnerBorder = if (isLight) themeColors.borderSubtle else Color.White.copy(alpha = 0.14f)

    var manualSearchQuery by remember(session.details.id, session.selectedEpisode?.id) {
        mutableStateOf("")
    }
    var isSearchingOnline by remember { mutableStateOf(false) }
    var onlineTracks by remember(session.details.id, session.selectedEpisode?.id) {
        mutableStateOf<List<OnlineSubtitleTrack>>(emptyList())
    }
    var onlineSearchStatus by remember { mutableStateOf<String?>(null) }
    var loadingTrackId by remember { mutableStateOf<String?>(null) }

    var isTranslating by remember { mutableStateOf(false) }
    var translatorStatus by remember { mutableStateOf<String?>(null) }

    val subtitleTextSwatches = listOf(
        0xFFFFFFFFL, // White
        0xFFFEF08AL, // Soft Yellow
        0xFFFDE047L, // Bright Yellow
        0xFF38BDF8L, // Sky Cyan
        0xFF60A5FAL, // Blue
        0xFF4ADE80L, // Mint Green
        0xFFFB923CL, // Amber
        0xFFF97316L, // Orange
        0xFFF9A8D4L, // Rose Pink
        0xFFC084FCL  // Lavender
    )
    val subtitleBgSwatches = listOf(
        0xFF000000L, // Black
        0xFF0F172AL, // Midnight Slate
        0xFF1E293BL, // Deep Navy
        0xFF312E81L, // Indigo
        0xFF3B0764L, // Deep Plum
        0xFF14532DL  // Forest
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        // 1. Online Subtitle Search Card
        AnisuFrostedCard(blurSettings = style.blurSettings, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Online Subtitle Search",
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = style.textPrimary
                    )
                    if (!activeCustomLabel.isNullOrBlank()) {
                        Text(
                            text = "Clear",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = accent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onClearCustomCues() }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Text(
                    "Search OpenSubtitles & attached addon subtitles for ${session.details.title}",
                    fontSize = 12.sp,
                    color = style.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                OutlinedTextField(
                    value = manualSearchQuery,
                    onValueChange = { manualSearchQuery = it },
                    placeholder = {
                        Text(
                            text = "Optional title or IMDb ID (e.g. tt1234567)",
                            fontSize = 12.sp,
                            color = style.textMuted
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = style.textPrimary,
                        unfocusedTextColor = style.textPrimary,
                        focusedBorderColor = accent,
                        unfocusedBorderColor = cardInnerBorder,
                        cursorColor = accent
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent)
                        .clickable(enabled = !isSearchingOnline) {
                            isSearchingOnline = true
                            onlineSearchStatus = "Searching OpenSubtitles & addons..."
                            scope.launch {
                                val res = runCatching {
                                    KestrelOnlineSubtitleRepository(okHttpClient)
                                        .searchOnlineSubtitles(session, manualSearchQuery)
                                }
                                isSearchingOnline = false
                                res.onSuccess { tracks ->
                                    onlineTracks = tracks
                                    onlineSearchStatus = if (tracks.isEmpty()) {
                                        "No online subtitles found for this release."
                                    } else {
                                        "Found ${tracks.size} subtitle track(s). Tap Load to activate."
                                    }
                                }.onFailure { err ->
                                    onlineSearchStatus = "Search failed: ${err.message}"
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (isSearchingOnline) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = onAccent)
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Search subtitles",
                                tint = onAccent,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = "Search Online Subtitles",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = onAccent
                            )
                        }
                    }
                }
                onlineSearchStatus?.let { Text(it, fontSize = 11.5.sp, color = accent, fontWeight = FontWeight.Medium) }

                onlineTracks.take(8).forEach { track ->
                    val isBusy = loadingTrackId == track.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(cardInnerBg)
                            .border(1.dp, cardInnerBorder, RoundedCornerShape(10.dp))
                            .clickable(enabled = !isBusy) {
                                loadingTrackId = track.id
                                scope.launch {
                                    val cuesRes = runCatching {
                                        KestrelOnlineSubtitleRepository(okHttpClient)
                                            .downloadAndParseSubtitle(track.url, track.headers)
                                    }
                                    loadingTrackId = null
                                    cuesRes.onSuccess { cues ->
                                        if (cues.isEmpty()) {
                                            onlineSearchStatus = "Track had no readable SRT/VTT cues."
                                        } else {
                                            onOnlineCuesLoaded(track.label, cues)
                                            onlineSearchStatus = "Loaded ${cues.size} cues (${track.label})"
                                        }
                                    }.onFailure { err ->
                                        onlineSearchStatus = "Failed to load ${track.label}: ${err.message}"
                                    }
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.label,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = style.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${track.source} • ${track.language.uppercase(Locale.US)}",
                                fontSize = 11.sp,
                                color = style.textSecondary
                            )
                        }
                        if (isBusy) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = accent)
                        } else {
                            Text(
                                text = "Load",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = accent
                            )
                        }
                    }
                }
            }
        }

        // 2. Subtitle Translator Card (< 12s)
        AnisuFrostedCard(blurSettings = style.blurSettings, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Subtitle Translator (< 12s)", fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = style.textPrimary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TRANSLATION_LANGUAGE_OPTIONS.forEach { (code, name) ->
                        val selected = targetLang == code
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) accent else cardInnerBg)
                                .border(1.dp, if (selected) accent else cardInnerBorder, RoundedCornerShape(10.dp))
                                .clickable {
                                    targetLang = code
                                    SubtitlePrefsStore.update(subPrefs.copy(targetTranslationLang = code))
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(name, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = if (selected) onAccent else style.textPrimary)
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent)
                        .clickable(enabled = !isTranslating) {
                            isTranslating = true
                            val startMs = System.currentTimeMillis()
                            scope.launch {
                                val res = runCatching {
                                    val repo = KestrelOnlineSubtitleRepository(okHttpClient)
                                    val sourceCues = if (activeCues.isNotEmpty()) {
                                        activeCues
                                    } else {
                                        val candidateTrack = onlineTracks.firstOrNull()
                                            ?: repo.searchOnlineSubtitles(session, manualSearchQuery).also { onlineTracks = it }.firstOrNull()
                                            ?: error("Load an addon/online subtitle track first.")
                                        repo.downloadAndParseSubtitle(candidateTrack.url, candidateTrack.headers)
                                            .takeIf { it.isNotEmpty() }
                                            ?: error("Downloaded subtitle file had no cues.")
                                    }
                                    KestrelSubtitleTranslatorEngine(okHttpClient)
                                        .translateSrtOrVttWithin12s(sourceCues, targetLang)
                                }
                                val elapsedSec = ((System.currentTimeMillis() - startMs) / 100f).toInt() / 10f
                                isTranslating = false
                                res.onSuccess { translated ->
                                    onTranslatedCuesReady(targetLang, translated)
                                    translatorStatus = "Translated ${translated.size} lines ($targetLang) in ${elapsedSec}s"
                                }.onFailure { err ->
                                    translatorStatus = err.message ?: "Translation failed"
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (isTranslating) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = onAccent)
                    } else {
                        Text(
                            text = if (activeCues.isNotEmpty()) "Translate & Load Subtitles" else "Auto-Fetch & Translate Subtitles",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = onAccent
                        )
                    }
                }
                translatorStatus?.let { Text(it, fontSize = 11.5.sp, color = accent, fontWeight = FontWeight.Medium) }
            }
        }

        // 3. Persistent Subtitle Styling Controls
        AnisuFrostedCard(blurSettings = style.blurSettings, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Subtitle Appearance", fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = style.textPrimary)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF0B0E14))
                        .padding(vertical = 12.dp, horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(subPrefs.backgroundColorHex).copy(alpha = subPrefs.backgroundOpacity.coerceIn(0f, 1f)))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Preview subtitle style",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(subPrefs.textColorHex)
                        )
                    }
                }
                Text("Font Size (${subPrefs.fontSizeSp}sp)", fontSize = 12.sp, color = style.textSecondary)
                Slider(
                    value = subPrefs.fontSizeSp.toFloat(),
                    valueRange = 14f..34f,
                    onValueChange = {
                        SubtitlePrefsStore.update(subPrefs.copy(fontSizeSp = it.toInt()))
                    },
                    colors = kestrelThemeSliderColors()
                )
                Text("Background Opacity (${(subPrefs.backgroundOpacity * 100).toInt()}%)", fontSize = 12.sp, color = style.textSecondary)
                Slider(
                    value = subPrefs.backgroundOpacity,
                    valueRange = 0f..1f,
                    onValueChange = {
                        SubtitlePrefsStore.update(subPrefs.copy(backgroundOpacity = it))
                    },
                    colors = kestrelThemeSliderColors()
                )
                Text("Text Color", fontSize = 12.sp, color = style.textSecondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    subtitleTextSwatches.forEach { hex ->
                        val isSelected = subPrefs.textColorHex == hex
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) accent else cardInnerBorder,
                                    shape = CircleShape
                                )
                                .clickable {
                                    SubtitlePrefsStore.update(subPrefs.copy(textColorHex = hex))
                                }
                        )
                    }
                }
                Text("Background Color", fontSize = 12.sp, color = style.textSecondary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    subtitleBgSwatches.forEach { hex ->
                        val isSelected = subPrefs.backgroundColorHex == hex
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) accent else cardInnerBorder,
                                    shape = CircleShape
                                )
                                .clickable {
                                    SubtitlePrefsStore.update(subPrefs.copy(backgroundColorHex = hex))
                                }
                        )
                    }
                }
            }
        }
    }
}
