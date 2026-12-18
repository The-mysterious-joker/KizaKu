// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.manga.translate

import android.content.Context
import android.util.LruCache
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

object NovelTranslateRuntime {
    private var dir: File? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val inflight = ConcurrentHashMap<String, Deferred<List<String>?>>()
    private val memCache = object : LruCache<String, List<String>>(24) {}

    /** Point at the app's files dir once (the cache lives under it). */
    fun configure(ctx: Context) {
        if (dir == null) {
            dir = File(ctx.applicationContext.filesDir, "novel_translate").apply { mkdirs() }
            scope.launchBlock { prune() }
        }
    }

    private fun CoroutineScope.launchBlock(block: suspend () -> Unit) {
        val job = this.async { block() }
        job.invokeOnCompletion { /* fire and forget */ }
    }

    fun clearCache() {
        memCache.evictAll()
        runCatching { dir?.listFiles()?.forEach { it.delete() } }
    }

    /** Instant 0ms memory-cache check for smooth chapter reopen/re-scroll. */
    fun peekCachedChapter(pageKey: String, st: MangaTranslateSettings): List<String>? {
        if (!st.enabled) return null
        val hk = sha1("$pageKey|${st.cacheKeyTag()}|v4")
        return memCache.get(hk)
    }

    suspend fun translateChapter(
        pageKey: String,
        paras: List<String>,
        st: MangaTranslateSettings,
        onPartialResult: ((List<String>) -> Unit)? = null
    ): List<String>? {
        if (!st.enabled || paras.isEmpty()) return null
        val hk = sha1("$pageKey|${st.cacheKeyTag()}|v4")

        memCache.get(hk)?.takeIf { it.size == paras.size }?.let { hit ->
            return hit
        }

        val d = dir ?: return null
        val cacheFile = File(d, "$hk.json")
        // Always perform disk cache read off the main thread
        val cached = withContext(Dispatchers.IO) { readCache(cacheFile, paras.size) }
        if (cached != null) {
            memCache.put(hk, cached)
            return cached
        }

        val def = inflight.getOrPut(hk) {
            scope.async { runTranslate(paras, st, onPartialResult) }
        }
        return try {
            val result = def.await()
            if (result != null) {
                memCache.put(hk, result)
                withContext(Dispatchers.IO) { writeCache(cacheFile, result) }
            }
            result
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        } finally {
            if (def.isCompleted) inflight.remove(hk, def)
        }
    }

    private suspend fun runTranslate(
        paras: List<String>,
        st: MangaTranslateSettings,
        onPartialResult: ((List<String>) -> Unit)?
    ): List<String>? = withContext(Dispatchers.IO) {
        val chunkSize = when (st.engine) {
            MangaTranslateEngine.GOOGLE -> 8
            MangaTranslateEngine.LOCAL_LLM -> 6
            else -> 24
        }
        val chunks = paras.chunked(chunkSize)
        val concurrency = if (st.engine == MangaTranslateEngine.LOCAL_LLM) 1 else 2
        val sem = Semaphore(concurrency)
        // Maintain live merged array so the reader updates smoothly chunk-by-chunk
        val liveMerged = paras.toMutableList()
        val mergeLock = Any()
        var anyTranslated = false

        coroutineScope {
            chunks.mapIndexed { chunkIdx, chunk ->
                async {
                    sem.withPermit {
                        val tr = try {
                            MangaTranslateRuntime.translateTexts(chunk, st)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            null
                        }
                        if (tr != null) {
                            val startIdx = chunkIdx * chunkSize
                            var chunkChanged = false
                            val snapshot: List<String>? = synchronized(mergeLock) {
                                for (i in chunk.indices) {
                                    val t = tr.getOrNull(i)?.trim().orEmpty()
                                    if (t.isNotBlank() && startIdx + i < liveMerged.size) {
                                        liveMerged[startIdx + i] = t
                                        chunkChanged = true
                                        anyTranslated = true
                                    }
                                }
                                if (chunkChanged) liveMerged.toList() else null
                            }
                            if (snapshot != null && onPartialResult != null) {
                                onPartialResult(snapshot)
                            }
                        }
                    }
                }
            }.awaitAll()
        }

        if (!anyTranslated) return@withContext null
        synchronized(mergeLock) { liveMerged.toList() }
    }

    private fun readCache(f: File, expectedSize: Int): List<String>? {
        if (!f.exists()) return null
        return try {
            val arr = JSONObject(f.readText()).optJSONArray("p") ?: return null
            if (arr.length() != expectedSize) return null
            List(arr.length()) { i -> arr.optString(i, "") }
        } catch (_: Exception) {
            null
        }
    }

    private fun writeCache(f: File, paras: List<String>) {
        try {
            val arr = JSONArray()
            for (p in paras) arr.put(p)
            f.writeText(JSONObject().put("p", arr).toString())
        } catch (_: Exception) {
        }
    }

    private fun prune() {
        try {
            val d = dir ?: return
            val cutoff = System.currentTimeMillis() - 14L * 24 * 60 * 60 * 1000
            d.listFiles()?.forEach { if (it.lastModified() < cutoff) it.delete() }
        } catch (_: Exception) {
        }
    }

    private fun sha1(s: String): String {
        val md = MessageDigest.getInstance("SHA-1")
        return md.digest(s.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
    }
}
