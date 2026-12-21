package com.lumen.flashlight.data

import android.content.Context
import android.util.Log
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.lumen.flashlight.domain.LumenPreset
import com.lumen.flashlight.domain.ScreenLightColor
import com.lumen.flashlight.settings.ThemeChoice
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerializationException
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.IOException

private val Context.lumenPreferences by preferencesDataStore(name = "lumen_preferences")

data class UserPreferences(
    val theme: ThemeChoice = ThemeChoice.DARK,
    val hapticsEnabled: Boolean = true,
    val soundsEnabled: Boolean = false,
    val rememberBrightness: Boolean = true,
    val brightnessPercent: Int = 75,
    val defaultBrightness: Int = 75,
    val startupAnimation: Boolean = true,
    val batteryWarning: Boolean = true,
    val screenBrightness: Float = 0.9f,
    val screenColor: ScreenLightColor = ScreenLightColor.WHITE,
    val strobeFrequency: Int = 4,
    val activationCount: Int = 0,
    val usageSeconds: Long = 0L,
    val presets: List<LumenPreset> = emptyList(),
)

class SettingsRepository(context: Context) {
    private val store = context.applicationContext.lumenPreferences
    private val json = Json { ignoreUnknownKeys = true }

    val preferences: Flow<UserPreferences> = store.data
        .catch { exception ->
            if (exception is IOException) {
                Log.e(TAG, "Unable to read LUMEN preferences", exception)
                emit(androidx.datastore.preferences.core.emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { values ->
            val presets = try {
                json.decodeFromString<List<LumenPreset>>(values[Keys.PRESETS] ?: "[]")
            } catch (exception: SerializationException) {
                Log.e(TAG, "Saved presets could not be decoded", exception)
                emptyList()
            }
            UserPreferences(
                theme = enumValue(values[Keys.THEME], ThemeChoice.DARK),
                hapticsEnabled = values[Keys.HAPTICS] ?: true,
                soundsEnabled = values[Keys.SOUNDS] ?: false,
                rememberBrightness = values[Keys.REMEMBER_BRIGHTNESS] ?: true,
                brightnessPercent = (values[Keys.BRIGHTNESS] ?: 75).coerceIn(1, 100),
                defaultBrightness = (values[Keys.DEFAULT_BRIGHTNESS] ?: 75).coerceIn(1, 100),
                startupAnimation = values[Keys.STARTUP_ANIMATION] ?: true,
                batteryWarning = values[Keys.BATTERY_WARNING] ?: true,
                screenBrightness = (values[Keys.SCREEN_BRIGHTNESS] ?: 0.9f).coerceIn(0.1f, 1f),
                screenColor = enumValue(values[Keys.SCREEN_COLOR], ScreenLightColor.WHITE),
                strobeFrequency = (values[Keys.STROBE_FREQUENCY] ?: 4).coerceIn(1, 12),
                activationCount = (values[Keys.ACTIVATION_COUNT] ?: 0).coerceAtLeast(0),
                usageSeconds = (values[Keys.USAGE_SECONDS] ?: 0L).coerceAtLeast(0L),
                presets = presets,
            )
        }

    suspend fun setTheme(value: ThemeChoice) = store.edit { it[Keys.THEME] = value.name }
    suspend fun setHaptics(value: Boolean) = store.edit { it[Keys.HAPTICS] = value }
    suspend fun setSounds(value: Boolean) = store.edit { it[Keys.SOUNDS] = value }
    suspend fun setRememberBrightness(value: Boolean) =
        store.edit { it[Keys.REMEMBER_BRIGHTNESS] = value }
    suspend fun setBrightness(value: Int) = store.edit { it[Keys.BRIGHTNESS] = value.coerceIn(1, 100) }
    suspend fun setDefaultBrightness(value: Int) =
        store.edit { it[Keys.DEFAULT_BRIGHTNESS] = value.coerceIn(1, 100) }
    suspend fun setStartupAnimation(value: Boolean) =
        store.edit { it[Keys.STARTUP_ANIMATION] = value }
    suspend fun setBatteryWarning(value: Boolean) =
        store.edit { it[Keys.BATTERY_WARNING] = value }
    suspend fun setScreenBrightness(value: Float) =
        store.edit { it[Keys.SCREEN_BRIGHTNESS] = value.coerceIn(0.1f, 1f) }
    suspend fun setScreenColor(value: ScreenLightColor) =
        store.edit { it[Keys.SCREEN_COLOR] = value.name }
    suspend fun setStrobeFrequency(value: Int) =
        store.edit { it[Keys.STROBE_FREQUENCY] = value.coerceIn(1, 12) }

    suspend fun recordActivation() = store.edit {
        it[Keys.ACTIVATION_COUNT] = ((it[Keys.ACTIVATION_COUNT] ?: 0) + 1)
    }

    suspend fun addUsage(seconds: Long) {
        if (seconds <= 0) return
        store.edit { it[Keys.USAGE_SECONDS] = (it[Keys.USAGE_SECONDS] ?: 0L) + seconds }
    }

    suspend fun savePreset(preset: LumenPreset) = store.edit { values ->
        val current = try {
            json.decodeFromString<List<LumenPreset>>(values[Keys.PRESETS] ?: "[]")
        } catch (exception: SerializationException) {
            Log.e(TAG, "Replacing invalid saved preset data", exception)
            emptyList()
        }
        val updated = (current.filterNot { it.name.equals(preset.name, ignoreCase = true) } +
            preset).takeLast(MAX_PRESETS)
        values[Keys.PRESETS] = json.encodeToString(updated)
    }

    suspend fun deletePreset(name: String) = store.edit { values ->
        val current = try {
            json.decodeFromString<List<LumenPreset>>(values[Keys.PRESETS] ?: "[]")
        } catch (exception: SerializationException) {
            Log.e(TAG, "Replacing invalid saved preset data", exception)
            emptyList()
        }
        values[Keys.PRESETS] = json.encodeToString(current.filterNot { it.name == name })
    }

    private inline fun <reified T : Enum<T>> enumValue(raw: String?, fallback: T): T =
        raw?.let { value -> enumValues<T>().firstOrNull { it.name == value } } ?: fallback

    private object Keys {
        val THEME = stringPreferencesKey("theme")
        val HAPTICS = booleanPreferencesKey("haptics")
        val SOUNDS = booleanPreferencesKey("sounds")
        val REMEMBER_BRIGHTNESS = booleanPreferencesKey("remember_brightness")
        val BRIGHTNESS = intPreferencesKey("brightness_percent")
        val DEFAULT_BRIGHTNESS = intPreferencesKey("default_brightness")
        val STARTUP_ANIMATION = booleanPreferencesKey("startup_animation")
        val BATTERY_WARNING = booleanPreferencesKey("battery_warning")
        val SCREEN_BRIGHTNESS = floatPreferencesKey("screen_brightness")
        val SCREEN_COLOR = stringPreferencesKey("screen_color")
        val STROBE_FREQUENCY = intPreferencesKey("strobe_frequency")
        val ACTIVATION_COUNT = intPreferencesKey("activation_count")
        val USAGE_SECONDS = longPreferencesKey("usage_seconds")
        val PRESETS = stringPreferencesKey("presets")
    }

    companion object {
        private const val TAG = "LumenSettings"
        private const val MAX_PRESETS = 30
    }
}
