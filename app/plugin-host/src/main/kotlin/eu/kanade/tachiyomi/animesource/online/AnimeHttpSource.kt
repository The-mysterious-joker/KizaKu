@file:Suppress("unused")

package eu.kanade.tachiyomi.animesource.online

import eu.kanade.tachiyomi.animesource.AnimeCatalogueSource
import eu.kanade.tachiyomi.animesource.model.AnimeFilterList
import eu.kanade.tachiyomi.animesource.model.AnimesPage
import eu.kanade.tachiyomi.animesource.model.SAnime
import eu.kanade.tachiyomi.animesource.model.SEpisode
import eu.kanade.tachiyomi.animesource.model.Video
import eu.kanade.tachiyomi.network.GET
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.network.awaitSuccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Headers
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import rx.Observable
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.get
import java.net.URI
import java.security.MessageDigest

abstract class AnimeHttpSource : AnimeCatalogueSource {

    protected val network: NetworkHelper by lazy { Injekt.get() }

    abstract val baseUrl: String

    open fun getHomeUrl(): String = baseUrl

    open val versionId: Int = 1

    override val id: Long by lazy {
        val key = "${name.lowercase()}/$lang/$versionId"
        val bytes = MessageDigest.getInstance("MD5").digest(key.toByteArray())
        (0..7).map { bytes[it].toLong() and 0xff shl 8 * (7 - it) }
            .reduce(Long::or) and Long.MAX_VALUE
    }

    val headers: Headers by lazy { headersBuilder().build() }

    open val client: OkHttpClient
        get() = network.client

    protected open fun headersBuilder(): Headers.Builder = Headers.Builder().apply {
        add(
            "User-Agent",
            "Mozilla/5.0 (Linux; Android 14; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
        )
    }

    override fun toString(): String = "$name (${lang.uppercase()})"

    private fun isOverridden(methodName: String, vararg params: Class<*>): Boolean {
        return runCatching {
            val method = javaClass.getMethod(methodName, *params)
            method.declaringClass != AnimeHttpSource::class.java
        }.getOrDefault(false)
    }

    private fun isProtectedOverridden(
        methodName: String,
        vararg params: Class<*>,
        ignoreParsedBase: Boolean = false
    ): Boolean {
        var cls: Class<*>? = javaClass
        while (cls != null && cls != AnimeHttpSource::class.java) {
            if (!ignoreParsedBase || cls != ParsedAnimeHttpSource::class.java) {
                val found = runCatching { cls!!.getDeclaredMethod(methodName, *params) }.isSuccess
                if (found) return true
            }
            cls = cls.superclass
        }
        return false
    }

    override suspend fun getPopularAnime(page: Int): AnimesPage = withContext(Dispatchers.IO) {
        if (!isProtectedOverridden("popularAnimeRequest", Int::class.javaPrimitiveType!!) &&
            isOverridden("fetchPopularAnime", Int::class.javaPrimitiveType!!)
        ) {
            @Suppress("DEPRECATION")
            return@withContext fetchPopularAnime(page).toBlocking().first()
        }
        try {
            val req = popularAnimeRequest(page)
            val resp = client.newCall(req).awaitSuccess()
            popularAnimeParse(resp)
        } catch (uoe: UnsupportedOperationException) {
            if (isOverridden("fetchPopularAnime", Int::class.javaPrimitiveType!!)) {
                @Suppress("DEPRECATION")
                fetchPopularAnime(page).toBlocking().first()
            } else throw uoe
        }
    }

    override suspend fun getLatestUpdates(page: Int): AnimesPage = withContext(Dispatchers.IO) {
        if (!isProtectedOverridden("latestUpdatesRequest", Int::class.javaPrimitiveType!!) &&
            isOverridden("fetchLatestUpdates", Int::class.javaPrimitiveType!!)
        ) {
            @Suppress("DEPRECATION")
            return@withContext fetchLatestUpdates(page).toBlocking().first()
        }
        try {
            val req = latestUpdatesRequest(page)
            val resp = client.newCall(req).awaitSuccess()
            latestUpdatesParse(resp)
        } catch (uoe: UnsupportedOperationException) {
            if (isOverridden("fetchLatestUpdates", Int::class.javaPrimitiveType!!)) {
                @Suppress("DEPRECATION")
                fetchLatestUpdates(page).toBlocking().first()
            } else throw uoe
        }
    }

    override suspend fun getSearchAnime(page: Int, query: String, filters: AnimeFilterList): AnimesPage =
        withContext(Dispatchers.IO) {
            if (!isProtectedOverridden(
                    "searchAnimeRequest",
                    Int::class.javaPrimitiveType!!,
                    String::class.java,
                    AnimeFilterList::class.java
                ) &&
                isOverridden(
                    "fetchSearchAnime",
                    Int::class.javaPrimitiveType!!,
                    String::class.java,
                    AnimeFilterList::class.java
                )
            ) {
                @Suppress("DEPRECATION")
                return@withContext fetchSearchAnime(page, query, filters).toBlocking().first()
            }
            try {
                val req = searchAnimeRequest(page, query, filters)
                val resp = client.newCall(req).awaitSuccess()
                searchAnimeParse(resp)
            } catch (uoe: UnsupportedOperationException) {
                if (isOverridden(
                        "fetchSearchAnime",
                        Int::class.javaPrimitiveType!!,
                        String::class.java,
                        AnimeFilterList::class.java
                    )
                ) {
                    @Suppress("DEPRECATION")
                    fetchSearchAnime(page, query, filters).toBlocking().first()
                } else throw uoe
            }
        }

    override suspend fun getAnimeDetails(anime: SAnime): SAnime = withContext(Dispatchers.IO) {
        val hasConcreteParse = isProtectedOverridden("animeDetailsParse", Response::class.java, ignoreParsedBase = true) ||
            isProtectedOverridden("animeDetailsParse", org.jsoup.nodes.Document::class.java, ignoreParsedBase = true)
        if (!isOverridden("animeDetailsRequest", SAnime::class.java) &&
            !hasConcreteParse &&
            isOverridden("fetchAnimeDetails", SAnime::class.java)
        ) {
            @Suppress("DEPRECATION")
            return@withContext fetchAnimeDetails(anime).toBlocking().first().also { parsed ->
                normalizeAnime(parsed, anime)
            }
        }
        try {
            val resp = client.newCall(animeDetailsRequest(anime)).awaitSuccess()
            animeDetailsParse(resp).also { parsed -> normalizeAnime(parsed, anime) }
        } catch (uoe: UnsupportedOperationException) {
            if (isOverridden("fetchAnimeDetails", SAnime::class.java)) {
                @Suppress("DEPRECATION")
                fetchAnimeDetails(anime).toBlocking().first().also { parsed -> normalizeAnime(parsed, anime) }
            } else {
                anime.apply { initialized = true }
            }
        }
    }

    private fun normalizeAnime(parsed: SAnime, seed: SAnime) {
        if (parsed.url.isBlank()) parsed.url = seed.url
        if (parsed.title.isBlank()) parsed.title = seed.title
        if (parsed.thumbnail_url.isNullOrBlank()) parsed.thumbnail_url = seed.thumbnail_url
        parsed.initialized = true
    }

    override suspend fun getEpisodeList(anime: SAnime): List<SEpisode> = withContext(Dispatchers.IO) {
        val hasConcreteParse = isProtectedOverridden("episodeListParse", Response::class.java, ignoreParsedBase = true) ||
            isProtectedOverridden("episodeListSelector", ignoreParsedBase = true)
        if (!isOverridden("episodeListRequest", SAnime::class.java) &&
            !hasConcreteParse &&
            isOverridden("fetchEpisodeList", SAnime::class.java)
        ) {
            @Suppress("DEPRECATION")
            return@withContext fetchEpisodeList(anime).toBlocking().first()
        }
        try {
            val resp = client.newCall(episodeListRequest(anime)).awaitSuccess()
            episodeListParse(resp)
        } catch (uoe: UnsupportedOperationException) {
            if (isOverridden("fetchEpisodeList", SAnime::class.java)) {
                @Suppress("DEPRECATION")
                fetchEpisodeList(anime).toBlocking().first()
            } else throw uoe
        }
    }

    override suspend fun getVideoList(episode: SEpisode): List<Video> = withContext(Dispatchers.IO) {
        val directUrl = resolveUrl(episode.url)
        if (directUrl.startsWith("magnet:", ignoreCase = true) ||
            directUrl.endsWith(".torrent", ignoreCase = true) ||
            directUrl.endsWith(".m3u8", ignoreCase = true) ||
            directUrl.endsWith(".mp4", ignoreCase = true) ||
            directUrl.endsWith(".mkv", ignoreCase = true)
        ) {
            return@withContext listOf(
                Video(url = directUrl, quality = episode.name.ifBlank { "Auto" }, videoUrl = directUrl, headers = headers)
            )
        }

        val hasConcreteParse =
            isProtectedOverridden("videoListParse", Response::class.java, ignoreParsedBase = true) ||
                isProtectedOverridden("videoListSelector", ignoreParsedBase = true)

        if (!hasConcreteParse && isOverridden("fetchVideoList", SEpisode::class.java)) {
            @Suppress("DEPRECATION")
            return@withContext fetchVideoList(episode).toBlocking().first()
        }

        try {
            val resp = client.newCall(videoListRequest(episode)).awaitSuccess()
            try {
                val parsed = videoListParse(resp)
                if (parsed.isNotEmpty()) return@withContext parsed
            } catch (_: UnsupportedOperationException) {
                // Fall through to HTML/Rx fallback below.
            }
            val bodyStr = runCatching { resp.peekBody(512 * 1024L).string() }.getOrNull().orEmpty()
            extractFallbackVideosFromBody(bodyStr, directUrl).ifEmpty {
                if (isOverridden("fetchVideoList", SEpisode::class.java)) {
                    @Suppress("DEPRECATION")
                    fetchVideoList(episode).toBlocking().first()
                } else emptyList()
            }
        } catch (uoe: UnsupportedOperationException) {
            if (isOverridden("fetchVideoList", SEpisode::class.java)) {
                @Suppress("DEPRECATION")
                fetchVideoList(episode).toBlocking().first()
            } else emptyList()
        }
    }

    private fun extractFallbackVideosFromBody(body: String, pageUrl: String): List<Video> {
        if (body.isBlank()) return emptyList()
        val found = LinkedHashSet<String>()
        val mediaRegex = Regex(
            """(https?://[^\s"'<>\]+\.(?:m3u8|mp4|mkv|webm|mpd)(?:\?[^\s"'<>\]*)?|magnet:\?xt=urn:btih:[^\s"'<>\]+)""",
            RegexOption.IGNORE_CASE
        )
        mediaRegex.findAll(body).forEach { m ->
            if (found.size < 16) found.add(m.groupValues[1])
        }
        return found.mapIndexed { idx, link ->
            Video(
                url = pageUrl,
                quality = if (link.startsWith("magnet:", true)) "Torrent #${idx + 1}" else "Mirror #${idx + 1}",
                videoUrl = link,
                headers = headers
            )
        }
    }

    open suspend fun getVideoUrl(video: Video): String = withContext(Dispatchers.IO) {
        val existing = video.videoUrl ?: video.url
        if (existing.isNotBlank()) return@withContext existing
        val req = videoUrlRequest(video)
        val resp = client.newCall(req).awaitSuccess()
        videoUrlParse(resp)
    }

    @Suppress("DEPRECATION")
    override fun fetchPopularAnime(page: Int): Observable<AnimesPage> =
        Observable.fromCallable { kotlinx.coroutines.runBlocking { getPopularAnime(page) } }

    @Suppress("DEPRECATION")
    override fun fetchLatestUpdates(page: Int): Observable<AnimesPage> =
        Observable.fromCallable { kotlinx.coroutines.runBlocking { getLatestUpdates(page) } }

    @Suppress("DEPRECATION")
    override fun fetchSearchAnime(page: Int, query: String, filters: AnimeFilterList): Observable<AnimesPage> =
        Observable.fromCallable { kotlinx.coroutines.runBlocking { getSearchAnime(page, query, filters) } }

    @Suppress("DEPRECATION")
    override fun fetchAnimeDetails(anime: SAnime): Observable<SAnime> =
        Observable.fromCallable { kotlinx.coroutines.runBlocking { getAnimeDetails(anime) } }

    @Suppress("DEPRECATION")
    override fun fetchEpisodeList(anime: SAnime): Observable<List<SEpisode>> =
        Observable.fromCallable { kotlinx.coroutines.runBlocking { getEpisodeList(anime) } }

    @Suppress("DEPRECATION")
    override fun fetchVideoList(episode: SEpisode): Observable<List<Video>> =
        Observable.fromCallable { kotlinx.coroutines.runBlocking { getVideoList(episode) } }

    protected open fun popularAnimeRequest(page: Int): Request =
        throw UnsupportedOperationException("popularAnimeRequest not implemented")

    protected open fun popularAnimeParse(response: Response): AnimesPage =
        throw UnsupportedOperationException("popularAnimeParse not implemented")

    protected open fun latestUpdatesRequest(page: Int): Request =
        throw UnsupportedOperationException("latestUpdatesRequest not implemented")

    protected open fun latestUpdatesParse(response: Response): AnimesPage =
        throw UnsupportedOperationException("latestUpdatesParse not implemented")

    protected open fun searchAnimeRequest(page: Int, query: String, filters: AnimeFilterList): Request =
        throw UnsupportedOperationException("searchAnimeRequest not implemented")

    protected open fun searchAnimeParse(response: Response): AnimesPage =
        throw UnsupportedOperationException("searchAnimeParse not implemented")

    open fun animeDetailsRequest(anime: SAnime): Request = GET(resolveUrl(anime.url), headers)

    protected open fun animeDetailsParse(response: Response): SAnime =
        throw UnsupportedOperationException("animeDetailsParse not implemented")

    open fun episodeListRequest(anime: SAnime): Request = GET(resolveUrl(anime.url), headers)

    protected open fun episodeListParse(response: Response): List<SEpisode> =
        throw UnsupportedOperationException("episodeListParse not implemented")

    open fun videoListRequest(episode: SEpisode): Request = GET(resolveUrl(episode.url), headers)

    protected open fun videoListParse(response: Response): List<Video> =
        throw UnsupportedOperationException("videoListParse not implemented")

    open fun videoUrlRequest(video: Video): Request = GET(resolveUrl(video.url), headers)

    protected open fun videoUrlParse(response: Response): String =
        throw UnsupportedOperationException("videoUrlParse not implemented")

    open fun List<Video>.sort(): List<Video> = this

    private fun resolveUrl(raw: String): String = when {
        raw.startsWith("magnet:", ignoreCase = true) ||
            raw.startsWith("http://", ignoreCase = true) ||
            raw.startsWith("https://", ignoreCase = true) -> raw
        raw.startsWith("//") -> "https:$raw"
        else -> baseUrl + raw
    }

    fun SEpisode.setUrlWithoutDomain(url: String) {
        this.url = getUrlWithoutDomain(url)
    }

    fun SAnime.setUrlWithoutDomain(url: String) {
        this.url = getUrlWithoutDomain(url)
    }

    private fun getUrlWithoutDomain(orig: String): String {
        return try {
            val uri = URI(orig.replace(" ", "%20"))
            var out = uri.path ?: ""
            uri.query?.let { out += "?$it" }
            uri.fragment?.let { out += "#$it" }
            out
        } catch (_: Exception) {
            orig
        }
    }

    open fun getAnimeUrl(anime: SAnime): String = resolveUrl(anime.url)

    open fun getEpisodeUrl(episode: SEpisode): String = resolveUrl(episode.url)
}
