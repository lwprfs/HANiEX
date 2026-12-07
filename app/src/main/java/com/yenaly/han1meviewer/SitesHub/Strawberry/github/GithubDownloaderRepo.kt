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
import com.yenaly.han1meviewer.SitesHub.OnAir.github.GithubApi
import com.yenaly.han1meviewer.SitesHub.OnAir.github.GithubDownloaderStore
import dagger.Lazy

@Singleton
class GithubDownloaderRepo @Inject constructor(
    @ApplicationContext private val context: Context,
    private val githubApi: Lazy<GithubApi>,
    private val githubDownloaderStore: Lazy<GithubDownloaderStore>,
    private val strawberryDownloadedIds: Lazy<StrawberryDownloadedIds>,
) {

    private fun target(): Triple<String, String, String> {
        val (owner, repo) = githubDownloaderStore.get().parseRepo(githubDownloaderStore.get().repoUrl)
            ?: throw GithubApi.GithubException("Invalid repo link")
        val branch = githubDownloaderStore.get().branch.ifBlank { "main" }
        return Triple(owner, repo, branch)
    }

    suspend fun setUp(): Int {
        val (owner, repo) = githubDownloaderStore.get().parseRepo(githubDownloaderStore.get().repoUrl)
            ?: throw GithubApi.GithubException("Invalid repo link")
        val token = githubDownloaderStore.get().token
        val branch = githubDownloaderStore.get().branch.ifBlank {
            githubApi.get().defaultBranch(owner, repo, token).also { githubDownloaderStore.get().branch = it }
        }
        val count = githubApi.get().downloadRepo(owner, repo, branch, token, githubDownloaderStore.get().repoDir())
        githubDownloaderStore.get().repoReady = true
        githubDownloaderStore.get().lastSync = System.currentTimeMillis()
        githubDownloaderStore.get().reload()
        return count
    }

    suspend fun refresh(): Int = setUp()

    data class PushResult(val commitUrl: String, val links: Int, val cookies: Int, val newDoneIds: Int)

    suspend fun push(note: String): PushResult {
        val (owner, repo, branch) = target()
        val token = githubDownloaderStore.get().token
        if (token.isBlank()) throw GithubApi.GithubException("A GitHub token is required to push")

        val cookies = githubDownloaderStore.get().cookiesAsJson()
            ?: throw GithubApi.GithubException("No Strawberry cookies in the Cookies section - sign in first")
        val cookieCount = runCatching { org.json.JSONArray(cookies).length() }.getOrDefault(0)

        val remoteLinks = githubApi.get().fetchText(owner, repo, branch, token, GithubDownloaderStore.LINKS_FILE)
            .orEmpty().lines().map { it.trim() }.filter { it.isNotEmpty() }
        val remoteDoneLines = githubApi.get().fetchText(owner, repo, branch, token, GithubDownloaderStore.DOWNLOADED_IDS_FILE)
            .orEmpty().lines().map { it.trim() }.filter { it.isNotEmpty() }
        val remoteDone = remoteDoneLines.toSet()

        val appDone = strawberryDownloadedIds.get().collect(context)
        val newDone = appDone.filter { it !in remoteDone }.sortedBy { it.toLongOrNull() ?: Long.MAX_VALUE }
        val allDone = remoteDone + newDone

        val merged = LinkedHashMap<String, String>()
        (remoteLinks + githubDownloaderStore.get().readLinks()).forEach { line ->
            val id = githubDownloaderStore.get().extractId(line) ?: return@forEach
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
        val url = githubApi.get().push(
            owner, repo, branch, token, files, message,
            githubDownloaderStore.get().authorName, githubDownloaderStore.get().authorEmail,
        )

        withContext(Dispatchers.IO) {
            files.forEach { (path, text) ->
                val f = File(githubDownloaderStore.get().repoDir(), path)
                f.parentFile?.mkdirs()
                f.writeText(text)
            }
        }
        githubDownloaderStore.get().writeLinks(emptyList())
        return PushResult(url, merged.size, cookieCount, newDone.size)
    }

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun instance(): GithubDownloaderRepo = SiteObjectsEntryPoint.get(applicationContext).strawberryGithubDownloaderRepo()
    }
}
