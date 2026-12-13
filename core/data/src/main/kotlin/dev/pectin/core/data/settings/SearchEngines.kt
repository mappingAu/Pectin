package dev.pectin.core.data.settings

data class SearchEngine(
    val id: String,
    val name: String,
    val searchTemplate: String,
    val suggestionsTemplate: String,
)

object SearchEngines {
    val all: List<SearchEngine> = listOf(
        SearchEngine(
            "google",
            "Google",
            "https://www.google.com/search?q=%s",
            "https://suggestqueries.google.com/complete/search?client=firefox&q=%s",
        ),
        SearchEngine(
            "bing",
            "Bing",
            "https://www.bing.com/search?q=%s",
            "https://api.bing.com/osjson.aspx?query=%s",
        ),
        SearchEngine(
            "duckduckgo",
            "DuckDuckGo",
            "https://duckduckgo.com/?q=%s",
            "https://duckduckgo.com/ac/?type=list&q=%s",
        ),
        SearchEngine(
            "brave",
            "Brave Search",
            "https://search.brave.com/search?q=%s",
            "https://search.brave.com/api/suggest?q=%s",
        ),
        SearchEngine(
            "baidu",
            "百度",
            "https://www.baidu.com/s?wd=%s",
            "https://suggestion.baidu.com/su?wd=%s",
        ),
        SearchEngine(
            "yandex",
            "Yandex",
            "https://yandex.com/search/?text=%s",
            "https://suggest.yandex.com/suggest-ff.cgi?part=%s",
        ),
    )

    fun byId(id: String): SearchEngine =
        all.firstOrNull { it.id == id } ?: all.first()

    val default: SearchEngine get() = all.first()

    /** Suggestion provider id -> SearchEngine; "off" means no network suggestions. */
    fun suggestionSource(id: String): SearchEngine? =
        if (id == "off") null else all.firstOrNull { it.id == id }
}
