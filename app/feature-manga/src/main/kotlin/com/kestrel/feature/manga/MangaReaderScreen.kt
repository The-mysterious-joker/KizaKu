// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.manga

import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import coil3.request.SuccessResult
import com.kestrel.core.designsystem.EmptyStateView
import com.kestrel.core.designsystem.KestrelColorTokens
import com.kestrel.core.designsystem.buildKestrelMangaPageImageRequest
import com.kestrel.core.designsystem.rememberKestrelMangaPageImageRequest
import com.kestrel.domain.model.MangaPage
import com.kestrel.domain.model.MangaReaderBackground
import com.kestrel.domain.model.MangaReadingLayout
import com.kestrel.feature.manga.translate.LocalGgufRuntime
import com.kestrel.feature.manga.translate.MangaOverlayLayoutEngine
import com.kestrel.feature.manga.translate.MangaTranslatePrefs
import com.kestrel.feature.manga.translate.MangaTranslateRuntime
import com.kestrel.feature.manga.translate.MangaTranslateSettings
import com.kestrel.feature.manga.translate.MangaTranslateSheet
import com.kestrel.feature.manga.translate.PreparedBubbleDraw
import com.kestrel.feature.manga.translate.TranslateHttp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.abs

@OptIn(FlowPreview::class)
@Composable
fun MangaReaderScreen(
    onBack: () -> Unit,
    viewModel: MangaReaderViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val settings = state.readerSettings
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var controlsVisible by remember { mutableStateOf(true) }
    var showChaptersSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showTranslateSheet by remember { mutableStateOf(false) }
    var translateNonce by remember { mutableIntStateOf(0) }

    val seriesTranslateKey = remember(state.mangaTitle, state.currentChapter?.id) {
        state.mangaTitle.ifBlank { state.currentChapter?.id ?: "global_manga" }
    }
    var translateSettings by remember(seriesTranslateKey) {
        mutableStateOf(
            MangaTranslatePrefs.loadForSeries(context, seriesTranslateKey)
        )
    }

    LaunchedEffect(translateSettings) {
        MangaTranslateRuntime.settings = translateSettings
    }

    // Configure translate cache dir lazily off the main thread ONLY when needed
    LaunchedEffect(translateSettings.enabled) {
        if (translateSettings.enabled) {
            withContext(Dispatchers.IO) {
                MangaTranslatePrefs.configure(context)
                MangaTranslateRuntime.configure(context)
                LocalGgufRuntime.configure(context)
            }
        }
    }

    var zoomScale by remember { mutableFloatStateOf(1f) }
    var autoScrolling by remember { mutableStateOf(settings.autoScroll) }
    val listState = rememberLazyListState()
    val pagerState = rememberPagerState(pageCount = { maxOf(1, state.pages.size) })
    val nativeFling = ScrollableDefaults.flingBehavior()
    val isUserDraggingList by listState.interactionSource.collectIsDraggedAsState()
    val isUserDraggingPager by pagerState.interactionSource.collectIsDraggedAsState()

    // Track whether the user is actively scrolling/flinging so layout & OCR never stall scroll frames
    val isScrollingState = remember(settings.layout, listState, pagerState) {
        derivedStateOf {
            if (settings.layout == MangaReadingLayout.CONTINUOUS) {
                listState.isScrollInProgress
            } else {
                pagerState.isScrollInProgress
            }
        }
    }

    LaunchedEffect(settings.autoScroll) {
        autoScrolling = settings.autoScroll
    }

    // Guarded chapter reset: ONLY resets scroll when switching to a genuinely NEW non-blank chapter
    var lastResetChapterId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(state.currentChapter?.id) {
        val cid = state.currentChapter?.id?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        if (lastResetChapterId != null && lastResetChapterId != cid) {
            listState.scrollToItem(0)
            if (pagerState.currentPage != 0) {
                pagerState.scrollToPage(0)
            }
        }
        lastResetChapterId = cid
    }

    val themeColors = rememberMangaThemeColors()
    val density = LocalDensity.current
    val screenWidthPx = with(density) {
        LocalConfiguration.current.screenWidthDp.dp.roundToPx().coerceIn(720, 1280)
    }

    // Non-snapshot caches prevent measuring one page's aspect ratio from recomposing sibling pages
    val aspectRatioCache = remember(state.currentChapter?.id) {
        ConcurrentHashMap<String, Float>()
    }
    val chapterSeedRatio = remember(state.currentChapter?.id) {
        AtomicReference(0.70f)
    }
    val pageDimsCache = remember(state.currentChapter?.id) {
        ConcurrentHashMap<String, Pair<Int, Int>>()
    }

    // Debounced Room progress persistence via snapshotFlow -> zero top-level recompositions on scroll
    LaunchedEffect(settings.layout, state.pages.size, state.currentChapter?.id) {
        if (state.pages.isEmpty() || state.currentChapter == null) return@LaunchedEffect
        snapshotFlow {
            if (settings.layout == MangaReadingLayout.CONTINUOUS) {
                listState.firstVisibleItemIndex
            } else {
                pagerState.currentPage
            }
        }
            .distinctUntilChanged()
            .debounce(800L)
            .collectLatest { pageIdx ->
                viewModel.onPageChanged(pageIdx)
            }
    }

    // Coil 3 lookahead prefetcher + page-geometry learner.
    // PERF: loads 6 pages ahead / 1 behind (3 at a time, nearest first) and records every page's
    // real width/height ratio BEFORE the page scrolls into view. Pages therefore get their final
    // height on first layout and never "jump" (the stuck/jerk the reader showed while scrolling),
    // and the bitmap is already in the memory cache when the page appears (instant load).
    LaunchedEffect(settings.layout, state.pages, screenWidthPx) {
        val pages = state.pages
        if (pages.isEmpty()) return@LaunchedEffect
        val loader = SingletonImageLoader.get(context)
        val fetchScope = this
        val gate = Semaphore(3)
        val requested = java.util.concurrent.ConcurrentHashMap.newKeySet<Int>()
        val windowLo = java.util.concurrent.atomic.AtomicInteger(0)
        val windowHi = java.util.concurrent.atomic.AtomicInteger(0)

        fun prefetch(idx: Int) {
            if (idx < 0 || idx > pages.lastIndex || !requested.add(idx)) return
            fetchScope.launch(Dispatchers.IO) {
                gate.withPermit {
                    // The reader moved on while this page waited in the queue: skip it.
                    if (idx < windowLo.get() || idx > windowHi.get()) {
                        requested.remove(idx)
                        return@withPermit
                    }
                    val p = pages[idx]
                    val req = buildKestrelMangaPageImageRequest(
                        context = context,
                        url = p.imageUrl,
                        headers = p.headers,
                        targetWidthPx = screenWidthPx
                    )
                    if (req == null) return@withPermit
                    val result = runCatching { loader.execute(req) }.getOrNull()
                    if (result is SuccessResult) {
                        val w = result.image.width
                        val h = result.image.height
                        if (w > 1 && h > 1) {
                            val ratio = (w.toFloat() / h.toFloat()).coerceIn(0.14f, 2.5f)
                            if (aspectRatioCache.size < 4) chapterSeedRatio.set(ratio)
                            aspectRatioCache.putIfAbsent(p.imageUrl, ratio)
                        }
                    } else {
                        requested.remove(idx) // failed or cancelled: allow a later retry
                    }
                    Unit
                }
            }
        }

        snapshotFlow {
            if (settings.layout == MangaReadingLayout.CONTINUOUS) {
                listState.firstVisibleItemIndex
            } else {
                pagerState.currentPage
            }
        }
            .distinctUntilChanged()
            .debounce(60L)
            .collect { currentIdx ->
                windowLo.set(maxOf(0, currentIdx - 1))
                windowHi.set(minOf(pages.lastIndex, currentIdx + 6))
                for (idx in currentIdx..windowHi.get()) prefetch(idx)
                prefetch(currentIdx - 1)
            }
    }

    // Scroll-settled background translation lookahead: waits until scrolling completely stops
    LaunchedEffect(settings.layout, state.pages, state.currentChapter?.id, translateSettings, translateNonce) {
        if (!translateSettings.enabled || state.pages.isEmpty()) return@LaunchedEffect
        snapshotFlow {
            val idx = if (settings.layout == MangaReadingLayout.CONTINUOUS) {
                listState.firstVisibleItemIndex
            } else {
                pagerState.currentPage
            }
            idx to isScrollingState.value
        }
            .distinctUntilChanged()
            .debounce(900L)
            .collectLatest { (currentIdx, scrolling) ->
                if (scrolling) return@collectLatest
                withContext(Dispatchers.IO) {
                    val nextIdx = currentIdx + 1
                    val nextPage = state.pages.getOrNull(nextIdx) ?: return@withContext
                    val pageKey = "${state.currentChapter?.id ?: "ch"}_${nextIdx}_${nextPage.imageUrl}"
                    if (MangaTranslateRuntime.peekCachedPage(pageKey, translateSettings) != null) return@withContext
                    val cachedFile = TranslateHttp.fetchPageFile(context, nextPage.imageUrl, nextPage.headers)
                        ?: return@withContext
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(cachedFile.absolutePath, bounds)
                    if (bounds.outWidth > 0 && bounds.outHeight > 0) {
                        pageDimsCache[nextPage.imageUrl] = bounds.outWidth to bounds.outHeight
                        MangaTranslateRuntime.translatePage(
                            pageKey = pageKey,
                            file = cachedFile,
                            imgW = bounds.outWidth,
                            imgH = bounds.outHeight,
                            st = translateSettings
                        )
                    }
                }
            }
    }

    // Finger-aware auto-scroll: pauses cleanly whenever the user is dragging so scroll never locks/fights
    LaunchedEffect(autoScrolling, settings.layout, settings.autoScrollSpeed) {
        val speed = settings.autoScrollSpeed.coerceIn(0.4f, 3.0f)
        while (autoScrolling) {
            if (isUserDraggingList || isUserDraggingPager) {
                delay(120L)
                continue
            }
            if (settings.layout == MangaReadingLayout.CONTINUOUS) {
                delay(16L)
                if (!isUserDraggingList) {
                    listState.dispatchRawDelta(3.2f * speed)
                }
            } else {
                val intervalMs = (2400f / speed).toLong().coerceAtLeast(650L)
                delay(intervalMs)
                if (!isUserDraggingPager) {
                    if (pagerState.currentPage + 1 < state.pages.size) {
                        pagerState.animateScrollToPage(pagerState.currentPage + 1)
                    } else {
                        autoScrolling = false
                        viewModel.updateReaderSettings { it.copy(autoScroll = false) }
                    }
                }
            }
        }
    }

    val canvasColor = when (settings.background) {
        MangaReaderBackground.BLACK -> Color.Black
        MangaReaderBackground.DARK_GRAY -> Color(0xFF1D1E24)
        MangaReaderBackground.WHITE -> Color.White
        MangaReaderBackground.SEPIA -> Color(0xFF2B2219)
    }

    val colorFilter = remember(
        settings.grayscale,
        settings.invertColors,
        settings.enhanceColors
    ) {
        if (!settings.grayscale && !settings.invertColors && !settings.enhanceColors) {
            null
        } else {
            val matrix = ColorMatrix()
            if (settings.grayscale) {
                matrix.setToSaturation(0f)
            } else if (settings.enhanceColors) {
                matrix.setToSaturation(1.22f)
            }
            if (settings.invertColors) {
                matrix.timesAssign(
                    ColorMatrix(
                        floatArrayOf(
                            -1f, 0f, 0f, 0f, 255f,
                            0f, -1f, 0f, 0f, 255f,
                            0f, 0f, -1f, 0f, 255f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            }
            ColorFilter.colorMatrix(matrix)
        }
    }

    val zoomModifier = if (abs(zoomScale - 1f) > 0.01f) {
        Modifier.graphicsLayer {
            scaleX = zoomScale
            scaleY = zoomScale
        }
    } else {
        Modifier
    }

    // Non-consuming tap observer placed ONLY on the reader content surface (never on top of buttons!)
    val nonBlockingTapToggle = Modifier.pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Final)
            if (down.isConsumed) return@awaitEachGesture
            val startPos = down.position
            val startTime = System.currentTimeMillis()
            var movedTooFar = false
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Final)
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (change.isConsumed) {
                    movedTooFar = true
                }
                if ((change.position - startPos).getDistance() > viewConfiguration.touchSlop) {
                    movedTooFar = true
                }
                if (!change.pressed) {
                    val elapsed = System.currentTimeMillis() - startTime
                    if (!movedTooFar && !change.isConsumed && elapsed < 350L) {
                        controlsVisible = !controlsVisible
                    }
                    break
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(canvasColor)
    ) {
        when {
            state.isLoadingPages -> {
                CircularProgressIndicator(
                    color = themeColors.accent,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
            state.pagesError != null || state.pages.isEmpty() -> {
                EmptyStateView(
                    icon = Icons.Outlined.ErrorOutline,
                    title = "Failed to load pages",
                    description = state.pagesError ?: "No manga pages were returned by this source.",
                    actionLabel = "Retry",
                    onAction = viewModel::reloadCurrentChapter
                )
            }
            settings.layout == MangaReadingLayout.CONTINUOUS -> {
                LazyColumn(
                    state = listState,
                    flingBehavior = nativeFling,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(zoomModifier)
                        .then(nonBlockingTapToggle),
                    verticalArrangement = Arrangement.spacedBy(if (settings.spacedPages) 14.dp else 0.dp)
                ) {
                    itemsIndexed(
                        items = state.pages,
                        key = { idx, page -> "${state.currentChapter?.id}_${idx}_${page.imageUrl.hashCode()}" },
                        contentType = { _, _ -> "manga_page" }
                    ) { idx, page ->
                        MangaReaderPageItem(
                            page = page,
                            pageIndex = idx,
                            chapterId = state.currentChapter?.id.orEmpty(),
                            isContinuous = true,
                            fitToWidth = settings.fitToScreenWidth,
                            screenWidthPx = screenWidthPx,
                            aspectRatioCache = aspectRatioCache,
                            chapterSeedRatio = chapterSeedRatio,
                            pageDimsCache = pageDimsCache,
                            isScrollingState = isScrollingState,
                            canvasColor = canvasColor,
                            colorFilter = colorFilter,
                            themeColors = themeColors,
                            translateSettings = translateSettings,
                            translateNonce = translateNonce
                        )
                    }
                }
            }
            else -> {
                HorizontalPager(
                    state = pagerState,
                    beyondViewportPageCount = 1,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(zoomModifier)
                        .then(nonBlockingTapToggle)
                ) { pageIdx ->
                    val page = state.pages.getOrNull(pageIdx)
                    if (page != null) {
                        MangaReaderPageItem(
                            page = page,
                            pageIndex = pageIdx,
                            chapterId = state.currentChapter?.id.orEmpty(),
                            isContinuous = false,
                            fitToWidth = settings.fitToScreenWidth,
                            screenWidthPx = screenWidthPx,
                            aspectRatioCache = aspectRatioCache,
                            chapterSeedRatio = chapterSeedRatio,
                            pageDimsCache = pageDimsCache,
                            isScrollingState = isScrollingState,
                            canvasColor = canvasColor,
                            colorFilter = colorFilter,
                            themeColors = themeColors,
                            translateSettings = translateSettings,
                            translateNonce = translateNonce
                        )
                    }
                }
            }
        }

        // Top Floating Controls — completely unblocked, every button responds immediately
        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            MangaReaderTopOverlay(
                layout = settings.layout,
                listState = listState,
                pagerState = pagerState,
                totalPages = state.pages.size,
                chapterName = state.currentChapter?.name ?: state.mangaTitle.ifBlank { "Chapter" },
                chapterIndex = state.currentChapterIndex,
                totalChapters = state.chapters.size,
                autoScrolling = autoScrolling,
                translateEnabled = translateSettings.enabled,
                themeColors = themeColors,
                onBack = onBack,
                onOpenChapters = { showChaptersSheet = true },
                onOpenTranslate = { showTranslateSheet = true },
                onOpenSettings = { showSettingsSheet = true }
            )
        }

        // Bottom Floating Scrubber — isolated composable so scrolling never invalidates the page list
        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            MangaReaderBottomOverlay(
                layout = settings.layout,
                listState = listState,
                pagerState = pagerState,
                totalPages = state.pages.size,
                canGoPrev = state.currentChapterIndex > 0,
                canGoNext = state.currentChapterIndex + 1 < state.chapters.size,
                themeColors = themeColors,
                onPrevChapter = viewModel::previousChapter,
                onNextChapter = viewModel::nextChapter,
                onSeekPage = { pageIdx ->
                    scope.launch {
                        if (settings.layout == MangaReadingLayout.CONTINUOUS) {
                            listState.scrollToItem(pageIdx)
                        } else {
                            pagerState.scrollToPage(pageIdx)
                        }
                    }
                }
            )
        }
    }

    if (showChaptersSheet) {
        MangaChaptersBottomSheet(
            chapters = state.chapters,
            currentChapterIndex = state.currentChapterIndex,
            onSelectChapter = { idx ->
                viewModel.selectChapter(idx)
                showChaptersSheet = false
            },
            onDismiss = { showChaptersSheet = false }
        )
    }

    if (showSettingsSheet) {
        MangaReaderSettingsSheet(
            settings = settings,
            pages = state.pages,
            isAutoScrolling = autoScrolling,
            zoomScale = zoomScale,
            translateEnabled = translateSettings.enabled,
            translateSummary = if (translateSettings.enabled) {
                "${translateSettings.orig.label} -> ${translateSettings.target.label} · ${translateSettings.engine.title}"
            } else {
                "Off · Tap to translate pages"
            },
            onOpenTranslate = {
                showSettingsSheet = false
                showTranslateSheet = true
            },
            onToggleAutoScroll = { next ->
                autoScrolling = next
                viewModel.updateReaderSettings { it.copy(autoScroll = next) }
            },
            onZoomScaleChange = { scale ->
                zoomScale = scale.coerceIn(0.75f, 2.2f)
            },
            onUpdateSettings = viewModel::updateReaderSettings,
            onDismiss = { showSettingsSheet = false }
        )
    }

    if (showTranslateSheet) {
        MangaTranslateSheet(
            settings = translateSettings,
            isNovel = false,
            onUpdateSettings = { updated ->
                translateSettings = updated
                MangaTranslateRuntime.settings = updated
                MangaTranslatePrefs.saveForSeries(context, seriesTranslateKey, updated)
                translateNonce++
            },
            onClearCache = {
                MangaTranslateRuntime.clearCache()
                translateNonce++
            },
            onDismiss = { showTranslateSheet = false }
        )
    }
}

@Composable
private fun MangaReaderTopOverlay(
    layout: MangaReadingLayout,
    listState: LazyListState,
    pagerState: PagerState,
    totalPages: Int,
    chapterName: String,
    chapterIndex: Int,
    totalChapters: Int,
    autoScrolling: Boolean,
    translateEnabled: Boolean,
    themeColors: KestrelColorTokens,
    onBack: () -> Unit,
    onOpenChapters: () -> Unit,
    onOpenTranslate: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val currentPageIndex by remember(layout) {
        derivedStateOf {
            if (layout == MangaReadingLayout.CONTINUOUS) {
                listState.firstVisibleItemIndex
            } else {
                pagerState.currentPage
            }
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(themeColors.surfaceLow.copy(alpha = 0.92f))
                    .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                    contentDescription = "Back",
                    tint = Color.White
                )
            }

            val progressFraction = if (totalPages > 0) {
                (currentPageIndex + 1).toFloat() / totalPages.toFloat()
            } else 0f

            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(themeColors.surfaceLow.copy(alpha = 0.92f))
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(24.dp))
                    .clickable(onClick = onOpenChapters)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val ringColor = themeColors.accent
                Canvas(modifier = Modifier.size(22.dp)) {
                    drawArc(
                        color = Color.White.copy(alpha = 0.18f),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = ringColor,
                        startAngle = -90f,
                        sweepAngle = 360f * progressFraction.coerceIn(0f, 1f),
                        useCenter = false,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = chapterName,
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Chapter ${chapterIndex + 1} of ${maxOf(1, totalChapters)}",
                        color = themeColors.textSecondary,
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                }
                Icon(
                    imageVector = Icons.Outlined.KeyboardArrowDown,
                    contentDescription = "Select chapter",
                    tint = themeColors.textSecondary
                )
            }

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color(0xEB13161E))
                    .border(
                        width = if (translateEnabled) 1.5.dp else 1.dp,
                        color = if (translateEnabled) themeColors.accent
                        else Color.White.copy(alpha = 0.16f),
                        shape = CircleShape
                    )
                    .clickable(onClick = onOpenTranslate),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Translate,
                    contentDescription = "Translate manga",
                    tint = if (translateEnabled) themeColors.accent else Color.White
                )
            }

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                        if (autoScrolling) themeColors.accent.copy(alpha = 0.22f)
                        else themeColors.surfaceLow.copy(alpha = 0.92f)
                    )
                    .border(
                        width = 1.dp,
                        color = if (autoScrolling) themeColors.accent
                        else Color.White.copy(alpha = 0.12f),
                        shape = CircleShape
                    )
                    .clickable(onClick = onOpenSettings),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = "Reader settings",
                    tint = if (autoScrolling) themeColors.accent else Color.White
                )
            }
        }

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(themeColors.surfaceLow.copy(alpha = 0.9f))
                .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 5.dp)
        ) {
            val pageIndicatorText = buildString {
                append("Page ${minOf(currentPageIndex + 1, maxOf(1, totalPages))} of ${maxOf(1, totalPages)}")
                if (autoScrolling) append("  •  Auto-Scrolling")
            }
            Text(
                text = pageIndicatorText,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun MangaReaderBottomOverlay(
    layout: MangaReadingLayout,
    listState: LazyListState,
    pagerState: PagerState,
    totalPages: Int,
    canGoPrev: Boolean,
    canGoNext: Boolean,
    themeColors: KestrelColorTokens,
    onPrevChapter: () -> Unit,
    onNextChapter: () -> Unit,
    onSeekPage: (Int) -> Unit
) {
    val currentPageIndex by remember(layout) {
        derivedStateOf {
            if (layout == MangaReadingLayout.CONTINUOUS) {
                listState.firstVisibleItemIndex
            } else {
                pagerState.currentPage
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(themeColors.surfaceLow.copy(alpha = 0.95f))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(22.dp))
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        IconButton(
            onClick = onPrevChapter,
            enabled = canGoPrev
        ) {
            Icon(Icons.Outlined.SkipPrevious, contentDescription = "Previous chapter", tint = Color.White)
        }

        val maxIdx = maxOf(1, totalPages - 1)
        Slider(
            value = currentPageIndex.toFloat().coerceIn(0f, maxIdx.toFloat()),
            onValueChange = { target ->
                onSeekPage(target.toInt().coerceIn(0, maxIdx))
            },
            valueRange = 0f..maxIdx.toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = themeColors.accent,
                activeTrackColor = themeColors.accent,
                inactiveTrackColor = themeColors.surfaceHigh
            ),
            modifier = Modifier.weight(1f)
        )

        IconButton(
            onClick = onNextChapter,
            enabled = canGoNext
        ) {
            Icon(Icons.Outlined.SkipNext, contentDescription = "Next chapter", tint = Color.White)
        }
    }
}

@Composable
private fun MangaReaderPageItem(
    page: MangaPage,
    pageIndex: Int,
    chapterId: String,
    isContinuous: Boolean,
    fitToWidth: Boolean,
    screenWidthPx: Int,
    aspectRatioCache: ConcurrentHashMap<String, Float>,
    chapterSeedRatio: AtomicReference<Float>,
    pageDimsCache: ConcurrentHashMap<String, Pair<Int, Int>>,
    isScrollingState: State<Boolean>,
    canvasColor: Color,
    colorFilter: ColorFilter?,
    themeColors: KestrelColorTokens,
    translateSettings: MangaTranslateSettings,
    translateNonce: Int
) {
    val context = LocalContext.current
    var retryNonce by remember(page.imageUrl) { mutableIntStateOf(0) }
    var loadState by remember(page.imageUrl, retryNonce) { mutableIntStateOf(0) } // 0=loading, 1=ok, 2=err

    // Seed unmeasured pages with the chapter's learned ratio so scrolling never jolts violently
    var localRatio by remember(page.imageUrl) {
        mutableFloatStateOf(aspectRatioCache[page.imageUrl] ?: chapterSeedRatio.get())
    }
    var pendingRatio by remember(page.imageUrl) { mutableStateOf<Float?>(null) }

    // Scroll-settled aspect ratio commit: prevents LazyColumn anchor freezes/jumps mid-fling!
    // PERF: the scroll state is observed through snapshotFlow INSIDE the effect. Reading
    // isScrollingState.value in composition made every visible page recompose (and restart its
    // effects) each time a scroll started or stopped.
    LaunchedEffect(pendingRatio) {
        val target = pendingRatio ?: return@LaunchedEffect
        snapshotFlow { isScrollingState.value }.first { !it }
        if (abs(localRatio - target) > 0.015f) {
            localRatio = target
        }
        pendingRatio = null
    }

    val imageRequest = rememberKestrelMangaPageImageRequest(
        url = page.imageUrl,
        headers = page.headers,
        targetWidthPx = screenWidthPx,
        retryNonce = retryNonce
    )

    val pageKey = remember(chapterId, pageIndex, page.imageUrl) {
        "${chapterId}_${pageIndex}_${page.imageUrl}"
    }

    // Instant 0ms memory-cache lookup on compose so scrolling back across translated pages is instantaneous
    var translatedPage by remember(pageKey, translateSettings, translateNonce) {
        mutableStateOf(
            if (translateSettings.enabled) {
                MangaTranslateRuntime.peekCachedPage(pageKey, translateSettings)
            } else null
        )
    }
    var pageDims by remember(page.imageUrl) {
        mutableStateOf(pageDimsCache[page.imageUrl] ?: (0 to 0))
    }
    var isTranslating by remember(pageKey, translateSettings, translateNonce) {
        mutableStateOf(false)
    }

    // Wait for page image to finish loading AND for active fast scrolling to settle before firing OCR
    LaunchedEffect(pageKey, loadState, translateSettings, translateNonce) {
        if (!translateSettings.enabled) {
            translatedPage = null
            isTranslating = false
            return@LaunchedEffect
        }
        if (loadState != 1) return@LaunchedEffect

        val memHit = MangaTranslateRuntime.peekCachedPage(pageKey, translateSettings)
        if (memHit != null && pageDims.first > 0 && pageDims.second > 0) {
            translatedPage = memHit
            isTranslating = false
            return@LaunchedEffect
        }

        // Wait (without polling) until scrolling has really stopped; only then start OCR so the
        // CPU is free while the user is flinging through pages.
        do {
            snapshotFlow { isScrollingState.value }.first { !it }
            delay(280L)
        } while (isScrollingState.value)

        isTranslating = true
        val outcome = withContext(Dispatchers.IO) {
            val file = TranslateHttp.fetchPageFile(context, page.imageUrl, page.headers)
                ?: return@withContext null
            val cachedDims = pageDimsCache[page.imageUrl]
            val (w, h) = if (cachedDims != null && cachedDims.first > 0 && cachedDims.second > 0) {
                cachedDims
            } else {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null
                (bounds.outWidth to bounds.outHeight).also { pageDimsCache[page.imageUrl] = it }
            }
            val tl = MangaTranslateRuntime.translatePage(
                pageKey = pageKey,
                file = file,
                imgW = w,
                imgH = h,
                st = translateSettings
            )
            Triple(w, h, tl)
        }
        if (outcome != null) {
            pageDims = outcome.first to outcome.second
            translatedPage = outcome.third
        }
        isTranslating = false
    }

    val effectiveRatio = localRatio.coerceIn(0.14f, 2.5f)
    val containerModifier = if (isContinuous) {
        Modifier
            .fillMaxWidth()
            .aspectRatio(effectiveRatio)
            .background(canvasColor)
    } else {
        Modifier
            .fillMaxSize()
            .background(canvasColor)
    }

    Box(modifier = containerModifier) {
        AsyncImage(
            model = imageRequest,
            contentDescription = "Page ${pageIndex + 1}",
            contentScale = if (isContinuous && fitToWidth) ContentScale.FillWidth else ContentScale.Fit,
            colorFilter = colorFilter,
            onState = { st ->
                when (st) {
                    is AsyncImagePainter.State.Success -> {
                        if (loadState != 1) loadState = 1
                        val sz = st.painter.intrinsicSize
                        if (sz.width > 1f && sz.height > 1f && sz.width.isFinite() && sz.height.isFinite()) {
                            val ratio = (sz.width / sz.height).coerceIn(0.14f, 2.5f)
                            if (aspectRatioCache.size < 4) {
                                chapterSeedRatio.set(ratio)
                            }
                            aspectRatioCache[page.imageUrl] = ratio
                            if (abs(localRatio - ratio) > 0.015f) {
                                if (!isScrollingState.value) {
                                    localRatio = ratio
                                } else {
                                    pendingRatio = ratio
                                }
                            }
                        }
                    }
                    is AsyncImagePainter.State.Error -> {
                        if (loadState != 2) loadState = 2
                    }
                    else -> {
                        if (loadState != 1 && loadState != 0) loadState = 0
                    }
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        if (loadState == 0) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(
                        color = themeColors.accent,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = "Loading page ${pageIndex + 1}...",
                        color = themeColors.textSecondary,
                        fontSize = 12.sp
                    )
                }
            }
        } else if (loadState == 2) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(themeColors.surfaceLow)
                    .clickable { retryNonce++ },
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = "Retry page",
                        tint = themeColors.accent,
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = "Page ${pageIndex + 1} failed · Tap to retry",
                        color = themeColors.textSecondary,
                        fontSize = 12.sp
                    )
                }
            }
        }

        val tl = translatedPage
        val (imgW, imgH) = pageDims
        if (loadState == 1 && translateSettings.enabled && tl != null && tl.boxes.isNotEmpty() && imgW > 0 && imgH > 0) {
            MangaTranslationCanvasOverlay(
                boxes = tl.boxes,
                imgW = imgW,
                imgH = imgH,
                fillWidth = isContinuous && fitToWidth,
                settings = translateSettings,
                modifier = Modifier.matchParentSize()
            )
        }

        if (translateSettings.enabled && isTranslating) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xE813161E))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CircularProgressIndicator(
                        color = themeColors.accent,
                        strokeWidth = 1.8.dp,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "Translating...",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun MangaTranslationCanvasOverlay(
    boxes: List<com.kestrel.feature.manga.translate.TLBox>,
    imgW: Int,
    imgH: Int,
    fillWidth: Boolean,
    settings: MangaTranslateSettings,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier) {
        val density = LocalDensity.current
        val viewW = with(density) { maxWidth.toPx() }
        val viewH = with(density) { maxHeight.toPx() }
        var prepared by remember(boxes, imgW, imgH, fillWidth, settings) {
            mutableStateOf<List<PreparedBubbleDraw>>(emptyList())
        }

        LaunchedEffect(boxes, imgW, imgH, viewW.toInt(), viewH.toInt(), fillWidth, settings) {
            if (viewW <= 4f || viewH <= 4f) return@LaunchedEffect
            prepared = withContext(Dispatchers.Default) {
                MangaOverlayLayoutEngine.prepare(
                    boxes = boxes,
                    imgW = imgW,
                    imgH = imgH,
                    viewW = viewW,
                    viewH = viewH,
                    fillWidth = fillWidth,
                    settings = settings
                )
            }
        }

        if (prepared.isNotEmpty()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawIntoCanvas { canvas ->
                    MangaOverlayLayoutEngine.drawPrepared(canvas.nativeCanvas, prepared)
                }
            }
        }
    }
}
