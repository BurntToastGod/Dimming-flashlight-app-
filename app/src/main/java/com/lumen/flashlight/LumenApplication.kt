package com.lumen.flashlight

import android.app.Application
import android.os.SystemClock
import android.util.Log
import com.lumen.flashlight.data.SettingsRepository
import com.lumen.flashlight.domain.TorchTransition
import com.lumen.flashlight.domain.torchTransition
import com.lumen.flashlight.hardware.TorchController
import com.lumen.flashlight.services.TorchNotification
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

class LumenApplication : Application() {
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    @Volatile
    var stopActiveMode: (() -> Unit)? = null

    @Volatile
    var isSignalActive: Boolean = false

    val torchController: TorchController by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        TorchController(this)
    }

    val settingsRepository: SettingsRepository by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        SettingsRepository(this)
    }

    fun turnTorchOff() {
        applicationScope.launch(Dispatchers.IO) {
            val error = torchController.setEnabled(false)
            if (error != null) {
                Log.w(TAG, "Unable to turn off the flashlight during app shutdown: $error")
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        applicationScope.launch {
            var previous = false
            var startedAt: Long? = null
            var stopJob: Job? = null
            torchController.state.collect { state ->
                when (torchTransition(previous, state.isOn)) {
                    TorchTransition.ACTIVATED -> {
                        stopJob?.cancel()
                        stopJob = null
                        if (startedAt == null) {
                            startedAt = SystemClock.elapsedRealtime()
                            settingsRepository.recordActivation()
                            TorchNotification.start(this@LumenApplication)
                        }
                    }
                    TorchTransition.DEACTIVATED -> {
                        if (startedAt != null && stopJob == null) {
                            stopJob = applicationScope.launch {
                                delay(SESSION_END_GRACE_MILLIS)
                                if (!torchController.state.value.isOn) {
                                    val duration = startedAt?.let {
                                        (SystemClock.elapsedRealtime() - it) / 1_000L
                                    } ?: 0L
                                    startedAt = null
                                    settingsRepository.addUsage(duration)
                                    TorchNotification.stop(this@LumenApplication)
                                }
                                stopJob = null
                            }
                        }
                    }
                    TorchTransition.NONE -> Unit
                }
                previous = state.isOn
            }
        }

    }

    companion object {
        private const val TAG = "LumenApplication"
        private const val SESSION_END_GRACE_MILLIS = 2_000L
    }
}
