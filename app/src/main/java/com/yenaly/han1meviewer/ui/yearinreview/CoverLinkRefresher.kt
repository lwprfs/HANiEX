package com.yenaly.han1meviewer.ui.yearinreview

import com.yenaly.han1meviewer.logic.DatabaseRepo
import com.yenaly.han1meviewer.SitesHub.Hanime1.logic.NetworkRepo
import com.yenaly.han1meviewer.logic.state.VideoLoadingState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

data class CoverRefreshOutcome(val url: String, val error: String? = null)

sealed interface CoverFetchResult {
    data class Fresh(val coverUrl: String) : CoverFetchResult
    data class Failed(val reason: String) : CoverFetchResult
}

class CoverLinkRefresher(
    private val fetchCover: suspend (videoCode: String) -> CoverFetchResult = ::fetchFromSite,
    private val persistCoverUrl: suspend (videoCode: String, coverUrl: String) -> Unit = ::persistToDatabases,
) {
    private class Attempt(val outcome: CoverRefreshOutcome?, val at: Long)

    private val perCode = ConcurrentHashMap<String, Mutex>()
    private val recent = ConcurrentHashMap<String, Attempt>()
    private val gate = Semaphore(MAX_CONCURRENT_FETCHES)

    suspend fun refresh(videoCode: String, currentUrl: String, nowMillis: Long): CoverRefreshOutcome {
        recentAttempt(videoCode, nowMillis)?.let { return it.outcome ?: CoverRefreshOutcome(currentUrl) }
        val mutex = perCode.getOrPut(videoCode) { Mutex() }
        return mutex.withLock {
            recentAttempt(videoCode, nowMillis)?.let { return it.outcome ?: CoverRefreshOutcome(currentUrl) }
            val result = gate.withPermit {
                runCatching { fetchCover(videoCode) }
                    .getOrElse { CoverFetchResult.Failed("${it.javaClass.simpleName}: ${it.message}") }
            }
            val fresh = (result as? CoverFetchResult.Fresh)?.coverUrl?.takeIf { it.isNotBlank() }
            if (fresh != null) {
                persistCoverUrl(videoCode, fresh)
                CoverRefreshOutcome(fresh).also { recent[videoCode] = Attempt(it, nowMillis) }
            } else {
                val reason = (result as? CoverFetchResult.Failed)?.reason ?: "empty cover url"
                CoverRefreshOutcome(currentUrl, reason).also { recent[videoCode] = Attempt(null, nowMillis) }
            }
        }
    }

    private fun recentAttempt(videoCode: String, nowMillis: Long): Attempt? {
        val attempt = recent[videoCode] ?: return null
        if (attempt.outcome != null) return attempt
        val age = nowMillis - attempt.at
        return if (age in 0 until RECENT_FAILURE_TTL_MILLIS) attempt else null
    }

    companion object {
        private val RECENT_SUCCESS_TTL_MILLIS = 6.hours.inWholeMilliseconds
        private val RECENT_FAILURE_TTL_MILLIS = 1.minutes.inWholeMilliseconds
        private const val MAX_CONCURRENT_FETCHES = 3

        private suspend fun fetchFromSite(videoCode: String): CoverFetchResult {
            if (videoCode.contains(':')) return CoverFetchResult.Failed("not a hanime video code")
            val state = NetworkRepo.getHanimeVideo(videoCode).first { it !is VideoLoadingState.Loading }
            return when (state) {
                is VideoLoadingState.Success -> CoverFetchResult.Fresh(state.info.coverUrl)

                is VideoLoadingState.Error -> CoverFetchResult.Failed(
                    "${state.throwable.javaClass.simpleName}: ${state.throwable.message}",
                )

                else -> CoverFetchResult.Failed("unexpected state ${state.javaClass.simpleName}")
            }
        }

        private suspend fun persistToDatabases(videoCode: String, coverUrl: String) {
            DatabaseRepo.WatchHistory.updateCoverUrl(videoCode, coverUrl)
            DatabaseRepo.CheckInRecord.updateSideDishCoverUrl(videoCode, coverUrl)
            DatabaseRepo.HanimeDownload.updateCoverUrl(videoCode, coverUrl)
        }
    }
}
