package com.yenaly.han1meviewer.SitesHub.Buondua.ui.history

import androidx.lifecycle.ViewModel
import com.yenaly.han1meviewer.SitesHub.Buondua.data.repository.BuonduaHistoryRepo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class BuonduaHistoryViewModel @Inject constructor(
    val repo: BuonduaHistoryRepo,
) : ViewModel()
