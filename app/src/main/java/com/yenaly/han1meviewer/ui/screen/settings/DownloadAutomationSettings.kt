package com.yenaly.han1meviewer.ui.screen.settings

import android.text.format.DateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryAlert
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.PawSwitch
import com.yenaly.han1meviewer.ui.component.SettingIconBadge
import com.yenaly.han1meviewer.ui.component.SettingSectionHeader
import com.yenaly.han1meviewer.ui.component.SettingSliderItem
import com.yenaly.han1meviewer.ui.component.SettingSwitchItem
import com.yenaly.han1meviewer.worker.DownloadRetry
import com.yenaly.han1meviewer.worker.DownloadSchedule
import com.yenaly.han1meviewer.worker.HanimeDownloadManagerV2

private enum class TimeTarget { START, END }

@Composable
fun DownloadAutomationSettings() {
    val context = LocalContext.current

    var scheduleOn by remember { mutableStateOf(DownloadSchedule.instance().enabled) }
    var charging by remember { mutableStateOf(DownloadSchedule.instance().chargingOnly) }
    var battery by remember { mutableStateOf(DownloadSchedule.instance().batteryNotLow) }
    var window by remember { mutableStateOf(DownloadSchedule.instance().useWindow) }
    var start by remember { mutableIntStateOf(DownloadSchedule.instance().startMinute) }
    var end by remember { mutableIntStateOf(DownloadSchedule.instance().endMinute) }
    var maxRetry by remember { mutableIntStateOf(DownloadRetry.maxAttempts) }
    var picking by remember { mutableStateOf<TimeTarget?>(null) }

    fun changed() = HanimeDownloadManagerV2.onScheduleChanged()

    val status = remember(scheduleOn, charging, battery, window, start, end) {
        if (!scheduleOn) null else DownloadSchedule.instance().waitingText(context)
    }

    Column(
        modifier = Modifier.padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Card(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
        ) {
            SettingSliderItem(
                title = stringResource(R.string.retry_setting),
                summary = stringResource(R.string.retry_setting_summary),
                value = maxRetry,
                valueRange = 0..DownloadRetry.LIMIT,
                iconRes = R.drawable.ic_baseline_update_24,
                valueLabel = if (maxRetry == 0) stringResource(R.string.retry_off)
                else stringResource(R.string.retry_attempts, maxRetry),
                onValueChange = {
                    maxRetry = it
                    DownloadRetry.maxAttempts = it
                },
            )
        }

        SettingSectionHeader(title = stringResource(R.string.sched_group))

        Card(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            scheduleOn = !scheduleOn
                            DownloadSchedule.instance().enabled = scheduleOn
                            changed()
                        }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    SettingIconBadge(R.drawable.ic_baseline_download_24)
                    Column(Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.sched_enable),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            stringResource(R.string.sched_enable_summary),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    PawSwitch(checked = scheduleOn, onCheckedChange = null)
                }

                AnimatedVisibility(scheduleOn) {
                    Column {
                        StatusPill(
                            text = status ?: stringResource(R.string.sched_status_ready),
                            waiting = status != null,
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        )
                        SettingSwitchItem(
                            title = stringResource(R.string.sched_charging),
                            checked = charging,
                            icon = Icons.Outlined.BatteryChargingFull,
                            onCheckedChange = {
                                charging = it
                                DownloadSchedule.instance().chargingOnly = it
                                changed()
                            },
                        )
                        SettingSwitchItem(
                            title = stringResource(R.string.sched_battery),
                            checked = battery,
                            icon = Icons.Outlined.BatteryAlert,
                            onCheckedChange = {
                                battery = it
                                DownloadSchedule.instance().batteryNotLow = it
                                changed()
                            },
                        )
                        SettingSwitchItem(
                            title = stringResource(R.string.sched_window),
                            summary = stringResource(R.string.sched_window_summary),
                            checked = window,
                            icon = Icons.Outlined.Schedule,
                            onCheckedChange = {
                                window = it
                                DownloadSchedule.instance().useWindow = it
                                changed()
                            },
                        )
                        AnimatedVisibility(window) {
                            TimeWindowEditor(
                                start = start,
                                end = end,
                                onPickStart = { picking = TimeTarget.START },
                                onPickEnd = { picking = TimeTarget.END },
                            )
                        }
                    }
                }
            }
        }
    }

    picking?.let { target ->
        val initial = if (target == TimeTarget.START) start else end
        TimePickerDialog(
            title = stringResource(
                if (target == TimeTarget.START) R.string.sched_start else R.string.sched_end,
            ),
            initialMinute = initial,
            is24Hour = DateFormat.is24HourFormat(context),
            onDismiss = { picking = null },
            onConfirm = { minute ->
                picking = null
                if (target == TimeTarget.START) {
                    start = minute
                    DownloadSchedule.instance().startMinute = minute
                } else {
                    end = minute
                    DownloadSchedule.instance().endMinute = minute
                }
                changed()
            },
        )
    }
}

@Composable
private fun StatusPill(text: String, waiting: Boolean) {
    val container = if (waiting) MaterialTheme.colorScheme.tertiaryContainer
    else MaterialTheme.colorScheme.primaryContainer
    val content = if (waiting) MaterialTheme.colorScheme.onTertiaryContainer
    else MaterialTheme.colorScheme.onPrimaryContainer
    Row(
        modifier = Modifier
            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
            .clip(CircleShape)
            .background(container)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.width(8.dp).height(8.dp).clip(CircleShape).background(content))
        Text(text, style = MaterialTheme.typography.labelMedium, color = content)
    }
}

@Composable
private fun TimeWindowEditor(
    start: Int,
    end: Int,
    onPickStart: () -> Unit,
    onPickEnd: () -> Unit,
) {
    Column(
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TimeTile(
                label = stringResource(R.string.sched_start),
                minute = start,
                onClick = onPickStart,
                modifier = Modifier.weight(1f),
            )
            TimeTile(
                label = stringResource(R.string.sched_end),
                minute = end,
                onClick = onPickEnd,
                modifier = Modifier.weight(1f),
            )
        }
        DayBar(start = start, end = end)
    }
}

@Composable
private fun TimeTile(
    label: String,
    minute: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = modifier,
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.75f),
            )
            Text(
                DownloadSchedule.instance().formatMinute(minute),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun DayBar(start: Int, end: Int) {
    val track = MaterialTheme.colorScheme.surfaceVariant
    val active = MaterialTheme.colorScheme.primary
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Canvas(Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(7.dp))) {
            drawRoundRect(track, size = size, cornerRadius = CornerRadius(size.height / 2))
            val day = 24 * 60f
            fun segment(from: Int, to: Int) {
                val left = size.width * from / day
                val right = size.width * to / day
                if (right > left) {
                    drawRect(active, topLeft = Offset(left, 0f), size = Size(right - left, size.height))
                }
            }
            when {
                start == end -> segment(0, 24 * 60)
                start < end -> segment(start, end)
                else -> {
                    segment(0, end)
                    segment(start, 24 * 60)
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("00", "06", "12", "18", "24").forEach {
                Text(
                    it,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimePickerDialog(
    title: String,
    initialMinute: Int,
    is24Hour: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    val state = rememberTimePickerState(
        initialHour = initialMinute / 60,
        initialMinute = initialMinute % 60,
        is24Hour = is24Hour,
    )
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
            modifier = Modifier.widthIn(min = 280.dp).width(IntrinsicSize.Min),
        ) {
            Column(Modifier.padding(24.dp)) {
                Text(
                    title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 20.dp),
                )
                TimePicker(state = state)
                Spacer(Modifier.height(20.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
                    TextButton(onClick = { onConfirm(state.hour * 60 + state.minute) }) {
                        Text(stringResource(R.string.confirm))
                    }
                }
            }
        }
    }
}
