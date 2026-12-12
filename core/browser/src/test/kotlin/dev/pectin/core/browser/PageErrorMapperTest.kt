package dev.pectin.core.browser

import org.junit.Assert.assertEquals
import org.junit.Test

class PageErrorMapperTest {
    @Test
    fun hostLookupIsDns() {
        assertEquals(
            PageErrorType.Dns,
            PageErrorMapper.fromWebResource(-2, "lookup failed", "https://nope.invalid").type,
        )
    }

    @Test
    fun connectAndTimeoutHaveDistinctTypes() {
        assertEquals(
            PageErrorType.Offline,
            PageErrorMapper.fromWebResource(-6, "connect failed", "https://x").type,
        )
        assertEquals(
            PageErrorType.Timeout,
            PageErrorMapper.fromWebResource(-8, "timeout", "https://x").type,
        )
    }

    @Test
    fun httpStatusKeepsCode() {
        val error = PageErrorMapper.fromHttpStatus(404, "Not Found", "https://x/404")
        assertEquals(PageErrorType.Http, error.type)
        assertEquals(404, error.code)
    }

    @Test
    fun sslAndRendererAreSeparate() {
        assertEquals(PageErrorType.Ssl, PageErrorMapper.fromSsl(-2, "https://x").type)
        assertEquals(PageErrorType.Renderer, PageErrorMapper.fromRenderer(true, "https://x").type)
    }
}
