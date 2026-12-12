package dev.pectin.core.browser

/**
 * Thread-safe request/cosmetic filter supplied by the app layer. Implementations
 * must be safe to call from WebView's background request thread.
 */
interface RequestFilter {
    fun shouldBlock(url: String): Boolean
    fun cosmeticCss(url: String): String
}
