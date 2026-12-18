// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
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
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kestrel.core.designsystem.AnisuAmbientCirclesBackground
import com.kestrel.core.designsystem.AnisuFrostedCard
import com.kestrel.core.designsystem.AnisuFrostedTopBar
import com.kestrel.core.designsystem.WithoutPlatformOverscroll
import com.kestrel.core.designsystem.kestrelNavClearance
import com.kestrel.core.designsystem.rememberKestrelFling
import com.kestrel.domain.model.PublicWatchPartyRoom
import com.kestrel.domain.model.WatchPartyUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WatchPartySettingsPage(
    partyState: WatchPartyUiState,
    savedRelayUrl: String,
    onBack: () -> Unit,
    onJoinParty: (String) -> Unit,
    onCreateParty: (roomName: String, isPublic: Boolean) -> Unit,
    onLeaveParty: () -> Unit,
    onRefreshPublicRooms: () -> Unit,
    onSendChat: (String) -> Unit,
    onSaveRelayUrl: (String) -> Unit
) {
    val style = rememberAuraResolvedStyle()
    val accent = style.accent
    val onAccent = style.onAccent
    val blur = style.blurSettings
    val context = LocalContext.current
    val navClearance = kestrelNavClearance()
    var codeInput by remember { mutableStateOf("") }
    var partyNameInput by remember { mutableStateOf("") }
    var hostIsPublic by remember { mutableStateOf(true) }
    var expandedPublicCode by remember { mutableStateOf<String?>(null) }
    var chatInput by remember { mutableStateOf("") }
    var copiedCode by remember { mutableStateOf(false) }
    var relayInput by remember(savedRelayUrl) { mutableStateOf(savedRelayUrl) }
    var relaySavedNotice by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        onRefreshPublicRooms()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (!style.isInsideAuraHost) {
            AnisuAmbientCirclesBackground(settings = style.settings)
        }

        WithoutPlatformOverscroll {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 92.dp,
                    bottom = navClearance + 28.dp
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                flingBehavior = rememberKestrelFling()
            ) {
                if (partyState.isInParty) {
                    item(key = "wp_active") {
                        val roomCode = partyState.roomCode.orEmpty()
                        AuraSectionLabel("ACTIVE WATCH PARTY")
                        AnisuFrostedCard(
                            blurSettings = blur,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(22.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = partyState.roomName.ifBlank { "Active Watch Party" },
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${partyState.participants.size} of ${partyState.maxSeats} people in this party",
                                            fontSize = 12.sp,
                                            color = style.textSecondary
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                if (partyState.isPublic) accent.copy(alpha = 0.18f)
                                                else Color.White.copy(alpha = 0.08f)
                                            )
                                            .border(
                                                0.8.dp,
                                                if (partyState.isPublic) accent.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.14f),
                                                RoundedCornerShape(10.dp)
                                            )
                                            .padding(horizontal = 9.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (partyState.isPublic) Icons.Outlined.Public else Icons.Outlined.Lock,
                                            contentDescription = null,
                                            tint = if (partyState.isPublic) accent else style.textSecondary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = if (partyState.isPublic) "Public" else "Private",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (partyState.isPublic) accent else Color.White
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = roomCode.chunked(1).joinToString("  "),
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        IconButton(
                                            onClick = {
                                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                cm?.setPrimaryClip(ClipData.newPlainText("Kizaku Watch Party", roomCode))
                                                copiedCode = true
                                            }
                                        ) {
                                            Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy Code", tint = accent)
                                        }
                                        IconButton(
                                            onClick = {
                                                val shareText = "Join my Kizaku Watch Party \"${partyState.roomName.ifBlank { "Watch Party" }}\" with code: $roomCode"
                                                val intent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                                }
                                                runCatching {
                                                    context.startActivity(Intent.createChooser(intent, "Share Party Code"))
                                                }
                                            }
                                        ) {
                                            Icon(Icons.Outlined.Share, contentDescription = "Share Code", tint = Color.White)
                                        }
                                    }
                                }
                                if (copiedCode) {
                                    Text(
                                        text = "Party code copied to clipboard!",
                                        fontSize = 12.sp,
                                        color = Color(0xFF4ADE80)
                                    )
                                }

                                if (partyState.participants.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        partyState.participants.take(6).forEach { member ->
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(Color.White.copy(alpha = 0.08f))
                                                    .border(0.75.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                                                    .padding(horizontal = 9.dp, vertical = 4.dp)
                                            ) {
                                                Text(
                                                    text = if (member.isHost) "${member.displayName} (Host)" else member.displayName,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = Color.White,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }

                                HorizontalDivider(color = style.divider)

                                Text("Live Party Chat", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color.White.copy(alpha = 0.04f))
                                        .border(0.8.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(14.dp))
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (partyState.messages.isEmpty()) {
                                        Text(
                                            text = "Say hello! Everyone in this room sees messages live.",
                                            fontSize = 12.sp,
                                            color = style.textMuted
                                        )
                                    } else {
                                        partyState.messages.takeLast(8).forEach { msg ->
                                            val isMe = msg.senderId == partyState.localUserId
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(if (isMe) accent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f))
                                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                                ) {
                                                    Text(
                                                        text = if (isMe) "You" else msg.senderName,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isMe) accent else style.textSecondary
                                                    )
                                                    Text(
                                                        text = msg.text,
                                                        fontSize = 12.5.sp,
                                                        color = Color.White
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = chatInput,
                                            onValueChange = { chatInput = it.take(240) },
                                            singleLine = true,
                                            placeholder = { Text("Type a message...", fontSize = 12.sp, color = style.textMuted) },
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = auraTextFieldColors(accent)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(CircleShape)
                                                .background(if (chatInput.isNotBlank()) accent else Color.White.copy(alpha = 0.08f))
                                                .clickable(enabled = chatInput.isNotBlank()) {
                                                    onSendChat(chatInput)
                                                    chatInput = ""
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.AutoMirrored.Outlined.Send,
                                                contentDescription = "Send",
                                                tint = if (chatInput.isNotBlank()) onAccent else style.textMuted,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(46.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color(0xFFF43F5E).copy(alpha = 0.16f))
                                        .border(1.dp, Color(0xFFF43F5E).copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                        .clickable(onClick = onLeaveParty),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Outlined.Logout, contentDescription = null, tint = Color(0xFFFCA5A5), modifier = Modifier.size(16.dp))
                                        Text("Leave Party", color = Color(0xFFFCA5A5), fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "wp_host") {
                    AuraSectionLabel("CREATE A WATCH PARTY")
                    AnisuFrostedCard(blurSettings = blur, modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedTextField(
                                value = partyNameInput,
                                onValueChange = { partyNameInput = it.take(40) },
                                singleLine = true,
                                label = { Text("Party Name", fontSize = 12.sp) },
                                placeholder = { Text("e.g. Anime Night, Naruto Watch Party...", color = style.textMuted) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = auraTextFieldColors(accent)
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                PartyVisibilityChoiceCard(
                                    title = "Public",
                                    subtitle = "Visible live to all users",
                                    icon = Icons.Outlined.Public,
                                    selected = hostIsPublic,
                                    accent = accent,
                                    onClick = { hostIsPublic = true },
                                    modifier = Modifier.weight(1f)
                                )
                                PartyVisibilityChoiceCard(
                                    title = "Private",
                                    subtitle = "Invite code only",
                                    icon = Icons.Outlined.Lock,
                                    selected = !hostIsPublic,
                                    accent = accent,
                                    onClick = { hostIsPublic = false },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Button(
                                onClick = {
                                    onCreateParty(partyNameInput.trim(), hostIsPublic)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent)
                            ) {
                                Icon(
                                    imageVector = if (hostIsPublic) Icons.Outlined.Public else Icons.Outlined.Lock,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (hostIsPublic) "Host Public Party" else "Host Private Party",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                item(key = "wp_join") {
                    AuraSectionLabel("JOIN WITH PARTY CODE")
                    AnisuFrostedCard(blurSettings = blur, modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Enter a private invite code or any public party code to join & chat live.",
                                fontSize = 12.5.sp,
                                color = style.textSecondary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = codeInput,
                                    onValueChange = { next ->
                                        codeInput = next.uppercase().filter { it.isLetterOrDigit() }.take(6)
                                    },
                                    singleLine = true,
                                    placeholder = { Text("6-char code (e.g. WCHM5V)", color = style.textMuted, fontSize = 13.sp) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = auraTextFieldColors(accent)
                                )
                                Button(
                                    onClick = { onJoinParty(codeInput) },
                                    enabled = codeInput.length == 6,
                                    modifier = Modifier.height(52.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent)
                                ) {
                                    Text("Join", fontWeight = FontWeight.Bold)
                                }
                            }
                            partyState.statusMessage?.takeIf { it.isNotBlank() }?.let { statusText ->
                                Text(statusText, fontSize = 12.sp, color = accent)
                            }
                        }
                    }
                }

                item(key = "wp_public_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AuraCircleIconBadge(
                                icon = Icons.Outlined.Public,
                                accent = accent,
                                size = 34.dp
                            )
                            Column {
                                Text("Live Public Parties", fontSize = 15.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                Text("Tap a party name to see live member count & join", fontSize = 12.sp, color = style.textSecondary)
                            }
                        }
                        if (partyState.isLoadingPublicRooms) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = accent)
                        } else {
                            IconButton(onClick = onRefreshPublicRooms) {
                                Icon(Icons.Outlined.Refresh, contentDescription = "Refresh Public Parties", tint = accent)
                            }
                        }
                    }
                }

                if (partyState.publicRooms.isEmpty()) {
                    item(key = "wp_public_empty") {
                        AnisuFrostedCard(blurSettings = blur, modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("No live public parties right now", fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                                Text(
                                    text = "Host a Public Party above and it will appear live here for everyone to join & chat!",
                                    fontSize = 12.5.sp,
                                    color = style.textSecondary
                                )
                            }
                        }
                    }
                } else {
                    items(partyState.publicRooms, key = { "pub_${it.roomCode}" }) { room ->
                        val isExpanded = expandedPublicCode == room.roomCode
                        val isCurrentRoom = partyState.roomCode == room.roomCode
                        PublicPartyRoomCard(
                            room = room,
                            expanded = isExpanded,
                            isJoined = isCurrentRoom,
                            accent = accent,
                            onAccent = onAccent,
                            onToggleExpand = {
                                expandedPublicCode = if (isExpanded) null else room.roomCode
                            },
                            onJoin = {
                                onJoinParty(room.roomCode)
                            }
                        )
                    }
                }

                item(key = "wp_relay") {
                    AuraSectionLabel("RELAY SERVER")
                    AnisuFrostedCard(blurSettings = blur, modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AuraCircleIconBadge(
                                    icon = Icons.Outlined.Link,
                                    accent = accent,
                                    size = 34.dp
                                )
                                Text("Custom WebSocket Relay (Optional)", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                            Text(
                                text = "Public & Private Watch Parties work automatically with the built-in relay, or enter your GitHub Cloudflare Worker wss:// URL.",
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp,
                                color = style.textSecondary
                            )
                            OutlinedTextField(
                                value = relayInput,
                                onValueChange = {
                                    relayInput = it
                                    relaySavedNotice = false
                                },
                                singleLine = true,
                                placeholder = { Text("wss://your-kestrel-relay.workers.dev", color = style.textMuted) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                colors = auraTextFieldColors(accent)
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .border(0.75.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                                    .clickable {
                                        onSaveRelayUrl(relayInput)
                                        relaySavedNotice = true
                                        onRefreshPublicRooms()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (relaySavedNotice) "Relay Saved" else "Save Relay Server",
                                    color = if (relaySavedNotice) Color(0xFF4ADE80) else Color.White,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }

        AnisuFrostedTopBar(
            title = "Watch Party",
            onBack = onBack,
            blurSettings = blur
        )
    }
}

@Composable
private fun PartyVisibilityChoiceCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) accent.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.06f))
            .border(
                width = if (selected) 1.5.dp else 0.75.dp,
                color = if (selected) accent else Color.White.copy(alpha = 0.12f),
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) accent else Color.White.copy(alpha = 0.68f),
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = title,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) accent else Color.White
            )
        }
        Text(
            text = subtitle,
            fontSize = 11.sp,
            color = Color.White.copy(alpha = 0.62f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PublicPartyRoomCard(
    room: PublicWatchPartyRoom,
    expanded: Boolean,
    isJoined: Boolean,
    accent: Color,
    onAccent: Color,
    onToggleExpand: () -> Unit,
    onJoin: () -> Unit
) {
    val style = rememberAuraResolvedStyle()
    AnisuFrostedCard(
        blurSettings = style.blurSettings,
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (expanded || isJoined) {
                    Modifier.border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                } else {
                    Modifier
                }
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleExpand)
                .padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(accent)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = room.roomName.ifBlank { "Public Watch Party" },
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = buildString {
                                append("Host: ${room.hostName}")
                                if (room.mediaTitle.isNotBlank()) append(" • ${room.mediaTitle}")
                            },
                            fontSize = 12.sp,
                            color = style.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .background(accent.copy(alpha = 0.16f))
                        .border(0.8.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(9.dp))
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = room.roomCode,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = accent,
                        letterSpacing = 1.2.sp
                    )
                }
            }

            if (expanded) {
                HorizontalDivider(color = style.divider)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Group,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${room.memberCount} / ${room.maxSeats} users currently in party",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                    Button(
                        onClick = onJoin,
                        enabled = !isJoined,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = onAccent
                        )
                    ) {
                        Text(
                            text = if (isJoined) "Joined" else "Join & Chat",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
