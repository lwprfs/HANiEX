package com.yenaly.han1meviewer.ui.screen.settings

import android.app.TimePickerDialog
import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.SettingNavigationItem
import com.yenaly.han1meviewer.ui.component.SettingSectionHeader
import com.yenaly.han1meviewer.ui.component.SettingSliderItem
import com.yenaly.han1meviewer.ui.component.SettingSwitchItem
import com.yenaly.han1meviewer.worker.DownloadRetry
import com.yenaly.han1meviewer.worker.DownloadSchedule
import com.yenaly.han1meviewer.worker.HanimeDownloadManagerV2

@Composable
fun DownloadAutomationSettings() {
    val context = LocalContext.current
    var revision by remember { mutableIntStateOf(0) }

    fun changed() {
        revision++
        HanimeDownloadManagerV2.onScheduleChanged()
    }

    fun pickTime(initial: Int, onPicked: (Int) -> Unit) {
        TimePickerDialog(
            context,
            { _, hour, minute ->
                onPicked(hour * 60 + minute)
                changed()
            },
            initial / 60, initial % 60, DateFormat.is24HourFormat(context),
        ).show()
    }

    var max by remember { mutableIntStateOf(DownloadRetry.maxAttempts) }

    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        SettingSliderItem(
            title = stringResource(R.string.retry_setting),
            summary = stringResource(R.string.retry_setting_summary),
            value = max,
            valueRange = 0..DownloadRetry.LIMIT,
            iconRes = R.drawable.ic_baseline_update_24,
            valueLabel = if (max == 0) stringResource(R.string.retry_off)
            else stringResource(R.string.retry_attempts, max),
            onValueChange = {
                max = it
                DownloadRetry.maxAttempts = it
            },
        )

        key(revision) {
            SettingSectionHeader(title = stringResource(R.string.sched_group))
            SettingSwitchItem(
                title = stringResource(R.string.sched_enable),
                summary = stringResource(R.string.sched_enable_summary),
                checked = DownloadSchedule.enabled,
                iconRes = R.drawable.ic_baseline_download_24,
                onCheckedChange = {
                    DownloadSchedule.enabled = it
                    changed()
                },
            )
            if (DownloadSchedule.enabled) {
                SettingSwitchItem(
                    title = stringResource(R.string.sched_charging),
                    checked = DownloadSchedule.chargingOnly,
                    onCheckedChange = {
                        DownloadSchedule.chargingOnly = it
                        changed()
                    },
                )
                SettingSwitchItem(
                    title = stringResource(R.string.sched_battery),
                    checked = DownloadSchedule.batteryNotLow,
                    onCheckedChange = {
                        DownloadSchedule.batteryNotLow = it
                        changed()
                    },
                )
                SettingSwitchItem(
                    title = stringResource(R.string.sched_window),
                    summary = stringResource(R.string.sched_window_summary),
                    checked = DownloadSchedule.useWindow,
                    onCheckedChange = {
                        DownloadSchedule.useWindow = it
                        changed()
                    },
                )
                if (DownloadSchedule.useWindow) {
                    SettingNavigationItem(
                        title = stringResource(R.string.sched_start),
                        valueText = DownloadSchedule.formatMinute(DownloadSchedule.startMinute),
                        onClick = {
                            pickTime(DownloadSchedule.startMinute) { DownloadSchedule.startMinute = it }
                        },
                    )
                    SettingNavigationItem(
                        title = stringResource(R.string.sched_end),
                        valueText = DownloadSchedule.formatMinute(DownloadSchedule.endMinute),
                        onClick = {
                            pickTime(DownloadSchedule.endMinute) { DownloadSchedule.endMinute = it }
                        },
                    )
                }
            }
        }
    }
}
