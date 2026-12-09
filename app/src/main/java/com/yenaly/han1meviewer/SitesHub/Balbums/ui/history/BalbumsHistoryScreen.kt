package com.yenaly.han1meviewer.SitesHub.Balbums.ui.history

import androidx.compose.runtime.Composable
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.yenaly.han1meviewer.SitesHub.Balbums.common.BalbumsImageLoader
import com.yenaly.han1meviewer.SitesHub.Balbums.data.local.BalbumsHistoryEntity
import com.yenaly.han1meviewer.SitesHub.Balbums.data.repository.BalbumsHistoryRepo
import com.yenaly.han1meviewer.R
import com.yenaly.han1meviewer.SiteType
import com.yenaly.han1meviewer.ui.component.SiteHistoryEntry
import com.yenaly.han1meviewer.ui.component.SiteHistoryScreen
import kotlinx.coroutines.flow.map

@Composable
fun BalbumsHistoryScreen(
    onNavigateToItem: (String) -> Unit,
    onBack: () -> Unit,
) {
    val repo = hiltViewModel<BalbumsHistoryViewModel>().repo
    val entries = remember { repo.loadAll().map { list -> list.map { it.toEntry() } } }
    SiteHistoryScreen(
        site = SiteType.BALBUMS,
        entries = entries,
        emptyHint = R.string.balbums_no_history,
        imageLoader = { BalbumsImageLoader.get(it) },
        onDeleteAll = { repo.deleteAll() },
        onDelete = { repo.deleteByVideoCode(it) },
        onNavigateToVideo = onNavigateToItem,
        onBack = onBack,
    )
}

private fun BalbumsHistoryEntity.toEntry() = SiteHistoryEntry(
    videoCode = videoCode,
    title = title,
    coverUrl = coverUrl,
    progress = null,
    watchDate = watchDate,
)
