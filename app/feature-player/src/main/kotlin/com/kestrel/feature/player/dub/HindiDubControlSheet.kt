// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.player.dub

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kestrel.core.designsystem.KestrelTheme
import java.util.Locale
import kotlin.math.roundToInt

/**
 * In-player Offline Hindi AI Dubbing control panel integrated into Kestrel's player drawer
 * and bottom sheet. Exposes all real-time controls:
 * - Enable / Disable AI Dubbing
 * - Original Audio / Hindi AI Dub quick switch
 * - Shuddh Hindi / Normal Conversational Hindi style selector
 * - Auto / Manual voice assignment & per-speaker voice reassignment (6 neural Hindi voices)
 * - Live voice audition preview (offline VITS neural synthesis)
 * - Speech speed, Original dialogue volume, Hindi voice volume, BGM preservation
 * - Offline model download & storage manager + live processing & offline availability indicators
 */
@Composable
fun HindiDubControlPanel(
    state: DubEngineUiState,
    onUpdateConfig: ((HindiDubConfig) -> HindiDubConfig) -> Unit,
    onReassignSpeaker: (speakerId: String, voice: HindiDubVoice) -> Unit,
    onPreviewVoice: (HindiDubVoice) -> Unit,
    onDownloadAllRequired: () -> Unit,
    onDownloadPack: (DubModelPackId) -> Unit,
    onDeletePack: (DubModelPackId) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KestrelTheme.colors
    val accent = colors.accent
    val onAccent = colors.onAccent
    val cardBg = Color(0xFF171A22)
    val cardBorder = Color.White.copy(alpha = 0.09f)
    val cfg = state.config

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Header + Offline Availability & Processing Status
        item(key = "dub_status_card") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(cardBg)
                    .border(1.dp, cardBorder, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.RecordVoiceOver,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Offline Hindi AI Dubbing",
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = state.statusDetail.ifBlank { state.phase.label },
                                color = Color.White.copy(alpha = 0.68f),
                                fontSize = 11.5.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Switch(
                        checked = cfg.enabled,
                        onCheckedChange = { enabled ->
                            onUpdateConfig { it.copy(enabled = enabled) }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = onAccent,
                            checkedTrackColor = accent
                        )
                    )
                }

                // Offline readiness & live buffer status row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val readyColor = if (state.offlineReady) Color(0xFF34D399) else Color(0xFFFBBF24)
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(readyColor.copy(alpha = 0.14f))
                            .border(1.dp, readyColor.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (state.offlineReady) Icons.Outlined.CloudOff else Icons.Outlined.CloudDownload,
                            contentDescription = null,
                            tint = readyColor,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (state.offlineReady) "100% Offline Ready" else "Models Needed",
                            color = readyColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (cfg.enabled && state.bufferedAheadSec > 0) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                                .padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.GraphicEq,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "${formatSecondsMmSs(state.bufferedAheadSec)} dubbed ahead",
                                color = Color.White.copy(alpha = 0.88f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                // Live Dubbing Progress + Elapsed Time & Estimated Time Remaining (ETA)
                if (cfg.enabled && state.offlineReady) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black.copy(alpha = 0.34f))
                            .border(1.dp, accent.copy(alpha = 0.24f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 11.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val elapsedText = "Elapsed: ${formatSecondsMmSs(state.dubElapsedSec)}"
                            val etaText = when {
                                state.isLiveStreamMode ->
                                    if (state.processedLinesCount > 0) "Live · ${state.processedLinesCount} lines"
                                    else "Starting live voice…"
                                state.dubEtaRemainingSec == 0 -> "Ready ✓"
                                state.dubEtaRemainingSec > 0 -> "~${formatSecondsMmSs(state.dubEtaRemainingSec)} left"
                                else -> "Estimating ETA…"
                            }
                            Text(
                                text = elapsedText,
                                color = Color.White.copy(alpha = 0.78f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = etaText,
                                color = accent,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        LinearProgressIndicator(
                            progress = { state.dubProgressFraction.coerceIn(0.02f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = accent,
                            trackColor = Color.White.copy(alpha = 0.12f)
                        )
                    }
                }

                if (state.activeHindiCaption.isNotBlank() && cfg.enabled) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.Black.copy(alpha = 0.38f))
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        if (state.activeSpeakerLabel.isNotBlank()) {
                            Text(
                                text = state.activeSpeakerLabel,
                                color = accent,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = state.activeHindiCaption,
                            color = Color.White.copy(alpha = 0.92f),
                            fontSize = 12.5.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 2. Original Audio / Hindi AI Dub Mode Toggle
        item(key = "dub_audio_mode") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(cardBg)
                    .border(1.dp, cardBorder, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Audio Output Mode",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black.copy(alpha = 0.35f))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DubAudioMode.entries.forEach { mode ->
                        val selected = cfg.audioMode == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (selected) accent else Color.Transparent)
                                .clickable {
                                    onUpdateConfig {
                                        it.copy(
                                            audioMode = mode,
                                            enabled = if (mode == DubAudioMode.HINDI_AI_DUB) true else it.enabled
                                        )
                                    }
                                }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mode.label,
                                color = if (selected) onAccent else Color.White.copy(alpha = 0.78f),
                                fontSize = 12.5.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        // 3. Hindi Speaking Style Selector (Normal Conversational Hindi vs Shuddh Hindi)
        item(key = "dub_hindi_style") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(cardBg)
                    .border(1.dp, cardBorder, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Hindi Speaking Style",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                HindiLanguageStyle.entries.forEach { style ->
                    val selected = cfg.hindiStyle == style
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) accent.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.04f))
                            .border(
                                1.dp,
                                if (selected) accent.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.08f),
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { onUpdateConfig { it.copy(hindiStyle = style) } }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${style.displayName} (${style.nativeLabel})",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                            Text(
                                text = style.description,
                                color = Color.White.copy(alpha = 0.65f),
                                fontSize = 11.sp
                            )
                        }
                        if (selected) {
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // 4. Voice Mixing, Speed & Background Music Preservation
        item(key = "dub_audio_mix") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(cardBg)
                    .border(1.dp, cardBorder, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(Icons.Outlined.Tune, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                    Text(
                        text = "Voice Mix & Audio Separation",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                DubSliderRow(
                    label = "Hindi Voice Volume",
                    valueLabel = "${(cfg.hindiVoiceVolume * 100f).roundToInt()}%",
                    value = cfg.hindiVoiceVolume,
                    range = 0f..1.5f,
                    accent = accent,
                    onValueChange = { v -> onUpdateConfig { it.copy(hindiVoiceVolume = v) } }
                )

                DubSliderRow(
                    label = "Original Dialogue Volume",
                    valueLabel = "${(cfg.originalDialogueVolume * 100f).roundToInt()}%",
                    value = cfg.originalDialogueVolume,
                    range = 0f..1.0f,
                    accent = accent,
                    onValueChange = { v -> onUpdateConfig { it.copy(originalDialogueVolume = v) } }
                )

                DubSliderRow(
                    label = "Hindi Speech Speed",
                    valueLabel = String.format(Locale.US, "%.2fx", cfg.speechSpeed),
                    value = cfg.speechSpeed,
                    range = 0.75f..1.35f,
                    accent = accent,
                    onValueChange = { v -> onUpdateConfig { it.copy(speechSpeed = v) } }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MusicNote,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Column {
                            Text(
                                text = "Preserve Background Music & SFX",
                                color = Color.White,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Isolates center dialogue while keeping stereo BGM & effects",
                                color = Color.White.copy(alpha = 0.6f),
                                fontSize = 10.5.sp
                            )
                        }
                    }
                    Switch(
                        checked = cfg.preserveBackgroundMusic,
                        onCheckedChange = { keep -> onUpdateConfig { it.copy(preserveBackgroundMusic = keep) } },
                        colors = SwitchDefaults.colors(checkedThumbColor = onAccent, checkedTrackColor = accent)
                    )
                }
            }
        }

        // 5. Speaker Detection & 6 Neural Hindi Voice Assignment
        item(key = "dub_speakers_section") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(cardBg)
                    .border(1.dp, cardBorder, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Character Voice Assignment",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Auto-matches real character gender & age (Female, Male, Child, Elder)",
                            color = Color.White.copy(alpha = 0.62f),
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = cfg.autoAssignVoices,
                        onCheckedChange = { auto -> onUpdateConfig { it.copy(autoAssignVoices = auto) } },
                        colors = SwitchDefaults.colors(checkedThumbColor = onAccent, checkedTrackColor = accent)
                    )
                }

                if (state.speakers.isEmpty()) {
                    Text(
                        text = "Detected anime characters will appear here as soon as dialogue is recognized. Tap any voice below to audition all 6 offline neural Hindi voices.",
                        color = Color.White.copy(alpha = 0.56f),
                        fontSize = 11.5.sp
                    )
                } else {
                    state.speakers.forEach { spk ->
                        SpeakerVoiceAssignmentRow(
                            speaker = spk,
                            accent = accent,
                            onSelectVoice = { v -> onReassignSpeaker(spk.speakerId, v) }
                        )
                    }
                }

                // 6-Voice Neural Audition Strip
                Text(
                    text = "6 Realistic Neural Hindi Voices (Tap to Preview)",
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                HindiDubVoice.entries.forEach { voice ->
                    val isPreviewing = state.isPreviewingVoice == voice
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(11.dp))
                            .background(Color.White.copy(alpha = 0.04f))
                            .clickable(enabled = state.inventory.pack(DubModelPackId.HINDI_NEURAL_VOICES).installed) {
                                onPreviewVoice(voice)
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = voice.displayName,
                                color = Color.White,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = voice.roleLabel,
                                color = Color.White.copy(alpha = 0.6f),
                                fontSize = 10.5.sp
                            )
                        }
                        if (isPreviewing) {
                            CircularProgressIndicator(
                                color = accent,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.PlayArrow,
                                contentDescription = "Preview ${voice.displayName}",
                                tint = if (state.inventory.pack(DubModelPackId.HINDI_NEURAL_VOICES).installed) {
                                    accent
                                } else {
                                    Color.White.copy(alpha = 0.25f)
                                },
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        // 6. Offline Model Downloads & Local Storage Management
        item(key = "dub_models_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Offline AI Model Packs",
                        color = Color.White,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Local storage used: ${state.inventory.totalStorageMb} MB · No internet needed after install",
                        color = Color.White.copy(alpha = 0.6f),
                        fontSize = 11.sp
                    )
                }
                if (!state.offlineReady) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(accent)
                            .clickable(onClick = onDownloadAllRequired)
                            .padding(horizontal = 11.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = "Install Required",
                            color = onAccent,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        items(state.inventory.packs, key = { it.id.name }) { pack ->
            DubModelPackCard(
                pack = pack,
                accent = accent,
                onAccent = onAccent,
                onDownload = { onDownloadPack(pack.id) },
                onDelete = { onDeletePack(pack.id) }
            )
        }
    }
}

@Composable
private fun DubSliderRow(
    label: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    accent: Color,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
            Text(valueLabel, color = accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = Color.White.copy(alpha = 0.15f)
            )
        )
    }
}

@Composable
private fun SpeakerVoiceAssignmentRow(
    speaker: DetectedSpeaker,
    accent: Color,
    onSelectVoice: (HindiDubVoice) -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.05f))
                .border(1.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(12.dp))
                .clickable { menuExpanded = true }
                .padding(horizontal = 11.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Outlined.Person, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                Column {
                    Text(
                        text = speaker.label,
                        color = Color.White,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${speaker.assignedVoice.displayName} · ${speaker.medianPitchHz.roundToInt()} Hz",
                        color = accent,
                        fontSize = 11.sp
                    )
                }
            }
            Text(
                text = "Change",
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false }
        ) {
            HindiDubVoice.entries.forEach { voice ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(voice.displayName, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text(voice.roleLabel, fontSize = 11.sp, color = Color.Gray)
                        }
                    },
                    onClick = {
                        menuExpanded = false
                        onSelectVoice(voice)
                    }
                )
            }
        }
    }
}

@Composable
private fun DubModelPackCard(
    pack: DubModelPackState,
    accent: Color,
    onAccent: Color,
    onDownload: () -> Unit,
    onDelete: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF171A22))
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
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
                        text = pack.id.title,
                        color = Color.White,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (pack.id.requiredForOffline) {
                        Text(
                            text = "REQUIRED",
                            color = accent,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Text(
                    text = pack.id.subtitle,
                    color = Color.White.copy(alpha = 0.62f),
                    fontSize = 10.5.sp
                )
            }

            Spacer(Modifier.width(8.dp))

            when {
                pack.downloading -> {
                    Text(
                        text = "${(pack.progress * 100f).roundToInt()}%",
                        color = accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                pack.installed -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = "Installed",
                            tint = Color(0xFF34D399),
                            modifier = Modifier.size(18.dp)
                        )
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Delete pack",
                                tint = Color.White.copy(alpha = 0.6f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                else -> {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(accent.copy(alpha = 0.18f))
                            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(9.dp))
                            .clickable(onClick = onDownload)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "${pack.id.approxMb} MB",
                            color = accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        if (pack.downloading) {
            LinearProgressIndicator(
                progress = { pack.progress.coerceIn(0f, 1f) },
                color = accent,
                trackColor = Color.White.copy(alpha = 0.12f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(4.dp))
            )
            if (pack.statusNote.isNotBlank()) {
                Text(
                    text = pack.statusNote,
                    color = Color.White.copy(alpha = 0.68f),
                    fontSize = 10.5.sp
                )
            }
        }
    }
}

private fun formatSecondsMmSs(sec: Int): String {
    val s = sec.coerceAtLeast(0)
    val m = s / 60
    val r = s % 60
    return String.format(Locale.US, "%d:%02d", m, r)
}
