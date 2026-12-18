// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.player

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect
import android.graphics.Typeface
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.PixelCopy
import android.view.SurfaceView
import android.view.TextureView
import android.view.View
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import androidx.media3.common.text.CueGroup
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaSession
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import com.kestrel.core.designsystem.KestrelTheme
import com.kestrel.core.preferences.CaptionEdgeStyle
import com.kestrel.core.preferences.CaptionTypeface
import com.kestrel.core.preferences.CinemaConsoleConfig
import com.kestrel.core.preferences.CinemaOrientationLock
import com.kestrel.core.preferences.CinemaTonePalette
import com.kestrel.core.preferences.KestrelAtelierStore
import com.kestrel.core.preferences.rememberCinemaConsoleConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.coroutines.resume

/**
 * Non-intrusive runtime host around Kestrel's native [PlayerScreen].
 *
 * All quick controls (Burst Jump, Frame Fit, SuperScale FX, Tone Grading, Live Caption Translate,
 * Smart Auto-Skip, Edge Gestures) live cleanly inside Kestrel's Player -> More drawer tab —
 * ZERO floating pills over the video and ZERO full-screen touch-stealing gesture overlays!
 */
@OptIn(UnstableApi::class)
@Composable
fun KestrelStudioPlayerScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PlayerViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val rootView = LocalView.current
    val activity = remember(context) { context.findHostingActivity() }
    val config = rememberCinemaConsoleConfig()
    val atelier by KestrelAtelierStore.state.collectAsStateWithLifecycle()
    val deck = atelier.cinemaDeck
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val themeAccent = KestrelTheme.colors.accent

    // 1. External Player Handoff
    var handedOffExternal by remember { mutableStateOf(false) }
    LaunchedEffect(config.handoffExternalApp, uiState.session?.selectedSource?.url) {
        val session = uiState.session ?: return@LaunchedEffect
        if (config.handoffExternalApp && !handedOffExternal) {
            handedOffExternal = true
            val title = session.selectedEpisode?.let { "${session.details.title} - ${it.name}" }
                ?: session.details.title
            KestrelDecoderCompat.openExternalPlayer(context, session.selectedSource, title)
            onBack()
        }
    }
    if (handedOffExternal) return

    // 2. Screen Orientation Lock
    DisposableEffect(activity, config.screenLockMode) {
        if (activity != null) {
            activity.requestedOrientation = when (config.screenLockMode) {
                CinemaOrientationLock.SMART_LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                CinemaOrientationLock.FULL_SENSOR -> ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
                CinemaOrientationLock.LANDSCAPE_PRIMARY -> ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                CinemaOrientationLock.LANDSCAPE_FLIPPED -> ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE
                CinemaOrientationLock.VERTICAL_LOCK -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            }
        }
        onDispose { }
    }

    var attachedPlayerView by remember { mutableStateOf<PlayerView?>(null) }
    var attachedPlayer by remember { mutableStateOf<Player?>(null) }
    var activeTranslatedCue by remember { mutableStateOf("") }
    var undoSkipLabel by remember { mutableStateOf<String?>(null) }
    var undoSkipTargetMs by remember { mutableLongStateOf(-1L) }
    val skippedSegmentIds = remember(uiState.session?.selectedEpisode?.id, uiState.session?.selectedSource?.url) {
        mutableSetOf<String>()
    }

    // 3. Locate live ExoPlayer & PlayerView and apply Base Tempo, Tone Palette & Caption Styles
    LaunchedEffect(
        rootView,
        uiState.session?.selectedSource?.url,
        config.tonePalette,
        config.superScalePackInstalled,
        config.captionTypeface,
        config.captionSizeSp,
        config.captionEdgeStyle,
        config.captionEdgeWidth,
        config.captionTextColorHex,
        config.captionEdgeColorHex,
        config.captionBackdropColorHex,
        config.captionOpacity,
        config.captionBottomOffsetDp,
        config.enhancedStyledCaptions,
        config.liveCaptionTranslate
    ) {
        var applied = false
        for (attempt in 0 until 20) {
            val pv = findPlayerViewInTree(rootView)
            val player = pv?.player
            if (pv != null && player != null) {
                attachedPlayerView = pv
                attachedPlayer = player
                applyCaptionAppearance(pv, config)
                applyTonePaletteRenderEffect(pv, config.tonePalette)
                if (!applied && kotlin.math.abs(config.baseTempo - 1.0f) > 0.01f) {
                    player.setPlaybackSpeed(config.baseTempo)
                }
                applied = true
            }
            delay(400L)
        }
    }

    // 4. Preferred Caption Track Language
    LaunchedEffect(attachedPlayer, config.preferredCaptionLang) {
        val player = attachedPlayer ?: return@LaunchedEffect
        val params = player.trackSelectionParameters.buildUpon()
        if (config.preferredCaptionLang == "none") {
            params.setPreferredTextLanguages()
        } else {
            params.setPreferredTextLanguages(config.preferredCaptionLang)
        }
        player.trackSelectionParameters = params.build()
    }

    // 5. Media3 MediaSession for Bluetooth headsets & lockscreen transport controls
    DisposableEffect(attachedPlayer, config.headsetMediaSession) {
        var session: MediaSession? = null
        val player = attachedPlayer
        if (config.headsetMediaSession && player != null) {
            session = runCatching {
                MediaSession.Builder(context, player)
                    .setId("kestrel_cinema_session_${System.identityHashCode(player)}")
                    .build()
            }.getOrNull()
        }
        onDispose {
            runCatching { session?.release() }
        }
    }

    // 6. Live Caption Localization (ML Kit on-device translation)
    DisposableEffect(attachedPlayer, config.liveCaptionTranslate, config.translateTargetLang) {
        val player = attachedPlayer
        if (!config.liveCaptionTranslate || player == null) {
            activeTranslatedCue = ""
            onDispose { }
        } else {
            val listener = object : Player.Listener {
                override fun onCues(cueGroup: CueGroup) {
                    val raw = cueGroup.cues
                        .mapNotNull { it.text?.toString()?.trim() }
                        .filter { it.isNotEmpty() }
                        .joinToString("\n")
                    if (raw.isEmpty()) {
                        activeTranslatedCue = ""
                    } else {
                        scope.launch {
                            val translated = translateCaptionLine(raw, config.translateTargetLang)
                            activeTranslatedCue = translated
                        }
                    }
                }
            }
            player.addListener(listener)
            onDispose {
                player.removeListener(listener)
                activeTranslatedCue = ""
            }
        }
    }

    // 7. Smart Segment Auto-Skip (OP / ED / Recap / Bypass Once Per Session — synced with Playback HUD Studio)
    val effectiveSmartSkip = config.smartBypassEnabled || deck.smartChapterSkip
    val effectiveAutoOp = config.autoBypassOpening || deck.autoSkipOpening
    val effectiveAutoEd = config.autoBypassEnding || deck.autoSkipEnding
    val effectiveAutoRecap = config.autoBypassRecap || deck.autoSkipRecap
    val effectiveOncePerRun = config.bypassOncePerRun || deck.skipOncePerEpisode

    LaunchedEffect(
        attachedPlayer,
        uiState.skipSegments,
        effectiveSmartSkip,
        effectiveAutoOp,
        effectiveAutoEd,
        effectiveAutoRecap,
        effectiveOncePerRun
    ) {
        val player = attachedPlayer ?: return@LaunchedEffect
        if (!effectiveSmartSkip) return@LaunchedEffect
        while (true) {
            delay(500L)
            val pos = player.currentPosition
            val hit = uiState.skipSegments.firstOrNull { seg ->
                pos in seg.startMs until (seg.endMs - 800L)
            }
            if (hit != null) {
                val shouldAutoSkip = when (hit.type) {
                    SkipSegmentType.INTRO -> effectiveAutoOp
                    SkipSegmentType.OUTRO, SkipSegmentType.CREDITS -> effectiveAutoEd
                    SkipSegmentType.RECAP -> effectiveAutoRecap
                }
                val segKey = "${hit.type.name}_${hit.startMs}"
                val alreadySkipped = segKey in skippedSegmentIds
                if (shouldAutoSkip && (!effectiveOncePerRun || !alreadySkipped)) {
                    skippedSegmentIds.add(segKey)
                    undoSkipTargetMs = pos
                    undoSkipLabel = "Skipped ${hit.type.defaultLabel}"
                    player.seekTo(hit.endMs)
                    delay(4_000L)
                    undoSkipLabel = null
                }
            }
        }
    }

    // 8. Capture Exit Frame on Dispose
    DisposableEffect(config.captureExitFrame, uiState.session?.details?.id) {
        onDispose {
            if (config.captureExitFrame) {
                val pv = attachedPlayerView
                val mediaId = uiState.session?.details?.id?.ifBlank { "last" } ?: "last"
                if (pv != null) {
                    captureLastFrameSnapshot(context, pv, mediaId)
                }
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Kestrel's native PlayerScreen untouched on screen — 100% responsive & scrollable
        PlayerScreen(
            onBack = onBack,
            viewModel = viewModel
        )

        // Small Auto-Skip Undo chip (shown ONLY for 4s immediately after an automatic skip)
        AnimatedVisibility(
            visible = undoSkipLabel != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 20.dp, bottom = 84.dp)
        ) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0xDD14171D))
                    .border(1.dp, themeAccent, CircleShape)
                    .clickable {
                        if (undoSkipTargetMs >= 0L) {
                            attachedPlayer?.seekTo(undoSkipTargetMs)
                        }
                        undoSkipLabel = null
                    }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(undoSkipLabel.orEmpty(), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Text("Undo", color = themeAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Non-blocking Live ML Kit Translated Caption display
        if (config.liveCaptionTranslate && activeTranslatedCue.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 24.dp, vertical = config.captionBottomOffsetDp.coerceIn(8, 64).dp)
            ) {
                if (config.captionCrossfade) {
                    AnimatedContent(
                        targetState = activeTranslatedCue,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "kestrel_live_caption_dissolve"
                    ) { cueText ->
                        StyledTranslatedCaptionBox(cueText, config)
                    }
                } else {
                    StyledTranslatedCaptionBox(activeTranslatedCue, config)
                }
            }
        }
    }
}

@Composable
private fun StyledTranslatedCaptionBox(text: String, config: CinemaConsoleConfig) {
    val family = when (config.captionTypeface) {
        CaptionTypeface.ROUNDED_CLEAN -> FontFamily.SansSerif
        CaptionTypeface.EDITORIAL_SANS -> FontFamily.Default
        CaptionTypeface.CINEMA_SERIF -> FontFamily.Serif
        CaptionTypeface.MONO_TIMECODE -> FontFamily.Monospace
        CaptionTypeface.BOLD_THEATER -> FontFamily.SansSerif
    }
    val shadow = if (config.captionEdgeStyle == CaptionEdgeStyle.NONE) {
        null
    } else {
        Shadow(
            color = Color(config.captionEdgeColorHex),
            offset = Offset(config.captionEdgeWidth, config.captionEdgeWidth),
            blurRadius = (config.captionEdgeWidth * 2.2f).coerceAtLeast(1f)
        )
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(config.captionBackdropColorHex).copy(alpha = 0.55f * config.captionOpacity))
            .padding(horizontal = 12.dp, vertical = 5.dp)
    ) {
        Text(
            text = text,
            textAlign = TextAlign.Center,
            style = TextStyle(
                color = Color(config.captionTextColorHex).copy(alpha = config.captionOpacity),
                fontFamily = family,
                fontSize = config.captionSizeSp.sp,
                fontWeight = if (config.captionTypeface == CaptionTypeface.BOLD_THEATER) FontWeight.ExtraBold else FontWeight.SemiBold,
                shadow = shadow
            )
        )
    }
}

@OptIn(UnstableApi::class)
private fun applyCaptionAppearance(pv: PlayerView, config: CinemaConsoleConfig) {
    val subView = pv.subtitleView ?: return
    subView.visibility = if (config.liveCaptionTranslate) View.INVISIBLE else View.VISIBLE
    subView.setApplyEmbeddedStyles(config.enhancedStyledCaptions)
    subView.setApplyEmbeddedFontSizes(config.enhancedStyledCaptions)
    subView.setFixedTextSize(TypedValue.COMPLEX_UNIT_SP, config.captionSizeSp)
    subView.setBottomPaddingFraction((config.captionBottomOffsetDp / 240f).coerceIn(0.02f, 0.30f))

    val alphaByte = (config.captionOpacity * 255f).toInt().coerceIn(25, 255)
    val fgColor = (alphaByte shl 24) or (config.captionTextColorHex.toInt() and 0x00FFFFFF)
    val bgAlpha = (alphaByte * 0.55f).toInt().coerceIn(0, 255)
    val bgColor = (bgAlpha shl 24) or (config.captionBackdropColorHex.toInt() and 0x00FFFFFF)
    val edgeColor = (alphaByte shl 24) or (config.captionEdgeColorHex.toInt() and 0x00FFFFFF)
    val edgeType = when (config.captionEdgeStyle) {
        CaptionEdgeStyle.NONE -> CaptionStyleCompat.EDGE_TYPE_NONE
        CaptionEdgeStyle.STROKE_OUTLINE -> CaptionStyleCompat.EDGE_TYPE_OUTLINE
        CaptionEdgeStyle.DROP_SHADOW -> CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW
        CaptionEdgeStyle.RAISED_BEVEL -> CaptionStyleCompat.EDGE_TYPE_RAISED
        CaptionEdgeStyle.DEPRESSED_BEVEL -> CaptionStyleCompat.EDGE_TYPE_DEPRESSED
    }
    val typeface = when (config.captionTypeface) {
        CaptionTypeface.ROUNDED_CLEAN -> Typeface.SANS_SERIF
        CaptionTypeface.EDITORIAL_SANS -> Typeface.DEFAULT
        CaptionTypeface.CINEMA_SERIF -> Typeface.SERIF
        CaptionTypeface.MONO_TIMECODE -> Typeface.MONOSPACE
        CaptionTypeface.BOLD_THEATER -> Typeface.DEFAULT_BOLD
    }
    subView.setStyle(
        CaptionStyleCompat(
            fgColor,
            bgColor,
            android.graphics.Color.TRANSPARENT,
            edgeType,
            edgeColor,
            typeface
        )
    )
}

@OptIn(UnstableApi::class)
private fun applyTonePaletteRenderEffect(pv: PlayerView, palette: CinemaTonePalette) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    val surface = pv.videoSurfaceView ?: return
    if (palette == CinemaTonePalette.TRUE_NEUTRAL) {
        surface.setRenderEffect(null)
        return
    }
    val satMatrix = ColorMatrix().apply { setSaturation(palette.saturation) }
    val c = palette.contrast
    val b = palette.brightness.toFloat() * 1.4f
    val t = (-0.5f * c + 0.5f) * 255f + b
    val toneMatrix = ColorMatrix(
        floatArrayOf(
            c * palette.redGain, 0f, 0f, 0f, t,
            0f, c * palette.greenGain, 0f, 0f, t,
            0f, 0f, c * palette.blueGain, 0f, t,
            0f, 0f, 0f, 1f, 0f
        )
    )
    toneMatrix.preConcat(satMatrix)
    surface.setRenderEffect(RenderEffect.createColorFilterEffect(ColorMatrixColorFilter(toneMatrix)))
}

@OptIn(UnstableApi::class)
private fun captureLastFrameSnapshot(context: Context, pv: PlayerView, mediaId: String) {
    val dir = File(context.filesDir, "kestrel_last_frames").apply { mkdirs() }
    val outFile = File(dir, "${mediaId.hashCode()}.jpg")
    val surface = pv.videoSurfaceView ?: return
    when {
        surface is TextureView -> {
            val bmp = surface.bitmap ?: return
            runCatching {
                FileOutputStream(outFile).use { bmp.compress(Bitmap.CompressFormat.JPEG, 85, it) }
            }
        }
        surface is SurfaceView && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N -> {
            val w = surface.width.coerceAtLeast(1)
            val h = surface.height.coerceAtLeast(1)
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            runCatching {
                PixelCopy.request(
                    surface,
                    bmp,
                    { code ->
                        if (code == PixelCopy.SUCCESS) {
                            runCatching {
                                FileOutputStream(outFile).use { bmp.compress(Bitmap.CompressFormat.JPEG, 85, it) }
                            }
                        }
                        bmp.recycle()
                    },
                    Handler(Looper.getMainLooper())
                )
            }
        }
    }
}

private suspend fun translateCaptionLine(text: String, targetCode: String): String = withContext(Dispatchers.IO) {
    val targetLang = mapIsoToMlKit(targetCode) ?: return@withContext text
    val detectedTag = suspendCancellableCoroutine<String?> { cont ->
        LanguageIdentification.getClient()
            .identifyLanguage(text)
            .addOnSuccessListener { tag -> cont.resume(tag) }
            .addOnFailureListener { cont.resume(null) }
    }
    val sourceLang = mapIsoToMlKit(detectedTag ?: "en") ?: TranslateLanguage.ENGLISH
    if (sourceLang == targetLang) return@withContext text
    val opts = TranslatorOptions.Builder()
        .setSourceLanguage(sourceLang)
        .setTargetLanguage(targetLang)
        .build()
    val client = Translation.getClient(opts)
    try {
        val downloaded = suspendCancellableCoroutine<Boolean> { cont ->
            client.downloadModelIfNeeded()
                .addOnSuccessListener { cont.resume(true) }
                .addOnFailureListener { cont.resume(false) }
        }
        if (!downloaded) return@withContext text
        suspendCancellableCoroutine { cont ->
            client.translate(text)
                .addOnSuccessListener { out -> cont.resume(out.ifBlank { text }) }
                .addOnFailureListener { cont.resume(text) }
        }
    } finally {
        runCatching { client.close() }
    }
}

private fun mapIsoToMlKit(code: String): String? = when (code.lowercase(Locale.US).take(2)) {
    "en" -> TranslateLanguage.ENGLISH
    "bn" -> TranslateLanguage.BENGALI
    "hi" -> TranslateLanguage.HINDI
    "ja" -> TranslateLanguage.JAPANESE
    "ko" -> TranslateLanguage.KOREAN
    "es" -> TranslateLanguage.SPANISH
    "fr" -> TranslateLanguage.FRENCH
    "de" -> TranslateLanguage.GERMAN
    "ar" -> TranslateLanguage.ARABIC
    "pt" -> TranslateLanguage.PORTUGUESE
    "id" -> TranslateLanguage.INDONESIAN
    else -> TranslateLanguage.fromLanguageTag(code)
}

@OptIn(UnstableApi::class)
private fun findPlayerViewInTree(view: View): PlayerView? {
    if (view is PlayerView) return view
    if (view is ViewGroup) {
        for (i in 0 until view.childCount) {
            val found = findPlayerViewInTree(view.getChildAt(i))
            if (found != null) return found
        }
    }
    return null
}

private fun Context.findHostingActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}
