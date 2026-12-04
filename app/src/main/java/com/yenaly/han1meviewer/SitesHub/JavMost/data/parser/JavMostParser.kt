package com.yenaly.han1meviewer.SitesHub.JavMost.data.parser

import com.yenaly.han1meviewer.SitesHub.JavMost.common.JavMostConstants
import com.yenaly.han1meviewer.SitesHub.JavMost.data.model.JavMostDetail
import com.yenaly.han1meviewer.SitesHub.JavMost.data.model.JavMostLink
import com.yenaly.han1meviewer.SitesHub.JavMost.data.model.JavMostListPage
import com.yenaly.han1meviewer.SitesHub.JavMost.data.model.JavMostServer
import com.yenaly.han1meviewer.logic.model.HanimeInfo
import org.json.JSONObject
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import java.net.URLDecoder

object JavMostParser {

    private val PAGE_TOTAL_REGEX = Regex("""id="page_total"\s+value="(\d+)"""")
    private val UPDATE_PAGE_REGEX = Regex("""id="update_page"\s+value="(\d+)"""")
    private val RELEASE_REGEX = Regex("""Release\s*(\d{4}-\d{2}-\d{2})""")
    private val PLAYER_VALUE_REGEX = Regex("""var\s+YWRzMQo\s*=\s*'([^']+)'""")
    private val PLAYER_ENDPOINT_REGEX = Regex("""url_source\s*=\s*\w+\s*\+\s*'([^'/]+)/?'""")
    private val SELECT_PART_REGEX = Regex(
        """select_part\(\s*'([^']*)'\s*,\s*'([^']*)'\s*,\s*this\s*,\s*'(parent|child)'\s*,\s*'([^']*)'\s*,\s*'([^']*)'\s*,\s*'([^']*)'"""
    )
    private val JAV_CODE_REGEX = Regex("""\b(\d{0,3}[A-Za-z]{2,7})[-_]?(\d{2,5})\b""")

    fun extractJavCode(title: String): String? {
        val m = JAV_CODE_REGEX.find(title) ?: return null
        return "${m.groupValues[1].uppercase()}-${m.groupValues[2]}"
    }

    /** `https://www.javmost.ws/PBD-428/` -> `PBD-428`. */
    fun extractCode(url: String): String? {
        val path = runCatching { java.net.URI(url.replace(" ", "%20")).path }.getOrNull()
            ?: return null
        val first = path.trim('/').substringBefore('/')
        if (first.isEmpty()) return null
        return runCatching { URLDecoder.decode(first, "UTF-8") }.getOrDefault(first)
    }

    private fun isVideoUrl(url: String): Boolean {
        val code = extractCode(url) ?: return false
        val path = runCatching { java.net.URI(url.replace(" ", "%20")).path }.getOrNull().orEmpty()
        return path.trim('/') == code || path.trim('/') == java.net.URLEncoder.encode(code, "UTF-8")
    }

    /** Page 1 of any listing / search (HTML). */
    fun parseListPage(html: String, page: Int = 1): JavMostListPage {
        val doc = Jsoup.parse(html, JavMostConstants.BASE_URL)
        val scope = doc.selectFirst("#content-update") ?: doc
        val items = scope.select("div.card").mapNotNull(::parseCard)
            .distinctBy { it.videoCode }
        val total = PAGE_TOTAL_REGEX.find(html)?.groupValues?.get(1)?.toIntOrNull()
        val current = UPDATE_PAGE_REGEX.find(html)?.groupValues?.get(1)?.toIntOrNull() ?: page
        val hasNext = if (total != null) current * JavMostConstants.PAGE_SIZE < total
        else items.size >= JavMostConstants.PAGE_SIZE
        return JavMostListPage(items = items, hasNext = hasNext && items.isNotEmpty())
    }

    private fun parseCard(el: Element): HanimeInfo? {
        val link = el.selectFirst("a[href]") ?: return null
        val url = link.absUrl("href")
        if (!isVideoUrl(url)) return null
        val code = extractCode(url) ?: return null
        val img = el.selectFirst("img.card-img-top, img.card-img")
        val cover = listOf(
            el.selectFirst("picture source")?.absUrl("data-srcset").orEmpty(),
            img?.absUrl("data-src").orEmpty(),
            img?.absUrl("src").orEmpty(),
        ).firstOrNull {
            it.isNotBlank() && !it.startsWith("data:") && !it.contains("preload")
        }.orEmpty()
        val fullName = el.selectFirst("h2.card-title")?.text().orEmpty().trim()
        val title = if (fullName.isBlank()) code else "$code $fullName"
        return HanimeInfo(
            title = title,
            coverUrl = cover,
            videoCode = code,
            itemType = HanimeInfo.NORMAL,
        )
    }

    /** Pages 2+ (JSON from the `showlist2` pager). */
    fun parseJsonPage(body: String, page: Int): JavMostListPage {
        val json = JSONObject(body)
        val result = json.optJSONArray("result")
        val items = buildList {
            if (result != null) for (i in 0 until result.length()) {
                val o = result.optJSONObject(i) ?: continue
                val code = o.optString("name").ifBlank { extractCode(o.optString("url")).orEmpty() }
                if (code.isBlank()) continue
                val full = Jsoup.parse(o.optString("full_name")).text().trim()
                add(
                    HanimeInfo(
                        title = if (full.isBlank()) code else "$code $full",
                        coverUrl = o.optString("cover"),
                        videoCode = code,
                        itemType = HanimeInfo.NORMAL,
                    )
                )
            }
        }.distinctBy { it.videoCode }
        val total = json.optInt("total", -1)
        val hasNext = if (total >= 0) page * JavMostConstants.PAGE_SIZE < total
        else items.size >= JavMostConstants.PAGE_SIZE
        return JavMostListPage(items = items, hasNext = hasNext && items.isNotEmpty())
    }

    private fun linkFor(a: Element, segment: String, type: String): JavMostLink? {
        val href = a.attr("href")
        val marker = "/$segment/"
        val idx = href.indexOf(marker)
        if (idx < 0) return null
        val raw = href.substring(idx + marker.length).trim('/')
        if (raw.isEmpty()) return null
        val group = runCatching { URLDecoder.decode(raw, "UTF-8") }.getOrDefault(raw)
        val title = a.text().trim().ifBlank { group }
        return JavMostLink(title, type, group)
    }

    fun parseDetail(html: String, code: String): JavMostDetail? {
        val doc = Jsoup.parse(html, JavMostConstants.BASE_URL)
        val block = doc.selectFirst("div.card-block") ?: return null

        val headings = block.select("h2.card-title, h1.card-title").map { it.text().trim() }
        val shownCode = headings.firstOrNull().orEmpty().ifBlank { code }
        val fullName = headings.getOrNull(1).orEmpty()
        val title = if (fullName.isBlank()) shownCode else "$shownCode $fullName"

        val cover = doc.selectFirst("meta[property=og:image]")?.attr("content").orEmpty()
        val release = RELEASE_REGEX.find(block.text())?.groupValues?.get(1).orEmpty()

        fun linksOf(segment: String, type: String): List<JavMostLink> =
            block.select("a[href*=/$segment/]").mapNotNull { linkFor(it, segment, type) }
                .distinctBy { it.group }

        val servers = parseServers(html)

        val related = doc.select("div.card-group div.card").mapNotNull(::parseCard)
            .filter { it.videoCode != code && it.videoCode != shownCode }
            .distinctBy { it.videoCode }

        return JavMostDetail(
            code = code,
            title = title,
            coverUrl = cover,
            pageUrl = JavMostConstants.videoUrl(code),
            release = release,
            stars = linksOf("star", "star"),
            genres = linksOf("category", "category"),
            makers = linksOf("maker", "maker"),
            directors = linksOf("director", "director"),
            servers = servers,
            playerValue = PLAYER_VALUE_REGEX.find(html)?.groupValues?.get(1).orEmpty(),
            playerEndpoint = PLAYER_ENDPOINT_REGEX.find(html)?.groupValues?.get(1)
                ?: JavMostConstants.DEFAULT_PLAYER_ENDPOINT,
            related = related,
        )
    }

    /**
     * The page renders one tab per server (`select_part('1','<group>',this,'parent',code,code2,code3)`)
     * and, for multi-part videos, one button per part (`'child'`). Parents are the playable servers;
     * parts beyond the first are added as extra entries.
     */
    private fun parseServers(html: String): List<JavMostServer> {
        val all = SELECT_PART_REGEX.findAll(html).map {
            val (part, group, kind, c1, c2, c3) = it.destructured
            Triple(kind, group, JavMostServer("", group, part, c1, c2, c3))
        }.toList()
        val parents = all.filter { it.first == "parent" }
            .distinctBy { it.second }
        val children = all.filter { it.first == "child" }
            .groupBy { it.second }
        val result = mutableListOf<JavMostServer>()
        parents.forEachIndexed { index, (_, group, server) ->
            val label = "SERVER ${index + 1}"
            result += server.copy(name = label)
            val parts = children[group].orEmpty().distinctBy { it.third.code }
            if (parts.size > 1) {
                parts.forEachIndexed { partIndex, (_, _, child) ->
                    if (partIndex == 0) return@forEachIndexed
                    result += child.copy(name = "$label · part ${partIndex + 1}")
                }
            }
        }
        return result.filter { it.code.isNotBlank() }
    }
}
