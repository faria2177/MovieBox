package com.mboxpro.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import java.net.URL
import java.net.URLDecoder
import java.util.concurrent.ConcurrentHashMap

/* ============================================================================
   CinePlex BD (cineplexbd.net)
   Lists : /category.php?category=Hindi  (movies)   /tcategory.php?category=Korean+Series  (TV)
   Cards : <a href="view.php?id=80765&h="><img src="/uploads/…jpg" alt="Title"> … (movie)
           <a href="watch.php?id=35966&h="><img src="https://image.tmdb.org/…" alt="Title"> (TV series)
   Item pages: video links are read from the page (video.js sources / <video> / direct links / episode links);
   otherwise "Open on website" (the in-app browser can pass the video to the MBox player).
   ============================================================================ */
internal object CineplexSite {
    const val BASE = "http://cineplexbd.net/"
    private val posterHints = ConcurrentHashMap<String, String>()
    fun posterHint(url: String): String? = posterHints[url]

    private fun m(name: String, cat: String) = Category(name, "${BASE}category.php?category=$cat")
    private fun t(name: String, cat: String) = Category(name, "${BASE}tcategory.php?category=$cat")

    val categories = listOf(
        Category("Latest", "${BASE}index.php"),
        m("English", "English"), m("Hindi", "Hindi"), m("Bangla Movies", "Bangla+Movies"), m("Indian Bangla", "Indian+Bangla"),
        m("Dual Audio", "Dual+Audio"), m("Korean", "Korean"), m("Japanese", "Japanese"), m("Animation", "Animation"),
        m("Anime", "Anime"), m("Bangla Dubbed", "Bangla+Dubbed"), m("Hindi Dubbed English", "Hindi+Dubbed%2FEnglish+Movies"),
        m("Hindi Dubbed Tamil", "Hindi+Dubbed%2FTamil+Movies"), m("Punjabi", "Punjabi"), m("Pakistani", "Pakistani"),
        m("Foreign", "Foreign"), m("Documentary", "Documentary"),
        t("English Series", "English+Series"), t("Hindi Series", "Hindi+Series"), t("Web Series", "Web+Series"),
        t("Bangla Series", "Bangla+Series"), t("Bangla Drama", "Bangla+Drama"), t("Indian Bangla Drama", "Indian+Bangla+Drama"),
        t("Korean Series", "Korean+Series"), t("Chinese Series", "Chinese+Series"), t("Japanese Series", "Japanese+Series"),
        t("Pakistani Series", "Pakistani+Series"), t("Hindi Dubbed Series", "Hindi+Dubbed"), t("Bangla Dubbed Series", "Bangla+Dubbed"),
        t("Animation Series", "Animation+Series"), t("Documentary Series", "Documentary"), t("WWE", "WWE"),
        Category("🌐 Website", "${BASE}#web")
    )

    private fun host(url: String) = try { URL(url).host.lowercase().removePrefix("www.") } catch (_: Exception) { "" }
    fun handles(url: String) = host(url) == "cineplexbd.net" && !url.endsWith("#web")

    private val itemPath = Regex("/(view|watch|player|tview)\\.php\\?(series_)?id=\\d+")
    /** player.php:  const videoSrc = "/v/m/English%20Movies/…/Movie.mp4?md5=…&expires=…"; */
    private val videoSrcVar = Regex("videoSrc\\s*=\\s*[\"']([^\"']+)[\"']")
    private val mediaRegex = Regex("(https?:)?//[^\\s\"'<>\\\\]+?\\.(m3u8|mp4|mkv|m4v|webm|avi)(?![\\w/%.-])(\\?[^\\s\"'<>\\\\]*)?", RegexOption.IGNORE_CASE)
    private val playerSrc = Regex("sources\\s*:\\s*\\[(.*?)\\]", RegexOption.DOT_MATCHES_ALL)
    private val srcValue = Regex("(?:src|file)\\s*:\\s*['\"]([^'\"]+)['\"]")

    /** Re-open the page a video came from (refreshes the site's session for that video). */
    fun touch(page: String): Boolean = try {
        if (handles(page)) { get(page, 12000); true } else false
    } catch (_: Exception) {
        false
    }

    /** Fetch a page sharing cookies with the app's browser/player, so the session the site starts here
     *  (needed for /hls/… and /v/m/… video links) is also sent by the video player. */
    private fun get(url: String, timeoutMs: Int): Document {
        val cm = try { android.webkit.CookieManager.getInstance() } catch (_: Exception) { null }
        val conn = Jsoup.connect(url).userAgent(PLAYER_UA)
            .referrer(BASE).timeout(timeoutMs).followRedirects(true)
        cm?.getCookie(BASE)?.split(";")?.forEach { c ->
            val k = c.substringBefore("=").trim()
            if (k.isNotEmpty()) conn.cookie(k, c.substringAfter("=", "").trim())
        }
        val res = conn.execute()
        if (cm != null) {
            res.cookies().forEach { (k, v) -> cm.setCookie(BASE, "$k=$v; path=/") }
            try { cm.flush() } catch (_: Exception) {}
        }
        return res.parse()
    }

    private fun pageOf(url: String) = Regex("[?&]page=(\\d+)").find(url)?.groupValues?.get(1)?.toIntOrNull() ?: 1

    suspend fun scan(url: String, timeoutMs: Int): Result<List<MediaEntry>> = try {
        if (itemPath.containsMatchIn(url) && !url.endsWith("#web")) Result.success(scanItem(url.substringBefore("#"), timeoutMs))
        else {
            val list = scanList(url, timeoutMs)
            // series lists may be filled by JavaScript: let a hidden browser render the page and read the cards
            if (list.none { !it.name.startsWith("»") }) {
                val rendered = RenderedSite.scan(url).getOrNull().orEmpty().filter { !it.url.endsWith("#web") && itemPath.containsMatchIn(it.url) }
                rendered.forEach { e -> RenderedSite.posterHint(e.url)?.let { posterHints[e.url] = it } }
                Result.success(rendered.ifEmpty { list })
            } else Result.success(list)
        }
    } catch (e: Exception) {
        Result.failure(e)
    }

    private fun scanList(url: String, timeoutMs: Int): List<MediaEntry> {
        val doc = get(url, timeoutMs)
        val out = mutableListOf<MediaEntry>()
        val seen = HashSet<String>()
        // cards opened with onclick="location.href='tview.php?id=…'"
        doc.select("[onclick]").forEach { el ->
            val link = Regex("['\"]([^'\"]*(?:view|watch|player|tview)\\.php\\?(?:series_)?id=\\d+[^'\"]*)['\"]").find(el.attr("onclick"))?.groupValues?.get(1) ?: return@forEach
            val abs = try { URL(URL(url), link).toString() } catch (_: Exception) { return@forEach }
            val key = abs.substringBefore("&h=").substringBefore("#")
            if (!seen.add(key)) return@forEach
            val img = el.selectFirst("img")
            val title = img?.attr("alt")?.trim().orEmpty().ifBlank { el.selectFirst("p, h3, h4, h2")?.text()?.trim().orEmpty() }
            if (title.length < 2) return@forEach
            img?.absUrl("src")?.takeIf { it.isNotBlank() }?.let { posterHints[abs] = it.replace(" ", "%20") }
            out += MediaEntry(title, abs, isFolder = true, isVideo = false, isImage = false, sourceOrder = out.size)
        }
        doc.select("a[href]").forEach { a ->
            val href = a.absUrl("href")
            if (!itemPath.containsMatchIn(href)) return@forEach
            val key = href.substringBefore("&h=").substringBefore("#")
            if (!seen.add(key)) return@forEach
            val img = a.selectFirst("img") ?: a.parent()?.selectFirst("img") ?: a.parent()?.parent()?.selectFirst("img") ?: return@forEach
            val title = img.attr("alt").trim().ifBlank { a.selectFirst("[title]")?.attr("title")?.trim().orEmpty() }.ifBlank { a.selectFirst("p, h3, h4")?.text()?.trim().orEmpty() }.ifBlank { a.text().trim() }
            if (title.length < 2) return@forEach
            val year = a.select("span").map { it.text().trim() }.firstOrNull { Regex("^(19|20)\\d{2}$").matches(it) }
            // keep the link exactly as the site writes it (the "&h=" part may be required by view.php)
            val link = href.substringBefore("#")
            img.absUrl("src").takeIf { it.isNotBlank() }?.let { posterHints[link] = it.replace(" ", "%20") }
            out += MediaEntry(
                if (year != null && !title.contains(year)) "$title ($year)" else title,
                link, isFolder = true, isVideo = false, isImage = false, sourceOrder = out.size
            )
        }
        // next page (?page=N)
        val page = pageOf(url)
        val next = doc.select("a[href*=page=]").map { it.absUrl("href") }
            .filter { pageOf(it) == page + 1 }.firstOrNull()
            ?: doc.selectFirst("a[rel=next]")?.absUrl("href")?.takeIf { it.isNotBlank() }
        if (next != null && out.isNotEmpty()) out += MediaEntry("» Load more (page ${page + 1})", next, isFolder = true, isVideo = false, isImage = false, sourceOrder = out.size)
        return out
    }

    private suspend fun scanItem(url: String, timeoutMs: Int): List<MediaEntry> {
        var pageUrl = url
        var doc = get(url, timeoutMs)
        var html = doc.outerHtml().replace("\\/", "/").replace("&amp;", "&")
        // movie pages play from player.php?id=… — open it when this page has no video itself
        val id0 = Regex("[?&]id=(\\d+)").find(url)?.groupValues?.get(1)?.takeUnless { url.contains("series_id=") }
        if (!videoSrcVar.containsMatchIn(html) && id0 != null && !url.contains("/player.php")) {
            val playerUrl = doc.select("a[href*=player.php?id=$id0]").firstOrNull()?.absUrl("href")
                ?: if (url.contains("/view.php")) "${BASE}player.php?id=$id0" else null
            if (playerUrl != null) {
                try {
                    val d2 = get(playerUrl, timeoutMs)
                    val h2 = d2.outerHtml().replace("\\/", "/").replace("&amp;", "&")
                    if (videoSrcVar.containsMatchIn(h2)) { doc = d2; html = h2; pageUrl = playerUrl }
                } catch (_: Exception) {
                }
            }
        }
        val vids = LinkedHashSet<String>()
        videoSrcVar.findAll(html).forEach { m ->
            val v = m.groupValues[1].trim()
            if (v.isNotBlank()) vids += try { URL(URL(pageUrl), v).toString() } catch (_: Exception) { v }
        }
        playerSrc.findAll(html).forEach { b -> srcValue.findAll(b.groupValues[1]).forEach { vids += it.groupValues[1].trim() } }
        doc.select("video[src], source[src], a[href], [data-src], [data-url], [data-file]").forEach { el ->
            listOf("src", "href", "data-src", "data-url", "data-file").forEach { attr ->
                val v = el.absUrl(attr)
                if (v.startsWith("http") && mediaRegex.matches(v.substringBefore("#"))) vids += v
            }
        }
        if (vids.isEmpty()) mediaRegex.findAll(html).forEach { vids += it.value }
        val out = mutableListOf<MediaEntry>()
        vids.map { if (it.startsWith("//")) "http:$it" else it }.filter { it.startsWith("http") }
            .map { it.replace(" ", "%20") }.distinct().forEach { v ->
                VideoReferers.put(v, pageUrl)
                val path = try { URL(v).path } catch (_: Exception) { v }
                val p = if (path.endsWith("/playlist.m3u8") || path.endsWith("/index.m3u8")) path.substringBeforeLast("/") else path
                val name = try { URLDecoder.decode(p.substringAfterLast("/"), "UTF-8") } catch (_: Exception) { p.substringAfterLast("/") }
                out += MediaEntry(name.ifBlank { "Video" }, v, isFolder = false, isVideo = true, isImage = false, sourceOrder = out.size)
            }
        // ---- series: episode cards  watch.php?id=35967&season=1&ep=2&autoplay=1#ep-2 ----
        val finalUrl = doc.location().ifBlank { pageUrl }
        val sid = Regex("[?&]id=(\\d+)").find(finalUrl)?.groupValues?.get(1)
            ?: Regex("[?&](?:series_)?id=(\\d+)").find(url)?.groupValues?.get(1)
        if (sid != null) {
            data class Ep(val season: Int, val ep: Int, val link: String, val title: String)
            val eps = LinkedHashMap<String, Ep>()
            val seasons = LinkedHashMap<Int, String>()
            doc.select("a[href]").forEach { a ->
                val h = a.absUrl("href").substringBefore("#")
                if (!h.contains("id=$sid") || !itemPath.containsMatchIn(h)) return@forEach
                val season = Regex("[?&]season=(\\d+)").find(h)?.groupValues?.get(1)?.toIntOrNull() ?: 1
                val ep = Regex("[?&](?:ep|episode|e)=(\\d+)").find(h)?.groupValues?.get(1)?.toIntOrNull()
                if (ep == null) {
                    if (h.contains("season=")) if (!seasons.containsKey(season)) seasons[season] = h
                    return@forEach
                }
                val t = a.selectFirst("h3, h4, .ep-title, [class*=title]")?.text()?.trim().orEmpty()
                if (!eps.containsKey("$season-$ep")) eps["$season-$ep"] = Ep(season, ep, h, t)
            }
            if (eps.isNotEmpty()) {
                val currentSeason = Regex("[?&]season=(\\d+)").find(finalUrl)?.groupValues?.get(1)?.toIntOrNull() ?: eps.values.first().season
                val list = eps.values.sortedWith(compareBy({ it.season }, { it.ep }))
                val gate = Semaphore(6)
                val resolved = coroutineScope {
                    list.map { e ->
                        async(Dispatchers.IO) {
                            gate.withPermit {
                                try {
                                    val d = get(e.link, timeoutMs)
                                    d.select("video source[src], video[src], source[src]").map { it.absUrl("src") }.firstOrNull { it.startsWith("http") }
                                        ?: videoSrcVar.find(d.outerHtml())?.groupValues?.get(1)?.let { URL(URL(e.link), it).toString() }
                                } catch (_: Exception) {
                                    null
                                }
                            }
                        }
                    }.awaitAll()
                }
                out.clear()
                list.forEachIndexed { i, e ->
                    val label = "S%02dE%02d".format(e.season, e.ep) + (if (e.title.isNotBlank() && !e.title.matches(Regex("(?i)(episode|ep|e)\\s*\\d+"))) " - ${e.title}" else "")
                    val v = resolved[i]?.replace(" ", "%20")
                    if (v != null) {
                        VideoReferers.put(v, e.link)
                        out += MediaEntry("$label.mp4", v, isFolder = false, isVideo = true, isImage = false, sourceOrder = i)
                    } else {
                        out += MediaEntry(label, e.link, isFolder = true, isVideo = false, isImage = false, sourceOrder = i)
                    }
                }
                seasons.filterKeys { it != currentSeason }.toSortedMap().forEach { (n, link) ->
                    out += MediaEntry("Season $n", link, isFolder = true, isVideo = false, isImage = false, sourceOrder = out.size)
                }
                return out
            }
        }
        if (vids.isEmpty()) out += MediaEntry("🌐 Open on website", url.substringBefore("#") + "#web", isFolder = true, isVideo = false, isImage = false, sourceOrder = out.size)
        return out
    }
}
