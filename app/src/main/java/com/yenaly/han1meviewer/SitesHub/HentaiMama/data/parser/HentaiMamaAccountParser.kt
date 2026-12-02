package com.yenaly.han1meviewer.SitesHub.HentaiMama.data.parser

import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.model.HentaiMamaAccountEpisode
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.model.HentaiMamaAccountInfo
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.model.HentaiMamaAccountPlaylist
import org.jsoup.Jsoup
import org.jsoup.nodes.Element

object HentaiMamaAccountParser {

    /** Returns null when the page is not the logged-in account page (login form, redirect...). */
    fun parseAccount(body: String, baseUrl: String): HentaiMamaAccountInfo? {
        val doc = Jsoup.parse(body, baseUrl)
        val root = doc.selectFirst("#dt-acc") ?: return null
        val nonce = root.attr("data-nonce").takeIf { it.isNotBlank() } ?: return null
        val userId = root.attr("data-user")
        val name = root.selectFirst(".dt-acc-name")?.text()?.trim().orEmpty()
        val avatar = root.selectFirst("img.dt-acc-avatar-img")?.absUrl("src").orEmpty()
        val email = doc.selectFirst("#panel-settings input#email")?.attr("value").orEmpty()
        val joined = root.selectFirst(".dt-acc-joined b")?.text()?.trim().orEmpty()
        val favSeries = root.selectFirst("#dt-acc-n-series")?.text()?.trim()?.toIntOrNull() ?: 0
        val favEps = root.selectFirst("#dt-acc-n-eps")?.text()?.trim()?.toIntOrNull() ?: 0
        val logout = root.selectFirst("a.dt-acc-menu-out")?.absUrl("href")?.takeIf { it.isNotBlank() }
        val playlists = doc.select("#panel-playlists a[href*=/playlist/]")
            .mapNotNull { a -> playlistOf(a) }
            .distinctBy { it.id }
        val pub = root.selectFirst("label.dt-acc-pub")
        return HentaiMamaAccountInfo(
            userId = userId,
            name = name,
            avatarUrl = avatar,
            email = email,
            nonce = nonce,
            joined = joined,
            favoriteSeries = favSeries,
            favoriteEpisodes = favEps,
            logoutUrl = logout,
            playlists = playlists,
            seriesPublic = pub?.attr("data-series") != "0",
            episodesPublic = pub?.attr("data-episodes") != "0",
        )
    }

    private fun playlistOf(a: Element): HentaiMamaAccountPlaylist? {
        val url = a.absUrl("href")
        val id = url.trimEnd('/').substringAfterLast('/')
        if (id.isBlank() || id == "playlist" || id == "playlists") return null
        val title = a.text().trim().ifBlank { a.attr("title").trim() }
            .ifBlank { a.selectFirst("img")?.attr("alt").orEmpty() }
            .ifBlank { id }
        return HentaiMamaAccountPlaylist(id = id, title = title, url = url)
    }

    /** Episode rows used by both the favorited-episodes list and the watch history. */
    fun parseEpisodes(html: String, baseUrl: String): List<HentaiMamaAccountEpisode> {
        if (html.isBlank()) return emptyList()
        val doc = Jsoup.parseBodyFragment(html, baseUrl)
        val containers = doc.select("article, li.item, .dt-acc-hrow, .dt-hist-item")
        val result = LinkedHashMap<String, HentaiMamaAccountEpisode>()
        fun add(container: Element) {
            val link = container.selectFirst("a[href*=/episodes/]") ?: return
            val url = link.absUrl("href")
            if (url.isBlank()) return
            val img = container.selectFirst("img")
            val thumb = (img?.absUrl("data-src")?.takeIf { it.isNotBlank() }
                ?: img?.absUrl("src"))?.takeIf { it.isNotBlank() }
            val title = container.selectFirst("h3, h2, .title, .sc-title")?.text()?.trim()
                ?.takeIf { it.isNotBlank() }
                ?: link.attr("title").trim().takeIf { it.isNotBlank() }
                ?: img?.attr("alt")?.trim()?.takeIf { it.isNotBlank() }
                ?: link.text().trim().takeIf { it.isNotBlank() }
                ?: url.trimEnd('/').substringAfterLast('/')
            val subtitle = container.selectFirst(".dt-hist-date, .date, time, .sc-meta, .data span")
                ?.text()?.trim()?.takeIf { it.isNotBlank() }
            result.putIfAbsent(
                url,
                HentaiMamaAccountEpisode(
                    url = url,
                    slug = url.trimEnd('/').substringAfterLast('/'),
                    title = title,
                    thumb = thumb,
                    subtitle = subtitle,
                ),
            )
        }
        if (containers.isNotEmpty()) containers.forEach(::add)
        if (result.isEmpty()) {
            // Fallback: any bare anchors to episode pages.
            doc.select("a[href*=/episodes/]").forEach { a ->
                val parent = a.parent() ?: a
                add(parent)
            }
        }
        return result.values.toList()
    }
}
