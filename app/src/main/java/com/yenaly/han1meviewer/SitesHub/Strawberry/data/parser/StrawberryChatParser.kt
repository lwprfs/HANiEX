package com.yenaly.han1meviewer.SitesHub.Strawberry.data.parser

import android.util.Log
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.model.StrawberryChatMessage
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.model.StrawberryChatPage
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import org.jsoup.nodes.TextNode

object StrawberryChatParser {

    private const val TAG = "StrawberryChatParser"

    fun parseChatPage(html: String, baseUrl: String): StrawberryChatPage? {
        val doc = Jsoup.parse(html, baseUrl)
        val list = doc.selectFirst("div.comm_list_all")
        val form = doc.selectFirst("form.form_upload:has(textarea[name=text])")

        if (list == null && form == null) {
            Log.w(TAG, "Chat markup not found (no comm_list_all / form_upload)")
            return null
        }

        val formToken = form?.selectFirst("input[name=answer]")?.attr("value").orEmpty()

        val messages = parseMessages(doc, baseUrl)

        val nav = doc.selectFirst("div.navigation")
        val hasNext = nav?.select("a.page")?.any {
            it.text().trim().equals("Next", ignoreCase = true)
        } == true
        val onLastPage = nav == null || !hasNext

        val formError = doc.selectFirst("main .notic_red, main .error, main .err, main .error_text")
            ?.text()?.trim()?.takeIf { it.isNotBlank() }

        return StrawberryChatPage(
            messages = messages,

            csrfToken = formToken,
            latestId = messages.firstOrNull()?.id,
            onLastPage = onLastPage,
            formError = formError,
        )
    }

    fun parseMessages(doc: Document, baseUrl: String): List<StrawberryChatMessage> {
        val seen = HashMap<String, Int>()
        return doc.select("div.comm_list_all > div.comm_list").mapNotNull { el ->
            runCatching {
                val authorAnchor = el.selectFirst("a.comm_user")
                val authorUrl = authorAnchor?.absUrl("href")?.takeIf { it.isNotBlank() }
                val author = authorAnchor?.selectFirst("div.comm_user_name")
                    ?.let { nameEl ->

                        nameEl.textNodes().joinToString(" ") { it.text() }.trim()
                            .ifBlank { nameEl.text().trim() }
                    }
                    ?.takeIf { it.isNotBlank() }

                val timeLabel = el.selectFirst("div.mail_who_time")?.text()?.trim()
                    ?.takeIf { it.isNotBlank() }

                val bodyEl = el.selectFirst("div.mail_who_text") ?: el.selectFirst("div.comm_text")
                val body = bodyEl?.let(::textWithBreaks).orEmpty()
                if (body.isBlank()) return@runCatching null

                val answerToken = el.selectFirst("a.chat_answer")?.attr("href")
                    ?.substringAfter("answer=", "")?.takeIf { it.isNotBlank() }
                val baseId = (answerToken ?: "${authorUrl}|${timeLabel}|${body}").hashCode().toString()
                val n = seen.merge(baseId, 1, Int::plus) ?: 1
                val id = if (n == 1) baseId else "$baseId-$n"

                StrawberryChatMessage(
                    id = id,
                    author = author,
                    authorUrl = authorUrl,
                    timestampLabel = timeLabel,
                    timestampRaw = null,
                    body = body,
                )
            }.onFailure { Log.w(TAG, "Failed parsing chat message: ${it.message}") }
                .getOrNull()
        }
    }

    private fun textWithBreaks(el: Element): String {
        val clone = el.clone()
        clone.select("br").forEach { it.replaceWith(TextNode("\n")) }
        return clone.wholeText().lines().joinToString("\n") { it.trim() }.trim()
    }

    fun detectLoginRequired(html: String): Boolean {
        if (html.contains("/exit.php", ignoreCase = true)) return false
        return html.contains("login.php", ignoreCase = true) &&
                html.contains("type=\"password\"", ignoreCase = true)
    }

    fun detectRateLimited(html: String): Boolean =
        html.contains("too many requests", ignoreCase = true) ||
                html.contains("rate limit", ignoreCase = true) ||
                html.contains("too fast", ignoreCase = true)
}
