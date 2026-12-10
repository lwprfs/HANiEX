package com.yenaly.han1meviewer.SitesHub.PornOne.ui.history

import androidx.lifecycle.ViewModel
import com.yenaly.han1meviewer.SitesHub.PornOne.data.repository.PornOneHistoryRepo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class PornOneHistoryViewModel @Inject constructor(
    val repo: PornOneHistoryRepo,
) : ViewModel()
