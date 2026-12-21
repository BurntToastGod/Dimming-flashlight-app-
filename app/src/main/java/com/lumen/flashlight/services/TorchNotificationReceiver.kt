package com.lumen.flashlight.services

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.lumen.flashlight.LumenApplication

class TorchNotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TorchNotification.ACTION_OFF) return
        val application = context.applicationContext as LumenApplication
        application.stopActiveMode?.invoke()
        application.torchController.setEnabled(false)
        TorchNotification.stop(context)
    }
}
