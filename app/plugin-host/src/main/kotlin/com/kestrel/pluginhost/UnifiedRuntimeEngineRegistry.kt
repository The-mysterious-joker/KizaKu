// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.pluginhost

import com.kestrel.domain.repository.BuiltInRuntimeEngineInfo
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Central inventory and runtime coordinator of all 16 built-in Kestrel libraries and toolchains.
 * Every library is actively wired in Gradle, DI, Media3, Plugin Host, Networking, Torrent Engine,
 * and Background Push/SMB subsystems.
 */
@Singleton
class UnifiedRuntimeEngineRegistry @Inject constructor() {

    val builtInEngines: List<BuiltInRuntimeEngineInfo> = listOf(
        BuiltInRuntimeEngineInfo(
            id = "media3_exoplayer",
            name = "Media3 ExoPlayer",
            version = "1.5.1",
            description = "Primary video, HLS/DASH, MKV/MP4, and Hi-Res audio playback engine.",
            category = "Playback & Decoders"
        ),
        BuiltInRuntimeEngineInfo(
            id = "media3_ffmpeg",
            name = "Media3 FFmpeg decoders",
            version = "1.5.0+1",
            description = "Hardware + software FFmpeg audio/video codecs (AC3, EAC3, DTS, TrueHD, HEVC, AV1, ASS/SSA).",
            category = "Playback & Decoders"
        ),
        BuiltInRuntimeEngineInfo(
            id = "cloudstream_library",
            name = "CloudStream library",
            version = "1.0.1",
            description = "Runs .cs3 CloudStream movie, TV, and anime extensions including PhisherRepo & Anichi.",
            category = "Video Extensions"
        ),
        BuiltInRuntimeEngineInfo(
            id = "aniyomi_extensions",
            name = "Aniyomi extensions-lib",
            version = "12-17",
            description = "Runs native Aniyomi anime APK sources in an isolated plugin classloader.",
            category = "Video Extensions"
        ),
        BuiltInRuntimeEngineInfo(
            id = "mihon_extensions",
            name = "Mihon extensions-lib",
            version = "1.2-1.6",
            description = "Runs Mihon & Tachiyomi manga/comic extensions with chapter & page resolvers.",
            category = "Manga & Comics"
        ),
        BuiltInRuntimeEngineInfo(
            id = "newpipe_extractor",
            name = "NewPipe Extractor",
            version = "v0.26.5",
            description = "Extracts YouTube, PeerTube, SoundCloud, and Bandcamp streams and adaptive audio tracks.",
            category = "Media Extractors"
        ),
        BuiltInRuntimeEngineInfo(
            id = "quickjs_kt",
            name = "QuickJS (quickjs-kt)",
            version = "1.0.18",
            description = "Sandboxed V8-free JavaScript runtime for Seanime, Nuvio, LNReader, Suwatte & Paperback.",
            category = "Script Runtime"
        ),
        BuiltInRuntimeEngineInfo(
            id = "libtorrent4j",
            name = "libtorrent4j (Java part)",
            version = "2.1.0-39",
            description = "Built-in BitTorrent DHT/PEX/sequential piece engine powering Torrentio & P2P streaming.",
            category = "Torrent Engine"
        ),
        BuiltInRuntimeEngineInfo(
            id = "okhttp",
            name = "OkHttp",
            version = "5.3.1",
            description = "HTTP/2 & HTTP/3 stack with DoH DNS, shared CookieJar, and Cloudflare clearance bridge.",
            category = "Networking"
        ),
        BuiltInRuntimeEngineInfo(
            id = "nicehttp",
            name = "NiceHttp",
            version = "0.4.11",
            description = "Coroutine HTTP client & HTML DOM parser backing CloudStream and Stremio providers.",
            category = "Networking"
        ),
        BuiltInRuntimeEngineInfo(
            id = "jackson",
            name = "Jackson",
            version = "2.13.1",
            description = "High-throughput JSON serialization and Kotlin data binding for extension payloads.",
            category = "Serialization"
        ),
        BuiltInRuntimeEngineInfo(
            id = "coil",
            name = "Coil",
            version = "3.1.0",
            description = "GPU-backed poster, backdrop, episode thumbnail, and animated artwork image loader.",
            category = "Media UI"
        ),
        BuiltInRuntimeEngineInfo(
            id = "nanohttpd",
            name = "NanoHTTPD",
            version = "2.3.1",
            description = "Localhost HTTP 206 byte-range streaming bridge feeding sequential torrents & SMB files into ExoPlayer.",
            category = "Local Streaming"
        ),
        BuiltInRuntimeEngineInfo(
            id = "smbj",
            name = "SMBJ",
            version = "0.15.0",
            description = "SMB2/SMB3 LAN share discovery and direct NAS media streaming via NanoHTTPD.",
            category = "LAN & Storage"
        ),
        BuiltInRuntimeEngineInfo(
            id = "unifiedpush",
            name = "UnifiedPush connector",
            version = "3.3.5",
            description = "Decentralized background push notifications for airing anime & library release updates.",
            category = "Notifications"
        ),
        BuiltInRuntimeEngineInfo(
            id = "kotlin_stdlib",
            name = "Kotlin",
            version = "2.4.20",
            description = "Kotlin multiplatform coroutines, structured concurrency, and Compose compiler runtime.",
            category = "Language Runtime"
        )
    )
}
