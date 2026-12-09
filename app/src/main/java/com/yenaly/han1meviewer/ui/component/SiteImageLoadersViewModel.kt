package com.yenaly.han1meviewer.ui.component

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class SiteImageLoadersViewModel @Inject constructor(
    val loaders: SiteImageLoaders,
) : ViewModel()
