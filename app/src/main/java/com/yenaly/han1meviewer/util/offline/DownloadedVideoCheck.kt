package com.yenaly.han1meviewer.util.offline


import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import android.content.ContentResolver
import android.content.Context
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Singleton
class DownloadedVideoCheck @Inject constructor() {

    suspend fun exists(context: Context, videoUri: String): Boolean = withContext(Dispatchers.IO) {
        if (videoUri.isBlank()) return@withContext false
        runCatching {
            val uri = videoUri.toUri()
            if (uri.scheme == ContentResolver.SCHEME_CONTENT) {
                context.contentResolver.openFileDescriptor(uri, "r")?.use { it.statSize > 0 } ?: false
            } else {
                File(uri.path ?: videoUri).let { it.exists() && it.length() > 0 }
            }
        }.getOrDefault(false)
    }

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun instance(): DownloadedVideoCheck = SiteObjectsEntryPoint.get(applicationContext).downloadedVideoCheck()
    }
}
