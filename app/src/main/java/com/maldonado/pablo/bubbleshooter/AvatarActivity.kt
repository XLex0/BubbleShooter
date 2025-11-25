package com.maldonado.pablo.bubbleshooter

import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import kotlin.text.ifBlank

class AvatarActivity : AppCompatActivity() {

    private lateinit var prefs: Prefs

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_avatar)

        prefs = Prefs(this)

        val edtName = findViewById<EditText>(R.id.edtName)
        val radioColors = findViewById<RadioGroup>(R.id.radioColors)
        val imgPreview = findViewById<ImageView>(R.id.imgPreview)

        edtName.setText(prefs.playerName)

        // set previously saved color
        when (prefs.avatarColor) {
            0 -> radioColors.check(R.id.rbRed)
            1 -> radioColors.check(R.id.rbBlue)
            2 -> radioColors.check(R.id.rbGreen)
        }

        fun updatePreview() {
            val colorRes = when (radioColors.checkedRadioButtonId) {
                R.id.rbBlue -> android.R.color.holo_blue_light
                R.id.rbGreen -> android.R.color.holo_green_light
                else -> android.R.color.holo_red_light
            }
            imgPreview.setBackgroundColor(resources.getColor(colorRes, theme))
        }
        updatePreview()

        radioColors.setOnCheckedChangeListener { _, _ -> updatePreview() }

        findViewById<Button>(R.id.btnSaveAvatar).setOnClickListener {
            prefs.playerName = edtName.text.toString().ifBlank { "Jugador" }
            prefs.avatarColor = when (radioColors.checkedRadioButtonId) {
                R.id.rbBlue -> 1
                R.id.rbGreen -> 2
                else -> 0
            }
            Toast.makeText(this, "Avatar guardado", Toast.LENGTH_SHORT).show()
        }

        findViewById<Button>(R.id.btnBackHome).setOnClickListener { finish() }
    }
}