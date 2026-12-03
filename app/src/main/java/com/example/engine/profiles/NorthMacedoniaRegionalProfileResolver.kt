package com.example.engine.profiles

import java.text.Normalizer

/**
 * Resolver for North Macedonia prayer profiles with deterministic precedence:
 *
 * 1. Country code validation (must match "mk", "macedonia", "makedonija", "maqedoni", "maqedonia e veriut", or null/blank)
 * 2. Explicit profile ID match (e.g., "tetovo", "skopje", "ohrid", "bitola")
 * 3. Exact recognized locality from automatic location or user selection
 * 4. Exact recognized municipality mapping
 * 5. Alias and linguistic variant match (Albanian, Macedonian Cyrillic, Turkish, Latin without diacritics)
 * 6. Geographic proximity fallback (if coordinates are within North Macedonia bounding box)
 * 7. Explicit NorthMacedoniaDefault fallback ONLY for confirmed North Macedonia country code
 *
 * Strictly rejects foreign country codes (xk, rs, al, me).
 */
object NorthMacedoniaRegionalProfileResolver {

    private val REJECTED_COUNTRIES = setOf(
        "xk", "kosovo", "kosova",
        "rs", "serbia", "srbija", "serbi",
        "al", "albania", "shqiperi", "shqipëri",
        "me", "montenegro", "mali i zi", "crna gora"
    )

    private val ACCEPTED_COUNTRIES = setOf(
        "mk", "mkd", "macedonia", "north macedonia", "north_macedonia",
        "makedonija", "makedoni", "maqedoni", "maqedonia", "maqedonia e veriut",
        "северна македонија", "македонија"
    )

    fun resolve(
        countryCode: String?,
        locality: String?,
        municipality: String? = null,
        profileId: String? = null,
        latitude: Double? = null,
        longitude: Double? = null
    ): NorthMacedoniaRegionalPrayerProfile? {
        val normCountry = countryCode?.trim()?.lowercase() ?: ""

        // 1. Explicit foreign country rejection
        if (normCountry.isNotEmpty() && normCountry in REJECTED_COUNTRIES) {
            return null
        }

        // 2. Explicit profile ID match
        if (!profileId.isNullOrBlank()) {
            val matchedById = NorthMacedoniaRegionalPrayerProfile.ALL_PROFILES.firstOrNull {
                it.profileId.equals(profileId.trim(), ignoreCase = true)
            }
            if (matchedById != null && matchedById.isResolvable) {
                return matchedById
            }
            if (profileId.trim().equals("north_macedonia_default", ignoreCase = true) ||
                profileId.trim().equals("mk_default", ignoreCase = true)) {
                return NorthMacedoniaRegionalPrayerProfile.NorthMacedoniaDefault
            }
        }

        val normLocality = locality?.trim()?.lowercase() ?: ""
        val normMunicipality = municipality?.trim()?.lowercase() ?: ""

        // 3. Exact recognized locality match
        if (normLocality.isNotEmpty()) {
            val matchedByLocality = matchNameToProfile(normLocality)
            if (matchedByLocality != null) {
                return if (matchedByLocality.isResolvable) matchedByLocality else null
            }
        }

        // 4. Exact recognized municipality match
        if (normMunicipality.isNotEmpty() && normMunicipality != normLocality) {
            val matchedByMunicipality = matchNameToProfile(normMunicipality)
            if (matchedByMunicipality != null) {
                return if (matchedByMunicipality.isResolvable) matchedByMunicipality else null
            }
        }

        // 5. Geographic proximity fallback (North Macedonia bounding box: Lat 40.85..42.40, Lng 20.45..23.05)
        if (latitude != null && longitude != null) {
            if (latitude in 40.85..42.40 && longitude in 20.45..23.05) {
                val nearest = findNearestProfile(latitude, longitude)
                if (nearest != null) {
                    return nearest
                }
                if (normCountry.isNotEmpty() && normCountry in ACCEPTED_COUNTRIES) {
                    return NorthMacedoniaRegionalPrayerProfile.NorthMacedoniaDefault
                }
            }
        }

        // 6. Default fallback ONLY if country is explicitly North Macedonia and no conflicting unresolvable locality was provided
        if (normCountry.isNotEmpty() && normCountry in ACCEPTED_COUNTRIES && normLocality.isEmpty()) {
            return NorthMacedoniaRegionalPrayerProfile.NorthMacedoniaDefault
        }

        return null
    }

    fun resolve(
        countryCode: String?,
        cityOrLocality: String?
    ): NorthMacedoniaRegionalPrayerProfile? {
        return resolve(
            countryCode = countryCode,
            locality = cityOrLocality,
            municipality = null,
            profileId = null,
            latitude = null,
            longitude = null
        )
    }

    private fun matchNameToProfile(rawName: String): NorthMacedoniaRegionalPrayerProfile? {
        val clean = stripDiacritics(rawName.lowercase().trim())
        val rawLower = rawName.lowercase().trim()

        for (profile in NorthMacedoniaRegionalPrayerProfile.ALL_PROFILES) {
            if (!profile.isResolvable) continue

            if (profile.profileId.equals(clean, ignoreCase = true)) {
                return profile
            }
            if (stripDiacritics(profile.displayName.lowercase()) == clean || profile.displayName.equals(rawName, ignoreCase = true)) {
                return profile
            }
            if (stripDiacritics(profile.displayNameSq.lowercase()) == clean || profile.displayNameSq.equals(rawName, ignoreCase = true)) {
                return profile
            }
            if (stripDiacritics(profile.nativeName.lowercase()) == clean || profile.nativeName.equals(rawName, ignoreCase = true) || profile.nativeName.lowercase() == rawLower) {
                return profile
            }
            for (alias in profile.aliases) {
                if (stripDiacritics(alias.lowercase()) == clean || alias.equals(rawName, ignoreCase = true) || alias.lowercase() == rawLower) {
                    return profile
                }
            }
        }
        return null
    }

    private fun findNearestProfile(lat: Double, lng: Double): NorthMacedoniaRegionalPrayerProfile? {
        var minDistance = Double.MAX_VALUE
        var closest: NorthMacedoniaRegionalPrayerProfile? = null

        for (profile in NorthMacedoniaRegionalPrayerProfile.ALL_PROFILES) {
            if (!profile.isResolvable || !profile.hasValidCoordinates) continue
            val dLat = profile.latitude!! - lat
            val dLng = profile.longitude!! - lng
            val dist = dLat * dLat + dLng * dLng
            if (dist < minDistance) {
                minDistance = dist
                closest = profile
            }
        }
        return closest
    }

    private fun stripDiacritics(input: String): String {
        val normalized = Normalizer.normalize(input, Normalizer.Form.NFD)
        return normalized.replace("\\p{InCombiningDiacriticalMarks}+".toRegex(), "")
            .replace("ë", "e")
            .replace("ç", "c")
            .replace("š", "s")
            .replace("č", "c")
            .replace("ć", "c")
            .replace("ž", "z")
            .replace("đ", "dj")
    }
}
