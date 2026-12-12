package dev.pectin.core.data.library

data class BookmarkHtmlEntry(
    val url: String,
    val title: String,
    val addDateSeconds: Long? = null,
)

/**
 * Netscape bookmark file format. Import/export must round-trip URLs and titles,
 * including quotes/unicode, because users move these files between browsers.
 */
object BookmarkHtmlCodec {
    private val anchorRegex = Regex(
        pattern = """<DT>\s*<A\s+([^>]*)>(.*?)</A>""",
        options = setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )
    private val hrefDouble = Regex("""HREF\s*=\s*"([^"]*)"""", RegexOption.IGNORE_CASE)
    private val hrefSingle = Regex("""HREF\s*=\s*'([^']*)'""", RegexOption.IGNORE_CASE)
    private val addDateRegex = Regex("""ADD_DATE\s*=\s*"(\d+)"""", RegexOption.IGNORE_CASE)
    private val tagRegex = Regex("<[^>]+>")

    fun encode(entries: List<BookmarkHtmlEntry>): String = buildString {
        appendLine("<!DOCTYPE NETSCAPE-Bookmark-file-1>")
        appendLine("<!-- This is an automatically generated file. -->")
        appendLine("<META HTTP-EQUIV=\"Content-Type\" CONTENT=\"text/html; charset=UTF-8\">")
        appendLine("<TITLE>Bookmarks</TITLE>")
        appendLine("<H1>Bookmarks</H1>")
        appendLine("<DL><p>")
        entries.forEach { entry ->
            val date = entry.addDateSeconds ?: (System.currentTimeMillis() / 1000)
            append("    <DT><A HREF=\"")
            append(escape(entry.url))
            append("\" ADD_DATE=\"")
            append(date)
            append("\">")
            append(escape(entry.title.ifBlank { entry.url }))
            appendLine("</A>")
        }
        appendLine("</DL><p>")
    }

    fun decode(html: String): List<BookmarkHtmlEntry> {
        val result = mutableListOf<BookmarkHtmlEntry>()
        anchorRegex.findAll(html).forEach { match ->
            val attributes = match.groupValues[1]
            val href = hrefDouble.find(attributes)?.groupValues?.get(1)
                ?: hrefSingle.find(attributes)?.groupValues?.get(1)
                ?: return@forEach
            if (href.isBlank()) return@forEach
            val title = tagRegex.replace(match.groupValues[2], "")
                .trim()
                .let(::unescape)
                .ifBlank { href }
            val addDate = addDateRegex.find(attributes)?.groupValues?.get(1)?.toLongOrNull()
            result += BookmarkHtmlEntry(
                url = unescape(href),
                title = title,
                addDateSeconds = addDate,
            )
        }
        return result
    }

    private fun escape(raw: String): String = raw
        .replace("&", "&amp;")
        .replace("\"", "&quot;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")

    private fun unescape(raw: String): String {
        var value = raw
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
        value = Regex("""&#(\d+);""").replace(value) { match ->
            match.groupValues[1].toIntOrNull()?.let { code -> String(Character.toChars(code)) }
                ?: match.value
        }
        value = Regex("""&#x([0-9a-fA-F]+);""").replace(value) { match ->
            match.groupValues[1].toIntOrNull(16)?.let { code -> String(Character.toChars(code)) }
                ?: match.value
        }
        return value
    }
}
