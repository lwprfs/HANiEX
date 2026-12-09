package com.yenaly.han1meviewer.SitesHub.XFetish.ui.history

import androidx.lifecycle.ViewModel
import com.yenaly.han1meviewer.SitesHub.XFetish.data.repository.XFetishHistoryRepo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class XFetishHistoryViewModel @Inject constructor(
    val repo: XFetishHistoryRepo,
) : ViewModel()
