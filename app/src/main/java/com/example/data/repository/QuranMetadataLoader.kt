package com.example.data.repository

import android.content.Context
import com.example.data.licensing.QuranAssetClearanceRegistry
import com.example.data.models.SurahMeta
import org.json.JSONArray
import org.json.JSONObject

class QuranMetadataLoader(private val context: Context) {

    private val clearanceRegistry = QuranAssetClearanceRegistry.load(context)
    private var cachedSurahs: List<SurahMeta>? = null

    // Extended English & Meaning metadata mapping for all 114 Surahs
    private val englishNames = mapOf(
        1 to Pair("Al-Fatiha", "The Opening"),
        2 to Pair("Al-Baqarah", "The Cow"),
        3 to Pair("Ali 'Imran", "Family of Imran"),
        4 to Pair("An-Nisa", "The Women"),
        5 to Pair("Al-Ma'idah", "The Table Spread"),
        6 to Pair("Al-An'am", "The Cattle"),
        7 to Pair("Al-A'raf", "The Heights"),
        8 to Pair("Al-Anfal", "The Spoils of War"),
        9 to Pair("At-Tawbah", "The Repentance"),
        10 to Pair("Yunus", "Jonah"),
        11 to Pair("Hud", "Hud"),
        12 to Pair("Yusuf", "Joseph"),
        13 to Pair("Ar-Ra'd", "The Thunder"),
        14 to Pair("Ibrahim", "Abraham"),
        15 to Pair("Al-Hijr", "The Rocky Tract"),
        16 to Pair("An-Nahl", "The Bee"),
        17 to Pair("Al-Isra", "The Night Journey"),
        18 to Pair("Al-Kahf", "The Cave"),
        19 to Pair("Maryam", "Mary"),
        20 to Pair("Ta-Ha", "Ta-Ha"),
        21 to Pair("Al-Anbiya", "The Prophets"),
        22 to Pair("Al-Hajj", "The Pilgrimage"),
        23 to Pair("Al-Mu'minun", "The Believers"),
        24 to Pair("An-Nur", "The Light"),
        25 to Pair("Al-Furqan", "The Criterion"),
        26 to Pair("Ash-Shu'ara", "The Poets"),
        27 to Pair("An-Naml", "The Ant"),
        28 to Pair("Al-Qasas", "The Stories"),
        29 to Pair("Al-'Ankabut", "The Spider"),
        30 to Pair("Ar-Rum", "The Romans"),
        31 to Pair("Luqman", "Luqman"),
        32 to Pair("As-Sajdah", "The Prostration"),
        33 to Pair("Al-Ahzab", "The Combined Forces"),
        34 to Pair("Saba", "Sheba"),
        35 to Pair("Fatir", "The Originator"),
        36 to Pair("Ya-Sin", "Ya-Sin"),
        37 to Pair("As-Saffat", "Those Who Set the Ranks"),
        38 to Pair("Sad", "The Letter Sad"),
        39 to Pair("Az-Zumar", "The Troops"),
        40 to Pair("Ghafir", "The Forgiver"),
        41 to Pair("Fussilat", "Explained in Detail"),
        42 to Pair("Ash-Shura", "The Consultation"),
        43 to Pair("Az-Zukhruf", "The Ornaments of Gold"),
        44 to Pair("Ad-Dukhan", "The Smoke"),
        45 to Pair("Al-Jathiyah", "The Crouching"),
        46 to Pair("Al-Ahqaf", "The Wind-Curved Sandhills"),
        47 to Pair("Muhammad", "Muhammad"),
        48 to Pair("Al-Fath", "The Victory"),
        49 to Pair("Al-Hujurat", "The Dwellings"),
        50 to Pair("Qaf", "The Letter Qaf"),
        51 to Pair("Adh-Dhariyat", "The Winnowing Winds"),
        52 to Pair("At-Tur", "The Mount"),
        53 to Pair("An-Najm", "The Star"),
        54 to Pair("Al-Qamar", "The Moon"),
        55 to Pair("Ar-Rahman", "The Beneficent"),
        56 to Pair("Al-Waqi'ah", "The Inevitable"),
        57 to Pair("Al-Hadid", "The Iron"),
        58 to Pair("Al-Mujadila", "The Pleading Woman"),
        59 to Pair("Al-Hashr", "The Exile"),
        60 to Pair("Al-Mumtahanah", "She That Is To Be Examined"),
        61 to Pair("As-Saff", "The Ranks"),
        62 to Pair("Al-Jumu'ah", "Friday"),
        63 to Pair("Al-Munafiqun", "The Hypocrites"),
        64 to Pair("At-Taghabun", "The Mutual Disillusion"),
        65 to Pair("At-Talaq", "The Divorce"),
        66 to Pair("At-Tahrim", "The Prohibition"),
        67 to Pair("Al-Mulk", "The Sovereignty"),
        68 to Pair("Al-Qalam", "The Pen"),
        69 to Pair("Al-Haqqah", "The Inevitable Reality"),
        70 to Pair("Al-Ma'arij", "The Ascending Stairways"),
        71 to Pair("Nuh", "Noah"),
        72 to Pair("Al-Jinn", "The Jinn"),
        73 to Pair("Al-Muzzammil", "The Enshrouded One"),
        74 to Pair("Al-Muddaththir", "The Cloaked One"),
        75 to Pair("Al-Qiyamah", "The Resurrection"),
        76 to Pair("Al-Insan", "Man"),
        77 to Pair("Al-Mursalat", "The Emissaries"),
        78 to Pair("An-Naba", "The Tidings"),
        79 to Pair("An-Nazi'at", "Those Who Drag Forth"),
        80 to Pair("'Abasa", "He Frowned"),
        81 to Pair("At-Takwir", "The Overthrowing"),
        82 to Pair("Al-Infitar", "The Cleaving"),
        83 to Pair("Al-Mutaffifin", "The Defrauding"),
        84 to Pair("Al-Inshiqaq", "The Splitting Open"),
        85 to Pair("Al-Buruj", "The Mansions of the Stars"),
        86 to Pair("At-Tariq", "The Morning Star"),
        87 to Pair("Al-A'la", "The Most High"),
        88 to Pair("Al-Ghashiyah", "The Overwhelming"),
        89 to Pair("Al-Fajr", "The Dawn"),
        90 to Pair("Al-Balad", "The City"),
        91 to Pair("Ash-Shams", "The Sun"),
        92 to Pair("Al-Layl", "The Night"),
        93 to Pair("Ad-Duha", "The Morning Hours"),
        94 to Pair("Ash-Sharh", "The Relief"),
        95 to Pair("At-Tin", "The Fig"),
        96 to Pair("Al-'Alaq", "The Clot"),
        97 to Pair("Al-Qadr", "The Night of Decree"),
        98 to Pair("Al-Bayyinah", "The Clear Proof"),
        99 to Pair("Az-Zalzalah", "The Earthquake"),
        100 to Pair("Al-'Adiyat", "The Courser"),
        101 to Pair("Al-Qari'ah", "The Calamity"),
        102 to Pair("At-Takathur", "The Rivalry in World Increase"),
        103 to Pair("Al-'Asr", "The Declining Day"),
        104 to Pair("Al-Humazah", "The Traducer"),
        105 to Pair("Al-Fil", "The Elephant"),
        106 to Pair("Quraysh", "Quraysh"),
        107 to Pair("Al-Ma'un", "Small Kindnesses"),
        108 to Pair("Al-Kawthar", "Abundance"),
        109 to Pair("Al-Kafirun", "The Disbelievers"),
        110 to Pair("An-Nasr", "The Divine Support"),
        111 to Pair("Al-Masad", "The Palm Fiber"),
        112 to Pair("Al-Ikhlas", "The Sincerity"),
        113 to Pair("Al-Falaq", "The Daybreak"),
        114 to Pair("An-Nas", "Mankind")
    )

    fun loadAllSurahs(): List<SurahMeta> {
        cachedSurahs?.let { return it }

        val assetPath = "Quran/surahs.json"
        if (!clearanceRegistry.isDistributable(assetPath)) {
            cachedSurahs = emptyList()
            return emptyList()
        }
        val jsonString = clearanceRegistry.readAllowedText(context, assetPath)
        if (jsonString == null) {
            cachedSurahs = emptyList()
            return emptyList()
        }

        val list = mutableListOf<SurahMeta>()
        try {
            val jsonArray = JSONArray(jsonString)

            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                val number = obj.optInt("number", i + 1)
                val albName = obj.optString("name", "Sure $number")
                val meaning = obj.optString("meaning", "")
                val arabic = obj.optString("arabic", "")
                val verses = obj.optInt("verses", 0)
                val revelation = obj.optString("revelation", "Meke")

                val engPair = englishNames[number] ?: Pair(albName, meaning)
                val engName = engPair.first
                val engMeaning = engPair.second

                val estTime = kotlin.math.max(1, (verses * 0.4).toInt())

                val meta = SurahMeta(
                    number = number,
                    name = albName,
                    albanianName = albName,
                    englishName = engName,
                    meaning = meaning.ifBlank { engMeaning },
                    arabic = arabic,
                    verses = verses,
                    revelation = revelation,
                    revelationOrder = getRevelationOrder(number),
                    juzStart = getJuzForSurah(number),
                    hizbStart = getHizbForSurah(number),
                    hasSajdah = hasSajdahInSurah(number),
                    estimatedReadingTimeMinutes = estTime
                )
                list.add(meta)
            }
        } catch (e: Exception) {
            cachedSurahs = emptyList()
            return emptyList()
        }

        cachedSurahs = list
        return list
    }

    fun getSurah(number: Int): SurahMeta? {
        return loadAllSurahs().firstOrNull { it.number == number }
    }

    private fun getRevelationOrder(surahNum: Int): Int {
        val orders = intArrayOf(
            5, 87, 89, 92, 112, 51, 39, 88, 113, 51,
            52, 53, 96, 72, 54, 70, 50, 69, 44, 45,
            73, 103, 54, 102, 42, 47, 48, 49, 85, 84,
            79, 75, 90, 58, 43, 41, 56, 38, 59, 60,
            61, 62, 63, 64, 65, 66, 95, 111, 108, 37,
            67, 76, 23, 86, 97, 106, 91, 101, 100, 91,
            109, 110, 107, 108, 103, 104, 77, 18, 19, 20,
            21, 22, 23, 24, 25, 26, 27, 28, 29, 30,
            31, 32, 33, 34, 35, 36, 1, 2, 3, 4,
            5, 6, 7, 8, 9, 10, 11, 12, 13, 14,
            15, 16, 17, 114
        )
        return if (surahNum in 1..114) orders[surahNum - 1] else surahNum
    }

    private fun getJuzForSurah(surahNum: Int): Int {
        return when {
            surahNum < 2 -> 1
            surahNum == 2 -> 1
            surahNum == 3 -> 3
            surahNum == 4 -> 4
            surahNum == 5 -> 6
            surahNum == 6 -> 7
            surahNum == 7 -> 8
            surahNum == 8 -> 9
            surahNum == 9 -> 10
            surahNum in 10..11 -> 11
            surahNum in 12..14 -> 12
            surahNum in 15..16 -> 14
            surahNum in 17..18 -> 15
            surahNum in 19..20 -> 16
            surahNum in 21..22 -> 17
            surahNum in 23..25 -> 18
            surahNum in 26..28 -> 19
            surahNum in 29..32 -> 21
            surahNum in 33..36 -> 22
            surahNum in 37..39 -> 23
            surahNum in 40..45 -> 24
            surahNum in 46..51 -> 26
            surahNum in 52..57 -> 27
            surahNum in 58..66 -> 28
            surahNum in 67..77 -> 29
            else -> 30
        }
    }

    private fun getHizbForSurah(surahNum: Int): Int {
        return ((getJuzForSurah(surahNum) - 1) * 2) + 1
    }

    private fun hasSajdahInSurah(surahNum: Int): Boolean {
        val sajdahSurahs = setOf(7, 13, 16, 17, 19, 22, 25, 27, 32, 38, 41, 53, 84, 96)
        return sajdahSurahs.contains(surahNum)
    }
}
