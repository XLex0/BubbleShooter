// =========================
// GameActivity.kt (procesa el resume/restart SIN congelar)
// =========================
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
    private var pausedByUser = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_game)

        level = intent.getIntExtra("level", 1)

        gameView = findViewById(R.id.gameView)
        txtScore = findViewById(R.id.txtScore)

        gameView.onScoreChanged = { s -> txtScore.text = "Score: $s" }
        gameView.onBoardCleared = { completeLevel() }

        // HUD height real (evita que el HUD bloquee disparos)
        val hud = findViewById<android.view.View>(R.id.hud)
        hud.post { gameView.setHudBlockHeightPx(hud.height.toFloat()) }

        // ✅ Listener de resultados del diálogo (esta es la parte que arregla el freeze)
        supportFragmentManager.setFragmentResultListener(
            PauseDialogFragment.REQ_KEY,
            this
        ) { _, bundle ->
            val action = bundle.getString(PauseDialogFragment.BUNDLE_ACTION) ?: return@setFragmentResultListener

            when (action) {
                PauseDialogFragment.ACTION_RESUME -> {
                    pausedByUser = false
                    // ✅ hacer esto después de que el diálogo ya se cerró
                    gameView.post {
                        gameView.resumeGame()
                    }
                }

                PauseDialogFragment.ACTION_RESTART -> {
                    pausedByUser = false
                    gameView.post {
                        gameView.restartGame()
                        txtScore.text = "Score: 0"
                        gameView.resumeGame()
                    }
                }

                PauseDialogFragment.ACTION_EXIT -> {
                    pausedByUser = false
                    finish()
                }
            }
        }

        findViewById<ImageButton>(R.id.btnPause).setOnClickListener {
            pausedByUser = true
            gameView.pauseGame()
            PauseDialogFragment().show(supportFragmentManager, "pause")
        }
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
        if (!pausedByUser) gameView.resumeGame()
    }
}
