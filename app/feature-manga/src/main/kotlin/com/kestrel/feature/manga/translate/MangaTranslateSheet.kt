// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.manga.translate

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kestrel.feature.manga.rememberMangaThemeColors
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Full Hikari-ported Translation settings sheet for Kestrel's Manga & Novel readers.
 * Styled exclusively with [rememberMangaThemeColors] (zero purple accents or backgrounds).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MangaTranslateSheet(
    settings: MangaTranslateSettings,
    isNovel: Boolean = false,
    onUpdateSettings: (MangaTranslateSettings) -> Unit,
    onClearCache: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = rememberMangaThemeColors()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    val modelRev by MangaTranslateRuntime.modelRev().collectAsState()
    val ggufRev by LocalGgufRuntime.rev().collectAsState()

    var offlineModels by remember { mutableStateOf<List<OfflineLangModel>>(emptyList()) }
    var ggufStatuses by remember { mutableStateOf<List<GgufModelStatus>>(emptyList()) }
    var testStatus by remember { mutableStateOf<String?>(null) }
    var isTesting by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(modelRev, settings.engine) {
        if (settings.engine == MangaTranslateEngine.MLKIT) {
            offlineModels = runCatching { MangaTranslateRuntime.listOfflineModels() }.getOrDefault(emptyList())
        }
    }
    LaunchedEffect(ggufRev, settings.engine, settings.customGgufUrl) {
        if (settings.engine == MangaTranslateEngine.LOCAL_LLM) {
            ggufStatuses = LocalGgufRuntime.listStatuses(settings.customGgufUrl)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surfaceLow,
        contentColor = colors.textPrimary,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Translate,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Column {
                        Text(
                            text = if (isNovel) "Novel Translation" else "Manga Translation",
                            color = colors.textPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isNovel) "On-device & AI chapter translation" else "OCR bubble detection & live translation",
                            color = colors.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close",
                        tint = colors.textSecondary
                    )
                }
            }

            // Master Enable Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.surface)
                    .border(1.dp, if (settings.enabled) colors.accent.copy(alpha = 0.45f) else colors.borderSubtle, RoundedCornerShape(16.dp))
                    .clickable { onUpdateSettings(settings.copy(enabled = !settings.enabled)) }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isNovel) "Translate Chapters" else "Translate Pages",
                        color = colors.textPrimary,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (settings.enabled) {
                            "${settings.orig.label} -> ${settings.target.label} (${settings.engine.title})"
                        } else {
                            "Off — showing original text"
                        },
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Switch(
                    checked = settings.enabled,
                    onCheckedChange = { onUpdateSettings(settings.copy(enabled = it)) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = colors.onAccent,
                        checkedTrackColor = colors.accent,
                        uncheckedThumbColor = colors.textSecondary,
                        uncheckedTrackColor = colors.surfaceHigh
                    )
                )
            }

            // Original Language
            SectionLabel(text = "Original Language", color = colors.textSecondary)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MangaOrigLang.entries.forEach { lang ->
                    val selected = settings.orig == lang
                    TranslatePillChip(
                        label = lang.label,
                        selected = selected,
                        accent = colors.accent,
                        onAccent = colors.onAccent,
                        surface = colors.surface,
                        border = colors.borderSubtle,
                        textSecondary = colors.textSecondary,
                        onClick = { onUpdateSettings(settings.copy(orig = lang)) }
                    )
                }
            }

            // Target Language
            SectionLabel(text = "Translate To", color = colors.textSecondary)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MangaTargetLang.entries.forEach { lang ->
                    val selected = settings.target == lang
                    TranslatePillChip(
                        label = lang.label,
                        selected = selected,
                        accent = colors.accent,
                        onAccent = colors.onAccent,
                        surface = colors.surface,
                        border = colors.borderSubtle,
                        textSecondary = colors.textSecondary,
                        onClick = { onUpdateSettings(settings.copy(target = lang)) }
                    )
                }
            }

            HorizontalDivider(color = colors.borderSubtle)

            // Engine Selector
            SectionLabel(text = "Translation Engine", color = colors.textSecondary)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MangaTranslateEngine.entries.forEach { engine ->
                    val selected = settings.engine == engine
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) colors.accent.copy(alpha = 0.14f) else colors.surface)
                            .border(
                                1.dp,
                                if (selected) colors.accent.copy(alpha = 0.5f) else colors.borderSubtle,
                                RoundedCornerShape(14.dp)
                            )
                            .clickable { onUpdateSettings(settings.copy(engine = engine)) }
                            .padding(horizontal = 13.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = engine.title,
                                color = colors.textPrimary,
                                fontSize = 13.5.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                            )
                            Text(
                                text = engine.subtitle,
                                color = colors.textSecondary,
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (selected) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Engine-Specific Configuration
            when (settings.engine) {
                MangaTranslateEngine.MLKIT -> {
                    HorizontalDivider(color = colors.borderSubtle)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        SectionLabel(text = "Offline Language Packs", color = colors.textSecondary)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.accent.copy(alpha = 0.16f))
                                .border(1.dp, colors.accent.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                                .clickable {
                                    scope.launch {
                                        statusBanner = "Downloading JA/KO/ZH/EN + ${settings.target.label} packs..."
                                        val res = MangaTranslateRuntime.downloadMangaPack(settings.target.code)
                                        statusBanner = res.fold(
                                            onSuccess = { "Downloaded $it offline language packs" },
                                            onFailure = { "Pack download failed: ${it.message}" }
                                        )
                                        offlineModels = runCatching { MangaTranslateRuntime.listOfflineModels() }.getOrDefault(emptyList())
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "Download Manga Pack",
                                color = colors.accent,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    val featuredCodes = remember { setOf("en", "ja", "ko", "zh", "hi", "es", "fr", "ar", "id", "ru", "pt") }
                    val displayModels = remember(offlineModels, settings.target) {
                        offlineModels.filter { it.code in featuredCodes || it.code == settings.target.code || it.downloaded }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        displayModels.forEach { model ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.surface)
                                    .border(1.dp, colors.borderSubtle, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = model.label,
                                        color = colors.textPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = when {
                                            model.downloading -> "Downloading..."
                                            model.downloaded -> "Ready offline"
                                            else -> "Not downloaded (~30 MB)"
                                        },
                                        color = if (model.downloaded) colors.accent else colors.textSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                                when {
                                    model.downloading -> CircularProgressIndicator(
                                        color = colors.accent,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    model.downloaded -> IconButton(
                                        onClick = {
                                            scope.launch {
                                                MangaTranslateRuntime.deleteOfflineModel(model.code)
                                                offlineModels = MangaTranslateRuntime.listOfflineModels()
                                            }
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "Delete pack",
                                            tint = colors.textSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    else -> IconButton(
                                        onClick = {
                                            scope.launch {
                                                MangaTranslateRuntime.downloadOfflineModel(model.code)
                                                offlineModels = MangaTranslateRuntime.listOfflineModels()
                                            }
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Download,
                                            contentDescription = "Download pack",
                                            tint = colors.accent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                MangaTranslateEngine.LOCAL_LLM -> {
                    HorizontalDivider(color = colors.borderSubtle)
                    SectionLabel(text = "On-Device GGUF AI Models", color = colors.textSecondary)
                    if (!LocalGgufRuntime.isSupported64Bit()) {
                        Text(
                            text = "On-device GGUF models require a 64-bit (arm64-v8a) device.",
                            color = colors.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ggufStatuses.forEach { st ->
                            val isSelected = settings.localModelId == st.spec.id
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (isSelected) colors.accent.copy(alpha = 0.14f) else colors.surface)
                                    .border(
                                        1.dp,
                                        if (isSelected) colors.accent.copy(alpha = 0.5f) else colors.borderSubtle,
                                        RoundedCornerShape(14.dp)
                                    )
                                    .clickable {
                                        onUpdateSettings(settings.copy(localModelId = st.spec.id))
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = st.spec.name,
                                                color = colors.textPrimary,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = st.spec.sizeLabel,
                                                color = colors.textSecondary,
                                                fontSize = 11.sp
                                            )
                                        }
                                        Text(
                                            text = st.spec.subtitle,
                                            color = colors.textSecondary,
                                            fontSize = 11.5.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    when {
                                        st.downloading -> Text(
                                            text = "${(st.progress * 100f).roundToInt()}%",
                                            color = colors.accent,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        st.downloaded -> IconButton(
                                            onClick = {
                                                scope.launch {
                                                    LocalGgufRuntime.deleteModel(st.spec.id)
                                                }
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteOutline,
                                                contentDescription = "Delete model",
                                                tint = colors.textSecondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        else -> IconButton(
                                            onClick = {
                                                scope.launch {
                                                    val res = LocalGgufRuntime.downloadModel(st.spec.id)
                                                    if (res.isSuccess) {
                                                        onUpdateSettings(settings.copy(localModelId = st.spec.id))
                                                    } else {
                                                        statusBanner = "Download failed: ${res.exceptionOrNull()?.message}"
                                                    }
                                                }
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Download,
                                                contentDescription = "Download model",
                                                tint = colors.accent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                                if (st.downloading) {
                                    LinearProgressIndicator(
                                        progress = { st.progress.coerceIn(0f, 1f) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(4.dp)
                                            .clip(CircleShape),
                                        color = colors.accent,
                                        trackColor = colors.surfaceHigh
                                    )
                                }
                            }
                        }
                    }
                }

                else -> {
                    if (settings.engine.isAi) {
                        HorizontalDivider(color = colors.borderSubtle)
                        SectionLabel(text = "${settings.engine.title} Configuration", color = colors.textSecondary)

                        OutlinedTextField(
                            value = settings.activeKey(),
                            onValueChange = { onUpdateSettings(settings.withKey(it)) },
                            label = { Text("API Key") },
                            placeholder = { Text(MangaTranslateSettings.keyHintFor(settings.engine)) },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = colors.accent,
                                unfocusedBorderColor = colors.borderSubtle,
                                focusedLabelColor = colors.accent,
                                unfocusedLabelColor = colors.textSecondary,
                                focusedTextColor = colors.textPrimary,
                                unfocusedTextColor = colors.textPrimary
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (settings.engine == MangaTranslateEngine.CUSTOM) {
                            OutlinedTextField(
                                value = settings.customBaseUrl,
                                onValueChange = { onUpdateSettings(settings.copy(customBaseUrl = it)) },
                                label = { Text("Base URL (OpenAI-compatible)") },
                                placeholder = { Text("https://api.deepseek.com/v1") },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = colors.accent,
                                    unfocusedBorderColor = colors.borderSubtle,
                                    focusedLabelColor = colors.accent,
                                    unfocusedLabelColor = colors.textSecondary,
                                    focusedTextColor = colors.textPrimary,
                                    unfocusedTextColor = colors.textPrimary
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        val presets = remember(settings.engine) {
                            MangaTranslateSettings.modelPresetsFor(settings.engine)
                        }
                        if (presets.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                presets.forEach { preset ->
                                    TranslatePillChip(
                                        label = preset,
                                        selected = settings.activeModel() == preset,
                                        accent = colors.accent,
                                        onAccent = colors.onAccent,
                                        surface = colors.surface,
                                        border = colors.borderSubtle,
                                        textSecondary = colors.textSecondary,
                                        onClick = { onUpdateSettings(settings.withModel(preset)) }
                                    )
                                }
                            }
                        }

                        if (!isNovel && settings.engine.supportsVision) {
                            ToggleOptionRow(
                                title = "Vision Page OCR",
                                subtitle = "Send full manga page to AI for speech-bubble context",
                                checked = settings.visionOcr,
                                accent = colors.accent,
                                onAccent = colors.onAccent,
                                surface = colors.surface,
                                surfaceHigh = colors.surfaceHigh,
                                border = colors.borderSubtle,
                                textPrimary = colors.textPrimary,
                                textSecondary = colors.textSecondary,
                                onCheckedChange = { onUpdateSettings(settings.copy(visionOcr = it)) }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.accent)
                                    .clickable(enabled = !isTesting) {
                                        scope.launch {
                                            isTesting = true
                                            testStatus = null
                                            val res = MangaTranslateRuntime.testApiConnection(settings)
                                            testStatus = res.fold(
                                                onSuccess = { "Connected: $it" },
                                                onFailure = { "Error: ${it.message}" }
                                            )
                                            isTesting = false
                                        }
                                    }
                                    .padding(horizontal = 14.dp, vertical = 9.dp)
                            ) {
                                Text(
                                    text = if (isTesting) "Testing..." else "Test Connection",
                                    color = colors.onAccent,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (testStatus != null) {
                                Text(
                                    text = testStatus!!,
                                    color = colors.textSecondary,
                                    fontSize = 12.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            if (!isNovel) {
                HorizontalDivider(color = colors.borderSubtle)
                SectionLabel(text = "Speech Bubble Overlay", color = colors.textSecondary)

                ToggleOptionRow(
                    title = "Adaptive Bubble Fill",
                    subtitle = "Sample original bubble background color for seamless repainting",
                    checked = settings.adaptiveBubble,
                    accent = colors.accent,
                    onAccent = colors.onAccent,
                    surface = colors.surface,
                    surfaceHigh = colors.surfaceHigh,
                    border = colors.borderSubtle,
                    textPrimary = colors.textPrimary,
                    textSecondary = colors.textSecondary,
                    onCheckedChange = { onUpdateSettings(settings.copy(adaptiveBubble = it)) }
                )

                ToggleOptionRow(
                    title = "Tap to Peek Original",
                    subtitle = "Tap any translated bubble to briefly reveal original artwork",
                    checked = settings.tapPeekOriginal,
                    accent = colors.accent,
                    onAccent = colors.onAccent,
                    surface = colors.surface,
                    surfaceHigh = colors.surfaceHigh,
                    border = colors.borderSubtle,
                    textPrimary = colors.textPrimary,
                    textSecondary = colors.textSecondary,
                    onCheckedChange = { onUpdateSettings(settings.copy(tapPeekOriginal = it)) }
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.borderSubtle, RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Overlay Text Scale",
                            color = colors.textPrimary,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${(settings.overlayScale * 100f).roundToInt()}%",
                            color = colors.accent,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Slider(
                        value = settings.overlayScale,
                        onValueChange = { onUpdateSettings(settings.copy(overlayScale = it)) },
                        valueRange = 0.75f..1.45f,
                        colors = SliderDefaults.colors(
                            thumbColor = colors.accent,
                            activeTrackColor = colors.accent,
                            inactiveTrackColor = colors.surfaceHigh
                        )
                    )
                }
            }

            if (statusBanner != null) {
                Text(
                    text = statusBanner!!,
                    color = colors.accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            // Clear Cache Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.borderSubtle, RoundedCornerShape(14.dp))
                    .clickable {
                        onClearCache()
                        statusBanner = "Translation cache cleared"
                    }
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = null,
                    tint = colors.textPrimary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Re-translate / Clear Cache",
                    color = colors.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun SectionLabel(text: String, color: Color) {
    Text(
        text = text.uppercase(),
        color = color,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.7.sp
    )
}

@Composable
private fun TranslatePillChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onAccent: Color,
    surface: Color,
    border: Color,
    textSecondary: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) accent else surface)
            .border(1.dp, if (selected) accent else border, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            color = if (selected) onAccent else textSecondary,
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
private fun ToggleOptionRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    accent: Color,
    onAccent: Color,
    surface: Color,
    surfaceHigh: Color,
    border: Color,
    textPrimary: Color,
    textSecondary: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(surface)
            .border(1.dp, border, RoundedCornerShape(14.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 13.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = textPrimary,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                color = textSecondary,
                fontSize = 11.5.sp
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = onAccent,
                checkedTrackColor = accent,
                uncheckedThumbColor = textSecondary,
                uncheckedTrackColor = surfaceHigh
            )
        )
    }
}
