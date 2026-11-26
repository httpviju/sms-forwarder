package com.smsforwarder.clean

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager

class SmsForwarderApp : Application() {
    val store: ForwarderStore by lazy { ForwarderStore(this) }

    override fun onCreate() {
        super.onCreate()
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_SERVICE,
            "SMS Forwarding Service",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Keeps automatic SMS forwarding running in background"
        }
        manager.createNotificationChannel(channel)
    }

    companion object {
        const val CHANNEL_SERVICE = "sms_forwarder_bg"
    }
}
