package com.yenaly.han1meviewer.util

inline fun ignoreErrors(block: () -> Any?) {
    val _ = runCatching(block)
}
