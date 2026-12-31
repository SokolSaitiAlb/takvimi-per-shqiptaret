package com.example.ui.components

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdaptiveNavigationTest {
    @Test
    fun compactWidthUsesBottomNavigation() {
        assertFalse(shouldUseNavigationRail(599))
        assertFalse(shouldUseNavigationRail(411))
    }

    @Test
    fun expandedWidthUsesNavigationRail() {
        assertTrue(shouldUseNavigationRail(600))
        assertTrue(shouldUseNavigationRail(840))
    }
}
