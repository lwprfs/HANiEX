package com.yenaly.han1meviewer.SitesHub.JavGuru.data.parser

import android.util.Base64
import com.yenaly.han1meviewer.SitesHub.JavGuru.common.JavGuruConstants
import com.yenaly.han1meviewer.SitesHub.JavGuru.data.model.JavGuruComment
import com.yenaly.han1meviewer.SitesHub.JavGuru.data.model.JavGuruComments
import com.yenaly.han1meviewer.SitesHub.JavGuru.data.model.JavGuruDetail
import com.yenaly.han1meviewer.SitesHub.JavGuru.data.model.JavGuruEntity
import com.yenaly.han1meviewer.SitesHub.JavGuru.data.model.JavGuruIndexPage
import com.yenaly.han1meviewer.SitesHub.JavGuru.data.model.JavGuruLink
import com.yenaly.han1meviewer.SitesHub.JavGuru.data.model.JavGuruListPage
import com.yenaly.han1meviewer.SitesHub.JavGuru.data.model.JavGuruServer
import com.yenaly.han1meviewer.logic.model.HanimeInfo
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import java.net.URLDecoder

object JavGuruParser {

    private val PAGES_REGEX = Regex("""Page\s+(\d+)\s+of\s+([\d,]+)""")
    private val IFRAME_VAR_REGEX = Regex(
        """var\s+(\w+)\s*=\s*\{[^{}]*?"iframe_url"\s*:\s*"([^"]+)""""
    )
    private val IFRAME_ANY_REGEX = Regex(""""iframe_url"\s*:\s*"([^"]+)"""")
    private val JAV_CODE_REGEX = Regex("""\b(\d{0,3}[A-Za-z]{2,7})[-_]?(\d{2,5})\b""")

    fun extractJavCode(title: String): String? {
        val m = JAV_CODE_REGEX.find(title.substringAfter(']', title)) ?: return null
        return "${m.groupValues[1].uppercase()}-${m.groupValues[2]}"
    }

    fun extractCode(url: String): String? {
        val path = runCatching { java.net.URI(url.replace(" ", "%20")).rawPath }.getOrNull()
            ?: return null
        return JavGuruConstants.videoIdFromPath(path)
    }

    fun parseListPage(html: String): JavGuruListPage {
        val doc = Jsoup.parse(html, JavGuruConstants.BASE_URL)
        val scope = doc.selectFirst("main#main") ?: doc
        val items = scope.select("div.inside-article")
            .filter { it.selectFirst("div.imgg") != null }
            .mapNotNull(::parseCard)
            .distinctBy { it.videoCode }

        val hasNext = doc.selectFirst("a.next.page-numbers, a.nextpostslink") != null ||
            PAGES_REGEX.find(doc.selectFirst("div.wp-pagenavi span.pages")?.text().orEmpty())
                ?.let { m ->
                    val cur = m.groupValues[1].toIntOrNull() ?: return@let false
                    val total = m.groupValues[2].replace(",", "").toIntOrNull() ?: return@let false
                    cur < total
                } == true
        return JavGuruListPage(items = items, hasNext = hasNext && items.isNotEmpty())
    }

    fun parseRankPage(html: String): JavGuruListPage {
        val doc = Jsoup.parse(html, JavGuruConstants.BASE_URL)
        val items = doc.select(".rank-item").mapNotNull { el ->
            val a = el.selectFirst(".rank-title a[href]") ?: el.selectFirst("a[href]") ?: return@mapNotNull null
            val code = extractCode(a.absUrl("href")) ?: return@mapNotNull null
            val img = el.selectFirst("img")
            HanimeInfo(
                title = a.text().trim().ifBlank { img?.attr("alt").orEmpty() },
                coverUrl = imageUrl(img),
                videoCode = code,
                itemType = HanimeInfo.NORMAL,
            )
        }.distinctBy { it.videoCode }
        if (items.isNotEmpty()) return JavGuruListPage(items = items, hasNext = false)
        val cards = parseListPage(html).items
        if (cards.isNotEmpty()) return JavGuruListPage(items = cards, hasNext = false)
        val scope = doc.selectFirst("main#main") ?: doc
        val generic = scope.select("a[href]").mapNotNull { a ->
            val img = a.selectFirst("img") ?: return@mapNotNull null
            val code = extractCode(a.absUrl("href")) ?: return@mapNotNull null
            HanimeInfo(
                title = img.attr("alt").ifBlank { a.attr("title") }.ifBlank { a.text() }.trim(),
                coverUrl = imageUrl(img),
                videoCode = code,
                itemType = HanimeInfo.NORMAL,
            )
        }.distinctBy { it.videoCode }
        return JavGuruListPage(items = generic, hasNext = false)
    }

    private fun imageUrl(img: Element?): String {
        if (img == null) return ""
        return listOf(
            img.absUrl("src"),
            img.absUrl("data-src"),
            img.absUrl("data-lazy-src"),
            img.absUrl("data-original"),
        ).firstOrNull { it.isNotBlank() && !it.startsWith("data:") }.orEmpty()
    }

    private fun parseCard(el: Element): HanimeInfo? {
        val link = el.selectFirst("div.imgg a[href]") ?: el.selectFirst("h2 a[href]") ?: return null
        val code = extractCode(link.absUrl("href")) ?: return null
        val img = el.selectFirst("div.imgg img")
        val title = el.selectFirst("h2 a")?.let { it.attr("title").ifBlank { it.text() } }
            .orEmpty().trim()
            .ifBlank { img?.attr("alt").orEmpty().trim() }
        return HanimeInfo(
            title = title,
            coverUrl = imageUrl(img),
            videoCode = code,
            itemType = HanimeInfo.NORMAL,
        )
    }

    private fun linkFor(a: Element): JavGuruLink? {
        val path = runCatching { java.net.URI(a.absUrl("href").replace(" ", "%20")).rawPath }
            .getOrNull() ?: return null
        val segments = path.trim('/').split('/').filter { it.isNotEmpty() }
        if (segments.size < 2) return null
        val type = segments[0]
        if (type !in JavGuruConstants.ENTITY_TYPES) return null
        val raw = segments[1]
        val group = runCatching { URLDecoder.decode(raw.replace("+", "%2B"), "UTF-8") }
            .getOrDefault(raw)
        val title = a.text().trim().ifBlank { group }
        return JavGuruLink(title, type, group)
    }

    private val COUNT_REGEX = Regex("""(\d[\d,]*)""")

    fun parseIndexPage(html: String): JavGuruIndexPage {
        val doc = Jsoup.parse(html, JavGuruConstants.BASE_URL)
        val scope = doc.selectFirst("main#main") ?: doc.selectFirst("main") ?: doc
        val seen = HashSet<String>()
        val items = scope.select("a[href]").mapNotNull { a ->
            val link = linkFor(a) ?: return@mapNotNull null
            if (!seen.add(link.type + "/" + link.group)) return@mapNotNull null
            val name = (a.selectFirst(".actrees-name, .tagname")?.text()
                ?: a.ownText().ifBlank { a.text() }
                    .replace(Regex("""\(\d[\d,]*\)\s*$"""), "")).trim()
            if (name.isBlank()) return@mapNotNull null
            val countSource = a.selectFirst(".tagg")?.text()
                ?: a.select("span").lastOrNull { COUNT_REGEX.containsMatchIn(it.text()) }?.text()
                ?: a.parent()?.takeIf { it.tagName() == "li" }?.ownText()
                ?: ""
            val count = COUNT_REGEX.find(countSource)?.groupValues?.get(1).orEmpty()
            JavGuruEntity(
                title = name,
                type = link.type,
                group = link.group,
                count = count,
                imageUrl = imageUrl(a.selectFirst("img")),
            )
        }
        val hasNext = doc.selectFirst("a.next.page-numbers, a.nextpostslink") != null
        return JavGuruIndexPage(items = items, hasNext = hasNext && items.isNotEmpty())
    }

    private fun decodeIframe(raw: String): String? = runCatching {
        val clean = raw.replace("\\/", "/").trim()
        val bytes = runCatching { Base64.decode(clean, Base64.DEFAULT) }
            .getOrElse { Base64.decode(clean, Base64.URL_SAFE or Base64.NO_PADDING) }
        String(bytes).takeIf { it.startsWith("http") }
    }.getOrNull()

    fun parseServers(html: String, doc: org.jsoup.nodes.Document): List<JavGuruServer> {
        val labels = doc.select("a.wp-btn-iframe__shortcode[data-localize]").associate {
            it.attr("data-localize") to
                it.text().trim().removePrefix("STREAM").removePrefix("Stream").trim()
        }
        val byVar = IFRAME_VAR_REGEX.findAll(html).mapNotNull { m ->
            val url = decodeIframe(m.groupValues[2]) ?: return@mapNotNull null
            (labels[m.groupValues[1]]?.takeIf { it.isNotBlank() }) to url
        }.toList()
        val pairs = byVar.ifEmpty {
            IFRAME_ANY_REGEX.findAll(html).mapNotNull { decodeIframe(it.groupValues[1]) }
                .map { null to it }.toList()
        }
        val seen = HashSet<String>()
        return pairs.filter { seen.add(it.second) }.mapIndexed { index, (name, url) ->
            JavGuruServer(name ?: "SERVER ${index + 1}", url)
        }
    }

    fun parseDetail(html: String, code: String): JavGuruDetail? {
        val doc = Jsoup.parse(html, JavGuruConstants.BASE_URL)
        val title = doc.selectFirst("h1.titl")?.text()?.trim().orEmpty()
        if (title.isBlank()) return null

        val cover = (doc.selectFirst(".large-screenimg img") ?: doc.selectFirst(".large-screenshot img"))
            ?.let(::imageUrl).orEmpty()

        val info = doc.selectFirst("div.infoleft")
        fun valueOf(label: String): String = info?.select("li")?.firstOrNull {
            it.selectFirst("strong")?.text()?.trim()?.startsWith(label, ignoreCase = true) == true
        }?.ownText()?.trim().orEmpty()

        val links = info?.select("li a[href]")?.mapNotNull(::linkFor).orEmpty()
        fun linksOf(type: String) = links.filter { it.type == type }.distinctBy { it.group }

        val views = doc.selectFirst(".jav555 .javstats")?.text().orEmpty()
            .substringBefore("views").trim()
        val posted = doc.selectFirst("span.thedate")?.text().orEmpty()
            .substringAfter("Posted:").trim()
        val likes = doc.selectFirst(".wp_ulike_counter_up")
            ?.attr("data-ulike-counter-value").orEmpty().trim().removePrefix("+")

        val related = doc.select("div.woo-sc-related-posts li").mapNotNull { li ->
            val a = li.selectFirst("a.thumbnail[href]") ?: li.selectFirst("a[href]") ?: return@mapNotNull null
            val id = extractCode(a.absUrl("href")) ?: return@mapNotNull null
            val img = li.selectFirst("img")
            HanimeInfo(
                title = img?.attr("alt").orEmpty().ifBlank {
                    li.selectFirst("a.related-title")?.attr("title").orEmpty()
                },
                coverUrl = imageUrl(img),
                videoCode = id,
                itemType = HanimeInfo.NORMAL,
            )
        }.filter { it.videoCode != code }.distinctBy { it.videoCode }

        return JavGuruDetail(
            code = code,
            title = title,
            coverUrl = cover,
            pageUrl = JavGuruConstants.videoUrl(code),
            javCode = valueOf("Code"),
            release = valueOf("Release"),
            posted = posted,
            views = views,
            likes = likes,
            actresses = linksOf("actress"),
            actors = linksOf("actor"),
            makers = linksOf("maker"),
            labels = linksOf("studio"),
            directors = linksOf("director"),
            categories = linksOf("category"),
            tags = linksOf("tag"),
            servers = parseServers(html, doc),
            related = related,
            comments = parseComments(doc, html),
        )
    }

    private val COMMENT_ID_REGEX = Regex("wpd-comm-(\\d+)_(\\d+)")
    private val COMMENT_LEVEL_REGEX = Regex("wpd_comment_level-(\\d+)")
    private val NONCE_NAME_REGEX = Regex("\"nonceName\":\"([^\"]+)\"")
    private val BR_REGEX = Regex("(?i)<br\\s*/?>")
    private val P_END_REGEX = Regex("(?i)</p>\\s*")
    private val BLANK_LINES_REGEX = Regex("\n{3,}")

    fun parseComments(html: String): JavGuruComments =
        parseComments(Jsoup.parse(html, JavGuruConstants.BASE_URL), html)

    fun parseComments(doc: org.jsoup.nodes.Document, html: String = ""): JavGuruComments {
        doc.outputSettings().prettyPrint(false)
        val items = doc.select("div.wpd-comment").mapNotNull { el ->
            val ids = COMMENT_ID_REGEX.find(el.id()) ?: return@mapNotNull null
            val textEl = el.selectFirst(".wpd-comment-text") ?: return@mapNotNull null
            val raw = textEl.html().replace(BR_REGEX, "\n").replace(P_END_REGEX, "\n\n")
            val text = Jsoup.parse(raw).wholeText().replace(BLANK_LINES_REGEX, "\n\n").trim()
            if (text.isBlank()) return@mapNotNull null
            JavGuruComment(
                id = ids.groupValues[1],
                parentId = ids.groupValues[2],
                depth = COMMENT_LEVEL_REGEX.find(el.className())?.groupValues?.get(1)?.toIntOrNull() ?: 1,
                author = el.selectFirst(".wpd-comment-author")?.text()?.trim().orEmpty().ifBlank { "Anonymous" },
                text = text,
                date = el.selectFirst(".wpd-comment-date")?.text()?.trim().orEmpty(),
                replyTo = el.selectFirst(".wpd-reply-to a")?.text()?.trim().orEmpty(),
            )
        }.distinctBy { it.id }
        val count = doc.selectFirst(".wpd-thread-info")?.attr("data-comments-count")
            ?.toIntOrNull() ?: items.size
        val nonceName = NONCE_NAME_REGEX.find(html)?.groupValues?.get(1) ?: "wpdiscuz_nonce"
        return JavGuruComments(count = count, items = items, nonceName = nonceName)
    }
}
