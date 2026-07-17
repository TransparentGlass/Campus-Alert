package com.aj.campusalert.services

import android.Manifest
import android.content.pm.PackageManager
import android.util.Log
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.aj.campusalert.LockdownRepositoryImpl
import com.aj.campusalert.R
import com.aj.campusalert.services.MyFirebaseMessagingService.NotificationFields.ALL_CLEAR
import com.aj.campusalert.services.MyFirebaseMessagingService.NotificationFields.CHANNEL_ID
import com.aj.campusalert.services.MyFirebaseMessagingService.NotificationFields.LOCKDOWN
import com.aj.campusalert.services.MyFirebaseMessagingService.NotificationFields.NOTIFICATION_ID
import com.aj.campusalert.services.MyFirebaseMessagingService.NotificationFields.TAG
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
            LOCKDOWN -> {
                serviceScope.launch {
                    Log.d(TAG, "Lockdown status received: LOCKDOWN")
                    repository.setLockdownActive(true)
                    showAlertNotification(type)
                }
            }

            ALL_CLEAR -> {
                serviceScope.launch {
                    Log.d(TAG, "Lockdown status received: All Clear")
                    repository.setLockdownActive(false)
                    showAlertNotification(type)
                }
            }

            else -> {
                Log.w(TAG, "Unknown lockdown status: $type")
            }
        }
    }

    override fun onDestroy() {
        // Cancel the scope when the service is destroyed to prevent leaks
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun showAlertNotification(type: String?) {
        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val (title, text) =
            when (type) {
                "LOCKDOWN" -> "LOCKDOWN ACTIVE" to "Follow lockdown procedure immediately."
                "ALL_CLEAR" -> "ALL CLEAR" to "Lockdown has been lifted."
                else -> "Campus Alert" to "Status update received."
            }

        val notification =
            NotificationCompat
                .Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(text)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .build()

        NotificationManagerCompat.from(this).notify(NOTIFICATION_ID, notification)
    }

    object NotificationFields {
        const val CHANNEL_ID = "lockdown_alerts"
        const val NOTIFICATION_ID = 1
        const val LOCKDOWN = "LOCKDOWN"
        const val ALL_CLEAR = "ALL_CLEAR"
        const val TAG = "MyFirebaseMessagingService"
    }
}
