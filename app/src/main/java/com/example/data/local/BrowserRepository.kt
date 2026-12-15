package com.example.data.local

import android.util.Xml
import com.example.browser.DiscoverArticle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

class BrowserRepository(
    private val database: BrowserDatabase
) {
    private val bookmarkDao = database.bookmarkDao()
    private val historyDao = database.historyDao()
    private val readingListDao = database.readingListDao()
    private val downloadDao = database.downloadDao()
    private val shortcutDao = database.shortcutDao()

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    val bookmarks: Flow<List<BookmarkEntity>> = bookmarkDao.observeAll()
    val history: Flow<List<HistoryEntity>> = historyDao.observeAll()
    val readingList: Flow<List<ReadingListEntity>> = readingListDao.observeAll()
    val downloads: Flow<List<DownloadEntity>> = downloadDao.observeAll()
    val shortcuts: Flow<List<ShortcutEntity>> = shortcutDao.observeAll()

    fun isBookmarked(url: String): Flow<Boolean> = bookmarkDao.isBookmarked(url)

    suspend fun ensureDefaultShortcuts() {
        if (shortcutDao.count() == 0) {
            shortcutDao.insertAll(
                listOf(
                    ShortcutEntity(title = "Google", url = "https://www.google.com", colorHex = 0xFF4285F4, orderIndex = 0),
                    ShortcutEntity(title = "YouTube", url = "https://m.youtube.com", colorHex = 0xFFEA4335, orderIndex = 1),
                    ShortcutEntity(title = "Wikipedia", url = "https://en.m.wikipedia.org", colorHex = 0xFF34A853, orderIndex = 2),
                    ShortcutEntity(title = "GitHub", url = "https://github.com", colorHex = 0xFF24292F, orderIndex = 3),
                    ShortcutEntity(title = "Maps", url = "https://maps.google.com", colorHex = 0xFF1A73E8, orderIndex = 4),
                    ShortcutEntity(title = "News", url = "https://news.google.com", colorHex = 0xFFFBBC05, orderIndex = 5),
                    ShortcutEntity(title = "Translate", url = "https://translate.google.com", colorHex = 0xFF4285F4, orderIndex = 6),
                    ShortcutEntity(title = "Dino Game", url = "chrome://dino", colorHex = 0xFF5F6368, orderIndex = 7)
                )
            )
        }
    }

    suspend fun toggleBookmark(title: String, url: String): Boolean {
        val existing = bookmarkDao.getByUrl(url)
        return if (existing != null) {
            bookmarkDao.deleteById(existing.id)
            false
        } else {
            bookmarkDao.insert(
                BookmarkEntity(
                    title = title.ifBlank { url },
                    url = url
                )
            )
            true
        }
    }

    suspend fun updateBookmark(bookmark: BookmarkEntity) = bookmarkDao.update(bookmark)

    suspend fun deleteBookmark(id: Long) = bookmarkDao.deleteById(id)

    suspend fun recordHistory(title: String, url: String) {
        if (url.isBlank() || url.startsWith("chrome://") || url.startsWith("about:")) return
        historyDao.insert(
            HistoryEntity(
                title = title.ifBlank { url },
                url = url
            )
        )
    }

    suspend fun deleteHistoryItem(id: Long) = historyDao.deleteById(id)

    suspend fun clearHistorySince(sinceTimestamp: Long) {
        if (sinceTimestamp <= 0L) {
            historyDao.clearAll()
        } else {
            historyDao.deleteSince(sinceTimestamp)
        }
    }

    suspend fun searchLocalHistory(query: String): List<HistoryEntity> {
        if (query.isBlank()) return emptyList()
        return historyDao.searchTop(query)
    }

    suspend fun addToReadingList(title: String, url: String) {
        readingListDao.insert(
            ReadingListEntity(
                title = title.ifBlank { url },
                url = url
            )
        )
    }

    suspend fun setReadingListRead(id: Long, isRead: Boolean) = readingListDao.setReadStatus(id, isRead)

    suspend fun deleteReadingListItem(id: Long) = readingListDao.deleteById(id)

    suspend fun recordDownload(
        fileName: String,
        url: String,
        mimeType: String,
        sizeBytes: Long,
        status: String = "Completed"
    ): Long {
        return downloadDao.insert(
            DownloadEntity(
                fileName = fileName,
                url = url,
                mimeType = mimeType,
                sizeBytes = sizeBytes,
                status = status
            )
        )
    }

    suspend fun updateDownloadProgress(id: Long, status: String, sizeBytes: Long) {
        downloadDao.updateProgress(id, status, sizeBytes)
    }

    suspend fun deleteDownload(id: Long) = downloadDao.deleteById(id)

    suspend fun clearDownloads() = downloadDao.clearAll()

    suspend fun addShortcut(title: String, url: String) {
        val nextIndex = shortcutDao.count()
        shortcutDao.insert(
            ShortcutEntity(
                title = title,
                url = url,
                colorHex = 0xFF0B57D0,
                orderIndex = nextIndex
            )
        )
    }

    suspend fun deleteShortcut(id: Long) = shortcutDao.deleteById(id)

    suspend fun fetchSearchSuggestions(query: String): List<String> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return@withContext emptyList()
        runCatching {
            val encoded = URLEncoder.encode(trimmed, "UTF-8")
            val request = Request.Builder()
                .url("https://suggestqueries.google.com/complete/search?client=firefox&q=$encoded")
                .header("User-Agent", "Mozilla/5.0")
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@runCatching emptyList()
                val body = response.body?.string() ?: return@runCatching emptyList()
                val jsonArray = JSONArray(body)
                if (jsonArray.length() < 2) return@runCatching emptyList()
                val suggestionsArray = jsonArray.getJSONArray(1)
                buildList {
                    for (i in 0 until minOf(suggestionsArray.length(), 6)) {
                        add(suggestionsArray.getString(i))
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    suspend fun fetchDiscoverFeed(followingMode: Boolean): List<DiscoverArticle> = withContext(Dispatchers.IO) {
        val sources = if (followingMode) {
            listOf(
                FeedSource("The Verge", "https://www.theverge.com/rss/index.xml"),
                FeedSource("NASA", "https://www.nasa.gov/news-release/feed/"),
                FeedSource("BBC Technology", "https://feeds.bbci.co.uk/news/technology/rss.xml")
            )
        } else {
            listOf(
                FeedSource("BBC News", "https://feeds.bbci.co.uk/news/rss.xml"),
                FeedSource("NPR News", "https://feeds.npr.org/1001/rss.xml"),
                FeedSource("BBC Science", "https://feeds.bbci.co.uk/news/science_and_environment/rss.xml")
            )
        }

        val fetchedLists = coroutineScope {
            val rssJobs = sources.map { source ->
                async { fetchRssFeed(source) }
            }
            val wikiJob = async { fetchWikimediaFeatured() }
            rssJobs.awaitAll().flatten() + wikiJob.await()
        }

        // Interleave & prefer items with real original images from the feeds
        val unique = fetchedLists
            .filter { it.title.isNotBlank() && it.url.startsWith("http") }
            .distinctBy { it.url }

        val withImages = unique.filter { !it.imageUrl.isNullOrBlank() }
        val withoutImages = unique.filter { it.imageUrl.isNullOrBlank() }.take(4).map { article ->
            article.copy(imageUrl = fetchOgImage(article.url))
        }.filter { !it.imageUrl.isNullOrBlank() }

        (withImages + withoutImages).take(16)
    }

    private data class FeedSource(val name: String, val url: String)

    private fun fetchRssFeed(source: FeedSource): List<DiscoverArticle> {
        return runCatching {
            val request = Request.Builder()
                .url(source.url)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) Chrome/131.0.0.0 Mobile Safari/537.36")
                .build()
            val xml = httpClient.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching emptyList()
                resp.body?.string() ?: return@runCatching emptyList()
            }
            parseRssOrAtom(xml, source.name)
        }.getOrDefault(emptyList())
    }

    private fun parseRssOrAtom(xml: String, sourceName: String): List<DiscoverArticle> {
        val articles = mutableListOf<DiscoverArticle>()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(StringReader(xml))

        var inEntry = false
        var currentTag = ""
        var title = ""
        var link = ""
        var pubDate = ""
        var imageUrl: String? = null

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT && articles.size < 6) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    val name = parser.name?.lowercase() ?: ""
                    currentTag = name
                    if (name == "item" || name == "entry") {
                        inEntry = true
                        title = ""
                        link = ""
                        pubDate = ""
                        imageUrl = null
                    } else if (inEntry) {
                        when (name) {
                            "media:thumbnail", "media:content", "enclosure" -> {
                                val candidate = parser.getAttributeValue(null, "url")
                                val type = parser.getAttributeValue(null, "type") ?: ""
                                if (!candidate.isNullOrBlank() &&
                                    (type.isBlank() || type.startsWith("image") || candidate.contains("jpg", true) || candidate.contains("png", true) || candidate.contains("webp", true))
                                ) {
                                    if (imageUrl == null) imageUrl = normalizeImageUrl(candidate)
                                }
                            }
                            "link" -> {
                                val href = parser.getAttributeValue(null, "href")
                                val rel = parser.getAttributeValue(null, "rel")
                                if (!href.isNullOrBlank() && (rel == null || rel == "alternate") && link.isBlank()) {
                                    link = href.trim()
                                }
                            }
                        }
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inEntry) {
                        val text = parser.text ?: ""
                        when (currentTag) {
                            "title" -> if (title.isBlank()) title = cleanHtmlText(text)
                            "link" -> if (link.isBlank() && text.trim().startsWith("http")) link = text.trim()
                            "pubdate", "published", "updated", "dc:date" -> if (pubDate.isBlank()) pubDate = text.trim()
                            "description", "content", "content:encoded" -> {
                                if (imageUrl == null) {
                                    imageUrl = extractImgSrc(text)
                                }
                            }
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    val name = parser.name?.lowercase() ?: ""
                    if (name == "item" || name == "entry") {
                        inEntry = false
                        if (title.isNotBlank() && link.isNotBlank()) {
                            articles.add(
                                DiscoverArticle(
                                    id = "${sourceName}_${link.hashCode()}",
                                    title = title,
                                    source = sourceName,
                                    timeAgo = formatRelativeTime(pubDate),
                                    url = link,
                                    imageUrl = imageUrl
                                )
                            )
                        }
                    }
                    currentTag = ""
                }
            }
            eventType = parser.next()
        }
        return articles
    }

    private fun fetchWikimediaFeatured(): List<DiscoverArticle> {
        return runCatching {
            val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
            cal.add(Calendar.DAY_OF_MONTH, -1) // yesterday UTC is guaranteed populated
            val y = cal.get(Calendar.YEAR)
            val m = (cal.get(Calendar.MONTH) + 1).toString().padStart(2, '0')
            val d = cal.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0')
            val req = Request.Builder()
                .url("https://en.wikipedia.org/api/rest_v1/feed/featured/$y/$m/$d")
                .header("User-Agent", "ChromaBrowser/1.0")
                .build()
            val body = httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching emptyList()
                resp.body?.string() ?: return@runCatching emptyList()
            }
            val json = JSONObject(body)
            val results = mutableListOf<DiscoverArticle>()

            json.optJSONObject("tfa")?.let { tfa ->
                parseWikiArticleObj(tfa, "Wikipedia Featured", "Today")?.let { results.add(it) }
            }
            val mostRead = json.optJSONObject("mostread")?.optJSONArray("articles")
            if (mostRead != null) {
                for (i in 0 until minOf(mostRead.length(), 6)) {
                    val obj = mostRead.optJSONObject(i) ?: continue
                    parseWikiArticleObj(obj, "Wikipedia", "Trending")?.let { results.add(it) }
                }
            }
            results
        }.getOrDefault(emptyList())
    }

    private fun parseWikiArticleObj(obj: JSONObject, source: String, timeAgo: String): DiscoverArticle? {
        val title = obj.optJSONObject("titles")?.optString("normalized")
            ?: obj.optString("normalizedtitle").ifBlank { obj.optString("title") }
        val extract = obj.optString("extract")
        val displayTitle = if (extract.length > 24 && title.length < 36) {
            "$title — ${extract.take(90).trimEnd()}..."
        } else {
            title
        }
        val pageUrl = obj.optJSONObject("content_urls")?.optJSONObject("mobile")?.optString("page")
            ?: obj.optJSONObject("content_urls")?.optJSONObject("desktop")?.optString("page")
            ?: return null
        val thumb = obj.optJSONObject("thumbnail")?.optString("source")?.takeIf { it.startsWith("http") }
            ?: obj.optJSONObject("originalimage")?.optString("source")?.takeIf { it.startsWith("http") }
            ?: return null
        return DiscoverArticle(
            id = "wiki_${pageUrl.hashCode()}",
            title = displayTitle,
            source = source,
            timeAgo = timeAgo,
            url = pageUrl,
            imageUrl = thumb
        )
    }

    private fun fetchOgImage(articleUrl: String): String? {
        return runCatching {
            val req = Request.Builder()
                .url(articleUrl)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) Chrome/131.0.0.0 Mobile Safari/537.36")
                .build()
            val html = httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching null
                resp.body?.string()?.take(24_000) ?: return@runCatching null
            }
            val ogMatch = Regex(
                """<meta[^>]+property=["']og:image["'][^>]+content=["']([^"']+)["']""",
                RegexOption.IGNORE_CASE
            ).find(html) ?: Regex(
                """<meta[^>]+content=["']([^"']+)["'][^>]+property=["']og:image["']""",
                RegexOption.IGNORE_CASE
            ).find(html)
            ogMatch?.groupValues?.getOrNull(1)?.let { normalizeImageUrl(it) }
        }.getOrNull()
    }

    private fun extractImgSrc(html: String): String? {
        val match = Regex("""<img[^>]+src=["']([^"']+)["']""", RegexOption.IGNORE_CASE).find(html)
        return match?.groupValues?.getOrNull(1)?.let { normalizeImageUrl(it) }
    }

    private fun normalizeImageUrl(raw: String): String? {
        val trimmed = raw.trim().replace("&amp;", "&")
        return when {
            trimmed.startsWith("https://") || trimmed.startsWith("http://") -> trimmed
            trimmed.startsWith("//") -> "https:$trimmed"
            else -> null
        }
    }

    private fun cleanHtmlText(raw: String): String {
        return raw
            .replace(Regex("<[^>]*>"), "")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .trim()
    }

    private fun formatRelativeTime(rawDate: String): String {
        if (rawDate.isBlank()) return "Today"
        val patterns = listOf(
            "EEE, dd MMM yyyy HH:mm:ss Z",
            "EEE, dd MMM yyyy HH:mm:ss zzz",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ssXXX"
        )
        for (p in patterns) {
            val parsed = runCatching {
                SimpleDateFormat(p, Locale.US).parse(rawDate)
            }.getOrNull()
            if (parsed != null) {
                val diffMins = ((System.currentTimeMillis() - parsed.time) / 60_000L).coerceAtLeast(1L)
                return when {
                    diffMins < 60 -> "${diffMins}m"
                    diffMins < 1440 -> "${diffMins / 60}h"
                    else -> "${diffMins / 1440}d"
                }
            }
        }
        return "Today"
    }
}
