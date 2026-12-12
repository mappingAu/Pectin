package dev.pectin.browser.download

enum class DownloadStatus {
    QUEUED,
    RUNNING,
    PAUSED,
    COMPLETED,
    FAILED,
    CANCELED,
}

data class DownloadItem(
    val id: Long,
    val url: String,
    val fileName: String,
    val mimeType: String,
    val contentLength: Long,
    val bytesDownloaded: Long,
    val status: DownloadStatus,
    val error: String? = null,
    val destinationUri: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
) {
    val progress: Float
        get() = if (contentLength > 0L) {
            (bytesDownloaded.toFloat() / contentLength.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }

    val isIndeterminate: Boolean
        get() = contentLength <= 0L && status == DownloadStatus.RUNNING
}
