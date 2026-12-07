package com.yenaly.han1meviewer.SitesHub.OnAir.ui.components

import com.yenaly.han1meviewer.SitesHub.OnAir.ui.history.OnAirHistoryViewModel
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yenaly.han1meviewer.SitesHub.OnAir.data.local.OnAirHistoryRepo
import com.yenaly.han1meviewer.Preferences
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

@Composable
fun rememberOnAirWatched(): Set<String> {
    val context = LocalContext.current
    val repo = hiltViewModel<OnAirHistoryViewModel>().onAirHistoryRepo
    val flow = remember {
        repo.loadAll()
            .map { list -> list.map { it.videoId }.toSet() }
            .catch { emit(emptySet()) }
    }
    val watched by flow.collectAsStateWithLifecycle(initialValue = emptySet())
    return if (Preferences.showPlayedIndicator) watched else emptySet()
}
