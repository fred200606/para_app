package com.example.para_app

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class SplashActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        supportActionBar?.hide()

        Handler(Looper.getMainLooper()).postDelayed({
            val prefs = getSharedPreferences("ParaAppPrefs", Context.MODE_PRIVATE)
            val isFirstLaunch = prefs.getBoolean("PREF_IS_FIRST_LAUNCH", true)
            val isTutorialCompleted = prefs.getBoolean("PREF_TUTORIAL_COMPLETED", false)

            val hasLocation = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
            
            val hasNotifications = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }

            when {
                isFirstLaunch || !hasLocation || !hasNotifications -> {
                    startActivity(Intent(this, OnboardingActivity::class.java))
                }
                !isTutorialCompleted -> {
                    startActivity(Intent(this, TutorialActivity::class.java))
                }
                else -> {
                    startActivity(Intent(this, MainActivity::class.java))
                }
            }

            finish()
        }, 2000)
    }
}