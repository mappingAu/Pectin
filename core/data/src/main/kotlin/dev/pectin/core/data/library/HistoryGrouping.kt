package dev.pectin.core.data.library

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class HistoryDay(
    val date: LocalDate,
    val entries: List<HistoryEntry>,
)

fun groupHistoryByDay(
    entries: List<HistoryEntry>,
    zoneId: ZoneId = ZoneId.systemDefault(),
): List<HistoryDay> = entries
    .sortedByDescending { it.visitedAt }
    .groupBy { entry ->
        Instant.ofEpochMilli(entry.visitedAt).atZone(zoneId).toLocalDate()
    }
    .map { (date, dayEntries) -> HistoryDay(date, dayEntries) }
    .sortedByDescending { it.date }
