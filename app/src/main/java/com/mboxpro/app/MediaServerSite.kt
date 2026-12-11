package com.mboxpro.app

import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import java.net.URL
import java.net.URLDecoder
import java.util.concurrent.ConcurrentHashMap

/* ============================================================================
   "Media Server" (http://103.225.94.27/mediaserver/) — WordPress + StreamTube theme
   Lists : /index.php/categories/movies/english/   (+ /page/2/ …)
   Cards : <article class="… type-video …"> <a class="post-permalink" title="Name (2026)" href="…/index.php/video/JxboOrzbgw/">
           thumbnail: style="background-image:url(…)" or <img class="wp-post-image">
   Video pages: <video>/<source>, direct file links or an embed iframe are read; otherwise "Open on website".
   ============================================================================ */
internal object MediaServerSite {
    const val HOST = "103.225.94.27"
    const val BASE = "http://$HOST/mediaserver/"
    private const val CAT = "${BASE}index.php/categories/"
    private val posterHints = ConcurrentHashMap<String, String>()
    fun posterHint(url: String): String? = posterHints[url]

    val categories = listOf(
        Category("Latest", BASE),
        Category("Movies", "${CAT}movies/"),
        Category("English", "${CAT}movies/english/"),
        Category("Hindi", "${CAT}movies/hindi-movies/"),
        Category("Bollywood Exclusive", "${CAT}bollywood-exclusive/"),
        Category("Hindi Dubbed (South)", "${CAT}movies/southindianhindi-dubbed/"),
        Category("Bangla (BD)", "${CAT}movies/banglabd/"),
        Category("Bangla (Kolkata)", "${CAT}movies/bangla-kolkata/"),
        Category("Korean", "${CAT}movies/korean/"),
        Category("Chinese", "${CAT}movies/chiness-movie/"),
        Category("Animated", "${CAT}movies/animated/"),
        Category("4K", "${CAT}movies/4k/"),
        Category("3D", "${CAT}movies/3d/"),
        Category("Punjabi", "${CAT}movies/punjabi/"),
        Category("Pakistani", "${CAT}movies/pakistani/"),
        Category("Documentary", "${CAT}movies/documentaried/"),
        Category("Bangla Drama", "${CAT}tv-show/bangla-drama/"),
        Category("Hindi Drama", "${CAT}tv-show/hindi-drama/"),
        Category("English Drama", "${CAT}tv-show/english-drama/"),
        Category("Cartoon", "${CAT}kids/cartoon/"),
        Category("Music Video", "${CAT}music/video/"),
        Category("🌐 Website", "${BASE}#web")
    )

    fun handles(url: String) = try {
        val u = URL(url); u.host == HOST && u.path.startsWith("/mediaserver") && !url.endsWith("#web")
    } catch (_: Exception) {
        false
    }

    private val mediaRegex = Regex("(https?:)?//[^\\s\"'<>\\\\]+?\\.(m3u8|mp4|mkv|m4v|webm|avi)(?![\\w/%.-])(\\?[^\\s\"'<>\\\\]*)?", RegexOption.IGNORE_CASE)

    private fun get(url: String, timeoutMs: Int): Document =
        Jsoup.connect(url).userAgent(PLAYER_UA).referrer(BASE).timeout(timeoutMs).followRedirects(true).get()

    private fun pageOf(url: String) = Regex("/page/(\\d+)/?").find(url)?.groupValues?.get(1)?.toIntOrNull() ?: 1

    fun scan(url: String, timeoutMs: Int): Result<List<MediaEntry>> = try {
        Result.success(if (url.contains("/index.php/video/")) scanItem(url.substringBefore("#"), timeoutMs) else scanList(url, timeoutMs))
    } catch (e: Exception) {
        Result.failure(e)
    }

    private fun scanList(url: String, timeoutMs: Int): List<MediaEntry> {
        val doc = get(url, timeoutMs)
        val out = mutableListOf<MediaEntry>()
        val seen = HashSet<String>()
        doc.select("article.type-video, article.video").forEach { art ->
            val a = art.selectFirst("a.post-permalink[href], h2 a[href], h3 a[href], a[href*=/index.php/video/]") ?: return@forEach
            val link = a.absUrl("href").substringBefore("#")
            if (!link.contains("/index.php/video/") || !seen.add(link)) return@forEach
            val title = a.attr("title").trim().ifBlank { art.selectFirst(".post-title, h2, h3")?.text()?.trim().orEmpty() }
            if (title.isBlank()) return@forEach
            val img = art.selectFirst("img.wp-post-image, img")?.absUrl("src")?.takeIf { it.isNotBlank() }
                ?: Regex("url\\(['\"]?([^'\")]+)").find(art.selectFirst("[style*=background-image]")?.attr("style").orEmpty())?.groupValues?.get(1)
            if (!img.isNullOrBlank()) posterHints[link] = img
            out += MediaEntry(title, link, isFolder = true, isVideo = false, isImage = false, sourceOrder = out.size)
        }
        val page = pageOf(url)
        val next = doc.selectFirst("a.next, a[rel=next], .pagination a.next")?.absUrl("href")?.takeIf { it.isNotBlank() }
            ?: doc.select("a[href*=/page/]").map { it.absUrl("href") }.firstOrNull { pageOf(it) == page + 1 }
        if (next != null && out.isNotEmpty()) out += MediaEntry("» Load more (page ${page + 1})", next, isFolder = true, isVideo = false, isImage = false, sourceOrder = out.size)
        return out
    }

    private fun videosIn(doc: Document): LinkedHashSet<String> {
        val vids = LinkedHashSet<String>()
        doc.select("video[src], video source[src], source[src], a[href], [data-src], [data-url], [data-file]").forEach { el ->
            listOf("src", "href", "data-src", "data-url", "data-file").forEach { attr ->
                val v = el.absUrl(attr)
                if (v.startsWith("http") && mediaRegex.matches(v.substringBefore("#"))) vids += v
            }
        }
        if (vids.isEmpty()) {
            val html = doc.outerHtml().replace("\\/", "/").replace("&amp;", "&")
            mediaRegex.findAll(html).forEach { vids += if (it.value.startsWith("//")) "http:${it.value}" else it.value }
        }
        return vids
    }

    private fun scanItem(url: String, timeoutMs: Int): List<MediaEntry> {
        val doc = get(url, timeoutMs)
        var vids = videosIn(doc)
        var ref = url
        if (vids.isEmpty()) {
            // StreamTube often plays inside an embed iframe
            doc.select("iframe[src]").map { it.absUrl("src") }.firstOrNull { it.contains(HOST) }?.let { frame ->
                try { val d = get(frame, timeoutMs); vids = videosIn(d); ref = frame } catch (_: Exception) {}
            }
        }
        val out = mutableListOf<MediaEntry>()
        vids.map { it.replace(" ", "%20") }.distinct().forEach { v ->
            VideoReferers.put(v, ref)
            val path = try { URL(v).path } catch (_: Exception) { v }
            val p = if (path.endsWith("/playlist.m3u8") || path.endsWith("/index.m3u8") || path.endsWith("/master.m3u8")) path.substringBeforeLast("/") else path
            val name = try { URLDecoder.decode(p.substringAfterLast("/"), "UTF-8") } catch (_: Exception) { p.substringAfterLast("/") }
            out += MediaEntry(name.ifBlank { "Video" }, v, isFolder = false, isVideo = true, isImage = false, sourceOrder = out.size)
        }
        if (out.isEmpty()) out += MediaEntry("🌐 Open on website", "$url#web", isFolder = true, isVideo = false, isImage = false, sourceOrder = 0)
        return out
    }
}
