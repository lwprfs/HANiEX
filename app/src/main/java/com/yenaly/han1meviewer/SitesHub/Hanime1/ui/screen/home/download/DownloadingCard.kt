package com.yenaly.han1meviewer.SitesHub.Hanime1.ui.screen.home.download

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import com.yenaly.han1meviewer.worker.DownloadRetry
import com.yenaly.han1meviewer.worker.DownloadSchedule
import kotlinx.coroutines.delay
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.yenaly.han1meviewer.SitesHub.OnAir.data.remote.OnAirTorChecker
import com.yenaly.han1meviewer.SitesHub.OnAir.ui.navigation.OnAirCookieRoute
import com.yenaly.han1meviewer.SitesHub.Strawberry.data.remote.StrawberryTorChecker
import com.yenaly.han1meviewer.SitesHub.Strawberry.ui.navigation.StrawberryCookieRoute
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.logic.SiteCheckIn
import com.yenaly.han1meviewer.ui.component.GlobalToasts
import com.yenaly.han1meviewer.ui.navigation.NavigationManager
import com.yenaly.han1meviewer.util.DownloadFailure
import com.yenaly.han1meviewer.util.DownloadFailureStore
import com.yenaly.han1meviewer.worker.HanimeDownloadManagerV2
import com.yenaly.han1meviewer.worker.HanimeDownloadWorker
import kotlinx.coroutines.launch
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.logic.entity.download.HanimeDownloadEntity
import com.yenaly.han1meviewer.logic.state.DownloadState
import com.yenaly.han1meviewer.ui.preview.ComponentPreview
import com.yenaly.han1meviewer.ui.preview.fakeHomePageVideos
import com.yenaly.han1meviewer.util.formatFileSizeV2
import com.yenaly.han1meviewer.util.ignoreErrors

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DownloadingItemCard(
    item: HanimeDownloadEntity,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ElevatedCard(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(onClick = {}, onLongClick = onDelete),
        shape = RoundedCornerShape(24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = item.coverUri ?: item.coverUrl,
                    contentDescription = item.title,
                    placeholder = painterResource(R.drawable.h_chan_loading),
                    error = painterResource(R.drawable.h_chan_load_failed),
                    modifier = Modifier
                        .width(136.dp)
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop,
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = item.quality,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .background(
                                    MaterialTheme.colorScheme.secondaryContainer,
                                    RoundedCornerShape(6.dp)
                                )
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            if (item.state == DownloadState.Downloading) {
                                LoadingIndicator(modifier = Modifier.size(12.dp))
                            } else {
                                Icon(
                                    painter = painterResource(downloadStateIcon(item.state)),
                                    contentDescription = null,
                                    modifier = Modifier.size(12.dp),
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                            Text(
                                text = downloadStateText(item.state, item.progress),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }

                    Text(
                        text = stringResource(
                            R.string.download_progress_size,
                            item.downloadedLength.formatFileSizeV2(),
                            item.length.formatFileSizeV2(),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.cancel_download),
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.outline
                        )
                    }

                    when (item.state) {

                        DownloadState.Downloading,
                        DownloadState.Queued -> {
                            FilledTonalIconButton(
                                onClick = onPause,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_baseline_pause_24),
                                    contentDescription = stringResource(R.string.pause_all),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        DownloadState.Paused,
                        DownloadState.Unknown -> {
                            FilledTonalIconButton(
                                onClick = onResume,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = stringResource(R.string.continues),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        DownloadState.Failed -> {
                            FilledTonalIconButton(
                                onClick = onResume,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = stringResource(R.string.retry),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        DownloadState.Finished -> Unit
                    }
                }
            }

            val animatedProgress by animateFloatAsState(
                targetValue = item.progress / 100f,
                animationSpec = ProgressIndicatorDefaults.ProgressAnimationSpec,
            )
            LinearWavyProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier.fillMaxWidth(),
            )

            if (item.state == DownloadState.Failed) {
                DownloadFailurePanel(item)
            } else if (item.state == DownloadState.Queued) {
                val context = LocalContext.current
                var waiting by remember { mutableStateOf<String?>(null) }
                LaunchedEffect(item.videoCode) {
                    while (true) {
                        waiting = DownloadSchedule.instance().waitingText(context)
                        delay(5_000L)
                    }
                }
                waiting?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 420, heightDp = 200)
@Composable
private fun PreviewDownloadingItemCard() {
    ComponentPreview {
        DownloadingItemCard(
            item = HanimeDownloadEntity(
                coverUrl = fakeHomePageVideos.first().coverUrl,
                coverUri = null,
                title = fakeHomePageVideos.first().title,
                addDate = System.currentTimeMillis(),
                videoCode = fakeHomePageVideos.first().videoCode,
                videoUri = "sample.mp4",
                quality = "720P",
                videoUrl = "https://example.com/sample.mp4",
                length = 100L * 1024 * 1024,
                downloadedLength = 45L * 1024 * 1024,
                state = DownloadState.Downloading,
                id = 1,
            ),
            onPause = {},
            onResume = {},
            onDelete = {},
        )
    }
}

@Composable
private fun DownloadFailurePanel(item: HanimeDownloadEntity) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var failure by remember(item.videoCode) {
        mutableStateOf<DownloadFailure?>(DownloadFailureStore.instance().get(context, item.videoCode))
    }
    var retry by remember(item.videoCode) {
        mutableStateOf(DownloadRetry.get(context, item.videoCode))
    }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(item.videoCode) {
        while (true) {
            failure = DownloadFailureStore.instance().get(context, item.videoCode)
            retry = DownloadRetry.get(context, item.videoCode)
            now = System.currentTimeMillis()
            delay(1_000L)
        }
    }
    val torSite = SiteCheckIn.siteOfDishCode(item.videoCode)
        ?.takeIf { it == SiteType.ONAIR || it == SiteType.STRAWBERRY }
    val isOnAir = torSite != null
    var checking by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.errorContainer,
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = failure?.let { stringResource(R.string.retry_reason_label, it.message) }
                    ?: stringResource(R.string.download_failed),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
            val max = DownloadRetry.maxAttempts
            val status = when {
                retry.nextAt > 0L && max > 0 -> {
                    val seconds = ((retry.nextAt - now) / 1000L).coerceAtLeast(0L)
                    stringResource(
                        R.string.retry_countdown,
                        "%d:%02d".format(seconds / 60, seconds % 60),
                        retry.attempts, max,
                    )
                }
                max > 0 && retry.attempts >= max ->
                    stringResource(R.string.retry_gave_up, retry.attempts)
                else -> null
            }
            status?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TextButton(onClick = { HanimeDownloadManagerV2.resumeTask(item) }) {
                    Text(stringResource(R.string.retry_now))
                }
                OutlinedButton(onClick = {
                    DownloadFailureStore.instance().clear(context, item.videoCode)
                    HanimeDownloadManagerV2.addTask(
                        HanimeDownloadWorker.Args.fromEntity(item),
                        redownload = true,
                    )
                }) { Text(stringResource(R.string.redownload)) }
                if (isOnAir) {
                    TextButton(
                        enabled = !checking,
                        onClick = {
                            checking = true
                            scope.launch {
                                val (connected, isTorExit, message) =
                                    if (torSite == SiteType.STRAWBERRY) {
                                        val s = StrawberryTorChecker.instance().check()
                                        Triple(s.connected, s.isTorExit, s.message)
                                    } else {
                                        val s = OnAirTorChecker.instance().check()
                                        Triple(s.connected, s.isTorExit, s.message)
                                    }
                                checking = false
                                GlobalToasts.show(
                                    message,
                                    level = if (connected && isTorExit)
                                        GlobalToasts.ToastLevel.SUCCESS
                                    else GlobalToasts.ToastLevel.ERROR,
                                )
                            }
                        },
                    ) { Text(if (checking) stringResource(R.string.site_checking) else stringResource(R.string.check_tor)) }
                    TextButton(onClick = {
                        ignoreErrors {
                            if (torSite == SiteType.STRAWBERRY) {
                                NavigationManager.navigateOnSite(SiteType.STRAWBERRY, StrawberryCookieRoute)
                            } else {
                                NavigationManager.navigateOnSite(SiteType.ONAIR, OnAirCookieRoute)
                            }
                        }
                    }) { Text(stringResource(R.string.site_cookies)) }
                }
            }
        }
    }
}
