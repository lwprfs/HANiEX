package com.yenaly.han1meviewer.SitesHub.StrawberryFields.common

import okhttp3.FormBody
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import org.jsoup.Jsoup
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap

/**
 * Full size photos are hosted externally (imagetwist, imx.to, pixhost, ...) and a gallery only
 * links to each host's viewer page. This turns such a request into the real image, both for the
 * photo viewer and for downloads.
 */
object StrawberryFieldsImageHostInterceptor : Interceptor {

    private val thumbs = ConcurrentHashMap<String, String>()
    private val resolved = ConcurrentHashMap<String, String>()

    fun register(photos: List<String>, thumbUrls: List<String>) {
        photos.zip(thumbUrls).forEach { (page, thumb) ->
            thumbs[page.toHttpUrlOrNull()?.toString() ?: page] = thumb
        }
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val pageUrl = request.url.toString()
        if (pageUrl !in thumbs) return chain.proceed(request)

        resolved[pageUrl]?.let { cached ->
            val response = chain.proceed(imageRequest(request, cached, pageUrl))
            if (response.isImage()) return response
            response.close()
            resolved.remove(pageUrl)
        }

        // Read the viewer page. Some hosts answer the link with the image itself.
        val first = chain.proceed(pageRequest(request, pageUrl).build())
        if (first.isImage()) return first
        var html = first.use { if (it.isSuccessful) it.body.string() else "" }
        var image = findImage(html, pageUrl)

        // imx.to shows a "continue to image" form first.
        if (image == null && html.contains("imgContinue")) {
            val form = FormBody.Builder().add("imgContinue", "Continue to image...").build()
            html = chain.proceed(pageRequest(request, pageUrl).post(form).build())
                .use { if (it.isSuccessful) it.body.string() else "" }
            image = findImage(html, pageUrl)
        }

        for (candidate in listOfNotNull(image, deriveFromThumb(pageUrl))) {
            val response = chain.proceed(imageRequest(request, candidate, pageUrl))
            if (response.isImage()) {
                resolved[pageUrl] = candidate
                return response
            }
            response.close()
        }
        throw IOException("Could not load the full size image")
    }

    private fun Response.isImage(): Boolean =
        isSuccessful && header("Content-Type")?.startsWith("image/") == true

    private fun pageRequest(original: Request, url: String): Request.Builder =
        original.newBuilder().url(url).get()
            .header("Accept", "text/html,application/xhtml+xml")
            .header("Referer", "${StrawberryFieldsConstants.BASE_URL}/")

    private fun imageRequest(original: Request, url: String, referer: String): Request =
        original.newBuilder().url(url).header("Referer", referer).build()

    private fun findImage(html: String, pageUrl: String): String? {
        if (html.isEmpty()) return null
        val doc = Jsoup.parse(html, pageUrl)
        val element = doc.selectFirst(
            "img.pic[src], img#image[src], img.image-img[src], img.centred[src], " +
                    "img[src*=imagetwist.com/i/], img[src*=imx.to/u/i/], img[src*=imx.to/i/]"
        )
        val url = element?.absUrl("src")?.takeIf { it.isNotBlank() }
            ?: doc.selectFirst("meta[property=og:image]")?.attr("content")
        return url?.takeIf { it.startsWith("http") && !it.contains("/th/") && !it.contains("/thumbs/") }
    }

    private fun deriveFromThumb(pageUrl: String): String? {
        val thumb = thumbs[pageUrl] ?: return null
        return when {
            thumb.contains("imagetwist.com/th/") ->
                thumb.replace("/th/", "/i/") + "/" + pageUrl.substringAfterLast('/')
            thumb.contains("/u/t/") -> thumb.replace("/u/t/", "/u/i/")
            thumb.contains("pixhost.") && thumb.contains("/thumbs/") ->
                thumb.replace(Regex("""//t(\d+)\."""), "//img$1.").replace("/thumbs/", "/images/")
            else -> null
        }
    }
}
