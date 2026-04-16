package com.example.para_app

import android.app.Service
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat

class CommuterForegroundService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {

        val notification = NotificationCompat.Builder(this, "live_tracking_channel")
            .setContentTitle("Para! is active")
            .setContentText("Keeping GPS alive in the background...")
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .build()

        startForeground(1001, notification)

        return START_STICKY 
    }
}
