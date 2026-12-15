package com.mboxpro.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jsoup.Jsoup
import java.net.URL

/* ============================================================================
   Circle HD (hd.circleftp.net): categories are read from the site's own menu,
   so every genre / language / year link the site shows appears in the app.
   ============================================================================ */
internal var circleHdCategories by mutableStateOf(emptyList<Category>())

internal object CircleHdCategories {
    const val BASE = "http://hd.circleftp.net/"
    private val catPath = Regex("/(genre|genres|category|categories|cat|language|languages|lang|year|years|type|tag|country|quality)s?/", RegexOption.IGNORE_CASE)
    private var lastTry = 0L

    suspend fun load() = withContext(Dispatchers.IO) {
        if (circleHdCategories.isNotEmpty() || System.currentTimeMillis() - lastTry < 5 * 60_000L) return@withContext
        lastTry = System.currentTimeMillis()
        try {
            val doc = Jsoup.connect(BASE).userAgent("Mozilla/5.0").timeout(12000).get()
            val found = LinkedHashMap<String, Category>()
            doc.select("a[href]").forEach { a ->
                val href = a.absUrl("href").substringBefore("#")
                val u = try { URL(href) } catch (_: Exception) { return@forEach }
                if (!u.host.equals("hd.circleftp.net", true)) return@forEach
                if (a.selectFirst("img") != null) return@forEach            // movie card, not a menu item
                val path = u.path
                val isCat = catPath.containsMatchIn(path) ||
                    (a.parents().any { p -> p.tagName() in setOf("nav", "ul", "header") || p.className().contains(Regex("menu|nav|genre|categor", RegexOption.IGNORE_CASE)) } &&
                        path.length > 1 && !path.contains("movie", true) && !path.contains("watch", true))
                if (!isCat) return@forEach
                val name = a.text().trim().replace(Regex("\\s*\\(\\d+\\)$"), "")
                if (name.length !in 2..30 || name.equals("home", true) || name.lowercase() in setOf("next", "prev", "previous", "»", "«")) return@forEach
                if (!found.containsKey(href)) found[href] = Category(name, href)
            }
            if (found.size >= 2) circleHdCategories = listOf(Category("Latest", BASE)) + found.values.toList() + Category("🌐 Website", "$BASE#web")
        } catch (_: Exception) {
        }
    }
}
