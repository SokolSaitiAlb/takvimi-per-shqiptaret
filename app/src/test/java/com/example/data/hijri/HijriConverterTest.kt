package com.example.data.hijri

import org.junit.Assert.assertEquals
import org.junit.Test

class HijriConverterTest {

    @Test
    fun ramadanYearDerivesFromExplicitHijriMonth() {
        // Ramadan is Hijri month 10 (1-based) and always belongs to the year that follows
        // the "complete" Hijri year in which it starts.
        assertEquals(1446, HijriConverter.resolveRamadanYear(1446, 9))
        assertEquals(1447, HijriConverter.resolveRamadanYear(1446, 10))
        assertEquals(1447, HijriConverter.resolveRamadanYear(1447, 9))
        assertEquals(1448, HijriConverter.resolveRamadanYear(1447, 10))
    }
}
