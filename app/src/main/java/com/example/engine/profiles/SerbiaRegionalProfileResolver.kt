package com.example.engine.profiles

/**
 * Deterministic Profile Resolver for Serbia (CountryID=234):
 *
 * Precedence:
 * 1. Explicit profileId matching a Serbia profile.
 * 2. Exact locality name or known alias (e.g. "Preshevë" / "Preševo", "Beograd" / "Belgrade", "Novi Pazar", "Niš" / "Nisan").
 * 3. Administrative municipality name or known alias.
 * 4. In-country geographical bounds or country code -> SerbiaDefault (Beograd).
 * 5. Returns null if the location is outside Serbia.
 *
 * CRITICAL ISOLATION:
 * - Does NOT apply Kosovo regional profiles or offsets.
 * - Does NOT apply Albania, North Macedonia, or Montenegro datasets.
 * - Ensures timezone is consistently "Europe/Belgrade".
 */
object SerbiaRegionalProfileResolver {

    fun resolve(
        countryCode: String?,
        locality: String?,
        municipality: String? = null,
        profileId: String? = null,
        latitude: Double? = null,
        longitude: Double? = null
    ): SerbiaRegionalPrayerProfile? {
        val normCountry = countryCode?.trim()?.lowercase() ?: ""
        val normLocality = locality?.trim()?.lowercase() ?: ""
        val normMunicipality = municipality?.trim()?.lowercase() ?: ""

        // 1. Explicit profile ID match
        if (!profileId.isNullOrBlank()) {
            val matchedById = SerbiaRegionalPrayerProfile.ALL_PROFILES.firstOrNull {
                it.profileId.equals(profileId.trim(), ignoreCase = true)
            }
            if (matchedById != null) {
                return matchedById
            }
            if (profileId.equals("serbia_default", ignoreCase = true)) {
                return SerbiaRegionalPrayerProfile.SerbiaDefault
            }
        }

        // Check if explicitly non-Serbia country
        if (normCountry.isNotEmpty() && normCountry in listOf("xk", "kosovo", "kosova", "al", "albania", "shqiperi", "mk", "macedonia", "me", "montenegro")) {
            return null
        }

        // 2. Exact recognized locality match
        if (normLocality.isNotEmpty()) {
            val matchedByLocality = matchNameToProfile(normLocality)
            if (matchedByLocality != null) {
                return matchedByLocality
            }
        }

        // 3. Municipality match
        if (normMunicipality.isNotEmpty() && normMunicipality != normLocality) {
            val matchedByMunicipality = matchNameToProfile(normMunicipality)
            if (matchedByMunicipality != null) {
                return matchedByMunicipality
            }
        }

        // 4. In-country check (Country Code or GPS Bounds)
        val isSerbiaCountry = normCountry in listOf("rs", "serbia", "srbija", "srb", "serbi")
        val isSerbiaGeo = if (latitude != null && longitude != null) {
            // Geographic bounding box for Serbia (approx 41.85 to 46.20 N, 18.80 to 23.05 E)
            // Note: Exclude core Kosovo bbox (41.85..43.30 N, 20.00..21.85 E) unless country code is explicitly rs
            if (normCountry == "xk" || normCountry == "kosovo") {
                false
            } else {
                latitude in 42.20..46.20 && longitude in 18.80..23.05
            }
        } else false

        if (isSerbiaCountry || isSerbiaGeo) {
            return SerbiaRegionalPrayerProfile.SerbiaDefault
        }

        return null
    }

    fun resolve(
        countryCode: String?,
        cityOrLocalityName: String?,
        latitude: Double? = null,
        longitude: Double? = null
    ): SerbiaRegionalPrayerProfile? {
        return resolve(
            countryCode = countryCode,
            locality = cityOrLocalityName,
            municipality = null,
            profileId = null,
            latitude = latitude,
            longitude = longitude
        )
    }

    private fun matchNameToProfile(rawName: String): SerbiaRegionalPrayerProfile? {
        val clean = rawName.trim().lowercase()
            .replace("ç", "c")
            .replace("č", "c")
            .replace("ć", "c")
            .replace("đ", "dj")
            .replace("š", "s")
            .replace("ž", "z")
            .replace("ë", "e")
            .replace("-", "")
            .replace(" ", "")

        // Check exact profileId or normalized profileId
        for (profile in SerbiaRegionalPrayerProfile.ALL_PROFILES) {
            val pIdClean = profile.profileId.replace("_", "").lowercase()
            if (clean == pIdClean) return profile

            val dNameClean = profile.displayName.lowercase()
                .replace("ç", "c").replace("č", "c").replace("ć", "c").replace("đ", "dj").replace("š", "s").replace("ž", "z").replace("ë", "e").replace("-", "").replace(" ", "")
            if (clean == dNameClean) return profile

            val nativeClean = profile.nativeName.lowercase()
                .replace("ç", "c").replace("č", "c").replace("ć", "c").replace("đ", "dj").replace("š", "s").replace("ž", "z").replace("ë", "e").replace("-", "").replace(" ", "")
            if (clean == nativeClean) return profile

            val sqClean = profile.displayNameSq.lowercase()
                .replace("ç", "c").replace("č", "c").replace("ć", "c").replace("đ", "dj").replace("š", "s").replace("ž", "z").replace("ë", "e").replace("-", "").replace(" ", "")
            if (clean == sqClean) return profile

            for (alias in profile.aliases) {
                val aliasClean = alias.lowercase()
                    .replace("ç", "c").replace("č", "c").replace("ć", "c").replace("đ", "dj").replace("š", "s").replace("ž", "z").replace("ë", "e").replace("-", "").replace(" ", "")
                if (clean == aliasClean) return profile
            }
        }

        return null
    }
}
