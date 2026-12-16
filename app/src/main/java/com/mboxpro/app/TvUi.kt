package com.mboxpro.app

import androidx.compose.material.icons.filled.CheckCircle
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardDoubleArrowLeft
import androidx.compose.material.icons.filled.KeyboardDoubleArrowRight
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject

/* ============================================================================
   ANDROID TV / বড় স্ক্রিন UI — বাম পাশে সাইডবার, পোস্টার গ্রিড, ডি-প্যাড ফোকাস
   ============================================================================ */

/** App colour themes (phone + TV). Chosen in Settings → Theme. */
internal data class ProTheme(
    val id: String, val label: String,
    val bg: Color, val bg2: Color, val panel: Color, val card: Color,
    val accent: Color, val accent2: Color, val text: Color, val muted: Color
)

internal val proThemes = listOf(
    ProTheme("moviebox", "MovieBox (Green)",
        bg = Color(0xFF0E1013), bg2 = Color(0xFF12161B), panel = Color(0xFF13171D), card = Color(0xFF171B22),
        accent = Color(0xFF08C962), accent2 = Color(0xFF07A850), text = Color(0xFFF4F7F5), muted = Color(0xFF92969E)),
    ProTheme("pink", "MBox Pro (Pink)",
        bg = Color(0xFF0D0A12), bg2 = Color(0xFF1A0F1C), panel = Color(0xFF15111C), card = Color(0xFF1E1826),
        accent = Color(0xFFFF2E93), accent2 = Color(0xFFB026FF), text = Color(0xFFF4F1F8), muted = Color(0xFF9C94AA)),
    ProTheme("cinema_red", "Cinema Red",
        bg = Color(0xFF0B0B0B), bg2 = Color(0xFF141414), panel = Color(0xFF121212), card = Color(0xFF1C1C1C),
        accent = Color(0xFFE50914), accent2 = Color(0xFFB20710), text = Color(0xFFF5F5F5), muted = Color(0xFF9E9E9E)),
    ProTheme("ocean_blue", "Ocean Blue",
        bg = Color(0xFF0A111E), bg2 = Color(0xFF0F1A2E), panel = Color(0xFF0E1726), card = Color(0xFF16213A),
        accent = Color(0xFF3B82F6), accent2 = Color(0xFF06B6D4), text = Color(0xFFF1F5FB), muted = Color(0xFF8B9AB4))
)

/** Theme picker used in Settings and Me: preview cards, 2 per row. */
@Composable
internal fun ThemePickerGrid(onPick: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        proThemes.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { t ->
                    val sel = t.id == proThemeId
                    Column(
                        Modifier.weight(1f).tvClickable(RoundedCornerShape(14.dp), 1.03f) { onPick(t.id) }
                            .background(t.bg)
                            .border(2.dp, if (sel) t.accent else Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                            .padding(10.dp)
                    ) {
                        // mini preview: a card + accent button
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(width = 22.dp, height = 30.dp).clip(RoundedCornerShape(4.dp)).background(t.card))
                            Spacer(Modifier.width(6.dp))
                            Column {
                                Box(Modifier.size(width = 46.dp, height = 6.dp).clip(RoundedCornerShape(3.dp)).background(t.text.copy(alpha = 0.85f)))
                                Spacer(Modifier.height(4.dp))
                                Box(Modifier.size(width = 30.dp, height = 10.dp).clip(RoundedCornerShape(5.dp)).background(Brush.linearGradient(listOf(t.accent, t.accent2))))
                            }
                            Spacer(Modifier.weight(1f))
                            if (sel) Icon(Icons.Filled.CheckCircle, null, tint = t.accent, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(t.label.substringBefore(" ("), color = t.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

internal var proThemeId by mutableStateOf("moviebox")
private val pt: ProTheme get() = proThemes.firstOrNull { it.id == proThemeId } ?: proThemes.first()

internal val TvBg: Color get() = pt.bg
internal val TvBg2: Color get() = pt.bg2
internal val TvPanel: Color get() = pt.panel
internal val TvCard: Color get() = pt.card
internal val TvAccent: Color get() = pt.accent
internal val TvAccent2: Color get() = pt.accent2
internal val TvText: Color get() = pt.text
internal val TvMuted: Color get() = pt.muted

private enum class TvSection(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Filled.Home),
    SEARCH("Search", Icons.Filled.Search),
    EXPLORE("Explore", Icons.Filled.Explore),
    MOVIES("Movies", Icons.Filled.Movie),
    SERIES("TV Series", Icons.Filled.Tv),
    WATCHLIST("Watchlist", Icons.Filled.Bookmark),
    SURPRISE("Surprise Me", Icons.Filled.Casino),
    SERVERS("Servers", Icons.Filled.Dns),
    REMOTE("Phone → TV", Icons.Filled.QrCode2),
    DOWNLOADS("Downloads", Icons.Filled.Download),
    SETTINGS("Settings", Icons.Filled.Settings)
}

/** ফোকাস হলে বড় হয় + গোলাপি বর্ডার (রিমোট দিয়ে চলার জন্য) */
internal fun Modifier.tvClickable(
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(12.dp),
    focusScale: Float = 1.05f,
    onClick: () -> Unit
): Modifier = composed {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val scale by animateFloatAsState(if (focused) focusScale else 1f, label = "tvScale")
    this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .border(if (focused) 3.dp else 0.dp, if (focused) TvAccent else Color.Transparent, shape)
        .clip(shape)
        .clickable(interactionSource = interaction, indication = null, onClick = onClick)
}

internal val yearRegex = Regex("(19|20)\\d{2}")

internal fun displayTitle(name: String): String =
    name.replace(Regex("[\\[(]\\s*(19|20)\\d{2}\\s*[)\\]]"), "").replace(Regex("\\s{2,}"), " ").trim().ifBlank { name }

internal fun yearOf(name: String): String = yearRegex.findAll(name).lastOrNull()?.value.orEmpty()

internal fun looksLikeSeries(vararg texts: String): Boolean = texts.any {
    val t = it.lowercase()
    t.contains("series") || t.contains("tv") || t.contains("show") || t.contains("drama") || t.contains("anime") ||
        t.contains("season") || t.contains("/tv/") || t.contains("/series/")
}

internal fun saveRecList(context: Context, key: String, list: List<Recommendation>) {
    val array = JSONArray()
    list.forEach { item ->
        array.put(
            JSONObject().put("title", item.title).put("url", item.url)
                .put("poster", item.poster ?: "").put("subtitle", item.subtitle).put("score", item.score)
        )
    }
    context.getSharedPreferences("mboxpro_settings", Context.MODE_PRIVATE).edit().putString(key, array.toString()).apply()
}

@Composable
fun TvMBoxApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("mboxpro_settings", Context.MODE_PRIVATE) }

    var section by remember { mutableStateOf(TvSection.HOME) }
    var collapsed by remember { mutableStateOf(false) }
    var folderStack by remember { mutableStateOf(emptyList<FolderLocation>()) }
    var playQueue by remember { mutableStateOf(emptyList<PlayItem>()) }
    var playIndex by remember { mutableStateOf(0) }
    var webPageUrl by remember { mutableStateOf<String?>(null) }
    var siteWarmupUrl by remember { mutableStateOf<String?>(null) }
    var recommendations by remember { mutableStateOf(emptyList<Recommendation>()) }
    var recLoading by remember { mutableStateOf(true) }
    var favorites by remember(currentProfile) { mutableStateOf(readRecommendationList(prefs.getString(profileKey("saved_items"), "[]"))) }
    var recent by remember(currentProfile) { mutableStateOf(readRecommendationList(prefs.getString(profileKey("recent_items"), "[]"))) }
    var tvOverlay by remember { mutableStateOf<String?>(null) }
    val homeFocus = remember { FocusRequester() }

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

    LaunchedEffect(Unit) {
        delay(300)
        try { homeFocus.requestFocus() } catch (_: Exception) { }
    }
    LaunchedEffect(currentProfile) { NewEpisodes.check(context, favorites) }

    fun play(queue: List<PlayItem>, index: Int, poster: String?) {
        if (queue.isEmpty()) return
        val item = queue[index.coerceIn(0, queue.lastIndex)]
        recent = (listOf(Recommendation(item.title, item.url, poster, "Continue Watching")) + recent).distinctBy { it.url }.take(20)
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
        val loc = FolderLocation(title, url, poster ?: InternalStorageStore.getMappedPoster(context, url))
        folderStack = if (fresh) listOf(loc) else folderStack + loc
    }


    LaunchedEffect(pendingPlay) {
        pendingPlay?.let { play(listOf(it), 0, null); pendingPlay = null }
    }

    fun switchServer(server: MediaServer) {
        if (server.id == selectedServerId) return
        selectedServerId = server.id
        prefs.edit().putString("selected_server", server.id).apply()
        folderStack = emptyList()
        section = TvSection.HOME
        Toast.makeText(context, "Server: ${server.name}", Toast.LENGTH_SHORT).show()
    }

    fun categoryFor(series: Boolean): Category? =
        categories.firstOrNull { looksLikeSeries(it.name) == series && !isWebOnlySite(it.url) }

    fun select(s: TvSection) {
        folderStack = emptyList()
        when (s) {
            TvSection.MOVIES -> categoryFor(false)?.let { openFolder(it.name, it.url, fresh = true) }
            TvSection.SERIES -> categoryFor(true)?.let { openFolder(it.name, it.url, fresh = true) }
                ?: Toast.makeText(context, "This server has no separate TV Series category", Toast.LENGTH_SHORT).show()
            TvSection.SURPRISE -> {
                val pool = (recommendations + favorites).distinctBy { it.url }
                if (pool.isNotEmpty()) {
                    val pick = pool.random()
                    openFolder(pick.title, pick.url, pick.poster, fresh = true)
                } else Toast.makeText(context, "Nothing loaded yet", Toast.LENGTH_SHORT).show()
            }
            else -> Unit
        }
        section = s
    }

    ExitConfirmHandler(enabled = !(playQueue.isNotEmpty() || webPageUrl != null || tvOverlay != null || folderStack.isNotEmpty() || section != TvSection.HOME))
    BackHandler(enabled = playQueue.isNotEmpty() || webPageUrl != null || tvOverlay != null || folderStack.isNotEmpty() || section != TvSection.HOME) {
        when {
            playQueue.isNotEmpty() -> playQueue = emptyList()
            webPageUrl != null -> webPageUrl = null
            tvOverlay != null -> tvOverlay = null
            folderStack.isNotEmpty() -> folderStack = folderStack.dropLast(1)
            else -> section = TvSection.HOME
        }
    }

    Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(TvBg, TvBg2, TvBg)))) {
        when {
            playQueue.isNotEmpty() -> MxPlayerScreen(playQueue, playIndex) { playQueue = emptyList() }

            webPageUrl != null -> SiteWebScreen(
                webPageUrl!!,
                onPlayMedia = { media, ref -> play(listOf(PlayItem("Stream", media, ref)), 0, null) }
            ) { webPageUrl = null }

            tvOverlay == "DOWNLOADED" -> DownloadedScreen(onBack = { tvOverlay = null }, onPlay = { q, i -> play(q, i, null) })

            else -> Row(Modifier.fillMaxSize()) {
                TvSidebar(
                    current = section,
                    collapsed = collapsed,
                    homeFocus = homeFocus,
                    onSelect = { select(it) },
                    onToggleCollapse = { collapsed = !collapsed }
                )
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    val folder = folderStack.lastOrNull()
                    when {
                        folder != null -> TvFolderScreen(
                            location = folder,
                            isFavorite = favorites.any { it.url == folder.url },
                            onToggleFavorite = {
                                favorites = if (favorites.any { it.url == folder.url }) favorites.filterNot { it.url == folder.url }
                                else favorites + Recommendation(folder.title, folder.url, folder.poster, "Saved Item")
                            },
                            onOpenFolder = { e, poster -> openFolder(e.name, e.url, poster) },
                            onPlay = { queue, i, poster -> play(queue, i, poster) },
                            onPosterFound = { url, poster ->
                                if (folderStack.lastOrNull()?.url == url && folderStack.last().poster == null) {
                                    folderStack = folderStack.dropLast(1) + folderStack.last().copy(poster = poster)
                                }
                            }
                        )

                        section == TvSection.SEARCH -> TvSearchScreen(
                            onOpen = { hit -> openFolder(hit.title, hit.url, hit.poster, fresh = true) },
                            onPlay = { hit -> play(listOf(PlayItem(hit.title, hit.url)), 0, hit.poster) }
                        )

                        section == TvSection.EXPLORE || section == TvSection.MOVIES || section == TvSection.SERIES ->
                            TvExploreScreen(onCategory = { openFolder(it.name, it.url, fresh = true) }, onServer = { switchServer(it) })

                        section == TvSection.SERVERS -> TvExploreScreen(
                            onCategory = { openFolder(it.name, it.url, fresh = true) },
                            onServer = { switchServer(it) },
                            serversFirst = true
                        )

                        section == TvSection.WATCHLIST -> TvGridScreen(
                            title = "Watchlist",
                            items = favorites,
                            empty = "Watchlist is empty. Open any movie and press ♡.",
                            onOpen = { openFolder(it.title, it.url, it.poster, fresh = true) }
                        )

                        section == TvSection.DOWNLOADS -> DownloadQueueScreen(onBack = { section = TvSection.HOME })

                        section == TvSection.REMOTE -> Column(Modifier.fillMaxSize().padding(end = 18.dp)) {
                            TvHeader("Phone → TV", "Send videos from your phone to this TV")
                            TvPhoneRemoteCard()
                        }

                        section == TvSection.SETTINGS -> ProSettingsScreen(
                            onBack = { section = TvSection.HOME },
                            onOpenDownloads = { section = TvSection.DOWNLOADS },
                            onOpenDownloaded = { tvOverlay = "DOWNLOADED" }
                        )

                        else -> TvHomeScreen(
                            isFavorite = { r -> favorites.any { it.url == r.url } },
                            onToggleList = { r ->
                                favorites = if (favorites.any { it.url == r.url }) favorites.filterNot { it.url == r.url }
                                else favorites + r.copy(subtitle = "Saved Item")
                            },
                            recommendations = recommendations,
                            loading = recLoading,
                            recent = recent,
                            onOpen = { openFolder(it.title, it.url, it.poster, fresh = true) },
                            onResume = { play(listOf(PlayItem(it.title, it.url)), 0, it.poster) },
                            onCategory = { openFolder(it.name, it.url, fresh = true) },
                            onServer = { switchServer(it) }
                        )
                    }
                }
            }
        }

        siteWarmupUrl?.let { HiddenSiteWarmup(it) { siteWarmupUrl = null } }
    }
}

/* ---------------- সাইডবার ---------------- */
@Composable
private fun TvSidebar(
    current: TvSection,
    collapsed: Boolean,
    homeFocus: FocusRequester,
    onSelect: (TvSection) -> Unit,
    onToggleCollapse: () -> Unit
) {
    Column(
        Modifier
            .fillMaxHeight()
            .padding(12.dp)
            .width(if (collapsed) 72.dp else 230.dp)
            .animateContentSize()
            .clip(RoundedCornerShape(18.dp))
            .background(TvPanel)
            .padding(vertical = 16.dp, horizontal = 10.dp)
    ) {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(32.dp).clip(RoundedCornerShape(9.dp)).background(Brush.linearGradient(listOf(TvAccent, TvAccent2))),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Filled.PlayArrow, null, tint = Color.White, modifier = Modifier.size(22.dp)) }
            if (!collapsed) {
                Spacer(Modifier.width(10.dp))
                BrandWordmark(height = 20.dp)
            }
        }
        Spacer(Modifier.height(14.dp))
        val groups = listOf(
            null to listOf(TvSection.HOME, TvSection.SEARCH, TvSection.EXPLORE),
            "MEDIA" to listOf(TvSection.MOVIES, TvSection.SERIES, TvSection.WATCHLIST, TvSection.SURPRISE),
            "MORE" to listOf(TvSection.SERVERS, TvSection.REMOTE, TvSection.DOWNLOADS, TvSection.SETTINGS)
        )
        LazyColumn(Modifier.weight(1f)) {
            groups.forEach { (header, list) ->
                if (header != null) item {
                    Text(
                        if (collapsed) "•" else header,
                        color = TvMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 14.dp, top = 16.dp, bottom = 6.dp)
                    )
                }
                items(list) { s ->
                    TvSideItem(
                        section = s,
                        selected = s == current,
                        collapsed = collapsed,
                        modifier = if (s == TvSection.HOME) Modifier.focusRequester(homeFocus) else Modifier,
                        onClick = { onSelect(s) }
                    )
                }
            }
        }
        TvSideRow(
            icon = if (collapsed) Icons.Filled.KeyboardDoubleArrowRight else Icons.Filled.KeyboardDoubleArrowLeft,
            label = "Collapse",
            selected = false,
            collapsed = collapsed,
            onClick = onToggleCollapse
        )
    }
}

@Composable
private fun TvSideItem(section: TvSection, selected: Boolean, collapsed: Boolean, modifier: Modifier, onClick: () -> Unit) {
    TvSideRow(section.icon, section.label, selected, collapsed, modifier, onClick)
}

@Composable
private fun TvSideRow(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    collapsed: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    Row(
        modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
                when {
                    focused -> TvAccent
                    selected -> TvAccent.copy(alpha = 0.18f)
                    else -> Color.Transparent
                }
            )
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (selected && !focused) Box(Modifier.width(3.dp).height(18.dp).clip(RoundedCornerShape(2.dp)).background(TvAccent))
        Icon(icon, label, tint = if (focused) Color.White else if (selected) TvAccent else TvText.copy(alpha = 0.85f), modifier = Modifier.padding(start = 4.dp).size(20.dp))
        if (!collapsed) {
            Spacer(Modifier.width(14.dp))
            Text(label, color = if (focused || selected) Color.White else TvText.copy(alpha = 0.85f), fontSize = 15.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
        }
    }
}

/* ---------------- পোস্টার কার্ড (ছবির মতো: পোস্টার, নিচে TYPE + বছর, নাম) ---------------- */
@Composable
internal fun TvPosterCard(
    title: String,
    url: String,
    poster: String?,
    typeLabel: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    var img by remember(url, poster) { mutableStateOf(poster?.takeIf { it.isNotBlank() } ?: apiPosterHint(url) ?: InternalStorageStore.getMappedPoster(context, url)) }
    LaunchedEffect(url) {
        if (img == null && !url.contains("»")) img = InternalStorageStore.getOrFetchFolderPoster(context, url)
    }
    val isMore = title.startsWith("»")
    Column(modifier) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .tvClickable(RoundedCornerShape(12.dp), onClick = onClick)
                .background(TvCard),
            contentAlignment = Alignment.Center
        ) {
            if (!isMore) LanguageBadge(title, url, Modifier.align(Alignment.TopEnd).zIndex(2f))
            if (isMore) {
                Text("See\nmore  ›", color = TvAccent, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            } else if (img != null) {
                NetworkPoster(img!!, Modifier.fillMaxSize())
                QualityBadges(title, Modifier.align(Alignment.TopStart).padding(6.dp), withLanguage = false)
            } else {
                Column(Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(if (looksLikeSeries(typeLabel)) Icons.Filled.Tv else Icons.Filled.Movie, null, tint = TvAccent.copy(alpha = 0.6f), modifier = Modifier.size(28.dp))
                    Spacer(Modifier.height(8.dp))
                    Text(prettyTitle(title), color = TvText.copy(alpha = 0.8f), fontSize = 13.sp, maxLines = 4, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        if (!isMore) {
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth()) {
                Text(typeLabel, color = TvMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text(prettyYear(title), color = TvMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            Text(prettyTitle(title), color = TvText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun TvHeader(title: String, subtitle: String? = null) {
    Column(Modifier.padding(start = 8.dp, top = 22.dp, bottom = 14.dp)) {
        Text(title, color = TvText, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold)
        if (subtitle != null) Text(subtitle, color = TvMuted, fontSize = 14.sp)
    }
}

@Composable
internal fun TvSectionTitle(text: String) {
    Row(Modifier.padding(start = 8.dp, top = 18.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(4.dp).height(20.dp).clip(RoundedCornerShape(2.dp)).background(TvAccent))
        Spacer(Modifier.width(10.dp))
        Text(text, color = TvText, fontSize = 20.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
internal fun TvChip(label: String, selected: Boolean = false, leading: (@Composable () -> Unit)? = null, onClick: () -> Unit) {
    Row(
        Modifier
            .tvClickable(RoundedCornerShape(22.dp), 1.06f, onClick)
            .background(if (selected) TvAccent else TvCard)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leading != null) { leading(); Spacer(Modifier.width(8.dp)) }
        Text(label, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

/* ---------------- HOME ---------------- */
@Composable
private fun TvHomeScreen(
    isFavorite: (Recommendation) -> Boolean,
    onToggleList: (Recommendation) -> Unit,
    recommendations: List<Recommendation>,
    loading: Boolean,
    recent: List<Recommendation>,
    onOpen: (Recommendation) -> Unit,
    onResume: (Recommendation) -> Unit,
    onCategory: (Category) -> Unit,
    onServer: (MediaServer) -> Unit
) {
    LazyColumn(Modifier.fillMaxSize().padding(end = 18.dp), contentPadding = PaddingValues(bottom = 40.dp)) {
        item { TvServerSwitcher(onServer) }
        if (recommendations.isNotEmpty()) {
            item {
                Box(Modifier.padding(top = 6.dp).clip(RoundedCornerShape(20.dp))) {
                    ProHero(
                        items = recommendations.take(6),
                        height = 380.dp,
                        isFavorite = isFavorite,
                        onPlay = onOpen,
                        onToggleList = onToggleList,
                        tv = true
                    )
                }
            }
        } else {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) { TvHeader("Home", "Server: ${currentServer.name}") }
                }
            }
        }
        if (recent.isNotEmpty()) {
            item { TvSectionTitle("Continue Watching") }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp), contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)) {
                    items(recent.take(15)) { r ->
                        Column(Modifier.width(240.dp)) {
                            Box(
                                Modifier.fillMaxWidth().height(135.dp).tvClickable { onResume(r) }.background(TvCard),
                                contentAlignment = Alignment.Center
                            ) {
                                if (r.poster != null) NetworkPoster(r.poster, Modifier.fillMaxSize())
                                Box(Modifier.size(46.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.55f)), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.PlayArrow, null, tint = Color.White)
                                }
                                ResumeProgressBar(r.url, Modifier.align(Alignment.BottomStart))
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(r.title, color = TvText, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            ResumeRemainingText(r.url)
                        }
                    }
                }
            }
        }
        if (NewEpisodes.items.isNotEmpty()) {
            item { TvSectionTitle("🆕 New episodes") }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp), contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)) {
                    items(NewEpisodes.items.toList()) { r ->
                        TvPosterCard(r.title, r.url, r.poster, r.subtitle, Modifier.width(150.dp)) { NewEpisodes.dismiss(r.url); onOpen(r) }
                    }
                }
            }
        }
        item { TvSectionTitle("Latest Updates") }
        item {
            if (loading && recommendations.isEmpty()) {
                Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(color = TvAccent, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(14.dp))
                    Text("Loading…", color = TvMuted)
                }
            } else if (recommendations.isEmpty()) {
                Text("Nothing found. Try another server.", color = TvMuted, modifier = Modifier.padding(16.dp))
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp), contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)) {
                    items(recommendations.take(40)) { r ->
                        TvPosterCard(
                            title = r.title,
                            url = r.url,
                            poster = r.poster,
                            typeLabel = if (looksLikeSeries(r.subtitle, r.url)) "SERIES" else "MOVIE",
                            modifier = Modifier.width(150.dp)
                        ) { onOpen(r) }
                    }
                }
            }
        }
        // প্রতিটা ক্যাটাগরির আলাদা সারি (স্ক্রিনে এলে তবেই লোড হয়)
        categories.filterNot { isWebOnlySite(it.url) }.forEach { cat ->
            item(key = cat.url) { TvCategoryRow(cat, onCategory, onOpen) }
        }
        categories.filter { isWebOnlySite(it.url) }.takeIf { it.isNotEmpty() }?.let { webCats ->
            item { TvSectionTitle("Web") }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(horizontal = 8.dp)) {
                    items(webCats) { c -> TvChip(c.name) { onCategory(c) } }
                }
            }
        }
    }
}

internal val rowCache = mutableStateMapOf<String, List<MediaEntry>>()

/** Home rows: reload every 30 min while shown (new uploads appear without restarting);
 *  an empty / failed row is retried after 1 min instead of staying "Nothing found". */
internal object RowRefresh {
    private val loadedAt = java.util.concurrent.ConcurrentHashMap<String, Long>()
    private const val FRESH_MS = 30 * 60_000L
    private const val RETRY_MS = 60_000L

    fun clear() = loadedAt.clear()

    private suspend fun load(url: String) {
        val r = scanFolder(url, 15000)
        val list = r.getOrNull().orEmpty()
            .filter { (it.isFolder || it.isVideo) && !it.name.startsWith("»") }
            .sortedByDescending { it.sourceOrder }
            .take(20)
        // keep the old row if a refresh fails
        if (list.isNotEmpty() || rowCache[url].isNullOrEmpty()) rowCache[url] = list
        loadedAt[url] = System.currentTimeMillis()
    }

    suspend fun keepFresh(url: String) {
        while (true) {
            val age = System.currentTimeMillis() - (loadedAt[url] ?: 0L)
            val limit = if (rowCache[url].isNullOrEmpty()) RETRY_MS else FRESH_MS
            if (rowCache[url] == null || age >= limit) load(url)
            val wait = (if (rowCache[url].isNullOrEmpty()) RETRY_MS else FRESH_MS) -
                (System.currentTimeMillis() - (loadedAt[url] ?: 0L))
            kotlinx.coroutines.delay(wait.coerceAtLeast(5_000L))
        }
    }
}

@Composable
private fun TvCategoryRow(cat: Category, onCategory: (Category) -> Unit, onOpen: (Recommendation) -> Unit) {
    val cached = rowCache[cat.url]
    LaunchedEffect(cat.url) { RowRefresh.keepFresh(cat.url) }
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { TvSectionTitle(cat.name) }
            Text(
                "View All ›",
                color = TvAccent,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(end = 8.dp, top = 8.dp).tvClickable(RoundedCornerShape(8.dp)) { onCategory(cat) }.padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }
        when {
            cached == null -> Box(Modifier.height(80.dp).padding(start = 16.dp), contentAlignment = Alignment.CenterStart) {
                CircularProgressIndicator(color = TvAccent, modifier = Modifier.size(24.dp))
            }
            cached.isEmpty() -> Text("Nothing found", color = TvMuted, modifier = Modifier.padding(start = 16.dp, bottom = 8.dp))
            else -> LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp), contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)) {
                items(cached) { e ->
                    TvPosterCard(
                        title = e.name,
                        url = e.url,
                        poster = null,
                        typeLabel = if (looksLikeSeries(cat.name)) "SERIES" else "MOVIE",
                        modifier = Modifier.width(150.dp)
                    ) { onOpen(Recommendation(e.name, e.url, apiPosterHint(e.url), cat.name)) }
                }
            }
        }
    }
}

/* ---------------- SEARCH (ছবির মতো: সার্চ বার + Filters + গ্রিড) ---------------- */
@Composable
private fun TvSearchScreen(onOpen: (SearchHit) -> Unit, onPlay: (SearchHit) -> Unit) {
    var query by remember { mutableStateOf("") }
    var submitted by remember { mutableStateOf("") }
    var results by remember { mutableStateOf(emptyList<SearchHit>()) }
    var loading by remember { mutableStateOf(false) }
    var filter by remember { mutableStateOf("All") }
    var filterMenu by remember { mutableStateOf(false) }
    var allServers by remember { mutableStateOf(false) }
    val fieldFocus = remember { FocusRequester() }
    val voice = rememberVoiceSearch { said -> query = said; submitted = said }

    LaunchedEffect(Unit) {
        delay(200)
        try { fieldFocus.requestFocus() } catch (_: Exception) { }
    }
    LaunchedEffect(query) {
        if (query.trim().length >= 2) {
            delay(700)
            submitted = query.trim()
        }
    }
    LaunchedEffect(submitted, allServers) {
        if (submitted.isNotBlank()) {
            loading = true
            results = try { searchAllCategories(submitted, searchScope(allServers)) } catch (_: Exception) { emptyList() }
            loading = false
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
        columns = GridCells.Adaptive(150.dp),
        modifier = Modifier.fillMaxSize().padding(end = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        contentPadding = PaddingValues(start = 8.dp, end = 8.dp, bottom = 40.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) { TvHeader("Search All Content", "Server: ${currentServer.name}") }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val fieldInteraction = remember { MutableInteractionSource() }
                val fieldFocused by fieldInteraction.collectIsFocusedAsState()
                Row(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(TvCard)
                        .border(2.dp, if (fieldFocused) TvAccent else Color(0xFF2C2436), RoundedCornerShape(12.dp))
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Search, null, tint = TvMuted, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(12.dp))
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        interactionSource = fieldInteraction,
                        textStyle = TextStyle(color = TvText, fontSize = 16.sp),
                        cursorBrush = SolidColor(TvAccent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { submitted = query.trim() }),
                        modifier = Modifier.weight(1f).focusRequester(fieldFocus),
                        decorationBox = { inner ->
                            if (query.isEmpty()) Text("Type a movie or series name…", color = TvMuted, fontSize = 16.sp)
                            inner()
                        }
                    )
                }
                TvChip("🎤 Speak") { voice() }
                TvChip(if (allServers) "🌐 All servers" else "📍 This server", selected = allServers) { allServers = !allServers }
                Box {
                    TvChip("Filters: $filter", leading = { Icon(Icons.Filled.Tune, null, tint = Color.White, modifier = Modifier.size(18.dp)) }) { filterMenu = true }
                    DropdownMenu(expanded = filterMenu, onDismissRequest = { filterMenu = false }, modifier = Modifier.background(TvCard)) {
                        listOf("All", "Movies", "Series").forEach { f ->
                            DropdownMenuItem(text = { Text(f, color = TvText) }, onClick = { filter = f; filterMenu = false })
                        }
                    }
                }
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(Modifier.padding(top = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.width(4.dp).height(20.dp).clip(RoundedCornerShape(2.dp)).background(TvAccent))
                Spacer(Modifier.width(10.dp))
                Text(
                    when {
                        loading -> "Searching…"
                        submitted.isBlank() -> "Type something to search"
                        else -> "Results for “$submitted” (${shown.size})"
                    },
                    color = TvText,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                if (loading) {
                    Spacer(Modifier.width(12.dp))
                    CircularProgressIndicator(color = TvAccent, modifier = Modifier.size(20.dp))
                }
            }
        }
        items(shown, key = { it.url }) { hit ->
            TvPosterCard(
                title = hit.title,
                url = hit.url,
                poster = hit.poster,
                typeLabel = if (hit.isVideo) "VIDEO" else if (looksLikeSeries(hit.subtitle, hit.url)) "SERIES" else "MOVIE"
            ) { if (hit.isVideo) onPlay(hit) else onOpen(hit) }
        }
    }
}

/* ---------------- EXPLORE / SERVERS ---------------- */
@Composable
private fun TvExploreScreen(onCategory: (Category) -> Unit, onServer: (MediaServer) -> Unit, serversFirst: Boolean = false) {
    LaunchedEffect(Unit) { if (ServerStatus.status.isEmpty()) ServerStatus.checkAll() }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(230.dp),
        modifier = Modifier.fillMaxSize().padding(end = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(start = 8.dp, end = 8.dp, bottom = 40.dp)
    ) {
        if (!serversFirst) {
            item(span = { GridItemSpan(maxLineSpan) }) { TvHeader("Explore", "${currentServer.name} — all categories") }
            items(categories, key = { "c" + it.url }) { c -> TvCategoryTile(c) { onCategory(c) } }
        }
        item(span = { GridItemSpan(maxLineSpan) }) { TvHeader(if (serversFirst) "Servers" else "Change server", "Pick any server") }
        items(servers, key = { "s" + it.id }) { s ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(84.dp)
                    .tvClickable { onServer(s) }
                    .background(if (s.id == selectedServerId) TvAccent.copy(alpha = 0.25f) else TvCard)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ServerLogo(s, 42.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(s.name, color = TvText, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${s.categories.size} categories   ", color = TvMuted, fontSize = 12.sp)
                        ServerStatusDot(s.id)
                    }
                }
                if (s.id == selectedServerId) Text("✓", color = TvAccent, fontSize = 20.sp, fontWeight = FontWeight.Black)
            }
        }
        if (serversFirst) {
            item(span = { GridItemSpan(maxLineSpan) }) { TvHeader("Categories", currentServer.name) }
            items(categories, key = { "c" + it.url }) { c -> TvCategoryTile(c) { onCategory(c) } }
        }
    }
}

@Composable
private fun TvCategoryTile(c: Category, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(110.dp)
            .tvClickable(onClick = onClick)
            .background(Brush.linearGradient(listOf(TvAccent.copy(alpha = 0.55f), TvAccent2.copy(alpha = 0.35f), TvCard)))
            .padding(16.dp),
        contentAlignment = Alignment.BottomStart
    ) {
        Icon(
            if (looksLikeSeries(c.name)) Icons.Filled.Tv else Icons.Filled.Movie,
            null,
            tint = Color.White.copy(alpha = 0.35f),
            modifier = Modifier.align(Alignment.TopEnd).size(34.dp)
        )
        Text(c.name, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

/* ---------------- WATCHLIST ইত্যাদি গ্রিড ---------------- */
@Composable
private fun TvGridScreen(title: String, items: List<Recommendation>, empty: String, onOpen: (Recommendation) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(150.dp),
        modifier = Modifier.fillMaxSize().padding(end = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        contentPadding = PaddingValues(start = 8.dp, end = 8.dp, bottom = 40.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) { TvHeader(title) }
        if (items.isEmpty()) item(span = { GridItemSpan(maxLineSpan) }) { Text(empty, color = TvMuted, fontSize = 15.sp, modifier = Modifier.padding(8.dp)) }
        items(items, key = { it.url }) { r ->
            TvPosterCard(r.title, r.url, r.poster, if (looksLikeSeries(r.subtitle, r.url)) "SERIES" else "MOVIE") { onOpen(r) }
        }
    }
}

/* ---------------- ফোল্ডার / মুভি ডিটেইল ---------------- */
@Composable
private fun TvFolderScreen(
    location: FolderLocation,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onOpenFolder: (MediaEntry, String?) -> Unit,
    onPlay: (List<PlayItem>, Int, String?) -> Unit,
    onPosterFound: (String, String) -> Unit
) {
    val context = LocalContext.current
    var entries by remember(location.url) { mutableStateOf(emptyList<MediaEntry>()) }
    var loading by remember(location.url) { mutableStateOf(true) }
    var error by remember(location.url) { mutableStateOf("") }
    val playFocus = remember(location.url) { FocusRequester() }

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
    val folders = sortEntries(entries.filter { it.isFolder }, sortMode)
    val poster = location.poster ?: entries.firstOrNull { it.isImage }?.url
    val queue = videos.map { PlayItem(it.name, it.url) }

    LaunchedEffect(videos.size) {
        if (videos.isNotEmpty()) {
            delay(150)
            try { playFocus.requestFocus() } catch (_: Exception) { }
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(150.dp),
        modifier = Modifier.fillMaxSize().padding(end = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 20.dp, bottom = 40.dp)
    ) {
        if (videos.isNotEmpty()) {
            // মুভি ডিটেইল হেডার
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                    Box(Modifier.width(200.dp).aspectRatio(2f / 3f).clip(RoundedCornerShape(14.dp)).background(TvCard)) {
                        if (poster != null) NetworkPoster(poster, Modifier.fillMaxSize())
                    }
                    Spacer(Modifier.width(28.dp))
                    Column(Modifier.weight(1f)) {
                        Text(prettyTitle(location.title), color = TvText, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            listOf(prettyYear(location.title), if (videos.size > 1) "${videos.size} videos" else "Movie", currentServer.name)
                                .filter { it.isNotBlank() }.joinToString("  •  "),
                            color = TvMuted,
                            fontSize = 14.sp
                        )
                        TmdbInfoBlock(location.title, videos.size > 1 || looksLikeSeries(location.title), tv = true)
                        Spacer(Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                Modifier
                                    .focusRequester(playFocus)
                                    .tvClickable(RoundedCornerShape(26.dp)) { onPlay(queue, 0, poster) }
                                    .background(Brush.linearGradient(listOf(TvAccent, TvAccent2)))
                                    .padding(horizontal = 26.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.PlayArrow, null, tint = Color.White)
                                Spacer(Modifier.width(8.dp))
                                Text("Play", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            }
                            TvChip(
                                if (isFavorite) "In Watchlist" else "Watchlist",
                                selected = isFavorite,
                                leading = { Icon(if (isFavorite) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder, null, tint = Color.White, modifier = Modifier.size(18.dp)) },
                                onClick = onToggleFavorite
                            )
                            if (downloadsEnabled) {
                                TvChip("Download", leading = { Icon(Icons.Filled.Download, null, tint = Color.White, modifier = Modifier.size(18.dp)) }) {
                                    videos.firstOrNull()?.let { DownloadQueueManager.enqueue(context, it) }
                                    Toast.makeText(context, "Added to downloads", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    }
                }
            }
            if (videos.size > 1) {
                item(span = { GridItemSpan(maxLineSpan) }) { TvSectionTitle("Episodes / Videos") }
                videos.forEachIndexed { i, v ->
                    item(span = { GridItemSpan(maxLineSpan) }, key = "v" + v.url) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .tvClickable(RoundedCornerShape(10.dp), 1.02f) { onPlay(queue, i, poster) }
                                .background(TvCard)
                                .padding(horizontal = 16.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(if (WatchedStore.isWatched(context, v.url) && wv >= 0) "✓" else "${i + 1}", color = TvAccent, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.width(36.dp))
                            Text(v.name, color = TvText, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            QualityBadges(v.name, Modifier.padding(horizontal = 8.dp))
                            FileSizeText(v.url)
                            Spacer(Modifier.width(8.dp))
                            Icon(Icons.Filled.PlayArrow, null, tint = TvMuted)
                        }
                    }
                }
            }
        } else {
            item(span = { GridItemSpan(maxLineSpan) }) { TvHeader(prettyTitle(location.title), currentServer.name) }
        }

        if (loading) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(color = TvAccent, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(14.dp))
                    Text("Loading…", color = TvMuted)
                }
            }
        } else if (error.isNotBlank() && entries.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) { Text("Error: $error", color = Color(0xFFFF8A9A), fontSize = 14.sp, modifier = Modifier.padding(8.dp)) }
        } else if (entries.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) { Text("This folder is empty", color = TvMuted, modifier = Modifier.padding(8.dp)) }
        }

        if (videos.isNotEmpty() || folders.size in 1..3) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                AlsoOnServers(location.title, location.url) { hit -> onOpenFolder(MediaEntry(name = hit.title, url = hit.url, isFolder = true, isVideo = false, isImage = false), hit.poster) }
            }
        }
        if (folders.size > 3) {
            item(span = { GridItemSpan(maxLineSpan) }) { SortChips(sortMode, hideWatched, { sortMode = it }, { hideWatched = it }) }
        }
        if (folders.isNotEmpty()) {
            if (videos.isNotEmpty()) item(span = { GridItemSpan(maxLineSpan) }) { TvSectionTitle("More") }
            items(folders, key = { "f" + it.url }) { f ->
                TvPosterCard(
                    title = f.name,
                    url = f.url,
                    poster = null,
                    typeLabel = if (looksLikeSeries(location.title, f.name)) "SERIES" else "MOVIE"
                ) { onOpenFolder(f, apiPosterHint(f.url)) }
            }
        }
    }
}
