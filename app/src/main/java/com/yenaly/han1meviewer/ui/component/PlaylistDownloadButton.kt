package com.yenaly.han1meviewer.ui.component

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.worker.PlaylistDownloader

@Composable
fun PlaylistDownloadButton(
    key: String,
    name: String,
    modifier: Modifier = Modifier,
    contentColor: Color = Color.Unspecified,
    load: suspend () -> List<PlaylistDownloader.Item>,
) {
    val context = LocalContext.current
    val all by PlaylistDownloader.instance().progress.collectAsStateWithLifecycle()
    val progress = all[key]
    val color = if (contentColor == Color.Unspecified) LocalContentColor.current else contentColor
    TextButton(
        modifier = modifier,
        onClick = {
            if (progress == null) PlaylistDownloader.instance().start(context, key, name, load)
            else PlaylistDownloader.instance().cancel(context, key)
        },
    ) {
        Icon(
            Icons.Default.Download,
            contentDescription = stringResource(R.string.pl_dl_all),
            tint = color,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = when {
                progress == null -> stringResource(R.string.pl_dl_all)
                progress.total == 0 -> "…  ✕"
                else -> "${progress.done}/${progress.total}  ✕"
            },
            color = color,
        )
    }
}
