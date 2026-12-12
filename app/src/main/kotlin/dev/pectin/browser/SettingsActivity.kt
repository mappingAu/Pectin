package dev.pectin.browser

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.pectin.browser.ui.settings.SettingsScreen
import dev.pectin.core.data.settings.BrowserSettings
import dev.pectin.core.designsystem.theme.PectinTheme
import kotlinx.coroutines.launch

/**
 * AOSP-Settings-style destination: a real Activity, not a single-Activity
 * overlay. System predictive back therefore handles the cross-activity
 * animation natively; this class deliberately contains no back code.
 */
class SettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val app = application as PectinApplication
        setContent {
            PectinTheme {
                val settings by app.settingsRepository.settings.collectAsStateWithLifecycle(
                    initialValue = BrowserSettings(),
                )
                val scope = rememberCoroutineScope()
                SettingsScreen(
                    quickDialEnabled = settings.quickDialEnabled,
                    floatingToolbar = settings.floatingToolbar,
                    restoreLastPage = settings.restoreLastPage,
                    restoreTabs = settings.restoreTabs,
                    customUserAgent = settings.customUserAgent,
                    adBlockEnabled = settings.adBlockEnabled,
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
                    onCustomUserAgentChange = { value ->
                        scope.launch { app.settingsRepository.setCustomUserAgent(value) }
                    },
                    onAdBlockEnabledChange = { enabled ->
                        scope.launch { app.settingsRepository.setAdBlockEnabled(enabled) }
                    },
                    onBack = { finish() },
                )
            }
        }
    }
}
