package com.yenaly.han1meviewer.SitesHub.Balbums.ui.history

import androidx.lifecycle.ViewModel
import com.yenaly.han1meviewer.SitesHub.Balbums.data.repository.BalbumsHistoryRepo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class BalbumsHistoryViewModel @Inject constructor(
    val repo: BalbumsHistoryRepo,
) : ViewModel()
