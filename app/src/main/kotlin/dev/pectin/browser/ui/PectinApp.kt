package dev.pectin.browser.ui

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.pectin.browser.PectinApplication
import dev.pectin.browser.R
import dev.pectin.browser.ui.browser.BrowserScreen
import dev.pectin.browser.ui.browser.BrowserViewModel
import dev.pectin.browser.ui.components.TabsSheet
import dev.pectin.browser.ui.downloads.DownloadsScreen
import dev.pectin.browser.ui.library.BookmarksScreen
import dev.pectin.browser.ui.library.HistoryScreen
import dev.pectin.browser.ui.library.LibraryRoute
import dev.pectin.browser.ui.newtab.NewTabScreen
import dev.pectin.browser.ui.settings.SettingsScreen
import dev.pectin.core.data.settings.BrowserSettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PectinApp(
    initialUrl: String? = null,
    onInitialUrlConsumed: () -> Unit = {},
) {
    val app = LocalContext.current.applicationContext as PectinApplication
    val viewModel: BrowserViewModel = viewModel(factory = BrowserViewModel.factory(app))
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val restored by viewModel.restored.collectAsStateWithLifecycle()
    val settings by app.settingsRepository.settings.collectAsStateWithLifecycle(
        initialValue = BrowserSettings(),
    )
    val scope = rememberCoroutineScope()
    var showTabs by rememberSaveable { mutableStateOf(false) }
    var libraryRoute by rememberSaveable { mutableStateOf<LibraryRoute?>(null) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var bookmarkUrl by rememberSaveable { mutableStateOf<String?>(null) }
    var bookmarkTitle by rememberSaveable { mutableStateOf("") }
    var backProgress by remember { mutableFloatStateOf(0f) }
    val bookmarks by app.libraryRepository.bookmarks.collectAsStateWithLifecycle()
    val history by app.libraryRepository.history.collectAsStateWithLifecycle()
    val downloads by app.downloadRepository.items.collectAsStateWithLifecycle()

    LaunchedEffect(initialUrl, restored) {
        if (restored && initialUrl != null) {
            libraryRoute = null
            showSettings = false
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
    val backAction: (() -> Unit)? = when {
        showTabs || bookmarkUrl != null -> null
        showSettings -> ({ showSettings = false })
        libraryRoute != null -> ({ libraryRoute = null })
        active?.hasPage == true -> ({
            if (active.canGoBack) viewModel.goBack() else viewModel.showHome()
        })
        else -> null
    }

    PredictiveBackHandler(enabled = backAction != null) { progressFlow ->
        try {
            progressFlow.collect { event -> backProgress = event.progress }
            backAction?.invoke()
        } catch (e: CancellationException) {
            throw e
        } finally {
            backProgress = 0f
        }
    }

    val baseContent: @Composable () -> Unit = {
        if (active == null || !active.hasPage) {
            NewTabScreen(
                quickDialEnabled = settings.quickDialEnabled,
                tabCount = tabCount,
                onNavigate = viewModel::navigate,
                onOpenTabs = { showTabs = true },
                onOpenBookmarks = { libraryRoute = LibraryRoute.Bookmarks },
                onOpenHistory = { libraryRoute = LibraryRoute.History },
                onOpenDownloads = { libraryRoute = LibraryRoute.Downloads },
                onOpenSettings = { showSettings = true },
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
    }

    val overlayContent: (@Composable () -> Unit)? = when {
        showSettings -> {
            {
                SettingsScreen(
                    quickDialEnabled = settings.quickDialEnabled,
                    floatingToolbar = settings.floatingToolbar,
                    restoreLastPage = settings.restoreLastPage,
                    restoreTabs = settings.restoreTabs,
                    onQuickDialEnabledChange = { enabled ->
                        scope.launch { app.settingsRepository.setQuickDialEnabled(enabled) }
                    },
                    onFloatingToolbarChange = { enabled ->
                        scope.launch { app.settingsRepository.setFloatingToolbar(enabled) }
                    },
                    onRestoreLastPageChange = { enabled ->
                        scope.launch { app.settingsRepository.setRestoreLastPage(enabled) }
                    },
                    onRestoreTabsChange = { enabled ->
                        scope.launch { app.settingsRepository.setRestoreTabs(enabled) }
                    },
                    onBack = { showSettings = false },
                )
            }
        }

        libraryRoute == LibraryRoute.Bookmarks -> {
            {
                BookmarksScreen(
                    repository = app.libraryRepository,
                    bookmarks = bookmarks,
                    onBack = { libraryRoute = null },
                    onOpen = { url ->
                        libraryRoute = null
                        viewModel.navigate(url)
                    },
                )
            }
        }

        libraryRoute == LibraryRoute.History -> {
            {
                HistoryScreen(
                    repository = app.libraryRepository,
                    history = history,
                    onBack = { libraryRoute = null },
                    onOpen = { url ->
                        libraryRoute = null
                        viewModel.navigate(url)
                    },
                )
            }
        }

        libraryRoute == LibraryRoute.Downloads -> {
            {
                DownloadsScreen(
                    repository = app.downloadRepository,
                    items = downloads,
                    onBack = { libraryRoute = null },
                )
            }
        }

        else -> null
    }

    // AOSP-style predictive back: the overlay slides right and scales down
    // while the underlying page grows from 94% to full size. NTP itself leaves
    // back handling to the system so the Activity exit animation stays native.
    Box(Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = backProgress
                    if (overlayContent == null) {
                        scaleX = 1f - p * 0.06f
                        scaleY = 1f - p * 0.06f
                        translationX = p * 120.dp.toPx()
                        alpha = 1f - p * 0.10f
                    } else {
                        val s = 0.94f + p * 0.06f
                        scaleX = s
                        scaleY = s
                    }
                },
        ) {
            baseContent()
        }

        if (overlayContent != null) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.22f * backProgress)),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val p = backProgress
                        translationX = p * 120.dp.toPx()
                        val s = 1f - p * 0.06f
                        scaleX = s
                        scaleY = s
                        alpha = 1f - p * 0.08f
                    }
                    .clip(RoundedCornerShape((backProgress * 28f).dp)),
            ) {
                overlayContent()
            }
        }
    }

    if (showTabs && libraryRoute == null && !showSettings) {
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


    if (bookmarkUrl != null) {
        AlertDialog(
            onDismissRequest = { bookmarkUrl = null },
            title = { Text("Add bookmark") },
            text = {
                Column {
                    OutlinedTextField(
                        value = bookmarkTitle,
                        onValueChange = { bookmarkTitle = it },
                        label = { Text("Title") },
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
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { bookmarkUrl = null }) { Text("Cancel") }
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
            Image(
                painter = painterResource(R.drawable.ic_splash_mark),
                contentDescription = "Pectin",
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(96.dp),
            )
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
