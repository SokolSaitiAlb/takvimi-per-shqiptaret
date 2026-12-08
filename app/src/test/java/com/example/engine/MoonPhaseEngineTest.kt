package com.example.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class MoonPhaseEngineTest {

    @Test
    fun newMoonUsesReferenceDate() {
        val info = MoonPhaseEngine.getMoonPhase(LocalDate.of(2000, 1, 6))

        assertEquals(MoonPhase.NEW_MOON, info.phase)
        assertEquals(0, info.illuminationPercentage)
    }

    @Test
    fun fullMoonComputesHighIllumination() {
        // 14 days after the reference new moon falls inside the full-moon phase band.
        val info = MoonPhaseEngine.getMoonPhase(LocalDate.of(2000, 1, 20))

        assertEquals(MoonPhase.FULL_MOON, info.phase)
        assertTrue(info.illuminationPercentage > 90)
    }
}
