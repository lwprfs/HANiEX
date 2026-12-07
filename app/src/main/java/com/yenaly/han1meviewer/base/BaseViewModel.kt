package com.yenaly.han1meviewer.base

import android.app.Application
import androidx.lifecycle.AndroidViewModel

open class BaseViewModel(
    @JvmField protected val application: Application
) : AndroidViewModel(application) {

    var parent: BaseViewModel? = null
        private set

    @Suppress("UNCHECKED_CAST")
    fun <VM : BaseViewModel> parent(): VM? = parent as? VM

    fun <VM : BaseViewModel> requireParent(): VM = parent() ?: error("Parent not found")

    /**
     * Registers an injected child ViewModel under this one. Children are created by Hilt (via
     * `Provider`) and handed to [adopt]; the old reflective `sub()` bypassed Hilt.
     */
    protected fun <VM : BaseViewModel> adopt(child: VM): VM = child.also { it.parent = this }
}
