package com.maldonado.pablo.bubbleshooter

import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class ShopActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_shop)

        findViewById<Button>(R.id.btnBuyBomb).setOnClickListener {
            Toast.makeText(this, "Compraste Bomba 💣", Toast.LENGTH_SHORT).show()
        }
        findViewById<Button>(R.id.btnBuyRainbow).setOnClickListener {
            Toast.makeText(this, "Compraste Arcoíris 🌈", Toast.LENGTH_SHORT).show()
        }
        findViewById<Button>(R.id.btnBack).setOnClickListener { finish() }
    }
}