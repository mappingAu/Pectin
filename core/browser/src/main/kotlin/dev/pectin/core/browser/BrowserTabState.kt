package dev.pectin.core.browser

data class BrowserTabState(
    val id: String,
    val url: String = "",
    val title: String = "",
    val progress: Int = 0,
    val isLoading: Boolean = false,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val hasPage: Boolean = false,
    val error: PageError? = null,
    val isIncognito: Boolean = false,
    val groupId: String? = null,
    val groupName: String? = null,
    val groupColor: Int = 0,
) {
    val displayTitle: String
        get() = title.ifBlank { url.ifBlank { "New tab" } }
}

data class BrowserUiState(
    val tabs: List<BrowserTabState> = emptyList(),
    val activeTabId: String? = null,
) {
    val activeTab: BrowserTabState?
        get() = tabs.firstOrNull { it.id == activeTabId }
}

/** Data needed to restore a tab; WebViews are recreated lazily. */
data class BrowserSessionTab(
    val url: String,
    val title: String = "",
    val groupId: String? = null,
    val groupName: String? = null,
    val groupColor: Int = 0,
)
