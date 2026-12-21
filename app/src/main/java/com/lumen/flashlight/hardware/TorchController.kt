package com.lumen.flashlight.hardware

import android.content.Context
import android.content.pm.PackageManager
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.core.content.ContextCompat
import com.lumen.flashlight.domain.StrengthLevels
import com.lumen.flashlight.domain.TorchError
import com.lumen.flashlight.domain.TorchState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class TorchController(context: Context) {
    private val appContext = context.applicationContext
    private val cameraManager = appContext.getSystemService(CameraManager::class.java)
    private val lock = Any()
    private val flashFeatureAvailable = appContext.packageManager
        .hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)
    private val _state = MutableStateFlow(TorchState(hasFlash = flashFeatureAvailable))
    val state: StateFlow<TorchState> = _state.asStateFlow()
    private var cameraId: String? = null
    private var callbackRegistered = false

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(id: String, enabled: Boolean) {
            if (id == cameraId) {
                _state.value = _state.value.copy(isOn = enabled, error = null)
            }
        }

        override fun onTorchModeChanged(id: String, enabled: Boolean, strengthLevel: Int) {
            if (id == cameraId) {
                _state.value = _state.value.copy(
                    isOn = enabled,
                    strength = strengthLevel.coerceAtLeast(1),
                    error = null,
                )
            }
        }

        override fun onTorchModeUnavailable(id: String) {
            if (id == cameraId) {
                _state.value = _state.value.copy(isOn = false, error = TorchError.CAMERA_BUSY)
            }
        }

        override fun onTorchStrengthLevelChanged(id: String, strengthLevel: Int) {
            if (id == cameraId) {
                _state.value = _state.value.copy(strength = strengthLevel.coerceAtLeast(1))
            }
        }
    }

    private fun discoverCamera() {
        try {
            val id = cameraManager.cameraIdList.firstOrNull { candidate ->
                cameraManager.getCameraCharacteristics(candidate)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
            if (id == null) {
                cameraId = null
                _state.value = TorchState(
                    hasFlash = flashFeatureAvailable,
                    error = if (flashFeatureAvailable) TorchError.CAMERA_UNAVAILABLE else null,
                )
                return
            }
            val maximum = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                cameraManager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL)
            } else {
                null
            }
            val capability = StrengthLevels.detect(Build.VERSION.SDK_INT, maximum)
            cameraId = id
            _state.value = TorchState(
                hasFlash = true,
                isOn = _state.value.isOn,
                supportsStrength = capability.supported,
                maxStrength = capability.maximumLevel,
                strengthInfoAvailable = capability.informationAvailable,
                strength = _state.value.strength.coerceIn(1, capability.maximumLevel),
            )
            if (!callbackRegistered) {
                cameraManager.registerTorchCallback(torchCallback, Handler(Looper.getMainLooper()))
                callbackRegistered = true
            }
        } catch (exception: CameraAccessException) {
            Log.w(TAG, "Unable to inspect flashlight hardware", exception)
            cameraId = null
            _state.value = TorchState(
                hasFlash = flashFeatureAvailable,
                error = TorchError.CAMERA_ACCESS,
            )
        } catch (exception: SecurityException) {
            Log.w(TAG, "Camera access is not available", exception)
            cameraId = null
            _state.value = TorchState(
                hasFlash = flashFeatureAvailable,
                error = TorchError.CAMERA_PERMISSION,
            )
        }
    }

    fun hasCameraPermission(): Boolean =
        ContextCompat.checkSelfPermission(appContext, android.Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED

    fun refresh() = synchronized(lock) {
        if (hasCameraPermission()) {
            discoverCamera()
        } else {
            _state.value = TorchState(hasFlash = flashFeatureAvailable)
        }
    }

    fun setEnabled(enabled: Boolean, brightnessPercent: Int = 100): TorchError? =
        synchronized(lock) {
            if (!hasCameraPermission()) {
                _state.value = _state.value.copy(
                    isOn = false,
                    error = TorchError.CAMERA_PERMISSION,
                )
                return@synchronized TorchError.CAMERA_PERMISSION
            }
            if (cameraId == null) discoverCamera()
            val id = cameraId ?: return@synchronized TorchError.CAMERA_UNAVAILABLE
            try {
                val strength = if (enabled && _state.value.supportsStrength) {
                    StrengthLevels.fromPercent(brightnessPercent, _state.value.maxStrength)
                } else {
                    null
                }
                if (!enabled) {
                    cameraManager.setTorchMode(id, false)
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    strength != null
                ) {
                    cameraManager.turnOnTorchWithStrengthLevel(id, strength)
                } else {
                    cameraManager.setTorchMode(id, true)
                }
                _state.value = _state.value.copy(
                    isOn = enabled,
                    strength = strength ?: _state.value.strength,
                    error = null,
                )
                null
            } catch (exception: CameraAccessException) {
                Log.w(TAG, "Flashlight access failed", exception)
                val error = if (exception.reason == CameraAccessException.CAMERA_IN_USE ||
                    exception.reason == CameraAccessException.MAX_CAMERAS_IN_USE
                ) TorchError.CAMERA_BUSY else TorchError.CAMERA_ACCESS
                _state.value = _state.value.copy(isOn = false, error = error)
                error
            } catch (exception: SecurityException) {
                Log.w(TAG, "Flashlight permission was revoked", exception)
                _state.value = _state.value.copy(isOn = false, error = TorchError.CAMERA_PERMISSION)
                TorchError.CAMERA_PERMISSION
            } catch (exception: IllegalArgumentException) {
                Log.w(TAG, "Flashlight camera is unavailable", exception)
                cameraId = null
                _state.value = _state.value.copy(isOn = false, error = TorchError.CAMERA_UNAVAILABLE)
                TorchError.CAMERA_UNAVAILABLE
            }
        }

    fun setBrightness(percent: Int): TorchError? = synchronized(lock) {
        val current = _state.value
        val id = cameraId ?: return@synchronized TorchError.CAMERA_UNAVAILABLE
        if (!current.supportsStrength || !current.isOn) return@synchronized null
        if (!hasCameraPermission()) {
            _state.value = current.copy(isOn = false, error = TorchError.CAMERA_PERMISSION)
            return@synchronized TorchError.CAMERA_PERMISSION
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val level = StrengthLevels.fromPercent(percent, current.maxStrength)
                cameraManager.turnOnTorchWithStrengthLevel(id, level)
                _state.value = current.copy(strength = level, error = null)
            }
            null
        } catch (exception: CameraAccessException) {
            Log.w(TAG, "Unable to change flashlight strength", exception)
            _state.value = current.copy(error = TorchError.CAMERA_ACCESS)
            TorchError.CAMERA_ACCESS
        } catch (exception: SecurityException) {
            Log.w(TAG, "Flashlight permission was revoked", exception)
            _state.value = current.copy(error = TorchError.CAMERA_PERMISSION)
            TorchError.CAMERA_PERMISSION
        } catch (exception: IllegalArgumentException) {
            Log.w(TAG, "Flashlight strength is unavailable", exception)
            cameraId = null
            _state.value = current.copy(error = TorchError.CAMERA_UNAVAILABLE)
            TorchError.CAMERA_UNAVAILABLE
        }
    }

    companion object {
        private const val TAG = "LumenTorch"
    }
}
