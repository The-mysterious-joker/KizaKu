// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.manga

import android.annotation.SuppressLint
import android.content.Intent
import android.webkit.CookieManager
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.kestrel.core.designsystem.KestrelTheme
import com.kestrel.core.designsystem.kestrelNavClearance
import com.kestrel.core.designsystem.posterReveal
import com.kestrel.core.designsystem.rememberKestrelFling
import com.kestrel.core.designsystem.rememberKestrelImageRequest
import com.kestrel.core.network.KestrelCookieJar
import com.kestrel.domain.model.MangaExtensionMetadata
import com.kestrel.domain.model.MangaSummary
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private val NovelAccent: Color @Composable get() = rememberMangaThemeColors().accent
private val NovelAccentBright: Color @Composable get() = rememberMangaThemeColors().accent
private val NovelAccentSoft: Color @Composable get() = rememberMangaThemeColors().accent
private val NovelOnAccent: Color @Composable get() = rememberMangaThemeColors().onAccent

/**
 * Clean, focused Novel Home Hub.
 *
 * - Uses [rememberMangaThemeColors] so zero purple accents or gradients appear.
 * - Does NOT display novel catalog feeds or inline provider lists directly on the home screen.
 * - Selecting any novel provider in the Sources picker opens the dedicated
 *   [MangaProviderBrowseScreen] (Popular, Latest, Search, and paginated listing).
 */
@Composable
fun NovelCatalogScreen(
    onOpenNovelSources: () -> Unit,
    onOpenNovel: (MangaSummary) -> Unit,
    onContinueChapter: (extensionId: String, sourceId: String, novelUrl: String, chapterUrl: String) -> Unit,
    onOpenProvider: (sourceId: String, sourceName: String) -> Unit = { _, _ -> },
    includeStatusBarPadding: Boolean = true,
    showTopHeader: Boolean = true,
    providerPickerNonce: Int = 0,
    viewModel: NovelCatalogViewModel = hiltViewModel()
) {
    val colors = rememberMangaThemeColors()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showProviderSheet by remember { mutableStateOf(false) }
    var webViewSolverUrl by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(providerPickerNonce) {
        if (providerPickerNonce > 0) {
            showProviderSheet = true
        }
    }

    val activeWebViewUrl = remember(state.selectedSourceId, state.installedNovelPlugins, state.error) {
        val selectedPlugin = state.selectedSourceId?.let { sel ->
            state.installedNovelPlugins.firstOrNull { ext ->
                ext.id == sel || ext.sources.any { it.id == sel }
            }
        }
        val selectedBase = selectedPlugin?.sources
            ?.firstOrNull { it.baseUrl.startsWith("http", ignoreCase = true) }
            ?.baseUrl
            ?.trim()
        val fallbackBase = state.installedNovelPlugins
            .asSequence()
            .flatMap { it.sources.asSequence() }
            .map { it.baseUrl.trim() }
            .firstOrNull { it.startsWith("http", ignoreCase = true) }
        selectedBase ?: fallbackBase
    }

    val navClearance = kestrelNavClearance()
    val hasPlugins = state.installedNovelPlugins.isNotEmpty()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(if (includeStatusBarPadding) Modifier.statusBarsPadding() else Modifier)
                .padding(horizontal = 20.dp)
                .padding(bottom = navClearance + 24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(colors.surfaceLow)
                    .border(1.dp, colors.borderSubtle, RoundedCornerShape(22.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.MenuBook,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(34.dp)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "Light & Web Novels",
                color = colors.textPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = if (hasPlugins) {
                    "Choose a provider from Sources to browse Popular, Latest, or Search novels."
                } else {
                    "Install a novel plugin in Settings to start browsing and reading."
                },
                color = colors.textSecondary,
                fontSize = 13.5.sp,
                lineHeight = 20.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.accent)
                    .clickable {
                        if (hasPlugins) {
                            showProviderSheet = true
                        } else {
                            onOpenNovelSources()
                        }
                    }
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Extension,
                    contentDescription = null,
                    tint = colors.onAccent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (hasPlugins) "Browse Novel Providers" else "Install Novel Sources",
                    color = colors.onAccent,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            if (hasPlugins) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surfaceLow)
                        .border(1.dp, colors.borderSubtle, RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenNovelSources)
                        .padding(horizontal = 18.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Tune,
                        contentDescription = null,
                        tint = colors.textPrimary,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Manage Novel Sources",
                        color = colors.textPrimary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        if (showProviderSheet) {
            NovelProviderSelectorSheet(
                plugins = state.installedNovelPlugins,
                selectedSourceId = state.selectedSourceId,
                onSelectProvider = { sourceId, sourceName ->
                    showProviderSheet = false
                    onOpenProvider(sourceId, sourceName)
                },
                onOpenWebView = activeWebViewUrl?.let { url ->
                    {
                        showProviderSheet = false
                        webViewSolverUrl = url
                    }
                },
                onManageSources = {
                    showProviderSheet = false
                    onOpenNovelSources()
                },
                onDismiss = { showProviderSheet = false }
            )
        }

        webViewSolverUrl?.let { targetUrl ->
            NovelWebViewSolverDialog(
                initialUrl = targetUrl,
                onDismiss = { webViewSolverUrl = null },
                onDoneAndReload = {
                    webViewSolverUrl = null
                    viewModel.refresh()
                }
            )
        }
    }
}

@Composable
private fun NovelWebViewSolverDialog(
    initialUrl: String,
    onDoneAndReload: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = rememberMangaThemeColors()
    var currentUrl by remember(initialUrl) { mutableStateOf(initialUrl) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    fun syncCookiesAndUa(view: WebView?, loadedUrl: String? = null) {
        val ua = runCatching { view?.settings?.userAgentString }.getOrNull()
        if (!ua.isNullOrBlank()) {
            KestrelCookieJar.defaultWebViewUserAgent = ua
        }
        val target = loadedUrl?.takeIf { it.startsWith("http", ignoreCase = true) } ?: currentUrl
        KestrelCookieJar.syncFromWebView(target, ua)
        if (target != initialUrl) {
            KestrelCookieJar.syncFromWebView(initialUrl, ua)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                syncCookiesAndUa(webViewRef)
                webViewRef?.stopLoading()
                webViewRef?.destroy()
                webViewRef = null
            }
        }
    }

    Dialog(
        onDismissRequest = {
            syncCookiesAndUa(webViewRef)
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.canvas)
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surfaceLow)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = {
                        syncCookiesAndUa(webViewRef)
                        onDismiss()
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close WebView",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Verify in WebView",
                        color = colors.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                    Text(
                        text = currentUrl,
                        color = colors.textSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = { webViewRef?.reload() },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = "Reload",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = "Done",
                    color = NovelOnAccent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(NovelAccentSoft)
                        .clickable {
                            syncCookiesAndUa(webViewRef)
                            onDoneAndReload()
                        }
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
            HorizontalDivider(color = colors.borderSubtle, thickness = 0.8.dp)
            AndroidView(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                factory = { ctx ->
                    val cm = runCatching { CookieManager.getInstance() }.getOrNull()
                    runCatching { cm?.setAcceptCookie(true) }
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.databaseEnabled = true
                        settings.loadsImagesAutomatically = true
                        settings.useWideViewPort = true
                        settings.loadWithOverviewMode = true
                        settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                        runCatching { cm?.setAcceptThirdPartyCookies(this, true) }
                        webViewClient = object : WebViewClient() {
                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                if (!url.isNullOrBlank()) {
                                    currentUrl = url
                                }
                                syncCookiesAndUa(view, url)
                            }
                        }
                        webViewRef = this
                        loadUrl(initialUrl)
                    }
                }
            )
        }
    }
}

@Composable
private fun NovelProviderSelectorSheet(
    plugins: List<MangaExtensionMetadata>,
    selectedSourceId: String?,
    onSelectProvider: (sourceId: String, sourceName: String) -> Unit,
    onManageSources: () -> Unit,
    onOpenWebView: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val colors = rememberMangaThemeColors()
    var filterQuery by remember { mutableStateOf("") }
    val filteredPlugins = remember(plugins, filterQuery) {
        val q = filterQuery.trim().lowercase(Locale.US)
        if (q.isEmpty()) plugins
        else plugins.filter {
            it.name.lowercase(Locale.US).contains(q) ||
                it.lang.lowercase(Locale.US).contains(q) ||
                it.pluginKind.badge.lowercase(Locale.US).contains(q)
        }
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(colors.surface)
                .border(1.dp, colors.borderSubtle, RoundedCornerShape(22.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Novel Providers",
                        color = colors.textPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${plugins.size} installed novel source${if (plugins.size == 1) "" else "s"}",
                        color = colors.textSecondary,
                        fontSize = 12.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceLow)
                        .border(1.dp, colors.borderSubtle, CircleShape)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (plugins.size > 5) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.surfaceLow)
                        .border(1.dp, colors.borderSubtle, RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        tint = colors.textMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    BasicTextField(
                        value = filterQuery,
                        onValueChange = { filterQuery = it },
                        singleLine = true,
                        textStyle = TextStyle(color = colors.textPrimary, fontSize = 13.5.sp),
                        cursorBrush = SolidColor(NovelAccentBright),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            if (filterQuery.isEmpty()) {
                                Text(
                                    text = "Filter novel providers...",
                                    color = colors.textMuted,
                                    fontSize = 13.5.sp
                                )
                            }
                            inner()
                        }
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(filteredPlugins, key = { it.id }) { ext ->
                    val isSelected = selectedSourceId == ext.id ||
                        ext.sources.any { it.id == selectedSourceId }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isSelected) NovelAccent.copy(alpha = 0.18f)
                                else colors.surfaceLow
                            )
                            .border(
                                1.dp,
                                if (isSelected) NovelAccentBright.copy(alpha = 0.55f) else colors.borderSubtle,
                                RoundedCornerShape(14.dp)
                            )
                            .clickable {
                                val resolvedId = ext.sources.firstOrNull()?.id?.ifBlank { ext.id } ?: ext.id
                                onSelectProvider(resolvedId, ext.name)
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = ext.name,
                                    color = colors.textPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (ext.lang.isNotBlank()) {
                                    Text(
                                        text = ext.lang.uppercase(Locale.US),
                                        color = colors.textMuted,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            Text(
                                text = ext.pluginKind.badge,
                                color = if (isSelected) NovelAccentBright else colors.textSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = NovelAccentBright,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            if (onOpenWebView != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.surfaceLow)
                        .border(1.dp, colors.borderSubtle, RoundedCornerShape(14.dp))
                        .clickable(onClick = onOpenWebView)
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Public,
                        contentDescription = null,
                        tint = colors.textPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Open Active Source in WebView",
                        color = colors.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(NovelAccent.copy(alpha = 0.16f))
                    .border(1.dp, NovelAccentBright.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                    .clickable(onClick = onManageSources)
                    .padding(vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Extension,
                    contentDescription = null,
                    tint = NovelAccentBright,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Manage Novel Sources",
                    color = NovelAccentBright,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun NovelDetailsScreen(
    onBack: () -> Unit,
    onReadChapter: (extensionId: String, sourceId: String, novelUrl: String, chapterUrl: String) -> Unit,
    viewModel: NovelDetailsViewModel = hiltViewModel()
) {
    val colors = rememberMangaThemeColors()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var synopsisExpanded by rememberSaveable { mutableStateOf(false) }
    var showUnreadOnly by rememberSaveable { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showContinueDropdown by remember { mutableStateOf(false) }
    var selectedDockTab by rememberSaveable { mutableIntStateOf(0) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
    ) {
        when {
            state.isLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = NovelAccent)
                }
            }
            state.details == null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = state.error ?: "Failed to load novel details",
                        color = colors.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(colors.surfaceLow)
                                .border(1.dp, colors.borderSubtle, CircleShape)
                                .clickable(onClick = onBack)
                                .padding(horizontal = 18.dp, vertical = 10.dp)
                        ) {
                            Text("Back", color = colors.textPrimary, fontSize = 13.sp)
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(NovelAccent)
                                .clickable { viewModel.load() }
                                .padding(horizontal = 18.dp, vertical = 10.dp)
                        ) {
                            Text("Retry", color = NovelOnAccent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
            else -> {
                val details = state.details!!
                val readIds = state.progress?.readChapterIds.orEmpty()
                val sortedChapters = remember(details.chapters, state.sortDescending) {
                    if (state.sortDescending) details.chapters.reversed() else details.chapters
                }
                val filteredChapters = remember(sortedChapters, showUnreadOnly, readIds) {
                    if (!showUnreadOnly) sortedChapters
                    else sortedChapters.filter { ch -> ch.id !in readIds && ch.url !in readIds }
                }
                val readCount = remember(details.chapters, readIds) {
                    details.chapters.count { it.id in readIds || it.url in readIds }
                }
                val totalChapters = details.chapters.size
                val overallProgressFraction = remember(readCount, totalChapters, state.progress) {
                    when {
                        totalChapters > 0 && readCount > 0 ->
                            (readCount.toFloat() / totalChapters.toFloat()).coerceIn(0f, 1f)
                        state.progress != null && state.progress!!.totalPages > 0 ->
                            ((state.progress!!.lastPageRead + 1).toFloat() / state.progress!!.totalPages.toFloat()).coerceIn(0f, 1f)
                        else -> 0f
                    }
                }
                val overallPercent = (overallProgressFraction * 100f).roundToInt()

                val resumeChapter = remember(details.chapters, state.progress) {
                    val lastId = state.progress?.lastChapterId
                    details.chapters.firstOrNull { it.id == lastId }
                        ?: details.chapters.firstOrNull { it.id !in readIds && it.url !in readIds }
                        ?: details.chapters.firstOrNull()
                }
                val firstChapter = remember(details.chapters) { details.chapters.firstOrNull() }
                val latestChapter = remember(details.chapters) { details.chapters.lastOrNull() }
                val estimatedMinutesLeft = remember(totalChapters, readCount) {
                    ((totalChapters - readCount).coerceAtLeast(0)) * 5
                }
                val accentBlue = EditorialBlueAccent

                EditorialDetailBackdrop(
                    coverUrl = details.summary.coverUrl,
                    headers = details.summary.coverHeaders
                )

                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 148.dp)
                ) {
                    // 1. Top Floating Action Bar
                    item(key = "novel_top_bar") {
                        EditorialDetailTopBar(
                            onBack = onBack,
                            onShare = {
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, details.summary.title)
                                    putExtra(Intent.EXTRA_TEXT, "${details.summary.title}\n${details.summary.url}")
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Share novel"))
                            },
                            secondaryIcon = Icons.Outlined.Refresh,
                            secondaryContentDescription = "Refresh novel",
                            onSecondaryClick = { viewModel.load() },
                            overflowExpanded = showOverflowMenu,
                            onOverflowExpandedChange = { showOverflowMenu = it },
                            overflowContent = {
                                DropdownMenuItem(
                                    text = { Text("Refresh chapters") },
                                    leadingIcon = { Icon(Icons.Outlined.Refresh, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        viewModel.load()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (state.sortDescending) "Sort oldest first" else "Sort newest first") },
                                    leadingIcon = { Icon(Icons.Outlined.SwapVert, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        viewModel.toggleChapterSort()
                                    }
                                )
                            }
                        )
                    }

                    // 2. Hero Identity Section (Cover + Title + Source/Tracking Pills + Quick Actions)
                    item(key = "novel_hero") {
                        EditorialDetailHero(
                            title = details.summary.title,
                            coverUrl = details.summary.coverUrl,
                            coverHeaders = details.summary.coverHeaders,
                            formatBadge = "NOVEL",
                            rating = details.summary.rating,
                            sourceName = details.summary.sourceName,
                            trackingLabel = if (state.progress?.lastChapterId != null) {
                                "Reading • $overallPercent%"
                            } else {
                                "Light Novel"
                            },
                            isFavorite = details.isFavorite,
                            statusPillLabel = when {
                                details.isFavorite && state.progress?.lastChapterId != null -> "Reading"
                                details.isFavorite -> "In Library"
                                else -> "Add"
                            },
                            onSourceClick = { viewModel.load() },
                            onTrackingClick = {
                                scope.launch { listState.animateScrollToItem(3) }
                            },
                            onJumpToChapters = {
                                selectedDockTab = 0
                                scope.launch { listState.animateScrollToItem(5) }
                            },
                            onToggleFavorite = { viewModel.toggleFavorite() }
                        )
                    }

                    // 3. Full-Width "Continue reading" CTA + Chapter Jump Dropdown
                    if (resumeChapter != null) {
                        item(key = "novel_cta") {
                            EditorialContinueCtaRow(
                                isResuming = state.progress?.lastChapterId != null,
                                chapterLabel = resumeChapter.name,
                                onPrimaryClick = {
                                    onReadChapter(
                                        viewModel.extensionId,
                                        viewModel.sourceId,
                                        viewModel.novelUrl,
                                        resumeChapter.url
                                    )
                                },
                                dropdownExpanded = showContinueDropdown,
                                onDropdownExpandedChange = { showContinueDropdown = it },
                                dropdownContent = {
                                    if (firstChapter != null) {
                                        DropdownMenuItem(
                                            text = { Text("First chapter (${firstChapter.name})") },
                                            onClick = {
                                                showContinueDropdown = false
                                                onReadChapter(
                                                    viewModel.extensionId,
                                                    viewModel.sourceId,
                                                    viewModel.novelUrl,
                                                    firstChapter.url
                                                )
                                            }
                                        )
                                    }
                                    if (latestChapter != null) {
                                        DropdownMenuItem(
                                            text = { Text("Latest chapter (${latestChapter.name})") },
                                            onClick = {
                                                showContinueDropdown = false
                                                onReadChapter(
                                                    viewModel.extensionId,
                                                    viewModel.sourceId,
                                                    viewModel.novelUrl,
                                                    latestChapter.url
                                                )
                                            }
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text(if (state.sortDescending) "Sort oldest first" else "Sort newest first") },
                                        onClick = {
                                            showContinueDropdown = false
                                            viewModel.toggleChapterSort()
                                        }
                                    )
                                }
                            )
                        }
                    }

                    // 4. Frosted Metadata & Progress Card
                    item(key = "novel_metadata_card") {
                        val authorText = details.summary.author?.takeIf { it.isNotBlank() }
                            ?: details.artist?.takeIf { it.isNotBlank() }
                            ?: "Unknown author"
                        val statusText = details.summary.status?.takeIf { it.isNotBlank() } ?: "Ongoing"
                        val timeText = if (estimatedMinutesLeft > 0) {
                            "About $estimatedMinutesLeft min left"
                        } else {
                            details.summary.sourceName
                        }
                        EditorialMetadataProgressCard(
                            author = authorText,
                            status = statusText,
                            formatLabel = "Novel",
                            chapterRatio = "$readCount/$totalChapters",
                            secondaryMetaIcon = Icons.Outlined.Schedule,
                            secondaryMetaLabel = timeText,
                            progressFraction = overallProgressFraction,
                            progressPercent = overallPercent,
                            onChaptersRatioClick = {
                                selectedDockTab = 0
                                scope.launch { listState.animateScrollToItem(5) }
                            }
                        )
                    }

                    // 5. Expandable Description Card + Genre Chips
                    item(key = "novel_description_card") {
                        EditorialDescriptionCard(
                            description = details.description ?: details.summary.description,
                            genres = details.genres,
                            expanded = synopsisExpanded,
                            onToggleExpand = { synopsisExpanded = !synopsisExpanded }
                        )
                    }

                    // 6. Clean Chapters Card Header
                    item(key = "novel_chapters_header") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .padding(top = 12.dp)
                                .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                                .background(colors.surfaceLow)
                                .border(
                                    width = 1.dp,
                                    color = colors.borderSubtle,
                                    shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
                                )
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Chapters",
                                        color = colors.textPrimary,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(colors.surface)
                                            .padding(horizontal = 9.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "${filteredChapters.size}",
                                            color = colors.textSecondary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { viewModel.toggleChapterSort() },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.SwapVert,
                                        contentDescription = "Sort Chapters",
                                        tint = accentBlue,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (!showUnreadOnly) accentBlue else colors.surface)
                                        .border(
                                            1.dp,
                                            if (!showUnreadOnly) accentBlue else colors.borderSubtle,
                                            CircleShape
                                        )
                                        .clickable { showUnreadOnly = false }
                                        .padding(horizontal = 12.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = "All",
                                        color = if (!showUnreadOnly) Color.White else colors.textSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (showUnreadOnly) accentBlue else colors.surface)
                                        .border(
                                            1.dp,
                                            if (showUnreadOnly) accentBlue else colors.borderSubtle,
                                            CircleShape
                                        )
                                        .clickable { showUnreadOnly = !showUnreadOnly }
                                        .padding(horizontal = 12.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = "Unread",
                                        color = if (showUnreadOnly) Color.White else colors.textSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }

                    if (filteredChapters.isEmpty()) {
                        item(key = "novel_chapters_empty") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .clip(RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp))
                                    .background(colors.surfaceLow)
                                    .border(
                                        1.dp,
                                        colors.borderSubtle,
                                        RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp)
                                    )
                                    .padding(28.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No chapters available",
                                    color = colors.textSecondary,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    } else {
                        items(
                            count = filteredChapters.size,
                            key = { i -> filteredChapters[i].id }
                        ) { i ->
                            val chapter = filteredChapters[i]
                            val isLast = i == filteredChapters.lastIndex
                            val isRead = chapter.id in readIds || chapter.url in readIds
                            val isCurrent = chapter.id == state.progress?.lastChapterId
                            val dateLabel = remember(chapter.dateUploadEpochMs) {
                                if (chapter.dateUploadEpochMs > 0L) {
                                    SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date(chapter.dateUploadEpochMs))
                                } else null
                            }
                            val rowShape = if (isLast) {
                                RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp)
                            } else {
                                RoundedCornerShape(0.dp)
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .clip(rowShape)
                                    .background(colors.surfaceLow)
                                    .border(0.5.dp, colors.borderSubtle.copy(alpha = 0.55f), rowShape)
                                    .clickable {
                                        onReadChapter(
                                            viewModel.extensionId,
                                            viewModel.sourceId,
                                            viewModel.novelUrl,
                                            chapter.url
                                        )
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = chapter.name,
                                            color = when {
                                                isCurrent -> accentBlue
                                                isRead -> colors.textMuted
                                                else -> colors.textPrimary
                                            },
                                            fontSize = 15.sp,
                                            fontWeight = if (isRead && !isCurrent) FontWeight.Normal else FontWeight.SemiBold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (dateLabel != null) {
                                            Text(
                                                text = dateLabel,
                                                color = colors.textMuted,
                                                fontSize = 12.sp
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    when {
                                        isCurrent -> {
                                            Text(
                                                text = if (overallPercent > 0) "$overallPercent%" else "Reading",
                                                color = accentBlue,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        isRead -> {
                                            Text(
                                                text = "Read",
                                                color = colors.textMuted,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                                if (!isLast) {
                                    HorizontalDivider(
                                        color = colors.borderSubtle.copy(alpha = 0.6f),
                                        thickness = 0.6.dp,
                                        modifier = Modifier.padding(horizontal = 16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom Floating Dock matching Manga Detail screen
                EditorialFloatingBottomDock(
                    selectedTab = selectedDockTab,
                    onSelectTab = { tab ->
                        selectedDockTab = tab
                        scope.launch {
                            when (tab) {
                                0 -> listState.animateScrollToItem(5)
                                1 -> listState.animateScrollToItem(0)
                                else -> listState.animateScrollToItem(4)
                            }
                        }
                    },
                    continueLabel = if (state.progress?.lastChapterId != null) "Continue" else "Read",
                    canContinue = resumeChapter != null,
                    onContinueClick = {
                        resumeChapter?.let { ch ->
                            onReadChapter(
                                viewModel.extensionId,
                                viewModel.sourceId,
                                viewModel.novelUrl,
                                ch.url
                            )
                        }
                    },
                    onContinueMenuClick = { showContinueDropdown = true },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }
}
