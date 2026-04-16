package com.example.para_app

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat

class CommuterAlertManager(private val context: Context) {

    private val CHANNEL_ID = "para_lrt_alerts"

    companion object {
        private var mediaPlayer: MediaPlayer? = null
        private var vibrator: Vibrator? = null
    }

    init {
        createNotificationChannel()
    }

    fun triggerMultimodalAlert(stationName: String, distance: String, isTest: Boolean = false) {
        stopAlerts()

        val prefs = context.getSharedPreferences("ParaAppPrefs", Context.MODE_PRIVATE)
        val isVibrationEnabled = prefs.getBoolean("PREF_VIBRATE", true)
        val isAudioEnabled = prefs.getBoolean("PREF_AUDIO", true)

        if (isVibrationEnabled) triggerHaptics(isTest)
        if (isAudioEnabled) triggerAudio(isTest)
        triggerVisualNotification(stationName, distance)
    }

    private fun triggerHaptics(isTest: Boolean) {
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vibratorManager.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }

        val repeatMode = if (isTest) -1 else 0

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val timings = longArrayOf(0, 500, 200, 500)
            val amplitudes = intArrayOf(0, 255, 0, 255)
            vibrator?.vibrate(VibrationEffect.createWaveform(timings, amplitudes, repeatMode))
        } else {
            @Suppress("DEPRECATION")
            vibrator?.vibrate(longArrayOf(0, 500, 200, 500), repeatMode)
        }
    }

    private fun triggerAudio(isTest: Boolean) {
        try {
            val prefs = context.getSharedPreferences("ParaAppPrefs", Context.MODE_PRIVATE)
            val savedUriString = prefs.getString("PREF_RINGTONE_URI", null)

            if (savedUriString == "Silent") return

            val soundUri = if (savedUriString != null) {
                android.net.Uri.parse(savedUriString)
            } else {
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            }

            mediaPlayer = MediaPlayer.create(context, soundUri)
            mediaPlayer?.isLooping = !isTest
            mediaPlayer?.start()

            if (isTest) {
                mediaPlayer?.setOnCompletionListener {
                    it.stop()
                    it.release()
                    mediaPlayer = null
                }
            }

        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun stopAlerts() {
        if (mediaPlayer?.isPlaying == true) {
            mediaPlayer?.stop()
        }
        mediaPlayer?.release()
        mediaPlayer = null
        
        vibrator?.cancel()
        vibrator = null

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.cancel(101)
    }

    private fun triggerVisualNotification(stationName: String, distance: String) {
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("Approaching $stationName!")
            .setContentText("You are $distance away from your destination.")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setAutoCancel(true)

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(101, builder.build())
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "LRT Station Alerts"
            val descriptionText = "High priority alerts for arriving at destinations"
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(CHANNEL_ID, name, importance).apply {
                description = descriptionText
            }
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }
}