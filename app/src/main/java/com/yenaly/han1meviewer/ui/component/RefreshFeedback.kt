package com.yenaly.han1meviewer.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.res.stringResource
import com.yenaly.han1meviewer.R
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Toast feedback for a user-initiated pull-to-refresh (equivalent of upstream's
 * `refreshResultEffect`, without Hilt / UiEffect).
 *
 * Call the returned lambda from the pull-to-refresh `onRefresh`. Once the load that follows
 * has started and finished, a [GlobalToasts] "refreshed" / "refresh failed" toast is shown.
 * Loads that were not started by a pull (sort change, pagination, retry) never toast.
 *
 * @param loading whether the list is currently refreshing
 * @param failed whether the list ended up in an error state; read after loading ends
 */
@Composable
fun rememberUserRefreshFeedback(loading: Boolean, failed: Boolean): () -> Unit {
    var pending by remember { mutableStateOf(false) }
    val loadingNow by rememberUpdatedState(loading)
    val failedNow by rememberUpdatedState(failed)
    val successText = stringResource(R.string.refresh_success)
    val failedText = stringResource(R.string.refresh_failed)

    LaunchedEffect(pending) {
        if (!pending) return@LaunchedEffect
        withTimeoutOrNull(LOAD_TIMEOUT_MS) {
            val started = withTimeoutOrNull(START_TIMEOUT_MS) {
                snapshotFlow { loadingNow }.first { it }
            } != null
            // No load observed: nothing to report, avoids a stale toast.
            if (!started) return@withTimeoutOrNull
            snapshotFlow { loadingNow }.first { !it }
            if (failedNow) {
                GlobalToasts.show(failedText, GlobalToasts.ToastLevel.ERROR)
            } else {
                GlobalToasts.show(successText, GlobalToasts.ToastLevel.SUCCESS)
            }
        }
        pending = false
    }

    return remember { { pending = true } }
}

private const val START_TIMEOUT_MS = 2_000L
private const val LOAD_TIMEOUT_MS = 30_000L
