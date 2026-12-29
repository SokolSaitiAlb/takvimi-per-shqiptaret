package com.example.data.kmsh

/**
 * Selectable prayer-time source.
 *
 * REGIONAL_CALCULATION keeps the existing independent regional calculation exactly as it is today.
 * KMSH_OFFICIAL uses the official KMSH API (via Supabase Edge Function) for supported cities.
 *
 * This is a source-selection value only; it does not alter the Prayer Engine or its algorithms.
 */
enum class PrayerTimeSource {
    REGIONAL_CALCULATION,
    KMSH_OFFICIAL;

    companion object {
        fun fromPersisted(value: String?): PrayerTimeSource =
            entries.firstOrNull { it.name == value } ?: REGIONAL_CALCULATION
    }
}