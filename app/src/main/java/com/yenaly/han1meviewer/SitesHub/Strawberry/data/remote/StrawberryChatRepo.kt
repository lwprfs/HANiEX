package com.yenaly.han1meviewer.SitesHub.Strawberry.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import android.util.Log
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.model.StrawberryChatPage
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.parser.StrawberryChatParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.Request

@Singleton
class StrawberryChatRepo @Inject constructor() {


    sealed interface ChatPostResult {
        data object Success : ChatPostResult
        data class FormError(val message: String) : ChatPostResult
        data class NetworkError(val throwable: Throwable) : ChatPostResult
        data object LoginRequired : ChatPostResult
    }

    private fun chatUrl(base: String, page: Int): String =
        if (page <= 1) "$base/chat/" else "$base/chat/index.php?page=$page"

    suspend fun fetchChatPage(page: Int = 1): Result<StrawberryChatPage> =
        withContext(Dispatchers.IO) {
            runCatching {
                val base = StrawberryNetwork.get().baseUrl.trimEnd('/')
                val request = Request.Builder()
                    .url(chatUrl(base, page))
                    .header("Accept", "text/html")
                    .header("Referer", "$base/chat/")
                    .build()
                StrawberryNetwork.get().sharedOkHttpClient.newCall(request).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        throw IllegalStateException("Chat load failed (HTTP ${resp.code})")
                    }
                    val html = resp.body.string()
                    StrawberryChatParser.parseChatPage(html, base)
                        ?: if (StrawberryChatParser.detectLoginRequired(html)) {
                            throw IllegalStateException("Your session expired. Please sign in again.")
                        } else {
                            throw IllegalStateException("Could not parse the chat page.")
                        }
                }
            }
        }

    suspend fun postChatMessage(body: String): ChatPostResult =
        withContext(Dispatchers.IO) {
            val trimmed = body.trim()
            if (trimmed.isBlank()) {
                return@withContext ChatPostResult.FormError("Message cannot be empty.")
            }
            try {
                val base = StrawberryNetwork.get().baseUrl.trimEnd('/')
                val url = chatUrl(base, 1)

                val chatPage = fetchChatPage(1).getOrElse { e ->
                    Log.e(TAG, "Failed to fetch chat page for form token", e)
                    return@withContext ChatPostResult.NetworkError(e)
                }
                if (chatPage.csrfToken.isBlank()) {

                    return@withContext ChatPostResult.LoginRequired
                }

                val form = FormBody.Builder()
                    .add("text", trimmed)
                    .add("answer", chatPage.csrfToken)
                    .add("submit", "Send")
                    .build()

                val request = Request.Builder()
                    .url(url)
                    .header("Accept", "text/html")
                    .header("Referer", url)
                    .header("Origin", base)
                    .post(form)
                    .build()

                StrawberryNetwork.get().sharedOkHttpClient.newCall(request).execute().use { resp ->
                    val code = resp.code
                    val finalHtml = resp.body.string()

                    if (code == 401 || code == 403) {
                        return@withContext ChatPostResult.LoginRequired
                    }
                    if (code == 429 || StrawberryChatParser.detectRateLimited(finalHtml)) {
                        return@withContext ChatPostResult.FormError(
                            "You are sending messages too fast. Wait a moment and try again."
                        )
                    }
                    if (code !in 200..399) {
                        return@withContext ChatPostResult.FormError(
                            "Failed to send (HTTP $code). Try again."
                        )
                    }
                    if (StrawberryChatParser.detectLoginRequired(finalHtml)) {
                        return@withContext ChatPostResult.LoginRequired
                    }

                    val parsed = runCatching {
                        StrawberryChatParser.parseChatPage(finalHtml, base)
                    }.getOrNull()

                    val serverError = parsed?.formError
                    if (!serverError.isNullOrBlank()) {
                        return@withContext ChatPostResult.FormError(serverError)
                    }
                    ChatPostResult.Success
                }
            } catch (e: Exception) {
                Log.e(TAG, "postChatMessage failed", e)
                ChatPostResult.NetworkError(e)
            }
        }

    companion object {
        private const val TAG = "StrawberryChatRepo"

        /** Legacy static access for callers that cannot be injected yet. */
        fun instance(): StrawberryChatRepo = SiteObjectsEntryPoint.get(applicationContext).strawberryChatRepo()
    }
}
