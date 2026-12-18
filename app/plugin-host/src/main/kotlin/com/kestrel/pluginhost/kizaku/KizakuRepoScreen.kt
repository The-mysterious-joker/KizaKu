package com.kestrel.pluginhost.kizaku

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun KizakuRepoScreen(
    repo: ZakuRepoManifest,
    plugins: List<ZakuPluginRecord>,
    onInstallClick: (ZakuPluginRecord) -> Unit,
    onUninstallClick: (ZakuPluginRecord) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0B0F17)),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF121824), RoundedCornerShape(16.dp))
                    .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnimatedRepoIcon(
                    media = repo.iconMedia,
                    contentDescription = "${repo.name} Icon",
                    size = 72.dp,
                    showMuteToggle = true
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = repo.name,
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = repo.description,
                        color = Color(0xFF94A3B8),
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${plugins.size} Providers · .zaku v${repo.manifestVersion}",
                        color = Color(0xFF64748B),
                        fontSize = 12.sp
                    )
                }
            }
        }

        if (!repo.developers.isNullOrEmpty()) {
            item {
                Column {
                Text(
                    text = "Community Developers",
                    color = Color(0xFFE2E8F0),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(repo.developers.orEmpty(), key = { it.id }) { dev ->
                        DeveloperMediaChip(developer = dev)
                    }
                }
                }
            }
        }

        items(plugins, key = { it.id }) { plugin ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF121824), RoundedCornerShape(14.dp))
                    .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(14.dp))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val iconToRender = plugin.iconMedia ?: repo.iconMedia
                AnimatedRepoIcon(
                    media = iconToRender,
                    contentDescription = "${plugin.name} Icon",
                    size = 52.dp,
                    showMuteToggle = false
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = plugin.name,
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${plugin.baseUrl.removePrefix("https://")} · v${plugin.version} · by @${plugin.developerId}",
                        color = Color(0xFF94A3B8),
                        fontSize = 12.sp
                    )
                }
                if (plugin.isInstalled) {
                    OutlinedButton(onClick = { onUninstallClick(plugin) }) {
                        Text("Remove", color = Color(0xFFF87171), fontSize = 12.sp)
                    }
                } else {
                    Button(
                        onClick = { onInstallClick(plugin) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                    ) {
                        Text("Install .zaku", color = Color.White, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun DeveloperMediaChip(developer: ZakuCommunityDeveloper) {
    Row(
        modifier = Modifier
            .background(Color(0xFF121824), RoundedCornerShape(12.dp))
            .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(12.dp))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AnimatedRepoIcon(
            media = (developer.profileMedia ?: ZakuIconMediaConfig()).copy(preferredShape = "circle"),
            contentDescription = developer.displayName,
            size = 44.dp,
            showMuteToggle = false
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(
                text = developer.displayName,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = "@${developer.handle} · ${developer.role}",
                color = Color(0xFF94A3B8),
                fontSize = 11.sp
            )
        }
    }
}
