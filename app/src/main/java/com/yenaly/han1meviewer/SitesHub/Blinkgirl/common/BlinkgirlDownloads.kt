package com.yenaly.han1meviewer.SitesHub.Blinkgirl.common

import android.content.Context
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.data.remote.BlinkgirlNetwork
import com.yenaly.han1meviewer.ui.component.GlobalToasts
import com.yenaly.han1meviewer.util.DownloadLayout
import com.yenaly.han1meviewer.util.SiteImageSaver

object BlinkgirlDownloads {

    private fun photoSegments(title: String) = listOf("Blinkgirl", "Photos", DownloadLayout.sanitize(title))

    fun downloadAllPhotos(context: Context, title: String, urls: List<String>) {
        if (urls.isEmpty()) return
        GlobalToasts.show(
            context.getString(R.string.blinkgirl_photos_download_started),
            level = GlobalToasts.ToastLevel.INFO,
        )
        SiteImageSaver.instance().saveBatchInBackground(
            context = context,
            urls = urls,
            segments = photoSegments(title),
            baseName = DownloadLayout.sanitize(title, "photo"),
            client = BlinkgirlNetwork.get().streamClient,
            headers = BlinkgirlNetwork.get().mediaHeaders(),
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

    suspend fun savePhoto(context: Context, title: String, url: String, index: Int): SiteImageSaver.SaveResult =
        SiteImageSaver.instance().saveOne(
            context = context,
            url = url,
            segments = photoSegments(title),
            baseName = "photo_${index + 1}",
            client = BlinkgirlNetwork.get().streamClient,
            headers = BlinkgirlNetwork.get().mediaHeaders(),
        )
}
