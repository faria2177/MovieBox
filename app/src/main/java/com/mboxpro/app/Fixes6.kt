package com.mboxpro.app

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver

private fun extraPrefs(c: Context) = c.getSharedPreferences("mboxpro_extra", Context.MODE_PRIVATE)

/** সার্চ হিস্ট্রি — সর্বশেষ ১০টি সার্চ, নতুনটা আগে। */
internal object SearchHistory {
    private const val KEY = "search_history"
    fun get(c: Context): List<String> =
        extraPrefs(c).getString(KEY, "").orEmpty().split('\n').filter { it.isNotBlank() }

    fun add(c: Context, query: String) {
        val q = query.trim().replace('\n', ' ')
        if (q.length < 2) return
        val list = (listOf(q) + get(c).filterNot { it.equals(q, ignoreCase = true) }).take(10)
        extraPrefs(c).edit().putString(KEY, list.joinToString("\n")).apply()
    }

    fun clear(c: Context) {
        extraPrefs(c).edit().remove(KEY).apply()
    }
}

/** অ্যাপ লক — ফোনের নিজস্ব PIN / প্যাটার্ন / ফিঙ্গারপ্রিন্ট ব্যবহার করে। */
internal object AppLock {
    private const val KEY = "app_lock"
    fun enabled(c: Context) = extraPrefs(c).getBoolean(KEY, false)
    fun set(c: Context, on: Boolean) = extraPrefs(c).edit().putBoolean(KEY, on).apply()
    fun deviceSecure(c: Context): Boolean =
        (c.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager)?.isDeviceSecure == true
}

@Composable
internal fun AppLockHost() {
    val ctx = LocalContext.current
    var locked by remember { mutableStateOf(AppLock.enabled(ctx) && AppLock.deviceSecure(ctx)) }
    var leftAt by remember { mutableLongStateOf(0L) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        if (r.resultCode == Activity.RESULT_OK) locked = false
    }

    fun ask() {
        val km = ctx.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val intent = if (km != null && km.isDeviceSecure) km.createConfirmDeviceCredentialIntent("MBox Pro", "Unlock to continue") else null
        if (intent == null) locked = false else launcher.launch(intent)
    }

    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val obs = LifecycleEventObserver { _, e ->
            when (e) {
                Lifecycle.Event.ON_STOP -> if (!locked) leftAt = System.currentTimeMillis()
                Lifecycle.Event.ON_START ->
                    if (!locked && leftAt > 0L && AppLock.enabled(ctx) && AppLock.deviceSecure(ctx) &&
                        System.currentTimeMillis() - leftAt > 30_000L
                    ) locked = true
                else -> {}
            }
        }
        owner.lifecycle.addObserver(obs)
        onDispose { owner.lifecycle.removeObserver(obs) }
    }
    LaunchedEffect(locked) { if (locked) ask() }

    if (locked) {
        Box(
            Modifier.fillMaxSize().background(Color.Black).clickable { ask() },
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Icon(Icons.Filled.Lock, null, tint = TvAccent, modifier = Modifier.size(48.dp))
                Text("MBox Pro is locked", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Tap to unlock", color = Color.White, fontSize = 14.sp,
                    modifier = Modifier.clip(RoundedCornerShape(22.dp)).background(TvAccent.copy(alpha = 0.85f))
                        .padding(horizontal = 22.dp, vertical = 10.dp)
                )
            }
        }
    }
}

/** আপডেটের পর প্রথমবার খুললে নতুন কী কী এসেছে তা একবার দেখায়। */
internal object WhatsNew {
    private const val KEY = "last_seen_version"
    private val notes = mapOf(
        "4.29.0" to "• Detail page: poster + title, TMDB rating, category, genre pills, red PLAY, description More/Less, trailer card\n• Episode thumbnails from TMDB stills (poster fallback)\n• Back button is now a white circle",
        "4.28.0" to "• New MBoxPro wordmark: white MBox, accent Pro\n• Netflix-style splash: line sweep, letters rise in, fade out",
        "4.27.0" to "• Filter sheet redesigned: section headers, dashed check chips, 4-column year grid, RESET and red FILTER buttons",
        "4.26.0" to "• Movies and TV Shows: TMDB posters (when a TMDB key is set)\n• Genre filter in the filter sheet",
        "4.25.0" to "• Home hero (phone): TMDB rating stars and short story, when a TMDB key is set in Settings",
        "4.24.1" to "• Bottom bar: active tab is white (inactive grey), like the reference style",
        "4.24.0" to "• Search: 3-column poster grid, ALL / MOVIES / TV SERIES underline tabs\n• Server toggle moved to the right",
        "4.23.0" to "• Home hero: dashed MORE button (Play and My List removed on phone)",
        "4.22.0" to "• Series: season tabs with green underline\n• Episode rows with S01 / E04 badges and play button",
        "4.21.0" to "• Movies and TV Shows: filter sheet (categories, years) with RESET / FILTER\n• Year is read from the title",
        "4.20.0" to "• Movies and TV Shows tabs show a poster grid with category chips\n• Tap a category chip to load its titles",
        "4.19.0" to "• Bottom bar: Home · Search · Movies · TV Shows · Me\n• Me replaces Live TV; My List opens from Me\n• Logo changed to MBoxPro",
        "4.18.0" to "• Search history chips under the search box\n" +
            "• Optional App lock (Settings → Security) using your phone's PIN, pattern or fingerprint\n" +
            "• This \"What's new\" note after every update"
    )

    fun pending(c: Context, version: String): String? {
        val p = extraPrefs(c)
        val seen = p.getString(KEY, null)
        if (seen == version) return null
        p.edit().putString(KEY, version).apply()
        // নতুন ইনস্টলে কিছু দেখানো হবে না
        if (seen == null) return null
        return notes[version]
    }
}

@Composable
internal fun WhatsNewHost() {
    val ctx = LocalContext.current
    var text by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        if (BuildConfigInfo.versionName.isNotBlank()) text = WhatsNew.pending(ctx, BuildConfigInfo.versionName)
    }
    val t = text ?: return
    AlertDialog(
        onDismissRequest = { text = null },
        title = { Text("What's new in v${BuildConfigInfo.versionName}") },
        text = { Text(t) },
        confirmButton = { TextButton(onClick = { text = null }) { Text("OK") } }
    )
}
