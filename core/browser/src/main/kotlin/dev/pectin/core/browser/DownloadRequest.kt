package dev.pectin.core.browser

/**
 * A download handed from the WebView's DownloadListener to the app layer.
 * Kept free of Android download-service types so `core:browser` stays headless.
 */
data class DownloadRequest(
    val url: String,
    val userAgent: String?,
    val contentDisposition: String?,
    val mimeType: String?,
    val contentLength: Long,
    val sourceUrl: String?,
)
