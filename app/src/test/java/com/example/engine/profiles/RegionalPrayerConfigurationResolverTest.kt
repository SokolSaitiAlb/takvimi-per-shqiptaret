package com.example.engine.profiles

import org.junit.Assert.*
import org.junit.Test

class RegionalPrayerConfigurationResolverTest {

    @Test
    fun classifyKosovo() {
        val p = RegionalPrayerConfigurationResolver.classify("XK", "Prishtina", "Prishtina", 42.66, 21.16)
        assertEquals("kosovo_independent", p.id)
        assertEquals("Kosovo", p.regionName)
    }

    @Test
    fun classifyPresheva() {
        val p = RegionalPrayerConfigurationResolver.classify("RS", "Presheva", "Presheva", 42.3, 21.65)
        assertEquals("presheva_independent", p.id)
        assertEquals("Presheva", p.regionName)
    }

    @Test
    fun classifyAlbania() {
        val p = RegionalPrayerConfigurationResolver.classify("AL", "Tirana", "Tirana", 41.3, 19.8)
        assertEquals("albania_independent", p.id)
    }

    @Test
    fun classifyNorthMacedonia() {
        val p = RegionalPrayerConfigurationResolver.classify("MK", "Skopje", "Skopje", 42.0, 21.4)
        assertEquals("north_macedonia_independent", p.id)
    }

    @Test
    fun classifyMontenegro() {
        val p = RegionalPrayerConfigurationResolver.classify("ME", "Podgorica", "Podgorica", 42.4, 19.2)
        assertEquals("montenegro_independent", p.id)
    }

    @Test
    fun classifyDiaspora() {
        val p = RegionalPrayerConfigurationResolver.classify("CH", "Geneva", "Geneva", 46.2, 6.1)
        assertEquals("diaspora_independent", p.id)
        assertEquals("Diaspora", p.regionName)
    }

    @Test
    fun proposeRequiresConfirmationWhenDifferent() {
        val proposal = RegionalPrayerConfigurationResolver.propose("AL", "Tirana", "Tirana", 41.3, 19.8, "kosovo_independent")
        assertTrue(proposal.requiresConfirmation)
        assertEquals("albania_independent", proposal.detectedProfile.id)
    }

    @Test
    fun proposeNoConfirmationWhenSame() {
        val proposal = RegionalPrayerConfigurationResolver.propose("AL", "Tirana", "Tirana", 41.3, 19.8, "albania_independent")
        assertFalse(proposal.requiresConfirmation)
    }
}
