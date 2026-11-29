package com.yenaly.han1meviewer.SitesHub.Strawberry.data.parser

import com.yenaly.han1meviewer.SitesHub.Strawberry.data.model.StrawberryCategory
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.model.StrawberryFilterKind
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.model.StrawberryFilterOption
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.model.StrawberryForm
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.model.StrawberryFormField
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.model.StrawberryFormPage
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.model.StrawberryInfoPage
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.model.StrawberryLink
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.model.StrawberryListingPage
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.model.StrawberryUserProfile
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.parser.StrawberryHtmlUtils.cleanText
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

object StrawberryPageParser {

    private val folderHrefRegex = Regex("""(?:^|/)folder(\d+)/?(?:\?.*)?$""")
    private val profileHrefRegex = Regex("""(?:^|/)id(\d+)/?$""")
    private val numberRegex = Regex("""\d[\d\s.,]*""")

    fun parseCategories(doc: Document): List<StrawberryCategory> {
        val out = linkedMapOf<String, StrawberryCategory>()
        for (a in doc.select("a[href]")) {
            val href = a.attr("href").trim()
            if (href.contains("page=")) continue
            val id = folderHrefRegex.find(href.substringBefore('#'))?.groupValues?.getOrNull(1)
                ?: continue
            if (out.containsKey(id)) continue
            val countEl = a.selectFirst("[class*=count], span, b, i, small")
            val countText = countEl?.text()?.let(::cleanText)
                ?.takeIf { it.isNotBlank() && (it.any(Char::isDigit) || it.contains("*")) }
            val clone = a.clone()
            clone.select("img, [class*=count]").remove()
            countEl?.let { _ -> clone.select("span, b, i, small").remove() }
            val name = cleanText(clone.text()).ifBlank { "Category $id" }
            out[id] = StrawberryCategory(
                id = id,
                name = name,
                url = a.absUrl("href").ifBlank { href },
                countText = countText,
            )
        }
        return out.values.toList()
    }

    private fun queryValue(href: String, key: String): String? =
        Regex("""[?&]${Regex.escape(key)}=([^&#]*)""").find(href)?.groupValues?.getOrNull(1)

    private fun looksActive(a: Element): Boolean {
        val cls = a.className().lowercase() + " " + a.parent()?.className().orEmpty().lowercase()
        return Regex("""active|select|current|chosen""").containsMatchIn(cls)
    }

    private fun filterGroup(
        doc: Document,
        kind: StrawberryFilterKind,
        key: String,
    ): List<StrawberryFilterOption> {
        val seen = linkedSetOf<String>()
        val options = mutableListOf<StrawberryFilterOption>()
        for (a in doc.select("a[href*=$key=]")) {
            val href = a.attr("href")
            val value = queryValue(href, key) ?: continue
            if (!seen.add(value)) continue
            val label = cleanText(a.text()).ifBlank { "#$value" }
            options += StrawberryFilterOption(kind, label, value, looksActive(a))
        }
        return options
    }

    private fun timeShortcuts(doc: Document): List<StrawberryFilterOption> {
        val out = mutableListOf<StrawberryFilterOption>()
        val seen = linkedSetOf<String>()
        for (a in doc.select("a[href*=_mon.php]")) {
            val file = a.attr("href").substringBefore('?').substringAfterLast('/')
            if (!file.endsWith("_mon.php") || !seen.add(file)) continue
            out += StrawberryFilterOption(
                StrawberryFilterKind.TIME,
                cleanText(a.text()).ifBlank { file.removeSuffix(".php") },
                file,
                looksActive(a),
            )
        }
        return out
    }

    fun parseListing(doc: Document, baseUrl: String, currentPage: Int? = null): StrawberryListingPage {
        val cards = StrawberryListingParser.parseVideoCards(doc, baseUrl)
        val empty = if (cards.isEmpty()) parseInfoPage(doc, baseUrl).paragraphs.firstOrNull() else null
        return StrawberryListingPage(
            title = doc.title().let(::cleanText).takeIf { it.isNotBlank() },
            cards = cards,
            pageInfo = StrawberryListingParser.parsePaginator(doc, baseUrl, currentPage),
            typeFilters = filterGroup(doc, StrawberryFilterKind.TYPE, "type"),
            genderFilters = filterGroup(doc, StrawberryFilterKind.GENDER, "gender"),
            sortFilters = filterGroup(doc, StrawberryFilterKind.SORT, "sort"),
            timeShortcuts = timeShortcuts(doc),
            categories = emptyList(),
            emptyMessage = empty,
            hiddenLockedCount = StrawberryListingParser.countLockedCards(doc),
        )
    }

    private val navPaths = setOf(
        "/obmen/search.php", "/obmen/new.php", "/obmen/popular.php", "/obmen/top.php",
        "/obmen/videoes.php", "/user/mail.php", "/notific.php", "/exit.php",
    )

    private fun pathOf(href: String): String =
        href.substringBefore('#').substringBefore('?').let {
            if (it.startsWith("http", true)) it.substringAfter("://").substringAfter('/', "").let { p -> "/$p" } else it
        }

    private fun stripShell(root: Element) {
        root.select("script, style, noscript, .logo_header_videoes, .lang_header, .lang, .pgp_videoes, footer")
            .remove()
        for (menu in root.select(".menu_videoes, .menu_user_videoes")) {
            val isNav = menu.select("a[href]").any { pathOf(it.attr("href")) in navPaths }
            if (isNav) menu.remove()
        }
    }

    fun parseLinks(root: Element, baseUrl: String): List<StrawberryLink> {
        val seen = linkedSetOf<String>()
        return root.select("a[href]").mapNotNull { a ->
            val raw = a.attr("href").trim()
            if (raw.isBlank() || raw.startsWith("#") || raw.startsWith("javascript", true)) return@mapNotNull null
            val abs = a.absUrl("href").ifBlank { raw }
            val label = cleanText(a.text()).ifBlank { cleanText(a.attr("title")) }
            if (label.isBlank() || !seen.add(abs)) return@mapNotNull null
            StrawberryLink(label = label, url = abs, path = pathOf(raw))
        }
    }

    fun parseInfoPage(doc: Document, baseUrl: String): StrawberryInfoPage {
        val body = (doc.body() ?: doc).clone()
        stripShell(body)
        val title = body.selectFirst("h1, h2, .title, .page_title")?.text()?.let(::cleanText)
            ?.takeIf { it.isNotBlank() }
            ?: doc.title().let(::cleanText).takeIf { it.isNotBlank() }
        val paragraphs = linkedSetOf<String>()
        for (el in body.select("*")) {
            if (el.tagName() in setOf("a", "form", "input", "textarea", "select", "option", "button")) continue
            if (el.parents().any { it.tagName() == "a" || it.tagName() == "form" }) continue
            val own = cleanText(el.ownText())
            if (own.length >= 3 && own != title) paragraphs += own
        }
        val links = parseLinks(body, baseUrl)
        return StrawberryInfoPage(
            title = title,
            paragraphs = paragraphs.toList(),
            links = links,
            isEmpty = paragraphs.isEmpty() && links.isEmpty(),
        )
    }

    fun parseForm(form: Element?, pageUrl: String): StrawberryForm? {
        form ?: return null
        val action = form.absUrl("action").takeIf { it.isNotBlank() } ?: pageUrl
        val fields = form.select("input[name], textarea[name], select[name]").map {
            StrawberryFormField(
                name = it.attr("name"),
                type = if (it.tagName() == "input") it.attr("type").ifBlank { "text" } else it.tagName(),
                value = if (it.tagName() == "textarea") it.text() else it.attr("value"),
            )
        }
        val submit = form.selectFirst("input[type=submit][name], button[type=submit][name]")
        return StrawberryForm(
            method = form.attr("method").ifBlank { "get" }.uppercase(),
            actionUrl = action,
            isMultipart = form.attr("enctype").contains("multipart", true),
            fields = fields,
            submitName = submit?.attr("name"),
            submitValue = submit?.attr("value"),
        )
    }

    fun parseFormPage(doc: Document, pageUrl: String, formSelector: String = "form"): StrawberryFormPage {
        val form = doc.select(formSelector).firstOrNull { f ->
            f.select("input[type=password], input[type=file]").isNotEmpty()
        } ?: doc.selectFirst(formSelector)
        val body = (doc.body() ?: doc).clone()
        stripShell(body)
        body.select("form").remove()
        val notice = body.select("*").firstNotNullOfOrNull { el ->
            cleanText(el.ownText()).takeIf { it.length >= 3 && el.tagName() !in setOf("a", "h1", "h2") }
        }
        return StrawberryFormPage(
            title = doc.title().let(::cleanText).takeIf { it.isNotBlank() },
            form = parseForm(form, pageUrl),
            notice = notice,
        )
    }

    private fun firstNumber(raw: String?): Int? =
        raw?.let { numberRegex.find(it)?.value }?.replace(Regex("""[\s.,]"""), "")?.toIntOrNull()

    private fun profileLink(doc: Document, pathPart: String): Element? =
        doc.select("a[href*=$pathPart]").firstOrNull()

    private fun statNear(doc: Document, pathPart: String): Int? {
        val a = profileLink(doc, pathPart) ?: return null
        return firstNumber(a.text())
            ?: firstNumber(a.parent()?.text())
            ?: firstNumber(a.siblingElements().joinToString(" ") { it.text() })
    }

    private fun balance(text: String, label: Regex): String? =
        label.find(text)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotBlank() }

    fun parseProfile(
        doc: Document,
        baseUrl: String,
        requestedId: String,
        currentId: String?,
    ): StrawberryUserProfile? {
        val title = doc.title().let(::cleanText).takeIf { it.isNotBlank() }
            ?: doc.selectFirst("h1, h2")?.text()?.let(::cleanText)?.takeIf { it.isNotBlank() }
            ?: return null

        val body = (doc.body() ?: doc).clone()
        stripShell(body)
        val text = cleanText(body.text())

        val lastOnline = balance(
            text,
            Regex("""(?i)(?:last\s+online|был[аи]?\s+в\s+сети|zuletzt\s+online)\s*:?\s*([^|]{3,40}?)(?=\s{2,}|\s(?:Followers|Following|Likes|Bookmarks|Files|Tokens)|$)"""),
        )
        val tokens = balance(text, Regex("""(?i)(?<!gold\s)tokens?\s*:?\s*([\d.,]+)"""))
        val gold = balance(text, Regex("""(?i)gold\s+tokens?\s*:?\s*([\d.,]+)"""))
        val currency = balance(text, Regex("""(\d[\d.,]*\s*\$)"""))

        val actionPaths = listOf(
            "/money/input.php", "/money/outpud.php", "/prem/", "/user/mail.php",
            "/user/bookmarks.php", "/user/settings.php",
        )
        val actions = parseLinks(body, baseUrl).filter { l ->
            actionPaths.any { l.path.startsWith(it) } ||
                l.path.startsWith("/user/subscribers.php") ||
                l.path.startsWith("/user/following.php") ||
                l.path.startsWith("/user/likes.php") ||
                l.path.startsWith("/user/files.php")
        }

        val id = profileHrefRegex.find(requestedId.let { if (it.all(Char::isDigit)) "id$it" else it })
            ?.groupValues?.getOrNull(1) ?: requestedId

        val filesCount = statNear(doc, "/user/files.php")
        return StrawberryUserProfile(
            username = id,
            displayName = title,
            bio = null,
            avatarUrl = null,
            followerCount = statNear(doc, "/user/subscribers.php"),
            followingCount = statNear(doc, "/user/following.php"),
            videoCount = filesCount,
            pictureCount = null,
            isFollowing = false,
            isCurrentUser = currentId != null && currentId == id,
            videos = StrawberryListingParser.parseVideoCards(doc, baseUrl),
            pictures = emptyList(),
            pageInfo = StrawberryListingParser.parsePaginator(doc, baseUrl),
            userId = id,
            lastOnline = lastOnline,
            likesCount = statNear(doc, "/user/likes.php"),
            bookmarksCount = statNear(doc, "/user/bookmarks.php"),
            tokens = tokens,
            goldTokens = gold,
            currency = currency,
            actions = actions,
        )
    }

    fun parseFlashMessage(doc: Document): String? {
        val body = (doc.body() ?: doc).clone()
        stripShell(body)
        body.select("form, a").remove()
        return body.select("*").firstNotNullOfOrNull { el ->
            cleanText(el.ownText()).takeIf { it.length >= 3 }
        }
    }
}
