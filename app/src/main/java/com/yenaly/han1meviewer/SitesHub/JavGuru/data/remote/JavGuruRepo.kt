package com.yenaly.han1meviewer.SitesHub.JavGuru.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import com.yenaly.han1meviewer.SitesHub.JavGuru.common.JavGuruConstants
import com.yenaly.han1meviewer.SitesHub.JavGuru.data.model.JavGuruComment
import com.yenaly.han1meviewer.SitesHub.JavGuru.data.model.JavGuruComments
import com.yenaly.han1meviewer.SitesHub.JavGuru.data.model.JavGuruDetail
import com.yenaly.han1meviewer.SitesHub.JavGuru.data.model.JavGuruIndexPage
import com.yenaly.han1meviewer.SitesHub.JavGuru.data.model.JavGuruListPage
import com.yenaly.han1meviewer.SitesHub.JavGuru.data.parser.JavGuruParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MultipartBody
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import dagger.Lazy

@Singleton
class JavGuruRepo @Inject constructor(
    private val javGuruNetwork: Lazy<JavGuruNetwork>,
) {

    private suspend fun fetchHtml(url: String): String = withContext(Dispatchers.IO) {
        val response = javGuruNetwork.get().service.get(url)
        if (!response.isSuccessful) throw IOException("HTTP ${response.code()}")
        response.body()?.string().orEmpty()
    }

    suspend fun listing(path: String, page: Int, sortQuery: String = ""): Result<JavGuruListPage> =
        runCatching {
            withContext(Dispatchers.Default) {
                if (path.trimEnd('/') == JavGuruConstants.RANK_PATH) {
                    if (page > 1) {
                        JavGuruListPage(emptyList(), false)
                    } else {
                        JavGuruParser.parseRankPage(
                            fetchHtml(JavGuruConstants.listUrl(path, 1))
                        )
                    }
                } else {
                    JavGuruParser.parseListPage(
                        fetchHtml(JavGuruConstants.listUrl(path, page, sortQuery))
                    )
                }
            }
        }

    suspend fun index(path: String, page: Int): Result<JavGuruIndexPage> = runCatching {
        withContext(Dispatchers.Default) {
            JavGuruParser.parseIndexPage(fetchHtml(JavGuruConstants.listUrl(path, page)))
        }
    }

    suspend fun search(query: String, page: Int): Result<JavGuruListPage> = runCatching {
        withContext(Dispatchers.Default) {
            JavGuruParser.parseListPage(fetchHtml(JavGuruConstants.searchUrl(query, page)))
        }
    }

    suspend fun detail(code: String): Result<JavGuruDetail> = runCatching {
        withContext(Dispatchers.Default) {
            val html = runCatching { fetchHtml(JavGuruConstants.videoUrl(code)) }
                .getOrElse { fetchHtml("${JavGuruConstants.BASE_URL}/?p=$code") }
            JavGuruParser.parseDetail(html, code)
                ?: throw IOException("Could not read video page")
        }
    }

    suspend fun comments(code: String): Result<JavGuruComments> = runCatching {
        withContext(Dispatchers.Default) {
            JavGuruParser.parseComments(fetchHtml(JavGuruConstants.videoUrl(code)))
        }
    }


    fun canReplyTo(comment: JavGuruComment): Boolean = comment.depth < MAX_REPLY_DEPTH

    suspend fun postComment(
        code: String,
        name: String,
        email: String,
        text: String,
        parent: JavGuruComment?,
        nonceName: String,
    ): Result<Unit> = runCatching {
        withContext(Dispatchers.IO) {
            val client = javGuruNetwork.get().sharedOkHttpClient
            val url = JavGuruConstants.BASE_URL + AJAX_PATH

            fun call(fields: Map<String, String>): String {
                val body = MultipartBody.Builder().setType(MultipartBody.FORM).apply {
                    fields.forEach { (k, v) -> addFormDataPart(k, v) }
                }.build()
                val request = Request.Builder()
                    .url(url)
                    .post(body)
                    .header("Referer", JavGuruConstants.videoUrl(code))
                    .header("Origin", JavGuruConstants.BASE_URL)
                    .header("X-Requested-With", "XMLHttpRequest")
                    .build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
                    return response.body?.string().orEmpty()
                }
            }

            val nonce = runCatching {
                JSONObject(call(mapOf("action" to "wpdGetNonce", "postId" to code)))
                    .optJSONObject("data")?.optString(nonceName).orEmpty()
            }.getOrDefault("")

            val fields = LinkedHashMap<String, String>()
            fields["action"] = "wpdAddComment"
            fields["wc_comment"] = text
            fields["wc_name"] = name
            fields["wc_email"] = email
            fields["submit"] = "Post Comment"
            fields["wpdiscuz_unique_id"] = if (parent == null) "0_0" else "${parent.id}_${parent.parentId}"
            fields["wpd_comment_depth"] = ((parent?.depth ?: 0) + 1).toString()
            fields["postId"] = code
            if (nonce.isNotBlank()) fields[nonceName] = nonce

            val response = call(fields)
            val json = runCatching { JSONObject(response) }
                .getOrElse { throw IOException("Unexpected response") }
            if (!json.optBoolean("success", false)) {
                val data = json.opt("data")
                throw IOException(if (data is String) data else "Rejected by site")
            }
        }
    }

    companion object {
        private const val AJAX_PATH = "/wp-admin/admin-ajax.php"
        private const val MAX_REPLY_DEPTH = 3

        /** Legacy static access for callers that cannot be injected yet. */
        fun instance(): JavGuruRepo = SiteObjectsEntryPoint.get(applicationContext).javGuruRepo()
    }
}
