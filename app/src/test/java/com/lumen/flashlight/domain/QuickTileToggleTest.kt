package com.lumen.flashlight.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickTileToggleTest {
    @Test
    fun tappingDuringAnActiveSignalAlwaysRequestsOff() {
        assertFalse(quickTileShouldEnableTorch(torchIsOn = true, signalIsActive = true))
        assertFalse(quickTileShouldEnableTorch(torchIsOn = false, signalIsActive = true))
    }

    @Test
    fun otherwiseTileTogglesTheSteadyTorchState() {
        assertTrue(quickTileShouldEnableTorch(torchIsOn = false, signalIsActive = false))
        assertFalse(quickTileShouldEnableTorch(torchIsOn = true, signalIsActive = false))
    }
}
