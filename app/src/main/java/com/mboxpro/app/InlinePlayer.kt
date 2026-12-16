package com.mboxpro.app

import android.webkit.CookieManager
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.delay
import java.net.URL

/** Position handed from the small player on the movie page to the full-screen player. */
/** Floating mini player (phone): keeps the video going after you leave the movie page. */
internal data class MiniState(val queue: List<PlayItem>, val index: Int, val poster: String?)
internal object MiniPlayer {
    var state by mutableStateOf<MiniState?>(null)
    fun show(queue: List<PlayItem>, index: Int, poster: String?) { state = MiniState(queue, index, poster) }
    fun close() { state = null }
}

internal object InlineHandoff {
    private val pos = HashMap<String, Long>()
    fun set(url: String, p: Long) { synchronized(pos) { pos[url] = p } }
    fun take(url: String): Long? = synchronized(pos) { pos.remove(url) }
}

/* ============================================================================
   Small player at the top of the movie page (phone), like MovieBox:
   tap Play → video starts right on the page; ⛶ opens the full player at the same spot.
   ============================================================================ */
@OptIn(UnstableApi::class)
@Composable
internal fun InlineVideoPlayer(
    item: PlayItem,
    modifier: Modifier = Modifier,
    onFullscreen: (positionMs: Long) -> Unit,
    onClose: () -> Unit,
    compact: Boolean = false
) {
    val context = LocalContext.current
    val http = remember {
        DefaultHttpDataSource.Factory().setUserAgent(PLAYER_UA).setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(20_000).setReadTimeoutMs(30_000)
    }
    val player = remember {
        ExoPlayer.Builder(context, DefaultRenderersFactory(context).setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER).setEnableDecoderFallback(true))
            .setMediaSourceFactory(LiveFriendlyMediaSourceFactory(DefaultDataSource.Factory(context, http)))
            .setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MOVIE).build(), true)
            .setHandleAudioBecomingNoisy(true)
            .build()
    }
    var playing by remember { mutableStateOf(false) }
    var buffering by remember { mutableStateOf(true) }
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var controls by remember { mutableStateOf(true) }
    var tick by remember { mutableLongStateOf(0L) }
    var error by remember { mutableStateOf("") }
    var resumedFrom by remember { mutableLongStateOf(0L) }

    fun save() = ResumeStore.save(context, item.url, player.currentPosition, player.duration)

    LaunchedEffect(item.url) {
        val headers = mutableMapOf<String, String>()
        try {
            val u = URL(item.url)
            CookieManager.getInstance().getCookie("${u.protocol}://${u.host}")?.let { headers["Cookie"] = it }
        } catch (_: Exception) {}
        (item.referer ?: VideoReferers.get(item.url))?.let { r ->
            headers["Referer"] = r
            try { val x = URL(r); headers["Origin"] = "${x.protocol}://${x.host}" } catch (_: Exception) {}
        }
        http.setDefaultRequestProperties(headers)
        error = ""
        val start = InlineHandoff.take(item.url) ?: ResumeStore.get(context, item.url)
        resumedFrom = start
        player.setMediaItem(buildMediaItem(item.url, emptyList()), start)
        player.prepare()
        player.playWhenReady = true
        if (start > 0) { delay(3500); resumedFrom = 0 }
    }

    DisposableEffect(Unit) {
        val l = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) { playing = isPlaying }
            override fun onPlaybackStateChanged(state: Int) {
                buffering = state == Player.STATE_BUFFERING
                if (state == Player.STATE_READY) duration = player.duration.coerceAtLeast(0)
            }
            override fun onPlayerError(e: PlaybackException) {
                error = "Can't play here — try full screen"
                controls = true
            }
        }
        player.addListener(l)
        onDispose {
            save()
            // hand the spot over to whoever plays this next (mini player / full screen)
            if (player.currentPosition > 0) InlineHandoff.set(item.url, player.currentPosition)
            player.removeListener(l); player.release()
        }
    }

    // pause when the app goes to the background
    val owner = androidx.compose.ui.platform.LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val obs = LifecycleEventObserver { _, ev -> if (ev == Lifecycle.Event.ON_STOP) { save(); player.pause() } }
        owner.lifecycle.addObserver(obs)
        onDispose { owner.lifecycle.removeObserver(obs) }
    }

    LaunchedEffect(Unit) {
        while (true) {
            position = player.currentPosition
            if (player.duration > 0) duration = player.duration
            delay(500)
        }
    }
    LaunchedEffect(controls, tick, playing) {
        if (controls && playing) { delay(3500); controls = false }
    }

    Box(modifier.fillMaxWidth().aspectRatio(16f / 9f).background(Color.Black)) {
        AndroidView(
            factory = { ctx -> PlayerView(ctx).apply { useController = false; this.player = player } },
            modifier = Modifier.fillMaxSize()
        )
        Box(Modifier.fillMaxSize().clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { controls = !controls; tick = System.currentTimeMillis() })

        if (buffering && error.isBlank()) {
            Row(Modifier.align(Alignment.Center), verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(color = TvAccent, strokeWidth = 3.dp, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(8.dp))
                Text("Loading…", color = Color.White, fontSize = 13.sp)
            }
        }
        if (error.isNotBlank()) {
            Text(error, color = Color.White, fontSize = 13.sp, modifier = Modifier.align(Alignment.Center).background(Color(0x99000000)).padding(10.dp))
        }
        if (resumedFrom > 0 && !compact) {
            Text("Last played time ${formatTime(resumedFrom)}", color = Color.White, fontSize = 12.sp,
                modifier = Modifier.align(Alignment.BottomStart).padding(start = 10.dp, bottom = 44.dp).clip(CircleShape).background(Color(0xAA000000)).padding(horizontal = 10.dp, vertical = 5.dp))
        }

        AnimatedVisibility(controls, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize().background(Color(0x55000000))) {
                if (compact) {
                    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                        MiniBtn(Icons.Filled.Fullscreen, 30) {
                            val p = player.currentPosition
                            save(); player.pause(); InlineHandoff.set(item.url, p); onFullscreen(p)
                        }
                        MiniBtn(if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, 36) {
                            if (player.isPlaying) player.pause() else player.play(); tick = System.currentTimeMillis()
                        }
                        MiniBtn(Icons.Filled.Close, 30) { save(); onClose() }
                    }
                    return@AnimatedVisibility
                }
                Row(Modifier.align(Alignment.TopStart).fillMaxWidth().padding(start = 60.dp, top = 6.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(item.title, color = Color.White, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = 6.dp))
                    MiniBtn(Icons.Filled.Close, 34) { save(); onClose() }
                }
                Row(Modifier.align(Alignment.Center), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(26.dp)) {
                    MiniBtn(Icons.Filled.Replay10, 40) { player.seekTo((player.currentPosition - 10_000).coerceAtLeast(0)); tick = System.currentTimeMillis() }
                    MiniBtn(if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, 52) {
                        if (player.isPlaying) player.pause() else { if (player.playbackState == Player.STATE_ENDED) player.seekTo(0); player.play() }
                        tick = System.currentTimeMillis()
                    }
                    MiniBtn(Icons.Filled.Forward10, 40) { player.seekTo(player.currentPosition + 10_000); tick = System.currentTimeMillis() }
                }
                Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(formatTime(position), color = Color.White, fontSize = 11.sp)
                    if (duration > 0) {
                        Slider(
                            value = position.toFloat().coerceIn(0f, duration.toFloat()),
                            onValueChange = { player.seekTo(it.toLong()); position = it.toLong(); tick = System.currentTimeMillis() },
                            valueRange = 0f..duration.toFloat(),
                            colors = SliderDefaults.colors(thumbColor = TvAccent, activeTrackColor = TvAccent, inactiveTrackColor = Color.White.copy(alpha = 0.3f)),
                            modifier = Modifier.weight(1f).padding(horizontal = 6.dp)
                        )
                        Text(formatTime(duration), color = Color.White, fontSize = 11.sp)
                    } else Spacer(Modifier.weight(1f))
                    MiniBtn(Icons.Filled.Fullscreen, 36) {
                        val p = player.currentPosition
                        save(); player.pause()
                        InlineHandoff.set(item.url, p)
                        onFullscreen(p)
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniBtn(icon: ImageVector, size: Int, onClick: () -> Unit) {
    Box(Modifier.size(size.dp).clip(CircleShape).background(Color(0x66000000)).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size((size * 0.6f).dp))
    }
}


/** Small draggable window in the corner; tap ⛶ to go full screen, ✕ to stop. */
@Composable
internal fun FloatingMiniPlayer(bottomInset: androidx.compose.ui.unit.Dp, onExpand: (MiniState) -> Unit) {
    val st = MiniPlayer.state ?: return
    val item = st.queue.getOrNull(st.index) ?: return
    var offX by remember { mutableStateOf(0f) }
    var offY by remember { mutableStateOf(0f) }
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = bottomInset)
                .offset { androidx.compose.ui.unit.IntOffset(offX.toInt(), offY.toInt()) }
                .width(220.dp)
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                .background(Color.Black)
                .pointerInput(Unit) {
                    detectDragGestures { ch, d -> ch.consume(); offX += d.x; offY += d.y }
                }
        ) {
            androidx.compose.runtime.key(item.url) {
                InlineVideoPlayer(item, compact = true, onFullscreen = { _ -> MiniPlayer.close(); onExpand(st) }, onClose = { MiniPlayer.close() })
            }
        }
    }
}
