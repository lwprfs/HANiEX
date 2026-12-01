package com.yenaly.han1meviewer.SitesHub.Blinkgirl.data.parser

import com.yenaly.han1meviewer.SitesHub.Blinkgirl.common.BlinkgirlConstants
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.data.model.BlinkgirlAlbumPage
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.data.model.BlinkgirlCategory
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.data.model.BlinkgirlLink
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.data.model.BlinkgirlListPage
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.data.model.BlinkgirlPhoto
import com.yenaly.han1meviewer.logic.model.HanimeInfo
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

object BlinkgirlParser {

    private val PHOTO_COUNT = Regex("""(?<![\dA-Za-z])(\d+)\s*P(?![A-Za-z])""", RegexOption.IGNORE_CASE)
    private val IMAGE_EXT = Regex("""\.(jpe?g|png|webp|gif|avif)(\?|$)""", RegexOption.IGNORE_CASE)
    private val SITE_SUFFIX = Regex("""\s*[-–|]\s*blinkgirl\.com\s*$""", RegexOption.IGNORE_CASE)

    fun cleanTitle(raw: String): String =
        raw.replace('\u00A0', ' ').replace(SITE_SUFFIX, "").trim()

    fun photoCountOf(title: String): Int? =
        PHOTO_COUNT.findAll(title).lastOrNull()?.groupValues?.get(1)?.toIntOrNull()

    fun countLabelOf(title: String): String? = photoCountOf(title)?.let { "$it photos" }

    fun parseListPage(html: String): BlinkgirlListPage {
        val doc = Jsoup.parse(html, BlinkgirlConstants.BASE_URL + "/")
        val items = parseCards(doc)
        val heading = doc.selectFirst("h1.td-page-title, h1.tdb-title-text, h1")
            ?.text()?.trim()?.takeIf { it.isNotBlank() }
        return BlinkgirlListPage(items = items, nextUrl = nextPageUrl(doc), heading = heading)
    }

    private fun parseCards(root: Element): List<HanimeInfo> =
        root.select("div.td_module_wrap").mapNotNull(::parseCard).distinctBy { it.videoCode }

    private fun nextPageUrl(doc: Document): String? {
        val link = doc.selectFirst(".page-nav a[aria-label=next-page][href]")
            ?: doc.selectFirst("a[rel=next][href]")
            ?: return null
        val href = link.absUrl("href")
        return href.takeIf { it.isNotBlank() && !it.endsWith("#") }
    }

    private fun parseCard(el: Element): HanimeInfo? {
        val link = el.selectFirst("h3 a[href]")
            ?: el.selectFirst("a.td-image-wrap[href]")
            ?: el.selectFirst("a[href]")
            ?: return null
        val href = link.absUrl("href")
        if (!BlinkgirlConstants.isSiteHost(hostOf(href))) return null
        val code = BlinkgirlConstants.albumCodeFromUrl(href) ?: return null
        val title = cleanTitle(
            listOf(link.text(), link.attr("title"), el.selectFirst("a.td-image-wrap")?.attr("title"))
                .firstOrNull { !it.isNullOrBlank() }.orEmpty()
        )
        if (title.isBlank()) return null
        val cover = coverOf(el)
        return HanimeInfo(
            title = title,
            coverUrl = cover,
            videoCode = code,
            duration = countLabelOf(title),
            genre = null,
            itemType = HanimeInfo.NORMAL,
        )
    }

    private val BG_URL = Regex("""url\(\s*['"]?([^'")]+)['"]?\s*\)""")

    private fun coverOf(el: Element): String {
        el.selectFirst("[data-img-url]")?.attr("data-img-url")?.trim()
            ?.takeIf { it.isNotBlank() && !it.startsWith("data:") }
            ?.let { return resolve(el, it) }
        for (img in el.select("img")) {
            val u = listOf("data-src", "data-lazy-src", "src").map { img.absUrl(it) }
                .firstOrNull { it.isNotBlank() && !it.startsWith("data:") }
            if (u != null) return u
        }
        for (e in el.select("[style*=background]")) {
            val m = BG_URL.find(e.attr("style")) ?: continue
            val raw = m.groupValues[1]
            if (!raw.startsWith("data:")) return resolve(el, raw)
        }
        return ""
    }

    private fun resolve(el: Element, raw: String): String =
        runCatching { java.net.URI(el.baseUri()).resolve(raw).toString() }.getOrDefault(raw)

    fun parseAlbum(html: String, code: String): BlinkgirlAlbumPage? {
        val doc = Jsoup.parse(html, BlinkgirlConstants.BASE_URL + "/")
        val rawTitle = doc.selectFirst("h1.tdb-title-text, h1.entry-title, h1")?.text()
            ?.takeIf { it.isNotBlank() }
            ?: doc.selectFirst("meta[property=og:title]")?.attr("content")
            ?: doc.title()
        val title = cleanTitle(rawTitle)
        if (title.isBlank()) return null

        val scope = doc.selectFirst(".tdb_single_content") ?: doc.body()
        val photos = parsePhotos(scope).ifEmpty { parsePhotos(doc.body()) }
        if (photos.isEmpty()) return null

        val categories = doc.select(".tdb-category a.tdb-entry-category[href]")
            .map { BlinkgirlLink(it.text().trim(), it.absUrl("href")) }
            .filter { it.title.isNotBlank() }
            .distinctBy { it.url }

        val related = parseCards(doc.body()).filter { it.videoCode != code }

        val og = doc.selectFirst("meta[property=og:image]")?.attr("content").orEmpty()
        return BlinkgirlAlbumPage(
            code = code,
            title = title,
            pageUrl = BlinkgirlConstants.albumUrl(code),
            coverUrl = og.ifBlank { photos.first().url },
            photoCount = photoCountOf(title),
            photos = photos,
            categories = categories,
            related = related,
        )
    }

    private fun parsePhotos(scope: Element): List<BlinkgirlPhoto> {
        val urls = scope.select("figure.wp-block-image").mapNotNull { fig ->
            val href = fig.selectFirst("a[href]")?.absUrl("href").orEmpty()
            if (href.isNotBlank() && IMAGE_EXT.containsMatchIn(href)) return@mapNotNull href
            val img = fig.selectFirst("img") ?: return@mapNotNull null
            listOf("data-src", "data-lazy-src", "src").map { img.absUrl(it) }
                .firstOrNull { it.isNotBlank() && !it.startsWith("data:") }
        }.filter { u ->
            val host = hostOf(u)
            host.isNotBlank() && !BlinkgirlConstants.isAdHost(host) && IMAGE_EXT.containsMatchIn(u)
        }
        return urls.distinct().mapIndexed { i, u -> BlinkgirlPhoto(u, i) }
    }

    fun parseCategories(html: String): List<BlinkgirlCategory> {
        val doc = Jsoup.parse(html, BlinkgirlConstants.BASE_URL + "/")
        val out = LinkedHashMap<String, BlinkgirlCategory>()
        for (a in doc.select("a.td-ct-item[href]")) {
            val url = a.absUrl("href")
            val path = runCatching { java.net.URI(url).path }.getOrNull() ?: continue
            val group = BlinkgirlConstants.groupOfCategoryPath(path) ?: continue
            val name = a.selectFirst(".td-ct-item-name")?.text()?.trim().orEmpty()
            if (name.isBlank()) continue
            val count = a.selectFirst(".td-ct-item-no")?.text()?.trim()?.toIntOrNull() ?: 0
            out.putIfAbsent(url, BlinkgirlCategory(name, count, url, group))
        }
        return out.values.toList()
    }

    private fun hostOf(url: String): String =
        runCatching { java.net.URI(url).host }.getOrNull().orEmpty()
}
