package com.lumen.flashlight.presentation

import android.app.Application
import android.os.SystemClock
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.lumen.flashlight.LumenApplication
import com.lumen.flashlight.data.SettingsRepository
import com.lumen.flashlight.data.UserPreferences
import com.lumen.flashlight.domain.LumenPreset
import com.lumen.flashlight.domain.ScreenLightColor
import com.lumen.flashlight.domain.SignalMode
import com.lumen.flashlight.domain.SignalPatterns
import com.lumen.flashlight.domain.StrobePattern
import com.lumen.flashlight.domain.TorchState
import com.lumen.flashlight.hardware.TorchController
import com.lumen.flashlight.navigation.AppSection
import com.lumen.flashlight.settings.ThemeChoice
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class LumenUiState(
    val preferences: UserPreferences = UserPreferences(),
    val torch: TorchState = TorchState(),
    val section: AppSection = AppSection.FLASHLIGHT,
    val signalMode: SignalMode = SignalMode.NONE,
    val brightnessOverride: Int? = null,
    val sessionSeconds: Long = 0,
    val preferencesLoaded: Boolean = false,
) {
    val brightnessPercent: Int
        get() = brightnessOverride ?: if (preferences.rememberBrightness) {
            preferences.brightnessPercent
        } else {
            preferences.defaultBrightness
        }

    val currentBrightnessPercent: Int
        get() = if (torch.isOn && torch.supportsStrength) {
            torch.brightnessPercent
        } else {
            brightnessPercent
        }
}

class LumenViewModel(application: Application) : AndroidViewModel(application) {
    private val lumenApp = application as LumenApplication
    private val controller: TorchController = lumenApp.torchController
    private val repository: SettingsRepository = lumenApp.settingsRepository
    private val preferences = repository.preferences.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        UserPreferences(),
    )
    private val section = MutableStateFlow(AppSection.FLASHLIGHT)
    private val signalMode = MutableStateFlow(SignalMode.NONE)
    private val brightnessOverride = MutableStateFlow<Int?>(null)
    private val sessionSeconds = MutableStateFlow(0L)
    private val preferencesLoaded = MutableStateFlow(false)
    private var patternJob: Job? = null
    private var patternGeneration = 0L
    private var sessionStartedAt: Long? = null
    private var lastTorchOn = false
    private val torchDispatcher = Dispatchers.IO.limitedParallelism(1)

    private val auxiliary = combine(section, signalMode, sessionSeconds, preferencesLoaded) {
            selectedSection, mode, session, loaded ->
        AuxiliaryState(selectedSection, mode, session, loaded)
    }

    val uiState: StateFlow<LumenUiState> = combine(
        preferences,
        controller.state,
        brightnessOverride,
        auxiliary,
    ) { prefs, torch, brightness, extra ->
        LumenUiState(
            preferences = prefs,
            torch = torch,
            section = extra.section,
            signalMode = extra.signalMode,
            brightnessOverride = brightness,
            sessionSeconds = extra.sessionSeconds,
            preferencesLoaded = extra.preferencesLoaded,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LumenUiState())

    init {
        lumenApp.stopActiveMode = ::stopPattern
        viewModelScope.launch(torchDispatcher) { controller.refresh() }
        viewModelScope.launch {
            repository.preferences.first()
            preferencesLoaded.value = true
        }
        viewModelScope.launch {
            controller.state.collect { torch ->
                if (torch.isOn && sessionStartedAt == null) {
                    sessionStartedAt = SystemClock.elapsedRealtime()
                    sessionSeconds.value = 0L
                    viewModelScope.launch { updateSessionClock() }
                } else if (!torch.isOn && sessionStartedAt != null) {
                    sessionStartedAt = null
                    sessionSeconds.value = 0L
                }
                lastTorchOn = torch.isOn
            }
        }
    }

    fun selectSection(value: AppSection) {
        if (value != AppSection.MODES) stopPattern()
        section.value = value
    }

    fun setTorchEnabled(enabled: Boolean) {
        if (enabled && !controller.state.value.hasFlash) return
        if (!enabled) stopPattern()
        viewModelScope.launch(torchDispatcher) {
            val error = controller.setEnabled(enabled, effectiveBrightness())
            if (error != null) {
                Log.w(TAG, "Torch request failed: $error")
            }
        }
    }

    fun refreshHardware() {
        viewModelScope.launch(torchDispatcher) { controller.refresh() }
    }

    fun updateBrightness(percent: Int) {
        val value = percent.coerceIn(1, 100)
        brightnessOverride.value = value
        viewModelScope.launch(torchDispatcher) { controller.setBrightness(value) }
    }

    fun saveBrightness(percent: Int) {
        val value = percent.coerceIn(1, 100)
        viewModelScope.launch {
            repository.setBrightness(value)
            brightnessOverride.value =
                if (preferences.value.rememberBrightness) null else value
        }
    }

    fun setDefaultBrightness(percent: Int) {
        val value = percent.coerceIn(1, 100)
        viewModelScope.launch {
            repository.setDefaultBrightness(value)
            if (!preferences.value.rememberBrightness) {
                brightnessOverride.value = value
                withContext(torchDispatcher) { controller.setBrightness(value) }
            }
        }
    }

    fun startStrobe() {
        startPattern(SignalMode.STROBE) {
            StrobePattern.repeat(
                frequency = { preferences.value.strobeFrequency },
                setTorch = { enabled ->
                    controller.setEnabled(enabled, effectiveBrightness()) == null
                },
            )
        }
    }

    fun startSos() {
        startPattern(SignalMode.SOS) {
            SignalPatterns.repeatSos(
                setTorch = { enabled ->
                    controller.setEnabled(enabled, effectiveBrightness()) == null
                },
            )
        }
    }

    @Synchronized
    fun stopPattern() {
        val active = signalMode.value != SignalMode.NONE
        lumenApp.isSignalActive = false
        patternGeneration += 1
        patternJob?.cancel()
        patternJob = null
        signalMode.value = SignalMode.NONE
        if (active) viewModelScope.launch(torchDispatcher) { controller.setEnabled(false) }
    }

    @Synchronized
    private fun startPattern(mode: SignalMode, block: suspend kotlinx.coroutines.CoroutineScope.() -> Unit) {
        if (!controller.state.value.hasFlash) {
            stopPattern()
            return
        }
        val previous = patternJob
        if (previous != null) {
            patternGeneration += 1
            previous.cancel()
        }
        val generation = ++patternGeneration
        signalMode.value = mode
        lumenApp.isSignalActive = true
        patternJob = viewModelScope.launch(torchDispatcher) {
            try {
                previous?.join()
                if (!isActive || generation != patternGeneration) return@launch
                block()
            } catch (exception: CancellationException) {
                throw exception
            } finally {
                controller.setEnabled(false)
                synchronized(this@LumenViewModel) {
                    if (generation == patternGeneration) {
                        lumenApp.isSignalActive = false
                        signalMode.value = SignalMode.NONE
                        patternJob = null
                    }
                }
            }
        }
    }

    fun setStrobeFrequency(value: Int) {
        viewModelScope.launch { repository.setStrobeFrequency(value.coerceIn(1, 12)) }
    }

    fun setTheme(value: ThemeChoice) = viewModelScope.launch { repository.setTheme(value) }
    fun setHaptics(value: Boolean) = viewModelScope.launch { repository.setHaptics(value) }
    fun setSounds(value: Boolean) = viewModelScope.launch { repository.setSounds(value) }
    fun setRememberBrightness(value: Boolean) = viewModelScope.launch {
        val selected = if (value) {
            brightnessOverride.value ?: preferences.value.brightnessPercent
        } else {
            preferences.value.defaultBrightness
        }
        if (value && brightnessOverride.value != null) {
            repository.setBrightness(selected)
        }
        repository.setRememberBrightness(value)
        brightnessOverride.value = null
        withContext(torchDispatcher) { controller.setBrightness(selected) }
    }
    fun setStartupAnimation(value: Boolean) =
        viewModelScope.launch { repository.setStartupAnimation(value) }
    fun setBatteryWarning(value: Boolean) =
        viewModelScope.launch { repository.setBatteryWarning(value) }
    fun setScreenBrightness(value: Float) =
        viewModelScope.launch { repository.setScreenBrightness(value) }
    fun setScreenColor(value: ScreenLightColor) =
        viewModelScope.launch { repository.setScreenColor(value) }

    fun savePreset(name: String) {
        val normalized = name.trim().take(32)
        if (normalized.isEmpty()) return
        val prefs = preferences.value
        viewModelScope.launch {
            repository.savePreset(
                LumenPreset(
                    name = normalized,
                    brightnessPercent = brightnessOverride.value
                        ?: if (prefs.rememberBrightness) prefs.brightnessPercent
                        else prefs.defaultBrightness,
                    screenColor = prefs.screenColor.name,
                    strobeFrequency = prefs.strobeFrequency,
                ),
            )
        }
    }

    fun applyPreset(preset: LumenPreset) {
        val color = ScreenLightColor.entries.firstOrNull { it.name == preset.screenColor }
            ?: ScreenLightColor.WHITE
        viewModelScope.launch {
            repository.setBrightness(preset.brightnessPercent)
            repository.setDefaultBrightness(preset.brightnessPercent)
            repository.setScreenColor(color)
            repository.setStrobeFrequency(preset.strobeFrequency)
            brightnessOverride.value = if (preferences.value.rememberBrightness) {
                null
            } else {
                preset.brightnessPercent
            }
            withContext(torchDispatcher) { controller.setBrightness(preset.brightnessPercent) }
        }
    }

    fun deletePreset(name: String) {
        viewModelScope.launch { repository.deletePreset(name) }
    }

    fun openScreenLight() {
        section.value = AppSection.MODES
        stopPattern()
        screenLight.value = true
    }

    fun closeScreenLight() {
        screenLight.value = false
    }

    private val screenLight = MutableStateFlow(false)
    val isScreenLight: StateFlow<Boolean> = screenLight.asStateFlow()

    private fun effectiveBrightness(): Int = brightnessOverride.value
        ?: if (preferences.value.rememberBrightness) preferences.value.brightnessPercent
        else preferences.value.defaultBrightness

    private suspend fun updateSessionClock() {
        val startedAt = sessionStartedAt ?: return
        while (lastTorchOn && sessionStartedAt == startedAt) {
            sessionSeconds.value = (SystemClock.elapsedRealtime() - startedAt) / 1_000L
            delay(1_000)
        }
    }

    override fun onCleared() {
        stopPattern()
        lumenApp.turnTorchOff()
        if (lumenApp.stopActiveMode != null) lumenApp.stopActiveMode = null
        super.onCleared()
    }

    private data class AuxiliaryState(
        val section: AppSection,
        val signalMode: SignalMode,
        val sessionSeconds: Long,
        val preferencesLoaded: Boolean,
    )

    companion object {
        private const val TAG = "LumenViewModel"
    }
}
