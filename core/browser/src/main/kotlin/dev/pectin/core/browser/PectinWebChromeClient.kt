package dev.pectin.core.browser

import android.net.Uri
import android.os.Message
import android.view.View
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebView

class PectinWebChromeClient(
    private val engine: BrowserEngine,
) : WebChromeClient() {

    override fun onProgressChanged(view: WebView, newProgress: Int) {
        engine.onProgressChanged(view, newProgress)
    }

    override fun onReceivedTitle(view: WebView, title: String?) {
        engine.onTitleReceived(view, title.orEmpty())
    }

    override fun onShowFileChooser(
        webView: WebView,
        filePathCallback: ValueCallback<Array<Uri>>,
        fileChooserParams: FileChooserParams,
    ): Boolean = engine.handleFileChooser(webView, filePathCallback, fileChooserParams)

    override fun onShowCustomView(view: View, callback: CustomViewCallback) {
        engine.handleShowCustomView(view, callback)
    }

    override fun onHideCustomView() {
        engine.handleHideCustomView()
    }

    override fun onCreateWindow(
        view: WebView,
        isDialog: Boolean,
        isUserGesture: Boolean,
        resultMsg: Message,
    ): Boolean {
        if (isDialog) return false
        val transport = resultMsg.obj as? WebView.WebViewTransport ?: return false
        val popup = engine.createWindowWebView() ?: return false
        transport.webView = popup
        resultMsg.sendToTarget()
        return true
    }
}
