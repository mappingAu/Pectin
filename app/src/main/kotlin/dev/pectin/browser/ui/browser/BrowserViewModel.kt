package dev.pectin.browser.ui.browser

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.pectin.browser.PectinApplication
import dev.pectin.core.browser.BrowserEngine
import dev.pectin.core.browser.BrowserSessionTab
import dev.pectin.core.browser.UrlClassifier
import dev.pectin.core.data.settings.SearchEngines
import dev.pectin.core.data.library.LibraryRepository
import dev.pectin.core.data.session.SessionRepository
import dev.pectin.core.data.settings.SettingsRepository
import dev.pectin.core.data.session.SessionSnapshot
import dev.pectin.core.data.session.SessionTab
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class BrowserViewModel(
    private val engine: BrowserEngine,
    private val sessionRepository: SessionRepository,
    private val settingsRepository: SettingsRepository,
    private val libraryRepository: LibraryRepository,
) : ViewModel() {
    private val recordedHistory = HashMap<String, String>()
    private var lastActivePageIndex = 0
    private var searchTemplate = UrlClassifier.DEFAULT_SEARCH_TEMPLATE

    val uiState: StateFlow<dev.pectin.core.browser.BrowserUiState> = engine.state

    private val _restored = MutableStateFlow(false)
    val restored: StateFlow<Boolean> = _restored.asStateFlow()

    private var pendingExternalUrl: String? = null

    init {
        viewModelScope.launch {
            val settings = settingsRepository.settings.first()
            engine.setCustomUserAgent(settings.customUserAgent)
            engine.siteUserAgentProvider = { host ->
                if (isGoogleHost(host)) {
                    val base = settings.customUserAgent.ifBlank { engine.defaultUserAgent() }
                    base.substringBefore(" Pectin")
                        .replace("; wv", "")
                        .replace(" wv", "")
                } else {
                    null
                }
            }
            engine.setPrivacySignals(settings.gpcEnabled, settings.dntEnabled)
            searchTemplate = SearchEngines.byId(settings.searchEngineId).searchTemplate
            engine.siteDesktopModeProvider = { host ->
                settings.siteSettings[host]?.desktopMode == true
            }
            engine.siteAdBlockProvider = { host ->
                settings.siteSettings[host]?.adBlockEnabled
            }
            val snapshot = sessionRepository.read()
            val saved = snapshot.tabs.map { BrowserSessionTab(it.url, it.title, it.groupId, it.groupName, it.groupColor) }
            val active = saved.getOrNull(snapshot.activeIndex)
            when {
                settings.restoreTabs && saved.isNotEmpty() -> engine.restore(
                    tabs = saved,
                    activeIndex = snapshot.activeIndex,
                )

                settings.restoreLastPage && active != null -> engine.restore(
                    tabs = listOf(active),
                    activeIndex = 0,
                )

                else -> {
                    val target = newTabTarget(settings)
                    if (target != null) engine.newTab(url = target) else engine.ensureInitialTab()
                }
            }
            _restored.value = true
            pendingExternalUrl?.let { url ->
                pendingExternalUrl = null
                openExternalUrl(url)
            }
            observeSession()
            observeHistory()
            settingsRepository.settings.collect {
                searchTemplate = SearchEngines.byId(it.searchEngineId).searchTemplate
            }
        }
    }

    private fun observeHistory() {
        viewModelScope.launch {
            engine.state.collect { state ->
                val tab = state.activeTab ?: return@collect
                if (tab.isLoading || tab.error != null || tab.url.isBlank()) return@collect
                if (recordedHistory[tab.id] != tab.url) {
                    recordedHistory[tab.id] = tab.url
                    libraryRepository.recordHistory(tab.url, tab.title)
                }
            }
        }
    }

    @OptIn(FlowPreview::class)
    private fun observeSession() {
        viewModelScope.launch {
            engine.state
                .map { state ->
                    val saved = state.tabs.filter { it.hasPage && it.url.isNotBlank() }
                    val activePageIndex = saved.indexOfFirst { it.id == state.activeTabId }
                    if (activePageIndex >= 0) {
                        lastActivePageIndex = activePageIndex
                    }
                    val activeIndex = if (activePageIndex >= 0) {
                        activePageIndex
                    } else {
                        lastActivePageIndex.coerceIn(0, (saved.size - 1).coerceAtLeast(0))
                    }
                    SessionSnapshot(
                        tabs = saved.map { SessionTab(it.url, it.title, it.groupId, it.groupName, it.groupColor) },
                        activeIndex = activeIndex,
                    )
                }
                .distinctUntilChanged()
                .debounce(350)
                .collect { snapshot -> sessionRepository.write(snapshot) }
        }
    }

    fun navigate(input: String) {
        val active = engine.state.value.activeTab
        if (active == null) {
            engine.newTab(url = input)
        } else {
            engine.navigate(active.id, input, searchTemplate)
        }
    }

    private fun isGoogleHost(host: String): Boolean {
        val h = host.lowercase()
        return h.endsWith(".google.com") || h == "google.com" ||
            h.endsWith(".googleusercontent.com") || h.endsWith(".gstatic.com") ||
            h.endsWith(".googleapis.com") || h.endsWith(".youtube.com")
    }

    private fun newTabTarget(settings: dev.pectin.core.data.settings.BrowserSettings): String? =
        when (settings.newTabMode) {
            "web" -> settings.newTabUrl.trim().takeIf { it.isNotEmpty() }
            "file" -> settings.newTabFileUri.trim().takeIf { it.isNotEmpty() }
            else -> null
        }

    fun selectNextTab() = engine.selectNextTab()

    fun selectPreviousTab() = engine.selectPreviousTab()

    fun openExternalUrl(url: String) {
        if (!_restored.value) {
            pendingExternalUrl = url
            return
        }
        val active = engine.state.value.activeTab
        if (active == null || active.hasPage) {
            engine.newTab(url = url)
        } else {
            engine.navigate(active.id, url)
        }
    }

    fun newTab() {
        viewModelScope.launch {
            val settings = settingsRepository.settings.first()
            val target = newTabTarget(settings)
            if (target != null) engine.newTab(url = target) else engine.newTab()
        }
    }

    fun selectTab(tabId: String) = engine.selectTab(tabId)

    fun closeTab(tabId: String) = engine.closeTab(tabId)

    fun closeAllTabs() {
        viewModelScope.launch {
            engine.closeAllTabs()
            val target = newTabTarget(settingsRepository.settings.first())
            if (target != null) {
                engine.state.value.activeTabId?.let { engine.navigate(it, target) }
            }
        }
    }

    fun showHome() {
        viewModelScope.launch {
            val target = newTabTarget(settingsRepository.settings.first())
            if (target != null) engine.newTab(url = target) else engine.showHome()
        }
    }

    fun goBack() = engine.goBack()

    fun goForward() = engine.goForward()

    fun reload(tabId: String? = null) = engine.reload(tabId)

    fun stopLoading(tabId: String? = null) = engine.stopLoading(tabId)

    fun retry(tabId: String) = engine.retry(tabId)

    companion object {
        fun factory(app: PectinApplication): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                BrowserViewModel(
                    engine = app.browserEngine,
                    sessionRepository = app.sessionRepository,
                    settingsRepository = app.settingsRepository,
                    libraryRepository = app.libraryRepository,
                )
            }
        }
    }
}
