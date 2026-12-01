package com.yenaly.han1meviewer.worker

import com.yenaly.han1meviewer.util.logId

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.work.ExistingWorkPolicy
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.await
import androidx.work.workDataOf
import com.google.common.util.concurrent.FutureCallback
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.yenaly.han1meviewer.Preferences
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.DatabaseRepo
import com.yenaly.han1meviewer.logic.dao.DownloadDatabase
import com.yenaly.han1meviewer.logic.entity.download.HanimeDownloadEntity
import com.yenaly.han1meviewer.logic.state.DownloadState
import com.yenaly.han1meviewer.ui.component.GlobalToasts
import com.yenaly.han1meviewer.util.DownloadFailureStore
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CancellationException
import com.yenaly.han1meviewer.util.runSuspendCatching
import com.yenaly.han1meviewer.util.applicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

object HanimeDownloadManagerV2 {

    private const val TAG = "HanimeDownloadManager"

    const val MAX_CONCURRENT_DOWNLOAD_DEF = 2

    private sealed class DownloadMsg {

        data class Add(
            val args: HanimeDownloadWorker.Args,
            val redownload: Boolean = false,
            val state: DownloadState = DownloadState.Unknown,

            val restore: Boolean = false,
        ) : DownloadMsg()

        data class Resume(
            val args: HanimeDownloadWorker.Args,
            val preempt: Boolean,
        ) : DownloadMsg()

        data class Stop(val args: HanimeDownloadWorker.Args) : DownloadMsg()

        data class Delete(val args: HanimeDownloadWorker.Args) : DownloadMsg()

        data class Finished(val videoCode: String, val token: Long) : DownloadMsg()

        data object Pump : DownloadMsg()

        data object NetworkChanged : DownloadMsg()

        data object WifiPolicyChanged : DownloadMsg()

        data object ScheduleChanged : DownloadMsg()

        data class AutoRetry(val args: HanimeDownloadWorker.Args) : DownloadMsg()

        data class CancelRetry(val videoCode: String) : DownloadMsg()

        data class Forget(val videoCode: String, val done: CompletableDeferred<Unit>) : DownloadMsg()
    }

    private enum class Exit { NONE, PAUSE, REQUEUE, DELETE }

    private class Slot(val args: HanimeDownloadWorker.Args, val token: Long) {
        @Volatile
        var exit: Exit = Exit.NONE
        var job: Job? = null
    }

    private val downloadChannel = Channel<DownloadMsg>(capacity = Channel.UNLIMITED)

    @Volatile
    var maxConcurrentDownloadCount = 0
        set(value) {
            field = if (value > 0) value else Int.MAX_VALUE
            downloadChannel.trySend(DownloadMsg.Pump)
        }

    private val workManager = WorkManager.getInstance(applicationContext)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val slots = linkedMapOf<String, Slot>()
    private val waitingQueue = ArrayDeque<HanimeDownloadWorker.Args>()
    private val redownloadPending = hashSetOf<String>()
    private var tokenCounter = 0L
    private val retryJobs = hashMapOf<String, Job>()

    @Volatile
    private var lastWaitingToast = 0L

    private const val USER_PAUSED_KEY = "download_user_paused"

    private fun userPaused(): Set<String> =
        Preferences.preferenceSp.getStringSet(USER_PAUSED_KEY, null).orEmpty().toSet()

    private fun setUserPaused(code: String, paused: Boolean) {
        val current = userPaused()
        val updated = if (paused) current + code else current - code
        if (updated != current) {
            Preferences.preferenceSp.edit().putStringSet(USER_PAUSED_KEY, updated).apply()
        }
    }

    private suspend fun isHeldByUser(code: String): Boolean {
        val entity = DatabaseRepo.HanimeDownload.find(code)
        if (entity == null || entity.state == DownloadState.Finished) {
            setUserPaused(code, false)
            return false
        }
        return entity.state == DownloadState.Paused || code in userPaused()
    }

    private val initialized = AtomicBoolean(false)

    init {
        maxConcurrentDownloadCount = Preferences.downloadCountLimit

        scope.launch {
            for (msg in downloadChannel) {
                try {
                    handle(msg)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "failed to handle message", e)
                }

                if (waitingQueue.isNotEmpty()) pump()
            }
        }
    }

    private suspend fun handle(msg: DownloadMsg) {
        when (msg) {
            is DownloadMsg.Add -> onAdd(msg)
            is DownloadMsg.Resume -> onResume(msg)
            is DownloadMsg.Stop -> onStop(msg.args)
            is DownloadMsg.Delete -> onDelete(msg.args)
            is DownloadMsg.Finished -> onFinished(msg)
            DownloadMsg.Pump -> pump()
            DownloadMsg.NetworkChanged -> onNetworkChanged()
            DownloadMsg.WifiPolicyChanged -> onWifiPolicyChanged()
            DownloadMsg.ScheduleChanged -> onScheduleSettings()
            is DownloadMsg.AutoRetry -> onAutoRetry(msg.args)
            is DownloadMsg.CancelRetry -> cancelRetry(msg.videoCode)
            is DownloadMsg.Forget -> try {
                onForget(msg.videoCode)
            } finally {
                msg.done.complete(Unit)
            }
        }
    }

    private fun scheduleBlocked() = !DownloadSchedule.isAllowed(applicationContext)

    private suspend fun onScheduleSettings() {
        if (scheduleBlocked()) {
            slots.values.filter { it.exit == Exit.NONE }.toList().forEach { slot ->
                slot.exit = Exit.REQUEUE
                DatabaseRepo.HanimeDownload.markQueued(slot.args.videoCode)
                cancelWork(slot.args)
            }
        } else {
            pump()
        }
        DownloadSchedule.arm(applicationContext)
    }

    private fun showWaitingForSchedule() {
        val text = DownloadSchedule.waitingText(applicationContext) ?: return
        val now = System.currentTimeMillis()
        if (now - lastWaitingToast < 10_000L) return
        lastWaitingToast = now
        scope.launch(Dispatchers.Main) {
            GlobalToasts.show(text, level = GlobalToasts.ToastLevel.INFO)
        }
        DownloadSchedule.arm(applicationContext)
    }

    private fun cancelRetry(code: String) {
        retryJobs.remove(code)?.cancel()
        DownloadRetry.clear(applicationContext, code)
    }

    private fun armRetry(args: HanimeDownloadWorker.Args, delayMillis: Long) {
        retryJobs.remove(args.videoCode)?.cancel()
        retryJobs[args.videoCode] = scope.launch {
            delay(delayMillis)
            downloadChannel.send(DownloadMsg.AutoRetry(args))
        }
        DownloadRetry.armWake(applicationContext, delayMillis)
    }

    private fun scheduleRetry(args: HanimeDownloadWorker.Args) {
        val code = args.videoCode
        val failure = DownloadFailureStore.get(applicationContext, code) ?: return
        if (!DownloadRetry.willRetry(applicationContext, code, failure)) return
        val attempt = DownloadRetry.get(applicationContext, code).attempts + 1
        val wait = DownloadRetry.delayFor(attempt)
        DownloadRetry.put(
            applicationContext, code,
            DownloadRetry.State(attempt, System.currentTimeMillis() + wait),
        )
        armRetry(args, wait)
    }

    private suspend fun onAutoRetry(args: HanimeDownloadWorker.Args) {
        val code = args.videoCode
        retryJobs.remove(code)
        val entity = DatabaseRepo.HanimeDownload.find(code, args.quality.orEmpty())
            ?: DatabaseRepo.HanimeDownload.find(code)
        if (entity == null || entity.state != DownloadState.Failed ||
            code in userPaused() || DownloadRetry.maxAttempts <= 0
        ) return
        val state = DownloadRetry.get(applicationContext, code)
        if (state.nextAt == 0L || state.nextAt > System.currentTimeMillis() + 1_000L) return
        DownloadRetry.put(applicationContext, code, state.copy(nextAt = 0L))
        if (code in slots || waitingQueue.any { it.videoCode == code }) return
        if (hasFreeSlot()) {
            start(args, redownload = false)
        } else {
            waitingQueue.addLast(args)
            markQueued(args, redownload = false)
        }
    }

    private suspend fun onForget(code: String) {
        cancelRetry(code)
        setUserPaused(code, false)
        waitingQueue.removeAll { it.videoCode == code }
        redownloadPending -= code
        slots[code]?.let { slot ->
            slot.exit = Exit.DELETE
            cancelWork(slot.args)
        }
        DownloadNotificationActions.cancelPaused(applicationContext, code)
    }

    private fun isOnUnmeteredNetwork(): Boolean {
        val cm = applicationContext.getSystemService(ConnectivityManager::class.java) ?: return true
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
    }

    private fun waitingForWifi() = Preferences.downloadWifiOnly && !isOnUnmeteredNetwork()

    private val networkCallbackRegistered = AtomicBoolean(false)

    private fun registerNetworkCallback() {
        if (!networkCallbackRegistered.compareAndSet(false, true)) return
        val cm = applicationContext.getSystemService(ConnectivityManager::class.java) ?: return
        runCatching {
            cm.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    downloadChannel.trySend(DownloadMsg.NetworkChanged)
                }

                override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                    downloadChannel.trySend(DownloadMsg.NetworkChanged)
                }

                override fun onLost(network: Network) {
                    downloadChannel.trySend(DownloadMsg.NetworkChanged)
                }
            })
        }.onFailure { Log.e(TAG, "registerDefaultNetworkCallback failed", it) }
    }

    private suspend fun onNetworkChanged() {
        val waiting = waitingForWifi()
        slots.values.filter { it.exit == Exit.NONE }.forEach { slot ->
            val code = slot.args.videoCode
            if (waiting) DatabaseRepo.HanimeDownload.markQueued(code)
            else DatabaseRepo.HanimeDownload.markDownloading(code)
        }
    }

    private suspend fun onWifiPolicyChanged() {
        slots.values.filter { it.exit == Exit.NONE }.toList().forEach { slot ->
            slot.exit = Exit.REQUEUE
            DatabaseRepo.HanimeDownload.markQueued(slot.args.videoCode)
            cancelWork(slot.args)
        }
    }

    private fun hasFreeSlot() = slots.size < maxConcurrentDownloadCount && !scheduleBlocked()

    private suspend fun onAdd(msg: DownloadMsg.Add) {
        val args = msg.args
        val code = args.videoCode

        when (msg.state) {
            DownloadState.Paused, DownloadState.Failed, DownloadState.Finished -> return
            else -> Unit
        }

        if (msg.redownload) {
            setUserPaused(code, false)
        } else if (isHeldByUser(code)) {
            DatabaseRepo.HanimeDownload.markPaused(code)
            if (!msg.restore) {
                scope.launch(Dispatchers.Main) {
                    GlobalToasts.show(
                        applicationContext.getString(R.string.download_still_paused),
                        level = GlobalToasts.ToastLevel.INFO,
                    )
                }
            }
            return
        }

        if (!msg.restore) {
            cancelRetry(code)
            if (scheduleBlocked()) showWaitingForSchedule()
        }

        val slot = slots[code]
        if (slot != null) {

            if (slot.exit == Exit.PAUSE) {
                slot.exit = Exit.REQUEUE
                markQueued(args, redownload = false)
            }
            return
        }
        if (waitingQueue.any { it.videoCode == code }) {
            Log.d(TAG, "already waiting: ${code.logId()}")
            return
        }

        if (hasFreeSlot()) {
            start(args, msg.redownload)
        } else {
            Log.d(TAG, "slots full, queue: ${code.logId()}")
            if (msg.redownload) redownloadPending += code
            waitingQueue.addLast(args)
            markQueued(args, msg.redownload)
        }
    }

    private suspend fun onResume(msg: DownloadMsg.Resume) {
        val args = msg.args
        val code = args.videoCode
        setUserPaused(code, false)
        DownloadNotificationActions.cancelPaused(applicationContext, code)
        cancelRetry(code)
        if (scheduleBlocked()) showWaitingForSchedule()

        val slot = slots[code]
        if (slot != null) {
            if (slot.exit == Exit.PAUSE) {
                slot.exit = Exit.REQUEUE
                markQueued(args, redownload = false)
            }
            return
        }

        waitingQueue.removeAll { it.videoCode == code }

        when {
            hasFreeSlot() -> start(args, redownload = false)

            msg.preempt -> {
                val victim = slots.values.firstOrNull { it.exit == Exit.NONE }
                if (victim != null) {
                    Log.d(TAG, "preempt ${victim.args.videoCode.logId()} for ${code.logId()}")
                    victim.exit = Exit.REQUEUE
                    markQueued(victim.args, redownload = false)
                    cancelWork(victim.args)
                }
                waitingQueue.addFirst(args)
                markQueued(args, redownload = false)
            }

            else -> {
                waitingQueue.addLast(args)
                markQueued(args, redownload = false)
            }
        }
    }

    private suspend fun onStop(args: HanimeDownloadWorker.Args) {
        val code = args.videoCode
        cancelRetry(code)
        setUserPaused(code, true)
        val slot = slots[code]
        if (slot != null) {
            if (slot.exit != Exit.DELETE) slot.exit = Exit.PAUSE
            cancelWork(args)
        } else {
            waitingQueue.removeAll { it.videoCode == code }
            redownloadPending -= code

            cancelWork(args)
        }

        DatabaseRepo.HanimeDownload.markPaused(code)
        DownloadNotificationActions.showPaused(
            applicationContext, code, args.quality, args.hanimeName
        )
    }

    private suspend fun onDelete(args: HanimeDownloadWorker.Args) {
        val code = args.videoCode
        cancelRetry(code)
        setUserPaused(code, false)
        waitingQueue.removeAll { it.videoCode == code }
        redownloadPending -= code
        slots[code]?.exit = Exit.DELETE
        DownloadNotificationActions.cancelPaused(applicationContext, code)

        startWork(args, delete = true)
    }

    private suspend fun onFinished(msg: DownloadMsg.Finished) {
        val slot = slots[msg.videoCode]
        if (slot == null || slot.token != msg.token) return
        slots.remove(msg.videoCode)
        Log.d(TAG, "finished ${msg.videoCode.logId()}, exit=${slot.exit}")

        when (slot.exit) {
            Exit.PAUSE -> DatabaseRepo.HanimeDownload.markPaused(msg.videoCode)

            Exit.REQUEUE -> {
                waitingQueue.addLast(slot.args)
                DatabaseRepo.HanimeDownload.markQueued(msg.videoCode)
            }

            Exit.DELETE -> Unit

            Exit.NONE -> {

                val entity = DatabaseRepo.HanimeDownload.find(msg.videoCode, slot.args.quality.orEmpty())
                    ?: DatabaseRepo.HanimeDownload.find(msg.videoCode)
                val unfinished = entity != null &&
                        (entity.state == DownloadState.Downloading || entity.state == DownloadState.Queued)
                if (entity?.state == DownloadState.Failed) {
                    scheduleRetry(slot.args)
                } else if (entity?.state == DownloadState.Finished) {
                    cancelRetry(msg.videoCode)
                } else if (unfinished && scheduleBlocked()) {
                    waitingQueue.addLast(slot.args)
                    DatabaseRepo.HanimeDownload.markQueued(msg.videoCode)
                    DownloadSchedule.arm(applicationContext)
                } else if (unfinished) {
                    DatabaseRepo.HanimeDownload.markPaused(msg.videoCode)
                    DownloadNotificationActions.showPaused(
                        applicationContext, msg.videoCode,
                        slot.args.quality, slot.args.hanimeName
                    )
                }
            }
        }
        pump()
    }

    private fun pump() {
        while (hasFreeSlot() && waitingQueue.isNotEmpty()) {
            val next = waitingQueue.removeFirst()
            val redownload = redownloadPending.remove(next.videoCode)
            start(next, redownload)
        }
    }

    private fun start(args: HanimeDownloadWorker.Args, redownload: Boolean) {
        val slot = Slot(args, ++tokenCounter)
        slots[args.videoCode] = slot
        Log.d(TAG, "start ${args.videoCode.logId()}")
        slot.job = scope.launch {
            try {

                if (waitingForWifi()) {

                    if (DatabaseRepo.HanimeDownload.find(args.videoCode, args.quality.orEmpty()) == null) {
                        awaitWorkCompletion(startWork(args, redownload = redownload, waiting = true))
                    }
                    DatabaseRepo.HanimeDownload.markQueued(args.videoCode)
                } else {
                    DatabaseRepo.HanimeDownload.markDownloading(args.videoCode)
                }

                if (slot.exit != Exit.NONE) return@launch
                val workId = startWork(args, redownload)
                when (slot.exit) {
                    Exit.PAUSE, Exit.REQUEUE -> cancelWork(args)

                    Exit.DELETE -> startWork(args, delete = true)
                    Exit.NONE -> awaitWorkCompletion(workId)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "download ${args.videoCode.logId()} failed to run", e)
            } finally {
                downloadChannel.trySend(DownloadMsg.Finished(args.videoCode, slot.token))
            }
        }
    }

    private suspend fun cancelStrayWork() {
        try {
            workManager.cancelAllWorkByTag(HanimeDownloadWorker.TAG).await()
            repeat(20) {
                val running = workManager.getWorkInfosByTagFlow(HanimeDownloadWorker.TAG).first()
                    .any { it.state == WorkInfo.State.RUNNING }
                if (!running) return
                delay(150)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "cancelStrayWork", e)
        }
    }

    suspend fun init() {
        if (!initialized.compareAndSet(false, true)) return
        Log.d(TAG, "init")
        registerNetworkCallback()
        cancelStrayWork()
        val pending = DownloadDatabase.instance.hanimeDownloadDao.loadAllDownloadingHanimeOnce()

        pending.filter { it.state == DownloadState.Failed }.forEach { entity ->
            val retry = DownloadRetry.get(applicationContext, entity.videoCode)
            if (retry.nextAt > 0L) {
                val wait = (retry.nextAt - System.currentTimeMillis()).coerceAtLeast(0L)
                scope.launch {
                    delay(wait)
                    downloadChannel.send(
                        DownloadMsg.AutoRetry(HanimeDownloadWorker.Args.fromEntity(entity))
                    )
                }
            }
        }
        watchSchedule()

        val ordered = pending.sortedWith(
            compareBy<HanimeDownloadEntity> { if (it.state == DownloadState.Downloading) 0 else 1 }
                .thenBy { it.id }
        )
        ordered.forEach { entity ->
            downloadChannel.send(
                DownloadMsg.Add(
                    HanimeDownloadWorker.Args.fromEntity(entity),
                    state = entity.state,
                    restore = true,
                )
            )
        }
        downloadChannel.send(DownloadMsg.Pump)
    }

    private fun watchSchedule() {
        runCatching {
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) {
                    if (DownloadSchedule.enabled) downloadChannel.trySend(DownloadMsg.ScheduleChanged)
                }
            }
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_POWER_CONNECTED)
                addAction(Intent.ACTION_POWER_DISCONNECTED)
                addAction(Intent.ACTION_BATTERY_LOW)
                addAction(Intent.ACTION_BATTERY_OKAY)
                addAction(Intent.ACTION_TIME_CHANGED)
                addAction(Intent.ACTION_TIMEZONE_CHANGED)
            }
            ContextCompat.registerReceiver(
                applicationContext, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED
            )
        }.onFailure { Log.e(TAG, "schedule receiver failed", it) }
        scope.launch {
            var blocked = scheduleBlocked()
            if (blocked) DownloadSchedule.arm(applicationContext)
            while (true) {
                delay(20_000L)
                val now = scheduleBlocked()
                if (now != blocked) {
                    blocked = now
                    downloadChannel.send(DownloadMsg.ScheduleChanged)
                }
            }
        }
    }

    fun onScheduleChanged() {
        downloadChannel.trySend(DownloadMsg.ScheduleChanged)
    }

    suspend fun forget(videoCode: String) {
        init()
        val done = CompletableDeferred<Unit>()
        downloadChannel.send(DownloadMsg.Forget(videoCode, done))
        done.await()
    }

    fun addTask(
        args: HanimeDownloadWorker.Args,
        redownload: Boolean = false,
        @Suppress("UNUSED_PARAMETER") waiting: Boolean = false,
    ) {
        com.yenaly.han1meviewer.util.DownloadFolderRegistry.ensure(args.videoCode, args.hanimeName)
        downloadChannel.trySend(DownloadMsg.Add(args, redownload))
    }

    fun resumeTask(entity: HanimeDownloadEntity) {
        downloadChannel.trySend(
            DownloadMsg.Resume(HanimeDownloadWorker.Args.fromEntity(entity), preempt = true)
        )
    }

    fun resumeAll(entities: List<HanimeDownloadEntity>) {
        entities.filter { it.state == DownloadState.Paused || it.state == DownloadState.Unknown }
            .sortedBy { it.id }
            .forEach { entity ->
                downloadChannel.trySend(
                    DownloadMsg.Resume(HanimeDownloadWorker.Args.fromEntity(entity), preempt = false)
                )
            }
    }

    fun stopTask(entity: HanimeDownloadEntity) {
        downloadChannel.trySend(DownloadMsg.Stop(HanimeDownloadWorker.Args.fromEntity(entity)))
    }

    fun pauseAll(entities: List<HanimeDownloadEntity>) {
        entities.filter { it.state == DownloadState.Failed }
            .forEach { downloadChannel.trySend(DownloadMsg.CancelRetry(it.videoCode)) }
        entities.filter {
            it.state == DownloadState.Downloading ||
                    it.state == DownloadState.Queued ||
                    it.state == DownloadState.Unknown
        }.forEach { stopTask(it) }
    }

    fun onWifiOnlyChanged() {
        downloadChannel.trySend(DownloadMsg.WifiPolicyChanged)
    }

    fun deleteTask(entity: HanimeDownloadEntity) {
        downloadChannel.trySend(DownloadMsg.Delete(HanimeDownloadWorker.Args.fromEntity(entity)))
    }

    private suspend fun startWork(
        args: HanimeDownloadWorker.Args,
        redownload: Boolean = false,
        waiting: Boolean = false,
        delete: Boolean = false,
    ): UUID = HanimeDownloadWorker.build(
        constraintsRequired = !delete,

        unmeteredOnly = Preferences.downloadWifiOnly && !waiting && !delete,
    ) {
        setInputData(
            workDataOf(
                HanimeDownloadWorker.QUALITY to args.quality,
                HanimeDownloadWorker.DOWNLOAD_URL to args.downloadUrl,
                HanimeDownloadWorker.VIDEO_TYPE to args.videoType,
                HanimeDownloadWorker.HANIME_NAME to args.hanimeName,
                HanimeDownloadWorker.VIDEO_CODE to args.videoCode,
                HanimeDownloadWorker.COVER_URL to args.coverUrl,
                HanimeDownloadWorker.GROUP_ID to (args.groupId ?: HanimeDownloadWorker.NO_GROUP_ID),
                HanimeDownloadWorker.REDOWNLOAD to redownload,
                HanimeDownloadWorker.IN_WAITING_QUEUE to waiting,
                HanimeDownloadWorker.DELETE to delete
            )
        )
    }.let { request ->
        workManager.beginUniqueWork(
            args.videoCode, ExistingWorkPolicy.REPLACE, request
        ).enqueue().await()
        request.id
    }

    private suspend fun cancelWork(args: HanimeDownloadWorker.Args) {
        try {
            workManager.cancelUniqueWork(args.videoCode).await()
            Log.d(TAG, "cancelWork: ${args.videoCode.logId()}")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "cancelWork failed: ${args.videoCode.logId()}", e)
        }
    }

    private suspend fun markQueued(args: HanimeDownloadWorker.Args, redownload: Boolean) {
        val entity = DatabaseRepo.HanimeDownload.find(args.videoCode, args.quality.orEmpty())
        if (entity == null) {
            Log.d(TAG, "入库占位 work 已入队（waiting=true）：videoCode=${args.videoCode.logId()}")
            startWork(args, redownload = redownload, waiting = true)
        } else {
            DatabaseRepo.HanimeDownload.markQueued(args.videoCode)
        }
    }

    private suspend fun awaitWorkCompletion(workId: UUID) {
        workManager.getWorkInfoByIdFlow(workId).first { info ->
            info == null || info.state.isFinished
        }
    }
}
