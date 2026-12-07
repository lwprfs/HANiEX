package com.yenaly.han1meviewer.SitesHub.Coser.ui.history

import androidx.lifecycle.ViewModel
import com.yenaly.han1meviewer.SitesHub.Coser.data.repository.CoserHistoryRepo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class CoserHistoryViewModel @Inject constructor(
    val repo: CoserHistoryRepo,
) : ViewModel()
