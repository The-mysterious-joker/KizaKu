// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.manga

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import com.kestrel.core.preferences.CanvasFlowMode
import com.kestrel.core.preferences.ProseThemePalette
import com.kestrel.core.preferences.ProseTypeface
import com.kestrel.core.preferences.rememberReadingStudioConfig
import com.kestrel.domain.model.MangaReadingLayout
import com.kestrel.domain.model.NovelFontFamily
import com.kestrel.domain.model.NovelReaderTheme
import kotlin.math.roundToInt

/**
 * Non-intrusive Reading Studio runtime host around Kestrel's real [MangaReaderScreen].
 *
 * IMPORTANT: Places ZERO full-screen touch-intercepting overlays on top of [MangaReaderScreen],
 * ensuring Back, Chapters, Translate, Settings, and page scrolling respond 100% natively.
 */
@Composable
fun KestrelStudioMangaReaderScreen(
    onBack: () -> Unit,
    viewModel: MangaReaderViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findReaderActivity() }
    val studioConfig = rememberReadingStudioConfig()

    // Keep screen awake according to Reading Studio setting
    DisposableEffect(activity, studioConfig.comicKeepAwake) {
        val window = activity?.window
        if (studioConfig.comicKeepAwake) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Sync Reading Studio defaults into MangaReaderViewModel without overwriting mid-session clicks
    LaunchedEffect(
        studioConfig.canvasFlow,
        studioConfig.fillViewportWidth,
        studioConfig.sheetGapSpacing,
        studioConfig.comicHandsFreeCruise,
        studioConfig.comicCruiseSpeed
    ) {
        val targetLayout = when (studioConfig.canvasFlow) {
            CanvasFlowMode.ENDLESS_ROLL -> MangaReadingLayout.CONTINUOUS
            CanvasFlowMode.FLIP_SHEET -> MangaReadingLayout.PAGED
        }
        viewModel.updateReaderSettings { cur ->
            cur.copy(
                layout = targetLayout,
                fitToScreenWidth = studioConfig.fillViewportWidth,
                spacedPages = studioConfig.sheetGapSpacing,
                autoScroll = studioConfig.comicHandsFreeCruise,
                autoScrollSpeed = studioConfig.comicCruiseSpeed.coerceIn(0.4f, 3.0f)
            )
        }
    }

    // Render Kestrel's real MangaReaderScreen directly — zero blocking overlays!
    MangaReaderScreen(
        onBack = onBack,
        viewModel = viewModel
    )
}

/**
 * Non-intrusive Reading Studio runtime host around Kestrel's real [NovelReaderScreen].
 *
 * Restores Kestrel's full native Novel Reader player (virtualized LazyColumn, TOC, Typography sheet,
 * Theme swatches, Translate sheet, Progress rail) while syncing Reading Studio preferences cleanly.
 */
@Composable
fun KestrelStudioNovelReaderScreen(
    onBack: () -> Unit,
    viewModel: NovelReaderViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findReaderActivity() }
    val studioConfig = rememberReadingStudioConfig()

    // Keep screen awake according to Reading Studio setting
    DisposableEffect(activity, studioConfig.proseKeepAwake) {
        val window = activity?.window
        if (studioConfig.proseKeepAwake) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Sync Reading Studio Prose settings into NovelReaderViewModel
    LaunchedEffect(
        studioConfig.prosePalette,
        studioConfig.proseTypeface,
        studioConfig.proseTypeScalePt,
        studioConfig.proseLineLeading,
        studioConfig.proseBlockGapPx,
        studioConfig.proseKeepAwake
    ) {
        val mappedTheme = when (studioConfig.prosePalette) {
            ProseThemePalette.PAPER_DAY -> NovelReaderTheme.WARM_SEPIA
            ProseThemePalette.PARCHMENT_WARM -> NovelReaderTheme.ESPRESSO
            ProseThemePalette.OBSIDIAN_NIGHT -> NovelReaderTheme.CHARCOAL
            ProseThemePalette.FOLLOW_SYSTEM -> NovelReaderTheme.MIDNIGHT_PURPLE
        }
        val mappedFont = when (studioConfig.proseTypeface) {
            ProseTypeface.EDITORIAL_SERIF, ProseTypeface.INK_SCRIPT -> NovelFontFamily.SERIF
            ProseTypeface.STUDIO_MONO -> NovelFontFamily.MONO
            ProseTypeface.CLEAN_SANS, ProseTypeface.DEVICE_DEFAULT -> NovelFontFamily.SANS
        }
        viewModel.updateSettings { cur ->
            cur.copy(
                theme = mappedTheme,
                fontFamily = mappedFont,
                fontSizeSp = studioConfig.proseTypeScalePt.roundToInt().coerceIn(13, 30),
                lineHeightMultiplier = studioConfig.proseLineLeading.coerceIn(1.3f, 2.2f),
                paragraphSpacingDp = studioConfig.proseBlockGapPx.roundToInt().coerceIn(8, 36),
                keepScreenOn = studioConfig.proseKeepAwake
            )
        }
    }

    // Render Kestrel's REAL NovelReaderScreen directly — zero blocking overlays!
    NovelReaderScreen(
        onBack = onBack,
        viewModel = viewModel
    )
}

private fun Context.findReaderActivity(): Activity? {
    var ctx = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}
