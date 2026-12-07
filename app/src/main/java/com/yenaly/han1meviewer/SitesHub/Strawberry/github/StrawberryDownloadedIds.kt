package com.yenaly.han1meviewer.SitesHub.Strawberry.github


import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import android.content.Context
import com.yenaly.han1meviewer.logic.state.DownloadState
import com.yenaly.han1meviewer.util.DownloadLayout
import com.yenaly.han1meviewer.util.DownloadTreeNode
import com.yenaly.han1meviewer.util.offline.OfflineFs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import com.yenaly.han1meviewer.logic.dao.download.HanimeDownloadDao
import dagger.Lazy

@Singleton
class StrawberryDownloadedIds @Inject constructor(
    private val hanimeDownloadDao: Lazy<HanimeDownloadDao>,
) {


    private fun idOf(code: String): String? =
        if (code.startsWith("strawberry:", ignoreCase = true)) code.substringAfter(':').takeIf { it.isNotBlank() } else null

    suspend fun collect(context: Context): Set<String> = withContext(Dispatchers.IO) {
        val all = runCatching { hanimeDownloadDao.get().getAll() }.getOrDefault(emptyList())
        val finished = all.filter { it.state == DownloadState.Finished }.mapNotNull { idOf(it.videoCode) }.toSet()
        val inProgress = all.filter { it.state != DownloadState.Finished }.mapNotNull { idOf(it.videoCode) }.toSet()
        (finished + scanFolder(context)) - (inProgress - finished)
    }

    private fun scanFolder(context: Context): Set<String> {
        val root = runCatching { OfflineFs.instance().root(context) }.getOrNull() ?: return emptySet()
        val out = HashSet<String>()
        val queue = ArrayDeque<Pair<DownloadTreeNode, List<String>>>()
        queue.add(root to emptyList())
        var visited = 0
        while (queue.isNotEmpty() && visited < MAX_NODES) {
            val (node, segments) = queue.removeFirst()
            visited++
            val children = runCatching { node.children() }.getOrDefault(emptyList())
            val hasVideo = segments.isNotEmpty() && children.any {
                !it.isDirectory && DownloadLayout.isVideoFileName(it.name) && it.length >= MIN_VIDEO_BYTES
            }
            if (hasVideo) {
                val fromInfo = children.firstOrNull { !it.isDirectory && it.name.equals("info.json", true) }
                    ?.let { OfflineFs.instance().readText(it) }
                    ?.let { runCatching { JSONObject(it).optString("videoCode") }.getOrNull() }
                    ?.let(::idOf)
                val legacy = if (segments.first().equals("Strawberry", true))
                    segments.last().takeIf { it.matches(Regex("\\d{1,12}")) } else null
                (fromInfo ?: legacy)?.let(out::add)
                continue
            }
            if (segments.size >= MAX_DEPTH) continue
            children.filter { it.isDirectory && !it.name.startsWith(".") && it.name.isNotBlank() }
                .filterNot {
                    segments.isEmpty() && (it.name.equals(DownloadLayout.PHOTOS_FOLDER, true) ||
                            it.name.equals(DownloadLayout.SHORTS_FOLDER, true))
                }
                .forEach { queue.add(it to segments + it.name) }
        }
        return out
    }

    companion object {
    private const val MIN_VIDEO_BYTES = 1024L
    private const val MAX_DEPTH = 6
    private const val MAX_NODES = 20_000
        /** Legacy static access for callers that cannot be injected yet. */
        fun instance(): StrawberryDownloadedIds = SiteObjectsEntryPoint.get(applicationContext).strawberryDownloadedIds()
    }
}
