package dev.pectin.browser.download

import org.junit.Assert.assertEquals
import org.junit.Test

class DownloadNamingTest {
    @Test
    fun readsQuotedContentDisposition() {
        val name = DownloadNaming.from(
            url = "https://example.com/file",
            contentDisposition = "attachment; filename=\"report final.pdf\"",
            mimeType = "application/pdf",
        )
        assertEquals("report final.pdf", name.fileName)
        assertEquals("application/pdf", name.mimeType)
    }

    @Test
    fun readsRfc5987ContentDisposition() {
        val name = DownloadNaming.from(
            url = "https://example.com/file",
            contentDisposition = "attachment; filename*=UTF-8''%E6%B5%8B%E8%AF%95.txt",
            mimeType = "text/plain",
        )
        assertEquals("测试.txt", name.fileName)
    }

    @Test
    fun fallsBackToUrlPathAndSanitizes() {
        val name = DownloadNaming.from(
            url = "https://example.com/folder/photo.jpg?x=1",
            contentDisposition = null,
            mimeType = null,
        )
        assertEquals("photo.jpg", name.fileName)
        assertEquals("image/jpeg", name.mimeType)
    }

    @Test
    fun stripsPathSeparatorsAndControlCharacters() {
        val name = DownloadNaming.from(
            url = "https://example.com/file",
            contentDisposition = "attachment; filename=\"../evil\u0000name.txt\"",
            mimeType = "text/plain",
        )
        assertEquals("evilname.txt", name.fileName)
    }

    @Test
    fun addsExtensionWhenMimeIsKnownAndNameHasNone() {
        val name = DownloadNaming.from(
            url = "https://example.com/download?id=1",
            contentDisposition = "attachment; filename=\"photo\"",
            mimeType = "image/jpeg",
        )
        assertEquals("photo.jpg", name.fileName)
    }
}
