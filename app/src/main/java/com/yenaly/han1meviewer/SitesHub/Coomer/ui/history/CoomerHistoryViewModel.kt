package com.yenaly.han1meviewer.SitesHub.Coomer.ui.history

import androidx.lifecycle.ViewModel
import com.yenaly.han1meviewer.SitesHub.Coomer.data.repository.CoomerHistoryRepo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class CoomerHistoryViewModel @Inject constructor(
    val repo: CoomerHistoryRepo,
) : ViewModel()
