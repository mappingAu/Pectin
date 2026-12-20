package dev.pectin.core.browser

import android.content.ActivityNotFoundException
import android.content.ComponentCallbacks2
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.content.pm.ApplicationInfo
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.ContextThemeWrapper
import android.view.View
import android.webkit.CookieManager
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.PermissionRequest
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebStorage
import android.webkit.WebViewDatabase
import android.webkit.WebViewClient
import androidx.webkit.ScriptHandler
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.net.InetAddress
import java.util.UUID

/**
 * Owns every WebView and tab. Must be created and driven on the main thread.
 *
 * Compose only receives immutable [BrowserUiState]; WebView instances are
 * handed to AndroidView factories and never recreated on recomposition.
 */
class BrowserEngine(context: Context) {
    private val appContext: Context = context.applicationContext
    private val records = LinkedHashMap<String, TabRecord>()
    private val webViewToTab = HashMap<WebView, String>()
    private val privacyScriptHandlers = HashMap<WebView, ScriptHandler>()
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val _state = MutableStateFlow(BrowserUiState())
    val state: StateFlow<BrowserUiState> = _state.asStateFlow()

    /** App-level download sink; the engine never writes files itself. */
    var onDownloadRequested: ((DownloadRequest) -> Unit)? = null

    /** App-layer file chooser bridge; return true when handled. */
    var fileChooserHandler: ((
        WebView,
        ValueCallback<Array<android.net.Uri>>,
        WebChromeClient.FileChooserParams,
    ) -> Boolean)? = null

    var showCustomViewHandler: ((View, WebChromeClient.CustomViewCallback) -> Unit)? = null
    var hideCustomViewHandler: (() -> Unit)? = null
    var jsDialogHandler: ((WebView, JsDialogRequest) -> Boolean)? = null
    var permissionRequestHandler: ((PermissionRequest) -> Boolean)? = null

    @Volatile
    var requestFilter: RequestFilter? = null

    @Volatile
    private var adBlockEnabled: Boolean = true

    @Volatile
    private var forceDarkEnabled: Boolean = false

    @Volatile
    private var gpcEnabled: Boolean = true

    @Volatile
    private var dntEnabled: Boolean = true

    /** Resolves a persisted per-host desktop-site override. */
    var siteDesktopModeProvider: ((String) -> Boolean)? = null

    /** Optional per-host browser UA override (used for Google's login pages). */
    var siteUserAgentProvider: ((String) -> String?)? = null

    /** null means inherit the global switch. */
    var siteAdBlockProvider: ((String) -> Boolean?)? = null
    private var customUserAgent: String? = null

    private var activeTabId: String? = null
    private var webViewDebugEnabled = false

    init {
        newTab()
    }

    // ---------------------------------------------------------------- tabs

    fun newTab(
        url: String? = null,
        select: Boolean = true,
    ): String {
        val id = UUID.randomUUID().toString()
        records[id] = TabRecord(id = id)
        if (select) activeTabId = id
        if (!url.isNullOrBlank()) {
            val target = UrlClassifier.resolve(url) ?: url
            loadUrl(records.getValue(id), target)
            if (url.isNotBlank()) records.getValue(id).url = target
        }
        emit()
        return id
    }

    fun selectTab(tabId: String) {
        val record = records[tabId] ?: return
        activeTabId = tabId
        if (record.hasPage && record.webView == null) {
            loadUrl(record, record.url)
        } else {
            emit()
        }
    }

    fun selectNextTab() = selectRelativeTab(1)

    fun selectPreviousTab() = selectRelativeTab(-1)

    private fun selectRelativeTab(delta: Int) {
        if (records.size < 2) return
        val ordered = records.keys.toList()
        val current = ordered.indexOf(activeTabId)
        if (current < 0) return
        val next = (current + delta + ordered.size) % ordered.size
        selectTab(ordered[next])
    }

    fun groupTabs(tabIds: List<String>, name: String, color: Int) {
        val clean = name.trim()
        if (clean.isBlank()) return
        val groupId = java.util.UUID.randomUUID().toString()
        tabIds.forEach { id ->
            records[id]?.let { record ->
                record.groupId = groupId
                record.groupName = clean
                record.groupColor = color
            }
        }
        emit()
    }

    fun ungroup(groupId: String) {
        records.values.filter { it.groupId == groupId }.forEach { record ->
            record.groupId = null
            record.groupName = null
            record.groupColor = 0
        }
        emit()
    }

    fun closeTab(tabId: String) {
        val record = records[tabId] ?: return
        destroyWebView(record)
        val ordered = records.values.toList()
        val index = ordered.indexOfFirst { it.id == tabId }
        records.remove(tabId)
        if (activeTabId == tabId) {
            activeTabId = when {
                records.isEmpty() -> null
                index <= 0 -> records.keys.first()
                else -> ordered.getOrNull(index - 1)?.id ?: records.keys.first()
            }
        }
        if (records.isEmpty()) {
            newTab(select = true)
        } else {
            activeTabId?.let { id ->
                val next = records[id]
                if (next != null && next.hasPage && next.webView == null) {
                    loadUrl(next, next.url)
                }
            }
            emit()
        }
    }

    fun closeAllTabs() {
        records.values.toList().forEach { destroyWebView(it) }
        records.clear()
        webViewToTab.clear()
        activeTabId = null
        newTab(select = true)
    }

    fun showHome() {
        newTab(select = true)
    }

    // ------------------------------------------------------------ navigation

    fun navigate(
        tabId: String,
        input: String,
        searchTemplate: String = UrlClassifier.DEFAULT_SEARCH_TEMPLATE,
    ) {
        val record = records[tabId] ?: return
        val target = UrlClassifier.resolve(input, searchTemplate) ?: return
        activeTabId = tabId
        loadUrl(record, target)
    }

    fun navigateActive(input: String) {
        val tabId = activeTabId ?: return
        navigate(tabId, input)
    }

    private fun loadUrl(record: TabRecord, url: String) {
        record.url = url
        record.error = null
        record.title = ""
        record.progress = 0
        record.isLoading = true
        val generation = ++record.loadGeneration
        val webView = ensureWebView(record) ?: return
        applySiteDesktopMode(webView, record, url)
        val headers = privacyHeaders()
        if (headers.isEmpty()) {
            webView.loadUrl(url)
        } else {
            webView.loadUrl(url, headers)
        }
        armLoadTimeout(record, generation, url)
        emit()
    }

    fun goBack(tabId: String? = null) {
        val id = tabId ?: activeTabId ?: return
        records[id]?.webView?.goBack()
    }

    fun goForward(tabId: String? = null) {
        val id = tabId ?: activeTabId ?: return
        records[id]?.webView?.goForward()
    }

    fun reload(tabId: String? = null) {
        val id = tabId ?: activeTabId ?: return
        val record = records[id] ?: return
        if (record.error?.type == PageErrorType.Renderer || record.webView == null) {
            retry(id)
        } else {
            record.error = null
            record.isLoading = true
            record.webView?.reload()
            emit()
        }
    }

    fun stopLoading(tabId: String? = null) {
        val id = tabId ?: activeTabId ?: return
        val record = records[id] ?: return
        record.webView?.stopLoading()
        record.isLoading = false
        emit()
    }

    fun retry(tabId: String) {
        val record = records[tabId] ?: return
        val url = record.url
        // Always rebuild the WebView on retry: it recovers from a dead renderer
        // as well as from a stuck network/loading state on the old instance.
        destroyWebView(record)
        record.error = null
        record.isLoading = false
        record.progress = 0
        if (url.isBlank()) {
            emit()
        } else {
            loadUrl(record, url)
        }
    }

    // -------------------------------------------------------------- session

    fun restore(tabs: List<BrowserSessionTab>, activeIndex: Int) {
        records.values.toList().forEach { destroyWebView(it) }
        records.clear()
        webViewToTab.clear()
        tabs.forEach { tab ->
            if (tab.url.isNotBlank()) {
                val record = TabRecord(
                    id = UUID.randomUUID().toString(),
                    url = tab.url,
                    title = tab.title,
                    groupId = tab.groupId,
                    groupName = tab.groupName,
                    groupColor = tab.groupColor,
                )
                records[record.id] = record
            }
        }
        if (records.isEmpty()) {
            newTab(select = true)
            return
        }
        val ordered = records.keys.toList()
        val targetIndex = activeIndex.coerceIn(0, ordered.lastIndex)
        activeTabId = ordered[targetIndex]
        emit()
        selectTab(ordered[targetIndex])
    }

    fun ensureInitialTab() {
        if (records.isEmpty()) newTab(select = true)
    }

    // -------------------------------------------------------------- WebView

    /** Returns the WebView for a tab, creating an idle one if none exists yet. */
    fun obtainWebView(tabId: String): WebView? {
        val record = records[tabId] ?: return null
        return ensureWebView(record)
    }

    private fun armLoadTimeout(record: TabRecord, generation: Int, url: String) {
        record.timeoutRunnable?.let { mainHandler.removeCallbacks(it) }
        val runnable = Runnable {
            if (records[record.id] !== record) return@Runnable
            if (!record.isLoading || record.loadGeneration != generation) return@Runnable
            record.webView?.stopLoading()
            record.isLoading = false
            record.error = PageError(
                type = PageErrorType.Timeout,
                code = -8,
                description = "Navigation timed out after ${LOAD_TIMEOUT_MS / 1000}s",
                url = url,
            )
            emit()
        }
        record.timeoutRunnable = runnable
        mainHandler.postDelayed(runnable, LOAD_TIMEOUT_MS)
    }

    private fun ensureWebView(record: TabRecord): WebView? {
        record.webView?.let { return it }
        val webView = WebView(webViewThemeContext())
        configure(webView)
        webView.webViewClient = PectinWebViewClient(this)
        webView.webChromeClient = PectinWebChromeClient(this)
        webViewToTab[webView] = record.id
        record.webView = webView
        return webView
    }

    /**
     * WebView derives `prefers-color-scheme` from the theme attribute
     * `isLightTheme`, not from `uiMode` alone. Application contexts fall back
     * to the platform light theme, so wrap the application context with a
     * platform dark/light theme matching the current night mode.
     */
    private fun webViewThemeContext(): Context {
        val night = (appContext.resources.configuration.uiMode and
            Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val theme = if (night) {
            android.R.style.Theme_DeviceDefault_NoActionBar
        } else {
            android.R.style.Theme_DeviceDefault_Light_NoActionBar
        }
        return ContextThemeWrapper(appContext, theme)
    }

    private fun configure(webView: WebView) {
        if (!webViewDebugEnabled) {
            val debuggable =
                appContext.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
            WebView.setWebContentsDebuggingEnabled(debuggable)
            webViewDebugEnabled = true
        }
        val userAgent = buildUserAgent()
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            loadsImagesAutomatically = true
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            mediaPlaybackRequiresUserGesture = true
            javaScriptCanOpenWindowsAutomatically = true
            setSupportMultipleWindows(true)
            useWideViewPort = true
            loadWithOverviewMode = true
            builtInZoomControls = true
            displayZoomControls = false
            setSupportZoom(true)
            allowFileAccess = true
            allowContentAccess = true
            safeBrowsingEnabled = true
            textZoom = 100
            userAgentString = userAgent
        }
        applyForceDark(webView)
        installPrivacyDocumentScript(webView)
        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true)
        webView.setDownloadListener { url, userAgent, contentDisposition, mimeType, contentLength ->
            val request = DownloadRequest(
                url = url,
                userAgent = userAgent,
                contentDisposition = contentDisposition,
                mimeType = mimeType,
                contentLength = contentLength,
                sourceUrl = webView.url,
            )
            val handler = onDownloadRequested
            if (handler != null) {
                handler(request)
            } else {
                openExternalUrl(url)
            }
        }
    }

    /**
     * WebView's reduced UA reports `Android 10; K` regardless of the real
     * device version. Restore the actual Android release and model while
     * keeping the rest of Chromium's client hints-friendly UA intact.
     */
    fun setPrivacySignals(gpc: Boolean, dnt: Boolean) {
        gpcEnabled = gpc
        dntEnabled = dnt
        records.values.forEach { record ->
            record.webView?.let { webView ->
                installPrivacyDocumentScript(webView)
                injectPrivacySignals(webView)
            }
        }
    }

    private fun privacyHeaders(): Map<String, String> = buildMap {
        if (gpcEnabled) put("Sec-GPC", "1")
        if (dntEnabled) put("DNT", "1")
    }

    private fun installPrivacyDocumentScript(webView: WebView) {
        privacyScriptHandlers.remove(webView)?.remove()
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) return
        runCatching {
            WebViewCompat.addDocumentStartJavaScript(
                webView,
                buildPrivacyScript(),
                setOf("*"),
            )
        }.getOrNull()?.let { privacyScriptHandlers[webView] = it }
    }

    private fun injectPrivacySignals(webView: WebView) {
        webView.evaluateJavascript(buildPrivacyScript(), null)
    }

    private fun buildPrivacyScript(): String {
        val gpc = if (gpcEnabled) "true" else "false"
        val dnt = if (dntEnabled) "true" else "false"
        return """
            (function(){
              var gpc=$gpc;
              var dnt=$dnt;
              window.__pectinPrivacyScript = 1;
              try { Object.defineProperty(Navigator.prototype, 'globalPrivacyControl', {get:function(){return gpc;}, configurable:true}); } catch (e) {}
              try { Object.defineProperty(Navigator.prototype, 'doNotTrack', {get:function(){return dnt ? '1' : '0';}, configurable:true}); } catch (e) {}
              try { Object.defineProperty(navigator, 'globalPrivacyControl', {value:gpc, configurable:true}); } catch (e) {}
              try { Object.defineProperty(navigator, 'doNotTrack', {value:dnt ? '1' : '0', configurable:true}); } catch (e) {}
              if (gpc || dnt) {
                if (window.fetch) {
                  var originalFetch = window.fetch;
                  window.fetch = function(input, init) {
                    init = init || {};
                    try {
                      var headers = new Headers(init.headers || {});
                      if (gpc) headers.set('Sec-GPC', '1');
                      if (dnt) headers.set('DNT', '1');
                      init.headers = headers;
                    } catch (e) {}
                    return originalFetch(input, init);
                  };
                }
                var originalOpen = XMLHttpRequest.prototype.open;
                var originalSend = XMLHttpRequest.prototype.send;
                XMLHttpRequest.prototype.open = function() {
                  this.__pectinGpc = gpc;
                  this.__pectinDnt = dnt;
                  return originalOpen.apply(this, arguments);
                };
                XMLHttpRequest.prototype.send = function() {
                  try {
                    if (this.__pectinGpc) this.setRequestHeader('Sec-GPC', '1');
                    if (this.__pectinDnt) this.setRequestHeader('DNT', '1');
                  } catch (e) {}
                  return originalSend.apply(this, arguments);
                };
              }
            })();
        """.trimIndent()
    }

    fun clearSiteData() {
        CookieManager.getInstance().removeAllCookies(null)
        CookieManager.getInstance().flush()
        WebStorage.getInstance().deleteAllData()
        WebViewDatabase.getInstance(appContext).clearFormData()
        WebViewDatabase.getInstance(appContext).clearHttpAuthUsernamePassword()
        records.values.forEach { record ->
            record.webView?.clearCache(true)
            record.webView?.clearFormData()
            record.webView?.clearHistory()
        }
    }

    fun setAdBlockEnabled(enabled: Boolean) {
        adBlockEnabled = enabled
    }

    fun setForceDarkEnabled(enabled: Boolean) {
        forceDarkEnabled = enabled
        records.values.forEach { record -> record.webView?.let(::applyForceDark) }
    }

    private fun applyForceDark(webView: WebView) {
        val settings = webView.settings
        if (WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING)) {
            WebSettingsCompat.setAlgorithmicDarkeningAllowed(settings, forceDarkEnabled)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            @Suppress("DEPRECATION")
            settings.forceDark = if (forceDarkEnabled) {
                WebSettings.FORCE_DARK_ON
            } else {
                WebSettings.FORCE_DARK_OFF
            }
        }
    }

    fun extractReader(tabId: String, onResult: (ReaderContent?) -> Unit) {
        val record = records[tabId] ?: return onResult(null)
        val webView = ensureWebView(record) ?: return onResult(null)
        webView.evaluateJavascript(READER_SCRIPT) { raw ->
            val content = runCatching {
                val json = org.json.JSONTokener(raw).nextValue() as? String ?: return@runCatching null
                val obj = org.json.JSONObject(json)
                ReaderContent(
                    title = obj.optString("title"),
                    text = obj.optString("text"),
                    url = obj.optString("url"),
                ).takeIf { it.text.isNotBlank() }
            }.getOrNull()
            onResult(content)
        }
    }

    fun setDesktopMode(tabId: String, enabled: Boolean) {
        val record = records[tabId] ?: return
        val webView = ensureWebView(record) ?: return
        record.desktopMode = enabled
        webView.settings.apply {
            userAgentString = userAgentFor(record.url, enabled)
            useWideViewPort = true
            loadWithOverviewMode = true
        }
        webView.reload()
    }

    private fun applySiteDesktopMode(webView: WebView, record: TabRecord, url: String) {
        val host = Uri.parse(url).host
        val desktop = if (host != null) {
            siteDesktopModeProvider?.invoke(host) ?: record.desktopMode
        } else {
            record.desktopMode
        }
        record.desktopMode = desktop
        webView.settings.userAgentString = userAgentFor(url, desktop)
    }

    fun setCustomUserAgent(value: String?) {
        customUserAgent = value?.trim()?.takeIf { it.isNotEmpty() }
        records.values.forEach { record ->
            record.webView?.settings?.userAgentString = userAgentFor(record.url, record.desktopMode)
        }
    }

    private fun buildUserAgent(): String = customUserAgent ?: defaultUserAgent()

    private fun userAgentFor(url: String, desktop: Boolean): String {
        if (desktop) return DESKTOP_USER_AGENT
        val host = runCatching { Uri.parse(url).host }.getOrNull()
        return host?.let { siteUserAgentProvider?.invoke(it) } ?: buildUserAgent()
    }

    /** Current UA for this process, custom override or real-device default. */
    fun currentUserAgent(): String = buildUserAgent()

    /** The real-device default, independent of the user's custom override. */
    fun defaultUserAgent(): String {
        val default = WebSettings.getDefaultUserAgent(appContext)
        val version = Build.VERSION.RELEASE.takeIf { it.isNotBlank() }
            ?: Build.VERSION.SDK_INT.toString()
        val model = Build.MODEL.takeIf { it.isNotBlank() } ?: "Android"
        val real = default
            .replace("Android 10; K", "Android $version; $model")
            .replace(Regex("""Android 10\b"""), "Android $version")
        return "$real Pectin/1.3.0"
    }

    internal fun handleFileChooser(
        view: WebView,
        callback: ValueCallback<Array<android.net.Uri>>,
        params: WebChromeClient.FileChooserParams,
    ): Boolean = fileChooserHandler?.invoke(view, callback, params) ?: false

    internal fun handlePermissionRequest(request: PermissionRequest): Boolean =
        permissionRequestHandler?.invoke(request) ?: false

    internal fun handleJsDialog(view: WebView, request: JsDialogRequest): Boolean =
        jsDialogHandler?.invoke(view, request) ?: false

    internal fun handleShowCustomView(view: View, callback: WebChromeClient.CustomViewCallback) {
        showCustomViewHandler?.invoke(view, callback)
    }

    internal fun handleHideCustomView() {
        hideCustomViewHandler?.invoke()
    }

    internal fun createWindowWebView(): WebView? {
        val id = newTab(select = true)
        return records[id]?.let { ensureWebView(it) }
    }

    private fun destroyWebView(record: TabRecord) {
        val webView = record.webView ?: return
        record.webView = null
        webViewToTab.remove(webView)
        privacyScriptHandlers.remove(webView)?.let { handler -> runCatching { handler.remove() } }
        runCatching { (webView.parent as? android.view.ViewGroup)?.removeView(webView) }
        runCatching { webView.stopLoading() }
        runCatching { webView.webViewClient = WebViewClient() }
        runCatching { webView.webChromeClient = null }
        runCatching { webView.destroy() }
    }

    // ------------------------------------------------------------ callbacks

    internal fun interceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
        if (request.isForMainFrame) return null
        val record = recordFor(view)
        val host = record?.url?.let { Uri.parse(it).host }
        // Google's sign-in flow is fragile; keep its own pages unfiltered.
        if (host == "accounts.google.com" || host == "accounts.youtube.com" || host == "myaccount.google.com") {
            return null
        }
        val enabled = host?.let { siteAdBlockProvider?.invoke(it) } ?: adBlockEnabled
        if (!enabled) return null
        val filter = requestFilter ?: return null
        val url = request.url?.toString() ?: return null
        if (!filter.shouldBlock(url)) return null
        return WebResourceResponse(
            "text/plain",
            "utf-8",
            204,
            "No Content",
            emptyMap(),
            ByteArrayInputStream(ByteArray(0)),
        )
    }

    private fun injectCosmeticFilters(webView: WebView, url: String) {
        if (!adBlockEnabled) return
        val css = requestFilter?.cosmeticCss(url).orEmpty()
        if (css.isBlank()) return
        val quoted = org.json.JSONObject.quote(css)
        val script = """
            (function(){
              var id='pectin-adblock';
              var style=document.getElementById(id);
              if(!style){
                style=document.createElement('style');
                style.id=id;
                (document.head||document.documentElement).appendChild(style);
              }
              style.textContent=$quoted;
            })();
        """.trimIndent()
        webView.evaluateJavascript(script, null)
    }

    internal fun onPageStarted(webView: WebView, url: String) {
        val record = recordFor(webView) ?: return
        injectPrivacySignals(webView)
        record.url = url
        record.error = null
        record.progress = 0
        record.isLoading = true
        emit()
    }

    internal fun onPageFinished(webView: WebView, url: String) {
        val record = recordFor(webView) ?: return
        record.timeoutRunnable?.let { mainHandler.removeCallbacks(it) }
        record.timeoutRunnable = null
        record.url = webView.url?.takeIf { it.isNotBlank() } ?: url
        if (record.error == null) {
            record.title = webView.title.orEmpty()
        }
        injectPrivacySignals(webView)
        injectCosmeticFilters(webView, record.url)
        record.canGoBack = webView.canGoBack()
        record.canGoForward = webView.canGoForward()
        record.progress = 100
        record.isLoading = false
        emit()
    }

    internal fun onProgressChanged(webView: WebView, progress: Int) {
        val record = recordFor(webView) ?: return
        record.progress = progress.coerceIn(0, 100)
        if (record.progress >= 100) record.isLoading = false
        emit()
    }

    internal fun onTitleReceived(webView: WebView, title: String) {
        val record = recordFor(webView) ?: return
        if (record.error != null) return
        record.title = title
        emit()
    }

    internal fun onHistoryChanged(webView: WebView) {
        val record = recordFor(webView) ?: return
        record.canGoBack = webView.canGoBack()
        record.canGoForward = webView.canGoForward()
        emit()
    }

    internal fun onWebResourceError(
        webView: WebView,
        url: String,
        code: Int,
        description: String,
    ) {
        val record = recordFor(webView) ?: return
        val error = PageErrorMapper.fromWebResource(code, description, url)
        record.error = error
        record.title = Uri.parse(url).host ?: record.title
        record.isLoading = false
        emit()
        if (error.type == PageErrorType.Offline) {
            disambiguateOfflineError(record, error)
        }
    }

    internal fun onHttpError(
        webView: WebView,
        url: String,
        statusCode: Int,
        description: String,
    ) {
        val record = recordFor(webView) ?: return
        record.error = PageErrorMapper.fromHttpStatus(statusCode, description, url)
        record.title = Uri.parse(url).host ?: record.title
        record.isLoading = false
        emit()
    }

    internal fun onSslError(
        webView: WebView,
        url: String,
        primaryError: Int,
    ) {
        val record = recordFor(webView) ?: return
        record.error = PageErrorMapper.fromSsl(primaryError, url)
        record.title = Uri.parse(url).host ?: record.title
        record.isLoading = false
        emit()
    }

    internal fun onRendererGone(webView: WebView, didCrash: Boolean) {
        val record = recordFor(webView) ?: return
        record.error = PageErrorMapper.fromRenderer(didCrash, record.url)
        record.title = Uri.parse(record.url).host ?: record.title
        record.isLoading = false
        emit()
    }

    internal fun shouldOverrideUrlLoading(webView: WebView, url: String): Boolean {
        return when {
            url.startsWith("http://", ignoreCase = true) ||
                url.startsWith("https://", ignoreCase = true) -> false

            url.startsWith("intent:", ignoreCase = true) -> openIntentUrl(url)

            url.startsWith("about:", ignoreCase = true) ||
                url.startsWith("data:", ignoreCase = true) ||
                url.startsWith("blob:", ignoreCase = true) ||
                url.startsWith("javascript:", ignoreCase = true) -> false

            else -> openExternalUrl(url)
        }
    }

    private fun openIntentUrl(url: String): Boolean = try {
        val intent = Intent.parseUri(url, Intent.URI_INTENT_SCHEME)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        appContext.startActivity(intent)
        true
    } catch (e: ActivityNotFoundException) {
        false
    } catch (e: Exception) {
        false
    }

    private fun openExternalUrl(url: String): Boolean = try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        appContext.startActivity(intent)
        true
    } catch (e: ActivityNotFoundException) {
        false
    } catch (e: Exception) {
        false
    }

    /**
     * WebView reports DNS failures as generic connection errors (code -6,
     * ERR_CONNECTION_CLOSED). If the device has a validated network but the host
     * does not resolve, upgrade the error to the DNS-specific page.
     */
    private fun disambiguateOfflineError(record: TabRecord, error: PageError) {
        val host = Uri.parse(error.url).host ?: return
        ioScope.launch {
            val manager = appContext.getSystemService(ConnectivityManager::class.java) ?: return@launch
            val network = manager.activeNetwork ?: return@launch
            val capabilities = manager.getNetworkCapabilities(network) ?: return@launch
            if (!capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
                return@launch
            }
            val resolves = try {
                InetAddress.getByName(host)
                true
            } catch (e: Exception) {
                false
            }
            if (!resolves) {
                withContext(Dispatchers.Main) {
                    if (record.error?.url == error.url && record.error?.type == PageErrorType.Offline) {
                        record.error = error.copy(type = PageErrorType.Dns)
                        emit()
                    }
                }
            }
        }
    }

    private fun recordFor(webView: WebView): TabRecord? {
        val tabId = webViewToTab[webView] ?: return null
        return records[tabId]
    }

    // --------------------------------------------------------------- memory

    fun onTrimMemory(level: Int) {
        if (records.isEmpty()) return
        val activeId = activeTabId
        val background = records.values.filter { it.id != activeId && it.webView != null }
        when {
            level >= ComponentCallbacks2.TRIM_MEMORY_COMPLETE -> {
                background.forEach { destroyWebView(it) }
                emit()
            }

            level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW -> {
                // Keep at most 6 WebViews in total, including the active one.
                val retainBackground = MAX_RETAINED_WEBVIEWS - 1
                background.dropLast(retainBackground).forEach { destroyWebView(it) }
                emit()
            }
        }
    }

    fun pauseAll() {
        records.values.forEach { record -> runCatching { record.webView?.onPause() } }
    }

    fun resumeAll() {
        records.values.forEach { record -> runCatching { record.webView?.onResume() } }
    }

    fun destroyAll() {
        records.values.toList().forEach { record -> runCatching { destroyWebView(record) } }
        records.clear()
        webViewToTab.clear()
        activeTabId = null
        _state.value = BrowserUiState()
    }

    private fun emit() {
        val tabs = records.values.map { record ->
            BrowserTabState(
                id = record.id,
                url = record.url,
                title = record.title,
                progress = record.progress,
                isLoading = record.isLoading,
                canGoBack = record.canGoBack,
                canGoForward = record.canGoForward,
                hasPage = record.hasPage,
                error = record.error,
                groupId = record.groupId,
                groupName = record.groupName,
                groupColor = record.groupColor,
            )
        }
        _state.value = BrowserUiState(
            tabs = tabs,
            activeTabId = activeTabId?.takeIf { records.containsKey(it) },
        )
    }

    private class TabRecord(
        val id: String,
        var url: String = "",
        var title: String = "",
        var progress: Int = 0,
        var isLoading: Boolean = false,
        var canGoBack: Boolean = false,
        var canGoForward: Boolean = false,
        var error: PageError? = null,
        var webView: WebView? = null,
        var loadGeneration: Int = 0,
        var timeoutRunnable: Runnable? = null,
        var desktopMode: Boolean = false,
        var groupId: String? = null,
        var groupName: String? = null,
        var groupColor: Int = 0,
    ) {
        val hasPage: Boolean get() = url.isNotBlank()
    }

    private companion object {
        const val MAX_RETAINED_WEBVIEWS = 6
        val READER_SCRIPT = """
            (function(){
              var article = document.querySelector('article') || document.querySelector('main') || document.body;
              if(!article) return null;
              var h1 = document.querySelector('h1');
              var title = (h1 && h1.innerText) || document.title || '';
              var clone = article.cloneNode(true);
              var drop = ['script','style','noscript','nav','header','footer','aside','form','button','iframe','svg'];
              for (var i=0;i<drop.length;i++) {
                var nodes = clone.querySelectorAll(drop[i]);
                for (var j=0;j<nodes.length;j++) nodes[j].remove();
              }
              var html = clone.innerHTML.replace(
                /<(br|\/p|\/div|\/section|\/article|\/h[1-6]|\/li|\/blockquote|\/pre)[^>]*>/gi,
                '\n'
              );
              var tmp = document.createElement('div');
              tmp.innerHTML = html;
              var text = (tmp.textContent || '').replace(/[ \t]+\n/g, '\n').replace(/\n{3,}/g, '\n\n').trim();
              if (text.length < 40) return null;
              return JSON.stringify({title:String(title).trim(), text:text.slice(0,120000), url:location.href});
            })();
        """.trimIndent()

        const val DESKTOP_USER_AGENT =
            "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 " +
                "(KHTML, like Gecko) Chrome/158.0.0.0 Safari/537.36"
        const val LOAD_TIMEOUT_MS = 25_000L
    }
}
