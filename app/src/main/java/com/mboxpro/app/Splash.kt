package com.mboxpro.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/* ============================================================================
   Start-up splash (Netflix-style):
   1. কালো স্ক্রিন, পেছনে নরম অ্যাকসেন্ট glow
   2. মাঝ থেকে একটা সবুজ দাগ দুদিকে বাড়ে
   3. "MBoxPro" অক্ষরগুলো বাঁ থেকে একটা একটা করে উপরে উঠে আসে
   4. একটু থেমে পুরো স্ক্রিন মিলিয়ে গিয়ে অ্যাপ খোলে
   প্রতি অ্যাপ লঞ্চে একবার (MainActivity দেখে)।
   ============================================================================ */
@Composable
internal fun BrandSplash(tv: Boolean, onFinished: () -> Unit) {
    val line = remember { Animatable(0f) }
    val reveal = remember { Animatable(0f) }
    val fade = remember { Animatable(1f) }
    LaunchedEffect(Unit) {
        line.animateTo(1f, tween(durationMillis = 480, easing = FastOutSlowInEasing))
        reveal.animateTo(1f, tween(durationMillis = 1200, easing = FastOutSlowInEasing))
        delay(750)
        fade.animateTo(0f, tween(durationMillis = 450))
        onFinished()
    }

    val text = "MBoxPro"
    val accentFrom = text.indexOf("Pro")
    val wordH = if (tv) 64.dp else 40.dp
    val density = LocalDensity.current.density
    val rise = 22f * density
    val lineW = if (tv) 360.dp else 200.dp
    val r = reveal.value

    Box(
        Modifier.fillMaxSize().alpha(fade.value).background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .size(if (tv) 620.dp else 320.dp)
                .alpha(r * 0.55f)
                .background(Brush.radialGradient(listOf(TvAccent.copy(alpha = 0.45f), Color.Transparent)))
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                text.forEachIndexed { i, ch ->
                    // প্রতিটা অক্ষর একটু পরে শুরু হয়, তাই বাঁ থেকে ডানে একটা ঢেউয়ের মতো আসে
                    val lp = ((r * 1.6f) - i * 0.1f).coerceIn(0f, 1f)
                    Text(
                        ch.toString(),
                        color = if (accentFrom >= 0 && i >= accentFrom) TvAccent else Color.White,
                        fontSize = with(LocalDensity.current) { (wordH * 0.9f).toSp() },
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.SansSerif,
                        style = TextStyle(platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)),
                        modifier = Modifier.graphicsLayer {
                            alpha = lp
                            translationY = (1f - lp) * rise
                        }
                    )
                }
            }
            Spacer8()
            Box(Modifier.width(lineW).height(2.dp)) {
                Box(
                    Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(line.value)
                        .background(TvAccent)
                )
            }
        }
    }
}

@Composable
private fun Spacer8() {
    Box(Modifier.height(10.dp))
}
