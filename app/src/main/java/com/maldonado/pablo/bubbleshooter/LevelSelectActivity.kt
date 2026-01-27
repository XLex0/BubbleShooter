package com.maldonado.pablo.bubbleshooter

import android.content.Context
import android.content.Intent
import android.graphics.*
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.animation.AnimationUtils
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.res.ResourcesCompat
import com.google.firebase.auth.FirebaseAuth
import kotlin.math.max

class LevelSelectActivity : AppCompatActivity() {

    private val totalLevels = 8
    private lateinit var cloud: CloudProgress
    private lateinit var uid: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_level_select)

        uid = FirebaseAuth.getInstance().currentUser?.uid ?: "guest"
        cloud = CloudProgress()

        val map = findViewById<FrameLayout>(R.id.mapContainer)
        val scrollView = findViewById<ScrollView>(R.id.scrollMap)

        val buttonSize = dp(88)
        val starSize = dp(32)

        val animPulse = AnimationUtils.loadAnimation(this, R.anim.pulse_infinite)
        val animPopIn = AnimationUtils.loadAnimation(this, R.anim.level_pop_in)
        val animClick = AnimationUtils.loadAnimation(this, R.anim.level_pop_out)

        // ✅ Más espacio para que el "pulse" no se recorte
        val containerWidth = buttonSize + dp(90)   // antes: + dp(60)
        val containerHeight = buttonSize + dp(140) // antes: + dp(100)
        val topSafePadding = dp(120)

        val screenWidth = resources.displayMetrics.widthPixels

        val nodePositions = listOf(
            Point((screenWidth * 0.15).toInt(), 2800),
            Point((screenWidth * 0.75).toInt(), 2450),
            Point((screenWidth * 0.25).toInt(), 2100),
            Point((screenWidth * 0.70).toInt(), 1750),
            Point((screenWidth * 0.20).toInt(), 1400),
            Point((screenWidth * 0.80).toInt(), 1050),
            Point((screenWidth * 0.30).toInt(), 700),
            Point((screenWidth * 0.75).toInt(), 400)
        )

        fun render(unlocked: Int, bestScores: Map<Int, Int>) {
            map.post {
                map.removeAllViews()

                // ✅ IMPORTANTE: permitir que los hijos se dibujen fuera (para animaciones scale/glow)
                map.clipChildren = false
                map.clipToPadding = false

                val pathView = PathView(this, nodePositions, unlocked)
                pathView.layoutParams = FrameLayout.LayoutParams(map.width, map.height)
                map.addView(pathView, 0)

                for (lvl in 1..minOf(totalLevels, nodePositions.size)) {
                    val isUnlocked = lvl <= unlocked
                    val isCurrent = lvl == unlocked

                    val drawableId = when {
                        isCurrent -> R.drawable.btn_level_glow
                        isUnlocked -> R.drawable.btn_level
                        else -> R.drawable.btn_level_locked
                    }

                    val rawX = nodePositions[lvl - 1].x
                    val safeX = (rawX - (containerWidth / 2))
                        .coerceIn(0, max(0, map.width - containerWidth))
                    val safeY = max(topSafePadding, nodePositions[lvl - 1].y)

                    val container = LinearLayout(this).apply {
                        orientation = LinearLayout.VERTICAL
                        gravity = Gravity.CENTER_HORIZONTAL
                        setPadding(0, dp(15), 0, 0)

                        // ✅ Evitar recortes dentro del contenedor
                        clipChildren = false
                        clipToPadding = false

                        layoutParams = FrameLayout.LayoutParams(containerWidth, containerHeight).apply {
                            leftMargin = safeX
                            topMargin = safeY
                        }
                        startAnimation(animPopIn)
                    }

                    val btn = FrameLayout(this).apply {
                        layoutParams = LinearLayout.LayoutParams(buttonSize, buttonSize)
                        background = ResourcesCompat.getDrawable(resources, drawableId, theme)

                        // ✅ Evitar recorte del glow/pulse
                        clipChildren = false
                        clipToPadding = false
                    }

                    val numberText = TextView(this).apply {
                        text = lvl.toString()
                        textSize = 24f
                        gravity = Gravity.CENTER
                        setTextColor(0xFF2B0042.toInt())
                        alpha = if (isUnlocked) 1f else 0.2f
                        layoutParams = FrameLayout.LayoutParams(-1, -1)
                    }
                    btn.addView(numberText)

                    if (!isUnlocked) {
                        val lock = ImageView(this).apply {
                            setImageResource(R.drawable.ic_lock)
                            layoutParams = FrameLayout.LayoutParams(dp(36), dp(36)).apply {
                                gravity = Gravity.CENTER
                            }
                        }
                        btn.addView(lock)
                    }

                   
                    btn.setOnClickListener {
                        if (isUnlocked) {
                            btn.startAnimation(animClick)
                            startActivity(Intent(this, GameActivity::class.java).putExtra("level", lvl))
                        } else {
                            Toast.makeText(this, "Nivel $lvl bloqueado", Toast.LENGTH_SHORT).show()
                        }
                    }

                    val bestScore = bestScores[lvl] ?: 0
                    val earned = if (lvl < unlocked) starsFromScore(bestScore) else 0

                    val starsLayout = LinearLayout(this).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.CENTER
                        layoutParams = LinearLayout.LayoutParams(-2, -2).apply { topMargin = dp(6) }
                    }

                    for (i in 1..3) {
                        val star = ImageView(this).apply {
                            if (lvl < unlocked && i <= earned)
                                setImageResource(R.drawable.ic_star_full)
                            else
                                setImageResource(R.drawable.ic_star_empty)

                            layoutParams = LinearLayout.LayoutParams(starSize, starSize).apply {
                                setMargins(dp(2), 0, dp(2), 0)
                            }
                        }
                        starsLayout.addView(star)
                    }

                    container.addView(btn)
                    container.addView(starsLayout)
                    map.addView(container)
                }

                findViewById<ImageButton>(R.id.btnBack).setOnClickListener { finish() }
                scrollView.post { scrollView.fullScroll(ScrollView.FOCUS_DOWN) }
            }
        }

        if (uid == "guest") {
            render(1, emptyMap())
        } else {
            cloud.ensureUserDoc(uid)
            cloud.load(
                uid,
                onOk = { unlocked, best, _ -> render(unlocked, best) },
                onErr = { render(1, emptyMap()) }
            )
        }
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun starsFromScore(score: Int): Int = when {
        score >= 2500 -> 3
        score >= 1250 -> 2
        score >= 600 -> 1
        else -> 0
    }

    private inner class PathView(context: Context, val points: List<Point>, val unlocked: Int) :
        View(context) {

        private val paintDone = Paint().apply {
            color = Color.parseColor("#FFD700")
            strokeWidth = 12f
            style = Paint.Style.STROKE
            pathEffect = DashPathEffect(floatArrayOf(30f, 20f), 0f)
            strokeCap = Paint.Cap.ROUND
            isAntiAlias = true
        }

        private val paintTodo = Paint().apply {
            color = Color.WHITE
            strokeWidth = 10f
            style = Paint.Style.STROKE
            pathEffect = DashPathEffect(floatArrayOf(30f, 20f), 0f)
            strokeCap = Paint.Cap.ROUND
            alpha = 130
            isAntiAlias = true
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            if (points.size < 2) return

            val offsetCenterY = dp(44) + dp(15)

            for (i in 0 until points.size - 1) {
                val path = Path()
                path.moveTo(points[i].x.toFloat(), points[i].y.toFloat() + offsetCenterY)
                path.lineTo(points[i + 1].x.toFloat(), points[i + 1].y.toFloat() + offsetCenterY)

                if (i + 2 <= unlocked) canvas.drawPath(path, paintDone)
                else canvas.drawPath(path, paintTodo)
            }
        }
    }
}
