package com.maldonado.pablo.bubbleshooter

import android.content.Intent
import android.os.Bundle
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class GameActivity : AppCompatActivity() {

    private lateinit var gameView: GameView
    private lateinit var txtScore: TextView
    private val prefs by lazy { Prefs(this) }

    private var level = 1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_game)

        level = intent.getIntExtra("level", 1)

        gameView = findViewById(R.id.gameView)
        txtScore = findViewById(R.id.txtScore)

        gameView.onScoreChanged = { s ->
            txtScore.text = "Score: $s"
        }
        gameView.onBoardCleared = {
            completeLevel()
        }

        findViewById<ImageButton>(R.id.btnPause).setOnClickListener {
            gameView.pauseGame()

            PauseDialogFragment(
                onResume = { gameView.resumeGame() },
                onRestart = { restartLevel() },
                onExit = { finish() }
            ).show(supportFragmentManager, "pause")
        }
    }

    private fun restartLevel() {
        gameView.resetBubble()
        recreate()
    }

    private fun completeLevel() {
        if (level >= prefs.unlockedLevel) {
            prefs.unlockedLevel = level + 1
        }

        val i = Intent(this, GameOverActivity::class.java)
        i.putExtra("score", gameView.getScore())
        i.putExtra("won", true)
        startActivity(i)
        finish()
    }

    override fun onPause() {
        super.onPause()
        gameView.pauseGame()
    }

    override fun onResume() {
        super.onResume()
        gameView.resumeGame()
    }
}
