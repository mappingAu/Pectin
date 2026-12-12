package dev.pectin.core.data.session

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class SessionSnapshotTest {
    @Test
    fun roundTripsSession() {
        val snapshot = SessionSnapshot(
            tabs = listOf(SessionTab("https://example.com", "Example")),
            activeIndex = 0,
        )
        val json = Json.encodeToString(SessionSnapshot.serializer(), snapshot)
        val decoded = Json.decodeFromString(SessionSnapshot.serializer(), json)
        assertEquals(snapshot, decoded)
    }

    @Test
    fun defaultIsEmpty() {
        assertEquals(emptyList<SessionTab>(), SessionSnapshot().tabs)
    }
}
