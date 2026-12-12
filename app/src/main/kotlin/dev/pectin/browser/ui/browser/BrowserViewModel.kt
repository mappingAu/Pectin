package dev.pectin.browser.ui.browser

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import dev.pectin.browser.PectinApplication
import dev.pectin.core.browser.BrowserEngine
import dev.pectin.core.browser.BrowserSessionTab
import dev.pectin.core.data.library.LibraryRepository
import dev.pectin.core.data.session.SessionRepository
import dev.pectin.core.data.session.SessionSnapshot
import dev.pectin.core.data.session.SessionTab
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class BrowserViewModel(
    private val engine: BrowserEngine,
    private val sessionRepository: SessionRepository,
    private val libraryRepository: LibraryRepository,
) : ViewModel() {
    private val recordedHistory = HashMap<String, String>()

    val uiState: StateFlow<dev.pectin.core.browser.BrowserUiState> = engine.state

    private val _restored = MutableStateFlow(false)
    val restored: StateFlow<Boolean> = _restored.asStateFlow()

    private var pendingExternalUrl: String? = null

    init {
        viewModelScope.launch {
            val snapshot = sessionRepository.read()
            if (snapshot.tabs.isEmpty()) {
                engine.ensureInitialTab()
            } else {
                engine.restore(
                    tabs = snapshot.tabs.map { BrowserSessionTab(it.url, it.title) },
                    activeIndex = snapshot.activeIndex,
                )
            }
            _restored.value = true
            pendingExternalUrl?.let { url ->
                pendingExternalUrl = null
                openExternalUrl(url)
            }
            observeSession()
            observeHistory()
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
                    val activeIndex = saved.indexOfFirst { it.id == state.activeTabId }
                        .coerceAtLeast(0)
                    SessionSnapshot(
                        tabs = saved.map { SessionTab(it.url, it.title) },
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
            engine.navigate(active.id, input)
        }
    }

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

    fun newTab() = engine.newTab()

    fun selectTab(tabId: String) = engine.selectTab(tabId)

    fun closeTab(tabId: String) = engine.closeTab(tabId)

    fun closeAllTabs() = engine.closeAllTabs()

    fun showHome() = engine.showHome()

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
                    libraryRepository = app.libraryRepository,
                )
            }
        }
    }
}
