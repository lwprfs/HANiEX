package com.yenaly.han1meviewer.util.offline

import java.util.concurrent.atomic.AtomicInteger

/**
 * Marks that an offline (downloaded / local file) video is currently on screen.
 * While active, stray network requests (remote cover, avatars, etc.) must never
 * launch the Cloudflare verification page.
 */
object OfflinePlaybackGuard {
    private val count = AtomicInteger(0)

    val active: Boolean get() = count.get() > 0

    fun enter() {
        count.incrementAndGet()
    }

    fun exit() {
        count.updateAndGet { if (it > 0) it - 1 else 0 }
    }
}
