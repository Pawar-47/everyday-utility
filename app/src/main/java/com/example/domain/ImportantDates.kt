package com.example.domain

import com.example.data.local.ImportantDateEntity
import java.time.LocalDate

internal fun importantOccurrenceInYear(item: ImportantDateEntity, year: Int): LocalDate? {
    if (item.month !in 1..12 || item.dayOfMonth !in 1..31) return null
    val lastDay = java.time.YearMonth.of(year, item.month).lengthOfMonth()
    if (item.dayOfMonth > lastDay && !(item.month == 2 && item.dayOfMonth == 29)) return null
    return LocalDate.of(year, item.month, minOf(item.dayOfMonth, lastDay))
}

internal fun nextImportantOccurrence(item: ImportantDateEntity, from: LocalDate): LocalDate? {
    val inYear = importantOccurrenceInYear(item, from.year) ?: return null
    return if (inYear.isBefore(from)) importantOccurrenceInYear(item, from.year + 1) else inYear
}
