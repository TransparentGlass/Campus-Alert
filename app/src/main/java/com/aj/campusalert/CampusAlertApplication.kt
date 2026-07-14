package com.aj.campusalert

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context

class CampusAlertApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        createNotificationChannel(this)

    }

    fun createNotificationChannel(context: Context) {
        val channel = NotificationChannel(
            "lockdown_alerts",                    // CHANNEL_ID — reference this string elsewhere
            "Lockdown Alerts",                     // user-visible name in system settings
            NotificationManager.IMPORTANCE_HIGH    // HIGH = makes sound, peeks on screen — appropriate here
        ).apply {
            description = "Emergency lockdown and all-clear alerts"
        }

        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }
}