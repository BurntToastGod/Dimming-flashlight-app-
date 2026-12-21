package com.lumen.flashlight.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class TorchTransitionTest {
    @Test
    fun recordsOnlyActualOnAndOffEdges() {
        assertEquals(TorchTransition.ACTIVATED, torchTransition(false, true))
        assertEquals(TorchTransition.DEACTIVATED, torchTransition(true, false))
        assertEquals(TorchTransition.NONE, torchTransition(false, false))
        assertEquals(TorchTransition.NONE, torchTransition(true, true))
    }
}
