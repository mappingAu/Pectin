package dev.pectin.core.data.sync

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class SyncStatus {
    NotConfigured,
    Idle,
    Syncing,
    Error,
}

/**
 * P1 sync seam. The shipping build has no account backend; this interface keeps
 * bookmark/history sync replaceable without touching UI or repository code.
 */
interface SyncService {
    val status: StateFlow<SyncStatus>
    suspend fun syncNow(): Result<Unit>
}

class NoopSyncService : SyncService {
    private val _status = MutableStateFlow(SyncStatus.NotConfigured)
    override val status: StateFlow<SyncStatus> = _status.asStateFlow()

    override suspend fun syncNow(): Result<Unit> =
        Result.failure(UnsupportedOperationException("Sync is not configured"))
}
