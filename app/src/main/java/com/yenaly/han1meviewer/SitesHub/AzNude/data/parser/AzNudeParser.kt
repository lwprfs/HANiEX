package com.yenaly.han1meviewer.SitesHub.AzNude.data.parser

import com.yenaly.han1meviewer.SitesHub.AzNude.common.AzNudeConstants
import com.yenaly.han1meviewer.SitesHub.AzNude.data.model.AzNudeCategory
import com.yenaly.han1meviewer.SitesHub.AzNude.data.model.AzNudeDetail
import com.yenaly.han1meviewer.SitesHub.AzNude.data.model.AzNudeLink
import com.yenaly.han1meviewer.SitesHub.AzNude.data.model.AzNudeListPage
import com.yenaly.han1meviewer.SitesHub.AzNude.data.model.AzNudeSource
import com.yenaly.han1meviewer.logic.model.HanimeInfo
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

object AzNudeParser {

    private val SITE_TITLE_SUFFIX = Regex("""\s*[-–|]\s*AZNude.*$""", RegexOption.IGNORE_CASE)
    private val SECONDS_REGEX = Regex("""\((\d+)\s*seconds?\)""", RegexOption.IGNORE_CASE)
    private val FILE_REGEX = Regex(
        """file\s*:\s*["']([^"']+)["'](?:\s*,\s*label\s*:\s*["']([^"']*)["'])?""",
    )
    private val MEDIA_REGEX = Regex(
        """https?:\\?/\\?/[^\s"'<>\\]+?\.(?:m3u8|mp4)""",
        RegexOption.IGNORE_CASE,
    )
    private val MAX_RELATED = 24

    private fun clean(text: String): String = text.trim()

    private fun isNotFound(doc: Document): Boolean =
        doc.select("h2").any { it.text().contains("PAGE CANNOT BE FOUND", ignoreCase = true) }

    private fun hasNext(doc: Document): Boolean =
        doc.select("ul.pagination-section li.section-next a[href]").any {
            val href = it.attr("href").trim()
            href.isNotEmpty() && !href.startsWith("javascript", ignoreCase = true)
        }

    /**
     * @param videosOnly entity pages (celeb / movie / playlist) also contain "recommended"
     * vertical cards; only the video cards are wanted there.
     */
    fun parseListPage(html: String, videosOnly: Boolean = false): AzNudeListPage {
        val doc = Jsoup.parse(html, AzNudeConstants.BASE_URL)
        if (isNotFound(doc)) return AzNudeListPage(emptyList(), false)
        val items = ArrayList<HanimeInfo>()
        items += parseVideoCards(doc)
        if (!videosOnly) items += parseVerticalCards(doc)
        return AzNudeListPage(items = items.distinctBy { it.videoCode }, hasNext = hasNext(doc))
    }

    private fun parseVideoCards(root: Element): List<HanimeInfo> =
        root.select("div.video-list-item").filter { !it.hasClass("exo-item") }
            .mapNotNull(::parseVideoCard)

    internal fun parseVideoCard(el: Element): HanimeInfo? {
        val link = el.selectFirst("a[data-type=\"video\"][href]") ?: el.selectFirst("a[href]")
            ?: return null
        val path = runCatching { java.net.URI(link.absUrl("href")).path }.getOrNull().orEmpty()
        val isPlaylist = path.startsWith("/playlists/d/")
        val code = when {
            isPlaylist -> AzNudeConstants.entityCode(path)
            else -> AzNudeConstants.codeFromPath(path)
        } ?: return null
        val img = link.selectFirst("img") ?: el.selectFirst("img")
        val movie = el.selectFirst("a.video-title")?.text().orEmpty()
        val title = clean(
            img?.attr("alt").orEmpty().ifBlank { movie }
        ).ifBlank { "Video" }
        val cover = img?.absUrl("src").orEmpty().ifBlank { img?.absUrl("data-src").orEmpty() }
        val celebs = el.select(".video-celebs a").joinToString(", ") { it.text().trim() }
        return HanimeInfo(
            title = title,
            coverUrl = cover,
            videoCode = code,
            duration = el.selectFirst(".video-timestamp")?.text()?.trim()?.takeIf { it.isNotEmpty() },
            views = el.selectFirst(".video-views")?.text()
                ?.let(AzNudeConstants::cleanViews)?.takeIf { it.isNotEmpty() },
            uploadTime = celebs.takeIf { it.isNotBlank() && !isPlaylist },
            itemType = HanimeInfo.NORMAL,
        )
    }

    /** Celeb / movie cards. They open a page that lists videos, so they become entity items. */
    private fun parseVerticalCards(root: Element): List<HanimeInfo> =
        root.select("div.vertical-list__item").filter { !it.hasClass("exo-item") }.mapNotNull { el ->
            val a = el.selectFirst("a[href]") ?: return@mapNotNull null
            val path = runCatching { java.net.URI(a.absUrl("href")).path }.getOrNull().orEmpty()
            if (!AzNudeConstants.isEntityHref(path)) return@mapNotNull null
            val name = clean(el.selectFirst(".vertical-list__title")?.text().orEmpty())
                .ifBlank { return@mapNotNull null }
            val cover = el.selectFirst(".vertical-list__image-container img")?.absUrl("src").orEmpty()
                .ifBlank { el.selectFirst("img")?.absUrl("src").orEmpty() }
            val videos = el.selectFirst(".vertical-list__stat-item[data-tooltip=\"Videos\"] span")
                ?.text()?.trim().orEmpty()
            HanimeInfo(
                title = name,
                coverUrl = cover,
                videoCode = AzNudeConstants.entityCode(path),
                uploadTime = videos.takeIf { it.isNotEmpty() }?.let { "$it videos" },
                itemType = HanimeInfo.NORMAL,
            )
        }

    /** Popular categories from the mega menu that is present on every page. */
    fun parseCategories(html: String): List<AzNudeCategory> {
        val doc = Jsoup.parse(html, AzNudeConstants.BASE_URL)
        return doc.select("a[href*=\"/tags/vids/\"]").mapNotNull { a ->
            val path = runCatching { java.net.URI(a.absUrl("href")).path }.getOrNull().orEmpty()
            val tag = path.substringAfter("/tags/vids/", "").trim('/').substringBefore('/')
            if (tag.isBlank()) return@mapNotNull null
            val name = clean(a.selectFirst(".category-name")?.text().orEmpty())
                .ifBlank { AzNudeConstants.prettyTag(tag) }
            AzNudeCategory(
                name = name,
                path = AzNudeConstants.tagPath(tag),
                count = a.selectFirst(".video-count")?.text().orEmpty().trim(),
                coverUrl = a.selectFirst("img")?.absUrl("src").orEmpty(),
            )
        }.distinctBy { it.path }
    }

    private fun linkOf(a: Element): AzNudeLink? {
        val title = clean(a.text()).ifBlank { return null }
        return AzNudeLink(title, a.absUrl("href"))
    }

    /** jwplayer `sources: [...]`: HLS first (adaptive), then MP4 LQ / HQ / HD. */
    fun parseSources(html: String, referer: String): List<AzNudeSource> {
        val text = html.replace("\\/", "/")
        val start = text.indexOf("sources")
        val segment = if (start >= 0) {
            val end = text.indexOf("tracks", start).takeIf { it > start } ?: text.length
            text.substring(start, end)
        } else ""
        val found = LinkedHashMap<String, String?>()
        FILE_REGEX.findAll(segment).forEach { m ->
            val url = m.groupValues[1].trim()
            if (url.startsWith("http") && (url.contains(".m3u8") || url.contains(".mp4"))) {
                found.putIfAbsent(url, m.groupValues[2].takeIf { it.isNotBlank() })
            }
        }
        if (found.isEmpty()) {
            MEDIA_REGEX.findAll(text).forEach { found.putIfAbsent(it.value, null) }
        }
        val out = ArrayList<AzNudeSource>()
        val usedLabels = HashSet<String>()
        found.forEach { (url, label) ->
            val isHls = url.substringBefore('?').endsWith(".m3u8")
            val (name, height) = when {
                isHls -> "Auto" to 10_000
                else -> when (label?.uppercase()) {
                    "HD" -> "HD" to 1080
                    "HQ" -> "HQ" to 720
                    "LQ" -> "LQ" to 360
                    else -> when {
                        url.endsWith("-hd.mp4") || url.endsWith("_hd.mp4") -> "HD" to 1080
                        url.endsWith("-hi.mp4") || url.endsWith("_hi.mp4") -> "HQ" to 720
                        url.endsWith("-lo.mp4") || url.endsWith("_lo.mp4") -> "LQ" to 360
                        else -> (label ?: "MP4") to 480
                    }
                }
            }
            if (usedLabels.add(name)) out += AzNudeSource(name, url, height, referer)
        }
        return out
    }

    fun parseDetail(html: String, code: String): AzNudeDetail? {
        if (html.isBlank()) return null
        val doc = Jsoup.parse(html, AzNudeConstants.BASE_URL)
        if (isNotFound(doc)) return null

        val title = clean(
            doc.selectFirst("meta[property=og:title]")?.attr("content").orEmpty()
                .replace(SITE_TITLE_SUFFIX, "")
                .ifBlank { doc.selectFirst("h1.single-video-title")?.text().orEmpty() }
        ).ifBlank { "Video" }

        val cover = doc.selectFirst("meta[property=og:image]")?.absUrl("content").orEmpty()

        val metaDescription = doc.selectFirst("meta[name=description]")?.attr("content").orEmpty()
        val seconds = SECONDS_REGEX.find(metaDescription)?.groupValues?.get(1)?.toLongOrNull() ?: 0L

        val stats = doc.select(".single-video-views-upload span")
        val views = stats.firstOrNull()?.text().orEmpty().let(AzNudeConstants::cleanViews)
        val date = if (stats.size > 1) stats.last()?.text().orEmpty().trim() else ""

        val celebs = (
                doc.select("h1 a.single-video-title-link[href*=\"/view/celeb/\"]") +
                        doc.select(".movie-celeb-item a[href*=\"/view/celeb/\"]")
                ).mapNotNull(::linkOf).distinctBy { it.path }
        val movie = (doc.selectFirst("h1 a[href*=\"/view/movie/\"]")
            ?: doc.selectFirst("a.movie-link[href*=\"/view/movie/\"]"))?.let(::linkOf)

        val sources = parseSources(html, AzNudeConstants.STREAM_REFERER).ifEmpty {
            doc.select("a[href$=\".mp4\"]").firstOrNull()?.absUrl("href")?.takeIf { it.isNotBlank() }
                ?.let { listOf(AzNudeSource("HD", it, 1080, AzNudeConstants.STREAM_REFERER)) }
                .orEmpty()
        }

        val related = parseVideoCards(doc).filter { it.videoCode != code }.take(MAX_RELATED)

        return AzNudeDetail(
            code = code,
            title = title,
            coverUrl = cover,
            pageUrl = doc.selectFirst("meta[property=og:url]")?.attr("content").orEmpty()
                .ifBlank { AzNudeConstants.videoUrl(code) },
            date = date,
            durationSeconds = seconds,
            views = views,
            likePercent = "",
            description = "",
            movie = movie,
            celebs = celebs,
            tags = emptyList(),
            mirrors = emptyList(),
            sources = sources,
            related = related,
        )
    }
}
