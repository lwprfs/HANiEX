package com.yenaly.han1meviewer.SitesHub.Cosplayboobs.ui.history

import androidx.lifecycle.ViewModel
import com.yenaly.han1meviewer.SitesHub.Cosplayboobs.data.repository.CosplayboobsHistoryRepo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class CosplayboobsHistoryViewModel @Inject constructor(
    val repo: CosplayboobsHistoryRepo,
) : ViewModel()
