package com.yenaly.han1meviewer.ui.screen.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.logic.entity.download.HanimeDownloadEntity
import com.yenaly.han1meviewer.ui.component.GlobalToasts
import com.yenaly.han1meviewer.ui.navigation.CrossSiteNavigator
import com.yenaly.han1meviewer.util.formatFileSizeV2
import com.yenaly.han1meviewer.util.storage.StorageManager
import com.yenaly.han1meviewer.util.storage.StorageReport
import com.yenaly.han1meviewer.util.storage.SiteStorage
import com.yenaly.han1meviewer.util.translation.AppTranslation
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

private val storageScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

private class PendingAction(
    val title: String,
    val message: String,
    val paused: List<HanimeDownloadEntity> = emptyList(),
    val run: suspend (includePaused: Boolean) -> Unit,
)

@Composable
fun StorageScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var report by remember { mutableStateOf<StorageReport?>(null) }
    var revision by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<PendingAction?>(null) }
    var expanded by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(revision) {
        busy = true
        try {
            report = StorageManager.scan(context)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            GlobalToasts.show(
                context.getString(R.string.storage_failed, e.message.orEmpty()),
                level = GlobalToasts.ToastLevel.ERROR,
            )
        }
        busy = false
    }

    fun execute(action: PendingAction, includePaused: Boolean) {
        busy = true
        storageScope.launch {
            runCatching { action.run(includePaused) }
                .onSuccess {
                    GlobalToasts.show(
                        context.getString(R.string.storage_done),
                        level = GlobalToasts.ToastLevel.SUCCESS,
                    )
                }
                .onFailure {
                    GlobalToasts.show(
                        context.getString(R.string.storage_failed, it.message.orEmpty()),
                        level = GlobalToasts.ToastLevel.ERROR,
                    )
                }
            scope.launch { revision++ }
        }
    }

    val watchedTitle = stringResource(R.string.storage_delete_watched_title)
    val failedTitle = stringResource(R.string.storage_clean_failed)
    val allCacheTitle = stringResource(R.string.storage_clear_all_cache)
    val appCacheTitle = stringResource(R.string.storage_app_cache)
    val clearCacheTitle = stringResource(R.string.storage_clear_cache)
    val deleteAllTitle = stringResource(R.string.storage_delete_all_site)
    val translationsTitle = stringResource(R.string.storage_clear_translations_title)

    fun confirmWatched(list: List<HanimeDownloadEntity>) {
        pending = PendingAction(
            watchedTitle,
            context.getString(
                R.string.storage_confirm_watched,
                list.size,
                list.sumOf { it.length }.formatFileSizeV2(),
            ),
        ) { StorageManager.deleteWatched(context, list) }
    }

    fun confirmClean(
        failed: List<HanimeDownloadEntity>,
        paused: List<HanimeDownloadEntity>,
        site: SiteType?,
    ) {
        pending = PendingAction(
            failedTitle,
            context.getString(R.string.storage_confirm_failed, failed.size),
            paused,
        ) { includePaused ->
            StorageManager.cleanIncomplete(
                context, if (includePaused) failed + paused else failed, site,
            )
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (busy) {
            item(key = "busy") { LinearProgressIndicator(Modifier.fillMaxWidth()) }
        }
        val data = report
        if (data == null) {
            item(key = "calculating") { Text(stringResource(R.string.storage_calculating)) }
            return@LazyColumn
        }
        item(key = "summary") {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        stringResource(R.string.storage_downloads_size, data.downloadBytes.formatFileSizeV2()),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        stringResource(R.string.storage_cache_size, data.cacheBytes.formatFileSizeV2()),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(stringResource(R.string.storage_free_space, data.freeBytes.formatFileSizeV2()))
                    if (data.otherDownloadBytes > 0) {
                        Text(
                            stringResource(R.string.storage_other, data.otherDownloadBytes.formatFileSizeV2()),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }
        item(key = "global") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                OutlinedButton(
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !busy && data.watched.isNotEmpty(),
                    onClick = { confirmWatched(data.watched) },
                ) { Text(stringResource(R.string.storage_delete_watched, data.watched.size)) }
                OutlinedButton(
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !busy,
                    onClick = { confirmClean(data.failed, data.paused, null) },
                ) { Text(failedTitle) }
                OutlinedButton(
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !busy && data.cacheBytes > 0,
                    onClick = {
                        pending = PendingAction(
                            allCacheTitle,
                            context.getString(R.string.storage_confirm_cache, allCacheTitle),
                        ) { StorageManager.clearAllCache(context) }
                    },
                ) { Text(allCacheTitle) }
            }
        }
        item(key = "app_cache") {
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(appCacheTitle, style = MaterialTheme.typography.titleSmall)
                        Text(data.appCacheBytes.formatFileSizeV2())
                    }
                    TextButton(
                        enabled = !busy && data.appCacheBytes > 0,
                        onClick = {
                            pending = PendingAction(
                                clearCacheTitle,
                                context.getString(R.string.storage_confirm_cache, appCacheTitle),
                            ) { StorageManager.clearAppCache(context) }
                        },
                    ) { Text(clearCacheTitle) }
                }
            }
        }
        item(key = "per_site") {
            Text(
                stringResource(
                    if (data.sites.isEmpty()) R.string.storage_empty else R.string.storage_per_site
                ),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        items(data.sites, key = { it.site.name }) { entry ->
            val label = CrossSiteNavigator.siteLabel(entry.site)
            SiteStorageCard(
                label = label,
                entry = entry,
                expanded = expanded == entry.site.name,
                enabled = !busy,
                onToggle = {
                    expanded = if (expanded == entry.site.name) null else entry.site.name
                },
                onClearCache = {
                    pending = PendingAction(
                        clearCacheTitle,
                        context.getString(R.string.storage_confirm_cache, label),
                    ) { StorageManager.clearSiteCache(context, entry.site) }
                },
                onDeleteWatched = { confirmWatched(entry.watched) },
                onClean = { confirmClean(entry.failed, entry.paused, entry.site) },
                onDeleteAll = {
                    pending = PendingAction(
                        deleteAllTitle,
                        context.getString(R.string.storage_confirm_site_all, label),
                    ) { StorageManager.deleteAllForSite(context, entry.site) }
                },
                onClearTranslations = {
                    pending = PendingAction(
                        translationsTitle,
                        context.getString(R.string.storage_confirm_translations, label),
                    ) { AppTranslation.clear(entry.site) }
                },
            )
        }
    }

    pending?.let { action ->
        var includePaused by remember(action) { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text(action.title) },
            text = {
                Column {
                    Text(action.message)
                    if (action.paused.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { includePaused = !includePaused },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked = includePaused, onCheckedChange = { includePaused = it })
                            Text(stringResource(R.string.storage_include_paused, action.paused.size))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    pending = null
                    execute(action, includePaused)
                }) { Text(stringResource(R.string.confirm), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { pending = null }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SiteStorageCard(
    label: String,
    entry: SiteStorage,
    expanded: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit,
    onClearCache: () -> Unit,
    onDeleteWatched: () -> Unit,
    onClean: () -> Unit,
    onDeleteAll: () -> Unit,
    onClearTranslations: () -> Unit,
) {
    Card(onClick = onToggle, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row {
                Text(label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                Text(entry.totalBytes.formatFileSizeV2(), style = MaterialTheme.typography.titleSmall)
            }
            Text(
                stringResource(R.string.storage_downloads_size, entry.downloadBytes.formatFileSizeV2()) +
                        " · " + stringResource(R.string.storage_downloads_count, entry.downloadCount),
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                stringResource(R.string.storage_cache_size, entry.cacheBytes.formatFileSizeV2()),
                style = MaterialTheme.typography.bodySmall,
            )
            if (expanded) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onClearCache, enabled = enabled && entry.cacheBytes > 0) {
                        Text(stringResource(R.string.storage_clear_cache))
                    }
                    OutlinedButton(onClick = onDeleteWatched, enabled = enabled && entry.watched.isNotEmpty()) {
                        Text(stringResource(R.string.storage_delete_watched, entry.watched.size))
                    }
                    OutlinedButton(onClick = onClean, enabled = enabled) {
                        Text(stringResource(R.string.storage_clean_failed))
                    }
                    OutlinedButton(
                        onClick = onDeleteAll,
                        enabled = enabled && (entry.downloadBytes > 0 || entry.downloadCount > 0),
                    ) { Text(stringResource(R.string.storage_delete_all_site)) }
                    if (entry.translations > 0) {
                        OutlinedButton(onClick = onClearTranslations, enabled = enabled) {
                            Text(stringResource(R.string.storage_clear_translations, entry.translations))
                        }
                    }
                }
            }
        }
    }
}
