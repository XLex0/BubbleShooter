package com.maldonado.pablo.bubbleshooter

import android.content.Intent
import android.os.Bundle
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth

class GameActivity : AppCompatActivity() {

    private lateinit var gameView: GameView
    private lateinit var txtScore: TextView

    private lateinit var cloud: CloudProgress
    private lateinit var uid: String

    private val prefs by lazy { Prefs(this) } // ✅ NUEVO

    private var level = 1
    private var pausedByUser = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_game)

        uid = FirebaseAuth.getInstance().currentUser?.uid ?: "guest"
        cloud = CloudProgress()
        if (uid != "guest") cloud.ensureUserDoc(uid)

        level = intent.getIntExtra("level", 1)

        gameView = findViewById(R.id.gameView)
        txtScore = findViewById(R.id.txtScore)

        // Seteamos callbacks
        gameView.onScoreChanged = { s -> txtScore.text = "Score: $s" }
        gameView.onBoardCleared = { completeLevel() }
        gameView.onGameOver = { finalScore ->
            if (uid != "guest") cloud.updateBestScoreIfHigher(uid, level, finalScore)
            openGameOver(won = false, finalScore = finalScore)
        }

        supportFragmentManager.setFragmentResultListener(PauseDialogFragment.REQ_KEY, this) { _, bundle ->
            val action = bundle.getString(PauseDialogFragment.BUNDLE_ACTION)

            when (action) {
                PauseDialogFragment.ACTION_RESUME -> {
                    pausedByUser = false
                    gameView.resumeGame()
                }
                PauseDialogFragment.ACTION_RESTART -> {
                    pausedByUser = false
                    gameView.restartGame()
                }
                PauseDialogFragment.ACTION_EXIT -> {
                    finish()
                }
            }
        }

        // ✅ Esperar al HUD para iniciar el nivel
        val hud = findViewById<android.view.View>(R.id.hud)
        hud.post {
            gameView.setHudBlockHeightPx(hud.height.toFloat())

            // ✅ APLICAR DIFICULTAD ANTES DE setLevel()
            gameView.setDifficulty(prefs.difficulty)

            // ✅ Luego inicializas el nivel/tablero
            gameView.setLevel(level)
        }

        findViewById<ImageButton>(R.id.btnPause).setOnClickListener {
            pausedByUser = true
            gameView.pauseGame()
            PauseDialogFragment().show(supportFragmentManager, "pause")
        }
    }

    private fun completeLevel() {
        val score = gameView.getScore()
        val stars = if (score > 2000) 3 else if (score > 1000) 2 else 1

        if (uid != "guest") {
            cloud.updateBestScoreIfHigher(uid, level, score)
            cloud.updateUnlockedIfHigher(uid, level + 1)
            cloud.addToTotalScore(uid, score)
            cloud.saveMatchToHistory(uid, level, score, stars)
        }
        openGameOver(won = true, finalScore = score)
    }

    private fun openGameOver(won: Boolean, finalScore: Int) {
        val i = Intent(this, GameOverActivity::class.java)
        i.putExtra("score", finalScore)
        i.putExtra("won", won)
        i.putExtra("level", level)
        startActivity(i)
        finish()
    }

    override fun onPause() {
        super.onPause()
        gameView.pauseGame()
    }

    override fun onResume() {
        super.onResume()
        if (!pausedByUser) gameView.resumeGame()

        gameView.setDifficulty(prefs.difficulty)
    }
}
