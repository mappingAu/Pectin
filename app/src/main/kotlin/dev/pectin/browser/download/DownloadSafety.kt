package dev.pectin.browser.download

import dev.pectin.core.browser.DownloadRequest

object DownloadSafety {
    private val executableExtensions = setOf(
        "apk", "exe", "msi", "bat", "cmd", "com", "scr", "vbs", "jar",
        "sh", "bin", "ps1", "dmg", "pkg", "appimage", "deb", "rpm", "run",
    )

    private val executableMimeTypes = setOf(
        "application/vnd.android.package-archive",
        "application/x-msdownload",
        "application/x-msdos-program",
        "application/x-executable",
        "application/x-sh",
        "application/java-archive",
        "application/x-msi",
        "application/x-apple-diskimage",
    )

    fun isExecutable(request: DownloadRequest): Boolean {
        val name = DownloadNaming.from(
            request.url,
            request.contentDisposition,
            request.mimeType,
        ).fileName
        val extension = name.substringAfterLast('.', "").lowercase()
        if (extension in executableExtensions) return true
        val mime = request.mimeType
            ?.substringBefore(';')
            ?.trim()
            ?.lowercase()
        return mime in executableMimeTypes
    }
}
