package com.solarcleaner.app.ui

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val zone get() = ZoneId.systemDefault()
private val dateTime = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm:ss", Locale.getDefault())
private val timeOnly = DateTimeFormatter.ofPattern("HH:mm:ss", Locale.getDefault())
private val dayOnly = DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.getDefault())

fun formatDateTime(epochMs: Long): String = dateTime.format(Instant.ofEpochMilli(epochMs).atZone(zone))
fun formatTime(epochMs: Long): String = timeOnly.format(Instant.ofEpochMilli(epochMs).atZone(zone))
fun formatDay(epochMs: Long): String = dayOnly.format(Instant.ofEpochMilli(epochMs).atZone(zone))
fun dayKey(epochMs: Long): Long = Instant.ofEpochMilli(epochMs).atZone(zone).toLocalDate().toEpochDay()

/** "3 s ago", "2 min ago" ... */
fun formatAgo(epochMs: Long, now: Long): String {
    val s = ((now - epochMs) / 1000).coerceAtLeast(0)
    return when {
        s < 2 -> "just now"
        s < 60 -> "$s s ago"
        s < 3600 -> "${s / 60} min ago"
        s < 86400 -> "${s / 3600} h ago"
        else -> "${s / 86400} d ago"
    }
}

fun String.capitalizeWords(): String =
    replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
