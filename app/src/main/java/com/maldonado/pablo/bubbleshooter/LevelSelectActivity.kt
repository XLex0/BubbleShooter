package com.maldonado.pablo.bubbleshooter

import android.content.Intent
import android.graphics.Point
import android.os.Bundle
import android.view.Gravity
import android.view.animation.AnimationUtils
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.res.ResourcesCompat

class LevelSelectActivity : AppCompatActivity() {

    private lateinit var prefs: Prefs
    private val totalLevels = 8

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_level_select)

        prefs = Prefs(this)
        val map = findViewById<FrameLayout>(R.id.mapContainer)
        val scrollView = findViewById<ScrollView>(R.id.scrollMap)

        val unlocked = prefs.unlockedLevel

        val buttonSize = dp(88)
        val starSize = dp(36)

        val animPop = AnimationUtils.loadAnimation(this, R.anim.level_pop_in)

        val starsPerLevel = mapOf(
            1 to 2,
            2 to 3,
            3 to 1
        )

        // Ancho real del dispositivo
        val screenWidth = resources.displayMetrics.widthPixels

        // Nodos distribuidos por toda la pantalla
        val nodePositions = listOf(
            Point((screenWidth * 0.15).toInt(), 2800),
            Point((screenWidth * 0.75).toInt(), 2400),
            Point((screenWidth * 0.25).toInt(), 2000),
            Point((screenWidth * 0.70).toInt(), 1600),
            Point((screenWidth * 0.20).toInt(), 1400),
            Point((screenWidth * 0.80).toInt(), 1000),
            Point((screenWidth * 0.30).toInt(), 700),
            Point((screenWidth * 0.75).toInt(), 400)
        )

        val safeTotal = minOf(totalLevels, nodePositions.size)

        for (lvl in 1..safeTotal) {

            val isUnlocked = lvl <= unlocked

            val drawableId = when {
                lvl == unlocked -> R.drawable.btn_level_glow
                isUnlocked -> R.drawable.btn_level
                else -> R.drawable.btn_level_locked
            }

            // CONTENEDOR -> altura garantizada para botón + estrellas
            val container = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                layoutParams = FrameLayout.LayoutParams(
                    buttonSize,
                    buttonSize + dp(70)    // ← ALTURA CORRECTA PARA QUE NADA SE CORTE
                ).apply {
                    leftMargin = nodePositions[lvl - 1].x
                    topMargin = nodePositions[lvl - 1].y
                }
            }

            // BOTÓN DEL NIVEL
            val btn = FrameLayout(this).apply {
                layoutParams = FrameLayout.LayoutParams(buttonSize, buttonSize)
                background = ResourcesCompat.getDrawable(resources, drawableId, theme)
            }

            // TEXTO GLOW
            val glowText = TextView(this).apply {
                text = lvl.toString()
                textSize = 24f
                gravity = Gravity.CENTER
                setTextColor(0xFFFFFFFF.toInt())
                setShadowLayer(10f, 0f, 0f, 0xFFFFFFFF.toInt())
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
            }

            // TEXTO PRINCIPAL
            val numberText = TextView(this).apply {
                text = lvl.toString()
                textSize = 24f
                gravity = Gravity.CENTER
                setTextColor(0xFF2B0042.toInt())
                setShadowLayer(5f, 0f, 0f, 0xAAFFFFFF.toInt())
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
            }

            btn.addView(glowText)
            btn.addView(numberText)

            // CANDADO PARA BLOQUEADOS
            if (!isUnlocked) {
                val lock = ImageView(this).apply {
                    setImageResource(R.drawable.ic_lock)
                    layoutParams = FrameLayout.LayoutParams(dp(40), dp(40)).apply {
                        gravity = Gravity.CENTER
                    }
                }
                btn.addView(lock)
            }

            // ANIMACIÓN POP + ACCIÓN
            btn.setOnClickListener {
                btn.startAnimation(animPop)

                if (isUnlocked) {
                    val intent = Intent(this, GameActivity::class.java)
                    intent.putExtra("level", lvl)
                    startActivity(intent)
                } else {
                    Toast.makeText(this, "Nivel bloqueado", Toast.LENGTH_SHORT).show()
                }
            }

            // ESTRELLAS
            val starsLayout = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                setPadding(0, dp(4), 0, 0) // ← SUBE LAS ESTRELLAS Y EVITA RECORTE
            }

            val starCount = starsPerLevel[lvl] ?: 0

            for (i in 1..3) {
                val star = ImageView(this).apply {
                    setImageResource(
                        if (i <= starCount) R.drawable.ic_star_full
                        else R.drawable.ic_star_empty
                    )
                    layoutParams = LinearLayout.LayoutParams(starSize, starSize).apply {
                        setMargins(dp(4), dp(6), dp(4), 0) // ← SEPARACIÓN PERFECTA SIN CORTES
                    }
                }
                starsLayout.addView(star)
            }

            container.addView(btn)
            container.addView(starsLayout)
            map.addView(container)
        }

        // Botón atrás
        findViewById<ImageButton>(R.id.btnBack).setOnClickListener { finish() }

        // Scroll automático a la parte inferior al abrir
        scrollView.post {
            scrollView.fullScroll(ScrollView.FOCUS_DOWN)
        }
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }
}
