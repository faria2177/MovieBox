package com.mboxpro.app

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

/** Application context, set in MainActivity.onCreate (needed for off-screen WebViews). */
internal var appCtx: Context? = null

/* ============================================================================
   Sites built with JavaScript (FlixHub, CTG Movies): the HTML has no movie list until
   the page's scripts run. We open the page in an invisible WebView, let it render,
   then read the movie cards (link + poster + title) and any video links from it.
   ============================================================================ */
internal object RenderedSite {
    private val hosts = setOf("flixhub.net", "www.flixhub.net", "ctgmovies.com", "www.ctgmovies.com")
    private val posterHints = ConcurrentHashMap<String, String>()
    private val cache = ConcurrentHashMap<String, Pair<Long, List<MediaEntry>>>()
    private val lock = Mutex()
    fun posterHint(url: String): String? = posterHints[url]

    fun handles(url: String): Boolean = try {
        URL(url).host.lowercase() in hosts && !url.endsWith("#web")
    } catch (_: Exception) {
        false
    }

    private const val EXTRACT_JS = """
(function(){
  var out={cards:[],videos:[],n:0};
  var seen={};
  function abs(u){try{return new URL(u,location.href).href}catch(e){return ''}}
  function bg(el){var s=getComputedStyle(el).backgroundImage||'';var m=s.match(/url\(["']?([^"')]+)/);return m?m[1]:''}
  function img(el){
    var i=el.querySelector('img');
    if(i){var s=i.currentSrc||i.getAttribute('data-src')||i.getAttribute('data-original')||i.getAttribute('data-lazy-src')||i.src||'';
      if((!s||s.indexOf('data:')==0)&&i.srcset){s=i.srcset.split(',')[0].trim().split(' ')[0]}
      if(s&&s.indexOf('data:')!=0)return abs(s)}
    var all=[el].concat([].slice.call(el.querySelectorAll('*')));
    for(var k=0;k<all.length&&k<25;k++){var b=bg(all[k]);if(b)return abs(b)}
    return ''}
  var generic=/^(play|watch|watch now|download|hd|details|view|more|now|play now|see all|view all|home)$/i;
  function title(a){
    var i=a.querySelector('img');
    var c=[i&&i.getAttribute('alt'),a.getAttribute('title'),a.getAttribute('aria-label')];
    var h=a.querySelector('h1,h2,h3,h4,h5,h6,[class*=title],[class*=name]');if(h)c.push(h.textContent);
    c.push(a.textContent);
    var p=a.parentElement;for(var d=0;d<3&&p;d++){var t=p.querySelector('h1,h2,h3,h4,h5,[class*=title],[class*=name]');if(t)c.push(t.textContent);p=p.parentElement}
    for(var j=0;j<c.length;j++){var s=(c[j]||'').replace(/\s+/g,' ').trim();if(s.length>=2&&s.length<140&&!generic.test(s))return s}
    return ''}
  var here=location.href.split('#')[0].replace(/\/$/,'');
  document.querySelectorAll('a[href]').forEach(function(a){
    var h=abs(a.getAttribute('href'));
    if(!h||h.indexOf(location.origin)!=0)return;
    var key=h.split('#')[0].replace(/\/$/,'');
    if(key==here||seen[key])return;
    var p=img(a);if(!p)return;
    var t=title(a);if(!t)return;
    seen[key]=1;out.cards.push({u:key,t:t,p:p})});
  var vre=/\.(mkv|mp4|m4v|avi|webm|mov|m3u8)(\?|$)/i;
  var vs={};
  document.querySelectorAll('video[src],source[src],a[href],iframe[src]').forEach(function(e){
    var u=abs(e.getAttribute('src')||e.getAttribute('href')||'');if(u&&vre.test(u))vs[u]=1});
  document.querySelectorAll('video').forEach(function(v){if(v.currentSrc&&vre.test(v.currentSrc))vs[v.currentSrc]=1});
  try{performance.getEntriesByType('resource').forEach(function(r){if(vre.test(r.name))vs[r.name]=1})}catch(e){}
  out.videos=Object.keys(vs);
  out.n=document.querySelectorAll('a[href]').length;
  return JSON.stringify(out)})()
"""

    private data class Snapshot(val cards: List<Triple<String, String, String>>, val videos: List<String>, val links: Int)

    private fun parseSnap(raw: String?): Snapshot? = try {
        // evaluateJavascript returns a JSON-encoded string
        val text = if (raw != null && raw.startsWith("\"")) JSONArray("[$raw]").getString(0) else raw
        val o = JSONObject(text ?: return null)
        val c = o.optJSONArray("cards") ?: JSONArray()
        val cards = (0 until c.length()).mapNotNull { i ->
            c.optJSONObject(i)?.let { Triple(it.optString("u"), it.optString("t"), it.optString("p")) }
        }
        val v = o.optJSONArray("videos") ?: JSONArray()
        Snapshot(cards, (0 until v.length()).map { v.optString(it) }, o.optInt("n"))
    } catch (_: Exception) {
        null
    }

    @SuppressLint("SetJavaScriptEnabled")
    private suspend fun render(url: String, maxMs: Long): Snapshot? {
        val ctx = appCtx ?: return null
        var web: WebView? = null
        try {
            var finished = false
            withContext(Dispatchers.Main) {
                web = WebView(ctx).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.loadsImagesAutomatically = false
                    settings.mediaPlaybackRequiresUserGesture = true
                    settings.userAgentString = settings.userAgentString.replace("; wv", "")
                    CookieManager.getInstance().setAcceptCookie(true)
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, u: String?) { finished = true }
                    }
                    measure(
                        android.view.View.MeasureSpec.makeMeasureSpec(1280, android.view.View.MeasureSpec.EXACTLY),
                        android.view.View.MeasureSpec.makeMeasureSpec(2400, android.view.View.MeasureSpec.EXACTLY)
                    )
                    layout(0, 0, 1280, 2400)
                    loadUrl(url)
                }
            }
            val start = System.currentTimeMillis()
            var last: Snapshot? = null
            var stable = 0
            var scrolls = 0
            while (System.currentTimeMillis() - start < maxMs) {
                delay(800)
                if (!finished && System.currentTimeMillis() - start < 4000) continue
                val snap = withContext(Dispatchers.Main) { evalJs(web!!, EXTRACT_JS) }.let { parseSnap(it) } ?: continue
                if (snap.videos.isNotEmpty() && snap.cards.isEmpty()) return snap
                if (snap.cards.isNotEmpty()) {
                    if (last != null && snap.cards.size == last.cards.size) stable++ else stable = 0
                    // scroll a few times to load lazy / infinite lists
                    if (stable >= 1 && scrolls < 3) {
                        scrolls++
                        stable = 0
                        withContext(Dispatchers.Main) { evalJs(web!!, "window.scrollTo(0,document.body.scrollHeight);1") }
                    } else if (stable >= 2) {
                        return snap
                    }
                }
                last = snap
            }
            return last
        } finally {
            // NonCancellable: on timeout the coroutine is cancelled, but the hidden WebView must still be destroyed
            withContext(kotlinx.coroutines.NonCancellable + Dispatchers.Main) {
                try { web?.stopLoading(); web?.destroy() } catch (_: Exception) {}
            }
        }
    }

    private suspend fun evalJs(w: WebView, js: String): String? = kotlinx.coroutines.suspendCancellableCoroutine { cont ->
        try {
            w.evaluateJavascript(js) { r -> if (cont.isActive) cont.resumeWith(Result.success(r)) }
        } catch (e: Exception) {
            if (cont.isActive) cont.resumeWith(Result.success(null))
        }
    }

    suspend fun scan(url: String): Result<List<MediaEntry>> {
        cache[url]?.let { (t, list) -> if (System.currentTimeMillis() - t < 10 * 60_000L) return Result.success(list) }
        val snap = lock.withLock { withTimeoutOrNull(30_000) { render(url, 22_000) } }
        val out = mutableListOf<MediaEntry>()
        var seq = 0
        snap?.videos?.distinct()?.forEach { v ->
            val name = try {
                java.net.URLDecoder.decode(URL(v).path.substringAfterLast("/"), "UTF-8").ifBlank { "Video" }
            } catch (_: Exception) {
                "Video"
            }
            out += MediaEntry(name, v, isFolder = false, isVideo = true, isImage = false, sourceOrder = seq++)
        }
        snap?.cards?.forEach { (u, t, p) ->
            if (p.isNotBlank()) posterHints[u] = p
            out += MediaEntry(t, u, isFolder = true, isVideo = false, isImage = false, sourceOrder = seq++)
        }
        val isListing = servers.any { sv -> sv.categories.any { it.url == url } }
        if (snap?.videos.isNullOrEmpty() && (out.isEmpty() || !isListing)) {
            // nothing readable: let the user open the page itself (the in-app browser can hand the video to the player)
            out += MediaEntry("🌐 Open on website", url.substringBefore("#") + "#web", isFolder = true, isVideo = false, isImage = false, sourceOrder = seq++)
        }
        if (snap != null && (snap.cards.isNotEmpty() || snap.videos.isNotEmpty())) cache[url] = System.currentTimeMillis() to out
        return Result.success(out)
    }
}

/* ============================================================================
   Circle FTP New: category names — fallback when /categories can't be read
   ============================================================================ */
internal object CircleNewNames {
    /** For each id, read one post and take the category name from its "categories" list. */
    suspend fun byPosts(ids: List<Int>): Map<Int, String> = coroutineScope {
        ids.map { id ->
            async(Dispatchers.IO) {
                try {
                    val conn = (URL("http://new.circleftp.net:5000/api/posts?order=desc&page=1&limit=1&categoryExact=$id").openConnection() as HttpURLConnection).apply {
                        connectTimeout = 8000
                        readTimeout = 12000
                        setRequestProperty("Accept", "application/json")
                        setRequestProperty("User-Agent", "Mozilla/5.0")
                    }
                    val o = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                    conn.disconnect()
                    val post = o.optJSONArray("posts")?.optJSONObject(0) ?: return@async null
                    val cats = post.optJSONArray("categories") ?: return@async null
                    for (i in 0 until cats.length()) {
                        val c = cats.optJSONObject(i) ?: continue
                        if (c.optInt("id") == id) return@async id to c.optString("name").trim()
                    }
                    id to "Category $id"
                } catch (_: Exception) {
                    null
                }
            }
        }.awaitAll().filterNotNull().filter { it.second.isNotBlank() }.toMap()
    }

    /** Home page endpoint also carries category ids + names. */
    fun byHome(): Map<Int, String> = try {
        val conn = (URL("http://new.circleftp.net:5000/api/home-page/getHomePagePosts").openConnection() as HttpURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 15000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "Mozilla/5.0")
        }
        val o = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
        conn.disconnect()
        val arr = o.optJSONArray("categoryPosts") ?: JSONArray()
        (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.let { it.optInt("id") to it.optString("name").trim() } }
            .filter { it.second.isNotBlank() }.toMap()
    } catch (_: Exception) {
        emptyMap()
    }
}

internal fun keepTvAwake(activity: android.app.Activity) {
    if (isTvDevice(activity)) activity.window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
}
