package com.yenaly.han1meviewer.SitesHub.JavDock.data.remote

import android.annotation.SuppressLint
import android.util.Log
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import com.yenaly.han1meviewer.USER_AGENT
import com.yenaly.han1meviewer.util.applicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.ByteArrayInputStream
import java.util.concurrent.atomic.AtomicBoolean

/** A playlist URL the hidden WebView requested, plus the Referer the page itself sent. */
data class SniffedStream(val url: String, val referer: String?)

object JavDockWebSniffer {

    private const val TAG = "JavDockSniffer"
    private const val TIMEOUT_MS = 15_000L

    /** If a playlist was seen but failed validation, wait this long for a better one. */
    private const val FALLBACK_GRACE_MS = 3_000L
    private const val MUTE_INTERVAL_MS = 250L

    private val SEGMENT_EXT = setOf(
        "ts", "m4s", "mp4", "m4a", "m4v", "aac", "mp3", "webm", "cmfv", "cmfa", "mpd",
    )

    private const val MUTE_JS =
        "(function(){try{document.querySelectorAll('video,audio').forEach(function(v){" +
            "v.muted=true;v.volume=0;});}catch(e){}})()"

    private const val KICK_JS =
        "(function(){try{var v=document.querySelector('video');" +
            "if(v){v.muted=true;v.volume=0;var p=v.play();if(p&&p.catch)p.catch(function(){});}" +
            "var b=document.querySelector('.play-button,.jw-icon-display,.play');" +
            "if(b)b.click();}catch(e){}})()"

    private fun isPlaylist(url: String) = url.substringBefore('?').endsWith(".m3u8", ignoreCase = true)

    private fun isSegment(url: String): Boolean {
        val path = url.substringBefore('?').substringBefore('#')
        val ext = path.substringAfterLast('.', "").lowercase()
        return ext in SEGMENT_EXT
    }

    private fun blocked() = WebResourceResponse(
        "application/octet-stream", null, 403, "Blocked", emptyMap(), ByteArrayInputStream(ByteArray(0)),
    )

    /**
     * Loads [playerUrl] in a hidden WebView and returns the first playlist for which [accept]
     * returns true. The WebView is silenced and has its media traffic blocked, so nothing is ever
     * played (or heard) while we sniff. If no playlist passes [accept] we fall back to the first
     * playlist the page itself loaded, since the page's own player managed to use it.
     */
    @SuppressLint("SetJavaScriptEnabled")
    suspend fun sniff(
        playerUrl: String,
        referer: String,
        accept: (SniffedStream) -> Boolean,
    ): SniffedStream? {
        val found = Channel<SniffedStream>(Channel.UNLIMITED)
        val seen = java.util.Collections.synchronizedSet(HashSet<String>())
        val playlistSeen = AtomicBoolean(false)
        val active = AtomicBoolean(true)
        // Playlist URLs the WebView itself got an HTTP error for (e.g. a dead mirror's 403).
        val failed = java.util.Collections.synchronizedSet(HashSet<String>())
        var webView: WebView? = null
        var fallback: SniffedStream? = null
        try {
            val strict: SniffedStream? = withTimeoutOrNull<SniffedStream?>(TIMEOUT_MS) {
                withContext(Dispatchers.Main) {
                    val wv = WebView(applicationContext)
                    webView = wv
                    wv.settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        mediaPlaybackRequiresUserGesture = false
                        userAgentString = USER_AGENT
                        mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                    }
                    val muteTick = object : Runnable {
                        override fun run() {
                            if (!active.get()) return
                            wv.evaluateJavascript(MUTE_JS, null)
                            wv.postDelayed(this, MUTE_INTERVAL_MS)
                        }
                    }
                    wv.webViewClient = object : WebViewClient() {
                        override fun shouldInterceptRequest(
                            view: WebView,
                            request: WebResourceRequest,
                        ): WebResourceResponse? {
                            val url = request.url.toString()
                            if (isPlaylist(url)) {
                                if (seen.add(url)) {
                                    playlistSeen.set(true)
                                    found.trySend(SniffedStream(url, request.requestHeaders["Referer"]))
                                }
                                return null
                            }
                            // We only need the playlist URL: never let the page download media.
                            if (!request.isForMainFrame && (playlistSeen.get() || isSegment(url))) {
                                return blocked()
                            }
                            return null
                        }

                        override fun onReceivedHttpError(
                            view: WebView,
                            request: WebResourceRequest,
                            errorResponse: WebResourceResponse,
                        ) {
                            val url = request.url.toString()
                            if (isPlaylist(url) && errorResponse.statusCode >= 400) failed.add(url)
                        }

                        override fun onPageFinished(view: WebView, url: String?) {
                            view.evaluateJavascript(KICK_JS, null)
                            view.removeCallbacks(muteTick)
                            view.post(muteTick)
                        }
                    }
                    wv.loadUrl(playerUrl, mapOf("Referer" to referer))
                }
                withContext<SniffedStream?>(Dispatchers.IO) {
                    var firstRejectedAt = 0L
                    var result: SniffedStream? = null
                    while (true) {
                        val wait = if (fallback != null) {
                            (firstRejectedAt + FALLBACK_GRACE_MS - System.currentTimeMillis())
                                .coerceAtLeast(0L)
                        } else {
                            Long.MAX_VALUE
                        }
                        val candidate = withTimeoutOrNull(wait) { found.receiveCatching().getOrNull() }
                            ?: break
                        if (accept(candidate)) {
                            result = candidate
                            break
                        }
                        Log.w(TAG, "playlist failed validation: ${candidate.url.substringBefore('?')}")
                        if (fallback == null) {
                            fallback = candidate
                            firstRejectedAt = System.currentTimeMillis()
                        }
                    }
                    result
                }
            }
            // Only trust an unvalidated playlist if the page's own player did not get an error for it;
            // otherwise this mirror is dead and the caller should move on to the next one.
            return strict ?: fallback?.takeIf { it.url !in failed }?.also {
                Log.w(TAG, "using unvalidated playlist: ${it.url.substringBefore('?')}")
            }
        } finally {
            active.set(false)
            withContext(NonCancellable + Dispatchers.Main) {
                webView?.apply {
                    onPause()
                    stopLoading()
                    loadUrl("about:blank")
                    destroy()
                }
            }
            found.close()
        }
    }
}
