package com.yenaly.han1meviewer.SitesHub.Balbums.common

import android.content.Context
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.SitesHub.Balbums.data.model.BalbumsFile
import com.yenaly.han1meviewer.SitesHub.Balbums.data.model.BalbumsFileKind
import com.yenaly.han1meviewer.SitesHub.Balbums.data.model.BalbumsMedia
import com.yenaly.han1meviewer.SitesHub.Balbums.data.remote.BalbumsNetwork
import com.yenaly.han1meviewer.SitesHub.Balbums.data.remote.BalbumsRepo
import com.yenaly.han1meviewer.logic.SiteCheckIn
import com.yenaly.han1meviewer.ui.component.GlobalToasts
import com.yenaly.han1meviewer.util.DownloadLayout
import com.yenaly.han1meviewer.util.SiteImageSaver
import com.yenaly.han1meviewer.worker.HanimeDownloadManagerV2
import com.yenaly.han1meviewer.worker.HanimeDownloadWorker
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

object BalbumsDownloads {

    private const val RESOLVE_PARALLELISM = 4

    private fun albumFolder(albumTitle: String?): String = DownloadLayout.sanitize(albumTitle, "Files")

    fun videoCodeFor(albumTitle: String?, media: BalbumsMedia): String =
        "${albumFolder(albumTitle)}/Videos/" +
            DownloadLayout.sanitize(media.name.substringBeforeLast('.'), "video")

    private fun suffixOf(media: BalbumsMedia): String =
        media.name.substringAfterLast('.', "").lowercase()
            .takeIf { it.length in 2..4 } ?: "mp4"

    fun enqueueVideo(context: Context, albumTitle: String?, media: BalbumsMedia, coverUrl: String?) {
        HanimeDownloadManagerV2.addTask(
            HanimeDownloadWorker.Args(
                quality = "default",
                downloadUrl = media.url,
                videoType = suffixOf(media),
                hanimeName = media.name,
                videoCode = SiteCheckIn.dishCode(SiteType.BALBUMS, videoCodeFor(albumTitle, media)),
                coverUrl = coverUrl.orEmpty(),
            )
        )
        GlobalToasts.show(
            context.getString(R.string.added_to_download_queue),
            level = GlobalToasts.ToastLevel.SUCCESS,
        )
    }

    private fun photoSegments(title: String) = listOf("Balbums", "Photos", DownloadLayout.sanitize(title))

    /** Saves every image of the album (all pages). Each image link is signed first. */
    suspend fun downloadAllImages(
        context: Context,
        albumCode: String,
        title: String,
        loadedFiles: List<BalbumsFile>,
        totalPages: Int,
    ) {
        GlobalToasts.show(
            context.getString(R.string.balbums_photos_download_started),
            level = GlobalToasts.ToastLevel.INFO,
        )
        val repo = BalbumsRepo.instance()
        val files = if (totalPages > 1) {
            val first = repo.album(albumCode, 1).getOrNull()
            if (first != null) repo.allFiles(albumCode, first) else loadedFiles
        } else loadedFiles
        val images = files.filter { it.kind == BalbumsFileKind.IMAGE }
        if (images.isEmpty()) {
            GlobalToasts.show(
                context.getString(R.string.balbums_no_images),
                level = GlobalToasts.ToastLevel.ERROR,
            )
            return
        }
        val gate = Semaphore(RESOLVE_PARALLELISM)
        val urls = coroutineScope {
            images.map { file ->
                async {
                    gate.withPermit {
                        repo.media(BalbumsConstants.fileCode(file.slug)).getOrNull()?.url
                    }
                }
            }.awaitAll()
        }.filterNotNull()
        SiteImageSaver.instance().saveBatchInBackground(
            context = context,
            urls = urls,
            segments = photoSegments(title),
            baseName = DownloadLayout.sanitize(title, "photo"),
            client = BalbumsNetwork.get().streamClient,
            headers = BalbumsNetwork.get().mediaHeaders(),
        ) { result ->
            val msg = when (result) {
                is SiteImageSaver.SaveResult.Saved ->
                    "${result.count} saved, ${result.skipped} skipped, ${result.failed} failed"
                is SiteImageSaver.SaveResult.Error -> result.message
            }
            GlobalToasts.show(
                msg,
                level = if (result is SiteImageSaver.SaveResult.Error)
                    GlobalToasts.ToastLevel.ERROR else GlobalToasts.ToastLevel.SUCCESS,
            )
        }
    }

    suspend fun saveImage(context: Context, title: String, media: BalbumsMedia): SiteImageSaver.SaveResult =
        SiteImageSaver.instance().saveOne(
            context = context,
            url = media.url,
            segments = photoSegments(title),
            baseName = DownloadLayout.sanitize(media.name.substringBeforeLast('.'), "photo"),
            client = BalbumsNetwork.get().streamClient,
            headers = BalbumsNetwork.get().mediaHeaders(),
        )
}
