package com.maldonado.pablo.bubbleshooter

import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class SettingsActivity : AppCompatActivity() {

    private lateinit var prefs: Prefs

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        prefs = Prefs(this)

        val swMusic = findViewById<Switch>(R.id.swMusic)
        val swSfx = findViewById<Switch>(R.id.swSfx)
        val rgDiff = findViewById<RadioGroup>(R.id.rgDifficulty)

        swMusic.isChecked = prefs.musicOn
        swSfx.isChecked = prefs.sfxOn

        when (prefs.difficulty) {
            0 -> rgDiff.check(R.id.rbEasy)
            2 -> rgDiff.check(R.id.rbHard)
            else -> rgDiff.check(R.id.rbNormal)
        }

        swMusic.setOnCheckedChangeListener { _, isChecked -> prefs.musicOn = isChecked }
        swSfx.setOnCheckedChangeListener { _, isChecked -> prefs.sfxOn = isChecked }
        rgDiff.setOnCheckedChangeListener { _, id ->
            prefs.difficulty = when (id) {
                R.id.rbEasy -> 0
                R.id.rbHard -> 2
                else -> 1
            }
        }

        findViewById<Button>(R.id.btnReset).setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Borrar progreso")
                .setMessage("¿Seguro que quieres borrar el progreso?")
                .setPositiveButton("Sí") { _, _ ->
                    prefs.resetProgress()
                    Toast.makeText(this, "Progreso borrado", Toast.LENGTH_SHORT).show()
                }
                .setNegativeButton("Cancelar", null)
                .show()
        }

        findViewById<Button>(R.id.btnBack).setOnClickListener { finish() }
    }
}