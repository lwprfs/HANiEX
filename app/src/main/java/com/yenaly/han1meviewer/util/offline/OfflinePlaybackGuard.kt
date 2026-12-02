package com.yenaly.han1meviewer.util.offline

import java.util.concurrent.atomic.AtomicInteger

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
