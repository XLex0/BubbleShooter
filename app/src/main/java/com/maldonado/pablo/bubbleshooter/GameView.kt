package com.maldonado.pablo.bubbleshooter

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.max
import kotlin.math.sqrt

class GameView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    // ---- Cañón ----
    private val cannonBitmap = BitmapFactory.decodeResource(resources, R.drawable.ic_cannon)
    private lateinit var cannonScaled: Bitmap
    private var cannonX = 0f
    private var cannonY = 0f
    private val cannonHeightPercent = 0.22f

    // ---- Burbuja que se dispara ----
    private var bubbleX = -1f
    private var bubbleY = -1f
    private var bubbleVX = 0f
    private var bubbleVY = 0f
    private var bubbleR = 0f

    // ---- Shooter ----
    private var shooterX = 0f
    private var shooterY = 0f

    // ---- Burbujas superiores ----
    data class TopBubble(
        var x: Float,
        var y: Float,
        var color: Int
    )

    private val topBubbles = mutableListOf<TopBubble>()
    private val availableColors = listOf(
        Color.RED, Color.YELLOW, Color.CYAN, Color.MAGENTA, Color.GREEN
    )

    // ---- Score ----
    var onScoreChanged: ((Int) -> Unit)? = null
    private var score = 0

    private var running = true

    // -------------------------------------------------------
    // ON SIZE CHANGED — inicialización de escalas y posiciones
    // -------------------------------------------------------
    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {

        // Cañón
        cannonY = h * 0.76f
        cannonX = w / 2f

        val cannonTargetHeight = (h * cannonHeightPercent).toInt()
        val aspect = cannonBitmap.width.toFloat() / cannonBitmap.height
        val targetWidth = (cannonTargetHeight * aspect).toInt()

        cannonScaled = Bitmap.createScaledBitmap(
            cannonBitmap,
            targetWidth,
            cannonTargetHeight,
            true
        )

        // Punto del que sale la burbuja
        shooterX = w / 2f
        shooterY = cannonY + cannonScaled.height * 0.05f

        // Tamaño dinámico de la burbuja
        bubbleR = w * 0.06f

        // -------------------------------------------------------
        // Crear fila superior de burbujas estilo Bubble Witch
        // -------------------------------------------------------
        topBubbles.clear()

        val cols = 6
        val spacing = w / (cols + 1)

        for (i in 1..cols) {
            val bx = spacing * i.toFloat()
            val by = bubbleR * 2f
            topBubbles.add(
                TopBubble(
                    x = bx,
                    y = by,
                    color = availableColors.random()
                )
            )
        }
    }

    // -------------------------------------------------------
    // DIBUJO PRINCIPAL
    // -------------------------------------------------------
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        // ---- Dibujar burbujas superiores ----
        for (b in topBubbles) {
            paint.color = b.color
            canvas.drawCircle(b.x, b.y, bubbleR, paint)
        }

        // ---- Dibujar la burbuja disparada ----
        if (bubbleY >= 0) {
            paint.color = Color.CYAN
            canvas.drawCircle(bubbleX, bubbleY, bubbleR, paint)
        }

        // ---- Dibujar el cañón ----
        val cannonLeft = cannonX - cannonScaled.width / 2f
        canvas.drawBitmap(cannonScaled, cannonLeft, cannonY, null)

        // ---- Movimiento de la burbuja ----
        if (bubbleY >= 0 && running) {
            bubbleX += bubbleVX
            bubbleY += bubbleVY

            if (bubbleX < bubbleR || bubbleX > width - bubbleR) {
                bubbleVX *= -1
            }

            // Colisión con burbujas superiores
            val iterator = topBubbles.iterator()
            while (iterator.hasNext()) {
                val b = iterator.next()

                val dx = bubbleX - b.x
                val dy = bubbleY - b.y
                val dist = sqrt(dx * dx + dy * dy)

                if (dist <= bubbleR * 2f) {
                    iterator.remove()
                    score += 20
                    onScoreChanged?.invoke(score)
                    resetBubble()
                    break
                }
            }

            // Si toca arriba
            if (bubbleY <= bubbleR) {
                score += 10
                onScoreChanged?.invoke(score)
                resetBubble()
            }

            if (bubbleY > height) resetBubble()
        }

        if (running) invalidate()
    }

    // -------------------------------------------------------
    // CONTROL DE DISPARO
    // -------------------------------------------------------
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!running) return true

        if (event.action == MotionEvent.ACTION_DOWN && bubbleY < 0) {

            bubbleX = shooterX
            bubbleY = shooterY - bubbleR - 10f

            val dx = event.x - shooterX
            val dy = event.y - shooterY
            val dist = max(1f, sqrt(dx * dx + dy * dy))

            val speed = 28f

            bubbleVX = speed * (dx / dist)
            bubbleVY = speed * (dy / dist)
        }
        return true
    }

    // -------------------------------------------------------
    // CONTROLES PÚBLICOS
    // -------------------------------------------------------
    fun pauseGame() { running = false }

    fun resumeGame() { running = true; invalidate() }

    fun resetBubble() {
        bubbleX = -1f
        bubbleY = -1f
    }

    fun getScore() = score
}
