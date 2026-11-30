package com.palestine.tvlauncher.network

import android.content.Context
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

object TvWebFetcher {
    private const val FETCH_TIMEOUT_MS = 12_000L
    private const val CHROME_USER_AGENT =
        "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0.0.0 Mobile Safari/537.36"

    private const val JS_PAGE_TEXT =
        "(function(){try{var t=(document.body&&document.body.innerText)?document.body.innerText:document.documentElement.outerHTML;return t==null?'':String(t);}catch(e){return '';}}())"

    suspend fun fetch(url: String, context: Context): String? = withContext(Dispatchers.Main) {
        var contRef: CancellableContinuation<String?>? = null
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
                    contRef?.let { c ->
                        view?.evaluateJavascript(JS_PAGE_TEXT) { raw ->
                            c.resume(cleanJsString(raw), onCancellation = null)
                        }
                    }
                }
                override fun onReceivedError(view: WebView?, request: WebResourceRequest?, error: WebResourceError?) {
                    super.onReceivedError(view, request, error)
                    contRef?.resume(null, onCancellation = null)
                }
            }
        }

        val result = try {
            withTimeoutOrNull(FETCH_TIMEOUT_MS) {
                suspendCancellableCoroutine<String?> { c ->
                    contRef = c
                    webView.loadUrl(url)
                }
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
