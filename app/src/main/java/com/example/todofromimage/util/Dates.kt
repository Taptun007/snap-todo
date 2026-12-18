package com.example.todofromimage.util

import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Accepts "YYYY-MM-DD" only; returns canonical form or null. */
fun cleanDate(raw: String?): String? {
    val value = raw?.trim().orEmpty()
    if (value.isEmpty()) return null
    return runCatching { LocalDate.parse(value, DateTimeFormatter.ISO_LOCAL_DATE).toString() }.getOrNull()
}

/** Accepts "HH:mm", "H:mm", "h:mm a", "h a"; returns "HH:mm" or null. */
fun cleanTime(raw: String?): String? {
    val value = raw?.trim()?.replace(".", ":").orEmpty()
    if (value.isEmpty()) return null
    val candidates = listOf(value, value.uppercase(Locale.US))
    for (candidate in candidates) {
        for (pattern in listOf("HH:mm", "H:mm", "h:mm a", "h:mma", "h a", "ha")) {
            val parsed = runCatching {
                LocalTime.parse(candidate, DateTimeFormatter.ofPattern(pattern, Locale.US))
            }.getOrNull()
            if (parsed != null) return parsed.format(DateTimeFormatter.ofPattern("HH:mm"))
        }
    }
    return null
}

/** e.g. "Today · 09:00", "Tomorrow", "Fri, Dec 19 · 14:30", "Anytime". */
fun scheduleLabel(date: String?, time: String?): String {
    val day = cleanDate(date)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    val clock = cleanTime(time)
    val today = LocalDate.now()
    val datePart = when {
        day == null -> null
        day == today -> "Today"
        day == today.plusDays(1) -> "Tomorrow"
        day.year == today.year -> day.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US))
        else -> day.format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US))
    }
    return listOfNotNull(datePart, clock).joinToString(" · ").ifEmpty { "Anytime" }
}
