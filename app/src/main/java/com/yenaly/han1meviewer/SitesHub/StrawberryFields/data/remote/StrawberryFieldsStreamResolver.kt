package com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.model.StrawberryFieldsStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Request
import java.io.IOException
import dagger.Lazy

@Singleton
class StrawberryFieldsStreamResolver @Inject constructor(
    private val strawberryFieldsNetwork: Lazy<StrawberryFieldsNetwork>,
    private val strawberryFieldsWebSniffer: Lazy<StrawberryFieldsWebSniffer>,
) {

    private val M3U8_REGEX = Regex("""https?://[^"'\s<>\\]+\.m3u8[^"'\s<>\\]*""")
    private val MP4_REGEX = Regex("""https?://[^"'\s<>\\]+\.mp4[^"'\s<>\\]*""")

    private val ST_ASSIGN = Regex("""getElementById\(\s*['"](?:robotlink|ideoooolink|norobotlink)['"]\s*\)\s*\.innerHTML\s*=\s*([^;]+);""")
    private val ST_PART = Regex("""['"]([^'"]*)['"]\s*\)?\s*((?:\.\s*substring\(\s*\d+\s*\)\s*)*)""")
    private val ST_SKIP = Regex("""substring\(\s*(\d+)\s*\)""")

    private val DOOD_PASS = Regex("""/pass_md5/[\w\-/]+""")
    private val DOOD_TOKEN = Regex("""[?&]token=([\w]+)""")

    private data class Page(val html: String, val url: String)

    suspend fun resolve(embed: String, pageUrl: String): StrawberryFieldsStream = withContext(Dispatchers.IO) {
        val page = runCatching { get(embed, pageUrl) }.getOrNull()

        val finalUrl = page?.url ?: embed
        var media = page?.let { streamtape(it.html, finalUrl) ?: doodstream(it.html, finalUrl) ?: generic(it.html) }
        if (media == null) media = strawberryFieldsWebSniffer.get().sniff(embed, pageUrl)
        if (media == null) throw IOException("No playable stream in embed page")
        val origin = originOf(finalUrl)
        StrawberryFieldsStream(media, "auto", "$origin/", origin)
    }

    private fun originOf(url: String): String =
        url.toHttpUrlOrNull()?.let { "${it.scheme}://${it.host}" }.orEmpty()

    private fun get(url: String, referer: String): Page {
        val request = Request.Builder().url(url).header("Referer", referer).get().build()
        strawberryFieldsNetwork.get().sharedOkHttpClient.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}")
            return Page(resp.body.string(), resp.request.url.toString())
        }
    }

    private fun generic(html: String): String? =
        M3U8_REGEX.find(html)?.value ?: MP4_REGEX.find(html)?.value

    private fun streamtape(html: String, embed: String): String? {
        val assign = ST_ASSIGN.findAll(html).lastOrNull()?.groupValues?.get(1) ?: return null
        val url = ST_PART.findAll(assign).joinToString("") { part ->
            ST_SKIP.findAll(part.groupValues[2]).fold(part.groupValues[1]) { text, skip ->
                text.substring(skip.groupValues[1].toInt().coerceAtMost(text.length))
            }
        }.trim()
        if (!url.contains("get_video")) return null
        val full = when {
            url.startsWith("http") -> url
            url.startsWith("//") -> "https:$url"
            else -> "${originOf(embed)}/${url.trimStart('/')}"
        }
        return if (full.contains("stream=")) full else "$full&stream=1"
    }

    private fun doodstream(html: String, embed: String): String? {
        val path = DOOD_PASS.find(html)?.value ?: return null
        val token = DOOD_TOKEN.find(html)?.groupValues?.get(1) ?: return null
        val base = runCatching { get(originOf(embed) + path, embed) }.getOrNull()?.html?.trim() ?: return null
        if (!base.startsWith("http")) return null
        val alphabet = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"
        val rand = (1..10).map { alphabet.random() }.joinToString("")
        return "$base$rand?token=$token&expiry=${System.currentTimeMillis()}"
    }

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun instance(): StrawberryFieldsStreamResolver = SiteObjectsEntryPoint.get(applicationContext).strawberryFieldsStreamResolver()
    }
}
