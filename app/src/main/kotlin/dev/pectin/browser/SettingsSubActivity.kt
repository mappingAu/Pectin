package dev.pectin.browser

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.pectin.browser.ui.settings.AdvancedSettingsScreen
import dev.pectin.browser.ui.settings.AppearanceSettingsScreen
import dev.pectin.browser.ui.settings.BrowsingSettingsScreen
import dev.pectin.browser.ui.settings.PrivacySettingsScreen
import dev.pectin.browser.ui.settings.SyncSettingsScreen
import dev.pectin.browser.ui.settings.SettingsSection
import dev.pectin.core.data.settings.BrowserSettings
import dev.pectin.core.designsystem.theme.PectinTheme
import kotlinx.coroutines.launch

class SettingsSubActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val app = application as PectinApplication
        val section = intent.getStringExtra(EXTRA_SECTION)
            ?.let { name -> runCatching { SettingsSection.valueOf(name) }.getOrNull() }
            ?: SettingsSection.Browsing
        setContent {
            PectinTheme {
                val settings by app.settingsRepository.settings.collectAsStateWithLifecycle(
                    initialValue = BrowserSettings(),
                )
                val scope = rememberCoroutineScope()
                when (section) {
                    SettingsSection.Browsing -> BrowsingSettingsScreen(
                        quickDialEnabled = settings.quickDialEnabled,
                        floatingToolbar = settings.floatingToolbar,
                        restoreLastPage = settings.restoreLastPage,
                        restoreTabs = settings.restoreTabs,
                        tabBarEnabled = settings.tabBarEnabled,
                        swipeTabsEnabled = settings.swipeTabsEnabled,
                        searchEngineId = settings.searchEngineId,
                        suggestionProviderId = settings.suggestionProviderId,
                        newTabMode = settings.newTabMode,
                        newTabUrl = settings.newTabUrl,
                        newTabFileUri = settings.newTabFileUri,
                        safariLayoutEnabled = settings.safariLayoutEnabled,
                        collapseAddressBar = settings.collapseAddressBar,
                        collapseBottomBar = settings.collapseBottomBar,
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
                        onTabBarEnabledChange = { enabled ->
                            scope.launch { app.settingsRepository.setTabBarEnabled(enabled) }
                        },
                        onSwipeTabsEnabledChange = { enabled ->
                            scope.launch { app.settingsRepository.setSwipeTabsEnabled(enabled) }
                        },
                        onSearchEngineChange = { id ->
                            scope.launch { app.settingsRepository.setSearchEngineId(id) }
                        },
                        onSuggestionProviderChange = { id ->
                            scope.launch { app.settingsRepository.setSuggestionProviderId(id) }
                        },
                        onNewTabModeChange = { mode ->
                            scope.launch { app.settingsRepository.setNewTabMode(mode) }
                        },
                        onNewTabUrlChange = { url ->
                            scope.launch { app.settingsRepository.setNewTabUrl(url) }
                        },
                        onNewTabFileChange = { uri ->
                            scope.launch { app.settingsRepository.setNewTabFileUri(uri) }
                        },
                        onSafariLayoutChange = { enabled ->
                            scope.launch { app.settingsRepository.setSafariLayoutEnabled(enabled) }
                        },
                        onCollapseAddressBarChange = { enabled ->
                            scope.launch { app.settingsRepository.setCollapseAddressBar(enabled) }
                        },
                        onCollapseBottomBarChange = { enabled ->
                            scope.launch { app.settingsRepository.setCollapseBottomBar(enabled) }
                        },
                        onBack = { finish() },
                    )

                    SettingsSection.Appearance -> AppearanceSettingsScreen(
                        forceDarkEnabled = settings.forceDarkEnabled,
                        onForceDarkEnabledChange = { enabled ->
                            scope.launch { app.settingsRepository.setForceDarkEnabled(enabled) }
                        },
                        onBack = { finish() },
                    )

                    SettingsSection.Privacy -> PrivacySettingsScreen(
                        adBlockEnabled = settings.adBlockEnabled,
                        gpcEnabled = settings.gpcEnabled,
                        dntEnabled = settings.dntEnabled,
                        onAdBlockEnabledChange = { enabled ->
                            scope.launch { app.settingsRepository.setAdBlockEnabled(enabled) }
                        },
                        onGpcEnabledChange = { enabled ->
                            scope.launch { app.settingsRepository.setGpcEnabled(enabled) }
                        },
                        onDntEnabledChange = { enabled ->
                            scope.launch { app.settingsRepository.setDntEnabled(enabled) }
                        },
                        onClearSiteData = { app.browserEngine.clearSiteData() },
                        onBack = { finish() },
                    )

                    SettingsSection.Sync -> SyncSettingsScreen(onBack = { finish() })

                    SettingsSection.Advanced -> AdvancedSettingsScreen(
                        customUserAgent = settings.customUserAgent,
                        defaultUserAgent = app.browserEngine.defaultUserAgent(),
                        onCustomUserAgentChange = { value ->
                            app.browserEngine.setCustomUserAgent(value)
                            app.browserEngine.reload()
                            scope.launch { app.settingsRepository.setCustomUserAgent(value) }
                        },
                        onBack = { finish() },
                    )
                }
            }
        }
    }

    companion object {
        const val EXTRA_SECTION = "settings_section"
    }
}
