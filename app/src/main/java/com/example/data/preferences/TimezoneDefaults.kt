package com.example.data.preferences

import java.time.ZoneId

/**
 * Shared, validated timezone defaults.
 *
 * These are configuration defaults only. They never resolve a location to a zone:
 * the authoritative location-to-zone decision stays in the canonical prayer context.
 * Every identifier in [DEFAULT_TIMEZONE_BY_COUNTRY] is a valid IANA zone id.
 */
internal const val FALLBACK_TIMEZONE = "Europe/Belgrade"

/**
 * Country defaults for the countries the app supports with a single civil timezone.
 * The values match the canonical context fallback for the same country codes.
 */
internal val DEFAULT_TIMEZONE_BY_COUNTRY: Map<String, String> = mapOf(
    "xk" to "Europe/Belgrade",
    "rs" to "Europe/Belgrade",
    "gb" to "Europe/London",
    "al" to "Europe/Tirane",
    "mk" to "Europe/Skopje",
    "me" to "Europe/Podgorica",
    "de" to "Europe/Berlin"
)

/**
 * The default zone for a country code. Unknown or blank countries use the canonical
 * fallback. The result is always a valid IANA zone id.
 */
internal fun defaultTimezoneFor(countryCode: String?): String =
    DEFAULT_TIMEZONE_BY_COUNTRY[countryCode?.trim()?.lowercase()] ?: FALLBACK_TIMEZONE

/**
 * Validates a timezone identifier against the runtime IANA zone database.
 * A blank or malformed identifier is not a valid zone.
 */
internal fun isValidTimezoneId(timezoneId: String?): Boolean {
    if (timezoneId.isNullOrBlank()) return false
    return try {
        ZoneId.of(timezoneId.trim())
        true
    } catch (e: Exception) {
        false
    }
}
