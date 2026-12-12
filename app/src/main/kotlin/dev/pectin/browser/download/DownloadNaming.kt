package dev.pectin.browser.download

import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

data class DownloadName(
    val fileName: String,
    val mimeType: String,
)

object DownloadNaming {
    fun from(
        url: String,
        contentDisposition: String?,
        mimeType: String?,
    ): DownloadName {
        val dispositionName = parseContentDisposition(contentDisposition)
        val pathName = runCatching {
            URI(url).path?.substringAfterLast('/')?.takeIf { it.isNotBlank() }?.let {
                URLDecoder.decode(it, StandardCharsets.UTF_8.name())
            }
        }.getOrNull()
        val candidate = dispositionName ?: pathName ?: "download"
        val clean = sanitize(candidate)
        val mime = mimeType?.takeIf { it.isNotBlank() && it != "application/octet-stream" }
            ?: guessMime(clean)
        val withExtension = if (clean.contains('.') || mime == null) {
            clean
        } else {
            val extension = extensionForMime(mime)
            if (extension == null) clean else "$clean.$extension"
        }
        return DownloadName(withExtension.ifBlank { "download" }, mime ?: "application/octet-stream")
    }

    internal fun parseContentDisposition(value: String?): String? {
        if (value.isNullOrBlank()) return null
        val extended = Regex(
            """filename\*\s*=\s*(?:UTF-8|utf-8)''([^;]+)""",
            RegexOption.IGNORE_CASE,
        ).find(value)?.groupValues?.get(1)
        if (!extended.isNullOrBlank()) {
            return runCatching {
                URLDecoder.decode(extended.trim().trim('"'), StandardCharsets.UTF_8.name())
            }.getOrNull()
        }
        val quoted = Regex(
            """filename\s*=\s*"([^"]*)"""",
            RegexOption.IGNORE_CASE,
        ).find(value)?.groupValues?.get(1)
        if (!quoted.isNullOrBlank()) return quoted
        return Regex(
            """filename\s*=\s*([^;]+)""",
            RegexOption.IGNORE_CASE,
        ).find(value)?.groupValues?.get(1)?.trim()?.trim('"')?.takeIf { it.isNotBlank() }
    }

    internal fun sanitize(name: String): String {
        val noPaths = name.substringAfterLast('/').substringAfterLast('\\')
        val noControls = noPaths.filter { !it.isISOControl() }
        val trimmed = noControls.trim().trim('.').take(180)
        return trimmed.ifBlank { "download" }
    }

    private fun guessMime(name: String): String? =
        mimeByExtension[name.substringAfterLast('.', "").lowercase()]

    private fun extensionForMime(mime: String): String? =
        extensionByMime[mime.substringBefore(';').trim().lowercase()]

    private val mimeByExtension = mapOf(
        "txt" to "text/plain",
        "html" to "text/html",
        "htm" to "text/html",
        "css" to "text/css",
        "js" to "application/javascript",
        "json" to "application/json",
        "pdf" to "application/pdf",
        "zip" to "application/zip",
        "apk" to "application/vnd.android.package-archive",
        "jpg" to "image/jpeg",
        "jpeg" to "image/jpeg",
        "png" to "image/png",
        "gif" to "image/gif",
        "webp" to "image/webp",
        "svg" to "image/svg+xml",
        "mp3" to "audio/mpeg",
        "mp4" to "video/mp4",
        "webm" to "video/webm",
        "bin" to "application/octet-stream",
    )

    private val extensionByMime = mimeByExtension.entries
        .groupBy({ it.value }, { it.key })
        .mapValues { (_, extensions) -> extensions.first() }
}
