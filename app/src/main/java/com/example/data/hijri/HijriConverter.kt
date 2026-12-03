package com.example.data.hijri

import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoField

object HijriConverter {

    val hijriMonths = listOf(
        "Muharrem", "Safer", "Rebiul-Evvel", "Rebiul-Ahir",
        "Xhumadel-Ula", "Xhumadel-Ahir", "Rexheb", "Shaban",
        "Ramazan", "Sheval", "Dhul-Kade", "Dhul-Hixhxhe"
    )

    fun toHijri(date: LocalDate): HijrahDate {
        return HijrahDate.from(date)
    }

    fun toGregorian(hijriYear: Int, hijriMonth: Int, hijriDay: Int): LocalDate {
        val hijriDate = HijrahDate.of(hijriYear, hijriMonth, hijriDay)
        return LocalDate.from(hijriDate)
    }

    fun formatHijri(hijrahDate: HijrahDate): String {
        val day = hijrahDate.get(ChronoField.DAY_OF_MONTH)
        val month = hijrahDate.get(ChronoField.MONTH_OF_YEAR)
        val year = hijrahDate.get(ChronoField.YEAR_OF_ERA)
        return "$day ${hijriMonths.getOrElse(month - 1) { "Panjohur" }} $year AH"
    }

    fun getHijriMonthName(monthIndex: Int): String {
        return hijriMonths.getOrElse(monthIndex - 1) { "Panjohur" }
    }

    /**
     * Ramadan (Hijri month 10, i.e. month index 9) always belongs to the year that follows
     * the "complete" Hijri year in which it starts. Pure calendar helper so callers derive
     * the displayed Ramadan year from an explicit date instead of the device-default clock.
     */
    fun resolveRamadanYear(hijriYear: Int, hijriMonth: Int): Int {
        return if (hijriMonth > 9) hijriYear + 1 else hijriYear
    }

    fun daysUntilNextRamadan(currentDate: LocalDate): Long {
        val currentHijri = toHijri(currentDate)
        val currentYear = currentHijri.get(ChronoField.YEAR_OF_ERA)
        val currentMonth = currentHijri.get(ChronoField.MONTH_OF_YEAR)
        
        val ramadanYear = resolveRamadanYear(currentYear, currentMonth)
        
        // Find approximate date of next Ramadan
        val nextRamadanHijri = java.time.chrono.HijrahDate.of(ramadanYear, 9, 1)
        val nextRamadanGregorian = LocalDate.from(nextRamadanHijri)
        
        return java.time.temporal.ChronoUnit.DAYS.between(currentDate, nextRamadanGregorian)
    }
    
    fun daysUntilNextEidFitr(currentDate: LocalDate): Long {
        val currentHijri = toHijri(currentDate)
        val currentYear = currentHijri.get(ChronoField.YEAR_OF_ERA)
        val currentMonth = currentHijri.get(ChronoField.MONTH_OF_YEAR)
        
        val eidYear = if (currentMonth > 10 || (currentMonth == 10 && currentHijri.get(ChronoField.DAY_OF_MONTH) > 1)) currentYear + 1 else currentYear
        
        val nextEidHijri = java.time.chrono.HijrahDate.of(eidYear, 10, 1)
        val nextEidGregorian = LocalDate.from(nextEidHijri)
        
        return java.time.temporal.ChronoUnit.DAYS.between(currentDate, nextEidGregorian)
    }
}
