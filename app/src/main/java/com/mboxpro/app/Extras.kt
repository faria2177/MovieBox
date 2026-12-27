package com.mboxpro.app

import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.ui.focus.focusRequester

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.IBinder
import android.provider.MediaStore
import android.provider.Settings
import android.widget.Toast
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal fun appPrefs(c: Context) = c.getSharedPreferences("mboxpro_settings", Context.MODE_PRIVATE)

/* ============================================================================
   ১. প্রোফাইল (আলাদা My List / ইতিহাস) + বাচ্চাদের মোড
   ============================================================================ */
internal data class Profile(val name: String, val kids: Boolean, val pin: String = "")

internal var currentProfile by mutableStateOf("Main")
internal var kidsMode by mutableStateOf(false)
internal val kidsKeywords = listOf("anim", "cartoon", "kid", "family", "disney")

internal fun profileKey(base: String): String = if (currentProfile == "Main") base else "${base}__$currentProfile"

internal object ProfileStore {
    val profiles = mutableStateListOf<Profile>()

    fun load(c: Context) {
        profiles.clear()
        val raw = appPrefs(c).getString("profiles", null)
        if (raw == null) {
            profiles += Profile("Main", false)
            profiles += Profile("Kids", true)
        } else {
            try {
                val arr = JSONArray(raw)
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    profiles += Profile(o.getString("name"), o.optBoolean("kids"), o.optString("pin"))
                }
            } catch (_: Exception) {
                profiles += Profile("Main", false)
            }
        }
        if (profiles.none { it.name == "Main" }) profiles.add(0, Profile("Main", false))
        select(c, appPrefs(c).getString("current_profile", "Main") ?: "Main")
    }

    private fun save(c: Context) {
        val arr = JSONArray()
        profiles.forEach { arr.put(JSONObject().put("name", it.name).put("kids", it.kids).put("pin", it.pin)) }
        appPrefs(c).edit().putString("profiles", arr.toString()).apply()
    }

    fun select(c: Context, name: String) {
        val p = profiles.firstOrNull { it.name == name } ?: profiles.first()
        currentProfile = p.name
        kidsMode = p.kids
        appPrefs(c).edit().putString("current_profile", p.name).apply()
    }

    /** PIN থাকলে আগে PIN চাইবে */
    var pinPrompt by mutableStateOf<String?>(null)

    fun requestSelect(c: Context, name: String) {
        val p = profiles.firstOrNull { it.name == name } ?: return
        if (p.pin.isBlank() || p.name == currentProfile) select(c, name) else pinPrompt = name
    }

    fun setPin(c: Context, name: String, pin: String) {
        val i = profiles.indexOfFirst { it.name == name }
        if (i < 0) return
        profiles[i] = profiles[i].copy(pin = pin.trim())
        save(c)
    }

    fun checkPin(name: String, pin: String) = profiles.firstOrNull { it.name == name }?.pin == pin.trim()

    fun add(c: Context, name: String, kids: Boolean): Boolean {
        val clean = name.trim()
        if (clean.isBlank() || profiles.any { it.name.equals(clean, true) }) return false
        profiles += Profile(clean, kids)
        save(c)
        return true
    }

    fun remove(c: Context, name: String) {
        if (name == "Main") return
        profiles.removeAll { it.name == name }
        save(c)
        if (currentProfile == name) select(c, "Main")
    }
}

/* ============================================================================
   ২. নিজের সার্ভার যোগ (h5ai / ফোল্ডার-তালিকা)
   ============================================================================ */
internal var customServers by mutableStateOf(emptyList<MediaServer>())

internal object CustomServerStore {
    private val colors = listOf(0xFF00ACC1, 0xFF7CB342, 0xFFFFB300, 0xFF5E35B1, 0xFFE53935, 0xFF3949AB, 0xFF00897B)

    fun load(c: Context) {
        val list = mutableListOf<MediaServer>()
        try {
            val arr = JSONArray(appPrefs(c).getString("custom_servers", "[]"))
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val cats = o.getJSONArray("cats")
                val catList = (0 until cats.length()).map { j ->
                    val co = cats.getJSONObject(j)
                    Category(co.getString("name"), co.getString("url").split("|"))
                }
                list += build(o.getString("id"), o.getString("name"), catList)
            }
        } catch (_: Exception) {
        }
        // Removed servers: Nagordola (user-added) is dropped automatically
        val kept = list.filterNot { s ->
            val n = s.name.lowercase()
            n.contains("nagordola") || n.contains("nagor dola") || n.contains("nagordolla") || n.contains("নাগরদোলা") ||
                s.categories.any { c -> c.urls.any { it.lowercase().contains("nagordola") } }
        }
        customServers = kept
        if (kept.size != list.size) save(c)
    }

    private fun build(id: String, name: String, cats: List<Category>) = MediaServer(
        id = id,
        name = name,
        shortLogo = name.split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.take(1).uppercase() }.ifBlank { "S" },
        logoColor = Color(colors[(id.hashCode() and 0x7fffffff) % colors.size]),
        categories = cats
    )

    private fun save(c: Context) {
        val arr = JSONArray()
        customServers.forEach { s ->
            val cats = JSONArray()
            s.categories.forEach { cat -> cats.put(JSONObject().put("name", cat.name).put("url", cat.urls.joinToString("|"))) }
            arr.put(JSONObject().put("id", s.id).put("name", s.name).put("cats", cats))
        }
        appPrefs(c).edit().putString("custom_servers", arr.toString()).apply()
    }

    /** প্রতি লাইনে একটা লিংক; চাইলে "নাম | লিংক" লেখা যায় */
    fun add(c: Context, name: String, linesText: String): String? {
        val cats = linesText.lines().map { it.trim() }.filter { it.isNotBlank() }.mapNotNull { line ->
            val parts = line.split("|").map { it.trim() }
            val url = parts.last().let { if (it.startsWith("http")) it else return@mapNotNull null }
            val catName = if (parts.size > 1) parts.first() else
                Uri.decode(url.trimEnd('/').substringAfterLast("/")).ifBlank { "Home" }
            Category(catName, if (url.endsWith("/") || url.contains("?") || url.endsWith(".html")) url else "$url/")
        }
        if (name.isBlank()) return "Enter a server name"
        if (cats.isEmpty()) return "Enter at least one http/https link"
        val id = "custom_" + System.currentTimeMillis()
        customServers = customServers + build(id, name.trim(), cats)
        save(c)
        return null
    }

    fun remove(c: Context, id: String) {
        customServers = customServers.filterNot { it.id == id }
        save(c)
        if (selectedServerId == id) selectedServerId = builtInServers.first().id
    }
}

/* ============================================================================
   ৩. সার্ভার চালু আছে কিনা (🟢/🔴 + সময়)
   ============================================================================ */
internal object ServerStatus {
    val status = mutableStateMapOf<String, Pair<Boolean, Long>>()
    var checking by mutableStateOf(false)

    suspend fun checkAll() = coroutineScope {
        checking = true
        servers.map { s -> async(Dispatchers.IO) { status[s.id] = ping(s) } }.awaitAll()
        checking = false
    }

    private fun ping(s: MediaServer): Pair<Boolean, Long> {
        val target = s.categories.firstOrNull()?.urls?.firstOrNull()?.substringBefore("#") ?: return false to 0L
        val start = System.currentTimeMillis()
        return try {
            val conn = (URL(target).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 6000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "Mozilla/5.0")
            }
            val code = conn.responseCode
            conn.disconnect()
            (code in 200..499) to (System.currentTimeMillis() - start)
        } catch (_: Exception) {
            false to (System.currentTimeMillis() - start)
        }
    }
}

@Composable
internal fun ServerStatusDot(id: String) {
    val st = ServerStatus.status[id] ?: return
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(if (st.first) Color(0xFF2ECC71) else Color(0xFFE74C3C)))
        Spacer(Modifier.width(4.dp))
        Text(if (st.first) "${st.second}ms" else "Off", color = TvMuted, fontSize = 11.sp)
    }
}

/* ============================================================================
   ৪. Crash রিপোর্ট
   ============================================================================ */
internal object CrashReporter {
    private fun file(c: Context) = File(c.filesDir, "last_crash.txt")

    fun install(c: Context) {
        val app = c.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            try {
                val sw = StringWriter()
                e.printStackTrace(PrintWriter(sw))
                file(app).writeText(
                    "MBox Pro ${BuildConfigInfo.versionName}\n" +
                        "Time: ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())}\n" +
                        "Device: ${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE}, SDK ${Build.VERSION.SDK_INT})\n" +
                        "Thread: ${t.name}\n\n" + sw.toString().take(20_000)
                )
            } catch (_: Exception) {
            }
            previous?.uncaughtException(t, e)
        }
    }

    fun pending(c: Context): String? = file(c).takeIf { it.exists() }?.readText()
    fun clear(c: Context) { file(c).delete() }

    fun share(c: Context, text: String) {
        try {
            c.startActivity(
                Intent.createChooser(
                    Intent(Intent.ACTION_SEND).setType("text/plain")
                        .putExtra(Intent.EXTRA_SUBJECT, "MBox Pro crash report")
                        .putExtra(Intent.EXTRA_TEXT, text)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    "Send report"
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (_: Exception) {
        }
    }
}

/* ============================================================================
   ৫. অ্যাপের ভেতর থেকে আপডেট (GitHub Releases)
   ============================================================================ */
internal object Updater {
    private const val API = "https://api.github.com/repos/faria2177/MovieBox/releases/latest"

    data class Info(val version: String, val notes: String, val apkUrl: String, val apkName: String, val size: Long)

    var available by mutableStateOf<Info?>(null)
    var progress by mutableStateOf(-1f)
    var message by mutableStateOf("")
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null

    private fun versionParts(v: String) = Regex("\\d+").findAll(v.substringBefore("-")).map { it.value.toInt() }.toList()

    private fun isNewer(remote: String, local: String): Boolean {
        val r = versionParts(remote)
        val l = versionParts(local)
        for (i in 0 until maxOf(r.size, l.size)) {
            val a = r.getOrElse(i) { 0 }
            val b = l.getOrElse(i) { 0 }
            if (a != b) return a > b
        }
        return false
    }

    suspend fun check(c: Context, manual: Boolean = false): Info? = withContext(Dispatchers.IO) {
        try {
            val conn = (URL(API).openConnection() as HttpURLConnection).apply {
                connectTimeout = 12_000
                readTimeout = 12_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "MBoxPro-App")
            }
            val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
            conn.disconnect()
            val tag = json.optString("tag_name").removePrefix("v")
            appPrefs(c).edit().putLong("update_checked_at", System.currentTimeMillis()).apply()
            if (!isNewer(tag, BuildConfigInfo.versionName)) {
                if (manual) message = "You're on the latest version (${BuildConfigInfo.versionName})"
                return@withContext null
            }
            val assets = json.optJSONArray("assets") ?: JSONArray()
            val abi = Build.SUPPORTED_ABIS.firstOrNull().orEmpty()
            var chosen: JSONObject? = null
            for (i in 0 until assets.length()) {
                val a = assets.getJSONObject(i)
                val n = a.optString("name")
                if (!n.endsWith(".apk")) continue
                val match = when {
                    abi.startsWith("armeabi") -> n.contains("armeabi-v7a")
                    abi.startsWith("arm64") -> n.contains("arm64")
                    else -> n.contains("universal")
                }
                if (match) chosen = a
                if (chosen == null && n.contains("universal")) chosen = a
            }
            val a = chosen ?: return@withContext null
            Info(tag.substringBefore("-"), json.optString("body").take(1500), a.optString("browser_download_url"), a.optString("name"), a.optLong("size"))
                .also { available = it; UpdateNotifier.notify(c, it.version) }
        } catch (e: Exception) {
            val fb = try { checkViaWebsite(c) } catch (_: Exception) { null }
            if (fb == null && manual) message = "Couldn't check for updates: ${e.message}"
            fb
        }
    }

    /** GitHub's API allows only 60 requests/hour per IP — many BDIX users share one IP.
     *  Fallback: github.com/…/releases/latest redirects to the newest tag; build the APK link from it. */
    private fun checkViaWebsite(c: Context): Info? {
        val conn = (URL("https://github.com/faria2177/MovieBox/releases/latest").openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = false
            connectTimeout = 12_000
            readTimeout = 12_000
            setRequestProperty("User-Agent", "MBoxPro-App")
        }
        val loc = conn.getHeaderField("Location").orEmpty()
        conn.disconnect()
        val tag = loc.substringAfterLast("/tag/", "").ifBlank { return null }
        val ver = tag.removePrefix("v").substringBefore("-")
        appPrefs(c).edit().putLong("update_checked_at", System.currentTimeMillis()).apply()
        if (!isNewer(ver, BuildConfigInfo.versionName)) return null
        val abi = Build.SUPPORTED_ABIS.firstOrNull().orEmpty()
        val name = when {
            abi.startsWith("armeabi") -> "MBoxPro-v$ver-AndroidTV-32bit-armeabi-v7a.apk"
            abi.startsWith("arm64") -> "MBoxPro-v$ver-64bit-arm64-v8a.apk"
            else -> "MBoxPro-v$ver-universal.apk"
        }
        return Info(ver, "", "https://github.com/faria2177/MovieBox/releases/download/$tag/$name", name, 0L)
            .also { available = it; UpdateNotifier.notify(c, it.version) }
    }

    /** true when the downloaded APK is signed with a different key than the installed app */
    private fun signatureMismatch(c: Context, apk: File): Boolean = try {
        val pm = c.packageManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val a = pm.getPackageArchiveInfo(apk.path, android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES)?.signingInfo
            val i = pm.getPackageInfo(c.packageName, android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES).signingInfo
            val sa = (a?.apkContentsSigners ?: emptyArray()).map { it.toCharsString() }.toSet()
            val si = (i?.apkContentsSigners ?: emptyArray()).map { it.toCharsString() }.toSet()
            sa.isNotEmpty() && si.isNotEmpty() && sa != si
        } else {
            @Suppress("DEPRECATION")
            val a = pm.getPackageArchiveInfo(apk.path, android.content.pm.PackageManager.GET_SIGNATURES)?.signatures
            @Suppress("DEPRECATION")
            val i = pm.getPackageInfo(c.packageName, android.content.pm.PackageManager.GET_SIGNATURES).signatures
            val sa = (a ?: emptyArray()).map { it.toCharsString() }.toSet()
            val si = (i ?: emptyArray()).map { it.toCharsString() }.toSet()
            sa.isNotEmpty() && si.isNotEmpty() && sa != si
        }
    } catch (_: Exception) {
        false
    }

    var needsReinstall by mutableStateOf(false)

    fun shouldAutoCheck(c: Context) = System.currentTimeMillis() - appPrefs(c).getLong("update_checked_at", 0L) > 6 * 3600_000L

    fun downloadAndInstall(c: Context, info: Info) {
        if (job?.isActive == true) return
        val app = c.applicationContext
        job = scope.launch {
            try {
                progress = 0f
                val dir = File(app.cacheDir, "updates").apply { mkdirs() }
                dir.listFiles()?.forEach { it.delete() }
                val out = File(dir, info.apkName)
                var url = info.apkUrl
                var conn: HttpURLConnection
                var hops = 0
                while (true) {
                    conn = (URL(url).openConnection() as HttpURLConnection).apply {
                        instanceFollowRedirects = false
                        connectTimeout = 20_000
                        readTimeout = 30_000
                        setRequestProperty("User-Agent", "MBoxPro-App")
                    }
                    val code = conn.responseCode
                    if (code in 300..399 && hops++ < 6) {
                        url = URL(URL(url), conn.getHeaderField("Location")).toString()
                        conn.disconnect()
                        continue
                    }
                    break
                }
                val total = conn.lengthCompat().takeIf { it > 0 } ?: info.size
                conn.inputStream.use { input ->
                    out.outputStream().use { output ->
                        val buf = ByteArray(32 * 1024)
                        var done = 0L
                        while (isActive) {
                            val r = input.read(buf)
                            if (r < 0) break
                            output.write(buf, 0, r)
                            done += r
                            if (total > 0) progress = done.toFloat() / total
                        }
                    }
                }
                conn.disconnect()
                progress = 1f
                if (signatureMismatch(app, out)) {
                    needsReinstall = true
                    pendingApk = out
                } else {
                    withContext(Dispatchers.Main) { install(app, out) }
                }
            } catch (e: Exception) {
                message = "Download failed: ${e.message}"
            } finally {
                progress = -1f
            }
        }
    }

    var pendingApk: File? = null

    /** Uninstall the old app (the new APK stays in a public folder isn't possible, so we open the uninstall screen). */
    fun startUninstall(c: Context) {
        try {
            c.startActivity(Intent(Intent.ACTION_DELETE, Uri.parse("package:${c.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
        }
    }

    /** APK waiting for the "Install unknown apps" permission (installed automatically when the user comes back). */
    private var waitingApk: File? = null

    fun resumePendingInstall(c: Context) {
        val apk = waitingApk ?: return
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || c.packageManager.canRequestPackageInstalls()) {
            waitingApk = null
            if (apk.exists()) install(c, apk)
        }
    }

    private fun tryStart(c: Context, i: Intent): Boolean = try {
        c.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true
    } catch (_: Exception) {
        false
    }

    private fun install(c: Context, apk: File) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !c.packageManager.canRequestPackageInstalls()) {
            waitingApk = apk
            Toast.makeText(c, "Turn on “Allow from this source” for MBox Pro, then come back — the update installs automatically", Toast.LENGTH_LONG).show()
            // Android TV boxes often hide this screen: fall back to the app's details page, then to the installer itself
            val opened = tryStart(c, Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${c.packageName}"))) ||
                tryStart(c, Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${c.packageName}"))) ||
                tryStart(c, Intent(Settings.ACTION_SECURITY_SETTINGS))
            if (opened) return
        }
        val uri = FileProvider.getUriForFile(c, "${c.packageName}.fileprovider", apk)
        val ok = tryStart(
            c, Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        ) || tryStart(
            c, @Suppress("DEPRECATION") Intent(Intent.ACTION_INSTALL_PACKAGE).setData(uri)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        )
        if (!ok) message = "This device has no package installer. Download the APK from GitHub Releases instead."
    }
}

/** অ্যাপ খোলার সময়: আপডেট আর crash রিপোর্টের ডায়ালগ */
@Composable
internal fun AppStartupPrompts() {
    val context = LocalContext.current
    var crash by remember { mutableStateOf(CrashReporter.pending(context)) }
    var dismissedUpdate by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            val before = Updater.available?.version
            Updater.check(context)
            if (Updater.available?.version != before) dismissedUpdate = false
            kotlinx.coroutines.delay(2 * 3600_000L)
        }
    }
    val lifecycle = androidx.compose.ui.platform.LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val obs = androidx.lifecycle.LifecycleEventObserver { _, e ->
            if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) Updater.resumePendingInstall(context)
            if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME &&
                System.currentTimeMillis() - appPrefs(context).getLong("update_checked_at", 0L) > 20 * 60_000L
            ) {
                kotlinx.coroutines.CoroutineScope(Dispatchers.Main).launch {
                    Updater.check(context)
                    if (Updater.available != null) dismissedUpdate = false
                }
            }
        }
        lifecycle.addObserver(obs)
        onDispose { lifecycle.removeObserver(obs) }
    }
    LaunchedEffect(Updater.message) {
        if (Updater.message.isNotBlank()) Toast.makeText(context, Updater.message, Toast.LENGTH_LONG).show()
    }
    val info = Updater.available
    if (Updater.needsReinstall) {
        ProDialog(
            title = "One-time reinstall needed",
            body = "This update is signed with MBox Pro's new release key, so Android can't install it over the current app.\n\n" +
                "1. Settings → Save backup (keeps My List & history)\n2. Uninstall MBox Pro\n3. Install the new version from GitHub Releases, then Restore from backup.\n\nAfter this, updates install directly.",
            primary = "Uninstall now",
            onPrimary = { Updater.needsReinstall = false; Updater.startUninstall(context) },
            secondary = "Later",
            onSecondary = { Updater.needsReinstall = false }
        )
        return
    }
    when {
        crash != null -> ProDialog(
            title = "The app closed unexpectedly last time",
            body = "Sending the report helps us find and fix the problem.\n\n" + crash!!.lines().take(6).joinToString("\n"),
            primary = "Share report",
            onPrimary = { CrashReporter.share(context, crash!!); CrashReporter.clear(context); crash = null },
            secondary = "Dismiss",
            onSecondary = { CrashReporter.clear(context); crash = null }
        )

        info != null && !dismissedUpdate -> ProDialog(
            title = "New version available: v${info.version}",
            body = (if (Updater.progress >= 0f) "Downloading… ${(Updater.progress * 100).toInt()}%\n\n" else "") +
                "Current: v${BuildConfigInfo.versionName}  •  ${info.apkName}\n\n" + info.notes.take(400),
            primary = if (Updater.progress >= 0f) "Downloading…" else "Update",
            onPrimary = { if (Updater.progress < 0f) Updater.downloadAndInstall(context, info) },
            secondary = "Later",
            onSecondary = { dismissedUpdate = true },
            progress = Updater.progress
        )
    }
}

@Composable
internal fun ProDialog(
    title: String,
    body: String,
    primary: String,
    onPrimary: () -> Unit,
    secondary: String,
    onSecondary: () -> Unit,
    progress: Float = -1f
) {
    val primaryFocus = remember { androidx.compose.ui.focus.FocusRequester() }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(150)
        try { primaryFocus.requestFocus() } catch (_: Exception) {}
    }
    androidx.compose.ui.window.Dialog(onDismissRequest = onSecondary, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.4f)), contentAlignment = Alignment.Center) {
        Column(
            Modifier
                .padding(24.dp)
                .widthInSafe()
                .clip(RoundedCornerShape(20.dp))
                .background(TvPanel)
                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(20.dp))
                .padding(22.dp)
        ) {
            Text(title, color = TvText, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            Text(body, color = TvMuted, fontSize = 13.sp, maxLines = 14, overflow = TextOverflow.Ellipsis)
            if (progress >= 0f) {
                Spacer(Modifier.height(12.dp))
                Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.12f))) {
                    Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).height(6.dp).background(TvAccent))
                }
            }
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    primary, color = Color.White, fontWeight = FontWeight.Bold,
                    modifier = Modifier.focusRequester(primaryFocus).tvClickable(RoundedCornerShape(12.dp)) { onPrimary() }
                        .background(Brush.linearGradient(listOf(TvAccent, TvAccent2))).padding(horizontal = 18.dp, vertical = 11.dp)
                )
                Text(
                    secondary, color = TvText, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.tvClickable(RoundedCornerShape(12.dp)) { onSecondary() }
                        .background(TvCard).padding(horizontal = 18.dp, vertical = 11.dp)
                )
            }
        }
    }
}

}

private fun Modifier.widthInSafe(): Modifier = this.then(Modifier.fillMaxWidth(0.9f))

/* ============================================================================
   ৬. ডাউনলোড করা ভিডিও (অফলাইন)
   ============================================================================ */
internal data class LocalVideo(val title: String, val uri: String, val size: Long)

internal fun queryDownloadedVideos(c: Context): List<LocalVideo> {
    val out = mutableListOf<LocalVideo>()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        try {
            val col = MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
            c.contentResolver.query(
                col,
                arrayOf(MediaStore.Video.Media._ID, MediaStore.Video.Media.DISPLAY_NAME, MediaStore.Video.Media.SIZE),
                "${MediaStore.Video.Media.RELATIVE_PATH} LIKE ?",
                arrayOf("%MBox Pro%"),
                "${MediaStore.Video.Media.DATE_ADDED} DESC"
            )?.use { cur ->
                while (cur.moveToNext()) {
                    val id = cur.getLong(0)
                    out += LocalVideo(cur.getString(1) ?: "Video", ContentUris.withAppendedId(col, id).toString(), cur.getLong(2))
                }
            }
        } catch (_: Exception) {
        }
    }
    if (out.isEmpty()) {
        @Suppress("DEPRECATION")
        val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES), "MBox Pro")
        dir.listFiles()?.filter { it.isFile }?.sortedByDescending { it.lastModified() }?.forEach {
            out += LocalVideo(it.name, Uri.fromFile(it).toString(), it.length())
        }
    }
    return out
}

@Composable
internal fun DownloadedScreen(onBack: () -> Unit, onPlay: (List<PlayItem>, Int) -> Unit) {
    val context = LocalContext.current
    var list by remember { mutableStateOf<List<LocalVideo>?>(null) }
    var reload by remember { mutableStateOf(0) }
    LaunchedEffect(reload) { list = withContext(Dispatchers.IO) { queryDownloadedVideos(context) } }
    ProPage("Downloaded videos", onBack) {
        val l = list
        when {
            l == null -> item { Box(Modifier.fillMaxWidth().padding(30.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = TvAccent) } }
            l.isEmpty() -> item { Text("Nothing downloaded yet.\nFiles are saved in: Movies / MBox Pro", color = TvMuted, modifier = Modifier.padding(8.dp)) }
            else -> itemsIndexed(l) { i, v ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 4.dp).tvClickable(RoundedCornerShape(12.dp), 1.02f) {
                        onPlay(l.map { PlayItem(it.title, it.uri) }, i)
                    }.background(TvCard).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(40.dp).clip(CircleShape).background(TvAccent.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.PlayArrow, null, tint = TvAccent)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(v.title, color = TvText, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(formatBytes(v.size), color = TvMuted, fontSize = 12.sp)
                    }
                    Icon(
                        Icons.Filled.Delete, "Delete", tint = TvMuted,
                        modifier = Modifier.size(36.dp).clip(CircleShape).clickable {
                            try {
                                val u = Uri.parse(v.uri)
                                if (u.scheme == "file") File(u.path ?: "").delete() else context.contentResolver.delete(u, null, null)
                                reload++
                            } catch (e: Exception) {
                                Toast.makeText(context, "Couldn't delete: ${e.message}", Toast.LENGTH_SHORT).show()
                            }
                        }.padding(7.dp)
                    )
                }
            }
        }
    }
}

/* ============================================================================
   ৭. স্কেলেটন লোডিং (ঝিকমিক)
   ============================================================================ */
internal fun Modifier.shimmer(): Modifier = composed {
    val t = rememberInfiniteTransition(label = "shimmer")
    val x by t.animateFloat(0f, 1000f, infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart), label = "x")
    background(Brush.linearGradient(listOf(TvCard, Color(0xFF2B2335), TvCard), start = Offset(x - 300f, 0f), end = Offset(x, 300f)))
}

/* ============================================================================
   ৮. পেছনে ডাউনলোড (Foreground service + নোটিফিকেশন)
   ============================================================================ */
class DownloadForegroundService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        createChannel(this)
        val notif = build("Starting download…", -1)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
            } else startForeground(NOTIF_ID, notif)
        } catch (_: Exception) {
            stopSelf()
            return START_NOT_STICKY
        }
        scope.coroutineContext[Job]?.children?.forEach { it.cancel() }
        scope.launch {
            var idle = 0
            while (isActive) {
                val tasks = DownloadQueueManager.tasks.toList()
                val active = tasks.firstOrNull { it.status == DownloadStatus.DOWNLOADING }
                val queued = tasks.count { it.status == DownloadStatus.QUEUED }
                if (active == null && queued == 0) {
                    if (++idle > 3) break
                } else {
                    idle = 0
                    val pct = if (active != null && active.totalBytes > 0) (active.downloadedBytes * 100 / active.totalBytes).toInt() else -1
                    val text = (active?.title ?: "Waiting…") + if (queued > 0) "  (+$queued queued)" else ""
                    val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
                    nm.notify(NOTIF_ID, build(text, pct))
                }
                delay(1000)
            }
            androidx.core.app.ServiceCompat.stopForeground(this@DownloadForegroundService, androidx.core.app.ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun build(text: String, pct: Int): Notification {
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle("MBox Pro downloads")
            .setContentText(text)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .setContentIntent(open)
            .setProgress(100, pct.coerceAtLeast(0), pct < 0)
            .build()
    }

    override fun onDestroy() {
        scope.coroutineContext[Job]?.cancel()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL = "mbox_downloads"
        private const val NOTIF_ID = 4101

        private fun createChannel(c: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val nm = c.getSystemService(NOTIFICATION_SERVICE) as NotificationManager
                if (nm.getNotificationChannel(CHANNEL) == null) {
                    nm.createNotificationChannel(NotificationChannel(CHANNEL, "Downloads", NotificationManager.IMPORTANCE_LOW))
                }
            }
        }

        fun start(c: Context) {
            try {
                ContextCompat.startForegroundService(c, Intent(c, DownloadForegroundService::class.java))
            } catch (_: Exception) {
            }
        }
    }
}

internal fun needsNotificationPermission(c: Context) =
    Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED

/* ============================================================================
   ৯. TMDB — গল্প, রেটিং, অভিনেতা, ট্রেলার (ব্যবহারকারীর নিজের API key দিয়ে)
   ============================================================================ */
internal data class TmdbInfo(
    val title: String,
    val overview: String,
    val rating: Double,
    val genres: List<String>,
    val runtime: Int,
    val backdrop: String?,
    val poster: String?,
    val cast: List<String>,
    val trailerKey: String?,
    val id: Int = 0
)

internal object Tmdb {
    private val cache = mutableMapOf<String, TmdbInfo?>()
    fun key(c: Context) = appPrefs(c).getString("tmdb_key", "").orEmpty().trim()

    private fun get(url: String): JSONObject {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 10_000
            setRequestProperty("Accept", "application/json")
        }
        return try {
            JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
        } finally {
            conn.disconnect()
        }
    }

    suspend fun lookup(c: Context, rawTitle: String, seriesHint: Boolean): TmdbInfo? = withContext(Dispatchers.IO) {
        val key = key(c)
        if (key.isBlank()) return@withContext null
        val year = yearOf(rawTitle)
        val clean = displayTitle(rawTitle)
            .replace(Regex("(?i)\\b(480p|720p|1080p|2160p|4k|web[- ]?dl|webrip|bluray|brrip|hdrip|x264|x265|hevc|amzn|nf|dual audio|hindi|english|esub|season.*)$"), "")
            .replace(Regex("[._\\[\\]()]"), " ").replace(Regex("\\s+"), " ").trim()
        val cacheKey = "$clean|$year|$seriesHint"
        if (cache.containsKey(cacheKey)) return@withContext cache[cacheKey]
        val info = try {
            val type = if (seriesHint) "tv" else "movie"
            val yearParam = if (year.isNotBlank()) (if (seriesHint) "&first_air_date_year=$year" else "&year=$year") else ""
            val search = get("https://api.themoviedb.org/3/search/$type?api_key=$key&query=${URLEncoder.encode(clean, "UTF-8")}$yearParam")
            var first = search.optJSONArray("results")?.optJSONObject(0)
            var usedType = type
            if (first == null) {
                val other = if (seriesHint) "movie" else "tv"
                first = get("https://api.themoviedb.org/3/search/$other?api_key=$key&query=${URLEncoder.encode(clean, "UTF-8")}")
                    .optJSONArray("results")?.optJSONObject(0)
                usedType = other
            }
            if (first == null) null else {
                val d = get("https://api.themoviedb.org/3/$usedType/${first.getInt("id")}?api_key=$key&append_to_response=credits,videos")
                val genres = d.optJSONArray("genres")?.let { g -> (0 until g.length()).map { g.getJSONObject(it).optString("name") } }.orEmpty()
                val cast = d.optJSONObject("credits")?.optJSONArray("cast")?.let { a -> (0 until minOf(a.length(), 10)).map { a.getJSONObject(it).optString("name") } }.orEmpty()
                val vids = d.optJSONObject("videos")?.optJSONArray("results")
                val trailer = vids?.let { v -> (0 until v.length()).map { v.getJSONObject(it) }.firstOrNull { it.optString("site") == "YouTube" && it.optString("type") == "Trailer" }?.optString("key") }
                val runtime = d.optInt("runtime", 0).takeIf { it > 0 } ?: d.optJSONArray("episode_run_time")?.optInt(0) ?: 0
                TmdbInfo(
                    title = d.optString("title").ifBlank { d.optString("name") },
                    overview = d.optString("overview"),
                    rating = d.optDouble("vote_average", 0.0),
                    genres = genres,
                    runtime = runtime,
                    backdrop = d.optString("backdrop_path").takeIf { it.isNotBlank() && it != "null" }?.let { "https://image.tmdb.org/t/p/w1280$it" },
                    poster = d.optString("poster_path").takeIf { it.isNotBlank() && it != "null" }?.let { "https://image.tmdb.org/t/p/w500$it" },
                    cast = cast,
                    trailerKey = trailer,
                    id = d.optInt("id", 0)
                )
            }
        } catch (_: Exception) {
            null
        }
        cache[cacheKey] = info
        info
    }

    private val stillCache = mutableMapOf<String, String?>()
    /** একটা TV এপিসোডের TMDB স্টিল ছবি (না থাকলে null) */
    suspend fun episodeStill(c: Context, seriesId: Int, season: Int, episode: Int): String? = withContext(Dispatchers.IO) {
        val key = key(c)
        if (key.isBlank() || seriesId <= 0) return@withContext null
        val ck = "$seriesId-$season-$episode"
        if (stillCache.containsKey(ck)) return@withContext stillCache[ck]
        val still = try {
            get("https://api.themoviedb.org/3/tv/$seriesId/season/$season/episode/$episode?api_key=$key")
                .optString("still_path").takeIf { it.isNotBlank() && it != "null" }
                ?.let { "https://image.tmdb.org/t/p/w400$it" }
        } catch (_: Exception) {
            null
        }
        stillCache[ck] = still
        still
    }
}

/** ডিটেইল পেজে TMDB তথ্যের অংশ (ফোন ও TV) */
@Composable
internal fun TmdbInfoBlock(title: String, seriesHint: Boolean, tv: Boolean = false) {
    val context = LocalContext.current
    var info by remember(title) { mutableStateOf<TmdbInfo?>(null) }
    var loading by remember(title) { mutableStateOf(Tmdb.key(context).isNotBlank()) }
    LaunchedEffect(title) {
        if (Tmdb.key(context).isNotBlank()) {
            info = Tmdb.lookup(context, title, seriesHint)
            loading = false
        }
    }
    val i = info
    if (loading) {
        Box(Modifier.fillMaxWidth().height(60.dp).padding(horizontal = 16.dp).clip(RoundedCornerShape(12.dp)).shimmer())
        return
    }
    if (i == null) return
    Column(Modifier.fillMaxWidth().padding(horizontal = if (tv) 0.dp else 16.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (i.rating > 0) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Star, null, tint = Color(0xFFFFC107), modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(String.format(Locale.US, "%.1f", i.rating), color = TvText, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
            if (i.runtime > 0) Text("${i.runtime / 60}h ${i.runtime % 60}m".removePrefix("0h "), color = TvMuted, fontSize = 13.sp)
            if (i.genres.isNotEmpty()) Text(i.genres.take(3).joinToString(" • "), color = TvMuted, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (i.overview.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(i.overview, color = TvText.copy(alpha = 0.88f), fontSize = 14.sp, lineHeight = 20.sp, maxLines = if (tv) 4 else 7, overflow = TextOverflow.Ellipsis)
        }
        if (i.cast.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text("Cast", color = TvMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(i.cast) { name ->
                    Text(name, color = TvText, fontSize = 12.sp, modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(TvCard).padding(horizontal = 12.dp, vertical = 7.dp))
                }
            }
        }
        if (i.trailerKey != null) {
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.tvClickable(RoundedCornerShape(12.dp)) {
                    try {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/watch?v=${i.trailerKey}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    } catch (_: Exception) {
                    }
                }.background(Color(0xFFCC0000)).padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.PlayArrow, null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Watch trailer", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }
    }
}

/* ============================================================================
   ১০. নতুন Pro Settings
   ============================================================================ */
@Composable
internal fun ProPage(title: String, onBack: () -> Unit, content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit) {
    Column(Modifier.fillMaxSize().background(TvBg)) {
        Box(
            Modifier.fillMaxWidth()
                .background(Brush.verticalGradient(listOf(TvAccent.copy(alpha = 0.22f), TvBg)))
                .statusBarsPadding()
                .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(42.dp).tvClickable(CircleShape) { onBack() }.background(TvCard.copy(alpha = 0.9f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.ArrowBack, "Back", tint = Color.White)
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(title, color = TvText, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                    Text("MBox Pro ${BuildConfigInfo.versionName}", color = TvMuted, fontSize = 12.sp)
                }
            }
        }
        LazyColumn(Modifier.fillMaxSize().navigationBarsPadding(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 40.dp), content = content)
    }
}

/** Icon picked from the setting's title so every row gets a matching symbol. */
private fun settingIcon(title: String): androidx.compose.ui.graphics.vector.ImageVector {
    val t = title.lowercase()
    return when {
        "profile" in t -> Icons.Filled.Person
        "pin" in t -> Icons.Filled.Lock
        "kids" in t -> Icons.Filled.ChildCare
        "theme" in t -> Icons.Filled.Palette
        "server" in t -> Icons.Filled.Dns
        "tmdb" in t || "movie info" in t -> Icons.Filled.Info
        "subtitle" in t -> Icons.Filled.ClosedCaption
        "player" in t -> Icons.Filled.PlayCircle
        "wi-fi" in t || "wifi" in t -> Icons.Filled.Wifi
        "mp4" in t || "mkv" in t -> Icons.Filled.Movie
        "downloaded" in t || "offline" in t -> Icons.Filled.VideoLibrary
        "download" in t -> Icons.Filled.Download
        "cache" in t -> Icons.Filled.CleaningServices
        "restore" in t -> Icons.Filled.Restore
        "back up" in t || "backup" in t -> Icons.Filled.Backup
        "phone" in t || "tv" in t || "remote" in t -> Icons.Filled.Cast
        "update" in t -> Icons.Filled.SystemUpdate
        "crash" in t || "report" in t -> Icons.Filled.BugReport
        "storage" in t -> Icons.Filled.Storage
        "app" == t -> Icons.Filled.Apps
        else -> Icons.Filled.Tune
    }
}

@Composable
private fun SettingIconTile(title: String) {
    Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(TvAccent.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
        Icon(settingIcon(title), null, tint = TvAccent, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun SettingHeader(text: String) {
    Row(Modifier.padding(start = 2.dp, top = 26.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(width = 3.dp, height = 14.dp).clip(RoundedCornerShape(2.dp)).background(TvAccent))
        Spacer(Modifier.width(8.dp))
        Text(text.uppercase(), color = TvMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
    }
}

@Composable
private fun SettingSwitch(title: String, sub: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 3.dp).tvClickable(RoundedCornerShape(14.dp), 1.02f) { onChange(!value) }
            .background(TvCard).border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingIconTile(title)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = TvText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            if (sub.isNotBlank()) Text(sub, color = TvMuted, fontSize = 12.sp)
        }
        Switch(
            checked = value, onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = TvAccent, checkedThumbColor = Color.White, uncheckedTrackColor = TvBg, uncheckedThumbColor = TvMuted, uncheckedBorderColor = TvMuted.copy(alpha = 0.5f))
        )
    }
}

@Composable
private fun SettingButton(title: String, sub: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 3.dp).tvClickable(RoundedCornerShape(14.dp), 1.02f) { onClick() }
            .background(TvCard).border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingIconTile(title)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = TvText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            if (sub.isNotBlank()) Text(sub, color = TvMuted, fontSize = 12.sp, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        }
        Icon(Icons.Filled.ChevronRight, null, tint = TvMuted.copy(alpha = 0.7f))
    }
}

@Composable
internal fun ProField(value: String, onChange: (String) -> Unit, hint: String, singleLine: Boolean = true) {
    BasicTextField(
        value = value,
        onValueChange = onChange,
        singleLine = singleLine,
        textStyle = TextStyle(color = TvText, fontSize = 14.sp),
        cursorBrush = SolidColor(TvAccent),
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(12.dp)).background(TvCard)
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp)).padding(14.dp)
            .then(if (!singleLine) Modifier.heightIn(min = 90.dp) else Modifier),
        decorationBox = { inner ->
            if (value.isEmpty()) Text(hint, color = TvMuted, fontSize = 14.sp)
            inner()
        }
    )
}

@Composable
internal fun ProSettingsScreen(onBack: () -> Unit, onOpenDownloads: () -> Unit, onOpenDownloaded: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { appPrefs(context) }
    val scope = rememberCoroutineScope()
    var tmdbKey by remember { mutableStateOf(prefs.getString("tmdb_key", "").orEmpty()) }
    var newServerName by remember { mutableStateOf("") }
    var newServerLinks by remember { mutableStateOf("") }
    var newProfile by remember { mutableStateOf("") }
    var newProfileKids by remember { mutableStateOf(false) }
    var subSize by remember { mutableStateOf(prefs.getFloat("sub_scale", 1f)) }
    var subBg by remember { mutableStateOf(prefs.getBoolean("sub_bg", true)) }
    var updateMsg by remember { mutableStateOf("") }
    val crash = remember { CrashReporter.pending(context) }
    var pinField by remember(currentProfile) { mutableStateOf(ProfileStore.profiles.firstOrNull { it.name == currentProfile }?.pin.orEmpty()) }
    var wifiOnly by remember { mutableStateOf(wifiOnlyDownloads(context)) }
    var cacheSize by remember { mutableStateOf(-1L) }
    LaunchedEffect(Unit) { cacheSize = withContext(Dispatchers.IO) { cacheBytes(context) } }
    val importer = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val text = try { context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } } catch (_: Exception) { null }
            val ok = text != null && importBackup(context, text)
            Toast.makeText(context, if (ok) "Backup restored — please reopen the app" else "Couldn't read the file", Toast.LENGTH_LONG).show()
            if (ok) { ProfileStore.load(context); CustomServerStore.load(context) }
        }
    }

    ProPage("Settings", onBack) {
        item { SettingHeader("Profiles") }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ProfileStore.profiles.toList()) { p ->
                    TvChip((if (p.kids) "🧒 " else "👤 ") + p.name + if (p.pin.isNotBlank()) " 🔒" else "", selected = p.name == currentProfile) { ProfileStore.requestSelect(context, p.name) }
                }
            }
        }
        item {
            Text("Current: $currentProfile${if (kidsMode) " (Animation/Cartoon only)" else ""}", color = TvMuted, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
        }
        item { ProField(pinField, { pinField = it.filter { ch -> ch.isDigit() }.take(6) }, "PIN for “$currentProfile” (4–6 digits, leave empty for no PIN)") }
        item {
            TvChip("Save PIN") {
                ProfileStore.setPin(context, currentProfile, pinField)
                Toast.makeText(context, if (pinField.isBlank()) "PIN removed" else "PIN set", Toast.LENGTH_SHORT).show()
            }
        }
        item { ProField(newProfile, { newProfile = it }, "New profile name") }
        item { SettingSwitch("Kids profile", "Shows only Animation / Cartoon categories", newProfileKids) { newProfileKids = it } }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                TvChip("＋ Add profile") {
                    if (ProfileStore.add(context, newProfile, newProfileKids)) { newProfile = ""; newProfileKids = false }
                    else Toast.makeText(context, "Enter a unique name", Toast.LENGTH_SHORT).show()
                }
                if (currentProfile != "Main") TvChip("Delete “$currentProfile”") { ProfileStore.remove(context, currentProfile) }
            }
        }

        item { SettingHeader("Theme") }
        item { ThemePickerGrid { id -> proThemeId = id; prefs.edit().putString("pro_theme", id).apply() } }

        item { SettingHeader("Server") }
        item {
            SettingButton(
                if (ServerStatus.checking) "Checking…" else "Check all servers",
                "Which servers open on your network (🟢) and which don't (🔴)"
            ) { scope.launch { ServerStatus.checkAll() } }
        }
        items(servers) { s ->
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(12.dp)).background(TvCard).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                ServerLogo(s, 30.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(s.name, color = TvText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    ServerStatusDot(s.id)
                }
                if (s.id.startsWith("custom_")) {
                    Icon(Icons.Filled.Delete, "Remove", tint = TvMuted, modifier = Modifier.size(34.dp).clip(CircleShape).clickable { CustomServerStore.remove(context, s.id) }.padding(6.dp))
                }
            }
        }
        item { Text("Add your own server (folder index / h5ai)", color = TvMuted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 14.dp, start = 2.dp)) }
        item { ProField(newServerName, { newServerName = it }, "Server name, e.g. My FTP") }
        item {
            ProField(
                newServerLinks, { newServerLinks = it },
                "One category link per line:\nEnglish | http://server/Movies/English/\nhttp://server/TV-Series/",
                singleLine = false
            )
        }
        item {
            TvChip("＋ Add server") {
                val err = CustomServerStore.add(context, newServerName, newServerLinks)
                if (err == null) {
                    newServerName = ""; newServerLinks = ""
                    Toast.makeText(context, "Server added", Toast.LENGTH_SHORT).show()
                } else Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
            }
        }

        item { SettingHeader("Movie info (TMDB)") }
        item {
            Text(
                "To show plot, rating, cast and trailers, create a free account at themoviedb.org and paste the “API Key” from Settings → API here.",
                color = TvMuted, fontSize = 12.sp
            )
        }
        item { ProField(tmdbKey, { tmdbKey = it.trim(); prefs.edit().putString("tmdb_key", tmdbKey).apply() }, "TMDB API Key (v3)") }

        item { SettingHeader("Player / Subtitles") }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0.8f to "Small", 1f to "Medium", 1.3f to "Large", 1.6f to "Extra large").forEach { (v, l) ->
                    TvChip(l, selected = subSize == v) { subSize = v; prefs.edit().putFloat("sub_scale", v).apply() }
                }
            }
        }
        item { SettingHeader("Security") }
        item {
            var lockOn by remember { mutableStateOf(AppLock.enabled(context)) }
            SettingSwitch("App lock", if (AppLock.deviceSecure(context)) "Ask for phone PIN / pattern / fingerprint when reopening" else "Set a screen lock on your phone first", lockOn) {
                if (!it || AppLock.deviceSecure(context)) { lockOn = it; AppLock.set(context, it) }
                else Toast.makeText(context, "Set a screen lock in phone Settings first", Toast.LENGTH_SHORT).show()
            }
        }
        item { SettingSwitch("Black box behind subtitles", "Easier to read", subBg) { subBg = it; prefs.edit().putBoolean("sub_bg", it).apply() } }

        item { SettingHeader("Downloads") }
        item {
            SettingSwitch("Downloads enabled", "Show a Download button on movie pages", downloadsEnabled) {
                downloadsEnabled = it; prefs.edit().putBoolean("downloads_enabled", it).apply()
            }
        }
        item {
            SettingSwitch("MP4/MKV only", "Other formats are skipped", downloadOnlyMp4Mkv) {
                downloadOnlyMp4Mkv = it; prefs.edit().putBoolean("download_only_mp4_mkv", it).apply()
            }
        }
        item {
            SettingSwitch("Download on Wi-Fi only", "Won't download on mobile data", wifiOnly) {
                wifiOnly = it; prefs.edit().putBoolean("wifi_only_downloads", it).apply()
            }
        }
        item { SettingButton("Download queue", "Active and queued downloads", onOpenDownloads) }
        item { SettingButton("Downloaded videos (offline)", "Watch without internet", onOpenDownloaded) }

        item { SettingHeader("Storage & backup") }
        item {
            SettingButton("Clear cache", if (cacheSize >= 0) "Posters & temp files: ${formatBytes(cacheSize)}" else "Calculating…") {
                scope.launch {
                    withContext(Dispatchers.IO) { clearCaches(context) }
                    cacheSize = withContext(Dispatchers.IO) { cacheBytes(context) }
                    Toast.makeText(context, "Cache cleared", Toast.LENGTH_SHORT).show()
                }
            }
        }
        item {
            SettingButton("Back up My List, history & servers", "Save/share as a file (to move to another phone or TV)") {
                try {
                    val dir = File(context.cacheDir, "backup").apply { mkdirs() }
                    val f = File(dir, "mboxpro-backup.json").apply { writeText(exportBackup(context)) }
                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f)
                    context.startActivity(
                        Intent.createChooser(
                            Intent(Intent.ACTION_SEND).setType("application/json").putExtra(Intent.EXTRA_STREAM, uri)
                                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),
                            "Save backup"
                        )
                    )
                } catch (e: Exception) {
                    Toast.makeText(context, "Couldn't create backup: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
        item { SettingButton("Restore from backup", "Pick a saved mboxpro-backup.json") { importer.launch(arrayOf("application/json", "text/*", "*/*")) } }

        item { SettingHeader("Phone ↔ TV") }
        item {
            if (isTvDevice(context)) TvPhoneRemoteCard()
            else Text("While playing, open the player ⋮ menu → “Send to TV”. MBox Pro must be open on the TV, on the same Wi-Fi.", color = TvMuted, fontSize = 13.sp)
        }

        item { SettingHeader("App") }
        item {
            SettingButton(
                if (Updater.progress >= 0f) "Downloading update… ${(Updater.progress * 100).toInt()}%" else "Check for updates",
                "Current version: v${BuildConfigInfo.versionName}" + if (updateMsg.isNotBlank()) "\n$updateMsg" else ""
            ) {
                scope.launch {
                    updateMsg = "Checking…"
                    val info = Updater.check(context, manual = true)
                    updateMsg = if (info != null) "New version v${info.version} — download started" else Updater.message
                    if (info != null) Updater.downloadAndInstall(context, info)
                }
            }
        }
        if (crash != null) {
            item { SettingButton("Share last crash report", crash.lines().getOrNull(1).orEmpty()) { CrashReporter.share(context, crash) } }
        }
        item { Spacer(Modifier.height(20.dp)) }
    }
}


/** প্রোফাইল বদলের সময় PIN চাওয়ার ডায়ালগ */
@Composable
internal fun PinPromptHost() {
    val context = LocalContext.current
    val target = ProfileStore.pinPrompt ?: return
    var pin by remember(target) { mutableStateOf("") }
    var wrong by remember(target) { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.7f)).clickable { ProfileStore.pinPrompt = null }, contentAlignment = Alignment.Center) {
        Column(
            Modifier.fillMaxWidth(0.85f).clip(RoundedCornerShape(20.dp)).background(TvPanel).clickable(enabled = false) {}.padding(22.dp)
        ) {
            Text("🔒 PIN for “$target”", color = TvText, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            ProField(pin, { pin = it.filter { ch -> ch.isDigit() }.take(6); wrong = false }, "Enter PIN")
            if (wrong) Text("Wrong PIN", color = Color(0xFFFF8A9A), fontSize = 13.sp)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TvChip("Unlock", selected = true) {
                    if (ProfileStore.checkPin(target, pin)) { ProfileStore.select(context, target); ProfileStore.pinPrompt = null } else wrong = true
                }
                TvChip("Cancel") { ProfileStore.pinPrompt = null }
            }
        }
    }
}
