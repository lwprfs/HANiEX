package com.yenaly.han1meviewer.SitesHub.HornySimp.data.parser

import com.yenaly.han1meviewer.SitesHub.HornySimp.common.HornySimpConstants
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.model.HornySimpDetail
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.model.HornySimpEmbed
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.model.HornySimpLink
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.model.HornySimpListPage
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.model.HornySimpModelCard
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.model.HornySimpModelHeader
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.model.HornySimpModelsPage
import com.yenaly.han1meviewer.logic.model.HanimeInfo
import com.yenaly.han1meviewer.util.compactCount
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

object HornySimpParser {

    private val SITE_TITLE_SUFFIX = Regex("""\s*[-–|]\s*HornySimp.*$""", RegexOption.IGNORE_CASE)
    private val DIGITS = Regex("""\d[\d,.\s]*""")
    private val SRCSET_ENTRY = Regex("""(\S+)\s+(\d+)w""")
    private const val PREFERRED_CARD_WIDTH = 768

    private const val CARD_SELECTOR = ".pt-cv-content-item, article.mng-video-card"

    private fun hasNext(doc: Document): Boolean {

        doc.selectFirst("ul.pt-cv-pagination[data-currentpage][data-totalpages]")?.let { bar ->
            val cur = bar.attr("data-currentpage").toIntOrNull()
            val total = bar.attr("data-totalpages").toIntOrNull()
            if (cur != null && total != null) return cur < total
        }
        return doc.selectFirst("link[rel=next][href]") != null ||
                doc.selectFirst("a.next.page-numbers[href], a.next[href]") != null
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
            ?: el.selectFirst(".mng-video-title a[href], .pt-cv-title a[href]")
            ?: return null
        val code = HornySimpConstants.codeFromUrl(link.absUrl("href")) ?: return null
        val title = el.selectFirst(".mng-video-title a, .pt-cv-title a")?.text().orEmpty().trim()
            .ifBlank { link.attr("title").trim() }
            .ifBlank { el.selectFirst("img")?.attr("alt").orEmpty().substringBefore(" - HornySimp").trim() }
        if (title.isBlank()) return null
        return HanimeInfo(
            title = title,
            coverUrl = el.coverOf(),
            videoCode = code,
            views = countOf(el.selectFirst(".mng-card-views")?.text()),
            uploadTime = el.selectFirst(".mng-card-date")?.text()?.trim()?.ifBlank { null },
            itemType = HanimeInfo.NORMAL,
        )
    }

    private fun parseModelHeader(doc: Document): HornySimpModelHeader? {
        val header = doc.selectFirst("header.mng-model-header") ?: return null
        val name = header.selectFirst("h1")?.text().orEmpty().trim()
        if (name.isBlank()) return null
        return HornySimpModelHeader(
            name = name,
            avatarUrl = header.selectFirst("img.mng-model-avatar")?.absUrl("src").orEmpty(),
            bio = header.selectFirst(".mng-model-bio")?.text().orEmpty().trim(),
        )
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
                avatarUrl = card.selectFirst("img")?.absUrl("src").orEmpty(),
                videoCount = card.selectFirst(".mng-directory-count")?.text().orEmpty().trim(),
            )
        }
        return HornySimpModelsPage(
            items = items.distinctBy { it.slug },
            hasNext = hasNext(doc),
        )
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
