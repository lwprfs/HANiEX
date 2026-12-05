package com.yenaly.han1meviewer.SitesHub.JavDock.data.parser

import com.yenaly.han1meviewer.SitesHub.JavDock.common.JavDockConstants
import com.yenaly.han1meviewer.SitesHub.JavDock.data.model.JavDockDetail
import com.yenaly.han1meviewer.SitesHub.JavDock.data.model.JavDockEntity
import com.yenaly.han1meviewer.SitesHub.JavDock.data.model.JavDockEntityPage
import com.yenaly.han1meviewer.SitesHub.JavDock.data.model.JavDockLink
import com.yenaly.han1meviewer.SitesHub.JavDock.data.model.JavDockListPage
import com.yenaly.han1meviewer.SitesHub.JavDock.data.model.JavDockPlayerInfo
import com.yenaly.han1meviewer.logic.model.HanimeInfo
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

object JavDockParser {

    private val COUNT_REGEX = Regex("""^\s*([\d,.]+)\s+videos?\s*$""", RegexOption.IGNORE_CASE)
    private val SITE_TITLE_SUFFIX = Regex("""\s*[-–|]\s*JAVDOCK.*$""", RegexOption.IGNORE_CASE)

    /**
     * Listings expose numbered page links (`.../page/N/`). The next page exists when the
     * link for the following number is present.
     */
    private fun nextUrl(doc: Document, currentUrl: String): String? {
        val next = JavDockConstants.pageOf(currentUrl) + 1
        val suffix = "/page/$next/"
        return doc.select("a[href]")
            .map { it.absUrl("href") }
            .firstOrNull { it.isNotBlank() && JavDockConstants.cleanPath(it).endsWith(suffix) }
    }

    private fun Element.coverOf(): String {
        val img = selectFirst("img") ?: return ""
        for (attr in listOf("data-lazy-src", "data-src", "src", "data-wpsrc")) {
            val v = img.absUrl(attr)
            if (v.isNotBlank() && !v.startsWith("data:")) return v
        }
        return ""
    }

    private fun Element.cardTitle(): String =
        selectFirst("a.text-secondary")?.text().orEmpty().trim()
            .ifBlank { selectFirst("img")?.attr("alt").orEmpty().trim() }

    fun parseListPage(html: String, url: String): JavDockListPage {
        val doc = Jsoup.parse(html, JavDockConstants.BASE_URL)
        return JavDockListPage(
            items = parseVideoCards(doc).distinctBy { it.videoCode },
            nextUrl = nextUrl(doc, url),
        )
    }

    private fun parseVideoCards(doc: Document): List<HanimeInfo> =
        doc.select(".thumbnail").mapNotNull(::parseVideoCard)

    internal fun parseVideoCard(el: Element): HanimeInfo? {
        val link = el.selectFirst("a[href*=/video/]") ?: return null
        val code = JavDockConstants.codeFromUrl(link.absUrl("href")) ?: return null
        val title = el.cardTitle()
        if (title.isBlank()) return null
        val duration = el.select("span.bottom-1.right-1").firstOrNull()?.text()?.trim()
            ?.ifBlank { null }
        return HanimeInfo(
            title = title,
            coverUrl = el.coverOf(),
            videoCode = code,
            duration = duration,
            itemType = HanimeInfo.NORMAL,
        )
    }

    fun parseEntityPage(
        html: String,
        kind: JavDockConstants.EntityKind,
        url: String,
    ): JavDockEntityPage {
        val doc = Jsoup.parse(html, JavDockConstants.BASE_URL)
        val byPath = LinkedHashMap<String, JavDockEntity>()
        doc.select("a[href]").forEach { a ->
            if (a.parents().any { it.hasClass("thumbnail") }) return@forEach
            val path = JavDockConstants.cleanPath(a.absUrl("href"))
            if (!kind.itemRegex.matches(path)) return@forEach
            val key = path.trimEnd('/')
            val h4 = a.selectFirst("h4")?.text().orEmpty().trim()
            val text = h4.ifBlank { a.text().trim() }
            val count = COUNT_REGEX.find(a.selectFirst("p")?.text().orEmpty())?.groupValues?.get(1)
                ?: COUNT_REGEX.find(text)?.groupValues?.get(1)
            val existing = byPath[key]
            if (count != null && COUNT_REGEX.matches(text) && h4.isBlank()) {
                if (existing != null) byPath[key] = existing.copy(count = count)
                return@forEach
            }
            if (text.isBlank()) {
                val cover = a.coverOf()
                if (existing != null && existing.coverUrl.isBlank() && cover.isNotBlank()) {
                    byPath[key] = existing.copy(coverUrl = cover)
                }
                return@forEach
            }
            val cover = a.coverOf()
            byPath[key] = (existing ?: JavDockEntity(text, cover, key + "/", kind)).let {
                it.copy(
                    title = text,
                    coverUrl = it.coverUrl.ifBlank { cover },
                    count = count ?: it.count,
                )
            }
        }
        // Cover-only anchors can appear before the title anchor; fill covers by path.
        doc.select("a[href]").forEach { a ->
            val path = JavDockConstants.cleanPath(a.absUrl("href")).trimEnd('/')
            val e = byPath[path] ?: return@forEach
            if (e.coverUrl.isBlank()) {
                val c = a.coverOf()
                if (c.isNotBlank()) byPath[path] = e.copy(coverUrl = c)
            }
        }
        return JavDockEntityPage(items = byPath.values.toList(), nextUrl = nextUrl(doc, url))
    }

    private fun durationSeconds(text: String): Long {
        val parts = text.trim().split(':').mapNotNull { it.trim().toLongOrNull() }
        if (parts.isEmpty() || parts.size > 3) return 0L
        return parts.fold(0L) { acc, v -> acc * 60 + v }
    }

    private fun link(a: Element): JavDockLink =
        JavDockLink(a.attr("title").trim().ifBlank { a.text().trim() }.trim().trimStart('#'), a.absUrl("href"))

    /** Value cell of an info row such as `Code:`, `Date:`, `Studio:`. */
    private fun infoRow(doc: Document, label: String): Element? =
        doc.select("div.text-secondary").firstOrNull {
            it.selectFirst("span.mr-1")?.text()?.trim().equals(label, ignoreCase = true)
        }

    private fun Element.valueText(): String =
        clone().also { c -> c.select("span.mr-1").remove() }.text().trim()

    fun parseDetail(html: String, code: String): JavDockDetail? {
        val doc = Jsoup.parse(html, JavDockConstants.BASE_URL)
        val title = doc.selectFirst("h1")?.text().orEmpty().trim()
            .ifBlank {
                doc.selectFirst("meta[property=og:title]")?.attr("content").orEmpty()
                    .replace(SITE_TITLE_SUFFIX, "").trim()
            }
        if (title.isBlank()) return null

        val cover = doc.selectFirst("meta[property=og:image]")?.absUrl("content").orEmpty()

        val wrapper = doc.selectFirst("#player-wrapper")
        val player = wrapper?.let {
            val id = it.attr("data-ts-id").trim()
            val live = it.attr("data-ts-live").trim()
            if (id.isNotEmpty() && live.isNotEmpty()) JavDockPlayerInfo(id, live) else null
        }

        val shownCode = infoRow(doc, "Code:")?.valueText().orEmpty()
            .ifBlank { JavDockConstants.displayCode(code) }
        val date = infoRow(doc, "Date:")?.valueText().orEmpty()
        val time = infoRow(doc, "Time:")?.valueText().orEmpty()

        fun linksOf(label: String): List<JavDockLink> =
            infoRow(doc, label)?.select("a[href]")?.map(::link)
                ?.filter { it.title.isNotBlank() }?.distinctBy { it.path }.orEmpty()

        val tagLinks = linksOf("Tags:")
        val categories = tagLinks.filter { it.path.startsWith("/category/") }
        val tags = tagLinks.filter { it.path.startsWith("/tag/") }

        val related = parseVideoCards(doc)
            .filter { it.videoCode != code }
            .distinctBy { it.videoCode }

        return JavDockDetail(
            code = code,
            title = title,
            coverUrl = cover,
            pageUrl = JavDockConstants.videoUrl(code),
            displayCode = shownCode,
            date = date,
            durationSeconds = durationSeconds(time),
            models = linksOf("Pornstars:"),
            studios = linksOf("Studio:"),
            categories = categories,
            tags = tags,
            player = player,
            related = related,
        )
    }
}
