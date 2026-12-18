// SPDX-License-Identifier: GPL-3.0-or-later
package com.kestrel.feature.schedule

import android.util.Xml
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kestrel.core.designsystem.AnisuFrostedCard
import com.kestrel.core.designsystem.AuraSectionLabel
import com.kestrel.core.designsystem.KestrelAmbientWallpaper
import com.kestrel.core.designsystem.kestrelNavClearance
import com.kestrel.core.designsystem.rememberAuraResolvedStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import javax.inject.Inject
import javax.inject.Singleton

data class AnimeNewsArticle(
    val title: String,
    val link: String,
    val pubDate: String,
    val category: String,
    val summary: String
)

@Singleton
class AnimeNewsRepository @Inject constructor(
    private val okHttpClient: OkHttpClient
) {
    companion object {
        const val ANN_RSS_URL = "https://www.animenewsnetwork.com/all/rss.xml"
    }

    suspend fun fetchLatestNews(): List<AnimeNewsArticle> = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url(ANN_RSS_URL)
            .header("User-Agent", "Kestrel/1.0 AnimeNewsReader")
            .get()
            .build()
        val xmlBody = okHttpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            resp.body?.string().orEmpty()
        }
        parseAnnRss(xmlBody)
    }

    private fun parseAnnRss(xml: String): List<AnimeNewsArticle> {
        val articles = mutableListOf<AnimeNewsArticle>()
        val parser = Xml.newPullParser()
        parser.setInput(StringReader(xml))
        var insideItem = false
        var title = ""
        var link = ""
        var pubDate = ""
        var category = "News"
        var summary = ""

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> when (parser.name.lowercase()) {
                    "item" -> {
                        insideItem = true
                        title = ""
                        link = ""
                        pubDate = ""
                        category = "News"
                        summary = ""
                    }
                    "title" -> if (insideItem) title = parser.nextText().trim()
                    "link" -> if (insideItem) link = parser.nextText().trim()
                    "pubdate" -> if (insideItem) pubDate = parser.nextText().trim()
                    "category" -> if (insideItem) category = parser.nextText().trim().ifBlank { "News" }
                    "description" -> if (insideItem) {
                        summary = parser.nextText().replace(Regex("<[^>]+>"), " ").replace(Regex("\\s+"), " ").trim()
                    }
                }
                XmlPullParser.END_TAG -> if (parser.name.equals("item", ignoreCase = true) && insideItem) {
                    insideItem = false
                    if (title.isNotBlank() && link.isNotBlank()) {
                        articles.add(AnimeNewsArticle(title, link, pubDate, category, summary))
                    }
                }
            }
            eventType = parser.next()
        }
        return articles.take(40)
    }
}

@Composable
fun ScheduleOrNewsHostScreen(
    okHttpClient: OkHttpClient,
    onOpenArticleUrl: (String) -> Unit,
    scheduleContent: @Composable () -> Unit
) {
    val style = rememberAuraResolvedStyle()
    val accent = style.accent
    val onAccent = style.onAccent
    val blur = style.blurSettings
    val navClearance = kestrelNavClearance()

    var activeMode by remember { mutableStateOf("schedule") } // "schedule" | "news"
    var newsArticles by remember { mutableStateOf<List<AnimeNewsArticle>>(emptyList()) }
    var newsLoading by remember { mutableStateOf(false) }

    LaunchedEffect(activeMode) {
        if (activeMode == "news" && newsArticles.isEmpty()) {
            newsLoading = true
            newsArticles = runCatching { AnimeNewsRepository(okHttpClient).fetchLatestNews() }.getOrDefault(emptyList())
            newsLoading = false
        }
    }

    KestrelAmbientWallpaper {
        Box(modifier = Modifier.fillMaxSize()) {
            if (activeMode == "schedule") {
                scheduleContent()
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 60.dp, start = 16.dp, end = 16.dp, bottom = navClearance + 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item { AuraSectionLabel("LATEST ANIME NEWS · ANIMENEWSNETWORK.COM") }
                    if (newsLoading) {
                        item {
                            Box(modifier = Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = accent)
                            }
                        }
                    }
                    items(newsArticles) { article ->
                        AnisuFrostedCard(
                            blurSettings = blur,
                            modifier = Modifier.fillMaxWidth().clickable { onOpenArticleUrl(article.link) }
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(article.category.uppercase(), fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = accent)
                                Text(article.title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                if (article.summary.isNotBlank()) {
                                    Text(article.summary, fontSize = 12.5.sp, color = style.textSecondary, maxLines = 3)
                                }
                                Text(article.pubDate, fontSize = 11.sp, color = style.textSecondary.copy(alpha = 0.7f))
                            }
                        }
                    }
                }
            }

            // Floating [ Schedule | News ] switcher right above bottom nav bar
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = navClearance + 22.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xE6141418))
                    .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("schedule" to "Schedule", "news" to "News").forEach { (id, label) ->
                    val selected = activeMode == id
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (selected) accent else Color.Transparent)
                            .clickable { activeMode = id }
                            .padding(horizontal = 20.dp, vertical = 9.dp)
                    ) {
                        Text(label, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (selected) onAccent else Color.White)
                    }
                }
            }
        }
    }
}
