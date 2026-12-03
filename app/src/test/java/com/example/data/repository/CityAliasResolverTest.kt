package com.example.data.repository

import org.junit.Assert.assertEquals
import org.junit.Test

class CityAliasResolverTest {
    @Test
    fun `test normalizeCountry`() {
        assertEquals("xk", CityAliasResolver.normalizeCountry("Kosova"))
        assertEquals("xk", CityAliasResolver.normalizeCountry("kosovë"))
        assertEquals("al", CityAliasResolver.normalizeCountry("Albania"))
        assertEquals("al", CityAliasResolver.normalizeCountry("Shqipëri"))
        assertEquals("mk", CityAliasResolver.normalizeCountry("Macedonia"))
        assertEquals("mk", CityAliasResolver.normalizeCountry("Maqedoni"))
        assertEquals("rs", CityAliasResolver.normalizeCountry("Serbia"))
        assertEquals("rs", CityAliasResolver.normalizeCountry("Lugina e Preshevës"))
        assertEquals("me", CityAliasResolver.normalizeCountry("Montenegro"))
        assertEquals("me", CityAliasResolver.normalizeCountry("Mali i Zi"))
        assertEquals("diaspore", CityAliasResolver.normalizeCountry("Diaspora"))
    }

    @Test
    fun `test normalizeCity`() {
        assertEquals("prishtine", CityAliasResolver.normalizeCity("Prishtina"))
        assertEquals("prishtine", CityAliasResolver.normalizeCity("Prishtinë"))
        assertEquals("tirane", CityAliasResolver.normalizeCity("Tirana"))
        assertEquals("shkup", CityAliasResolver.normalizeCity("Skopje"))
        assertEquals("presheve", CityAliasResolver.normalizeCity("Preshevo"))
        assertEquals("podgorice", CityAliasResolver.normalizeCity("Podgorica"))
        assertEquals("diaspore", CityAliasResolver.normalizeCity("Diasporë"))
        assertEquals("othercity", CityAliasResolver.normalizeCity("Other City"))
    }
}
