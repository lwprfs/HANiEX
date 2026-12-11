package com.yenaly.han1meviewer.SitesHub.CamCaps.ui.history

import androidx.lifecycle.ViewModel
import com.yenaly.han1meviewer.SitesHub.CamCaps.data.repository.CamCapsHistoryRepo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class CamCapsHistoryViewModel @Inject constructor(
    val repo: CamCapsHistoryRepo,
) : ViewModel()
