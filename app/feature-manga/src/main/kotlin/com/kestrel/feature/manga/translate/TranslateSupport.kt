// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.manga.translate

import android.content.Context
import android.util.Log
import coil3.SingletonImageLoader
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext

internal object TranslateLog {
    fun log(tag: String, msg: String) {
        Log.d("KestrelTL/$tag", msg)
    }
}

internal object TranslateHttp {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val fetchScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val inflightPages = ConcurrentHashMap<String, Deferred<File?>>()

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(35, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    fun getQuiet(url: String, headers: Map<String, String> = emptyMap()): Response {
        val builder = Request.Builder()
            .url(url)
            .header(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
            )
        for ((k, v) in headers) {
            builder.header(k, v)
        }
        return client.newCall(builder.build()).execute()
    }

    fun post(url: String, body: String, headers: Map<String, String> = emptyMap()): Response {
        val builder = Request.Builder()
            .url(url)
            .post(body.toRequestBody(jsonMediaType))
        for ((k, v) in headers) {
            builder.header(k, v)
        }
        return client.newCall(builder.build()).execute()
    }

    /**
     * Fetches a manga page image into a stable cache file with:
     * 1. Instant local cache hit
     * 2. Zero-network reuse of Coil 3's disk cache snapshot (avoids double-downloading!)
     * 3. Per-URL in-flight deduplication and unique atomic temp files (prevents file corruption races)
     */
    suspend fun fetchPageFile(
        context: Context,
        imageUrl: String,
        headers: Map<String, String> = emptyMap()
    ): File? = withContext(Dispatchers.IO) {
        if (imageUrl.isBlank()) return@withContext null
        val appCtx = context.applicationContext
        val dir = File(appCtx.cacheDir, "manga_tl_pages").apply { mkdirs() }
        val key = sha1Hex(imageUrl)
        val existing = File(dir, "$key.img")
        if (existing.isFile && existing.length() > 128L) {
            return@withContext existing
        }

        val deferred = inflightPages.getOrPut(key) {
            fetchScope.async {
                downloadOrReuseCoilPage(appCtx, dir, key, existing, imageUrl, headers)
            }
        }
        try {
            deferred.await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        } finally {
            if (deferred.isCompleted) {
                inflightPages.remove(key, deferred)
            }
        }
    }

    private fun downloadOrReuseCoilPage(
        appCtx: Context,
        dir: File,
        key: String,
        existing: File,
        imageUrl: String,
        headers: Map<String, String>
    ): File? {
        if (existing.isFile && existing.length() > 128L) return existing

        // 1. Reuse already-downloaded Coil 3 disk cache entry if present (0 network bytes!)
        val copiedFromCoil = runCatching {
            val diskCache = SingletonImageLoader.get(appCtx).diskCache ?: return@runCatching false
            diskCache.openSnapshot(imageUrl)?.use { snap ->
                val srcFile = snap.data.toFile()
                if (srcFile.isFile && srcFile.length() > 128L) {
                    val tmp = File(dir, "$key.${System.nanoTime()}.part")
                    srcFile.inputStream().use { input ->
                        tmp.outputStream().use { output -> input.copyTo(output) }
                    }
                    if (tmp.length() > 128L) {
                        if (existing.exists()) existing.delete()
                        if (tmp.renameTo(existing)) return@runCatching true
                    }
                    tmp.delete()
                }
            }
            false
        }.getOrDefault(false)
        if (copiedFromCoil && existing.isFile) return existing

        // 2. Fallback: download once with unique atomic temp file
        return runCatching {
            val tmp = File(dir, "$key.${System.nanoTime()}.part")
            getQuiet(imageUrl, headers).use { resp ->
                if (!resp.isSuccessful) {
                    tmp.delete()
                    return null
                }
                val body = resp.body ?: run {
                    tmp.delete()
                    return null
                }
                tmp.outputStream().use { out ->
                    body.byteStream().use { input ->
                        input.copyTo(out)
                    }
                }
            }
            if (tmp.length() <= 128L) {
                tmp.delete()
                return null
            }
            if (existing.exists()) existing.delete()
            if (tmp.renameTo(existing)) existing else tmp
        }.getOrNull()
    }

    private fun sha1Hex(value: String): String {
        val bytes = MessageDigest.getInstance("SHA-1").digest(value.toByteArray(Charsets.UTF_8))
        return buildString(bytes.size * 2) {
            for (b in bytes) append("%02x".format(b.toInt() and 0xFF))
        }
    }
}
