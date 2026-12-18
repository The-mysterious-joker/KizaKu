// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.settings.atelier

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kestrel.core.designsystem.AnisuFrostedTopBar
import com.kestrel.core.designsystem.WithoutPlatformOverscroll
import com.kestrel.core.designsystem.computeOnAccent
import com.kestrel.core.designsystem.rememberAtelierAccentColor
import com.kestrel.core.network.KestrelCookieJar
import com.kestrel.core.network.KestrelDohDns
import com.kestrel.core.network.KestrelNetShieldRuntime
import com.kestrel.core.preferences.DohUpstreamProvider
import com.kestrel.core.preferences.KestrelSystemDeckStore
import com.kestrel.core.preferences.TunnelProtocol
import com.kestrel.core.preferences.BrowserAgentProfile
import com.kestrel.domain.model.AnisuUiRedesignSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * NetTunnel & Privacy Engine:
 * - Request User-Agent identity presets & custom string
 * - Strict TLS Certificate Verification toggle
 * - Encrypted DNS Resolver (DoH) + Upstream Picker (Cloudflare, Google, Quad9, AdGuard, NextDNS, Custom)
 * - HTTP / SOCKS5 Tunnel Proxy Modal with optional auth, password visibility toggle & live TCP latency probe
 * - Clear HTTP Cookies across OkHttp + Android WebView CookieManager
 */
@Composable
fun RelayGatewayAtelierPage(
    settings: AnisuUiRedesignSettings,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val deck by KestrelSystemDeckStore.state.collectAsStateWithLifecycle()
    val net = deck.netShield
    val accent = rememberAtelierAccentColor(settings)
    val scope = rememberCoroutineScope()

    var showUaDialog by remember { mutableStateOf(false) }
    var showDnsDialog by remember { mutableStateOf(false) }
    var showProxyDialog by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        AnisuFrostedTopBar(
            title = "NetTunnel & Privacy",
            subtitle = "User-Agent, TLS guard, encrypted DNS, proxy & HTTP cookies",
            onBack = onBack,
            blurSettings = settings.frostedBlur
        )

        WithoutPlatformOverscroll {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (statusBanner != null) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(accent.copy(alpha = 0.14f))
                                .border(1.dp, accent.copy(alpha = 0.40f), RoundedCornerShape(16.dp))
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Text(statusBanner!!, color = accent, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                item { AtelierSectionHeader("Request Identity & Transport Security") }

                item {
                    AtelierCardGroup {
                        AtelierNavigationRow(
                            icon = Icons.Rounded.Language,
                            title = "Request Identity (User-Agent)",
                            subtitle = if (net.agentProfile == BrowserAgentProfile.CUSTOM && net.customAgentString.isNotBlank()) {
                                net.customAgentString.take(48)
                            } else {
                                net.agentProfile.label
                            },
                            accent = accent,
                            onClick = { showUaDialog = true }
                        )
                        AtelierRowDivider()
                        AtelierToggleRow(
                            icon = Icons.Rounded.VerifiedUser,
                            title = "Strict TLS Certificate Guard",
                            subtitle = "Disabling can bypass captive portals or SSL proxies, but lowers transport security.",
                            checked = net.strictTlsGuard,
                            accent = accent,
                            onCheckedChange = { enabled ->
                                KestrelSystemDeckStore.updateNetShield { it.copy(strictTlsGuard = enabled) }
                                KestrelNetShieldRuntime.syncFromStore()
                            }
                        )
                    }
                }

                item { AtelierSectionHeader("Encrypted DNS & Tunnel Proxy") }

                item {
                    AtelierCardGroup {
                        AtelierToggleRow(
                            icon = Icons.Rounded.Dns,
                            title = "Encrypted DNS Shield",
                            subtitle = if (net.encryptedDnsEnabled) {
                                "Routing DNS queries privately via ${net.dnsUpstream.label}"
                            } else {
                                "Using system resolver with automatic fallback"
                            },
                            checked = net.encryptedDnsEnabled,
                            accent = accent,
                            onCheckedChange = { enabled ->
                                KestrelSystemDeckStore.updateNetShield { it.copy(encryptedDnsEnabled = enabled) }
                                KestrelNetShieldRuntime.syncFromStore()
                            }
                        )
                        AtelierRowDivider()
                        AtelierNavigationRow(
                            icon = Icons.Rounded.SwapHoriz,
                            title = "Encrypted DNS Upstream",
                            subtitle = "${net.dnsUpstream.label} · ${net.resolveDohEndpoint()}",
                            accent = accent,
                            onClick = { showDnsDialog = true }
                        )
                        AtelierRowDivider()
                        AtelierNavigationRow(
                            icon = Icons.Rounded.Security,
                            title = "Tunnel Proxy Server",
                            subtitle = if (net.isTunnelActive()) {
                                "${net.tunnelProtocol.label} · ${net.tunnelHost}:${net.tunnelPort}" +
                                    if (net.tunnelUsername.isNotBlank()) " (Authenticated)" else ""
                            } else {
                                "Direct Connection (None)"
                            },
                            accent = accent,
                            badgeText = if (net.isTunnelActive()) net.tunnelProtocol.label else null,
                            onClick = { showProxyDialog = true }
                        )
                    }
                }

                item { AtelierSectionHeader("Cookies & Session Storage") }

                item {
                    AtelierCardGroup {
                        AtelierNavigationRow(
                            icon = Icons.Rounded.DeleteSweep,
                            title = "Purge Stored HTTP Cookies",
                            subtitle = "Delete all saved session cookies across WebView & provider domains",
                            accent = accent,
                            onClick = {
                                scope.launch {
                                    withContext(Dispatchers.IO) {
                                        KestrelCookieJar.clearAllCookies()
                                        KestrelDohDns.clearCache()
                                    }
                                    statusBanner = "Cleared all stored HTTP cookies and DNS cache."
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    if (showUaDialog) {
        UserAgentIdentityDialog(
            currentPreset = net.agentProfile,
            currentCustom = net.customAgentString,
            accent = accent,
            onSave = { preset, custom ->
                KestrelSystemDeckStore.updateNetShield {
                    it.copy(agentProfile = preset, customAgentString = custom.trim())
                }
                KestrelNetShieldRuntime.syncFromStore()
                statusBanner = "Request identity updated to ${preset.label}"
                showUaDialog = false
            },
            onDismiss = { showUaDialog = false }
        )
    }

    if (showDnsDialog) {
        DnsUpstreamPickerDialog(
            currentUpstream = net.dnsUpstream,
            currentCustomUrl = net.customDohEndpoint,
            accent = accent,
            onSave = { upstream, customUrl ->
                KestrelSystemDeckStore.updateNetShield {
                    it.copy(
                        encryptedDnsEnabled = true,
                        dnsUpstream = upstream,
                        customDohEndpoint = customUrl.trim()
                    )
                }
                KestrelNetShieldRuntime.syncFromStore()
                statusBanner = "Encrypted DNS switched to ${upstream.label}"
                showDnsDialog = false
            },
            onDismiss = { showDnsDialog = false }
        )
    }

    if (showProxyDialog) {
        TunnelProxyConfigDialog(
            initialProtocol = net.tunnelProtocol,
            initialHost = net.tunnelHost,
            initialPort = net.tunnelPort,
            initialUser = net.tunnelUsername,
            initialPass = net.tunnelPassword,
            accent = accent,
            onSave = { protocol, host, port, user, pass ->
                val cleanHost = host.trim()
                KestrelSystemDeckStore.updateNetShield {
                    it.copy(
                        tunnelEnabled = cleanHost.isNotBlank(),
                        tunnelProtocol = protocol,
                        tunnelHost = cleanHost,
                        tunnelPort = port.coerceIn(1, 65535),
                        tunnelUsername = user.trim(),
                        tunnelPassword = pass
                    )
                }
                KestrelNetShieldRuntime.syncFromStore()
                statusBanner = if (cleanHost.isNotBlank()) {
                    "Proxy active: ${protocol.label} $cleanHost:$port"
                } else {
                    "Proxy cleared · Direct connection active"
                }
                showProxyDialog = false
            },
            onClear = {
                KestrelSystemDeckStore.updateNetShield {
                    it.copy(
                        tunnelEnabled = false,
                        tunnelHost = "",
                        tunnelPort = 8080,
                        tunnelUsername = "",
                        tunnelPassword = ""
                    )
                }
                KestrelNetShieldRuntime.syncFromStore()
                statusBanner = "Tunnel proxy cleared."
                showProxyDialog = false
            },
            onDismiss = { showProxyDialog = false }
        )
    }
}

@Composable
private fun UserAgentIdentityDialog(
    currentPreset: BrowserAgentProfile,
    currentCustom: String,
    accent: Color,
    onSave: (BrowserAgentProfile, String) -> Unit,
    onDismiss: () -> Unit
) {
    var selected by remember { mutableStateOf(currentPreset) }
    var customDraft by remember { mutableStateOf(currentCustom) }
    val onAccent = computeOnAccent(accent)

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .clip(RoundedCornerShape(26.dp))
                .background(Color(0xFF101319))
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(26.dp))
                .padding(20.dp)
        ) {
            Text("Request Identity (User-Agent)", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BrowserAgentProfile.entries.forEach { preset ->
                    val isSel = preset == selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSel) accent.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.05f))
                            .border(1.dp, if (isSel) accent else Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                            .clickable { selected = preset }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(preset.label, color = Color.White, fontSize = 13.5.sp, modifier = Modifier.weight(1f))
                        if (isSel) Icon(Icons.Rounded.CheckCircle, null, tint = accent, modifier = Modifier.size(18.dp))
                    }
                }
            }
            if (selected == BrowserAgentProfile.CUSTOM) {
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = customDraft,
                    onValueChange = { customDraft = it },
                    label = { Text("Custom User-Agent String") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text("Cancel", color = Color.White.copy(alpha = 0.7f)) }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = { onSave(selected, customDraft) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent)
                ) {
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun DnsUpstreamPickerDialog(
    currentUpstream: DohUpstreamProvider,
    currentCustomUrl: String,
    accent: Color,
    onSave: (DohUpstreamProvider, String) -> Unit,
    onDismiss: () -> Unit
) {
    var selected by remember { mutableStateOf(currentUpstream) }
    var customDraft by remember { mutableStateOf(currentCustomUrl) }
    val onAccent = computeOnAccent(accent)

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .clip(RoundedCornerShape(26.dp))
                .background(Color(0xFF101319))
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(26.dp))
                .padding(20.dp)
        ) {
            Text("Encrypted DNS Upstream", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DohUpstreamProvider.entries.forEach { upstream ->
                    val isSel = upstream == selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSel) accent.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.05f))
                            .border(1.dp, if (isSel) accent else Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                            .clickable { selected = upstream }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(upstream.label, color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                            if (upstream.endpointUrl.isNotBlank()) {
                                Text(upstream.endpointUrl, color = Color.White.copy(alpha = 0.52f), fontSize = 11.sp)
                            }
                        }
                        if (isSel) Icon(Icons.Rounded.CheckCircle, null, tint = accent, modifier = Modifier.size(18.dp))
                    }
                }
            }
            if (selected == DohUpstreamProvider.CUSTOM) {
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = customDraft,
                    onValueChange = { customDraft = it },
                    label = { Text("Custom DoH Endpoint URL (https://...)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text("Cancel", color = Color.White.copy(alpha = 0.7f)) }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = { onSave(selected, customDraft) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent)
                ) {
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun TunnelProxyConfigDialog(
    initialProtocol: TunnelProtocol,
    initialHost: String,
    initialPort: Int,
    initialUser: String,
    initialPass: String,
    accent: Color,
    onSave: (TunnelProtocol, String, Int, String, String) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    var protocol by remember { mutableStateOf(initialProtocol) }
    var host by remember { mutableStateOf(initialHost) }
    var portText by remember { mutableStateOf(initialPort.toString()) }
    var username by remember { mutableStateOf(initialUser) }
    var password by remember { mutableStateOf(initialPass) }
    var showPassword by remember { mutableStateOf(false) }
    var testing by remember { mutableStateOf(false) }
    var probeResult by remember { mutableStateOf<String?>(null) }
    var probeSuccess by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val onAccent = computeOnAccent(accent)

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .clip(RoundedCornerShape(28.dp))
                .background(Color(0xFF101319))
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(28.dp))
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AtelierPrefixIcon(Icons.Rounded.Security, accent, sizeDp = 38.dp)
                Spacer(Modifier.width(12.dp))
                Text(
                    text = "Tunnel Proxy Setup",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, "Close", tint = Color.White.copy(alpha = 0.70f))
                }
            }

            Spacer(Modifier.height(14.dp))
            AtelierSectionHeader("Protocol")
            AtelierSegmentedBar(
                options = TunnelProtocol.entries.map { it to it.label },
                selected = protocol,
                accent = accent,
                onSelect = { protocol = it }
            )

            Spacer(Modifier.height(12.dp))
            AtelierSectionHeader("Server Details")
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = host,
                    onValueChange = { host = it; probeResult = null },
                    leadingIcon = { Icon(Icons.Rounded.Router, null, tint = accent, modifier = Modifier.size(18.dp)) },
                    placeholder = { Text("Host (e.g. 127.0.0.1)", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1.5f),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.18f),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )
                OutlinedTextField(
                    value = portText,
                    onValueChange = { portText = it.filter(Char::isDigit).take(5); probeResult = null },
                    leadingIcon = { Icon(Icons.Rounded.Tag, null, tint = Color.White.copy(alpha = 0.65f), modifier = Modifier.size(16.dp)) },
                    placeholder = { Text("8080", fontSize = 12.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(0.9f),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.18f),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )
            }

            Spacer(Modifier.height(12.dp))
            AtelierSectionHeader("Authentication (Optional)")
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    leadingIcon = { Icon(Icons.Rounded.Person, null, tint = accent, modifier = Modifier.size(17.dp)) },
                    placeholder = { Text("Username", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.18f),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    leadingIcon = { Icon(Icons.Rounded.Lock, null, tint = accent, modifier = Modifier.size(17.dp)) },
                    placeholder = { Text("Password", fontSize = 12.sp) },
                    singleLine = true,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = "Toggle password",
                                tint = Color.White.copy(alpha = 0.65f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.18f),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    )
                )
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.05f))
                    .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        val h = host.trim()
                        val p = portText.toIntOrNull() ?: 8080
                        if (h.isBlank()) {
                            probeSuccess = false
                            probeResult = "Enter host address first"
                            return@OutlinedButton
                        }
                        testing = true
                        probeResult = "Probing TCP handshake…"
                        scope.launch {
                            val res = withContext(Dispatchers.IO) {
                                KestrelNetShieldRuntime.probeProxyLatency(h, p)
                            }
                            testing = false
                            res.onSuccess { ms ->
                                probeSuccess = true
                                probeResult = "Reachable · $ms ms TCP latency"
                            }.onFailure { err ->
                                probeSuccess = false
                                probeResult = "Unreachable: ${err.message?.take(42) ?: "Timeout"}"
                            }
                        }
                    },
                    enabled = !testing,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    if (testing) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = accent)
                    } else {
                        Icon(Icons.Rounded.NetworkCheck, null, tint = accent, modifier = Modifier.size(16.dp))
                    }
                    Spacer(Modifier.width(5.dp))
                    Text("Test", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = probeResult ?: "Tap to test proxy latency",
                    color = when {
                        probeResult == null -> Color.White.copy(alpha = 0.56f)
                        probeSuccess -> Color(0xFF4ADE80)
                        else -> Color(0xFFFF8A80)
                    },
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onClear,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Clear Proxy", color = Color(0xFFFF8A80), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = Color.White.copy(alpha = 0.72f))
                }
                Button(
                    onClick = {
                        onSave(protocol, host, portText.toIntOrNull() ?: 8080, username, password)
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent)
                ) {
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
