package com.yenaly.han1meviewer.SitesHub.XFetish.data.parser

import com.yenaly.han1meviewer.SitesHub.XFetish.common.XFetishConstants
import com.yenaly.han1meviewer.SitesHub.XFetish.data.model.XFetishAlbum
import com.yenaly.han1meviewer.SitesHub.XFetish.data.model.XFetishAlbumChunk
import com.yenaly.han1meviewer.SitesHub.XFetish.data.model.XFetishDetail
import com.yenaly.han1meviewer.SitesHub.XFetish.data.model.XFetishEntity
import com.yenaly.han1meviewer.SitesHub.XFetish.data.model.XFetishEntityPage
import com.yenaly.han1meviewer.SitesHub.XFetish.data.model.XFetishLink
import com.yenaly.han1meviewer.SitesHub.XFetish.data.model.XFetishListPage
import com.yenaly.han1meviewer.SitesHub.XFetish.data.model.XFetishSource
import com.yenaly.han1meviewer.logic.model.HanimeInfo
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

/**
 * x-fetish.tube runs KVS (Kernel Video Sharing). Cards are `div.thumb.thumb--videos|models|albums`,
 * the player config is the `kt_player` flashvars object with a plain (non-obfuscated) `video_url`.
 */
object XFetishParser {

    private val VIDEO_URL = Regex("""video_url\s*:\s*['"]([^'"]+)['"]""")
    private val VIDEO_ALT_URL = Regex("""video_alt_url(\d*)\s*:\s*['"]([^'"]+)['"]""")
    private val VIDEO_ALT_TEXT = Regex("""video_alt_url(\d*)_text\s*:\s*['"]([^'"]+)['"]""")
    private val VIDEO_URL_TEXT = Regex("""video_url_text\s*:\s*['"]([^'"]+)['"]""")
    private val FLASHVARS_CHUNK = Regex("""license_code\s*:""")
    private val HEIGHT_IN_URL = Regex("""[_-](\d{3,4})p?\.(?:mp4|m3u8|webm)""", RegexOption.IGNORE_CASE)
    private val ISO_DURATION = Regex("""PT(?:(\d+)H)?(?:(\d+)M)?(?:(\d+)S)?""")
    private val SITE_TITLE_SUFFIX = Regex("""\s*[-–|]\s*X-?Fetish.*$""", RegexOption.IGNORE_CASE)
    private val TRAILING_VIDEO_WORD = Regex("""\s+video$""", RegexOption.IGNORE_CASE)

    private fun pathOf(url: String): String =
        runCatching { java.net.URI(url).path }.getOrNull().orEmpty()

    /** KVS pagination: the `li.active` entry is the current page, the next `li` holds the next link. */
    private fun nextUrl(doc: Document): String? {
        val pager = doc.selectFirst("div.pagination") ?: return null
        val active = pager.selectFirst("li.active") ?: return null
        val next = active.nextElementSibling()?.selectFirst("a[href]") ?: return null
        val href = next.absUrl("href").takeIf { it.isNotBlank() } ?: return null
        // Last page: KVS renders a disabled arrow without href, or points the arrow back to the current page.
        return href.takeUnless { next.hasClass("disabled") }
    }

    private fun Element.coverOf(): String {
        val img = selectFirst("img") ?: return ""
        for (attr in listOf("data-src", "data-webp", "data-original", "src")) {
            val v = img.absUrl(attr)
            if (v.isNotBlank() && !v.startsWith("data:")) return v
        }
        return ""
    }

    private fun Element.cardTitle(link: Element): String =
        link.attr("title").trim()
            .ifBlank { selectFirst(".thumb-spot__title")?.text().orEmpty().trim() }
            .ifBlank { selectFirst("img")?.attr("alt").orEmpty().trim() }

    /** `.thumb-spot__data li` entries as (icon class -> text). */
    private fun Element.dataByIcon(): Map<String, String> =
        select(".thumb-spot__data li").associate { li ->
            (li.selectFirst("i")?.className().orEmpty()) to li.text().trim()
        }

    private fun Map<String, String>.byPart(part: String): String? =
        entries.firstOrNull { it.key.contains(part) }?.value?.takeIf { it.isNotBlank() }

    fun parseListPage(html: String): XFetishListPage {
        val doc = Jsoup.parse(html, XFetishConstants.BASE_URL)
        val cards = doc.select("div.thumb--videos")
        return XFetishListPage(
            items = cards.mapNotNull(::parseVideoCard).distinctBy { it.videoCode },
            nextUrl = nextUrl(doc),
        )
    }

    internal fun parseVideoCard(el: Element): HanimeInfo? {
        val link = el.selectFirst("a[href]") ?: return null
        val code = XFetishConstants.codeFromUrl(link.absUrl("href")) ?: return null
        val title = el.cardTitle(link)
        if (title.isBlank()) return null
        val data = el.dataByIcon()
        return HanimeInfo(
            title = title,
            coverUrl = el.coverOf(),
            videoCode = code,
            duration = data.byPart("duration"),
            views = data.byPart("view")?.replace(Regex("""\s*views?$""", RegexOption.IGNORE_CASE), ""),
            uploadTime = data.byPart("calendar"),
            reviews = el.selectFirst(".thumb-spot__rating")?.text()?.trim()?.ifBlank { null },
            itemType = HanimeInfo.NORMAL,
            currentArtist = "",
        )
    }

    private fun parseEntityCard(el: Element, kind: XFetishConstants.EntityKind): XFetishEntity? {
        val link = el.selectFirst("a[href]") ?: return null
        val path = pathOf(link.absUrl("href"))
        if (!kind.itemRegex.matches(path)) return null
        val title = el.cardTitle(link)
        if (title.isBlank()) return null
        val data = el.dataByIcon()
        val count = when (kind) {
            XFetishConstants.EntityKind.MODELS -> data.byPart("camera")
            XFetishConstants.EntityKind.ALBUMS -> data.byPart("photo")
        }.orEmpty()
        return XFetishEntity(
            title = title,
            coverUrl = el.coverOf(),
            path = path,
            kind = kind,
            countLabel = count,
        )
    }

    fun parseEntityPage(html: String, kind: XFetishConstants.EntityKind): XFetishEntityPage {
        val doc = Jsoup.parse(html, XFetishConstants.BASE_URL)
        val selector = when (kind) {
            XFetishConstants.EntityKind.MODELS -> "div.thumb--models"
            XFetishConstants.EntityKind.ALBUMS -> "div.thumb--albums"
        }
        val items = doc.select(selector).mapNotNull { parseEntityCard(it, kind) }
        return XFetishEntityPage(items = items.distinctBy { it.path }, nextUrl = nextUrl(doc))
    }

    private fun https(url: String): String =
        if (url.startsWith("http://")) "https://" + url.removePrefix("http://") else url

    private fun isoSeconds(iso: String): Long {
        val m = ISO_DURATION.matchEntire(iso.trim()) ?: return 0L
        val h = m.groupValues[1].toLongOrNull() ?: 0L
        val min = m.groupValues[2].toLongOrNull() ?: 0L
        val s = m.groupValues[3].toLongOrNull() ?: 0L
        return h * 3600 + min * 60 + s
    }

    private fun jsonLdField(doc: Document, field: String): String {
        val re = Regex(""""$field"\s*:\s*"([^"]*)"""")
        for (script in doc.select("script[type=application/ld+json]")) {
            re.find(script.data())?.groupValues?.get(1)?.takeIf { it.isNotBlank() }?.let { return it }
        }
        return ""
    }

    /** The flashvars object is the script chunk that carries `license_code`. */
    private fun playerSources(doc: Document, referer: String): List<XFetishSource> {
        val script = doc.select("script").map { it.data() }.firstOrNull { FLASHVARS_CHUNK.containsMatchIn(it) && "video_url" in it }
            ?: return emptyList()
        val out = mutableListOf<XFetishSource>()
        val mainText = VIDEO_URL_TEXT.find(script)?.groupValues?.get(1)
        VIDEO_URL.find(script)?.groupValues?.get(1)?.let { raw ->
            // Obfuscated `function/0/...` values need the player's license algorithm and are not supported.
            if (!raw.startsWith("function/")) out += source(raw, mainText, referer)
        }
        val altTexts = VIDEO_ALT_TEXT.findAll(script).associate { it.groupValues[1] to it.groupValues[2] }
        VIDEO_ALT_URL.findAll(script).forEach { m ->
            val raw = m.groupValues[2]
            if (!raw.startsWith("function/")) out += source(raw, altTexts[m.groupValues[1]], referer)
        }
        return out.distinctBy { it.url }.let { list ->
            val seen = mutableSetOf<String>()
            list.map { s ->
                // Keep labels unique: the player's quality map is keyed by label.
                var label = s.label
                var n = 2
                while (!seen.add(label)) label = "${s.label} #${n++}"
                if (label == s.label) s else s.copy(label = label)
            }
        }
    }

    private fun source(raw: String, text: String?, referer: String): XFetishSource {
        val url = https(raw.trim())
        val height = text?.let { Regex("""(\d{3,4})""").find(it)?.groupValues?.get(1)?.toIntOrNull() }
            ?: HEIGHT_IN_URL.find(url)?.groupValues?.get(1)?.toIntOrNull()
            ?: 0
        val label = text?.takeIf { it.isNotBlank() }
            ?: if (height > 0) "${height}p" else if ("_hd" in url) "HD" else "Default"
        return XFetishSource(label = label, url = url, height = height, referer = referer)
    }

    private fun linksIn(scope: Element, segment: String): List<XFetishLink> =
        scope.select("a[href]")
            .filter { pathOf(it.absUrl("href")).startsWith("/$segment/") }
            .map { XFetishLink(it.text().trim(), it.absUrl("href")) }
            .filter { it.title.isNotBlank() }
            .distinctBy { it.url }

    private fun infoValue(doc: Document, label: String): String =
        doc.select(".media-data__list li").firstOrNull {
            it.selectFirst(".media-data__list-title")?.text()?.trim()?.startsWith(label, ignoreCase = true) == true
        }?.selectFirst(".media-data__list-value")?.text()?.trim().orEmpty()

    fun parseDetail(html: String, code: String): XFetishDetail? {
        val doc = Jsoup.parse(html, XFetishConstants.BASE_URL)

        val title = doc.selectFirst("meta[property=og:title]")?.attr("content").orEmpty()
            .replace(SITE_TITLE_SUFFIX, "").trim()
            .ifBlank { doc.selectFirst("h1.title")?.text().orEmpty().replace(TRAILING_VIDEO_WORD, "").trim() }
        if (title.isBlank()) return null

        // The browser sends the video page itself as Referer for the stream request (see HAR).
        val referer = XFetishConstants.videoUrl(code)
        val sources = playerSources(doc, referer)

        val cover = doc.selectFirst("meta[property=og:image]")?.absUrl("content").orEmpty()
            .ifBlank { jsonLdField(doc, "thumbnailUrl") }

        val info = doc.selectFirst(".media-info") ?: doc.body()
        val relatedRoot = doc.selectFirst("#list_videos_related_videos")
        val related = (relatedRoot?.select("div.thumb--videos") ?: emptyList())
            .mapNotNull(::parseVideoCard)
            .filter { it.videoCode != code }
            .distinctBy { it.videoCode }

        return XFetishDetail(
            code = code,
            title = title,
            coverUrl = cover,
            pageUrl = XFetishConstants.videoUrl(code),
            date = jsonLdField(doc, "uploadDate").substringBefore('T'),
            durationSeconds = isoSeconds(jsonLdField(doc, "duration")),
            views = infoValue(doc, "Views"),
            models = linksIn(info, "models"),
            categories = linksIn(info, "categories"),
            tags = linksIn(info, "tags"),
            sources = sources,
            related = related,
        )
    }

    // ---- albums ----

    private fun photoLinks(doc: Document): List<Pair<String, String>> =
        doc.select("a.grid-item").mapNotNull { a ->
            val full = a.absUrl("href").takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val img = a.selectFirst("img")
            val thumb = listOf("data-src", "data-webp", "src")
                .map { img?.absUrl(it).orEmpty() }
                .firstOrNull { it.isNotBlank() && !it.startsWith("data:") }
                .orEmpty()
            https(full) to https(thumb)
        }

    fun parseAlbumChunk(html: String): XFetishAlbumChunk {
        val doc = Jsoup.parse(html, XFetishConstants.BASE_URL)
        val pairs = photoLinks(doc).distinctBy { it.first }
        return XFetishAlbumChunk(photos = pairs.map { it.first }, thumbs = pairs.map { it.second })
    }

    fun parseAlbum(html: String, code: String): XFetishAlbum? {
        val doc = Jsoup.parse(html, XFetishConstants.BASE_URL)
        val title = doc.selectFirst("h1.title")?.text().orEmpty().trim()
            .ifBlank {
                doc.selectFirst("meta[property=og:title]")?.attr("content").orEmpty()
                    .replace(SITE_TITLE_SUFFIX, "").trim()
            }
        if (title.isBlank()) return null

        val pairs = photoLinks(doc).distinctBy { it.first }
        val more = doc.selectFirst("a.js-ajax-images2")
        val moreFrom = more?.attr("data-from")?.toIntOrNull()

        val info = doc.selectFirst(".media-info") ?: doc.body()
        val imageCount = infoValue(doc, "Images").replace(Regex("""\D"""), "").toIntOrNull() ?: pairs.size

        val related = doc.select("#list_albums_related_albums div.thumb--albums")
            .mapNotNull { parseEntityCard(it, XFetishConstants.EntityKind.ALBUMS) }
            .filter { it.albumCode != code }
            .distinctBy { it.path }

        return XFetishAlbum(
            code = code,
            title = title,
            pageUrl = XFetishConstants.albumUrl(code),
            coverUrl = doc.selectFirst("meta[property=og:image]")?.absUrl("content").orEmpty()
                .ifBlank { pairs.firstOrNull()?.second.orEmpty() },
            imageCount = imageCount,
            views = infoValue(doc, "Views"),
            date = infoValue(doc, "Added"),
            photos = pairs.map { it.first },
            thumbs = pairs.map { it.second },
            models = linksIn(info, "models"),
            tags = linksIn(info, "tags"),
            related = related,
            moreFrom = moreFrom,
        )
    }
}
