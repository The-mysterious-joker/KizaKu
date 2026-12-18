package com.kestrel.pluginhost.kizaku

import com.google.gson.Gson
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

class ZakuRepoManager(
    private val engine: ZakuEngine
) {
    private val gson = Gson()
    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    /** [repoJsonUrl] = full URL of repo.json, e.g. https://<user>.github.io/Kizaku-repo/repo.json */
    suspend fun fetchRepository(repoJsonUrl: String): Result<Pair<ZakuRepoManifest, List<ZakuPluginRecord>>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val baseDirUrl = repoJsonUrl.substringBeforeLast("/")
                val repoText = downloadText(repoJsonUrl)
                val rawRepo = gson.fromJson(repoText, ZakuRepoManifest::class.java)
                    ?: error("repo.json is empty")

                val manifest = rawRepo.copy(
                    iconMedia = rawRepo.iconMedia?.let { resolveMedia(it, baseDirUrl) },
                    bannerMedia = rawRepo.bannerMedia?.let { resolveMedia(it, baseDirUrl) },
                    developers = rawRepo.developers.orEmpty().map { dev ->
                        dev.copy(profileMedia = dev.profileMedia?.let { resolveMedia(it, baseDirUrl) })
                    },
                    baseUrl = baseDirUrl
                )

                val pluginsUrl = resolveUrl(manifest.pluginListUrl, baseDirUrl)
                val pluginsJson = JsonParser.parseString(downloadText(pluginsUrl)).asJsonObject
                val pluginsArray = pluginsJson.getAsJsonArray("plugins")
                    ?: error("plugins.json has no \"plugins\" array")

                val records = pluginsArray.map { el ->
                    val record = gson.fromJson(el, ZakuPluginRecord::class.java)
                    record.copy(
                        packageUrl = resolveUrl(record.packageUrl, baseDirUrl),
                        iconMedia = record.iconMedia?.let { resolveMedia(it, baseDirUrl) },
                        isInstalled = engine.isInstalled(record.id)
                    )
                }

                manifest to records
            }
        }

    suspend fun installPlugin(record: ZakuPluginRecord): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val bytes = downloadBytes(record.packageUrl)
                engine.installAndLoad(record, bytes).getOrThrow()
                Unit
            }
        }

    suspend fun uninstallPlugin(record: ZakuPluginRecord) {
        withContext(Dispatchers.IO) { engine.unload(record.id) }
    }

    private fun resolveMedia(media: ZakuIconMediaConfig, baseDirUrl: String): ZakuIconMediaConfig {
        return media.copy(
            videoUrl = media.videoUrl?.takeIf { it.isNotBlank() }?.let { resolveUrl(it, baseDirUrl) },
            imageUrl = media.imageUrl?.takeIf { it.isNotBlank() }?.let { resolveUrl(it, baseDirUrl) }
        )
    }

    private fun resolveUrl(pathOrUrl: String, baseDirUrl: String): String {
        if (pathOrUrl.startsWith("http://") || pathOrUrl.startsWith("https://")) return pathOrUrl
        return "${baseDirUrl.trimEnd('/')}/${pathOrUrl.trimStart('/')}"
    }

    private fun downloadText(url: String): String {
        val req = Request.Builder().url(url).get().build()
        http.newCall(req).execute().use { res ->
            if (!res.isSuccessful) error("HTTP ${res.code} while fetching $url")
            return res.body?.string().orEmpty()
        }
    }

    private fun downloadBytes(url: String): ByteArray {
        val req = Request.Builder().url(url).get().build()
        http.newCall(req).execute().use { res ->
            if (!res.isSuccessful) error("HTTP ${res.code} while downloading $url")
            return res.body?.bytes() ?: ByteArray(0)
        }
    }
}
