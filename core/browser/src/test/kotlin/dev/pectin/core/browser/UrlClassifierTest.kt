package dev.pectin.core.browser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UrlClassifierTest {
    @Test
    fun explicitHttpUrlsAreKept() {
        assertEquals(
            NavigationTarget.Url("https://example.com/a?b=1"),
            UrlClassifier.classify("https://example.com/a?b=1"),
        )
        assertEquals(
            NavigationTarget.Url("http://example.com"),
            UrlClassifier.classify("http://example.com"),
        )
    }

    @Test
    fun bareDomainsBecomeHttps() {
        assertEquals(
            NavigationTarget.Url("https://example.com"),
            UrlClassifier.classify("example.com"),
        )
        assertEquals(
            NavigationTarget.Url("https://www.example.com/path"),
            UrlClassifier.classify("www.example.com/path"),
        )
        assertEquals(
            NavigationTarget.Url("https://localhost:8080"),
            UrlClassifier.classify("localhost:8080"),
        )
        assertEquals(
            NavigationTarget.Url("https://192.168.1.1"),
            UrlClassifier.classify("192.168.1.1"),
        )
    }

    @Test
    fun plainWordsAreSearched() {
        val target = UrlClassifier.classify("cat videos")
        assertTrue(target is NavigationTarget.Search)
        assertEquals("cat videos", (target as NavigationTarget.Search).query)
        assertTrue(UrlClassifier.classify("hello") is NavigationTarget.Search)
    }

    @Test
    fun queryIsUrlEncoded() {
        assertEquals(
            "https://www.google.com/search?q=cat%20videos",
            UrlClassifier.searchUrl("cat videos"),
        )
        assertEquals(
            "https://search.example/?q=%E7%8C%AB",
            UrlClassifier.searchUrl("猫", "https://search.example/?q=%s"),
        )
    }

    @Test
    fun emptyInputIsIgnored() {
        assertEquals(null, UrlClassifier.classify("   "))
    }

    @Test
    fun resolveReturnsSearchOrUrl() {
        assertEquals("https://example.com", UrlClassifier.resolve("example.com"))
        assertEquals(
            "https://www.google.com/search?q=hello",
            UrlClassifier.resolve("hello"),
        )
    }
}
