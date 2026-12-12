package dev.pectin.browser.ui

import android.app.Activity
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import dev.pectin.browser.SettingsActivity
import dev.pectin.browser.ui.browser.BrowserScreen
import dev.pectin.browser.ui.browser.BrowserViewModel
import dev.pectin.browser.ui.components.TabsSheet
import dev.pectin.browser.ui.library.LibraryRoute
import dev.pectin.browser.ui.newtab.NewTabScreen
import dev.pectin.core.data.settings.BrowserSettings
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
    var bookmarkUrl by rememberSaveable { mutableStateOf<String?>(null) }
    var bookmarkTitle by rememberSaveable { mutableStateOf("") }
    val bookmarks by app.libraryRepository.bookmarks.collectAsStateWithLifecycle()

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
        )
    } else {
        BrowserScreen(
            tab = active,
            tabCount = tabCount,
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
            onBookmarkClick = {
                val existing = bookmarks.firstOrNull { it.url == active.url }
                if (existing != null) {
                    scope.launch { app.libraryRepository.removeBookmark(existing.id) }
                } else {
                    bookmarkUrl = active.url
                    bookmarkTitle = active.title.ifBlank { active.url }
                }
            },
            webViewProvider = { tabId ->
                app.browserEngine.obtainWebView(tabId) ?: android.webkit.WebView(app)
            },
        )
    }

    if (showMore) {
        ModalBottomSheet(onDismissRequest = { showMore = false }) {
            Column(modifier = Modifier.fillMaxWidth()) {
                ListItem(
                    headlineContent = { Text(t("New tab")) },
                    modifier = Modifier.clickable {
                        viewModel.newTab()
                        showMore = false
                    },
                )
                ListItem(
                    headlineContent = { Text(t("Tabs")) },
                    modifier = Modifier.clickable {
                        showTabs = true
                        showMore = false
                    },
                )
                ListItem(
                    headlineContent = { Text(t("Bookmarks")) },
                    modifier = Modifier.clickable {
                        libraryLauncher.launch(LibraryActivity.intent(context, LibraryRoute.Bookmarks))
                        showMore = false
                    },
                )
                ListItem(
                    headlineContent = { Text(t("History")) },
                    modifier = Modifier.clickable {
                        libraryLauncher.launch(LibraryActivity.intent(context, LibraryRoute.History))
                        showMore = false
                    },
                )
                ListItem(
                    headlineContent = { Text(t("Downloads")) },
                    modifier = Modifier.clickable {
                        libraryLauncher.launch(LibraryActivity.intent(context, LibraryRoute.Downloads))
                        showMore = false
                    },
                )
                ListItem(
                    headlineContent = { Text(t("Settings")) },
                    modifier = Modifier.clickable {
                        context.startActivity(Intent(context, SettingsActivity::class.java))
                        showMore = false
                    },
                )
            }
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
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val url = bookmarkUrl
                        if (url != null) {
                            scope.launch {
                                app.libraryRepository.addBookmark(url, bookmarkTitle)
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
