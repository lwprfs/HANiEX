package com.yenaly.han1meviewer.SitesHub.StrawberryFields.ui.history

import androidx.lifecycle.ViewModel
import com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.repository.StrawberryFieldsHistoryRepo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class StrawberryFieldsHistoryViewModel @Inject constructor(
    val repo: StrawberryFieldsHistoryRepo,
) : ViewModel()
