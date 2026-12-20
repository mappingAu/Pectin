package dev.pectin.core.data.settings

import kotlinx.serialization.Serializable

/**
 * Persisted browser settings. Starts deliberately small; each later round adds
 * fields with a schema bump and a pure migration function (ADR-005).
 */
@Serializable
data class QuickDialSite(
    val title: String,
    val url: String,
)

val DefaultQuickDialSites: List<QuickDialSite> = listOf(
    QuickDialSite("Google", "https://www.google.com"),
    QuickDialSite("Wikipedia", "https://www.wikipedia.org"),
    QuickDialSite("GitHub", "https://github.com"),
    QuickDialSite("Hacker News", "https://news.ycombinator.com"),
    QuickDialSite("YouTube", "https://m.youtube.com"),
    QuickDialSite("Reddit", "https://www.reddit.com"),
    QuickDialSite("MDN", "https://developer.mozilla.org"),
    QuickDialSite("Bilibili", "https://www.bilibili.com"),
)

@Serializable
data class SiteSettings(
    val desktopMode: Boolean = false,
    /** null = inherit the global ad-block setting. */
    val adBlockEnabled: Boolean? = null,
)

@Serializable
data class BrowserSettings(
    val schemaVersion: Int = CURRENT_SCHEMA,
    /**
     * Quick dial is intentionally off by default: a fresh install opens to a
     * quieter new-tab page. It is only enabled from Settings.
     */
    val quickDialEnabled: Boolean = false,
    /**
     * When true the page runs under the bottom floating toolbar. When false the
     * old reserved-space layout is used below the page.
     */
    val floatingToolbar: Boolean = true,
    /** Reopen the last active page after a cold start. */
    val restoreLastPage: Boolean = true,
    /** Restore every tab from the previous session; takes precedence over single-page restore. */
    val restoreTabs: Boolean = true,
    /** Empty means Pectin's real-device default user agent. */
    val customUserAgent: String = "",
    val quickDialSites: List<QuickDialSite> = DefaultQuickDialSites,
    /** Offline EasyList/uBlock host + cosmetic filtering. */
    val adBlockEnabled: Boolean = true,
    /** Ask WebView to algorithmically darken light-only pages. */
    val forceDarkEnabled: Boolean = false,
    /** Optional horizontal tab strip under the address bar (off by default). */
    val tabBarEnabled: Boolean = false,
    /** Swipe the bottom toolbar left/right to switch tabs. */
    val swipeTabsEnabled: Boolean = true,
    /** Per-host overrides, keyed by normalized host. */
    val siteSettings: Map<String, SiteSettings> = emptyMap(),
    /** Send Global Privacy Control signals. */
    val gpcEnabled: Boolean = true,
    /** Send Do Not Track signals. */
    val dntEnabled: Boolean = true,
    /** Search engine used for address bar and new-tab searches. */
    val searchEngineId: String = "google",
    /** Suggestion provider, or "off". */
    val suggestionProviderId: String = "google",
    /** builtin | web | file */
    val newTabMode: String = "builtin",
    /** URL used when newTabMode == "web". */
    val newTabUrl: String = "",
    /** Persisted content URI used when newTabMode == "file". */
    val newTabFileUri: String = "",
    /** Safari-like top bar: separate back/addressing/tabs capsules. */
    val safariLayoutEnabled: Boolean = false,
    /** Original layout: hide the address bar while scrolling down. */
    val collapseAddressBar: Boolean = false,
    /** Original layout: hide the floating bottom toolbar while scrolling down. */
    val collapseBottomBar: Boolean = false,
) {
    companion object {
        const val CURRENT_SCHEMA: Int = 14
    }
}

/**
 * Pure migration entry point. Unknown/newer schemas are replaced by defaults by
 * the corruption handler rather than crashing the app.
 */
internal fun BrowserSettings.migrated(): BrowserSettings = when {
    schemaVersion == BrowserSettings.CURRENT_SCHEMA -> this
    schemaVersion < 12 -> copy(
        schemaVersion = BrowserSettings.CURRENT_SCHEMA,
        // The top tab strip used to be on by default. It is now opt-in so the
        // address bar/page gets the full width until the user enables it.
        tabBarEnabled = false,
    )
    schemaVersion < BrowserSettings.CURRENT_SCHEMA -> copy(schemaVersion = BrowserSettings.CURRENT_SCHEMA)
    else -> throw IllegalStateException("Settings schema $schemaVersion is newer than this build")
}
