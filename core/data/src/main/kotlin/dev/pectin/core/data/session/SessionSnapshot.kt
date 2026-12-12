package dev.pectin.core.data.session

import kotlinx.serialization.Serializable

/** Persisted across process death; only tabs that have a URL are stored. */
@Serializable
data class SessionSnapshot(
    val schemaVersion: Int = CURRENT_SCHEMA,
    val tabs: List<SessionTab> = emptyList(),
    val activeIndex: Int = 0,
) {
    companion object {
        const val CURRENT_SCHEMA: Int = 2
    }
}

@Serializable
data class SessionTab(
    val url: String,
    val title: String = "",
    val groupId: String? = null,
    val groupName: String? = null,
    val groupColor: Int = 0,
)
