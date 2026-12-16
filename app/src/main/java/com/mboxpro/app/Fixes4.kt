package com.mboxpro.app

import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.graphicsLayer
import android.app.Activity
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay

internal tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/* ============================================================================
   Exit confirmation — shown when Back is pressed on the home screen
   ============================================================================ */
@Composable
internal fun ExitConfirmHandler(enabled: Boolean) {
    val context = LocalContext.current
    var show by remember { mutableStateOf(false) }
    BackHandler(enabled = enabled && !show) { show = true }
    if (show) {
        val stayFocus = remember { FocusRequester() }
        Dialog(onDismissRequest = { show = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Column(
                Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth(0.88f)
                    .clip(RoundedCornerShape(22.dp))
                    .background(TvPanel)
                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(22.dp))
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row {
                    Text("MBox", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                    Text(" Pro", color = TvAccent, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                }
                Spacer(Modifier.height(10.dp))
                Text("Exit the app?", color = TvText, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text("Are you sure you want to close MBox Pro?", color = TvMuted, fontSize = 13.sp)
                Spacer(Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "Cancel", color = TvText, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.focusRequester(stayFocus).tvClickable(RoundedCornerShape(12.dp)) { show = false }
                            .background(TvCard).padding(horizontal = 26.dp, vertical = 12.dp)
                    )
                    Text(
                        "Exit", color = Color.White, fontWeight = FontWeight.Bold,
                        modifier = Modifier.tvClickable(RoundedCornerShape(12.dp)) {
                            show = false
                            context.findActivity()?.finish()
                        }.background(Brush.linearGradient(listOf(TvAccent, TvAccent2))).padding(horizontal = 30.dp, vertical = 12.dp)
                    )
                }
            }
        }
        LaunchedEffect(Unit) {
            delay(120)
            try { stayFocus.requestFocus() } catch (_: Exception) {}
        }
    }
}

/* ============================================================================
   TV: server button at the top-center of Home + picker dialog
   ============================================================================ */
@Composable
internal fun TvServerSwitcher(onServer: (MediaServer) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 4.dp), contentAlignment = Alignment.Center) {
        Row(
            Modifier
                .tvClickable(RoundedCornerShape(24.dp)) { open = true }
                .background(TvPanel)
                .border(1.dp, TvAccent.copy(alpha = 0.5f), RoundedCornerShape(24.dp))
                .padding(start = 6.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ServerLogo(currentServer, 28.dp)
            Spacer(Modifier.width(10.dp))
            Text("Server", color = TvMuted, fontSize = 12.sp)
            Spacer(Modifier.width(6.dp))
            Text(currentServer.name, color = TvText, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Spacer(Modifier.width(6.dp))
            Icon(Icons.Filled.KeyboardArrowDown, null, tint = TvText)
        }
    }
    if (open) TvServerPickerDialog(onDismiss = { open = false }) { open = false; onServer(it) }
}

@Composable
internal fun TvServerPickerDialog(onDismiss: () -> Unit, onPick: (MediaServer) -> Unit) {
    val list = servers
    val focus = remember { FocusRequester() }
    val currentIndex = list.indexOfFirst { it.id == selectedServerId }.coerceAtLeast(0)
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth(0.9f)
                .fillMaxHeight(0.85f)
                .clip(RoundedCornerShape(22.dp))
                .background(TvPanel)
                .padding(18.dp)
        ) {
            Text("Choose a server", color = TvText, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text("Use ▲▼ and OK", color = TvMuted, fontSize = 12.sp)
            Spacer(Modifier.height(12.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(4.dp)) {
                itemsIndexed(list) { i, s ->
                    val selected = s.id == selectedServerId
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .then(if (i == currentIndex) Modifier.focusRequester(focus) else Modifier)
                            .tvClickable(RoundedCornerShape(14.dp)) { onPick(s) }
                            .background(if (selected) TvAccent.copy(alpha = 0.18f) else TvCard)
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ServerLogo(s, 34.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(s.name, color = TvText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("${s.categories.size} categories   ", color = TvMuted, fontSize = 11.sp)
                                ServerStatusDot(s.id)
                            }
                        }
                        if (selected) Icon(Icons.Filled.Check, null, tint = TvAccent)
                    }
                }
            }
        }
        LaunchedEffect(Unit) {
            delay(150)
            try { focus.requestFocus() } catch (_: Exception) {}
        }
    }
}

/* ============================================================================
   Update notification
   ============================================================================ */
internal object UpdateNotifier {
    private const val CHANNEL = "mbox_updates"
    private const val ID = 4242

    fun notify(c: Context, version: String) {
        val prefs = appPrefs(c)
        if (prefs.getString("update_notified", "") == version) return
        try {
            val nm = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                nm.createNotificationChannel(NotificationChannel(CHANNEL, "App updates", NotificationManager.IMPORTANCE_DEFAULT))
            }
            val intent = Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putExtra("open_update", true)
            val pi = PendingIntent.getActivity(c, 7, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val b = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) android.app.Notification.Builder(c, CHANNEL) else @Suppress("DEPRECATION") android.app.Notification.Builder(c)
            val n = b.setSmallIcon(android.R.drawable.stat_sys_download_done)
                .setContentTitle("MBox Pro v$version is available")
                .setContentText("Tap to update now")
                .setContentIntent(pi)
                .setAutoCancel(true)
                .build()
            nm.notify(ID, n)
            prefs.edit().putString("update_notified", version).apply()
        } catch (_: Exception) {
        }
    }
}

/** URLConnection.contentLengthLong needs Android 7 (API 24); this works on Android 6 too. */
internal fun java.net.URLConnection.lengthCompat(): Long =
    getHeaderField("Content-Length")?.trim()?.toLongOrNull() ?: contentLength.toLong()

/** Netflix-style wordmark: tall condensed heavy capitals, letters grow toward both ends (bow curve), soft shadow. */
@androidx.compose.runtime.Composable
internal fun BrandWordmark(height: androidx.compose.ui.unit.Dp, color: androidx.compose.ui.graphics.Color = TvAccent, text: String = "MBOX PRO") {
    val chars = text.toList()
    val mid = (chars.size - 1) / 2f
    androidx.compose.foundation.layout.Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        chars.forEachIndexed { i, ch ->
            if (ch == ' ') {
                androidx.compose.foundation.layout.Spacer(androidx.compose.ui.Modifier.width(height * 0.12f))
                return@forEachIndexed
            }
            val d = if (mid == 0f) 0f else (i - mid) / mid          // -1 … 1
            val bow = 1f + 0.16f * d * d                          // edges taller
            androidx.compose.material3.Text(
                ch.toString(),
                color = color,
                fontSize = with(androidx.compose.ui.platform.LocalDensity.current) { (height * 0.9f).toSp() },
                fontWeight = androidx.compose.ui.text.font.FontWeight.Black,
                fontFamily = androidx.compose.ui.text.font.FontFamily.SansSerif,
                style = androidx.compose.ui.text.TextStyle(
                    shadow = androidx.compose.ui.graphics.Shadow(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.55f), androidx.compose.ui.geometry.Offset(0f, 3f), 6f),
                    platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                ),
                modifier = androidx.compose.ui.Modifier
                    .padding(horizontal = 0.dp)
                    .graphicsLayer { scaleX = 0.74f; scaleY = bow * 1.18f }
                    .layout { m, c ->
                        val p = m.measure(c)
                        val w = (p.width * 0.74f).toInt()                // condensed width in layout too
                        layout(w, p.height) { p.place((w - p.width) / 2, 0) }
                    }
            )
        }
    }
}
