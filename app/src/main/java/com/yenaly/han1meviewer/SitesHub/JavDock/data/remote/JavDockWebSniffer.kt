package com.yenaly.han1meviewer.SitesHub.JavDock.data.remote

import android.annotation.SuppressLint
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

/**
 * Loads a javdock player page in a hidden WebView and returns the first HLS playlist it
 * requests that [accept] approves. The player script is obfuscated, so watching its network
 * traffic is more reliable than parsing it. Only `.m3u8` requests count, and every one is
 * offered to [accept] (dead servers request a playlist that answers 403, which is skipped).
 */
object JavDockWebSniffer {

    private const val TIMEOUT_MS = 25_000L

    @SuppressLint("SetJavaScriptEnabled")
    suspend fun sniff(
        playerUrl: String,
        referer: String,
        accept: (String) -> Boolean,
    ): String? = withTimeoutOrNull(TIMEOUT_MS) {
        val found = Channel<String>(Channel.UNLIMITED)
        val seen = java.util.Collections.synchronizedSet(HashSet<String>())
        var webView: WebView? = null
        try {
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
                wv.webViewClient = object : WebViewClient() {
                    override fun shouldInterceptRequest(
                        view: WebView,
                        request: WebResourceRequest,
                    ): WebResourceResponse? {
                        val url = request.url.toString()
                        if (url.substringBefore('?').endsWith(".m3u8") && seen.add(url)) {
                            found.trySend(url)
                        }
                        return null
                    }

                    override fun onPageFinished(view: WebView, url: String?) {
                        view.evaluateJavascript(
                            "(function(){try{var v=document.querySelector('video');" +
                                "if(v){v.muted=true;v.play();}" +
                                "var b=document.querySelector('.play-button,.jw-icon-display,.play,button');" +
                                "if(b)b.click();}catch(e){}})()",
                            null,
                        )
                    }
                }
                wv.loadUrl(playerUrl, mapOf("Referer" to referer))
            }
            withContext(Dispatchers.IO) {
                for (url in found) {
                    if (accept(url)) return@withContext url
                }
                null
            }
        } finally {
            withContext(NonCancellable + Dispatchers.Main) {
                webView?.apply {
                    stopLoading()
                    destroy()
                }
            }
            found.close()
        }
    }
}
