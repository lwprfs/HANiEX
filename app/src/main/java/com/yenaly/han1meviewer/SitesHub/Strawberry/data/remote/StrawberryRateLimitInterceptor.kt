package com.yenaly.han1meviewer.SitesHub.Strawberry.data.remote

import android.util.Log
import okhttp3.Interceptor
import okhttp3.Response
import java.util.concurrent.atomic.AtomicLong

class StrawberryRateLimitInterceptor : Interceptor {

    companion object {
        private const val TAG = "StrawberryRateLimit"
        private const val MIN_REQUEST_INTERVAL_MS = 250L
        private const val DEFAULT_COOLDOWN_MS = 60_000L
        private val lock = Any()
        private var nextRequestAt = 0L
        private val cooldownUntil = AtomicLong(0L)
        private val rateLimitBodyPattern = Regex(
            "too many requests|too much request|rate.?limit|request limit exceeded|" +
                "temporarily blocked|slow down|try again later",
            RegexOption.IGNORE_CASE,
        )

        private fun waitForTurn() {
            while (true) {
                val waitMs = synchronized(lock) {
                    val now = System.currentTimeMillis()
                    val allowedAt = maxOf(now, nextRequestAt, cooldownUntil.get())
                    nextRequestAt = allowedAt + MIN_REQUEST_INTERVAL_MS
                    (allowedAt - now).coerceAtLeast(0L)
                }
                if (waitMs > 0L) {
                    try {
                        Thread.sleep(waitMs)
                    } catch (_: InterruptedException) {
                        Thread.currentThread().interrupt()
                        throw java.io.InterruptedIOException("Interrupted while waiting for Strawberry rate limit")
                    }
                }
                if (System.currentTimeMillis() >= cooldownUntil.get()) return
            }
        }

        private fun registerCooldown(response: Response) {
            val retryAfter = response.header("Retry-After")?.trim()?.toLongOrNull()
            val duration = retryAfter?.coerceIn(1L, 15L * 60L)?.times(1000L)
                ?: DEFAULT_COOLDOWN_MS
            val until = System.currentTimeMillis() + duration
            cooldownUntil.updateAndGet { old -> maxOf(old, until) }
            Log.w(TAG, "Mirror rate limit detected (HTTP ${response.code}); cooldown=${duration}ms")
        }
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        waitForTurn()
        val response = chain.proceed(chain.request())
        val contentType = response.header("Content-Type").orEmpty()
        val rateLimitedBody = if (
            response.code != 429 &&
            (contentType.contains("text/html", true) || contentType.contains("text/plain", true))
        ) {
            runCatching {
                rateLimitBodyPattern.containsMatchIn(response.peekBody(16 * 1024L).string())
            }.getOrDefault(false)
        } else false
        if (response.code == 429 || rateLimitedBody) registerCooldown(response)
        return response
    }
}
