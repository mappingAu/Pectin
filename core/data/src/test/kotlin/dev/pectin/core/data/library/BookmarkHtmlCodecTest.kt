package dev.pectin.core.data.library

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BookmarkHtmlCodecTest {
    @Test
    fun roundTripsSpecialCharacters() {
        val entries = listOf(
            BookmarkHtmlEntry("https://example.com/a?x=1&y=2", "Example & \"quotes\""),
            BookmarkHtmlEntry("https://例子.example/路径", "中文 / 🍊"),
        )
        val html = BookmarkHtmlCodec.encode(entries)
        assertTrue(html.contains("<!DOCTYPE NETSCAPE-Bookmark-file-1>"))
        val decoded = BookmarkHtmlCodec.decode(html)
        assertEquals(entries.map { it.url }, decoded.map { it.url })
        assertEquals(entries.map { it.title }, decoded.map { it.title })
    }

    @Test
    fun decodesExistingNetscapeFiles() {
        val html = """
            <!DOCTYPE NETSCAPE-Bookmark-file-1>
            <DL><p>
                <DT><A HREF="https://one.example" ADD_DATE="1700000000">One</A>
                <DT><A HREF='https://two.example'>Two &amp; more</A>
            </DL><p>
        """.trimIndent()
        val decoded = BookmarkHtmlCodec.decode(html)
        assertEquals(2, decoded.size)
        assertEquals("https://one.example", decoded[0].url)
        assertEquals(1700000000L, decoded[0].addDateSeconds)
        assertEquals("Two & more", decoded[1].title)
    }

    @Test
    fun ignoresAnchorsWithoutHref() {
        val decoded = BookmarkHtmlCodec.decode("<DT><A NAME=\"x\">Nope</A>")
        assertTrue(decoded.isEmpty())
    }
}
