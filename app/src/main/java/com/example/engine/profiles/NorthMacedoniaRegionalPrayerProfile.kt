package com.example.engine.profiles

/**
 * Model representing North Macedonia city and municipality prayer profiles,
 * adhering strictly to the NamazVakti taxonomy for North Macedonia.
 *
 * ARCHITECTURAL CONSTRAINTS:
 * 1. Calculation method defaults to [RegionalProfileStatus.ASTRONOMICAL_MWL].
 * 2. Regional offset is STRICTLY 0. (No invented offsets, no Temkin application).
 * 3. Fully isolated from Kosovo, Serbia, Albania, and Montenegro profiles.
 * 4. Preserves Albanian, Macedonian, and local names (e.g., Shkup / Skopje, Tetovë / Tetovo, Manastir / Bitola, Dibër / Debar).
 * 5. Explicitly flags anomalies and missing coordinates without guessing (e.g., Plovdiv source anomaly).
 */
data class NorthMacedoniaRegionalPrayerProfile(
    val profileId: String,
    val displayName: String,
    val displayNameSq: String,
    val nativeName: String,
    val municipality: String? = null,
    val countryCode: String = "mk",
    val countryId: Int = 144,
    val latitude: Double?,
    val longitude: Double?,
    val timezone: String = "Europe/Skopje",
    val aliases: List<String> = emptyList(),
    val compatibilityStatus: RegionalProfileStatus = RegionalProfileStatus.ASTRONOMICAL_MWL,
    val isCalculationApproximationOnly: Boolean = false,
    val isOfficialPublishedTimetable: Boolean = false,
    val regionalOffsetMinutes: Int = 0,
    val sourceName: String = "NamazVakti",
    val sourceCountry: String = "Macedonia",
    val sourceYear: Int = 2026,
    val isResolvable: Boolean = true,
    val sourceStatus: String = "VALID",
    val notes: String? = null
) {
    val hasValidCoordinates: Boolean get() = latitude != null && longitude != null

    companion object {
        val NorthMacedoniaDefault = NorthMacedoniaRegionalPrayerProfile(
            profileId = "skopje",
            displayName = "Skopje",
            displayNameSq = "Shkup",
            nativeName = "Скопје",
            countryCode = "mk",
            latitude = 41.9981,
            longitude = 21.4254,
            timezone = "Europe/Skopje",
            aliases = listOf("Skopje", "Shkup", "Shkupi", "Скопје", "Uskup", "Üsküp", "North Macedonia", "Maqedonia", "Maqedoni", "Macedonia"),
            compatibilityStatus = RegionalProfileStatus.ASTRONOMICAL_MWL,
            notes = "Default North Macedonia profile (Skopje / Shkup)"
        )

        val ALL_PROFILES: List<NorthMacedoniaRegionalPrayerProfile> = listOf(
            // B
            NorthMacedoniaRegionalPrayerProfile(
                profileId = "bitola",
                displayName = "Bitola",
                displayNameSq = "Manastir",
                nativeName = "Битола",
                latitude = 41.0319,
                longitude = 21.3347,
                aliases = listOf("Bitola", "Manastir", "Manastiri", "Битола", "Bitolj", "Monastir")
            ),
            NorthMacedoniaRegionalPrayerProfile(
                profileId = "bosilovo",
                displayName = "Bosilovo",
                displayNameSq = "Bozillovë",
                nativeName = "Босилово",
                latitude = 41.4406,
                longitude = 22.7283,
                aliases = listOf("Bosilovo", "Bozillove", "Bozillovë", "Босилово")
            ),
            NorthMacedoniaRegionalPrayerProfile(
                profileId = "brod",
                displayName = "Makedonski Brod",
                displayNameSq = "Brod",
                nativeName = "Македонски Брод",
                latitude = 41.5133,
                longitude = 21.2153,
                aliases = listOf("Brod", "Makedonski Brod", "Македонски Брод", "Brodi")
            ),

            // Č
            NorthMacedoniaRegionalPrayerProfile(
                profileId = "cesinovo_oblesevo",
                displayName = "Češinovo-Obleševo",
                displayNameSq = "Çeshinovë-Obleshevë",
                nativeName = "Чешиново-Облешево",
                latitude = 41.8722,
                longitude = 22.2897,
                aliases = listOf("Češinovo-Obleševo", "Cesinovo-Oblesevo", "Cesinovo", "Oblesevo", "Чешиново-Облешево", "Çeshinovë-Obleshevë")
            ),

            // D
            NorthMacedoniaRegionalPrayerProfile(
                profileId = "debar",
                displayName = "Debar",
                displayNameSq = "Dibër",
                nativeName = "Дебар",
                latitude = 41.5250,
                longitude = 20.5272,
                aliases = listOf("Debar", "Dibër", "Diber", "Dibre", "Дебар", "Debra")
            ),
            NorthMacedoniaRegionalPrayerProfile(
                profileId = "dojran",
                displayName = "Dojran",
                displayNameSq = "Dojran",
                nativeName = "Дојран",
                latitude = 41.1864,
                longitude = 22.7203,
                aliases = listOf("Dojran", "Star Dojran", "Nov Dojran", "Дојран")
            ),
            NorthMacedoniaRegionalPrayerProfile(
                profileId = "dolneni",
                displayName = "Dolneni",
                displayNameSq = "Dollnen",
                nativeName = "Долнени",
                latitude = 41.4258,
                longitude = 21.4542,
                aliases = listOf("Dolneni", "Dollnen", "Dollneni", "Долнени")
            ),

            // G
            NorthMacedoniaRegionalPrayerProfile(
                profileId = "gazi_baba",
                displayName = "Gazi Baba",
                displayNameSq = "Gazi Babë",
                nativeName = "Гази Баба",
                municipality = "Skopje",
                latitude = 42.0125,
                longitude = 21.4650,
                aliases = listOf("Gazi Baba", "Gazi Babe", "Gazi Babë", "Гази Баба")
            ),
            NorthMacedoniaRegionalPrayerProfile(
                profileId = "gevgelija",
                displayName = "Gevgelija",
                displayNameSq = "Gjevgjeli",
                nativeName = "Гевгелија",
                latitude = 41.1431,
                longitude = 22.5025,
                aliases = listOf("Gevgelija", "Gjevgjeli", "Gjevgjelia", "Гевгелија")
            ),
            NorthMacedoniaRegionalPrayerProfile(
                profileId = "gostivar",
                displayName = "Gostivar",
                displayNameSq = "Gostivar",
                nativeName = "Гостивар",
                latitude = 41.7958,
                longitude = 20.9083,
                aliases = listOf("Gostivar", "Gostivari", "Gostivarë", "Гостивар")
            ),

            // K
            NorthMacedoniaRegionalPrayerProfile(
                profileId = "karbinci",
                displayName = "Karbinci",
                displayNameSq = "Karbincë",
                nativeName = "Карбинци",
                latitude = 41.8178,
                longitude = 22.2344,
                aliases = listOf("Karbinci", "Karbince", "Karbincë", "Карбинци")
            ),
            NorthMacedoniaRegionalPrayerProfile(
                profileId = "kicevo",
                displayName = "Kičevo",
                displayNameSq = "Kërçovë",
                nativeName = "Кичево",
                latitude = 41.5139,
                longitude = 20.9597,
                aliases = listOf("Kicevo", "Kičevo", "Kercove", "Kërçovë", "Kercova", "Кичево", "Kırçova")
            ),
            NorthMacedoniaRegionalPrayerProfile(
                profileId = "kocani",
                displayName = "Kočani",
                displayNameSq = "Koçan",
                nativeName = "Кочани",
                latitude = 41.9167,
                longitude = 22.4125,
                aliases = listOf("Kocani", "Kočani", "Kocan", "Koçan", "Кочани")
            ),
            NorthMacedoniaRegionalPrayerProfile(
                profileId = "konce",
                displayName = "Konče",
                displayNameSq = "Konçe",
                nativeName = "Конче",
                latitude = 41.4958,
                longitude = 22.3828,
                aliases = listOf("Konce", "Konče", "Konçe", "Конче")
            ),
            NorthMacedoniaRegionalPrayerProfile(
                profileId = "kratovo",
                displayName = "Kratovo",
                displayNameSq = "Kratovë",
                nativeName = "Кратово",
                latitude = 42.0783,
                longitude = 22.1753,
                aliases = listOf("Kratovo", "Kratove", "Kratovë", "Кратово")
            ),
            NorthMacedoniaRegionalPrayerProfile(
                profileId = "krivogastani",
                displayName = "Krivogaštani",
                displayNameSq = "Krivogashtan",
                nativeName = "Кривогаштани",
                latitude = 41.3361,
                longitude = 21.3333,
                aliases = listOf("Krivogastani", "Krivogaštani", "Krivogashtan", "Кривогаштани")
            ),
            NorthMacedoniaRegionalPrayerProfile(
                profileId = "krusevo",
                displayName = "Kruševo",
                displayNameSq = "Krushevë",
                nativeName = "Крушево",
                latitude = 41.3689,
                longitude = 21.2492,
                aliases = listOf("Krusevo", "Kruševo", "Krushevo", "Krusheve", "Krushevë", "Крушево")
            ),
            NorthMacedoniaRegionalPrayerProfile(
                profileId = "kumanovo",
                displayName = "Kumanovo",
                displayNameSq = "Kumanovë",
                nativeName = "Куманово",
                latitude = 42.1322,
                longitude = 21.7144,
                aliases = listOf("Kumanovo", "Kumanove", "Kumanovë", "Kumanova", "Куманово")
            ),

            // M
            NorthMacedoniaRegionalPrayerProfile(
                profileId = "mogila",
                displayName = "Mogila",
                displayNameSq = "Mogillë",
                nativeName = "Могила",
                latitude = 41.1083,
                longitude = 21.3783,
                aliases = listOf("Mogila", "Mogille", "Mogillë", "Могила")
            ),

            // N
            NorthMacedoniaRegionalPrayerProfile(
                profileId = "novaci",
                displayName = "Novaci",
                displayNameSq = "Novaç",
                nativeName = "Новаци",
                latitude = 41.0417,
                longitude = 21.4583,
                aliases = listOf("Novaci", "Novac", "Novaç", "Новаци")
            ),
            NorthMacedoniaRegionalPrayerProfile(
                profileId = "novo_selo",
                displayName = "Novo Selo",
                displayNameSq = "Novo Sellë",
                nativeName = "Ново Село",
                latitude = 41.4139,
                longitude = 22.8817,
                aliases = listOf("Novo Selo", "Novo Selle", "Novo Sellë", "Ново Село")
            ),

            // O
            NorthMacedoniaRegionalPrayerProfile(
                profileId = "ohrid",
                displayName = "Ohrid",
                displayNameSq = "Ohër",
                nativeName = "Охрид",
                latitude = 41.1172,
                longitude = 20.8019,
                aliases = listOf("Ohrid", "Oher", "Ohër", "Ohri", "Охрид")
            ),
            NorthMacedoniaRegionalPrayerProfile(
                profileId = "butel",
                displayName = "Butel",
                displayNameSq = "Butel",
                nativeName = "Бутел",
                municipality = "Skopje",
                latitude = 42.0306,
                longitude = 21.4478,
                aliases = listOf("Opština Butel", "Opstina Butel", "Butel", "Komuna e Butelit", "Бутел", "Општина Бутел")
            ),

            // P
            NorthMacedoniaRegionalPrayerProfile(
                profileId = "plovdiv",
                displayName = "Plovdiv",
                displayNameSq = "Plovdiv",
                nativeName = "Пловдив",
                latitude = null,
                longitude = null,
                isResolvable = false,
                sourceStatus = "UNRESOLVED_SOURCE_ENTRY",
                aliases = listOf("Plovdiv", "Пловдив"),
                notes = "Unresolved source taxonomy anomaly: Plovdiv is located in Bulgaria and appears erroneously under Macedonia in the raw NamazVakti source list. Retained in taxonomy for source faithfulness, but marked unresolvable with null coordinates."
            ),
            NorthMacedoniaRegionalPrayerProfile(
                profileId = "prilep",
                displayName = "Prilep",
                displayNameSq = "Përlep",
                nativeName = "Прилеп",
                latitude = 41.3464,
                longitude = 21.5542,
                aliases = listOf("Prilep", "Perlep", "Përlep", "Prilepi", "Прилеп")
            ),

            // R
            NorthMacedoniaRegionalPrayerProfile(
                profileId = "radovis",
                displayName = "Radoviš",
                displayNameSq = "Radovisht",
                nativeName = "Радовиш",
                latitude = 41.6381,
                longitude = 22.4644,
                aliases = listOf("Radovis", "Radoviš", "Radovisht", "Radovish", "Радовиш")
            ),

            // S
            NorthMacedoniaRegionalPrayerProfile(
                profileId = "skopje",
                displayName = "Skopje",
                displayNameSq = "Shkup",
                nativeName = "Скопје",
                latitude = 41.9981,
                longitude = 21.4254,
                aliases = listOf("Skopje", "Shkup", "Shkupi", "Скопје", "Uskup", "Üsküp")
            ),

            // Š
            NorthMacedoniaRegionalPrayerProfile(
                profileId = "stip",
                displayName = "Štip",
                displayNameSq = "Shtip",
                nativeName = "Штип",
                latitude = 41.7458,
                longitude = 22.1958,
                aliases = listOf("Stip", "Štip", "Shtip", "Shtipi", "Штип")
            ),

            // S
            NorthMacedoniaRegionalPrayerProfile(
                profileId = "struga",
                displayName = "Struga",
                displayNameSq = "Strugë",
                nativeName = "Струга",
                latitude = 41.1778,
                longitude = 20.6789,
                aliases = listOf("Struga", "Struge", "Strugë", "Струга")
            ),
            NorthMacedoniaRegionalPrayerProfile(
                profileId = "strumica",
                displayName = "Strumica",
                displayNameSq = "Strumicë",
                nativeName = "Струмица",
                latitude = 41.4378,
                longitude = 22.6433,
                aliases = listOf("Strumica", "Strumice", "Strumicë", "Струмица", "Ustrumca")
            ),

            // T
            NorthMacedoniaRegionalPrayerProfile(
                profileId = "tetovo",
                displayName = "Tetovo",
                displayNameSq = "Tetovë",
                nativeName = "Тетово",
                latitude = 42.0106,
                longitude = 20.9714,
                aliases = listOf("Tetovo", "Tetove", "Tetovë", "Tetova", "Тетово", "Kalkandelen")
            ),

            // V
            NorthMacedoniaRegionalPrayerProfile(
                profileId = "valandovo",
                displayName = "Valandovo",
                displayNameSq = "Vallandovë",
                nativeName = "Валандово",
                latitude = 41.3167,
                longitude = 22.5611,
                aliases = listOf("Valandovo", "Vallandove", "Vallandovë", "Валандово")
            ),
            NorthMacedoniaRegionalPrayerProfile(
                profileId = "vasilevo",
                displayName = "Vasilevo",
                displayNameSq = "Vasilevë",
                nativeName = "Василево",
                latitude = 41.4764,
                longitude = 22.6425,
                aliases = listOf("Vasilevo", "Vasileve", "Vasilevë", "Василево")
            ),
            NorthMacedoniaRegionalPrayerProfile(
                profileId = "veles",
                displayName = "Veles",
                displayNameSq = "Veles",
                nativeName = "Велес",
                latitude = 41.7167,
                longitude = 21.7833,
                aliases = listOf("Veles", "Velesi", "Köprülü", "Велес", "Titov Veles")
            ),

            // Ž
            NorthMacedoniaRegionalPrayerProfile(
                profileId = "zelino",
                displayName = "Želino",
                displayNameSq = "Zhelinë",
                nativeName = "Желино",
                latitude = 41.9806,
                longitude = 21.0617,
                aliases = listOf("Zelino", "Želino", "Zheline", "Zhelinë", "Zhelina", "Желино")
            )
        )
    }
}
