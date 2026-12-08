package com.yenaly.han1meviewer.ui.component

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

/** Gives composables the injected [SiteImageLoaders] (composables cannot be constructor-injected). */
@HiltViewModel
class SiteImageLoadersViewModel @Inject constructor(
    val loaders: SiteImageLoaders,
) : ViewModel()
