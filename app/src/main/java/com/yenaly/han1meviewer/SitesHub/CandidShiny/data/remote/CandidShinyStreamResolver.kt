package com.yenaly.han1meviewer.SitesHub.CandidShiny.data.remote

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.util.logHost

import android.util.Log
import com.yenaly.han1meviewer.SitesHub.CandidShiny.common.CandidShinyConstants
import com.yenaly.han1meviewer.SitesHub.CandidShiny.data.model.CandidShinySource
import okhttp3.Request
import org.json.JSONObject
import dagger.Lazy

/**
 * Resolves `https://streamcash.to/embed/{id}`: the page holds
 * `window.__PCr='<base64 json>'`; the JSON `src` is a plain, unsigned HLS url
 * (`https://cdn.streamcash.to/videos/{id}/index.m3u8`). The embed is parsed over HTTP only
 * (never loaded in a WebView) so its ad / pop-under hooks (`rz`, `rzs`, `wc`, `nf`) stay inert.
 */
@Singleton
class CandidShinyStreamResolver @Inject constructor(
    private val candidShinyNetwork: Lazy<CandidShinyNetwork>,
) {

    private val PCR_REGEX = Regex("""window\.__PCr\s*=\s*['"]([A-Za-z0-9+/=_\-\s]+)['"]""")
    private val MEDIA_REGEX = Regex(
        """https?://[^\s"'<>\\]+?\.(?:m3u8|mp4)(?:\?[^\s"'<>\\]*)?""",
        RegexOption.IGNORE_CASE,
    )
    private val HEIGHT_REGEX = Regex("""(\d{3,4})\s*p""", RegexOption.IGNORE_CASE)

    /** Ad / tracker hosts the resolver must never pick (report section 1). */
    private val IGNORED_HOSTS = listOf(
        "acscdn.com", "magsrv.com", "pemsrv.com", "carwheelcn.com", "nresystems.com",
        "show-sb.com", "cloudpiko.com", "bkcdn.net", "auctionr.org", "g2288.com", "u5s5.com",
        "intelligenceadx.com", "usrpubtrck.com", "adsco.re", "rm358.com", "yandex.ru",
        "googlesyndication.com", "googletagservices.com", "cloudflareinsights.com",
        "coruftuiov.com", "rirki.com", "webls.net", "facebook.com", "realsrv.com",
        "exoclick", "juicyads", "trafficjunky", "doubleclick",
    )

    fun resolve(embeds: List<String>, pageUrl: String): List<CandidShinySource> {
        for (embed in embeds.take(MAX_EMBEDS)) {
            val sources = runCatching { resolveOne(embed, pageUrl) }
                .onFailure { Log.w(TAG, "resolve failed for ${embed.logHost()}", it) }
                .getOrDefault(emptyList())
            if (sources.isNotEmpty()) return sources
        }
        return emptyList()
    }

    private fun isIgnored(url: String): Boolean {
        val host = runCatching { java.net.URI(url).host }.getOrNull().orEmpty().lowercase()
        return IGNORED_HOSTS.any { host.contains(it) }
    }

    private fun decodeConfig(html: String): JSONObject? {
        val raw = PCR_REGEX.find(html)?.groupValues?.get(1)?.replace(Regex("\\s"), "") ?: return null
        val bytes = runCatching { android.util.Base64.decode(raw, android.util.Base64.DEFAULT) }
            .recoverCatching { android.util.Base64.decode(raw, android.util.Base64.URL_SAFE) }
            .getOrNull() ?: return null
        return runCatching { JSONObject(String(bytes, Charsets.UTF_8)) }.getOrNull()
    }

    private fun resolveOne(embedUrl: String, pageUrl: String): List<CandidShinySource> {
        val request = Request.Builder()
            .url(embedUrl)
            .header("Referer", pageUrl)
            .header("Accept", "text/html,application/xhtml+xml,*/*;q=0.8")
            .build()
        // A failed embed fetch is not fatal: the HLS url can still be built from the video id.
        val html = runCatching {
            candidShinyNetwork.get().sharedOkHttpClient.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) {
                    Log.w(TAG, "HTTP ${resp.code} for ${embedUrl.logHost()}")
                    ""
                } else {
                    resp.body.string()
                }
            }
        }.onFailure { Log.w(TAG, "embed fetch failed for ${embedUrl.logHost()}", it) }
            .getOrDefault("")

        val urls = LinkedHashSet<String>()
        decodeConfig(html)?.optString("src").orEmpty()
            .replace("\\/", "/")
            .takeIf { it.startsWith("http") }
            ?.let(urls::add)

        if (urls.isEmpty()) {
            MEDIA_REGEX.findAll(html.replace("\\/", "/").replace("&amp;", "&"))
                .forEach { urls.add(it.value) }
        }

        val usable = urls.filter { !isIgnored(it) }.ifEmpty {
            listOfNotNull(CandidShinyConstants.streamIdOf(embedUrl)?.let(CandidShinyConstants::hlsUrl))
        }
        return usable.mapIndexed { index, url ->
            val height = HEIGHT_REGEX.find(url.substringBefore('?').substringAfterLast('/'))
                ?.groupValues?.get(1)?.toIntOrNull() ?: 0
            val label = when {
                height > 0 -> "${height}p"
                usable.size == 1 -> "Default"
                else -> "Source ${index + 1}"
            }
            CandidShinySource(
                label = label,
                url = url,
                height = height,
                referer = CandidShinyConstants.STREAM_REFERER,
            )
        }.distinctBy { it.label }.sortedByDescending { it.height }
    }

    companion object {
        private const val TAG = "CandidShinyResolver"
        private const val MAX_EMBEDS = 3
    }
}
