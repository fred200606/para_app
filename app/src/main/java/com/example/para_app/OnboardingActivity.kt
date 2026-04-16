package com.example.para_app

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity

class OnboardingActivity : AppCompatActivity() {

    private val requestPermissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val locationGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] ?: false
        val notificationsGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions[Manifest.permission.POST_NOTIFICATIONS] ?: false
        } else {
            true
        }

        if (locationGranted && notificationsGranted) {
            val prefs = getSharedPreferences("ParaAppPrefs", Context.MODE_PRIVATE)
            prefs.edit().putBoolean("PREF_IS_FIRST_LAUNCH", false).apply()

            startActivity(Intent(this, TutorialActivity::class.java))
            finish()
        } else {
            Toast.makeText(this, "Please grant all required permissions to continue.", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_onboarding)

        val btnGrant = findViewById<Button>(R.id.btnGrantPermissions)

        btnGrant.setOnClickListener {
            val permissionsToRequest = mutableListOf(Manifest.permission.ACCESS_FINE_LOCATION)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                permissionsToRequest.add(Manifest.permission.POST_NOTIFICATIONS)
            }

            requestPermissionsLauncher.launch(permissionsToRequest.toTypedArray())
        }
    }
}