package com.mboxpro.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex

/* ============================================================================
   Netflix-style TV layout pieces (our own colours and brand, Netflix's layout habits):
   • row titles are plain bold text, with a quiet "Explore All" link
   • posters stay clean at rest; the focused poster grows and shows its title + meta under it
   • rows are tightly spaced so more of the screen is content
   ============================================================================ */

/** Row heading: bold white text, optional "Explore All ›" on the right. */
@Composable
internal fun NetflixRowTitle(text: String, onAll: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text,
            color = TvText,
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (onAll != null) {
            val interaction = remember { MutableInteractionSource() }
            val focused by interaction.collectIsFocusedAsState()
            Text(
                "Explore All  ›",
                color = if (focused) TvText else TvMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .border(if (focused) 2.dp else 0.dp, if (focused) TvText else Color.Transparent, RoundedCornerShape(6.dp))
                    .clickable(interactionSource = interaction, indication = null, onClick = onAll)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

/** Poster that grows on focus and reveals its title below (Netflix-style focus). */
@Composable
internal fun NetflixPosterCard(
    title: String,
    url: String,
    poster: String?,
    typeLabel: String,
    width: Dp,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    var img by remember(url, poster) {
        mutableStateOf(poster?.takeIf { it.isNotBlank() } ?: apiPosterHint(url) ?: InternalStorageStore.getMappedPoster(context, url))
    }
    LaunchedEffect(url) {
        if (img == null && !url.contains("»")) img = InternalStorageStore.getOrFetchFolderPoster(context, url)
    }
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val scale by animateFloatAsState(if (focused) 1.1f else 1f, label = "nfScale")
    val shape = RoundedCornerShape(8.dp)

    Column(Modifier.width(width)) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .graphicsLayer { scaleX = scale; scaleY = scale }
                .clip(shape)
                .background(TvCard)
                .border(if (focused) 2.dp else 0.dp, if (focused) TvText else Color.Transparent, shape)
                .clickable(interactionSource = interaction, indication = null, onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            LanguageBadge(title, url, Modifier.align(Alignment.TopEnd).zIndex(2f))
            val p = img
            if (p != null) {
                NetworkPoster(p, Modifier.fillMaxSize())
            } else {
                Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        if (looksLikeSeries(typeLabel)) Icons.Filled.Tv else Icons.Filled.Movie,
                        null,
                        tint = TvAccent.copy(alpha = 0.6f),
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(prettyTitle(title), color = TvText.copy(alpha = 0.8f), fontSize = 13.sp, maxLines = 4, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        AnimatedVisibility(visible = focused) {
            Column(Modifier.fillMaxWidth().padding(top = 10.dp, start = 2.dp, end = 2.dp)) {
                Text(
                    prettyTitle(title),
                    color = TvText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    listOf(typeLabel, prettyYear(title)).filter { it.isNotBlank() }.joinToString("  •  "),
                    color = TvMuted,
                    fontSize = 11.sp,
                    maxLines = 1
                )
            }
        }
    }
}
