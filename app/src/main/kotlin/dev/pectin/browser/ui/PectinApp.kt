package dev.pectin.browser.ui

import android.app.Activity
import androidx.core.content.ContextCompat
import androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions
import android.webkit.PermissionRequest
import android.content.pm.PackageManager
import android.Manifest
import android.print.PrintAttributes
import android.print.PrintManager
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.viewinterop.AndroidView
import android.widget.FrameLayout
import android.webkit.WebChromeClient
import android.webkit.ValueCallback
import android.view.ViewGroup
import android.view.View
import android.net.Uri
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import dev.pectin.core.browser.ReaderContent
import androidx.compose.ui.unit.sp
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.pectin.browser.LibraryActivity
import dev.pectin.browser.i18n.t
import dev.pectin.browser.PectinApplication
import dev.pectin.browser.download.DownloadSafety
import dev.pectin.browser.download.DownloadService
import dev.pectin.core.browser.DownloadRequest
import dev.pectin.browser.SettingsActivity
import dev.pectin.browser.ui.browser.BrowserScreen
import dev.pectin.browser.ui.browser.BrowserViewModel
import dev.pectin.browser.ui.components.MoreSheetContent
import dev.pectin.core.browser.JsDialogRequest
import dev.pectin.browser.ui.components.TabsSheet
import dev.pectin.browser.ui.library.LibraryRoute
import dev.pectin.browser.ui.newtab.NewTabScreen
import dev.pectin.core.data.settings.BrowserSettings
import dev.pectin.core.data.settings.SiteSettings
import dev.pectin.core.designsystem.component.PectinMark
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
@Composable
fun PectinApp(
    initialUrl: String? = null,
    onInitialUrlConsumed: () -> Unit = {},
) {
    val app = LocalContext.current.applicationContext as PectinApplication
    val context = LocalContext.current
    val viewModel: BrowserViewModel = viewModel(factory = BrowserViewModel.factory(app))
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val restored by viewModel.restored.collectAsStateWithLifecycle()
    val settings by app.settingsRepository.settings.collectAsStateWithLifecycle(
        initialValue = BrowserSettings(),
    )
    val scope = rememberCoroutineScope()
    var showTabs by rememberSaveable { mutableStateOf(false) }
    var showMore by rememberSaveable { mutableStateOf(false) }
    val shareTitle = t("Share link")
    var bookmarkUrl by rememberSaveable { mutableStateOf<String?>(null) }
    var bookmarkTitle by rememberSaveable { mutableStateOf("") }
    var bookmarkFolderId by rememberSaveable { mutableStateOf<Long?>(null) }
    var bookmarkFolderMenu by remember { mutableStateOf(false) }
    val bookmarks by app.libraryRepository.bookmarks.collectAsStateWithLifecycle()
    val bookmarkFolders by app.libraryRepository.folders.collectAsStateWithLifecycle()
    var pendingFileCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
    var fullscreenView by remember { mutableStateOf<View?>(null) }
    var fullscreenCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }
    var permissionRequest by remember { mutableStateOf<PermissionRequest?>(null) }
    var executableDownload by remember { mutableStateOf<DownloadRequest?>(null) }
    val jsDialogs = remember { mutableStateListOf<JsDialogRequest>() }
    var readerContent by remember { mutableStateOf<ReaderContent?>(null) }

    // AOSP Settings-style navigation: destinations are real Activities, so the
    // system owns the cross-activity predictive-back animation. This activity
    // result only carries a bookmark/history URL back to the browser.
    val libraryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.getStringExtra(LibraryActivity.EXTRA_OPEN_URL)?.let { url ->
                viewModel.navigate(url)
            }
        }
    }

    val filePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val callback = pendingFileCallback
        pendingFileCallback = null
        if (callback == null) return@rememberLauncherForActivityResult
        if (result.resultCode != Activity.RESULT_OK) {
            callback.onReceiveValue(null)
            return@rememberLauncherForActivityResult
        }
        val data = result.data
        val clip = data?.clipData
        val uris: Array<Uri>? = when {
            clip != null -> Array(clip.itemCount) { index -> clip.getItemAt(index).uri }
            data?.data != null -> arrayOf(data.data!!)
            else -> null
        }
        callback.onReceiveValue(uris)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        val request = permissionRequest
        permissionRequest = null
        if (request == null) return@rememberLauncherForActivityResult
        if (grants.values.all { it }) {
            request.grant(request.resources)
        } else {
            request.deny()
        }
    }

    fun permissionsFor(resources: Array<String>): Array<String> {
        val result = mutableListOf<String>()
        if (resources.contains(PermissionRequest.RESOURCE_VIDEO_CAPTURE)) {
            result += Manifest.permission.CAMERA
        }
        if (resources.contains(PermissionRequest.RESOURCE_AUDIO_CAPTURE)) {
            result += Manifest.permission.RECORD_AUDIO
        }
        return result.toTypedArray()
    }

    DisposableEffect(Unit) {
        app.downloadRequestHandler = { request ->
            if (DownloadSafety.isExecutable(request)) {
                executableDownload = request
            } else {
                DownloadService.enqueue(context, request)
            }
        }
        app.browserEngine.permissionRequestHandler = { request ->
            permissionRequest?.deny()
            permissionRequest = request
            true
        }
        app.browserEngine.fileChooserHandler = { _, callback, params ->
            pendingFileCallback?.onReceiveValue(null)
            pendingFileCallback = callback
            val launched = runCatching { filePicker.launch(params.createIntent()) }.isSuccess
            if (!launched) {
                pendingFileCallback = null
                callback.onReceiveValue(null)
            }
            launched
        }
        app.browserEngine.showCustomViewHandler = { view, cb ->
            (view.parent as? ViewGroup)?.removeView(view)
            fullscreenView = view
            fullscreenCallback = cb
        }
        app.browserEngine.hideCustomViewHandler = {
            (fullscreenView?.parent as? ViewGroup)?.removeView(fullscreenView)
            fullscreenView = null
            fullscreenCallback = null
        }
        onDispose {
            app.downloadRequestHandler = null
            app.browserEngine.permissionRequestHandler = null
            permissionRequest?.deny()
            permissionRequest = null
            app.browserEngine.fileChooserHandler = null
            app.browserEngine.showCustomViewHandler = null
            app.browserEngine.hideCustomViewHandler = null
            pendingFileCallback?.onReceiveValue(null)
            pendingFileCallback = null
            (fullscreenView?.parent as? ViewGroup)?.removeView(fullscreenView)
            fullscreenView = null
            fullscreenCallback = null
        }
    }

    DisposableEffect(Unit) {
        app.browserEngine.jsDialogHandler = { _, request ->
            jsDialogs.add(request)
            true
        }
        onDispose {
            app.browserEngine.jsDialogHandler = null
            jsDialogs.forEach { it.result.cancel() }
            jsDialogs.clear()
        }
    }

    LaunchedEffect(settings.siteSettings) {
        app.browserEngine.siteDesktopModeProvider = { host ->
            settings.siteSettings[host]?.desktopMode == true
        }
    }

    LaunchedEffect(settings.gpcEnabled, settings.dntEnabled) {
        app.browserEngine.setPrivacySignals(settings.gpcEnabled, settings.dntEnabled)
    }

    LaunchedEffect(settings.forceDarkEnabled) {
        app.browserEngine.setForceDarkEnabled(settings.forceDarkEnabled)
    }

    LaunchedEffect(settings.adBlockEnabled) {
        app.browserEngine.setAdBlockEnabled(settings.adBlockEnabled)
    }

    LaunchedEffect(settings.customUserAgent) {
        app.browserEngine.setCustomUserAgent(settings.customUserAgent)
    }

    LaunchedEffect(initialUrl, restored) {
        if (restored && initialUrl != null) {
            viewModel.openExternalUrl(initialUrl)
            onInitialUrlConsumed()
        }
    }

    if (!restored) {
        PectinSplash()
        return
    }

    val active = uiState.activeTab
    val tabCount = uiState.tabs.size.coerceAtLeast(1)

    if (active == null || !active.hasPage) {
        NewTabScreen(
            quickDialEnabled = settings.quickDialEnabled,
            quickDialSites = settings.quickDialSites,
            onAddQuickDialSite = { site ->
                scope.launch { app.settingsRepository.addQuickDialSite(site) }
            },
            onRemoveQuickDialSite = { url ->
                scope.launch { app.settingsRepository.removeQuickDialSite(url) }
            },
            tabCount = tabCount,
            onNavigate = viewModel::navigate,
            onOpenTabs = { showTabs = true },
            onOpenBookmarks = {
                libraryLauncher.launch(LibraryActivity.intent(context, LibraryRoute.Bookmarks))
            },
            onOpenHistory = {
                libraryLauncher.launch(LibraryActivity.intent(context, LibraryRoute.History))
            },
            onOpenDownloads = {
                libraryLauncher.launch(LibraryActivity.intent(context, LibraryRoute.Downloads))
            },
            onOpenSettings = {
                context.startActivity(Intent(context, SettingsActivity::class.java))
            },
            onMore = { showMore = true },
            suggestionProviderId = settings.suggestionProviderId,
        )
    } else {
        BrowserScreen(
            tab = active,
            tabs = uiState.tabs,
            tabCount = tabCount,
            showTabBar = settings.tabBarEnabled,
            onSelectTab = viewModel::selectTab,
            onCloseTab = viewModel::closeTab,
            swipeTabsEnabled = settings.swipeTabsEnabled,
            suggestionProviderId = settings.suggestionProviderId,
            onPreviousTab = viewModel::selectPreviousTab,
            onNextTab = viewModel::selectNextTab,
            onNavigate = viewModel::navigate,
            onBack = viewModel::goBack,
            onForward = viewModel::goForward,
            onHome = viewModel::showHome,
            onTabs = { showTabs = true },
            onMore = { showMore = true },
            onReload = { viewModel.reload(active.id) },
            onStop = { viewModel.stopLoading(active.id) },
            onRetry = viewModel::retry,
            isBookmarked = bookmarks.any { it.url == active.url },
            floatingToolbar = settings.floatingToolbar,
            safariLayoutEnabled = settings.safariLayoutEnabled,
            collapseAddressBar = settings.collapseAddressBar,
            collapseBottomBar = settings.collapseBottomBar,
            onBookmarkClick = {
                val existing = bookmarks.firstOrNull { it.url == active.url }
                if (existing != null) {
                    scope.launch { app.libraryRepository.removeBookmark(existing.id) }
                } else {
                    bookmarkUrl = active.url
                    bookmarkTitle = active.title.ifBlank { active.url }
                    bookmarkFolderId = null
                }
            },
            webViewProvider = { tabId ->
                app.browserEngine.obtainWebView(tabId) ?: android.webkit.WebView(app)
            },
        )
    }

    if (showMore) {
        ModalBottomSheet(onDismissRequest = { showMore = false }) {
            val activeHost = active?.url?.let { runCatching { Uri.parse(it).host }.getOrNull() }
            MoreSheetContent(
                desktopMode = activeHost?.let { settings.siteSettings[it]?.desktopMode } ?: false,
                desktopSiteAvailable = activeHost != null,
                adBlockOnSite = activeHost?.let { settings.siteSettings[it]?.adBlockEnabled }
                    ?: settings.adBlockEnabled,
                onAdBlockOnSiteChange = { enabled ->
                    val host = activeHost
                    if (host != null) {
                        val updated = settings.siteSettings +
                            (host to (settings.siteSettings[host] ?: SiteSettings()).copy(adBlockEnabled = enabled))
                        app.browserEngine.siteAdBlockProvider = { h ->
                            updated[h]?.adBlockEnabled
                        }
                        scope.launch { app.settingsRepository.setSiteAdBlockEnabled(host, enabled) }
                    }
                },
                onDesktopModeChange = { enabled ->
                    val host = activeHost
                    val tab = active
                    if (host != null && tab != null) {
                        val updated = settings.siteSettings + (host to SiteSettings(desktopMode = enabled))
                        app.browserEngine.siteDesktopModeProvider = { h ->
                            updated[h]?.desktopMode == true
                        }
                        app.browserEngine.setDesktopMode(tab.id, enabled)
                        scope.launch { app.settingsRepository.setSiteDesktopMode(host, enabled) }
                    }
                },
                onNewTab = {
                    viewModel.newTab()
                    showMore = false
                },
                onTabs = {
                    showTabs = true
                    showMore = false
                },
                onBookmarks = {
                    libraryLauncher.launch(LibraryActivity.intent(context, LibraryRoute.Bookmarks))
                    showMore = false
                },
                onHistory = {
                    libraryLauncher.launch(LibraryActivity.intent(context, LibraryRoute.History))
                    showMore = false
                },
                onDownloads = {
                    libraryLauncher.launch(LibraryActivity.intent(context, LibraryRoute.Downloads))
                    showMore = false
                },
                onSettings = {
                    context.startActivity(Intent(context, SettingsActivity::class.java))
                    showMore = false
                },
                onShare = {
                    val url = active?.url?.takeIf { it.isNotBlank() }
                    if (url != null) {
                        val send = Intent(Intent.ACTION_SEND)
                            .setType("text/plain")
                            .putExtra(Intent.EXTRA_TEXT, url)
                        context.startActivity(Intent.createChooser(send, shareTitle))
                    }
                    showMore = false
                },
                onPrint = {
                    val current = active
                    val webView = current?.let { app.browserEngine.obtainWebView(it.id) }
                    if (webView != null) {
                        val printManager = context.getSystemService(PrintManager::class.java)
                        val adapter = webView.createPrintDocumentAdapter("Pectin")
                        printManager.print("Pectin", adapter, PrintAttributes.Builder().build())
                    }
                    showMore = false
                },
                onReader = {
                    active?.let { current ->
                        app.browserEngine.extractReader(current.id) { content ->
                            readerContent = content
                        }
                    }
                    showMore = false
                },
            )
        }
    }

    if (showTabs) {
        TabsSheet(
            tabs = uiState.tabs,
            activeTabId = uiState.activeTabId,
            onDismiss = { showTabs = false },
            onSelect = { tabId ->
                viewModel.selectTab(tabId)
                showTabs = false
            },
            onClose = viewModel::closeTab,
            onNewTab = {
                viewModel.newTab()
                showTabs = false
            },
            onCloseAll = {
                viewModel.closeAllTabs()
                showTabs = false
            },
            onGroupTabs = { tabIds, name, color ->
                app.browserEngine.groupTabs(tabIds, name, color)
            },
            onUngroup = { groupId ->
                app.browserEngine.ungroup(groupId)
            },
        )
    }

    BackHandler(enabled = !showTabs && bookmarkUrl == null && active?.hasPage == true) {
        if (active?.canGoBack == true) {
            viewModel.goBack()
        } else {
            viewModel.showHome()
        }
    }

    if (bookmarkUrl != null) {
        AlertDialog(
            onDismissRequest = { bookmarkUrl = null },
            title = { Text(t("Add bookmark")) },
            text = {
                Column {
                    OutlinedTextField(
                        value = bookmarkTitle,
                        onValueChange = { bookmarkTitle = it },
                        label = { Text(t("Title")) },
                        singleLine = true,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = bookmarkUrl.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    Box {
                        TextButton(onClick = { bookmarkFolderMenu = true }) {
                            val selectedName = bookmarkFolderId
                                ?.let { id -> bookmarkFolders.firstOrNull { it.id == id }?.name }
                                ?: t("No folder")
                            Text("${t("Folder")}: $selectedName")
                        }
                        DropdownMenu(
                            expanded = bookmarkFolderMenu,
                            onDismissRequest = { bookmarkFolderMenu = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text(t("No folder")) },
                                onClick = {
                                    bookmarkFolderId = null
                                    bookmarkFolderMenu = false
                                },
                            )
                            bookmarkFolders.forEach { folder ->
                                DropdownMenuItem(
                                    text = { Text(folder.name) },
                                    onClick = {
                                        bookmarkFolderId = folder.id
                                        bookmarkFolderMenu = false
                                    },
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val url = bookmarkUrl
                        if (url != null) {
                            scope.launch {
                                app.libraryRepository.addBookmark(url, bookmarkTitle, bookmarkFolderId)
                            }
                        }
                        bookmarkUrl = null
                    },
                ) { Text(t("Save")) }
            },
            dismissButton = {
                TextButton(onClick = { bookmarkUrl = null }) { Text(t("Cancel")) }
            },
        )
    }
    val jsDialog = jsDialogs.firstOrNull()
    if (jsDialog != null) {
        var promptValue by remember(jsDialog) { mutableStateOf(jsDialog.defaultValue.orEmpty()) }
        val finish: (Boolean) -> Unit = { confirmed ->
            jsDialogs.remove(jsDialog)
            if (confirmed) {
                if (jsDialog.type == JsDialogRequest.Type.Prompt) {
                    (jsDialog.result as android.webkit.JsPromptResult).confirm(promptValue)
                } else {
                    jsDialog.result.confirm()
                }
            } else {
                jsDialog.result.cancel()
            }
        }
        AlertDialog(
            onDismissRequest = { finish(false) },
            title = {
                Text(jsDialog.host.ifBlank { t("JavaScript") })
            },
            text = {
                Column {
                    Text(jsDialog.message)
                    if (jsDialog.type == JsDialogRequest.Type.Prompt) {
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(
                            value = promptValue,
                            onValueChange = { promptValue = it },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { finish(true) }) { Text(t("OK")) }
            },
            dismissButton = if (jsDialog.type == JsDialogRequest.Type.Alert) {
                null
            } else {
                {
                    TextButton(onClick = { finish(false) }) { Text(t("Cancel")) }
                }
            },
        )
    }

    permissionRequest?.let { request ->
        val host = active?.url?.let { runCatching { Uri.parse(it).host }.getOrNull() }
        AlertDialog(
            onDismissRequest = {
                request.deny()
                permissionRequest = null
            },
            title = { Text(host?.takeIf { it.isNotBlank() } ?: t("Camera and microphone")) },
            text = { Text(t("This site wants to use your camera and microphone.")) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val needed = permissionsFor(request.resources)
                        val missing = needed.filter {
                            ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
                        }
                        permissionRequest = null
                        if (missing.isEmpty()) {
                            request.grant(request.resources)
                        } else {
                            permissionRequest = request
                            permissionLauncher.launch(missing.toTypedArray())
                        }
                    },
                ) { Text(t("Allow")) }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        request.deny()
                        permissionRequest = null
                    },
                ) { Text(t("Deny")) }
            },
        )
    }

    readerContent?.let { reader ->
        BackHandler(enabled = true) { readerContent = null }
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                TopAppBar(
                    title = { Text(t("Reader mode")) },
                    navigationIcon = {
                        IconButton(onClick = { readerContent = null }) {
                            Icon(Icons.Outlined.Close, contentDescription = t("Close"))
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ),
                )
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        start = 22.dp,
                        end = 22.dp,
                        top = 8.dp,
                        bottom = 32.dp,
                    ),
                ) {
                    item {
                        Text(
                            text = reader.title.ifBlank { t("Reader mode") },
                            style = MaterialTheme.typography.headlineMediumEmphasized,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = reader.url,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.height(20.dp))
                        Text(
                            text = reader.text,
                            style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 28.sp),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }

    executableDownload?.let { request ->
        val name = dev.pectin.browser.download.DownloadNaming.from(
            request.url,
            request.contentDisposition,
            request.mimeType,
        ).fileName
        AlertDialog(
            onDismissRequest = { executableDownload = null },
            title = { Text(t("Executable file")) },
            text = {
                Text(t("This file is an executable program. Download with caution.") + "\n\n" + name)
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        DownloadService.enqueue(context, request)
                        executableDownload = null
                    },
                ) { Text(t("Download anyway")) }
            },
            dismissButton = {
                TextButton(onClick = { executableDownload = null }) { Text(t("Cancel")) }
            },
        )
    }

    fullscreenView?.let { view ->
        BackHandler(enabled = true) {
            fullscreenCallback?.onCustomViewHidden()
        }
        AndroidView(
            factory = { context ->
                FrameLayout(context).apply {
                    addView(
                        view,
                        FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.MATCH_PARENT,
                            FrameLayout.LayoutParams.MATCH_PARENT,
                        ),
                    )
                }
            },
            update = { container ->
                if (view.parent !== container) {
                    (view.parent as? ViewGroup)?.removeView(view)
                    container.addView(
                        view,
                        FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.MATCH_PARENT,
                            FrameLayout.LayoutParams.MATCH_PARENT,
                        ),
                    )
                }
            },
            modifier = Modifier.fillMaxSize(),
        )
    }
}


@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PectinSplash() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            PectinMark(size = 96.dp)
            Spacer(Modifier.height(20.dp))
            Text(
                text = "Pectin",
                style = MaterialTheme.typography.headlineLargeEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(24.dp))
            LoadingIndicator(modifier = Modifier.size(32.dp))
        }
    }
}
