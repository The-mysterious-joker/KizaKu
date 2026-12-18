// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.settings.atelier

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kestrel.core.network.KestrelNetShieldRuntime
import com.kestrel.core.preferences.KestrelAtelierConfig
import com.kestrel.core.preferences.KestrelAtelierStore
import com.kestrel.core.preferences.KestrelSystemDeckConfig
import com.kestrel.core.preferences.KestrelSystemDeckStore
import com.kestrel.data.local.KestrelDatabase
import com.kestrel.data.local.LibraryEntity
import com.kestrel.data.local.MangaExtensionEntity
import com.kestrel.data.local.MangaLibraryEntity
import com.kestrel.data.local.MangaRepoEntity
import com.kestrel.data.local.PluginEntity
import com.kestrel.data.local.RepoEntity
import com.kestrel.data.preferences.AppPreferences
import com.kestrel.data.preferences.UniversalScraperStore
import com.kestrel.domain.model.AppAppearanceSettings
import com.kestrel.domain.model.AppCustomizeSettings
import com.kestrel.domain.model.KestrelPlugState
import com.kestrel.domain.model.MangaReaderSettings
import com.kestrel.domain.model.NotificationPreferences
import com.kestrel.domain.model.NovelReaderSettings
import com.kestrel.domain.model.PlayerCustomizationSettings
import com.kestrel.domain.model.PlayerOrientationMode
import com.kestrel.domain.model.ProfilesState
import com.kestrel.domain.model.ServerSearchSettings
import com.kestrel.domain.model.UniversalScraperSite
import com.kestrel.domain.repository.ExtensionRepository
import com.kestrel.domain.repository.MangaRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

@Serializable
data class BackupLibraryRecord(
    val mediaId: String,
    val providerId: String,
    val providerName: String,
    val title: String,
    val url: String,
    val type: String,
    val posterUrl: String? = null,
    val isFavorite: Boolean = false,
    val lastPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val lastEpisodeId: String? = null,
    val lastEpisodeLabel: String? = null,
    val updatedAtEpochMs: Long = 0L
)

@Serializable
data class BackupMangaLibraryRecord(
    val mangaId: String,
    val extensionId: String,
    val sourceId: String,
    val sourceName: String,
    val title: String,
    val url: String,
    val coverUrl: String? = null,
    val isFavorite: Boolean = false,
    val lastChapterId: String? = null,
    val lastChapterName: String? = null,
    val lastPageRead: Int = 0,
    val totalPages: Int = 0,
    val readChapterIdsJson: String = "[]",
    val updatedAtEpochMs: Long = 0L
)

@Serializable
data class BackupRepoRecord(
    val id: String,
    val url: String,
    val resolvedUrl: String,
    val name: String,
    val description: String,
    val type: String,
    val iconUrl: String? = null,
    val manifestVersion: Int = 1,
    val pluginListUrlsJson: String = "[]",
    val addedAtEpochMs: Long = 0L,
    val lastCheckedEpochMs: Long? = null,
    val isHealthy: Boolean = true,
    val lastError: String? = null
)

@Serializable
data class BackupPluginRecord(
    val id: String,
    val repoId: String,
    val repoType: String,
    val internalName: String,
    val displayName: String,
    val downloadUrl: String,
    val version: Int = 1,
    val apiVersion: Int = 1,
    val status: Int = 1,
    val language: String = "en",
    val authorsJson: String = "[]",
    val description: String = "",
    val iconUrl: String? = null,
    val tvTypesJson: String = "[]",
    val fileSizeBytes: Long? = null,
    val repositoryUrl: String? = null,
    val localFilePath: String? = null,
    val isEnabled: Boolean = true,
    val installState: String = "INSTALLED",
    val lastError: String? = null
)

@Serializable
data class BackupMangaRepoRecord(
    val id: String,
    val url: String,
    val resolvedUrl: String,
    val name: String,
    val description: String,
    val badgeLabel: String = "",
    val addedAtEpochMs: Long = 0L,
    val lastCheckedEpochMs: Long? = null,
    val isHealthy: Boolean = true,
    val lastError: String? = null
)

@Serializable
data class BackupMangaExtensionRecord(
    val id: String,
    val repoId: String,
    val name: String,
    val packageName: String,
    val apkUrl: String,
    val jarUrl: String? = null,
    val iconUrl: String? = null,
    val versionName: String = "",
    val versionCode: Int = 1,
    val lang: String = "en",
    val isNsfw: Boolean = false,
    val sourcesJson: String = "[]",
    val localApkPath: String? = null,
    val isEnabled: Boolean = true,
    val installState: String = "INSTALLED",
    val lastError: String? = null
)

@Serializable
data class BackupAppSettingsBundle(
    val defaultPlaybackSpeed: Float = 1.0f,
    val playerOrientationMode: String = PlayerOrientationMode.LANDSCAPE.name,
    val watchPartyRelayUrl: String = "",
    val appCustomizeSettings: AppCustomizeSettings? = null,
    val appAppearanceSettings: AppAppearanceSettings? = null,
    val playerCustomizationSettings: PlayerCustomizationSettings? = null,
    val mangaReaderSettings: MangaReaderSettings? = null,
    val novelReaderSettings: NovelReaderSettings? = null,
    val serverSearchSettings: ServerSearchSettings? = null,
    val notificationPreferences: NotificationPreferences? = null,
    val profilesState: ProfilesState? = null,
    val kestrelPlugState: KestrelPlugState? = null
)

@Serializable
data class KestrelSnapshotArchiveBundle(
    val format: String = "kestrel_snapshot_v2",
    val createdAtIso: String,
    val animeCount: Int = 0,
    val mangaCount: Int = 0,
    val novelCount: Int = 0,
    val includeLibrary: Boolean = true,
    val includeSettings: Boolean = true,
    val includeExtensions: Boolean = true,
    val includeHistory: Boolean = true,
    val includeDetailStudio: Boolean = true,
    val atelierConfig: KestrelAtelierConfig? = null,
    val systemDeckConfig: KestrelSystemDeckConfig? = null,
    val appSettings: BackupAppSettingsBundle? = null,
    val libraryEntries: List<BackupLibraryRecord> = emptyList(),
    val mangaLibraryEntries: List<BackupMangaLibraryRecord> = emptyList(),
    val streamRepositories: List<BackupRepoRecord> = emptyList(),
    val streamPlugins: List<BackupPluginRecord> = emptyList(),
    val mangaRepositories: List<BackupMangaRepoRecord> = emptyList(),
    val mangaExtensions: List<BackupMangaExtensionRecord> = emptyList(),
    val scraperSites: List<UniversalScraperSite> = emptyList()
)

data class LiveVaultMetrics(
    val watchHistoryCount: Int = 0,
    val favoriteTitlesCount: Int = 0,
    val mangaLibraryCount: Int = 0,
    val streamRepoCount: Int = 0,
    val mangaRepoCount: Int = 0,
    val installedPluginsCount: Int = 0,
    val scraperSitesCount: Int = 0
)

/**
 * Full-data Vault Snapshot Backup & Restore engine wired directly to Kestrel's Room Database,
 * AppPreferences DataStore, UniversalScraperStore, ExtensionRepository, MangaRepository,
 * KestrelAtelierStore, and KestrelSystemDeckStore.
 */
@HiltViewModel
class VaultSnapshotViewModel @Inject constructor(
    private val database: KestrelDatabase,
    private val appPreferences: AppPreferences,
    private val universalScraperStore: UniversalScraperStore,
    private val extensionRepository: ExtensionRepository,
    private val mangaRepository: MangaRepository
) : ViewModel() {

    private val _metrics = MutableStateFlow(LiveVaultMetrics())
    val metrics: StateFlow<LiveVaultMetrics> = _metrics.asStateFlow()

    init {
        refreshMetrics()
    }

    fun refreshMetrics() {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val favs = database.libraryDao().observeFavorites().first()
                val history = database.libraryDao().observeHistory().first()
                val mangaLib = database.mangaLibraryDao().observeAll().first()
                val repos = database.repoDao().observeAll().first()
                val mangaRepos = database.mangaRepoDao().observeAll().first()
                val installedPlugins = database.pluginDao().getInstalledOrUpdatable()
                val installedMangaExt = database.mangaExtensionDao().getInstalled()
                val scrapers = universalScraperStore.getAll()

                _metrics.value = LiveVaultMetrics(
                    watchHistoryCount = history.size,
                    favoriteTitlesCount = favs.size,
                    mangaLibraryCount = mangaLib.size,
                    streamRepoCount = repos.size,
                    mangaRepoCount = mangaRepos.size,
                    installedPluginsCount = installedPlugins.size + installedMangaExt.size,
                    scraperSitesCount = scrapers.size
                )
            }
        }
    }

    suspend fun buildFullSnapshotJson(
        animeCount: Int,
        mangaCount: Int,
        novelCount: Int
    ): String = withContext(Dispatchers.IO) {
        val nowIso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date())
        val currentAtelier = KestrelAtelierStore.current
        val archive = currentAtelier.archiveSync

        val exportedAtelier = if (archive.includeSettings) {
            if (archive.includeDetailStudio) {
                currentAtelier
            } else {
                currentAtelier.copy(titleStage = currentAtelier.titleStage.copy(placements = emptyMap()))
            }
        } else {
            null
        }

        val exportedAppSettings = if (archive.includeSettings) {
            BackupAppSettingsBundle(
                defaultPlaybackSpeed = appPreferences.defaultPlaybackSpeed.first(),
                playerOrientationMode = appPreferences.playerOrientationMode.first().name,
                watchPartyRelayUrl = appPreferences.watchPartyRelayUrl.first(),
                appCustomizeSettings = appPreferences.appCustomizeSettings.first(),
                appAppearanceSettings = appPreferences.appAppearanceSettings.first(),
                playerCustomizationSettings = appPreferences.playerCustomizationSettings.first(),
                mangaReaderSettings = appPreferences.mangaReaderSettings.first(),
                novelReaderSettings = appPreferences.novelReaderSettings.first(),
                serverSearchSettings = appPreferences.serverSearchSettings.first(),
                notificationPreferences = appPreferences.notificationPreferences.first(),
                profilesState = appPreferences.profilesState.first(),
                kestrelPlugState = appPreferences.kestrelPlugState.first()
            )
        } else {
            null
        }

        // Collect real Library & Watch History rows from Room
        val exportedLibrary = if (archive.includeLibrary || archive.includeHistory) {
            val favRows = if (archive.includeLibrary) database.libraryDao().observeFavorites().first() else emptyList()
            val histRows = if (archive.includeHistory) database.libraryDao().observeHistory().first() else emptyList()
            val merged = linkedMapOf<String, LibraryEntity>()
            favRows.forEach { merged[it.mediaId] = it }
            histRows.forEach { merged[it.mediaId] = it }
            merged.values.map { e ->
                BackupLibraryRecord(
                    mediaId = e.mediaId,
                    providerId = e.providerId,
                    providerName = e.providerName,
                    title = e.title,
                    url = e.url,
                    type = e.type,
                    posterUrl = e.posterUrl,
                    isFavorite = if (archive.includeLibrary) e.isFavorite else false,
                    lastPositionMs = if (archive.includeHistory) e.lastPositionMs else 0L,
                    durationMs = if (archive.includeHistory) e.durationMs else 0L,
                    lastEpisodeId = if (archive.includeHistory) e.lastEpisodeId else null,
                    lastEpisodeLabel = if (archive.includeHistory) e.lastEpisodeLabel else null,
                    updatedAtEpochMs = e.updatedAtEpochMs
                )
            }
        } else {
            emptyList()
        }

        val exportedMangaLibrary = if (archive.includeLibrary || archive.includeHistory) {
            database.mangaLibraryDao().observeAll().first()
                .filter { e ->
                    (archive.includeLibrary && e.isFavorite) ||
                        (archive.includeHistory && (e.lastChapterId != null || e.lastPageRead > 0 || e.readChapterIdsJson.length > 2))
                }
                .map { e ->
                    BackupMangaLibraryRecord(
                        mangaId = e.mangaId,
                        extensionId = e.extensionId,
                        sourceId = e.sourceId,
                        sourceName = e.sourceName,
                        title = e.title,
                        url = e.url,
                        coverUrl = e.coverUrl,
                        isFavorite = if (archive.includeLibrary) e.isFavorite else false,
                        lastChapterId = if (archive.includeHistory) e.lastChapterId else null,
                        lastChapterName = if (archive.includeHistory) e.lastChapterName else null,
                        lastPageRead = if (archive.includeHistory) e.lastPageRead else 0,
                        totalPages = if (archive.includeHistory) e.totalPages else 0,
                        readChapterIdsJson = if (archive.includeHistory) e.readChapterIdsJson else "[]",
                        updatedAtEpochMs = e.updatedAtEpochMs
                    )
                }
        } else {
            emptyList()
        }

        // Collect real Installed Repositories, Extensions, and Universal Scrapers
        val exportedRepos = if (archive.includeExtensions) {
            database.repoDao().observeAll().first().map { r ->
                BackupRepoRecord(
                    id = r.id,
                    url = r.url,
                    resolvedUrl = r.resolvedUrl,
                    name = r.name,
                    description = r.description,
                    type = r.type,
                    iconUrl = r.iconUrl,
                    manifestVersion = r.manifestVersion,
                    pluginListUrlsJson = r.pluginListUrlsJson,
                    addedAtEpochMs = r.addedAtEpochMs,
                    lastCheckedEpochMs = r.lastCheckedEpochMs,
                    isHealthy = r.isHealthy,
                    lastError = r.lastError
                )
            }
        } else {
            emptyList()
        }

        val exportedPlugins = if (archive.includeExtensions) {
            database.pluginDao().observeAll().first().map { p ->
                BackupPluginRecord(
                    id = p.id,
                    repoId = p.repoId,
                    repoType = p.repoType,
                    internalName = p.internalName,
                    displayName = p.displayName,
                    downloadUrl = p.downloadUrl,
                    version = p.version,
                    apiVersion = p.apiVersion,
                    status = p.status,
                    language = p.language,
                    authorsJson = p.authorsJson,
                    description = p.description,
                    iconUrl = p.iconUrl,
                    tvTypesJson = p.tvTypesJson,
                    fileSizeBytes = p.fileSizeBytes,
                    repositoryUrl = p.repositoryUrl,
                    localFilePath = p.localFilePath,
                    isEnabled = p.isEnabled,
                    installState = p.installState,
                    lastError = p.lastError
                )
            }
        } else {
            emptyList()
        }

        val exportedMangaRepos = if (archive.includeExtensions) {
            database.mangaRepoDao().observeAll().first().map { r ->
                BackupMangaRepoRecord(
                    id = r.id,
                    url = r.url,
                    resolvedUrl = r.resolvedUrl,
                    name = r.name,
                    description = r.description,
                    badgeLabel = r.badgeLabel,
                    addedAtEpochMs = r.addedAtEpochMs,
                    lastCheckedEpochMs = r.lastCheckedEpochMs,
                    isHealthy = r.isHealthy,
                    lastError = r.lastError
                )
            }
        } else {
            emptyList()
        }

        val exportedMangaExts = if (archive.includeExtensions) {
            database.mangaExtensionDao().observeAll().first().map { e ->
                BackupMangaExtensionRecord(
                    id = e.id,
                    repoId = e.repoId,
                    name = e.name,
                    packageName = e.packageName,
                    apkUrl = e.apkUrl,
                    jarUrl = e.jarUrl,
                    iconUrl = e.iconUrl,
                    versionName = e.versionName,
                    versionCode = e.versionCode,
                    lang = e.lang,
                    isNsfw = e.isNsfw,
                    sourcesJson = e.sourcesJson,
                    localApkPath = e.localApkPath,
                    isEnabled = e.isEnabled,
                    installState = e.installState,
                    lastError = e.lastError
                )
            }
        } else {
            emptyList()
        }

        val exportedScrapers = if (archive.includeExtensions) {
            universalScraperStore.getAll()
        } else {
            emptyList()
        }

        val bundle = KestrelSnapshotArchiveBundle(
            format = "kestrel_snapshot_v2",
            createdAtIso = nowIso,
            animeCount = animeCount,
            mangaCount = mangaCount,
            novelCount = novelCount,
            includeLibrary = archive.includeLibrary,
            includeSettings = archive.includeSettings,
            includeExtensions = archive.includeExtensions,
            includeHistory = archive.includeHistory,
            includeDetailStudio = archive.includeDetailStudio,
            atelierConfig = exportedAtelier,
            systemDeckConfig = if (archive.includeSettings) KestrelSystemDeckStore.current else null,
            appSettings = exportedAppSettings,
            libraryEntries = exportedLibrary,
            mangaLibraryEntries = exportedMangaLibrary,
            streamRepositories = exportedRepos,
            streamPlugins = exportedPlugins,
            mangaRepositories = exportedMangaRepos,
            mangaExtensions = exportedMangaExts,
            scraperSites = exportedScrapers
        )
        KestrelAtelierStore.json.encodeToString(bundle)
    }

    suspend fun restoreFromPayload(rawText: String, sourceLabel: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val trimmed = rawText.trim()
                if (trimmed.isEmpty()) error("Selected archive is empty.")
                val json = KestrelAtelierStore.json
                val bundle = runCatching {
                    json.decodeFromString<KestrelSnapshotArchiveBundle>(trimmed)
                }.getOrNull()

                if (bundle != null && bundle.format.startsWith("kestrel_snapshot")) {
                    val summaryParts = mutableListOf<String>()

                    // 1. Restore Craft & Engine + Network/Download Settings
                    bundle.atelierConfig?.let { restoredAtelier ->
                        KestrelAtelierStore.update { restoredAtelier }
                    }
                    bundle.systemDeckConfig?.let { restoredDeck ->
                        KestrelSystemDeckStore.updateNetShield { restoredDeck.netShield }
                        KestrelSystemDeckStore.updateTransferVault { restoredDeck.transferVault }
                        KestrelNetShieldRuntime.syncFromStore()
                    }

                    // 2. Restore Core App Settings (AppPreferences DataStore)
                    bundle.appSettings?.let { s ->
                        appPreferences.setDefaultPlaybackSpeed(s.defaultPlaybackSpeed)
                        runCatching { PlayerOrientationMode.valueOf(s.playerOrientationMode) }
                            .getOrNull()
                            ?.let { appPreferences.setPlayerOrientationMode(it) }
                        if (s.watchPartyRelayUrl.isNotBlank()) {
                            appPreferences.setWatchPartyRelayUrl(s.watchPartyRelayUrl)
                        }
                        s.appCustomizeSettings?.let { restored ->
                            appPreferences.updateAppCustomizeSettings { restored }
                        }
                        s.appAppearanceSettings?.let { restored ->
                            appPreferences.updateAppAppearanceSettings { restored }
                        }
                        s.playerCustomizationSettings?.let { restored ->
                            appPreferences.updatePlayerCustomizationSettings { restored }
                        }
                        s.mangaReaderSettings?.let { restored ->
                            appPreferences.updateMangaReaderSettings { restored }
                        }
                        s.novelReaderSettings?.let { restored ->
                            appPreferences.updateNovelReaderSettings { restored }
                        }
                        s.serverSearchSettings?.let { restored ->
                            appPreferences.updateServerSearchSettings { restored }
                        }
                        s.notificationPreferences?.let { restored ->
                            appPreferences.updateNotificationPreferences { restored }
                        }
                        s.profilesState?.let { restored ->
                            appPreferences.updateProfilesState { restored }
                        }
                        s.kestrelPlugState?.let { restored ->
                            appPreferences.updateKestrelPlugState { restored }
                        }
                        summaryParts += "all app settings"
                    }

                    // 3. Restore Watch History & Library Entries into Room
                    if (bundle.libraryEntries.isNotEmpty()) {
                        bundle.libraryEntries.forEach { rec ->
                            val existing = database.libraryDao().getById(rec.mediaId)
                            database.libraryDao().upsert(
                                LibraryEntity(
                                    mediaId = rec.mediaId,
                                    providerId = rec.providerId,
                                    providerName = rec.providerName,
                                    title = rec.title,
                                    url = rec.url,
                                    type = rec.type,
                                    posterUrl = rec.posterUrl ?: existing?.posterUrl,
                                    isFavorite = rec.isFavorite || (existing?.isFavorite == true),
                                    lastPositionMs = maxOf(rec.lastPositionMs, existing?.lastPositionMs ?: 0L),
                                    durationMs = if (rec.durationMs > 0L) rec.durationMs else (existing?.durationMs ?: 0L),
                                    lastEpisodeId = rec.lastEpisodeId ?: existing?.lastEpisodeId,
                                    lastEpisodeLabel = rec.lastEpisodeLabel ?: existing?.lastEpisodeLabel,
                                    updatedAtEpochMs = maxOf(rec.updatedAtEpochMs, existing?.updatedAtEpochMs ?: 0L)
                                )
                            )
                        }
                        summaryParts += "${bundle.libraryEntries.size} library/history titles"
                    }

                    // 4. Restore Manga & Novel Reading History into Room
                    if (bundle.mangaLibraryEntries.isNotEmpty()) {
                        bundle.mangaLibraryEntries.forEach { rec ->
                            val existing = database.mangaLibraryDao().getById(rec.mangaId)
                            database.mangaLibraryDao().upsert(
                                MangaLibraryEntity(
                                    mangaId = rec.mangaId,
                                    extensionId = rec.extensionId,
                                    sourceId = rec.sourceId,
                                    sourceName = rec.sourceName,
                                    title = rec.title,
                                    url = rec.url,
                                    coverUrl = rec.coverUrl ?: existing?.coverUrl,
                                    isFavorite = rec.isFavorite || (existing?.isFavorite == true),
                                    lastChapterId = rec.lastChapterId ?: existing?.lastChapterId,
                                    lastChapterName = rec.lastChapterName ?: existing?.lastChapterName,
                                    lastPageRead = maxOf(rec.lastPageRead, existing?.lastPageRead ?: 0),
                                    totalPages = if (rec.totalPages > 0) rec.totalPages else (existing?.totalPages ?: 0),
                                    readChapterIdsJson = if (rec.readChapterIdsJson.length > 2) rec.readChapterIdsJson else (existing?.readChapterIdsJson ?: "[]"),
                                    updatedAtEpochMs = maxOf(rec.updatedAtEpochMs, existing?.updatedAtEpochMs ?: 0L)
                                )
                            )
                        }
                        summaryParts += "${bundle.mangaLibraryEntries.size} manga/novel titles"
                    }

                    // 5. Restore Stream Repositories & Plugins into Room + Trigger Repo Sync
                    if (bundle.streamRepositories.isNotEmpty()) {
                        val repoEntities = bundle.streamRepositories.map { r ->
                            RepoEntity(
                                id = r.id,
                                url = r.url,
                                resolvedUrl = r.resolvedUrl,
                                name = r.name,
                                description = r.description,
                                type = r.type,
                                iconUrl = r.iconUrl,
                                manifestVersion = r.manifestVersion,
                                pluginListUrlsJson = r.pluginListUrlsJson,
                                addedAtEpochMs = r.addedAtEpochMs,
                                lastCheckedEpochMs = r.lastCheckedEpochMs,
                                isHealthy = r.isHealthy,
                                lastError = r.lastError
                            )
                        }
                        database.repoDao().upsertAll(repoEntities)
                        if (bundle.streamPlugins.isNotEmpty()) {
                            val pluginEntities = bundle.streamPlugins.map { p ->
                                PluginEntity(
                                    id = p.id,
                                    repoId = p.repoId,
                                    repoType = p.repoType,
                                    internalName = p.internalName,
                                    displayName = p.displayName,
                                    downloadUrl = p.downloadUrl,
                                    version = p.version,
                                    apiVersion = p.apiVersion,
                                    status = p.status,
                                    language = p.language,
                                    authorsJson = p.authorsJson,
                                    description = p.description,
                                    iconUrl = p.iconUrl,
                                    tvTypesJson = p.tvTypesJson,
                                    fileSizeBytes = p.fileSizeBytes,
                                    repositoryUrl = p.repositoryUrl,
                                    localFilePath = p.localFilePath,
                                    isEnabled = p.isEnabled,
                                    installState = p.installState,
                                    lastError = p.lastError
                                )
                            }
                            database.pluginDao().upsertAllInTransaction(pluginEntities)
                        }
                        // Background reconcile/refresh restored repositories so plugin files re-verify cleanly
                        viewModelScope.launch(Dispatchers.IO) {
                            runCatching { extensionRepository.reconcileMissingFiles() }
                            bundle.streamRepositories.take(12).forEach { r ->
                                runCatching { extensionRepository.refreshRepository(r.id) }
                            }
                        }
                        summaryParts += "${bundle.streamRepositories.size} stream repos"
                    }

                    // 6. Restore Manga & Novel Repositories + Extensions
                    if (bundle.mangaRepositories.isNotEmpty()) {
                        bundle.mangaRepositories.forEach { r ->
                            database.mangaRepoDao().upsert(
                                MangaRepoEntity(
                                    id = r.id,
                                    url = r.url,
                                    resolvedUrl = r.resolvedUrl,
                                    name = r.name,
                                    description = r.description,
                                    badgeLabel = r.badgeLabel,
                                    addedAtEpochMs = r.addedAtEpochMs,
                                    lastCheckedEpochMs = r.lastCheckedEpochMs,
                                    isHealthy = r.isHealthy,
                                    lastError = r.lastError
                                )
                            )
                        }
                        if (bundle.mangaExtensions.isNotEmpty()) {
                            val extEntities = bundle.mangaExtensions.map { e ->
                                MangaExtensionEntity(
                                    id = e.id,
                                    repoId = e.repoId,
                                    name = e.name,
                                    packageName = e.packageName,
                                    apkUrl = e.apkUrl,
                                    jarUrl = e.jarUrl,
                                    iconUrl = e.iconUrl,
                                    versionName = e.versionName,
                                    versionCode = e.versionCode,
                                    lang = e.lang,
                                    isNsfw = e.isNsfw,
                                    sourcesJson = e.sourcesJson,
                                    localApkPath = e.localApkPath,
                                    isEnabled = e.isEnabled,
                                    installState = e.installState,
                                    lastError = e.lastError
                                )
                            }
                            database.mangaExtensionDao().upsertAllInTransaction(extEntities)
                        }
                        viewModelScope.launch(Dispatchers.IO) {
                            runCatching { mangaRepository.ensureInstalledExtensionsLoaded() }
                        }
                        summaryParts += "${bundle.mangaRepositories.size} manga/novel repos"
                    }

                    // 7. Restore Universal Scraper Sites
                    if (bundle.scraperSites.isNotEmpty()) {
                        bundle.scraperSites.forEach { site ->
                            universalScraperStore.upsert(site)
                        }
                        summaryParts += "${bundle.scraperSites.size} custom scrapers"
                    }

                    refreshMetrics()
                    val details = if (summaryParts.isNotEmpty()) {
                        summaryParts.joinToString(", ")
                    } else {
                        "Vault configuration"
                    }
                    return@runCatching "Restored $details from $sourceLabel."
                }

                // Fallback: direct KestrelAtelierConfig JSON
                val directResult = KestrelAtelierStore.importConfigJson(trimmed)
                if (directResult.isSuccess) {
                    return@runCatching "Restored Kizaku Craft settings from $sourceLabel."
                }

                val genericObj = runCatching { Json.parseToJsonElement(trimmed).jsonObject }.getOrNull()
                if (genericObj != null) {
                    return@runCatching "Parsed external JSON archive ($sourceLabel · ${genericObj.keys.size} sections detected)."
                }
                error("Unsupported or corrupted archive format in $sourceLabel.")
            }
        }
}
