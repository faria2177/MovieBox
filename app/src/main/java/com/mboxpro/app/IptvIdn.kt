package com.mboxpro.app

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.jsoup.Jsoup
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

/* ============================================================================
   IPTVIDN (iptvidn.com) — live TV channels
   Home page: <div class="item sports"><a onclick="tv.location.href='play.php?stream=T-SPORTS'"><img src="assets/images/tsports.jpg">
   Each channel's play.php page holds the real stream (.m3u8); we find it when the channel is played.
   ============================================================================ */
internal object IptvIdn {
    const val BASE = "http://iptvidn.com/"
    private val posterHints = ConcurrentHashMap<String, String>()
    private val channelsByCat = ConcurrentHashMap<String, List<MediaEntry>>()
    private val resolved = ConcurrentHashMap<String, Pair<Long, String>>()
    fun posterHint(url: String): String? = posterHints[url]

    val categories = listOf(
        Category("Live Sports", "${BASE}?cat=lsports"),
        Category("Sports", "${BASE}?cat=sports"),
        Category("News", "${BASE}?cat=news"),
        Category("Bangla", "${BASE}?cat=bangla"),
        Category("Hindi", "${BASE}?cat=hindi"),
        Category("Movies", "${BASE}?cat=movies"),
        Category("Music", "${BASE}?cat=music"),
        Category("Documentary", "${BASE}?cat=documentary"),
        Category("Kids", "${BASE}?cat=kids"),
        Category("🌐 Website", "${BASE}#web")
    )

    private fun host(url: String) = try { URL(url).host.lowercase().removePrefix("www.") } catch (_: Exception) { "" }

    fun handles(url: String) = host(url) == "iptvidn.com" && !url.endsWith("#web") && !isChannel(url)
    fun isChannel(url: String) = host(url) == "iptvidn.com" && url.contains("play.php?stream=")

    private fun prettyName(stream: String): String =
        stream.replace(Regex("[-_]+"), " ").trim().split(" ").joinToString(" ") { w ->
            if (w.length <= 4 && w.uppercase() == w) w else w.lowercase().replaceFirstChar { it.uppercase() }
        }

    fun scan(url: String, timeoutMs: Int): Result<List<MediaEntry>> = try {
        val cat = Regex("[?&]cat=([a-z]+)").find(url)?.groupValues?.get(1)
        val doc = Jsoup.connect(BASE).userAgent("Mozilla/5.0").timeout(timeoutMs).get()
        val out = mutableListOf<MediaEntry>()
        var seq = 0
        val seen = HashSet<String>()
        doc.select("div.item").forEach { item ->
            if (cat != null && !item.hasClass(cat)) return@forEach
            val a = item.selectFirst("a[onclick]") ?: return@forEach
            val stream = Regex("play\\.php\\?stream=([^'\"&]+)").find(a.attr("onclick"))?.groupValues?.get(1) ?: return@forEach
            val chUrl = "${BASE}play.php?stream=$stream"
            if (!seen.add(chUrl)) return@forEach
            item.selectFirst("img")?.absUrl("src")?.takeIf { it.isNotBlank() }?.let { posterHints[chUrl] = it.replace(" ", "%20") }
            out += MediaEntry(prettyName(stream), chUrl, isFolder = true, isVideo = false, isImage = false, sourceOrder = seq++)
        }
        if (cat != null) channelsByCat[cat] = out
        channelsByCat.putIfAbsent("_all", out)
        Result.success(out)
    } catch (e: Exception) {
        Result.failure(e)
    }

    /** Play queue for channel zapping: every channel of the list this one was opened from. */
    fun queueFor(channelUrl: String, title: String): Pair<List<PlayItem>, Int> {
        val list = channelsByCat.values.firstOrNull { l -> l.any { it.url == channelUrl } }
        val items = list?.map { PlayItem(it.name, it.url, BASE) } ?: listOf(PlayItem(title, channelUrl, BASE))
        return items to items.indexOfFirst { it.url == channelUrl }.coerceAtLeast(0)
    }

    private val m3u8Regex = Regex("(https?:)?//[^\\s\"'<>\\\\]+?\\.m3u8[^\\s\"'<>\\\\]*", RegexOption.IGNORE_CASE)

    /** Find the real stream link for a channel page (cached 10 minutes). */
    suspend fun resolve(channelUrl: String): String? {
        resolved[channelUrl]?.let { (t, u) -> if (System.currentTimeMillis() - t < 10 * 60_000L) return u }
        val found = withContext(Dispatchers.IO) { fromHtml(channelUrl, 0) } ?: withTimeoutOrNull(20_000) { fromWebView(channelUrl) }
        if (found != null) resolved[channelUrl] = System.currentTimeMillis() to found
        return found
    }

    private fun fromHtml(url: String, depth: Int): String? = try {
        val doc = Jsoup.connect(url).userAgent("Mozilla/5.0").referrer(BASE).timeout(12000).ignoreContentType(true).get()
        val html = doc.outerHtml()
        m3u8Regex.find(html)?.value?.let { if (it.startsWith("//")) "http:$it" else it }
            ?: if (depth < 2) doc.select("iframe[src]").firstNotNullOfOrNull { f ->
                f.absUrl("src").takeIf { it.isNotBlank() }?.let { fromHtml(it, depth + 1) }
            } else null
    } catch (_: Exception) {
        null
    }

    @SuppressLint("SetJavaScriptEnabled")
    private suspend fun fromWebView(url: String): String? {
        val ctx = appCtx ?: return null
        var web: WebView? = null
        var found: String? = null
        try {
            withContext(Dispatchers.Main) {
                web = WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.mediaPlaybackRequiresUserGesture = false
                    CookieManager.getInstance().setAcceptCookie(true)
                    webViewClient = object : WebViewClient() {
                        override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): WebResourceResponse? {
                            val u = request?.url?.toString() ?: return null
                            if (found == null && u.substringBefore("?").lowercase().endsWith(".m3u8")) found = u
                            return null
                        }
                    }
                    layout(0, 0, 1280, 720)
                    loadUrl(url, mapOf("Referer" to BASE))
                }
            }
            repeat(40) {
                if (found != null) return found
                delay(400)
            }
            return found
        } finally {
            withContext(Dispatchers.Main) { try { web?.stopLoading(); web?.destroy() } catch (_: Exception) {} }
        }
    }
}
