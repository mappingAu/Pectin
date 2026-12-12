package dev.pectin.browser

import android.app.Application
import dev.pectin.core.data.settings.SettingsRepository

/**
 * Process-wide entry point. Dependency injection is manual (see `docs/ARCHITECTURE.md`);
 * this class owns the application graph. Add new singletons here, never in Composables.
 */
class PectinApplication : Application() {
    val settingsRepository: SettingsRepository by lazy { SettingsRepository.create(this) }
}
