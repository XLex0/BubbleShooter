package com.maldonado.pablo.bubbleshooter

import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity

class AchievementsActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_achievements)
        findViewById<Button>(R.id.btnBack).setOnClickListener { finish() }
    }
}