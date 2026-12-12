package dev.pectin.browser

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.pectin.browser.ui.downloads.DownloadsScreen
import dev.pectin.browser.ui.library.BookmarksScreen
import dev.pectin.browser.ui.library.HistoryScreen
import dev.pectin.browser.ui.library.LibraryRoute
import dev.pectin.core.designsystem.theme.PectinTheme

/**
 * Bookmarks/History/Downloads are their own Activity, following the AOSP
 * Settings Activity-per-destination model. Returning to NTP is a native
 * cross-activity predictive-back transition; selecting an item returns its URL
 * to MainActivity through an activity result.
 */
class LibraryActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val app = application as PectinApplication
        val route = intent.getStringExtra(EXTRA_ROUTE)
            ?.let { name -> runCatching { LibraryRoute.valueOf(name) }.getOrNull() }
            ?: LibraryRoute.Bookmarks
        setContent {
            PectinTheme {
                val bookmarks by app.libraryRepository.bookmarks.collectAsStateWithLifecycle()
                val history by app.libraryRepository.history.collectAsStateWithLifecycle()
                val downloads by app.downloadRepository.items.collectAsStateWithLifecycle()
                when (route) {
                    LibraryRoute.Bookmarks -> BookmarksScreen(
                        repository = app.libraryRepository,
                        bookmarks = bookmarks,
                        onBack = { finish() },
                        onOpen = { url -> openUrl(url) },
                    )

                    LibraryRoute.History -> HistoryScreen(
                        repository = app.libraryRepository,
                        history = history,
                        onBack = { finish() },
                        onOpen = { url -> openUrl(url) },
                    )

                    LibraryRoute.Downloads -> DownloadsScreen(
                        repository = app.downloadRepository,
                        items = downloads,
                        onBack = { finish() },
                    )
                }
            }
        }
    }

    private fun openUrl(url: String) {
        setResult(
            Activity.RESULT_OK,
            Intent().putExtra(EXTRA_OPEN_URL, url),
        )
        finish()
    }

    companion object {
        const val EXTRA_ROUTE = "library_route"
        const val EXTRA_OPEN_URL = "open_url"

        fun intent(context: Context, route: LibraryRoute): Intent =
            Intent(context, LibraryActivity::class.java)
                .putExtra(EXTRA_ROUTE, route.name)
    }
}
