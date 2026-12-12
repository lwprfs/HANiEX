package com.yenaly.han1meviewer.SitesHub.OnAir.data.parser

import android.util.Log
import com.yenaly.han1meviewer.SitesHub.OnAir.data.model.OnAirChatMessage
import com.yenaly.han1meviewer.SitesHub.OnAir.data.model.OnAirChatPage
import org.jsoup.Jsoup
import org.jsoup.nodes.Document

object OnAirChatParser {

    private const val TAG = "OnAirChatParser"

    fun parseChatPage(html: String, baseUrl: String): OnAirChatPage? {
        val doc = Jsoup.parse(html, baseUrl)
        val chatForm = doc.selectFirst("form#chat-form")
            ?: doc.selectFirst("form.chatbox[action$=/chat/send]")
            ?: doc.selectFirst("form[action$=/chat/send]")
            ?: run {
                Log.w(TAG, "Chat form not found")
                return null
            }

        val csrfToken = chatForm.selectFirst("input[name=csrf_token]")
            ?.attr("value")?.takeIf { it.isNotBlank() }
            ?: doc.selectFirst("input[name=csrf_token]")?.attr("value")?.takeIf { it.isNotBlank() }
            ?: run {
                Log.w(TAG, "CSRF token not found on chat page")
                return null
            }

        val messages = parseMessages(doc, baseUrl)
        val formError = doc.selectFirst("p#chat-send-error, .chat-error, .form-error")
            ?.text()?.trim()?.takeIf { it.isNotBlank() }

        return OnAirChatPage(
            messages = messages,
            csrfToken = csrfToken,
            latestId = doc.selectFirst("[data-latest-id]")?.attr("data-latest-id")?.takeIf { it.isNotBlank() },
            onLastPage = doc.selectFirst("[data-on-last-page]")?.attr("data-on-last-page")
                ?.equals("true", ignoreCase = true) ?: true,
            formError = formError,
        )
    }

    fun parseMessages(doc: Document, baseUrl: String): List<OnAirChatMessage> {
        val legacy = doc.select("div.comment-item.chat-message")
        val modern = doc.select("main ul.chat > li")
        val elements = if (legacy.isNotEmpty()) legacy else modern
        return elements.mapIndexedNotNull { index, el ->
            runCatching {
                val rawId = el.id().removePrefix("chat-msg-").takeIf { it.isNotBlank() }
                    ?: el.attr("data-id").takeIf { it.isNotBlank() }
                    ?: (index + 1).toString()
                val meta = el.selectFirst("p.comment-meta")
                val authorAnchor = meta?.selectFirst("a[href^=/user/]")
                    ?: el.selectFirst("a[href^=/user/]")
                val author = authorAnchor?.text()?.trim()?.takeIf { it.isNotBlank() }
                val authorUrl = authorAnchor?.absUrl("href")?.takeIf { it.isNotBlank() }
                val tsEl = meta?.selectFirst("span.chat-timestamp") ?: el.selectFirst("small")
                val tsLabel = tsEl?.text()?.trim()?.takeIf { it.isNotBlank() }
                val tsRaw = tsEl?.attr("data-ts")?.takeIf { it.isNotBlank() }
                val body = (el.selectFirst("p.comment-body")?.text()
                    ?: el.ownText()).trim()
                if (body.isBlank()) return@runCatching null
                OnAirChatMessage(
                    id = rawId,
                    author = author,
                    authorUrl = authorUrl,
                    timestampLabel = tsLabel,
                    timestampRaw = tsRaw,
                    body = body,
                )
            }.onFailure { Log.w(TAG, "Failed parsing chat message: ${it.message}") }
                .getOrNull()
        }
    }

    fun detectLoginRequired(html: String): Boolean =
        html.contains("action=\"/login\"", ignoreCase = true) &&
                !html.contains("user-modal-name", ignoreCase = true)

    fun detectRateLimited(html: String): Boolean =
        html.contains("too many requests", ignoreCase = true) ||
                html.contains("rate limit", ignoreCase = true)
}
