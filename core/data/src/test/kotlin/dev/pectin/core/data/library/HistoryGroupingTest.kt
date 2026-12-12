package dev.pectin.core.data.library

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class HistoryGroupingTest {
    @Test
    fun groupsByLocalDayNewestFirst() {
        val zone = ZoneId.of("Asia/Shanghai")
        val older = ZonedDateTime.of(2026, 12, 10, 23, 0, 0, 0, zone)
            .toInstant().toEpochMilli()
        val newer = ZonedDateTime.of(2026, 12, 12, 8, 0, 0, 0, zone)
            .toInstant().toEpochMilli()
        val newerSameDay = ZonedDateTime.of(2026, 12, 12, 9, 0, 0, 0, zone)
            .toInstant().toEpochMilli()
        val entries = listOf(
            HistoryEntry(1, "https://old.example", "Old", older),
            HistoryEntry(2, "https://new.example", "New", newer),
            HistoryEntry(3, "https://new2.example", "New 2", newerSameDay),
        )
        val days = groupHistoryByDay(entries, zone)
        assertEquals(2, days.size)
        assertEquals(LocalDate.of(2026, 12, 12), days[0].date)
        assertEquals(2, days[0].entries.size)
        assertEquals(LocalDate.of(2026, 12, 10), days[1].date)
    }
}
