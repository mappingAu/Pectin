package dev.pectin.core.browser

import android.webkit.JsResult

/**
 * A JavaScript alert/confirm/prompt waiting for a Compose dialog. The app must
 * call result.confirm()/cancel() exactly once.
 */
data class JsDialogRequest(
    val type: Type,
    val url: String,
    val message: String,
    val defaultValue: String?,
    val result: JsResult,
) {
    enum class Type { Alert, Confirm, Prompt }

    val host: String
        get() = runCatching { java.net.URI(url).host }.getOrNull().orEmpty()
}
