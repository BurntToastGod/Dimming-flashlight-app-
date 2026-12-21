package com.lumen.flashlight.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.lumen.flashlight.settings.ThemeChoice
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsRepositoryTest {
    @Test
    fun updatesArePersistedAndObserved() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val repository = SettingsRepository(context)
        val initial = repository.preferences.first()

        try {
            repository.setTheme(ThemeChoice.LIGHT)
            repository.setBrightness(42)

            val updated = repository.preferences.first {
                it.theme == ThemeChoice.LIGHT && it.brightnessPercent == 42
            }
            assertEquals(ThemeChoice.LIGHT, updated.theme)
            assertEquals(42, updated.brightnessPercent)
        } finally {
            repository.setTheme(initial.theme)
            repository.setBrightness(initial.brightnessPercent)
        }
    }
}
