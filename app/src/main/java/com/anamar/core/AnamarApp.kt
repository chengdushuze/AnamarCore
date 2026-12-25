package com.anamar.core

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build

class AnamarApp : Application() {
    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
        com.anamar.core.engine.ShizukuEngine.init()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            val overlayChannel = NotificationChannel(
                CHANNEL_OVERLAY,
                "Anamar Core HUD & Panel",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Keeps the Performance HUD, Crosshair, and In-Game Panel active."
            }
            val recorderChannel = NotificationChannel(
                CHANNEL_RECORDER,
                "Anamar Core Screen Recorder",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Active while recording gameplay."
            }
            nm.createNotificationChannel(overlayChannel)
            nm.createNotificationChannel(recorderChannel)
        }
    }

    companion object {
        const val CHANNEL_OVERLAY = "anamar_overlay_channel"
        const val CHANNEL_RECORDER = "anamar_recorder_channel"
    }
}
