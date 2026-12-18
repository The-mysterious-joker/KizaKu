// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.manga

import android.app.Activity
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.ScrollableDefaults
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kestrel.core.designsystem.rememberKestrelFling
import com.kestrel.domain.model.NovelFontFamily
import com.kestrel.domain.model.NovelReaderTheme
import com.kestrel.feature.manga.translate.LocalGgufRuntime
import com.kestrel.feature.manga.translate.MangaTranslatePrefs
import com.kestrel.feature.manga.translate.MangaTranslateRuntime
import com.kestrel.feature.manga.translate.MangaTranslateSheet
import com.kestrel.feature.manga.translate.NovelTranslateRuntime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import com.kestrel.core.preferences.rememberReadingStudioConfig
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, FlowPreview::class)
@Composable
fun NovelReaderScreen(
    onBack: () -> Unit,
    viewModel: NovelReaderViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val settings = state.readerSettings
    val theme = settings.theme

    val kestrelMangaColors = rememberMangaThemeColors()
    val bgColor = Color(theme.bgHex)
    val textColor = Color(theme.textHex)
    val accentColor = if (theme == NovelReaderTheme.MIDNIGHT_PURPLE) {
        kestrelMangaColors.accent
    } else {
        Color(theme.accentHex)
    }
    val panelColor = Color(theme.panelHex)
    val secondaryText = textColor.copy(alpha = 0.68f)

    // Virtualized LazyListState: renders ONLY visible paragraphs instead of eagerly shaping
    // 200+ complex-script (Bengali/Arabic/CJK) paragraphs on every scroll frame!
    val listState = rememberLazyListState()
    val smoothFling = ScrollableDefaults.flingBehavior()
    val scope = rememberCoroutineScope()
    val isUserDragging by listState.interactionSource.collectIsDraggedAsState()
    val studioConfig = rememberReadingStudioConfig()

    var showOverlay by remember { mutableStateOf(true) }
    var showTocSheet by remember { mutableStateOf(false) }
    var showTypographySheet by remember { mutableStateOf(false) }
    var showTranslateSheet by remember { mutableStateOf(false) }
    var translateNonce by remember { mutableIntStateOf(0) }
    var showOriginalNovelText by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val novelSeriesKey = remember(state.novelTitle, state.currentChapter?.id) {
        "novel_" + state.novelTitle.ifBlank { state.currentChapter?.id ?: "global" }
    }
    var translateSettings by remember(novelSeriesKey) {
        mutableStateOf(MangaTranslatePrefs.loadForSeries(context, novelSeriesKey))
    }
    var translatedParagraphs by remember { mutableStateOf<List<String>?>(null) }
    var pendingTranslatedParagraphs by remember { mutableStateOf<List<String>?>(null) }
    var isTranslatingChapter by remember { mutableStateOf(false) }

    // PERF: translated text (partial chunks AND the final result) is swapped into the list only
    // when scrolling has stopped. Every new chunk restarts this effect, so a burst of chunks is
    // merged into ONE list update instead of ~25 full re-layouts while the user is reading.
    // The scroll state is observed through snapshotFlow, not read in composition, so the whole
    // reader no longer recomposes each time a scroll starts or stops.
    LaunchedEffect(pendingTranslatedParagraphs) {
        if (pendingTranslatedParagraphs == null) return@LaunchedEffect
        do {
            snapshotFlow { listState.isScrollInProgress }.first { !it }
            delay(350L)
        } while (listState.isScrollInProgress)
        val latest = pendingTranslatedParagraphs ?: return@LaunchedEffect
        translatedParagraphs = latest
        pendingTranslatedParagraphs = null
    }

    LaunchedEffect(translateSettings.enabled) {
        if (translateSettings.enabled) {
            withContext(Dispatchers.IO) {
                MangaTranslatePrefs.configure(context)
                NovelTranslateRuntime.configure(context)
                LocalGgufRuntime.configure(context)
            }
        }
    }

    LaunchedEffect(state.currentChapter?.id, state.chapterContent, translateSettings, translateNonce) {
        val rawParas = state.chapterContent?.paragraphs.orEmpty()
        if (!translateSettings.enabled || rawParas.isEmpty()) {
            translatedParagraphs = null
            pendingTranslatedParagraphs = null
            isTranslatingChapter = false
            return@LaunchedEffect
        }
        val chapterKey = "${state.novelTitle}|${state.currentChapter?.id ?: state.currentChapterIndex}"
        NovelTranslateRuntime.peekCachedChapter(chapterKey, translateSettings)
            ?.takeIf { it.size == rawParas.size }
            ?.let { hit ->
                translatedParagraphs = hit
                isTranslatingChapter = false
                return@LaunchedEffect
            }
        isTranslatingChapter = true
        val finalResult = NovelTranslateRuntime.translateChapter(
            pageKey = chapterKey,
            paras = rawParas,
            st = translateSettings,
            onPartialResult = { partial ->
                pendingTranslatedParagraphs = partial
            }
        )
        if (finalResult != null) {
            pendingTranslatedParagraphs = finalResult
        }
        isTranslatingChapter = false
    }

    DisposableEffect(settings.keepScreenOn) {
        val window = (context as? Activity)?.window
        if (settings.keepScreenOn) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Guarded scroll reset: ONLY resets scroll when switching to a genuinely NEW non-blank chapter
    var lastResetChapterId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(state.currentChapter?.id) {
        val cid = state.currentChapter?.id?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        if (lastResetChapterId != null && lastResetChapterId != cid) {
            listState.scrollToItem(0)
        }
        lastResetChapterId = cid
    }

    // Finger-aware Hands-Free Prose Glide from Reading Studio (automatically yields to user scroll)
    LaunchedEffect(studioConfig.proseHandsFreeGlide, studioConfig.proseGlideSpeed, state.currentChapter?.id) {
        val speed = studioConfig.proseGlideSpeed.coerceIn(0.4f, 3.0f)
        while (studioConfig.proseHandsFreeGlide) {
            if (isUserDragging) {
                delay(140L)
                continue
            }
            delay(16L)
            if (!isUserDragging) {
                listState.dispatchRawDelta(2.4f * speed)
            }
        }
    }

    // Debounced read progress persistence via snapshotFlow -> ZERO scroll recompositions!
    LaunchedEffect(state.currentChapter?.id, state.chapterContent) {
        snapshotFlow {
            val total = listState.layoutInfo.totalItemsCount
            if (total <= 1) 0f
            else (listState.firstVisibleItemIndex.toFloat() / (total - 1).toFloat()).coerceIn(0f, 1f)
        }
            .distinctUntilChanged()
            .debounce(700L)
            .collectLatest { progress ->
                if (state.chapterContent != null) {
                    viewModel.saveReadProgress(progress)
                }
            }
    }

    val activeFontFamily = remember(settings.fontFamily) {
        when (settings.fontFamily) {
            NovelFontFamily.SERIF -> FontFamily.Serif
            NovelFontFamily.SANS -> FontFamily.SansSerif
            NovelFontFamily.MONO -> FontFamily.Monospace
        }
    }

    val bodyTextColor = remember(textColor) { textColor.copy(alpha = 0.92f) }
    val bodyFontSize = settings.fontSizeSp.sp
    val bodyLineHeight = (settings.fontSizeSp * settings.lineHeightMultiplier).sp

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
                        showOverlay = !showOverlay
                    }
                    break
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        when {
            state.isLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = accentColor)
                }
            }
            state.error != null && state.chapterContent == null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = state.error ?: "Unable to load chapter",
                        color = textColor,
                        fontSize = 15.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "Back",
                            color = textColor,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(panelColor)
                                .clickable(onClick = onBack)
                                .padding(horizontal = 18.dp, vertical = 10.dp)
                        )
                        Text(
                            text = "Retry",
                            color = Color.White,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(accentColor)
                                .clickable { viewModel.reload() }
                                .padding(horizontal = 18.dp, vertical = 10.dp)
                        )
                    }
                }
            }
            else -> {
                val content = state.chapterContent
                val chapterNumLabel = content?.chapterNumberLabel?.takeIf { it.isNotBlank() }
                    ?: "Chapter ${state.currentChapterIndex + 1}"
                val chapterTitle = content?.chapterTitle?.takeIf { it.isNotBlank() }
                    ?: state.currentChapter?.name
                    ?: state.novelTitle
                val originalParagraphs = content?.paragraphs.orEmpty()
                val paragraphs = if (translateSettings.enabled && !showOriginalNovelText && !translatedParagraphs.isNullOrEmpty()) {
                    translatedParagraphs!!
                } else {
                    originalParagraphs
                }

                LazyColumn(
                    state = listState,
                    flingBehavior = smoothFling,
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .then(nonBlockingTapToggle),
                    contentPadding = PaddingValues(
                        start = settings.horizontalPaddingDp.dp,
                        end = (settings.horizontalPaddingDp + 10).dp,
                        top = 34.dp,
                        bottom = 240.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(settings.paragraphSpacingDp.dp)
                ) {
                    // Chapter header
                    item(key = "novel_chapter_header", contentType = "header") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(0.76f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(1.dp)
                                        .background(textColor.copy(alpha = 0.14f))
                                )
                                Text(
                                    text = chapterNumLabel,
                                    color = accentColor,
                                    fontFamily = activeFontFamily,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(1.dp)
                                        .background(textColor.copy(alpha = 0.14f))
                                )
                            }

                            Text(
                                text = chapterTitle,
                                color = textColor,
                                fontFamily = FontFamily.Serif,
                                fontSize = (settings.fontSizeSp + 10).sp,
                                lineHeight = (settings.fontSizeSp + 16).sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(0.45f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(1.dp)
                                        .background(textColor.copy(alpha = 0.14f))
                                )
                                Icon(
                                    imageVector = Icons.Filled.Star,
                                    contentDescription = null,
                                    tint = secondaryText.copy(alpha = 0.65f),
                                    modifier = Modifier.size(11.dp)
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(1.dp)
                                        .background(textColor.copy(alpha = 0.14f))
                                )
                            }
                        }
                    }

                    if (translateSettings.enabled) {
                        item(key = "novel_translate_banner", contentType = "banner") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(panelColor)
                                    .border(1.dp, textColor.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    if (isTranslatingChapter) {
                                        CircularProgressIndicator(
                                            color = accentColor,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Outlined.Translate,
                                            contentDescription = null,
                                            tint = accentColor,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    Text(
                                        text = when {
                                            isTranslatingChapter -> "Translating to ${translateSettings.target.label}..."
                                            showOriginalNovelText -> "Showing original text"
                                            else -> "Translated to ${translateSettings.target.label} (${translateSettings.engine.title})"
                                        },
                                        color = secondaryText,
                                        fontSize = 11.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = if (showOriginalNovelText) "Translated" else "Original",
                                    color = accentColor,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier
                                        .clickable { showOriginalNovelText = !showOriginalNovelText }
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    // Virtualized body paragraphs — only visible paragraphs are laid out & shaped!
                    itemsIndexed(
                        items = paragraphs,
                        key = { idx, _ -> "p_${state.currentChapter?.id}_$idx" },
                        contentType = { _, _ -> "novel_paragraph" }
                    ) { _, paragraph ->
                        Text(
                            text = paragraph,
                            color = bodyTextColor,
                            fontFamily = activeFontFamily,
                            fontSize = bodyFontSize,
                            lineHeight = bodyLineHeight,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // End-of-chapter quick navigation buttons
                    item(key = "novel_footer_nav", contentType = "footer") {
                        Column {
                            Spacer(Modifier.height(18.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (state.currentChapterIndex > 0) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(panelColor)
                                            .border(1.dp, textColor.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                                            .clickable { viewModel.previousChapter() }
                                            .padding(vertical = 14.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Previous Chapter",
                                            color = textColor,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                if (state.currentChapterIndex < state.chapters.lastIndex) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(accentColor)
                                            .clickable { viewModel.nextChapter() }
                                            .padding(vertical = 14.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Next Chapter",
                                            color = Color.White,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Isolated right-edge reading progress rail — reads LazyListState only in Draw/its own scope
                NovelProgressRail(
                    listState = listState,
                    textColor = textColor,
                    accentColor = accentColor,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 9.dp)
                        .width(16.dp)
                        .height(210.dp)
                )
            }
        }

        // Top floating minimal back bar when overlay is visible
        AnimatedVisibility(
            visible = showOverlay,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(bgColor.copy(alpha = 0.92f))
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = textColor
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.novelTitle.ifBlank { "Novel Reader" },
                        color = textColor,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    state.currentChapter?.name?.let { chName ->
                        Text(
                            text = chName,
                            color = secondaryText,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(onClick = { showTranslateSheet = true }) {
                    Icon(
                        imageVector = Icons.Outlined.Translate,
                        contentDescription = "Translate novel",
                        tint = if (translateSettings.enabled) accentColor else textColor
                    )
                }
                if (state.currentChapterIndex > 0) {
                    IconButton(onClick = { viewModel.previousChapter() }) {
                        Icon(
                            imageVector = Icons.Filled.SkipPrevious,
                            contentDescription = "Previous Chapter",
                            tint = textColor
                        )
                    }
                }
            }
        }

        // Floating Moon Quick Theme Toggle + Bottom Control Card
        AnimatedVisibility(
            visible = showOverlay,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 16.dp, bottom = 12.dp),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(panelColor)
                            .border(1.dp, textColor.copy(alpha = 0.14f), CircleShape)
                            .clickable {
                                val nextTheme = if (theme == NovelReaderTheme.WARM_SEPIA) {
                                    NovelReaderTheme.MIDNIGHT_PURPLE
                                } else {
                                    NovelReaderTheme.WARM_SEPIA
                                }
                                viewModel.updateSettings { it.copy(theme = nextTheme) }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (theme == NovelReaderTheme.WARM_SEPIA) {
                                Icons.Filled.DarkMode
                            } else {
                                Icons.Filled.LightMode
                            },
                            contentDescription = "Quick Night Mode",
                            tint = textColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Floating Rounded Control Panel
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                        .background(panelColor)
                        .border(
                            width = 1.dp,
                            color = textColor.copy(alpha = 0.10f),
                            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                        )
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(38.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(textColor.copy(alpha = 0.16f))
                    )

                    // Row 1: Isolated ToC icon + Reading Progress Slider + %
                    NovelProgressSliderRow(
                        listState = listState,
                        accentColor = accentColor,
                        textColor = textColor,
                        secondaryText = secondaryText,
                        onOpenToc = { showTocSheet = true },
                        onSeekFraction = { fraction ->
                            val total = listState.layoutInfo.totalItemsCount
                            if (total > 1) {
                                val targetIdx = ((total - 1) * fraction).roundToInt().coerceIn(0, total - 1)
                                scope.launch { listState.scrollToItem(targetIdx) }
                            }
                        }
                    )

                    // Row 2: A- | 18 | A+ Font Size Control Bar
                    val subSurface = bgColor.copy(alpha = 0.58f)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(subSurface)
                            .border(1.dp, textColor.copy(alpha = 0.08f), RoundedCornerShape(14.dp)),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable {
                                    viewModel.updateSettings {
                                        it.copy(fontSizeSp = (it.fontSizeSp - 1).coerceAtLeast(13))
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "A-",
                                color = textColor,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Text(
                            text = "${settings.fontSizeSp}",
                            color = textColor,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 24.dp)
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable {
                                    viewModel.updateSettings {
                                        it.copy(fontSizeSp = (it.fontSizeSp + 1).coerceAtMost(30))
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "A+",
                                color = textColor,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    // Row 3: 5 Circular Theme Swatches + More Typography (...) button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NovelReaderTheme.entries.forEach { swatch ->
                            val isSelected = swatch == theme
                            val swatchBg = Color(swatch.bgHex)
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .then(
                                        if (isSelected) {
                                            Modifier.border(2.dp, accentColor, CircleShape)
                                        } else {
                                            Modifier.border(1.dp, textColor.copy(alpha = 0.14f), CircleShape)
                                        }
                                    )
                                    .padding(4.dp)
                                    .clip(CircleShape)
                                    .background(swatchBg)
                                    .clickable {
                                        viewModel.updateSettings { it.copy(theme = swatch) }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = swatch.label,
                                        tint = accentColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(subSurface)
                                .border(1.dp, textColor.copy(alpha = 0.12f), CircleShape)
                                .clickable { showTypographySheet = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MoreHoriz,
                                contentDescription = "More Reading Settings",
                                tint = textColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // Row 4: Settings | ToC | Next Chapter action buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ReaderBottomActionPill(
                            icon = Icons.Filled.Settings,
                            label = "Settings",
                            tint = textColor,
                            bg = subSurface,
                            border = textColor.copy(alpha = 0.08f),
                            onClick = { showTypographySheet = true },
                            modifier = Modifier.weight(1f)
                        )
                        ReaderBottomActionPill(
                            icon = Icons.AutoMirrored.Filled.List,
                            label = "ToC",
                            tint = textColor,
                            bg = subSurface,
                            border = textColor.copy(alpha = 0.08f),
                            onClick = { showTocSheet = true },
                            modifier = Modifier.weight(0.86f)
                        )
                        val hasNext = state.currentChapterIndex < state.chapters.lastIndex
                        ReaderBottomActionPill(
                            icon = Icons.Filled.SkipNext,
                            label = "Next Chapter",
                            tint = if (hasNext) accentColor else secondaryText.copy(alpha = 0.45f),
                            bg = if (hasNext) accentColor.copy(alpha = 0.14f) else subSurface,
                            border = if (hasNext) accentColor.copy(alpha = 0.35f) else textColor.copy(alpha = 0.08f),
                            onClick = { if (hasNext) viewModel.nextChapter() },
                            modifier = Modifier.weight(1.28f)
                        )
                    }
                }
            }
        }
    }

    // Table of Contents Modal Sheet
    if (showTocSheet) {
        val tocListState = rememberLazyListState(
            initialFirstVisibleItemIndex = state.currentChapterIndex.coerceAtLeast(0)
        )
        ModalBottomSheet(
            onDismissRequest = { showTocSheet = false },
            containerColor = panelColor,
            contentColor = textColor
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "Table of Contents (${state.chapters.size})",
                    color = textColor,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
                HorizontalDivider(color = textColor.copy(alpha = 0.1f))
                LazyColumn(
                    state = tocListState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(420.dp),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    itemsIndexed(state.chapters, key = { idx, ch -> "${idx}_${ch.id}" }) { index, ch ->
                        val isCurrent = index == state.currentChapterIndex
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isCurrent) accentColor.copy(alpha = 0.16f) else Color.Transparent)
                                .clickable {
                                    showTocSheet = false
                                    viewModel.selectChapter(index)
                                }
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = ch.name,
                                color = if (isCurrent) accentColor else textColor,
                                fontSize = 14.sp,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (isCurrent) {
                                Text(
                                    text = "Reading",
                                    color = accentColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTranslateSheet) {
        MangaTranslateSheet(
            settings = translateSettings,
            isNovel = true,
            onUpdateSettings = { updated ->
                translateSettings = updated
                MangaTranslatePrefs.saveForSeries(context, novelSeriesKey, updated)
                showOriginalNovelText = false
                translateNonce++
            },
            onClearCache = {
                NovelTranslateRuntime.clearCache()
                MangaTranslateRuntime.clearCache()
                translateNonce++
            },
            onDismiss = { showTranslateSheet = false }
        )
    }

    if (showTypographySheet) {
        ModalBottomSheet(
            onDismissRequest = { showTypographySheet = false },
            containerColor = panelColor,
            contentColor = textColor
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .padding(bottom = 26.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Reading Typography",
                    color = textColor,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(text = "Font Family", color = secondaryText, fontSize = 12.5.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NovelFontFamily.entries.forEach { family ->
                            val active = settings.fontFamily == family
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (active) accentColor.copy(alpha = 0.2f) else bgColor.copy(alpha = 0.5f))
                                    .border(
                                        1.dp,
                                        if (active) accentColor else textColor.copy(alpha = 0.12f),
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        viewModel.updateSettings { it.copy(fontFamily = family) }
                                    }
                                    .padding(vertical = 11.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = family.label.substringAfter(" "),
                                    color = if (active) accentColor else textColor,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Line Height", color = secondaryText, fontSize = 12.5.sp)
                        Text(
                            text = String.format(Locale.US, "%.2fx", settings.lineHeightMultiplier),
                            color = accentColor,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Slider(
                        value = settings.lineHeightMultiplier,
                        onValueChange = { v ->
                            viewModel.updateSettings { it.copy(lineHeightMultiplier = v) }
                        },
                        valueRange = 1.3f..2.2f,
                        colors = SliderDefaults.colors(
                            thumbColor = accentColor,
                            activeTrackColor = accentColor
                        )
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Side Margins", color = secondaryText, fontSize = 12.5.sp)
                        Text(
                            text = "${settings.horizontalPaddingDp} dp",
                            color = accentColor,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Slider(
                        value = settings.horizontalPaddingDp.toFloat(),
                        onValueChange = { v ->
                            viewModel.updateSettings { it.copy(horizontalPaddingDp = v.roundToInt()) }
                        },
                        valueRange = 12f..40f,
                        colors = SliderDefaults.colors(
                            thumbColor = accentColor,
                            activeTrackColor = accentColor
                        )
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(text = "Keep Screen On", color = textColor, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text(text = "Prevent display timeout while reading", color = secondaryText, fontSize = 12.sp)
                    }
                    Switch(
                        checked = settings.keepScreenOn,
                        onCheckedChange = { checked ->
                            viewModel.updateSettings { it.copy(keepScreenOn = checked) }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun NovelProgressRail(
    listState: LazyListState,
    textColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val progressState = remember(listState) {
        derivedStateOf {
            val total = listState.layoutInfo.totalItemsCount
            if (total <= 1) 0f
            else (listState.firstVisibleItemIndex.toFloat() / (total - 1).toFloat()).coerceIn(0f, 1f)
        }
    }
    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            drawLine(
                color = textColor.copy(alpha = 0.16f),
                start = Offset(cx, 8f),
                end = Offset(cx, size.height - 8f),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
            val dotY = 8f + (size.height - 16f) * progressState.value
            drawCircle(
                color = accentColor,
                radius = 5.5.dp.toPx(),
                center = Offset(cx, dotY)
            )
        }
    }
}

@Composable
private fun NovelProgressSliderRow(
    listState: LazyListState,
    accentColor: Color,
    textColor: Color,
    secondaryText: Color,
    onOpenToc: () -> Unit,
    onSeekFraction: (Float) -> Unit
) {
    val readProgress by remember(listState) {
        derivedStateOf {
            val total = listState.layoutInfo.totalItemsCount
            if (total <= 1) 0f
            else (listState.firstVisibleItemIndex.toFloat() / (total - 1).toFloat()).coerceIn(0f, 1f)
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        IconButton(
            onClick = onOpenToc,
            modifier = Modifier.size(32.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.List,
                contentDescription = "Table of Contents",
                tint = secondaryText,
                modifier = Modifier.size(21.dp)
            )
        }
        Slider(
            value = readProgress,
            onValueChange = onSeekFraction,
            colors = SliderDefaults.colors(
                thumbColor = accentColor,
                activeTrackColor = accentColor,
                inactiveTrackColor = textColor.copy(alpha = 0.15f)
            ),
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "${(readProgress * 100).roundToInt()}%",
            color = secondaryText,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.width(38.dp),
            textAlign = TextAlign.End
        )
    }
}

@Composable
private fun ReaderBottomActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    bg: Color,
    border: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(46.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(13.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            color = tint,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
