package com.yenaly.han1meviewer.SitesHub.CamCaps.data.parser

import com.yenaly.han1meviewer.SitesHub.CamCaps.common.CamCapsConstants
import com.yenaly.han1meviewer.SitesHub.CamCaps.data.model.CamCapsCategory
import com.yenaly.han1meviewer.SitesHub.CamCaps.data.model.CamCapsDetail
import com.yenaly.han1meviewer.SitesHub.CamCaps.data.model.CamCapsLink
import com.yenaly.han1meviewer.SitesHub.CamCaps.data.model.CamCapsListPage
import com.yenaly.han1meviewer.logic.model.HanimeInfo
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

object CamCapsParser {

    private val SITE_TITLE_SUFFIX =
        Regex("""\s*[-–|]\s*cam\s*caps(\.tv)?.*$""", RegexOption.IGNORE_CASE)

    /** The listing pages show U+FFFD where the apostrophe was (`Hottie\uFFFDs`). */
    private val BROKEN_APOSTROPHE = Regex("""(?<=\p{L})\uFFFD(?=\p{L})""")

    private fun clean(text: String): String =
        text.replace(BROKEN_APOSTROPHE, "\u2019").trim()

    /**
     * `nav.pages a.next` with a real href. The last page is UNVERIFIED (never captured), so a
     * `javascript:` / empty href counts as "no next".
     */
    private fun hasNext(doc: Document): Boolean =
        doc.select("nav.pages a.next").any {
            val href = it.attr("href").trim()
            href.isNotEmpty() && !href.startsWith("javascript", ignoreCase = true)
        }

    fun parseListPage(html: String): CamCapsListPage {
        val doc = Jsoup.parse(html, CamCapsConstants.BASE_URL)
        return CamCapsListPage(items = parseCards(doc), hasNext = hasNext(doc))
    }

    private fun parseCards(root: Element): List<HanimeInfo> =
        root.select("article.thumb:not(.thumb-2)").mapNotNull(::parseCard).distinctBy { it.videoCode }

    /** `article.thumb > div.inner > a[href=/video/{id}/{slug}] > figure > img + h3`, then `.info`. */
    internal fun parseCard(el: Element): HanimeInfo? {
        val link = el.selectFirst("div.inner > a[href]") ?: el.selectFirst("a[href]") ?: return null
        val code = CamCapsConstants.codeFromUrl(link.absUrl("href")) ?: return null
        val img = link.selectFirst("img")
        val title = clean(
            link.selectFirst("h3")?.text().orEmpty()
                .ifBlank { img?.attr("title").orEmpty() }
                .ifBlank { img?.attr("alt").orEmpty() }
        ).ifBlank { "Video $code" }
        val cover = img?.absUrl("src").orEmpty()
            .ifBlank { img?.absUrl("data-src").orEmpty() }
        return HanimeInfo(
            title = title,
            coverUrl = cover,
            videoCode = code,
            duration = el.selectFirst(".dur-icon")?.text()?.trim()?.takeIf { it.isNotEmpty() },
            views = el.selectFirst(".views-icon")?.text()
                ?.let(CamCapsConstants::cleanViews)?.takeIf { it.isNotEmpty() },
            reviews = el.selectFirst(".like-icon")?.text()?.trim().orEmpty(),
            itemType = HanimeInfo.NORMAL,
        )
    }

    /** `/categories`: `article.thumb.thumb-2` cards, `a[href=/videos/{slug}]`, count in `.videos-icon`. */
    fun parseCategories(html: String): List<CamCapsCategory> {
        val doc = Jsoup.parse(html, CamCapsConstants.BASE_URL)
        return doc.select("article.thumb.thumb-2").mapNotNull { el ->
            val a = el.selectFirst("div.inner > a[href]") ?: return@mapNotNull null
            val path = categoryPathOf(a.absUrl("href")) ?: return@mapNotNull null
            val name = clean(
                a.selectFirst("h3")?.text().orEmpty()
                    .ifBlank { a.selectFirst("img")?.attr("title").orEmpty() }
            ).ifBlank { CamCapsConstants.prettyCategory(path.substringAfterLast('/')) }
            CamCapsCategory(
                name = name,
                path = path,
                count = el.selectFirst(".videos-icon")?.text().orEmpty().trim(),
                coverUrl = a.selectFirst("img")?.absUrl("src").orEmpty(),
            )
        }.distinctBy { it.path }
    }

    /** `https://camcaps.tv/videos/anal` -> `/videos/anal`; anything else -> null. */
    private fun categoryPathOf(url: String): String? {
        val path = runCatching { java.net.URI(url).path }.getOrNull().orEmpty().trim('/')
        val parts = path.split('/')
        if (parts.size != 2 || parts[0] != "videos" || parts[1].isBlank()) return null
        return "/videos/${parts[1]}"
    }

    private fun linkOf(a: Element): CamCapsLink? {
        val title = clean(a.text()).ifBlank { return null }
        return CamCapsLink(title, a.absUrl("href"))
    }

    fun parseDetail(html: String, code: String): CamCapsDetail? {
        if (html.isBlank()) return null
        val doc = Jsoup.parse(html, CamCapsConstants.BASE_URL)

        val embeds = LinkedHashSet<String>()
        doc.select(".video-embedded iframe[src], .player iframe[src]").forEach { f ->
            val src = f.absUrl("src")
            if (CamCapsConstants.findEmbedUrls(src).isNotEmpty()) embeds.add(src)
        }
        embeds.addAll(CamCapsConstants.findEmbedUrls(doc.select("iframe[src]").joinToString(" ") { it.attr("src") }))

        val title = clean(
            doc.selectFirst("h1")?.text().orEmpty()
                .ifBlank {
                    doc.selectFirst("meta[property=og:title]")?.attr("content").orEmpty()
                        .replace(SITE_TITLE_SUFFIX, "")
                }
        ).ifBlank { "Video $code" }

        val cover = doc.selectFirst("meta[property=og:image]")?.absUrl("content").orEmpty()
            .ifBlank { "${CamCapsConstants.BASE_URL}/media/videos/tmb11/$code/1.jpg" }

        val info = doc.selectFirst("div.info:has(.rating-buttons)") ?: doc.selectFirst(".player ~ div.info")
        val views = info?.selectFirst(".views-icon")?.text().orEmpty().trim()
        val date = info?.selectFirst(".upload-icon")?.text().orEmpty().trim()
        val like = info?.selectFirst(".rating-buttons .star-icon")?.text().orEmpty().trim()

        val groups = doc.select(".video-links .group")
        val uploader = groups.firstOrNull { it.selectFirst(".star-icon") != null }
            ?.selectFirst("a[href]")?.let(::linkOf)
        val tags = groups.firstOrNull { it.selectFirst(".hashtags-icon") != null }
            ?.select("a")?.mapNotNull { a ->
                val t = clean(a.text()).ifBlank { return@mapNotNull null }
                CamCapsLink(t, CamCapsConstants.BASE_URL + CamCapsConstants.searchPath(t))
            }.orEmpty().distinctBy { it.title.lowercase() }
        val mirrors = groups.firstOrNull { it.selectFirst(".channel-icon") != null }
            ?.select("a[href^=http]")?.mapNotNull(::linkOf).orEmpty()

        val description = doc.selectFirst("article.about p")?.let { p ->
            p.select("br").append("\\n")
            p.text().replace("\\n", "\n").lines().joinToString("\n") { it.trim() }
                .replace(Regex("\n{3,}"), "\n\n").trim()
        }.orEmpty().let(::clean)

        val related = parseCards(doc).filter { it.videoCode != code }

        return CamCapsDetail(
            code = code,
            title = title,
            coverUrl = cover,
            pageUrl = doc.selectFirst("meta[property=og:url]")?.attr("content").orEmpty()
                .ifBlank { CamCapsConstants.videoUrl(code) },
            date = date,
            durationSeconds = 0L,
            views = views,
            likePercent = like,
            description = description,
            uploader = uploader,
            categories = emptyList(),
            tags = tags,
            embeds = embeds.toList(),
            mirrors = mirrors,
            sources = emptyList(),
            related = related,
        )
    }
}
