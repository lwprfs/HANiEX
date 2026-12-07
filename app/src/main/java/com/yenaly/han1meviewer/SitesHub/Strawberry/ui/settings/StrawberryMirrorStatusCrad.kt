package com.yenaly.han1meviewer.SitesHub.Strawberry.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.yenaly.han1meviewer.SitesHub.Strawberry.common.StrawberryConstants
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.model.StrawberryMirrorStatus
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.util.formatRelativeTime

@Composable
fun StrawberryMirrorStatusCard(
    modifier: Modifier = Modifier,
    onSwitchSite: () -> Unit = {},
    viewModel: StrawberryMirrorStatusViewModel = hiltViewModel(),
) {
    val hosts = StrawberryConstants.STRAWBERRY_HOSTNAME.toList()

    var showPicker by remember { mutableStateOf(false) }
    var pendingSwitchHost by remember { mutableStateOf<String?>(null) }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.strawberry_mirror_status),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                if (viewModel.checkingAll) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                    )
                } else {
                    IconButton(onClick = { viewModel.checkAll() }) {
                        Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.strawberry_check_all))
                    }
                }
            }

            Text(
                text = stringResource(R.string.strawberry_uses_torwatch_to_check_whether_each),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            hosts.forEach { host ->
                MirrorStatusRow(
                    host = host,
                    status = viewModel.statuses[host],
                    isSelected = host == viewModel.selectedHost,
                    onCheck = { viewModel.checkOne(host) },
                    onSelect = {
                        if (host != viewModel.selectedHost) {
                            pendingSwitchHost = host
                        }
                    },
                )
            }

            TextButton(
                onClick = { showPicker = true },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Default.SwapHoriz, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.strawberry_change_website_link))
            }

            TextButton(
                onClick = onSwitchSite,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.strawberry_open_site_switcher))
            }
        }
    }

    if (showPicker) {
        AlertDialog(
            onDismissRequest = { showPicker = false },
            title = { Text(stringResource(R.string.strawberry_choose_strawberry_mirror)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    hosts.forEach { host ->
                        val selected = host == viewModel.selectedHost
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showPicker = false
                                    if (!selected) pendingSwitchHost = host
                                }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = selected, onClick = null)
                            Spacer(Modifier.width(8.dp))
                            Text(host, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPicker = false }) { Text(stringResource(R.string.close)) }
            },
        )
    }

    pendingSwitchHost?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingSwitchHost = null },
            title = { Text(stringResource(R.string.strawberry_switch_strawberry_mirror)) },
            text = {
                Text(
                    stringResource(R.string.strawberry_this_will_switch_the_active_mirror, target),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    pendingSwitchHost = null
                    viewModel.switchTo(target)
                }) { Text(stringResource(R.string.confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingSwitchHost = null }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun MirrorStatusRow(
    host: String,
    status: StrawberryMirrorStatus?,
    isSelected: Boolean,
    onCheck: () -> Unit,
    onSelect: () -> Unit,
) {
    val dotColor: Color
    val label: String
    val detail: String?
    val isChecking: Boolean

    when (val s = status) {
        null -> {
            dotColor = MaterialTheme.colorScheme.outlineVariant
            label = stringResource(R.string.strawberry_not_checked)
            detail = null
            isChecking = false
        }
        is StrawberryMirrorStatus.Checking -> {
            dotColor = MaterialTheme.colorScheme.primary
            label = stringResource(R.string.site_checking)
            detail = null
            isChecking = true
        }
        is StrawberryMirrorStatus.Online -> {
            dotColor = Color(0xFF2E7D32)
            label = stringResource(R.string.online)
            detail = listOfNotNull(
                s.httpCode?.let { "HTTP $it" },
                s.detail.takeIf { it.isNotBlank() },
                formatRelativeTime(s.checkedAt),
            ).joinToString(" · ")
            isChecking = false
        }
        is StrawberryMirrorStatus.Offline -> {
            dotColor = MaterialTheme.colorScheme.error
            label = stringResource(R.string.strawberry_offline_unreachable)
            detail = listOfNotNull(
                s.reason,
                formatRelativeTime(s.checkedAt),
            ).joinToString(" · ")
            isChecking = false
        }
        is StrawberryMirrorStatus.Error -> {
            dotColor = MaterialTheme.colorScheme.error
            label = stringResource(R.string.strawberry_check_failed)
            detail = listOfNotNull(s.message, formatRelativeTime(s.checkedAt)).joinToString(" · ")
            isChecking = false
        }
    }

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(dotColor, RoundedCornerShape(50)),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = host,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (isSelected) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = stringResource(R.string.strawberry_selected),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                }
                if (isChecking) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                    )
                } else {
                    TextButton(onClick = onCheck) { Text(stringResource(R.string.strawberry_check)) }
                }
            }
            Row {
                Spacer(Modifier.width(18.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = dotColor,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (!detail.isNullOrBlank()) {
                        Text(
                            text = detail,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
