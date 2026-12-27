package com.mboxpro.app

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.composed
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Category as CategoryIcon
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.ui.platform.LocalConfiguration
import java.util.Locale
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.PlayCircle
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

/* ============================================================================
   PRO UI (ফোন) — গাঢ় থিম, Featured স্লাইডার, পোস্টার সারি, আধুনিক ডিটেইল পেজ
   ============================================================================ */

private enum class MTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Filled.Home),
    EXPLORE("Explore", Icons.Filled.Explore),
    SEARCH("Search", Icons.Filled.Search),
    WATCHLIST("My List", Icons.Filled.Bookmark),
    MOVIES("Movies", Icons.Filled.Movie),
    TVSHOWS("TV Shows", Icons.Filled.Tv),
    MORE("Me", Icons.Filled.Person);

    companion object {
        /** নিচের বারে যা দেখাবে: Home · Search · Movies · TV Shows · Me */
        val bar = listOf(HOME, SEARCH, MOVIES, TVSHOWS, MORE)
    }
}

/** পোস্টার URL খোঁজা: দেওয়া থাকলে সেটা, নইলে API hint / ক্যাশ / ফোল্ডার থেকে */
@Composable
internal fun rememberPosterFor(url: String, given: String?): String? {
    val context = LocalContext.current
    var img by remember(url, given) {
        mutableStateOf(given?.takeIf { it.isNotBlank() } ?: apiPosterHint(url) ?: InternalStorageStore.getMappedPoster(context, url))
    }
    LaunchedEffect(url, given) {
        if (img == null) img = try { InternalStorageStore.getOrFetchFolderPoster(context, url) } catch (_: Exception) { null }
    }
    return img
}

/* ---------------- Featured স্লাইডার (ফোন ও TV দুটোতেই) ---------------- */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ProHero(
    items: List<Recommendation>,
    height: Dp,
    isFavorite: (Recommendation) -> Boolean,
    onPlay: (Recommendation) -> Unit,
    onToggleList: (Recommendation) -> Unit,
    tv: Boolean = false
) {
    if (items.isEmpty()) return
    if (tv) {
        TvHero(items, height, isFavorite, onPlay, onToggleList)
        return
    }
    val pager = rememberPagerState(pageCount = { items.size })
    LaunchedEffect(items.size) {
        while (items.size > 1) {
            delay(6000)
            if (!pager.isScrollInProgress) pager.animateScrollToPage((pager.currentPage + 1) % items.size)
        }
    }
    Box(Modifier.fillMaxWidth().height(height)) {
        HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
            HeroPage(items[page], isFavorite, onPlay, onToggleList, tv = false)
        }
        HeroDots(items.size, pager.currentPage, Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp))
    }
}

@Composable
private fun HeroDots(count: Int, current: Int, modifier: Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(count) { i ->
            Box(
                Modifier.height(5.dp).width(if (i == current) 18.dp else 5.dp).clip(CircleShape)
                    .background(if (i == current) TvAccent else Color.White.copy(alpha = 0.35f))
            )
        }
    }
}

/** TV: পেজার নয় — একটার পর একটা fade; বাটনে ফোকাস থাকলে বদলাবে না (কাঁপা বন্ধ) */
@Composable
private fun TvHero(
    items: List<Recommendation>,
    height: Dp,
    isFavorite: (Recommendation) -> Boolean,
    onPlay: (Recommendation) -> Unit,
    onToggleList: (Recommendation) -> Unit
) {
    var index by remember { mutableStateOf(0) }
    var focused by remember { mutableStateOf(false) }
    LaunchedEffect(items.size, focused) {
        while (items.size > 1 && !focused) {
            delay(8000)
            index = (index + 1) % items.size
        }
    }
    Box(Modifier.fillMaxWidth().height(height).onFocusChanged { focused = it.hasFocus }) {
        androidx.compose.animation.Crossfade(targetState = index.coerceIn(0, items.lastIndex), label = "tvHero") { i ->
            HeroPage(items[i], isFavorite, onPlay, onToggleList, tv = true, onPrev = { index = (index - 1 + items.size) % items.size }, onNext = { index = (index + 1) % items.size })
        }
        HeroDots(items.size, index, Modifier.align(Alignment.BottomEnd).padding(end = 24.dp, bottom = 16.dp))
    }
}

/** ফোনের হিরো: ড্যাশড বর্ডারের "MORE" বাটন (ভিডিওর মতো) */
@Composable
private fun MoreDashedButton(onClick: () -> Unit) {
    val density = LocalDensity.current.density
    Row(
        Modifier
            .clip(RoundedCornerShape(24.dp))
            .drawBehind {
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.7f),
                    cornerRadius = CornerRadius(24f * density),
                    style = Stroke(width = 1.5f * density, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f * density, 7f * density)))
                )
            }
            .clickable { onClick() }
            .padding(horizontal = 26.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.NorthEast, null, tint = Color.White, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text("MORE", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    }
}

@Composable
private fun HeroPage(
    item: Recommendation,
    isFavorite: (Recommendation) -> Boolean,
    onPlay: (Recommendation) -> Unit,
    onToggleList: (Recommendation) -> Unit,
    tv: Boolean,
    onPrev: () -> Unit = {},
    onNext: () -> Unit = {}
) {
    val poster = rememberPosterFor(item.url, item.poster)
    val title = prettyTitle(item.title)
    val year = prettyYear(item.title)
    val heroCtx = LocalContext.current
    var tmdb by remember(item.title) { mutableStateOf<TmdbInfo?>(null) }
    LaunchedEffect(item.title) {
        if (!tv && Tmdb.key(heroCtx).isNotBlank()) tmdb = Tmdb.lookup(heroCtx, item.title, looksLikeSeries(item.subtitle, item.url))
    }
    Box(Modifier.fillMaxSize()) {
        if (poster != null) NetworkPoster(poster, Modifier.fillMaxSize())
        else Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(TvAccent2, TvAccent, TvBg))))
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(0f to TvBg.copy(alpha = 0.35f), 0.35f to Color.Transparent, 0.7f to TvBg.copy(alpha = 0.85f), 1f to TvBg)
            )
        )
        if (tv) Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(TvBg.copy(alpha = 0.92f), Color.Transparent))))
        Column(
            Modifier
                .align(if (tv) Alignment.BottomStart else Alignment.BottomCenter)
                .padding(start = 24.dp, end = 24.dp, bottom = 34.dp)
                .then(if (tv) Modifier.width(520.dp) else Modifier.fillMaxWidth()),
            horizontalAlignment = if (tv) Alignment.Start else Alignment.CenterHorizontally
        ) {
            Text("FEATURED  •  ${item.subtitle.uppercase()}", color = TvAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(6.dp))
            Text(
                title,
                color = Color.White,
                fontSize = when {
                    title.length > 34 -> if (tv) 26.sp else 20.sp
                    title.length > 20 -> if (tv) 32.sp else 23.sp
                    else -> if (tv) 38.sp else 27.sp
                },
                fontWeight = FontWeight.ExtraBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = if (tv) 40.sp else 30.sp
            )
            Spacer(Modifier.height(4.dp))
            Text(
                listOf(year, if (looksLikeSeries(item.subtitle, item.url)) "Series" else "Movie").filter { it.isNotBlank() }.joinToString("  •  "),
                color = TvMuted, fontSize = 13.sp
            )
            QualityBadges(item.title, Modifier.padding(top = 6.dp))
            tmdb?.let { t ->
                if (!tv && t.rating > 0.0) {
                    Spacer(Modifier.height(8.dp))
                    val filled = Math.round(t.rating / 2.0).toInt().coerceIn(0, 5)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        repeat(5) { i ->
                            Icon(
                                if (i < filled) Icons.Filled.Star else Icons.Filled.StarBorder, null,
                                tint = Color(0xFFFFC107), modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                if (!tv && t.overview.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        t.overview, color = TvText.copy(alpha = 0.85f), fontSize = 12.sp, lineHeight = 17.sp,
                        textAlign = TextAlign.Center, maxLines = 3, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            if (!tv) MoreDashedButton { onPlay(item) } else Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                if (tv) Text("‹", color = Color.White, fontSize = 26.sp, modifier = Modifier.tvClickable(CircleShape) { onPrev() }.padding(horizontal = 12.dp))
                Row(
                    Modifier.tvClickable(RoundedCornerShape(26.dp)) { onPlay(item) }.background(Color.White).padding(horizontal = 26.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.PlayArrow, null, tint = Color.Black)
                    Spacer(Modifier.width(6.dp))
                    Text("Play", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
                val fav = isFavorite(item)
                Row(
                    Modifier.tvClickable(RoundedCornerShape(26.dp)) { onToggleList(item) }.background(Color.White.copy(alpha = 0.18f)).padding(horizontal = 20.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(if (fav) Icons.Filled.Check else Icons.Filled.Add, null, tint = Color.White)
                    Spacer(Modifier.width(6.dp))
                    Text("My List", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
                if (tv) Text("›", color = Color.White, fontSize = 26.sp, modifier = Modifier.tvClickable(CircleShape) { onNext() }.padding(horizontal = 12.dp))
            }
        }
    }
}

@Composable
fun MobileProApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("mboxpro_settings", Context.MODE_PRIVATE) }

    var tab by remember { mutableStateOf(MTab.HOME) }
    var folderStack by remember { mutableStateOf(emptyList<FolderLocation>()) }
    var playQueue by remember { mutableStateOf(emptyList<PlayItem>()) }
    var playIndex by remember { mutableStateOf(0) }
    var webPageUrl by remember { mutableStateOf<String?>(null) }
    var siteWarmupUrl by remember { mutableStateOf<String?>(null) }
    var recommendations by remember { mutableStateOf(emptyList<Recommendation>()) }
    var recLoading by remember { mutableStateOf(true) }
    var favorites by remember(currentProfile) { mutableStateOf(readRecommendationList(prefs.getString(profileKey("saved_items"), "[]"))) }
    var recent by remember(currentProfile) { mutableStateOf(readRecommendationList(prefs.getString(profileKey("recent_items"), "[]"))) }
    var overlay by remember { mutableStateOf<String?>(null) } // SETTINGS / DOWNLOADS
    var serverPicker by remember { mutableStateOf(false) }

    LaunchedEffect(currentProfile) { NewEpisodes.check(context, favorites) }
    LaunchedEffect(favorites) { saveRecList(context, profileKey("saved_items"), favorites) }
    LaunchedEffect(recent) { saveRecList(context, profileKey("recent_items"), recent) }

    LaunchedEffect(selectedServerId) { CircleNewCategories.load(); FmFtp.loadCategories(); CircleHdCategories.load() }
    LaunchedEffect(selectedServerId, kidsMode, circleNewCategories.size, fmFtpCategories.size, circleHdCategories.size) {
        recLoading = true
        recommendations = emptyList()
        val warmup = NaturalBdApi.warmupUrlFor(currentServer.categories.firstOrNull()?.url)
        if (warmup != null) {
            siteWarmupUrl = warmup
            withTimeoutOrNull(15_000) { snapshotFlow { siteWarmupUrl }.first { it == null } }
            siteWarmupUrl = null
        }
        recommendations = loadRecommendations()
        recLoading = false
    }

    fun play(queue: List<PlayItem>, index: Int, poster: String?) {
        if (queue.isEmpty()) return
        val item = queue[index.coerceIn(0, queue.lastIndex)]
        recent = (listOf(Recommendation(item.title, item.url, poster, "Continue Watching")) + recent).distinctBy { it.url }.take(20)
        MiniPlayer.close()
        playQueue = queue
        playIndex = index
    }

    fun openFolder(title: String, url: String, poster: String? = null, fresh: Boolean = false) {
        if (isWebOnlySite(url)) { webPageUrl = url; return }
        if (IptvIdn.isChannel(url)) {
            val (q, i) = IptvIdn.queueFor(url, title)
            play(q, i, poster ?: IptvIdn.posterHint(url))
            return
        }
        if (NaturalBdApi.isTitlePage(url)) { webPageUrl = NaturalBdApi.webUrlFor(url); return }
        val loc = FolderLocation(title, url, poster ?: apiPosterHint(url) ?: InternalStorageStore.getMappedPoster(context, url))
        folderStack = if (fresh) listOf(loc) else folderStack + loc
    }


    LaunchedEffect(pendingPlay) {
        pendingPlay?.let { play(listOf(it), 0, null); pendingPlay = null }
    }

    fun toggleFav(r: Recommendation) {
        favorites = if (favorites.any { it.url == r.url }) favorites.filterNot { it.url == r.url } else favorites + r.copy(subtitle = "Saved Item")
    }

    fun switchServer(server: MediaServer) {
        serverPicker = false
        if (server.id == selectedServerId) return
        selectedServerId = server.id
        prefs.edit().putString("selected_server", server.id).apply()
        folderStack = emptyList()
        tab = MTab.HOME
        Toast.makeText(context, "Server: ${server.name}", Toast.LENGTH_SHORT).show()
    }

    ExitConfirmHandler(enabled = !(playQueue.isNotEmpty() || webPageUrl != null || overlay != null || serverPicker || folderStack.isNotEmpty() || tab != MTab.HOME))
    BackHandler(enabled = playQueue.isNotEmpty() || webPageUrl != null || overlay != null || serverPicker || folderStack.isNotEmpty() || tab != MTab.HOME) {
        when {
            playQueue.isNotEmpty() -> playQueue = emptyList()
            webPageUrl != null -> webPageUrl = null
            serverPicker -> serverPicker = false
            overlay != null -> overlay = null
            folderStack.isNotEmpty() -> folderStack = folderStack.dropLast(1)
            else -> tab = MTab.HOME
        }
    }

    Box(Modifier.fillMaxSize().background(TvBg)) {
        when {
            playQueue.isNotEmpty() -> MxPlayerScreen(playQueue, playIndex) { playQueue = emptyList() }

            webPageUrl != null -> SiteWebScreen(
                webPageUrl!!,
                onPlayMedia = { media, ref -> play(listOf(PlayItem("Stream", media, ref)), 0, null) }
            ) { webPageUrl = null }

            overlay == "SETTINGS" -> ProSettingsScreen(
                onBack = { overlay = null },
                onOpenDownloads = { overlay = "DOWNLOADS" },
                onOpenDownloaded = { overlay = "DOWNLOADED" }
            )

            overlay == "DOWNLOADED" -> DownloadedScreen(onBack = { overlay = null }, onPlay = { q, i -> play(q, i, null) })

            overlay == "DOWNLOADS" -> Box(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().appSurfaceBackground()) {
                DownloadQueueScreen(onBack = { overlay = null })
            }

            folderStack.isNotEmpty() -> {
                val loc = folderStack.last()
                MobileDetailScreen(
                    location = loc,
                    parentTitle = folderStack.getOrNull(folderStack.size - 2)?.title.orEmpty(),
                    isFavorite = favorites.any { it.url == loc.url },
                    onBack = { folderStack = folderStack.dropLast(1) },
                    onToggleFavorite = { toggleFav(Recommendation(loc.title, loc.url, loc.poster, "Saved Item")) },
                    onOpenFolder = { e -> openFolder(e.name, e.url, apiPosterHint(e.url)) },
                    onPlay = { q, i, p -> play(q, i, p) },
                    onPosterFound = { url, p ->
                        if (folderStack.lastOrNull()?.url == url && folderStack.last().poster == null) {
                            folderStack = folderStack.dropLast(1) + folderStack.last().copy(poster = p)
                        }
                    }
                )
            }

            else -> Box(Modifier.fillMaxSize()) {
                when (tab) {
                    MTab.HOME -> MobileHome(
                        recommendations = recommendations,
                        loading = recLoading,
                        recent = recent,
                        isFavorite = { r -> favorites.any { it.url == r.url } },
                        onToggleList = { toggleFav(it) },
                        onOpen = { openFolder(it.title, it.url, it.poster, fresh = true) },
                        onResume = { play(listOf(PlayItem(it.title, it.url)), 0, it.poster) },
                        onCategory = { openFolder(it.name, it.url, fresh = true) },
                        onServerClick = { serverPicker = true },
                        onSearch = { tab = MTab.SEARCH },
                        onDownloads = { overlay = "DOWNLOADS" }
                    )
                    MTab.SEARCH -> MobileSearch(
                        onOpen = { openFolder(it.title, it.url, it.poster, fresh = true) },
                        onPlay = { play(listOf(PlayItem(it.title, it.url)), 0, it.poster) }
                    )
                    MTab.EXPLORE -> MobileExplore(onCategory = { openFolder(it.name, it.url, fresh = true) }, onServer = { switchServer(it) })
                    MTab.MOVIES -> MobileCategoryGrid(title = "Movies", seriesOnly = false,
                        onOpen = { openFolder(it.name, it.url, null, fresh = true) },
                        onPlay = { play(listOf(PlayItem(it.name, it.url)), 0, null) })
                    MTab.TVSHOWS -> MobileCategoryGrid(title = "TV Shows", seriesOnly = true,
                        onOpen = { openFolder(it.name, it.url, null, fresh = true) },
                        onPlay = { play(listOf(PlayItem(it.name, it.url)), 0, null) })
                    MTab.WATCHLIST -> MobileGrid(
                        title = "My List",
                        items = favorites,
                        empty = "Nothing here yet.\nTap + My List on any movie.",
                        onOpen = { openFolder(it.title, it.url, it.poster, fresh = true) }
                    )
                    MTab.MORE -> MobileMore(
                        onDownloaded = { overlay = "DOWNLOADED" },
                        onSettings = { overlay = "SETTINGS" },
                        onDownloads = { overlay = "DOWNLOADS" },
                        onServers = { serverPicker = true },
                        recentCount = recent.size,
                        onClearRecent = { recent = emptyList() },
                        listCount = favorites.size,
                        onMyList = { tab = MTab.WATCHLIST }
                    )
                }
                MobileBottomBar(tab, Modifier.align(Alignment.BottomCenter)) { tab = it; folderStack = emptyList() }
            }
        }

        if (playQueue.isEmpty() && webPageUrl == null) {
            FloatingMiniPlayer(bottomInset = if (folderStack.isEmpty() && overlay == null) 96.dp else 24.dp) { st -> play(st.queue, st.index, st.poster) }
        }

        if (serverPicker) {
            ServerPickerSheet(onPick = { switchServer(it) }, onDismiss = { serverPicker = false })
        }

        siteWarmupUrl?.let { HiddenSiteWarmup(it) { siteWarmupUrl = null } }
    }
}

/* ---------------- নিচের নেভিগেশন বার (MovieBox style: flat bar, raised centre button) ---------------- */
@Composable
private fun MobileBottomBar(current: MTab, modifier: Modifier, onSelect: (MTab) -> Unit) {
    Box(modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().align(Alignment.BottomCenter).background(TvPanel)) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.06f)))
            Row(
                Modifier.fillMaxWidth().navigationBarsPadding().padding(top = 6.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Bottom
            ) {
                MTab.bar.forEach { t ->
                    val sel = t == current
                    val centre = false
                    Column(
                        Modifier.weight(1f).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onSelect(t) },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (centre) {
                            Box(
                                Modifier.offset(y = (-14).dp).size(52.dp).clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(TvAccent, TvAccent2)))
                                    .border(3.dp, TvPanel, CircleShape),
                                contentAlignment = Alignment.Center
                            ) { Icon(t.icon, t.label, tint = Color.White, modifier = Modifier.size(26.dp)) }
                            Text(t.label, color = if (sel) TvAccent else TvMuted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.offset(y = (-10).dp))
                        } else {
                            Icon(t.icon, t.label, tint = if (sel) Color.White else TvMuted, modifier = Modifier.size(24.dp))
                            Spacer(Modifier.height(2.dp))
                            Text(t.label, color = if (sel) Color.White else TvMuted, fontSize = 10.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium)
                        }
                    }
                }
            }
        }
    }
}

/* ---------------- HOME ---------------- */
@Composable
private fun MobileHome(
    recommendations: List<Recommendation>,
    loading: Boolean,
    recent: List<Recommendation>,
    isFavorite: (Recommendation) -> Boolean,
    onToggleList: (Recommendation) -> Unit,
    onOpen: (Recommendation) -> Unit,
    onResume: (Recommendation) -> Unit,
    onCategory: (Category) -> Unit,
    onServerClick: () -> Unit,
    onSearch: () -> Unit,
    onDownloads: () -> Unit
) {
    Box(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 120.dp)) {
            item {
                if (recommendations.isNotEmpty()) {
                    ProHero(
                        items = recommendations.take(6),
                        height = 470.dp,
                        isFavorite = isFavorite,
                        onPlay = onOpen,
                        onToggleList = onToggleList
                    )
                } else {
                    Box(Modifier.fillMaxWidth().height(300.dp).statusBarsPadding(), contentAlignment = Alignment.Center) {
                        if (loading) CircularProgressIndicator(color = TvAccent)
                        else Text("Nothing found — try another server", color = TvMuted)
                    }
                }
            }
            if (recent.isNotEmpty()) {
                item { MRowTitle("Continue Watching") }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(horizontal = 16.dp)) {
                        items(recent.take(15)) { r ->
                            Column(Modifier.width(200.dp).clickable { onResume(r) }) {
                                Box(Modifier.fillMaxWidth().height(112.dp).clip(RoundedCornerShape(12.dp)).background(TvCard), contentAlignment = Alignment.Center) {
                                    if (r.poster != null) NetworkPoster(r.poster, Modifier.fillMaxSize())
                                    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.25f)))
                                    Box(Modifier.size(40.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.6f)).border(1.5.dp, Color.White, CircleShape), contentAlignment = Alignment.Center) {
                                        Icon(Icons.Filled.PlayArrow, null, tint = Color.White)
                                    }
                                    ResumeProgressBar(r.url, Modifier.align(Alignment.BottomStart))
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(r.title, color = TvText, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                ResumeRemainingText(r.url)
                            }
                        }
                    }
                }
            }
            if (NewEpisodes.items.isNotEmpty()) {
                item { MRowTitle("🆕 New episodes") }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(horizontal = 16.dp)) {
                        items(NewEpisodes.items.toList()) { r ->
                            TvPosterCard(r.title, r.url, r.poster, r.subtitle, Modifier.width(118.dp)) { NewEpisodes.dismiss(r.url); onOpen(r) }
                        }
                    }
                }
            }
            if (recommendations.size > 6) {
                item { MRowTitle("Latest Updates") }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(horizontal = 16.dp)) {
                        items(recommendations.drop(6).take(40)) { r ->
                            TvPosterCard(r.title, r.url, r.poster, if (looksLikeSeries(r.subtitle, r.url)) "SERIES" else "MOVIE", Modifier.width(118.dp)) { onOpen(r) }
                        }
                    }
                }
            }
            categories.filterNot { isWebOnlySite(it.url) }.forEach { cat ->
                item(key = cat.url) { MobileCategoryRow(cat, onCategory, onOpen) }
            }
            categories.filter { isWebOnlySite(it.url) }.takeIf { it.isNotEmpty() }?.let { web ->
                item { MRowTitle("Web") }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(horizontal = 16.dp)) {
                        items(web) { c -> TvChip(c.name) { onCategory(c) } }
                    }
                }
            }
        }

        // উপরের ভাসমান বার
        Row(
            Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(TvBg.copy(alpha = 0.85f), Color.Transparent)))
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BrandWordmark(height = 22.dp)
            Spacer(Modifier.weight(1f))
            Row(
                Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.Black.copy(alpha = 0.45f))
                    .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(20.dp))
                    .clickable { onServerClick() }
                    .padding(start = 4.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ServerLogo(currentServer, 26.dp)
                Spacer(Modifier.width(6.dp))
                Text(currentServer.name, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 96.dp))
                Icon(Icons.Filled.KeyboardArrowDown, null, tint = Color.White, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(8.dp))
            MRoundIcon(Icons.Filled.Download) { onDownloads() }
            Spacer(Modifier.width(8.dp))
            MRoundIcon(Icons.Filled.Search) { onSearch() }
        }
    }
}

@Composable
private fun MRoundIcon(icon: ImageVector, onClick: () -> Unit) {
    Box(
        Modifier.size(38.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.45f)).clickable { onClick() },
        contentAlignment = Alignment.Center
    ) { Icon(icon, null, tint = Color.White, modifier = Modifier.size(20.dp)) }
}

@Composable
private fun MRowTitle(text: String, action: String? = null, onAction: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 10.dp, top = 22.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(4.dp).height(18.dp).clip(RoundedCornerShape(2.dp)).background(TvAccent))
        Spacer(Modifier.width(8.dp))
        Text(text, color = TvText, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (action != null && onAction != null) {
            Row(Modifier.clip(RoundedCornerShape(8.dp)).clickable { onAction() }.padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(action, color = TvAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Icon(Icons.Filled.ChevronRight, null, tint = TvAccent, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun MobileCategoryRow(cat: Category, onCategory: (Category) -> Unit, onOpen: (Recommendation) -> Unit) {
    val cached = rowCache[cat.url]
    LaunchedEffect(cat.url) { RowRefresh.keepFresh(cat.url) }
    Column {
        MRowTitle(cat.name, "See all") { onCategory(cat) }
        when {
            cached == null -> Row(Modifier.padding(start = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                repeat(3) { Box(Modifier.width(118.dp).aspectRatio(2f / 3f).clip(RoundedCornerShape(12.dp)).shimmer()) }
            }
            cached.isEmpty() -> Text("Nothing found", color = TvMuted, fontSize = 13.sp, modifier = Modifier.padding(start = 16.dp))
            else -> LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(horizontal = 16.dp)) {
                items(cached) { e ->
                    TvPosterCard(e.name, e.url, null, if (looksLikeSeries(cat.name)) "SERIES" else "MOVIE", Modifier.width(118.dp)) {
                        onOpen(Recommendation(e.name, e.url, apiPosterHint(e.url), cat.name))
                    }
                }
            }
        }
    }
}

/* ---------------- SEARCH ---------------- */
@Composable
private fun MobileSearch(onOpen: (SearchHit) -> Unit, onPlay: (SearchHit) -> Unit) {
    var query by remember { mutableStateOf("") }
    var submitted by remember { mutableStateOf("") }
    var results by remember { mutableStateOf(emptyList<SearchHit>()) }
    var loading by remember { mutableStateOf(false) }
    var filter by remember { mutableStateOf("All") }
    var allServers by remember { mutableStateOf(false) }
    val voice = rememberVoiceSearch { said -> query = said; submitted = said }
    val searchCtx = androidx.compose.ui.platform.LocalContext.current
    var history by remember { mutableStateOf(SearchHistory.get(searchCtx)) }

    LaunchedEffect(query) {
        if (query.trim().length >= 2) {
            delay(650)
            submitted = query.trim()
        }
    }
    LaunchedEffect(submitted, allServers) {
        if (submitted.isNotBlank()) {
            loading = true
            results = try { searchAllCategories(submitted, searchScope(allServers)) } catch (_: Exception) { emptyList() }
            loading = false
            if (results.isNotEmpty()) { SearchHistory.add(searchCtx, submitted); history = SearchHistory.get(searchCtx) }
        }
    }
    val shown = results.filter {
        when (filter) {
            "Movies" -> !looksLikeSeries(it.subtitle, it.url)
            "Series" -> looksLikeSeries(it.subtitle, it.url)
            else -> true
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                Text("Search", color = TvText, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                Text("Server: ${currentServer.name}", color = TvMuted, fontSize = 13.sp)
                Spacer(Modifier.height(14.dp))
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(TvCard)
                        .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Search, null, tint = TvMuted, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(color = TvText, fontSize = 16.sp),
                        cursorBrush = SolidColor(TvAccent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { submitted = query.trim() }),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            if (query.isEmpty()) Text("Search movies, series…", color = TvMuted, fontSize = 16.sp)
                            inner()
                        }
                    )
                    if (query.isNotEmpty()) {
                        Icon(Icons.Filled.Close, null, tint = TvMuted, modifier = Modifier.size(20.dp).clickable { query = ""; submitted = ""; results = emptyList() })
                    } else {
                        Icon(Icons.Filled.Mic, "Voice", tint = TvAccent, modifier = Modifier.size(22.dp).clickable { voice() })
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                        listOf("All" to "ALL", "Movies" to "MOVIES", "Series" to "TV SERIES").forEach { (key, label) ->
                            val sel = filter == key
                            Column(Modifier.clickable { filter = key }, horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(label, color = if (sel) TvText else TvMuted, fontSize = 13.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium)
                                Spacer(Modifier.height(5.dp))
                                Box(Modifier.width(if (sel) 44.dp else 0.dp).height(3.dp).clip(RoundedCornerShape(2.dp)).background(if (sel) TvAccent else Color.Transparent))
                            }
                        }
                    }
                    TvChip(if (allServers) "🌐 All" else "📍 This", selected = allServers) { allServers = !allServers }
                }
                if (query.isEmpty() && history.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Text("Recent searches", color = TvMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(history) { h -> TvChip(h, selected = false) { query = h; submitted = h } }
                        item { TvChip("Clear", selected = false) { SearchHistory.clear(searchCtx); history = emptyList() } }
                    }
                }
                Spacer(Modifier.height(6.dp))
                if (loading) {
                    Row(Modifier.padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(color = TvAccent, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("Searching…", color = TvMuted)
                    }
                } else if (submitted.isNotBlank()) {
                    Text("“$submitted” — ${shown.size} results", color = TvText, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 10.dp))
                }
            }
        }
        items(shown, key = { it.url }) { hit ->
            TvPosterCard(
                hit.title,
                hit.url,
                hit.poster,
                if (hit.isVideo) "VIDEO" else if (looksLikeSeries(hit.subtitle, hit.url)) "SERIES" else "MOVIE"
            ) { if (hit.isVideo) onPlay(hit) else onOpen(hit) }
        }
    }
}

/* ---------------- MOVIES / TV SHOWS: ক্যাটাগরি চিপ + পোস্টার গ্রিড ---------------- */
@Composable
private fun MobileCategoryGrid(
    title: String,
    seriesOnly: Boolean,
    onOpen: (MediaEntry) -> Unit,
    onPlay: (MediaEntry) -> Unit
) {
    val cats = remember(categories, seriesOnly) { categories.filter { looksLikeSeries(it.name) == seriesOnly } }
    var selected by remember(cats) { mutableStateOf(cats.firstOrNull()) }
    var items by remember { mutableStateOf(emptyList<MediaEntry>()) }
    var loading by remember { mutableStateOf(false) }
    var year by remember { mutableStateOf("All") }
    var genre by remember { mutableStateOf("All") }
    var showFilter by remember { mutableStateOf(false) }
    val tmdbInfo = remember { mutableStateMapOf<String, TmdbInfo?>() }
    val ctx = LocalContext.current
    val years = remember(items) { items.map { yearOf(it.name) }.filter { it.isNotEmpty() }.distinct().sortedDescending() }
    val genres = tmdbInfo.values.filterNotNull().flatMap { it.genres }.distinct().sorted()
    val shownItems = items.filter {
        (year == "All" || yearOf(it.name) == year) &&
            (genre == "All" || tmdbInfo[it.url]?.genres?.contains(genre) == true)
    }

    // TMDB: প্রতিটি আইটেমের পোস্টার/জনরা — একসাথে সর্বোচ্চ ৪টি অনুরোধ
    LaunchedEffect(items) {
        if (Tmdb.key(ctx).isBlank() || items.isEmpty()) return@LaunchedEffect
        val gate = kotlinx.coroutines.sync.Semaphore(4)
        items.filter { !tmdbInfo.containsKey(it.url) }.forEach { e ->
            launch {
                gate.acquire()
                try {
                    val r = Tmdb.lookup(ctx, e.name, seriesOnly)
                    tmdbInfo[e.url] = r
                } finally {
                    gate.release()
                }
            }
        }
    }

    LaunchedEffect(selected) {
        val cat = selected ?: return@LaunchedEffect
        year = "All"
        genre = "All"
        loading = true
        items = withContext(Dispatchers.IO) {
            cat.urls.firstOrNull()?.let { scanFolder(it).getOrNull() }.orEmpty()
        }.filter { it.isFolder || it.isVideo }
        loading = false
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 120.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(title, color = TvText, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                    Icon(
                        Icons.Filled.FilterList, "Filter", tint = TvText,
                        modifier = Modifier.size(26.dp).clickable { showFilter = true }
                    )
                }
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(cats, key = { it.url }) { c ->
                        TvChip(c.name, selected = selected == c) { selected = c }
                    }
                }
                if (year != "All") {
                    Spacer(Modifier.height(8.dp))
                    Text("Year: $year", color = TvAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(8.dp))
            }
        }
        if (loading) item(span = { GridItemSpan(maxLineSpan) }) {
            Row(Modifier.padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(color = TvAccent, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text("Loading…", color = TvMuted)
            }
        }
        if (!loading && items.isEmpty()) item(span = { GridItemSpan(maxLineSpan) }) {
            Text("Nothing here yet.", color = TvMuted, fontSize = 14.sp, modifier = Modifier.padding(top = 20.dp))
        }
        items(shownItems, key = { it.url }) { e ->
            TvPosterCard(
                e.name, e.url, tmdbInfo[e.url]?.poster,
                if (e.isVideo) "VIDEO" else if (seriesOnly) "SERIES" else "MOVIE"
            ) { if (e.isVideo) onPlay(e) else onOpen(e) }
        }
    }

    if (showFilter) FilterSheet(
        title = title,
        cats = cats, selected = selected, onPickCat = { selected = it },
        years = years, year = year, onPickYear = { year = it },
        genres = genres, genre = genre, onPickGenre = { genre = it },
        onReset = { year = "All"; genre = "All" },
        onDismiss = { showFilter = false }
    )
}

private val FilterBg = Color(0xFF18181B)
private val FilterText = Color(0xFFF2F2F5)
private val FilterMuted = Color(0xFF8E8E96)
private val FilterChipBg = Color(0xFF26262B)
private val FilterChipSel = Color(0xFF34343B)
private val FilterBorder = Color(0xFF55555C)
private val FilterBorderSel = Color(0xFF7A7A82)
private val FilterMint = Color(0xFF5BE3A4)
private val FilterRed = Color(0xFFD92D20)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun FilterSheet(
    title: String,
    cats: List<Category>,
    selected: Category?,
    onPickCat: (Category) -> Unit,
    years: List<String>,
    year: String,
    onPickYear: (String) -> Unit,
    genres: List<String>,
    genre: String,
    onPickGenre: (String) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetH = LocalConfiguration.current.screenHeightDp.dp * 0.9f
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = FilterBg) {
        Column(Modifier.height(sheetH).padding(horizontal = 18.dp).padding(bottom = 18.dp)) {
            // ── শিরোনাম + নিচে নামানোর বোতাম ──
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.FilterList, null, tint = FilterText, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(10.dp))
                Text("$title Filter", color = FilterText, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Box(
                    Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(FilterChipBg).clickable { onDismiss() },
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Filled.KeyboardArrowDown, null, tint = FilterText) }
            }
            Spacer(Modifier.height(12.dp))

            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                if (year != "All" || genre != "All") {
                    FilterSectionHeader("Filters", Icons.Filled.FilterList)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (year != "All") ActiveFilterChip(year) { onPickYear("All") }
                        if (genre != "All") ActiveFilterChip(genre) { onPickGenre("All") }
                    }
                }

                FilterSectionHeader("Categories", Icons.Filled.FolderOpen)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    cats.forEach { c -> FilterChip(c.name, selected = c == selected) { onPickCat(c) } }
                }

                if (genres.isNotEmpty()) {
                    FilterSectionHeader("Genres", Icons.Filled.CategoryIcon)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        (listOf("All") + genres).forEach { g -> FilterChip(g, selected = g == genre) { onPickGenre(g) } }
                    }
                }

                if (years.isNotEmpty()) {
                    FilterSectionHeader("Years", Icons.Filled.DateRange)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        (listOf("All") + years).chunked(4).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                row.forEach { y ->
                                    FilterChip(y, selected = y == year, modifier = Modifier.weight(1f), center = true) { onPickYear(y) }
                                }
                                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
            }

            // ── নিচের বোতাম: RESET ও FILTER ──
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    Modifier.weight(1f).height(54.dp).clip(RoundedCornerShape(12.dp)).background(FilterChipBg).clickable { onReset() },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Refresh, null, tint = FilterText, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("RESET", color = FilterText, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
                Row(
                    Modifier.weight(1f).height(54.dp).clip(RoundedCornerShape(12.dp)).background(FilterRed).clickable { onDismiss() },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.FilterAlt, null, tint = Color.White, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("FILTER", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        }
    }
}

@Composable
private fun FilterSectionHeader(text: String, icon: ImageVector) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = FilterMint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, color = FilterText, fontSize = 19.sp, fontWeight = FontWeight.Bold)
    }
}

/** ড্যাশড বর্ডারের চিপ, বাঁয়ে চেক-সার্কেল (নির্বাচিত হলে সবুজ) */
@Composable
private fun FilterChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    center: Boolean = false,
    onClick: () -> Unit
) {
    val density = LocalDensity.current.density
    Row(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) FilterChipSel else FilterChipBg)
            .drawBehind {
                drawRoundRect(
                    color = if (selected) FilterBorderSel else FilterBorder,
                    cornerRadius = CornerRadius(12f * density),
                    style = Stroke(width = 1f * density, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f * density, 6f * density)))
                )
            }
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = if (center) Arrangement.Center else Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.CheckCircle, null, tint = if (selected) FilterMint else FilterMuted, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, color = FilterText, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** "Filters" সেকশনের সক্রিয় ফিল্টার, X দিয়ে সরানো যায় */
@Composable
private fun ActiveFilterChip(label: String, onRemove: () -> Unit) {
    val density = LocalDensity.current.density
    Row(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(FilterChipSel)
            .drawBehind {
                drawRoundRect(
                    color = FilterBorderSel,
                    cornerRadius = CornerRadius(12f * density),
                    style = Stroke(width = 1f * density, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f * density, 6f * density)))
                )
            }
            .clickable { onRemove() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = FilterText, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.width(8.dp))
        Icon(Icons.Filled.Close, null, tint = FilterText, modifier = Modifier.size(16.dp))
    }
}

/* ---------------- EXPLORE ---------------- */
@Composable
private fun MobileExplore(
    title: String = "Explore",
    seriesOnly: Boolean? = null,
    onCategory: (Category) -> Unit,
    onServer: (MediaServer) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                Text(title, color = TvText, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
                Text("${currentServer.name} — all categories", color = TvMuted, fontSize = 13.sp)
            }
        }
        items(categories.filter { seriesOnly == null || looksLikeSeries(it.name) == seriesOnly }, key = { "c" + it.url }) { c ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.linearGradient(listOf(TvAccent.copy(alpha = 0.55f), TvAccent2.copy(alpha = 0.35f), TvCard)))
                    .clickable { onCategory(c) }
                    .padding(14.dp),
                contentAlignment = Alignment.BottomStart
            ) {
                Icon(if (looksLikeSeries(c.name)) Icons.Filled.Tv else Icons.Filled.Movie, null, tint = Color.White.copy(alpha = 0.3f), modifier = Modifier.align(Alignment.TopEnd).size(26.dp))
                Text(c.name, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Text("Server", color = TvText, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 16.dp))
        }
        items(servers, key = { "s" + it.id }, span = { GridItemSpan(maxLineSpan) }) { s -> ServerRow(s) { onServer(s) } }
    }
}

@Composable
private fun ServerRow(s: MediaServer, onClick: () -> Unit) {
    val active = s.id == selectedServerId
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (active) TvAccent.copy(alpha = 0.2f) else TvCard)
            .border(1.dp, if (active) TvAccent else Color.Transparent, RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ServerLogo(s, 40.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(s.name, color = TvText, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${s.categories.size} categories   ", color = TvMuted, fontSize = 12.sp)
                ServerStatusDot(s.id)
            }
        }
        if (active) Icon(Icons.Filled.Check, null, tint = TvAccent)
    }
}

@Composable
private fun ServerPickerSheet(onPick: (MediaServer) -> Unit, onDismiss: () -> Unit) {
    LaunchedEffect(Unit) { if (ServerStatus.status.isEmpty()) ServerStatus.checkAll() }
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f)).clickable { onDismiss() }) {
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(TvPanel)
                .clickable(enabled = false) {}
                .navigationBarsPadding()
                .padding(16.dp)
        ) {
            Box(Modifier.align(Alignment.CenterHorizontally).width(40.dp).height(4.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.25f)))
            Spacer(Modifier.height(12.dp))
            Text("Choose a server", color = TvText, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            LazyColumn(Modifier.height(460.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(servers) { s -> ServerRow(s) { onPick(s) } }
            }
        }
    }
}

/* ---------------- MY LIST ---------------- */
@Composable
private fun MobileGrid(title: String, items: List<Recommendation>, empty: String, onOpen: (Recommendation) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(108.dp),
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) { Text(title, color = TvText, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold) }
        if (items.isEmpty()) item(span = { GridItemSpan(maxLineSpan) }) {
            Text(empty, color = TvMuted, fontSize = 14.sp, modifier = Modifier.padding(top = 30.dp))
        }
        items(items, key = { it.url }) { r ->
            TvPosterCard(r.title, r.url, r.poster, if (looksLikeSeries(r.subtitle, r.url)) "SERIES" else "MOVIE") { onOpen(r) }
        }
    }
}

/* ---------------- MORE ---------------- */
@Composable
private fun MobileMore(onDownloaded: () -> Unit, onSettings: () -> Unit, onDownloads: () -> Unit, onServers: () -> Unit, recentCount: Int, onClearRecent: () -> Unit, listCount: Int = 0, onMyList: () -> Unit = {}) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { appPrefs(context) }
    var confirmClear by remember { mutableStateOf(false) }
    var checking by remember { mutableStateOf(false) }
    val me = ProfileStore.profiles.firstOrNull { it.name == currentProfile }

    Column(Modifier.fillMaxSize().verticalScrollSafe()) {
        // ── Profile header ──
        Box(
            Modifier.fillMaxWidth()
                .background(Brush.verticalGradient(listOf(TvAccent.copy(alpha = 0.28f), TvBg)))
                .statusBarsPadding()
                .padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 8.dp)
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(64.dp).clip(CircleShape)
                            .background(Brush.linearGradient(listOf(TvAccent, TvAccent2)))
                            .border(2.dp, Color.White.copy(alpha = 0.25f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(if (me?.kids == true) "🧒" else currentProfile.take(1).uppercase(), color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Black)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(currentProfile, color = TvText, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            listOfNotNull(if (me?.kids == true) "Kids profile" else "Standard profile", if (me?.pin?.isNotBlank() == true) "PIN locked" else null).joinToString(" · "),
                            color = TvMuted, fontSize = 12.sp
                        )
                    }
                    Icon(Icons.Filled.Settings, "Settings", tint = TvText, modifier = Modifier.size(40.dp).clip(CircleShape).background(TvCard).clickable { onSettings() }.padding(9.dp))
                }
                if (ProfileStore.profiles.size > 1) {
                    Spacer(Modifier.height(12.dp))
                    Text("SWITCH PROFILE", color = TvMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ProfileStore.profiles.toList()) { p ->
                            val sel = p.name == currentProfile
                            Row(
                                Modifier.clip(RoundedCornerShape(20.dp))
                                    .background(if (sel) TvAccent else TvCard)
                                    .clickable { ProfileStore.requestSelect(context, p.name) }
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(if (p.kids) "🧒" else p.name.take(1).uppercase(), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(6.dp))
                                Text(p.name + if (p.pin.isNotBlank()) " 🔒" else "", color = Color.White, fontSize = 12.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium)
                            }
                        }
                    }
                }
            }
        }

        Column(Modifier.padding(horizontal = 16.dp)) {
            // ── Stats ──
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MeStat("$recentCount", "Watching", Modifier.weight(1f))
                MeStat("$listCount", "My List", Modifier.weight(1f), onMyList)
                MeStat("${servers.size}", "Servers", Modifier.weight(1f), onServers)
            }

            // ── Quick actions ──
            Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MeTile(Icons.Filled.Download, "Downloads", Modifier.weight(1f), onDownloads)
                MeTile(Icons.Filled.VideoLibrary, "Offline", Modifier.weight(1f), onDownloaded)
                MeTile(Icons.Filled.Bookmark, "My List", Modifier.weight(1f), onMyList)
            }

            // ── Server ──
            MeSection("Streaming")
            MeGroup {
                MeItem(Icons.Filled.Dns, "Server", currentServer.name, trailing = { ServerLogo(currentServer, 26.dp) }, onClick = onServers)
            }

            // ── Appearance ──
            MeSection("Appearance")
            MeGroup {
                Column(Modifier.fillMaxWidth().padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MeIcon(Icons.Filled.Palette)
                        Spacer(Modifier.width(12.dp))
                        Text("Theme", color = TvText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(12.dp))
                    ThemePickerGrid { id -> proThemeId = id; prefs.edit().putString("pro_theme", id).apply() }
                }
            }

            // ── Library ──
            MeSection("Library")
            MeGroup {
                MeItem(Icons.Filled.Download, "Download queue", "Progress, pause & resume", onClick = onDownloads)
                MeDivider()
                MeItem(Icons.Filled.VideoLibrary, "Downloaded videos", "Watch without internet", onClick = onDownloaded)
                MeDivider()
                MeItem(Icons.Filled.History, "Clear Continue Watching", if (recentCount == 0) "Nothing to clear" else "$recentCount items", danger = recentCount > 0) { if (recentCount > 0) confirmClear = true }
            }

            // ── App ──
            MeSection("App")
            MeGroup {
                MeItem(Icons.Filled.Tune, "Settings", "Profiles, subtitles, downloads, backup", onClick = onSettings)
                MeDivider()
                MeItem(
                    Icons.Filled.SystemUpdate, "Check for updates",
                    if (checking) "Checking…" else Updater.available?.let { "New version available" } ?: "Version ${BuildConfigInfo.versionName}"
                ) {
                    if (checking) return@MeItem
                    checking = true
                    scope.launch {
                        val found = try { Updater.check(context, manual = true) } catch (_: Exception) { null }
                        checking = false
                        if (found == null) Toast.makeText(context, "You're on the latest version", Toast.LENGTH_SHORT).show()
                    }
                }
            }

            Text(
                "MBox Pro ${BuildConfigInfo.versionName}",
                color = TvMuted.copy(alpha = 0.7f), fontSize = 11.sp,
                modifier = Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 110.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            containerColor = TvPanel,
            title = { Text("Clear Continue Watching?", color = TvText) },
            text = { Text("$recentCount items will be removed from the list. Saved positions in videos are kept.", color = TvMuted) },
            confirmButton = { TextButton(onClick = { confirmClear = false; onClearRecent() }) { Text("Clear", color = TvAccent, fontWeight = FontWeight.Bold) } },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Cancel", color = TvMuted) } }
        )
    }
}

@Composable
private fun MeStat(value: String, label: String, modifier: Modifier, onClick: (() -> Unit)? = null) {
    Column(
        modifier.clip(RoundedCornerShape(14.dp)).background(TvCard)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, color = TvText, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
        Text(label, color = TvMuted, fontSize = 11.sp)
    }
}

@Composable
private fun MeTile(icon: ImageVector, label: String, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(14.dp)).background(TvAccent.copy(alpha = 0.12f))
            .border(1.dp, TvAccent.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
            .clickable { onClick() }.padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, null, tint = TvAccent, modifier = Modifier.size(24.dp))
        Spacer(Modifier.height(6.dp))
        Text(label, color = TvText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun MeSection(title: String) {
    Text(title.uppercase(), color = TvMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp,
        modifier = Modifier.padding(start = 4.dp, top = 22.dp, bottom = 8.dp))
}

@Composable
private fun MeGroup(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(TvCard).border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(16.dp))) { content() }
}

@Composable
private fun MeDivider() = Box(Modifier.fillMaxWidth().padding(start = 64.dp).height(1.dp).background(Color.White.copy(alpha = 0.06f)))

@Composable
private fun MeIcon(icon: ImageVector, danger: Boolean = false) {
    val c = if (danger) Color(0xFFFF6B6B) else TvAccent
    Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(c.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = c, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun MeItem(icon: ImageVector, title: String, sub: String, danger: Boolean = false, trailing: (@Composable () -> Unit)? = null, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onClick() }.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        MeIcon(icon, danger)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = if (danger) Color(0xFFFF8A8A) else TvText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(sub, color = TvMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        trailing?.invoke()
        Spacer(Modifier.width(6.dp))
        Icon(Icons.Filled.ChevronRight, null, tint = TvMuted.copy(alpha = 0.7f))
    }
}

@Composable
private fun MoreRow(icon: ImageVector, title: String, sub: String, onClick: () -> Unit) = MeGroup { MeItem(icon, title, sub, onClick = onClick) }

internal object BuildConfigInfo {
    var versionName: String = ""
}

/* ---------------- ডিটেইল পেজ ---------------- */
@Composable
private fun MobileDetailScreen(
    location: FolderLocation,
    parentTitle: String = "",
    isFavorite: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenFolder: (MediaEntry) -> Unit,
    onPlay: (List<PlayItem>, Int, String?) -> Unit,
    onPosterFound: (String, String) -> Unit
) {
    val context = LocalContext.current
    var entries by remember(location.url) { mutableStateOf(emptyList<MediaEntry>()) }
    var loading by remember(location.url) { mutableStateOf(true) }
    var error by remember(location.url) { mutableStateOf("") }

    LaunchedEffect(location.url) {
        loading = true
        val result = scanFolder(location.url, 15000)
        entries = result.getOrNull().orEmpty()
        error = result.exceptionOrNull()?.localizedMessage.orEmpty()
        loading = false
        entries.firstOrNull { it.isImage }?.url?.let { p ->
            InternalStorageStore.saveMappedPoster(context, location.url, p)
            onPosterFound(location.url, p)
        }
    }

    var sortMode by remember(location.url) { mutableStateOf("New") }
    var hideWatched by remember(location.url) { mutableStateOf(false) }
    val wv = WatchedStore.version
    val videos = entries.filter { it.isVideo }.filter { !hideWatched || !WatchedStore.isWatched(context, it.url) }
    val folders = sortEntries(entries.filter { it.isFolder && !(videos.isEmpty() && SeasonUi.seasonNo(it.name) != null) }, sortMode)
    val poster = location.poster ?: entries.firstOrNull { it.isImage }?.url
    // Series (MovieBox style): season folders become a Season picker, episodes become number chips
    val seasonFolders = remember(entries) {
        entries.filter { it.isFolder && SeasonUi.seasonNo(it.name) != null }.sortedBy { SeasonUi.seasonNo(it.name) }
    }
    var seasonIdx by remember(location.url) { mutableStateOf(0) }
    var seasonVideos by remember(location.url) { mutableStateOf<List<MediaEntry>?>(null) }
    var showSeasons by remember(location.url) { mutableStateOf(false) }
    var showAllEpisodes by remember(location.url) { mutableStateOf(false) }
    val seasonUrl = seasonFolders.getOrNull(seasonIdx)?.url
    LaunchedEffect(seasonUrl, videos.isEmpty()) {
        if (seasonUrl != null && videos.isEmpty()) {
            seasonVideos = null
            seasonVideos = scanFolder(seasonUrl, 15000).getOrNull().orEmpty().filter { it.isVideo }
                .sortedWith(compareBy({ SeasonUi.episodeNo(it.name) ?: Int.MAX_VALUE }, { it.name }))
        }
    }
    val usesSeasons = seasonFolders.isNotEmpty() && videos.isEmpty()
    val epVideos = if (usesSeasons) seasonVideos.orEmpty() else videos
    val queue = epVideos.map { PlayItem(it.name, it.url) }
    val isSeries = epVideos.size > 1 || usesSeasons || looksLikeSeries(location.title)
    // TMDB তথ্য (কী থাকলে): রেটিং, বিবরণ, জনরা, ট্রেইলার, এপিসোড স্টিল
    var tmdb by remember(location.title) { mutableStateOf<TmdbInfo?>(null) }
    var stills by remember(location.url) { mutableStateOf(emptyMap<String, String>()) }
    var overviewOpen by remember(location.url) { mutableStateOf(false) }
    LaunchedEffect(location.title, isSeries) {
        if (Tmdb.key(context).isNotBlank()) tmdb = Tmdb.lookup(context, location.title, isSeries)
    }
    LaunchedEffect(tmdb?.id, seasonIdx, epVideos.firstOrNull()?.url) {
        val t = tmdb ?: return@LaunchedEffect
        if (!isSeries || t.id <= 0) return@LaunchedEffect
        val sNo = seasonFolders.getOrNull(seasonIdx)?.let { SeasonUi.seasonNo(it.name) } ?: 1
        val gate = kotlinx.coroutines.sync.Semaphore(3)
        epVideos.forEachIndexed { i, ep ->
            if (!stills.containsKey(ep.url)) launch {
                gate.acquire()
                try {
                    val no = SeasonUi.episodeNo(ep.name) ?: (i + 1)
                    Tmdb.episodeStill(context, t.id, sNo, no)?.let { u -> stills = stills + (ep.url to u) }
                } finally {
                    gate.release()
                }
            }
        }
    }
    val openTrailer: (String) -> Unit = { key ->
        try {
            context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://www.youtube.com/watch?v=$key")).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
        }
    }
    // MovieBox style: the video plays right here at the top of the page
    var inlineIndex by remember(location.url) { mutableStateOf<Int?>(null) }
    val inlineItem = inlineIndex?.let { queue.getOrNull(it) }
    DisposableEffect(location.url) {
        onDispose { inlineIndex?.let { i -> if (i in queue.indices) MiniPlayer.show(queue, i, poster) } }
    }

    Box(Modifier.fillMaxSize()) {
      Column(Modifier.fillMaxSize()) {
        if (inlineItem != null) {
            InlineVideoPlayer(
                inlineItem,
                Modifier.statusBarsPadding(),
                onFullscreen = { _ -> val i = inlineIndex ?: 0; inlineIndex = null; onPlay(queue, i, poster) },
                onClose = { inlineIndex = null }
            )
        }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(108.dp),
            modifier = Modifier.fillMaxWidth().weight(1f),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(bottom = 40.dp)
        ) {
            if (inlineItem == null) item(span = { GridItemSpan(maxLineSpan) }) {
                DetailHeader(
                    title = prettyTitle(location.title),
                    year = prettyYear(location.title),
                    poster = poster ?: tmdb?.poster,
                    parent = parentTitle,
                    tmdb = tmdb,
                    isSeries = isSeries,
                    isFavorite = isFavorite,
                    downloadable = videos.isNotEmpty() && downloadsEnabled,
                    hasPlay = epVideos.isNotEmpty(),
                    overviewOpen = overviewOpen,
                    onToggleOverview = { overviewOpen = !overviewOpen },
                    onPlay = { MiniPlayer.close(); inlineIndex = 0 },
                    onToggleFavorite = onToggleFavorite,
                    onDownload = {
                        videos.forEach { DownloadQueueManager.enqueue(context, it) }
                        Toast.makeText(context, "${videos.size} videos added to downloads", Toast.LENGTH_SHORT).show()
                    },
                    onTrailer = openTrailer
                )
            }

            if (isSeries && (usesSeasons || epVideos.size > 1)) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    SeriesPicker(
                        seasons = seasonFolders.map { it.name },
                        seasonIdx = seasonIdx,
                        usesSeasons = usesSeasons,
                        episodes = epVideos,
                        loading = usesSeasons && seasonVideos == null,
                        playing = inlineIndex,
                        allOpen = showAllEpisodes,
                        onSeasonClick = { showSeasons = true },
                        onSeasonPick = { seasonIdx = it; inlineIndex = null },
                        stills = stills,
                        fallbackPoster = poster ?: tmdb?.poster,
                        onAll = { showAllEpisodes = !showAllEpisodes },
                        onEpisode = { i -> MiniPlayer.close(); inlineIndex = i }
                    )
                }
            }
            if (loading) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Box(Modifier.fillMaxWidth().padding(30.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = TvAccent) }
                }
            } else if (error.isNotBlank() && entries.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text("Error: $error", color = Color(0xFFFF8A9A), fontSize = 13.sp, modifier = Modifier.padding(16.dp))
                }
            } else if (entries.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) { Text("Nothing here", color = TvMuted, modifier = Modifier.padding(16.dp)) }
            }

            if ((epVideos.size > 1 && showAllEpisodes) || (epVideos.size == 1 && (folders.isEmpty() || usesSeasons))) {
                item(span = { GridItemSpan(maxLineSpan) }) { MRowTitle(if (epVideos.size > 1) "Episodes (${epVideos.size})" else "Video files") }
                epVideos.forEachIndexed { i, v ->
                    item(span = { GridItemSpan(maxLineSpan) }, key = "v" + v.url) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(TvCard)
                                .clickable { MiniPlayer.close(); inlineIndex = i }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val done = WatchedStore.isWatched(context, v.url) && wv >= 0
                            Box(Modifier.size(38.dp).clip(CircleShape).background(if (done) TvAccent else TvAccent.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                                Text(if (done) "✓" else "${i + 1}", color = if (done) Color.White else TvAccent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(v.name, color = TvText, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    QualityBadges(v.name)
                                    Spacer(Modifier.width(6.dp))
                                    FileSizeText(v.url)
                                }
                                ResumeProgressBar(v.url, Modifier.padding(top = 4.dp))
                            }
                            if (downloadsEnabled) {
                                Icon(
                                    Icons.Filled.Download, "Download", tint = TvMuted,
                                    modifier = Modifier.size(34.dp).clip(CircleShape).clickable {
                                        DownloadQueueManager.enqueue(context, v)
                                        Toast.makeText(context, "Added to downloads", Toast.LENGTH_SHORT).show()
                                    }.padding(6.dp)
                                )
                            }
                            Icon(Icons.Filled.PlayArrow, null, tint = Color.White, modifier = Modifier.size(22.dp))
                        }
                    }
                }
            }

            if (videos.isNotEmpty() || folders.size in 1..3) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    AlsoOnServers(location.title, location.url) { hit -> onOpenFolder(MediaEntry(name = hit.title, url = hit.url, isFolder = true, isVideo = false, isImage = false)) }
                }
            }
            if (folders.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) { MRowTitle(if (videos.isEmpty()) "All (${folders.count { !it.name.startsWith("»") }})" else "More") }
                if (folders.size > 3) item(span = { GridItemSpan(maxLineSpan) }) { SortChips(sortMode, hideWatched, { sortMode = it }, { hideWatched = it }) }
                items(folders, key = { "f" + it.url }) { f ->
                    Box(Modifier.padding(horizontal = 4.dp)) {
                        TvPosterCard(f.name, f.url, null, if (looksLikeSeries(location.title, f.name)) "SERIES" else "MOVIE") { onOpenFolder(f) }
                    }
                }
            }
        }
      }

        if (showSeasons) {
            SeasonSheet(seasonFolders.map { it.name }, seasonIdx, onPick = { seasonIdx = it; showSeasons = false; inlineIndex = null }, onDismiss = { showSeasons = false })
        }

        // ভাসমান Back বাটন
        Box(
            Modifier
                .statusBarsPadding()
                .padding(12.dp)
                .size(40.dp)
                .clip(CircleShape)
                .background(Color.White)
                .clickable { onBack() },
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Filled.ArrowBack, "Back", tint = Color(0xFF111111)) }
    }
}

/* ---------- ডিটেইল হেডার: পোস্টার + শিরোনাম + রেটিং + ক্যাটাগরি + জনরা + প্লে + বিবরণ + ট্রেইলার ---------- */
@Composable
private fun DetailHeader(
    title: String,
    year: String,
    poster: String?,
    parent: String,
    tmdb: TmdbInfo?,
    isSeries: Boolean,
    isFavorite: Boolean,
    downloadable: Boolean,
    hasPlay: Boolean,
    overviewOpen: Boolean,
    onToggleOverview: () -> Unit,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDownload: () -> Unit,
    onTrailer: (String) -> Unit
) {
    Column(Modifier.fillMaxWidth().statusBarsPadding().padding(start = 16.dp, end = 16.dp, top = 64.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                Modifier.width(128.dp).aspectRatio(2f / 3f).clip(RoundedCornerShape(10.dp)).background(TvCard),
                contentAlignment = Alignment.Center
            ) {
                if (poster != null) NetworkPoster(poster, Modifier.fillMaxSize())
                else Icon(Icons.Filled.Movie, null, tint = TvMuted, modifier = Modifier.size(36.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f).padding(top = 4.dp)) {
                Text(title, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, lineHeight = 26.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
                if (tmdb != null && tmdb.rating > 0) {
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("(" + String.format(Locale.US, "%.1f", tmdb.rating) + ")", color = Color(0xFFFFC107), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Spacer(Modifier.width(6.dp))
                        val filled = Math.round(tmdb.rating / 2.0).toInt().coerceIn(0, 5)
                        repeat(5) { i ->
                            Icon(
                                if (i < filled) Icons.Filled.Star else Icons.Filled.StarBorder, null,
                                tint = Color(0xFFFFC107), modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
                if (parent.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.FolderOpen, null, tint = FilterMint, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(parent, color = FilterMint, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                val meta = listOf(year, if (isSeries) "Series" else "Movie").filter { it.isNotBlank() }.joinToString("  •  ")
                if (meta.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(meta, color = TvMuted, fontSize = 12.sp)
                }
            }
        }

        if (tmdb != null && tmdb.genres.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(tmdb.genres.take(5)) { g ->
                    Text(
                        g, color = Color.White, fontSize = 13.sp,
                        modifier = Modifier.border(1.dp, Color.White.copy(alpha = 0.5f), RoundedCornerShape(20.dp)).padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF3A3A40)).clickable { onToggleFavorite() },
                contentAlignment = Alignment.Center
            ) {
                Icon(if (isFavorite) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder, "My List", tint = Color.White)
            }
            if (hasPlay) {
                Row(
                    Modifier.weight(1f).height(52.dp).clip(RoundedCornerShape(12.dp)).background(FilterRed).clickable { onPlay() },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.PlayArrow, null, tint = Color.White)
                    Spacer(Modifier.width(6.dp))
                    Text("PLAY", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
            if (downloadable) {
                Box(
                    Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF3A3A40)).clickable { onDownload() },
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Filled.Download, "Download", tint = Color.White) }
            }
        }

        if (tmdb != null && tmdb.overview.isNotBlank()) {
            Spacer(Modifier.height(14.dp))
            Text(
                tmdb.overview,
                color = TvText.copy(alpha = 0.88f), fontSize = 14.sp, lineHeight = 20.sp,
                maxLines = if (overviewOpen) Int.MAX_VALUE else 3, overflow = TextOverflow.Ellipsis
            )
            Row(
                Modifier.fillMaxWidth().clickable { onToggleOverview() }.padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(if (overviewOpen) Icons.Filled.ArrowUpward else Icons.Filled.ArrowDownward, null, tint = TvMuted, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (overviewOpen) "Less" else "More", color = TvMuted, fontSize = 14.sp)
            }
        }

        val trailer = tmdb?.trailerKey
        if (trailer != null) {
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.PlayCircle, null, tint = Color.White, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text("Trailers", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(8.dp))
            Box(
                Modifier.width(200.dp).aspectRatio(16f / 9f).clip(RoundedCornerShape(12.dp)).background(TvCard).clickable { onTrailer(trailer) }
            ) {
                NetworkPoster("https://img.youtube.com/vi/$trailer/hqdefault.jpg", Modifier.fillMaxSize())
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.25f)))
                Icon(Icons.Filled.PlayArrow, null, tint = Color.White, modifier = Modifier.align(Alignment.Center).size(40.dp))
                Text("Trailer", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.BottomStart).padding(8.dp))
            }
        }
        Spacer(Modifier.height(18.dp))
    }
}

@Composable
private fun DetailAction(icon: ImageVector, label: String, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier.clip(RoundedCornerShape(12.dp)).background(TvCard).border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
            .clickable { onClick() }.padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}


/* ---------- ছোট সাহায্যকারী ---------- */
internal fun searchScope(allServers: Boolean): List<Category> =
    if (!allServers) categories
    else servers.flatMap { s -> s.categories.filterNot { isWebOnlySite(it.url) }.map { it.copy(name = "${s.name} · ${it.name}") } }

@Composable
internal fun ResumeProgressBar(url: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val p = remember(url) { ResumeStore.progress(context, url) } ?: return
    Box(modifier.fillMaxWidth().height(4.dp).background(Color.White.copy(alpha = 0.25f))) {
        Box(Modifier.fillMaxWidth(p.first).height(4.dp).background(TvAccent))
    }
}

@Composable
internal fun ResumeRemainingText(url: String) {
    val context = LocalContext.current
    val p = remember(url) { ResumeStore.progress(context, url) } ?: return
    Text("${p.second} min left", color = TvMuted, fontSize = 11.sp)
}

private fun Modifier.verticalScrollSafe(): Modifier = composed {
    this.verticalScroll(rememberScrollState())
}


/* ---------------- Series picker (MovieBox style) ---------------- */
internal object SeasonUi {
    private val seasonRe = Regex("(?i)(?:^|[^a-z])(?:season|seasons|s)\\s*[-_.]?\\s*0*(\\d{1,2})(?![0-9])(?!\\s*e\\d)")
    private val epRe = listOf(
        Regex("(?i)s\\d{1,2}\\s*[-_. ]?\\s*e(?:p)?\\s*0*(\\d{1,3})"),
        Regex("(?i)(?:episode|ep|e)\\s*[-_.]?\\s*0*(\\d{1,3})(?![0-9])"),
        Regex("(?i)\\b(\\d{1,3})x0*(\\d{1,3})\\b")
    )
    fun seasonNo(name: String): Int? {
        val n = name.substringBeforeLast(".")
        if (!Regex("(?i)season|^s\\d|[^a-z]s\\d").containsMatchIn(n)) return null
        if (Regex("(?i)s\\d{1,2}\\s*e\\d").containsMatchIn(n)) return null   // that's an episode file
        return seasonRe.find(n)?.groupValues?.get(1)?.toIntOrNull()
    }
    fun episodeNo(name: String): Int? {
        val n = name.substringBeforeLast(".")
        epRe[0].find(n)?.let { return it.groupValues[1].toIntOrNull() }
        epRe[2].find(n)?.let { return it.groupValues[2].toIntOrNull() }
        epRe[1].find(n)?.let { return it.groupValues[1].toIntOrNull() }
        return null
    }
}

@Composable
private fun SeriesPicker(
    seasons: List<String>,
    seasonIdx: Int,
    usesSeasons: Boolean,
    episodes: List<MediaEntry>,
    loading: Boolean,
    playing: Int?,
    allOpen: Boolean,
    onSeasonClick: () -> Unit,
    onSeasonPick: (Int) -> Unit = {},
    stills: Map<String, String> = emptyMap(),
    fallbackPoster: String? = null,
    onAll: () -> Unit,
    onEpisode: (Int) -> Unit
) {
    val context = LocalContext.current
    val wv = WatchedStore.version
    Column(Modifier.fillMaxWidth().padding(top = 14.dp)) {
        // ── Season tabs (MovieBox style: উপরে সারি, নির্বাচিতটার নিচে সবুজ দাগ) ──
        if (usesSeasons && seasons.size > 1) {
            LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                itemsIndexed(seasons) { i, name ->
                    val sel = i == seasonIdx
                    val label = SeasonUi.seasonNo(name)?.let { "SEASON %d".format(it) } ?: name.uppercase()
                    Column(Modifier.clickable { onSeasonPick(i) }, horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(label, color = if (sel) TvText else TvMuted, fontSize = 13.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium)
                        Spacer(Modifier.height(6.dp))
                        Box(Modifier.width(if (sel) 56.dp else 0.dp).height(3.dp).clip(RoundedCornerShape(2.dp)).background(if (sel) TvAccent else Color.Transparent))
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        } else if (usesSeasons && seasons.isNotEmpty()) {
            Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.clip(RoundedCornerShape(8.dp)).background(TvCard)
                        .clickable { onSeasonClick() }.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(SeasonUi.seasonNo(seasons[seasonIdx])?.let { "SEASON %d".format(it) } ?: seasons[seasonIdx], color = TvText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        if (loading) {
            Box(Modifier.fillMaxWidth().height(44.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = TvAccent, strokeWidth = 2.dp, modifier = Modifier.size(22.dp)) }
        } else if (episodes.isEmpty()) {
            Text("No episodes found in this season", color = TvMuted, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 16.dp))
        } else {
            val seasonNo = seasons.getOrNull(seasonIdx)?.let { SeasonUi.seasonNo(it) } ?: 1
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                episodes.forEachIndexed { i, e ->
                    val no = SeasonUi.episodeNo(e.name) ?: (i + 1)
                    val isPlaying = playing == i
                    val watchedNow = wv >= 0 && WatchedStore.isWatched(context, e.url)
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                            .background(if (isPlaying) TvAccent.copy(alpha = 0.14f) else TvCard)
                            .clickable { onEpisode(i) }
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.size(width = 120.dp, height = 68.dp).clip(RoundedCornerShape(8.dp)).background(TvBg.copy(alpha = 0.6f)), contentAlignment = Alignment.Center) {
                            val thumb = stills[e.url] ?: fallbackPoster
                            if (thumb != null) NetworkPoster(thumb, Modifier.fillMaxSize())
                            else Text("%02d".format(no), color = TvMuted, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                episodeTitle(e.name, no),
                                color = if (watchedNow && !isPlaying) TvMuted else TvText,
                                fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                                maxLines = 2, overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                EpPill("S%02d".format(seasonNo))
                                Spacer(Modifier.width(6.dp))
                                EpPill("E%02d".format(no), accent = true)
                            }
                        }
                        Icon(
                            if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, "Play",
                            tint = if (isPlaying) TvAccent else TvText, modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
        }
    }
}

/** এপিসোডের ফাইলের নাম থেকে S/E অংশ বাদ দিয়ে শুধু শিরোনাম */
internal fun episodeTitle(fileName: String, no: Int): String {
    val base = fileName.substringBeforeLast(".")
        .replace(Regex("(?i)s\\d{1,2}\\s*[-_. ]?\\s*e(?:p)?\\s*\\d{1,3}"), " ")
        .replace(Regex("(?i)\\b(?:episode|ep)\\s*\\d{1,3}\\b"), " ")
        .replace(Regex("[._]+"), " ")
        .replace(Regex("\\s+"), " ")
        .trim(' ', '-')
    return base.ifBlank { "Episode %02d".format(no) }
}

@Composable
private fun EpPill(text: String, accent: Boolean = false) {
    Row(
        Modifier.clip(RoundedCornerShape(6.dp))
            .border(1.dp, if (accent) TvAccent else Color.White.copy(alpha = 0.2f), RoundedCornerShape(6.dp))
            .padding(horizontal = 7.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text, color = if (accent) TvAccent else TvMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun EpChip(label: String, selected: Boolean, watched: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(width = 50.dp, height = 40.dp).clip(RoundedCornerShape(8.dp))
            .background(if (selected) TvAccent.copy(alpha = 0.22f) else TvCard)
            .border(1.dp, if (selected) TvAccent else Color.Transparent, RoundedCornerShape(8.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = if (selected) TvAccent else if (watched) TvMuted else TvText, fontSize = 13.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
        if (watched && !selected) Box(Modifier.align(Alignment.TopEnd).padding(4.dp).size(5.dp).clip(CircleShape).background(TvAccent))
    }
}

@Composable
private fun SeasonSheet(seasons: List<String>, selected: Int, onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f)).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onDismiss() }) {
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)).background(TvPanel)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .navigationBarsPadding().padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${seasons.size} seasons", color = TvText, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Icon(Icons.Filled.Close, "Close", tint = TvMuted, modifier = Modifier.size(32.dp).clip(CircleShape).clickable { onDismiss() }.padding(4.dp))
            }
            Spacer(Modifier.height(12.dp))
            Column(Modifier.heightIn(max = 420.dp).verticalScrollSafe(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                seasons.forEachIndexed { i, s ->
                    val sel = i == selected
                    Box(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                            .background(if (sel) TvAccent.copy(alpha = 0.22f) else TvCard)
                            .border(1.dp, if (sel) TvAccent else Color.Transparent, RoundedCornerShape(10.dp))
                            .clickable { onPick(i) }.padding(vertical = 13.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(SeasonUi.seasonNo(s)?.let { "Season %02d".format(it) } ?: s, color = if (sel) TvAccent else TvText, fontSize = 14.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium)
                    }
                }
            }
        }
    }
}
