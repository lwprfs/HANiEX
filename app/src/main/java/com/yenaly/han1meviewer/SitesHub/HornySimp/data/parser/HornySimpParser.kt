package com.yenaly.han1meviewer.SitesHub.HornySimp.data.parser

import com.yenaly.han1meviewer.SitesHub.HornySimp.common.HornySimpConstants
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.model.HornySimpDetail
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.model.HornySimpEmbed
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.model.HornySimpLink
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.model.HornySimpListPage
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.model.HornySimpModelCard
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.model.HornySimpModelHeader
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.model.HornySimpModelsPage
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.model.HornySimpSuggestion
import com.yenaly.han1meviewer.logic.model.HanimeInfo
import com.yenaly.han1meviewer.util.compactCount
import org.json.JSONObject
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

object HornySimpParser {

    private val SITE_TITLE_SUFFIX = Regex("""\s*[-–|]\s*HornySimp.*$""", RegexOption.IGNORE_CASE)
    private val DIGITS = Regex("""\d[\d,.\s]*""")
    private val SRCSET_ENTRY = Regex("""(\S+)\s+(\d+)w""")
    private const val PREFERRED_CARD_WIDTH = 768

    // Home = content-views items, archives = mng-video-card, search results = theme post card
    // (article > .post-cover-wrapper + h2.title-post, no views counter).
    private const val CARD_SELECTOR =
        ".pt-cv-content-item, article.mng-video-card, article:has(.post-cover-wrapper)"

    /** WordPress thumbnail suffix, e.g. "-175x120" before the extension. */
    private val WP_SIZE_SUFFIX = Regex("""-\d+x\d+(?=\.(?:jpe?g|png|webp)(?:\?.*)?$)""", RegexOption.IGNORE_CASE)

    private fun hasNext(doc: Document): Boolean {

        doc.selectFirst("ul.pt-cv-pagination[data-currentpage][data-totalpages]")?.let { bar ->
            val cur = bar.attr("data-currentpage").toIntOrNull()
            val total = bar.attr("data-totalpages").toIntOrNull()
            if (cur != null && total != null) return cur < total
        }
        return doc.selectFirst("link[rel=next][href]") != null ||
                doc.selectFirst("a.next.page-numbers[href], a.next[href]") != null ||
                // Search results use the theme's "Older Posts" pager (.nav-previous links to page N+1).
                doc.selectFirst(".nav-links .nav-previous a[href]") != null
    }

    private fun currentPage(doc: Document): Int? =
        doc.selectFirst("ul.pt-cv-pagination[data-currentpage]")
            ?.attr("data-currentpage")?.toIntOrNull()

    private fun Element.coverOf(): String {
        val img = selectFirst("img") ?: return ""
        val srcset = img.attr("srcset")
        if (srcset.isNotBlank()) {
            val best = SRCSET_ENTRY.findAll(srcset)
                .map { it.groupValues[1] to (it.groupValues[2].toIntOrNull() ?: 0) }
                .filter { it.second > 0 }
                .minByOrNull { kotlin.math.abs(it.second - PREFERRED_CARD_WIDTH) }
            if (best != null) {
                val abs = runCatching { java.net.URI(img.baseUri()).resolve(best.first).toString() }
                    .getOrDefault(best.first)
                if (abs.startsWith("http")) return abs
            }
        }
        for (attr in listOf("src", "data-src", "data-lazy-src")) {
            val v = img.absUrl(attr)
            if (v.isNotBlank() && !v.startsWith("data:")) return upscaleThumb(v)
        }
        return ""
    }

    /**
     * Search cards only ship a 175x120 thumbnail. The un-suffixed upload is always present,
     * so use it for a sharp card instead of a blurry upscaled thumb.
     */
    private fun upscaleThumb(url: String): String {
        val m = WP_SIZE_SUFFIX.find(url) ?: return url
        val w = m.value.removePrefix("-").substringBefore('x').toIntOrNull() ?: return url
        return if (w < 300) url.removeRange(m.range) else url
    }

    /** Image URL that survives lazy-loading attributes. */
    private fun Element.imageUrl(): String {
        val img = selectFirst("img") ?: return ""
        for (attr in listOf("src", "data-src", "data-lazy-src")) {
            val v = img.absUrl(attr)
            if (v.isNotBlank() && !v.startsWith("data:")) return v
        }
        return ""
    }

    private fun countOf(text: String?): String? {
        val digits = DIGITS.find(text.orEmpty())?.value
            ?.filter { it.isDigit() }?.toLongOrNull() ?: return null
        return digits.compactCount()
    }

    fun parseListPage(html: String): HornySimpListPage {
        val doc = Jsoup.parse(html, HornySimpConstants.BASE_URL)
        val items = doc.select(CARD_SELECTOR).mapNotNull(::parseCard)
        return HornySimpListPage(
            items = items.distinctBy { it.videoCode },
            hasNext = hasNext(doc),
            currentPage = currentPage(doc),
            model = parseModelHeader(doc),
        )
    }

    internal fun parseCard(el: Element): HanimeInfo? {
        val link = el.selectFirst("a.mng-thumb-link[href]")
            ?: el.selectFirst("a.pt-cv-href-thumbnail[href]")
            ?: el.selectFirst(".mng-video-title a[href], .pt-cv-title a[href], h2.title-post a[href]")
            ?: el.selectFirst(".post-cover a[href]")
            ?: return null
        val code = HornySimpConstants.codeFromUrl(link.absUrl("href")) ?: return null
        val title = el.selectFirst(".mng-video-title a, .pt-cv-title a, h2.title-post a")?.text().orEmpty().trim()
            .ifBlank { link.attr("title").trim() }
            .ifBlank { el.selectFirst("img")?.attr("alt").orEmpty().substringBefore(" - HornySimp").trim() }
        if (title.isBlank()) return null
        return HanimeInfo(
            title = title,
            coverUrl = el.coverOf(),
            videoCode = code,
            views = countOf(el.selectFirst(".mng-card-views")?.text()),
            uploadTime = (el.selectFirst(".mng-card-date") ?: el.selectFirst("time.entry-date"))
                ?.text()?.trim()?.ifBlank { null },
            itemType = HanimeInfo.NORMAL,
        )
    }

    private fun parseModelHeader(doc: Document): HornySimpModelHeader? {
        doc.selectFirst("header.mng-model-header")?.let { header ->
            val name = header.selectFirst("h1")?.text().orEmpty().trim()
            if (name.isBlank()) return@let
            return HornySimpModelHeader(
                name = name,
                avatarUrl = header.selectFirst("img.mng-model-avatar")?.absUrl("src").orEmpty(),
                bio = header.selectFirst(".mng-model-bio")?.text().orEmpty().trim(),
            )
        }
        // Tag archives: header.mng-tag-header > h1.mng-tag-heading + .mng-tag-seo-desc
        doc.selectFirst("header.mng-tag-header")?.let { header ->
            val name = header.selectFirst("h1")?.text().orEmpty().trim()
            if (name.isBlank()) return@let
            return HornySimpModelHeader(
                name = name,
                avatarUrl = "",
                bio = header.selectFirst(".mng-tag-seo-desc")?.text().orEmpty().trim(),
                isTag = true,
            )
        }
        return null
    }

    fun parseModelsPage(html: String): HornySimpModelsPage {
        val doc = Jsoup.parse(html, HornySimpConstants.BASE_URL)
        val items = doc.select("article.mng-directory-card").mapNotNull { card ->
            val a = card.selectFirst("a[href]") ?: return@mapNotNull null
            val slug = HornySimpConstants.modelSlugFromUrl(a.absUrl("href")) ?: return@mapNotNull null
            val name = card.selectFirst(".mng-directory-name")?.text().orEmpty().trim()
                .ifBlank { card.selectFirst("img")?.attr("alt").orEmpty().trim() }
            if (name.isBlank()) return@mapNotNull null
            HornySimpModelCard(
                slug = slug,
                name = name,
                avatarUrl = card.imageUrl(),
                videoCount = card.selectFirst(".mng-directory-count")?.text().orEmpty().trim(),
            )
        }
        return HornySimpModelsPage(
            items = items.distinctBy { it.slug },
            hasNext = hasNext(doc),
        )
    }

    /**
     * `GET /wp-json/mng/v1/suggest?q=` → {"query","total","results":[{id,name,slug,type,badge,
     * label,count,url,avatar}]}. `avatar` is null for tags.
     */
    fun parseSuggestions(json: String): List<HornySimpSuggestion> {
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return emptyList()
        val arr = root.optJSONArray("results") ?: return emptyList()
        val out = ArrayList<HornySimpSuggestion>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val name = o.optString("name").trim()
            val slug = o.optString("slug").trim()
            if (name.isBlank() || slug.isBlank()) continue
            out += HornySimpSuggestion(
                id = o.optLong("id"),
                name = name,
                slug = slug,
                type = o.optString("type"),
                badge = o.optString("badge"),
                label = o.optString("label"),
                count = o.optInt("count"),
                url = o.optString("url"),
                avatarUrl = if (o.isNull("avatar")) "" else o.optString("avatar"),
            )
        }
        return out.distinctBy { it.type + ":" + it.slug }
    }

    private fun link(a: Element) = HornySimpLink(a.text().trim(), a.absUrl("href"))

    fun parseDetail(html: String, code: String): HornySimpDetail? {
        val doc = Jsoup.parse(html, HornySimpConstants.BASE_URL)
        val article = doc.selectFirst("article.hscp-post-article") ?: doc
        val title = article.selectFirst("h1.hscp-main-title")?.text().orEmpty().trim()
            .ifBlank {
                doc.selectFirst("meta[property=og:title]")?.attr("content").orEmpty()
                    .replace(SITE_TITLE_SUFFIX, "").trim()
            }
        if (title.isBlank()) return null

        val embeds = doc.select("#mng-player-container iframe.hscp-video-iframe").mapIndexedNotNull { i, f ->
            val src = f.absUrl("src").takeIf { it.startsWith("http") }
                ?: f.absUrl("data-src").takeIf { it.startsWith("http") }
                ?: return@mapIndexedNotNull null
            val server = f.id().substringAfterLast('-').toIntOrNull() ?: (i + 1)
            HornySimpEmbed(server = server, url = src)
        }.distinctBy { it.url }

        val categories = article.select("nav.hscp-breadcrumbs a.hscp-bc-link[href]")
            .map(::link)
            .filter { it.title.isNotBlank() && !it.title.equals("Home", ignoreCase = true) }
            .distinctBy { it.url }

        val tags = article.select(".hscp-primary-tags-row a.hscp-tag-pill[href]")
            .map(::link).filter { it.title.isNotBlank() }.distinctBy { it.url }

        val models = article.select(".hscp-models-row a.hscp-model-chip[href]").mapNotNull { a ->
            val name = a.selectFirst(".hscp-model-chip-name")?.text().orEmpty().trim()
                .ifBlank { a.text().trim() }
            if (name.isBlank()) return@mapNotNull null
            HornySimpLink(
                title = name,
                url = a.absUrl("href"),
                imageUrl = a.selectFirst("img")?.absUrl("src").orEmpty(),
            )
        }.distinctBy { it.url }

        val description = article.select(".hscp-desc-article-body p")
            .joinToString("\n\n") { it.text().trim() }.trim()

        val cover = doc.selectFirst("meta[property=og:image]")?.absUrl("content").orEmpty()
            .ifBlank { doc.selectFirst("meta[property=og:image]")?.attr("content").orEmpty() }

        val related = doc.select(".hscp-related-item")
            .mapNotNull(::parseCard)
            .filter { it.videoCode != code }

        return HornySimpDetail(
            code = code,
            title = title,
            coverUrl = cover,
            pageUrl = HornySimpConstants.videoUrl(code),
            date = article.selectFirst(".hscp-stat-date")?.text().orEmpty().trim(),
            views = countOf(article.selectFirst("#mng-views-count")?.text()).orEmpty(),
            ratingPercent = article.selectFirst("#mng-rating-percent")?.text()
                ?.filter { it.isDigit() }?.toIntOrNull(),
            description = description,
            durationSeconds = 0L,
            categories = categories,
            tags = tags,
            models = models,
            embeds = embeds,
            sources = emptyList(),
            related = related.distinctBy { it.videoCode },
        )
    }
}
