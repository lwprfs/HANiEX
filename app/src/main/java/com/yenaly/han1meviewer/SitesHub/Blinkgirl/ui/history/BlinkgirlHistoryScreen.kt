package com.yenaly.han1meviewer.SitesHub.Blinkgirl.ui.history

import androidx.compose.runtime.Composable
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.common.BlinkgirlImageLoader
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.data.local.BlinkgirlHistoryEntity
import com.yenaly.han1meviewer.SitesHub.Blinkgirl.data.repository.BlinkgirlHistoryRepo
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.ui.component.SiteHistoryEntry
import com.yenaly.han1meviewer.ui.component.SiteHistoryScreen
import kotlinx.coroutines.flow.map

@Composable
fun BlinkgirlHistoryScreen(
    onNavigateToAlbum: (String) -> Unit,
    onBack: () -> Unit,
) {
    val repo = hiltViewModel<BlinkgirlHistoryViewModel>().repo
    val entries = remember { repo.loadAll().map { list -> list.map { it.toEntry() } } }
    SiteHistoryScreen(
        site = SiteType.BLINKGIRL,
        entries = entries,
        emptyHint = R.string.blinkgirl_no_history,
        imageLoader = { BlinkgirlImageLoader.get(it) },
        onDeleteAll = { repo.deleteAll() },
        onDelete = { repo.deleteByVideoCode(it) },
        onNavigateToVideo = onNavigateToAlbum,
        onBack = onBack,
    )
}

private fun BlinkgirlHistoryEntity.toEntry() = SiteHistoryEntry(
    videoCode = videoCode,
    title = title,
    coverUrl = coverUrl,
    progress = null,
    watchDate = watchDate,
)
