package dev.pectin.core.browser

import android.graphics.Bitmap
import android.net.http.SslError
import android.webkit.SslErrorHandler
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient

class PectinWebViewClient(
    private val engine: BrowserEngine,
) : WebViewClient() {

    override fun shouldOverrideUrlLoading(
        view: WebView,
        request: WebResourceRequest,
    ): Boolean = engine.shouldOverrideUrlLoading(view, request.url.toString())

    override fun shouldInterceptRequest(
        view: WebView,
        request: WebResourceRequest,
    ): WebResourceResponse? = engine.interceptRequest(view, request)

    override fun onPageStarted(
        view: WebView,
        url: String,
        favicon: Bitmap?,
    ) {
        engine.onPageStarted(view, url)
    }

    override fun onPageFinished(view: WebView, url: String) {
        engine.onPageFinished(view, url)
    }

    override fun doUpdateVisitedHistory(
        view: WebView,
        url: String,
        isReload: Boolean,
    ) {
        engine.onHistoryChanged(view)
    }

    override fun onReceivedError(
        view: WebView,
        request: WebResourceRequest,
        error: WebResourceError,
    ) {
        if (request.isForMainFrame) {
            engine.onWebResourceError(
                webView = view,
                url = request.url.toString(),
                code = error.errorCode,
                description = error.description?.toString().orEmpty(),
            )
        }
    }

    override fun onReceivedHttpError(
        view: WebView,
        request: WebResourceRequest,
        errorResponse: WebResourceResponse,
    ) {
        if (request.isForMainFrame && errorResponse.statusCode >= 400) {
            engine.onHttpError(
                webView = view,
                url = request.url.toString(),
                statusCode = errorResponse.statusCode,
                description = errorResponse.reasonPhrase.orEmpty(),
            )
        }
    }

    override fun onReceivedSslError(
        view: WebView,
        handler: SslErrorHandler,
        error: SslError,
    ) {
        // Never silently bypass a bad certificate. A per-site exception flow is P1.
        handler.cancel()
        engine.onSslError(
            webView = view,
            url = view.url.orEmpty(),
            primaryError = error.primaryError,
        )
    }

    override fun onRenderProcessGone(
        view: WebView,
        detail: android.webkit.RenderProcessGoneDetail,
    ): Boolean {
        engine.onRendererGone(view, detail.didCrash())
        return true
    }
}
