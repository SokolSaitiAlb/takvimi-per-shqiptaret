package com.example.engine.profiles

/**
 * Enumeration representing the states / provinces / regions of Serbia
 * exactly as exposed by NamazVakti (countryID=234).
 *
 * Source: https://www.namazvakti.com/StateList.php?countryID=234
 */
enum class SerbiaStateRegion(val sourceKey: String, val displayName: String) {
    SERBIA("Sırbistan", "Serbia"),
    VUKOVARSKO_SRIJEMSKA("Vukovarsko-srijemska", "Vukovarsko-srijemska")
}

/**
 * Model representing Serbia city-level prayer profiles, adhering strictly to the
 * NamazVakti (CountryID=234) taxonomy.
 *
 * ARCHITECTURAL CONSTRAINTS:
 * 1. Calculation method defaults to [RegionalProfileStatus.ASTRONOMICAL_MWL].
 * 2. Regional offset is STRICTLY 0. (No invented offsets, no Temkin application).
 * 3. Fully isolated from Kosovo, Albania, North Macedonia, and Montenegro profiles.
 * 4. Preserves Albanian and local names (e.g., Preshevë / Preševo, Pazari i Ri / Novi Pazar).
 * 5. Explicitly flags normalized names and missing coordinates without guessing.
 */
data class SerbiaRegionalPrayerProfile(
    val profileId: String,
    val displayName: String,
    val displayNameSq: String,
    val nativeName: String,
    val stateRegion: SerbiaStateRegion = SerbiaStateRegion.SERBIA,
    val countryCode: String = "rs",
    val countryId: Int = 234,
    val latitude: Double?,
    val longitude: Double?,
    val timezone: String = "Europe/Belgrade",
    val aliases: List<String> = emptyList(),
    val compatibilityStatus: RegionalProfileStatus = RegionalProfileStatus.ASTRONOMICAL_MWL,
    val regionalOffsetMinutes: Int = 0,
    val sourceAttribution: String = "NamazVakti (CountryID=234)",
    val sourceCityId: Int? = null,
    val isNameNormalized: Boolean = false,
    val rawSourceName: String? = null,
    val notes: String? = null
) {
    val hasValidCoordinates: Boolean get() = latitude != null && longitude != null

    companion object {
        val SerbiaDefault = SerbiaRegionalPrayerProfile(
            profileId = "serbia_default",
            displayName = "Beograd",
            displayNameSq = "Beograd",
            nativeName = "Beograd",
            stateRegion = SerbiaStateRegion.SERBIA,
            countryCode = "rs",
            latitude = 44.7866,
            longitude = 20.4489,
            timezone = "Europe/Belgrade",
            aliases = listOf("Belgrade", "Beogradi", "Serbia", "Srbija", "Serbi"),
            compatibilityStatus = RegionalProfileStatus.ASTRONOMICAL_MWL,
            notes = "Default Serbia profile (Beograd)"
        )

        // All cities from NamazVakti countryID=234
        val ALL_PROFILES: List<SerbiaRegionalPrayerProfile> = listOf(
            // A
            SerbiaRegionalPrayerProfile(
                profileId = "aleksinac",
                displayName = "Aleksinac",
                displayNameSq = "Aleksinac",
                nativeName = "Aleksinac",
                latitude = 43.5417,
                longitude = 21.7083,
                aliases = listOf("Aleksinac")
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "arilje",
                displayName = "Arilje",
                displayNameSq = "Arilje",
                nativeName = "Arilje",
                latitude = 43.7533,
                longitude = 20.0956,
                aliases = listOf("Arilje")
            ),

            // B
            SerbiaRegionalPrayerProfile(
                profileId = "backi_jarak",
                displayName = "Bački Jarak",
                displayNameSq = "Baçki Jarak",
                nativeName = "Bački Jarak",
                latitude = 45.3700,
                longitude = 19.8756,
                aliases = listOf("Backi Jarak", "BackiJarak"),
                isNameNormalized = true,
                rawSourceName = "Backi Jarak"
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "bajina_basta",
                displayName = "Bajina Bašta",
                displayNameSq = "Bajina Bashta",
                nativeName = "Bajina Bašta",
                latitude = 43.9708,
                longitude = 19.5672,
                aliases = listOf("Bajina Basta", "BajinaBašta", "BajinaBasta")
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "banatsko_arandelovo",
                displayName = "Banatsko Aranđelovo",
                displayNameSq = "Banatsko Angjelovo",
                nativeName = "Banatsko Aranđelovo",
                latitude = 46.0667,
                longitude = 20.2444,
                aliases = listOf("Banatsko Arandelovo", "BanatskoArandelovo"),
                isNameNormalized = true,
                rawSourceName = "Banatsko Arandelovo"
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "banatsko_veliko_selo",
                displayName = "Banatsko Veliko Selo",
                displayNameSq = "Banatsko Veliko Sello",
                nativeName = "Banatsko Veliko Selo",
                latitude = 45.8194,
                longitude = 20.6083,
                aliases = listOf("Banatsko Veliko Selo", "BanatskoVelikoSelo")
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "bela_crkva",
                displayName = "Bela Crkva",
                displayNameSq = "Bela Cërkva",
                nativeName = "Bela Crkva",
                latitude = 44.8986,
                longitude = 21.4181,
                aliases = listOf("Bela Crkva", "BelaCrkva")
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "bela_palanka",
                displayName = "Bela Palanka",
                displayNameSq = "Bela Pallanka",
                nativeName = "Bela Palanka",
                latitude = 43.2181,
                longitude = 22.3144,
                aliases = listOf("Bela Palanka", "BelaPalanka")
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "belgrade",
                displayName = "Belgrade",
                displayNameSq = "Beograd",
                nativeName = "Beograd",
                latitude = 44.7866,
                longitude = 20.4489,
                aliases = listOf("Belgrade", "Beograd", "Beogradi", "Belgrade (Beograd)"),
                isNameNormalized = true,
                rawSourceName = "Belgrade (Beograd)"
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "bor",
                displayName = "Bor",
                displayNameSq = "Bor",
                nativeName = "Bor",
                latitude = 44.0744,
                longitude = 22.0958,
                aliases = listOf("Bor", "Boron"),
                isNameNormalized = true,
                rawSourceName = "Boron"
            ),

            // C & Č
            SerbiaRegionalPrayerProfile(
                profileId = "cacak",
                displayName = "Čačak",
                displayNameSq = "Çaçak",
                nativeName = "Čačak",
                latitude = 43.8914,
                longitude = 20.3497,
                aliases = listOf("Cacak", "Čačak"),
                isNameNormalized = true,
                rawSourceName = "Cacak"
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "cajetina",
                displayName = "Čajetina",
                displayNameSq = "Çajetinë",
                nativeName = "Čajetina",
                latitude = 43.7483,
                longitude = 19.7125,
                aliases = listOf("Čajetina", "Cajetina")
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "crvenka",
                displayName = "Crvenka",
                displayNameSq = "Cërvenka",
                nativeName = "Crvenka",
                latitude = 45.6583,
                longitude = 19.4556,
                aliases = listOf("Crvenka")
            ),

            // D
            SerbiaRegionalPrayerProfile(
                profileId = "dimitrovgrad",
                displayName = "Dimitrovgrad",
                displayNameSq = "Dimitrovgrad",
                nativeName = "Dimitrovgrad",
                latitude = 43.0167,
                longitude = 22.7833,
                aliases = listOf("Dimitrovgrad", "Caribrod")
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "djala",
                displayName = "Đala",
                displayNameSq = "Gjala",
                nativeName = "Đala",
                latitude = 46.1500,
                longitude = 20.1333,
                aliases = listOf("Djala", "Đala"),
                isNameNormalized = true,
                rawSourceName = "Djala"
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "dobanovci",
                displayName = "Dobanovci",
                displayNameSq = "Dobanovci",
                nativeName = "Dobanovci",
                latitude = 44.8278,
                longitude = 20.2242,
                aliases = listOf("Dobanovci")
            ),

            // G
            SerbiaRegionalPrayerProfile(
                profileId = "gornji_milanovac",
                displayName = "Gornji Milanovac",
                displayNameSq = "Gornji Milanovac",
                nativeName = "Gornji Milanovac",
                latitude = 44.0244,
                longitude = 20.4614,
                aliases = listOf("Gornji Milanovac", "GornjiMilanovac")
            ),

            // H
            SerbiaRegionalPrayerProfile(
                profileId = "horgos",
                displayName = "Horgoš",
                displayNameSq = "Horgosh",
                nativeName = "Horgoš",
                latitude = 46.1558,
                longitude = 19.9722,
                aliases = listOf("Horgos", "Horgoš"),
                isNameNormalized = true,
                rawSourceName = "Horgos"
            ),

            // I
            SerbiaRegionalPrayerProfile(
                profileId = "ivanche",
                displayName = "Ivanjica",
                displayNameSq = "Ivanjicë",
                nativeName = "Ivanjica",
                latitude = 43.5822,
                longitude = 20.2308,
                aliases = listOf("Ivanche", "Ivanče", "Ivanjica"),
                isNameNormalized = true,
                rawSourceName = "Ivanche",
                notes = "Normalized from source OCR Ivanche to Ivanjica"
            ),

            // J
            SerbiaRegionalPrayerProfile(
                profileId = "jagodina",
                displayName = "Jagodina",
                displayNameSq = "Jagodinë",
                nativeName = "Jagodina",
                latitude = 43.9772,
                longitude = 21.2611,
                aliases = listOf("Jagodina")
            ),

            // K
            SerbiaRegionalPrayerProfile(
                profileId = "how_much",
                displayName = "How much",
                displayNameSq = "How much",
                nativeName = "How much",
                latitude = null,
                longitude = null,
                aliases = listOf("How much", "Howmuch"),
                isNameNormalized = false,
                rawSourceName = "How much",
                notes = "Unresolved OCR/translation artifact from source; coordinates undefined"
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "kanjiza",
                displayName = "Kanjiža",
                displayNameSq = "Kanjizhë",
                nativeName = "Kanjiža",
                latitude = 46.0667,
                longitude = 20.0500,
                aliases = listOf("kanjiza", "Kanjiza", "Kanjiža"),
                isNameNormalized = true,
                rawSourceName = "kanjiza"
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "kikinda",
                displayName = "Kikinda",
                displayNameSq = "Kikindë",
                nativeName = "Kikinda",
                latitude = 45.8306,
                longitude = 20.4658,
                aliases = listOf("Kikinda")
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "kljajicevo",
                displayName = "Kljajićevo",
                displayNameSq = "Kljajiqevo",
                nativeName = "Kljajićevo",
                latitude = 45.7722,
                longitude = 19.2819,
                aliases = listOf("Kljajicevo", "Kljajićevo"),
                isNameNormalized = true,
                rawSourceName = "Kljajicevo"
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "kosjeric",
                displayName = "Kosjerić",
                displayNameSq = "Kosjeriq",
                nativeName = "Kosjerić",
                latitude = 43.9961,
                longitude = 19.9078,
                aliases = listOf("Kosjeric", "Kosjerić"),
                isNameNormalized = true,
                rawSourceName = "Kosjeric"
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "kragujevac",
                displayName = "Kragujevac",
                displayNameSq = "Kragujevc",
                nativeName = "Kragujevac",
                latitude = 44.0128,
                longitude = 20.9114,
                aliases = listOf("Kragujevac")
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "kraljevo",
                displayName = "Kraljevo",
                displayNameSq = "Kraljevë",
                nativeName = "Kraljevo",
                latitude = 43.7258,
                longitude = 20.6894,
                aliases = listOf("Kraljevo")
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "krusevac",
                displayName = "Kruševac",
                displayNameSq = "Krushevc",
                nativeName = "Kruševac",
                latitude = 43.5800,
                longitude = 21.3339,
                aliases = listOf("Krusevac", "Kruševac"),
                isNameNormalized = true,
                rawSourceName = "Krusevac"
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "kucura",
                displayName = "Kucura",
                displayNameSq = "Kucura",
                nativeName = "Kucura",
                latitude = 45.5194,
                longitude = 19.6056,
                aliases = listOf("Kucura")
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "kula",
                displayName = "Kula",
                displayNameSq = "Kullë",
                nativeName = "Kula",
                latitude = 45.6097,
                longitude = 19.5256,
                aliases = listOf("Kula")
            ),

            // L
            SerbiaRegionalPrayerProfile(
                profileId = "lajkovac",
                displayName = "Lajkovac",
                displayNameSq = "Lajkovac",
                nativeName = "Lajkovac",
                latitude = 44.3683,
                longitude = 20.1650,
                aliases = listOf("Lajkovac")
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "lazarevac",
                displayName = "Lazarevac",
                displayNameSq = "Lazarevac",
                nativeName = "Lazarevac",
                latitude = 44.3853,
                longitude = 20.2611,
                aliases = listOf("Lazarevac")
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "leskovac",
                displayName = "Leskovac",
                displayNameSq = "Leskoc",
                nativeName = "Leskovac",
                latitude = 42.9981,
                longitude = 21.9461,
                aliases = listOf("Leskovac", "Leskoc")
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "ljig",
                displayName = "Ljig",
                displayNameSq = "Ljig",
                nativeName = "Ljig",
                latitude = 44.2236,
                longitude = 20.2383,
                aliases = listOf("Ljig")
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "lucani",
                displayName = "Lučani",
                displayNameSq = "Luçan",
                nativeName = "Lučani",
                latitude = 43.8600,
                longitude = 20.1300,
                aliases = listOf("Lucani", "Lučani"),
                isNameNormalized = true,
                rawSourceName = "Lucani"
            ),

            // M
            SerbiaRegionalPrayerProfile(
                profileId = "majdan",
                displayName = "Majdan",
                displayNameSq = "Majdan",
                nativeName = "Majdan",
                latitude = 46.0967,
                longitude = 20.2700,
                aliases = listOf("Majdan")
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "martonos",
                displayName = "Martonoš",
                displayNameSq = "Martonosh",
                nativeName = "Martonoš",
                latitude = 46.1139,
                longitude = 20.0639,
                aliases = listOf("Martonos", "Martonoš"),
                isNameNormalized = true,
                rawSourceName = "Martonos"
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "mionica",
                displayName = "Mionica",
                displayNameSq = "Mionicë",
                nativeName = "Mionica",
                latitude = 44.2539,
                longitude = 20.0847,
                aliases = listOf("Mionica")
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "mokrin",
                displayName = "Mokrin",
                displayNameSq = "Mokrin",
                nativeName = "Mokrin",
                latitude = 45.9333,
                longitude = 20.4167,
                aliases = listOf("Mokrin")
            ),

            // N
            SerbiaRegionalPrayerProfile(
                profileId = "nakovo",
                displayName = "Nakovo",
                displayNameSq = "Nakovo",
                nativeName = "Nakovo",
                latitude = 45.8750,
                longitude = 20.5667,
                aliases = listOf("Nakovo")
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "negotin",
                displayName = "Negotin",
                displayNameSq = "Negotin",
                nativeName = "Negotin",
                latitude = 44.2264,
                longitude = 22.5308,
                aliases = listOf("Negotin")
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "nis",
                displayName = "Niš",
                displayNameSq = "Nish",
                nativeName = "Niš",
                latitude = 43.3209,
                longitude = 21.8958,
                aliases = listOf("Nis", "Niš", "Nish", "April", "Nisan"),
                isNameNormalized = true,
                rawSourceName = "April",
                notes = "Normalized from source translation artifact 'April' (Turkish 'Nisan' -> Niš)"
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "nova_pazova",
                displayName = "Nova Pazova",
                displayNameSq = "Nova Pazovë",
                nativeName = "Nova Pazova",
                latitude = 44.9458,
                longitude = 20.2189,
                aliases = listOf("Nova Pazova", "NovaPazova")
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "nova_varos",
                displayName = "Nova Varoš",
                displayNameSq = "Nova Varosh",
                nativeName = "Nova Varoš",
                latitude = 43.4600,
                longitude = 19.8133,
                aliases = listOf("Nova Varoş", "Nova Varos", "Nova Varoš", "NovaVaros"),
                isNameNormalized = true,
                rawSourceName = "Nova Varoş"
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "novi_beograd",
                displayName = "Novi Beograd",
                displayNameSq = "Beogradi i Ri",
                nativeName = "Novi Beograd",
                latitude = 44.8092,
                longitude = 20.4206,
                aliases = listOf("Novi Beograd", "NoviBeograd")
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "novi_knezevac",
                displayName = "Novi Kneževac",
                displayNameSq = "Novi Knezhevc",
                nativeName = "Novi Kneževac",
                latitude = 46.0464,
                longitude = 20.0964,
                aliases = listOf("Novi Knezevac", "Novi Kneževac", "NoviKnezevac"),
                isNameNormalized = true,
                rawSourceName = "Novi Knezevac"
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "novi_kozarci",
                displayName = "Novi Kozarci",
                displayNameSq = "Novi Kozarci",
                nativeName = "Novi Kozarci",
                latitude = 45.7833,
                longitude = 20.6167,
                aliases = listOf("Novi Kozarci", "NoviKozarci")
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "novi_pazar",
                displayName = "Novi Pazar",
                displayNameSq = "Pazari i Ri",
                nativeName = "Novi Pazar",
                latitude = 43.1367,
                longitude = 20.5122,
                aliases = listOf("Novi Pazar", "Pazari i Ri", "NoviPazar", "Yeni Pazar")
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "novi_sad",
                displayName = "Novi Sad",
                displayNameSq = "Novi Sad",
                nativeName = "Novi Sad",
                latitude = 45.2671,
                longitude = 19.8335,
                aliases = listOf("Novi Sad", "NoviSad")
            ),

            // O & HE
            SerbiaRegionalPrayerProfile(
                profileId = "he_entry",
                displayName = "HE",
                displayNameSq = "HE",
                nativeName = "HE",
                latitude = null,
                longitude = null,
                aliases = listOf("HE"),
                isNameNormalized = false,
                rawSourceName = "HE",
                notes = "Unresolved OCR/section header artifact from source; coordinates undefined"
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "odzaci",
                displayName = "Odžaci",
                displayNameSq = "Oxhaci",
                nativeName = "Odžaci",
                latitude = 45.5083,
                longitude = 19.2611,
                aliases = listOf("Odzaci", "Odžaci"),
                isNameNormalized = true,
                rawSourceName = "Odzaci"
            ),

            // P
            SerbiaRegionalPrayerProfile(
                profileId = "pancevo",
                displayName = "Pančevo",
                displayNameSq = "Pançevë",
                nativeName = "Pančevo",
                latitude = 44.8708,
                longitude = 20.6403,
                aliases = listOf("Pancevo", "Pančevo"),
                isNameNormalized = true,
                rawSourceName = "Pancevo"
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "pecinci",
                displayName = "Pećinci",
                displayNameSq = "Peqinci",
                nativeName = "Pećinci",
                latitude = 44.9089,
                longitude = 19.9667,
                aliases = listOf("Pecinci", "Pećinci"),
                isNameNormalized = true,
                rawSourceName = "Pecinci"
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "pirot",
                displayName = "Pirot",
                displayNameSq = "Pirot",
                nativeName = "Pirot",
                latitude = 43.1558,
                longitude = 22.5858,
                aliases = listOf("Pirot")
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "pozarevac",
                displayName = "Požarevac",
                displayNameSq = "Pozharevc",
                nativeName = "Požarevac",
                latitude = 44.6214,
                longitude = 21.1878,
                aliases = listOf("Pozarevac", "Požarevac"),
                isNameNormalized = true,
                rawSourceName = "Pozarevac"
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "pozega",
                displayName = "Požega",
                displayNameSq = "Pozhegë",
                nativeName = "Požega",
                latitude = 43.8447,
                longitude = 20.0361,
                aliases = listOf("Pozega", "Požega"),
                isNameNormalized = true,
                rawSourceName = "Pozega"
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "presheve",
                displayName = "Preshevë",
                displayNameSq = "Preshevë",
                nativeName = "Preševo",
                latitude = 42.3067,
                longitude = 21.6500,
                aliases = listOf("Presheve", "Presevo", "Presheva", "Preševo", "Presheve (Presevo)"),
                isNameNormalized = true,
                rawSourceName = "Presheve (Presevo)",
                notes = "Lugina e Preshevës / Preševo Valley - canonical Albanian Preshevë, official native Preševo"
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "prokuplje",
                displayName = "Prokuplje",
                displayNameSq = "Prokuplë",
                nativeName = "Prokuplje",
                latitude = 43.2342,
                longitude = 21.5878,
                aliases = listOf("Prokuplje")
            ),

            // R
            SerbiaRegionalPrayerProfile(
                profileId = "rabe",
                displayName = "Rabe",
                displayNameSq = "Rabe",
                nativeName = "Rabe",
                latitude = 46.1000,
                longitude = 20.2833,
                aliases = listOf("Rabe")
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "ravno_selo",
                displayName = "Ravno Selo",
                displayNameSq = "Ravno Sello",
                nativeName = "Ravno Selo",
                latitude = 45.4500,
                longitude = 19.6167,
                aliases = listOf("Ravno Selo", "RavnoSelo")
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "ruma",
                displayName = "Ruma",
                displayNameSq = "Rumë",
                nativeName = "Ruma",
                latitude = 45.0083,
                longitude = 19.8222,
                aliases = listOf("Rome", "Ruma"),
                isNameNormalized = true,
                rawSourceName = "Rome",
                notes = "Normalized from source translation artifact 'Rome' to Ruma"
            ),

            // S & Ş
            SerbiaRegionalPrayerProfile(
                profileId = "savino_selo",
                displayName = "Savino Selo",
                displayNameSq = "Savino Sello",
                nativeName = "Savino Selo",
                latitude = 45.5083,
                longitude = 19.5250,
                aliases = listOf("Savino Selo", "SavinoSelo")
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "semi_market",
                displayName = "Semi-Market",
                displayNameSq = "Semi-Market",
                nativeName = "Semi-Market",
                latitude = null,
                longitude = null,
                aliases = listOf("Semi-Market", "SemiMarket"),
                isNameNormalized = false,
                rawSourceName = "Semi-Market",
                notes = "Unresolved translation artifact from source; coordinates undefined"
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "sjenica",
                displayName = "Sjenica",
                displayNameSq = "Sjenicë",
                nativeName = "Sjenica",
                latitude = 43.2725,
                longitude = 19.9986,
                aliases = listOf("Senice", "Sjenica", "Senicë", "Sjenicë"),
                isNameNormalized = true,
                rawSourceName = "Senice"
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "senta",
                displayName = "Senta",
                displayNameSq = "Sentë",
                nativeName = "Senta",
                latitude = 45.9275,
                longitude = 20.0772,
                aliases = listOf("Senta")
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "simanovci",
                displayName = "Šimanovci",
                displayNameSq = "Shimanovci",
                nativeName = "Šimanovci",
                latitude = 44.8736,
                longitude = 20.0889,
                aliases = listOf("Simanovci", "Šimanovci"),
                isNameNormalized = true,
                rawSourceName = "Simanovci"
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "sirig",
                displayName = "Sirig",
                displayNameSq = "Sirig",
                nativeName = "Sirig",
                latitude = 45.4500,
                longitude = 19.8333,
                aliases = listOf("Sirig")
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "sivac",
                displayName = "Sivac",
                displayNameSq = "Sivac",
                nativeName = "Sivac",
                latitude = 45.7000,
                longitude = 19.3833,
                aliases = listOf("Sivac")
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "smederevo",
                displayName = "Smederevo",
                displayNameSq = "Smederevë",
                nativeName = "Smederevo",
                latitude = 44.6628,
                longitude = 20.9300,
                aliases = listOf("Smederevo")
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "sombor",
                displayName = "Sombor",
                displayNameSq = "Sombor",
                nativeName = "Sombor",
                latitude = 45.7742,
                longitude = 19.1122,
                aliases = listOf("Sombor")
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "srpska_crnja",
                displayName = "Srpska Crnja",
                displayNameSq = "Srpska Cërnja",
                nativeName = "Srpska Crnja",
                latitude = 45.7567,
                longitude = 20.6900,
                aliases = listOf("Srpska Crnja", "SrpskaCrnja")
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "srpski_krstur",
                displayName = "Srpski Krstur",
                displayNameSq = "Srpski Kërstur",
                nativeName = "Srpski Krstur",
                latitude = 46.1250,
                longitude = 20.0917,
                aliases = listOf("Srpski Krstur", "SrpskiKrstur")
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "stara_pazova",
                displayName = "Stara Pazova",
                displayNameSq = "Stara Pazovë",
                nativeName = "Stara Pazova",
                latitude = 44.9833,
                longitude = 20.1667,
                aliases = listOf("Stara Pazova", "StaraPazova")
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "subotica",
                displayName = "Subotica",
                displayNameSq = "Suboticë",
                nativeName = "Subotica",
                latitude = 46.1000,
                longitude = 19.6667,
                aliases = listOf("Subotica")
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "surcin",
                displayName = "Surčin",
                displayNameSq = "Surçin",
                nativeName = "Surčin",
                latitude = 44.7917,
                longitude = 20.2806,
                aliases = listOf("Surcin", "Surčin"),
                isNameNormalized = true,
                rawSourceName = "Surcin"
            ),

            // T
            SerbiaRegionalPrayerProfile(
                profileId = "telecka",
                displayName = "Telečka",
                displayNameSq = "Teleçka",
                nativeName = "Telečka",
                latitude = 45.8167,
                longitude = 19.3833,
                aliases = listOf("Telecka", "Telečka"),
                isNameNormalized = true,
                rawSourceName = "Telecka"
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "temerin",
                displayName = "Temerin",
                displayNameSq = "Temerin",
                nativeName = "Temerin",
                latitude = 45.4097,
                longitude = 19.8903,
                aliases = listOf("Temerin")
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "trstenik",
                displayName = "Trstenik",
                displayNameSq = "Trstenik",
                nativeName = "Trstenik",
                latitude = 43.6167,
                longitude = 20.9986,
                aliases = listOf("Trsthenic", "Trstenik", "Trstenicë"),
                isNameNormalized = true,
                rawSourceName = "Trsthenic"
            ),

            // U
            SerbiaRegionalPrayerProfile(
                profileId = "uzice",
                displayName = "Užice",
                displayNameSq = "Uzhicë",
                nativeName = "Užice",
                latitude = 43.8556,
                longitude = 19.8425,
                aliases = listOf("Uzice", "Užice"),
                isNameNormalized = true,
                rawSourceName = "Uzice"
            ),

            // V
            SerbiaRegionalPrayerProfile(
                profileId = "valjevo",
                displayName = "Valjevo",
                displayNameSq = "Valevë",
                nativeName = "Valjevo",
                latitude = 44.2750,
                longitude = 19.8986,
                aliases = listOf("Valjevo")
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "vranje",
                displayName = "Vranje",
                displayNameSq = "Vranjë",
                nativeName = "Vranje",
                latitude = 42.5514,
                longitude = 21.9003,
                aliases = listOf("Vranje", "Vranjë")
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "vrbica",
                displayName = "Vrbica",
                displayNameSq = "Vërbica",
                nativeName = "Vrbica",
                latitude = 45.9833,
                longitude = 20.3167,
                aliases = listOf("Vrbica")
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "vrsac",
                displayName = "Vršac",
                displayNameSq = "Vërshac",
                nativeName = "Vršac",
                latitude = 45.1208,
                longitude = 21.3036,
                aliases = listOf("Vrsac", "Vršac"),
                isNameNormalized = true,
                rawSourceName = "Vrsac"
            ),

            // Z
            SerbiaRegionalPrayerProfile(
                profileId = "zajecar",
                displayName = "Zaječar",
                displayNameSq = "Zajeçar",
                nativeName = "Zaječar",
                latitude = 43.9036,
                longitude = 22.2742,
                aliases = listOf("Zajecar", "Zaječar"),
                isNameNormalized = true,
                rawSourceName = "Zajecar"
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "zemun",
                displayName = "Zemun",
                displayNameSq = "Zemun",
                nativeName = "Zemun",
                latitude = 44.8431,
                longitude = 20.4042,
                aliases = listOf("Zemun")
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "zmajevo",
                displayName = "Zmajevo",
                displayNameSq = "Zmajevo",
                nativeName = "Zmajevo",
                latitude = 45.4533,
                longitude = 19.6883,
                aliases = listOf("Zmajevo")
            ),
            SerbiaRegionalPrayerProfile(
                profileId = "zrenjanin",
                displayName = "Zrenjanin",
                displayNameSq = "Zrenjanin",
                nativeName = "Zrenjanin",
                latitude = 45.3836,
                longitude = 20.3819,
                aliases = listOf("Zrenjanin")
            )
        )
    }
}
