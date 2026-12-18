package com.kestrel.pluginhost.kizaku

// These classes are filled by Gson from repo.json / plugins.json. Gson does NOT apply Kotlin default
// values for missing JSON fields, so every optional field is nullable and read through the helpers below.

data class ZakuIconMediaConfig(
    val videoUrl: String? = null,
    val imageUrl: String? = null,
    val loopVideo: Boolean? = true,
    val muteByDefault: Boolean? = true,
    val preferredShape: String? = "squircle",
    val maxDurationSeconds: Int? = 15
) {
    val shouldLoop: Boolean get() = loopVideo ?: true
    val startMuted: Boolean get() = muteByDefault ?: true
    val shapeName: String get() = (preferredShape ?: "squircle").lowercase()
}

data class ZakuCommunityDeveloper(
    val id: String = "",
    val displayName: String = "",
    val handle: String = "",
    val role: String = "",
    val profileMedia: ZakuIconMediaConfig? = null,
    val github: String? = null
)

data class ZakuRepoManifest(
    val schemaVersion: Int = 1,
    val engine: String = "kizaku",
    val extensionFormat: String = ".zaku",
    val repoId: String = "",
    val name: String = "",
    val description: String = "",
    val manifestVersion: Int = 1,
    val pluginListUrl: String = "plugins.json",
    val iconMedia: ZakuIconMediaConfig? = null,
    val bannerMedia: ZakuIconMediaConfig? = null,
    val developers: List<ZakuCommunityDeveloper>? = emptyList(),
    val baseUrl: String = ""
)

data class ZakuPluginRecord(
    val id: String = "",
    val internalName: String = "",
    val name: String = "",
    val description: String = "",
    val version: String = "",
    val versionCode: Int = 0,
    val apiVersion: Int = 1,
    val baseUrl: String = "",
    val language: String = "en",
    val categories: List<String>? = emptyList(),
    val entryClass: String = "",
    val packageUrl: String = "",
    val sha256: String = "",
    val fileSize: Long = 0L,
    val developerId: String = "",
    val iconMedia: ZakuIconMediaConfig? = null,
    val isInstalled: Boolean = false,
    val installedVersionCode: Int? = null
)
