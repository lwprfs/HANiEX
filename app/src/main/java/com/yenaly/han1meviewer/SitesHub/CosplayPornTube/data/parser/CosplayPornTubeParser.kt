package com.yenaly.han1meviewer.SitesHub.CosplayPornTube.data.parser

import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.common.CosplayPornTubeConstants
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.data.model.CosplayPornTubeDetail
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.data.model.CosplayPornTubeLink
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.data.model.CosplayPornTubeListPage
import com.yenaly.han1meviewer.SitesHub.CosplayPornTube.data.model.CosplayPornTubeSource
import com.yenaly.han1meviewer.logic.model.HanimeInfo
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

object CosplayPornTubeParser {

    private val CSS_URL = Regex("""url\(\s*['"]?([^'")]+)['"]?\s*\)""")
    private val ISO_DURATION = Regex("""PT(?:(\d+)H)?(?:(\d+)M)?(?:(\d+)S)?""")
    private val LD_UPLOAD_DATE = Regex(""""uploadDate"\s*:\s*"([^"]+)"""")
    private val LD_DURATION = Regex(""""duration"\s*:\s*"([^"]+)"""")
    private val LD_CONTENT_URL = Regex(""""contentUrl"\s*:\s*"([^"]+)"""")
    private val LD_VIEWS = Regex(""""userInteractionCount"\s*:\s*"?(\d+)"?""")
    private val DIGITS_WITH_COMMAS = Regex("""\d[\d,.]*""")

    private fun nextUrl(doc: Document): String? =
        doc.selectFirst(".loop-nav a.next[href]")?.absUrl("href")?.takeIf { it.isNotBlank() }

    private fun pathOf(url: String): String =
        runCatching { java.net.URI(url).path }.getOrNull().orEmpty()

    private fun resolve(url: String): String {
        if (url.isBlank()) return ""
        if (url.startsWith("http://") || url.startsWith("https://")) return url
        return runCatching { java.net.URI(CosplayPornTubeConstants.BASE_URL + "/").resolve(url).toString() }
            .getOrDefault("")
    }

    private fun Element.coverOf(): String {
        val style = selectFirst(".thumb")?.attr("style").orEmpty()
        CSS_URL.find(style)?.groupValues?.get(1)?.let { return resolve(it.trim()) }
        val img = selectFirst("img") ?: return ""
        for (attr in listOf("src", "data-src", "data-original", "data-lazy-src")) {
            val v = img.absUrl(attr)
            if (v.isNotBlank() && !v.startsWith("data:")) return v
        }
        return ""
    }

    fun parseListPage(html: String): CosplayPornTubeListPage {
        val doc = Jsoup.parse(html, CosplayPornTubeConstants.BASE_URL)
        val cards = doc.select(".mainContentGrid .item").mapNotNull(::parseVideoCard)
        return CosplayPornTubeListPage(
            items = cards.distinctBy { it.videoCode },
            nextUrl = nextUrl(doc),
        )
    }

    /** One `.item` card. Ad cards (external links, no `/video/<slug>/` href) return null. */
    internal fun parseVideoCard(el: Element): HanimeInfo? {
        val link = el.selectFirst("a.clip-link[href]") ?: return null
        if (link.hasClass("external-link")) return null
        val code = CosplayPornTubeConstants.codeFromUrl(link.absUrl("href")) ?: return null
        val title = link.attr("title").trim()
            .ifBlank { link.selectFirst(".title-wrap")?.text().orEmpty().trim() }
        if (title.isBlank()) return null
        return HanimeInfo(
            title = title,
            coverUrl = el.coverOf(),
            videoCode = code,
            duration = el.selectFirst(".video-info")?.text()?.trim()?.ifBlank { null },
            views = el.selectFirst(".views")?.text()?.trim()?.ifBlank { null },
            itemType = HanimeInfo.NORMAL,
            currentArtist = "",
        )
    }

    private fun isoDurationSeconds(value: String?): Long {
        val m = value?.let { ISO_DURATION.find(it) } ?: return 0L
        val h = m.groupValues[1].toLongOrNull() ?: 0L
        val min = m.groupValues[2].toLongOrNull() ?: 0L
        val s = m.groupValues[3].toLongOrNull() ?: 0L
        return h * 3600 + min * 60 + s
    }

    private fun link(a: Element) = CosplayPornTubeLink(a.text().trim(), a.absUrl("href"))

    /**
     * Streams are either a direct MP4 (`<source type="video/mp4">`) or an HLS playlist
     * (`<source type="application/x-mpegURL">`). The page also carries the same URL in the
     * JSON-LD `contentUrl` and in `og:video:url`; duplicates are merged.
     */
    internal fun buildSources(doc: Document, ld: String): List<CosplayPornTubeSource> {
        val referer = CosplayPornTubeConstants.BASE_URL + "/"
        val declaredHeight = doc.selectFirst("meta[property=og:video:height]")
            ?.attr("content")?.trim()?.toIntOrNull() ?: 0
        val urls = buildList {
            doc.select("video source[src]").forEach { add(it.absUrl("src")) }
            doc.select("video[src]").forEach { add(it.absUrl("src")) }
            LD_CONTENT_URL.find(ld)?.groupValues?.get(1)?.replace("\\/", "/")?.let { add(it) }
            doc.selectFirst("meta[property=og:video:url]")?.attr("content")?.let { add(it) }
        }.map { it.trim() }.filter { it.startsWith("http") }.distinct()

        return urls.map { url ->
            val isHls = url.substringBefore('?').contains(".m3u8", ignoreCase = true)
            val label = when {
                isHls -> "Auto"
                declaredHeight > 0 -> "${declaredHeight}p"
                else -> "Default"
            }
            CosplayPornTubeSource(label = label, url = url, height = declaredHeight, referer = referer)
        }.distinctBy { it.label }
    }

    fun parseDetail(html: String, code: String): CosplayPornTubeDetail? {
        val doc = Jsoup.parse(html, CosplayPornTubeConstants.BASE_URL)
        val ld = doc.select("script[type=application/ld+json]").map { it.data() }
            .firstOrNull { "VideoObject" in it }.orEmpty()

        val title = doc.selectFirst("h1.video-title")?.text().orEmpty().trim()
            .ifBlank { doc.selectFirst("meta[property=og:title]")?.attr("content").orEmpty().trim() }
        if (title.isBlank()) return null

        val sources = buildSources(doc, ld)

        val cover = doc.selectFirst("meta[property=og:image]")?.absUrl("content").orEmpty()
            .ifBlank { doc.selectFirst("video[poster]")?.absUrl("poster").orEmpty() }

        val infoLinks = doc.select("#info a[href]")
            .filter { a -> a.parents().none { it.hasClass("item") } }
            .filter { it.text().isNotBlank() }
        fun linksUnder(segment: String) = infoLinks
            .filter { pathOf(it.absUrl("href")).startsWith("/$segment/") }
            .map(::link).distinctBy { it.url }

        val durationSeconds = doc.selectFirst("meta[property=og:video:duration]")
            ?.attr("content")?.trim()?.toLongOrNull()
            ?: isoDurationSeconds(LD_DURATION.find(ld)?.groupValues?.get(1))

        val views = LD_VIEWS.find(ld)?.groupValues?.get(1)
            ?: doc.selectFirst("#extras .views")?.text()
                ?.let { DIGITS_WITH_COMMAS.find(it)?.value }.orEmpty()

        val date = LD_UPLOAD_DATE.find(ld)?.groupValues?.get(1)?.substringBefore('T')
            ?: doc.selectFirst("#extras .time")?.text().orEmpty().trim()

        val related = doc.select("#singlePostSimilarVids .item, #relatedPostsWrap .item")
            .mapNotNull(::parseVideoCard)
            .filter { it.videoCode != code }
            .distinctBy { it.videoCode }

        return CosplayPornTubeDetail(
            code = code,
            title = title,
            description = doc.selectFirst("#info .entry-content")?.text().orEmpty().trim(),
            coverUrl = cover,
            pageUrl = CosplayPornTubeConstants.videoUrl(code),
            date = date,
            durationSeconds = durationSeconds,
            views = views,
            media = linksUnder("media"),
            characters = linksUnder("character"),
            categories = linksUnder("category"),
            tags = linksUnder("tag"),
            sources = sources,
            related = related,
        )
    }
}
