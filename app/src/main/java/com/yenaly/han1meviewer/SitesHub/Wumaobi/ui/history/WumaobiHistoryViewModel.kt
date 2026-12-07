package com.yenaly.han1meviewer.SitesHub.Wumaobi.ui.history

import androidx.lifecycle.ViewModel
import com.yenaly.han1meviewer.SitesHub.Wumaobi.data.repository.WumaobiHistoryRepo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class WumaobiHistoryViewModel @Inject constructor(
    val repo: WumaobiHistoryRepo,
) : ViewModel()
