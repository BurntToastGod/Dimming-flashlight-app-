package com.lumen.flashlight.services

import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.app.PendingIntent
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.lifecycleScope
import com.lumen.flashlight.LumenApplication
import com.lumen.flashlight.MainActivity
import com.lumen.flashlight.R
import com.lumen.flashlight.domain.quickTileShouldEnableTorch
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class LumenTileService : TileService(), LifecycleOwner {
    private val registry by lazy { LifecycleRegistry(this) }
    private val actionScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    override val lifecycle: Lifecycle get() = registry
    private var stateJob: Job? = null
    private var actionJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        registry.currentState = Lifecycle.State.CREATED
    }

    override fun onStartListening() {
        super.onStartListening()
        registry.currentState = Lifecycle.State.STARTED
        val controller = (application as LumenApplication).torchController
        stateJob?.cancel()
        stateJob = lifecycleScope.launch {
            withContext(Dispatchers.IO) { controller.refresh() }
            controller.state.collect { state ->
                qsTile?.apply {
                    icon = Icon.createWithResource(this@LumenTileService, R.drawable.ic_lumen)
                    label = getString(R.string.tile_label)
                    state = if (state.isOn) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
                    if (state.hasFlash) {
                        updateTile()
                    } else {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            subtitle = "No flash hardware"
                        } else {
                            label = "No flash"
                        }
                        updateTile()
                    }
                }
            }
        }
    }

    override fun onStopListening() {
        stateJob?.cancel()
        stateJob = null
        registry.currentState = Lifecycle.State.CREATED
        super.onStopListening()
    }

    override fun onClick() {
        super.onClick()
        val application = application as LumenApplication
        if (!application.torchController.hasCameraPermission()) {
            val intent = Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val pendingIntent = PendingIntent.getActivity(
                    this,
                    3,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                startActivityAndCollapse(pendingIntent)
            } else {
                startActivityAndCollapse(intent)
            }
            return
        }
        actionJob?.cancel()
        actionJob = actionScope.launch {
            val settings = application.settingsRepository.preferences.first()
            withContext(Dispatchers.IO) { application.torchController.refresh() }
            val enabled = quickTileShouldEnableTorch(
                torchIsOn = application.torchController.state.value.isOn,
                signalIsActive = application.isSignalActive,
            )
            application.stopActiveMode?.invoke()
            val brightness = if (settings.rememberBrightness) {
                settings.brightnessPercent
            } else {
                settings.defaultBrightness
            }
            val error = withContext(Dispatchers.IO) {
                application.torchController.setEnabled(enabled, brightness)
            }
            if (error != null) TorchNotification.stop(this@LumenTileService)
            qsTile?.state = if (enabled && error == null) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            qsTile?.updateTile()
        }
    }

    override fun onDestroy() {
        stateJob?.cancel()
        actionJob?.cancel()
        actionScope.cancel()
        registry.currentState = Lifecycle.State.DESTROYED
        super.onDestroy()
    }
}
