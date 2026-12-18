// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.pluginhost.torrent

import android.content.Context
import android.net.Uri
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import fi.iki.elonen.NanoHTTPD
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.libtorrent4j.AlertListener
import org.libtorrent4j.Priority
import org.libtorrent4j.SessionManager
import org.libtorrent4j.SessionParams
import org.libtorrent4j.SettingsPack
import org.libtorrent4j.TorrentFlags
import org.libtorrent4j.TorrentHandle
import org.libtorrent4j.TorrentInfo
import org.libtorrent4j.alerts.AddTorrentAlert
import org.libtorrent4j.alerts.Alert
import org.libtorrent4j.alerts.AlertType
import org.libtorrent4j.alerts.MetadataReceivedAlert
import org.libtorrent4j.alerts.PieceFinishedAlert
import org.libtorrent4j.swig.settings_pack
import org.libtorrent4j.swig.torrent_flags_t
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.RandomAccessFile
import java.net.ServerSocket
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

data class TorrentPlaybackSession(
    val infoHash: String,
    val streamUrl: String,
    val fileName: String,
    val fileIndex: Int,
    val fileSize: Long,
    val pieceLength: Int,
    val firstPieceIndex: Int,
    val lastPieceIndex: Int
)

data class TorrentHealthSnapshot(
    val infoHash: String = "",
    val peers: Int = 0,
    val seeds: Int = 0,
    val downloadRateBytesPerSec: Long = 0L,
    val progressFraction: Float = 0f,
    val isReadyForPlayback: Boolean = false
)

/**
 * Built-in libtorrent4j + NanoHTTPD sequential BitTorrent streaming engine.
 * Converts any magnet:? URI or infoHash (including Torrentio streams without Debrid)
 * into a seekable HTTP/1.1 206 Partial Content localhost URL for lag-free ExoPlayer playback.
 */
@Singleton
class KestrelTorrentStreamingEngine @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private const val TAG = "KestrelTorrentEngine"
        private const val PREBUFFER_PIECES = 4
        private const val READ_WAIT_TIMEOUT_MS = 18_000L
        private val VIDEO_EXTENSIONS = setOf(
            "mkv", "mp4", "m4v", "webm", "mov", "avi", "ts", "m2ts", "flv"
        )
        private val PUBLIC_TRACKERS = listOf(
            "udp://tracker.opentrackr.org:1337/announce",
            "udp://open.stealth.si:80/announce",
            "udp://tracker.torrent.eu.org:451/announce",
            "udp://tracker.bittor.pw:1337/announce",
            "udp://public.popcorn-tracker.org:6969/announce",
            "udp://tracker.dler.org:6969/announce",
            "udp://exodus.desync.com:6969/announce",
            "https://tracker.tamersunion.org:443/announce"
        )
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val cacheRoot = File(context.cacheDir, "kestrel_torrent_cache").apply { mkdirs() }

    private val sessionLock = Any()
    @Volatile private var sessionStarted = false
    private val sessionManager = SessionManager()

    private val activeHandles = ConcurrentHashMap<String, TorrentHandle>()
    private val metadataWaiters = ConcurrentHashMap<String, CompletableDeferred<TorrentInfo>>()
    private val pieceWaiters = ConcurrentHashMap<String, ConcurrentHashMap<Int, CompletableDeferred<Unit>>>()

    private val _health = MutableStateFlow(TorrentHealthSnapshot())
    val health: StateFlow<TorrentHealthSnapshot> = _health.asStateFlow()

    private var proxyServer: LocalTorrentHttpServer? = null
    @Volatile private var proxyPort: Int = 0

    @Synchronized
    fun ensureStarted() {
        if (sessionStarted) return
        val pack = SettingsPack()
        pack.setBoolean(settings_pack.bool_types.enable_dht.swigValue(), true)
        pack.setBoolean(settings_pack.bool_types.enable_lsd.swigValue(), true)
        pack.setBoolean(settings_pack.bool_types.enable_upnp.swigValue(), true)
        pack.setBoolean(settings_pack.bool_types.enable_natpmp.swigValue(), true)
        pack.setInteger(settings_pack.int_types.connections_limit.swigValue(), 220)
        pack.setInteger(settings_pack.int_types.download_rate_limit.swigValue(), 0)
        pack.setInteger(settings_pack.int_types.upload_rate_limit.swigValue(), 512 * 1024)
        pack.setInteger(settings_pack.int_types.active_downloads.swigValue(), 4)
        pack.setInteger(settings_pack.int_types.alert_queue_size.swigValue(), 5000)

        sessionManager.addListener(object : AlertListener {
            override fun types(): IntArray = intArrayOf(
                AlertType.ADD_TORRENT.swig(),
                AlertType.METADATA_RECEIVED.swig(),
                AlertType.PIECE_FINISHED.swig()
            )

            override fun alert(alert: Alert<*>) {
                when (alert) {
                    is AddTorrentAlert -> {
                        val handle = alert.handle()
                        if (handle != null && handle.isValid) {
                            val hash = handle.infoHash().toHex().lowercase(Locale.US)
                            activeHandles[hash] = handle
                            handle.setFlags(TorrentFlags.SEQUENTIAL_DOWNLOAD)
                            handle.torrentFile()?.let { info ->
                                metadataWaiters[hash]?.complete(info)
                            }
                        }
                    }

                    is MetadataReceivedAlert -> {
                        val handle = alert.handle()
                        val hash = handle.infoHash().toHex().lowercase(Locale.US)
                        val info = handle.torrentFile()
                        if (info != null) {
                            metadataWaiters[hash]?.complete(info)
                        }
                    }

                    is PieceFinishedAlert -> {
                        val handle = alert.handle()
                        val hash = handle.infoHash().toHex().lowercase(Locale.US)
                        val piece = alert.pieceIndex()
                        pieceWaiters[hash]?.remove(piece)?.complete(Unit)
                        updateHealthSnapshot(handle, hash)
                    }
                }
            }
        })

        sessionManager.start(SessionParams(pack))
        val port = findFreePort()
        proxyPort = port
        proxyServer = LocalTorrentHttpServer(port).apply {
            start(NanoHTTPD.SOCKET_READ_TIMEOUT, false)
        }
        sessionStarted = true
        Log.i(TAG, "libtorrent4j + NanoHTTPD sequential engine started on 127.0.0.1:$port")
    }

    /**
     * Resolves a magnet link or infoHash into a playable localhost HTTP URL (`http://127.0.0.1:port/stream/...`).
     * Supports Torrentio `fileIdx` parameter inside magnet or explicit parameter.
     */
    suspend fun prepareSequentialStream(
        magnetOrHash: String,
        requestedFileIdx: Int? = null,
        extraTrackers: List<String> = emptyList(),
        metadataTimeoutMs: Long = 25_000L
    ): TorrentPlaybackSession = withContext(Dispatchers.IO) {
        ensureStarted()

        val magnet = normalizeMagnetUri(magnetOrHash, requestedFileIdx, extraTrackers)
        val infoHash = extractInfoHash(magnet)
            ?: throw IllegalArgumentException("Invalid magnet/infoHash: $magnetOrHash")

        val saveDir = File(cacheRoot, infoHash).apply { mkdirs() }
        val waiter = metadataWaiters.getOrPut(infoHash) { CompletableDeferred() }

        val existingHandle = activeHandles[infoHash]
        val torrentInfo: TorrentInfo = if (existingHandle != null && existingHandle.isValid && existingHandle.torrentFile() != null) {
            existingHandle.torrentFile()!!
        } else {
            sessionManager.download(magnet, saveDir, torrent_flags_t())
            withTimeoutOrNull(metadataTimeoutMs) { waiter.await() }
                ?: throw IOException("Timed out fetching torrent metadata for $infoHash (check peers/DHT)")
        }

        val handle = activeHandles[infoHash]
            ?: throw IOException("Torrent handle lost for $infoHash")

        val chosenFileIndex = selectTargetFileIndex(torrentInfo, requestedFileIdx)
        val fileStorage = torrentInfo.files()
        val fileName = fileStorage.fileName(chosenFileIndex)
        val filePathRelative = fileStorage.filePath(chosenFileIndex)
        val fileOffset = fileStorage.fileOffset(chosenFileIndex)
        val fileSize = fileStorage.fileSize(chosenFileIndex)
        val pieceLength = torrentInfo.pieceLength()
        val totalPieces = torrentInfo.numPieces()

        val firstPiece = (fileOffset / pieceLength).toInt().coerceIn(0, max(0, totalPieces - 1))
        val lastPiece = ((fileOffset + max(0L, fileSize - 1L)) / pieceLength).toInt()
            .coerceIn(firstPiece, max(0, totalPieces - 1))

        // Silence unrelated files inside multi-file packs so bandwidth goes strictly to this video
        val filePriorities = Array(fileStorage.numFiles()) { idx ->
            if (idx == chosenFileIndex) Priority.TOP_PRIORITY else Priority.IGNORE
        }
        handle.prioritizeFiles(filePriorities)
        handle.setFlags(TorrentFlags.SEQUENTIAL_DOWNLOAD)

        // Prioritize container header (first 4 pieces) and trailing moov atom (last 2 pieces) for instant ExoPlayer seek
        val headEnd = min(lastPiece, firstPiece + PREBUFFER_PIECES)
        for (p in firstPiece..headEnd) {
            handle.piecePriority(p, Priority.TOP_PRIORITY)
            handle.setPieceDeadline(p, 100 + (p - firstPiece) * 50)
        }
        val tailStart = max(firstPiece, lastPiece - 2)
        for (p in tailStart..lastPiece) {
            handle.piecePriority(p, Priority.TOP_PRIORITY)
            handle.setPieceDeadline(p, 250)
        }

        handle.resume()

        // Wait briefly for the very first header piece so ExoPlayer opens cleanly without 504
        waitForPieceRange(handle, infoHash, firstPiece, min(lastPiece, firstPiece + 1), 15_000L)
        updateHealthSnapshot(handle, infoHash)

        val encodedName = Uri.encode(fileName)
        val streamUrl = "http://127.0.0.1:$proxyPort/stream/$infoHash/$chosenFileIndex/$encodedName"

        TorrentPlaybackSession(
            infoHash = infoHash,
            streamUrl = streamUrl,
            fileName = File(filePathRelative).name,
            fileIndex = chosenFileIndex,
            fileSize = fileSize,
            pieceLength = pieceLength,
            firstPieceIndex = firstPiece,
            lastPieceIndex = lastPiece
        )
    }

    fun stopTorrent(infoHash: String, removeData: Boolean = false) {
        val norm = infoHash.lowercase(Locale.US)
        activeHandles.remove(norm)?.let { handle ->
            if (handle.isValid) {
                sessionManager.remove(handle)
            }
        }
        metadataWaiters.remove(norm)
        pieceWaiters.remove(norm)
        if (removeData) {
            File(cacheRoot, norm).deleteRecursively()
        }
    }

    fun shutdown() {
        runCatching { proxyServer?.stop() }
        proxyServer = null
        if (sessionStarted) {
            runCatching { sessionManager.stop() }
            sessionStarted = false
        }
        activeHandles.clear()
        metadataWaiters.clear()
        pieceWaiters.clear()
    }

    private suspend fun waitForPieceRange(
        handle: TorrentHandle,
        infoHash: String,
        startPiece: Int,
        endPiece: Int,
        timeoutMs: Long
    ): Boolean {
        val map = pieceWaiters.getOrPut(infoHash) { ConcurrentHashMap() }
        val startMs = System.currentTimeMillis()
        for (piece in startPiece..endPiece) {
            if (handle.havePiece(piece)) continue
            val deferred = map.getOrPut(piece) { CompletableDeferred() }
            val remaining = timeoutMs - (System.currentTimeMillis() - startMs)
            if (remaining <= 0L) return false
            handle.piecePriority(piece, Priority.TOP_PRIORITY)
            handle.setPieceDeadline(piece, 50)
            val completed = withTimeoutOrNull(remaining) { deferred.await() }
            if (completed == null && !handle.havePiece(piece)) {
                return false
            }
        }
        return true
    }

    private fun blockingWaitForPiece(handle: TorrentHandle, infoHash: String, piece: Int): Boolean {
        if (!handle.isValid) return false
        if (handle.havePiece(piece)) return true

        // Prioritize the requested piece + immediate lookahead window
        val info = handle.torrentFile() ?: return false
        val maxPiece = (info.numPieces() - 1).coerceAtLeast(0)
        val lookahead = min(maxPiece, piece + PREBUFFER_PIECES)
        for (p in piece..lookahead) {
            if (!handle.havePiece(p)) {
                handle.piecePriority(p, Priority.TOP_PRIORITY)
                handle.setPieceDeadline(p, 25 + (p - piece) * 40)
            }
        }

        val deadlineMs = System.currentTimeMillis() + READ_WAIT_TIMEOUT_MS
        while (System.currentTimeMillis() < deadlineMs) {
            if (!handle.isValid) return false
            if (handle.havePiece(piece)) return true
            Thread.sleep(60L)
        }
        return handle.havePiece(piece)
    }

    private fun selectTargetFileIndex(info: TorrentInfo, requestedFileIdx: Int?): Int {
        val storage = info.files()
        val count = storage.numFiles()
        if (requestedFileIdx != null && requestedFileIdx in 0 until count) {
            return requestedFileIdx
        }
        var bestVideoIdx = -1
        var bestVideoSize = -1L
        var largestIdx = 0
        var largestSize = -1L
        for (i in 0 until count) {
            val size = storage.fileSize(i)
            val ext = storage.fileName(i).substringAfterLast('.', "").lowercase(Locale.US)
            if (size > largestSize) {
                largestSize = size
                largestIdx = i
            }
            if (ext in VIDEO_EXTENSIONS && size > bestVideoSize) {
                bestVideoSize = size
                bestVideoIdx = i
            }
        }
        return if (bestVideoIdx >= 0) bestVideoIdx else largestIdx
    }

    private fun normalizeMagnetUri(raw: String, requestedFileIdx: Int?, extraTrackers: List<String>): String {
        val trimmed = raw.trim()
        val baseMagnet = if (trimmed.startsWith("magnet:", ignoreCase = true)) {
            trimmed
        } else {
            val cleanHash = trimmed.removePrefix("urn:btih:").lowercase(Locale.US)
            "magnet:?xt=urn:btih:$cleanHash"
        }
        val sb = StringBuilder(baseMagnet)
        val trackers = (PUBLIC_TRACKERS + extraTrackers).distinct()
        trackers.forEach { tr ->
            val clean = tr.removePrefix("tracker:").trim()
            if (clean.startsWith("udp://") || clean.startsWith("http://") || clean.startsWith("https://")) {
                if (!baseMagnet.contains(clean, ignoreCase = true)) {
                    sb.append("&tr=").append(Uri.encode(clean))
                }
            }
        }
        if (requestedFileIdx != null && !baseMagnet.contains("so=")) {
            sb.append("&so=").append(requestedFileIdx)
        }
        return sb.toString()
    }

    private fun extractInfoHash(magnet: String): String? {
        val match = Regex("urn:btih:([a-fA-F0-9]{40}|[A-Za-z2-7]{32})", RegexOption.IGNORE_CASE).find(magnet)
            ?: return null
        return match.groupValues[1].lowercase(Locale.US)
    }

    private fun updateHealthSnapshot(handle: TorrentHandle, infoHash: String) {
        val status = runCatching { handle.status() }.getOrNull() ?: return
        _health.value = TorrentHealthSnapshot(
            infoHash = infoHash,
            peers = status.numPeers(),
            seeds = status.numSeeds(),
            downloadRateBytesPerSec = status.downloadRate().toLong(),
            progressFraction = status.progress(),
            isReadyForPlayback = status.progress() > 0.005f || handle.havePiece(0)
        )
    }

    private fun findFreePort(): Int = ServerSocket(0).use { it.localPort }

    private inner class LocalTorrentHttpServer(port: Int) : NanoHTTPD("127.0.0.1", port) {
        override fun serve(session: IHTTPSession): Response {
            val segments = session.uri.trim('/').split('/')
            if (segments.size < 3 || segments[0] != "stream") {
                return newFixedLengthResponse(Response.Status.NOT_FOUND, MIME_PLAINTEXT, "Not Found")
            }
            val infoHash = segments[1].lowercase(Locale.US)
            val fileIdx = segments[2].toIntOrNull()
                ?: return newFixedLengthResponse(Response.Status.BAD_REQUEST, MIME_PLAINTEXT, "Bad file index")

            val handle = activeHandles[infoHash]
                ?: return newFixedLengthResponse(Response.Status.NOT_FOUND, MIME_PLAINTEXT, "Torrent session expired")
            val info = handle.torrentFile()
                ?: return newFixedLengthResponse(Response.Status.SERVICE_UNAVAILABLE, MIME_PLAINTEXT, "Metadata loading")

            val files = info.files()
            if (fileIdx !in 0 until files.numFiles()) {
                return newFixedLengthResponse(Response.Status.NOT_FOUND, MIME_PLAINTEXT, "Invalid file index")
            }

            val fileLength = files.fileSize(fileIdx)
            val fileOffsetInTorrent = files.fileOffset(fileIdx)
            val filePath = File(File(cacheRoot, infoHash), files.filePath(fileIdx))
            val mimeType = guessVideoMime(files.fileName(fileIdx))

            val rangeHeader = session.headers["range"] ?: session.headers["Range"]
            var start = 0L
            var end = (fileLength - 1L).coerceAtLeast(0L)
            var isPartial = false

            if (!rangeHeader.isNullOrBlank() && rangeHeader.startsWith("bytes=")) {
                val spec = rangeHeader.removePrefix("bytes=").substringBefore(',').trim()
                val dashIdx = spec.indexOf('-')
                if (dashIdx >= 0) {
                    val startStr = spec.substring(0, dashIdx).trim()
                    val endStr = spec.substring(dashIdx + 1).trim()
                    if (startStr.isNotEmpty()) {
                        start = startStr.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
                        end = endStr.toLongOrNull()?.coerceAtMost(fileLength - 1L) ?: (fileLength - 1L)
                    } else if (endStr.isNotEmpty()) {
                        val suffix = endStr.toLongOrNull() ?: 0L
                        start = (fileLength - suffix).coerceAtLeast(0L)
                        end = fileLength - 1L
                    }
                    isPartial = true
                }
            }

            if (start >= fileLength || start > end) {
                val errResp = newFixedLengthResponse(Response.Status.RANGE_NOT_SATISFIABLE, MIME_PLAINTEXT, "")
                errResp.addHeader("Content-Range", "bytes */$fileLength")
                return errResp
            }

            val contentLength = (end - start) + 1L
            val stream = TorrentPieceInputStream(
                handle = handle,
                info = info,
                infoHash = infoHash,
                file = filePath,
                fileOffsetInTorrent = fileOffsetInTorrent,
                startOffsetInFile = start,
                totalToRead = contentLength
            )

            val status = if (isPartial) Response.Status.PARTIAL_CONTENT else Response.Status.OK
            return newFixedLengthResponse(status, mimeType, stream, contentLength).apply {
                addHeader("Accept-Ranges", "bytes")
                addHeader("Content-Length", contentLength.toString())
                if (isPartial) {
                    addHeader("Content-Range", "bytes $start-$end/$fileLength")
                }
            }
        }

        private fun guessVideoMime(name: String): String = when (name.substringAfterLast('.', "").lowercase(Locale.US)) {
            "mp4", "m4v" -> "video/mp4"
            "webm" -> "video/webm"
            "ts", "m2ts" -> "video/mp2t"
            "mkv" -> "video/x-matroska"
            else -> "video/mp4"
        }
    }

    private inner class TorrentPieceInputStream(
        private val handle: TorrentHandle,
        private val info: TorrentInfo,
        private val infoHash: String,
        private val file: File,
        private val fileOffsetInTorrent: Long,
        private val startOffsetInFile: Long,
        private val totalToRead: Long
    ) : InputStream() {
        private val pieceLength = info.pieceLength().toLong()
        private var currentFilePos = startOffsetInFile
        private var bytesRemaining = totalToRead
        private var raf: RandomAccessFile? = null

        override fun read(): Int {
            val buf = ByteArray(1)
            val r = read(buf, 0, 1)
            return if (r == -1) -1 else buf[0].toInt() and 0xFF
        }

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            if (bytesRemaining <= 0L) return -1
            val toRead = min(len.toLong(), bytesRemaining).toInt()
            val torrentBytePos = fileOffsetInTorrent + currentFilePos
            val pieceIdx = (torrentBytePos / pieceLength).toInt()

            if (!handle.havePiece(pieceIdx)) {
                val ready = blockingWaitForPiece(handle, infoHash, pieceIdx)
                if (!ready) return -1
            }

            val reader = ensureRandomAccessFile()
            reader.seek(currentFilePos)
            val bytesRead = reader.read(b, off, toRead)
            if (bytesRead <= 0) return -1

            currentFilePos += bytesRead
            bytesRemaining -= bytesRead
            return bytesRead
        }

        private fun ensureRandomAccessFile(): RandomAccessFile {
            raf?.let { return it }
            var waitAttempts = 0
            while (!file.exists() && waitAttempts < 40) {
                Thread.sleep(50L)
                waitAttempts++
            }
            return RandomAccessFile(file, "r").also { raf = it }
        }

        override fun close() {
            runCatching { raf?.close() }
            raf = null
        }
    }
}
