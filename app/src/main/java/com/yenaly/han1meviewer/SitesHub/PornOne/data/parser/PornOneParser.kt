package com.yenaly.han1meviewer.SitesHub.PornOne.data.parser

import com.yenaly.han1meviewer.SitesHub.PornOne.data.model.PornOneShort
import org.json.JSONArray
import org.json.JSONObject
import com.yenaly.han1meviewer.SitesHub.PornOne.common.PornOneConstants
import com.yenaly.han1meviewer.SitesHub.PornOne.data.model.PornOneDetail
import com.yenaly.han1meviewer.SitesHub.PornOne.data.model.PornOneEntity
import com.yenaly.han1meviewer.SitesHub.PornOne.data.model.PornOneEntityPage
import com.yenaly.han1meviewer.SitesHub.PornOne.data.model.PornOneLink
import com.yenaly.han1meviewer.SitesHub.PornOne.data.model.PornOneListPage
import com.yenaly.han1meviewer.SitesHub.PornOne.data.model.PornOneSource
import com.yenaly.han1meviewer.logic.model.HanimeInfo
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

object PornOneParser {

    private val ISO_DURATION = Regex("""T(?:(\d+)H)?(?:(\d+)M)?(?:(\d+)S)?""")
    private val LD_UPLOAD_DATE = Regex(""""uploadDate"\s*:\s*"([^"]+)"""")
    private val LD_DURATION = Regex(""""duration"\s*:\s*"([^"]+)"""")
    private val LD_VIEWS = Regex(""""userInteractionCount"\s*:\s*"?(\d+)"?""")
    private val RELATED_VIDEOS = Regex("""var\s+related_videos\s*=\s*(\[.*?\])\s*;""", RegexOption.DOT_MATCHES_ALL)
    private val INITIAL_FEED = Regex("""initialFeed\s*:\s*\[""")

    private fun parse(html: String): Document = Jsoup.parse(html, PornOneConstants.BASE_URL + "/")

    private fun nextUrl(doc: Document): String? =
        doc.selectFirst("link[rel=next]")?.absUrl("href")?.takeIf { it.isNotBlank() }

    /** Pornstar listings have no rel=next, only numbered links such as /pornstars/2/. */
    private fun numberedNextUrl(doc: Document, pageUrl: String): String? {
        val current = pathOf(pageUrl).trimEnd('/')
        val page = current.substringAfterLast('/').toIntOrNull()
        val base = if (page == null) current else current.substringBeforeLast('/')
        val wanted = "$base/${(page ?: 1) + 1}"
        return doc.select("a[href]")
            .map { it.absUrl("href") }
            .firstOrNull { pathOf(it).trimEnd('/') == wanted }
    }

    private fun pathOf(url: String): String =
        runCatching { java.net.URI(url).path }.getOrNull().orEmpty()

    private fun Element.imageUrl(): String {
        val img = selectFirst("img") ?: return ""
        // Lazy images keep a spinner in src and the real picture in data-src.
        return img.absUrl("data-src").ifBlank { img.absUrl("src") }
    }

    fun parseListPage(html: String): PornOneListPage {
        val doc = parse(html)
        return PornOneListPage(parseVideoCards(doc), nextUrl(doc))
    }

    private fun parseVideoCards(doc: Document): List<HanimeInfo> =
        doc.select("a.videocard:not(.customnative)").mapNotNull(::parseVideoCard)
            .distinctBy { it.videoCode }

    private fun parseVideoCard(link: Element): HanimeInfo? {
        val code = PornOneConstants.codeFromUrl(link.absUrl("href")) ?: return null
        val title = link.selectFirst(".videotitle")?.text()?.trim().orEmpty()
        if (title.isBlank()) return null
        return HanimeInfo(
            title = title,
            // Only the first cards set src; the rest are lazy and keep the thumbnail in data-src.
            coverUrl = link.selectFirst("img.thumbimg")
                ?.let { it.absUrl("data-src").ifBlank { it.absUrl("src") } }
                .orEmpty(),
            videoCode = code,
            duration = link.selectFirst(".durlabel")?.text()?.trim()?.ifBlank { null },
            views = link.selectFirst(".author .text-right")?.text()?.trim()?.ifBlank { null },
            itemType = HanimeInfo.NORMAL,
            currentArtist = link.selectFirst(".author .font-semibold")?.text()?.trim().orEmpty(),
        )
    }

    fun parseEntityPage(
        html: String,
        kind: PornOneConstants.EntityKind,
        pageUrl: String,
    ): PornOneEntityPage {
        val doc = parse(html)
        val selector = when (kind) {
            PornOneConstants.EntityKind.MODELS -> "a[href*=-porn-videos-]:has(img)"
            PornOneConstants.EntityKind.CATEGORIES -> "a[href]:has(img[alt^=Video category])"
        }
        val items = doc.select(selector).mapNotNull { a ->
            val path = pathOf(a.absUrl("href"))
            if (!kind.itemRegex.matches(path)) return@mapNotNull null
            val title = when (kind) {
                PornOneConstants.EntityKind.MODELS -> a.selectFirst("img")?.attr("alt").orEmpty()
                PornOneConstants.EntityKind.CATEGORIES -> a.selectFirst("p")?.text().orEmpty()
            }.trim()
            if (title.isBlank()) return@mapNotNull null
            PornOneEntity(title = title, coverUrl = a.imageUrl(), path = path, kind = kind)
        }
        return PornOneEntityPage(items.distinctBy { it.path }, nextUrl(doc) ?: numberedNextUrl(doc, pageUrl))
    }

    private fun isoDurationSeconds(value: String?): Long {
        val m = value?.let { ISO_DURATION.find(it) } ?: return 0L
        val (h, min, sec) = m.destructured
        return (h.toLongOrNull() ?: 0L) * 3600 + (min.toLongOrNull() ?: 0L) * 60 + (sec.toLongOrNull() ?: 0L)
    }

    private fun sources(doc: Document): List<PornOneSource> {
        val referer = PornOneConstants.BASE_URL + "/"
        return doc.select("video source[src]").mapNotNull { el ->
            val url = el.absUrl("src")
            if (!url.startsWith("http")) return@mapNotNull null
            val height = el.attr("res").toIntOrNull() ?: 0
            val label = el.attr("label").ifBlank { if (height > 0) "${height}p" else "Default" }
            PornOneSource(label = label, url = url, height = height, referer = referer)
        }.distinctBy { it.label }.sortedByDescending { it.height }
    }

    private fun relatedFromScript(html: String): List<HanimeInfo> = runCatching {
        val raw = RELATED_VIDEOS.find(html)?.groupValues?.get(1) ?: return emptyList()
        val array = JSONArray(raw)
        (0 until array.length()).mapNotNull { i ->
            val o = array.optJSONObject(i) ?: return@mapNotNull null
            val code = PornOneConstants.codeFromUrl(PornOneConstants.absUrl(o.optString("url")))
                ?: return@mapNotNull null
            HanimeInfo(
                title = org.jsoup.parser.Parser.unescapeEntities(o.optString("title"), false),
                coverUrl = o.optString("thumb"),
                videoCode = code,
                duration = o.optString("duration").ifBlank { null },
                itemType = HanimeInfo.NORMAL,
            )
        }
    }.getOrDefault(emptyList())

    fun parseDetail(html: String, code: String): PornOneDetail? {
        val doc = parse(html)
        val ld = doc.select("script[type=application/ld+json]").map { it.data() }
            .firstOrNull { "VideoObject" in it }.orEmpty()
        val title = doc.selectFirst("h1")?.text()?.trim().orEmpty()
            .ifBlank { doc.selectFirst("meta[property=og:title]")?.attr("content").orEmpty().trim() }
        val sources = sources(doc)
        if (title.isBlank() || sources.isEmpty()) return null

        fun links(elements: List<Element>, name: (Element) -> String) = elements
            .map { PornOneLink(name(it).trim().trimEnd(',').trim(), it.absUrl("href")) }
            .filter { it.title.isNotBlank() }
            .distinctBy { it.url }

        // Category links in the tag list read "Anal," so the comma marks their container.
        val categoryBoxes = doc.select("a[href]")
            .filter { it.text().trim().endsWith(",") && PornOneConstants.categoryOf(pathOf(it.absUrl("href"))) != null }
            .mapNotNull { it.parent() }
            .distinct()
        val categories = links(
            categoryBoxes.flatMap { it.select("a[href]") }
                .filter { PornOneConstants.categoryOf(pathOf(it.absUrl("href"))) != null },
        ) { it.text() }
        val tags = links(doc.select("a[href^=/search?q=]")) { it.text().removePrefix("#") }
        val models = links(
            doc.select("a[href*=-porn-videos-]")
                .filter { PornOneConstants.EntityKind.MODELS.itemRegex.matches(pathOf(it.absUrl("href"))) },
        ) { it.text() }
        val uploaders = links(doc.select("a[href^=/submitted/]")) { it.text() }

        val related = relatedFromScript(html).ifEmpty { parseVideoCards(doc) }
            .filter { PornOneConstants.idOf(it.videoCode) != PornOneConstants.idOf(code) }
            .distinctBy { it.videoCode }

        return PornOneDetail(
            code = code,
            title = title,
            coverUrl = doc.selectFirst("meta[property=og:image]")?.absUrl("content").orEmpty(),
            pageUrl = PornOneConstants.videoUrl(code),
            date = LD_UPLOAD_DATE.find(ld)?.groupValues?.get(1).orEmpty().substringBefore('T'),
            durationSeconds = isoDurationSeconds(LD_DURATION.find(ld)?.groupValues?.get(1)),
            views = LD_VIEWS.find(ld)?.groupValues?.get(1).orEmpty(),
            models = models,
            uploaders = uploaders,
            categories = categories,
            tags = tags,
            description = doc.selectFirst("#prepdesc")?.text()?.trim().orEmpty(),
            sources = sources,
            related = related,
        )
    }

    /** Cuts the JSON array starting at [start], skipping brackets that sit inside strings. */
    private fun arrayAt(text: String, start: Int): String? {
        var depth = 0
        var inString = false
        var i = start
        while (i < text.length) {
            val c = text[i]
            if (inString) {
                if (c == '\\') i++ else if (c == '"') inString = false
            } else when (c) {
                '"' -> inString = true
                '[' -> depth++
                ']' -> if (--depth == 0) return text.substring(start, i + 1)
            }
            i++
        }
        return null
    }

    fun parseShorts(html: String): List<PornOneShort> {
        val match = INITIAL_FEED.find(html) ?: return emptyList()
        val array = JSONArray(arrayAt(html, match.range.last) ?: return emptyList())
        fun JSONObject.url(key: String): String =
            optString(key).takeIf { it.isNotBlank() }?.let(PornOneConstants::absUrl).orEmpty()
        return (0 until array.length()).mapNotNull { i ->
            val o = array.optJSONObject(i) ?: return@mapNotNull null
            val video = o.url("video")
            if (video.isBlank()) return@mapNotNull null
            PornOneShort(
                id = o.optString("id"),
                title = o.optString("title"),
                videoUrl = video,
                coverUrl = o.url("preview"),
                pageUrl = o.url("thisurl"),
                user = o.optString("user"),
                avatarUrl = o.url("avatar"),
                durationSeconds = o.optDouble("duration", 0.0).toInt(),
            )
        }.distinctBy { it.id }
    }
}
