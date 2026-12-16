package com.mboxpro.app

import kotlinx.coroutines.withContext

import kotlinx.coroutines.Dispatchers

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.net.Uri
import android.view.KeyEvent as AndroidKeyEvent
import android.view.WindowManager
import android.webkit.CookieManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.TrackGroup
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.SubtitleView
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.net.URL
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

/** প্লেয়ারে চালানোর একটা আইটেম; referer থাকলে (ওয়েবসাইট থেকে পাওয়া স্ট্রিম) সাথে কুকি/Referer যাবে */
data class PlayItem(val title: String, val url: String, val referer: String? = null)

internal const val PLAYER_UA =
    "Mozilla/5.0 (Linux; Android 13; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

private val playerAccent: Color get() = TvAccent

private data class SheetOption(val label: String, val selected: Boolean = false, val action: () -> Unit)

internal fun formatTime(ms: Long): String {
    if (ms <= 0L || ms == C.TIME_UNSET) return "00:00"
    val total = ms / 1000
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s) else String.format(Locale.US, "%02d:%02d", m, s)
}

internal fun isTvDevice(context: Context): Boolean {
    val ui = context.getSystemService(Context.UI_MODE_SERVICE) as? android.app.UiModeManager
    return ui?.currentModeType == android.content.res.Configuration.UI_MODE_TYPE_TELEVISION ||
        context.packageManager.hasSystemFeature("android.software.leanback")
}

internal object ResumeStore {
    private fun prefs(c: Context) = c.getSharedPreferences("mboxpro_resume", Context.MODE_PRIVATE)
    fun get(c: Context, url: String): Long = prefs(c).getLong(url, 0L)
    fun duration(c: Context, url: String): Long = prefs(c).getLong("$url#dur", 0L)
    /** কতটা দেখা হয়েছে (0..1) আর কত মিনিট বাকি; না থাকলে null */
    fun progress(c: Context, url: String): Pair<Float, Long>? {
        val pos = get(c, url)
        val dur = duration(c, url)
        if (pos <= 0 || dur <= 0) return null
        return (pos.toFloat() / dur).coerceIn(0f, 1f) to ((dur - pos) / 60_000).coerceAtLeast(1)
    }
    fun save(c: Context, url: String, position: Long, duration: Long) {
        val p = prefs(c).edit()
        if (duration > 60_000 && position > 10_000 && position < duration - 30_000) {
            p.putLong(url, position).putLong("$url#dur", duration)
        } else {
            p.remove(url).remove("$url#dur")
        }
        p.apply()
    }
}

/** হোম বাটন চাপলে ভাসমান উইন্ডো (PiP) চালু করার সংযোগ */
internal object PipBridge {
    var onLeave: (() -> Unit)? = null
}

internal fun buildMediaItem(url: String, subtitles: List<MediaItem.SubtitleConfiguration>): MediaItem {
    val builder = MediaItem.Builder().setUri(Uri.parse(url))
    val lower = url.substringBefore("?").lowercase()
    when {
        lower.endsWith(".m3u8") || lower.contains("/hls/") || lower.contains("m3u8") -> builder.setMimeType(MimeTypes.APPLICATION_M3U8)
        lower.endsWith(".mpd") -> builder.setMimeType(MimeTypes.APPLICATION_MPD)
    }
    if (subtitles.isNotEmpty()) builder.setSubtitleConfigurations(subtitles)
    return builder.build()
}

@OptIn(UnstableApi::class)
@Composable
fun MxPlayerScreen(items: List<PlayItem>, startIndex: Int = 0, onBack: () -> Unit) {
    val context = LocalContext.current
    val activity = context as? Activity
    val isTv = remember { isTvDevice(context) }
    val scope = rememberCoroutineScope()
    if (items.isEmpty()) {
        LaunchedEffect(Unit) { onBack() }
        return
    }

    var index by remember { mutableIntStateOf(startIndex.coerceIn(0, items.lastIndex)) }
    val current = items[index]

    var isPlaying by remember { mutableStateOf(false) }
    var buffering by remember { mutableStateOf(true) }
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var bufferedPos by remember { mutableLongStateOf(0L) }
    var controlsVisible by remember { mutableStateOf(true) }
    var locked by remember { mutableStateOf(false) }
    var resizeMode by remember { mutableIntStateOf(AspectRatioFrameLayout.RESIZE_MODE_FIT) }
    var speed by remember { mutableFloatStateOf(1f) }
    var errorText by remember { mutableStateOf("") }
    var hint by remember { mutableStateOf<String?>(null) }
    var gestureLevel by remember { mutableStateOf<Pair<String, Float>?>(null) }
    var seekPreview by remember { mutableStateOf<Long?>(null) }
    var sheetTitle by remember { mutableStateOf<String?>(null) }
    var sheetOptions by remember { mutableStateOf(emptyList<SheetOption>()) }
    var autoSubs by remember { mutableStateOf(emptyList<MediaItem.SubtitleConfiguration>()) }
    var extraSubs by remember { mutableStateOf(emptyList<MediaItem.SubtitleConfiguration>()) }
    var portrait by remember { mutableStateOf(false) }
    var interactionTick by remember { mutableLongStateOf(0L) }
    val playerPrefs = remember { context.getSharedPreferences("mboxpro_settings", Context.MODE_PRIVATE) }
    var subScale by remember { mutableFloatStateOf(playerPrefs.getFloat("sub_scale", 1f)) }
    var subBg by remember { mutableStateOf(playerPrefs.getBoolean("sub_bg", true)) }
    var sleepAt by remember { mutableLongStateOf(0L) }
    var sleepAfterEpisode by remember { mutableStateOf(false) }
    var autoNextCancelled by remember { mutableStateOf(false) }
    var introSkipped by remember { mutableStateOf(false) }
    var boost by remember { mutableIntStateOf(100) }
    var loudness by remember { mutableStateOf<android.media.audiofx.LoudnessEnhancer?>(null) }
    var abA by remember { mutableLongStateOf(-1L) }
    var abB by remember { mutableLongStateOf(-1L) }
    var videoZoom by remember { mutableFloatStateOf(1f) }
    var castSheet by remember { mutableStateOf(false) }
    var playerViewRef by remember { mutableStateOf<PlayerView?>(null) }
    val configuration = LocalConfiguration.current
    val inPip = remember(configuration) {
        android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O && activity?.isInPictureInPictureMode == true
    }

    val rootFocus = remember { FocusRequester() }
    val playFocus = remember { FocusRequester() }
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }

    val httpFactory = remember {
        DefaultHttpDataSource.Factory()
            .setUserAgent(PLAYER_UA)
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(20_000)
            .setReadTimeoutMs(30_000)
    }

    var variantTriedFor by remember { mutableStateOf<String?>(null) }
    val refererOverride = remember { mutableMapOf<String, String>() }
    val player = remember {
        val renderers = DefaultRenderersFactory(context)
            .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER)
            .setEnableDecoderFallback(true)
        ExoPlayer.Builder(context, renderers)
            .setMediaSourceFactory(LiveFriendlyMediaSourceFactory(DefaultDataSource.Factory(context, httpFactory)))
            .setSeekBackIncrementMs(10_000)
            .setSeekForwardIncrementMs(10_000)
            .setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MOVIE).build(), true)
            .setHandleAudioBecomingNoisy(true)
            .build()
    }

    fun showHint(text: String) {
        hint = text
        scope.launch {
            delay(1200)
            if (hint == text) hint = null
        }
    }

    fun touch() {
        interactionTick = System.currentTimeMillis()
    }

    fun saveResume() {
        val pos = player.currentPosition
        val dur = player.duration
        ResumeStore.save(context, items[index].url, pos, dur)
        if (dur > 60_000 && pos.toFloat() / dur > 0.9f) WatchedStore.mark(context, items[index].url)
        WatchNext.publish(context, items[index], pos, dur)
    }

    fun applyHeaders(item: PlayItem) {
        val headers = mutableMapOf<String, String>()
        try {
            val u = URL(item.url)
            CookieManager.getInstance().getCookie("${u.protocol}://${u.host}")?.let { headers["Cookie"] = it }
        } catch (_: Exception) {
        }
        val ref = item.referer ?: VideoReferers.get(item.url) ?: refererOverride[item.url]
        ref?.let {
            headers["Referer"] = it
            try { val r = URL(it); headers["Origin"] = "${r.protocol}://${r.host}" } catch (_: Exception) {}
        }
        httpFactory.setDefaultRequestProperties(headers)
    }

    fun loadCurrent(keepPosition: Boolean = false) {
        val item = items[index]
        applyHeaders(item)
        errorText = ""
        if (IptvIdn.isChannel(item.url)) {
            buffering = true
            val want = index
            scope.launch {
                val stream = IptvIdn.resolve(item.url)
                if (want != index) return@launch
                if (stream == null) {
                    buffering = false
                    errorText = "Couldn't find this channel's stream. It may be off-air right now."
                    controlsVisible = true
                } else {
                    player.setMediaItem(buildMediaItem(stream, emptyList()))
                    player.prepare()
                    player.playWhenReady = true
                }
            }
            return
        }
        val start = if (keepPosition) player.currentPosition else (InlineHandoff.take(item.url) ?: ResumeStore.get(context, item.url))
        player.setMediaItem(buildMediaItem(item.url, autoSubs + extraSubs), start)
        player.prepare()
        player.playWhenReady = true
        if (!keepPosition && start > 0) showHint("Resumed from ${formatTime(start)}")
    }

    fun goTo(newIndex: Int) {
        if (newIndex !in items.indices || newIndex == index) return
        saveResume()
        autoSubs = emptyList()
        extraSubs = emptyList()
        index = newIndex
    }

    // নতুন আইটেম লোড + একই ফোল্ডারের সাবটাইটেল খোঁজা
    LaunchedEffect(index) {
        autoNextCancelled = false
        introSkipped = false
        loadCurrent()
        val subs = try { findSameFolderSubtitles(items[index].url) } catch (_: Exception) { emptyList() }
        if (subs.isNotEmpty()) {
            autoSubs = subs
            loadCurrent(keepPosition = true)
        }
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(state: Int) {
                buffering = state == Player.STATE_BUFFERING
                if (state == Player.STATE_ENDED) {
                    ResumeStore.save(context, items[index].url, 0, 0)
                    WatchedStore.mark(context, items[index].url)
                    if (sleepAfterEpisode) {
                        sleepAfterEpisode = false
                        controlsVisible = true
                        showHint("😴 Sleep timer: paused at end of episode")
                    } else if (index < items.lastIndex && !autoNextCancelled) goTo(index + 1) else controlsVisible = true
                }
            }

            override fun onTracksChanged(tracks: androidx.media3.common.Tracks) {
                val item = items[index]
                val isHls = item.url.substringBefore("?").lowercase().let { it.endsWith(".m3u8") || it.contains("m3u8") }
                if (isHls && variantTriedFor != item.url && LiveStreamFix.hasAudio(tracks) && !LiveStreamFix.hasVideo(tracks)) {
                    variantTriedFor = item.url
                    val headers = buildMap { item.referer?.let { put("Referer", it) } }
                    scope.launch {
                        val variant = withContext(Dispatchers.IO) { LiveStreamFix.firstVariant(item.url, headers) }
                        if (variant != null && items[index].url == item.url) {
                            showHint("Loading video track…")
                            player.setMediaItem(buildMediaItem(variant, autoSubs + extraSubs))
                            player.prepare()
                            player.playWhenReady = true
                        }
                    }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                // 403 without a Referer: try once more pretending to come from the file's own site
                val cur = items[index]
                val http = error.cause as? androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException
                val pageRef = VideoReferers.get(cur.url)
                if (http?.responseCode == 403 && pageRef != null && refererOverride[cur.url] != "touched") {
                    // session-protected sites: open the episode page again (new session/cookie), then retry
                    refererOverride[cur.url] = "touched"
                    buffering = true
                    scope.launch {
                        val ok = withContext(Dispatchers.IO) { CineplexSite.touch(pageRef) }
                        if (ok && items[index].url == cur.url) {
                            loadCurrent(keepPosition = true)
                        } else {
                            buffering = false
                            errorText = "Couldn't play video: ${error.errorCodeName}\n${http.message ?: ""}"
                        }
                    }
                    return
                }
                if (http?.responseCode == 403 && cur.referer == null && VideoReferers.get(cur.url) == null && !refererOverride.containsKey(cur.url)) {
                    try {
                        val u = URL(cur.url)
                        refererOverride[cur.url] = "${u.protocol}://${u.host}/"
                        loadCurrent(keepPosition = true)
                        return
                    } catch (_: Exception) {
                    }
                }
                buffering = false
                errorText = "Couldn't play video: ${error.errorCodeName}" +
                    (error.cause?.message?.let { "\n$it" } ?: "")
                controlsVisible = true
            }
        }
        player.addListener(listener)
        onDispose {
            saveResume()
            ContinueWidget.refresh(context)
            try { loudness?.release() } catch (_: Exception) { }
            player.removeListener(listener)
            player.release()
        }
    }

    // পজিশন আপডেট + মাঝে মাঝে resume সেভ
    LaunchedEffect(player) {
        var tick = 0
        while (true) {
            position = player.currentPosition
            duration = player.duration.coerceAtLeast(0L)
            bufferedPos = player.bufferedPosition
            if (abA >= 0 && abB > abA && position >= abB) player.seekTo(abA)
            if (++tick % 20 == 0) saveResume()
            delay(500)
        }
    }

    // স্লিপ টাইমার
    LaunchedEffect(sleepAt) {
        if (sleepAt > 0L) {
            while (System.currentTimeMillis() < sleepAt) delay(1000)
            player.pause()
            sleepAt = 0L
            controlsVisible = true
            showHint("😴 Sleep timer: playback paused")
        }
    }

    fun enterPip() {
        if (isTv || android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.O) return
        try {
            val params = android.app.PictureInPictureParams.Builder()
                .setAspectRatio(android.util.Rational(16, 9))
                .build()
            controlsVisible = false
            activity?.enterPictureInPictureMode(params)
        } catch (_: Exception) {
            Toast.makeText(context, "Picture-in-picture isn't available on this device", Toast.LENGTH_SHORT).show()
        }
    }

    DisposableEffect(Unit) {
        PipBridge.onLeave = { if (player.isPlaying) enterPip() }
        onDispose { PipBridge.onLeave = null }
    }

    // কন্ট্রোল নিজে থেকে লুকানো
    LaunchedEffect(controlsVisible, interactionTick, isPlaying, sheetTitle) {
        if (controlsVisible && isPlaying && sheetTitle == null && errorText.isBlank()) {
            delay(if (isTv) 5000 else 3500)
            controlsVisible = false
        }
    }

    LaunchedEffect(controlsVisible, sheetTitle) {
        try {
            if (sheetTitle != null) return@LaunchedEffect
            if (controlsVisible && isTv) playFocus.requestFocus() else rootFocus.requestFocus()
        } catch (_: Exception) {
        }
    }

    // ফুলস্ক্রিন + ঘোরানো
    DisposableEffect(portrait) {
        val window = activity?.window
        val oldOrientation = activity?.requestedOrientation
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        if (!isTv) {
            activity?.requestedOrientation = if (portrait) ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
            else ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
        onDispose {
            if (window != null) {
                WindowCompat.getInsetsController(window, window.decorView).show(WindowInsetsCompat.Type.systemBars())
                if (!isTv) window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                val attrs = window.attributes
                attrs.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                window.attributes = attrs
            }
            if (!isTv && oldOrientation != null) activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    // অ্যাপ background-এ গেলে pause
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                saveResume()
                player.pause()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val subtitlePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) {
            }
            val mime = subtitleMimeType(uri.lastPathSegment ?: uri.toString())
                ?: when (context.contentResolver.getType(uri)) {
                    "text/vtt" -> MimeTypes.TEXT_VTT
                    "application/x-subrip", "application/srt" -> MimeTypes.APPLICATION_SUBRIP
                    else -> MimeTypes.APPLICATION_SUBRIP
                }
            extraSubs = extraSubs + MediaItem.SubtitleConfiguration.Builder(uri)
                .setMimeType(mime).setLanguage("und").setSelectionFlags(C.SELECTION_FLAG_DEFAULT).build()
            loadCurrent(keepPosition = true)
            showHint("Subtitle added")
        }
    }

    fun seekBy(deltaMs: Long) {
        val target = (player.currentPosition + deltaMs).coerceIn(0L, if (player.duration > 0) player.duration else Long.MAX_VALUE)
        player.seekTo(target)
        position = target
        showHint((if (deltaMs >= 0) "⏩ +" else "⏪ −") + "${abs(deltaMs) / 1000}s  ·  ${formatTime(target)}")
    }

    fun togglePlay() {
        if (player.playbackState == Player.STATE_ENDED) player.seekTo(0)
        if (player.isPlaying) player.pause() else player.play()
        touch()
    }

    fun tracksOf(type: Int): List<Triple<String, Pair<TrackGroup, Int>, Boolean>> {
        val out = mutableListOf<Triple<String, Pair<TrackGroup, Int>, Boolean>>()
        player.currentTracks.groups.forEach { g ->
            if (g.type == type) {
                for (i in 0 until g.length) {
                    if (!g.isTrackSupported(i)) continue
                    val f = g.getTrackFormat(i)
                    val lang = f.language?.takeIf { it != "und" }?.let { Locale(it).displayLanguage }
                    val extra = if (type == C.TRACK_TYPE_AUDIO && f.channelCount > 0) " · ${f.channelCount}ch" else ""
                    val label = listOfNotNull(f.label, lang).distinct().joinToString(" · ").ifBlank { "Track ${out.size + 1}" } + extra
                    out += Triple(label, g.mediaTrackGroup to i, g.isTrackSelected(i))
                }
            }
        }
        return out
    }

    fun openSheet(title: String, options: List<SheetOption>) {
        sheetOptions = options
        sheetTitle = title
    }

    fun audioSheet() {
        val tracks = tracksOf(C.TRACK_TYPE_AUDIO)
        openSheet("Audio tracks", if (tracks.isEmpty()) listOf(SheetOption("No audio tracks found") {}) else tracks.map { (label, target, sel) ->
            SheetOption(label, sel) {
                player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                    .clearOverridesOfType(C.TRACK_TYPE_AUDIO)
                    .addOverride(TrackSelectionOverride(target.first, listOf(target.second))).build()
            }
        })
    }

    fun subtitleSheet() {
        val tracks = tracksOf(C.TRACK_TYPE_TEXT)
        val textDisabled = player.trackSelectionParameters.disabledTrackTypes.contains(C.TRACK_TYPE_TEXT)
        openSheet("Subtitles", buildList {
            add(SheetOption("Off", textDisabled) {
                player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true).clearOverridesOfType(C.TRACK_TYPE_TEXT).build()
            })
            tracks.forEach { (label, target, sel) ->
                add(SheetOption(label, sel && !textDisabled) {
                    player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false).clearOverridesOfType(C.TRACK_TYPE_TEXT)
                        .addOverride(TrackSelectionOverride(target.first, listOf(target.second))).build()
                })
            }
            add(SheetOption("＋ Subtitle file from device (.srt/.vtt)") {
                subtitlePicker.launch(arrayOf("application/x-subrip", "text/vtt", "text/*", "*/*"))
            })
            val sizes = listOf(0.8f to "Small", 1f to "Medium", 1.3f to "Large", 1.6f to "Extra large")
            val nextSize = sizes[(sizes.indexOfFirst { abs(it.first - subScale) < 0.01f } + 1).mod(sizes.size)]
            add(SheetOption("Text size: ${sizes.firstOrNull { abs(it.first - subScale) < 0.01f }?.second ?: "Medium"}  →  ${nextSize.second}") {
                subScale = nextSize.first
                playerPrefs.edit().putFloat("sub_scale", subScale).apply()
            })
            add(SheetOption("Background box: ${if (subBg) "On" else "Off"}") {
                subBg = !subBg
                playerPrefs.edit().putBoolean("sub_bg", subBg).apply()
            })
        })
    }

    fun speedSheet() {
        openSheet("Playback speed", listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f).map { s ->
            SheetOption("${s}x", abs(s - speed) < 0.01f) {
                speed = s
                player.playbackParameters = PlaybackParameters(s)
            }
        })
    }

    fun cycleAspect() {
        val modes = listOf(
            AspectRatioFrameLayout.RESIZE_MODE_FIT to "Fit",
            AspectRatioFrameLayout.RESIZE_MODE_ZOOM to "Crop / Zoom",
            AspectRatioFrameLayout.RESIZE_MODE_FILL to "Stretch",
            AspectRatioFrameLayout.RESIZE_MODE_FIXED_WIDTH to "Fit width"
        )
        val next = modes[(modes.indexOfFirst { it.first == resizeMode } + 1) % modes.size]
        resizeMode = next.first
        showHint("Screen: ${next.second}")
    }

    fun takeScreenshot() {
        val sv = playerViewRef?.videoSurfaceView as? android.view.SurfaceView
        if (sv == null || android.os.Build.VERSION.SDK_INT < 24 || sv.width <= 0) { showHint("Couldn't take screenshot"); return }
        val bmp = android.graphics.Bitmap.createBitmap(sv.width, sv.height, android.graphics.Bitmap.Config.ARGB_8888)
        try {
            android.view.PixelCopy.request(sv, bmp, { result ->
                if (result != android.view.PixelCopy.SUCCESS) { showHint("Couldn't take screenshot"); return@request }
                try {
                    val name = "MBox_${System.currentTimeMillis()}.jpg"
                    if (android.os.Build.VERSION.SDK_INT >= 29) {
                        val values = android.content.ContentValues().apply {
                            put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, name)
                            put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                            put(android.provider.MediaStore.Images.Media.RELATIVE_PATH, "Pictures/MBox Pro")
                        }
                        val uri = context.contentResolver.insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                        uri?.let { u -> context.contentResolver.openOutputStream(u)?.use { bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 92, it) } }
                    } else {
                        @Suppress("DEPRECATION")
                        val dir = java.io.File(android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_PICTURES), "MBox Pro").apply { mkdirs() }
                        java.io.File(dir, name).outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 92, it) }
                    }
                    showHint("📸 Saved to Pictures/MBox Pro")
                } catch (_: Exception) {
                    showHint("Couldn't save screenshot")
                }
            }, android.os.Handler(android.os.Looper.getMainLooper()))
        } catch (_: Exception) {
            showHint("Couldn't take screenshot")
        }
    }

    fun moreSheet() {
        openSheet("More", buildList {
            add(SheetOption("Open in another player (MX / VLC)") {
                try {
                    val intent = Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse(items[index].url), "video/*")
                        .putExtra("title", items[index].title)
                    context.startActivity(Intent.createChooser(intent, "Choose a player"))
                    player.pause()
                } catch (e: Exception) {
                    Toast.makeText(context, "No player found", Toast.LENGTH_SHORT).show()
                }
            })
            add(SheetOption("Play from start") { player.seekTo(0); player.play() })
            if (!isTv) add(SheetOption("📺 Send to TV (same Wi-Fi)") { player.pause(); castSheet = true })
            add(SheetOption("🔊 Volume boost: $boost% → ${if (boost >= 200) 100 else boost + 50}%") {
                boost = if (boost >= 200) 100 else boost + 50
                try {
                    if (loudness == null && player.audioSessionId != C.AUDIO_SESSION_ID_UNSET) loudness = android.media.audiofx.LoudnessEnhancer(player.audioSessionId)
                    loudness?.setTargetGain(((boost - 100) * 20))
                    loudness?.enabled = boost > 100
                    showHint("Volume $boost%")
                } catch (_: Exception) {
                    showHint("Volume boost isn't supported on this device")
                }
            })
            add(SheetOption("📸 Take screenshot") { takeScreenshot() })
            add(SheetOption(if (abA < 0) "🔁 A-B repeat: set A" else if (abB < 0) "🔁 A-B repeat: set B" else "🔁 A-B repeat off") {
                when {
                    abA < 0 -> { abA = player.currentPosition; showHint("A = ${formatTime(abA)}") }
                    abB < 0 -> { abB = player.currentPosition.coerceAtLeast(abA + 1000); player.seekTo(abA); showHint("A-B repeat on") }
                    else -> { abA = -1; abB = -1; showHint("A-B repeat off") }
                }
            })
            if (videoZoom != 1f) add(SheetOption("Reset zoom") { videoZoom = 1f })
            val sleepLabel = when {
                sleepAfterEpisode -> "End of episode"
                sleepAt > 0L -> "${((sleepAt - System.currentTimeMillis()) / 60_000).coerceAtLeast(1)} min left"
                else -> "Off"
            }
            add(SheetOption("😴 Sleep timer ($sleepLabel) — 15 min") { sleepAfterEpisode = false; sleepAt = System.currentTimeMillis() + 15 * 60_000L; showHint("Pauses in 15 min") })
            add(SheetOption("😴 Sleep timer — 30 min") { sleepAfterEpisode = false; sleepAt = System.currentTimeMillis() + 30 * 60_000L; showHint("Pauses in 30 min") })
            add(SheetOption("😴 Sleep timer — 60 min") { sleepAfterEpisode = false; sleepAt = System.currentTimeMillis() + 60 * 60_000L; showHint("Pauses in 60 min") })
            add(SheetOption("😴 Sleep timer — end of this episode", sleepAfterEpisode) { sleepAt = 0L; sleepAfterEpisode = true; showHint("Pauses at end of episode") })
            if (sleepAt > 0L || sleepAfterEpisode) add(SheetOption("Sleep timer off") { sleepAt = 0L; sleepAfterEpisode = false; showHint("Sleep timer off") })
            if (!isTv && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                add(SheetOption("Picture-in-picture (PiP)") { enterPip() })
            }
            if (items.size > 1) {
                items.forEachIndexed { i, it ->
                    add(SheetOption("${i + 1}. ${it.title}", i == index) { goTo(i) })
                }
            }
        })
    }

    BackHandler {
        when {
            sheetTitle != null -> sheetTitle = null
            locked -> showHint("Tap 🔒 to unlock")
            isTv && controlsVisible && isPlaying -> controlsVisible = false
            else -> onBack()
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(rootFocus)
            .focusable()
            .onPreviewKeyEvent { ev ->
                if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                touch()
                val code = ev.nativeKeyEvent.keyCode
                // মিডিয়া কী সবসময়
                when (code) {
                    AndroidKeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, AndroidKeyEvent.KEYCODE_HEADSETHOOK -> { togglePlay(); return@onPreviewKeyEvent true }
                    AndroidKeyEvent.KEYCODE_MEDIA_PLAY -> { player.play(); return@onPreviewKeyEvent true }
                    AndroidKeyEvent.KEYCODE_MEDIA_PAUSE -> { player.pause(); controlsVisible = true; return@onPreviewKeyEvent true }
                    AndroidKeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> { seekBy(30_000); return@onPreviewKeyEvent true }
                    AndroidKeyEvent.KEYCODE_MEDIA_REWIND -> { seekBy(-30_000); return@onPreviewKeyEvent true }
                    AndroidKeyEvent.KEYCODE_MEDIA_NEXT -> { goTo(index + 1); return@onPreviewKeyEvent true }
                    AndroidKeyEvent.KEYCODE_MEDIA_PREVIOUS -> { goTo(index - 1); return@onPreviewKeyEvent true }
                }
                if (sheetTitle != null || controlsVisible) return@onPreviewKeyEvent false
                // কন্ট্রোল লুকানো অবস্থায় রিমোট
                when (ev.key) {
                    Key.DirectionLeft -> { seekBy(-10_000); true }
                    Key.DirectionRight -> { seekBy(10_000); true }
                    Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                        if (isTv) { togglePlay(); controlsVisible = true } else controlsVisible = true
                        true
                    }
                    Key.DirectionUp, Key.DirectionDown, Key.Menu -> { controlsVisible = true; true }
                    else -> false
                }
            }
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    playerViewRef = this
                    this.player = player
                    useController = false
                    keepScreenOn = true
                    setShutterBackgroundColor(android.graphics.Color.BLACK)
                    isFocusable = false
                    isFocusableInTouchMode = false
                }
            },
            update = {
                it.resizeMode = resizeMode
                it.scaleX = videoZoom
                it.scaleY = videoZoom
                it.subtitleView?.let { sv ->
                    sv.setFractionalTextSize(SubtitleView.DEFAULT_TEXT_SIZE_FRACTION * subScale)
                    sv.setStyle(
                        CaptionStyleCompat(
                            android.graphics.Color.WHITE,
                            if (subBg) 0x99000000.toInt() else android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT,
                            CaptionStyleCompat.EDGE_TYPE_OUTLINE,
                            android.graphics.Color.BLACK,
                            null
                        )
                    )
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // টাচ জেসচার (ফোন)
        if (!isTv) {
            Box(
                Modifier
                    .fillMaxSize()
                    .pointerInput(locked) {
                        if (locked) return@pointerInput
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            do {
                                val ev = awaitPointerEvent()
                                if (ev.changes.count { it.pressed } >= 2) {
                                    val z = ev.calculateZoom()
                                    if (z != 1f) {
                                        videoZoom = (videoZoom * z).coerceIn(1f, 3f)
                                        showHint("Zoom ${(videoZoom * 100).toInt()}%")
                                    }
                                    ev.changes.forEach { it.consume() }
                                }
                            } while (ev.changes.any { it.pressed })
                        }
                    }
                    .pointerInput(locked) {
                        detectTapGestures(
                            onTap = { controlsVisible = !controlsVisible; touch() },
                            onDoubleTap = { offset ->
                                if (locked) return@detectTapGestures
                                when {
                                    offset.x < size.width * 0.35f -> seekBy(-10_000)
                                    offset.x > size.width * 0.65f -> seekBy(10_000)
                                    else -> togglePlay()
                                }
                            }
                        )
                    }
                    .pointerInput(locked) {
                        if (locked) return@pointerInput
                        var mode = ""
                        var startPos = 0L
                        var totalX = 0f
                        var accY = 0f
                        detectDragGestures(
                            onDragStart = { mode = ""; totalX = 0f; accY = 0f; startPos = player.currentPosition },
                            onDragEnd = {
                                seekPreview?.let { player.seekTo(it) }
                                seekPreview = null
                                scope.launch { delay(700); gestureLevel = null }
                            },
                            onDragCancel = { seekPreview = null; gestureLevel = null },
                            onDrag = { change, drag ->
                                change.consume()
                                if (mode.isEmpty()) mode = if (abs(drag.x) > abs(drag.y)) "SEEK" else if (change.position.x < size.width / 2f) "BRIGHT" else "VOL"
                                when (mode) {
                                    "SEEK" -> {
                                        totalX += drag.x
                                        val dur = player.duration.takeIf { it > 0 } ?: return@detectDragGestures
                                        val delta = (totalX / size.width * 120_000f).roundToLong() // পুরো চওড়া = ২ মিনিট
                                        seekPreview = (startPos + delta).coerceIn(0L, dur)
                                    }
                                    else -> {
                                        accY += drag.y
                                        if (abs(accY) >= 18f) {
                                            val up = accY < 0
                                            accY = 0f
                                            if (mode == "BRIGHT") {
                                                val window = activity?.window ?: return@detectDragGestures
                                                val attrs = window.attributes
                                                val cur = if (attrs.screenBrightness < 0f) 0.5f else attrs.screenBrightness
                                                val nv = (cur + if (up) 0.05f else -0.05f).coerceIn(0.02f, 1f)
                                                attrs.screenBrightness = nv
                                                window.attributes = attrs
                                                gestureLevel = "BRIGHT" to nv
                                            } else {
                                                val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                                                val nv = (audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) + if (up) 1 else -1).coerceIn(0, max)
                                                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, nv, 0)
                                                gestureLevel = "VOL" to nv.toFloat() / max
                                            }
                                        }
                                    }
                                }
                            }
                        )
                    }
            )
        }

        if (buffering && errorText.isBlank()) {
            CircularProgressIndicator(color = playerAccent, modifier = Modifier.align(Alignment.Center).size(54.dp))
        }

        // কন্ট্রোল
        AnimatedVisibility(visible = controlsVisible && !locked && !inPip, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxWidth().height(130.dp).align(Alignment.TopCenter).background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.8f), Color.Transparent))))
                Box(Modifier.fillMaxWidth().height(170.dp).align(Alignment.BottomCenter).background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f)))))

                // উপরের সারি
                Row(
                    Modifier.fillMaxWidth().align(Alignment.TopCenter).padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PlayerIconButton(Icons.Filled.ArrowBack, "Back") { onBack() }
                    Column(Modifier.weight(1f).padding(horizontal = 6.dp)) {
                        Text(current.title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (items.size > 1) Text("${index + 1} / ${items.size}", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                    }
                    PlayerIconButton(Icons.Filled.Audiotrack, "Audio") { audioSheet() }
                    PlayerIconButton(Icons.Filled.ClosedCaption, "Subtitle") { subtitleSheet() }
                    PlayerIconButton(Icons.Filled.Speed, "Speed") { speedSheet() }
                    PlayerIconButton(Icons.Filled.AspectRatio, "Aspect") { cycleAspect() }
                    if (!isTv && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) PlayerIconButton(Icons.Filled.PictureInPictureAlt, "PiP") { enterPip() }
                    if (!isTv) PlayerIconButton(Icons.Filled.ScreenRotation, "Rotate") { portrait = !portrait }
                    PlayerIconButton(Icons.Filled.MoreVert, "More") { moreSheet() }
                }

                // Lock on the left edge (phone), like MovieBox's "Tap to Lock"
                if (!isTv) {
                    Column(Modifier.align(Alignment.CenterStart).padding(start = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        PlayerIconButton(Icons.Filled.Lock, "Lock") { locked = true; controlsVisible = false; showHint("Screen locked") }
                        Text("Lock", color = Color.White.copy(alpha = 0.8f), fontSize = 10.sp)
                    }
                }

                // মাঝের বাটন
                Row(Modifier.align(Alignment.Center), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                    if (items.size > 1) PlayerIconButton(Icons.Filled.SkipPrevious, "Previous", size = 52, enabled = index > 0) { goTo(index - 1) }
                    PlayerIconButton(Icons.Filled.Replay10, "Back 10s", size = 56) { seekBy(-10_000) }
                    PlayerIconButton(
                        if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        "Play/Pause",
                        size = 76,
                        filled = true,
                        modifier = Modifier.focusRequester(playFocus)
                    ) { togglePlay() }
                    PlayerIconButton(Icons.Filled.Forward10, "Forward 10s", size = 56) { seekBy(10_000) }
                    if (items.size > 1) PlayerIconButton(Icons.Filled.SkipNext, "Next", size = 52, enabled = index < items.lastIndex) { goTo(index + 1) }
                }

                // নিচের সারি
                Column(Modifier.fillMaxWidth().align(Alignment.BottomCenter).padding(horizontal = 18.dp, vertical = 14.dp)) {
                    if (duration > 0) {
                        val sliderInteraction = remember { MutableInteractionSource() }
                        val sliderFocused by sliderInteraction.collectIsFocusedAsState()
                        Slider(
                            value = (seekPreview ?: position).toFloat().coerceIn(0f, duration.toFloat()),
                            onValueChange = { seekPreview = it.toLong(); touch() },
                            onValueChangeFinished = { seekPreview?.let { player.seekTo(it) }; seekPreview = null },
                            valueRange = 0f..duration.toFloat(),
                            interactionSource = sliderInteraction,
                            colors = SliderDefaults.colors(
                                thumbColor = if (sliderFocused) Color.White else playerAccent,
                                activeTrackColor = playerAccent,
                                inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                            ),
                            modifier = Modifier.fillMaxWidth().onPreviewKeyEvent { ev ->
                                if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                                when (ev.key) {
                                    Key.DirectionLeft -> { seekBy(-10_000); true }
                                    Key.DirectionRight -> { seekBy(10_000); true }
                                    else -> false
                                }
                            }
                        )
                    } else {
                        Text("● LIVE", color = playerAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(formatTime(seekPreview ?: position), color = Color.White, fontSize = 13.sp)
                        Text(if (speed != 1f) "${speed}x" else "", color = playerAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text(if (duration > 0) formatTime(duration) else "", color = Color.White, fontSize = 13.sp)
                    }
                }
            }
        }

        // লক অবস্থায় আনলক বাটন
        if (locked) {
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .padding(24.dp)
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.6f))
                    .clickable { locked = false; controlsVisible = true; showHint("Unlocked") },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.LockOpen, "Unlock", tint = Color.White)
            }
        }

        // সিক প্রিভিউ / হিন্ট
        val center = seekPreview?.let { "${formatTime(it)} / ${formatTime(duration)}" } ?: hint
        if (center != null) {
            Text(
                center,
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 90.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Black.copy(alpha = 0.65f))
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            )
        }

        gestureLevel?.let { (type, value) ->
            Column(
                Modifier
                    .align(if (type == "VOL") Alignment.CenterEnd else Alignment.CenterStart)
                    .padding(horizontal = 36.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black.copy(alpha = 0.65f))
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(if (type == "VOL") "🔊" else "☀️", fontSize = 20.sp)
                Spacer(Modifier.height(8.dp))
                Box(Modifier.width(5.dp).height(90.dp).clip(RoundedCornerShape(4.dp)).background(Color.White.copy(alpha = 0.25f))) {
                    Box(Modifier.fillMaxWidth().fillMaxHeight(value.coerceIn(0f, 1f)).align(Alignment.BottomCenter).background(playerAccent))
                }
                Spacer(Modifier.height(8.dp))
                Text("${(value * 100).toInt()}%", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        if (errorText.isNotBlank()) {
            Column(
                Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xE61A1622))
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(errorText, color = Color(0xFFFF8A9A), fontSize = 14.sp, maxLines = 5, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PlayerTextButton("Retry") { loadCurrent(keepPosition = true) }
                    PlayerTextButton("Other player") {
                        try {
                            context.startActivity(
                                Intent.createChooser(Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse(items[index].url), "video/*"), "Choose a player")
                            )
                        } catch (_: Exception) {
                        }
                    }
                    if (index < items.lastIndex) PlayerTextButton("Next") { goTo(index + 1) }
                }
            }
        }

        // Skip Intro (সিরিজের প্রথম ৩ মিনিট)
        if (!inPip && items.size > 1 && !introSkipped && position in 5_000L..180_000L && duration > 600_000L && errorText.isBlank()) {
            Box(Modifier.align(Alignment.BottomEnd).padding(end = 22.dp, bottom = 110.dp)) {
                PlayerTextButton("⏭ Skip Intro") {
                    introSkipped = true
                    seekBy(85_000)
                }
            }
        }

        // পরের এপিসোডের কাউন্টডাউন (শেষ ২০ সেকেন্ড)
        val remaining = duration - position
        if (!inPip && index < items.lastIndex && !autoNextCancelled && duration > 60_000L && remaining in 1L..20_000L) {
            Column(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 22.dp, bottom = 110.dp)
                    .width(280.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xE61A1622))
                    .padding(14.dp)
            ) {
                Text("Next episode in ${remaining / 1000}s", color = playerAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(items[index + 1].title, color = Color.White, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PlayerTextButton("▶ Play now") { goTo(index + 1) }
                    PlayerTextButton("Cancel") { autoNextCancelled = true }
                }
            }
        }

        if (castSheet) {
            CastToTvSheet(items[index].copy(url = items[index].url)) { castSheet = false }
        }

        // সাইড শিট (অডিও / সাবটাইটেল / স্পিড / আরও)
        sheetTitle?.let { title ->
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f)).clickable { sheetTitle = null })
            PlayerSheet(
                title = title,
                options = sheetOptions,
                modifier = Modifier.align(Alignment.CenterEnd),
                onPick = { opt -> opt.action(); sheetTitle = null; touch() }
            )
        }
    }
}

@Composable
private fun PlayerIconButton(
    icon: ImageVector,
    description: String,
    size: Int = 44,
    filled: Boolean = false,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    Box(
        modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(
                when {
                    focused -> playerAccent
                    filled -> Color.White.copy(alpha = 0.22f)
                    else -> Color.Black.copy(alpha = 0.25f)
                }
            )
            .border(if (focused) 2.dp else 0.dp, if (focused) Color.White else Color.Transparent, CircleShape)
            .clickable(enabled = enabled, interactionSource = interaction, indication = null) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, description, tint = if (enabled) Color.White else Color.White.copy(alpha = 0.35f), modifier = Modifier.size((size * 0.55f).dp))
    }
}

@Composable
private fun PlayerTextButton(label: String, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    Text(
        label,
        color = Color.White,
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (focused) playerAccent else Color.White.copy(alpha = 0.15f))
            .clickable(interactionSource = interaction, indication = null) { onClick() }
            .padding(horizontal = 16.dp, vertical = 10.dp)
    )
}

@Composable
private fun PlayerSheet(title: String, options: List<SheetOption>, modifier: Modifier, onPick: (SheetOption) -> Unit) {
    val first = remember { FocusRequester() }
    LaunchedEffect(title) {
        delay(80)
        try { first.requestFocus() } catch (_: Exception) { }
    }
    Column(
        modifier
            .fillMaxHeight()
            .width(320.dp)
            .background(Color(0xF2141019))
            .padding(vertical = 18.dp)
    ) {
        Text(title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
        LazyColumn {
            itemsIndexed(options) { i, opt ->
                val interaction = remember { MutableInteractionSource() }
                val focused by interaction.collectIsFocusedAsState()
                Row(
                    Modifier
                        .fillMaxWidth()
                        .then(if (i == 0) Modifier.focusRequester(first) else Modifier)
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (focused) playerAccent.copy(alpha = 0.9f) else Color.Transparent)
                        .clickable(interactionSource = interaction, indication = null) { onPick(opt) }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (opt.selected) "●" else "○", color = if (opt.selected) (if (focused) Color.White else playerAccent) else Color.White.copy(alpha = 0.5f), fontSize = 14.sp)
                    Spacer(Modifier.width(12.dp))
                    Text(opt.label, color = Color.White, fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
