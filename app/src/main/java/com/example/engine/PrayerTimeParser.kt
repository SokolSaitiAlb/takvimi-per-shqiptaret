package com.example.engine

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle

/**
 * Strict parser for canonical "HH:mm" prayer times.
 *
 * Missing values must stay missing. The legacy "00:00" sentinel is treated as
 * unavailable for backward compatibility, so it can never be interpreted as a
 * real midnight prayer time or alarm. A theoretically valid prayer exactly at
 * local midnight is therefore treated as unavailable; this tradeoff is
 * intentional until the legacy sentinel is fully retired.
 */
object PrayerTimeParser {

    const val LEGACY_MIDNIGHT_SENTINEL = "00:00"

    private val strictTimeFormatter =
        DateTimeFormatter.ofPattern("HH:mm").withResolverStyle(ResolverStyle.STRICT)

    fun parseTime(raw: String?): LocalTime? {
        val value = raw?.trim().orEmpty()
        if (value.isEmpty() || value == LEGACY_MIDNIGHT_SENTINEL) return null
        return try {
            LocalTime.parse(value, strictTimeFormatter)
        } catch (e: DateTimeParseException) {
            null
        }
    }

    fun parseDateTime(date: LocalDate, raw: String?): LocalDateTime? {
        val time = parseTime(raw) ?: return null
        return LocalDateTime.of(date, time)
    }

    fun isAvailable(raw: String?): Boolean = parseTime(raw) != null
}
