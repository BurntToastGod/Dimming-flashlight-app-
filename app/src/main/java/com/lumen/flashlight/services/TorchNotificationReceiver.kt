package com.lumen.flashlight.services

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.lumen.flashlight.LumenApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class TorchNotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TorchNotification.ACTION_OFF) return
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val application = context.applicationContext as LumenApplication
                application.stopActiveMode?.invoke()
                val error = application.torchController.setEnabled(false)
                if (error != null) {
                    Log.w(TAG, "Notification could not turn off the flashlight: $error")
                }
                TorchNotification.stop(context)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val TAG = "LumenTorchReceiver"
    }
}
