// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.settings

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import com.kestrel.core.designsystem.KestrelTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.Widgets
import com.kestrel.domain.model.PluginMetadata
import com.kestrel.domain.model.ProviderSettingsUiTarget
import com.kestrel.domain.model.RepoType
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.BlurOn
import androidx.compose.material.icons.outlined.ColorLens
import androidx.compose.material.icons.outlined.DashboardCustomize
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SettingsApplications
import androidx.compose.material.icons.outlined.SmartDisplay
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.outlined.ViewCarousel
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.compose.SubcomposeAsyncImage
import coil3.compose.SubcomposeAsyncImageContent
import com.kestrel.core.designsystem.KestrelDeleteConfirmDialog
import com.kestrel.core.designsystem.KestrelImageLoading
import com.kestrel.core.designsystem.AnisuFrostedCard
import com.kestrel.core.designsystem.AnisuFrostedTopBar
import com.kestrel.pluginhost.kizaku.KizakuReposContent
import com.kestrel.core.designsystem.AtelierBackdropLayer
import com.kestrel.core.designsystem.AuraToggleSwitch
import com.kestrel.core.designsystem.WithoutPlatformOverscroll
import com.kestrel.core.designsystem.accentBrush
import com.kestrel.core.designsystem.onPrimaryColor
import com.kestrel.core.designsystem.primaryColor
import com.kestrel.core.designsystem.rememberKestrelFling
import com.kestrel.core.download.HighSpeedDownloadManager
import com.kestrel.domain.model.AnisuColorSwatch
import com.kestrel.domain.model.AnisuNavBarSettings
import com.kestrel.domain.model.AnisuSubtitleAppearance
import com.kestrel.domain.model.AnisuUiRedesignSettings
import com.kestrel.domain.model.CatalogRow
import com.kestrel.feature.settings.atelier.CanvasDockWorkbenchPage
import com.kestrel.feature.settings.atelier.ChromaBackdropAtelierPage
import com.kestrel.feature.settings.atelier.CinemaDeckAtelierPage
import com.kestrel.feature.settings.atelier.GuildHallAtelierPage
import com.kestrel.feature.settings.atelier.PosterShowcaseTunerPage
import com.kestrel.feature.settings.atelier.RelayGatewayAtelierPage
import com.kestrel.feature.settings.atelier.SnapshotArchiveAtelierPage
import com.kestrel.feature.settings.atelier.TitleStageStudioPage
import com.kestrel.feature.settings.atelier.TransferVaultAtelierPage
import com.kestrel.domain.model.AppDeviceMode
import com.kestrel.domain.model.AppThemeMode
import com.kestrel.domain.model.AppUpdatesOverview
import com.kestrel.domain.model.BackgroundAnimationStyle
import com.kestrel.domain.model.DefaultPlaybackQuality
import com.kestrel.domain.model.DetailPageStyle
import com.kestrel.domain.model.ExtensionRepoDesignStyle
import com.kestrel.domain.model.FrostedBlurSettings
import com.kestrel.domain.model.NavBarShapePreset
import com.kestrel.domain.model.NavBarStyleMode
import com.kestrel.domain.model.PhoneHeaderStyle
import com.kestrel.domain.model.PlaybackStartMode
import com.kestrel.domain.model.PlayerIconSlot
import com.kestrel.domain.model.PlayerOrientationMode
import com.kestrel.domain.model.PlayerSeekBarStyle
import com.kestrel.domain.model.PreferredAudioLanguage
import com.kestrel.domain.model.TitleLanguagePreference
import com.kestrel.domain.model.TvAppFont
import com.kestrel.domain.model.TvAppLanguage
import com.kestrel.domain.model.TvDecoderPriority
import com.kestrel.domain.model.UiLayoutMode
import com.kestrel.domain.model.UserProfile
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.min
import kotlin.math.roundToInt

enum class AuraSettingsRoute {
    ROOT,
    INTEGRATIONS_AUTH,
    AI_CURATOR,
    APPEARANCE,
    THEME,
    NAV_BAR,
    FROSTED_BLUR,
    LAYOUT,
    UI_EDITOR_STUDIO,
    APP_LOGO,
    CHROMA_SKY,
    DOCK_FORGE,
    POSTER_FRAME_TUNER,
    DETAIL_STAGE_DESIGNER,
    APP_UI_STYLE,
    SUBTITLES,
    PLAYER_LOOK,
    LANGUAGE,
    HOME_LAYOUT,
    PLAYBACK,
    CINEMA_CONSOLE,
    READING_STUDIO,
    PLAYER_CUSTOMIZER,
    PLAYBACK_HUD_STUDIO,
    ICON_CREATOR,
    SERVER_SEARCH,
    WATCH_PARTY,
    EXTENSIONS_HUB,
    REPO_INSTALLS,
    REPO_DETAIL,
    PLUGIN_DOWNLOAD,
    BROWSE_REPOSITORY,
    STREMIO_ADDONS,
    MANGA_NOVEL_HUB,
    MANGA_NOVEL_DOWNLOAD,
    UNIVERSAL_SCRAPER,
    HOME_SERVERS,
    KESTREL_PLUG,
    KIZAKU_REPOS,
    DOWNLOADS,
    NET_SHIELD,
    KIZAKU_COMMUNITY,
    UPDATES,
    SYSTEM,
    BACKUP,
    LICENSE,
    CONTENT_CATALOG,
    MUSIC_EQUALIZER,
    ABOUT
}

/**
 * Unified Aura Glass Settings Hub hosting EVERY Kestrel setting, extension manager, player customizer,
 * gallery custom app logo picker, emoji background effect, and live GitHub commits/changelog/downloads
 * dashboard — completely inside Aura Glass with proper BackHandler navigation (never falls back to
 * the legacy Settings screen or legacy bottom navigation bar).
 */
@Composable
fun AnisuSettingsHubScreen(
    settings: AnisuUiRedesignSettings,
    currentUiLayoutMode: UiLayoutMode,
    connectedAccountSummary: String?,
    appVersionName: String,
    onUpdateSettings: ((AnisuUiRedesignSettings) -> AnisuUiRedesignSettings) -> Unit,
    onSelectUiLayoutMode: (UiLayoutMode) -> Unit,
    onOpenIntegrations: () -> Unit,
    onOpenExtensions: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onCreateBackup: () -> Unit,
    onRestoreBackup: () -> Unit,
    onClearDetailsCache: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    initialRoute: AuraSettingsRoute = AuraSettingsRoute.ROOT,
    updatesOverview: AppUpdatesOverview? = null,
    isLoadingUpdatesOverview: Boolean = false,
    onRefreshUpdatesOverview: () -> Unit = {},
    activeProfile: UserProfile = UserProfile(id = "guest", name = "Guest", subtitle = "Local account"),
    onOpenSearchForPick: (String) -> Unit = {},
    settingsViewModel: SettingsViewModel? = null,
    mangaViewModel: MangaSourceViewModel? = null,
    catalogRows: List<CatalogRow> = emptyList(),
    activeProviderName: String? = null,
    downloadManager: HighSpeedDownloadManager? = null,
    animeCount: Int = 0,
    mangaCount: Int = 0,
    novelCount: Int = 0
) {
    var page by remember(initialRoute) { mutableStateOf(initialRoute) }
    var studioTargetSlot by remember { mutableStateOf(PlayerIconSlot.PLAY) }

    val isLight = KestrelTheme.colors.isLightTheme
    val accent = if (isLight && settings.colorSwatch == AnisuColorSwatch.WHITE) {
        Color(0xFF0F172A)
    } else {
        settings.colorSwatch.primaryColor()
    }
    val onAccent = if (isLight && settings.colorSwatch == AnisuColorSwatch.WHITE) {
        Color.White
    } else {
        settings.colorSwatch.onPrimaryColor()
    }

    fun navigateUp() {
        page = when (page) {
            AuraSettingsRoute.ROOT -> {
                onBack()
                AuraSettingsRoute.ROOT
            }
            // Appearance children -> APPEARANCE
            AuraSettingsRoute.THEME,
            AuraSettingsRoute.NAV_BAR,
            AuraSettingsRoute.FROSTED_BLUR,
            AuraSettingsRoute.LAYOUT,
            AuraSettingsRoute.APP_LOGO,
            AuraSettingsRoute.CHROMA_SKY,
            AuraSettingsRoute.DOCK_FORGE,
            AuraSettingsRoute.POSTER_FRAME_TUNER,
            AuraSettingsRoute.DETAIL_STAGE_DESIGNER,
            AuraSettingsRoute.APP_UI_STYLE,
            AuraSettingsRoute.SUBTITLES,
            AuraSettingsRoute.PLAYER_LOOK,
            AuraSettingsRoute.LANGUAGE -> AuraSettingsRoute.APPEARANCE
            AuraSettingsRoute.UI_EDITOR_STUDIO -> AuraSettingsRoute.LAYOUT

            // Playback children -> PLAYBACK
            AuraSettingsRoute.CINEMA_CONSOLE,
            AuraSettingsRoute.READING_STUDIO,
            AuraSettingsRoute.PLAYER_CUSTOMIZER,
            AuraSettingsRoute.PLAYBACK_HUD_STUDIO,
            AuraSettingsRoute.SERVER_SEARCH,
            AuraSettingsRoute.WATCH_PARTY -> AuraSettingsRoute.PLAYBACK
            AuraSettingsRoute.ICON_CREATOR -> AuraSettingsRoute.PLAYER_CUSTOMIZER

            // Extensions children -> EXTENSIONS_HUB
            AuraSettingsRoute.REPO_INSTALLS,
            AuraSettingsRoute.BROWSE_REPOSITORY,
            AuraSettingsRoute.STREMIO_ADDONS,
            AuraSettingsRoute.MANGA_NOVEL_HUB,
            AuraSettingsRoute.UNIVERSAL_SCRAPER,
            AuraSettingsRoute.HOME_SERVERS,
            AuraSettingsRoute.KESTREL_PLUG,
            AuraSettingsRoute.KIZAKU_REPOS -> AuraSettingsRoute.EXTENSIONS_HUB
            AuraSettingsRoute.REPO_DETAIL,
            AuraSettingsRoute.PLUGIN_DOWNLOAD -> AuraSettingsRoute.REPO_INSTALLS
            AuraSettingsRoute.MANGA_NOVEL_DOWNLOAD -> AuraSettingsRoute.MANGA_NOVEL_HUB

            // Direct Root children -> ROOT
            else -> AuraSettingsRoute.ROOT
        }
    }

    // System hardware / gesture back ALWAYS stays inside Settings hierarchy!
    BackHandler(enabled = true) {
        navigateUp()
    }

    Box(modifier = modifier.fillMaxSize()) {
        AtelierBackdropLayer(settings = settings)

        CompositionLocalProvider(
            LocalAuraDesignSettings provides settings,
            com.kestrel.core.designsystem.LocalKestrelAuraSettings provides settings
        ) {
            AnimatedContent(
                targetState = page,
                transitionSpec = {
                    (fadeIn() + slideInHorizontally { it / 12 }) togetherWith
                        (fadeOut() + slideOutHorizontally { -it / 14 })
                },
                label = "aura_settings_page"
            ) { activePage ->
            when (activePage) {
                // Zero-VM instant routes: ROOT opens in <30ms without touching 2,000+ providers!
                AuraSettingsRoute.ROOT -> SettingsRootContent(
                    settings = settings,
                    connectedAccountSummary = connectedAccountSummary,
                    repoCount = -1,
                    mangaRepoCount = -1,
                    accent = accent,
                    onAccent = onAccent,
                    onBack = onBack,
                    onNavigate = { page = it }
                )

                AuraSettingsRoute.CHROMA_SKY -> ChromaBackdropAtelierPage(
                    settings = settings,
                    onBack = ::navigateUp
                )

                AuraSettingsRoute.DOCK_FORGE -> CanvasDockWorkbenchPage(
                    settings = settings,
                    onOpenPosterShowcase = { page = AuraSettingsRoute.POSTER_FRAME_TUNER },
                    onOpenTitleStage = { page = AuraSettingsRoute.DETAIL_STAGE_DESIGNER },
                    onBack = ::navigateUp
                )

                AuraSettingsRoute.POSTER_FRAME_TUNER -> PosterShowcaseTunerPage(
                    settings = settings,
                    catalogRows = catalogRows,
                    activeProviderName = activeProviderName ?: "Active Provider",
                    onBack = ::navigateUp
                )

                AuraSettingsRoute.DETAIL_STAGE_DESIGNER -> TitleStageStudioPage(
                    settings = settings,
                    providerMedia = catalogRows.flatMap { it.items },
                    activeProviderName = activeProviderName ?: "Active Provider",
                    onBack = ::navigateUp
                )

                AuraSettingsRoute.APP_UI_STYLE -> AppUiStyleSettingsPage(
                    uiSettings = settings,
                    onBack = ::navigateUp
                )

                AuraSettingsRoute.PLAYBACK_HUD_STUDIO -> CinemaDeckAtelierPage(
                    settings = settings,
                    onBack = ::navigateUp
                )

                AuraSettingsRoute.DOWNLOADS -> TransferVaultAtelierPage(
                    settings = settings,
                    downloadManager = downloadManager,
                    onBack = ::navigateUp
                )

                AuraSettingsRoute.NET_SHIELD -> RelayGatewayAtelierPage(
                    settings = settings,
                    onBack = ::navigateUp
                )

                AuraSettingsRoute.KIZAKU_COMMUNITY -> GuildHallAtelierPage(
                    settings = settings,
                    catalogRows = catalogRows,
                    profileDisplayName = activeProfile.name,
                    profileAvatarUrl = activeProfile.avatarUrl,
                    onBack = ::navigateUp
                )

                AuraSettingsRoute.INTEGRATIONS_AUTH -> KestrelNextSettingsHost(
                    folder = KestrelNextSettingsFolder.INTEGRATIONS_AUTH,
                    isTv = false,
                    onBack = ::navigateUp,
                    onOpenSearchForPick = onOpenSearchForPick
                )

                AuraSettingsRoute.AI_CURATOR -> KestrelNextSettingsHost(
                    folder = KestrelNextSettingsFolder.AI_CURATOR,
                    isTv = false,
                    onBack = ::navigateUp,
                    onOpenSearchForPick = onOpenSearchForPick
                )

                AuraSettingsRoute.CONTENT_CATALOG -> ContentCatalogHostPage(
                    onBack = ::navigateUp
                )

                AuraSettingsRoute.MUSIC_EQUALIZER -> StudioEqualizerHostPage(
                    onBack = ::navigateUp
                )

                AuraSettingsRoute.APPEARANCE -> AppearanceMenuContent(
                    settings = settings,
                    accent = accent,
                    onBack = ::navigateUp,
                    onNavigate = { page = it },
                    onResetAll = {
                        onUpdateSettings {
                            it.copy(
                                colorSwatch = AnisuColorSwatch.CORAL,
                                amoledBlack = false,
                                backgroundAnimation = BackgroundAnimationStyle.CIRCLES,
                                customEffectEmoji = "❄️",
                                navBar = AnisuNavBarSettings(),
                                frostedBlur = FrostedBlurSettings.PixelOsDefault,
                                subtitles = AnisuSubtitleAppearance()
                            )
                        }
                    }
                )

                AuraSettingsRoute.THEME -> WithSettingsVm(settingsViewModel) { vm ->
                    val settingsState by vm.uiState.collectAsStateWithLifecycle()
                    ThemeSettingsContent(
                        settings = settings,
                        appAppearance = settingsState.appAppearance,
                        accent = accent,
                        onAccent = onAccent,
                        onBack = ::navigateUp,
                        onUpdate = onUpdateSettings,
                        onSelectAppThemeMode = vm::setAppThemeMode,
                        onSelectAppFont = vm::setTvAppFont,
                        onToggleAmoledBlack = vm::setAmoledBlack,
                        onSetUiScale = vm::setAppUiScale,
                        onSelectExtensionRepoDesign = vm::setExtensionRepoDesign
                    )
                }

                AuraSettingsRoute.NAV_BAR -> WithSettingsVm(settingsViewModel) { vm ->
                    val settingsState by vm.uiState.collectAsStateWithLifecycle()
                    NavBarSettingsContent(
                        settings = settings,
                        customize = settingsState.appCustomize,
                        accent = accent,
                        onAccent = onAccent,
                        onBack = ::navigateUp,
                        onUpdate = onUpdateSettings,
                        onSelectNavBarStyle = vm::setNavBarStyle,
                        onToggleNavBarGlow = vm::setNavBarGlassGlow,
                        onSetBottomMarginDp = vm::setNavBottomMarginDp,
                        onSetNavBarScale = vm::setNavBarScale
                    )
                }

                AuraSettingsRoute.FROSTED_BLUR -> FrostedBlurSettingsContent(
                    settings = settings,
                    accent = accent,
                    onBack = ::navigateUp,
                    onUpdate = onUpdateSettings
                )

                AuraSettingsRoute.LAYOUT -> WithSettingsVm(settingsViewModel) { vm ->
                    val settingsState by vm.uiState.collectAsStateWithLifecycle()
                    LayoutSettingsContent(
                        settings = settings,
                        customize = settingsState.appCustomize,
                        currentUiLayoutMode = currentUiLayoutMode,
                        accent = accent,
                        onAccent = onAccent,
                        onBack = ::navigateUp,
                        onSelectUiLayoutMode = onSelectUiLayoutMode,
                        onUpdate = onUpdateSettings,
                        onSelectDetailStyle = vm::setDetailPageStyle,
                        onSelectDeviceMode = vm::setAppDeviceMode,
                        onSetHeroHeight = vm::setHeroHeightDp,
                        onToggleDynamicBg = vm::setDynamicBackground,
                        onToggleVerticalEpisodes = vm::setVerticalEpisodeList,
                        onSelectPhoneHeaderStyle = vm::setPhoneHeaderStyle,
                        onToggleShowPosterTitles = vm::setShowPosterTitles,
                        onToggleHikariPosterGlow = vm::setHikariPosterGlow,
                        onOpenUiEditorStudio = { page = AuraSettingsRoute.UI_EDITOR_STUDIO }
                    )
                }

                AuraSettingsRoute.UI_EDITOR_STUDIO -> WithSettingsVm(settingsViewModel) { vm ->
                    val settingsState by vm.uiState.collectAsStateWithLifecycle()
                    AppUiEditorStudioPage(
                        initialStudio = settingsState.appCustomize.studio,
                        onBack = ::navigateUp,
                        onApplyStudio = { studio ->
                            vm.saveAppUiStudioSettings(studio)
                            navigateUp()
                        },
                        onResetStudio = vm::resetAppUiStudioSettings
                    )
                }

                AuraSettingsRoute.APP_LOGO -> CustomAppLogoSettingsContent(
                    settings = settings,
                    accent = accent,
                    onAccent = onAccent,
                    onBack = ::navigateUp,
                    onUpdate = onUpdateSettings
                )

                AuraSettingsRoute.SUBTITLES -> WithSettingsVm(settingsViewModel) { vm ->
                    val playerCustomization by vm.playerCustomization.collectAsStateWithLifecycle()
                    SubtitlesSettingsContent(
                        settings = settings,
                        subtitlesOnByDefault = playerCustomization.subtitlesOnByDefault,
                        accent = accent,
                        onBack = ::navigateUp,
                        onUpdate = onUpdateSettings,
                        onToggleSubtitlesByDefault = vm::setSubtitlesOnByDefault
                    )
                }

                AuraSettingsRoute.PLAYER_LOOK -> PlayerAppearanceContent(
                    settings = settings,
                    accent = accent,
                    onAccent = onAccent,
                    onBack = ::navigateUp,
                    onUpdate = onUpdateSettings,
                    onOpenPlayerCustomizer = { page = AuraSettingsRoute.PLAYER_CUSTOMIZER }
                )

                AuraSettingsRoute.LANGUAGE -> WithSettingsVm(settingsViewModel) { vm ->
                    val settingsState by vm.uiState.collectAsStateWithLifecycle()
                    LanguageSettingsContent(
                        settings = settings,
                        appLanguage = settingsState.appAppearance.tvAppLanguage,
                        accent = accent,
                        onAccent = onAccent,
                        onBack = ::navigateUp,
                        onUpdate = onUpdateSettings,
                        onSelectAppLanguage = vm::setTvAppLanguage
                    )
                }

                AuraSettingsRoute.HOME_LAYOUT -> WithSettingsVm(settingsViewModel) { vm ->
                    val settingsState by vm.uiState.collectAsStateWithLifecycle()
                    HomeLayoutSettingsContent(
                        settings = settings,
                        customize = settingsState.appCustomize,
                        accent = accent,
                        onAccent = onAccent,
                        onBack = ::navigateUp,
                        onUpdate = onUpdateSettings,
                        onToggleStreamingServices = vm::setShowStreamingServices,
                        onToggleProviderButton = vm::setShowProviderButton,
                        onSelectPhoneHeaderStyle = vm::setPhoneHeaderStyle,
                        onToggleShowPosterTitles = vm::setShowPosterTitles,
                        onToggleHikariPosterGlow = vm::setHikariPosterGlow
                    )
                }

                AuraSettingsRoute.PLAYBACK -> WithSettingsVm(settingsViewModel) { vm ->
                    val settingsState by vm.uiState.collectAsStateWithLifecycle()
                    val playerCustomization by vm.playerCustomization.collectAsStateWithLifecycle()
                    PlaybackSettingsContent(
                        settings = settings,
                        settingsState = settingsState,
                        playerCustomization = playerCustomization,
                        accent = accent,
                        onAccent = onAccent,
                        onBack = ::navigateUp,
                        onUpdate = onUpdateSettings,
                        settingsViewModel = vm,
                        onOpenCinemaConsole = { page = AuraSettingsRoute.CINEMA_CONSOLE },
                        onOpenReadingStudio = { page = AuraSettingsRoute.READING_STUDIO },
                        onOpenPlayerCustomizer = { page = AuraSettingsRoute.PLAYER_CUSTOMIZER },
                        onOpenPlaybackHudStudio = { page = AuraSettingsRoute.PLAYBACK_HUD_STUDIO },
                        onOpenServerSearch = { page = AuraSettingsRoute.SERVER_SEARCH },
                        onOpenWatchParty = { page = AuraSettingsRoute.WATCH_PARTY }
                    )
                }

                AuraSettingsRoute.CINEMA_CONSOLE -> KestrelCinemaConsolePage(
                    onBack = ::navigateUp,
                    blurSettings = settings.frostedBlur,
                    accent = accent,
                    onAccent = onAccent
                )

                AuraSettingsRoute.READING_STUDIO -> KestrelReadingStudioPage(
                    onBack = ::navigateUp,
                    blurSettings = settings.frostedBlur,
                    accent = accent,
                    onAccent = onAccent
                )

                AuraSettingsRoute.PLAYER_CUSTOMIZER -> WithSettingsVm(settingsViewModel) { vm ->
                    val playerCustomization by vm.playerCustomization.collectAsStateWithLifecycle()
                    PlayerCustomizationPage(
                        initialSettings = playerCustomization,
                        onBack = ::navigateUp,
                        onApplyChanges = { updated ->
                            vm.savePlayerCustomization(updated)
                            navigateUp()
                        },
                        onResetToDefault = vm::resetPlayerCustomizationToDefault,
                        onOpenIconCreator = { slot, draft ->
                            vm.savePlayerCustomization(draft)
                            studioTargetSlot = slot
                            page = AuraSettingsRoute.ICON_CREATOR
                        },
                        blurSettings = settings.frostedBlur,
                        accent = accent,
                        onAccent = onAccent
                    )
                }

                AuraSettingsRoute.ICON_CREATOR -> WithSettingsVm(settingsViewModel) { vm ->
                    val playerCustomization by vm.playerCustomization.collectAsStateWithLifecycle()
                    IconCreatorStudioPage(
                        initialSlot = studioTargetSlot,
                        currentCustomization = playerCustomization,
                        onBack = ::navigateUp,
                        onSaveIconToSlot = { slot, icon ->
                            vm.saveCustomIconToSlot(slot, icon)
                            navigateUp()
                        },
                        onResetSlotIcon = vm::resetCustomIconSlot,
                        onResetAllIcons = vm::resetAllCustomIcons
                    )
                }

                AuraSettingsRoute.SERVER_SEARCH -> WithSettingsVm(settingsViewModel) { vm ->
                    val settingsState by vm.uiState.collectAsStateWithLifecycle()
                    ServerSearchSettingsContent(
                        settings = settings,
                        settingsState = settingsState,
                        accent = accent,
                        onAccent = onAccent,
                        onBack = ::navigateUp,
                        settingsViewModel = vm
                    )
                }

                AuraSettingsRoute.WATCH_PARTY -> WithSettingsVm(settingsViewModel) { vm ->
                    val watchPartyState by vm.watchPartyState.collectAsStateWithLifecycle()
                    val watchPartyRelayUrl by vm.watchPartyRelayUrl.collectAsStateWithLifecycle()
                    WatchPartySettingsPage(
                        partyState = watchPartyState,
                        savedRelayUrl = watchPartyRelayUrl,
                        onBack = ::navigateUp,
                        onJoinParty = { code -> vm.joinWatchPartyFromSettings(code, activeProfile) },
                        onCreateParty = { roomName, isPublic ->
                            vm.createWatchPartyFromSettings(
                                profile = activeProfile,
                                roomName = roomName,
                                isPublic = isPublic
                            )
                        },
                        onLeaveParty = vm::leaveWatchPartyFromSettings,
                        onRefreshPublicRooms = vm::refreshPublicWatchParties,
                        onSendChat = vm::sendWatchPartyChatFromSettings,
                        onSaveRelayUrl = vm::saveWatchPartyRelayUrl
                    )
                }

                AuraSettingsRoute.EXTENSIONS_HUB -> WithSettingsVm(settingsViewModel) { vm ->
                    WithMangaVm(mangaViewModel) { mvm ->
                        val settingsState by vm.uiState.collectAsStateWithLifecycle()
                        val mangaState by mvm.uiState.collectAsStateWithLifecycle()
                        ExtensionsHubContent(
                            settings = settings,
                            extensionRepoDesign = settingsState.appAppearance.extensionRepoDesign,
                            pluginRepoCount = settingsState.pluginRepos.size,
                            stremioAddonCount = settingsState.stremioAddons.size,
                            mangaRepoCount = mangaState.repos.size,
                            accent = accent,
                            onAccent = onAccent,
                            onBack = ::navigateUp,
                            onNavigate = { page = it }
                        )
                    }
                }

                AuraSettingsRoute.REPO_INSTALLS -> WithSettingsVm(settingsViewModel, showProviderDialogs = true) { vm ->
                    val settingsState by vm.uiState.collectAsStateWithLifecycle()
                    RepoInstallsPage(
                        state = settingsState,
                        onBack = ::navigateUp,
                        onOpenPluginDownload = { page = AuraSettingsRoute.PLUGIN_DOWNLOAD },
                        onOpenRepoDetail = { repoId ->
                            vm.selectRepoDetail(repoId)
                            page = AuraSettingsRoute.REPO_DETAIL
                        },
                        onRepoInputChanged = vm::onPluginRepoInputChanged,
                        onAddRepo = vm::addPluginRepository,
                        onRefreshAll = vm::refreshAllPluginRepositories,
                        onUpdateAll = vm::updateAllInstalledPlugins,
                        onUninstallAll = vm::uninstallAllInstalledPlugins,
                        onRefreshRepo = vm::refreshRepository,
                        onInstallAllInRepo = vm::installAllInRepo,
                        onDeleteRepo = vm::removeRepository,
                        onInstallOrUpdatePlugin = vm::installOrUpdatePlugin,
                        onUninstallPlugin = vm::uninstallPlugin,
                        onTogglePluginEnabled = vm::togglePluginEnabled,
                        onOpenPluginSettings = vm::openPluginSettings,
                        onDismissBanner = vm::dismissBanner
                    )
                }

                AuraSettingsRoute.REPO_DETAIL -> WithSettingsVm(settingsViewModel, showProviderDialogs = true) { vm ->
                    val settingsState by vm.uiState.collectAsStateWithLifecycle()
                    val selectedRepo = settingsState.pluginRepos.firstOrNull {
                        it.id == settingsState.actions.selectedRepoDetailId
                    }
                    if (selectedRepo == null) {
                        LaunchedEffect(Unit) { navigateUp() }
                        Box(Modifier.fillMaxSize())
                    } else {
                        RepoDetailPage(
                            state = settingsState,
                            repo = selectedRepo,
                            onBack = ::navigateUp,
                            onRefreshRepo = { vm.refreshRepository(selectedRepo.id) },
                            onInstallAll = { vm.installAllInRepo(selectedRepo.id) },
                            onInstallOrUpdatePlugin = vm::installOrUpdatePlugin,
                            onUninstallPlugin = vm::uninstallPlugin,
                            onOpenPluginSettings = vm::openPluginSettings,
                            onDismissBanner = vm::dismissBanner,
                            onTestPlugin = vm::testPlugin
                        )
                    }
                }

                AuraSettingsRoute.PLUGIN_DOWNLOAD -> WithSettingsVm(settingsViewModel, showProviderDialogs = true) { vm ->
                    val settingsState by vm.uiState.collectAsStateWithLifecycle()
                    PluginDownloadPage(
                        state = settingsState,
                        onBack = ::navigateUp,
                        onSearchChanged = vm::onPluginSearchChanged,
                        onSelectCategory = vm::setPluginDownloadCategory,
                        onSelectLanguage = vm::setPluginDownloadLanguage,
                        onSelectRepoFilter = vm::selectPluginRepoFilter,
                        onInstallOrUpdatePlugin = vm::installOrUpdatePlugin,
                        onUninstallPlugin = vm::uninstallPlugin,
                        onOpenPluginSettings = vm::openPluginSettings,
                        onDismissBanner = vm::dismissBanner,
                        onTestPlugin = vm::testPlugin
                    )
                }

                AuraSettingsRoute.BROWSE_REPOSITORY -> KestrelNextSettingsHost(
                    folder = KestrelNextSettingsFolder.BROWSE_REPOSITORY,
                    isTv = false,
                    onBack = ::navigateUp,
                    onOpenSearchForPick = onOpenSearchForPick
                )

                AuraSettingsRoute.STREMIO_ADDONS -> WithSettingsVm(settingsViewModel, showProviderDialogs = true) { vm ->
                    val settingsState by vm.uiState.collectAsStateWithLifecycle()
                    AuraStremioAddonsPage(
                        settings = settings,
                        state = settingsState,
                        accent = accent,
                        onAccent = onAccent,
                        onBack = ::navigateUp,
                        onInputChanged = vm::onAddonInputChanged,
                        onInstallAddon = vm::installAddonUrl,
                        onRefreshAddon = vm::refreshRepository,
                        onOpenSettings = vm::openPluginSettings,
                        onToggleEnabled = vm::togglePluginEnabled,
                        onDeleteAddon = vm::removeRepository,
                        onDismissBanner = vm::dismissBanner
                    )
                }

                AuraSettingsRoute.MANGA_NOVEL_HUB -> WithMangaVm(mangaViewModel) { mvm ->
                    val mangaState by mvm.uiState.collectAsStateWithLifecycle()
                    NovelsAndMangaInstallsPage(
                        state = mangaState,
                        scope = SourceCatalogScope.ALL,
                        onBack = ::navigateUp,
                        onOpenPluginDownload = { repoId ->
                            mvm.selectMangaRepo(repoId.orEmpty())
                            page = AuraSettingsRoute.MANGA_NOVEL_DOWNLOAD
                        },
                        onRepoInputChanged = mvm::onMangaRepoInputChanged,
                        onAddRepo = mvm::addMangaRepository,
                        onRefreshAll = mvm::refreshAllMangaRepositories,
                        onUpdateAll = mvm::updateAllMangaExtensions,
                        onUninstallAll = mvm::uninstallAllMangaExtensions,
                        onRefreshRepo = mvm::refreshMangaRepository,
                        onInstallAllInRepo = mvm::installAllMangaExtensions,
                        onDeleteRepo = mvm::removeMangaRepository,
                        onRestoreDefaults = mvm::restoreDefaultMangaRepositories,
                        onInstallExtension = mvm::installMangaExtension,
                        onUninstallExtension = mvm::uninstallMangaExtension,
                        onDismissBanner = mvm::dismissBanner
                    )
                }

                AuraSettingsRoute.MANGA_NOVEL_DOWNLOAD -> WithMangaVm(mangaViewModel) { mvm ->
                    val mangaState by mvm.uiState.collectAsStateWithLifecycle()
                    NovelsAndMangaDownloadPage(
                        state = mangaState,
                        initialRepoId = mangaState.selectedRepoId,
                        scope = SourceCatalogScope.ALL,
                        onBack = ::navigateUp,
                        onSearchChanged = mvm::onMangaExtensionSearchChanged,
                        onInstall = mvm::installMangaExtension,
                        onUninstall = mvm::uninstallMangaExtension,
                        onTest = mvm::testMangaExtension,
                        onInstallAll = mvm::installAllMangaExtensions,
                        onDismissBanner = mvm::dismissBanner
                    )
                }

                AuraSettingsRoute.UNIVERSAL_SCRAPER -> UniversalScraperPage(
                    onBack = ::navigateUp
                )

                AuraSettingsRoute.HOME_SERVERS -> KestrelNextSettingsHost(
                    folder = KestrelNextSettingsFolder.HOME_SERVERS,
                    isTv = false,
                    onBack = ::navigateUp,
                    onOpenSearchForPick = onOpenSearchForPick
                )

                AuraSettingsRoute.KIZAKU_REPOS -> Box(modifier = Modifier.fillMaxSize()) {
                    KizakuReposContent(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 76.dp,
                            start = 16.dp,
                            end = 16.dp,
                            bottom = 112.dp
                        )
                    )
                    AnisuFrostedTopBar(
                        title = "Kizaku (.zaku) Repositories",
                        onBack = ::navigateUp,
                        blurSettings = settings.frostedBlur
                    )
                }

                AuraSettingsRoute.KESTREL_PLUG -> WithSettingsVm(settingsViewModel) { vm ->
                    val settingsState by vm.uiState.collectAsStateWithLifecycle()
                    KestrelPlugPage(
                        plugState = settingsState.kestrelPlug,
                        downloadingPackIds = settingsState.actions.downloadingPlugIds,
                        onBack = ::navigateUp,
                        onOpenStreamSources = { page = AuraSettingsRoute.REPO_INSTALLS },
                        onRefreshCatalog = vm::refreshPlugCatalog,
                        onDownloadPack = vm::downloadPlugPack,
                        onApplyPack = vm::applyPlugPack,
                        onDisableGlass = vm::disableLiquidGlass,
                        onUninstallPack = vm::uninstallPlugPack,
                        onFrostIntensityChange = vm::setLiquidGlassFrostIntensity,
                        onResetAllPacks = vm::resetAllPlugPacks
                    )
                }

                AuraSettingsRoute.UPDATES -> UpdatesSettingsContent(
                    settings = settings,
                    appVersionName = appVersionName,
                    overview = updatesOverview,
                    isLoadingOverview = isLoadingUpdatesOverview,
                    accent = accent,
                    onAccent = onAccent,
                    onBack = ::navigateUp,
                    onCheckNow = onCheckForUpdates,
                    onRefreshOverview = onRefreshUpdatesOverview,
                    onUpdate = onUpdateSettings
                )

                AuraSettingsRoute.SYSTEM -> SystemDiagnosticsContent(
                    settings = settings,
                    accent = accent,
                    onBack = ::navigateUp,
                    onUpdate = onUpdateSettings
                )

                AuraSettingsRoute.BACKUP -> SnapshotArchiveAtelierPage(
                    settings = settings,
                    animeCount = animeCount,
                    mangaCount = mangaCount,
                    novelCount = novelCount,
                    onBack = ::navigateUp,
                    onClearCache = onClearDetailsCache
                )

                AuraSettingsRoute.LICENSE, AuraSettingsRoute.ABOUT -> SimpleInfoPage(
                    title = if (activePage == AuraSettingsRoute.ABOUT) "About" else "License and attribution",
                    body = if (activePage == AuraSettingsRoute.ABOUT) {
                        "Kizaku $appVersionName — Aura Glass UI\nOpen-source streaming hub with TMDB, AniList, Trakt, Manga, Novels & modular provider support."
                    } else {
                        "Metadata provided by TMDB & AniList APIs. Built with Aura Glass translucent design architecture."
                    },
                    settings = settings,
                    onBack = ::navigateUp
                )
            }
            }
        }
    }
}

@Composable
private fun WithSettingsVm(
    provided: SettingsViewModel?,
    showProviderDialogs: Boolean = false,
    content: @Composable (SettingsViewModel) -> Unit
) {
    val vm = provided ?: hiltViewModel<SettingsViewModel>()
    Box(modifier = Modifier.fillMaxSize()) {
        content(vm)
        if (showProviderDialogs) {
            val state by vm.uiState.collectAsStateWithLifecycle()
            when (val target = state.actions.activeSettingsTarget) {
                is ProviderSettingsUiTarget.NuvioConfig -> {
                    NuvioSettingsDialog(
                        target = target,
                        isSaving = state.actions.isSavingSettings,
                        errorMessage = state.actions.settingsError,
                        onDismiss = vm::dismissSettingsDialog,
                        onSave = { values, headers ->
                            vm.saveNuvioSettings(target.pluginId, values, headers)
                        }
                    )
                }
                is ProviderSettingsUiTarget.StremioConfig -> {
                    StremioSettingsDialog(
                        target = target,
                        isSaving = state.actions.isSavingSettings,
                        errorMessage = state.actions.settingsError,
                        onDismiss = vm::dismissSettingsDialog,
                        onSave = { manifestUrl, configValues, headers ->
                            vm.saveStremioSettings(target.pluginId, manifestUrl, configValues, headers)
                        }
                    )
                }
                else -> Unit
            }
        }
    }
}

@Composable
private fun WithMangaVm(
    provided: MangaSourceViewModel?,
    content: @Composable (MangaSourceViewModel) -> Unit
) {
    val vm = provided ?: hiltViewModel<MangaSourceViewModel>()
    content(vm)
}
@Composable
private fun SettingsRootContent(
    settings: AnisuUiRedesignSettings,
    connectedAccountSummary: String?,
    repoCount: Int,
    mangaRepoCount: Int,
    accent: Color,
    onAccent: Color,
    onBack: () -> Unit,
    onNavigate: (AuraSettingsRoute) -> Unit
) {
    WithoutPlatformOverscroll {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 76.dp, start = 16.dp, end = 16.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            flingBehavior = rememberKestrelFling(1.24f)
        ) {
        item {
            SettingsSectionLabel("ACCOUNT & INTEGRATIONS")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigate(AuraSettingsRoute.INTEGRATIONS_AUTH) }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(KestrelTheme.colors.surfaceLow),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.Person, null, tint = KestrelTheme.colors.textSecondary)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = connectedAccountSummary ?: "Not connected",
                                color = KestrelTheme.colors.textPrimary,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "AniList, MAL, TMDB, Trakt, Simkl & OMDb",
                                color = KestrelTheme.colors.textSecondary,
                                fontSize = 12.5.sp
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(accent)
                                .padding(horizontal = 16.dp, vertical = 9.dp)
                        ) {
                            Text("Connect", color = onAccent, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    SettingsNavRow(
                        icon = Icons.Outlined.AutoAwesome,
                        title = "AI Curator",
                        subtitle = "Smart picks & personalized discovery assistant",
                        accent = accent,
                        onClick = { onNavigate(AuraSettingsRoute.AI_CURATOR) }
                    )
                }
            }
        }

        item {
            SettingsSectionLabel("PERSONALIZATION")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Column {
                    SettingsNavRow(
                        icon = Icons.Outlined.Palette,
                        title = "Appearance",
                        subtitle = "Theme, Chroma sky backdrop, dock & poster studios, detail stage & layout",
                        accent = accent,
                        onClick = { onNavigate(AuraSettingsRoute.APPEARANCE) }
                    )
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    SettingsNavRow(
                        icon = Icons.Outlined.ViewAgenda,
                        title = "Home layout",
                        subtitle = "Order, streaming bars & visibility of home rows",
                        accent = accent,
                        onClick = { onNavigate(AuraSettingsRoute.HOME_LAYOUT) }
                    )
                }
            }
        }

        item {
            SettingsSectionLabel("PLAYER & AUDIO")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Column {
                    SettingsNavRow(
                        icon = Icons.Outlined.PlayCircleOutline,
                        title = "Playback & Player",
                        subtitle = "Sources, quality, audio, gestures, Playback HUD studio, servers & Watch Party",
                        accent = accent,
                        onClick = { onNavigate(AuraSettingsRoute.PLAYBACK) }
                    )
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    SettingsNavRow(
                        icon = Icons.Outlined.GraphicEq,
                        title = "Music Equalizer & 8D Audio",
                        subtitle = "10-band EQ, AutoEq headphone curves, Dolby, Dirac & reverb",
                        accent = accent,
                        onClick = { onNavigate(AuraSettingsRoute.MUSIC_EQUALIZER) }
                    )
                }
            }
        }

        item {
            SettingsSectionLabel("CONTENT & SOURCES")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Column {
                    SettingsNavRow(
                        icon = Icons.Outlined.Extension,
                        title = "Extensions & Repositories",
                        subtitle = if (repoCount >= 0 && mangaRepoCount >= 0) {
                            "$repoCount stream repos · $mangaRepoCount manga/novel repos · Browse & Scrapers"
                        } else {
                            "Stream repos, manga & novel sources, browse & scrapers"
                        },
                        accent = accent,
                        onClick = { onNavigate(AuraSettingsRoute.EXTENSIONS_HUB) }
                    )
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    SettingsNavRow(
                        icon = Icons.Outlined.Language,
                        title = "Content & Catalog",
                        subtitle = "Language, Episode Metadata priority, Unified Library, Adult Blocker & Home Lists",
                        accent = accent,
                        onClick = { onNavigate(AuraSettingsRoute.CONTENT_CATALOG) }
                    )
                }
            }
        }

        item {
            SettingsSectionLabel("DOWNLOADS, NETWORK & COMMUNITY")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Column {
                    SettingsNavRow(
                        icon = Icons.Outlined.Download,
                        title = "Download",
                        subtitle = "Parallel queues, HLS stream segments, Wi-Fi guard & active downloads",
                        accent = accent,
                        onClick = { onNavigate(AuraSettingsRoute.DOWNLOADS) }
                    )
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    SettingsNavRow(
                        icon = Icons.Outlined.Dns,
                        title = "Net Shield",
                        subtitle = "DoH encrypted DNS, SOCKS5/HTTP proxy, User-Agent & connection diagnostics",
                        accent = accent,
                        onClick = { onNavigate(AuraSettingsRoute.NET_SHIELD) }
                    )
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    SettingsNavRow(
                        icon = Icons.Outlined.Group,
                        title = "Kizaku Community",
                        subtitle = "User badges, Badge Shop, Circle Picks, standings & community options",
                        accent = accent,
                        onClick = { onNavigate(AuraSettingsRoute.KIZAKU_COMMUNITY) }
                    )
                }
            }
        }

        item {
            SettingsSectionLabel("APP")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Column {
                    SettingsNavRow(
                        icon = Icons.Outlined.SystemUpdate,
                        title = "Updates & Commits",
                        subtitle = "GitHub commits, changelog & download counter",
                        accent = accent,
                        onClick = { onNavigate(AuraSettingsRoute.UPDATES) }
                    )
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    SettingsNavRow(
                        icon = Icons.Outlined.SettingsApplications,
                        title = "System",
                        subtitle = "Logs and diagnostics",
                        accent = accent,
                        onClick = { onNavigate(AuraSettingsRoute.SYSTEM) }
                    )
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    SettingsNavRow(
                        icon = Icons.Outlined.Backup,
                        title = "Backup & Restore",
                        subtitle = "Export/import history, enabled settings, installed repos & GitHub Gist sync",
                        accent = accent,
                        onClick = { onNavigate(AuraSettingsRoute.BACKUP) }
                    )
                }
            }
        }

        item {
            SettingsSectionLabel("INFO")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Column {
                    SettingsNavRow(
                        icon = Icons.Outlined.Info,
                        title = "License and attribution",
                        subtitle = "Credits and open-source licenses",
                        accent = accent,
                        onClick = { onNavigate(AuraSettingsRoute.LICENSE) }
                    )
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    SettingsNavRow(
                        icon = Icons.Outlined.Info,
                        title = "About",
                        subtitle = "Kizaku Aura Glass version & links",
                        accent = accent,
                        onClick = { onNavigate(AuraSettingsRoute.ABOUT) }
                    )
                }
            }
        }
        }
    }

    AnisuFrostedTopBar(title = "Settings", onBack = onBack, blurSettings = settings.frostedBlur)
}

@Composable
private fun ExtensionsHubContent(
    settings: AnisuUiRedesignSettings,
    extensionRepoDesign: ExtensionRepoDesignStyle,
    pluginRepoCount: Int,
    stremioAddonCount: Int,
    mangaRepoCount: Int,
    accent: Color,
    onAccent: Color,
    onBack: () -> Unit,
    onNavigate: (AuraSettingsRoute) -> Unit
) {
    val themeColors = KestrelTheme.colors
    var searchQuery by remember { mutableStateOf("") }

    if (extensionRepoDesign == ExtensionRepoDesignStyle.COMPACT_HUB) {
        val compactEngines = listOf(
            Triple(Icons.Outlined.Extension, "Stream Repos", "$pluginRepoCount repos") to AuraSettingsRoute.REPO_INSTALLS,
            Triple(Icons.Outlined.Explore, "Browse Hub", "Discover") to AuraSettingsRoute.BROWSE_REPOSITORY,
            Triple(Icons.Outlined.Extension, "Kizaku (.zaku)", "Repositories") to AuraSettingsRoute.KIZAKU_REPOS,
            Triple(Icons.Rounded.Widgets, "Stremio", "$stremioAddonCount addons") to AuraSettingsRoute.STREMIO_ADDONS,
            Triple(Icons.Outlined.MenuBook, "Manga & Novel", "$mangaRepoCount repos") to AuraSettingsRoute.MANGA_NOVEL_HUB,
            Triple(Icons.Outlined.AutoStories, "Web Scraper", "Custom sites") to AuraSettingsRoute.UNIVERSAL_SCRAPER,
            Triple(Icons.Outlined.Dns, "Home Servers", "Jellyfin / Plex") to AuraSettingsRoute.HOME_SERVERS,
            Triple(Icons.Outlined.ColorLens, "Visual Packs", "KestrelPlug") to AuraSettingsRoute.KESTREL_PLUG
        ).filter { (meta, _) ->
            searchQuery.isBlank() ||
                meta.second.contains(searchQuery, ignoreCase = true) ||
                meta.third.contains(searchQuery, ignoreCase = true)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 76.dp, start = 16.dp, end = 16.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search extensions & sources…", color = themeColors.textSecondary, fontSize = 14.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = themeColors.textPrimary,
                        unfocusedTextColor = themeColors.textPrimary,
                        focusedBorderColor = accent,
                        unfocusedBorderColor = themeColors.borderSubtle,
                        focusedContainerColor = themeColors.surfaceLow,
                        unfocusedContainerColor = themeColors.surfaceLow
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                AnisuFrostedCard(
                    blurSettings = settings.frostedBlur,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                        .clickable { onNavigate(AuraSettingsRoute.REPO_INSTALLS) }
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(accent),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.Extension, null, tint = onAccent, modifier = Modifier.size(20.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("All sources & management", color = themeColors.textPrimary, fontSize = 15.5.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = "$pluginRepoCount stream repos · $stremioAddonCount addons · $mangaRepoCount manga repos",
                                color = themeColors.textSecondary,
                                fontSize = 12.sp
                            )
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = accent)
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    listOf(
                        Triple(Icons.Outlined.Explore, "Repos", "$pluginRepoCount") to AuraSettingsRoute.REPO_INSTALLS,
                        Triple(Icons.Outlined.Extension, "Browse", "Hub") to AuraSettingsRoute.BROWSE_REPOSITORY,
                        Triple(Icons.Outlined.AutoStories, "Scrape", "Site") to AuraSettingsRoute.UNIVERSAL_SCRAPER
                    ).forEach { (meta, route) ->
                        AnisuFrostedCard(
                            blurSettings = settings.frostedBlur,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onNavigate(route) }
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(accent.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(meta.first, null, tint = accent, modifier = Modifier.size(16.dp))
                                    }
                                    Text(meta.third, color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                                Text(meta.second, color = themeColors.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            item {
                SettingsSectionLabel("ENGINES & SOURCES")
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    compactEngines.chunked(2).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowItems.forEach { (meta, route) ->
                                AnisuFrostedCard(
                                    blurSettings = settings.frostedBlur,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onNavigate(route) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(accent.copy(alpha = 0.14f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(meta.first, null, tint = accent, modifier = Modifier.size(18.dp))
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = meta.second,
                                                color = themeColors.textPrimary,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = meta.third,
                                                color = themeColors.textSecondary,
                                                fontSize = 11.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                            if (rowItems.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        AnisuFrostedTopBar(title = "Extensions", onBack = onBack, blurSettings = settings.frostedBlur)
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 76.dp, start = 16.dp, end = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SettingsSectionLabel("REPOSITORIES & EXTENSIONS")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Column {
                    SettingsNavRow(
                        icon = Icons.Outlined.Extension,
                        title = "Stream Repositories & Plugins",
                        subtitle = "$pluginRepoCount repositories · Install, update & manage streaming plugins",
                        accent = accent,
                        onClick = { onNavigate(AuraSettingsRoute.REPO_INSTALLS) }
                    )
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    SettingsNavRow(
                        icon = Icons.Outlined.Explore,
                        title = "Browse Repository",
                        subtitle = "Auto-discover CS3, Nuvio, Stremio, Sora, AnymeX & community repos",
                        accent = accent,
                        onClick = { onNavigate(AuraSettingsRoute.BROWSE_REPOSITORY) }
                    )
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    SettingsNavRow(
                        icon = Icons.Outlined.Extension,
                        title = "Kizaku (.zaku) Repositories",
                        subtitle = "Add a Kizaku repo link & install .zaku providers",
                        accent = accent,
                        onClick = { onNavigate(AuraSettingsRoute.KIZAKU_REPOS) }
                    )
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    SettingsNavRow(
                        icon = Icons.Rounded.Widgets,
                        title = "Stremio Addons",
                        subtitle = if (stremioAddonCount > 0) {
                            "$stremioAddonCount installed · Add manifest URLs & configure Stremio addons"
                        } else {
                            "Install via https://.../manifest.json or stremio:// URLs"
                        },
                        accent = accent,
                        onClick = { onNavigate(AuraSettingsRoute.STREMIO_ADDONS) }
                    )
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    SettingsNavRow(
                        icon = Icons.Outlined.MenuBook,
                        title = "Manga & Novel Repositories",
                        subtitle = "$mangaRepoCount repos · Komikku, Mihon, Suwatte, Aidoku & Legado",
                        accent = accent,
                        onClick = { onNavigate(AuraSettingsRoute.MANGA_NOVEL_HUB) }
                    )
                }
            }
        }

        item {
            SettingsSectionLabel("ADVANCED SOURCES & SERVERS")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Column {
                    SettingsNavRow(
                        icon = Icons.Outlined.AutoStories,
                        title = "Universal Scraper",
                        subtitle = "Add any website URL as a live custom streaming source",
                        accent = accent,
                        onClick = { onNavigate(AuraSettingsRoute.UNIVERSAL_SCRAPER) }
                    )
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    SettingsNavRow(
                        icon = Icons.Outlined.Dns,
                        title = "Home Servers",
                        subtitle = "Jellyfin, Emby, Plex, Komga/Kavita & WebDAV",
                        accent = accent,
                        onClick = { onNavigate(AuraSettingsRoute.HOME_SERVERS) }
                    )
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    SettingsNavRow(
                        icon = Icons.Outlined.ColorLens,
                        title = "KestrelPlug Visual Packs",
                        subtitle = "Download & manage Liquid Glass and visual style packs",
                        accent = accent,
                        onClick = { onNavigate(AuraSettingsRoute.KESTREL_PLUG) }
                    )
                }
            }
        }
    }

    AnisuFrostedTopBar(title = "Extensions & Sources", onBack = onBack, blurSettings = settings.frostedBlur)
}

@Composable
private fun AppearanceMenuContent(
    settings: AnisuUiRedesignSettings,
    accent: Color,
    onBack: () -> Unit,
    onNavigate: (AuraSettingsRoute) -> Unit,
    onResetAll: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 76.dp, start = 16.dp, end = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SettingsSectionLabel("LOOK & EFFECTS")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Column {
                    SettingsNavRow(
                        icon = Icons.Outlined.ColorLens,
                        title = "Theme & Background Effects",
                        subtitle = "${settings.colorSwatch.displayName} · ${settings.backgroundAnimation.displayName}",
                        accent = accent,
                        onClick = { onNavigate(AuraSettingsRoute.THEME) }
                    )
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    SettingsNavRow(
                        icon = Icons.Outlined.Tune,
                        title = "Navigation bar",
                        subtitle = "Glass physics bar shape, opacity, blur & auto-hide",
                        accent = accent,
                        onClick = { onNavigate(AuraSettingsRoute.NAV_BAR) }
                    )
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    SettingsNavRow(
                        icon = Icons.Outlined.BlurOn,
                        title = "Frosted blur",
                        subtitle = "Fine-tune glass intensity, specular sheen & rim",
                        accent = accent,
                        onClick = { onNavigate(AuraSettingsRoute.FROSTED_BLUR) }
                    )
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    SettingsNavRow(
                        icon = Icons.Outlined.ViewCarousel,
                        title = "Layout & Interface Mode",
                        subtitle = "Aura Glass (Default), device mode, hero height & UI Studio",
                        accent = accent,
                        onClick = { onNavigate(AuraSettingsRoute.LAYOUT) }
                    )
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    SettingsNavRow(
                        icon = Icons.Outlined.PhotoLibrary,
                        title = "Custom App Logo",
                        subtitle = if (settings.customAppLogoPath != null) "Custom gallery logo active" else "Pick any image from your gallery as launcher logo",
                        accent = accent,
                        onClick = { onNavigate(AuraSettingsRoute.APP_LOGO) }
                    )
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    SettingsNavRow(
                        icon = Icons.Outlined.Explore,
                        title = "Chroma & Sky Studio",
                        subtitle = "Atmospheric dusk sky artwork, frosted contrast & OLED ambience",
                        accent = accent,
                        onClick = { onNavigate(AuraSettingsRoute.CHROMA_SKY) }
                    )
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    SettingsNavRow(
                        icon = Icons.Outlined.Tune,
                        title = "Dock & Interface Forge",
                        subtitle = "Enable Extensions, IPTV & Music tabs in nav dock, corner curves & motion",
                        accent = accent,
                        onClick = { onNavigate(AuraSettingsRoute.DOCK_FORGE) }
                    )
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    SettingsNavRow(
                        icon = Icons.Outlined.ViewCarousel,
                        title = "Poster Frame Tuner",
                        subtitle = "Live Provider preview, card presets, scale, aspect ratios & ratings",
                        accent = accent,
                        onClick = { onNavigate(AuraSettingsRoute.POSTER_FRAME_TUNER) }
                    )
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    SettingsNavRow(
                        icon = Icons.Outlined.DashboardCustomize,
                        title = "Detail Stage Designer",
                        subtitle = "Live Details screen editor, section order, tabs & backdrop blur",
                        accent = accent,
                        onClick = { onNavigate(AuraSettingsRoute.DETAIL_STAGE_DESIGNER) }
                    )
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    AppUiStyleFolderEntryRow(
                        accent = accent,
                        onOpenAppUiStyle = { onNavigate(AuraSettingsRoute.APP_UI_STYLE) }
                    )
                }
            }
        }

        item {
            SettingsSectionLabel("MEDIA")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Column {
                    SettingsNavRow(
                        icon = Icons.Outlined.Subtitles,
                        title = "Subtitles",
                        subtitle = "Text size, colours, background and default toggle",
                        accent = accent,
                        onClick = { onNavigate(AuraSettingsRoute.SUBTITLES) }
                    )
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    SettingsNavRow(
                        icon = Icons.Outlined.SmartDisplay,
                        title = "Player Look",
                        subtitle = "Seekbar style, skip duration, orientation & Player Studio",
                        accent = accent,
                        onClick = { onNavigate(AuraSettingsRoute.PLAYER_LOOK) }
                    )
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    SettingsNavRow(
                        icon = Icons.Outlined.Language,
                        title = "Language",
                        subtitle = "App locale & title language (${settings.titleLanguage.displayName})",
                        accent = accent,
                        onClick = { onNavigate(AuraSettingsRoute.LANGUAGE) }
                    )
                }
            }
        }

        item {
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onResetAll)
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.RestartAlt, null, tint = Color(0xFFF43F5E), modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Reset all appearance", color = Color(0xFFF43F5E), fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold)
                        Text("Return theme, effects, blur and navigation bar to defaults", color = KestrelTheme.colors.textSecondary, fontSize = 12.5.sp)
                    }
                }
            }
        }
    }

    AnisuFrostedTopBar(title = "Appearance", onBack = onBack, blurSettings = settings.frostedBlur)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ThemeSettingsContent(
    settings: AnisuUiRedesignSettings,
    appAppearance: com.kestrel.domain.model.AppAppearanceSettings,
    accent: Color,
    onAccent: Color,
    onBack: () -> Unit,
    onUpdate: ((AnisuUiRedesignSettings) -> AnisuUiRedesignSettings) -> Unit,
    onSelectAppThemeMode: (AppThemeMode) -> Unit,
    onSelectAppFont: (TvAppFont) -> Unit,
    onToggleAmoledBlack: (Boolean) -> Unit,
    onSetUiScale: (Float) -> Unit,
    onSelectExtensionRepoDesign: (ExtensionRepoDesignStyle) -> Unit
) {
    val presetEmojis = listOf("❄️", "🌸", "✨", "🔥", "💫", "🦋", "🍁", "⭐", "💜", "🌙", "🫧", "💎")
    var customEmojiText by remember(settings.customEffectEmoji) { mutableStateOf(settings.customEffectEmoji) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 76.dp, start = 16.dp, end = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            SettingsSectionLabel("ACCENT PALETTE")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Solid", color = KestrelTheme.colors.textSecondary, fontSize = 12.5.sp)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        AnisuColorSwatch.entries.filter { !it.isMultiColour }.forEach { swatch ->
                            SwatchCircle(
                                swatch = swatch,
                                selected = settings.colorSwatch == swatch,
                                onClick = { onUpdate { it.copy(colorSwatch = swatch) } }
                            )
                        }
                    }

                    Text("Multi-colour", color = KestrelTheme.colors.textSecondary, fontSize = 12.5.sp)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        AnisuColorSwatch.entries.filter { it.isMultiColour }.forEach { swatch ->
                            SwatchCircle(
                                swatch = swatch,
                                selected = settings.colorSwatch == swatch,
                                onClick = { onUpdate { it.copy(colorSwatch = swatch) } }
                            )
                        }
                    }
                }
            }
        }

        item {
            SettingsSectionLabel("SCREEN EFFECTS (ICE & CUSTOM EMOJI)")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    SettingsToggleRow(
                        title = "AMOLED black",
                        subtitle = "Pure black background instead of dark slate",
                        checked = settings.amoledBlack || appAppearance.amoledBlack,
                        accent = accent,
                        onCheckedChange = { v ->
                            onUpdate { it.copy(amoledBlack = v) }
                            onToggleAmoledBlack(v)
                        },
                        innerPadding = false
                    )
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    Text("Floating screen effect", color = KestrelTheme.colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        BackgroundAnimationStyle.entries.forEach { style ->
                            val selected = settings.backgroundAnimation == style
                            AuraChoicePill(
                                label = style.displayName,
                                selected = selected,
                                accent = accent,
                                onAccent = onAccent,
                                onClick = { onUpdate { it.copy(backgroundAnimation = style) } }
                            )
                        }
                    }

                    if (settings.backgroundAnimation == BackgroundAnimationStyle.EMOJI_EFFECT) {
                        HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                        Text(
                            text = "Choose floating emoji",
                            color = KestrelTheme.colors.textPrimary,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            presetEmojis.forEach { emoji ->
                                val selected = settings.customEffectEmoji == emoji
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) accent.copy(alpha = 0.25f) else KestrelTheme.colors.surfaceLow)
                                        .border(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) accent else KestrelTheme.colors.borderSubtle,
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable {
                                            customEmojiText = emoji
                                            onUpdate { it.copy(customEffectEmoji = emoji) }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(emoji, fontSize = 20.sp)
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = customEmojiText,
                                onValueChange = { raw ->
                                    val trimmed = raw.take(4)
                                    customEmojiText = trimmed
                                    if (trimmed.isNotBlank()) {
                                        onUpdate { it.copy(customEffectEmoji = trimmed.trim()) }
                                    }
                                },
                                label = { Text("Custom emoji", color = KestrelTheme.colors.textSecondary) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = KestrelTheme.colors.textPrimary,
                                    unfocusedTextColor = KestrelTheme.colors.textPrimary,
                                    focusedBorderColor = accent,
                                    unfocusedBorderColor = KestrelTheme.colors.borderStrong
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(accent)
                                    .clickable {
                                        val clean = customEmojiText.trim().ifBlank { "❄️" }
                                        onUpdate { it.copy(customEffectEmoji = clean) }
                                    }
                                    .padding(horizontal = 16.dp, vertical = 15.dp)
                            ) {
                                Text("Apply", color = onAccent, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            }
                        }
                    }
                }
            }
        }

        item {
            SettingsSectionLabel("DYNAMIC POSTER BACKGROUND")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                SettingsToggleRow(
                    title = "Dynamic Poster Background",
                    subtitle = "Automatically match Home background to active Hero poster & Details background to opened poster",
                    checked = settings.dynamicPosterBackground,
                    accent = accent,
                    onCheckedChange = { enabled ->
                        onUpdate { it.copy(dynamicPosterBackground = enabled) }
                    }
                )
            }
        }

        item {
            SettingsSectionLabel("THEME & BACKGROUND CUSTOMIZATION")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Base theme mode", color = KestrelTheme.colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppThemeMode.entries.forEach { mode ->
                            AuraChoicePill(
                                label = mode.displayName,
                                selected = appAppearance.themeMode == mode,
                                accent = accent,
                                onAccent = onAccent,
                                onClick = { onSelectAppThemeMode(mode) }
                            )
                        }
                    }
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    val uiScale = appAppearance.appUiScale.coerceIn(0.85f, 1.20f)
                    LabeledSliderRow(
                        title = "Application UI Scale",
                        subtitle = "Resize global text, cards, spacing & navigation scale cleanly",
                        valueLabel = "${(uiScale * 100f).roundToInt()}%",
                        value = uiScale,
                        valueRange = 0.85f..1.20f,
                        accent = accent,
                        onValueChange = { raw ->
                            val stepped = ((raw * 20f).roundToInt() / 20f).coerceIn(0.85f, 1.20f)
                            onSetUiScale(stepped)
                        }
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Compact 90%" to 0.90f, "Default 100%" to 1.00f, "Large 110%" to 1.10f, "XL 120%" to 1.20f).forEach { (label, s) ->
                            AuraChoicePill(
                                label = label,
                                selected = abs(uiScale - s) < 0.03f,
                                accent = accent,
                                onAccent = onAccent,
                                onClick = { onSetUiScale(s) }
                            )
                        }
                    }
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    Text("Extension Repository Page Design", color = KestrelTheme.colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ExtensionRepoDesignStyle.entries.forEach { repoStyle ->
                            AuraChoicePill(
                                label = repoStyle.displayName,
                                selected = appAppearance.extensionRepoDesign == repoStyle,
                                accent = accent,
                                onAccent = onAccent,
                                onClick = { onSelectExtensionRepoDesign(repoStyle) }
                            )
                        }
                    }
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    Text("App typeface", color = KestrelTheme.colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        TvAppFont.entries.forEach { font ->
                            AuraChoicePill(
                                label = font.displayName,
                                selected = appAppearance.tvAppFont == font,
                                accent = accent,
                                onAccent = onAccent,
                                onClick = { onSelectAppFont(font) }
                            )
                        }
                    }
                }
            }
        }
    }

    AnisuFrostedTopBar(title = "Theme & Effects", onBack = onBack, blurSettings = settings.frostedBlur)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NavBarSettingsContent(
    settings: AnisuUiRedesignSettings,
    customize: com.kestrel.domain.model.AppCustomizeSettings,
    accent: Color,
    onAccent: Color,
    onBack: () -> Unit,
    onUpdate: ((AnisuUiRedesignSettings) -> AnisuUiRedesignSettings) -> Unit,
    onSelectNavBarStyle: (NavBarStyleMode) -> Unit,
    onToggleNavBarGlow: (Boolean) -> Unit,
    onSetBottomMarginDp: (Int) -> Unit,
    onSetNavBarScale: (Float) -> Unit
) {
    val nav = settings.navBar
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 76.dp, start = 16.dp, end = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            SettingsSectionLabel("AURA GLASS BAR SHAPE")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        NavBarShapePreset.entries.forEach { preset ->
                            AuraChoicePill(
                                label = preset.displayName,
                                selected = nav.preset == preset,
                                accent = accent,
                                onAccent = onAccent,
                                onClick = {
                                    onUpdate {
                                        it.copy(
                                            navBar = it.navBar.copy(
                                                preset = preset,
                                                roundnessPercent = preset.roundnessPercent
                                            )
                                        )
                                    }
                                }
                            )
                        }
                    }

                    LabeledSliderRow(
                        title = "Roundness",
                        subtitle = null,
                        valueLabel = "${nav.roundnessPercent}%",
                        value = nav.roundnessPercent.toFloat(),
                        valueRange = 0f..100f,
                        accent = accent,
                        onValueChange = { v -> onUpdate { it.copy(navBar = it.navBar.copy(roundnessPercent = v.roundToInt())) } }
                    )

                    LabeledSliderRow(
                        title = "Glass Opacity",
                        subtitle = null,
                        valueLabel = "${nav.opacityPercent}%",
                        value = nav.opacityPercent.toFloat(),
                        valueRange = 20f..95f,
                        accent = accent,
                        onValueChange = { v -> onUpdate { it.copy(navBar = it.navBar.copy(opacityPercent = v.roundToInt())) } }
                    )

                    val activeScale = customize.navBarScale.coerceIn(0.75f, 1.35f)
                    LabeledSliderRow(
                        title = "Navigation Bar Size",
                        subtitle = "Increase or decrease the height and icon size of the bottom nav bar",
                        valueLabel = "${(activeScale * 100f).roundToInt()}%",
                        value = activeScale,
                        valueRange = 0.75f..1.35f,
                        accent = accent,
                        onValueChange = { v ->
                            val clamped = ((v * 20f).roundToInt() / 20f).coerceIn(0.75f, 1.35f)
                            onUpdate { it.copy(navBar = it.navBar.copy(barScale = clamped)) }
                            onSetNavBarScale(clamped)
                        }
                    )

                    val activeMargin = customize.navBottomMarginDp.coerceIn(0, 32)
                    LabeledSliderRow(
                        title = "Bottom Edge Distance",
                        subtitle = "Move the floating nav bar closer to the bottom edge (0 dp = flush bottom)",
                        valueLabel = "$activeMargin dp",
                        value = activeMargin.toFloat(),
                        valueRange = 0f..32f,
                        accent = accent,
                        onValueChange = { v ->
                            val dp = v.roundToInt().coerceIn(0, 32)
                            onUpdate { it.copy(navBar = it.navBar.copy(bottomMarginDp = dp)) }
                            onSetBottomMarginDp(dp)
                        }
                    )

                    SettingsToggleRow(
                        title = "Hikari bottom indicator line",
                        subtitle = "Integrate Hikari's crisp white indicator bar into the navigation dock",
                        checked = nav.hikariIndicatorStyle || customize.navBarStyle == NavBarStyleMode.HIKARI,
                        accent = accent,
                        onCheckedChange = { v ->
                            onUpdate { it.copy(navBar = it.navBar.copy(hikariIndicatorStyle = v)) }
                            onSelectNavBarStyle(if (v) NavBarStyleMode.HIKARI else NavBarStyleMode.ADAPTIVE)
                        },
                        innerPadding = false
                    )

                    SettingsToggleRow(
                        title = "Big Box sliding effect",
                        subtitle = "Bold rounded-rectangle glass box that slides elastically across tabs (off = minimal pill)",
                        checked = nav.bigBoxSlidingIndicator,
                        accent = accent,
                        onCheckedChange = { v ->
                            onUpdate { it.copy(navBar = it.navBar.copy(bigBoxSlidingIndicator = v)) }
                        },
                        innerPadding = false
                    )

                    SettingsToggleRow(
                        title = "Frosted blur sheen",
                        subtitle = "Translucent glass reflection behind the floating bar",
                        checked = nav.blurEnabled,
                        accent = accent,
                        onCheckedChange = { v -> onUpdate { it.copy(navBar = it.navBar.copy(blurEnabled = v)) } },
                        innerPadding = false
                    )
                    SettingsToggleRow(
                        title = "Hide on scroll down",
                        subtitle = "Slide the floating nav bar away while scrolling feeds",
                        checked = nav.hideOnScrollDown,
                        accent = accent,
                        onCheckedChange = { v -> onUpdate { it.copy(navBar = it.navBar.copy(hideOnScrollDown = v)) } },
                        innerPadding = false
                    )
                    SettingsToggleRow(
                        title = "Luminous glass edge glow",
                        subtitle = "Subtle accent highlight along the glass navigation pill",
                        checked = customize.navBarGlassGlow,
                        accent = accent,
                        onCheckedChange = onToggleNavBarGlow,
                        innerPadding = false
                    )
                }
            }
        }

        item {
            SettingsSectionLabel("NAVIGATION BAR STYLE")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                FlowRow(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NavBarStyleMode.entries.forEach { mode ->
                        AuraChoicePill(
                            label = mode.displayName,
                            selected = customize.navBarStyle == mode,
                            accent = accent,
                            onAccent = onAccent,
                            onClick = { onSelectNavBarStyle(mode) }
                        )
                    }
                }
            }
        }
    }

    AnisuFrostedTopBar(title = "Navigation bar", onBack = onBack, blurSettings = settings.frostedBlur)
}

@Composable
private fun FrostedBlurSettingsContent(
    settings: AnisuUiRedesignSettings,
    accent: Color,
    onBack: () -> Unit,
    onUpdate: ((AnisuUiRedesignSettings) -> AnisuUiRedesignSettings) -> Unit
) {
    val blur = settings.frostedBlur
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 76.dp, start = 16.dp, end = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SettingsSectionLabel("FROSTED GLASS PARAMETERS")
            AnisuFrostedCard(blurSettings = blur, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    LabeledSliderRow(
                        title = "Backdrop blur radius",
                        subtitle = "Blur strength on frosted glass panels",
                        valueLabel = "${blur.backdropBlurRadiusDp} dp",
                        value = blur.backdropBlurRadiusDp.toFloat(),
                        valueRange = 8f..64f,
                        accent = accent,
                        onValueChange = { v -> onUpdate { it.copy(frostedBlur = it.frostedBlur.copy(backdropBlurRadiusDp = v.roundToInt())) } }
                    )
                    LabeledSliderRow(
                        title = "Card frosted opacity",
                        subtitle = "Opacity of settings and content cards",
                        valueLabel = "${blur.cardFrostedOpacityPercent}%",
                        value = blur.cardFrostedOpacityPercent.toFloat(),
                        valueRange = 40f..100f,
                        accent = accent,
                        onValueChange = { v -> onUpdate { it.copy(frostedBlur = it.frostedBlur.copy(cardFrostedOpacityPercent = v.roundToInt())) } }
                    )
                    LabeledSliderRow(
                        title = "Top bar & sheet opacity",
                        subtitle = "Opacity of frosted headers and overlays",
                        valueLabel = "${blur.menuSheetOpacityPercent}%",
                        value = blur.menuSheetOpacityPercent.toFloat(),
                        valueRange = 40f..100f,
                        accent = accent,
                        onValueChange = { v -> onUpdate { it.copy(frostedBlur = it.frostedBlur.copy(menuSheetOpacityPercent = v.roundToInt())) } }
                    )
                    LabeledSliderRow(
                        title = "Top specular sheen",
                        subtitle = "Subtle light reflection across top edges",
                        valueLabel = "${blur.topSpecularSheenPercent}%",
                        value = blur.topSpecularSheenPercent.toFloat(),
                        valueRange = 0f..30f,
                        accent = accent,
                        onValueChange = { v -> onUpdate { it.copy(frostedBlur = it.frostedBlur.copy(topSpecularSheenPercent = v.roundToInt())) } }
                    )
                    LabeledSliderRow(
                        title = "Border rim opacity",
                        subtitle = "Crispness of frosted glass outlines",
                        valueLabel = "${blur.borderRimOpacityPercent}%",
                        value = blur.borderRimOpacityPercent.toFloat(),
                        valueRange = 4f..40f,
                        accent = accent,
                        onValueChange = { v -> onUpdate { it.copy(frostedBlur = it.frostedBlur.copy(borderRimOpacityPercent = v.roundToInt())) } }
                    )
                }
            }
        }
    }

    AnisuFrostedTopBar(title = "Frosted blur", onBack = onBack, blurSettings = settings.frostedBlur)
}
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LayoutSettingsContent(
    settings: AnisuUiRedesignSettings,
    customize: com.kestrel.domain.model.AppCustomizeSettings,
    currentUiLayoutMode: UiLayoutMode,
    accent: Color,
    onAccent: Color,
    onBack: () -> Unit,
    onSelectUiLayoutMode: (UiLayoutMode) -> Unit,
    onUpdate: ((AnisuUiRedesignSettings) -> AnisuUiRedesignSettings) -> Unit,
    onSelectDetailStyle: (DetailPageStyle) -> Unit,
    onSelectDeviceMode: (AppDeviceMode) -> Unit,
    onSetHeroHeight: (Int) -> Unit,
    onToggleDynamicBg: (Boolean) -> Unit,
    onToggleVerticalEpisodes: (Boolean) -> Unit,
    onSelectPhoneHeaderStyle: (PhoneHeaderStyle) -> Unit,
    onToggleShowPosterTitles: (Boolean) -> Unit,
    onToggleHikariPosterGlow: (Boolean) -> Unit,
    onOpenUiEditorStudio: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 76.dp, start = 16.dp, end = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SettingsSectionLabel("INTERFACE STYLE")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        UiLayoutMode.entries.forEach { mode ->
                            AuraChoicePill(
                                label = if (mode == UiLayoutMode.ANISU_GLASS) "Aura Glass (Default)" else mode.displayName,
                                selected = currentUiLayoutMode == mode,
                                accent = accent,
                                onAccent = onAccent,
                                onClick = { onSelectUiLayoutMode(mode) }
                            )
                        }
                    }
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    Text("Device layout mode", color = KestrelTheme.colors.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppDeviceMode.entries.forEach { dm ->
                            AuraChoicePill(
                                label = dm.displayName,
                                selected = customize.appDeviceMode == dm,
                                accent = accent,
                                onAccent = onAccent,
                                onClick = { onSelectDeviceMode(dm) }
                            )
                        }
                    }
                }
            }
        }

        item {
            SettingsSectionLabel("DETAILS & HERO CUSTOMIZATION")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Column {
                    SettingsToggleRow(
                        title = "Light streaming details theme",
                        subtitle = "Optional white & yellow overview (off = Dark AMOLED with your Appearance accent)",
                        checked = settings.whiteYellowDetailsTheme,
                        accent = accent,
                        onCheckedChange = { v -> onUpdate { it.copy(whiteYellowDetailsTheme = v) } }
                    )
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    SettingsToggleRow(
                        title = "Dynamic Poster Background",
                        subtitle = "Match Home background to active Hero poster & Details background to opened poster color",
                        checked = settings.dynamicPosterBackground,
                        accent = accent,
                        onCheckedChange = { enabled ->
                            onUpdate { it.copy(dynamicPosterBackground = enabled) }
                            onToggleDynamicBg(enabled)
                        }
                    )
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    SettingsToggleRow(
                        title = "Vertical episode list",
                        subtitle = "Show episodes in a vertical list instead of horizontal carousel",
                        checked = customize.verticalEpisodeList,
                        accent = accent,
                        onCheckedChange = onToggleVerticalEpisodes
                    )
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        val posterLabel = when {
                            settings.posterSizeScale <= 0.85f -> "Compact (${(settings.posterSizeScale * 100f).roundToInt()}%)"
                            settings.posterSizeScale >= 1.22f -> "Large (${(settings.posterSizeScale * 100f).roundToInt()}%)"
                            else -> "${(settings.posterSizeScale * 100f).roundToInt()}%"
                        }
                        LabeledSliderRow(
                            title = "Poster Size",
                            subtitle = "Resize poster cards across Home rows and category grids",
                            valueLabel = posterLabel,
                            value = settings.posterSizeScale,
                            valueRange = 0.75f..1.40f,
                            accent = accent,
                            onValueChange = { v ->
                                onUpdate { it.copy(posterSizeScale = v.coerceIn(0.75f, 1.40f)) }
                            }
                        )
                        LabeledSliderRow(
                            title = "Header / Hero Size",
                            subtitle = "Increase or decrease the Home hero banner height",
                            valueLabel = "${(settings.heroHeaderScale * 100f).roundToInt()}%",
                            value = settings.heroHeaderScale,
                            valueRange = 0.75f..1.35f,
                            accent = accent,
                            onValueChange = { v ->
                                val clamped = v.coerceIn(0.75f, 1.35f)
                                onUpdate { it.copy(heroHeaderScale = clamped) }
                                onSetHeroHeight((565f * clamped).roundToInt().coerceIn(420, 680))
                            }
                        )
                        Text("Phone home header design", color = KestrelTheme.colors.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            PhoneHeaderStyle.entries.forEach { hStyle ->
                                AuraChoicePill(
                                    label = hStyle.displayName,
                                    selected = customize.phoneHeaderStyle == hStyle,
                                    accent = accent,
                                    onAccent = onAccent,
                                    onClick = {
                                        onSelectPhoneHeaderStyle(hStyle)
                                        onUpdate { it.copy(phoneHeaderStyle = hStyle) }
                                    }
                                )
                            }
                        }
                        Text("Detail layout style", color = KestrelTheme.colors.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DetailPageStyle.entries.forEach { style ->
                                AuraChoicePill(
                                    label = style.displayName,
                                    selected = customize.detailPageStyle == style,
                                    accent = accent,
                                    onAccent = onAccent,
                                    onClick = { onSelectDetailStyle(style) }
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    SettingsToggleRow(
                        title = "Show poster titles",
                        subtitle = "Display media titles on posters across Home, Search & Library",
                        checked = customize.showPosterTitles && settings.showPosterTitles,
                        accent = accent,
                        onCheckedChange = { enabled ->
                            onToggleShowPosterTitles(enabled)
                            onUpdate { it.copy(showPosterTitles = enabled) }
                        }
                    )
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    SettingsToggleRow(
                        title = "Hikari highlighted posters",
                        subtitle = "Soft monochrome luminance glow around posters preserving artwork",
                        checked = customize.hikariPosterGlow || settings.hikariPosterGlow,
                        accent = accent,
                        onCheckedChange = { enabled ->
                            onToggleHikariPosterGlow(enabled)
                            onUpdate { it.copy(hikariPosterGlow = enabled) }
                        }
                    )
                }
            }
        }

        item {
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                SettingsNavRow(
                    icon = Icons.Outlined.DashboardCustomize,
                    title = "App UI Editor Studio",
                    subtitle = "Live resizable header, custom typography & angled posters",
                    accent = accent,
                    onClick = onOpenUiEditorStudio
                )
            }
        }
    }

    AnisuFrostedTopBar(title = "Layout & UI Style", onBack = onBack, blurSettings = settings.frostedBlur)
}

/**
 * Custom App Logo screen (Extra #3):
 * Removes all old preset app icons and provides a Gallery photo picker that crops/saves
 * the custom app logo, pins a real custom-logo launcher icon via ShortcutManagerCompat,
 * and restarts the app cleanly.
 */
@Composable
private fun CustomAppLogoSettingsContent(
    settings: AnisuUiRedesignSettings,
    accent: Color,
    onAccent: Color,
    onBack: () -> Unit,
    onUpdate: ((AnisuUiRedesignSettings) -> AnisuUiRedesignSettings) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isApplying by remember { mutableStateOf(false) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        isApplying = true
        scope.launch {
            val savedResult = withContext(Dispatchers.IO) {
                saveAndCropCustomLogo(context, uri)
            }
            if (savedResult != null) {
                val (filePath, bitmap) = savedResult
                onUpdate { it.copy(customAppLogoPath = filePath) }
                pinCustomLauncherShortcut(context, bitmap)
                Toast.makeText(
                    context,
                    "Custom app logo applied! Restarting Kizaku…",
                    Toast.LENGTH_LONG
                ).show()
                Handler(Looper.getMainLooper()).postDelayed({
                    restartApplication(context)
                }, 900L)
            } else {
                isApplying = false
                Toast.makeText(context, "Could not load selected image", Toast.LENGTH_SHORT).show()
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 76.dp, start = 16.dp, end = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SettingsSectionLabel("CUSTOM LAUNCHER & APP LOGO")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(KestrelTheme.colors.surfaceHigh)
                            .border(1.5.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(24.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        val logoPath = settings.customAppLogoPath
                        if (!logoPath.isNullOrBlank() && File(logoPath).exists()) {
                            AsyncImage(
                                model = File(logoPath),
                                contentDescription = "Custom App Logo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Text(
                                text = "K",
                                color = accent,
                                fontSize = 42.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }

                    Text(
                        text = if (settings.customAppLogoPath != null) "Custom App Logo Active" else "Default Kizaku Logo",
                        color = KestrelTheme.colors.textPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Pick any photo from your gallery. Kizaku will update your app logo, add your custom icon to your launcher, and restart the app.",
                        color = KestrelTheme.colors.textSecondary,
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(accent)
                                .clickable(enabled = !isApplying) {
                                    galleryLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isApplying) {
                                CircularProgressIndicator(
                                    color = onAccent,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(22.dp)
                                )
                            } else {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, null, tint = onAccent, modifier = Modifier.size(20.dp))
                                    Text(
                                        text = "Add Custom App Logo",
                                        color = onAccent,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        if (!settings.customAppLogoPath.isNullOrBlank()) {
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color(0xFFF43F5E).copy(alpha = 0.16f))
                                    .border(1.dp, Color(0xFFF43F5E).copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                                    .clickable {
                                        runCatching { File(settings.customAppLogoPath).delete() }
                                        onUpdate { it.copy(customAppLogoPath = null) }
                                        Toast.makeText(context, "Restored default Kizaku logo", Toast.LENGTH_SHORT).show()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, "Remove custom logo", tint = Color(0xFFF43F5E))
                            }
                        }
                    }
                }
            }
        }
    }

    AnisuFrostedTopBar(title = "Custom App Logo", onBack = onBack, blurSettings = settings.frostedBlur)
}

private fun saveAndCropCustomLogo(context: Context, uri: Uri): Pair<String, Bitmap>? = runCatching {
    val input = context.contentResolver.openInputStream(uri) ?: return null
    val raw = input.use { BitmapFactory.decodeStream(it) } ?: return null
    val side = min(raw.width, raw.height)
    val xOff = (raw.width - side) / 2
    val yOff = (raw.height - side) / 2
    val square = Bitmap.createBitmap(raw, xOff, yOff, side, side)
    val scaled = Bitmap.createScaledBitmap(square, 256, 256, true)
    if (square !== raw) square.recycle()
    if (scaled !== raw) raw.recycle()
    val outFile = File(context.filesDir, "custom_app_logo.png")
    FileOutputStream(outFile).use { fos ->
        scaled.compress(Bitmap.CompressFormat.PNG, 100, fos)
    }
    outFile.absolutePath to scaled
}.getOrNull()

private fun pinCustomLauncherShortcut(context: Context, bitmap: Bitmap) {
    runCatching {
        if (!ShortcutManagerCompat.isRequestPinShortcutSupported(context)) return
        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)?.apply {
            action = Intent.ACTION_MAIN
            addCategory(Intent.CATEGORY_LAUNCHER)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        } ?: return
        val shortcut = ShortcutInfoCompat.Builder(context, "kizaku_custom_logo_${System.currentTimeMillis()}")
            .setShortLabel("Kizaku")
            .setLongLabel("Kizaku")
            .setIcon(IconCompat.createWithAdaptiveBitmap(bitmap))
            .setIntent(launchIntent)
            .build()
        ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
    }
}

private fun restartApplication(context: Context) {
    runCatching {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        context.startActivity(launchIntent)
        Runtime.getRuntime().exit(0)
    }
}

@Composable
private fun SubtitlesSettingsContent(
    settings: AnisuUiRedesignSettings,
    subtitlesOnByDefault: Boolean,
    accent: Color,
    onBack: () -> Unit,
    onUpdate: ((AnisuUiRedesignSettings) -> AnisuUiRedesignSettings) -> Unit,
    onToggleSubtitlesByDefault: (Boolean) -> Unit
) {
    val sub = settings.subtitles
    val textSwatches = listOf(
        0xFFFFFFFFL,
        0xFFFEF08AL,
        0xFFFDE047L,
        0xFF7DD3FCL,
        0xFF38BDF8L,
        0xFF4ADE80L,
        0xFFFB923CL,
        0xFFF97316L,
        0xFFF9A8D4L,
        0xFFC084FCL
    )
    val bgSwatches = listOf(
        0xFF000000L,
        0xFF0F172AL,
        0xFF1E293BL,
        0xFF312E81L,
        0xFF4C1D95L,
        0xFF14532DL,
        0xFFFFFFFFL
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 76.dp, start = 16.dp, end = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                SettingsToggleRow(
                    title = "Enable subtitles by default",
                    subtitle = "Automatically select matching subtitles when playback starts",
                    checked = subtitlesOnByDefault,
                    accent = accent,
                    onCheckedChange = onToggleSubtitlesByDefault
                )
            }
        }
        item {
            SettingsSectionLabel("SUBTITLE STYLING")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF0E1117))
                            .padding(vertical = 22.dp, horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(if (sub.roundedBackground) 10.dp else 0.dp))
                                .background(Color(sub.backgroundColorHex).copy(alpha = sub.backgroundOpacityPercent / 100f))
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "Preview subtitle line",
                                color = Color(sub.textColorHex),
                                fontSize = sub.textSizeSp.coerceIn(12, 28).sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Text("Text colour", color = KestrelTheme.colors.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        textSwatches.forEach { hex ->
                            ColorDot(hex = hex, selected = sub.textColorHex == hex) {
                                onUpdate { it.copy(subtitles = it.subtitles.copy(textColorHex = hex)) }
                            }
                        }
                    }

                    Text("Background colour", color = KestrelTheme.colors.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        bgSwatches.forEach { hex ->
                            ColorDot(hex = hex, selected = sub.backgroundColorHex == hex) {
                                onUpdate { it.copy(subtitles = it.subtitles.copy(backgroundColorHex = hex)) }
                            }
                        }
                    }

                    LabeledSliderRow(
                        title = "Text size",
                        subtitle = null,
                        valueLabel = "${sub.textSizeSp} sp",
                        value = sub.textSizeSp.toFloat(),
                        valueRange = 12f..28f,
                        accent = accent,
                        onValueChange = { v -> onUpdate { it.copy(subtitles = it.subtitles.copy(textSizeSp = v.roundToInt())) } }
                    )
                    LabeledSliderRow(
                        title = "Background opacity",
                        subtitle = null,
                        valueLabel = "${sub.backgroundOpacityPercent}%",
                        value = sub.backgroundOpacityPercent.toFloat(),
                        valueRange = 0f..100f,
                        accent = accent,
                        onValueChange = { v -> onUpdate { it.copy(subtitles = it.subtitles.copy(backgroundOpacityPercent = v.roundToInt())) } }
                    )
                    SettingsToggleRow(
                        title = "Rounded subtitle background",
                        subtitle = "Use soft pill corners behind subtitle captions",
                        checked = sub.roundedBackground,
                        accent = accent,
                        onCheckedChange = { v -> onUpdate { it.copy(subtitles = it.subtitles.copy(roundedBackground = v)) } },
                        innerPadding = false
                    )
                }
            }
        }
    }

    AnisuFrostedTopBar(title = "Subtitles", onBack = onBack, blurSettings = settings.frostedBlur)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlayerAppearanceContent(
    settings: AnisuUiRedesignSettings,
    accent: Color,
    onAccent: Color,
    onBack: () -> Unit,
    onUpdate: ((AnisuUiRedesignSettings) -> AnisuUiRedesignSettings) -> Unit,
    onOpenPlayerCustomizer: () -> Unit
) {
    val pa = settings.playerAppearance
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 76.dp, start = 16.dp, end = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SettingsSectionLabel("PLAYER CONTROLS APPEARANCE")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Seekbar style", color = KestrelTheme.colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        PlayerSeekBarStyle.entries.forEach { style ->
                            AuraChoicePill(
                                label = style.displayName,
                                selected = pa.seekBarStyle == style,
                                accent = accent,
                                onAccent = onAccent,
                                onClick = { onUpdate { it.copy(playerAppearance = it.playerAppearance.copy(seekBarStyle = style)) } }
                            )
                        }
                    }

                    LabeledSliderRow(
                        title = "Double-tap skip duration",
                        subtitle = null,
                        valueLabel = "${pa.skipDurationSeconds}s",
                        value = pa.skipDurationSeconds.toFloat(),
                        valueRange = 5f..30f,
                        accent = accent,
                        onValueChange = { v -> onUpdate { it.copy(playerAppearance = it.playerAppearance.copy(skipDurationSeconds = v.roundToInt())) } }
                    )

                    SettingsToggleRow(
                        title = "Hide next & previous buttons",
                        subtitle = "Keep the player HUD minimal",
                        checked = pa.hideNextAndPrevious,
                        accent = accent,
                        onCheckedChange = { v -> onUpdate { it.copy(playerAppearance = it.playerAppearance.copy(hideNextAndPrevious = v)) } },
                        innerPadding = false
                    )
                }
            }
        }
        item {
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                SettingsNavRow(
                    icon = Icons.Outlined.DashboardCustomize,
                    title = "Player UI Customizer & Icon Studio",
                    subtitle = "Drag buttons, customize icons, colors & layout",
                    accent = accent,
                    onClick = onOpenPlayerCustomizer
                )
            }
        }
    }

    AnisuFrostedTopBar(title = "Player Look", onBack = onBack, blurSettings = settings.frostedBlur)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LanguageSettingsContent(
    settings: AnisuUiRedesignSettings,
    appLanguage: TvAppLanguage,
    accent: Color,
    onAccent: Color,
    onBack: () -> Unit,
    onUpdate: ((AnisuUiRedesignSettings) -> AnisuUiRedesignSettings) -> Unit,
    onSelectAppLanguage: (TvAppLanguage) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 76.dp, start = 16.dp, end = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SettingsSectionLabel("TITLE LANGUAGE")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                FlowRow(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TitleLanguagePreference.entries.forEach { pref ->
                        AuraChoicePill(
                            label = pref.displayName,
                            selected = settings.titleLanguage == pref,
                            accent = accent,
                            onAccent = onAccent,
                            onClick = { onUpdate { it.copy(titleLanguage = pref) } }
                        )
                    }
                }
            }
        }
        item {
            SettingsSectionLabel("APP DISPLAY LANGUAGE")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                FlowRow(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TvAppLanguage.entries.forEach { lang ->
                        AuraChoicePill(
                            label = lang.displayName,
                            selected = appLanguage == lang,
                            accent = accent,
                            onAccent = onAccent,
                            onClick = { onSelectAppLanguage(lang) }
                        )
                    }
                }
            }
        }
    }

    AnisuFrostedTopBar(title = "Language", onBack = onBack, blurSettings = settings.frostedBlur)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomeLayoutSettingsContent(
    settings: AnisuUiRedesignSettings,
    customize: com.kestrel.domain.model.AppCustomizeSettings,
    accent: Color,
    onAccent: Color,
    onBack: () -> Unit,
    onUpdate: ((AnisuUiRedesignSettings) -> AnisuUiRedesignSettings) -> Unit,
    onToggleStreamingServices: (Boolean) -> Unit,
    onToggleProviderButton: (Boolean) -> Unit,
    onSelectPhoneHeaderStyle: (PhoneHeaderStyle) -> Unit,
    onToggleShowPosterTitles: (Boolean) -> Unit,
    onToggleHikariPosterGlow: (Boolean) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 76.dp, start = 16.dp, end = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SettingsSectionLabel("HOME CONTROLS & POSTERS")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Column {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Phone header style", color = KestrelTheme.colors.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            PhoneHeaderStyle.entries.forEach { hStyle ->
                                AuraChoicePill(
                                    label = hStyle.displayName,
                                    selected = customize.phoneHeaderStyle == hStyle,
                                    accent = accent,
                                    onAccent = onAccent,
                                    onClick = {
                                        onSelectPhoneHeaderStyle(hStyle)
                                        onUpdate { it.copy(phoneHeaderStyle = hStyle) }
                                    }
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    SettingsToggleRow(
                        title = "Show poster titles",
                        subtitle = "Display media titles on poster cards across supported rows",
                        checked = customize.showPosterTitles && settings.showPosterTitles,
                        accent = accent,
                        onCheckedChange = { enabled ->
                            onToggleShowPosterTitles(enabled)
                            onUpdate { it.copy(showPosterTitles = enabled) }
                        }
                    )
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    SettingsToggleRow(
                        title = "Hikari highlighted posters",
                        subtitle = "Soft monochrome luminance glow around posters without altering artwork",
                        checked = customize.hikariPosterGlow || settings.hikariPosterGlow,
                        accent = accent,
                        onCheckedChange = { enabled ->
                            onToggleHikariPosterGlow(enabled)
                            onUpdate { it.copy(hikariPosterGlow = enabled) }
                        }
                    )
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    SettingsToggleRow(
                        title = "Show provider switcher",
                        subtitle = "Quick provider selector next to the notification bell",
                        checked = customize.showProviderButton,
                        accent = accent,
                        onCheckedChange = onToggleProviderButton
                    )
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    SettingsToggleRow(
                        title = "Show streaming service filters",
                        subtitle = "Include Netflix, Apple TV+, Prime & Anime category rows",
                        checked = customize.showStreamingServices,
                        accent = accent,
                        onCheckedChange = onToggleStreamingServices
                    )
                }
            }
        }

        item {
            SettingsSectionLabel("CATALOG ROWS ORDER & VISIBILITY")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Column {
                    settings.homeRows.forEachIndexed { idx, row ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    if (idx > 0) {
                                        onUpdate {
                                            val list = it.homeRows.toMutableList()
                                            val item = list.removeAt(idx)
                                            list.add(idx - 1, item)
                                            it.copy(homeRows = list)
                                        }
                                    }
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Rounded.KeyboardArrowUp, "Move up", tint = KestrelTheme.colors.textPrimary.copy(alpha = if (idx > 0) 0.8f else 0.25f))
                            }
                            IconButton(
                                onClick = {
                                    if (idx < settings.homeRows.lastIndex) {
                                        onUpdate {
                                            val list = it.homeRows.toMutableList()
                                            val item = list.removeAt(idx)
                                            list.add(idx + 1, item)
                                            it.copy(homeRows = list)
                                        }
                                    }
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Rounded.KeyboardArrowDown, "Move down", tint = KestrelTheme.colors.textPrimary.copy(alpha = if (idx < settings.homeRows.lastIndex) 0.8f else 0.25f))
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = row.title,
                                color = KestrelTheme.colors.textPrimary,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                            AuraToggleSwitch(
                                checked = row.enabled,
                                accent = accent,
                                onCheckedChange = { checked ->
                                    onUpdate {
                                        it.copy(
                                            homeRows = it.homeRows.mapIndexed { i, r ->
                                                if (i == idx) r.copy(enabled = checked) else r
                                            }
                                        )
                                    }
                                }
                            )
                        }
                        if (idx < settings.homeRows.lastIndex) {
                            HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                        }
                    }
                }
            }
        }
    }

    AnisuFrostedTopBar(title = "Home layout", onBack = onBack, blurSettings = settings.frostedBlur)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlaybackSettingsContent(
    settings: AnisuUiRedesignSettings,
    settingsState: SettingsUiState,
    playerCustomization: com.kestrel.domain.model.PlayerCustomizationSettings,
    accent: Color,
    onAccent: Color,
    onBack: () -> Unit,
    onUpdate: ((AnisuUiRedesignSettings) -> AnisuUiRedesignSettings) -> Unit,
    settingsViewModel: SettingsViewModel,
    onOpenCinemaConsole: () -> Unit,
    onOpenReadingStudio: () -> Unit,
    onOpenPlayerCustomizer: () -> Unit,
    onOpenPlaybackHudStudio: () -> Unit,
    onOpenServerSearch: () -> Unit,
    onOpenWatchParty: () -> Unit
) {
    val pb = settings.playback
    val custom = settingsState.appCustomize
    val srv = settingsState.settings

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 76.dp, start = 16.dp, end = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SettingsSectionLabel("PLAYER STUDIO & ROOMS")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Column {
                    SettingsNavRow(
                        icon = Icons.Outlined.Tune,
                        title = "Cinema Console",
                        subtitle = "Gestures, captions, SuperScale FX & decoder",
                        accent = accent,
                        onClick = onOpenCinemaConsole
                    )
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    SettingsNavRow(
                        icon = Icons.AutoMirrored.Rounded.MenuBook,
                        title = "Reading Studio",
                        subtitle = "Manga & Novel flow, Touch Grid, prose & TTS",
                        accent = accent,
                        onClick = onOpenReadingStudio
                    )
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    SettingsNavRow(
                        icon = Icons.Outlined.DashboardCustomize,
                        title = "Icon Lab & Player UI",
                        subtitle = "Customize overlay buttons, vector icons & HUD scale",
                        accent = accent,
                        onClick = onOpenPlayerCustomizer
                    )
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    SettingsNavRow(
                        icon = Icons.Outlined.SmartDisplay,
                        title = "Playback HUD Studio",
                        subtitle = "HUD presets, JSON player skins, swipe gauges & smart skip",
                        accent = accent,
                        onClick = onOpenPlaybackHudStudio
                    )
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    SettingsNavRow(
                        icon = Icons.Outlined.Storage,
                        title = "Server Search & Timeouts",
                        subtitle = if (srv.searchAllInstalled) "Searching all active extensions" else "Origin provider priority",
                        accent = accent,
                        onClick = onOpenServerSearch
                    )
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    SettingsNavRow(
                        icon = Icons.Outlined.Group,
                        title = "Watch Party",
                        subtitle = "Watch together in real-time with synced playback & chat",
                        accent = accent,
                        onClick = onOpenWatchParty
                    )
                }
            }
        }

        item {
            SettingsSectionLabel("STARTING PLAYBACK")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Column {
                    SettingsToggleRow("Auto source", "Skip source list and start using quality priority", pb.autoSource, accent) { v ->
                        onUpdate { it.copy(playback = it.playback.copy(autoSource = v)) }
                    }
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    SettingsToggleRow("Faster start", "Resolve best sources in parallel and play fastest", pb.fasterStart, accent) { v ->
                        onUpdate { it.copy(playback = it.playback.copy(fasterStart = v)) }
                    }
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    SettingsToggleRow("Always show server list", "Show all resolved mirrors before playback", srv.alwaysShowServerList, accent) { v ->
                        settingsViewModel.setAlwaysShowServerList(v)
                    }
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    SettingsToggleRow("Ask where to play", "Prompt internal player vs external player", srv.askWhereToPlay, accent) { v ->
                        settingsViewModel.setAskWhereToPlay(v)
                    }
                }
            }
        }

        item {
            SettingsSectionLabel("QUALITY, SPEED & AUDIO")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Default quality", color = KestrelTheme.colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        DefaultPlaybackQuality.entries.forEach { q ->
                            AuraChoicePill(
                                label = q.displayName,
                                selected = playerCustomization.defaultPlaybackQuality == q,
                                accent = accent,
                                onAccent = onAccent,
                                onClick = {
                                    settingsViewModel.setDefaultPlaybackQuality(q)
                                    onUpdate { it.copy(playback = it.playback.copy(preferredQuality = q.displayName)) }
                                }
                            )
                        }
                    }

                    Text("Default playback speed", color = KestrelTheme.colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
                            AuraChoicePill(
                                label = "${spd}x",
                                selected = settingsState.defaultPlaybackSpeed == spd,
                                accent = accent,
                                onAccent = onAccent,
                                onClick = { settingsViewModel.setDefaultPlaybackSpeed(spd) }
                            )
                        }
                    }

                    Text("Player orientation", color = KestrelTheme.colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        PlayerOrientationMode.entries.forEach { orient ->
                            AuraChoicePill(
                                label = orient.displayName,
                                selected = settingsState.playerOrientationMode == orient,
                                accent = accent,
                                onAccent = onAccent,
                                onClick = { settingsViewModel.setPlayerOrientationMode(orient) }
                            )
                        }
                    }

                    Text("Preferred audio language", color = KestrelTheme.colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        PreferredAudioLanguage.entries.take(8).forEach { lang ->
                            AuraChoicePill(
                                label = lang.displayName,
                                selected = playerCustomization.defaultAudioLanguage == lang,
                                accent = accent,
                                onAccent = onAccent,
                                onClick = { settingsViewModel.setDefaultAudioLanguage(lang) }
                            )
                        }
                    }
                }
            }
        }

        item {
            SettingsSectionLabel("CONTROLS, AUTOMATION & DECODER")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Column {
                    SettingsToggleRow("Volume booster", "Allow boosting audio beyond 100%", playerCustomization.volumeBoosterEnabled, accent) { v ->
                        settingsViewModel.setVolumeBoosterEnabled(v)
                    }
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    SettingsToggleRow("Subtitles on by default", "Enable subtitle tracks automatically", playerCustomization.subtitlesOnByDefault, accent) { v ->
                        settingsViewModel.setSubtitlesOnByDefault(v)
                    }
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    SettingsToggleRow("Auto-play next episode", "Automatically start the next episode at credits", custom.tvAutoPlayNextEpisode, accent) { v ->
                        settingsViewModel.setTvAutoPlayNextEpisode(v)
                    }
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    SettingsToggleRow("Skip intro button", "Display quick skip button during intros", custom.tvSkipIntroButton, accent) { v ->
                        settingsViewModel.setTvSkipIntroButton(v)
                    }
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    SettingsToggleRow("Auto-skip intro", "Automatically jump past opening themes", custom.tvAutoSkipIntro, accent) { v ->
                        settingsViewModel.setTvAutoSkipIntro(v)
                    }
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    SettingsToggleRow("Swipe controls", "Left half brightness, right half volume", pb.swipeControls, accent) { v ->
                        onUpdate { it.copy(playback = it.playback.copy(swipeControls = v)) }
                    }
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    SettingsToggleRow("Swipe to seek", "Drag horizontally across video to scrub", pb.swipeToSeek, accent) { v ->
                        onUpdate { it.copy(playback = it.playback.copy(swipeToSeek = v)) }
                    }
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    SettingsToggleRow("Picture-in-Picture", "Continue watching in a floating window", pb.pictureInPictureEnabled, accent) { v ->
                        onUpdate { it.copy(playback = it.playback.copy(pictureInPictureEnabled = v)) }
                    }
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    SettingsToggleRow("Tunnelled playback", "Hardware-assisted low-latency audio/video sync", custom.tvTunnelledPlayback, accent) { v ->
                        settingsViewModel.setTvTunnelledPlayback(v)
                    }
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Decoder priority", color = KestrelTheme.colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            TvDecoderPriority.entries.forEach { dec ->
                                AuraChoicePill(
                                    label = dec.displayName,
                                    selected = custom.tvDecoderPriority == dec,
                                    accent = accent,
                                    onAccent = onAccent,
                                    onClick = { settingsViewModel.setTvDecoderPriority(dec) }
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            SettingsSectionLabel("DOWNLOADS & PRIVACY")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Column {
                    SettingsToggleRow("Wi-Fi only downloads", "Never consume mobile data for episode downloads", pb.downloadsWifiOnly, accent) { v ->
                        onUpdate { it.copy(playback = it.playback.copy(downloadsWifiOnly = v)) }
                    }
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    SettingsToggleRow("Incognito mode", "Do not record watch history or sync progress", pb.incognitoMode, accent) { v ->
                        onUpdate { it.copy(playback = it.playback.copy(incognitoMode = v)) }
                    }
                }
            }
        }
    }

    AnisuFrostedTopBar(title = "Playback & Player", onBack = onBack, blurSettings = settings.frostedBlur)
}
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ServerSearchSettingsContent(
    settings: AnisuUiRedesignSettings,
    settingsState: SettingsUiState,
    accent: Color,
    onAccent: Color,
    onBack: () -> Unit,
    settingsViewModel: SettingsViewModel
) {
    val srv = settingsState.settings
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 76.dp, start = 16.dp, end = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SettingsSectionLabel("MULTI-SERVER RESOLUTION")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Column {
                    SettingsToggleRow(
                        title = "Search all installed extensions",
                        subtitle = "Query all active providers in parallel when resolving streams",
                        checked = srv.searchAllInstalled,
                        accent = accent,
                        onCheckedChange = settingsViewModel::setSearchAllInstalled
                    )
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    SettingsToggleRow(
                        title = "Use same timeout for all providers",
                        subtitle = "Apply one global timeout limit across extensions",
                        checked = srv.sameSearchTimeForAll,
                        accent = accent,
                        onCheckedChange = settingsViewModel::setSameSearchTimeForAll
                    )
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        LabeledSliderRow(
                            title = "Global search timeout",
                            subtitle = "Wait limit per provider while resolving streams",
                            valueLabel = "${srv.globalSearchTimeoutSec}s",
                            value = srv.globalSearchTimeoutSec.toFloat(),
                            valueRange = 5f..45f,
                            accent = accent,
                            onValueChange = { v -> settingsViewModel.setGlobalSearchTimeoutSec(v.roundToInt()) }
                        )
                        Text("Start mode", color = KestrelTheme.colors.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            PlaybackStartMode.entries.forEach { mode ->
                                AuraChoicePill(
                                    label = mode.displayName,
                                    selected = srv.playbackStartMode == mode,
                                    accent = accent,
                                    onAccent = onAccent,
                                    onClick = { settingsViewModel.setPlaybackStartMode(mode) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    AnisuFrostedTopBar(title = "Server Search", onBack = onBack, blurSettings = settings.frostedBlur)
}

/**
 * Live GitHub Updates Dashboard (Extra #4):
 * - Displays Total Download count, Stars, Current vs Latest version & Check Update CTA
 * - Displays Structured Release Changelog (Added / Fixed / Changed) + per-release downloads
 * - Displays Full Recent GitHub Commit History from 1mjoker/Kestrel
 */
@Composable
private fun UpdatesSettingsContent(
    settings: AnisuUiRedesignSettings,
    appVersionName: String,
    overview: AppUpdatesOverview?,
    isLoadingOverview: Boolean,
    accent: Color,
    onAccent: Color,
    onBack: () -> Unit,
    onCheckNow: () -> Unit,
    onRefreshOverview: () -> Unit,
    onUpdate: ((AnisuUiRedesignSettings) -> AnisuUiRedesignSettings) -> Unit
) {
    val sys = settings.systemAndBackup
    val numFmt = remember { NumberFormat.getIntegerInstance(Locale.US) }

    LaunchedEffect(Unit) {
        if (overview == null && !isLoadingOverview) {
            onRefreshOverview()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 76.dp, start = 16.dp, end = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Live Release & Download Stats Card
        item {
            SettingsSectionLabel("RELEASE & DOWNLOAD STATS")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Kizaku $appVersionName", color = KestrelTheme.colors.textPrimary, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = overview?.latestVersion?.takeIf { it.isNotBlank() }?.let { "Latest on GitHub: $it" }
                                    ?: "1mjoker/Kestrel",
                                color = KestrelTheme.colors.textSecondary,
                                fontSize = 13.sp
                            )
                        }
                        IconButton(onClick = onRefreshOverview) {
                            Icon(Icons.Outlined.Refresh, "Refresh GitHub stats", tint = accent)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatBadgeBox(
                            icon = Icons.Outlined.Download,
                            value = if (overview != null) numFmt.format(overview.totalDownloads) else "—",
                            label = "Downloads",
                            accent = accent,
                            modifier = Modifier.weight(1f)
                        )
                        StatBadgeBox(
                            icon = Icons.Outlined.History,
                            value = if (overview != null) "${overview.commits.size}" else "—",
                            label = "Commits",
                            accent = accent,
                            modifier = Modifier.weight(1f)
                        )
                        StatBadgeBox(
                            icon = Icons.Outlined.Star,
                            value = if (overview != null) numFmt.format(overview.repoStars) else "—",
                            label = "Stars",
                            accent = accent,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(accent)
                            .clickable(onClick = onCheckNow),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Check for APK Update", color = onAccent, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 2. Update Preferences
        item {
            SettingsSectionLabel("UPDATE CHANNEL")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Column {
                    SettingsToggleRow("Automatic check", "Check GitHub releases automatically on launch", sys.automaticUpdateCheck, accent) { v ->
                        onUpdate { it.copy(systemAndBackup = it.systemAndBackup.copy(automaticUpdateCheck = v)) }
                    }
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    SettingsToggleRow("Nightly updates", "Include pre-release and beta builds", sys.nightlyUpdates, accent) { v ->
                        onUpdate { it.copy(systemAndBackup = it.systemAndBackup.copy(nightlyUpdates = v)) }
                    }
                    HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                    SettingsToggleRow("Update notifications", "Notify when a new Kizaku APK is published", sys.updateNotificationsEnabled, accent) { v ->
                        onUpdate { it.copy(systemAndBackup = it.systemAndBackup.copy(updateNotificationsEnabled = v)) }
                    }
                }
            }
        }

        // 3. Loading indicator
        if (isLoadingOverview && overview == null) {
            item {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = accent, strokeWidth = 2.5.dp)
                }
            }
        }

        // 4. Structured Changelog (Added / Fixed / Changed + per-release downloads)
        if (overview != null && overview.releases.isNotEmpty()) {
            item { SettingsSectionLabel("CHANGELOG (ADDED & FIXED)") }
            items(overview.releases.take(6), key = { it.tagName }) { rel ->
                AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rel.title, color = KestrelTheme.colors.textPrimary, fontSize = 15.5.sp, fontWeight = FontWeight.Bold)
                                Text("${rel.tagName} · ${rel.publishedAt}", color = KestrelTheme.colors.textSecondary, fontSize = 12.sp)
                            }
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(accent.copy(alpha = 0.16f))
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = "${numFmt.format(rel.downloadCount)} dl",
                                    color = accent,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        if (rel.addedNotes.isNotEmpty()) {
                            ChangelogGroup(label = "ADDED", badgeColor = Color(0xFF22C55E), lines = rel.addedNotes)
                        }
                        if (rel.fixedNotes.isNotEmpty()) {
                            ChangelogGroup(label = "FIXED", badgeColor = Color(0xFF38BDF8), lines = rel.fixedNotes)
                        }
                        if (rel.changedNotes.isNotEmpty()) {
                            ChangelogGroup(label = "CHANGED", badgeColor = Color(0xFFF59E0B), lines = rel.changedNotes)
                        }
                        if (rel.addedNotes.isEmpty() && rel.fixedNotes.isEmpty() && rel.changedNotes.isEmpty() && rel.rawBody.isNotBlank()) {
                            Text(
                                text = rel.rawBody.take(360),
                                color = KestrelTheme.colors.textPrimary.copy(alpha = 0.85f),
                                fontSize = 13.sp,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }
            }
        }

        // 5. Recent GitHub Commits
        if (overview != null && overview.commits.isNotEmpty()) {
            item { SettingsSectionLabel("RECENT COMMITS (1mjoker/Kestrel)") }
            item {
                AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                    Column {
                        overview.commits.forEachIndexed { idx, commit ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(accent.copy(alpha = 0.16f))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = commit.sha,
                                        color = accent,
                                        fontSize = 11.5.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = commit.message,
                                        color = KestrelTheme.colors.textPrimary,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "${commit.author} · ${commit.dateLabel}",
                                        color = KestrelTheme.colors.textSecondary,
                                        fontSize = 11.5.sp
                                    )
                                }
                            }
                            if (idx < overview.commits.lastIndex) {
                                HorizontalDivider(color = KestrelTheme.colors.borderSubtle)
                            }
                        }
                    }
                }
            }
        }
    }

    AnisuFrostedTopBar(title = "Updates & Commits", onBack = onBack, blurSettings = settings.frostedBlur)
}

@Composable
private fun StatBadgeBox(
    icon: ImageVector,
    value: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(KestrelTheme.colors.surfaceLow)
            .border(1.dp, KestrelTheme.colors.borderSubtle, RoundedCornerShape(14.dp))
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, null, tint = accent, modifier = Modifier.size(18.dp))
        Text(value, color = KestrelTheme.colors.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
        Text(label, color = KestrelTheme.colors.textSecondary, fontSize = 11.5.sp)
    }
}

@Composable
private fun ChangelogGroup(label: String, badgeColor: Color, lines: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(badgeColor.copy(alpha = 0.16f))
                .padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
            Text(label, color = badgeColor, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
        }
        lines.forEach { note ->
            Text(
                text = "• $note",
                color = KestrelTheme.colors.textPrimary.copy(alpha = 0.84f),
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
        }
    }
}

@Composable
private fun SystemDiagnosticsContent(
    settings: AnisuUiRedesignSettings,
    accent: Color,
    onBack: () -> Unit,
    onUpdate: ((AnisuUiRedesignSettings) -> AnisuUiRedesignSettings) -> Unit
) {
    val sys = settings.systemAndBackup
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 76.dp, start = 16.dp, end = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SettingsSectionLabel("DIAGNOSTICS")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                SettingsToggleRow(
                    title = "Keep local logs",
                    subtitle = "Save diagnostic logs on this device to help debug stream failures",
                    checked = sys.keepLocalLogs,
                    accent = accent,
                    onCheckedChange = { v -> onUpdate { it.copy(systemAndBackup = it.systemAndBackup.copy(keepLocalLogs = v)) } }
                )
            }
        }
    }

    AnisuFrostedTopBar(title = "System", onBack = onBack, blurSettings = settings.frostedBlur)
}

@Composable
private fun BackupSettingsContent(
    settings: AnisuUiRedesignSettings,
    accent: Color,
    onAccent: Color,
    onBack: () -> Unit,
    onCreateBackup: () -> Unit,
    onRestoreBackup: () -> Unit,
    onClearCache: () -> Unit,
    onUpdate: ((AnisuUiRedesignSettings) -> AnisuUiRedesignSettings) -> Unit
) {
    val sys = settings.systemAndBackup
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 76.dp, start = 16.dp, end = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SettingsSectionLabel("DATA & CACHE")
            AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SettingsToggleRow(
                        title = "Auto backup",
                        subtitle = "Last backup: ${sys.lastBackupLabel}",
                        checked = sys.autoBackupEnabled,
                        accent = accent,
                        onCheckedChange = { v -> onUpdate { it.copy(systemAndBackup = it.systemAndBackup.copy(autoBackupEnabled = v)) } },
                        innerPadding = false
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(accent)
                                .clickable(onClick = onCreateBackup),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Create backup", color = onAccent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(KestrelTheme.colors.surfaceLow)
                                .clickable(onClick = onRestoreBackup),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Restore", color = KestrelTheme.colors.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFFF43F5E).copy(alpha = 0.16f))
                            .clickable(onClick = onClearCache),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Clear image & details cache", color = Color(0xFFF43F5E), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    }
                }
            }
        }
    }

    AnisuFrostedTopBar(title = "Backup", onBack = onBack, blurSettings = settings.frostedBlur)
}

@Composable
private fun SimpleInfoPage(
    title: String,
    body: String,
    settings: AnisuUiRedesignSettings,
    onBack: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize().padding(top = 100.dp, start = 16.dp, end = 16.dp)) {
        AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
            Text(body, color = KestrelTheme.colors.textPrimary.copy(alpha = 0.85f), fontSize = 14.5.sp, lineHeight = 22.sp, modifier = Modifier.padding(18.dp))
        }
    }
    AnisuFrostedTopBar(title = title, onBack = onBack, blurSettings = settings.frostedBlur)
}

@Composable
private fun SettingsSectionLabel(text: String) {
    Text(
        text = text,
        color = KestrelTheme.colors.textSecondary,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.9.sp,
        modifier = Modifier.padding(start = 6.dp, bottom = 8.dp)
    )
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = KestrelTheme.colors.textPrimary, fontSize = 15.5.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = KestrelTheme.colors.textSecondary, fontSize = 12.5.sp, lineHeight = 16.sp)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = KestrelTheme.colors.textMuted)
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    accent: Color,
    innerPadding: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(if (innerPadding) 16.dp else 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = KestrelTheme.colors.textPrimary, fontSize = 15.5.sp, fontWeight = FontWeight.Medium)
            Text(subtitle, color = KestrelTheme.colors.textSecondary, fontSize = 12.5.sp, lineHeight = 16.sp)
        }
        Spacer(Modifier.width(12.dp))
        AuraToggleSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            accent = accent
        )
    }
}

@Composable
private fun AuraChoicePill(
    label: String,
    selected: Boolean,
    accent: Color,
    onAccent: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) accent else KestrelTheme.colors.surface.copy(alpha = if (KestrelTheme.colors.isLightTheme) 0.9f else 0.45f))
            .border(
                width = 1.dp,
                color = if (selected) accent else KestrelTheme.colors.borderSubtle,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp)
    ) {
        Text(
            text = label,
            color = if (selected) onAccent else KestrelTheme.colors.textPrimary.copy(alpha = 0.88f),
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
private fun ColorDot(hex: Long, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(Color(hex))
            .border(
                width = if (selected) 2.5.dp else 1.dp,
                color = if (selected) KestrelTheme.colors.textPrimary else KestrelTheme.colors.borderSubtle,
                shape = CircleShape
            )
            .clickable(onClick = onClick)
    )
}

@Composable
private fun LabeledSliderRow(
    title: String,
    subtitle: String?,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    accent: Color,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = KestrelTheme.colors.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
                if (subtitle != null) {
                    Text(subtitle, color = KestrelTheme.colors.textSecondary, fontSize = 12.sp)
                }
            }
            Text(valueLabel, color = KestrelTheme.colors.textPrimary.copy(alpha = 0.85f), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(thumbColor = if (KestrelTheme.colors.isLightTheme) accent else Color.White, activeTrackColor = accent)
        )
    }
}

@Composable
private fun SwatchCircle(
    swatch: AnisuColorSwatch,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(swatch.accentBrush())
            .border(
                width = if (selected) 2.5.dp else 1.dp,
                color = if (selected) KestrelTheme.colors.textPrimary else KestrelTheme.colors.borderSubtle,
                shape = CircleShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Icon(Icons.Rounded.Check, null, tint = swatch.onPrimaryColor(), modifier = Modifier.size(18.dp))
        }
    }
}

private val PlayerOrientationMode.displayName: String
    get() = when (this) {
        PlayerOrientationMode.LANDSCAPE -> "Landscape"
        PlayerOrientationMode.AUTO -> "Auto rotate"
    }

private val PlaybackStartMode.displayName: String
    get() = when (this) {
        PlaybackStartMode.FIRST_FOUND -> "First found"
        PlaybackStartMode.WAIT_FOR_MORE -> "Wait for more"
    }


@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AuraStremioAddonsPage(
    settings: AnisuUiRedesignSettings,
    state: SettingsUiState,
    accent: Color,
    onAccent: Color,
    onBack: () -> Unit,
    onInputChanged: (String) -> Unit,
    onInstallAddon: () -> Unit,
    onRefreshAddon: (String) -> Unit,
    onOpenSettings: (PluginMetadata) -> Unit,
    onToggleEnabled: (String, Boolean) -> Unit,
    onDeleteAddon: (String) -> Unit,
    onDismissBanner: () -> Unit
) {
    val addons = state.stremioAddons
    val activeCount = addons.count { it.isEnabled }
    val typeCount = addons.flatMap { it.tvTypes }.distinct().size
    val addonInput = state.actions.addonInput
    var selectedAddonForInfo by remember { mutableStateOf<PluginMetadata?>(null) }
    var pendingDeleteAddon by remember { mutableStateOf<PluginMetadata?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 76.dp, start = 16.dp, end = 16.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (!state.actions.bannerMessage.isNullOrBlank()) {
                item(key = "aura_addons_banner") {
                    AnisuFrostedCard(
                        blurSettings = settings.frostedBlur,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                if (state.actions.bannerIsError) Color(0xFFFB7185) else accent.copy(alpha = 0.5f),
                                RoundedCornerShape(22.dp)
                            )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = state.actions.bannerMessage,
                                color = if (state.actions.bannerIsError) Color(0xFFE11D48) else KestrelTheme.colors.textPrimary,
                                fontSize = 13.sp,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = onDismissBanner,
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Dismiss",
                                    tint = KestrelTheme.colors.textSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            item(key = "aura_addons_overview") {
                SettingsSectionLabel("OVERVIEW")
                AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AddonOverviewStatColumn(addons.size.toString(), "Addons", Modifier.weight(1f))
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(32.dp)
                                .background(KestrelTheme.colors.borderSubtle)
                        )
                        AddonOverviewStatColumn(activeCount.toString(), "Active", Modifier.weight(1f))
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(32.dp)
                                .background(KestrelTheme.colors.borderSubtle)
                        )
                        AddonOverviewStatColumn(typeCount.toString(), "Types", Modifier.weight(1f))
                    }
                }
            }

            item(key = "aura_add_addon") {
                SettingsSectionLabel("ADD STREMIO ADDON")
                AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = addonInput,
                            onValueChange = onInputChanged,
                            singleLine = true,
                            placeholder = {
                                Text(
                                    text = "https://.../manifest.json or stremio://",
                                    color = KestrelTheme.colors.textMuted,
                                    fontSize = 13.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = {
                                if (addonInput.isNotBlank() && !state.actions.isAddingAddon) onInstallAddon()
                            }),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = KestrelTheme.colors.textPrimary,
                                unfocusedTextColor = KestrelTheme.colors.textPrimary,
                                focusedBorderColor = accent,
                                unfocusedBorderColor = KestrelTheme.colors.borderSubtle,
                                focusedContainerColor = KestrelTheme.colors.surfaceLow,
                                unfocusedContainerColor = KestrelTheme.colors.surfaceLow,
                                cursorColor = accent
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        val canInstall = addonInput.isNotBlank() && !state.actions.isAddingAddon
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (canInstall) accent else KestrelTheme.colors.surfaceLow)
                                .clickable(enabled = canInstall, onClick = onInstallAddon),
                            contentAlignment = Alignment.Center
                        ) {
                            if (state.actions.isAddingAddon) {
                                CircularProgressIndicator(
                                    color = onAccent,
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text(
                                    text = "Install Addon",
                                    color = if (canInstall) onAccent else KestrelTheme.colors.textMuted,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            item(key = "aura_installed_addons_label") {
                SettingsSectionLabel("INSTALLED ADDONS")
            }

            if (addons.isEmpty()) {
                item(key = "aura_addons_empty") {
                    AnisuFrostedCard(blurSettings = settings.frostedBlur, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "No Stremio addons installed yet. Paste an addon manifest URL above or install one from Browse Repository.",
                            color = KestrelTheme.colors.textSecondary,
                            fontSize = 13.5.sp,
                            lineHeight = 19.sp,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            } else {
                items(addons, key = { it.id }) { addon ->
                    val isRefreshing = addon.repoId in state.actions.refreshingRepoIds
                    val isSettingsLoading = addon.id in state.actions.loadingSettingsPluginIds
                    AnisuFrostedCard(
                        blurSettings = settings.frostedBlur,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedAddonForInfo = addon }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                val addonIconUrl = remember(addon.iconUrl) {
                                    KestrelImageLoading.normalizeImageUrl(addon.iconUrl)
                                }
                                val addonIconFallback: @Composable () -> Unit = {
                                    Icon(
                                        imageVector = Icons.Outlined.Extension,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(accent.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (addonIconUrl != null) {
                                        SubcomposeAsyncImage(
                                            model = addonIconUrl,
                                            contentDescription = addon.displayName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                            loading = { addonIconFallback() },
                                            error = { addonIconFallback() },
                                            success = { SubcomposeAsyncImageContent() }
                                        )
                                    } else {
                                        addonIconFallback()
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = addon.displayName,
                                        color = KestrelTheme.colors.textPrimary,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Version ${formatStremioAddonVersion(addon.version)}",
                                        color = KestrelTheme.colors.textSecondary,
                                        fontSize = 12.5.sp
                                    )
                                }
                                AuraToggleSwitch(
                                    checked = addon.isEnabled,
                                    accent = accent,
                                    onCheckedChange = { enabled -> onToggleEnabled(addon.id, enabled) }
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { onRefreshAddon(addon.repoId) },
                                    enabled = !isRefreshing
                                ) {
                                    if (isRefreshing) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = accent
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Outlined.Refresh,
                                            contentDescription = "Refresh addon",
                                            tint = accent
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onOpenSettings(addon) },
                                    enabled = !isSettingsLoading
                                ) {
                                    if (isSettingsLoading) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = KestrelTheme.colors.textPrimary
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Outlined.Settings,
                                            contentDescription = "Addon settings",
                                            tint = KestrelTheme.colors.textPrimary
                                        )
                                    }
                                }
                                IconButton(onClick = { pendingDeleteAddon = addon }) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Remove addon",
                                        tint = Color(0xFFFB7185)
                                    )
                                }
                            }

                            HorizontalDivider(color = KestrelTheme.colors.borderSubtle)

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AddonMetaChip(if (addon.isEnabled) "Active" else "Disabled")
                                AddonMetaChip("v${formatStremioAddonVersion(addon.version)}")
                                if (addon.id in state.configurablePluginIds || addon.repoType == RepoType.STREMIO) {
                                    AddonMetaChip("Configurable")
                                }
                                addon.tvTypes.take(3).forEach { tag ->
                                    AddonMetaChip(tag)
                                }
                            }

                            if (addon.description.isNotBlank()) {
                                Text(
                                    text = addon.description,
                                    color = KestrelTheme.colors.textSecondary,
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        AnisuFrostedTopBar(
            title = "Stremio Addons",
            onBack = onBack,
            blurSettings = settings.frostedBlur
        )

        val liveInfoAddon = selectedAddonForInfo?.let { target ->
            addons.firstOrNull { it.id == target.id } ?: target
        }
        if (liveInfoAddon != null) {
            AuraPluginInfoOverlay(
                info = liveInfoAddon.toAuraPluginInfo(
                    repoName = state.repoNameById[liveInfoAddon.repoId] ?: "Stremio Catalog"
                ),
                isBusy = liveInfoAddon.repoId in state.actions.refreshingRepoIds,
                isInstalled = true,
                isConfigurable = liveInfoAddon.id in state.configurablePluginIds || liveInfoAddon.repoType == RepoType.STREMIO,
                onDismiss = { selectedAddonForInfo = null },
                onPrimaryAction = {
                    selectedAddonForInfo = null
                    pendingDeleteAddon = liveInfoAddon
                },
                onConfigure = {
                    selectedAddonForInfo = null
                    onOpenSettings(liveInfoAddon)
                },
                onTest = {
                    onRefreshAddon(liveInfoAddon.repoId)
                }
            )
        }

        pendingDeleteAddon?.let { target ->
            KestrelDeleteConfirmDialog(
                title = "Delete addon?",
                message = "Are you sure you want to delete ${target.displayName}?",
                onConfirm = {
                    pendingDeleteAddon = null
                    onDeleteAddon(target.repoId)
                },
                onDismiss = { pendingDeleteAddon = null }
            )
        }
    }
}

private fun formatStremioAddonVersion(raw: Int): String = when {
    raw >= 10000 -> "${raw / 10000}.${(raw / 100) % 100}.${raw % 100}"
    raw >= 100 -> "${raw / 100}.${raw % 100}.0"
    raw > 0 -> "0.0.$raw"
    else -> "0.x"
}

@Composable
private fun AddonOverviewStatColumn(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            color = KestrelTheme.colors.textPrimary,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            color = KestrelTheme.colors.textSecondary,
            fontSize = 12.sp
        )
    }
}

@Composable
private fun AddonMetaChip(label: String) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(KestrelTheme.colors.surfaceLow)
            .border(0.75.dp, KestrelTheme.colors.borderSubtle, CircleShape)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            color = KestrelTheme.colors.textPrimary,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
