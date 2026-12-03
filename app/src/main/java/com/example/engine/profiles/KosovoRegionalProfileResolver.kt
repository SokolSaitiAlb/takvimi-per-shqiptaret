package com.example.engine.profiles

/**
 * Resolver for Kosovo Regional Prayer Profiles with deterministic precedence:
 *
 * 1. Explicit manually selected city/profile (by profileId or explicit match)
 * 2. Exact recognized locality from automatic location
 * 3. Known municipality mapping (locality -> municipality -> profile)
 * 4. Documented regional profile
 * 5. KosovoDefault (for uncovered Kosovo municipalities / geo-bounds)
 *
 * Strictly avoids ambiguous fuzzy matching that could misassign municipalities.
 */
object KosovoRegionalProfileResolver {

    /**
     * Resolves a KosovoRegionalPrayerProfile given location attributes.
     *
     * @param countryCode ISO or text country representation (e.g. "xk", "kosovo")
     * @param locality City / village / locality name from geocoder or user selection
     * @param municipality Administrative area / municipality name (if distinct from locality)
     * @param profileId Explicit profile identifier if previously stored
     * @param latitude Device GPS latitude
     * @param longitude Device GPS longitude
     */
    fun resolve(
        countryCode: String?,
        locality: String?,
        municipality: String? = null,
        profileId: String? = null,
        latitude: Double? = null,
        longitude: Double? = null
    ): KosovoRegionalPrayerProfile? {
        // 1. Explicit profile ID match (Manual location or saved profile)
        if (!profileId.isNullOrBlank()) {
            val matchedById = KosovoRegionalPrayerProfile.ALL_PROFILES.firstOrNull {
                it.profileId.equals(profileId.trim(), ignoreCase = true)
            }
            if (matchedById != null) {
                return matchedById
            }
        }

        val normLocality = locality?.trim()?.lowercase() ?: ""
        val normMunicipality = municipality?.trim()?.lowercase() ?: ""
        val normCountry = countryCode?.trim()?.lowercase() ?: ""

        // Check if explicitly non-Kosovo country
        if (normCountry.isNotEmpty() && normCountry in listOf("rs", "serbia", "srbija", "al", "albania", "shqiperi", "shqipëri", "mk", "macedonia", "maqedoni", "me", "montenegro", "mali i zi")) {
            return null
        }

        // 2. Exact recognized locality match
        if (normLocality.isNotEmpty()) {
            val matchedByLocality = matchNameToProfile(normLocality)
            if (matchedByLocality != null) {
                return matchedByLocality
            }
        }

        // 3. Known administrative municipality mapping (e.g., GPS returns village locality "Nëntë Jugoviqë" with municipality "Prishtinë")
        if (normMunicipality.isNotEmpty() && normMunicipality != normLocality) {
            val matchedByMunicipality = matchNameToProfile(normMunicipality)
            if (matchedByMunicipality != null) {
                return matchedByMunicipality
            }
        }

        // 4. Regional Profile matching (Presheva, Sharri, etc.)
        val candidateName = if (normLocality.isNotEmpty()) normLocality else normMunicipality
        if (candidateName.isNotEmpty()) {
            val regMatch = matchRegionalGroup(candidateName)
            if (regMatch != null) {
                return regMatch
            }
        }

        // 5. Check if location belongs to Kosovo by country code or geographic bounds
        val isKosovoCountry = normCountry == "xk" || normCountry == "kosovo" || normCountry == "kosova"
        val isKosovoGeo = if (latitude != null && longitude != null) {
            latitude in 41.85..43.30 && longitude in 20.00..21.85
        } else false

        if (isKosovoCountry || isKosovoGeo) {
            return KosovoRegionalPrayerProfile.KosovoDefault
        }

        // Location is not in Kosovo and has no recognized profile
        return null
    }

    /**
     * Backward-compatible overload for existing 2-parameter and 4-parameter calls.
     */
    fun resolve(
        countryCode: String?,
        cityOrLocalityName: String?,
        latitude: Double? = null,
        longitude: Double? = null
    ): KosovoRegionalPrayerProfile? {
        return resolve(
            countryCode = countryCode,
            locality = cityOrLocalityName,
            municipality = null,
            profileId = null,
            latitude = latitude,
            longitude = longitude
        )
    }

    /**
     * Matches a normalized name string (locality or municipality) against known profiles deterministically.
     */
    private fun matchNameToProfile(name: String): KosovoRegionalPrayerProfile? {
        // Direct match against profile identifiers & display names
        for (profile in KosovoRegionalPrayerProfile.ALL_PROFILES) {
            if (profile.profileId == "kosovo_default") continue

            if (profile.profileId.equals(name, ignoreCase = true) ||
                profile.displayNameSq.equals(name, ignoreCase = true) ||
                profile.municipality.equals(name, ignoreCase = true) ||
                profile.locality.equals(name, ignoreCase = true)
            ) {
                return profile
            }

            if (profile.localityPattern != null && name.matches(Regex(profile.localityPattern))) {
                return profile
            }
        }

        // Deterministic aliases for NamazVakti / administrative names
        return when {
            // Prishtina (ID: 20888, Offset: -1)
            name in listOf("prishtine", "prishtinë", "prishtina", "pristina", "priština") ->
                KosovoRegionalPrayerProfile.Prishtina

            // Ferizaj (ID: 43564, Offset: -1)
            name in listOf("ferizaj", "ferizaji", "urosevac", "uroševac") ->
                KosovoRegionalPrayerProfile.Ferizaj

            // Gjilan (ID: 43566, Offset: -1)
            name in listOf("gjilan", "gjilani", "gnjilane") ->
                KosovoRegionalPrayerProfile.Gjilan

            // Podujeva (ID: 138233, Offset: -1)
            name in listOf("podujeve", "podujevë", "podujeva", "besiane", "besianë", "besiana") ->
                KosovoRegionalPrayerProfile.Podujeva

            // Vushtrri (ID: 138232, Offset: -1)
            name in listOf("vushtrri", "vushtrria", "vucitrn", "vučitrn") ->
                KosovoRegionalPrayerProfile.Vushtrria

            // Dragash / Sharri (ID: 43587, Offset: +2)
            name in listOf("sharr", "sharri", "dragash", "dragashi", "dragaš", "dragashe") ->
                KosovoRegionalPrayerProfile.Sharri

            // Gjakovë (ID: 43563)
            name in listOf("gjakove", "gjakovë", "gjakova", "dakovica", "đakovica") ->
                KosovoRegionalPrayerProfile.Gjakova

            // Prizren (ID: 20886)
            name in listOf("prizren", "prizreni") ->
                KosovoRegionalPrayerProfile.Prizren

            // Pejë (ID: 43574)
            name in listOf("peje", "pejë", "peja", "pec", "peć") ->
                KosovoRegionalPrayerProfile.Peja

            // Mitrovicë (ID: 20887)
            name in listOf("mitrovice", "mitrovicë", "mitrovica", "kosovska mitrovica") ->
                KosovoRegionalPrayerProfile.Mitrovica

            // Drenas (ID: 138234)
            name in listOf("drenas", "drenasi", "gllogoc", "gllogoci", "glogovac") ->
                KosovoRegionalPrayerProfile.Drenas

            // Rahovec (ID: 138222)
            name in listOf("rahovec", "rahoveci", "orahovac") ->
                KosovoRegionalPrayerProfile.Rahovec

            // Suharekë (ID: 138223)
            name in listOf("suhareke", "suharekë", "suhareka", "therande", "therandë", "theranda", "suva reka") ->
                KosovoRegionalPrayerProfile.Suhareka

            // Viti (ID: 138221)
            name in listOf("viti", "vitia", "vitina") ->
                KosovoRegionalPrayerProfile.Viti

            // Kamenicë (ID: 138229)
            name in listOf("kamenice", "kamenicë", "kamenica", "dardane", "dardanë", "dardana", "kosovska kamenica") ->
                KosovoRegionalPrayerProfile.Kamenica

            // Kaçanik (ID: 138226)
            name in listOf("kacanik", "kaçanik", "kacaniku", "kaçaniku", "kačanik") ->
                KosovoRegionalPrayerProfile.Kacanik

            // Obiliq (ID: 138230)
            name in listOf("obiliq", "obiliqi", "obilic", "obilić", "kastriot", "kastrioti") ->
                KosovoRegionalPrayerProfile.Obiliq

            // Lipjan (ID: 138228)
            name in listOf("lipjan", "lipjani", "lipljan") ->
                KosovoRegionalPrayerProfile.Lipjan

            // Skenderaj (ID: 68809)
            name in listOf("skenderaj", "skënderaj", "skenderaji", "skënderaji", "srbica") ->
                KosovoRegionalPrayerProfile.Skenderaj

            // Shtërpcë (ID: 138225)
            name in listOf("shterpce", "shtërpcë", "shterpca", "shtërpca", "strpce", "štrpce") ->
                KosovoRegionalPrayerProfile.Shterpce

            // Hani i Elezit (ID: 138227)
            name in listOf("hani i elezit", "elezit", "general jankovic", "djeneral jankovic") ->
                KosovoRegionalPrayerProfile.HaniIElezit

            // Fushë Kosovë (ID: 138231)
            name in listOf("fushe kosove", "fushë kosovë", "fushe kosova", "fushë kosova", "kosovo polje") ->
                KosovoRegionalPrayerProfile.FusheKosova

            // Mamushë (ID: 138224)
            name in listOf("mamushe", "mamushë", "mamusha", "mamousha") ->
                KosovoRegionalPrayerProfile.Mamusha

            // Preshevë (Documented offset: -2)
            name in listOf("presheve", "preshevë", "presheva", "presevo", "preševo") ->
                KosovoRegionalPrayerProfile.Presheva

            else -> null
        }
    }

    private fun matchRegionalGroup(name: String): KosovoRegionalPrayerProfile? {
        return when {
            name.contains("sharr") || name.contains("dragash") -> KosovoRegionalPrayerProfile.Sharri
            name.contains("ferizaj") || name.contains("urosevac") -> KosovoRegionalPrayerProfile.Ferizaj
            name.contains("gjilan") || name.contains("gnjilane") -> KosovoRegionalPrayerProfile.Gjilan
            name.contains("podujev") || name.contains("besian") -> KosovoRegionalPrayerProfile.Podujeva
            name.contains("vushtrri") || name.contains("vucitrn") -> KosovoRegionalPrayerProfile.Vushtrria
            name.contains("preshev") || name.contains("presevo") -> KosovoRegionalPrayerProfile.Presheva
            name.contains("prishtin") || name.contains("pristina") -> KosovoRegionalPrayerProfile.Prishtina
            else -> null
        }
    }

    fun getProfileById(id: String): KosovoRegionalPrayerProfile {
        return KosovoRegionalPrayerProfile.ALL_PROFILES.find { it.profileId.equals(id, ignoreCase = true) }
            ?: KosovoRegionalPrayerProfile.KosovoDefault
    }
}
