package com.example.engine.profiles

/**
 * Status enum indicating the calculation profile type and regional reference status.
 */
enum class RegionalProfileStatus {
    /**
     * Regional reference and astronomical approximation using standard MWL (18°/17°)
     * with documented regional difference metadata.
     */
    APPROXIMATION_ONLY,

    /**
     * Exact table values read directly from a local timetable dataset.
     */
    EXACT_PUBLISHED_TABLE,

    /**
     * Pure astronomical calculation according to Muslim World League without regional offsets.
     */
    ASTRONOMICAL_MWL
}

/**
 * Strongly typed model representing the Kosovo regional prayer profile system,
 * containing administrative city taxonomy, regional metadata, and reference coordinates.
 *
 * IMPORTANT ARCHITECTURAL NOTE:
 * - This profile represents REGIONAL REFERENCE & METADATA.
 * - Compatibility status is explicitly [RegionalProfileStatus.APPROXIMATION_ONLY].
 * - The astronomical engine provides independent calculations based on geographic coordinates.
 * - Temkin (1.5° = 6 min) is preserved strictly as documented reference metadata.
 *
 * SOURCE A — REGIONAL GEOGRAPHIC REFERENCE:
 * - Publisher: Takvimi për Shqiptarët
 * - Reference coordinates: 42.5° N, 21.0° E
 * - Temkin: 1.5° = 6 minutes (documented metadata)
 * - Documented regional differences:
 *   Sharri = +2 min
 *   Ferizaj = -1 min
 *   Gjilan = -1 min
 *   Prishtina = -1 min
 *   Podujeva = -1 min
 *   Vushtrria = -1 min
 *   Presheva = -2 min
 *   Base / default = 0 min
 *
 * SOURCE B — NAMAZVAKTI:
 * - Reference city-level profile list (CountryID=226)
 * - Reference identifiers stored without overwriting administrative IDs.
 */
data class KosovoRegionalPrayerProfile(
    val profileId: String,
    val displayNameSq: String,
    val municipality: String,
    val locality: String,
    val namazVaktiCityId: Int?,
    val countryCode: String = "xk",
    val latitude: Double,
    val longitude: Double,
    val timezone: String = "Europe/Belgrade",
    val region: String,
    val regionalOffsetMinutes: Int = 0,
    val temkinDegrees: Double = 1.5,
    val temkinMinutes: Int = 6,
    val profileStatus: RegionalProfileStatus = RegionalProfileStatus.APPROXIMATION_ONLY,
    val isCalculationApproximationOnly: Boolean = true,
    val source: String = "Takvimi për Shqiptarët / NamazVakti",
    val sourceYear: Int = 2026,
    val localityPattern: String? = null
) {
    // Accessors
    val displayName: String get() = displayNameSq
    val referenceLatitude: Double get() = latitude
    val referenceLongitude: Double get() = longitude
    val sourceName: String get() = "TAKVIMI INDEPENDENT REGIONAL REFERENCE 2026"
    val sourcePublisher: String get() = "Takvimi për Shqiptarët"
    val sourceCountry: String get() = countryCode
    val sourceNotes: String get() = "Referencë Rajonale (Përafrim): Llogaritja astronomike me kënde dhe zhvendosje rajonale të përshtatura gjeografikisht për trevat shqiptare."

    companion object {
        val KosovoDefault = KosovoRegionalPrayerProfile(
            profileId = "kosovo_default",
            displayNameSq = "Kosova (Default)",
            municipality = "Kosova",
            locality = "Kosova",
            namazVaktiCityId = null,
            countryCode = "xk",
            latitude = 42.5000,
            longitude = 21.0000,
            region = "Kosova",
            regionalOffsetMinutes = 0
        )

        // 1. Dragashe / Sharr (ID: 43587) - Sharri (+2 min)
        val Sharri = KosovoRegionalPrayerProfile(
            profileId = "sharri",
            displayNameSq = "Sharr (Dragash)",
            municipality = "Sharr",
            locality = "Dragash",
            namazVaktiCityId = 43587,
            countryCode = "xk",
            latitude = 42.0622,
            longitude = 20.6547,
            region = "Sharri",
            regionalOffsetMinutes = 2,
            localityPattern = "^(?i)(sharr[i]?|dragash[i]?|dragashe).*"
        )

        // 2. Drenas (ID: 138234)
        val Drenas = KosovoRegionalPrayerProfile(
            profileId = "drenas",
            displayNameSq = "Drenas",
            municipality = "Drenas",
            locality = "Drenas",
            namazVaktiCityId = 138234,
            countryCode = "xk",
            latitude = 42.6247,
            longitude = 20.8903,
            region = "Drenicë",
            regionalOffsetMinutes = 0,
            localityPattern = "^(?i)(drenas[i]?|gllogoc[i]?|glogovac).*"
        )

        // 3. Elezit / Hani i Elezit (ID: 138227)
        val HaniIElezit = KosovoRegionalPrayerProfile(
            profileId = "hani_i_elezit",
            displayNameSq = "Hani i Elezit",
            municipality = "Hani i Elezit",
            locality = "Hani i Elezit",
            namazVaktiCityId = 138227,
            countryCode = "xk",
            latitude = 42.1486,
            longitude = 21.2967,
            region = "Kaçanik",
            regionalOffsetMinutes = 0,
            localityPattern = "^(?i)(hani i elezit|elezit|djeneral jankovic|general jankovic).*"
        )

        // 4. Gjakovë (ID: 43563)
        val Gjakova = KosovoRegionalPrayerProfile(
            profileId = "gjakova",
            displayNameSq = "Gjakovë",
            municipality = "Gjakovë",
            locality = "Gjakovë",
            namazVaktiCityId = 43563,
            countryCode = "xk",
            latitude = 42.3803,
            longitude = 20.4308,
            region = "Gjakovë",
            regionalOffsetMinutes = 0,
            localityPattern = "^(?i)(gjakov[eëa]|dakovica|đakovica).*"
        )

        // 5. Gjilan (ID: 43566) - Gjilan (-1 min)
        val Gjilan = KosovoRegionalPrayerProfile(
            profileId = "gjilan",
            displayNameSq = "Gjilan",
            municipality = "Gjilan",
            locality = "Gjilan",
            namazVaktiCityId = 43566,
            countryCode = "xk",
            latitude = 42.4636,
            longitude = 21.4694,
            region = "Gjilan",
            regionalOffsetMinutes = -1,
            localityPattern = "^(?i)(gjilan[i]?|gnjilane).*"
        )

        // 6. Kaçanik (ID: 138226)
        val Kacanik = KosovoRegionalPrayerProfile(
            profileId = "kacanik",
            displayNameSq = "Kaçanik",
            municipality = "Kaçanik",
            locality = "Kaçanik",
            namazVaktiCityId = 138226,
            countryCode = "xk",
            latitude = 42.2319,
            longitude = 21.2592,
            region = "Kaçanik",
            regionalOffsetMinutes = 0,
            localityPattern = "^(?i)(ka[cç]anik[i]?).*"
        )

        // 7. Kamenicë (ID: 138229)
        val Kamenica = KosovoRegionalPrayerProfile(
            profileId = "kamenica",
            displayNameSq = "Kamenicë",
            municipality = "Kamenicë",
            locality = "Kamenicë",
            namazVaktiCityId = 138229,
            countryCode = "xk",
            latitude = 42.5781,
            longitude = 21.5803,
            region = "Kamenicë",
            regionalOffsetMinutes = 0,
            localityPattern = "^(?i)(kamenic[eëa]|dardan[eëa]|kosovska kamenica).*"
        )

        // 8. Kosovo Polje / Fushë Kosovë (ID: 138231)
        val FusheKosova = KosovoRegionalPrayerProfile(
            profileId = "fushe_kosova",
            displayNameSq = "Fushë Kosovë",
            municipality = "Fushë Kosovë",
            locality = "Fushë Kosovë",
            namazVaktiCityId = 138231,
            countryCode = "xk",
            latitude = 42.6344,
            longitude = 21.0961,
            region = "Prishtinë",
            regionalOffsetMinutes = 0,
            localityPattern = "^(?i)(fush[eë] kosov[eëa]|kosovo polje).*"
        )

        // 9. Lipljan / Lipjan (ID: 138228)
        val Lipjan = KosovoRegionalPrayerProfile(
            profileId = "lipjan",
            displayNameSq = "Lipjan",
            municipality = "Lipjan",
            locality = "Lipjan",
            namazVaktiCityId = 138228,
            countryCode = "xk",
            latitude = 42.5217,
            longitude = 21.1258,
            region = "Lipjan",
            regionalOffsetMinutes = 0,
            localityPattern = "^(?i)(lipjan[i]?|lipljan).*"
        )

        // 10. Mamushë (ID: 138224)
        val Mamusha = KosovoRegionalPrayerProfile(
            profileId = "mamusha",
            displayNameSq = "Mamushë",
            municipality = "Mamushë",
            locality = "Mamushë",
            namazVaktiCityId = 138224,
            countryCode = "xk",
            latitude = 42.3167,
            longitude = 20.7308,
            region = "Prizren",
            regionalOffsetMinutes = 0,
            localityPattern = "^(?i)(mamush[eëa]|mamousha).*"
        )

        // 11. Mitrovicë (ID: 20887)
        val Mitrovica = KosovoRegionalPrayerProfile(
            profileId = "mitrovica",
            displayNameSq = "Mitrovicë",
            municipality = "Mitrovicë",
            locality = "Mitrovicë",
            namazVaktiCityId = 20887,
            countryCode = "xk",
            latitude = 42.8914,
            longitude = 20.8661,
            region = "Mitrovicë",
            regionalOffsetMinutes = 0,
            localityPattern = "^(?i)(mitrovic[eëa]|kosovska mitrovica).*"
        )

        // 12. Obiliq (ID: 138230)
        val Obiliq = KosovoRegionalPrayerProfile(
            profileId = "obiliq",
            displayNameSq = "Obiliq",
            municipality = "Obiliq",
            locality = "Obiliq",
            namazVaktiCityId = 138230,
            countryCode = "xk",
            latitude = 42.6869,
            longitude = 21.0703,
            region = "Prishtinë",
            regionalOffsetMinutes = 0,
            localityPattern = "^(?i)(obili[cqć]|kastriot[i]?).*"
        )

        // 13. Pejë (ID: 43574)
        val Peja = KosovoRegionalPrayerProfile(
            profileId = "peja",
            displayNameSq = "Pejë",
            municipality = "Pejë",
            locality = "Pejë",
            namazVaktiCityId = 43574,
            countryCode = "xk",
            latitude = 42.6592,
            longitude = 20.2883,
            region = "Pejë",
            regionalOffsetMinutes = 0,
            localityPattern = "^(?i)(pej[eëa]|peje|pec|peć).*"
        )

        // 14. Podujeva / Podujevë (ID: 138233) - Podujeva (-1 min)
        val Podujeva = KosovoRegionalPrayerProfile(
            profileId = "podujeva",
            displayNameSq = "Podujevë",
            municipality = "Podujevë",
            locality = "Podujevë",
            namazVaktiCityId = 138233,
            countryCode = "xk",
            latitude = 42.9108,
            longitude = 21.1925,
            region = "Podujeva",
            regionalOffsetMinutes = -1,
            localityPattern = "^(?i)(podujev[eëa]|besian[eëa]).*"
        )

        // 15. Prishtine / Prishtinë (ID: 20888) - Prishtina (-1 min)
        val Prishtina = KosovoRegionalPrayerProfile(
            profileId = "prishtina",
            displayNameSq = "Prishtinë",
            municipality = "Prishtinë",
            locality = "Prishtinë",
            namazVaktiCityId = 20888,
            countryCode = "xk",
            latitude = 42.6629,
            longitude = 21.1655,
            region = "Prishtina",
            regionalOffsetMinutes = -1,
            localityPattern = "^(?i)(prishtin[eëa]|pristina).*"
        )

        // 16. Prizren (ID: 20886)
        val Prizren = KosovoRegionalPrayerProfile(
            profileId = "prizren",
            displayNameSq = "Prizren",
            municipality = "Prizren",
            locality = "Prizren",
            namazVaktiCityId = 20886,
            countryCode = "xk",
            latitude = 42.2153,
            longitude = 20.7415,
            region = "Prizren",
            regionalOffsetMinutes = 0,
            localityPattern = "^(?i)(prizren[i]?).*"
        )

        // 17. Rahovec (ID: 138222)
        val Rahovec = KosovoRegionalPrayerProfile(
            profileId = "rahovec",
            displayNameSq = "Rahovec",
            municipality = "Rahovec",
            locality = "Rahovec",
            namazVaktiCityId = 138222,
            countryCode = "xk",
            latitude = 42.3994,
            longitude = 20.6547,
            region = "Rahovec",
            regionalOffsetMinutes = 0,
            localityPattern = "^(?i)(rahovec[i]?|orahovac).*"
        )

        // 18. Srbica / Skenderaj (ID: 68809)
        val Skenderaj = KosovoRegionalPrayerProfile(
            profileId = "skenderaj",
            displayNameSq = "Skenderaj",
            municipality = "Skenderaj",
            locality = "Skenderaj",
            namazVaktiCityId = 68809,
            countryCode = "xk",
            latitude = 42.7486,
            longitude = 20.7892,
            region = "Drenicë",
            regionalOffsetMinutes = 0,
            localityPattern = "^(?i)(sk[eë]nderaj[i]?|srbica).*"
        )

        // 19. Štrpce / Shtërpcë (ID: 138225)
        val Shterpce = KosovoRegionalPrayerProfile(
            profileId = "shterpce",
            displayNameSq = "Shtërpcë",
            municipality = "Shtërpcë",
            locality = "Shtërpcë",
            namazVaktiCityId = 138225,
            countryCode = "xk",
            latitude = 42.2356,
            longitude = 21.0264,
            region = "Shtërpcë",
            regionalOffsetMinutes = 0,
            localityPattern = "^(?i)(sht[eë]rpc[eëa]|strpce|štrpce).*"
        )

        // 20. Suharekë (ID: 138223)
        val Suhareka = KosovoRegionalPrayerProfile(
            profileId = "suhareka",
            displayNameSq = "Suharekë",
            municipality = "Suharekë",
            locality = "Suharekë",
            namazVaktiCityId = 138223,
            countryCode = "xk",
            latitude = 42.3586,
            longitude = 20.8250,
            region = "Therandë",
            regionalOffsetMinutes = 0,
            localityPattern = "^(?i)(suharek[eëa]|therand[eëa]|suva reka).*"
        )

        // 21. Urosevac / Ferizaj (ID: 43564) - Ferizaj (-1 min)
        val Ferizaj = KosovoRegionalPrayerProfile(
            profileId = "ferizaj",
            displayNameSq = "Ferizaj",
            municipality = "Ferizaj",
            locality = "Ferizaj",
            namazVaktiCityId = 43564,
            countryCode = "xk",
            latitude = 42.3706,
            longitude = 21.1553,
            region = "Ferizaj",
            regionalOffsetMinutes = -1,
            localityPattern = "^(?i)(ferizaj|urosevac|uroševac).*"
        )

        // 22. Viti (ID: 138221)
        val Viti = KosovoRegionalPrayerProfile(
            profileId = "viti",
            displayNameSq = "Viti",
            municipality = "Viti",
            locality = "Viti",
            namazVaktiCityId = 138221,
            countryCode = "xk",
            latitude = 42.3214,
            longitude = 21.3583,
            region = "Viti",
            regionalOffsetMinutes = 0,
            localityPattern = "^(?i)(viti[a]?|vitina).*"
        )

        // 23. Vushtrri (ID: 138232) - Vushtrria (-1 min)
        val Vushtrria = KosovoRegionalPrayerProfile(
            profileId = "vushtrria",
            displayNameSq = "Vushtrri",
            municipality = "Vushtrri",
            locality = "Vushtrri",
            namazVaktiCityId = 138232,
            countryCode = "xk",
            latitude = 42.8231,
            longitude = 20.9675,
            region = "Vushtrria",
            regionalOffsetMinutes = -1,
            localityPattern = "^(?i)(vushtrri[a]?|vucitrn|vučitrn).*"
        )

        // Preshevë (Documented regional difference: -2 min)
        val Presheva = KosovoRegionalPrayerProfile(
            profileId = "presheva",
            displayNameSq = "Preshevë",
            municipality = "Preshevë",
            locality = "Preshevë",
            namazVaktiCityId = null,
            countryCode = "rs",
            latitude = 42.3089,
            longitude = 21.6500,
            region = "Presheva",
            regionalOffsetMinutes = -2,
            localityPattern = "^(?i)(preshev[eëa]|presevo|preševo).*"
        )

        val ALL_PROFILES = listOf(
            KosovoDefault,
            Sharri,
            Drenas,
            HaniIElezit,
            Gjakova,
            Gjilan,
            Kacanik,
            Kamenica,
            FusheKosova,
            Lipjan,
            Mamusha,
            Mitrovica,
            Obiliq,
            Peja,
            Podujeva,
            Prishtina,
            Prizren,
            Rahovec,
            Skenderaj,
            Shterpce,
            Suhareka,
            Ferizaj,
            Viti,
            Vushtrria,
            Presheva
        )
    }
}
