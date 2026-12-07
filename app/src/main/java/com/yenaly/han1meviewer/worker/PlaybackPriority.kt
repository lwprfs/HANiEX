package com.yenaly.han1meviewer.worker

import com.yenaly.han1meviewer.di.ServicesEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import javax.inject.Inject
import javax.inject.Singleton
import android.os.SystemClock
import kotlinx.coroutines.delay

@Singleton
class PlaybackPriority @Inject constructor() {
    @Volatile

    private var buffering = false

    @Volatile

    private var bufferingSince = 0L

    @Volatile

    private var stableSince = 0L

    fun onBuffering() {
        if (!buffering) bufferingSince = SystemClock.elapsedRealtime()
        buffering = true
    }

    fun onStable() {
        if (buffering) {
            buffering = false
            stableSince = SystemClock.elapsedRealtime()
        }
    }

    fun onStopped() {
        buffering = false
        stableSince = 0L
    }

    val isBuffering: Boolean
        get() {
            if (!buffering) return false
            if (SystemClock.elapsedRealtime() - bufferingSince > BUFFERING_STALE_MS) {
                buffering = false
                return false
            }
            return true
        }

    fun concurrencyCap(max: Int): Int {
        if (isBuffering) return minOf(2, max).coerceAtLeast(1)
        val since = stableSince
        if (since != 0L && SystemClock.elapsedRealtime() - since < RECOVERY_MS) {
            return (max / 2).coerceAtLeast(2).coerceAtMost(max)
        }
        return max
    }

    suspend fun yieldToPlayback() {
        if (isBuffering) delay(READ_PAUSE_MS)
    }

    /**
     * Legacy static access for code that cannot be constructor-injected yet. All state lives in the
     * Hilt singleton; remove once callers inject [PlaybackPriority] directly.
     */
    companion object {
        private const val RECOVERY_MS = 6_000L
        private const val BUFFERING_STALE_MS = 45_000L
        private const val READ_PAUSE_MS = 40L

        fun get(): PlaybackPriority = ServicesEntryPoint.get(applicationContext).playbackPriority()

        fun onBuffering() = get().onBuffering()

        fun onStable() = get().onStable()

        fun onStopped() = get().onStopped()

        val isBuffering: Boolean
            get() = get().isBuffering

        fun concurrencyCap(max: Int): Int = get().concurrencyCap(max)

        suspend fun yieldToPlayback() = get().yieldToPlayback()
    }
}
