package com.yenaly.han1meviewer.ui.navigation

import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.common.BlinkgirlConstants
import com.yenaly.han1meviewer.SitesHub.Buondua.common.BuonduaConstants
import com.yenaly.han1meviewer.SitesHub.Coomer.common.CoomerConstants
import com.yenaly.han1meviewer.SitesHub.Coser.common.CoserConstants
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.common.CosplayboobsConstants
import com.yenaly.han1meviewer.SitesHub.Cosplaytele.common.CosplayteleConstants
import com.yenaly.han1meviewer.SitesHub.FapFolder.common.FapFolderUrlUtils
import com.yenaly.han1meviewer.SitesHub.FuckingSession.common.FuckingSessionConstants
import com.yenaly.han1meviewer.SitesHub.FullVideos.common.FullVideosConstants
import com.yenaly.han1meviewer.SitesHub.HornySimp.common.HornySimpConstants
import com.yenaly.han1meviewer.SitesHub.JavMost.common.JavMostConstants
import com.yenaly.han1meviewer.SitesHub.PerverZija.common.PerverZijaConstants
import com.yenaly.han1meviewer.SitesHub.JavDock.common.JavDockConstants
import com.yenaly.han1meviewer.SitesHub.JavGuru.common.JavGuruConstants
import com.yenaly.han1meviewer.SitesHub.LeakGallery.common.LeakGalleryConstants
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.common.StrawberryFieldsConstants
import com.yenaly.han1meviewer.SitesHub.Thotvid.common.ThotvidConstants
import com.yenaly.han1meviewer.SitesHub.Wumaobi.common.WumaobiConstants
import com.yenaly.han1meviewer.SitesHub.XHamster.common.XHamsterConstants
import com.yenaly.han1meviewer.SitesHub.XXXTube.common.XXXTubeConstants
import com.yenaly.han1meviewer.logic.network.SiteNetworks
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

object SiteDeepLink {

    sealed interface Result {
        data class Open(val request: PendingVideoOpen) : Result

        data class Unavailable(val site: SiteType? = null) : Result
    }

    private sealed interface Target {
        data class Video(val code: String, val path: String? = null) : Target
        data class Search(val query: String) : Target
        data object Home : Target
    }

    fun resolve(rawUrl: String?): Result {
        val url = rawUrl?.trim()?.toHttpUrlOrNull() ?: return Result.Unavailable()
        val site = SiteNetworks.siteForHost(url.host)?.siteType ?: return Result.Unavailable()
        val target = runCatching { parse(site, url) }.getOrNull()
            ?: return Result.Unavailable(site)

        val request = when (target) {
            is Target.Video -> PendingVideoOpen(
                site = site,
                videoCode = target.code,
                path = target.path,
                title = target.code,
            )

            is Target.Search -> PendingVideoOpen(
                site = site,
                videoCode = "",
                title = target.query,
                route = siteSearchKey(site, target.query),
            )

            Target.Home -> PendingVideoOpen(
                site = site,
                videoCode = "",
                title = CrossSiteNavigator.instance().siteLabel(site),
                route = siteHomeKey(site),
            )
        }
        return Result.Open(request)
    }

    private fun parse(site: SiteType, url: HttpUrl): Target? {
        val segs = url.pathSegments.filter { it.isNotEmpty() }
        val path = url.encodedPath

        if (segs.isEmpty() && url.querySize == 0) return Target.Home

        return when (site) {
            SiteType.HANIME, SiteType.JAVCHU -> parseHanime(url, segs)
            SiteType.MISSAV -> parseMissAv(segs)
            SiteType.HENTAIMAMA -> parseHentaiMama(url, segs)

            SiteType.ONAIR -> {
                if (segs.size == 2 && segs[0] == "watch" && segs[1].isDigits()) {
                    Target.Video(segs[1])
                } else null
            }

            SiteType.STRAWBERRY -> {
                val id = segs.singleOrNull()?.let { STRAWBERRY_FILE.matchEntire(it) }
                    ?.groupValues?.get(1)
                id?.let { Target.Video(it) }
            }

            SiteType.FAPFOLDER -> {
                if (segs.size == 2 && segs[0] == "posts") {
                    FapFolderUrlUtils.extractPostSlug(url.toString())?.let { Target.Video(it) }
                } else null
            }

            SiteType.SUPJAV -> {
                val last = segs.lastOrNull()
                val id = last?.let { SUPJAV_PAGE.matchEntire(it) }?.groupValues?.get(1)
                if (id != null && (segs.size == 1 || (segs.size == 2 && segs[0].isLangLike()))) {
                    Target.Video(id)
                } else {
                    wpSearch(url, segs, allowLangPrefix = true)
                }
            }

            SiteType.ROUVIDEO -> when {
                segs.size == 2 && segs[0] == "v" && ROU_ID.matches(segs[1]) -> Target.Video(segs[1])
                segs.size == 1 && segs[0] == "search" -> url.keyword("q")?.let { Target.Search(it) }
                else -> null
            }

            SiteType.XHAMSTER -> when {
                segs.size == 2 && segs[0] == "videos" ->
                    XHamsterConstants.codeFromUrl("/videos/${segs[1]}")?.let { Target.Video(it) }

                segs.size == 2 && segs[0] == "search" -> Target.Search(segs[1].trim())
                else -> null
            }

            SiteType.BUONDUA -> when {
                segs.isEmpty() -> url.keyword("search")?.let { Target.Search(it) }
                segs.size == 1 ->
                    BuonduaConstants.albumCodeFromUrl(url.toString())?.let { Target.Video(it) }

                else -> null
            }

            SiteType.BLINKGIRL -> when {
                segs.isEmpty() -> url.keyword("s")?.let { Target.Search(it) }
                segs.size == 1 ->
                    BlinkgirlConstants.albumCodeFromUrl(url.toString())?.let { Target.Video(it) }

                else -> null
            }

            SiteType.COSPLAYTELE -> when {
                segs.isEmpty() -> url.keyword("s")?.let { Target.Search(it) }
                else -> CosplayteleConstants.slugFromPath(path)?.let { Target.Video(it) }
            }

            SiteType.COSPLAYBOOBS -> when {
                segs.size == 1 && segs[0] == "search" ->
                    url.keyword("search")?.let { Target.Search(it) }

                else -> CosplayboobsConstants.slugFromPath(path)?.let { Target.Video(it) }
            }

            SiteType.STRAWBERRYFIELDS ->
                StrawberryFieldsConstants.slugFromHref(url.toString())?.let { Target.Video(it) }

            SiteType.COSER -> when {
                segs.size == 1 && segs[0] == "search" -> url.keyword("q")?.let { Target.Search(it) }
                else -> CoserConstants.slugFromPath(path)?.let { Target.Video(it) }
            }

            SiteType.FULLVIDEOS -> when {
                segs.size >= 2 && segs[0] == "videos" ->
                    FullVideosConstants.codeFromUrl(path)?.let { Target.Video(it) }

                segs.size == 2 && segs[0] == "search" -> Target.Search(segs[1].trim())
                else -> null
            }

            SiteType.FUCKINGSESSION -> when {
                segs.isEmpty() -> url.keyword("s")?.let { Target.Search(it) }
                else -> FuckingSessionConstants.codeFromUrl(url.toString())?.let { Target.Video(it) }
            }

            SiteType.HORNYSIMP -> when {
                segs.isEmpty() -> url.keyword("s")?.let { Target.Search(it) }
                else -> HornySimpConstants.codeFromUrl(url.toString())?.let { Target.Video(it) }
            }

            SiteType.REDGIFS -> {
                if (segs.size == 2 && segs[0] == "watch" && segs[1].isNotBlank()) {
                    Target.Video(segs[1])
                } else null
            }

            SiteType.XXXTUBE ->
                XXXTubeConstants.codeFromPath(path)?.let { Target.Video(it) }

            SiteType.THOTVID -> when {
                segs.isEmpty() -> url.keyword("s")?.let { Target.Search(it) }
                else -> ThotvidConstants.codeFromPath(path)?.let { Target.Video(it) }
            }

            SiteType.JAVMOST -> when {
                segs.size == 2 && segs[0] == "search" -> Target.Search(segs[1].trim())
                segs.size == 1 ->
                    JavMostConstants.parseVideoReference(url.rehost(JavMostConstants.HOSTNAME))
                        ?.let { Target.Video(it) }

                else -> null
            }

            SiteType.PERVERZIJA -> when {
                segs.isEmpty() -> url.keyword("s")?.let { Target.Search(it) }
                segs.size == 1 ->
                    PerverZijaConstants.parseVideoReference(url.rehost(PerverZijaConstants.HOSTNAME))
                        ?.let { Target.Video(it) }

                else -> null
            }

            SiteType.JAVDOCK -> {
                val real = if (segs.size > 1 && JAVDOCK_VERSION.matches(segs[0])) segs.drop(1) else segs
                when {
                    real.size == 2 && real[0] == "video" ->
                        JavDockConstants.codeFromPath(path)?.let { Target.Video(it) }

                    real.size == 2 && real[0] == "search" ->
                        real[1].trim().takeIf { it.isNotEmpty() }?.let { Target.Search(it) }

                    else -> null
                }
            }

            SiteType.JAVGURU -> when {
                segs.isEmpty() -> url.keyword("s")?.let { Target.Search(it) }
                segs[0].all(Char::isDigit) ->
                    JavGuruConstants.parseVideoReference(url.rehost(JavGuruConstants.HOSTNAME))
                        ?.let { Target.Video(it) }

                else -> null
            }

            SiteType.COOMER -> when {
                segs.isEmpty() || (segs.size == 1 && segs[0] == "post-search") ->
                    url.keyword("q")?.let { Target.Search(it) }

                else -> CoomerConstants.slugFromPath(path)?.let { Target.Video(it) }
            }

            SiteType.LEAKGALLERY -> {
                if (segs.size == 2) {
                    LeakGalleryConstants.parsePostReference(
                        url.rehost(LeakGalleryConstants.HOSTNAME)
                    )?.let { Target.Video(it) }
                } else null
            }

            SiteType.WUMAOBI -> when {
                segs.size >= 2 && segs[0] == "search" -> Target.Search(segs[1].trim())
                else -> WumaobiConstants.codeFromUrl(path)?.let { Target.Video(it) }
            }

            else -> com.yenaly.han1meviewer.sites.SiteRegistry.parseDeepLink(
                site,
                com.yenaly.han1meviewer.sites.SiteDeepLinkRequest(url, segs, path),
            )?.let {
                when (it) {
                    is com.yenaly.han1meviewer.sites.SiteDeepLinkTarget.Video -> Target.Video(it.code, it.path)
                    is com.yenaly.han1meviewer.sites.SiteDeepLinkTarget.Search -> Target.Search(it.query)
                }
            }
        }?.takeIf { it !is Target.Search || it.query.isNotBlank() }
            ?.takeIf { it !is Target.Video || it.code.isNotBlank() }
    }

    private fun parseHanime(url: HttpUrl, segs: List<String>): Target? {
        if (segs.lastOrNull() == "watch") {
            val v = url.queryParameter("v")?.trim().orEmpty()
            return if (v.isNotEmpty() && v.isDigits()) Target.Video(v) else null
        }
        if (segs.size == 1 && segs[0] == "search") {
            return url.keyword("query")?.let { Target.Search(it) }
        }
        return null
    }

    private fun parseMissAv(allSegs: List<String>): Target? {
        val segs = if (allSegs.firstOrNull()?.let { MISSAV_DM.matches(it) } == true) {
            allSegs.drop(1)
        } else allSegs

        if (segs.size == 3 && segs[0].isLangLike() && segs[1] == "search") {
            return Target.Search(segs[2].trim())
        }
        val code = when {
            segs.size == 2 && segs[0].isLangLike() -> segs[1]
            segs.size == 1 -> segs[0]
            else -> return null
        }
        if (!MISSAV_CODE.matches(code)) return null
        val lang = if (segs.size == 2) segs[0] else "en"
        return Target.Video(code = code, path = "/$lang/$code")
    }

    private fun parseHentaiMama(url: HttpUrl, segs: List<String>): Target? {
        if (segs.isEmpty()) return url.keyword("s")?.let { Target.Search(it) }
        val slug = when {
            segs.size == 2 && segs[0] == "episodes" -> segs[1]
            segs.size == 1 && HENTAIMAMA_EPISODE.matches(segs[0]) -> segs[0]
            else -> return null
        }
        return Target.Video(code = slug, path = "/episodes/$slug/")
    }

    private fun wpSearch(url: HttpUrl, segs: List<String>, allowLangPrefix: Boolean): Target? {
        val ok = segs.isEmpty() || (allowLangPrefix && segs.size == 1 && segs[0].isLangLike())
        return if (ok) url.keyword("s")?.let { Target.Search(it) } else null
    }

    private val STRAWBERRY_FILE = Regex("""^file(\d+)$""")
    private val SUPJAV_PAGE = Regex("""^(\d{3,})\.html$""")
    private val ROU_ID = Regex("""^[A-Za-z0-9]{10,40}$""")
    private val MISSAV_DM = Regex("""^dm\d+$""", RegexOption.IGNORE_CASE)
    private val JAVDOCK_VERSION = Regex("""^v\d+$""", RegexOption.IGNORE_CASE)
    private val MISSAV_CODE = Regex(
        """^[a-z0-9]+(?:-[a-z0-9]+)*-\d{2,}(?:-[a-z0-9]+)*$""",
        RegexOption.IGNORE_CASE,
    )
    private val HENTAIMAMA_EPISODE = Regex(""".+-episode-\d+(-[\w-]+)?""", RegexOption.IGNORE_CASE)

    private fun String.isDigits(): Boolean = isNotEmpty() && all(Char::isDigit)

    private fun String.isLangLike(): Boolean =
        length in 2..3 && all { it in 'a'..'z' || it in 'A'..'Z' }

    private fun HttpUrl.keyword(name: String): String? =
        queryParameter(name)?.trim()?.takeIf { it.isNotEmpty() }

    private fun HttpUrl.rehost(knownHosts: Array<String>): String {
        val known = knownHosts.firstOrNull() ?: return toString()
        return newBuilder().scheme("https").host(known).build().toString()
    }
}
