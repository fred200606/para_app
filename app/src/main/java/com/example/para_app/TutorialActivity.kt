package com.example.para_app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity

class TutorialActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_tutorial)

        val btnFinish = findViewById<Button>(R.id.btnFinishTutorial)

        btnFinish.setOnClickListener {
            val prefs = getSharedPreferences("ParaAppPrefs", Context.MODE_PRIVATE)
            prefs.edit().putBoolean("PREF_TUTORIAL_COMPLETED", true).apply()

            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }
    }
}