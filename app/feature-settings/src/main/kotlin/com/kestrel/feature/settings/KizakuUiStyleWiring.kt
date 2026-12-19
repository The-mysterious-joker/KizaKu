// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.settings

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.kestrel.core.designsystem.KestrelTheme
import com.kestrel.core.preferences.KestrelAppUiStyleStore
import com.kestrel.core.preferences.KestrelDetailUiStyle
import com.kestrel.core.preferences.KestrelDownloadScreenStyle
import com.kestrel.core.preferences.KestrelLandscapePlayerStyle
import com.kestrel.core.preferences.KestrelPortraitPlayerStyle
import com.kestrel.domain.model.AnisuUiRedesignSettings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Call once in KestrelApplication.onCreate() or MainActivity.onCreate():
 *   KestrelAppUiStyleStore.initialize(context)
 */
fun initializeKizakuAppUiStyles(context: Context) {
    KestrelAppUiStyleStore.initialize(context)
}

/**
 * Drop this AppUiStyleFolderEntryRow inside AppearanceMenuContent in AnisuSettingsHubScreen.kt
 * right under "Detail Stage Designer", and add `APP_UI_STYLE` to `enum class AuraSettingsRoute`
 * mapping `AuraSettingsRoute.APP_UI_STYLE -> AppUiStyleSettingsPage(...)`:
 */
@Composable
fun AppUiStyleFolderEntryRow(
    accent: Color = KestrelTheme.colors.accent,
    onOpenAppUiStyle: () -> Unit
) {
    val active = KestrelAppUiStyleStore.current
    AppUiStyleNavRow(
        icon = Icons.Outlined.Style,
        title = "App UI Style",
        subtitle = "${active.detailUiStyle.displayName} · ${active.landscapePlayerStyle.displayName} · ${active.portraitPlayerStyle.displayName}",
        accent = accent,
        onClick = onOpenAppUiStyle
    )
}

@Composable
private fun AppUiStyleNavRow(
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

/**
 * Routing Reference (complete summary of the 3 connection points):
 *
 * 1) DetailsScreen.kt:
 *    val uiStyle by KestrelAppUiStyleStore.state.collectAsState()
 *    when (uiStyle.detailUiStyle) {
 *        KestrelDetailUiStyle.GLASS_CARD_STATS -> GlassStatsDetailsScreen(
 *            details = anisuDetails,
 *            extended = state.extended,
 *            isFavorite = isFavorite,
 *            savedBucket = selectedBucket,
 *            isNotified = state.isTitleNotified,
 *            verticalEpisodeList = uiStyle.verticalEpisodeList,
 *            comments = combinedComments,
 *            onBack = onBack,
 *            onPlayEpisode = { ep -> viewModel.resolveForPlay(ep ?: primaryEpisode) },
 *            onDownloadEpisode = { ep -> viewModel.openDownloadPicker(ep ?: primaryEpisode) },
 *            onToggleFavorite = viewModel::toggleFavorite,
 *            onSelectListBucket = { bucket -> selectedBucket = bucket; if (!isFavorite) viewModel.toggleFavorite() },
 *            onToggleNotify = { viewModel.toggleTitleEpisodeNotify { _, _ -> } },
 *            onShare = { /* share intent */ },
 *            onPostComment = { body -> viewModel.postComment("You", body) },
 *            onOpenRecommendation = onOpenMedia,
 *            onOpenCastPerson = viewModel::openCastFilmography
 *        )
 *        KestrelDetailUiStyle.CINEMA_3D_LOGO -> CinemaLogoDetailsScreen(
 *            details = anisuDetails,
 *            extended = state.extended,
 *            isFavorite = isFavorite,
 *            verticalEpisodeList = uiStyle.verticalEpisodeList,
 *            onBack = onBack,
 *            onPlayEpisode = { ep -> viewModel.resolveForPlay(ep ?: primaryEpisode) },
 *            onDownloadEpisode = { ep -> viewModel.openDownloadPicker(ep ?: primaryEpisode) },
 *            onToggleFavorite = viewModel::toggleFavorite,
 *            onMoreActions = { /* open actions menu */ },
 *            onOpenTrailer = { trailer -> openExternal(trailer.url) },
 *            onOpenRecommendation = onOpenMedia,
 *            onOpenCastPerson = viewModel::openCastFilmography
 *        )
 *        else -> AnisuStreamingDetailsScreen(...)
 *    }
 *
 * 2) Download Sheet in DetailsScreen.kt (when state.isDownloadSheetOpen && state.details != null):
 *    if (uiStyle.downloadScreenStyle == KestrelDownloadScreenStyle.SMART_TRANSFER) {
 *        SmartDownloadScreen(
 *            title = state.details!!.title,
 *            posterUrl = state.details!!.posterUrl,
 *            episode = state.downloadTargetEpisode,
 *            streams = state.downloadStreams,
 *            providers = state.downloadServerProgress,
 *            isResolving = state.isResolvingDownloads,
 *            completedCount = state.downloadCompletedCount,
 *            totalCount = state.downloadTotalCount,
 *            errorMessage = state.downloadError,
 *            onBack = viewModel::dismissDownloadPicker,
 *            onRefresh = viewModel::refreshDownloadSources,
 *            onOpenDownloadsManager = onOpenDownloadsManager,
 *            onStartDownload = { source, quality, language, _, _, _, _ ->
 *                viewModel.startHighSpeedDownload(source, quality, language, state.downloadTargetEpisode)
 *            }
 *        )
 *    } else {
 *        HighSpeedDownloadSheet(...)
 *    }
 *
 * 3) PlayerScreen.kt:
 *    val uiStyle by KestrelAppUiStyleStore.state.collectAsState()
 *    - In Landscape: render KestrelMultiStylePlayerHud(style = uiStyle.landscapePlayerStyle, sliderStyle = uiStyle.progressSliderStyle, ...)
 *    - In Portrait: when uiStyle.portraitPlayerStyle == KestrelPortraitPlayerStyle.STACKED_STREAM render KestrelStackedPortraitPlayerUi(...)
 *    - Separate drawer states: showAudioMenu / showSubtitleMenu / showEpisodesDrawer / showSourcesDrawer / showSettingsDrawer / showColorShaders
 *      -> DedicatedAudioMenuDrawer, DedicatedSubtitleMenuDrawer, DedicatedPosterEpisodesDrawer, DedicatedSourcesDrawer, DedicatedPlayerSettingsDrawer, ColorAndShadersPanel
 */
