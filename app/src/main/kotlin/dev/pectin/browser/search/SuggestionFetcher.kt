package dev.pectin.browser.search

import dev.pectin.core.data.settings.SearchEngines
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

object SuggestionFetcher {
    suspend fun fetch(providerId: String, query: String): List<String> = withContext(Dispatchers.IO) {
        val engine = SearchEngines.suggestionSource(providerId) ?: return@withContext emptyList()
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext emptyList()
        val encoded = URLEncoder.encode(trimmed, Charsets.UTF_8.name()).replace("+", "%20")
        val url = engine.suggestionsTemplate.replace("%s", encoded)
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 2_500
            readTimeout = 2_500
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android) Pectin/1.2.2")
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) return@withContext emptyList()
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            parse(body, trimmed)
        } catch (_: Exception) {
            emptyList()
        } finally {
            connection.disconnect()
        }
    }

    private fun parse(body: String, query: String): List<String> {
        val result = LinkedHashSet<String>()
        runCatching {
            val array = JSONArray(body)
            val suggestions = array.optJSONArray(1)
            if (suggestions != null) {
                for (i in 0 until suggestions.length()) {
                    suggestions.optString(i).takeIf { it.isNotBlank() }?.let(result::add)
                }
            }
        }
        if (result.isEmpty()) {
            // Baidu/Yandex sometimes wrap the JSON in a JSONP-ish response.
            Regex("""["']([^"']{1,120})["']""").findAll(body).forEach { match ->
                val value = match.groupValues[1]
                if (value.contains(query, ignoreCase = true) || value.length > query.length) {
                    result.add(value)
                }
            }
        }
        return result.filter { it.isNotBlank() && it.length <= 200 }.take(8)
    }
}
