package com.yenaly.han1meviewer.logic.network

import com.yenaly.han1meviewer.util.logHost

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.remoteconfig.remoteConfig
import com.yenaly.han1meviewer.BuildConfig
import com.yenaly.han1meviewer.FirebaseConstants
import com.yenaly.han1meviewer.Preferences
import com.yenaly.han1meviewer.logic.exception.HUpdaterException
import com.yenaly.han1meviewer.logic.model.github.CommitComparison
import com.yenaly.han1meviewer.logic.model.github.Latest
import com.yenaly.han1meviewer.logic.update.DeltaUnavailableReason
import com.yenaly.han1meviewer.logic.update.UpdateManager
import com.yenaly.han1meviewer.util.applicationContext
import com.yenaly.han1meviewer.util.checkNeedUpdate
import com.yenaly.han1meviewer.util.runSuspendCatching
import javax.inject.Inject
import javax.inject.Singleton
import java.io.File
import java.util.zip.ZipFile
import com.yenaly.han1meviewer.SitesHub.Hanime1.logic.network.HanimeNetwork
import dagger.Lazy

@Singleton
class HUpdater @Inject constructor(
    private val hDeltaUpdater: Lazy<HDeltaUpdater>,
    private val updateManager: Lazy<UpdateManager>,
) {

    private val linefeedRegex = Regex("\\n{2,}")

    private val baseHashRegex = Regex("base-([0-9a-f]{16})", RegexOption.IGNORE_CASE)

    private fun deltaOf(name: String, link: String, size: Long = 0L) = Latest.Delta(
        downloadLink = link,
        baseSha256Prefix = baseHashRegex.find(name)?.groupValues?.get(1),
        name = name,
        sizeBytes = size,
    )

    enum class Channel(val logName: String) {

        CI("CI Artifact"),

        RELEASE("Release"),
    }

    suspend fun checkForUpdate(forceCheck: Boolean = false): Latest? {
        if (!forceCheck && !Preferences.isUpdateDialogVisible) return null
        val channel = currentChannel()
        Log.d(TAG, "开始检查更新，渠道：${channel.logName}")
        return when (channel) {
            Channel.CI -> checkCiChannel()
            Channel.RELEASE -> checkReleaseChannel()
        }
    }

    private fun currentChannel(): Channel {
        if (!Preferences.useCIUpdateChannel) return Channel.RELEASE

        val ciEnabled = try {
            Firebase.remoteConfig.getBoolean(FirebaseConstants.ENABLE_CI_UPDATE)
        } catch (e: Exception) {
            Log.w(TAG, "读取 Remote Config 的 ${FirebaseConstants.ENABLE_CI_UPDATE} 失败：${e.message}")
            throw HUpdaterException.VersionCheck(
                message = "无法读取远端配置（${FirebaseConstants.ENABLE_CI_UPDATE}）：${e.message}",
                cause = e,
                reason = HUpdaterException.VersionCheck.Reason.NETWORK,
            )
        }
        if (!ciEnabled) {
            Log.w(TAG, "CI 频道已被 Remote Config（${FirebaseConstants.ENABLE_CI_UPDATE}）下线")
            throw HUpdaterException.VersionCheck(
                message = "CI 更新频道已被远端开关（${FirebaseConstants.ENABLE_CI_UPDATE}）下线",
                reason = HUpdaterException.VersionCheck.Reason.NO_RELEASE,
            )
        }
        return Channel.CI
    }

    private suspend fun checkCiChannel(): Latest? {
        val curSha = BuildConfig.COMMIT_SHA

        val runs = requestWorkflowRuns()
        val workflowRun = runs.workflowRuns.firstOrNull()
        if (workflowRun == null) {

            Log.w(TAG, "CI 频道没有可用的工作流运行记录")
            return null
        }

        val shortSha = workflowRun.headSha.take(7)

        if (curSha.isNotBlank() && workflowRun.headSha.startsWith(curSha, ignoreCase = true)) {
            Log.d(TAG, "已是最新的 CI 构建：$shortSha")
            return null
        }

        val artifacts = requestArtifacts(workflowRun.artifactsUrl)

        // Only the real APK artifact may be offered as the full package: falling back to "any other
        // artifact" used to be able to pick the R8 mapping upload and try to install it.
        val artifact = artifacts.artifacts.firstOrNull {
            it.name.startsWith(APK_ARTIFACT_PREFIX) && !it.expired
        }
        val deltaArtifacts = artifacts.artifacts.filter {
            it.name.startsWith(DELTA_ARTIFACT_PREFIX) && !it.expired
        }
        val archiveUrl = artifact?.downloadLink
        val nodeId = artifact?.nodeId.orEmpty()
        if (archiveUrl.isNullOrBlank()) {

            Log.w(TAG, "工作流运行 ${workflowRun.headSha} 没有可下载的构建产物")
            throw HUpdaterException.VersionCheck(
                message = "CI 工作流（$shortSha）没有可下载的构建产物",
                cause = null,
                reason = HUpdaterException.VersionCheck.Reason.NO_RELEASE,
            )
        }

        val changelog = runSuspendCatching {
            requestCommitComparison(curSha, shortSha).commits.toChangelogPrettyString()
        }.getOrNull() ?: workflowRun.title
        val deltas = deltaArtifacts.map { deltaOf(it.name, it.downloadLink, it.sizeInBytes) }
        return Latest(
            version = "$shortSha (CI)",
            changelog = changelog,
            downloadLink = archiveUrl,
            nodeId = nodeId,
            deltas = deltas,
            apkName = artifact.name,
            apkSize = artifact.sizeInBytes,
            isCi = true,
        )
    }

    private suspend fun checkReleaseChannel(): Latest? {
        val ver = requestLatestRelease()
        if (!checkNeedUpdate(ver.tagName)) return null

        // The full package must be an APK; the old fallback to "any non-delta asset" could select a
        // checksum / source archive and hand it to the installer.
        val asset = ver.assets.firstOrNull {
            it.state == "uploaded" && it.name.endsWith(".apk", ignoreCase = true)
        }
        val deltaAssets = ver.assets.filter {
            it.name.contains(DELTA_ASSET_MARKER) && it.name.endsWith(".zip", ignoreCase = true)
        }
        if (asset == null) {

            Log.w(TAG, "Release ${ver.tagName} 没有任何可下载的 asset")
            throw HUpdaterException.VersionCheck(
                message = "Release ${ver.tagName} 没有任何可下载的 asset",
                cause = null,
                reason = HUpdaterException.VersionCheck.Reason.NO_RELEASE,
            )
        }
        val deltas = deltaAssets.map { deltaOf(it.name, it.browserDownloadURL, it.size) }
        return Latest(
            version = ver.tagName,
            changelog = ver.body,
            downloadLink = asset.browserDownloadURL,
            nodeId = asset.nodeID,
            deltas = deltas,
            apkName = asset.name,
            apkSize = asset.size,
            isCi = false,
        )
    }

    private suspend fun requestLatestRelease() = try {
        HanimeNetwork.githubService.getLatestVersion()
            .orThrowVersionCheck("GET releases/latest")
    } catch (e: HUpdaterException) {
        throw e
    } catch (e: Exception) {

        throw e.toVersionCheckException("GET releases/latest")
    }

    private suspend fun requestWorkflowRuns() = try {
        HanimeNetwork.githubService.getWorkflowRuns()
            .orThrowVersionCheck("GET actions/workflows/ci.yml/runs")
    } catch (e: HUpdaterException) {
        throw e
    } catch (e: Exception) {
        throw e.toVersionCheckException("GET actions/workflows/ci.yml/runs")
    }

    private suspend fun requestArtifacts(url: String) = try {
        HanimeNetwork.githubService.getArtifacts(url)
            .orThrowVersionCheck("GET workflow run artifacts")
    } catch (e: HUpdaterException) {
        throw e
    } catch (e: Exception) {
        throw e.toVersionCheckException("GET workflow run artifacts")
    }

    private suspend fun requestCommitComparison(curSha: String, latestSha: String) =
        HanimeNetwork.githubService.getCommitComparison(curSha, latestSha)
            .orThrowVersionCheck("GET compare/$curSha...$latestSha")

    private fun Exception.toVersionCheckException(api: String): HUpdaterException.VersionCheck {
        return HUpdaterException.VersionCheck(
            message = "请求 $api 失败：${message ?: this::class.java.simpleName}",
            cause = this,
            reason = HUpdaterException.VersionCheck.Reason.NETWORK,
        )
    }

    suspend fun File.injectUpdate(
        url: String,
        deltas: List<Latest.Delta> = emptyList(),
        fullName: String = "",
        fullSize: Long = 0L,
        progress: (suspend (Int, Long, Long) -> Unit)? = null,
    ) {
        updateManager.get().onFullApkInfo(fullName, fullSize)
        if (deltas.isNotEmpty()) {
            Log.d(TAG, "尝试增量更新，候选 ${deltas.size} 个")
            if (hDeltaUpdater.get().tryApply(this, deltas, progress)) return
            Log.d(TAG, "增量更新不可用，回退到完整 APK")
            delete()
        } else {
            updateManager.get().onDeltaUnavailable(DeltaUnavailableReason.NO_DELTA_PUBLISHED)
        }
        val isZip = url.endsWith("zip")
        Log.d(TAG, "开始下载更新包（${if (isZip) "CI zip" else "release"}）：${url.logHost()}")
        updateManager.get().onFullDownloadStarted()
        downloadTo(url, isZip, progress)
    }

    private suspend fun File.downloadTo(
        url: String,
        isZip: Boolean,
        progress: (suspend (Int, Long, Long) -> Unit)?,
    ) {
        if (!isZip) {
            Log.d(TAG, "Injecting update from release (${url.logHost()})")
            UpdateDownloader.download(url, this, progress)
            return
        }
        // CI artifacts arrive as a zip that wraps the APK. Fetch the zip (in parallel, with an exact
        // byte count for progress) and unpack it afterwards, instead of guessing the unpacked size.
        Log.d(TAG, "Injecting update from zip (${url.logHost()})")
        val zipFile = File(parentFile, "update.full.zip")
        try {
            UpdateDownloader.download(url, zipFile, progress)
            extractApkFrom(zipFile, url)
        } finally {
            zipFile.delete()
        }
    }

    private fun File.extractApkFrom(zipFile: File, url: String) {
        ZipFile(zipFile).use { zip ->
            val entries = zip.entries().asSequence().filterNot { it.isDirectory }.toList()
            val entry = entries.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }
                ?: entries.firstOrNull()
                ?: throw HUpdaterException.Download(
                    message = "下载到的 CI 压缩包内容为空（$url）",
                    cause = null,
                    reason = HUpdaterException.Download.Reason.INVALID_PAYLOAD,
                )
            zip.getInputStream(entry).use { input ->
                outputStream().use { out ->
                    val buffer = ByteArray(256 * 1024)
                    while (true) {
                        val n = input.read(buffer)
                        if (n < 0) break
                        out.write(buffer, 0, n)
                    }
                }
            }
        }
    }

    fun errorMessage(e: Throwable?): CharSequence? {
        val reason = e as? HUpdaterException ?: return null
        val template = applicationContext.getString(reason.errorMessageRes)
        if (!template.contains("%s")) return template

        val detail = reason.statusCode?.let { "HTTP $it" }
            ?: e.cause?.message?.takeIf { it.isNotBlank() }
            ?: e.message?.takeIf { it.isNotBlank() }
            ?: return template

        return runCatching {
            applicationContext.getString(reason.errorMessageRes, detail.take(MESSAGE_DETAIL_LIMIT))
        }.getOrDefault(template)
    }

    fun errorDetail(e: Throwable?): String? {
        return e?.message?.takeIf { it.isNotBlank() }
    }

    private val CommitComparison.Commit.CommitDetail.CommitAuthor.isAuthorShouldIgnore: Boolean
        get() = name.contains("dependabot")

    private fun List<CommitComparison.Commit>.toChangelogPrettyString(): String {
        return filterNot { commit ->
            commit.commit.author.isAuthorShouldIgnore
        }.distinct().reversed().joinToString("\n\n") { commit ->
            val message = commit.commit.message.replace(linefeedRegex, "\n")
            "↓ (@${commit.commit.author.name})\n$message"
        }
    }

    companion object {
        const val TAG = "HUpdater"

        const val DEFAULT_BRANCH = "main"

        private const val MESSAGE_DETAIL_LIMIT = 120

        private const val APK_ARTIFACT_PREFIX = "app-release-"

        private const val DELTA_ARTIFACT_PREFIX = "delta-"

        private const val DELTA_ASSET_MARKER = "-delta-"

    }
}
