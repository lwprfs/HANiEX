package com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.parser

import com.yenaly.han1meviewer.SitesHub.StrawberryFields.common.StrawberryFieldsConstants
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.model.StrawberryFieldsCard
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.model.StrawberryFieldsDetail
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.model.StrawberryFieldsListPage
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.model.StrawberryFieldsMirror
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.model.StrawberryFieldsModelInfo
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.model.StrawberryFieldsTerm
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.model.StrawberryFieldsTermKind
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.model.StrawberryFieldsVideoRef
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import java.net.URLEncoder

object StrawberryFieldsParser {

    private val DURATION = Regex("""\b\d{1,2}:\d{2}:\d{2}\b""")
    private val MODEL_ATTRIBUTES = listOf("Born", "Country", "Ethnicity", "Hair Color", "Eye Color", "Height")

    private fun document(html: String): Document =
        Jsoup.parse(html, "${StrawberryFieldsConstants.BASE_URL}/")

    private fun clean(url: String): String = url.replace(Regex("[\\r\\n\\t]"), "").trim()

    fun parseListPage(html: String): StrawberryFieldsListPage {
        val doc = document(html)
        val cards = doc.select("div.listing-cell").mapNotNull(::parseCell).distinctBy { it.slug }
        return StrawberryFieldsListPage(cards, parseNextUrl(doc), parseModel(doc))
    }

    private fun parseCell(cell: Element): StrawberryFieldsCard? {
        val image = cell.selectFirst("img.listing-image") ?: return null
        val link = cell.selectFirst("div.listing-image a[href*=.php?id=]") ?: return null
        val slug = StrawberryFieldsConstants.slugFromHref(link.attr("href")) ?: return null
        val title = cell.select("a[href*=.php?id=]").firstOrNull { it.text().isNotBlank() }?.text()
            ?: StrawberryFieldsConstants.titleFromSlug(slug)
        fun stat(name: String) = cell.selectFirst("i[title=Total $name]")?.text()?.trim().orEmpty()
        val length = stat("Length")
        return StrawberryFieldsCard(
            slug = slug,
            title = title,
            coverUrl = clean(image.absUrl("src")),
            studio = cell.selectFirst("a.green-link")?.text().orEmpty(),
            photoCount = if (slug.startsWith(StrawberryFieldsConstants.PREFIX_VIDEO)) 0
            else stat("Images").toIntOrNull() ?: 0,
            videoLength = when {
                !slug.startsWith(StrawberryFieldsConstants.PREFIX_VIDEO) || length.isEmpty() -> ""
                length.all { it.isDigit() } -> "$length min"
                else -> length
            },
            views = stat("Views"),
        )
    }

    /** The pager is a set of GET forms; the single right angle one points at the next page. */
    private fun parseNextUrl(doc: Document): String? {
        val form = doc.select("form").firstOrNull { it.selectFirst("button i.fa-angle-right") != null }
            ?: return null
        val query = form.select("input[type=hidden][name]").joinToString("&") {
            "${it.attr("name")}=${URLEncoder.encode(it.attr("value"), "UTF-8")}"
        }
        if (!query.contains("page=")) return null
        return StrawberryFieldsConstants.pageUrl("${form.attr("action")}?$query")
    }

    private fun parseModel(doc: Document): StrawberryFieldsModelInfo? {
        val avatar = doc.selectFirst("img.model-avatar") ?: return null
        val attributes = MODEL_ATTRIBUTES.mapNotNull { key ->
            doc.getElementById("showattr-$key")?.text()?.trim()
                ?.takeIf { it.isNotEmpty() }?.let { key to it }
        }
        return StrawberryFieldsModelInfo(
            name = doc.selectFirst("article header h2")?.ownText()?.trim().orEmpty(),
            avatarUrl = clean(avatar.absUrl("src")),
            attributes = attributes,
        )
    }

    fun parseDetail(html: String, slug: String, pageUrl: String): StrawberryFieldsDetail? {
        val doc = document(html)
        val title = doc.selectFirst("p.main-title")?.text()?.takeIf { it.isNotBlank() } ?: return null
        val isVideo = slug.startsWith(StrawberryFieldsConstants.PREFIX_VIDEO)

        val photos = ArrayList<String>()
        val thumbs = ArrayList<String>()
        doc.select("ul.gallery li.gallery > a[href]").forEach { a ->
            val thumb = a.selectFirst("img")?.absUrl("src")?.let(::clean).orEmpty()
            val full = clean(a.attr("href"))
            if (thumb.isNotEmpty() && full.startsWith("http")) {
                photos += full
                thumbs += thumb
            }
        }

        val hostForm = doc.selectFirst("form.host-selection")
        val options = hostForm?.select("select[name=mirror] option").orEmpty()
        val mirrors = options.map {
            StrawberryFieldsMirror(it.attr("value"), it.text().substringAfter(':').trim())
        }
        val selected = options.firstOrNull { it.hasAttr("selected") }?.attr("value")
            ?: mirrors.firstOrNull()?.id.orEmpty()
        val formFields = hostForm?.select("input[type=hidden][name]")
            ?.associate { it.attr("name") to it.attr("value") }.orEmpty()

        val embed = if (isVideo) parseEmbed(doc) else null
        val videos = when {
            !isVideo -> emptyList()
            mirrors.isEmpty() -> listOfNotNull(embed?.let { StrawberryFieldsVideoRef(it, "") })
            else -> mirrors.map {
                StrawberryFieldsVideoRef(if (it.id == selected) embed.orEmpty() else "", it.id, it.label)
            }
        }

        val studioName = doc.selectFirst("article header h2")?.ownText()?.trim().orEmpty()
        val models = doc.select("ul#model-list li a[href*=model.php?id=]").mapNotNull { a ->
            val name = a.text().trim().ifEmpty { return@mapNotNull null }
            val id = a.attr("href").substringAfter("?id=")
            StrawberryFieldsTerm(StrawberryFieldsTermKind.MODEL, name, StrawberryFieldsConstants.modelPath(id))
        }
        val tags = doc.select("#all-tags a.scene-tag").map {
            StrawberryFieldsTerm(StrawberryFieldsTermKind.TAG, it.text(), it.attr("href"))
        }

        val related = doc.select("section:has(> h3:matchesOwn(^Related$)) ul a[href*=.php?id=]")
            .mapNotNull { a ->
                val relSlug = StrawberryFieldsConstants.slugFromHref(a.attr("href")) ?: return@mapNotNull null
                val image = a.selectFirst("img") ?: return@mapNotNull null
                StrawberryFieldsCard(
                    slug = relSlug,
                    title = StrawberryFieldsConstants.titleFromSlug(relSlug),
                    coverUrl = clean(image.absUrl("src")),
                )
            }.distinctBy { it.slug }.filter { it.slug != slug }

        return StrawberryFieldsDetail(
            slug = slug,
            title = title,
            pageUrl = pageUrl,
            coverUrl = thumbs.firstOrNull().orEmpty(),
            photos = photos,
            thumbs = thumbs,
            videos = videos,
            mirrors = mirrors,
            mirrorId = selected,
            formFields = formFields,
            studio = studioName.takeIf { it.isNotEmpty() }?.let {
                StrawberryFieldsTerm(
                    StrawberryFieldsTermKind.STUDIO, it,
                    StrawberryFieldsConstants.studioPath(it, isVideo),
                )
            },
            models = models,
            tags = tags,
            related = related,
            duration = if (isVideo) {
                doc.selectFirst("article header")?.text()?.let { DURATION.find(it)?.value }.orEmpty()
            } else "",
        )
    }

    fun parseEmbed(html: String): String? = parseEmbed(document(html))

    private fun parseEmbed(doc: Document): String? =
        doc.selectFirst("#scene-content iframe[src], article iframe[src]")
            ?.absUrl("src")?.let(::clean)?.takeIf { it.startsWith("http") }
}
