package com.yenaly.han1meviewer.SitesHub.Strawberry.github

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import dagger.hilt.android.qualifiers.ApplicationContext
import android.content.Context
import com.yenaly.han1meviewer.util.applicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Singleton
class GithubDownloaderRepo @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    private fun target(): Triple<String, String, String> {
        val (owner, repo) = GithubDownloaderStore.instance().parseRepo(GithubDownloaderStore.instance().repoUrl)
            ?: throw GithubApi.GithubException("Invalid repo link")
        val branch = GithubDownloaderStore.instance().branch.ifBlank { "main" }
        return Triple(owner, repo, branch)
    }

    suspend fun setUp(): Int {
        val (owner, repo) = GithubDownloaderStore.instance().parseRepo(GithubDownloaderStore.instance().repoUrl)
            ?: throw GithubApi.GithubException("Invalid repo link")
        val token = GithubDownloaderStore.instance().token
        val branch = GithubDownloaderStore.instance().branch.ifBlank {
            GithubApi.instance().defaultBranch(owner, repo, token).also { GithubDownloaderStore.instance().branch = it }
        }
        val count = GithubApi.instance().downloadRepo(owner, repo, branch, token, GithubDownloaderStore.instance().repoDir())
        GithubDownloaderStore.instance().repoReady = true
        GithubDownloaderStore.instance().lastSync = System.currentTimeMillis()
        GithubDownloaderStore.instance().reload()
        return count
    }

    suspend fun refresh(): Int = setUp()

    data class PushResult(val commitUrl: String, val links: Int, val cookies: Int, val newDoneIds: Int)

    suspend fun push(note: String): PushResult {
        val (owner, repo, branch) = target()
        val token = GithubDownloaderStore.instance().token
        if (token.isBlank()) throw GithubApi.GithubException("A GitHub token is required to push")

        val cookies = GithubDownloaderStore.instance().cookiesAsJson()
            ?: throw GithubApi.GithubException("No Strawberry cookies in the Cookies section - sign in first")
        val cookieCount = runCatching { org.json.JSONArray(cookies).length() }.getOrDefault(0)

        val remoteLinks = GithubApi.instance().fetchText(owner, repo, branch, token, GithubDownloaderStore.LINKS_FILE)
            .orEmpty().lines().map { it.trim() }.filter { it.isNotEmpty() }
        val remoteDoneLines = GithubApi.instance().fetchText(owner, repo, branch, token, GithubDownloaderStore.DOWNLOADED_IDS_FILE)
            .orEmpty().lines().map { it.trim() }.filter { it.isNotEmpty() }
        val remoteDone = remoteDoneLines.toSet()

        val appDone = StrawberryDownloadedIds.instance().collect(context)
        val newDone = appDone.filter { it !in remoteDone }.sortedBy { it.toLongOrNull() ?: Long.MAX_VALUE }
        val allDone = remoteDone + newDone

        val merged = LinkedHashMap<String, String>()
        (remoteLinks + GithubDownloaderStore.instance().readLinks()).forEach { line ->
            val id = GithubDownloaderStore.instance().extractId(line) ?: return@forEach
            if (id !in allDone) merged.putIfAbsent(id, line)
        }
        if (merged.isEmpty()) {
            throw GithubApi.GithubException("Nothing to download - every queued video is already downloaded")
        }

        val files = LinkedHashMap<String, String>()
        if (newDone.isNotEmpty()) {
            files[GithubDownloaderStore.DOWNLOADED_IDS_FILE] =
                (remoteDoneLines + newDone).joinToString("\n") + "\n"
        }
        files[GithubDownloaderStore.LINKS_FILE] = merged.values.joinToString("\n") + "\n"
        files[GithubDownloaderStore.COOKIES_FILE] = cookies + "\n"

        val message = buildString {
            append(GithubDownloaderStore.COMMIT_TAG).append(' ')
            append(note.trim().ifBlank { "download ${merged.size} video(s)" })
        }
        val url = GithubApi.instance().push(
            owner, repo, branch, token, files, message,
            GithubDownloaderStore.instance().authorName, GithubDownloaderStore.instance().authorEmail,
        )

        withContext(Dispatchers.IO) {
            files.forEach { (path, text) ->
                val f = File(GithubDownloaderStore.instance().repoDir(), path)
                f.parentFile?.mkdirs()
                f.writeText(text)
            }
        }
        GithubDownloaderStore.instance().writeLinks(emptyList())
        return PushResult(url, merged.size, cookieCount, newDone.size)
    }

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun instance(): GithubDownloaderRepo = SiteObjectsEntryPoint.get(applicationContext).strawberryGithubDownloaderRepo()
    }
}
