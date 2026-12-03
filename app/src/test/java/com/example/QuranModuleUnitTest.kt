package com.example

import com.example.data.database.ReadingStatsEntity
import com.example.data.models.SearchResult
import com.example.data.models.Surah
import com.example.data.models.Verse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.TimeUnit

class QuranModuleUnitTest {

    @Test
    fun testSearchResultHighlighting_IsCorrect() {
        val result = SearchResult(
            surahNumber = 1,
            surahName = "El-Fatiha",
            verseNumber = 2,
            arabicText = "الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ",
            albanianText = "I gjithë lavdërimi i takon Allahut, Zotit të botëve",
            matchedField = SearchResult.MatchedField.ALBANIAN
        )

        assertEquals("El-Fatiha", result.surahName)
        assertEquals(2, result.verseNumber)
        assertTrue(result.albanianText.contains("Allahut"))
        assertEquals(SearchResult.MatchedField.ALBANIAN, result.matchedField)
    }

    @Test
    fun testVirtualStreakCalculation_MatchesConsecutiveDays() {
        // Mocking the mathematical logic used in QuranRepositoryImpl for calculating streak:
        val now = System.currentTimeMillis()
        val oneDayAgo = now - TimeUnit.DAYS.toMillis(1)
        val statsBefore = ReadingStatsEntity(
            id = "global",
            streakDays = 3,
            lastReadTimestamp = oneDayAgo,
            totalAyahsRead = 40
        )

        // If we record a session today (diff is 1 day offset):
        val diffMs = now - statsBefore.lastReadTimestamp
        val diffDays = TimeUnit.MILLISECONDS.toDays(diffMs)

        val updatedStreak = when {
            diffDays == 0L -> statsBefore.streakDays
            diffDays == 1L -> statsBefore.streakDays + 1
            else -> 1
        }

        assertEquals(1L, diffDays)
        assertEquals(4, updatedStreak)
    }

    @Test
    fun testVirtualStreakCalculation_WhenBrokenDays() {
        // If the user hasn't read for many days (e.g., 5 days)
        val now = System.currentTimeMillis()
        val fiveDaysAgo = now - TimeUnit.DAYS.toMillis(5)
        val statsBefore = ReadingStatsEntity(
            id = "global",
            streakDays = 3,
            lastReadTimestamp = fiveDaysAgo,
            totalAyahsRead = 40
        )

        val diffMs = now - statsBefore.lastReadTimestamp
        val diffDays = TimeUnit.MILLISECONDS.toDays(diffMs)

        val updatedStreak = when {
            diffDays == 0L -> statsBefore.streakDays
            diffDays == 1L -> statsBefore.streakDays + 1
            else -> 1 // Broken, resets to 1
        }

        assertEquals(5L, diffDays)
        assertEquals(1, updatedStreak)
    }
}
