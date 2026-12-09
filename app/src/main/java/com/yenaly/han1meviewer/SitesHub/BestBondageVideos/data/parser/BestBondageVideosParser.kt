package com.yenaly.han1meviewer.SitesHub.BestBondageVideos.data.parser

import com.yenaly.han1meviewer.SitesHub.BestBondageVideos.common.BestBondageVideosConstants
import com.yenaly.han1meviewer.SitesHub.BestBondageVideos.data.model.BestBondageVideosDetail
import com.yenaly.han1meviewer.SitesHub.BestBondageVideos.data.model.BestBondageVideosLink
import com.yenaly.han1meviewer.SitesHub.BestBondageVideos.data.model.BestBondageVideosListPage
import com.yenaly.han1meviewer.logic.model.HanimeInfo
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

object BestBondageVideosParser {

    private val SITE_TITLE_SUFFIX = Regex("""\s*[-–|]\s*Best bondage videos.*$""", RegexOption.IGNORE_CASE)
    private val ISO_DURATION = Regex("""P(?:(\d+)D)?T?(?:(\d+)H)?(?:(\d+)M)?(?:(\d+)S)?""")

    private fun hasNext(doc: Document): Boolean =
        doc.selectFirst("link[rel=next][href]") != null ||
                doc.selectFirst("ul.pagination a.next[href]") != null

    private fun Element.coverOf(): String {
        val img = selectFirst("img") ?: return ""
        for (attr in listOf("data-src", "data-lazy-src", "src")) {
            val v = img.absUrl(attr)
            if (v.isNotBlank() && !v.startsWith("data:")) return v
        }
        return ""
    }

    /** `24:41` / `1:02:03` to seconds. */
    internal fun clockToSeconds(text: String): Long {
        val parts = text.trim().split(':').mapNotNull { it.trim().toLongOrNull() }
        if (parts.isEmpty() || parts.size > 3) return 0L
        return parts.fold(0L) { acc, v -> acc * 60 + v }
    }

    /** schema.org `P0DT0H39M59S` to seconds. */
    internal fun isoToSeconds(text: String): Long {
        val m = ISO_DURATION.matchEntire(text.trim()) ?: return 0L
        val (d, h, min, s) = m.destructured
        return (d.toLongOrNull() ?: 0L) * 86_400 + (h.toLongOrNull() ?: 0L) * 3_600 +
                (min.toLongOrNull() ?: 0L) * 60 + (s.toLongOrNull() ?: 0L)
    }

    fun parseListPage(html: String): BestBondageVideosListPage {
        val doc = Jsoup.parse(html, BestBondageVideosConstants.BASE_URL)
        val items = doc.select("div.wpst-grid-item div.video-block").mapNotNull(::parseCard)
        return BestBondageVideosListPage(
            items = items.distinctBy { it.videoCode },
            hasNext = hasNext(doc),
        )
    }

    internal fun parseCard(el: Element): HanimeInfo? {
        val link = el.selectFirst("a.infos[href]") ?: el.selectFirst("a.thumb[href]") ?: return null
        val code = BestBondageVideosConstants.codeFromUrl(link.absUrl("href")) ?: return null
        val title = el.selectFirst("span.title")?.text().orEmpty().trim()
            .ifBlank { link.attr("title").trim() }
            .ifBlank { el.selectFirst("img")?.attr("alt").orEmpty().trim() }
        if (title.isBlank()) return null
        val views = el.selectFirst("span.views-number")?.text().orEmpty().trim()
        val duration = el.selectFirst("span.duration")?.text().orEmpty().trim()
        return HanimeInfo(
            title = title,
            coverUrl = el.coverOf(),
            videoCode = code,
            duration = duration.ifBlank { null },
            views = views.ifBlank { null },
            itemType = HanimeInfo.NORMAL,
        )
    }

    private fun link(a: Element) = BestBondageVideosLink(a.text().trim(), a.absUrl("href"))

    fun parseDetail(html: String, code: String): BestBondageVideosDetail? {
        val doc = Jsoup.parse(html, BestBondageVideosConstants.BASE_URL)
        val title = doc.selectFirst("div.single-video-infos h1")?.text().orEmpty().trim()
            .ifBlank { doc.selectFirst("h1")?.text().orEmpty().trim() }
            .ifBlank {
                doc.selectFirst("meta[property=og:title]")?.attr("content").orEmpty()
                    .replace(SITE_TITLE_SUFFIX, "").trim()
            }
        if (title.isBlank()) return null

        val embeds = doc.select("iframe[src]")
            .map { it.absUrl("src") }
            .filter { it.startsWith("http") }
            .filterNot { url -> AD_HOSTS.any { url.contains(it, ignoreCase = true) } }
            .distinct()
        val embedMeta = doc.selectFirst("meta[itemprop=embedUrl]")?.attr("content").orEmpty()
        val allEmbeds = (embeds + listOfNotNull(embedMeta.takeIf { it.startsWith("http") })).distinct()

        val duration = doc.selectFirst("meta[itemprop=duration]")?.attr("content")
            ?.let(::isoToSeconds) ?: 0L

        val date = (doc.selectFirst("meta[itemprop=uploadDate]")?.attr("content")
            ?: doc.selectFirst("meta[property=article:published_time]")?.attr("content")).orEmpty()
            .substringBefore('T')

        val cover = doc.selectFirst("meta[property=og:image]")?.absUrl("content").orEmpty()
            .ifBlank { doc.selectFirst("meta[itemprop=thumbnailUrl]")?.absUrl("content").orEmpty() }

        val description = doc.select("div.video-description div.art-PostContent p")
            .joinToString("\n\n") { it.text().trim() }
            .trim()
            .ifBlank { doc.selectFirst("meta[property=og:description]")?.attr("content").orEmpty() }

        val views = doc.selectFirst("#video-views .views-number")?.text().orEmpty().trim()
            .ifBlank { doc.selectFirst("span.post-views-count")?.text().orEmpty().trim() }

        val labels = doc.select("div.tags-list a.label[href]")
        val categories = labels.filter { "/category/" in it.attr("href") }
            .map(::link).filter { it.title.isNotBlank() }.distinctBy { it.url }
        val tags = labels.filter { "/tag/" in it.attr("href") }
            .map(::link).filter { it.title.isNotBlank() }.distinctBy { it.url }

        val related = doc.select("section.related-videos div.video-block")
            .mapNotNull(::parseCard)
            .filter { it.videoCode != code }

        return BestBondageVideosDetail(
            code = code,
            title = title,
            coverUrl = cover,
            pageUrl = BestBondageVideosConstants.videoUrl(code),
            date = date,
            durationSeconds = duration,
            description = description,
            views = views,
            categories = categories,
            tags = tags,
            embeds = allEmbeds,
            mirrors = emptyList(),
            sources = emptyList(),
            related = related.distinctBy { it.videoCode },
        )
    }

    private val AD_HOSTS = listOf(
        "doubleclick", "googletagmanager", "magsrv", "exoclick", "juicyads", "trafficjunky",
        "openrtb-banner", "pncloudfl",
    )
}
