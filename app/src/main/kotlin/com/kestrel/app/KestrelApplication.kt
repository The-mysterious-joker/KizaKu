// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.app

import android.content.ComponentCallbacks2
import android.os.Process
import coil3.SingletonImageLoader
import com.lagradost.cloudstream3.CloudStreamApp
import com.hikari.app.HikariApp
import com.hikari.app.net.Http
import com.kestrel.core.designsystem.KestrelImageLoading
import com.kestrel.core.designsystem.TvDisplayPerformanceController
import com.kestrel.core.designsystem.isAndroidTvDevice
import com.kestrel.core.perf.BackgroundThreadPriority
import com.kestrel.core.preferences.KestrelAppUiStyleStore
import com.kestrel.domain.repository.ExtensionRepository
import com.kestrel.domain.repository.MangaRepository
import com.kestrel.domain.repository.SmartNotificationRepository
import com.kestrel.feature.manga.translate.MangaTranslatePrefs
import dagger.Lazy
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import uy.kohesive.injekt.InjektRegistry
import javax.inject.Inject

@HiltAndroidApp
class KestrelApplication : HikariApp() {

    @Inject
    lateinit var okHttpClient: Lazy<OkHttpClient>

    @Inject
    lateinit var extensionRepository: Lazy<ExtensionRepository>

    @Inject
    lateinit var mangaRepository: Lazy<MangaRepository>

    @Inject
    lateinit var smartNotificationRepository: Lazy<SmartNotificationRepository>

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        HikariApp.instance = this
        CloudStreamApp.bindContextOnly(this)

        KestrelImageLoading.install(this) { okHttpClient.get() }
        BackgroundThreadPriority.install(this)
        KestrelAppUiStyleStore.initialize(this)

        val isTv = isAndroidTvDevice(this)

        // PERF: Keep Application.onCreate() near-zero (<10 ms) so cold launch on TV & Phone
        // renders the first frame immediately at 60-120+ FPS.
        // Never eagerly instantiate MLKit OCR or Local GGUF engines at startup — those initialize
        // strictly on-demand when the user actually enables translation inside the Reader.
        appScope.launch {
            runCatching { Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND) }
            if (!isTv) {
                MangaTranslatePrefs.configure(this@KestrelApplication)
            }

            val client = okHttpClient.get()
            CloudStreamApp.init(this@KestrelApplication)
            Http.init(this@KestrelApplication, client)
            InjektRegistry.ensureInitialized(this@KestrelApplication, client)

            // Wait for cold-start UI & first Home catalog frames to settle before background repo seeding.
            // On Android TV, delay slightly longer so D-pad browsing & first hero paint stay 100% lag-free.
            delay(if (isTv) 5_500L else 3_200L)
            runCatching { Process.setThreadPriority(Process.THREAD_PRIORITY_LOWEST) }
            runCatching { extensionRepository.get().ensureDefaultRepositoriesSeeded() }

            if (!isTv) {
                delay(1_800L)
                runCatching {
                    mangaRepository.get().ensureDefaultMangaRepositoriesSeeded()
                }
            }

            delay(3_500L)
            runCatching { smartNotificationRepository.get().scheduleDailySync() }
            delay(1_500L)
            runCatching { smartNotificationRepository.get().runAutoCheckIfDue() }
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        // TV memory discipline: trim poster memory cache before Android TV kills the app.
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW &&
            TvDisplayPerformanceController.isLowRamTv(this)
        ) {
            runCatching { SingletonImageLoader.get(this).memoryCache?.clear() }
        }
    }
}
