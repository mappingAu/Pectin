package dev.pectin.browser

import android.app.Application
import dev.pectin.browser.adblock.AdBlocker
import dev.pectin.browser.download.DownloadRepository
import dev.pectin.browser.download.DownloadService
import dev.pectin.core.browser.BrowserEngine
import dev.pectin.core.browser.DownloadRequest
import dev.pectin.core.data.library.LibraryRepository
import dev.pectin.core.data.session.SessionRepository
import dev.pectin.core.data.settings.SettingsRepository
import dev.pectin.core.data.sync.NoopSyncService
import dev.pectin.core.data.sync.SyncService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Process-wide entry point. Dependency injection is manual (see `docs/ARCHITECTURE.md`);
 * this class owns the application graph. Add new singletons here, never in Composables.
 */
class PectinApplication : Application() {
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Set by the foreground browser UI so executable downloads can be confirmed first. */
    @Volatile
    var downloadRequestHandler: ((DownloadRequest) -> Unit)? = null

    override fun onCreate() {
        super.onCreate()
        browserEngine.onDownloadRequested = { request ->
            val handler = downloadRequestHandler
            if (handler != null) handler(request) else DownloadService.enqueue(this, request)
        }
        browserEngine.requestFilter = adBlocker
        ioScope.launch { adBlocker.load() }
    }

    val settingsRepository: SettingsRepository by lazy { SettingsRepository.create(this) }
    val sessionRepository: SessionRepository by lazy { SessionRepository.create(this) }
    val browserEngine: BrowserEngine by lazy { BrowserEngine(this) }
    val adBlocker: AdBlocker by lazy { AdBlocker(this) }
    val libraryRepository: LibraryRepository by lazy { LibraryRepository(this) }
    val downloadRepository: DownloadRepository by lazy { DownloadRepository(this) }
    val syncService: SyncService by lazy { NoopSyncService() }
}
