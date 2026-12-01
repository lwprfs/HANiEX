package com.yenaly.han1meviewer.worker

import android.content.Context
import android.util.Log
import androidx.core.content.edit
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.yenaly.han1meviewer.Preferences
import com.yenaly.han1meviewer.util.DownloadFailure
import java.util.concurrent.TimeUnit

object DownloadRetry {

    private const val PREFS = "download_retries"
    private const val KEY_MAX = "download_auto_retry_max"
    private const val BASE_DELAY = 30_000L
    private const val MAX_DELAY = 15 * 60_000L
    const val DEFAULT_MAX = 5
    const val LIMIT = 10

    data class State(val attempts: Int = 0, val nextAt: Long = 0L)

    var maxAttempts: Int
        get() = Preferences.preferenceSp.getInt(KEY_MAX, DEFAULT_MAX)
        set(value) = Preferences.preferenceSp.edit { putInt(KEY_MAX, value) }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun get(context: Context, videoCode: String): State {
        val raw = prefs(context).getString(videoCode, null) ?: return State()
        return State(
            attempts = raw.substringBefore('|').toIntOrNull() ?: 0,
            nextAt = raw.substringAfter('|', "").toLongOrNull() ?: 0L,
        )
    }

    fun put(context: Context, videoCode: String, state: State) {
        prefs(context).edit { putString(videoCode, "${state.attempts}|${state.nextAt}") }
    }

    fun clear(context: Context, videoCode: String) {
        prefs(context).edit { remove(videoCode) }
    }

    fun delayFor(attempt: Int): Long =
        (BASE_DELAY shl (attempt - 1).coerceIn(0, 10)).coerceAtMost(MAX_DELAY)

    fun willRetry(context: Context, videoCode: String, failure: DownloadFailure): Boolean =
        failure.kind.isRetryable && get(context, videoCode).attempts < maxAttempts

    fun armWake(context: Context, delayMillis: Long) {
        runCatching {
            val request = OneTimeWorkRequestBuilder<DownloadWakeWorker>()
                .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
                .build()
            WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                "download_retry_wake", ExistingWorkPolicy.REPLACE, request
            )
        }.onFailure { Log.w("DownloadRetry", "armWake failed", it) }
    }
}
