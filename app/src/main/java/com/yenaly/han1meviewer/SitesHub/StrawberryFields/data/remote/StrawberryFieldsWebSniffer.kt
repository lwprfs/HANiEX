package com.yenaly.han1meviewer.SitesHub.StrawberryFields.data.remote


import javax.inject.Inject
import javax.inject.Singleton
import com.yenaly.han1meviewer.di.SiteObjectsEntryPoint
import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import com.yenaly.han1meviewer.USER_AGENT
import com.yenaly.han1meviewer.util.applicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

@Singleton
class StrawberryFieldsWebSniffer @Inject constructor() {


    private val AD_HOSTS = listOf("doubleclick", "googlesyndication", "tsyndicate", "onclckstr", "superbdish")

    private fun isMedia(url: String): Boolean {
        val lower = url.lowercase()
        if (AD_HOSTS.any { lower.contains(it) }) return false
        val path = lower.substringBefore('?')
        return path.endsWith(".m3u8") || path.endsWith(".mp4") || path.endsWith(".webm") ||
                path.contains("/get_video")
    }

    @SuppressLint("SetJavaScriptEnabled")
    suspend fun sniff(embedUrl: String, referer: String): String? =
        withTimeoutOrNull(TIMEOUT_MS) {
            withContext(Dispatchers.Main) {
                var webView: WebView? = null
                try {
                    suspendCancellableCoroutine { cont ->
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
                                if (isMedia(url) && cont.isActive) cont.resume(url)
                                return null
                            }

                            override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) = Unit

                            override fun onPageFinished(view: WebView, url: String?) {
                                view.evaluateJavascript(
                                    "(function(){try{var v=document.querySelector('video');" +
                                        "if(v){v.muted=true;v.play();}" +
                                        "var b=document.querySelector('.plyr__control--overlaid,.jw-icon-display,.play-btn,.vjs-big-play-button,#videoplayer,button');" +
                                        "if(b)b.click();}catch(e){}})()",
                                    null,
                                )
                            }
                        }
                        wv.loadUrl(embedUrl, mapOf("Referer" to referer))
                        cont.invokeOnCancellation { webView?.post { webView?.destroy() } }
                    }
                } finally {
                    webView?.apply {
                        stopLoading()
                        destroy()
                    }
                }
            }
        }

    companion object {
    private const val TIMEOUT_MS = 25_000L
        /** Legacy static access for callers that cannot be injected yet. */
        fun instance(): StrawberryFieldsWebSniffer = SiteObjectsEntryPoint.get(applicationContext).strawberryFieldsWebSniffer()
    }
}
