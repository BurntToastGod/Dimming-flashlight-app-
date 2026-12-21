package com.lumen.flashlight.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ScreenLightColorTest {
    @Test
    fun allScreenLightColorsUseOpaqueArgbValues() {
        ScreenLightColor.entries.forEach { color ->
            assertEquals(255, color.argb ushr 24)
        }
        assertEquals(0xFFFFFFFFL.toInt(), ScreenLightColor.WHITE.argb)
        assertEquals(0xFFFF3333L.toInt(), ScreenLightColor.RED.argb)
        assertEquals(0xFFFFB300L.toInt(), ScreenLightColor.AMBER.argb)
    }
}
