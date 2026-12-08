package com.yenaly.han1meviewer.util

/**
 * Runs [block] and deliberately discards both its result and any [Throwable] it throws.
 *
 * Behaves exactly like a bare `runCatching { ... }` whose [Result] is thrown away, but states
 * that intent explicitly so the Kotlin return-value checker does not report an unused
 * `Result` (or the value produced by the last expression of [block]).
 *
 * Use it for best-effort clean-up (closing streams, unregistering receivers, ...). When the
 * outcome matters, keep using `runCatching` and handle the returned [Result].
 */
inline fun ignoreErrors(block: () -> Any?) {
    val _ = runCatching(block)
}
