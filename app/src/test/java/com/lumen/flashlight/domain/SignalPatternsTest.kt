package com.lumen.flashlight.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout

class SignalPatternsTest {
    @Test
    fun sosContainsThreeShortThreeLongAndThreeShortPulses() {
        val pulses = SignalPatterns.sos.filter { it.isOn }
        assertEquals(9, pulses.size)
        assertEquals(listOf(250L, 250L, 250L, 750L, 750L, 750L, 250L, 250L, 250L),
            pulses.map { it.durationMillis })
        assertEquals(
            listOf(250L, 250L, 750L, 250L, 250L, 750L, 250L, 250L, 750L),
            SignalPatterns.sos.filterNot { it.isOn }.map { it.durationMillis },
        )
        assertEquals(1_000L, SignalPatterns.REPEAT_PAUSE)
        assertTrue(SignalPatterns.sos.last().isOn.not())
    }

    @Test
    fun cancellingSosAlwaysLeavesTheTorchOff() = runBlocking {
        val states = mutableListOf<Boolean>()
        val job = launch {
            SignalPatterns.repeatSos(
                setTorch = { states += it; true },
            )
        }

        withTimeout(1_000) {
            while (states.size < 2) delay(1)
        }
        job.cancelAndJoin()

        assertEquals(false, states.last())
    }
}
