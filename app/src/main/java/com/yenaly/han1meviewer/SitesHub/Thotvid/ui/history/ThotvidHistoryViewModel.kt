package com.yenaly.han1meviewer.SitesHub.Thotvid.ui.history

import androidx.lifecycle.ViewModel
import com.yenaly.han1meviewer.SitesHub.Thotvid.data.repository.ThotvidHistoryRepo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class ThotvidHistoryViewModel @Inject constructor(
    val repo: ThotvidHistoryRepo,
) : ViewModel()
