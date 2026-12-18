// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.core.download

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.kestrel.core.network.KestrelCookieJar
import com.kestrel.core.preferences.KestrelAtelierStore
import com.kestrel.core.preferences.KestrelSystemDeckStore
import com.kestrel.domain.model.DownloadStatus
import com.kestrel.domain.model.DownloadTask
import com.kestrel.domain.model.Episode
import com.kestrel.domain.model.MediaDetails
import com.kestrel.domain.model.MediaType
import com.kestrel.domain.model.ResolvedLinks
import com.kestrel.domain.model.StreamFormat
import com.kestrel.domain.model.StreamMetadataParser
import com.kestrel.domain.model.StreamSource
import com.kestrel.domain.playback.PlaybackSession
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.RandomAccessFile
import java.net.URI
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.SynchronousQueue
import java.util.concurrent.ThreadFactory
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicLongArray
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec
import javax.inject.Inject
import javax.inject.Singleton

/**
 * High-speed multi-connection download engine wired live to [KestrelSystemDeckStore.current.transferVault]:
 * - Vault Storage Folder (default Internal Vault or SAF export mirror)
 * - Global Parallel Queue Cap (1..8 active jobs, automatic queue promotion)
 * - Configurable HLS Stream Lanes (1..16 concurrent M3U8 segment workers)
 * - Configurable File Split Streams (1..12 concurrent HTTP byte-range chunks)
 * - Rich Completion Alerts with poster artwork via NotificationCompat
 */
@Singleton
class HighSpeedDownloadManager @Inject constructor(
    @ApplicationContext private val context: Context,
    baseOkHttpClient: OkHttpClient,
    private val json: Json
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val turboClient: OkHttpClient = baseOkHttpClient.newBuilder()
        .dispatcher(
            Dispatcher(createTurboExecutor()).apply {
                maxRequests = 128
                maxRequestsPerHost = 32
            }
        )
        .connectionPool(ConnectionPool(32, 5, TimeUnit.MINUTES))
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val downloadsDir: File by lazy {
        val base = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: context.filesDir
        File(base, "KestrelDownloads").apply { mkdirs() }
    }

    private val indexFile: File by lazy { File(downloadsDir, "downloads_index.json") }
    private val indexLock = Any()
    private val queueLock = Any()
    private val activeJobs = ConcurrentHashMap<String, Job>()

    private val _downloads = MutableStateFlow<List<DownloadTask>>(emptyList())
    val downloads: StateFlow<List<DownloadTask>> = _downloads.asStateFlow()

    init {
        KestrelSystemDeckStore.initialize(context)
        scope.launch { loadPersistedIndex() }
    }

    private fun resolveTargetBaseDir(): File {
        val customUri = KestrelSystemDeckStore.current.transferVault.vaultDirectoryUri.trim()
        if (customUri.isNotBlank() && !customUri.startsWith("content://")) {
            val customDir = File(customUri)
            if ((customDir.exists() || customDir.mkdirs()) && customDir.canWrite()) {
                return customDir
            }
        }
        return downloadsDir
    }

    fun enqueueDownload(
        details: MediaDetails,
        episode: Episode?,
        source: StreamSource,
        qualityLabel: String? = null,
        languageLabel: String? = null
    ): DownloadTask {
        val resolvedQuality = qualityLabel?.takeIf { it.isNotBlank() }
            ?: StreamMetadataParser.parseQuality(source)
        val resolvedLanguage = languageLabel?.takeIf { it.isNotBlank() }
            ?: StreamMetadataParser.parseLanguage(source)

        val epLabel = episode?.let { ep ->
            when {
                ep.season != null && ep.episodeNumber != null ->
                    "S${ep.season}E${ep.episodeNumber} • ${ep.name}"
                ep.episodeNumber != null -> "Episode ${ep.episodeNumber} • ${ep.name}"
                else -> ep.name
            }
        }

        val existing = _downloads.value.firstOrNull {
            it.streamUrl == source.url &&
                it.episodeId == episode?.id &&
                it.status in setOf(DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED, DownloadStatus.COMPLETED)
        }
        if (existing != null) {
            if (existing.status == DownloadStatus.QUEUED) dispatchQueuedTasks()
            return existing
        }

        val id = "dl_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val extension = inferFileExtension(source)
        val safeName = buildSafeFileName(
            title = details.title,
            episode = episode,
            quality = resolvedQuality,
            language = resolvedLanguage,
            idSuffix = id.takeLast(5),
            ext = extension
        )
        val targetPath = File(resolveTargetBaseDir(), safeName).absolutePath

        val task = DownloadTask(
            id = id,
            mediaId = details.id,
            providerId = source.providerId.ifBlank { details.providerId },
            providerName = source.providerName.ifBlank { details.providerName },
            title = details.title,
            mediaType = details.type,
            episodeId = episode?.id,
            episodeLabel = epLabel,
            seasonNumber = episode?.season,
            episodeNumber = episode?.episodeNumber,
            posterUrl = episode?.posterUrl ?: details.posterUrl ?: details.backdropUrl,
            streamUrl = source.url,
            serverName = source.extractorName.ifBlank { source.providerName.ifBlank { "Direct Server" } },
            qualityLabel = resolvedQuality,
            languageLabel = resolvedLanguage,
            format = source.format,
            headers = source.headers,
            referer = source.referer,
            localFilePath = targetPath,
            status = DownloadStatus.QUEUED,
            createdAtEpochMs = System.currentTimeMillis()
        )

        _downloads.update { listOf(task) + it }
        persistIndexAsync()
        dispatchQueuedTasks()
        return task
    }

    fun enqueueMusicDownload(
        videoId: String,
        title: String,
        artistName: String,
        artworkUrl: String?,
        streamUrl: String,
        qualityLabel: String = "High Audio",
        headers: Map<String, String> = emptyMap(),
        mimeType: String? = null
    ): DownloadTask {
        val existing = _downloads.value.firstOrNull {
            it.providerId == MUSIC_PROVIDER_ID &&
                it.mediaId == videoId &&
                it.status in setOf(DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED, DownloadStatus.COMPLETED)
        }
        if (existing != null) {
            if (existing.status == DownloadStatus.QUEUED) dispatchQueuedTasks()
            return existing
        }

        val musicDir = File(resolveTargetBaseDir(), "Music").apply { mkdirs() }
        val ext = when {
            mimeType?.contains("webm", ignoreCase = true) == true ||
                streamUrl.contains("mime=audio%2Fwebm", ignoreCase = true) ||
                streamUrl.contains("mime=audio/webm", ignoreCase = true) -> "webm"
            mimeType?.contains("opus", ignoreCase = true) == true -> "opus"
            mimeType?.contains("mpeg", ignoreCase = true) == true -> "mp3"
            streamUrl.contains(".mp3", ignoreCase = true) -> "mp3"
            streamUrl.contains(".m3u8", ignoreCase = true) -> "ts"
            else -> "m4a"
        }
        val id = "mus_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val safeBase = "${title}_${artistName}_${id.takeLast(5)}"
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .replace(Regex("_+"), "_")
            .take(88)
        val targetPath = File(musicDir, "$safeBase.$ext").absolutePath
        val format = if (streamUrl.contains(".m3u8", ignoreCase = true)) StreamFormat.HLS else StreamFormat.MP4

        val task = DownloadTask(
            id = id,
            mediaId = videoId,
            providerId = MUSIC_PROVIDER_ID,
            providerName = "Kestrel Music",
            title = title,
            mediaType = MediaType.OTHER,
            episodeId = videoId,
            episodeLabel = artistName.ifBlank { "Music Track" },
            posterUrl = artworkUrl,
            streamUrl = streamUrl,
            serverName = "YouTube Music",
            qualityLabel = qualityLabel,
            languageLabel = "Audio",
            format = format,
            headers = headers,
            referer = "https://music.youtube.com/",
            localFilePath = targetPath,
            status = DownloadStatus.QUEUED,
            createdAtEpochMs = System.currentTimeMillis()
        )

        _downloads.update { listOf(task) + it }
        persistIndexAsync()
        dispatchQueuedTasks()
        return task
    }

    fun findCompletedMusicDownload(videoId: String): DownloadTask? =
        _downloads.value.firstOrNull {
            it.providerId == MUSIC_PROVIDER_ID &&
                it.mediaId == videoId &&
                it.status == DownloadStatus.COMPLETED &&
                it.localFilePath.isNotBlank() &&
                File(it.localFilePath).exists()
        }

    fun deleteMusicDownloadByVideoId(videoId: String) {
        val matches = _downloads.value.filter { it.providerId == MUSIC_PROVIDER_ID && it.mediaId == videoId }
        matches.forEach { cancelDownload(it.id) }
    }

    fun pauseDownload(taskId: String) {
        activeJobs.remove(taskId)?.cancel()
        updateTask(taskId) {
            if (it.status == DownloadStatus.DOWNLOADING || it.status == DownloadStatus.QUEUED) {
                it.copy(
                    status = DownloadStatus.PAUSED,
                    speedBytesPerSec = 0L,
                    activeThreads = 0
                )
            } else it
        }
        persistIndexAsync()
        dispatchQueuedTasks()
    }

    fun resumeDownload(taskId: String) {
        val current = _downloads.value.firstOrNull { it.id == taskId } ?: return
        if (current.status == DownloadStatus.COMPLETED || current.status == DownloadStatus.DOWNLOADING) return
        updateTask(taskId) {
            it.copy(
                status = DownloadStatus.QUEUED,
                errorMessage = null,
                speedBytesPerSec = 0L
            )
        }
        persistIndexAsync()
        dispatchQueuedTasks()
    }

    fun retryDownload(taskId: String) {
        resumeDownload(taskId)
    }

    fun cancelDownload(taskId: String) {
        activeJobs.remove(taskId)?.cancel()
        val task = _downloads.value.firstOrNull { it.id == taskId }
        if (task != null) {
            scope.launch {
                cleanupTempFiles(task)
                File(task.localFilePath).takeIf { it.exists() }?.delete()
            }
        }
        _downloads.update { list -> list.filterNot { it.id == taskId } }
        persistIndexAsync()
        dispatchQueuedTasks()
    }

    fun deleteDownload(taskId: String) {
        cancelDownload(taskId)
    }

    /**
     * Removes all COMPLETED and FAILED entries from the live queue index while keeping active/paused jobs untouched.
     */
    fun clearFinishedTasks() {
        _downloads.update { list ->
            list.filterNot { it.status == DownloadStatus.COMPLETED || it.status == DownloadStatus.FAILED }
        }
        persistIndexAsync()
    }

    private fun isWifiOrUnmeteredActive(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ||
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
    }

    fun buildOfflinePlaybackSession(task: DownloadTask): PlaybackSession? {
        if (task.status != DownloadStatus.COMPLETED) return null
        val file = File(task.localFilePath)
        if (!file.exists() || file.length() <= 0L) return null

        val fileUri = Uri.fromFile(file).toString()
        val offlineFormat = when (file.extension.lowercase(Locale.US)) {
            "m3u8" -> StreamFormat.HLS
            "mp4", "m4v" -> StreamFormat.MP4
            else -> StreamFormat.OTHER
        }

        val source = StreamSource(
            id = "offline_${task.id}",
            providerId = task.providerId,
            providerName = "Downloaded • ${task.providerName}",
            extractorName = "${task.serverName} (Offline • ${task.languageLabel})",
            url = fileUri,
            qualityLabel = task.qualityLabel,
            qualityScore = StreamMetadataParser.qualityRank(task.qualityLabel),
            format = offlineFormat
        )
        val episode = task.episodeId?.let { epId ->
            Episode(
                id = epId,
                name = task.episodeLabel ?: task.title,
                season = task.seasonNumber,
                episodeNumber = task.episodeNumber,
                dataUrl = fileUri,
                posterUrl = task.posterUrl
            )
        }
        val details = MediaDetails(
            id = task.mediaId,
            providerId = task.providerId,
            providerName = "Offline Downloads",
            title = task.title,
            url = fileUri,
            type = task.mediaType,
            posterUrl = task.posterUrl,
            backdropUrl = task.posterUrl,
            episodes = listOfNotNull(episode),
            playDataUrl = fileUri
        )
        return PlaybackSession(
            details = details,
            selectedEpisode = episode,
            selectedSource = source,
            links = ResolvedLinks(streams = listOf(source)),
            resumePositionMs = 0L
        )
    }

    /**
     * Promotes waiting QUEUED tasks up to the user-configured [TransferVaultConfig.parallelQueueCap].
     */
    private fun dispatchQueuedTasks() {
        synchronized(queueLock) {
            val maxActive = KestrelSystemDeckStore.current.transferVault.parallelQueueCap.coerceIn(1, 8)
            val runningCount = activeJobs.values.count { it.isActive }
            val freeSlots = (maxActive - runningCount).coerceAtLeast(0)
            if (freeSlots == 0) return

            val candidates = _downloads.value
                .filter { it.status == DownloadStatus.QUEUED && activeJobs[it.id]?.isActive != true }
                .sortedBy { it.createdAtEpochMs }
                .take(freeSlots)

            candidates.forEach { startTaskJob(it.id) }
        }
    }

    private fun startTaskJob(taskId: String) {
        if (activeJobs[taskId]?.isActive == true) return
        val job = scope.launch {
            try {
                val task = _downloads.value.firstOrNull { it.id == taskId } ?: return@launch
                if (KestrelAtelierStore.current.downloadExtras.wifiOnly && !isWifiOrUnmeteredActive()) {
                    updateTask(taskId) {
                        it.copy(
                            status = DownloadStatus.PAUSED,
                            speedBytesPerSec = 0L,
                            activeThreads = 0,
                            errorMessage = "Paused · Waiting for Wi-Fi connection"
                        )
                    }
                    persistIndex()
                    return@launch
                }
                updateTask(taskId) {
                    it.copy(
                        status = DownloadStatus.DOWNLOADING,
                        errorMessage = null,
                        speedBytesPerSec = 0L
                    )
                }

                val isHls = task.format == StreamFormat.HLS ||
                    task.streamUrl.contains(".m3u8", ignoreCase = true) ||
                    task.streamUrl.contains("m3u8", ignoreCase = true)

                if (isHls) {
                    downloadHlsTurbo(task)
                } else {
                    downloadDirectTurbo(task)
                }
            } catch (_: CancellationException) {
                // Pause or cancel requested — status already updated by caller
            } catch (t: Throwable) {
                val msg = t.message?.take(140)?.ifBlank { null }
                    ?: "Download failed. Tap retry or pick another server."
                updateTask(taskId) {
                    if (it.status == DownloadStatus.PAUSED || it.status == DownloadStatus.CANCELLED) it
                    else it.copy(
                        status = DownloadStatus.FAILED,
                        speedBytesPerSec = 0L,
                        activeThreads = 0,
                        errorMessage = msg
                    )
                }
                persistIndex()
            } finally {
                activeJobs.remove(taskId)
                dispatchQueuedTasks()
            }
        }
        activeJobs[taskId] = job
    }

    // ==================== 1. TURBO MULTI-CONNECTION DIRECT DOWNLOADER ====================

    private suspend fun downloadDirectTurbo(task: DownloadTask) {
        val probe = probeDirectStream(task)
        if (probe.isHlsPlaylist) {
            downloadHlsTurbo(task)
            return
        }

        val finalFile = File(task.localFilePath)
        val partFile = File("${task.localFilePath}.part")
        val metaFile = File("${task.localFilePath}.chunks.json")

        val configuredChunks = KestrelSystemDeckStore.current.transferVault.fileSplitStreams.coerceIn(1, DIRECT_MAX_CONNECTIONS)
        val canMultiThread = configuredChunks > 1 && probe.supportsRanges && probe.totalBytes >= MIN_MULTITHREAD_BYTES
        if (canMultiThread) {
            downloadMultiConnectionRange(
                task = task,
                totalBytes = probe.totalBytes,
                partFile = partFile,
                metaFile = metaFile,
                finalFile = finalFile,
                configuredChunks = configuredChunks
            )
        } else {
            downloadSingleConnectionResumable(
                task = task,
                knownTotalBytes = probe.totalBytes,
                supportsRanges = probe.supportsRanges,
                partFile = partFile,
                finalFile = finalFile
            )
        }
    }

    @Serializable
    private data class ChunkState(val start: Long, val end: Long, val downloaded: Long)

    @Serializable
    private data class ChunkCheckpoint(val totalBytes: Long, val chunks: List<ChunkState>)

    private suspend fun downloadMultiConnectionRange(
        task: DownloadTask,
        totalBytes: Long,
        partFile: File,
        metaFile: File,
        finalFile: File,
        configuredChunks: Int
    ) = coroutineScope {
        val maxBySize = when {
            totalBytes >= 64L * 1024 * 1024 -> DIRECT_MAX_CONNECTIONS
            totalBytes >= 16L * 1024 * 1024 -> 8
            else -> 4
        }
        val threadCount = configuredChunks.coerceAtMost(maxBySize).coerceAtLeast(1)

        val savedCheckpoint = readChunkCheckpoint(metaFile)
            ?.takeIf { it.totalBytes == totalBytes && it.chunks.size == threadCount && partFile.exists() }

        val chunkStarts = LongArray(threadCount)
        val chunkEnds = LongArray(threadCount)
        val chunkProgress = AtomicLongArray(threadCount)

        if (savedCheckpoint != null) {
            savedCheckpoint.chunks.forEachIndexed { idx, c ->
                chunkStarts[idx] = c.start
                chunkEnds[idx] = c.end
                chunkProgress.set(idx, c.downloaded.coerceIn(0L, (c.end - c.start + 1L)))
            }
        } else {
            val chunkSize = totalBytes / threadCount
            for (i in 0 until threadCount) {
                val start = i * chunkSize
                val end = if (i == threadCount - 1) totalBytes - 1L else (start + chunkSize - 1L)
                chunkStarts[i] = start
                chunkEnds[i] = end
                chunkProgress.set(i, 0L)
            }
            RandomAccessFile(partFile, "rw").use { raf ->
                raf.setLength(totalBytes)
            }
        }

        val initialDownloaded = (0 until threadCount).sumOf { chunkProgress.get(it) }
        val totalDownloaded = AtomicLong(initialDownloaded)
        val activeWorkers = AtomicInteger(0)

        updateTask(task.id) {
            it.copy(
                totalBytes = totalBytes,
                downloadedBytes = initialDownloaded,
                activeThreads = threadCount
            )
        }

        val telemetryJob = launch {
            var lastBytes = totalDownloaded.get()
            var lastTime = System.currentTimeMillis()
            var ticks = 0
            while (isActive) {
                delay(350L)
                val now = System.currentTimeMillis()
                val currentBytes = totalDownloaded.get()
                val elapsedMs = (now - lastTime).coerceAtLeast(1L)
                val deltaBytes = (currentBytes - lastBytes).coerceAtLeast(0L)
                val instantSpeed = (deltaBytes * 1000L) / elapsedMs
                lastBytes = currentBytes
                lastTime = now

                updateTask(task.id) {
                    if (it.status == DownloadStatus.DOWNLOADING) {
                        it.copy(
                            totalBytes = totalBytes,
                            downloadedBytes = currentBytes,
                            speedBytesPerSec = instantSpeed,
                            activeThreads = activeWorkers.get().coerceAtLeast(1)
                        )
                    } else it
                }
                if (++ticks % 6 == 0) {
                    writeChunkCheckpoint(metaFile, totalBytes, chunkStarts, chunkEnds, chunkProgress)
                }
            }
        }

        try {
            val workers = (0 until threadCount).map { idx ->
                async(Dispatchers.IO) {
                    activeWorkers.incrementAndGet()
                    try {
                        val expectedLen = chunkEnds[idx] - chunkStarts[idx] + 1L
                        var attempt = 0
                        while (chunkProgress.get(idx) < expectedLen && isActive) {
                            val currentOffset = chunkStarts[idx] + chunkProgress.get(idx)
                            val rangeHeader = "bytes=$currentOffset-${chunkEnds[idx]}"
                            val req = buildRequest(task, rangeHeader = rangeHeader)
                            try {
                                turboClient.newCall(req).execute().use { resp ->
                                    if (!resp.isSuccessful && resp.code != 206) {
                                        throw IOException("Chunk $idx HTTP ${resp.code}")
                                    }
                                    val body = resp.body ?: throw IOException("Empty chunk body")
                                    RandomAccessFile(partFile, "rw").use { raf ->
                                        raf.seek(currentOffset)
                                        val buffer = ByteArray(IO_BUFFER_BYTES)
                                        val input = body.byteStream()
                                        while (isActive) {
                                            val read = input.read(buffer)
                                            if (read == -1) break
                                            val remaining = expectedLen - chunkProgress.get(idx)
                                            if (remaining <= 0L) break
                                            val toWrite = minOf(read.toLong(), remaining).toInt()
                                            raf.write(buffer, 0, toWrite)
                                            chunkProgress.addAndGet(idx, toWrite.toLong())
                                            totalDownloaded.addAndGet(toWrite.toLong())
                                        }
                                    }
                                }
                                attempt = 0
                            } catch (e: Throwable) {
                                if (e is CancellationException) throw e
                                val retryLimit = if (KestrelAtelierStore.current.downloadExtras.autoRetryInterrupted) MAX_CHUNK_RETRIES else 0
                                attempt++
                                if (attempt > retryLimit || !isActive) throw e
                                delay(450L * attempt)
                            }
                        }
                    } finally {
                        activeWorkers.decrementAndGet()
                    }
                }
            }
            workers.awaitAll()
        } catch (t: Throwable) {
            writeChunkCheckpoint(metaFile, totalBytes, chunkStarts, chunkEnds, chunkProgress)
            throw t
        } finally {
            telemetryJob.cancel()
        }

        if (finalFile.exists()) finalFile.delete()
        if (!partFile.renameTo(finalFile)) {
            partFile.copyTo(finalFile, overwrite = true)
            partFile.delete()
        }
        metaFile.delete()

        val finalSize = finalFile.length().coerceAtLeast(totalBytes)
        finalizeCompletedDownload(task, finalFile, finalSize, totalSegments = task.totalSegments)
    }

    private suspend fun downloadSingleConnectionResumable(
        task: DownloadTask,
        knownTotalBytes: Long,
        supportsRanges: Boolean,
        partFile: File,
        finalFile: File
    ) = coroutineScope {
        val existingBytes = if (supportsRanges && partFile.exists()) partFile.length() else 0L
        if (!supportsRanges && partFile.exists()) partFile.delete()

        val rangeHeader = if (supportsRanges && existingBytes > 0L) "bytes=$existingBytes-" else null
        val req = buildRequest(task, rangeHeader = rangeHeader)

        val downloadedAtomic = AtomicLong(existingBytes)
        var totalBytes = knownTotalBytes

        val telemetryJob = launch {
            var lastBytes = downloadedAtomic.get()
            var lastTime = System.currentTimeMillis()
            while (isActive) {
                delay(350L)
                val now = System.currentTimeMillis()
                val cur = downloadedAtomic.get()
                val elapsed = (now - lastTime).coerceAtLeast(1L)
                val speed = ((cur - lastBytes).coerceAtLeast(0L) * 1000L) / elapsed
                lastBytes = cur
                lastTime = now
                updateTask(task.id) {
                    if (it.status == DownloadStatus.DOWNLOADING) {
                        it.copy(
                            totalBytes = totalBytes,
                            downloadedBytes = cur,
                            speedBytesPerSec = speed,
                            activeThreads = 1
                        )
                    } else it
                }
            }
        }

        try {
            turboClient.newCall(req).execute().use { response ->
                if (!response.isSuccessful && response.code != 206) {
                    throw IOException("Server returned HTTP ${response.code}")
                }
                val body = response.body ?: throw IOException("Empty response body")
                val appendMode = response.code == 206 && existingBytes > 0L
                val respLen = body.contentLength()
                if (respLen > 0L) {
                    totalBytes = if (appendMode) existingBytes + respLen else respLen
                }
                if (!appendMode) {
                    downloadedAtomic.set(0L)
                }

                FileOutputStream(partFile, appendMode).use { fos ->
                    BufferedOutputStream(fos, IO_BUFFER_BYTES).use { bos ->
                        val buffer = ByteArray(IO_BUFFER_BYTES)
                        val input = body.byteStream()
                        while (isActive) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            bos.write(buffer, 0, read)
                            downloadedAtomic.addAndGet(read.toLong())
                        }
                        bos.flush()
                    }
                }
            }
        } finally {
            telemetryJob.cancel()
        }

        if (finalFile.exists()) finalFile.delete()
        if (!partFile.renameTo(finalFile)) {
            partFile.copyTo(finalFile, overwrite = true)
            partFile.delete()
        }

        val finalSize = finalFile.length()
        finalizeCompletedDownload(task, finalFile, finalSize, totalSegments = task.totalSegments)
    }

    // ==================== 2. TURBO PARALLEL HLS / M3U8 DOWNLOADER ====================

    private suspend fun downloadHlsTurbo(task: DownloadTask) = coroutineScope {
        val playlistFetch = fetchPlaylistText(task, task.streamUrl)
        var mediaPlaylistUrl = playlistFetch.finalUrl
        var mediaPlaylistText = playlistFetch.body

        if (mediaPlaylistText.contains("#EXT-X-STREAM-INF", ignoreCase = true)) {
            val preferred = task.qualityLabel.takeUnless { it.equals("Auto", ignoreCase = true) || it.isBlank() }
                ?: KestrelAtelierStore.current.downloadExtras.preferredQuality
            val chosenVariant = pickBestHlsVariant(
                masterUrl = mediaPlaylistUrl,
                masterText = mediaPlaylistText,
                preferredQuality = preferred
            )
            if (chosenVariant != null) {
                val subFetch = fetchPlaylistText(task, chosenVariant)
                mediaPlaylistUrl = subFetch.finalUrl
                mediaPlaylistText = subFetch.body
            }
        }

        val parsed = parseMediaPlaylist(mediaPlaylistUrl, mediaPlaylistText)
        if (parsed.segments.isEmpty()) {
            throw IOException("HLS playlist contained no playable media segments")
        }

        val hlsLanes = KestrelSystemDeckStore.current.transferVault.hlsStreamLanes.coerceIn(1, HLS_MAX_CONCURRENCY)
        val stagingDir = File(downloadsDir, "${task.id}_hls_tmp").apply { mkdirs() }
        val initSegmentFile = parsed.initMapUrl?.let { File(stagingDir, "init.mp4") }
        val isFmp4 = parsed.initMapUrl != null || parsed.segments.first().url.contains(".m4s", ignoreCase = true)
        val outExt = if (isFmp4) "mp4" else "ts"
        val finalFile = File(task.localFilePath.substringBeforeLast('.') + ".$outExt")

        val keyCache = ConcurrentHashMap<String, ByteArray>()
        parsed.segments.mapNotNull { it.keyUri }.distinct().forEach { keyUri ->
            keyCache[keyUri] = fetchRawBytes(task, keyUri)
        }

        if (parsed.initMapUrl != null && initSegmentFile != null && !initSegmentFile.exists()) {
            val initBytes = fetchRawBytes(task, parsed.initMapUrl)
            initSegmentFile.writeBytes(initBytes)
        }

        val totalSegments = parsed.segments.size
        val completedSegments = AtomicInteger(0)
        val downloadedBytes = AtomicLong(0L)

        parsed.segments.forEachIndexed { idx, _ ->
            val segFile = File(stagingDir, String.format(Locale.US, "seg_%06d.bin", idx))
            if (segFile.exists() && segFile.length() > 0L) {
                completedSegments.incrementAndGet()
                downloadedBytes.addAndGet(segFile.length())
            }
        }

        updateTask(task.id) {
            it.copy(
                localFilePath = finalFile.absolutePath,
                totalSegments = totalSegments,
                completedSegments = completedSegments.get(),
                downloadedBytes = downloadedBytes.get(),
                activeThreads = hlsLanes
            )
        }

        val telemetryJob = launch {
            var lastBytes = downloadedBytes.get()
            var lastTime = System.currentTimeMillis()
            while (isActive) {
                delay(350L)
                val now = System.currentTimeMillis()
                val curBytes = downloadedBytes.get()
                val elapsed = (now - lastTime).coerceAtLeast(1L)
                val speed = ((curBytes - lastBytes).coerceAtLeast(0L) * 1000L) / elapsed
                lastBytes = curBytes
                lastTime = now
                val doneSegs = completedSegments.get()
                val estimatedTotal = if (doneSegs > 0) (curBytes / doneSegs) * totalSegments else 0L
                updateTask(task.id) {
                    if (it.status == DownloadStatus.DOWNLOADING) {
                        it.copy(
                            downloadedBytes = curBytes,
                            totalBytes = estimatedTotal,
                            completedSegments = doneSegs,
                            totalSegments = totalSegments,
                            speedBytesPerSec = speed,
                            activeThreads = hlsLanes
                        )
                    } else it
                }
            }
        }

        val semaphore = Semaphore(hlsLanes)
        try {
            val jobs = parsed.segments.mapIndexed { idx, seg ->
                async(Dispatchers.IO) {
                    val segFile = File(stagingDir, String.format(Locale.US, "seg_%06d.bin", idx))
                    if (segFile.exists() && segFile.length() > 0L) return@async
                    semaphore.withPermit {
                        var attempt = 0
                        while (isActive) {
                            try {
                                val raw = fetchRawBytes(task, seg.url)
                                val plain = if (seg.keyUri != null) {
                                    val keyBytes = keyCache[seg.keyUri] ?: fetchRawBytes(task, seg.keyUri)
                                    decryptAes128Cbc(raw, keyBytes, seg.ivBytes)
                                } else {
                                    raw
                                }
                                val tmpSeg = File(stagingDir, String.format(Locale.US, "seg_%06d.tmp", idx))
                                tmpSeg.writeBytes(plain)
                                if (!tmpSeg.renameTo(segFile)) {
                                    tmpSeg.copyTo(segFile, overwrite = true)
                                    tmpSeg.delete()
                                }
                                downloadedBytes.addAndGet(plain.size.toLong())
                                completedSegments.incrementAndGet()
                                break
                            } catch (e: Throwable) {
                                if (e is CancellationException) throw e
                                val retryLimit = if (KestrelAtelierStore.current.downloadExtras.autoRetryInterrupted) MAX_CHUNK_RETRIES else 0
                                attempt++
                                if (attempt > retryLimit || !isActive) throw e
                                delay(400L * attempt)
                            }
                        }
                    }
                }
            }
            jobs.awaitAll()
        } finally {
            telemetryJob.cancel()
        }

        val mergedTmp = File(stagingDir, "merged_output.tmp")
        FileOutputStream(mergedTmp).use { fos ->
            BufferedOutputStream(fos, IO_BUFFER_BYTES).use { bos ->
                if (initSegmentFile != null && initSegmentFile.exists()) {
                    initSegmentFile.inputStream().use { it.copyTo(bos, IO_BUFFER_BYTES) }
                }
                for (idx in 0 until totalSegments) {
                    val segFile = File(stagingDir, String.format(Locale.US, "seg_%06d.bin", idx))
                    if (segFile.exists()) {
                        segFile.inputStream().use { it.copyTo(bos, IO_BUFFER_BYTES) }
                    }
                }
                bos.flush()
            }
        }

        if (finalFile.exists()) finalFile.delete()
        if (!mergedTmp.renameTo(finalFile)) {
            mergedTmp.copyTo(finalFile, overwrite = true)
            mergedTmp.delete()
        }
        stagingDir.deleteRecursively()

        val finalSize = finalFile.length()
        finalizeCompletedDownload(task, finalFile, finalSize, totalSegments = totalSegments)
    }

    // ==================== COMPLETION: SAF EXPORT + RICH ARTWORK NOTIFICATION ====================

    private fun finalizeCompletedDownload(
        task: DownloadTask,
        finalFile: File,
        finalSize: Long,
        totalSegments: Int
    ) {
        updateTask(task.id) {
            it.copy(
                status = DownloadStatus.COMPLETED,
                localFilePath = finalFile.absolutePath,
                totalBytes = finalSize,
                downloadedBytes = finalSize,
                totalSegments = totalSegments,
                completedSegments = totalSegments,
                speedBytesPerSec = 0L,
                activeThreads = 0,
                errorMessage = null,
                completedAtEpochMs = System.currentTimeMillis()
            )
        }
        persistIndex()

        val vaultCfg = KestrelSystemDeckStore.current.transferVault
        if (vaultCfg.vaultDirectoryUri.startsWith("content://")) {
            scope.launch(Dispatchers.IO) {
                mirrorFileToSafTree(finalFile, Uri.parse(vaultCfg.vaultDirectoryUri))
            }
        }
        if (vaultCfg.richCompletionAlerts) {
            scope.launch(Dispatchers.IO) {
                postRichCompletionNotification(task, finalSize)
            }
        }
    }

    private fun mirrorFileToSafTree(sourceFile: File, treeUri: Uri) {
        runCatching {
            val resolver = context.contentResolver
            val parentDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId)
            val mime = when (sourceFile.extension.lowercase(Locale.US)) {
                "mp4", "m4v" -> "video/mp4"
                "mkv" -> "video/x-matroska"
                "webm" -> "video/webm"
                "ts" -> "video/mp2t"
                "mp3" -> "audio/mpeg"
                "m4a" -> "audio/mp4"
                else -> "application/octet-stream"
            }
            val createdUri = DocumentsContract.createDocument(resolver, parentDocUri, mime, sourceFile.name) ?: return
            resolver.openOutputStream(createdUri)?.use { out ->
                sourceFile.inputStream().use { input -> input.copyTo(out, IO_BUFFER_BYTES) }
            }
        }
    }

    private fun postRichCompletionNotification(task: DownloadTask, sizeBytes: Long) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) return
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                if (mgr != null && mgr.getNotificationChannel(DOWNLOAD_CHANNEL_ID) == null) {
                    val channel = NotificationChannel(
                        DOWNLOAD_CHANNEL_ID,
                        "Transfer Vault Alerts",
                        NotificationManager.IMPORTANCE_DEFAULT
                    ).apply {
                        description = "Rich completion alerts for offline media downloads"
                    }
                    mgr.createNotificationChannel(channel)
                }
            }

            val posterBitmap: Bitmap? = task.posterUrl?.takeIf { it.isNotBlank() }?.let { url ->
                runCatching {
                    val req = Request.Builder().url(url).build()
                    turboClient.newCall(req).execute().use { resp ->
                        if (resp.isSuccessful) {
                            resp.body?.byteStream()?.use { BitmapFactory.decodeStream(it) }
                        } else null
                    }
                }.getOrNull()
            }

            val sizeMb = String.format(Locale.US, "%.1f MB", sizeBytes / (1024.0 * 1024.0))
            val subtitle = listOfNotNull(
                task.episodeLabel?.takeIf { it.isNotBlank() },
                task.qualityLabel.takeIf { it.isNotBlank() },
                sizeMb
            ).joinToString(" · ")

            val builder = NotificationCompat.Builder(context, DOWNLOAD_CHANNEL_ID)
                .setSmallIcon(android.R.drawable.stat_sys_download_done)
                .setContentTitle("Saved to Vault: ${task.title}")
                .setContentText(subtitle)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)

            if (posterBitmap != null) {
                builder.setLargeIcon(posterBitmap)
                builder.setStyle(
                    NotificationCompat.BigPictureStyle()
                        .bigPicture(posterBitmap)
                        .bigLargeIcon(null as Bitmap?)
                        .setSummaryText(subtitle)
                )
            }

            NotificationManagerCompat.from(context).notify(task.id.hashCode(), builder.build())
        }
    }

    // ==================== NETWORK & PLAYLIST HELPERS ====================

    private data class DirectProbeResult(
        val totalBytes: Long,
        val supportsRanges: Boolean,
        val isHlsPlaylist: Boolean
    )

    private fun probeDirectStream(task: DownloadTask): DirectProbeResult {
        val probeReq = buildRequest(task, rangeHeader = "bytes=0-0")
        turboClient.newCall(probeReq).execute().use { resp ->
            val contentType = resp.header("Content-Type").orEmpty().lowercase(Locale.US)
            if (contentType.contains("mpegurl") || contentType.contains("vnd.apple.mpegurl")) {
                return DirectProbeResult(totalBytes = -1L, supportsRanges = false, isHlsPlaylist = true)
            }
            val contentRange = resp.header("Content-Range").orEmpty()
            val totalFromRange = Regex("/(\\d+)$").find(contentRange)?.groupValues?.getOrNull(1)?.toLongOrNull()
            val acceptRanges = resp.header("Accept-Ranges").orEmpty().contains("bytes", ignoreCase = true)
            if (resp.code == 206 && totalFromRange != null && totalFromRange > 0L) {
                return DirectProbeResult(totalBytes = totalFromRange, supportsRanges = true, isHlsPlaylist = false)
            }
            val contentLen = resp.header("Content-Length")?.toLongOrNull() ?: -1L
            return DirectProbeResult(
                totalBytes = totalFromRange ?: contentLen,
                supportsRanges = resp.code == 206 || acceptRanges,
                isHlsPlaylist = false
            )
        }
    }

    private data class PlaylistFetchResult(val finalUrl: String, val body: String)

    private fun fetchPlaylistText(task: DownloadTask, url: String): PlaylistFetchResult {
        val req = buildRequest(task, overrideUrl = url)
        turboClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IOException("Playlist HTTP ${resp.code}")
            val body = resp.body?.string().orEmpty()
            return PlaylistFetchResult(resp.request.url.toString(), body)
        }
    }

    private fun fetchRawBytes(task: DownloadTask, url: String): ByteArray {
        val req = buildRequest(task, overrideUrl = url)
        turboClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IOException("Segment HTTP ${resp.code}")
            return resp.body?.bytes() ?: throw IOException("Empty segment response")
        }
    }

    private fun buildRequest(
        task: DownloadTask,
        overrideUrl: String = task.streamUrl,
        rangeHeader: String? = null
    ): Request {
        val builder = Request.Builder().url(overrideUrl)
        var hasUa = false
        var hasReferer = false
        task.headers.forEach { (k, v) ->
            if (k.equals("range", ignoreCase = true)) return@forEach
            if (k.equals("user-agent", ignoreCase = true)) hasUa = true
            if (k.equals("referer", ignoreCase = true)) hasReferer = true
            builder.header(k, v)
        }
        if (!hasUa) {
            builder.header("User-Agent", KestrelCookieJar.getEffectiveUserAgent(overrideUrl))
        }
        val refererValue = task.referer
        if (!hasReferer && !refererValue.isNullOrBlank()) {
            builder.header("Referer", refererValue)
        }
        if (rangeHeader != null) {
            builder.header("Range", rangeHeader)
        }
        return builder.build()
    }

    private fun pickBestHlsVariant(masterUrl: String, masterText: String, preferredQuality: String): String? {
        data class Variant(val url: String, val height: Int, val bandwidth: Long)
        val lines = masterText.lines().map { it.trim() }
        val variants = mutableListOf<Variant>()
        var i = 0
        while (i < lines.size) {
            val line = lines[i]
            if (line.startsWith("#EXT-X-STREAM-INF", ignoreCase = true)) {
                val bw = Regex("BANDWIDTH=(\\d+)").find(line)?.groupValues?.getOrNull(1)?.toLongOrNull() ?: 0L
                val height = Regex("RESOLUTION=\\d+x(\\d+)").find(line)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
                val nextUri = lines.drop(i + 1).firstOrNull { it.isNotBlank() && !it.startsWith("#") }
                if (!nextUri.isNullOrBlank()) {
                    variants += Variant(resolveRelativeUrl(masterUrl, nextUri), height, bw)
                }
            }
            i++
        }
        if (variants.isEmpty()) return null
        val targetHeight = StreamMetadataParser.qualityRank(preferredQuality)
        val exact = variants.firstOrNull { it.height == targetHeight }
        return (exact ?: variants.maxByOrNull { it.height * 1_000_000L + it.bandwidth })?.url
    }

    private data class HlsSegment(
        val url: String,
        val keyUri: String?,
        val ivBytes: ByteArray
    )

    private data class ParsedHlsMedia(
        val initMapUrl: String?,
        val segments: List<HlsSegment>
    )

    private fun parseMediaPlaylist(playlistUrl: String, playlistText: String): ParsedHlsMedia {
        val segments = mutableListOf<HlsSegment>()
        var mediaSequence = 0L
        var currentKeyUri: String? = null
        var currentExplicitIv: ByteArray? = null
        var initMapUrl: String? = null

        val lines = playlistText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        var segIndex = 0L
        for (line in lines) {
            when {
                line.startsWith("#EXT-X-MEDIA-SEQUENCE:", ignoreCase = true) -> {
                    mediaSequence = line.substringAfter(':').trim().toLongOrNull() ?: 0L
                }
                line.startsWith("#EXT-X-MAP:", ignoreCase = true) -> {
                    val uri = Regex("URI=\"([^\"]+)\"").find(line)?.groupValues?.getOrNull(1)
                    if (!uri.isNullOrBlank()) {
                        initMapUrl = resolveRelativeUrl(playlistUrl, uri)
                    }
                }
                line.startsWith("#EXT-X-KEY:", ignoreCase = true) -> {
                    val method = Regex("METHOD=([^,\\s]+)").find(line)?.groupValues?.getOrNull(1).orEmpty()
                    if (method.equals("AES-128", ignoreCase = true)) {
                        val uri = Regex("URI=\"([^\"]+)\"").find(line)?.groupValues?.getOrNull(1)
                        currentKeyUri = uri?.let { resolveRelativeUrl(playlistUrl, it) }
                        val ivHex = Regex("IV=0x([0-9a-fA-F]+)").find(line)?.groupValues?.getOrNull(1)
                        currentExplicitIv = ivHex?.let { hexToBytes16(it) }
                    } else if (method.equals("NONE", ignoreCase = true)) {
                        currentKeyUri = null
                        currentExplicitIv = null
                    }
                }
                !line.startsWith("#") -> {
                    val seqNum = mediaSequence + segIndex
                    val iv = currentExplicitIv ?: sequenceToIv16(seqNum)
                    segments += HlsSegment(
                        url = resolveRelativeUrl(playlistUrl, line),
                        keyUri = currentKeyUri,
                        ivBytes = iv
                    )
                    segIndex++
                }
            }
        }
        return ParsedHlsMedia(initMapUrl = initMapUrl, segments = segments)
    }

    private fun resolveRelativeUrl(baseUrl: String, relative: String): String {
        if (relative.startsWith("http://", true) || relative.startsWith("https://", true)) return relative
        return runCatching { URI(baseUrl).resolve(relative).toString() }.getOrDefault(relative)
    }

    private fun decryptAes128Cbc(data: ByteArray, key: ByteArray, iv: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), IvParameterSpec(iv))
        return cipher.doFinal(data)
    }

    private fun hexToBytes16(hex: String): ByteArray {
        val padded = hex.padStart(32, '0').takeLast(32)
        return ByteArray(16) { idx ->
            padded.substring(idx * 2, idx * 2 + 2).toInt(16).toByte()
        }
    }

    private fun sequenceToIv16(seq: Long): ByteArray {
        val out = ByteArray(16)
        for (i in 0 until 8) {
            out[15 - i] = ((seq ushr (i * 8)) and 0xFF).toByte()
        }
        return out
    }

    private fun readChunkCheckpoint(file: File): ChunkCheckpoint? = runCatching {
        if (!file.exists()) return null
        json.decodeFromString(ChunkCheckpoint.serializer(), file.readText())
    }.getOrNull()

    private fun writeChunkCheckpoint(
        file: File,
        totalBytes: Long,
        starts: LongArray,
        ends: LongArray,
        progress: AtomicLongArray
    ) {
        runCatching {
            val states = starts.indices.map { idx ->
                ChunkState(start = starts[idx], end = ends[idx], downloaded = progress.get(idx))
            }
            file.writeText(json.encodeToString(ChunkCheckpoint.serializer(), ChunkCheckpoint(totalBytes, states)))
        }
    }

    private fun loadPersistedIndex() {
        val loaded = synchronized(indexLock) {
            runCatching {
                if (!indexFile.exists()) return@runCatching emptyList()
                json.decodeFromString(ListSerializer(DownloadTask.serializer()), indexFile.readText())
            }.getOrDefault(emptyList())
        }
        val normalized = loaded.map { task ->
            when {
                task.status == DownloadStatus.DOWNLOADING -> task.copy(
                    status = DownloadStatus.PAUSED,
                    speedBytesPerSec = 0L,
                    activeThreads = 0
                )
                task.status == DownloadStatus.COMPLETED && !File(task.localFilePath).exists() -> task.copy(
                    status = DownloadStatus.FAILED,
                    errorMessage = "Offline file missing from storage"
                )
                else -> task
            }
        }
        _downloads.value = normalized
    }

    private fun persistIndexAsync() {
        scope.launch { persistIndex() }
    }

    private fun persistIndex() {
        synchronized(indexLock) {
            runCatching {
                val payload = json.encodeToString(ListSerializer(DownloadTask.serializer()), _downloads.value)
                val tmp = File(downloadsDir, "downloads_index.tmp")
                tmp.writeText(payload)
                if (!tmp.renameTo(indexFile)) {
                    tmp.copyTo(indexFile, overwrite = true)
                    tmp.delete()
                }
            }
        }
    }

    private fun updateTask(taskId: String, transform: (DownloadTask) -> DownloadTask) {
        _downloads.update { list ->
            list.map { if (it.id == taskId) transform(it) else it }
        }
    }

    private fun cleanupTempFiles(task: DownloadTask) {
        File("${task.localFilePath}.part").takeIf { it.exists() }?.delete()
        File("${task.localFilePath}.chunks.json").takeIf { it.exists() }?.delete()
        File(downloadsDir, "${task.id}_hls_tmp").takeIf { it.exists() }?.deleteRecursively()
    }

    private fun inferFileExtension(source: StreamSource): String {
        val urlLower = source.url.lowercase(Locale.US)
        return when {
            source.format == StreamFormat.HLS || ".m3u8" in urlLower -> "ts"
            ".mkv" in urlLower -> "mkv"
            ".webm" in urlLower -> "webm"
            ".ts" in urlLower -> "ts"
            else -> "mp4"
        }
    }

    private fun buildSafeFileName(
        title: String,
        episode: Episode?,
        quality: String,
        language: String,
        idSuffix: String,
        ext: String
    ): String {
        val epTag = episode?.let { ep ->
            if (ep.season != null && ep.episodeNumber != null) "S${ep.season}E${ep.episodeNumber}"
            else if (ep.episodeNumber != null) "E${ep.episodeNumber}"
            else ep.name.take(18)
        }.orEmpty()
        val raw = listOf(title.take(40), epTag, quality, language, idSuffix)
            .filter { it.isNotBlank() }
            .joinToString("_")
        val safe = raw.replace(Regex("[^a-zA-Z0-9._-]"), "_").replace(Regex("_+"), "_")
        return "$safe.$ext"
    }

    private fun createTurboExecutor(): ThreadPoolExecutor {
        val counter = AtomicInteger(0)
        return ThreadPoolExecutor(
            0,
            Int.MAX_VALUE,
            60L,
            TimeUnit.SECONDS,
            SynchronousQueue(),
            ThreadFactory { r ->
                Thread(r, "kestrel-turbo-dl-${counter.incrementAndGet()}").apply { isDaemon = true }
            }
        )
    }

    companion object {
        const val DOWNLOAD_CHANNEL_ID = "kestrel_transfer_vault"
        const val MUSIC_PROVIDER_ID = "kestrel_music"
        const val DIRECT_MAX_CONNECTIONS = 12
        const val HLS_MAX_CONCURRENCY = 16
        const val IO_BUFFER_BYTES = 256 * 1024
        const val MIN_MULTITHREAD_BYTES = 4L * 1024 * 1024
        const val MAX_CHUNK_RETRIES = 4
    }
}
