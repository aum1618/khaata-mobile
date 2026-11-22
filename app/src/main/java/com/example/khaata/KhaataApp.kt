package com.example.khaata

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.example.khaata.data.AppRepository

class KhaataApp : Application() {
    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        AppRepository.init(this)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(CHANNEL_ID, "Bills and friends", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "New bills, edits, settlements and friend requests"
        }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    companion object {
        const val CHANNEL_ID = "khaata_default"
    }
}
