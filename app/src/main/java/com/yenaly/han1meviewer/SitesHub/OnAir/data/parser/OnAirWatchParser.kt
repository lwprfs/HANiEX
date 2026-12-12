package com.yenaly.han1meviewer.SitesHub.OnAir.data.parser

import com.yenaly.han1meviewer.util.logId

import android.util.Log
import com.yenaly.han1meviewer.SitesHub.OnAir.common.OnAirQuality
import com.yenaly.han1meviewer.SitesHub.OnAir.common.OnAirThumbCache
import com.yenaly.han1meviewer.SitesHub.OnAir.data.model.OnAirQualityLink
import com.yenaly.han1meviewer.SitesHub.OnAir.data.model.OnAirVideoCard
import com.yenaly.han1meviewer.SitesHub.OnAir.data.model.OnAirVideoDetail
import com.yenaly.han1meviewer.SitesHub.OnAir.data.model.OnAirVideoTag
import com.yenaly.han1meviewer.SitesHub.OnAir.data.model.StreamResult
import com.yenaly.han1meviewer.SitesHub.OnAir.data.parser.OnAirHtmlUtils.cleanText
import com.yenaly.han1meviewer.SitesHub.OnAir.data.parser.OnAirHtmlUtils.parseTrailingNumber
import com.yenaly.han1meviewer.SitesHub.OnAir.data.parser.OnAirHtmlUtils.parseViews
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

object OnAirWatchParser {

    private const val TAG = "OnAirWatchParser"
    private const val DEFAULT_QUALITY = "240"

    private val durationAttrRegex = Regex("""data-duration=["']([\d.]+)["']""")
    private val watchQueryQualityRegex = Regex("""[?&]quality=([^&]+)""")

    fun parseWatchPage(html: String, baseUrl: String): OnAirVideoDetail? {
        val doc = Jsoup.parse(html, baseUrl)
        val titleElement = doc.selectFirst("h1.watch-title") ?: doc.selectFirst("main .w-main h1")
        if (titleElement == null) {
            Log.w(TAG, "Watch page title not found")
            return null
        }

        val title = cleanText(titleElement.text())
        val videoId = extractVideoId(doc, baseUrl)

        val infoCard = doc.selectFirst("div.watch-info-card")
        val uploaderAnchor = infoCard?.selectFirst("a.watch-uploader-name")
            ?: doc.selectFirst(".w-main p.meta a[href^=/user/]")
        val uploaderName = uploaderAnchor?.text()?.trim()?.takeIf { it.isNotBlank() }
        val uploaderUrl = uploaderAnchor?.absUrl("href")?.takeIf { it.isNotBlank() }

        var statsText = (infoCard?.selectFirst("span.watch-stats")
            ?: doc.selectFirst(".w-main p.meta"))?.text()?.trim().orEmpty()
        uploaderName?.let { name ->
            if (statsText.startsWith(name)) statsText = statsText.removePrefix(name).trim().trim('·', ' ')
        }
        val statsParts = statsText.split("·").map { it.trim() }.filter { it.isNotBlank() }
        val viewsRaw = statsParts.getOrNull(0)?.takeIf { it.isNotBlank() }
        val views = parseViews(viewsRaw)
        val duration = statsParts.getOrNull(1)?.takeIf { it.isNotBlank() }
        val fileSize = statsParts.getOrNull(2)?.takeIf { it.isNotBlank() }

        val favoriteButton = infoCard?.selectFirst("button#favorite-btn")
            ?: doc.selectFirst(".w-main .actions form[action$=/favorite] button")
        val favoriteCount = favoriteButton
            ?.selectFirst("span#favorite-count")
            ?.text()?.let(::parseTrailingNumber)
        val isFavorited = favoriteButton?.attr("aria-pressed")?.equals("true", true) == true

        val tags = parseVideoTags(doc)
        val qualityLinks = parseQualityLinks(doc, baseUrl)
        val currentQuality = detectServedQuality(doc, baseUrl, qualityLinks)
        val qualityLinksByQuality = qualityLinks.associate { it.quality to it.url }
        val currentStream = parseCurrentStreamFromDoc(doc, baseUrl, currentQuality)
        val streamUrlByQuality = linkedMapOf<String, String>()
        if (currentStream != null) streamUrlByQuality[currentQuality] = currentStream.url
        collectAllStreams(doc, baseUrl).forEach { (q, url) ->
            streamUrlByQuality.putIfAbsent(q, url)
        }
        val currentMediaType = currentStream?.mediaType

        val recommended = parseRecommended(doc, baseUrl)
        val coverUrl = resolveCoverUrl(doc, baseUrl, videoId)

        Log.d(
            TAG,
            "parseWatchPage: id=${videoId.logId()} quality=$currentQuality " +
                    "streams=${streamUrlByQuality.keys} type=$currentMediaType " +
                    "qualityLinks=${qualityLinksByQuality.keys}",
        )

        return OnAirVideoDetail(
            videoId = videoId,
            title = title,
            uploaderName = uploaderName,
            uploaderUrl = uploaderUrl,
            views = views,
            viewsRaw = viewsRaw,
            duration = duration,
            fileSize = fileSize,
            favoriteCount = favoriteCount,
            isFavorited = isFavorited,
            tags = tags,
            qualityLinks = qualityLinks,
            qualityLinksByQuality = qualityLinksByQuality,
            streamUrlByQuality = streamUrlByQuality,
            currentQuality = currentQuality,
            currentMediaType = currentMediaType,
            recommendedVideos = recommended,
            coverUrl = coverUrl,
        )
    }

    private fun resolveCoverUrl(doc: Document, baseUrl: String, videoId: String): String {
        val poster = listOf("video#watch-video", "video#watch-video-fallback", "video[poster]")
            .firstNotNullOfOrNull { sel ->
                doc.selectFirst(sel)?.attr("poster")?.takeIf { it.isNotBlank() }
            }
        resolveCover(poster, baseUrl)?.let { return it }

        OnAirThumbCache.instance().get(videoId)?.let { return it }

        val meta = listOf(
            "meta[property=og:image]" to "content",
            "meta[name=twitter:image]" to "content",
            "link[rel=image_src]" to "href",
        ).firstNotNullOfOrNull { (sel, attr) ->
            doc.selectFirst(sel)?.attr(attr)?.takeIf { it.isNotBlank() }
        }
        return resolveCover(meta, baseUrl).orEmpty()
    }

    private fun resolveCover(raw: String?, baseUrl: String): String? {
        val value = raw?.trim()?.takeIf { it.isNotBlank() && !it.startsWith("data:") } ?: return null
        return resolveUrl(value, baseUrl)
    }

    /** Parses quality renditions advertised by the site's HLS master playlist. */
    fun parseHlsVariants(manifest: String, manifestUrl: String): List<OnAirQualityLink> {
        if (!manifest.trimStart().startsWith("#EXTM3U")) return emptyList()
        val lines = manifest.lineSequence().map { it.trim() }.toList()
        val variants = linkedMapOf<String, OnAirQualityLink>()
        val streamInfo = Regex("""RESOLUTION=\d+x(\d+)""", RegexOption.IGNORE_CASE)
        for (index in lines.indices) {
            val info = lines[index]
            if (!info.startsWith("#EXT-X-STREAM-INF:", ignoreCase = true)) continue
            val uri = lines.drop(index + 1).firstOrNull { it.isNotBlank() && !it.startsWith("#") }
                ?: continue
            val height = streamInfo.find(info)?.groupValues?.getOrNull(1)?.toIntOrNull()
                ?: Regex("""/(\d+)p(?:/|$)""", RegexOption.IGNORE_CASE)
                    .find(uri)?.groupValues?.getOrNull(1)?.toIntOrNull()
                ?: continue
            if (height <= 0) continue
            val absolute = resolveUrl(uri, manifestUrl) ?: continue
            val quality = height.toString()
            variants.putIfAbsent(
                quality,
                OnAirQualityLink(
                    quality = quality,
                    label = "${quality}p",
                    url = absolute,
                    sizeLabel = null,
                    isActive = false,
                ),
            )
        }
        return variants.values.sortedByDescending { it.quality.toIntOrNull() ?: 0 }
    }

    fun parseStreamFromPage(
        html: String,
        baseUrl: String,
        quality: String,
    ): StreamResult? {
        val doc = Jsoup.parse(html, baseUrl)
        if (quality == OnAirQuality.HLS) return parseHlsFromDoc(doc, baseUrl)
        return parseCurrentStreamFromDoc(doc, baseUrl, quality)
    }

    private fun parseCurrentStreamFromDoc(
        doc: Document,
        baseUrl: String,
        quality: String,
    ): StreamResult? {
        val videoEl = doc.selectFirst("video#watch-video")
            ?: doc.selectFirst("video#watch-video-fallback")
            ?: doc.selectFirst("video#player")
            ?: doc.selectFirst("video")
            ?: return null

        val hlsAttr = (videoEl.attr("data-hls-src").takeIf { it.isNotBlank() }
            ?: videoEl.attr("data-hls").takeIf { it.isNotBlank() })

        val sources = videoEl.select("source")
        for (source in sources) {
            val raw = source.attr("src").takeIf { it.isNotBlank() }
                ?: source.attr("data-savepage-src").takeIf { it.isNotBlank() }
                ?: continue
            val abs = resolveUrl(raw, baseUrl) ?: continue
            val fromUrl = qualityOfStreamUrl(abs)
            if (fromUrl == quality || (quality == "original" && fromUrl == null)) {
                val mime = source.attr("type").takeIf { it.isNotBlank() }
                    ?: guessMime(abs)
                return StreamResult(
                    quality = quality,
                    url = abs,
                    mediaType = mime,
                    isHls = abs.contains(".m3u8"),
                )
            }
        }

        // The current site places the MP4 URL in a fallback anchor inside the video element.
        val fallbackLinks = videoEl.select("a[href]") + doc.select(".w-main p.qual a[href], .w-main .qual a[href]")
        for (anchor in fallbackLinks) {
            val raw = anchor.attr("href").takeIf { it.isNotBlank() } ?: continue
            val abs = resolveUrl(raw, baseUrl) ?: continue
            val fromUrl = qualityOfStreamUrl(abs)
            if (fromUrl == quality || (quality == "original" && fromUrl == null && abs.contains("/v/"))) {
                return StreamResult(
                    quality = quality,
                    url = abs,
                    mediaType = guessMime(abs),
                    isHls = abs.contains(".m3u8", true),
                )
            }
        }

        if (hlsAttr != null && quality == "original") {
            val abs = resolveUrl(hlsAttr, baseUrl) ?: return null
            return StreamResult(
                quality = quality,
                url = abs,
                mediaType = "application/vnd.apple.mpegurl",
                isHls = true,
            )
        }

        return null
    }

    private fun mainVideo(doc: Document): Element? =
        doc.selectFirst("video#watch-video")
            ?: doc.selectFirst("video#watch-video-fallback")
            ?: doc.selectFirst("video#player")
            ?: doc.selectFirst("video")

    fun parseHlsFromDoc(doc: Document, baseUrl: String): StreamResult? {
        val videoEl = mainVideo(doc) ?: return null
        val raw = videoEl.attr("data-hls-src").takeIf { it.isNotBlank() }
            ?: videoEl.attr("data-hls").takeIf { it.isNotBlank() }
            ?: videoEl.select("source").firstNotNullOfOrNull { s ->
                (s.attr("src").takeIf { it.isNotBlank() }
                    ?: s.attr("data-savepage-src").takeIf { it.isNotBlank() })
                    ?.takeIf { it.contains(".m3u8", true) || it.contains("/hls/", true) }
            } ?: return null
        val abs = resolveUrl(raw, baseUrl) ?: return null
        return StreamResult(
            quality = OnAirQuality.HLS,
            url = abs,
            mediaType = "application/vnd.apple.mpegurl",
            isHls = true,
        )
    }

    private fun collectAllStreams(doc: Document, baseUrl: String): Map<String, String> {
        val out = linkedMapOf<String, String>()
        val videoEl = mainVideo(doc) ?: return out
        val fallback = videoEl.attr("data-fallback").takeIf { it.isNotBlank() }
        if (fallback != null) {
            val absolute = resolveUrl(fallback, baseUrl)
            val quality = absolute?.let(::qualityOfStreamUrl)
            if (absolute != null && quality != null) out.putIfAbsent(quality, absolute)
        }
        for (source in videoEl.select("source")) {
            val raw = source.attr("src").takeIf { it.isNotBlank() }
                ?: source.attr("data-savepage-src").takeIf { it.isNotBlank() }
                ?: continue
            val abs = resolveUrl(raw, baseUrl) ?: continue
            if (abs.contains(".m3u8", true) || abs.contains("/hls/", true)) continue
            val q = qualityOfStreamUrl(abs) ?: OnAirQuality.ORIGINAL
            out.putIfAbsent(q, abs)
        }
        val fallbackLinks = videoEl.select("a[href]") + doc.select(".w-main .qual a[href]")
        for (anchor in fallbackLinks) {
            val abs = resolveUrl(anchor.attr("href"), baseUrl) ?: continue
            val q = qualityOfStreamUrl(abs) ?: continue
            out.putIfAbsent(q, abs)
        }
        parseHlsFromDoc(doc, baseUrl)?.let { out[OnAirQuality.HLS] = it.url }
        return out
    }

    private fun detectServedQuality(
        doc: Document,
        baseUrl: String,
        links: List<OnAirQualityLink>,
    ): String {
        links.firstOrNull { it.isActive }?.quality?.let { return it }

        val videoEl = doc.selectFirst("video#watch-video")
            ?: doc.selectFirst("video#watch-video-fallback")
            ?: doc.selectFirst("video#player")
            ?: doc.selectFirst("video")
        if (videoEl != null) {
            for (source in videoEl.select("source")) {
                val raw = source.attr("src").takeIf { it.isNotBlank() }
                    ?: source.attr("data-savepage-src").takeIf { it.isNotBlank() }
                    ?: continue
                qualityOfStreamUrl(raw)?.let { return it }
            }
            if (videoEl.attr("data-hls-src").isNotBlank() || videoEl.attr("data-hls").isNotBlank()) return "original"
        }

        return extractQualityFromPageUrl(baseUrl)
            ?: doc.selectFirst(".w-main .qual a[href*='?q=']")?.attr("href")
                ?.let { Regex("""[?&]q=([^&]+)""").find(it)?.groupValues?.getOrNull(1) }
            ?: DEFAULT_QUALITY
    }

    fun qualityOfStreamUrl(url: String): String? {
        val streamq = Regex("""/streamq/\d+/(\d+)""", RegexOption.IGNORE_CASE).find(url)
        if (streamq != null) return streamq.groupValues[1]
        val direct = Regex("""/v/\d+/(\d+)\.(?:mp4|webm)(?:$|[?#])""", RegexOption.IGNORE_CASE).find(url)
        if (direct != null) return direct.groupValues[1]
        if (url.contains("/hls/", ignoreCase = true) ||
            url.contains(".m3u8", ignoreCase = true) ||
            Regex("""/stream/[a-f0-9]{16,}""", RegexOption.IGNORE_CASE).containsMatchIn(url)
        ) {
            return "original"
        }
        return null
    }

    private fun extractQualityFromPageUrl(url: String): String? {
        return watchQueryQualityRegex.find(url)?.groupValues?.getOrNull(1)
    }

    private fun guessMime(url: String): String? = when {
        url.contains(".webm", ignoreCase = true) -> "video/webm"
        url.contains(".m3u8", ignoreCase = true) -> "application/vnd.apple.mpegurl"
        url.contains(".mp4", ignoreCase = true) -> "video/mp4"
        else -> null
    }

    private fun resolveUrl(raw: String, baseUrl: String): String? {
        if (raw.isBlank()) return null
        if (raw.startsWith("http://") || raw.startsWith("https://")) return raw
        if (raw.startsWith("//")) return "http:$raw"

        return runCatching { java.net.URI(baseUrl).resolve(raw).toString() }.getOrNull()
            ?: runCatching {
                val u = java.net.URI(baseUrl)
                if (raw.startsWith("/")) "${u.scheme}://${u.authority}$raw" else null
            }.getOrNull()
            ?: if (raw.startsWith("/")) baseUrl.trimEnd('/') + raw
            else baseUrl.trimEnd('/') + "/" + raw
    }

    private fun extractVideoId(doc: Document, baseUrl: String): String {
        val canonical = doc.selectFirst("link[rel=canonical]")?.attr("href")
            ?.takeIf { it.isNotBlank() }
        val fromCanonical = canonical?.let(OnAirHtmlUtils::extractVideoId)
        if (fromCanonical != null) return fromCanonical

        val ogUrl = doc.selectFirst("meta[property=og:url]")?.attr("content")
            ?.takeIf { it.isNotBlank() }
        val fromOg = ogUrl?.let(OnAirHtmlUtils::extractVideoId)
        if (fromOg != null) return fromOg

        val fromBase = OnAirHtmlUtils.extractVideoId(baseUrl)
        if (fromBase != null) return fromBase

        val segment = OnAirHtmlUtils.extractPathSegment(baseUrl)
        if (segment != null && segment.all(Char::isDigit)) return segment

        return ""
    }

    private fun parseVideoTags(doc: Document): List<OnAirVideoTag> {
        val legacy = doc.select("ul#tag-list li.tag-pill")
        val modern = doc.select("#tags form.tagpill")
        return (if (legacy.isNotEmpty()) legacy else modern).mapNotNull { element: Element ->
            val action = element.attr("action")
            val id = element.id().removePrefix("tag-").takeIf { it.isNotBlank() }
                ?: Regex("""/tag/(\d+)/vote""").find(action)?.groupValues?.getOrNull(1)
                ?: return@mapNotNull null
            val name = (element.selectFirst("span.tag-name") ?: element.selectFirst("a[href^=/tag/]") )
                ?.text()?.let(::cleanText) ?: return@mapNotNull null
            val score = (element.selectFirst("span.tag-score") ?: element.selectFirst("small"))
                ?.text()?.let { Regex("""-?\d+""").find(it)?.value?.toIntOrNull() } ?: 0
            OnAirVideoTag(tagId = id, name = name, score = score)
        }
    }

    private fun parseQualityLinks(doc: Document, baseUrl: String): List<OnAirQualityLink> {
        val legacy = doc.select("nav.quality-links a.quality-link")
        val modern = doc.select(".w-main .qual a[href]").filter { anchor ->
            Regex("""[?&]q=([^&]+)""").containsMatchIn(anchor.attr("href")) &&
                    !anchor.attr("href").contains("/download")
        }
        return (if (legacy.isNotEmpty()) legacy else modern).distinctBy { anchor ->
            Regex("""[?&](?:quality|q)=([^&]+)""").find(anchor.attr("href"))?.groupValues?.getOrNull(1)
                ?: qualityOfStreamUrl(anchor.attr("href"))
        }.mapNotNull { anchor ->
            val href = anchor.absUrl("href").takeIf { it.isNotBlank() }
                ?: resolveUrl(anchor.attr("href"), baseUrl)
                ?: return@mapNotNull null
            val quality = Regex("""[?&](?:quality|q)=([^&]+)""")
                .find(href)?.groupValues?.getOrNull(1)
                ?: qualityOfStreamUrl(href)
                ?: return@mapNotNull null
            val fullText = anchor.text().trim()
            val label = fullText.substringBefore('(').trim().ifBlank { quality }
            val sizeLabel = fullText.substringAfter('(', "").substringBefore(')').trim()
                .takeIf { it.isNotBlank() }?.let { "($it)" }
            val isActive = anchor.hasClass("is-active") || anchor.hasClass("active") ||
                    anchor.attr("aria-current") == "page"
            OnAirQualityLink(
                quality = quality,
                label = label,
                url = href,
                sizeLabel = sizeLabel,
                isActive = isActive,
            )
        }
    }

    private fun parseRecommended(doc: Document, baseUrl: String): List<OnAirVideoCard> {
        val sidebar = doc.selectFirst("div.watch-sidebar-videos")
            ?: doc.selectFirst("div.sidebar-card.watch-sidebar-videos")
            ?: doc.selectFirst("main .watch aside.side .grid")
            ?: return emptyList()
        val anchors = sidebar.select("a.sidebar-item").ifEmpty { sidebar.select("article.card") }
        return anchors.mapNotNull { item ->
            val anchor = if (item.tagName() == "a") item else item.selectFirst("a.thumb[href], h3 a[href]") ?: return@mapNotNull null
            runCatching {
                val href = anchor.absUrl("href").takeIf { it.isNotBlank() }
                    ?: return@runCatching null
                val videoId = OnAirHtmlUtils.extractVideoId(href)
                    ?: return@runCatching null
                val title = (anchor.selectFirst("span.sidebar-title")
                    ?: item.selectFirst("h3 a, h3"))?.text()?.let(::cleanText)
                    ?: return@runCatching null
                val uploader = (anchor.selectFirst("span.sidebar-uploader")
                    ?: item.selectFirst("p.meta a[href^=/user/]"))?.text()
                    ?.trim()?.takeIf { it.isNotBlank() }
                val thumb = anchor.selectFirst("span.sidebar-thumb-wrap img")
                    ?: item.selectFirst("img")
                val thumbUrl = thumb?.absUrl("src")?.takeIf { it.isNotBlank() } ?: ""
                val preview = thumb?.attr("data-preview")?.takeIf { it.isNotBlank() }
                val duration = (anchor.selectFirst("span.thumb-duration-sm")
                    ?: item.selectFirst(".dur"))?.text()?.trim()
                OnAirThumbCache.instance().put(videoId, thumbUrl)
                OnAirVideoCard(
                    videoId = videoId,
                    title = title,
                    thumbUrl = thumbUrl,
                    previewUrl = preview,
                    duration = duration,
                    uploaderName = uploader,
                    viewsRaw = null,
                    views = null,
                )
            }.onFailure { Log.w(TAG, "Failed rec card: ${it.message}") }
                .getOrNull()
        }
    }

    fun parseDataDurationSeconds(html: String): Long? {
        val match = durationAttrRegex.find(html) ?: return null
        return match.groupValues[1].toDoubleOrNull()?.toLong()
    }
}
