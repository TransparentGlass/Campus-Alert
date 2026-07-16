package com.aj.campusalert.services

import android.util.Log
import com.aj.campusalert.LockdownRepositoryImpl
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
            }

            "ALL_CLEAR" -> {
                serviceScope.launch {
                    Log.d(TAG, "Lockdown status received: All Clear")
                    repository.setLockdownActive(false)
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

    companion object {
        private const val TAG = "MyFirebaseMsgService"
    }
}
