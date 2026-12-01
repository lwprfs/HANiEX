package com.yenaly.han1meviewer.ui.screen.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yenaly.han1meviewer.BuildConfig
import com.yenaly.han1meviewer.FILE_PROVIDER_AUTHORITY
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.ui.component.ConfirmDialog
import com.yenaly.han1meviewer.ui.component.GlobalToasts
import com.yenaly.han1meviewer.ui.component.SettingSwitchItem
import com.yenaly.han1meviewer.util.LogRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private const val MAX_SHOWN = 2_000
private const val MAX_COPIED_CHARS = 100_000

private class LogLine(val raw: String, val level: Char, val tag: String, val message: String)

private val THREADTIME =
    Regex("""^\d\d-\d\d \d\d:\d\d:\d\d\.\d+\s+\d+\s+\d+\s+([VDIWEFA])\s+(.*?)\s*: ?(.*)$""")

private fun parse(raw: String): LogLine {
    val match = THREADTIME.find(raw) ?: return LogLine(raw, 'V', "", raw)
    val (level, tag, message) = match.destructured
    return LogLine(raw, level.first(), tag, message)
}

private val FAILURE_WORDS = Regex("""(?i)fail|error|exception|denied|timed? ?out|refused|❌""")
private val VARIABLE = Regex("""\b[A-Za-z_]\w*=[^\s,;)]+""")

private fun LogLine.has(vararg words: String) =
    words.any { tag.contains(it, ignoreCase = true) || message.contains(it, ignoreCase = true) }

private enum class LogFilter(val labelRes: Int, val matches: (LogLine) -> Boolean) {
    ERRORS(R.string.logv_filter_errors, { it.level in "EFA" }),
    WARNINGS(R.string.logv_filter_warnings, { it.level == 'W' }),
    FAILED(R.string.logv_filter_failed, {
        FAILURE_WORDS.containsMatchIn(it.message) || FAILURE_WORDS.containsMatchIn(it.tag)
    }),
    THUMBNAILS(R.string.logv_filter_thumbnails, { it.has("CoilError", "Image load failed", "coil3") }),
    DOWNLOADS(R.string.logv_filter_downloads, { it.has("Download", "HLS") }),
    NETWORK(R.string.logv_filter_network, { it.has("Network", "OkHttp", "HTTP", "Cloudflare") }),
    PLAYER(R.string.logv_filter_player, { it.has("Player", "Mpv", "Kernel", "MediaCodec") }),
    CRASHES(R.string.logv_filter_crashes, {
        it.tag == "AndroidRuntime" || it.tag == "CRASH" || it.has("FATAL EXCEPTION")
    }),
    VARIABLES(R.string.logv_filter_variables, { VARIABLE.containsMatchIn(it.message) }),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LogViewerScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val enabled by LogRecorder.enabled.collectAsStateWithLifecycle()
    var revision by remember { mutableIntStateOf(0) }
    var lines by remember { mutableStateOf(emptyList<LogLine>()) }
    var filtered by remember { mutableStateOf(emptyList<LogLine>()) }
    var include by rememberSaveable { mutableStateOf("") }
    var exclude by rememberSaveable { mutableStateOf("") }
    var tag by rememberSaveable { mutableStateOf("") }
    var selected by rememberSaveable { mutableStateOf("") }
    var tagMenu by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    val filters = LogFilter.entries.filter { it.name in selected.split(',') }

    LifecycleResumeEffect(Unit) {
        revision++
        onPauseOrDispose { }
    }
    LaunchedEffect(revision) {
        lines = withContext(Dispatchers.IO) { LogRecorder.readLines(context).map(::parse) }
    }
    LaunchedEffect(lines, include, exclude, tag, selected) {
        delay(150L)
        filtered = withContext(Dispatchers.Default) {
            lines.filter { line ->
                (filters.isEmpty() || filters.any { it.matches(line) }) &&
                        (tag.isEmpty() || line.tag == tag) &&
                        (include.isBlank() || line.raw.contains(include, ignoreCase = true)) &&
                        (exclude.isBlank() || !line.raw.contains(exclude, ignoreCase = true))
            }
        }
    }
    val tags = remember(lines) {
        lines.map { it.tag }.filter { it.isNotEmpty() }.distinct().sortedBy { it.lowercase() }
    }
    val shown = remember(filtered) { filtered.takeLast(MAX_SHOWN).asReversed() }

    fun exportText(): String = buildString {
        appendLine("HANiEX ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
        appendLine("${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE}")
        appendLine(
            "Filters: ${filters.joinToString { it.name }.ifEmpty { "none" }}; tag=$tag; " +
                    "include=$include; exclude=$exclude"
        )
        appendLine()
        filtered.forEach { appendLine(it.raw) }
    }

    fun report(result: Result<Unit>, success: Int?) {
        result.onSuccess {
            success?.let {
                GlobalToasts.show(context.getString(it), level = GlobalToasts.ToastLevel.SUCCESS)
            }
        }.onFailure {
            GlobalToasts.show(
                context.getString(R.string.logv_failed, it.message.orEmpty()),
                level = GlobalToasts.ToastLevel.ERROR,
            )
        }
    }

    val saveLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val output = context.contentResolver.openOutputStream(uri, "wt")
                        ?: error("Cannot open file")
                    output.use { it.write(exportText().toByteArray()) }
                }
            }
            report(result, R.string.logv_saved)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        item(key = "record") {
            SettingSwitchItem(
                title = stringResource(R.string.logv_record),
                summary = stringResource(R.string.logv_record_summary),
                checked = enabled,
                onCheckedChange = {
                    LogRecorder.setEnabled(context, it)
                    revision++
                },
            )
        }
        item(key = "actions") {
            FlowRow(
                modifier = Modifier.padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    enabled = filtered.isNotEmpty(),
                    onClick = {
                        scope.launch { report(runCatching { share(context, exportText()) }, null) }
                    },
                ) { Text(stringResource(R.string.logv_share)) }
                OutlinedButton(
                    enabled = filtered.isNotEmpty(),
                    onClick = {
                        val text = exportText()
                        val result = runCatching {
                            val clipboard = context.getSystemService(ClipboardManager::class.java)
                            clipboard.setPrimaryClip(
                                ClipData.newPlainText("log", text.takeLast(MAX_COPIED_CHARS))
                            )
                        }
                        report(
                            result,
                            if (text.length > MAX_COPIED_CHARS) R.string.logv_copy_truncated
                            else R.string.logv_copied,
                        )
                    },
                ) { Text(stringResource(R.string.logv_copy)) }
                OutlinedButton(
                    enabled = filtered.isNotEmpty(),
                    onClick = { saveLauncher.launch("haniex-log-${System.currentTimeMillis()}.txt") },
                ) { Text(stringResource(R.string.logv_save)) }
                OutlinedButton(onClick = { revision++ }) { Text(stringResource(R.string.logv_refresh)) }
                OutlinedButton(
                    enabled = lines.isNotEmpty(),
                    onClick = { confirmClear = true },
                ) { Text(stringResource(R.string.logv_clear)) }
            }
        }
        item(key = "search") {
            OutlinedTextField(
                value = include,
                onValueChange = { include = it },
                singleLine = true,
                label = { Text(stringResource(R.string.logv_search)) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            )
        }
        item(key = "exclude") {
            OutlinedTextField(
                value = exclude,
                onValueChange = { exclude = it },
                singleLine = true,
                label = { Text(stringResource(R.string.logv_exclude)) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            )
        }
        item(key = "filters") {
            FlowRow(
                modifier = Modifier.padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LogFilter.entries.forEach { filter ->
                    val on = filter in filters
                    FilterChip(
                        selected = on,
                        onClick = {
                            val next = if (on) filters - filter else filters + filter
                            selected = next.joinToString(",") { it.name }
                        },
                        label = { Text(stringResource(filter.labelRes)) },
                    )
                }
                Box {
                    FilterChip(
                        selected = tag.isNotEmpty(),
                        onClick = { tagMenu = true },
                        label = {
                            Text(
                                if (tag.isEmpty()) stringResource(R.string.logv_tag_all)
                                else stringResource(R.string.logv_tag, tag)
                            )
                        },
                    )
                    DropdownMenu(expanded = tagMenu, onDismissRequest = { tagMenu = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.logv_tag_all)) },
                            onClick = { tag = ""; tagMenu = false },
                        )
                        tags.forEach { name ->
                            DropdownMenuItem(
                                text = { Text(name) },
                                onClick = { tag = name; tagMenu = false },
                            )
                        }
                    }
                }
            }
        }
        item(key = "count") {
            Text(
                text = when {
                    lines.isEmpty() && !enabled -> stringResource(R.string.logv_empty_off)
                    filtered.isEmpty() -> stringResource(R.string.logv_empty)
                    else -> stringResource(R.string.logv_count, shown.size, lines.size)
                } + "\n" + stringResource(R.string.logv_privacy),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }
        items(shown) { line ->
            SelectionContainer {
                Text(
                    text = line.raw,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    color = when (line.level) {
                        'E', 'F', 'A' -> MaterialTheme.colorScheme.error
                        'W' -> MaterialTheme.colorScheme.tertiary
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                )
            }
        }
    }

    ConfirmDialog(
        visible = confirmClear,
        title = stringResource(R.string.logv_clear),
        message = stringResource(R.string.logv_clear_confirm),
        confirmText = stringResource(R.string.confirm),
        dismissText = stringResource(R.string.cancel),
        destructive = true,
        onConfirm = {
            confirmClear = false
            scope.launch {
                withContext(Dispatchers.IO) { LogRecorder.clear(context) }
                revision++
            }
        },
        onDismiss = { confirmClear = false },
    )
}

private suspend fun share(context: Context, text: String) {
    val file = withContext(Dispatchers.IO) {
        File(context.cacheDir, "shared_logs").apply { mkdirs() }
            .resolve("haniex-log.txt")
            .apply { writeText(text) }
    }
    val uri = FileProvider.getUriForFile(context, FILE_PROVIDER_AUTHORITY, file)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_STREAM, uri)
        clipData = ClipData.newRawUri(file.name, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(
        Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
}
