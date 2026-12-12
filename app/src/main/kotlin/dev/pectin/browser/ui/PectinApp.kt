package dev.pectin.browser.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.pectin.browser.PectinApplication
import dev.pectin.browser.ui.newtab.NewTabScreen
import dev.pectin.core.data.settings.BrowserSettings
import kotlinx.coroutines.launch

@Composable
fun PectinApp() {
    val app = LocalContext.current.applicationContext as PectinApplication
    val settings by app.settingsRepository.settings.collectAsStateWithLifecycle(
        initialValue = BrowserSettings(),
    )
    val scope = rememberCoroutineScope()
    var markExpanded by rememberSaveable { mutableStateOf(false) }

    NewTabScreen(
        quickDialEnabled = settings.quickDialEnabled,
        onQuickDialEnabledChange = { enabled ->
            scope.launch { app.settingsRepository.setQuickDialEnabled(enabled) }
        },
        markExpanded = markExpanded,
        onToggleMark = { markExpanded = !markExpanded },
    )
}
