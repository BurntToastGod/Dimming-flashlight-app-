package com.lumen.flashlight.services

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.ServiceCompat

class TorchForegroundService : Service() {
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action != TorchNotification.ACTION_START_SERVICE) {
            stopSelf(startId)
            return START_NOT_STICKY
        }
        return try {
            val notification = TorchNotification.build(this)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceCompat.startForeground(
                    this,
                    TorchNotification.NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA,
                )
            } else {
                startForeground(TorchNotification.NOTIFICATION_ID, notification)
            }
            START_NOT_STICKY
        } catch (exception: SecurityException) {
            Log.e(TAG, "Unable to start the flashlight notification service", exception)
            TorchNotification.showFallback(this)
            stopSelf(startId)
            START_NOT_STICKY
        } catch (exception: IllegalArgumentException) {
            Log.e(TAG, "The flashlight foreground service type is unavailable", exception)
            TorchNotification.showFallback(this)
            stopSelf(startId)
            START_NOT_STICKY
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val TAG = "LumenTorchService"
    }
}
