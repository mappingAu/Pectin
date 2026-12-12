package dev.pectin.core.browser

import java.net.URLEncoder

sealed interface NavigationTarget {
    data class Url(val url: String) : NavigationTarget

    data class Search(val query: String) : NavigationTarget
}

/**
 * Converts what a user typed into either a URL or a search query.
 *
 * Deliberately conservative: unknown schemes/nonsense fall back to search so the
 * address bar can never make the WebView load an arbitrary unsupported scheme.
 */
object UrlClassifier {
    const val DEFAULT_SEARCH_TEMPLATE = "https://www.google.com/search?q=%s"

    private val hostRegex = Regex(
        pattern = "^(?:[a-zA-Z0-9](?:[a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?\\.)+[a-zA-Z]{2,63}(?::\\d{1,5})?(?:[/?#].*)?$",
    )
    private val ipv4Regex = Regex(
        pattern = "^(?:\\d{1,3}\\.){3}\\d{1,3}(?::\\d{1,5})?(?:[/?#].*)?$",
    )

    fun classify(
        raw: String,
        searchTemplate: String = DEFAULT_SEARCH_TEMPLATE,
    ): NavigationTarget? {
        val input = raw.trim()
        if (input.isEmpty()) return null

        if (input.startsWith("http://", ignoreCase = true) ||
            input.startsWith("https://", ignoreCase = true)
        ) {
            return NavigationTarget.Url(input)
        }
        if (input.startsWith("file://", ignoreCase = true) ||
            input.startsWith("content://", ignoreCase = true)
        ) {
            return NavigationTarget.Url(input)
        }
        if (input.equals("about:blank", ignoreCase = true)) {
            return NavigationTarget.Url(input)
        }
        // Anything with whitespace is a query, not an authority.
        if (input.any { it.isWhitespace() }) {
            return NavigationTarget.Search(input)
        }
        if (input.startsWith("www.", ignoreCase = true)) {
            return NavigationTarget.Url("https://$input")
        }
        if (input.startsWith("localhost", ignoreCase = true) ||
            ipv4Regex.matches(input) ||
            hostRegex.matches(input)
        ) {
            return NavigationTarget.Url("https://$input")
        }
        return NavigationTarget.Search(input)
    }

    fun searchUrl(
        query: String,
        searchTemplate: String = DEFAULT_SEARCH_TEMPLATE,
    ): String {
        val encoded = URLEncoder.encode(query, Charsets.UTF_8.name()).replace("+", "%20")
        return if (searchTemplate.contains("%s")) {
            searchTemplate.replace("%s", encoded)
        } else {
            searchTemplate + encoded
        }
    }

    fun resolve(
        raw: String,
        searchTemplate: String = DEFAULT_SEARCH_TEMPLATE,
    ): String? = when (val target = classify(raw, searchTemplate)) {
        null -> null
        is NavigationTarget.Url -> target.url
        is NavigationTarget.Search -> searchUrl(target.query, searchTemplate)
    }
}
