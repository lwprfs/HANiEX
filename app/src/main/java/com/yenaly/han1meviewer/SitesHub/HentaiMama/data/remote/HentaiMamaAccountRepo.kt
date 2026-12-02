package com.yenaly.han1meviewer.SitesHub.HentaiMama.data.remote

import android.util.Log
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.model.HentaiMamaAccountEpisode
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.model.HentaiMamaAccountInfo
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.model.HentaiMamaAccountPage
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.model.HentaiMamaNotSignedInException
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.model.HentaiMamaSessionCheck
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.model.SeriesCard
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.parser.HentaiMamaAccountParser
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.parser.HentaiMamaSeriesCardParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.Request
import org.json.JSONObject

/**
 * Talks to HentaiMama's DooPlay account endpoints (`dt_acc_*` admin-ajax actions).
 * Every call needs the per-session nonce printed on `/my-account/`, which is cached
 * and refreshed once if the server rejects it.
 */
object HentaiMamaAccountRepo {

    private const val TAG = "HentaiMamaAccountRepo"
    const val PER_PAGE = 18

    @Volatile
    private var cached: HentaiMamaAccountInfo? = null

    val accountUrl: String get() = "${HentaiMamaNetwork.baseUrl.trimEnd('/')}/my-account/"

    fun invalidate() {
        cached = null
    }

    suspend fun checkSession(): HentaiMamaSessionCheck = withContext(Dispatchers.IO) {
        try {
            val info = loadAccount()
            if (info == null) {
                HentaiMamaSessionCheck.LoggedOut
            } else {
                HentaiMamaSessionCheck.LoggedIn(info)
            }
        } catch (e: Exception) {
            Log.w(TAG, "checkSession failed", e)
            HentaiMamaSessionCheck.Unknown(e)
        }
    }

    private fun loadAccount(): HentaiMamaAccountInfo? {
        val client = HentaiMamaNetwork.sharedOkHttpClient
        val request = Request.Builder().url(accountUrl).get().build()
        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            val body = resp.body?.string().orEmpty()
            val info = HentaiMamaAccountParser.parseAccount(body, HentaiMamaNetwork.baseUrl)
            cached = info
            return info
        }
    }

    suspend fun getAccount(forceRefresh: Boolean = false): Result<HentaiMamaAccountInfo> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (!forceRefresh) cached?.let { return@runCatching it }
                loadAccount() ?: throw HentaiMamaNotSignedInException()
            }
        }

    private fun postAjax(action: String, nonce: String, params: Map<String, String>): JSONObject {
        val form = FormBody.Builder().add("action", action).add("nonce", nonce)
        params.forEach { (k, v) -> form.add(k, v) }
        val request = Request.Builder()
            .url(HentaiMamaNetwork.apiUrl)
            .post(form.build())
            .header("X-Requested-With", "XMLHttpRequest")
            .header("Origin", HentaiMamaNetwork.baseUrl.trimEnd('/'))
            .header("Referer", accountUrl)
            .header("Accept", "application/json, text/javascript, */*; q=0.01")
            .build()
        HentaiMamaNetwork.sharedOkHttpClient.newCall(request).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            if (resp.code == 403 || text.trim() == "-1" || text.trim() == "0") {
                throw HentaiMamaNotSignedInException()
            }
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            return JSONObject(text)
        }
    }

    /** Runs an ajax action, refreshing the nonce once if the first attempt is rejected. */
    private suspend fun ajax(action: String, params: Map<String, String>): JSONObject =
        withContext(Dispatchers.IO) {
            var info = cached ?: loadAccount() ?: throw HentaiMamaNotSignedInException()
            var json = runCatching { postAjax(action, info.nonce, params) }
            if (json.isFailure || json.getOrNull()?.optBoolean("success") != true) {
                info = loadAccount() ?: throw HentaiMamaNotSignedInException()
                json = runCatching { postAjax(action, info.nonce, params) }
            }
            json.getOrThrow().also {
                if (!it.optBoolean("success")) {
                    error(it.optString("data").ifBlank { "Request failed" })
                }
            }
        }

    suspend fun getFavoriteSeries(
        page: Int,
        sort: String,
    ): Result<HentaiMamaAccountPage<SeriesCard>> = runCatching {
        val data = ajax("dt_acc_fav", favParams("series", page, sort)).getJSONObject("data")
        val html = data.optString("html")
        HentaiMamaAccountPage(
            items = HentaiMamaSeriesCardParser.parseCards(html, HentaiMamaNetwork.baseUrl),
            page = data.optInt("page", page),
            hasNext = data.optBoolean("has_next"),
        )
    }

    suspend fun getFavoriteEpisodes(
        page: Int,
        sort: String,
    ): Result<HentaiMamaAccountPage<HentaiMamaAccountEpisode>> = runCatching {
        val data = ajax("dt_acc_fav", favParams("episodes", page, sort)).getJSONObject("data")
        HentaiMamaAccountPage(
            items = HentaiMamaAccountParser.parseEpisodes(
                data.optString("html"), HentaiMamaNetwork.baseUrl,
            ),
            page = data.optInt("page", page),
            hasNext = data.optBoolean("has_next"),
        )
    }

    private fun favParams(tab: String, page: Int, sort: String) = mapOf(
        "user" to (cached?.userId.orEmpty()),
        "tab" to tab,
        "page" to page.toString(),
        "per" to PER_PAGE.toString(),
        "layout" to "details",
        "sort" to sort,
    )

    suspend fun getHistory(page: Int): Result<HentaiMamaAccountPage<HentaiMamaAccountEpisode>> =
        runCatching {
            val data = ajax(
                "dt_acc_history",
                mapOf("page" to page.toString(), "sort" to "last", "rev" to "1", "from" to ""),
            ).getJSONObject("data")
            HentaiMamaAccountPage(
                items = HentaiMamaAccountParser.parseEpisodes(
                    data.optString("html"), HentaiMamaNetwork.baseUrl,
                ),
                page = data.optInt("page", page),
                hasNext = data.optBoolean("has_next"),
            )
        }

    suspend fun clearHistory(): Result<String> = runCatching {
        ajax("dt_acc_history_clear", emptyMap()).getJSONObject("data").optString("message")
    }

    /** Returns the new paused state reported by the server. */
    suspend fun setHistoryPaused(paused: Boolean): Result<Boolean> = runCatching {
        ajax("dt_acc_history_pause", mapOf("paused" to if (paused) "1" else "0"))
            .getJSONObject("data").optBoolean("paused", paused)
    }

    /** `type` is `series` or `episodes`. */
    suspend fun setFavoritesPublic(type: String, public: Boolean): Result<Boolean> = runCatching {
        ajax("dt_acc_privacy", mapOf("type" to type, "public" to if (public) "1" else "0"))
            .getJSONObject("data").optBoolean("public", public)
    }

    /**
     * Toggles a favorite through DooPlay's Simple Likes handler. The nonce here is the
     * one printed on the favorite button itself, not the account nonce.
     * Returns true when the item is now favorited.
     */
    suspend fun toggleFavorite(postId: Int, buttonNonce: String): Result<Boolean> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (!HentaiMamaCookieJar.hasSession(HentaiMamaNetwork.hostName())) {
                    throw HentaiMamaNotSignedInException()
                }
                val form = FormBody.Builder()
                    .add("action", "process_simple_like")
                    .add("post_id", postId.toString())
                    .add("nonce", buttonNonce)
                    .add("is_comment", "0")
                    .build()
                val request = Request.Builder()
                    .url(HentaiMamaNetwork.apiUrl)
                    .post(form)
                    .header("X-Requested-With", "XMLHttpRequest")
                    .header("Referer", HentaiMamaNetwork.baseUrl)
                    .build()
                HentaiMamaNetwork.sharedOkHttpClient.newCall(request).execute().use { resp ->
                    if (!resp.isSuccessful) error("HTTP ${resp.code}")
                    val json = JSONObject(resp.body?.string().orEmpty())
                    invalidate()
                    json.optString("status") != "unliked"
                }
            }
        }

    /** Hits WordPress' logout link (carries its own nonce). Local state is cleared by the caller. */
    suspend fun signOutRemote() = withContext(Dispatchers.IO) {
        runCatching {
            val url = (cached ?: loadAccount())?.logoutUrl ?: return@runCatching
            val request = Request.Builder().url(url).get().build()
            HentaiMamaNetwork.sharedOkHttpClient.newCall(request).execute().close()
        }.onFailure { Log.w(TAG, "remote sign-out failed", it) }
        invalidate()
    }
}
