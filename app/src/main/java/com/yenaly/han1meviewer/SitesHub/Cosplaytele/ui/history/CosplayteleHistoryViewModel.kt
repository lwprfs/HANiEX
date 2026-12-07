package com.yenaly.han1meviewer.SitesHub.Cosplaytele.ui.history

import androidx.lifecycle.ViewModel
import com.yenaly.han1meviewer.SitesHub.Cosplaytele.data.repository.CosplayteleHistoryRepo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class CosplayteleHistoryViewModel @Inject constructor(
    val repo: CosplayteleHistoryRepo,
) : ViewModel()
