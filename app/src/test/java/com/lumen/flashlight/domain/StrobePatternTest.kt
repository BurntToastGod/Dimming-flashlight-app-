package com.lumen.flashlight.domain

import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class StrobePatternTest {
    @Test
    fun cancellationTurnsTheTorchOffAndStopsFurtherPulses() = runBlocking {
        val states = mutableListOf<Boolean>()
        val job = launch {
            StrobePattern.repeat(
                frequency = { 12 },
                setTorch = { states += it; true },
            )
        }

        withTimeout(1_000) {
            while (states.isEmpty()) delay(1)
        }
        job.cancelAndJoin()
        val finalStateCount = states.size
        delay(50)

        assertEquals(false, states.last())
        assertEquals(finalStateCount, states.size)
        assertFalse(job.isActive)
    }
}
