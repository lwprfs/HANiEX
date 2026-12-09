package com.yenaly.han1meviewer.base

import android.content.Context
import androidx.lifecycle.ViewModel

open class BaseViewModel(
    @JvmField protected val application: Context
) : ViewModel() {

    var parent: BaseViewModel? = null
        private set

    @Suppress("UNCHECKED_CAST")
    fun <VM : BaseViewModel> parent(): VM? = parent as? VM

    fun <VM : BaseViewModel> requireParent(): VM = parent() ?: error("Parent not found")

    protected fun <VM : BaseViewModel> adopt(child: VM): VM = child.also { it.parent = this }
}
