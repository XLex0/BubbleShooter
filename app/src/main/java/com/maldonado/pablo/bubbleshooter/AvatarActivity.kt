package com.maldonado.pablo.bubbleshooter

import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class AvatarActivity : AppCompatActivity() {

    private lateinit var prefs: Prefs
    private lateinit var cloud: CloudProgress
    private var selectedAnimal = 0 // 0: Gato, 1: Perro, 2: Pato

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_avatar)

        prefs = Prefs(this)
        cloud = CloudProgress()

        // Referencias de UI
        val edtName = findViewById<EditText>(R.id.edtName)
        val radioColors = findViewById<RadioGroup>(R.id.radioColors)

        // Contenedores (Burbujas de selección)
        val catContainer = findViewById<FrameLayout>(R.id.containerCat)
        val dogContainer = findViewById<FrameLayout>(R.id.containerDog)
        val duckContainer = findViewById<FrameLayout>(R.id.containerDuck)

        // Emojis
        val tvCat = findViewById<TextView>(R.id.tvCat)
        val tvDog = findViewById<TextView>(R.id.tvDog)
        val tvDuck = findViewById<TextView>(R.id.tvDuck)

        val containers = listOf(catContainer, dogContainer, duckContainer)
        val emojis = listOf(tvCat, tvDog, tvDuck)

        // 1. Cargar datos persistentes
        edtName.setText(prefs.playerName)
        selectedAnimal = prefs.avatarType //

        when (prefs.avatarColor) {
            0 -> radioColors.check(R.id.rbRed)
            1 -> radioColors.check(R.id.rbBlue)
            2 -> radioColors.check(R.id.rbGreen)
        }

        // 2. Lógica de actualización visual (Auras y Selección)
        fun updateUI() {
            val colorRes = when (radioColors.checkedRadioButtonId) {
                R.id.rbBlue -> android.R.color.holo_blue_light
                R.id.rbGreen -> android.R.color.holo_green_light
                else -> android.R.color.holo_red_light
            }
            val colorInt = ContextCompat.getColor(this, colorRes)

            containers.forEachIndexed { index, container ->
                if (index == selectedAnimal) {
                    // Resaltar seleccionado con escala y Aura
                    container.alpha = 1.0f
                    container.scaleX = 1.18f
                    container.scaleY = 1.18f

                    emojis[index].setTextColor(colorInt)
                    // Efecto de resplandor mágico
                    emojis[index].setShadowLayer(25f, 0f, 0f, colorInt)
                } else {
                    // Opacar no seleccionados
                    container.alpha = 0.5f
                    container.scaleX = 1.0f
                    container.scaleY = 1.0f
                    emojis[index].setTextColor(Color.WHITE)
                    emojis[index].setShadowLayer(0f, 0f, 0f, Color.TRANSPARENT)
                }
            }
        }

        // 3. Listeners de Selección de Animal
        catContainer.setOnClickListener { selectedAnimal = 0; updateUI() }
        dogContainer.setOnClickListener { selectedAnimal = 1; updateUI() }
        duckContainer.setOnClickListener { selectedAnimal = 2; updateUI() }

        // Listener de Cambio de Color (Aura)
        radioColors.setOnCheckedChangeListener { _, _ -> updateUI() }

        // Inicializar interfaz
        updateUI()

        // 4. Guardado y Sincronización Cloud
        findViewById<Button>(R.id.btnSaveAvatar).setOnClickListener {
            val name = edtName.text.toString().ifBlank { "Mago" }
            val color = when (radioColors.checkedRadioButtonId) {
                R.id.rbBlue -> 1
                R.id.rbGreen -> 2
                else -> 0
            }

            // Guardado Local (Prefs)
            prefs.playerName = name
            prefs.avatarType = selectedAnimal
            prefs.avatarColor = color

            // Sincronización con Firestore (CloudProgress)
            val uid = prefs.userId
            if (uid.isNotEmpty()) {
                cloud.saveAvatarCloud(uid, name, color, selectedAnimal) //
                Toast.makeText(this, "¡Aura sincronizada en la nube!", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Perfil guardado localmente", Toast.LENGTH_SHORT).show()
            }
        }

        findViewById<Button>(R.id.btnBackHome).setOnClickListener { finish() }
    }
}