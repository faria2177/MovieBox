package com.mboxpro.app

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.speech.RecognizerIntent
import android.widget.RemoteViews
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketTimeoutException
import java.net.URL
import java.net.URLDecoder

private fun prefs2(c: Context) = c.getSharedPreferences("mboxpro_settings", Context.MODE_PRIVATE)

/* ============================================================================
   বাইরে থেকে চালানোর অনুরোধ (উইজেট, Android TV Watch Next, ফোন→TV)
   ============================================================================ */
internal var pendingPlay by mutableStateOf<PlayItem?>(null)

internal fun handlePlayIntent(intent: Intent?) {
    val url = intent?.getStringExtra("mbox_play_url") ?: return
    pendingPlay = PlayItem(intent.getStringExtra("mbox_play_title") ?: "Video", url)
}

internal fun playIntent(c: Context, title: String, url: String): Intent =
    Intent(c, MainActivity::class.java)
        .setAction("com.mboxpro.app.PLAY_" + url.hashCode())
        .putExtra("mbox_play_url", url)
        .putExtra("mbox_play_title", title)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)

/* ============================================================================
   মান (quality) ব্যাজ — ফাইল/ফোল্ডারের নাম থেকে
   ============================================================================ */
internal fun qualityBadges(name: String): List<String> {
    val n = name.lowercase()
    val out = mutableListOf<String>()
    when {
        n.contains("2160p") || Regex("\\b4k\\b").containsMatchIn(n) || n.contains("uhd") -> out += "4K"
        n.contains("1080p") -> out += "1080p"
        n.contains("720p") -> out += "720p"
        n.contains("480p") -> out += "480p"
    }
    if (n.contains("x265") || n.contains("hevc") || n.contains("h265") || n.contains("h.265")) out += "HEVC"
    if (n.contains("hdr")) out += "HDR"
    if (n.contains("dual audio") || n.contains("dual-audio") || n.contains("dual.audio")) out += "Dual"
    else if (n.contains("hindi")) out += "Hindi"
    if (n.contains("bangla") || n.contains("bengali")) out += "Bangla"
    if (n.contains("esub") || n.contains("subbed")) out += "Sub"
    return out.take(3)
}

@Composable
internal fun QualityBadges(name: String, modifier: Modifier = Modifier, withLanguage: Boolean = true) {
    val badges = remember(name, withLanguage) { qualityBadges(name).filter { withLanguage || it !in setOf("Dual", "Hindi", "Bangla") } }
    if (badges.isEmpty()) return
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        badges.forEach { b ->
            Text(
                b,
                color = Color.White,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clip(RoundedCornerShape(4.dp))
                    .background(if (b == "4K" || b == "HDR") Color(0xE6B026FF) else Color(0xCC000000))
                    .padding(horizontal = 5.dp, vertical = 2.dp)
            )
        }
    }
}

/** Language of a title (from its name, or the folder path it sits in): Dual / Bangla / Hindi / Tamil … */
internal fun languageOf(title: String, url: String): String? {
    val path = try { java.net.URLDecoder.decode(java.net.URL(url).path, "UTF-8") } catch (_: Exception) { "" }
    val t = title.lowercase()
    val p = path.lowercase()
    fun has(w: String) = Regex("(^|[^a-z])$w([^a-z]|$)").containsMatchIn(t)
    fun hasP(w: String) = Regex("(^|[^a-z])$w([^a-z]|$)").containsMatchIn(p)
    return when {
        t.contains("dual audio") || t.contains("dual-audio") || t.contains("dual.audio") || has("dual") -> "Dual"
        has("bangla") || has("bengali") -> "Bengali"
        has("hindi") -> "Hindi"
        has("tamil") -> "Tamil"
        has("telugu") -> "Telugu"
        has("korean") -> "Korean"
        hasP("bangla") || hasP("bengali") -> "Bengali"
        hasP("hindi") -> "Hindi"
        hasP("tamil") -> "Tamil"
        hasP("telugu") -> "Telugu"
        hasP("korean") -> "Korean"
        else -> null
    }
}

/** MovieBox-style language tag in the poster's top-right corner. */
@Composable
internal fun LanguageBadge(title: String, url: String, modifier: Modifier = Modifier) {
    val lang = remember(title, url) { languageOf(title, url) } ?: return
    Text(
        lang,
        color = Color.White,
        fontSize = 9.sp,
        fontWeight = FontWeight.Bold,
        modifier = modifier
            .clip(RoundedCornerShape(topEnd = 12.dp, bottomStart = 8.dp))
            .background(TvAccent.copy(alpha = 0.92f))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    )
}

/** ফাইলের সাইজ (HEAD request) */
internal object FileSizeCache {
    private val cache = HashMap<String, Long>()
    suspend fun size(url: String): Long = withContext(Dispatchers.IO) {
        cache[url]?.let { return@withContext it }
        val s = try {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "HEAD"
                connectTimeout = 6000
                readTimeout = 6000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "Mozilla/5.0")
            }
            val len = conn.lengthCompat()
            conn.disconnect()
            len
        } catch (_: Exception) {
            -1L
        }
        cache[url] = s
        s
    }
}

@Composable
internal fun FileSizeText(url: String) {
    var size by remember(url) { mutableStateOf(-2L) }
    LaunchedEffect(url) { size = FileSizeCache.size(url) }
    if (size > 0) Text(formatBytes(size), color = TvMuted, fontSize = 11.sp)
}

/* ============================================================================
   দেখা হয়ে গেছে ✓
   ============================================================================ */
internal object WatchedStore {
    private var cache: MutableSet<String>? = null
    var version by mutableStateOf(0)

    private fun set(c: Context): MutableSet<String> =
        cache ?: (prefs2(c).getStringSet("watched_urls", emptySet())?.toMutableSet() ?: mutableSetOf()).also { cache = it }

    fun isWatched(c: Context, url: String) = set(c).contains(url)

    fun mark(c: Context, url: String, watched: Boolean = true) {
        val s = set(c)
        if (watched) s.add(url) else s.remove(url)
        prefs2(c).edit().putStringSet("watched_urls", HashSet(s)).apply()
        version++
    }
}

/* ============================================================================
   ডাউনলোড: শুধু Wi-Fi
   ============================================================================ */
internal fun wifiOnlyDownloads(c: Context) = prefs2(c).getBoolean("wifi_only_downloads", false)

internal fun isOnWifiOrEthernet(c: Context): Boolean {
    return try {
        val cm = c.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) || caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
        } else true
    } catch (_: Exception) {
        true
    }
}

/* ============================================================================
   ভয়েস সার্চ
   ============================================================================ */
@Composable
internal fun rememberVoiceSearch(onResult: (String) -> Unit): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val text = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!text.isNullOrBlank()) onResult(text)
    }
    return {
        try {
            launcher.launch(
                Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    .putExtra(RecognizerIntent.EXTRA_PROMPT, "Say a movie or series name")
            )
        } catch (_: Exception) {
            Toast.makeText(context, "Voice search isn't available on this device", Toast.LENGTH_SHORT).show()
        }
    }
}

/* ============================================================================
   অন্য সার্ভারেও আছে
   ============================================================================ */
@Composable
internal fun AlsoOnServers(title: String, currentUrl: String, onOpen: (SearchHit) -> Unit) {
    val clean = remember(title) {
        displayTitle(title).replace(Regex("(?i)\\b(480p|720p|1080p|2160p|4k|web[- ]?dl|webrip|bluray|x264|x265|hevc|amzn|dual audio|esub|season.*)"), "")
            .replace(Regex("[._\\[\\]()]"), " ").replace(Regex("\\s+"), " ").trim()
    }
    var hits by remember(title) { mutableStateOf<List<SearchHit>?>(null) }
    LaunchedEffect(title) {
        if (clean.length < 3) { hits = emptyList(); return@LaunchedEffect }
        val year = yearOf(title)
        hits = try {
            searchAllCategories(clean, searchScope(true))
                .filter { it.url != currentUrl && !it.isVideo && (year.isBlank() || yearOf(it.title).isBlank() || yearOf(it.title) == year) }
                .distinctBy { it.subtitle.substringBefore(" · ") }
                .take(8)
        } catch (_: Exception) {
            emptyList()
        }
    }
    val h = hits ?: return
    if (h.isEmpty()) return
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text("🔁 Also on other servers (${h.size})", color = TvText, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp)) {
            items(h) { hit ->
                Column(
                    Modifier.width(190.dp).tvClickable(RoundedCornerShape(12.dp)) { onOpen(hit) }.background(TvCard).padding(10.dp)
                ) {
                    Text(hit.subtitle.substringBefore(" · "), color = TvAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    Text(hit.title, color = TvText, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    QualityBadges(hit.title, Modifier.padding(top = 4.dp))
                }
            }
        }
    }
}

/* ============================================================================
   সাজানো (sort) চিপ
   ============================================================================ */
internal fun sortEntries(list: List<MediaEntry>, mode: String): List<MediaEntry> {
    val more = list.filter { it.name.startsWith("»") }
    val rest = list.filterNot { it.name.startsWith("»") }
    val sorted = when (mode) {
        "Name" -> rest.sortedBy { displayTitle(it.name).lowercase() }
        "Year" -> rest.sortedByDescending { yearOf(it.name).toIntOrNull() ?: 0 }
        else -> rest.sortedByDescending { it.sourceOrder }
    }
    return sorted + more
}

@Composable
internal fun SortChips(current: String, hideWatched: Boolean, onSort: (String) -> Unit, onHideWatched: (Boolean) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 4.dp)) {
        items(listOf("New", "Name", "Year")) { m -> TvChip("↕ $m", selected = current == m) { onSort(m) } }
        item { TvChip(if (hideWatched) "Watched hidden ✓" else "Hide watched", selected = hideWatched) { onHideWatched(!hideWatched) } }
    }
}

/* ============================================================================
   নতুন এপিসোড (My List-এর সিরিজে নতুন ফাইল এলে)
   ============================================================================ */
internal object NewEpisodes {
    val items = mutableStateListOf<Recommendation>()
    private var checkedAt = 0L

    suspend fun check(c: Context, favorites: List<Recommendation>) {
        if (System.currentTimeMillis() - checkedAt < 30 * 60_000L) return
        checkedAt = System.currentTimeMillis()
        val p = prefs2(c)
        val found = mutableListOf<Recommendation>()
        favorites.take(15).forEach { fav ->
            if (isWebOnlySite(fav.url) || NaturalBdApi.isTitlePage(fav.url)) return@forEach
            val count = scanFolder(fav.url, 12000).getOrNull()?.count { it.isVideo || it.isFolder } ?: return@forEach
            val key = "epcount_" + fav.url.hashCode()
            val old = p.getInt(key, -1)
            if (old in 0 until count) found += fav.copy(subtitle = "+${count - old} new")
            p.edit().putInt(key, count).apply()
        }
        items.clear()
        items.addAll(found)
    }

    fun dismiss(url: String) { items.removeAll { it.url == url } }
}

/* ============================================================================
   ফোন → TV (একই Wi-Fi): TV-তে ছোট সার্ভার + খোঁজার ব্যবস্থা + QR রিমোট পেজ
   ============================================================================ */
internal object LanCast {
    const val HTTP_PORT = 8686
    const val UDP_PORT = 8687
    private const val DISCOVER = "MBOX_DISCOVER"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var server: ServerSocket? = null
    private var udp: DatagramSocket? = null

    fun localIp(): String? = try {
        NetworkInterface.getNetworkInterfaces().toList()
            .filter { it.isUp && !it.isLoopback }
            .flatMap { it.inetAddresses.toList() }
            .firstOrNull { it is Inet4Address && !it.isLoopbackAddress && it.isSiteLocalAddress }?.hostAddress
    } catch (_: Exception) {
        null
    }

    /** TV-তে চালু থাকে */
    fun startReceiver(deviceName: String) {
        if (server != null) return
        scope.launch {
            try {
                val ss = ServerSocket(HTTP_PORT).also { server = it }
                while (true) {
                    val s = ss.accept()
                    launch { handle(s) }
                }
            } catch (_: Exception) {
                server = null
            }
        }
        scope.launch {
            try {
                val sock = DatagramSocket(UDP_PORT).also { udp = it; it.broadcast = true }
                val buf = ByteArray(256)
                while (true) {
                    val pkt = DatagramPacket(buf, buf.size)
                    sock.receive(pkt)
                    if (String(pkt.data, 0, pkt.length) == DISCOVER) {
                        val reply = "MBOX_TV|$deviceName".toByteArray()
                        sock.send(DatagramPacket(reply, reply.size, pkt.address, pkt.port))
                    }
                }
            } catch (_: Exception) {
                udp = null
            }
        }
    }

    private fun handle(s: Socket) {
        try {
            s.soTimeout = 8000
            val reader = BufferedReader(InputStreamReader(s.getInputStream()))
            val first = reader.readLine() ?: return
            var contentLength = 0
            while (true) {
                val line = reader.readLine() ?: break
                if (line.isEmpty()) break
                if (line.lowercase().startsWith("content-length:")) contentLength = line.substringAfter(":").trim().toIntOrNull() ?: 0
            }
            val body = if (contentLength > 0) CharArray(contentLength).also { reader.read(it) }.let { String(it) } else ""
            val path = first.split(" ").getOrNull(1).orEmpty()
            val (status, type, out) = when {
                first.startsWith("POST") && path.startsWith("/play") -> {
                    val (url, title) = parsePlay(body)
                    if (url.startsWith("http")) {
                        pendingPlay = PlayItem(title.ifBlank { "Video" }, url)
                        Triple("200 OK", "text/html; charset=utf-8", page("✅ Playing on TV: ${esc(title.ifBlank { url })}"))
                    } else Triple("400 Bad Request", "text/html; charset=utf-8", page("❌ Enter a valid link (starting with http…)"))
                }
                path.startsWith("/ping") -> Triple("200 OK", "text/plain", "MBOX_TV")
                else -> Triple("200 OK", "text/html; charset=utf-8", page(null))
            }
            val bytes = out.toByteArray()
            s.getOutputStream().apply {
                write("HTTP/1.1 $status\r\nContent-Type: $type\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n".toByteArray())
                write(bytes)
                flush()
            }
        } catch (_: Exception) {
        } finally {
            try { s.close() } catch (_: Exception) { }
        }
    }

    private fun parsePlay(body: String): Pair<String, String> {
        return try {
            if (body.trim().startsWith("{")) {
                val o = JSONObject(body)
                o.optString("url") to o.optString("title")
            } else {
                val m = body.split("&").associate { kv -> kv.substringBefore("=") to URLDecoder.decode(kv.substringAfter("=", ""), "UTF-8") }
                (m["url"] ?: "") to (m["title"] ?: "")
            }
        } catch (_: Exception) {
            "" to ""
        }
    }

    private fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

    private fun page(msg: String?): String = """
        <!DOCTYPE html><html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
        <title>MBox Pro → TV</title>
        <style>body{font-family:sans-serif;background:#0D0A12;color:#F4F1F8;padding:20px}h2{color:#FF2E93}
        input,button{width:100%;padding:14px;margin:8px 0;border-radius:12px;border:1px solid #333;background:#1E1826;color:#fff;font-size:16px;box-sizing:border-box}
        button{background:linear-gradient(90deg,#FF2E93,#B026FF);border:none;font-weight:bold}.m{background:#1E1826;padding:12px;border-radius:12px}</style></head>
        <body><h2>📺 MBox Pro — Send to TV</h2>${if (msg != null) "<p class=m>$msg</p>" else ""}
        <form method="POST" action="/play"><input name="title" placeholder="Title (optional)">
        <input name="url" placeholder="Video link (http://…mkv / .mp4 / .m3u8)" required>
        <button type="submit">▶ Play on TV</button></form>
        <p style="color:#9C94AA;font-size:13px">From the MBox Pro phone app: player ⋮ menu → “Send to TV”.</p></body></html>
    """.trimIndent()

    /** ফোন থেকে: একই নেটওয়ার্কে TV খোঁজা */
    suspend fun discover(timeoutMs: Int = 1800): List<Pair<String, String>> = withContext(Dispatchers.IO) {
        val found = linkedMapOf<String, String>()
        try {
            DatagramSocket().use { sock ->
                sock.broadcast = true
                sock.soTimeout = 400
                val msg = DISCOVER.toByteArray()
                repeat(2) {
                    try { sock.send(DatagramPacket(msg, msg.size, InetAddress.getByName("255.255.255.255"), UDP_PORT)) } catch (_: Exception) { }
                }
                val end = System.currentTimeMillis() + timeoutMs
                val buf = ByteArray(256)
                while (System.currentTimeMillis() < end) {
                    try {
                        val pkt = DatagramPacket(buf, buf.size)
                        sock.receive(pkt)
                        val text = String(pkt.data, 0, pkt.length)
                        if (text.startsWith("MBOX_TV|")) found[pkt.address.hostAddress ?: continue] = text.substringAfter("|")
                    } catch (_: SocketTimeoutException) {
                    }
                }
            }
        } catch (_: Exception) {
        }
        found.map { (ip, name) -> ip to name }
    }

    suspend fun send(ip: String, item: PlayItem): Boolean = withContext(Dispatchers.IO) {
        try {
            val conn = (URL("http://$ip:$HTTP_PORT/play").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 5000
                readTimeout = 5000
                setRequestProperty("Content-Type", "application/json")
            }
            conn.outputStream.use { it.write(JSONObject().put("url", item.url).put("title", item.title).toString().toByteArray()) }
            val ok = conn.responseCode == 200
            conn.disconnect()
            ok
        } catch (_: Exception) {
            false
        }
    }
}

internal fun qrBitmap(text: String, size: Int = 512): ImageBitmap? = try {
    val matrix = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, size, size)
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.RGB_565)
    for (x in 0 until size) for (y in 0 until size) bmp.setPixel(x, y, if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
    bmp.asImageBitmap()
} catch (_: Exception) {
    null
}

/** TV-র হোমে: ফোন থেকে পাঠানোর QR কার্ড */
@Composable
internal fun TvPhoneRemoteCard() {
    val ip = remember { LanCast.localIp() }
    val url = ip?.let { "http://$it:${LanCast.HTTP_PORT}/" }
    val qr = remember(url) { url?.let { qrBitmap(it, 360) } }
    Row(
        Modifier.fillMaxWidth().padding(8.dp).clip(RoundedCornerShape(16.dp)).background(TvCard).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (qr != null) {
            Box(Modifier.size(120.dp).clip(RoundedCornerShape(10.dp)).background(Color.White).padding(6.dp)) {
                Image(qr, "QR", Modifier.fillMaxSize())
            }
            Spacer(Modifier.width(18.dp))
        }
        Column {
            Text("📱 Play from phone on TV", color = TvText, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(
                if (url != null) "• In MBox Pro on your phone, play a video → ⋮ → “Send to TV”\n• Or scan the QR with your phone camera and paste a link\n$url"
                else "TV is not connected to a network",
                color = TvMuted, fontSize = 13.sp
            )
        }
    }
}

/** ফোনে: কাছের TV খুঁজে পাঠানো */
@Composable
internal fun CastToTvSheet(item: PlayItem, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tvs by remember { mutableStateOf<List<Pair<String, String>>?>(null) }
    LaunchedEffect(Unit) { tvs = LanCast.discover() }
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f)).clickable { onDismiss() }) {
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)).background(TvPanel)
                .clickable(enabled = false) {}.navigationBarsPadding().padding(18.dp)
        ) {
            Text("📺 Send to TV", color = TvText, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text("MBox Pro must be open on the TV, and phone and TV must be on the same Wi-Fi.", color = TvMuted, fontSize = 12.sp)
            Spacer(Modifier.height(12.dp))
            val list = tvs
            when {
                list == null -> Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(color = TvAccent, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("Searching for TVs…", color = TvMuted)
                }
                list.isEmpty() -> Column {
                    Text("No TV found.", color = TvText)
                    Spacer(Modifier.height(8.dp))
                    TvChip("Search again") { tvs = null; scope.launch { tvs = LanCast.discover(2500) } }
                }
                else -> list.forEach { (ip, name) ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(12.dp)).background(TvCard)
                            .clickable {
                                scope.launch {
                                    val ok = LanCast.send(ip, item)
                                    Toast.makeText(context, if (ok) "Playing on TV" else "Couldn't send", Toast.LENGTH_SHORT).show()
                                    if (ok) onDismiss()
                                }
                            }.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("📺", fontSize = 22.sp)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(name, color = TvText, fontWeight = FontWeight.Bold)
                            Text(ip, color = TvMuted, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

/* ============================================================================
   Android TV হোম স্ক্রিনের "Watch Next" সারি
   ============================================================================ */
internal object WatchNext {
    fun publish(c: Context, item: PlayItem, position: Long, duration: Long) {
        if (android.os.Build.VERSION.SDK_INT < 26 || !isTvDevice(c) || duration <= 0 || item.url.startsWith("content:") || item.url.startsWith("file:")) return
        Thread {
            try {
                val p = c.getSharedPreferences("mboxpro_watchnext", Context.MODE_PRIVATE)
                val key = "id_" + item.url.hashCode()
                val existing = p.getLong(key, -1L)
                val builder = androidx.tvprovider.media.tv.WatchNextProgram.Builder()
                    .setType(androidx.tvprovider.media.tv.TvContractCompat.WatchNextPrograms.TYPE_MOVIE)
                    .setWatchNextType(androidx.tvprovider.media.tv.TvContractCompat.WatchNextPrograms.WATCH_NEXT_TYPE_CONTINUE)
                    .setLastEngagementTimeUtcMillis(System.currentTimeMillis())
                    .setLastPlaybackPositionMillis(position.toInt())
                    .setDurationMillis(duration.toInt())
                    .setTitle(item.title)
                    .setInternalProviderId(item.url.hashCode().toString())
                    .setIntent(playIntent(c, item.title, item.url))
                val values = builder.build().toContentValues()
                // if the user removed the card from the TV home screen, update() changes nothing: add it again
                val updated = existing > 0 &&
                    c.contentResolver.update(androidx.tvprovider.media.tv.TvContractCompat.buildWatchNextProgramUri(existing), values, null, null) > 0
                if (!updated) {
                    val uri = c.contentResolver.insert(androidx.tvprovider.media.tv.TvContractCompat.WatchNextPrograms.CONTENT_URI, values)
                    uri?.lastPathSegment?.toLongOrNull()?.let { p.edit().putLong(key, it).apply() }
                }
            } catch (_: Exception) {
            }
        }.start()
    }
}

/* ============================================================================
   হোম স্ক্রিন উইজেট: শেষ দেখা ভিডিও
   ============================================================================ */
class ContinueWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { id -> manager.updateAppWidget(id, views(context)) }
    }

    companion object {
        fun views(c: Context): RemoteViews {
            val v = RemoteViews(c.packageName, R.layout.widget_continue)
            val p = c.getSharedPreferences("mboxpro_settings", Context.MODE_PRIVATE)
            val last = try { JSONArray(p.getString("recent_items", "[]")).optJSONObject(0) } catch (_: Exception) { null }
            val title = last?.optString("title").orEmpty()
            val url = last?.optString("url").orEmpty()
            v.setTextViewText(R.id.widget_title, if (title.isNotBlank()) title else "MBox Pro")
            v.setTextViewText(R.id.widget_sub, if (title.isNotBlank()) "▶ Continue" else "Tap to open")
            val intent = if (url.isNotBlank()) playIntent(c, title, url) else Intent(c, MainActivity::class.java)
            val pi = PendingIntent.getActivity(c, 7, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            v.setOnClickPendingIntent(R.id.widget_root, pi)
            return v
        }

        fun refresh(c: Context) {
            try {
                val m = AppWidgetManager.getInstance(c)
                val ids = m.getAppWidgetIds(ComponentName(c, ContinueWidget::class.java))
                if (ids.isNotEmpty()) ids.forEach { m.updateAppWidget(it, views(c)) }
            } catch (_: Exception) {
            }
        }
    }
}

/* ============================================================================
   ক্যাশ ও ব্যাকআপ
   ============================================================================ */
internal fun dirSize(f: java.io.File): Long = if (f.isFile) f.length() else f.listFiles()?.sumOf { dirSize(it) } ?: 0L

internal fun cacheBytes(c: Context): Long = dirSize(c.cacheDir) + dirSize(java.io.File(c.filesDir, "mboxpro_thumbnails"))

internal fun clearCaches(c: Context) {
    c.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
    java.io.File(c.filesDir, "mboxpro_thumbnails").listFiles()?.forEach { it.deleteRecursively() }
    rowCache.clear()
    RowRefresh.clear()
}

internal fun exportBackup(c: Context): String {
    val p = prefs2(c)
    val o = JSONObject()
    p.all.forEach { (k, v) ->
        if (k.startsWith("saved_items") || k.startsWith("recent_items") || k in listOf("custom_servers", "profiles", "selected_server")) o.put(k, v.toString())
    }
    o.put("watched_urls", JSONArray(p.getStringSet("watched_urls", emptySet())?.toList() ?: emptyList<String>()))
    return JSONObject().put("mboxpro_backup", 1).put("data", o).toString()
}

internal fun importBackup(c: Context, text: String): Boolean = try {
    val o = JSONObject(text).getJSONObject("data")
    val e = prefs2(c).edit()
    o.keys().forEach { k ->
        if (k == "watched_urls") {
            val arr = o.getJSONArray(k)
            e.putStringSet(k, (0 until arr.length()).map { arr.getString(it) }.toSet())
        } else e.putString(k, o.getString(k))
    }
    e.apply()
    true
} catch (_: Exception) {
    false
}
