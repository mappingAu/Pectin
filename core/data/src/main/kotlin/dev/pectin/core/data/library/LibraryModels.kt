package dev.pectin.core.data.library

data class Bookmark(
    val id: Long,
    val url: String,
    val title: String,
    val createdAt: Long,
)

data class HistoryEntry(
    val id: Long,
    val url: String,
    val title: String,
    val visitedAt: Long,
)
