package com.mboxpro.app

import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.Socket
import java.net.URL
import java.net.URLEncoder
import java.security.KeyStore
import java.security.cert.X509Certificate
import java.util.concurrent.ConcurrentHashMap
import javax.net.ssl.HostnameVerifier
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLEngine
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509ExtendedTrustManager
import javax.net.ssl.X509TrustManager

/* ============================================================================
   FM FTP (https://103.179.128.246) — JSON API (same as the site's React app)
     /api/library                      → [{id,name,type:"MOVIE"|"TV_SHOW"}]
     /api/movies?library=&page=&limit= → {total,pages,current_page,data:[{id,title,year,poster_path,url,…}]}
     /api/movies/{id}
     /api/tv-shows?library=…           /api/tv-shows/{id}?fields=episodes
     /api/search?search=q
   Video file = host + item.url (e.g. /data/disk-1/movies/…/Movie.mkv)
   Posters    = host + /content-images/{movies|tv-shows}/posters/{poster_path}
   ============================================================================ */
internal var fmFtpCategories by mutableStateOf(emptyList<Category>())

internal object FmFtp {
    const val IP = "103.179.128.246"
    const val HOST = "https://$IP"
    private const val API = "$HOST/api"
    private val posterHints = ConcurrentHashMap<String, String>()
    fun posterHint(url: String): String? = posterHints[url]

    val fallbackCategories = listOf(
        Category("Hollywood", "$HOST/movies?category=2"),
        Category("Bollywood", "$HOST/movies?category=1"),
        Category("Indian Bangla", "$HOST/movies?category=7"),
        Category("TV Shows", "$HOST/tv-shows"),
        Category("🌐 Website", "$HOST/#web")
    )

    fun handles(url: String) = url.startsWith(HOST) && !url.endsWith("#web")

    /* --- the server uses an IP address with its own certificate: accept it for THIS IP only --- */
    @Volatile private var trustInstalled = false
    fun installTrust() {
        if (trustInstalled) return
        trustInstalled = true
        // X509ExtendedTrustManager exists only on Android 7+ (API 24); on Android 6 skip it instead of crashing
        if (android.os.Build.VERSION.SDK_INT < 24) return
        try {
            val tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm())
            tmf.init(null as KeyStore?)
            val def = tmf.trustManagers.filterIsInstance<X509TrustManager>().first()
            val tm = object : X509ExtendedTrustManager() {
                private fun ok(host: String?) = host == IP
                override fun checkClientTrusted(c: Array<X509Certificate>, a: String) = def.checkClientTrusted(c, a)
                override fun checkClientTrusted(c: Array<X509Certificate>, a: String, s: Socket?) = def.checkClientTrusted(c, a)
                override fun checkClientTrusted(c: Array<X509Certificate>, a: String, e: SSLEngine?) = def.checkClientTrusted(c, a)
                override fun checkServerTrusted(c: Array<X509Certificate>, a: String) = def.checkServerTrusted(c, a)
                override fun checkServerTrusted(c: Array<X509Certificate>, a: String, s: Socket?) {
                    try { def.checkServerTrusted(c, a) } catch (e: Exception) {
                        if (!ok(s?.inetAddress?.hostAddress)) throw e
                    }
                }
                override fun checkServerTrusted(c: Array<X509Certificate>, a: String, e: SSLEngine?) {
                    try { def.checkServerTrusted(c, a) } catch (ex: Exception) {
                        if (!ok(e?.peerHost)) throw ex
                    }
                }
                override fun getAcceptedIssuers(): Array<X509Certificate> = def.acceptedIssuers
            }
            val ctx = SSLContext.getInstance("TLS")
            ctx.init(null, arrayOf(tm), null)
            HttpsURLConnection.setDefaultSSLSocketFactory(ctx.socketFactory)
            val defVerifier = HttpsURLConnection.getDefaultHostnameVerifier()
            HttpsURLConnection.setDefaultHostnameVerifier(HostnameVerifier { host, session ->
                host == IP || defVerifier.verify(host, session)
            })
        } catch (_: Throwable) {
        }
    }

    private fun getJson(path: String, timeoutMs: Int = 15000): Any {
        installTrust()
        val conn = (URL("$API$path").openConnection() as HttpURLConnection).apply {
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) Chrome/131 Mobile Safari/537.36")
            setRequestProperty("Referer", "$HOST/")
        }
        val code = conn.responseCode
        val text = (if (code in 200..299) conn.inputStream else conn.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
        conn.disconnect()
        if (code !in 200..299) throw Exception("FM FTP: HTTP $code")
        val t = text.trim()
        return if (t.startsWith("[")) JSONArray(t) else JSONObject(t)
    }

    /** Load the site's libraries (Hollywood, Bollywood, …) as categories. */
    suspend fun loadCategories() = withContext(Dispatchers.IO) {
        if (fmFtpCategories.isNotEmpty()) return@withContext
        try {
            val r = getJson("/library", 10000)
            val arr = (r as? JSONArray) ?: (r as JSONObject).optJSONArray("data") ?: JSONArray()
            val movies = mutableListOf<Category>()
            val tv = mutableListOf<Category>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optInt("id")
                val name = o.optString("name").trim()
                if (name.isBlank()) continue
                if (o.optString("type").uppercase().contains("TV")) tv += Category(name, "$HOST/tv-shows?category=$id")
                else movies += Category(name, "$HOST/movies?category=$id")
            }
            if (movies.isNotEmpty() || tv.isNotEmpty()) fmFtpCategories = movies + tv + Category("🌐 Website", "$HOST/#web")
        } catch (_: Exception) {
        }
    }

    private fun q(url: String, key: String) = Regex("[?&]$key=([^&#]*)").find(url)?.groupValues?.get(1).orEmpty()

    fun fileUrl(path: String): String {
        val p = path.removePrefix("/var/www/html")
        return HOST + p.split("/").joinToString("/") { if (it.isEmpty()) it else Uri.encode(it) }
    }

    private fun posterUrl(o: JSONObject, kind: String): String? {
        val p = o.optString("poster_path").takeIf { it.isNotBlank() && it != "null" } ?: return null
        if (p.startsWith("http")) return p
        // same order as the website: server copy first, then TMDB
        return "$HOST/content-images/$kind/posters/$p||https://media.themoviedb.org/t/p/w342/${p.trimStart('/')}||https://image.tmdb.org/t/p/w342/${p.trimStart('/')}"
    }

    private fun titleOf(o: JSONObject): String {
        val t = o.optString("title").ifBlank { o.optString("name") }.trim()
        val y = o.optString("year").takeIf { it.isNotBlank() && it != "null" && it != "0" }
        return if (y != null && !t.contains(y)) "$t ($y)" else t
    }

    fun scan(url: String, timeoutMs: Int): Result<List<MediaEntry>> = try {
        val path = URL(url).path
        when {
            Regex("^/movies/\\d+").containsMatchIn(path) -> movie(path.substringAfter("/movies/").substringBefore("/"))
            Regex("^/tv-shows/\\d+").containsMatchIn(path) -> show(path.substringAfter("/tv-shows/").substringBefore("/"))
            path.startsWith("/tv-shows") -> list("tv-shows", url, timeoutMs)
            else -> list("movies", url, timeoutMs)
        }
    } catch (e: Exception) {
        Result.failure(e)
    }

    private fun list(kind: String, url: String, timeoutMs: Int): Result<List<MediaEntry>> {
        val lib = q(url, "category")
        val page = q(url, "page").toIntOrNull() ?: 1
        val r = getJson("/$kind?limit=40&page=$page&sort=release_date" + (if (lib.isNotBlank()) "&library=$lib" else ""), timeoutMs) as JSONObject
        val data = r.optJSONArray("data") ?: JSONArray()
        val out = mutableListOf<MediaEntry>()
        var seq = 0
        for (i in 0 until data.length()) {
            val o = data.optJSONObject(i) ?: continue
            val itemUrl = "$HOST/$kind/${o.optInt("id")}"
            posterUrl(o, kind)?.let { posterHints[itemUrl] = it }
            out += MediaEntry(titleOf(o), itemUrl, isFolder = true, isVideo = false, isImage = false, sourceOrder = seq++)
        }
        val pages = r.optInt("pages", 1)
        if (page < pages) {
            val base = url.replace(Regex("[?&]page=\\d+"), "")
            val next = base + (if (base.contains("?")) "&" else "?") + "page=${page + 1}"
            out += MediaEntry("» Load more (page ${page + 1}/$pages)", next, isFolder = true, isVideo = false, isImage = false, sourceOrder = seq++)
        }
        return Result.success(out)
    }

    private fun unwrap(r: Any): JSONObject = (r as? JSONObject)?.let { it.optJSONObject("data") ?: it } ?: JSONObject()

    /** The website plays through its stream endpoint (works for every file, even without a path in the JSON). */
    private fun streamUrl(type: String, id: Int) = "$API/stream/video/stream?type=$type&id=$id"

    private fun fileName(path: String, fallback: String): String =
        path.substringAfterLast("/").takeIf { it.contains(".") }?.let { Uri.decode(it) } ?: fallback

    private fun movie(id: String): Result<List<MediaEntry>> {
        val o = try { unwrap(getJson("/movies/$id")) } catch (_: Exception) { JSONObject() }
        val path = o.optString("url").ifBlank { o.optString("file_path") }
        val name = fileName(path, titleOf(o).ifBlank { "Movie" } + ".mp4")
        return Result.success(listOf(MediaEntry(name, streamUrl("movies", id.toInt()), isFolder = false, isVideo = true, isImage = false, sourceOrder = 0)))
    }

    private fun show(id: String): Result<List<MediaEntry>> {
        val o = unwrap(getJson("/tv-shows/$id?fields=episodes"))
        val eps = o.optJSONArray("episodes") ?: JSONArray().also { all ->
            val seasons = o.optJSONArray("seasons") ?: JSONArray()
            for (i in 0 until seasons.length()) {
                val se = seasons.optJSONObject(i) ?: continue
                val list = se.optJSONArray("episodes") ?: continue
                for (j in 0 until list.length()) list.optJSONObject(j)?.let { ep ->
                    if (!ep.has("season_number")) ep.put("season_number", se.optInt("season_number", i + 1))
                    all.put(ep)
                }
            }
        }
        val list = (0 until eps.length()).mapNotNull { eps.optJSONObject(it) }
            .sortedWith(compareBy({ it.optInt("season_number") }, { it.optInt("episode_number") }))
        val out = mutableListOf<MediaEntry>()
        list.forEachIndexed { i, e ->
            val epId = e.optInt("id")
            if (epId == 0) return@forEachIndexed
            val s = e.optInt("season_number")
            val n = e.optInt("episode_number")
            val nm = e.optString("name").takeIf { it.isNotBlank() && it != "null" }
            val label = "S%02dE%02d".format(s, n) + (nm?.let { " - $it" } ?: "")
            out += MediaEntry("$label.mp4", streamUrl("tv_shows", epId), isFolder = false, isVideo = true, isImage = false, sourceOrder = i)
        }
        return Result.success(out)
    }

    fun search(query: String): List<MediaEntry> = try {
        val r = getJson("/search?search=" + URLEncoder.encode(query, "UTF-8"), 12000)
        val out = mutableListOf<MediaEntry>()
        fun take(arr: JSONArray?, kind: String) {
            arr ?: return
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val k = when {
                    o.optString("type").uppercase().contains("TV") || o.has("number_of_seasons") -> "tv-shows"
                    else -> kind
                }
                val u = "$HOST/$k/${o.optInt("id")}"
                posterUrl(o, k)?.let { posterHints[u] = it }
                out += MediaEntry(titleOf(o), u, isFolder = true, isVideo = false, isImage = false, sourceOrder = out.size)
            }
        }
        when (r) {
            is JSONArray -> take(r, "movies")
            is JSONObject -> {
                take(r.optJSONArray("movies") ?: r.optJSONObject("movies")?.optJSONArray("data"), "movies")
                take(r.optJSONArray("tvShows") ?: r.optJSONArray("tv_shows") ?: r.optJSONObject("tvShows")?.optJSONArray("data"), "tv-shows")
                if (out.isEmpty()) take(r.optJSONArray("data"), "movies")
            }
        }
        out
    } catch (_: Exception) {
        emptyList()
    }
}
