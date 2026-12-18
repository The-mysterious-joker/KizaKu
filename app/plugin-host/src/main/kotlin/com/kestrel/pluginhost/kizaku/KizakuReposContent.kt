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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private data class KizakuRepoState(
    val url: String,
    val loading: Boolean = true,
    val manifest: ZakuRepoManifest? = null,
    val plugins: List<ZakuPluginRecord> = emptyList(),
    val error: String? = null
)

private val CardBg = Color(0xFF121824)
private val CardBorder = Color(0xFF1E293B)
private val TextMain = Color.White
private val TextSub = Color(0xFF94A3B8)
private val Blue = Color(0xFF2563EB)

/**
 * "Kizaku (.zaku) Repositories" page: paste a repo URL, see its providers, install / remove them.
 * Repo URLs are saved on the device and re-loaded every time the page opens.
 */
@Composable
fun KizakuReposContent(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(16.dp)
) {
    val context = LocalContext.current.applicationContext
    val manager = remember { ZakuRuntime.manager(context) }
    val scope = rememberCoroutineScope()

    val repos = remember { mutableStateListOf<KizakuRepoState>() }
    val busyPluginIds = remember { mutableStateListOf<String>() }
    var input by rememberSaveable { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }

    fun refresh(url: String) {
        scope.launch {
            val before = repos.indexOfFirst { it.url == url }
            if (before < 0) return@launch
            repos[before] = repos[before].copy(loading = true, error = null)

            val result = manager.fetchRepository(url)

            val index = repos.indexOfFirst { it.url == url }
            if (index < 0) return@launch
            val current = repos[index]
            repos[index] = result.fold(
                onSuccess = { pair -> current.copy(loading = false, manifest = pair.first, plugins = pair.second, error = null) },
                onFailure = { err -> current.copy(loading = false, error = err.message ?: "Could not load this repository") }
            )
        }
    }

    fun setInstalled(repoUrl: String, pluginId: String, installed: Boolean) {
        val index = repos.indexOfFirst { it.url == repoUrl }
        if (index < 0) return
        val current = repos[index]
        repos[index] = current.copy(
            plugins = current.plugins.map { if (it.id == pluginId) it.copy(isInstalled = installed) else it }
        )
    }

    LaunchedEffect(Unit) {
        if (repos.isEmpty()) {
            ZakuRuntime.loadSavedRepos(context).forEach { repos.add(KizakuRepoState(it)) }
            repos.map { it.url }.forEach { refresh(it) }
        }
    }

    fun addRepo() {
        val url = ZakuRuntime.normalizeRepoUrl(input)
        if (url.isEmpty()) {
            message = "Paste a repository link first."
            return
        }
        if (repos.any { it.url == url }) {
            message = "This repository is already added."
            return
        }
        repos.add(KizakuRepoState(url))
        ZakuRuntime.saveRepos(context, repos.map { it.url })
        input = ""
        message = null
        refresh(url)
    }

    fun install(repoUrl: String, record: ZakuPluginRecord) {
        scope.launch {
            busyPluginIds.add(record.id)
            val result = manager.installPlugin(record)
            busyPluginIds.remove(record.id)
            result.onSuccess {
                setInstalled(repoUrl, record.id, true)
                message = "${record.name} installed."
            }
            result.onFailure { err ->
                message = "Install failed: ${err.message ?: "unknown error"}"
            }
        }
    }

    fun uninstall(repoUrl: String, record: ZakuPluginRecord) {
        scope.launch {
            manager.uninstallPlugin(record)
            setInstalled(repoUrl, record.id, false)
            message = "${record.name} removed."
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CardBg, RoundedCornerShape(16.dp))
                    .border(1.dp, CardBorder, RoundedCornerShape(16.dp))
                    .padding(14.dp)
            ) {
                Text(
                    text = "Add a Kizaku repository",
                    color = TextMain,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Paste your repo link, for example https://yourname.github.io/Kizaku-repo",
                    color = TextSub,
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("https://yourname.github.io/Kizaku-repo", fontSize = 13.sp) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextMain,
                        unfocusedTextColor = TextMain,
                        cursorColor = TextMain,
                        focusedBorderColor = Blue,
                        unfocusedBorderColor = Color(0xFF334155),
                        focusedPlaceholderColor = TextSub,
                        unfocusedPlaceholderColor = TextSub
                    )
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = { addRepo() },
                    colors = ButtonDefaults.buttonColors(containerColor = Blue)
                ) {
                    Text("Add repository", color = Color.White, fontSize = 13.sp)
                }
            }
        }

        val note = message
        if (note != null) {
            item {
                Text(text = note, color = Color(0xFFFBBF24), fontSize = 13.sp)
            }
        }

        if (repos.isEmpty()) {
            item {
                Text(
                    text = "No repositories yet. Add one above, then tap Install on a provider.",
                    color = TextSub,
                    fontSize = 13.sp
                )
            }
        }

        items(repos.toList(), key = { it.url }) { repo ->
            KizakuRepoCard(
                repo = repo,
                busyPluginIds = busyPluginIds.toList(),
                onRefresh = { refresh(repo.url) },
                onRemoveRepo = {
                    repos.removeAll { it.url == repo.url }
                    ZakuRuntime.saveRepos(context, repos.map { it.url })
                },
                onInstall = { install(repo.url, it) },
                onUninstall = { uninstall(repo.url, it) }
            )
        }
    }
}

@Composable
private fun KizakuRepoCard(
    repo: KizakuRepoState,
    busyPluginIds: List<String>,
    onRefresh: () -> Unit,
    onRemoveRepo: () -> Unit,
    onInstall: (ZakuPluginRecord) -> Unit,
    onUninstall: (ZakuPluginRecord) -> Unit
) {
    val manifest = repo.manifest
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(CardBg, RoundedCornerShape(16.dp))
            .border(1.dp, CardBorder, RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AnimatedRepoIcon(
                media = manifest?.iconMedia,
                contentDescription = manifest?.name ?: "Repository icon",
                size = 56.dp,
                showMuteToggle = true
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = manifest?.name?.ifBlank { null } ?: "Kizaku repository",
                    color = TextMain,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = manifest?.description?.ifBlank { null } ?: repo.url,
                    color = TextSub,
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onRefresh) {
                Icon(Icons.Outlined.Refresh, contentDescription = "Refresh", tint = TextSub)
            }
            IconButton(onClick = onRemoveRepo) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove repository", tint = Color(0xFFF87171))
            }
        }

        if (repo.loading) {
            Spacer(modifier = Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Blue)
                Spacer(modifier = Modifier.width(10.dp))
                Text("Loading providers...", color = TextSub, fontSize = 12.sp)
            }
        }

        val error = repo.error
        if (error != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(text = error, color = Color(0xFFF87171), fontSize = 12.sp)
        }

        repo.plugins.forEach { plugin ->
            Spacer(modifier = Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                AnimatedRepoIcon(
                    media = plugin.iconMedia ?: manifest?.iconMedia,
                    contentDescription = plugin.name,
                    size = 44.dp,
                    showMuteToggle = false
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = plugin.name,
                        color = TextMain,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "v${plugin.version} · ${plugin.baseUrl.removePrefix("https://")}",
                        color = TextSub,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                when {
                    busyPluginIds.contains(plugin.id) -> {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp, color = Blue)
                    }
                    plugin.isInstalled -> {
                        OutlinedButton(onClick = { onUninstall(plugin) }) {
                            Text("Remove", color = Color(0xFFF87171), fontSize = 12.sp)
                        }
                    }
                    else -> {
                        Button(
                            onClick = { onInstall(plugin) },
                            colors = ButtonDefaults.buttonColors(containerColor = Blue)
                        ) {
                            Text("Install", color = Color.White, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}
