package com.yenaly.han1meviewer.SitesHub.Strawberry.data.parser

import android.util.Log
import com.yenaly.han1meviewer.SitesHub.Strawberry.common.StrawberryConstants
import com.yenaly.han1meviewer.SitesHub.Strawberry.common.StrawberryThumbCache
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.model.StrawberryAnnouncement
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.model.StrawberryAnnouncementEntry
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.model.StrawberryHomePage
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.model.StrawberryPageInfo
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.model.StrawberryPictureCard
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.model.StrawberryTag
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.model.StrawberryVideoCard
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.parser.StrawberryHtmlUtils.cleanText
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.parser.StrawberryHtmlUtils.parseTrailingLong
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.parser.StrawberryHtmlUtils.parseViews
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.parser.StrawberryHtmlUtils.parseViewsCount
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

object StrawberryListingParser {

    private const val TAG = "StrawberryListingParser"

    fun parseHomePage(html: String, baseUrl: String): StrawberryHomePage {
        val doc = Jsoup.parse(html, baseUrl)
        val cards = parseVideoCards(doc, baseUrl)
        return StrawberryHomePage(
            videos = cards,
            totalVideos = null,
            totalPictures = null,
            totalMembers = null,
            announcement = null,
            pageInfo = parsePaginator(doc, baseUrl),
            currentUsername = parseCurrentUsername(doc),
            categories = StrawberryPageParser.parseCategories(doc),
            hiddenLockedCount = countLockedCards(doc),
        )
    }

    private val profileHrefRegex = Regex("""^(?:https?://[^/]+)?/id(\d+)/?$""")

    fun parseCurrentUsername(doc: Document): String? {
        val scopes = listOf(".menu_user_videoes", ".menu_videoes", "body")
        for (scope in scopes) {
            val root = doc.selectFirst(scope) ?: continue
            for (a in root.select("a[href]")) {
                val href = a.attr("href").trim()
                val id = profileHrefRegex.matchEntire(href)?.groupValues?.getOrNull(1)
                if (id != null) {

                    val nav = a.parents().firstOrNull {
                        it.selectFirst("a[href*=exit.php]") != null
                    }
                    if (nav != null || scope != "body") return id
                }
            }
        }
        return null
    }

    fun parseCurrentUserDisplayName(doc: Document): String? {
        val root = doc.selectFirst(".menu_user_videoes") ?: doc.selectFirst(".menu_videoes") ?: return null
        return root.select("a[href]")
            .firstOrNull { profileHrefRegex.matches(it.attr("href").trim()) }
            ?.text()?.let(::cleanText)?.takeIf { it.isNotBlank() }
    }

    fun parseCurrentUsername(html: String): String? =
        parseCurrentUsername(Jsoup.parse(html))

    private val LOCK_SELECTOR =
        ".file_locked, .file_premium, .file_paid, .locked, .premium, .paid, " +
            "img[src*=locked], img[src*=diamond], img[src*=gold_tokens]"

    // Current Strawberry cards use .files_cat_name for the category label (for
    // example "Random"), not the video's title. Keep it out of title extraction.
    private val TITLE_SELECTORS = listOf(
        ".file_list_name", ".file_list_title", ".file_name", ".file_title",
        "[data-title]", "[title]",
    )

    private val VIEW_SELECTORS = listOf(".file_list_view", ".file_info_count", "[class*=view]")

    private fun fileAnchors(doc: Document): List<Element> =
        doc.select("a.file_list[href]").filter {
            StrawberryHtmlUtils.extractVideoId(it.attr("href")) != null
        }

    fun isLockedCard(element: Element): Boolean = element.selectFirst(LOCK_SELECTOR) != null

    fun countLockedCards(doc: Document): Int = fileAnchors(doc).count(::isLockedCard)

    private fun cardTitle(element: Element, videoId: String): String {
        for (selector in TITLE_SELECTORS) {
            val node = element.selectFirst(selector) ?: continue
            val text = cleanText(
                node.takeIf { it.hasAttr("data-title") }?.attr("data-title")
                    ?: node.takeIf { it.hasAttr("title") }?.attr("title")
                    ?: node.text()
            )
            if (text.isNotBlank()) return text
        }
        element.attr("title").let(::cleanText).takeIf { it.isNotBlank() }?.let { return it }
        element.select("img").firstNotNullOfOrNull {
            it.attr("alt").let(::cleanText).takeIf { alt -> alt.isNotBlank() }
        }?.let { return it }
        val clone = element.clone()
        // In the current site layout this node is only a category label, not a title.
        clone.select("img, script, style, .files_cat_name, .file_list_format, .file_list_view, .file_list_new").remove()
        VIEW_SELECTORS.forEach { clone.select(it).remove() }
        val text = cleanText(clone.text())
            .replace(Regex("""(?i)\bNEW!?"""), " ")
            .let(::cleanText)
        return text.takeIf { it.isNotBlank() } ?: "Video #$videoId"
    }

    private fun imageUrl(img: Element?): String =
        listOf("src", "data-src", "data-original")
            .firstNotNullOfOrNull { attr ->
                img?.absUrl(attr)?.takeIf { it.isNotBlank() && !it.startsWith("data:") }
            }.orEmpty()

    fun parseVideoCards(doc: Document, baseUrl: String): List<StrawberryVideoCard> {
        return fileAnchors(doc).mapNotNull { element ->
            if (isLockedCard(element)) return@mapNotNull null
            runCatching {
                val href = element.absUrl("href").takeIf { it.isNotBlank() } ?: return@runCatching null
                val videoId = StrawberryHtmlUtils.extractVideoId(href) ?: return@runCatching null
                val title = cardTitle(element, videoId)
                val img = element.selectFirst("img.file_list_img_vid")
                    ?: element.selectFirst("img[class^=file_list_img]:not(.file_list_img_anim)")
                    ?: element.selectFirst("img:not(.file_list_img_anim)")
                val thumbUrl = imageUrl(img)
                val animUrl = element.selectFirst("img.file_list_img_anim")
                    ?.let(::imageUrl)?.takeIf { it.isNotBlank() }
                val viewsRaw = VIEW_SELECTORS.firstNotNullOfOrNull { sel ->
                    element.selectFirst(sel)?.text()?.trim()?.takeIf { it.isNotBlank() }
                }
                val isNew = element.text().contains("NEW!", ignoreCase = true)
                StrawberryThumbCache.instance().put(videoId, thumbUrl)
                StrawberryVideoCard(
                    videoId = videoId,
                    title = title,
                    thumbUrl = thumbUrl,
                    previewUrl = animUrl,
                    duration = null,
                    uploaderName = null,
                    viewsRaw = viewsRaw,
                    views = viewsRaw?.let(::parseViews),
                    isNew = isNew,
                )
            }.onFailure { Log.w(TAG, "Failed parsing Strawberry file card: ${it.message}") }.getOrNull()
        }.distinctBy { it.videoId }
    }

    fun parseVideoCards(html: String, baseUrl: String): List<StrawberryVideoCard> =
        parseVideoCards(Jsoup.parse(html, baseUrl), baseUrl)

    private val pageParamRegex = Regex("""[?&]page=(\d+)""")

    private fun pageOf(href: String?): Int? =
        href?.let { pageParamRegex.find(it)?.groupValues?.getOrNull(1)?.toIntOrNull() }

    fun parsePaginator(doc: Document, baseUrl: String, currentHint: Int? = null): StrawberryPageInfo? {
        val anchors = doc.select("a[href*=page=]").filter { pageOf(it.attr("href")) != null }
        val pageInput = doc.select("form input[name=page]")
            .firstOrNull { it.attr("type").equals("number", true) || it.attr("type").isBlank() }
        if (anchors.isEmpty() && pageInput == null) return null

        val formValue = pageInput?.attr("value")?.toIntOrNull()
        val formMax = pageInput?.attr("max")?.toIntOrNull()

        val boldCurrent = anchors.firstOrNull()?.parent()
            ?.select("b, strong, .active, .current, span")
            ?.firstNotNullOfOrNull { it.ownText().trim().toIntOrNull() }
        val current = currentHint ?: boldCurrent ?: formValue ?: 1

        fun label(a: Element) = a.text().trim()
        val nextAnchor = anchors.firstOrNull {
            val t = label(it)
            t.equals("Next", true) || t == "→" || t == "›" || t == ">" ||
                t.equals("Далее", true) || t.equals("Weiter", true)
        } ?: anchors.firstOrNull { pageOf(it.attr("href")) == current + 1 }
        val prevAnchor = anchors.firstOrNull {
            val t = label(it)
            t == "<" || t == "←" || t == "‹" || t.equals("Prev", true) ||
                t.equals("Previous", true) || t.equals("Back", true) || t.equals("Назад", true)
        } ?: anchors.firstOrNull { pageOf(it.attr("href")) == current - 1 }
        val lastAnchor = anchors.firstOrNull {
            val t = label(it)
            t == ">>" || t == "»" || t == "»»"
        }

        val numbers = anchors.mapNotNull { label(it).toIntOrNull() }
        val total = listOfNotNull(
            formMax, pageOf(lastAnchor?.attr("href")), numbers.maxOrNull(), current,
            pageOf(nextAnchor?.attr("href")),
        ).max()

        return StrawberryPageInfo(
            current = current,
            total = total,
            nextUrl = nextAnchor?.absUrl("href")?.takeIf { it.isNotBlank() },
            prevUrl = prevAnchor?.absUrl("href")?.takeIf { it.isNotBlank() },
            lastUrl = lastAnchor?.absUrl("href")?.takeIf { it.isNotBlank() },
        )
    }

    fun parseHeading(html: String, baseUrl: String): String? {
        val doc = Jsoup.parse(html, baseUrl)
        return doc.selectFirst("h1.page-title, h1, h2")?.text()?.let(::cleanText)?.takeIf { it.isNotBlank() }
            ?: doc.title().let(::cleanText).takeIf { it.isNotBlank() }
    }

    fun parsePictureCards(doc: Document, baseUrl: String): List<StrawberryPictureCard> {
        return doc.select("div.picture-grid a.picture-card").mapNotNull { element ->
            runCatching {
                val href = element.absUrl("href").takeIf { it.isNotBlank() }
                    ?: return@runCatching null
                val pictureId = StrawberryHtmlUtils.extractVideoId(href)
                    ?: StrawberryHtmlUtils.extractPathSegment(href)
                    ?: return@runCatching null
                val title = element.selectFirst("span.video-title")?.text()?.let(::cleanText)
                    ?: return@runCatching null
                val img = element.selectFirst("span.thumb-wrap img")
                val thumbUrl = img?.absUrl("src")?.takeIf { it.isNotBlank() } ?: ""
                val meta = element.selectFirst("span.video-meta")?.text()?.trim().orEmpty()
                val parts = meta.split("·").map { it.trim() }
                val uploader = parts.getOrNull(0)?.takeIf { it.isNotBlank() }
                val viewsRaw = parts.getOrNull(1)?.takeIf { it.isNotBlank() }
                StrawberryPictureCard(
                    pictureId = pictureId,
                    title = title,
                    thumbUrl = thumbUrl,
                    uploaderName = uploader,
                    viewsRaw = viewsRaw,
                    views = parseViews(viewsRaw),
                )
            }.onFailure { Log.w(TAG, "Failed picture card: ${it.message}") }
                .getOrNull()
        }
    }

    fun parseTagCloud(doc: Document): List<StrawberryTag> {
        return doc.select("div.tag-cloud a.tag-cloud-item").mapNotNull { element ->
            val href = element.absUrl("href").takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val name = element.ownText().trim().takeIf { it.isNotBlank() }
                ?: return@mapNotNull null
            val count = element.selectFirst("span.tag-cloud-count")
                ?.text()?.let(::parseTrailingLong)?.toInt()
            StrawberryTag(name = name, url = href, count = count)
        }
    }

    fun parseAnnouncementEntries(doc: Document): List<StrawberryAnnouncementEntry> {
        return doc.select("div.announcement-list article.announcement-card").map { card ->
            val title = card.selectFirst("h2.announcement-card-title, h3.announcement-card-title")
                ?.text()?.trim().orEmpty()
            val pinned = card.selectFirst("span.announcement-pin") != null
            val meta = card.selectFirst("p.video-meta")?.text()?.trim().orEmpty()
            val author = meta.substringBefore("·").trim().takeIf { it.isNotBlank() }
            val body = card.selectFirst("p.announcement-card-body")?.text()?.trim().orEmpty()
            StrawberryAnnouncementEntry(
                title = title,
                author = author,
                body = body,
                isPinned = pinned,
            )
        }
    }

    fun isLoginRequiredPage(html: String): Boolean {
        if (html.contains("/exit.php", ignoreCase = true)) return false
        return html.contains("action=\"/login\"", ignoreCase = true) ||
                (html.contains("login.php", ignoreCase = true) &&
                        html.contains("type=\"password\"", ignoreCase = true))
    }

    fun parseConnLabel(doc: Document): String? =
        doc.selectFirst("#conn-label")?.text()?.trim()?.takeIf { it.isNotBlank() }

    fun expectedDefaultPageSize(): Int = StrawberryConstants.DEFAULT_PAGE_SIZE
}
