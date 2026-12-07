package com.yenaly.han1meviewer.ui.screen.settings

import androidx.compose.foundation.text.input.TextFieldLineLimits
import com.yenaly.han1meviewer.ui.component.text.rememberSyncedTextFieldState
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SaveAlt
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.yenaly.han1meviewer.ui.component.PawSwitch
import com.yenaly.han1meviewer.util.LogRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private const val MAX_SHOWN = 2_000
private const val MAX_COPIED_CHARS = 100_000

private class LogLine(
    val raw: String,
    val level: Char,
    val tag: String,
    val message: String,
    val time: String = "",
)

private val THREADTIME =
    Regex("""^\d\d-\d\d (\d\d:\d\d:\d\d\.\d+)\s+\d+\s+\d+\s+([VDIWEFA])\s+(.*?)\s*: ?(.*)$""")

private fun parse(raw: String): LogLine {
    val match = THREADTIME.find(raw) ?: return LogLine(raw, 'V', "", raw)
    val (time, level, tag, message) = match.destructured
    return LogLine(raw, level.first(), tag, message, time)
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

@Composable
fun LogViewerScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val enabled by LogRecorder.instance().enabled.collectAsStateWithLifecycle()
    var revision by remember { mutableIntStateOf(0) }
    var lines by remember { mutableStateOf(emptyList<LogLine>()) }
    var filtered by remember { mutableStateOf(emptyList<LogLine>()) }
    var include by rememberSaveable { mutableStateOf("") }
    var exclude by rememberSaveable { mutableStateOf("") }
    var tag by rememberSaveable { mutableStateOf("") }
    var selected by rememberSaveable { mutableStateOf("") }
    var tagMenu by remember { mutableStateOf(false) }
    var moreMenu by remember { mutableStateOf(false) }
    var advanced by rememberSaveable { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    val filters = LogFilter.entries.filter { it.name in selected.split(',') }

    LifecycleResumeEffect(Unit) {
        revision++
        onPauseOrDispose { }
    }
    LaunchedEffect(revision) {
        lines = withContext(Dispatchers.IO) { LogRecorder.instance().readLines(context).map(::parse) }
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

    Column(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            RecordingCard(
                enabled = enabled,
                onToggle = {
                    LogRecorder.instance().setEnabled(context, it)
                    revision++
                },
            )
            OutlinedTextField(
                state = rememberSyncedTextFieldState(include, { include = it }),
                lineLimits = TextFieldLineLimits.SingleLine,
                shape = RoundedCornerShape(28.dp),
                placeholder = { Text(stringResource(R.string.logv_search)) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (include.isNotEmpty()) {
                            IconButton(onClick = { include = "" }) {
                                Icon(
                                    Icons.Outlined.Close,
                                    contentDescription = stringResource(R.string.logv_clear_search),
                                )
                            }
                        }
                        IconButton(
                            onClick = { advanced = !advanced },
                            colors = IconButtonDefaults.iconButtonColors(
                                contentColor = if (advanced || exclude.isNotEmpty() || tag.isNotEmpty())
                                    MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        ) {
                            Icon(
                                Icons.Outlined.Tune,
                                contentDescription = stringResource(R.string.logv_advanced),
                            )
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
            AnimatedVisibility(advanced) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        state = rememberSyncedTextFieldState(exclude, { exclude = it }),
                        lineLimits = TextFieldLineLimits.SingleLine,
                        shape = RoundedCornerShape(16.dp),
                        label = { Text(stringResource(R.string.logv_exclude)) },
                        modifier = Modifier.fillMaxWidth(),
                    )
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
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(LogFilter.entries) { filter ->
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
        }

        Row(
            modifier = Modifier.padding(start = 20.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = when {
                    lines.isEmpty() && !enabled -> stringResource(R.string.logv_empty_off)
                    filtered.isEmpty() -> stringResource(R.string.logv_empty)
                    else -> stringResource(R.string.logv_count, shown.size, lines.size)
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { revision++ }) {
                Icon(Icons.Outlined.Refresh, contentDescription = stringResource(R.string.logv_refresh))
            }
            IconButton(
                enabled = filtered.isNotEmpty(),
                onClick = {
                    scope.launch { report(runCatching { share(context, exportText()) }, null) }
                },
            ) {
                Icon(Icons.Outlined.Share, contentDescription = stringResource(R.string.logv_share))
            }
            Box {
                IconButton(onClick = { moreMenu = true }) {
                    Icon(Icons.Outlined.MoreVert, contentDescription = stringResource(R.string.logv_more))
                }
                DropdownMenu(expanded = moreMenu, onDismissRequest = { moreMenu = false }) {
                    DropdownMenuItem(
                        enabled = filtered.isNotEmpty(),
                        leadingIcon = { Icon(Icons.Outlined.ContentCopy, contentDescription = null) },
                        text = { Text(stringResource(R.string.logv_copy)) },
                        onClick = {
                            moreMenu = false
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
                    )
                    DropdownMenuItem(
                        enabled = filtered.isNotEmpty(),
                        leadingIcon = { Icon(Icons.Outlined.SaveAlt, contentDescription = null) },
                        text = { Text(stringResource(R.string.logv_save)) },
                        onClick = {
                            moreMenu = false
                            saveLauncher.launch("haniex-log-${System.currentTimeMillis()}.txt")
                        },
                    )
                    DropdownMenuItem(
                        enabled = lines.isNotEmpty(),
                        leadingIcon = {
                            Icon(
                                Icons.Outlined.DeleteSweep,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                            )
                        },
                        text = {
                            Text(
                                stringResource(R.string.logv_clear),
                                color = MaterialTheme.colorScheme.error,
                            )
                        },
                        onClick = {
                            moreMenu = false
                            confirmClear = true
                        },
                    )
                }
            }
        }

        Surface(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 8.dp),
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
            ) {
                item(key = "privacy") {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            Icons.Outlined.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            stringResource(R.string.logv_privacy),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (shown.isEmpty()) {
                    item(key = "empty") {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 56.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                Icons.Outlined.Description,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(48.dp),
                            )
                            Text(
                                text = if (lines.isEmpty() && !enabled) stringResource(R.string.logv_empty_off)
                                else stringResource(R.string.logv_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                } else {
                    items(shown) { line -> LogRow(line) }
                }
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
                withContext(Dispatchers.IO) { LogRecorder.instance().clear(context) }
                revision++
            }
        },
        onDismiss = { confirmClear = false },
    )
}

@Composable
private fun RecordingCard(enabled: Boolean, onToggle: (Boolean) -> Unit) {
    val container = if (enabled) MaterialTheme.colorScheme.primaryContainer
    else MaterialTheme.colorScheme.surfaceContainerHigh
    val content = if (enabled) MaterialTheme.colorScheme.onPrimaryContainer
    else MaterialTheme.colorScheme.onSurface
    Surface(
        onClick = { onToggle(!enabled) },
        shape = RoundedCornerShape(20.dp),
        color = container,
        contentColor = content,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
            )
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.logv_record),
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = if (enabled) stringResource(R.string.logv_status_recording)
                    else stringResource(R.string.logv_record_summary),
                    style = MaterialTheme.typography.bodySmall,
                    color = content.copy(alpha = 0.75f),
                )
            }
            PawSwitch(checked = enabled, onCheckedChange = null)
        }
    }
}

@Composable
private fun LogRow(line: LogLine) {
    val colors = MaterialTheme.colorScheme
    val (accent, tint) = when (line.level) {
        'E', 'F', 'A' -> colors.error to colors.errorContainer.copy(alpha = 0.35f)
        'W' -> colors.tertiary to colors.tertiaryContainer.copy(alpha = 0.35f)
        else -> colors.outlineVariant to Color.Transparent
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .background(tint),
    ) {
        Box(Modifier.width(3.dp).fillMaxHeight().background(accent))
        SelectionContainer {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
                if (line.tag.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = line.level.toString(),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = accent,
                            modifier = Modifier.width(12.dp),
                        )
                        Text(
                            text = line.tag,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (line.level in "EFAW") accent else colors.primary,
                            maxLines = 1,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Text(
                            text = line.time,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }
                Text(
                    text = if (line.tag.isNotEmpty()) line.message else line.raw,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp,
                    color = if (line.level in "EFA") colors.error else colors.onSurface,
                )
            }
        }
    }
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
