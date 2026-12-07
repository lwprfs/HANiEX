package com.yenaly.han1meviewer

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import com.yenaly.han1meviewer.util.logId

import android.content.Context
import android.os.Looper
import android.util.Log
import androidx.annotation.WorkerThread
import androidx.core.content.edit
import com.yenaly.han1meviewer.logic.DatabaseRepo
import com.yenaly.han1meviewer.SitesHub.Hanime1.logic.model.HanimeVideo
import com.yenaly.han1meviewer.ui.component.GlobalDialogs
import com.yenaly.han1meviewer.ui.navigation.settings.SettingsPreferenceKeys
import com.yenaly.han1meviewer.util.SafFileManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.decodeFromStream
import kotlinx.serialization.json.encodeToStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.OutputStream
import dagger.Lazy

@Singleton
class HCacheManager @Inject constructor(
    private val safFileManager: Lazy<SafFileManager>,
) {


    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun saveHanimeVideoInfoDetached(context: Context, videoCode: String, info: HanimeVideo) {
        val appContext = context.applicationContext
        appScope.launch {
            val startAt = System.currentTimeMillis()
            Log.d(TAG, "元数据落盘开始（后台）：videoCode=${videoCode.logId()}")
            runCatching { saveHanimeVideoInfo(appContext, videoCode, info) }
                .onFailure { Log.e(TAG, "❌ 后台保存视频信息失败: ${videoCode.logId()}", it) }
            Log.d(TAG, "元数据落盘结束：videoCode=${videoCode.logId()}, 耗时=${System.currentTimeMillis() - startAt}ms")
        }
    }

    @OptIn(ExperimentalSerializationApi::class)
    @WorkerThread
    fun saveHanimeVideoInfo(context: Context, videoCode: String, info: HanimeVideo) {
        val folder = HFileManager.getDownloadVideoFolder(context, videoCode)
        val cacheFile = File(folder, CACHE_INFO_FILE)
        val cacheUri = safFileManager.get().getDownloadVideoFileUri(context, videoCode, CACHE_INFO_FILE)

        try {
            if (cacheUri != null) {

                context.contentResolver.openOutputStream(cacheUri, "rwt")?.use { os ->
                    HJson.encodeToStream(info, os)
                    Log.d("FileSave", "✅ SAF write completed")
                } ?: throw IOException("无法打开 SAF Uri 输出流: $cacheUri")
            } else {
                Log.d("FileSave", "📝 Using regular file write method")

                cacheFile.atomicWrite { outputStream ->
                    HJson.encodeToStream(info, outputStream)
                    Log.d("FileSave", "✅ Regular write completed")
                }
            }

            Log.i("FileSave", "✅ Save video info OK: ${cacheFile.name.logId()}")

        } catch (e: IOException) {
            val errorMsg = e.message.orEmpty()
            val isPathRelatedError = (errorMsg.contains("ENOENT") ||
                    errorMsg.contains("EEXIST") ||
                    errorMsg.contains("Permission denied") ||
                    errorMsg.contains("failed"))
            val shouldSwitch = isPathRelatedError && !Preferences.isUsePrivateStorage

            if (shouldSwitch) {
                notify(context)
                Log.w("FileSave", "⛔ 写入失败 (${e.message})，切换为私有路径")
                Preferences.preferenceSp.edit {
                    putBoolean(SettingsPreferenceKeys.USE_PRIVATE_STORAGE, true)
                }
                return saveHanimeVideoInfo(context, videoCode, info)
            }

            Log.e("FileSave", "❌ Save video info failed: ${cacheFile.name.logId()}", e)
            throw e
        } catch (e: Exception) {
            Log.e("FileSave", "❌ Unexpected error: ${cacheFile.name.logId()}", e)
            throw e
        }
    }
    fun notify(context: Context) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            showSwitchDialog(context)
        } else {
            MainScope().launch {
                showSwitchDialog(context)
            }
        }
    }
    private fun showSwitchDialog(context: Context) {
        GlobalDialogs.show(
            GlobalDialogs.ConfirmRequest(
                title = context.getString(R.string.save_failed_title),
                message = context.getString(R.string.save_failed_message),
                confirmText = context.getString(R.string.understood),
                onConfirm = {},
            )
        )
    }

    private fun File.atomicWrite(block: (OutputStream) -> Unit) {
        parentFile?.mkdirs()
        val tempFile = File("$absolutePath.tmp")
        if (tempFile.exists()) tempFile.delete()
        if (this.exists()) this.delete()
        try {
            FileOutputStream(tempFile,false).use { fos ->
                block(fos)
                fos.fd.sync()
            }
            if (!tempFile.renameTo(this)) {
                tempFile.copyTo(this, overwrite = true)
                tempFile.delete()
            }
        } catch (e: Exception) {
            tempFile.delete()
            throw e
        }
    }

    @OptIn(ExperimentalSerializationApi::class)
    fun loadHanimeVideoInfo(context: Context, videoCode: String): Flow<HanimeVideo?> {
        return flow {
            val entity = DatabaseRepo.HanimeDownload.find(videoCode)
            if (entity != null) {
                val folder = HFileManager.getDownloadVideoFolder(context, videoCode)
                val cacheFile = File(folder, CACHE_INFO_FILE)
                val cacheUri = safFileManager.get().getDownloadVideoFileUri(context, videoCode, CACHE_INFO_FILE)
                val info = kotlin.runCatching {
                    when {
                        cacheUri != null -> context.contentResolver.openInputStream(cacheUri)?.use {
                            HJson.decodeFromStream<HanimeVideo?>(it)
                        }
                        cacheFile.exists() -> cacheFile.inputStream().use {
                            HJson.decodeFromStream<HanimeVideo?>(it)
                        }
                        else -> null
                    }
                }.getOrNull()

                val base = info ?: HanimeVideo(
                    title = entity.title,
                    coverUrl = entity.coverUri.orEmpty(),
                    chineseTitle = null,
                    introduction = null,
                    uploadTime = null,
                    videoUrls = linkedMapOf(),
                    tags = emptyList(),
                )
                emit(
                    base.copy(
                        videoUrls = linkedMapOf(
                            entity.quality to HanimeLink(
                                entity.videoUri, HFileManager.DEF_VIDEO_TYPE
                            )
                        ),
                        coverUrl = entity.coverUri.orEmpty()
                    )
                )
            } else {
                emit(null)
            }
        }.flowOn(Dispatchers.IO)
    }

    companion object {
        private const val CACHE_INFO_FILE = "info.json"
        private const val TAG = "HanimeDownload"

        /** Legacy static access for callers that cannot be injected yet. */
        fun instance(): HCacheManager = SiteObjectsEntryPoint.get(applicationContext).hCacheManager()
    }
}
