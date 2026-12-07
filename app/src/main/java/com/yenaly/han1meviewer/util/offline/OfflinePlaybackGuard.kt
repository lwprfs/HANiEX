package com.yenaly.han1meviewer.util.offline

import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import java.util.concurrent.atomic.AtomicInteger

@Singleton
class OfflinePlaybackGuard @Inject constructor() {
    private val count = AtomicInteger(0)

    val active: Boolean get() = count.get() > 0

    fun enter() {
        count.incrementAndGet()
    }

    fun exit() {
        count.updateAndGet { if (it > 0) it - 1 else 0 }
    }

    companion object {
        /** Legacy static access for callers that cannot be injected yet. */
        fun instance(): OfflinePlaybackGuard = SiteObjectsEntryPoint.get(applicationContext).offlinePlaybackGuard()
    }
}
