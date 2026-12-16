package com.example.turnipcrossing.domain

import java.time.LocalDate

enum class CountSpan {
    ALL,
    YEAR,
    MONTH,
    WEEK,
    RANGE,
}

data class CountWindow(
    val start: LocalDate,
    val endInclusive: LocalDate,
)

fun countWindow(
    span: CountSpan,
    anchor: LocalDate,
    rangeStart: LocalDate,
    rangeEnd: LocalDate,
): CountWindow? = when (span) {
    CountSpan.ALL -> null
    CountSpan.YEAR -> CountWindow(
        anchor.withDayOfYear(1),
        anchor.withDayOfYear(anchor.lengthOfYear()),
    )
    CountSpan.MONTH -> CountWindow(
        anchor.withDayOfMonth(1),
        anchor.withDayOfMonth(anchor.lengthOfMonth()),
    )
    CountSpan.WEEK -> {
        val daysFromSunday = (anchor.dayOfWeek.value % 7).toLong()
        val start = anchor.minusDays(daysFromSunday)
        CountWindow(start, start.plusDays(6))
    }
    CountSpan.RANGE -> {
        val start = minOf(rangeStart, rangeEnd)
        val end = maxOf(rangeStart, rangeEnd)
        CountWindow(start, end)
    }
}

fun isoDateInWindow(iso: String, window: CountWindow?): Boolean {
    if (window == null) return true
    val date = runCatching { LocalDate.parse(iso) }.getOrNull() ?: return false
    return !date.isBefore(window.start) && !date.isAfter(window.endInclusive)
}
