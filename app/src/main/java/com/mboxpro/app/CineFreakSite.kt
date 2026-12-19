package com.mboxpro.app

import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

/** CINEFREAK WordPress catalogue. External CineCloud pages are opened in the in-app browser
 *  when they do not expose a directly playable media URL. */
internal object CineFreakSite {
    const val BASE = "https://cinefreak.net/"
    private val posters = ConcurrentHashMap<String, String>()

    fun posterHint(url: String): String? = posters[url]
    private fun cat(name: String, slug: String) = Category(name, "${BASE}category/$slug/")

    val categories = listOf(
        Category("Latest", BASE),
        cat("Hollywood", "hollywood"),
        cat("Bollywood", "bollywood"),
        cat("Web Series", "web-series"),
        Category("🌐 Website", "${BASE}#web")
    )

    fun handles(url: String): Boolean = try {
        val u = URL(url)
        u.host.lowercase().removePrefix("www.") == "cinefreak.net" && !url.endsWith("#web")
    } catch (_: Exception) { false }

    private fun get(url: String, timeoutMs: Int): Document = Jsoup.connect(url)
        .userAgent(PLAYER_UA)
        .referrer(BASE)
        .timeout(timeoutMs)
        .followRedirects(true)
        .get()

    private fun absolute(doc: Document, el: org.jsoup.nodes.Element, attr: String): String =
        el.absUrl(attr).ifBlank { try { URL(URL(doc.location()), el.attr(attr)).toString() } catch (_: Exception) { "" } }

    private fun pageNumber(url: String): Int = Regex("/page/(\\d+)/?").find(url)?.groupValues?.get(1)?.toIntOrNull() ?: 1

    suspend fun scan(url: String, timeoutMs: Int): Result<List<MediaEntry>> = try {
        val clean = url.substringBefore("#")
        val doc = get(clean, timeoutMs)
        val out = if (isArticle(doc, clean)) scanArticle(doc, clean) else scanListing(doc, clean)
        Result.success(out)
    } catch (e: Exception) {
        Result.failure(e)
    }

    private fun isArticle(doc: Document, url: String): Boolean =
        doc.selectFirst(".entry-content, .post-content, article .content") != null &&
            !url.trimEnd('/').equals(BASE.trimEnd('/'), true) &&
            !url.contains("/category/") && !url.contains("/page/")

    private fun scanListing(doc: Document, url: String): List<MediaEntry> {
        val out = mutableListOf<MediaEntry>()
        val seen = HashSet<String>()
        val cards = doc.select("article, .post, .post-item, .item, .movie-item, .latestPost, .archive-post")
        cards.forEach { card ->
            val link = card.selectFirst("a[href]") ?: return@forEach
            val href = absolute(doc, link, "href").substringBefore("#")
            val host = try { URL(href).host.lowercase().removePrefix("www.") } catch (_: Exception) { "" }
            if (host != "cinefreak.net" || href == BASE || href.contains("/category/") || href.contains("/tag/") || href.contains("/page/")) return@forEach
            if (!seen.add(href)) return@forEach
            val title = card.selectFirst(".entry-title, .post-title, .title, h2, h3")?.text()?.trim()
                ?.ifBlank { null } ?: link.attr("title").trim().ifBlank { link.text().trim() }
            if (title.isBlank() || title.length < 2) return@forEach
            val image = card.selectFirst("img")?.let { img ->
                listOf("data-src", "data-lazy-src", "src").firstNotNullOfOrNull { key ->
                    img.attr(key).takeIf { it.startsWith("http") }
                }
            }
            if (!image.isNullOrBlank()) posters[href] = image
            out += MediaEntry(title, href, true, false, false, sourceOrder = out.size)
        }
        if (out.isEmpty()) {
            // WordPress markup varies between archive templates; use likely post-title links as fallback.
            doc.select(".entry-title a[href], h2 a[href], h3 a[href]").forEach { a ->
                val href = absolute(doc, a, "href").substringBefore("#")
                if (!href.startsWith(BASE) || !seen.add(href)) return@forEach
                val title = a.text().trim()
                if (title.isNotBlank()) {
                    val image = a.selectFirst("img") ?: a.parent()?.selectFirst("img")
                    val poster = image?.let { img -> listOf("data-src", "data-lazy-src", "src").firstNotNullOfOrNull { key -> img.attr(key).takeIf { it.startsWith("http") } } }
                    if (!poster.isNullOrBlank()) posters[href] = poster
                    out += MediaEntry(title, href, true, false, false, sourceOrder = out.size)
                }
            }
        }
        val next = doc.selectFirst("a[rel=next], .next a, a.next, .pagination a")?.let { absolute(doc, it, "href") }
            ?.takeIf { it.startsWith(BASE) && it != url }
        if (next != null && out.isNotEmpty()) out += MediaEntry("» Load more (page ${pageNumber(url) + 1})", next, true, false, false, sourceOrder = out.size)
        return out
    }

    private fun scanArticle(doc: Document, url: String): List<MediaEntry> {
        val out = mutableListOf<MediaEntry>()
        val seen = HashSet<String>()
        // CineFreak's supplied article HTML uses .dlbtn-download and .dlbtn-watch links to CineCloud.
        doc.select(".entry-content a[href], .post-content a[href], a.dlbtn[href], a[href*=cinecloud]").forEach { a ->
            val href = absolute(doc, a, "href").trim()
            if (!href.startsWith("http") || !seen.add(href)) return@forEach
            val label = a.text().trim().replace(Regex("\\s+"), " ")
            val isWatch = a.hasClass("dlbtn-watch") || label.contains("watch", true)
            val isDownload = a.hasClass("dlbtn-download") || label.contains("download", true)
            if (!isWatch && !isDownload) return@forEach
            val title = when {
                isWatch -> "▶ Watch Online · Open link"
                else -> "⬇ Download Links · Open link"
            }
            // Third-party link pages are not guaranteed to expose a direct stream URL.
            // #web routes them through the app's WebView instead of pretending they are video files.
            out += MediaEntry(title, "$href#web", true, false, false, sourceOrder = out.size)
        }
        if (out.isEmpty()) out += MediaEntry("🌐 Open on website", "$url#web", true, false, false, sourceOrder = 0)
        return out
    }
}
