package dev.pectin.core.data.library

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class LibraryRepository(context: Context) {
    private val helper = BrowserDatabaseHelper(context)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _bookmarks = MutableStateFlow<List<Bookmark>>(emptyList())
    val bookmarks: StateFlow<List<Bookmark>> = _bookmarks.asStateFlow()

    private val _history = MutableStateFlow<List<HistoryEntry>>(emptyList())
    val history: StateFlow<List<HistoryEntry>> = _history.asStateFlow()

    private val _folders = MutableStateFlow<List<BookmarkFolder>>(emptyList())
    val folders: StateFlow<List<BookmarkFolder>> = _folders.asStateFlow()

    init {
        scope.launch { refreshAll() }
    }

    private suspend fun refreshAll() {
        withContext(Dispatchers.IO) {
            _bookmarks.value = helper.bookmarks()
            _history.value = helper.history()
            _folders.value = helper.folders()
        }
    }

    private suspend fun refreshBookmarks() {
        _bookmarks.value = withContext(Dispatchers.IO) { helper.bookmarks() }
        _folders.value = withContext(Dispatchers.IO) { helper.folders() }
    }

    private suspend fun refreshHistory() {
        _history.value = withContext(Dispatchers.IO) { helper.history() }
    }

    suspend fun addBookmark(url: String, title: String, folderId: Long? = null) {
        if (url.isBlank()) return
        val cleanTitle = title.ifBlank { url }
        withContext(Dispatchers.IO) {
            helper.upsertBookmark(url, cleanTitle, System.currentTimeMillis(), folderId)
        }
        refreshBookmarks()
    }

    suspend fun createFolder(name: String): Long? {
        val clean = name.trim()
        if (clean.isBlank()) return null
        val id = withContext(Dispatchers.IO) {
            helper.insertFolder(clean, System.currentTimeMillis())
        }
        refreshBookmarks()
        return id
    }

    suspend fun deleteFolder(id: Long) {
        withContext(Dispatchers.IO) { helper.deleteFolder(id) }
        refreshBookmarks()
    }

    suspend fun moveBookmark(bookmarkId: Long, folderId: Long?) {
        withContext(Dispatchers.IO) { helper.setBookmarkFolder(bookmarkId, folderId) }
        refreshBookmarks()
    }

    suspend fun removeBookmark(id: Long) {
        withContext(Dispatchers.IO) { helper.deleteBookmark(id) }
        refreshBookmarks()
    }

    suspend fun recordHistory(url: String, title: String) {
        if (url.isBlank()) return
        withContext(Dispatchers.IO) {
            helper.insertHistory(url, title.ifBlank { url }, System.currentTimeMillis())
        }
        refreshHistory()
    }

    suspend fun deleteHistory(id: Long) {
        withContext(Dispatchers.IO) { helper.deleteHistory(id) }
        refreshHistory()
    }

    suspend fun deleteHistoryRange(startInclusive: Long, endExclusive: Long) {
        withContext(Dispatchers.IO) {
            helper.deleteHistoryRange(startInclusive, endExclusive)
        }
        refreshHistory()
    }

    suspend fun clearHistory() {
        withContext(Dispatchers.IO) { helper.clearHistory() }
        refreshHistory()
    }

    suspend fun importBookmarks(entries: List<BookmarkHtmlEntry>): Int {
        if (entries.isEmpty()) return 0
        var imported = 0
        withContext(Dispatchers.IO) {
            entries.forEach { entry ->
                if (entry.url.isNotBlank()) {
                    helper.upsertBookmark(
                        url = entry.url,
                        title = entry.title.ifBlank { entry.url },
                        createdAt = entry.addDateSeconds?.times(1000) ?: System.currentTimeMillis(),
                        folderId = null,
                    )
                    imported += 1
                }
            }
        }
        refreshBookmarks()
        return imported
    }
}
