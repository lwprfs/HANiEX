package com.yenaly.han1meviewer.SitesHub.HornySimp.ui.history

import androidx.lifecycle.ViewModel
import com.yenaly.han1meviewer.SitesHub.HornySimp.data.repository.HornySimpHistoryRepo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class HornySimpHistoryViewModel @Inject constructor(
    val repo: HornySimpHistoryRepo,
) : ViewModel()
