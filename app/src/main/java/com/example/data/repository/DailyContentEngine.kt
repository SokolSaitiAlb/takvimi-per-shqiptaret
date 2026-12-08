package com.example.data.repository

import com.example.data.models.Dhikr
import com.example.data.models.Dua
import com.example.data.models.Hadith
import java.util.Calendar

class DailyContentEngine(private val assetRepository: AssetRepository) {

    fun getDailyDhikr(dayOfYear: Int = getCurrentDayOfYear()): Dhikr {
        val dhikrs = assetRepository.getDhikrs()
        if (dhikrs.isEmpty()) {
            return Dhikr(
                id = "fallback",
                category = "general",
                title = "SubhanAllah",
                arabic = "سُبْحَانَ اللَّهِ",
                transliteration = "SubhanAllah",
                translation = "Lavdi i qoftë Allahut",
                count = 33,
                source = "Buhariu"
            )
        }
        
        // Search in daily_content.json configurations
        val configs = assetRepository.getDailyContentConfigs()
        val match = configs.find { it.dayIndex == dayOfYear } ?: configs.find { it.dayIndex == ((dayOfYear % configs.size) + 1) }
        if (match != null) {
            val found = dhikrs.find { it.id == match.dhikrId }
            if (found != null) return found
        }
        
        // Fallback or rotation by index modulo to easily handle massive future datasets
        val index = (dayOfYear - 1).coerceAtLeast(0) % dhikrs.size
        return dhikrs[index]
    }

    fun getDailyDua(dayOfYear: Int = getCurrentDayOfYear()): Dua {
        val duas = assetRepository.getDuas()
        if (duas.isEmpty()) {
            return Dua(
                id = "fallback",
                category = "morning",
                title = "Lutja e mëngjesit",
                arabic = "اللَّهُمَّ عافِني في بَدَني",
                transliteration = "Allāhumma 'āfinī fī badanī",
                translation = "O Allah, më jep shëndet në trupin tim",
                source = "Ebu Davudi"
            )
        }

        val configs = assetRepository.getDailyContentConfigs()
        val match = configs.find { it.dayIndex == dayOfYear } ?: configs.find { it.dayIndex == ((dayOfYear % configs.size) + 1) }
        if (match != null) {
            val found = duas.find { it.id == match.duaId }
            if (found != null) return found
        }

        val index = (dayOfYear - 1).coerceAtLeast(0) % duas.size
        return duas[index]
    }

    fun getDailyHadith(dayOfYear: Int = getCurrentDayOfYear()): Hadith {
        val hadiths = assetRepository.getHadithe()
        if (hadiths.isEmpty()) {
            return Hadith(
                id = "fallback",
                category = "faith",
                text = "قُلْ آمَنْتُ بِاللَّهِ فَاسْتَقِمْ",
                translation = "Thuaj: Kam besuar Allahun, pastaj qëndro i palëkundur!",
                narrator = "Sufjan ibn Abdullah",
                source = "Muslimi",
                reference = "Hadithi 21"
            )
        }

        val configs = assetRepository.getDailyContentConfigs()
        val match = configs.find { it.dayIndex == dayOfYear } ?: configs.find { it.dayIndex == ((dayOfYear % configs.size) + 1) }
        if (match != null) {
            val found = hadiths.find { it.id == match.hadithId }
            if (found != null) return found
        }

        val index = (dayOfYear - 1).coerceAtLeast(0) % hadiths.size
        return hadiths[index]
    }

    companion object {
        fun getCurrentDayOfYear(): Int {
            return Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        }
    }
}
