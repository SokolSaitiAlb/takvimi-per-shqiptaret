package com.example.data.timezone

import java.time.ZoneId

/**
 * Resolves a coordinate pair to the IANA time zone that applies at that position.
 *
 * Implementations must never infer a zone from a country code alone: a country can
 * span several zones, so only a real coordinate-to-zone lookup is acceptable.
 */
interface TimezoneResolver {

    /**
     * Resolves the zone for a coordinate pair.
     *
     * @return the matching [ZoneId], or `null` when the position cannot be resolved
     *   unambiguously (for example an open sea position or an invalid coordinate).
     */
    fun resolve(latitude: Double, longitude: Double): ZoneId?
}
