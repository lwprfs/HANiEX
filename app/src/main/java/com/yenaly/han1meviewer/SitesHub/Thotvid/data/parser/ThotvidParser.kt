package com.yenaly.han1meviewer.SitesHub.Thotvid.data.parser

import com.yenaly.han1meviewer.SitesHub.Thotvid.common.ThotvidConstants
import com.yenaly.han1meviewer.SitesHub.Thotvid.data.model.ThotvidDetail
import com.yenaly.han1meviewer.SitesHub.Thotvid.data.model.ThotvidEntity
import com.yenaly.han1meviewer.SitesHub.Thotvid.data.model.ThotvidEntityPage
import com.yenaly.han1meviewer.SitesHub.Thotvid.data.model.ThotvidLink
import com.yenaly.han1meviewer.SitesHub.Thotvid.data.model.ThotvidListPage
import com.yenaly.han1meviewer.SitesHub.Thotvid.data.model.ThotvidSource
import com.yenaly.han1meviewer.logic.model.HanimeInfo
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import java.net.URLDecoder
import java.util.Base64

/** Parser for thotvid.com (WordPress "RetroTube" theme + clean-tube-player). */
object ThotvidParser {

    private val SOURCE_SRC = Regex("""<source[^>]+src\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
    private val HEIGHT_IN_URL = Regex("""[_-](\d{3,4})p?\.(?:mp4|m3u8|webm)""", RegexOption.IGNORE_CASE)
    private val SITE_TITLE_SUFFIX = Regex("""\s*[-–|]\s*Thotvid.*$""", RegexOption.IGNORE_CASE)

    private fun pathOf(url: String): String =
        runCatching { java.net.URI(url).path }.getOrNull().orEmpty()

    /** Pager: `ul li a` list with a `current` page and, usually, a trailing "Next" link. */
    private fun nextUrl(doc: Document): String? {
        val pager = doc.selectFirst("div.pagination") ?: return null
        pager.select("a[href]").lastOrNull { it.text().trim().equals("Next", ignoreCase = true) }
            ?.absUrl("href")?.takeIf { it.isNotBlank() }?.let { return it }
        val current = pager.selectFirst("a.current")?.parent() ?: return null
        return current.nextElementSibling()?.selectFirst("a[href]")
            ?.absUrl("href")?.takeIf { it.isNotBlank() }
    }

    private fun Element.coverOf(): String {
        val img = selectFirst("img") ?: return ""
        for (attr in listOf("src", "data-src", "data-original", "data-lazy-src")) {
            val v = img.absUrl(attr)
            if (v.isNotBlank() && !v.startsWith("data:")) return v
        }
        return ""
    }

    private fun Element.cardTitle(link: Element): String =
        link.attr("title").trim()
            .ifBlank { selectFirst("header.entry-header span")?.text().orEmpty().trim() }
            .ifBlank { selectFirst("img")?.attr("alt").orEmpty().trim() }

    /** Cards of the main column only; the sidebar repeats "Latest/Random videos" widgets. */
    private fun mainCards(doc: Document): List<Element> {
        val main = doc.selectFirst("main#main") ?: doc.body()
        return main.select("article.thumb-block")
    }

    fun parseListPage(html: String): ThotvidListPage {
        val doc = Jsoup.parse(html, ThotvidConstants.BASE_URL)
        return ThotvidListPage(
            items = mainCards(doc).mapNotNull(::parseVideoCard).distinctBy { it.videoCode },
            nextUrl = nextUrl(doc),
        )
    }

    internal fun parseVideoCard(el: Element): HanimeInfo? {
        val link = el.selectFirst("a[href]") ?: return null
        val code = ThotvidConstants.codeFromUrl(link.absUrl("href")) ?: return null
        val title = el.cardTitle(link)
        if (title.isBlank()) return null
        return HanimeInfo(
            title = title,
            coverUrl = el.coverOf().ifBlank { el.attr("data-main-thumb") },
            videoCode = code,
            duration = el.selectFirst(".duration")?.text()?.trim()?.ifBlank { null },
            views = el.selectFirst(".views")?.text()?.trim()?.ifBlank { null },
            itemType = HanimeInfo.NORMAL,
            currentArtist = "",
        )
    }

    fun parseEntityPage(html: String, kind: ThotvidConstants.EntityKind): ThotvidEntityPage {
        val doc = Jsoup.parse(html, ThotvidConstants.BASE_URL)
        val items = mainCards(doc).mapNotNull { el ->
            val link = el.selectFirst("a[href]") ?: return@mapNotNull null
            val path = pathOf(link.absUrl("href"))
            if (!kind.itemRegex.matches(path)) return@mapNotNull null
            val title = el.selectFirst(".cat-title, .actor-title")?.text().orEmpty().trim()
                .ifBlank { el.cardTitle(link) }
            if (title.isBlank()) return@mapNotNull null
            ThotvidEntity(title = title, coverUrl = el.coverOf(), path = path, kind = kind)
        }
        return ThotvidEntityPage(items = items.distinctBy { it.path }, nextUrl = nextUrl(doc))
    }

    /** `player-x.php?q=<base64(post_id=..&type=video&tag=<video ...><source src=...>)>` */
    private fun decodePlayerSources(doc: Document): Pair<String, List<String>>? {
        val src = doc.selectFirst("iframe[src*=\"player-x.php\"]")?.absUrl("src")?.takeIf { it.isNotBlank() }
            ?: return null
        val q = src.substringAfter("q=", "").substringBefore('&').takeIf { it.isNotBlank() }
            ?: return null
        // Plain base64; only undo percent-escapes (URLDecoder would turn '+' into a space).
        val raw = q.replace("%3D", "=").replace("%2B", "+").replace("%2F", "/")
        val bytes = runCatching { Base64.getMimeDecoder().decode(raw) }.getOrNull() ?: return null
        val params = String(bytes, Charsets.UTF_8)
        val tag = params.substringAfter("tag=", "").let {
            runCatching { URLDecoder.decode(it, "UTF-8") }.getOrDefault(it)
        }
        val urls = SOURCE_SRC.findAll(tag).map { it.groupValues[1] }.toList()
        return src to urls
    }

    private fun https(url: String): String =
        if (url.startsWith("http://")) "https://" + url.removePrefix("http://") else url

    fun parseDetail(html: String, code: String): ThotvidDetail? {
        val doc = Jsoup.parse(html, ThotvidConstants.BASE_URL)
        val article = doc.selectFirst("main#main article") ?: doc.body()

        val title = article.selectFirst("h1.entry-title")?.text().orEmpty().trim()
            .ifBlank { article.selectFirst("meta[itemprop=name]")?.attr("content").orEmpty().trim() }
            .ifBlank {
                doc.selectFirst("meta[property=og:title]")?.attr("content").orEmpty()
                    .replace(SITE_TITLE_SUFFIX, "").trim()
            }
        if (title.isBlank()) return null

        val player = decodePlayerSources(doc)
        val referer = player?.first ?: (ThotvidConstants.BASE_URL + "/")
        val rawUrls = (player?.second.orEmpty() +
                listOfNotNull(article.selectFirst("meta[itemprop=contentUrl]")?.attr("content")))
            .map { https(it.trim()) }
            .filter { it.startsWith("http") }
            .distinct()
        val sources = rawUrls.map { u ->
            val height = HEIGHT_IN_URL.find(u)?.groupValues?.get(1)?.toIntOrNull() ?: 0
            ThotvidSource(
                label = if (height > 0) "${height}p" else "Default",
                url = u,
                height = height,
                referer = referer,
            )
        }.distinctBy { it.label }

        val cover = article.selectFirst("meta[itemprop=thumbnailUrl]")?.attr("content").orEmpty()
            .ifBlank { doc.selectFirst("meta[property=og:image]")?.absUrl("content").orEmpty() }

        val tagLinks = article.select(".tags-list a[href]")
        fun links(segment: String) = tagLinks
            .filter { pathOf(it.absUrl("href")).startsWith("/$segment/") }
            .map { ThotvidLink(it.text().trim(), it.absUrl("href")) }
            .filter { it.title.isNotBlank() }
            .distinctBy { it.url }

        val related = doc.select("h2.widget-title").firstOrNull {
            it.text().contains("Related", ignoreCase = true)
        }?.parent()?.select("article.thumb-block")?.toList()
            ?: mainCards(doc)
        val relatedItems = related.mapNotNull(::parseVideoCard)
            .filter { it.videoCode != code }
            .distinctBy { it.videoCode }

        return ThotvidDetail(
            code = code,
            title = title,
            coverUrl = cover,
            pageUrl = ThotvidConstants.videoUrl(code),
            date = article.selectFirst("meta[itemprop=uploadDate]")?.attr("content").orEmpty().substringBefore('T'),
            durationSeconds = 0L,
            views = article.selectFirst("#video-views span")?.text().orEmpty().trim(),
            models = links("actor"),
            categories = links("category"),
            tags = links("tag"),
            sources = sources,
            related = relatedItems,
        )
    }
}
