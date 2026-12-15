package com.mboxpro.app

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLDecoder
import java.net.URLEncoder

/* ============================================================================
   নাম পরিষ্কার: "War Machine 1080p WEB-DL [Multi Audio] (2026)" → "War Machine" + 2026
   ============================================================================ */
internal data class CleanTitle(val title: String, val year: String)

internal fun cleanMediaTitle(raw: String): CleanTitle {
    var s = raw.trim().trimEnd('/').replace(Regex("\\.(mkv|mp4|avi|m4v|webm)$", RegexOption.IGNORE_CASE), "")
    var year = ""
    val re = Regex("(?:^|[\\s.(_\\[-])((?:19|20)\\d{2})(?=$|[\\s.)_\\]-])")
    re.find(s)?.let { m ->
        if (m.range.first > 0) {
            year = m.groupValues[1]
            s = s.substring(0, m.range.first)
        }
    }
    s = s.replace(Regex("[._]"), " ")
        .replace(Regex("\\((?:TV|Mini).*$", RegexOption.IGNORE_CASE), "")
        .replace(Regex("\\[[^\\]]*]"), "")
        .replace(Regex("\\b(480|720|1080|2160)p\\b.*$", RegexOption.IGNORE_CASE), "")
        .replace(Regex("(?i)\\b(web[- ]?dl|webrip|bluray|brrip|hdrip|hdtv|x264|x265|hevc|10bit|dual audio|multi audio|esub|amzn|nf|dsnp)\\b.*$"), "")
        .replace(Regex("[\\s(\\-–]+$"), "")
        .replace(Regex("\\s+"), " ")
        .trim()
    if (s.length < 2) s = raw.trim()
    return CleanTitle(s, year)
}

/** কার্ডে দেখানোর নাম (বছর ছাড়া) */
internal fun prettyTitle(raw: String): String = cleanMediaTitle(raw).title

/** বছর: আগে পরিষ্কার নাম থেকে, না পেলে যেকোনো জায়গা থেকে */
internal fun prettyYear(raw: String): String = cleanMediaTitle(raw).year.ifBlank { yearOf(raw) }

private fun normTitle(s: String) = s.lowercase().replace("&", "and").replace(Regex("[^a-z0-9]+"), "")

/* ============================================================================
   ছবি নামানো — redirect (http↔https), User-Agent, স্পেস ঠিক করা
   ============================================================================ */
internal fun fetchImageBytes(rawUrl: String): ByteArray? {
    // "a||b" = try several sources in order (e.g. server copy, then TMDB)
    if (rawUrl.contains("||")) return rawUrl.split("||").firstNotNullOfOrNull { u -> u.trim().takeIf { it.isNotBlank() }?.let { fetchImageBytes(it) } }
    var current = rawUrl.trim().replace(" ", "%20")
    repeat(6) {
        val u = try { URL(current) } catch (_: Exception) { return null }
        val conn = (u.openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 12000
            instanceFollowRedirects = false
            setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/131 Mobile Safari/537.36")
            setRequestProperty("Accept", "image/avif,image/webp,image/*,*/*;q=0.8")
            setRequestProperty("Referer", "${u.protocol}://${u.host}/")
        }
        try {
            val code = conn.responseCode
            if (code in 300..399) {
                val loc = conn.getHeaderField("Location") ?: return null
                current = URL(u, loc.replace(" ", "%20")).toString()
                return@repeat
            }
            if (code !in 200..299) return null
            return conn.inputStream.use { it.readBytes() }
        } catch (_: Exception) {
            return null
        } finally {
            conn.disconnect()
        }
    }
    return null
}

/* ============================================================================
   ফোল্ডারে ছবি না থাকলে নাম দিয়ে পোস্টার খোঁজা
   Circle FTP → new.circleftp.net ক্যাটালগ (Circle-এর নিজের অ্যাপের মতো); অন্যগুলো → TMDB (key থাকলে)
   ============================================================================ */
internal object TitlePoster {
    private const val CIRCLE_API = "http://new.circleftp.net:5000/api"
    private const val CIRCLE_IMG = "http://new.circleftp.net:5000/uploads/"
    private val cache = HashMap<String, String?>()
    private val yearFolder = Regex("^\\s*((19|20)\\d{2}(\\s*[-–]\\s*(19|20)\\d{2})?|[a-z0-9]|[0-9]+\\s*-\\s*[0-9]+|#|0-9|a-z|season\\s*\\d+.*|s\\d+.*)\\s*$", RegexOption.IGNORE_CASE)

    private fun lastName(url: String): String = try {
        URLDecoder.decode(URL(url).path.trimEnd('/').substringAfterLast("/"), "UTF-8")
    } catch (_: Exception) {
        ""
    }

    suspend fun find(context: Context, folderUrl: String, nameOverride: String? = null): String? = withContext(Dispatchers.IO) {
        val name = nameOverride?.takeIf { it.isNotBlank() } ?: lastName(folderUrl)
        if (name.isBlank() || yearFolder.matches(name)) return@withContext null
        val ct = cleanMediaTitle(name)
        if (ct.title.length < 2) return@withContext null
        val key = normTitle(ct.title) + "|" + ct.year
        synchronized(cache) { if (cache.containsKey(key)) return@withContext cache[key] }
        val host = try { URL(folderUrl).host.lowercase() } catch (_: Exception) { "" }
        var poster: String? = null
        if (host.contains("circleftp")) poster = fromCircle(ct)
        if (poster == null && Tmdb.key(context).isNotBlank()) {
            poster = try {
                Tmdb.lookup(context, ct.title + if (ct.year.isNotBlank()) " (${ct.year})" else "", looksLikeSeries(folderUrl, name))?.poster
            } catch (_: Exception) {
                null
            }
        }
        synchronized(cache) { cache[key] = poster }
        poster
    }

    private fun fromCircle(ct: CleanTitle): String? = try {
        val conn = (URL("$CIRCLE_API/posts?order=desc&page=1&limit=10&searchTerm=" + URLEncoder.encode(ct.title, "UTF-8"))
            .openConnection() as HttpURLConnection).apply {
            connectTimeout = 6000
            readTimeout = 8000
            setRequestProperty("Accept", "application/json")
        }
        val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
        conn.disconnect()
        val posts = json.optJSONArray("posts") ?: JSONArray()
        val wanted = normTitle(ct.title)
        var best: JSONObject? = null
        for (i in 0 until posts.length()) {
            val p = posts.optJSONObject(i) ?: continue
            val n = normTitle(p.optString("name").ifBlank { p.optString("title") })
            if (n != wanted) continue
            if (best == null) best = p
            if (ct.year.isNotBlank() && p.opt("year")?.toString() == ct.year) { best = p; break }
        }
        val img = best?.optString("imageSm")?.ifBlank { best.optString("image") }
        if (img.isNullOrBlank() || img == "null") null
        else if (img.startsWith("http")) img else CIRCLE_IMG + android.net.Uri.encode(img)
    } catch (_: Exception) {
        null
    }
}

/* ============================================================================
   Circle FTP New — সার্ভার থেকে সব ক্যাটাগরি
   ============================================================================ */
internal var circleNewCategories by mutableStateOf(emptyList<Category>())

internal object CircleNewCategories {
    /** Circle-এর নিজের অ্যাপে যে ভিডিও ক্যাটাগরিগুলো দেখায় (ক্রমসহ) */
    private val videoIds = listOf(6, 2, 4, 3, 7, 8, 1, 20, 9, 22, 21, 5, 238, 85, 251, 15)
    private var loaded = false

    suspend fun load() = withContext(Dispatchers.IO) {
        if (loaded) return@withContext
        try {
            val byId = HashMap<Int, String>()
            try {
                val conn = (URL("http://new.circleftp.net:5000/api/categories").openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8000
                    readTimeout = 20000
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("User-Agent", "Mozilla/5.0")
                }
                val text = conn.inputStream.bufferedReader().use { it.readText() }.trim()
                conn.disconnect()
                val arr = if (text.startsWith("[")) JSONArray(text) else JSONObject(text).let { o ->
                    o.optJSONArray("categories") ?: o.optJSONArray("data") ?: o.optJSONArray("result") ?: JSONArray()
                }
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id").toIntOrNull() ?: continue
                    byId[id] = o.optString("name").ifBlank { o.optString("title") }.trim()
                }
            } catch (_: Exception) {
            }
            if (videoIds.count { it in byId } < 4) byId.putAll(CircleNewNames.byHome().filterKeys { it !in byId })
            val missing = videoIds.filter { it !in byId }
            if (missing.isNotEmpty()) byId.putAll(CircleNewNames.byPosts(missing))
            val list = videoIds.mapNotNull { id ->
                byId[id]?.takeIf { it.isNotBlank() }?.let { Category(it, "http://new.circleftp.net/category/$id") }
            }
            if (list.isNotEmpty()) {
                circleNewCategories = list
                loaded = true
            }
        } catch (_: Exception) {
        }
    }
}
