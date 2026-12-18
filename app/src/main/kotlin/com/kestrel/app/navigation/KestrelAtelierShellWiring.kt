// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.app.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kestrel.core.designsystem.AtelierBackdropLayer
import com.kestrel.core.designsystem.AtelierConfigurableNavBar
import com.kestrel.core.designsystem.AtelierImmersiveModeEffect
import com.kestrel.core.download.HighSpeedDownloadManager
import com.kestrel.core.preferences.AtelierNavTabId
import com.kestrel.core.preferences.KestrelAtelierStore
import com.kestrel.core.preferences.KestrelSystemDeckStore
import com.kestrel.domain.model.AnisuUiRedesignSettings
import com.kestrel.domain.model.CatalogRow
import com.kestrel.feature.settings.atelier.KestrelAtelierHubScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Optional standalone shell host connecting Kizaku Craft & Engine backdrop, dynamic dock
 * (with optional Extensions, IPTV, and Music tabs hidden by default), and Craft Hub.
 */
@Composable
fun KestrelAtelierShellHost(
    settings: AnisuUiRedesignSettings,
    activeProviderCatalogRows: List<CatalogRow>,
    downloadManager: HighSpeedDownloadManager?,
    profileDisplayName: String,
    profileAvatarUrl: String?,
    animeCount: Int,
    mangaCount: Int,
    novelCount: Int,
    activeProviderName: String? = null,
    hideBottomNavBar: Boolean = false,
    homeTabContent: @Composable () -> Unit,
    searchTabContent: @Composable () -> Unit,
    readerTabContent: @Composable () -> Unit,
    scheduleTabContent: @Composable () -> Unit,
    profileTabContent: @Composable (onOpenAtelierSettings: () -> Unit) -> Unit,
    existingExtensionsTabContent: @Composable () -> Unit,
    existingProfileIptvTabContent: @Composable () -> Unit,
    existingProfileMusicTabContent: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    LaunchedEffect(context) {
        withContext(Dispatchers.IO) {
            KestrelAtelierStore.initialize(context)
            KestrelSystemDeckStore.initialize(context)
        }
    }

    AtelierImmersiveModeEffect()

    val atelier by KestrelAtelierStore.state.collectAsStateWithLifecycle()
    val visibleTabs = atelier.canvasDock.visibleTabs

    var selectedTab by rememberSaveable { mutableStateOf(AtelierNavTabId.HOME) }
    var showingAtelierSettings by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(visibleTabs, selectedTab) {
        if (selectedTab !in visibleTabs) {
            selectedTab = AtelierNavTabId.HOME
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        AtelierBackdropLayer(
            settings = settings,
            modifier = Modifier.fillMaxSize()
        )

        if (showingAtelierSettings) {
            KestrelAtelierHubScreen(
                settings = settings,
                catalogRows = activeProviderCatalogRows,
                activeProviderName = activeProviderName ?: "Active Provider",
                downloadManager = downloadManager,
                profileDisplayName = profileDisplayName,
                profileAvatarUrl = profileAvatarUrl,
                animeCount = animeCount,
                mangaCount = mangaCount,
                novelCount = novelCount,
                onBack = { showingAtelierSettings = false },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                when (selectedTab) {
                    AtelierNavTabId.HOME -> homeTabContent()
                    AtelierNavTabId.SEARCH -> searchTabContent()
                    AtelierNavTabId.READER -> readerTabContent()
                    AtelierNavTabId.SCHEDULE -> scheduleTabContent()
                    AtelierNavTabId.PROFILE -> profileTabContent { showingAtelierSettings = true }
                    AtelierNavTabId.EXTENSIONS -> existingExtensionsTabContent()
                    AtelierNavTabId.IPTV -> existingProfileIptvTabContent()
                    AtelierNavTabId.MUSIC -> existingProfileMusicTabContent()
                }
            }

            AtelierConfigurableNavBar(
                selectedTab = selectedTab,
                onSelectTab = { nextTab -> selectedTab = nextTab },
                settings = settings,
                hidden = hideBottomNavBar,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}
