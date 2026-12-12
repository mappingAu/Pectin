package dev.pectin.browser.download

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class DownloadRepository(context: Context) {
    private val store = DownloadStore(context)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val writeMutex = Mutex()

    private val _items = MutableStateFlow<List<DownloadItem>>(emptyList())
    val items: StateFlow<List<DownloadItem>> = _items.asStateFlow()

    init {
        scope.launch { loadAndRecover() }
    }

    private suspend fun loadAndRecover() = withContext(Dispatchers.IO) {
        val loaded = store.all().map { item ->
            if (item.status == DownloadStatus.RUNNING) {
                val queued = item.copy(
                    status = DownloadStatus.QUEUED,
                    error = "Interrupted; queued to resume.",
                    updatedAt = System.currentTimeMillis(),
                )
                store.update(queued)
                queued
            } else {
                item
            }
        }
        _items.value = loaded
    }

    suspend fun create(
        url: String,
        fileName: String,
        mimeType: String,
        contentLength: Long,
    ): DownloadItem = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val item = DownloadItem(
            id = 0,
            url = url,
            fileName = fileName,
            mimeType = mimeType,
            contentLength = contentLength,
            bytesDownloaded = 0,
            status = DownloadStatus.QUEUED,
            createdAt = now,
            updatedAt = now,
        )
        val id = store.insert(item)
        val inserted = item.copy(id = id)
        _items.value = listOf(inserted) + _items.value
        inserted
    }

    suspend fun update(id: Long, transform: (DownloadItem) -> DownloadItem): DownloadItem? =
        withContext(Dispatchers.IO) {
            writeMutex.withLock {
                val current = _items.value.firstOrNull { it.id == id } ?: return@withLock null
                val updated = transform(current).copy(updatedAt = System.currentTimeMillis())
                store.update(updated)
                _items.value = _items.value.map { if (it.id == id) updated else it }
                updated
            }
        }

    suspend fun delete(id: Long) = withContext(Dispatchers.IO) {
        writeMutex.withLock {
            store.delete(id)
            _items.value = _items.value.filterNot { it.id == id }
        }
    }

    suspend fun clearCompleted() = withContext(Dispatchers.IO) {
        writeMutex.withLock {
            store.deleteCompleted()
            _items.value = _items.value.filterNot {
                it.status == DownloadStatus.COMPLETED || it.status == DownloadStatus.CANCELED
            }
        }
    }

    fun latest(id: Long): DownloadItem? = _items.value.firstOrNull { it.id == id }
}
