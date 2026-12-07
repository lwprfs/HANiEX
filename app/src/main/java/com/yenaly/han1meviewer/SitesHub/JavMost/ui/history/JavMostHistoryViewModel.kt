package com.yenaly.han1meviewer.SitesHub.JavMost.ui.history

import androidx.lifecycle.ViewModel
import com.yenaly.han1meviewer.SitesHub.JavMost.data.repository.JavMostHistoryRepo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class JavMostHistoryViewModel @Inject constructor(
    val repo: JavMostHistoryRepo,
) : ViewModel()
