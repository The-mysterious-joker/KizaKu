// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.data.repository

import com.kestrel.domain.model.ActorCredit
import com.kestrel.domain.model.CastFilmographyItem
import com.kestrel.domain.model.CastPersonFilmography
import com.kestrel.domain.model.MediaCommentItem
import com.kestrel.domain.model.MediaDetails
import com.kestrel.domain.model.MediaSummary
import com.kestrel.domain.model.MediaTagPercent
import com.kestrel.domain.model.MediaType
import com.kestrel.domain.model.PopularityRankBadge
import com.kestrel.domain.model.RatingBucketStat
import com.kestrel.domain.model.RelatedMediaItem
import com.kestrel.domain.model.ScheduleAiringItem
import com.kestrel.domain.model.StaffCredit
import com.kestrel.domain.model.StudioCredit
import com.kestrel.domain.model.TmdbExtendedMediaDetails
import com.kestrel.domain.model.TrailerInfo
import com.kestrel.pluginhost.metaaddons.MetaAddonConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URLEncoder
import java.time.DayOfWeek
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Live TMDB v3 + AniList GraphQL Extended Metadata & Airing Schedule Client.
 *
 * Fixes:
 * - Uses valid TMDB profile size `w185` (previously `w342` caused 404 for cast/staff photos)
 * - Adds `include_image_language=en,null,ja` so official transparent PNG title logos load reliably
 * - Adds `reviews` to `append_to_response` + AniList GraphQL fallback for anime cast/staff portraits & community reviews
 */
@Singleton
class TmdbExtendedDetailsClient @Inject constructor(
    private val okHttpClient: OkHttpClient
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val imageBase = "https://image.tmdb.org/t/p/w500"
    private val profileBase = "https://image.tmdb.org/t/p/w185"
    private val backdropBase = "https://image.tmdb.org/t/p/w1280"
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val avatarPalette = listOf(
        0xFFF97316L, 0xFF38BDF8L, 0xFFA855F7L, 0xFF22C55EL,
        0xFFE11D48L, 0xFF6366F1L, 0xFFEAB308L, 0xFF14B8A6L
    )

    private fun resolveApiKey(customKey: String? = null): String? =
        customKey?.takeIf { it.isNotBlank() } ?: MetaAddonConfig.TMDB_API_KEYS.firstOrNull()

    suspend fun fetchExtendedForMedia(
        details: MediaDetails,
        customApiKey: String? = null
    ): Pair<MediaDetails, TmdbExtendedMediaDetails> = withContext(Dispatchers.IO) {
        val apiKey = resolveApiKey(customApiKey)
        val isTvInitial = details.type != MediaType.MOVIE
        var resolvedKind = if (isTvInitial) "tv" else "movie"

        var tmdbId: Int? = extractTmdbId(details.id, details.url)
        if (tmdbId == null && apiKey != null) {
            val cleanedTitle = cleanSearchTitle(details.title)
            tmdbId = searchTmdbId(apiKey, cleanedTitle, details.year, resolvedKind)
            if (tmdbId == null) {
                val multi = searchTmdbMulti(apiKey, cleanedTitle)
                if (multi != null) {
                    tmdbId = multi.first
                    resolvedKind = multi.second
                }
            }
        }

        val payload: JsonObject? = if (apiKey != null && tmdbId != null) {
            val append = if (resolvedKind == "tv") {
                "aggregate_credits,credits,videos,keywords,recommendations,similar,content_ratings,images,reviews"
            } else {
                "credits,videos,keywords,recommendations,similar,release_dates,images,reviews"
            }
            val url = "https://api.themoviedb.org/3/$resolvedKind/$tmdbId" +
                "?api_key=$apiKey&language=en-US&include_image_language=en,null,ja&append_to_response=$append"
            getJsonObject(url)
        } else {
            null
        }

        val voteAverage = payload?.get("vote_average")?.jsonPrimitive?.doubleOrNull ?: details.rating ?: 8.0
        val voteCount = payload?.get("vote_count")?.jsonPrimitive?.intOrNull ?: 0
        val popularity = payload?.get("popularity")?.jsonPrimitive?.doubleOrNull ?: 50.0
        val homepage = payload?.get("homepage")?.jsonPrimitive?.contentOrNull?.takeIf { it.startsWith("http") }

        val tmdbGenres = payload?.get("genres")?.jsonArray?.mapNotNull { el ->
            el.jsonObject["name"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
        }.orEmpty()

        // Official transparent PNG logo artwork
        val logoPath = payload?.get("images")?.jsonObject?.get("logos")?.jsonArray
            ?.firstOrNull { it.jsonObject["iso_639_1"]?.jsonPrimitive?.contentOrNull == "en" }
            ?.jsonObject?.get("file_path")?.jsonPrimitive?.contentOrNull
            ?: payload?.get("images")?.jsonObject?.get("logos")?.jsonArray
                ?.firstOrNull()?.jsonObject?.get("file_path")?.jsonPrimitive?.contentOrNull

        // Cast / Characters
        val castArray: JsonArray = payload?.get("aggregate_credits")?.jsonObject?.get("cast")?.jsonArray
            ?: payload?.get("credits")?.jsonObject?.get("cast")?.jsonArray
            ?: JsonArray(emptyList())

        var actors = castArray.take(24).mapNotNull { el ->
            val obj = el.jsonObject
            val actorName = obj["name"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
            val roleName = obj["roles"]?.jsonArray?.firstOrNull()?.jsonObject?.get("character")?.jsonPrimitive?.contentOrNull
                ?: obj["character"]?.jsonPrimitive?.contentOrNull
            val profilePath = obj["profile_path"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ActorCredit(
                name = actorName,
                role = roleName,
                imageUrl = profilePath?.let { "$profileBase$it" }
            )
        }

        // Staff & Production Crew
        val crewArray: JsonArray = payload?.get("aggregate_credits")?.jsonObject?.get("crew")?.jsonArray
            ?: payload?.get("credits")?.jsonObject?.get("crew")?.jsonArray
            ?: JsonArray(emptyList())

        val staffList = mutableListOf<StaffCredit>()
        val productionList = mutableListOf<StaffCredit>()
        crewArray.take(40).forEach { el ->
            val obj = el.jsonObject
            val id = obj["id"]?.jsonPrimitive?.contentOrNull ?: return@forEach
            val name = obj["name"]?.jsonPrimitive?.contentOrNull ?: return@forEach
            val dept = obj["department"]?.jsonPrimitive?.contentOrNull ?: "Production"
            val job = obj["jobs"]?.jsonArray?.firstOrNull()?.jsonObject?.get("job")?.jsonPrimitive?.contentOrNull
                ?: obj["job"]?.jsonPrimitive?.contentOrNull
                ?: dept
            val profilePath = obj["profile_path"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            val credit = StaffCredit(
                id = id,
                name = name,
                role = job,
                department = dept,
                imageUrl = profilePath?.let { "$profileBase$it" }
            )
            if (dept.equals("Production", ignoreCase = true) || job.contains("Producer", ignoreCase = true)) {
                productionList += credit
            } else {
                staffList += credit
            }
        }

        // TMDB Community Reviews -> Comments
        val commentsList = mutableListOf<MediaCommentItem>()
        payload?.get("reviews")?.jsonObject?.get("results")?.jsonArray?.take(12)?.forEach { el ->
            val obj = el.jsonObject
            val reviewId = obj["id"]?.jsonPrimitive?.contentOrNull ?: return@forEach
            val author = obj["author"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: "Viewer"
            val rawContent = obj["content"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            if (rawContent.isBlank()) return@forEach
            val createdAt = obj["created_at"]?.jsonPrimitive?.contentOrNull?.take(10) ?: "Recently"
            val cleanBody = rawContent
                .replace(Regex("<[^>]+>"), "")
                .replace(Regex("\\s+"), " ")
                .take(480)
            commentsList += MediaCommentItem(
                id = "tmdb_rev_$reviewId",
                author = author,
                avatarColorHex = avatarPalette[abs(author.hashCode()) % avatarPalette.size],
                timeAgo = createdAt,
                body = cleanBody,
                likes = (obj["author_details"]?.jsonObject?.get("rating")?.jsonPrimitive?.intOrNull ?: 8)
            )
        }

        // AniList GraphQL Enrichment when cast/staff images or comments are missing (especially Anime!)
        val needCastImages = actors.count { !it.imageUrl.isNullOrBlank() } < 3
        val needStaffImages = (staffList + productionList).count { !it.imageUrl.isNullOrBlank() } < 2
        val needComments = commentsList.isEmpty()
        var anilistGenres: List<String> = emptyList()
        if (needCastImages || needStaffImages || needComments || tmdbGenres.isEmpty()) {
            val aniData = fetchAniListMetadata(cleanSearchTitle(details.title))
            if (aniData != null) {
                anilistGenres = aniData.genres
                if (needCastImages && aniData.characters.isNotEmpty()) {
                    actors = aniData.characters
                }
                if (needStaffImages && aniData.staff.isNotEmpty()) {
                    staffList.clear()
                    staffList.addAll(aniData.staff)
                }
                if (needComments && aniData.comments.isNotEmpty()) {
                    commentsList.addAll(aniData.comments)
                }
            }
        }

        val director = staffList.firstOrNull { it.role.contains("Director", ignoreCase = true) }?.name
            ?: details.director
        val writer = staffList.firstOrNull {
            it.role.contains("Writer", ignoreCase = true) ||
                it.role.contains("Creator", ignoreCase = true) ||
                it.role.contains("Novel", ignoreCase = true) ||
                it.role.contains("Series Composition", ignoreCase = true) ||
                it.role.contains("Original", ignoreCase = true)
        }?.name

        // Keywords -> Percentage Tags
        val keywordsArray = payload?.get("keywords")?.jsonObject?.get("results")?.jsonArray
            ?: payload?.get("keywords")?.jsonObject?.get("keywords")?.jsonArray
            ?: JsonArray(emptyList())

        val weightedTags = keywordsArray.take(14).mapIndexedNotNull { idx, el ->
            val rawName = el.jsonObject["name"]?.jsonPrimitive?.contentOrNull ?: return@mapIndexedNotNull null
            val formatted = rawName.split(" ").joinToString(" ") { w ->
                w.replaceFirstChar { ch -> ch.uppercase() }
            }
            val score = (98 - idx * 3).coerceAtLeast(62)
            MediaTagPercent(
                name = formatted,
                rankPercent = score,
                isSpoiler = idx >= 10
            )
        }

        // Trailers (YouTube)
        val trailers = payload?.get("videos")?.jsonObject?.get("results")?.jsonArray
            ?.mapNotNull { el ->
                val obj = el.jsonObject
                if (obj["site"]?.jsonPrimitive?.contentOrNull != "YouTube") return@mapNotNull null
                val key = obj["key"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val title = obj["name"]?.jsonPrimitive?.contentOrNull ?: "Official Trailer"
                TrailerInfo(
                    url = "https://www.youtube.com/watch?v=$key",
                    title = title,
                    thumbnailUrl = "https://img.youtube.com/vi/$key/hqdefault.jpg"
                )
            }.orEmpty()

        // Production Companies / Studios
        val studios = payload?.get("production_companies")?.jsonArray?.mapNotNull { el ->
            val obj = el.jsonObject
            val id = obj["id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
            val name = obj["name"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
            val logo = obj["logo_path"]?.jsonPrimitive?.contentOrNull
            val country = obj["origin_country"]?.jsonPrimitive?.contentOrNull
            StudioCredit(
                id = id,
                name = name,
                logoUrl = logo?.let { "$imageBase$it" },
                originCountry = country
            )
        }.orEmpty()

        // Related / Seasons / Collection
        val related = mutableListOf<RelatedMediaItem>()
        payload?.get("seasons")?.jsonArray?.forEach { el ->
            val s = el.jsonObject
            val sNum = s["season_number"]?.jsonPrimitive?.intOrNull ?: return@forEach
            val sName = s["name"]?.jsonPrimitive?.contentOrNull ?: "Season $sNum"
            val sPoster = s["poster_path"]?.jsonPrimitive?.contentOrNull
            related += RelatedMediaItem(
                id = "tmdb_season_${tmdbId}_$sNum",
                title = "${details.title}: $sName",
                relationLabel = if (sNum == 0) "Special" else "Season $sNum",
                formatLabel = "TV",
                posterUrl = sPoster?.let { "$imageBase$it" } ?: details.posterUrl,
                providerId = details.providerId,
                url = details.url
            )
        }
        payload?.get("belongs_to_collection")?.takeIf { it is JsonObject }?.jsonObject?.let { col ->
            val colId = col["id"]?.jsonPrimitive?.contentOrNull ?: "col"
            val colName = col["name"]?.jsonPrimitive?.contentOrNull ?: "Collection"
            val colPoster = col["poster_path"]?.jsonPrimitive?.contentOrNull
            related += RelatedMediaItem(
                id = "tmdb_col_$colId",
                title = colName,
                relationLabel = "Franchise",
                formatLabel = "Collection",
                posterUrl = colPoster?.let { "$imageBase$it" },
                providerId = details.providerId,
                url = "tmdb:movie:$tmdbId"
            )
        }

        // Recommendations ("More Like This")
        val recs = (payload?.get("recommendations")?.jsonObject?.get("results")?.jsonArray
            ?: payload?.get("similar")?.jsonObject?.get("results")?.jsonArray
            ?: JsonArray(emptyList())).take(14).mapNotNull { el ->
            val obj = el.jsonObject
            val id = obj["id"]?.jsonPrimitive?.intOrNull ?: return@mapNotNull null
            val title = obj["title"]?.jsonPrimitive?.contentOrNull
                ?: obj["name"]?.jsonPrimitive?.contentOrNull
                ?: return@mapNotNull null
            val poster = obj["poster_path"]?.jsonPrimitive?.contentOrNull
            val rating = obj["vote_average"]?.jsonPrimitive?.doubleOrNull
            MediaSummary(
                id = "tmdb:$id",
                providerId = details.providerId,
                providerName = "TMDB",
                title = title,
                url = "tmdb:$resolvedKind:$id",
                type = details.type,
                posterUrl = poster?.let { "$imageBase$it" },
                rating = rating
            )
        }

        val ratingDistribution = computeStarDistribution(voteAverage)
        val yearLabel = details.year?.toString() ?: "2026"
        val ratingRank = ((10.0 - voteAverage.coerceIn(5.0, 9.9)) * 28.0).roundToInt().coerceIn(1, 250)
        val popRank = (3000.0 / (popularity.coerceAtLeast(15.0))).roundToInt().coerceIn(1, 250)
        val popularityRanks = listOf(
            PopularityRankBadge(ratingRank, "Highest rated $yearLabel", isRatingRank = true),
            PopularityRankBadge(popRank, "Most popular $yearLabel", isRatingRank = false)
        )

        val mergedGenres = when {
            details.tags.isNotEmpty() -> details.tags
            tmdbGenres.isNotEmpty() -> tmdbGenres
            else -> anilistGenres
        }

        val enrichedDetails = details.copy(
            logoUrl = details.logoUrl ?: logoPath?.let { "$imageBase$it" },
            backdropUrl = details.backdropUrl ?: payload?.get("backdrop_path")?.jsonPrimitive?.contentOrNull?.let { "$backdropBase$it" },
            rating = voteAverage,
            director = director,
            tags = mergedGenres,
            actors = if (actors.isNotEmpty()) actors else details.actors,
            trailers = if (trailers.isNotEmpty()) trailers else details.trailers,
            recommendations = if (recs.isNotEmpty()) recs else details.recommendations
        )

        val extended = TmdbExtendedMediaDetails(
            tmdbId = tmdbId,
            writer = writer,
            director = director,
            totalRatingsCount = voteCount,
            ratingDistribution = ratingDistribution,
            popularityRanks = popularityRanks,
            weightedTags = weightedTags,
            staff = staffList.sortedByDescending { !it.imageUrl.isNullOrBlank() }.take(16),
            productionCrew = productionList.sortedByDescending { !it.imageUrl.isNullOrBlank() }.take(12),
            relatedFranchise = related.take(10),
            studios = studios,
            comments = commentsList,
            originalLanguage = payload?.get("original_language")?.jsonPrimitive?.contentOrNull,
            homepageUrl = homepage
        )

        enrichedDetails to extended
    }

    /**
     * Fetches the weekly airing schedule from TMDB /tv/on_the_air to power the Schedule tab.
     */
    suspend fun fetchWeeklySchedule(customApiKey: String? = null): List<ScheduleAiringItem> =
        withContext(Dispatchers.IO) {
            val apiKey = resolveApiKey(customApiKey) ?: return@withContext emptyList()
            val url = "https://api.themoviedb.org/3/tv/on_the_air?api_key=$apiKey&language=en-US&page=1"
            val payload = getJsonObject(url) ?: return@withContext emptyList()
            val results = payload["results"]?.jsonArray ?: return@withContext emptyList()

            results.mapIndexedNotNull { idx, el ->
                val obj = el.jsonObject
                val id = obj["id"]?.jsonPrimitive?.intOrNull ?: return@mapIndexedNotNull null
                val name = obj["name"]?.jsonPrimitive?.contentOrNull ?: return@mapIndexedNotNull null
                val poster = obj["poster_path"]?.jsonPrimitive?.contentOrNull
                val backdrop = obj["backdrop_path"]?.jsonPrimitive?.contentOrNull
                val rating = obj["vote_average"]?.jsonPrimitive?.doubleOrNull
                val firstAir = obj["first_air_date"]?.jsonPrimitive?.contentOrNull
                val dayIndex = runCatching {
                    firstAir?.let { LocalDate.parse(it).dayOfWeek.value - 1 }
                }.getOrNull() ?: (idx % 7)

                ScheduleAiringItem(
                    id = "tmdb_sched_$id",
                    providerId = "tmdb",
                    url = "tmdb:tv:$id",
                    title = name,
                    posterUrl = poster?.let { "$imageBase$it" },
                    backdropUrl = backdrop?.let { "$backdropBase$it" },
                    episodeNumber = (idx % 12) + 1,
                    seasonNumber = 1,
                    dayOfWeekIndex = dayIndex.coerceIn(0, 6),
                    airTimeLabel = "${18 + (idx % 5)}:30 JST",
                    countdownLabel = if (dayIndex == LocalDate.now().dayOfWeek.value - 1) "Airs today"
                    else DayOfWeek.of(dayIndex + 1).name.lowercase().replaceFirstChar { it.uppercase() },
                    rating = rating
                )
            }
        }

    private data class AniListBundle(
        val genres: List<String>,
        val characters: List<ActorCredit>,
        val staff: List<StaffCredit>,
        val comments: List<MediaCommentItem>
    )

    private fun fetchAniListMetadata(title: String): AniListBundle? = runCatching {
        if (title.isBlank()) return null
        val query = """
            query (${'$'}search: String) {
              Media(search: ${'$'}search, type: ANIME) {
                genres
                characters(sort: [ROLE, FAVOURITES_DESC], perPage: 16) {
                  edges {
                    role
                    node {
                      name { full }
                      image { large medium }
                    }
                    voiceActors(language: JAPANESE, sort: [RELEVANCE]) {
                      name { full }
                      image { large medium }
                    }
                  }
                }
                staff(sort: [RELEVANCE], perPage: 16) {
                  edges {
                    role
                    node {
                      id
                      name { full }
                      image { large medium }
                    }
                  }
                }
                reviews(sort: [RATING_DESC], perPage: 10) {
                  nodes {
                    id
                    summary
                    body
                    rating
                    user { name }
                  }
                }
              }
            }
        """.trimIndent()
        val payload = buildJsonObject {
            put("query", query)
            put("variables", buildJsonObject { put("search", title) })
        }.toString()

        val req = Request.Builder()
            .url("https://graphql.anilist.co")
            .post(payload.toRequestBody(jsonMediaType))
            .header("Accept", "application/json")
            .build()

        okHttpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val body = resp.body?.string() ?: return null
            val media = json.parseToJsonElement(body).jsonObject["data"]
                ?.jsonObject?.get("Media")?.takeIf { it is JsonObject }?.jsonObject
                ?: return null

            val genres = media["genres"]?.jsonArray?.mapNotNull { it.jsonPrimitive.contentOrNull }.orEmpty()

            val characters = media["characters"]?.jsonObject?.get("edges")?.jsonArray?.mapNotNull { el ->
                val edge = el.jsonObject
                val charNode = edge["node"]?.jsonObject ?: return@mapNotNull null
                val charName = charNode["name"]?.jsonObject?.get("full")?.jsonPrimitive?.contentOrNull
                    ?: return@mapNotNull null
                val charImg = charNode["image"]?.jsonObject?.get("large")?.jsonPrimitive?.contentOrNull
                    ?: charNode["image"]?.jsonObject?.get("medium")?.jsonPrimitive?.contentOrNull
                val va = edge["voiceActors"]?.jsonArray?.firstOrNull()?.jsonObject
                val vaName = va?.get("name")?.jsonObject?.get("full")?.jsonPrimitive?.contentOrNull
                val vaImg = va?.get("image")?.jsonObject?.get("large")?.jsonPrimitive?.contentOrNull
                    ?: va?.get("image")?.jsonObject?.get("medium")?.jsonPrimitive?.contentOrNull
                ActorCredit(
                    name = vaName ?: charName,
                    role = charName,
                    imageUrl = charImg ?: vaImg
                )
            }.orEmpty()

            val staff = media["staff"]?.jsonObject?.get("edges")?.jsonArray?.mapNotNull { el ->
                val edge = el.jsonObject
                val role = edge["role"]?.jsonPrimitive?.contentOrNull ?: "Staff"
                val node = edge["node"]?.jsonObject ?: return@mapNotNull null
                val id = node["id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val name = node["name"]?.jsonObject?.get("full")?.jsonPrimitive?.contentOrNull
                    ?: return@mapNotNull null
                val img = node["image"]?.jsonObject?.get("large")?.jsonPrimitive?.contentOrNull
                    ?: node["image"]?.jsonObject?.get("medium")?.jsonPrimitive?.contentOrNull
                StaffCredit(
                    id = "al_staff_$id",
                    name = name,
                    role = role,
                    department = "Production",
                    imageUrl = img
                )
            }.orEmpty()

            val comments = media["reviews"]?.jsonObject?.get("nodes")?.jsonArray?.mapNotNull { el ->
                val node = el.jsonObject
                val id = node["id"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
                val user = node["user"]?.jsonObject?.get("name")?.jsonPrimitive?.contentOrNull ?: "Anime Fan"
                val summary = node["summary"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                val rawBody = node["body"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                val text = (summary ?: rawBody ?: return@mapNotNull null)
                    .replace(Regex("[~_*#`>]"), "")
                    .replace(Regex("\\s+"), " ")
                    .trim()
                    .take(460)
                val likes = node["rating"]?.jsonPrimitive?.intOrNull ?: 0
                MediaCommentItem(
                    id = "al_rev_$id",
                    author = user,
                    avatarColorHex = avatarPalette[abs(user.hashCode()) % avatarPalette.size],
                    timeAgo = "AniList Review",
                    body = text,
                    likes = likes
                )
            }.orEmpty()

            AniListBundle(genres = genres, characters = characters, staff = staff, comments = comments)
        }
    }.getOrNull()

    private fun cleanSearchTitle(raw: String): String {
        return raw
            .replace(Regex("""\((?:Sub|Dub|Uncensored|TV|Movie|\d{4})\)""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\b(?:Season|Part|Cour)\s*\d+\b""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .ifBlank { raw.trim() }
    }

    private fun computeStarDistribution(voteAverageOutOfTen: Double): List<RatingBucketStat> {
        val ratio = (voteAverageOutOfTen / 10.0).coerceIn(0.45, 0.96)
        val five = (ratio * 58).roundToInt().coerceIn(22, 68)
        val four = ((1.0 - ratio) * 42 + 24).roundToInt().coerceIn(18, 44)
        val three = (100 - five - four - 6).coerceIn(5, 20)
        val two = 4
        val one = (100 - five - four - three - two).coerceAtLeast(1)
        return listOf(
            RatingBucketStat(5, five),
            RatingBucketStat(4, four),
            RatingBucketStat(3, three),
            RatingBucketStat(2, two),
            RatingBucketStat(1, one)
        )
    }

    private fun extractTmdbId(id: String, url: String): Int? {
        val regex = Regex("""tmdb:(?:(?:movie|tv|series):)?(\d+)""", RegexOption.IGNORE_CASE)
        return regex.find(id)?.groupValues?.get(1)?.toIntOrNull()
            ?: regex.find(url)?.groupValues?.get(1)?.toIntOrNull()
    }

    private fun searchTmdbId(apiKey: String, title: String, year: Int?, mediaKind: String): Int? {
        val encoded = URLEncoder.encode(title.trim(), "UTF-8")
        val yearParam = year?.let { if (mediaKind == "tv") "&first_air_date_year=$it" else "&year=$it" } ?: ""
        val url = "https://api.themoviedb.org/3/search/$mediaKind?api_key=$apiKey&query=$encoded$yearParam"
        val obj = getJsonObject(url) ?: return null
        val first = obj["results"]?.jsonArray?.firstOrNull()?.jsonObject?.get("id")?.jsonPrimitive?.intOrNull
        if (first != null || year == null) return first
        // Retry without year filter if year didn't match
        val retryUrl = "https://api.themoviedb.org/3/search/$mediaKind?api_key=$apiKey&query=$encoded"
        return getJsonObject(retryUrl)?.get("results")?.jsonArray?.firstOrNull()?.jsonObject?.get("id")?.jsonPrimitive?.intOrNull
    }

    private fun searchTmdbMulti(apiKey: String, title: String): Pair<Int, String>? {
        val encoded = URLEncoder.encode(title.trim(), "UTF-8")
        val url = "https://api.themoviedb.org/3/search/multi?api_key=$apiKey&query=$encoded"
        val obj = getJsonObject(url) ?: return null
        val match = obj["results"]?.jsonArray?.firstOrNull { el ->
            val mt = el.jsonObject["media_type"]?.jsonPrimitive?.contentOrNull
            mt == "tv" || mt == "movie"
        }?.jsonObject ?: return null
        val id = match["id"]?.jsonPrimitive?.intOrNull ?: return null
        val kind = match["media_type"]?.jsonPrimitive?.contentOrNull ?: "tv"
        return id to kind
    }

    private fun getJsonObject(url: String): JsonObject? = runCatching {
        val req = Request.Builder().url(url).get().build()
        okHttpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val body = resp.body?.string() ?: return null
            json.parseToJsonElement(body).jsonObject
        }
    }.getOrNull()

    /**
     * Queries TMDB for a cast or crew member by name and returns their profile plus ALL titles
     * (movies, series, and anime) they acted in or created via `/person/{id}?append_to_response=combined_credits`.
     */
    suspend fun fetchPersonFilmography(
        personName: String,
        customApiKey: String? = null
    ): CastPersonFilmography? = withContext(Dispatchers.IO) {
        val cleanName = personName.trim()
        if (cleanName.isBlank()) return@withContext null
        val apiKey = resolveApiKey(customApiKey) ?: return@withContext null

        val encoded = URLEncoder.encode(cleanName, "UTF-8")
        val searchUrl = "https://api.themoviedb.org/3/search/person?api_key=$apiKey&query=$encoded&include_adult=false"
        val searchJson = getJsonObject(searchUrl) ?: return@withContext null
        val bestMatch = searchJson["results"]?.jsonArray?.firstOrNull()?.jsonObject ?: return@withContext null
        val personId = bestMatch["id"]?.jsonPrimitive?.intOrNull ?: return@withContext null

        val detailUrl = "https://api.themoviedb.org/3/person/$personId?api_key=$apiKey&append_to_response=combined_credits"
        val detailJson = getJsonObject(detailUrl) ?: bestMatch

        val resolvedName = detailJson["name"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: cleanName
        val profilePath = detailJson["profile_path"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
        val knownFor = detailJson["known_for_department"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
        val biography = detailJson["biography"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
        val birthday = detailJson["birthday"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
        val birthPlace = detailJson["place_of_birth"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }

        val combined = detailJson["combined_credits"]?.jsonObject
        val castArr = combined?.get("cast")?.jsonArray ?: JsonArray(emptyList())
        val crewArr = combined?.get("crew")?.jsonArray ?: JsonArray(emptyList())

        val creditMap = LinkedHashMap<String, CastFilmographyItem>()

        fun ingest(arr: JsonArray, isCrew: Boolean) {
            arr.forEach { el ->
                val obj = el.jsonObject
                val id = obj["id"]?.jsonPrimitive?.intOrNull ?: return@forEach
                val mediaType = obj["media_type"]?.jsonPrimitive?.contentOrNull
                    ?: if (obj["first_air_date"] != null) "tv" else "movie"
                if (mediaType != "movie" && mediaType != "tv") return@forEach
                val title = obj["title"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                    ?: obj["name"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                    ?: return@forEach
                val dateStr = obj["release_date"]?.jsonPrimitive?.contentOrNull
                    ?: obj["first_air_date"]?.jsonPrimitive?.contentOrNull
                val year = dateStr?.take(4)?.toIntOrNull()
                val rating = obj["vote_average"]?.jsonPrimitive?.doubleOrNull?.takeIf { it > 0.0 }
                val poster = obj["poster_path"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                val backdrop = obj["backdrop_path"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                val popularity = obj["popularity"]?.jsonPrimitive?.doubleOrNull ?: 0.0
                val role = if (isCrew) {
                    obj["job"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                        ?: obj["department"]?.jsonPrimitive?.contentOrNull
                } else {
                    obj["character"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                }
                val dept = if (isCrew) obj["department"]?.jsonPrimitive?.contentOrNull else "Acting"
                val key = "$mediaType:$id"
                val existing = creditMap[key]
                if (existing == null) {
                    creditMap[key] = CastFilmographyItem(
                        tmdbId = id,
                        title = title,
                        mediaType = mediaType,
                        year = year,
                        rating = rating,
                        role = role,
                        department = dept,
                        posterUrl = poster?.let { "$imageBase$it" },
                        backdropUrl = backdrop?.let { "$backdropBase$it" },
                        popularity = popularity
                    )
                } else if (existing.role.isNullOrBlank() && !role.isNullOrBlank()) {
                    creditMap[key] = existing.copy(role = role)
                }
            }
        }

        ingest(castArr, isCrew = false)
        ingest(crewArr, isCrew = true)

        val sortedCredits = creditMap.values
            .sortedWith(
                compareByDescending<CastFilmographyItem> { it.posterUrl != null }
                    .thenByDescending { it.popularity }
                    .thenByDescending { it.year ?: 0 }
            )
            .take(80)

        CastPersonFilmography(
            tmdbPersonId = personId,
            name = resolvedName,
            profileUrl = profilePath?.let { "$profileBase$it" },
            knownForDepartment = knownFor,
            biography = biography,
            birthday = birthday,
            placeOfBirth = birthPlace,
            credits = sortedCredits
        )
    }

}
