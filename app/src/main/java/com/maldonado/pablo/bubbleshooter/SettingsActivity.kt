package com.maldonado.pablo.bubbleshooter

import android.os.Bundle
import android.view.animation.AnimationUtils
import android.widget.Button
import android.widget.RadioGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import com.google.firebase.auth.FirebaseAuth

class SettingsActivity : AppCompatActivity() {

    // ✅ Acceso a las preferencias del usuario
    private val prefs by lazy { Prefs(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        val swMusic = findViewById<SwitchCompat>(R.id.swMusic)
        val swSfx = findViewById<SwitchCompat>(R.id.swSfx)
        val rgDiff = findViewById<RadioGroup>(R.id.rgDifficulty)
        val btnReset = findViewById<Button>(R.id.btnReset)
        val btnBack = findViewById<Button>(R.id.btnBack)

        val animBounce = AnimationUtils.loadAnimation(this, R.anim.bounce_click)

        // 1) Estado inicial
        swMusic.isChecked = prefs.musicOn
        swSfx.isChecked = prefs.sfxOn

        when (prefs.difficulty) {
            0 -> rgDiff.check(R.id.rbEasy)
            2 -> rgDiff.check(R.id.rbHard)
            else -> rgDiff.check(R.id.rbNormal)
        }

        // 2) Listeners
        swMusic.setOnCheckedChangeListener { _, isChecked ->
            prefs.musicOn = isChecked
            // ✅ aplica instantáneo
            MusicManager.updateMusicState(this, isChecked, R.raw.bg_music_forest)
        }

        swSfx.setOnCheckedChangeListener { _, isChecked ->
            prefs.sfxOn = isChecked
        }

        rgDiff.setOnCheckedChangeListener { _, checkedId ->
            prefs.difficulty = when (checkedId) {
                R.id.rbEasy -> 0
                R.id.rbHard -> 2
                else -> 1
            }
        }

        btnReset.setOnClickListener {
            it.startAnimation(animBounce)

            val uid = FirebaseAuth.getInstance().currentUser?.uid ?: "guest"
            val cloud = CloudProgress()

            AlertDialog.Builder(this)
                .setTitle("¿Reiniciar Magia?")
                .setMessage("Se borrará tu progreso local y en la nube. ¿Continuar?")
                .setPositiveButton("Sí, borrar todo") { _, _ ->
                    prefs.resetProgressOnly()

                    if (uid != "guest") {
                        cloud.resetCloudProgress(uid) { success ->
                            val msg = if (success) "Progreso eliminado de la nube" else "Error al limpiar nube"
                            Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
                        }
                    }
                    Toast.makeText(this, "Memoria local limpia", Toast.LENGTH_SHORT).show()
                }
                .setNegativeButton("Cancelar", null)
                .show()
        }

        btnBack.setOnClickListener {
            it.startAnimation(animBounce)
            it.postDelayed({ finish() }, 140)
        }
    }
}
