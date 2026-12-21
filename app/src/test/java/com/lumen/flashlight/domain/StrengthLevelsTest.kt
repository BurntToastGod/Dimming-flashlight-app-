package com.lumen.flashlight.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StrengthLevelsTest {
    @Test
    fun percentageUsesTheHardwareMinimumAndMaximum() {
        assertEquals(1, StrengthLevels.fromPercent(0, 10))
        assertEquals(1, StrengthLevels.fromPercent(1, 10))
        assertEquals(10, StrengthLevels.fromPercent(100, 10))
        assertEquals(5, StrengthLevels.fromPercent(50, 10))
    }

    @Test
    fun percentagesAndLevelsRoundTripAcrossTheSupportedRange() {
        for (percent in 1..100) {
            val level = StrengthLevels.fromPercent(percent, 8)
            assertTrue(level in 1..8)
            assertTrue(kotlin.math.abs(StrengthLevels.toPercent(level, 8) - percent) <= 7)
        }
    }

    @Test
    fun variableStrengthRequiresAndroid13AndMoreThanOneLevel() {
        assertFalse(StrengthLevels.detect(32, 8).supported)
        assertFalse(StrengthLevels.detect(32, 8).informationAvailable)
        assertFalse(StrengthLevels.detect(33, 1).supported)
        assertTrue(StrengthLevels.detect(33, 1).informationAvailable)
        assertTrue(StrengthLevels.detect(33, 8).supported)
        val unreported = StrengthLevels.detect(33, null)
        assertEquals(1, unreported.maximumLevel)
        assertFalse(unreported.informationAvailable)
    }
}
