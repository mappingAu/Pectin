package dev.pectin.browser.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import dev.pectin.browser.PectinApplication
import dev.pectin.browser.ui.browser.BrowserScreen
import dev.pectin.browser.ui.browser.BrowserViewModel
import dev.pectin.browser.ui.components.TabsSheet
import dev.pectin.browser.ui.newtab.NewTabScreen
import dev.pectin.core.data.settings.BrowserSettings
import dev.pectin.core.designsystem.component.MorphingMark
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
    var markExpanded by rememberSaveable { mutableStateOf(false) }
    var showTabs by rememberSaveable { mutableStateOf(false) }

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
            onQuickDialEnabledChange = { enabled ->
                scope.launch { app.settingsRepository.setQuickDialEnabled(enabled) }
            },
            markExpanded = markExpanded,
            onToggleMark = { markExpanded = !markExpanded },
            tabCount = tabCount,
            onNavigate = viewModel::navigate,
            onOpenTabs = { showTabs = true },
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
            webViewProvider = { tabId ->
                app.browserEngine.obtainWebView(tabId) ?: android.webkit.WebView(app)
            },
        )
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
        )
    }

    BackHandler(enabled = !showTabs && active?.hasPage == true) {
        if (active?.canGoBack == true) {
            viewModel.goBack()
        } else {
            viewModel.showHome()
        }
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
            MorphingMark(
                expanded = true,
                onToggle = {},
                size = 88.dp,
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
