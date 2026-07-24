package com.aj.campusalert.services

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.aj.campusalert.LockdownRepositoryImpl
import com.aj.campusalert.MainActivity
import com.aj.campusalert.notifications.NotificationData
import com.aj.campusalert.notifications.createNotificationData
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class MyFirebaseMessagingService : FirebaseMessagingService() {
    // A structured scope tied to the service's lifecycle, backed by a SupervisorJob
    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)

        val message = remoteMessage.data

        // Early return if data payload is empty
        if (message.isEmpty()) {
            Log.d(TAG, "Message data payload is empty")
            return
        }

        // Initialize repository safely
        val repository = LockdownRepositoryImpl(applicationContext)

        // Match your business logic conditions cleanly
        when (val type = message["type"]) {
            "LOCKDOWN" -> {
                serviceScope.launch {
                    Log.d(TAG, "Lockdown status received: ACTIVE")
                    repository.setLockdownActive(true)
                }
                showNotification(type, applicationContext)
            }

            "ALL_CLEAR" -> {
                serviceScope.launch {
                    Log.d(TAG, "Lockdown status received: All Clear")
                    repository.setLockdownActive(false)
                }
                showNotification(type, applicationContext)
            }

            else -> {
                Log.w(TAG, "Unknown lockdown status: $type")
            }
        }
    }

    private fun showNotification(
        type: String,
        context: Context,
    ) {
        val data = createNotificationData(type)
        val builder = buildNotification(data, context)
        val notificationManager = NotificationManagerCompat.from(context)

        if (ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            notificationManager.notify(LOCKDOWN_NOTIFICATION_ID, builder.build())
        }
    }

    private fun buildNotification(
        data: NotificationData,
        context: Context,
    ): NotificationCompat.Builder {
        val pendingIntent = createPendingIntent(context)

        return NotificationCompat
            .Builder(context, CHANNEL_ID)
            .setSmallIcon(data.smallIconResId)
            .setContentTitle(data.title)
            .setContentText(data.body)
            .setPriority(data.priority)
            .setOngoing(data.isOngoing)
            .setVibrate(data.vibrationPattern)
            .setContentIntent(pendingIntent)
            .setAutoCancel(data.autoCancel)
    }

    private fun createPendingIntent(context: Context): PendingIntent {
        val intent =
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    override fun onDestroy() {
        // Cancel the scope when the service is destroyed to prevent leaks
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "MyFirebaseMsgService"
        private const val CHANNEL_ID = "lockdown_alerts"
        private const val LOCKDOWN_NOTIFICATION_ID = 1001
    }
}
