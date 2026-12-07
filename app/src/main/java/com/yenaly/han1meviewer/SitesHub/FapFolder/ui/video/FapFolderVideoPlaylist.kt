package com.yenaly.han1meviewer.SitesHub.FapFolder.ui.video

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
@Singleton
class FapFolderVideoPlaylist @Inject constructor() {

    @Volatile
    private var ids: List<String> = emptyList()

    fun set(items: List<String>) {
        ids = items.distinct()
    }

    fun previous(current: String): String? = ids.indexOf(current).takeIf { it > 0 }?.let { ids[it - 1] }

    fun next(current: String): String? =
        ids.indexOf(current).takeIf { it >= 0 && it < ids.lastIndex }?.let { ids[it + 1] }

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun instance(): FapFolderVideoPlaylist = SiteObjectsEntryPoint.get(applicationContext).fapFolderVideoPlaylist()
    }
}
