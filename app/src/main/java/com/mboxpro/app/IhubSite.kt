package com.mboxpro.app

import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

/* ============================================================================
   iHub (ihub.live) — server-rendered movie site.
   Cards: <div class="gPoster" onclick="location.href='…/watch/slug.html'"><img src="…resizer.php?file=poster_image/1.jpg…" alt="Title">
   Watch pages need the site's own player (login may be required) → we look for direct video links,
   otherwise offer "Open on website" (the in-app browser can hand the video to MBox player).
   ============================================================================ */
/** Page each video link was found on — sent as Referer when playing/downloading (many servers answer 403 without it). */
internal object VideoReferers {
    private val map = java.util.concurrent.ConcurrentHashMap<String, String>()
    fun put(video: String, page: String) { map[video] = page }
    fun get(video: String): String? = map[video]
}

internal object IhubSite {
    const val BASE = "http://www.ihub.live/"
    private val posterHints = ConcurrentHashMap<String, String>()
    fun posterHint(url: String): String? = posterHints[url]

    val categories = listOf(
        Category("Movies", "${BASE}movies/filter"),
        Category("TV Series", "${BASE}tv-series.html"),
        Category("Featured", BASE),
        Category("2026", "${BASE}year/2026.html"),
        Category("2025", "${BASE}year/2025.html"),
        Category("Action", "${BASE}genre/action.html"),
        Category("Drama", "${BASE}genre/drama.html"),
        Category("Thriller", "${BASE}genre/thriller.html"),
        Category("Comedy", "${BASE}genre/comedy.html"),
        Category("Romance", "${BASE}genre/romance.html"),
        Category("Horror", "${BASE}genre/horror.html"),
        Category("🌐 Website", "${BASE}#web")
    )

    private fun host(url: String) = try { URL(url).host.lowercase().removePrefix("www.") } catch (_: Exception) { "" }
    fun handles(url: String) = host(url) == "ihub.live" && !url.endsWith("#web")

    private val itemPath = Regex("/watch/[^'\"#?]+\\.html")
    // a ".mp4" that continues with "/" is a folder of an HLS stream (…/movie.mp4/playlist.m3u8), not the file itself
    private val mediaRegex = Regex("(https?:)?//[^\\s\"'<>\\\\]+?\\.(m3u8|mp4|mkv|m4v|webm)(?![\\w/%.-])(\\?[^\\s\"'<>\\\\]*)?", RegexOption.IGNORE_CASE)
    /** video.js player config: sources: [ { src: '…', type: '…' } ] */
    private val playerSrc = Regex("sources\\s*:\\s*\\[(.*?)\\]", RegexOption.DOT_MATCHES_ALL)
    private val srcValue = Regex("src\\s*:\\s*['\"]([^'\"]+)['\"]")

    private fun bigger(img: String) = img
        .replace(Regex("width=\\d+"), "width=342")
        .replace(Regex("height=\\d+"), "height=513")
        .replace(Regex("quality=\\d+"), "quality=85")

    private fun get(url: String, timeoutMs: Int): Document =
        Jsoup.connect(url).userAgent("Mozilla/5.0 (Linux; Android 13) Chrome/131 Mobile Safari/537.36")
            .referrer(BASE).timeout(timeoutMs).followRedirects(true).get()

    fun scan(url: String, timeoutMs: Int): Result<List<MediaEntry>> = try {
        when {
            url.contains("/watch/") -> scanItem(url, timeoutMs)
            url.contains("/tv-series.html") -> scanSeriesAjax(url, timeoutMs)
            else -> scanList(url, timeoutMs)
        }
    } catch (e: Exception) {
        Result.failure(e)
    }

    /** Series page fills its grid by POST /filter_tvseries/{page} → {"movie_list": html, "pagination_link": html} */
    private fun scanSeriesAjax(url: String, timeoutMs: Int): Result<List<MediaEntry>> {
        val page = Regex("[?&]page=(\\d+)").find(url)?.groupValues?.get(1)?.toIntOrNull() ?: 1
        val body = Jsoup.connect("${BASE}filter_tvseries/$page")
            .userAgent("Mozilla/5.0 (Linux; Android 13) Chrome/131 Mobile Safari/537.36")
            .referrer("${BASE}tv-series.html")
            .header("X-Requested-With", "XMLHttpRequest")
            .data("action", "fetch_data")
            .data("minimum_rating", "1")
            .data("maximum_rating", "10")
            .data("sort", "desc")
            .data("page", page.toString())
            .ignoreContentType(true)
            .timeout(timeoutMs)
            .method(org.jsoup.Connection.Method.POST)
            .execute().body()
        val json = org.json.JSONObject(body.trim())
        val html = "<div>" + json.optString("movie_list") + "</div><div id=pg>" + json.optString("pagination_link") + "</div>"
        val doc = Jsoup.parse(html, BASE)
        val out = cardsFrom(doc).toMutableList()
        val hasNext = doc.select("#pg a[data-ci-pagination-page]").any { (it.attr("data-ci-pagination-page").toIntOrNull() ?: 0) > page }
        if (hasNext) out += MediaEntry("» Load more (page ${page + 1})", "${BASE}tv-series.html?page=${page + 1}", isFolder = true, isVideo = false, isImage = false, sourceOrder = out.size)
        return Result.success(out)
    }

    private fun scanList(url: String, timeoutMs: Int): Result<List<MediaEntry>> {
        val doc = get(url, timeoutMs)
        val out = cardsFrom(doc).toMutableList()
        val next = doc.selectFirst("a[rel=next], ul.pagination li.active + li a, a.next")
            ?.absUrl("href")?.takeIf { it.isNotBlank() && it != url && !it.endsWith("#") }
        if (next != null) out += MediaEntry("» Load more", next, isFolder = true, isVideo = false, isImage = false, sourceOrder = out.size)
        return Result.success(out)
    }

    private fun cardsFrom(doc: Document): List<MediaEntry> {
        val out = mutableListOf<MediaEntry>()
        val seen = HashSet<String>()
        var seq = 0
        fun add(link: String, title: String?, img: String?) {
            val u = link.substringBefore("#")
            if (!itemPath.containsMatchIn(u) || !seen.add(u)) return
            val t = title?.replace(Regex("\\s+"), " ")?.trim().orEmpty()
            if (t.length < 2) return
            if (!img.isNullOrBlank()) posterHints[u] = if (u.contains("/watch/")) bigger(img) else img
            out += MediaEntry(t, u, isFolder = true, isVideo = false, isImage = false, sourceOrder = seq++)
        }
        // cards opened by onclick
        doc.select("[onclick*=location.href]").forEach { el ->
            val link = Regex("location\\.href='([^']+)'").find(el.attr("onclick"))?.groupValues?.get(1) ?: return@forEach
            val img = el.selectFirst("img")
            val title = img?.attr("alt")?.takeIf { it.isNotBlank() }
                ?: el.selectFirst(".product-title, h3, h4, h5")?.text()
                ?: el.parent()?.selectFirst(".product-title")?.text()
            add(if (link.startsWith("http")) link else URL(URL(BASE), link).toString(), title, img?.absUrl("src"))
        }
        // cards that are plain links with an image
        doc.select("a[href]").forEach { a ->
            val href = a.absUrl("href")
            if (!itemPath.containsMatchIn(href)) return@forEach
            val img = a.selectFirst("img") ?: a.parent()?.selectFirst("img") ?: a.parent()?.parent()?.selectFirst("img")
            val title = img?.attr("alt")?.takeIf { it.isNotBlank() } ?: a.text()
            add(href, title, img?.absUrl("src"))
        }
        return out
    }

    private fun scanItem(url: String, timeoutMs: Int): Result<List<MediaEntry>> {
        val doc = get(url, timeoutMs)
        val out = mutableListOf<MediaEntry>()
        var seq = 0
        val title = doc.selectFirst("h1, h2.title, .movie-title")?.text()?.trim().orEmpty()
        // direct video links in the page (sources, download buttons, player config)
        val vids = LinkedHashSet<String>()
        doc.select("video[src], source[src], a[href]").forEach { e ->
            val u = e.absUrl(if (e.hasAttr("src")) "src" else "href")
            if (mediaRegex.matches(u.substringBefore("#"))) vids += u
        }
        val html = doc.outerHtml()
        playerSrc.findAll(html).forEach { block ->
            srcValue.findAll(block.groupValues[1]).forEach { m ->
                val v = m.groupValues[1].trim()
                if (v.startsWith("http") || v.startsWith("//")) vids += if (v.startsWith("//")) "http:$v" else v
            }
        }
        if (vids.isEmpty()) mediaRegex.findAll(html).forEach { m -> vids += m.value.let { if (it.startsWith("//")) "http:$it" else it } }
        vids.forEach { v ->
            VideoReferers.put(v, url)
            val name = try {
                val path = URL(v).path.let { if (it.endsWith("/playlist.m3u8") || it.endsWith("/index.m3u8")) it.substringBeforeLast("/") else it }
                java.net.URLDecoder.decode(path.substringAfterLast("/"), "UTF-8")
            } catch (_: Exception) {
                v.substringAfterLast("/")
            }
            out += MediaEntry(name.ifBlank { title.ifBlank { "Video" } }, v, isFolder = false, isVideo = true, isImage = false, sourceOrder = seq++)
        }
        // episodes / seasons (links that stay on the same watch page with a key/episode)
        val base = url.substringBefore("?")
        doc.select("a[href]").forEach { a ->
            val h = a.absUrl("href")
            if (h.startsWith(base) && h != url && (h.contains("?") || h.contains("episode", true))) {
                if (vids.isNotEmpty() && a.text().trim().startsWith("Server", true)) return@forEach
                val t = a.text().trim().ifBlank { a.attr("title") }
                if (t.isNotBlank() && out.none { it.url == h }) out += MediaEntry(t, h, isFolder = true, isVideo = false, isImage = false, sourceOrder = seq++)
            }
        }
        if (vids.isEmpty()) {
            out += MediaEntry("🌐 Open on website", url.substringBefore("#") + "#web", isFolder = true, isVideo = false, isImage = false, sourceOrder = seq++)
        }
        return Result.success(out)
    }
}
