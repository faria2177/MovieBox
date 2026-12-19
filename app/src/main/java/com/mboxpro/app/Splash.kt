package com.mboxpro.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/* ============================================================================
   Start-up splash (Netflix-style): black screen, a soft accent glow, the MBox Pro
   wordmark grows in and settles, then the whole screen fades into the app.
   Shown once per app launch (see MainActivity).
   ============================================================================ */
@Composable
internal fun BrandSplash(tv: Boolean, onFinished: () -> Unit) {
    val reveal = remember { Animatable(0f) }
    val fade = remember { Animatable(1f) }
    LaunchedEffect(Unit) {
        reveal.animateTo(1f, tween(durationMillis = 1100, easing = FastOutSlowInEasing))
        delay(900)
        fade.animateTo(0f, tween(durationMillis = 450))
        onFinished()
    }
    val p = reveal.value
    Box(
        Modifier.fillMaxSize().alpha(fade.value).background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .size(if (tv) 620.dp else 320.dp)
                .alpha(p * 0.55f)
                .background(Brush.radialGradient(listOf(TvAccent.copy(alpha = 0.45f), Color.Transparent)))
        )
        Box(Modifier.scale(0.82f + 0.18f * p).alpha(p)) {
            BrandWordmark(height = if (tv) 64.dp else 40.dp)
        }
    }
}
