package com.yenaly.han1meviewer.SitesHub.XHamster.ui.history

import androidx.lifecycle.ViewModel
import com.yenaly.han1meviewer.SitesHub.XHamster.data.repository.XHamsterHistoryRepo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class XHamsterHistoryViewModel @Inject constructor(
    val repo: XHamsterHistoryRepo,
) : ViewModel()
