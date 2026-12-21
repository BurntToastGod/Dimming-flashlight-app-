package com.lumen.flashlight.services

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.ForegroundServiceStartNotAllowedException
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.lumen.flashlight.MainActivity
import com.lumen.flashlight.R

object TorchNotification {
    const val NOTIFICATION_ID = 410
    const val ACTION_OFF = "com.lumen.flashlight.action.TORCH_OFF"
    const val ACTION_START_SERVICE = "com.lumen.flashlight.action.START_TORCH_SERVICE"
    private const val CHANNEL_ID = "lumen_torch"
    private const val TAG = "LumenNotification"

    fun start(context: Context) {
        createChannel(context)
        val intent = Intent(context, TorchForegroundService::class.java)
            .setAction(ACTION_START_SERVICE)
        try {
            ContextCompat.startForegroundService(context, intent)
        } catch (exception: ForegroundServiceStartNotAllowedException) {
            Log.w(TAG, "Android did not allow the flashlight service to start", exception)
            postRegularNotification(context)
        } catch (exception: IllegalStateException) {
            Log.w(TAG, "Unable to keep the flashlight service running", exception)
            postRegularNotification(context)
        } catch (exception: SecurityException) {
            Log.w(TAG, "Foreground notification permission is unavailable", exception)
            postRegularNotification(context)
        }
    }

    fun stop(context: Context) {
        context.stopService(Intent(context, TorchForegroundService::class.java))
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
    }

    fun build(context: Context): Notification {
        createChannel(context)
        val openApp = PendingIntent.getActivity(
            context,
            1,
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val turnOff = PendingIntent.getBroadcast(
            context,
            2,
            Intent(context, TorchNotificationReceiver::class.java).setAction(ACTION_OFF),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_lumen)
            .setContentTitle(context.getString(R.string.notification_title))
            .setContentText(context.getString(R.string.notification_text))
            .setContentIntent(openApp)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(0, context.getString(R.string.notification_off), turnOff)
            .build()
    }

    private fun postRegularNotification(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return
        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, build(context))
        } catch (exception: SecurityException) {
            Log.w(TAG, "Unable to display the flashlight notification", exception)
        }
    }

    private fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Controls LUMEN while the flashlight is on"
                setShowBadge(false)
            }
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }
}
