package com.yenaly.han1meviewer.worker

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.Hanime1.logic.NetworkRepo
import com.yenaly.han1meviewer.SitesHub.HentaiMama.data.remote.HentaiMamaPlaylistRepo
import com.yenaly.han1meviewer.SitesHub.MissAV.data.remote.MissAvAccountRepo
import com.yenaly.han1meviewer.SitesHub.XHamster.data.model.XHamsterListKind
import com.yenaly.han1meviewer.SitesHub.XHamster.data.remote.XHamsterUserRepo
import com.yenaly.han1meviewer.logic.model.HanimeInfo
import com.yenaly.han1meviewer.logic.state.PageLoadingState
import com.yenaly.han1meviewer.logic.state.VideoLoadingState
import kotlinx.coroutines.flow.first
import dagger.Lazy

@Singleton
class PlaylistSources @Inject constructor(
    private val hentaiMamaPlaylistRepo: Lazy<HentaiMamaPlaylistRepo>,
    private val missAvAccountRepo: Lazy<MissAvAccountRepo>,
    private val xHamsterUserRepo: Lazy<XHamsterUserRepo>,
) {

    fun itemsOf(site: SiteType, videos: List<HanimeInfo>): List<PlaylistDownloader.Item> =
        videos.map { PlaylistDownloader.Item(site, it.videoCode, it.title, it.coverUrl) }

    suspend fun hanime(listCode: String): List<PlaylistDownloader.Item> {
        val all = LinkedHashMap<String, HanimeInfo>()
        for (page in 1..MAX_PAGES) {
            val state = NetworkRepo.getMyPlayListItems(page, listCode)
                .first { it !is PageLoadingState.Loading }
            if (state is PageLoadingState.Error) throw state.throwable
            val result = (state as? PageLoadingState.Success)?.info ?: break
            val before = all.size
            result.hanimeInfo.forEach { val _ = all.getOrPut(it.videoCode) { it } }
            if (all.size == before || page >= result.maxPage) break
        }
        return itemsOf(SiteType.HANIME, all.values.toList())
    }

    suspend fun hentaiMama(playlistId: String): List<PlaylistDownloader.Item> {
        val all = LinkedHashMap<String, PlaylistDownloader.Item>()
        for (page in 1..MAX_PAGES) {
            val state = hentaiMamaPlaylistRepo.get().getPlaylistDetail(playlistId, page)
                .first { it !is VideoLoadingState.Loading }
            if (state is VideoLoadingState.Error) throw state.throwable
            val data = (state as? VideoLoadingState.Success)?.info ?: break
            val before = all.size
            data.episodes.forEach { episode ->
                val slug = episode.url.trimEnd('/').substringAfterLast('/')
                val _ = all.getOrPut(slug) {
                    PlaylistDownloader.Item(
                        SiteType.HENTAIMAMA, slug, episode.title,
                        episode.thumbFull ?: episode.thumbSmall, episode.url,
                    )
                }
            }
            val paginator = data.paginator
            val hasNext = paginator?.nextUrl?.isNotBlank() == true ||
                    (paginator != null && paginator.current < paginator.total)
            if (all.size == before || !hasNext) break
        }
        return all.values.toList()
    }

    suspend fun missAv(key: String): List<PlaylistDownloader.Item> {
        val all = LinkedHashMap<String, HanimeInfo>()
        for (page in 1..MAX_PAGES) {
            val result = missAvAccountRepo.get().playlistVideos(key, page)
            val before = all.size
            result.items.forEach { val _ = all.getOrPut(it.videoCode) { it } }
            if (all.size == before || !result.hasNext) break
        }
        return itemsOf(SiteType.MISSAV, all.values.toList())
    }

    suspend fun xHamster(url: String, kind: XHamsterListKind): List<PlaylistDownloader.Item> {
        val all = LinkedHashMap<String, HanimeInfo>()
        var next: String? = url
        var pages = 0
        while (next != null && pages++ < MAX_PAGES) {
            val result = xHamsterUserRepo.get().myVideos(next, kind).getOrThrow()
            val before = all.size
            result.items.forEach { val _ = all.getOrPut(it.videoCode) { it } }
            next = result.nextUrl?.takeIf { all.size > before }
        }
        return itemsOf(SiteType.XHAMSTER, all.values.toList())
    }

    companion object {
        private const val MAX_PAGES = 200
        /** Legacy static access for callers that cannot be injected yet. */
        fun instance(): PlaylistSources = SiteObjectsEntryPoint.get(applicationContext).playlistSources()
    }
}
