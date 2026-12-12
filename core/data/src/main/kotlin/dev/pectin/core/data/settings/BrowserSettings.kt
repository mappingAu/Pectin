package dev.pectin.core.data.settings

import kotlinx.serialization.Serializable

/**
 * Persisted browser settings. Starts deliberately small; each later round adds
 * fields with a schema bump and a pure migration function (ADR-005).
 */
@Serializable
data class BrowserSettings(
    val schemaVersion: Int = CURRENT_SCHEMA,
    /**
     * Quick dial is intentionally off by default: a fresh install opens to a
     * quieter new-tab page. It is only enabled from Settings.
     */
    val quickDialEnabled: Boolean = false,
    /**
     * When true the page runs under the bottom floating toolbar. When false the
     * old reserved-space layout is used below the page.
     */
    val floatingToolbar: Boolean = true,
) {
    companion object {
        const val CURRENT_SCHEMA: Int = 2
    }
}

/**
 * Pure migration entry point. Unknown/newer schemas are replaced by defaults by
 * the corruption handler rather than crashing the app.
 */
internal fun BrowserSettings.migrated(): BrowserSettings = when {
    schemaVersion == BrowserSettings.CURRENT_SCHEMA -> this
    schemaVersion < BrowserSettings.CURRENT_SCHEMA -> copy(schemaVersion = BrowserSettings.CURRENT_SCHEMA)
    else -> throw IllegalStateException("Settings schema $schemaVersion is newer than this build")
}
