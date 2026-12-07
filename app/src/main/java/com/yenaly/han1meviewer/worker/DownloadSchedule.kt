package com.yenaly.han1meviewer.worker


import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import com.yenaly.han1meviewer.util.applicationContext
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.util.Log
import androidx.core.content.edit
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.yenaly.han1meviewer.Preferences
import com.yenaly.han1meviewer.R
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit
import androidx.hilt.work.HiltWorker
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@Singleton
class DownloadSchedule @Inject constructor() {


    enum class Block { WINDOW, CHARGING, BATTERY }

    private val sp get() = Preferences.preferenceSp

    var enabled: Boolean
        get() = sp.getBoolean(KEY_ENABLED, false)
        set(value) = sp.edit { putBoolean(KEY_ENABLED, value) }

    var chargingOnly: Boolean
        get() = sp.getBoolean(KEY_CHARGING, false)
        set(value) = sp.edit { putBoolean(KEY_CHARGING, value) }

    var batteryNotLow: Boolean
        get() = sp.getBoolean(KEY_BATTERY, false)
        set(value) = sp.edit { putBoolean(KEY_BATTERY, value) }

    var useWindow: Boolean
        get() = sp.getBoolean(KEY_WINDOW, false)
        set(value) = sp.edit { putBoolean(KEY_WINDOW, value) }

    var startMinute: Int
        get() = sp.getInt(KEY_START, 0)
        set(value) = sp.edit { putInt(KEY_START, value) }

    var endMinute: Int
        get() = sp.getInt(KEY_END, 6 * 60)
        set(value) = sp.edit { putInt(KEY_END, value) }

    fun formatMinute(minute: Int): String =
        String.format(Locale.getDefault(), "%02d:%02d", minute / 60, minute % 60)

    private fun inWindow(): Boolean {
        val calendar = Calendar.getInstance()
        val now = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
        val start = startMinute
        val end = endMinute
        return when {
            start == end -> true
            start < end -> now >= start && now < end
            else -> now >= start || now < end
        }
    }

    fun blockReason(context: Context): Block? {
        if (!enabled) return null
        if (useWindow && !inWindow()) return Block.WINDOW
        if (!chargingOnly && !batteryNotLow) return null
        val battery = context.applicationContext
            .registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return null
        val plugged = battery.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
        if (chargingOnly && !plugged) return Block.CHARGING
        val level = battery.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = battery.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        if (batteryNotLow && !plugged && level >= 0 && scale > 0 &&
            level * 100 / scale <= LOW_BATTERY_PERCENT
        ) return Block.BATTERY
        return null
    }

    fun isAllowed(context: Context): Boolean = blockReason(context) == null

    fun waitingText(context: Context): String? {
        val reason = when (blockReason(context) ?: return null) {
            Block.WINDOW -> context.getString(R.string.sched_reason_window, formatMinute(startMinute))
            Block.CHARGING -> context.getString(R.string.sched_reason_charging)
            Block.BATTERY -> context.getString(R.string.sched_reason_battery)
        }
        return context.getString(R.string.sched_waiting, reason)
    }

    private fun millisUntilStart(): Long {
        val now = Calendar.getInstance()
        val next = (now.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, startMinute / 60)
            set(Calendar.MINUTE, startMinute % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (!after(now)) add(Calendar.DAY_OF_MONTH, 1)
        }
        return next.timeInMillis - now.timeInMillis
    }

    fun arm(context: Context) {
        runCatching {
            val workManager = WorkManager.getInstance(context.applicationContext)
            val block = blockReason(context)
            if (block == null) {
                if (!enabled) workManager.cancelUniqueWork(WAKE_WORK)
                return
            }
            val delayMillis = if (block == Block.WINDOW) millisUntilStart() else 60_000L
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .setRequiresCharging(chargingOnly)
                .setRequiresBatteryNotLow(batteryNotLow)
                .build()
            val request = OneTimeWorkRequestBuilder<DownloadWakeWorker>()
                .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
                .setConstraints(constraints)
                .build()
            workManager.enqueueUniqueWork(WAKE_WORK, ExistingWorkPolicy.REPLACE, request)
        }.onFailure { Log.w("DownloadSchedule", "arm failed", it) }
    }

    companion object {
    private const val KEY_ENABLED = "download_schedule_enabled"
    private const val KEY_CHARGING = "download_schedule_charging"
    private const val KEY_BATTERY = "download_schedule_battery"
    private const val KEY_WINDOW = "download_schedule_window"
    private const val KEY_START = "download_schedule_start_minute"
    private const val KEY_END = "download_schedule_end_minute"
    private const val WAKE_WORK = "download_schedule_wake"
    private const val LOW_BATTERY_PERCENT = 15
        /** Legacy static access for callers that cannot be injected yet. */
        fun instance(): DownloadSchedule = SiteObjectsEntryPoint.get(applicationContext).downloadSchedule()
    }
}

@HiltWorker
class DownloadWakeWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        HanimeDownloadManagerV2.init()
        HanimeDownloadManagerV2.onScheduleChanged()
        delay(10_000L)
        DownloadSchedule.instance().arm(applicationContext)
        return Result.success()
    }
}
