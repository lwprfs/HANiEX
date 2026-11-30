package com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.parser

import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.common.CosplayboobsConstants
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.model.CosplayboobsAlbumMeta
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.model.CosplayboobsCard
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.model.CosplayboobsDetail
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.model.CosplayboobsListPage
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.model.CosplayboobsTerm
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.model.CosplayboobsTermKind
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.model.CosplayboobsVideoRef
import org.json.JSONObject
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

object CosplayboobsParser {

    private val CSS_URL_REGEX = Regex("""url\(\s*['"]?([^'")]+)['"]?\s*\)""")
    private val ONCLICK_HREF_REGEX = Regex("""location\.href\s*=\s*['"]([^'"]+)['"]""")
    private val DIGITS_REGEX = Regex("""\d+""")
    private val LEAKED_SUFFIX_REGEX =
        Regex("""\s*leaked:?\s*\d+\s*photos?\s*$""", RegexOption.IGNORE_CASE)
    private val TERM_PATH_REGEX = Regex("""^/(category|model|cosplay)/([^/?#]+)/?$""")

    private fun clean(text: String?): String =
        text.orEmpty().replace('\u00a0', ' ').replace(Regex("""\s+"""), " ").trim()

    private fun absolute(raw: String, base: String): String {
        if (raw.isBlank()) return ""
        if (raw.startsWith("http://") || raw.startsWith("https://")) return raw
        return runCatching { java.net.URI(base).resolve(raw).toString() }.getOrDefault(raw)
    }

    private fun baseUri(): String = CosplayboobsConstants.BASE_URL + "/"

    private fun backgroundUrl(el: Element): String {
        val m = CSS_URL_REGEX.find(el.attr("style")) ?: return ""
        return absolute(m.groupValues[1], baseUri())
    }

    private fun stripQuery(url: String): String = url.substringBefore('?')

    private fun decodeSegment(seg: String): String =
        runCatching { java.net.URLDecoder.decode(seg.replace("+", "%2B"), "UTF-8") }.getOrDefault(seg)

    private fun termOfHref(href: String, name: String): CosplayboobsTerm? {
        val path = href.substringBefore('?').substringBefore('#')
            .let { if (it.startsWith("http")) java.net.URI(it).path.orEmpty() else it }
        val m = TERM_PATH_REGEX.find(path) ?: return null
        val kind = when (m.groupValues[1]) {
            "category" -> CosplayboobsTermKind.CATEGORY
            "model" -> CosplayboobsTermKind.MODEL
            else -> CosplayboobsTermKind.COSPLAY
        }
        val slug = m.groupValues[2]
        val label = clean(name).ifBlank { decodeSegment(slug).replace('-', ' ') }
        if (label.isBlank()) return null
        return CosplayboobsTerm(kind = kind, slug = slug, name = label)
    }

    fun parseCategoryMenu(doc: Document): List<CosplayboobsTerm> =
        doc.select(".dropdown-menu a.dropdown-item[href^=/category/]").mapNotNull {
            termOfHref(it.attr("href"), it.text())
        }.distinctBy { it.slug }

    private fun idFromHref(href: String, kind: String): String? {
        val path = href.substringBefore('?').substringBefore('#')
        val m = Regex("""/$kind/(\d+)""").find(path) ?: return null
        return m.groupValues[1]
    }

    private fun albumCard(el: Element): CosplayboobsCard? {
        val href = ONCLICK_HREF_REGEX.find(el.attr("onclick"))?.groupValues?.get(1)
            ?: el.selectFirst("a[href^=/album/]")?.attr("href")
            ?: return null
        val id = idFromHref(href, "album") ?: return null
        val titleLink = el.selectFirst("a.text-capitalize") ?: el.selectFirst("a[href*=/album/]")
        val title = clean(titleLink?.text())
        val model = clean(el.selectFirst(".bg-model")?.text())
        val count = DIGITS_REGEX.find(el.selectFirst(".badge.bg-dark")?.text().orEmpty())
            ?.value?.toIntOrNull() ?: 0
        val cover = backgroundUrl(el).ifBlank {
            el.selectFirst("img")?.absUrl("src").orEmpty()
        }
        return CosplayboobsCard(
            slug = CosplayboobsConstants.albumSlug(id),
            title = title.ifBlank { model.ifBlank { "Album $id" } },
            coverUrl = cover,
            photoCount = count,
            subtitle = model,
        )
    }

    private fun videoCard(el: Element): CosplayboobsCard? {
        val link = el.selectFirst("a[href^=/video/]") ?: return null
        val id = idFromHref(link.attr("href"), "video") ?: return null
        val img = el.selectFirst("img")
        val cover = img?.attr("src").orEmpty().let { absolute(it, baseUri()) }
        val titleLink = el.select("a[href^=/video/]").lastOrNull { it.text().isNotBlank() }
        val title = clean(titleLink?.text()).ifBlank { clean(img?.attr("alt")).substringBefore(" nude.") }
        val model = clean(el.selectFirst(".badge.bg-new")?.text())
        val duration = clean(el.selectFirst(".badge.bg-dark .ms-1")?.text())
        return CosplayboobsCard(
            slug = CosplayboobsConstants.videoSlug(id),
            title = title.ifBlank { "Video $id" },
            coverUrl = stripQuery(cover).ifBlank { cover },
            videoCount = 1,
            isVideo = true,
            duration = duration,
            subtitle = model,
        )
    }

    private fun collectCards(root: Element): List<CosplayboobsCard> {
        val videos = root.select(".scrollable-item, .grid-item-video").mapNotNull { videoCard(it) }
        val albums = root.select("div.grid-item[onclick], .grid-item[onclick]").mapNotNull { albumCard(it) }
        return (videos + albums).distinctBy { it.slug }
    }

    private fun nextUrl(doc: Document): String? {
        val href = doc.selectFirst("a.next[href]")?.attr("href").orEmpty()
        if (href.isBlank()) return null
        return absolute(href, baseUri())
    }

    fun parseListPage(html: String, collectTerms: Boolean): CosplayboobsListPage {
        val doc = Jsoup.parse(html, baseUri())
        if (collectTerms) {
            return CosplayboobsListPage(
                cards = emptyList(),
                terms = parseCategoryMenu(doc),
                nextUrl = null,
            )
        }
        val next = nextUrl(doc)

        val cards = collectCards(doc.body())
        return CosplayboobsListPage(cards = cards, terms = emptyList(), nextUrl = next)
    }

    private fun jsString(html: String, name: String): String? =
        Regex("""const\s+$name\s*=\s*"((?:[^"\\]|\\.)*)"""").find(html)?.groupValues?.get(1)
            ?.let { runCatching { JSONObject("{\"v\":\"$it\"}").getString("v") }.getOrDefault(it) }

    private fun jsNumber(html: String, name: String): String? =
        Regex("""const\s+$name\s*=\s*(-?\d+)""").find(html)?.groupValues?.get(1)

    fun parseDetail(html: String, slug: String): CosplayboobsDetail? {
        val doc = Jsoup.parse(html, baseUri())
        val pageUrl = CosplayboobsConstants.postUrl(slug)
        val rawTitle = clean(doc.selectFirst("h1")?.text())
        val related = collectCards(doc.body()).filter { it.slug != slug }

        if (CosplayboobsConstants.isVideoSlug(slug)) {
            val sources = doc.select("video source[src], video[src]")
                .map { absolute(it.attr("src"), baseUri()) }
                .filter { it.isNotBlank() }
                .distinct()
            if (sources.isEmpty()) return null
            val id = CosplayboobsConstants.slugId(slug)
            val title = rawTitle.substringBefore(". Thots").substringBefore(". Thot").trim()
                .ifBlank { rawTitle }
            return CosplayboobsDetail(
                slug = slug,
                title = title,
                pageUrl = pageUrl,
                coverUrl = "${CosplayboobsConstants.BASE_URL}/images/videos/thumbs/$id.webp",
                photos = emptyList(),
                videos = sources.map { CosplayboobsVideoRef(url = it, isEmbed = false) },
                categories = emptyList(),
                tags = emptyList(),
                related = related,
            )
        }

        val photos = doc.select("#photo-container a[data-fancybox][href], #photo-container .photo-item a[href]")
            .map { absolute(it.attr("href"), baseUri()) }
            .filter { it.isNotBlank() }
            .distinct()

        val modelTerms = doc.select("a.btn.bg-model[href]")
            .mapNotNull { termOfHref(it.attr("href"), it.text()) }
            .distinctBy { it.slug }
        val meta = jsNumber(html, "albumId")?.let { albumId ->
            CosplayboobsAlbumMeta(
                albumId = albumId,
                ownerId = jsNumber(html, "ownerId") ?: "0",
                download = jsNumber(html, "download")?.toIntOrNull() ?: 1,
                downloadId = jsNumber(html, "downloadId")?.toIntOrNull() ?: 0,
                title = jsString(html, "title").orEmpty(),
                total = jsNumber(html, "totalPhotos")?.toIntOrNull() ?: photos.size,
                initial = jsNumber(html, "initialPhotos")?.toIntOrNull() ?: photos.size,
            )
        }
        if (photos.isEmpty() && meta == null) return null
        val title = rawTitle.replace(LEAKED_SUFFIX_REGEX, "").trim().ifBlank { rawTitle }
        return CosplayboobsDetail(
            slug = slug,
            title = title,
            pageUrl = pageUrl,
            coverUrl = photos.firstOrNull().orEmpty(),
            photos = photos,
            videos = emptyList(),
            categories = emptyList(),
            tags = modelTerms,
            related = related,
            albumMeta = meta,
        )
    }

    fun parsePhotoChunk(json: String): List<String> {
        val arr = runCatching { JSONObject(json).optJSONArray("photos") }.getOrNull() ?: return emptyList()
        val out = ArrayList<String>(arr.length())
        for (i in 0 until arr.length()) {
            val html = arr.optJSONObject(i)?.optString("html").orEmpty()
            if (html.isBlank()) continue
            val doc = Jsoup.parse(html, baseUri())
            val url = doc.selectFirst("a[href]")?.attr("href")?.takeIf { it.isNotBlank() }
                ?: doc.selectFirst("img[src]")?.attr("src").orEmpty()
            val abs = absolute(url, baseUri())
            if (abs.isNotBlank()) out += abs
        }
        return out
    }

    fun photoChunkSize(json: String): Int =
        runCatching { JSONObject(json).optJSONArray("photos")?.length() ?: 0 }.getOrDefault(0)
}
