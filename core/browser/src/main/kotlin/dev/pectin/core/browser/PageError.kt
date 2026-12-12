package dev.pectin.core.browser

enum class PageErrorType {
    Offline,
    Dns,
    Timeout,
    Ssl,
    Http,
    Renderer,
    Unknown,
}

data class PageError(
    val type: PageErrorType,
    val code: Int,
    val description: String,
    val url: String,
)

/**
 * Pure mapping from WebViewClient error constants to a user-facing category.
 * Kept free of Android imports so it can be unit-tested on the JVM.
 */
object PageErrorMapper {
    // android.webkit.WebViewClient constants (stable public API).
    private const val ERROR_UNKNOWN = -1
    private const val ERROR_HOST_LOOKUP = -2
    private const val ERROR_CONNECT = -6
    private const val ERROR_TIMEOUT = -8
    private const val ERROR_REDIRECT_LOOP = -9
    private const val ERROR_UNSUPPORTED_SCHEME = -10
    private const val ERROR_FAILED_SSL_HANDSHAKE = -11
    private const val ERROR_BAD_URL = -12
    private const val ERROR_FILE = -13
    private const val ERROR_UNSAFE_RESOURCE = -16

    fun fromWebResource(
        code: Int,
        description: String,
        url: String,
    ): PageError {
        val normalized = description.lowercase()
        val type = when {
            code == ERROR_HOST_LOOKUP ||
                normalized.contains("name_not_resolved") ||
                normalized.contains("name resolution") -> PageErrorType.Dns
            code == ERROR_TIMEOUT || normalized.contains("timed_out") -> PageErrorType.Timeout
            code == ERROR_CONNECT ||
                code == ERROR_UNSAFE_RESOURCE ||
                normalized.contains("internet_disconnected") ||
                normalized.contains("connection_refused") -> PageErrorType.Offline
            code == ERROR_FAILED_SSL_HANDSHAKE ||
                normalized.contains("ssl") -> PageErrorType.Ssl
            code == ERROR_REDIRECT_LOOP ||
                code == ERROR_UNSUPPORTED_SCHEME ||
                code == ERROR_BAD_URL ||
                code == ERROR_FILE -> PageErrorType.Unknown
            else -> PageErrorType.Unknown
        }
        return PageError(type, code, description, url)
    }

    fun fromHttpStatus(
        statusCode: Int,
        description: String,
        url: String,
    ): PageError = PageError(
        type = PageErrorType.Http,
        code = statusCode,
        description = description,
        url = url,
    )

    fun fromSsl(
        primaryError: Int,
        url: String,
    ): PageError = PageError(
        type = PageErrorType.Ssl,
        code = primaryError,
        description = "SSL certificate validation failed",
        url = url,
    )

    fun fromRenderer(
        didCrash: Boolean,
        url: String,
    ): PageError = PageError(
        type = PageErrorType.Renderer,
        code = if (didCrash) 1 else 0,
        description = if (didCrash) "The page renderer crashed" else "The page renderer was killed",
        url = url,
    )
}
