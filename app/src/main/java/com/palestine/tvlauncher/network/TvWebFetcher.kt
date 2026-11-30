package com.palestine.tvlauncher.network

import android.content.Context
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object TvWebFetcher {
    private const val FETCH_TIMEOUT_MS = 12_000L
    private const val CHROME_USER_AGENT =
        "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0.0.0 Mobile Safari/537.36"

    private const val JS_PAGE_TEXT =
        "(function(){try{var t=(document.body&&document.body.innerText)?document.body.innerText:document.documentElement.outerHTML;return t==null?'':String(t);}catch(e){return '';}}())"

    suspend fun fetch(url: String, context: Context): String? = withContext(Dispatchers.Main) {
        var finishRef: ((String?) -> Unit)? = null
        val webView = WebView(context).apply {
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                loadWithOverviewMode = true
                useWideViewPort = true
                userAgentString = CHROME_USER_AGENT
            }
            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, loadedUrl: String?) {
                    super.onPageFinished(view, loadedUrl)
                    view?.evaluateJavascript(JS_PAGE_TEXT) { raw ->
                        finishRef?.invoke(cleanJsString(raw))
                    }
                }
                override fun onReceivedError(view: WebView?, request: WebResourceRequest?, error: WebResourceError?) {
                    super.onReceivedError(view, request, error)
                    finishRef?.invoke(null)
                }
                override fun onReceivedHttpError(view: WebView?, request: WebResourceRequest?, errorResponse: WebResourceResponse?) {
                    super.onReceivedHttpError(view, request, errorResponse)
                    finishRef?.invoke(null)
                }
            }
        }

        val result = try {
            suspendCancellableCoroutine<String?> { cont ->
                val completed = java.util.concurrent.atomic.AtomicBoolean(false)
                fun finish(value: String?) {
                    if (completed.compareAndSet(false, true) && cont.isActive) {
                        cont.resume(value, onCancellation = null)
                        webView.stopLoading()
                        webView.destroy()
                    }
                }
                finishRef = ::finish
                val timeoutRunnable = Runnable { finish(null) }
                cont.invokeOnCancellation { webView.removeCallbacks(timeoutRunnable) }
                webView.postDelayed(timeoutRunnable, FETCH_TIMEOUT_MS)
                webView.loadUrl(url)
            }
        } finally {
            webView.stopLoading()
            webView.destroy()
        }
        result
    }

    private fun cleanJsString(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        var s = raw.trim()
        if (s.startsWith("\"") && s.endsWith("\"") && s.length >= 2) {
            s = s.substring(1, s.length - 1)
        }
        return s.replace("\\\"", "\"").replace("\\\\", "\\").takeIf { it.isNotBlank() } ?: null
    }
}