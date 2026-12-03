package com.example.engine

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.floor

enum class MoonPhase(val phaseName: String, val icon: String) {
    NEW_MOON("Hëna e Re", "🌑"),
    WAXING_CRESCENT("Drapër në Rritje", "🌒"),
    FIRST_QUARTER("Çereku i Parë", "🌓"),
    WAXING_GIBBOUS("Gjysmëhënë në Rritje", "🌔"),
    FULL_MOON("Hëna e Plotë", "🌕"),
    WANING_GIBBOUS("Gjysmëhënë në Zvogëlim", "🌖"),
    LAST_QUARTER("Çereku i Fundit", "🌗"),
    WANING_CRESCENT("Drapër në Zvogëlim", "🌘")
}

data class MoonPhaseInfo(
    val phase: MoonPhase,
    val illuminationPercentage: Int,
    val ageDays: Double
)

object MoonPhaseEngine {
    // Known new moon reference date
    private val REFERENCE_NEW_MOON = LocalDate.of(2000, 1, 6)
    private const val LUNAR_CYCLE_DAYS = 29.53058867

    fun getMoonPhase(date: LocalDate): MoonPhaseInfo {
        val daysSinceNewMoon = ChronoUnit.DAYS.between(REFERENCE_NEW_MOON, date)
        val phaseCycle = (daysSinceNewMoon % LUNAR_CYCLE_DAYS)
        val normalizedPhase = if (phaseCycle < 0) phaseCycle + LUNAR_CYCLE_DAYS else phaseCycle

        val age = normalizedPhase
        val illumination = ((1 - kotlin.math.cos(age * 2 * Math.PI / LUNAR_CYCLE_DAYS)) / 2 * 100).toInt()

        val phase = when {
            age < 1.84 -> MoonPhase.NEW_MOON
            age < 5.53 -> MoonPhase.WAXING_CRESCENT
            age < 9.22 -> MoonPhase.FIRST_QUARTER
            age < 12.91 -> MoonPhase.WAXING_GIBBOUS
            age < 16.61 -> MoonPhase.FULL_MOON
            age < 20.30 -> MoonPhase.WANING_GIBBOUS
            age < 23.99 -> MoonPhase.LAST_QUARTER
            age < 27.68 -> MoonPhase.WANING_CRESCENT
            else -> MoonPhase.NEW_MOON
        }

        return MoonPhaseInfo(phase, illumination, age)
    }
}
