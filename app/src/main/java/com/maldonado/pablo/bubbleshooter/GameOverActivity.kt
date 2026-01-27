package com.maldonado.pablo.bubbleshooter

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class GameOverActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_game_over)

        val score = intent.getIntExtra("score", 0)
        val won = intent.getBooleanExtra("won", false)
        val level = intent.getIntExtra("level", 1)

        findViewById<TextView>(R.id.txtFinalScore).text =
            (if (won) "¡Nivel completado! " else "Perdiste. ") + "Score: $score"

        // ✅ Reintentar: mismo nivel
        findViewById<Button>(R.id.btnRetry).setOnClickListener {
            val i = Intent(this, GameActivity::class.java)
            i.putExtra("level", level)
            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            startActivity(i)
            finish()
        }

        findViewById<Button>(R.id.btnLevels).setOnClickListener {
            startActivity(Intent(this, LevelSelectActivity::class.java))
            finish()
        }

        findViewById<Button>(R.id.btnHome).setOnClickListener {
            startActivity(Intent(this, HomeActivity::class.java))
            finish()
        }
    }
}
