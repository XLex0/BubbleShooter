package com.maldonado.pablo.bubbleshooter

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.*

class GameView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    // HUD block
    private var hudBlockHeightPx = 0f
    fun setHudBlockHeightPx(px: Float) { hudBlockHeightPx = px }
    private fun isTouchInHud(y: Float) = y <= (hudBlockHeightPx + 8f)

    // ---- Cañón ----
    private val cannonBitmap = BitmapFactory.decodeResource(resources, R.drawable.ic_cannon)
    private lateinit var cannonScaled: Bitmap
    private var cannonX = 0f
    private var cannonY = 0f
    private val cannonHeightPercent = 0.22f

    // ---- Burbuja actual ----
    private var bubbleX = -1f
    private var bubbleY = -1f
    private var bubbleVX = 0f
    private var bubbleVY = 0f
    private var bubbleR = 0f
    private var bubbleColor: Int = Color.CYAN

    // ---- Burbuja siguiente ----
    private var nextBubbleColor: Int = Color.CYAN

    // ---- Shooter ----
    private var shooterX = 0f
    private var shooterY = 0f

    // ---- Burbujas superiores ----
    data class TopBubble(var x: Float, var y: Float, var color: Int)
    private val topBubbles = mutableListOf<TopBubble>()
    private val availableColors = listOf(
        Color.RED, Color.YELLOW, Color.CYAN, Color.MAGENTA, Color.GREEN
    )

    // ---- Score ----
    var onScoreChanged: ((Int) -> Unit)? = null
    var onBoardCleared: (() -> Unit)? = null
    private var score = 0

    // ---- Loop ----
    private var running = true
    private var lastFrameTimeNs: Long = 0L
    private val maxDeltaSeconds = 0.05f

    // ---- Disparo ----
    private val speed = 1680f
    private val minAngleDeg = 15f
    private val maxAngleDeg = 165f

    // ---- Guía entrepunteada ----
    private var aiming = false
    private var aimAngleDeg = 90f
    private val guideDots = 26

    // ---- Grilla ----
    private var cellStepX = 0f
    private var cellStepY = 0f
    private var gridCols = 8
    private val neighborDistFactor = 2.08f
    private val ceilingEps = 0.6f

    private fun pickColorInPlay(): Int {
        val inPlay = topBubbles.asSequence().map { it.color }.distinct().toList()
        return (if (inPlay.isNotEmpty()) inPlay else availableColors).random()
    }

    private fun initBoard() {
        topBubbles.clear()
        val rows = 3
        for (row in 0 until rows) {
            val offset = if (row % 2 == 1) bubbleR else 0f
            for (col in 0 until gridCols) {
                val x = bubbleR + col * cellStepX + offset
                if (x > width - bubbleR) continue
                val y = bubbleR + row * cellStepY
                topBubbles.add(TopBubble(x, y, availableColors.random()))
            }
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)

        cannonY = h * 0.76f
        cannonX = w / 2f

        val cannonTargetHeight = (h * cannonHeightPercent).toInt()
        val aspect = cannonBitmap.width.toFloat() / cannonBitmap.height
        val targetWidth = (cannonTargetHeight * aspect).toInt()
        cannonScaled = Bitmap.createScaledBitmap(cannonBitmap, targetWidth, cannonTargetHeight, true)

        shooterX = w / 2f
        shooterY = cannonY + cannonScaled.height * 0.05f

        bubbleR = w * 0.06f

        gridCols = 8
        cellStepX = bubbleR * 2f
        cellStepY = bubbleR * 1.73f

        score = 0
        onScoreChanged?.invoke(score)

        initBoard()

        bubbleX = -1f; bubbleY = -1f
        bubbleVX = 0f; bubbleVY = 0f
        bubbleColor = pickColorInPlay()
        nextBubbleColor = pickColorInPlay()

        running = true
        aiming = false
        lastFrameTimeNs = 0L

        postInvalidateOnAnimation()
    }

    fun restartGame() {
        score = 0
        onScoreChanged?.invoke(score)

        initBoard()

        bubbleX = -1f; bubbleY = -1f
        bubbleVX = 0f; bubbleVY = 0f
        bubbleColor = pickColorInPlay()
        nextBubbleColor = pickColorInPlay()

        running = true
        aiming = false
        lastFrameTimeNs = 0L
        postInvalidateOnAnimation()
    }

    private fun drawBubble(canvas: Canvas, x: Float, y: Float, r: Float, color: Int) {
        paint.style = Paint.Style.FILL
        paint.color = color
        canvas.drawCircle(x, y, r, paint)
        paint.color = Color.argb(110, 255, 255, 255)
        canvas.drawCircle(x - r * 0.35f, y - r * 0.35f, r * 0.35f, paint)
    }

    // ✅ Dibuja línea entrepunteada rebotando en paredes
    private fun drawAimGuide(canvas: Canvas) {
        if (!aiming || bubbleY >= 0f) return

        val angleRad = Math.toRadians(aimAngleDeg.toDouble()).toFloat()
        var x = shooterX
        var y = shooterY - bubbleR - 10f
        var vx = cos(angleRad) * (bubbleR * 0.95f)
        var vy = -sin(angleRad) * (bubbleR * 0.95f)

        val dotR = bubbleR * 0.16f

        for (i in 0 until guideDots) {
            val a = (200 - i * 6).coerceIn(40, 200)
            paint.color = Color.argb(a, 255, 255, 255)

            var nx = x + vx
            var ny = y + vy

            if (nx < bubbleR) { nx = bubbleR; vx *= -1f }
            else if (nx > width - bubbleR) { nx = width - bubbleR; vx *= -1f }

            canvas.drawCircle(nx, ny, dotR, paint)

            x = nx
            y = ny

            if (y <= bubbleR) break
        }
    }

    private fun snapToGrid(x: Float, y: Float): Pair<Float, Float> {
        val row = max(0, round((y - bubbleR) / cellStepY).toInt())
        val offset = if (row % 2 == 1) bubbleR else 0f
        val col = round((x - bubbleR - offset) / cellStepX).toInt()
        val sx = (bubbleR + col * cellStepX + offset).coerceIn(bubbleR, width - bubbleR)
        val sy = max(bubbleR, bubbleR + row * cellStepY)
        return sx to sy
    }

    private fun isOccupied(x: Float, y: Float, threshold: Float = bubbleR * 0.9f): Boolean {
        for (b in topBubbles) {
            val dx = x - b.x
            val dy = y - b.y
            if (sqrt(dx * dx + dy * dy) < threshold) return true
        }
        return false
    }

    private fun findNearestFreeSpot(x: Float, y: Float): Pair<Float, Float> {
        val baseRow = max(0, round((y - bubbleR) / cellStepY).toInt())
        for (dr in 0..7) {
            val candidates = intArrayOf(baseRow - dr, baseRow + dr)
            for (row in candidates) {
                if (row < 0) continue
                val offset = if (row % 2 == 1) bubbleR else 0f
                val baseCol = round((x - bubbleR - offset) / cellStepX).toInt()
                for (dc in 0..7) {
                    val cols = intArrayOf(baseCol - dc, baseCol + dc)
                    for (col in cols) {
                        val sx = (bubbleR + col * cellStepX + offset).coerceIn(bubbleR, width - bubbleR)
                        val sy = max(bubbleR, bubbleR + row * cellStepY)
                        if (!isOccupied(sx, sy)) return sx to sy
                    }
                }
            }
        }
        return snapToGrid(x, bubbleR)
    }

    private fun neighborsOf(index: Int): IntArray {
        val a = topBubbles[index]
        val maxDist = bubbleR * neighborDistFactor
        val maxDist2 = maxDist * maxDist
        val tmp = ArrayList<Int>(6)
        for (i in topBubbles.indices) {
            if (i == index) continue
            val b = topBubbles[i]
            val dx = a.x - b.x
            val dy = a.y - b.y
            if (dx * dx + dy * dy <= maxDist2) tmp.add(i)
        }
        return tmp.toIntArray()
    }

    private fun collectSameColorCluster(startIndex: Int): IntArray {
        val target = topBubbles[startIndex].color
        val visited = BooleanArray(topBubbles.size)
        val q = ArrayDeque<Int>()
        val out = ArrayList<Int>()
        visited[startIndex] = true
        q.add(startIndex)
        while (q.isNotEmpty()) {
            val cur = q.removeFirst()
            out.add(cur)
            for (nb in neighborsOf(cur)) {
                if (!visited[nb] && topBubbles[nb].color == target) {
                    visited[nb] = true
                    q.add(nb)
                }
            }
        }
        return out.toIntArray()
    }

    private fun collectConnectedToCeiling(): BooleanArray {
        val connected = BooleanArray(topBubbles.size)
        val q = ArrayDeque<Int>()
        val ceilingY = bubbleR + bubbleR * ceilingEps
        for (i in topBubbles.indices) {
            if (topBubbles[i].y <= ceilingY) {
                connected[i] = true
                q.add(i)
            }
        }
        while (q.isNotEmpty()) {
            val cur = q.removeFirst()
            for (nb in neighborsOf(cur)) if (!connected[nb]) {
                connected[nb] = true
                q.add(nb)
            }
        }
        return connected
    }

    private fun resolveMatchesAndDrops(lastPlacedIndex: Int) {
        if (lastPlacedIndex !in topBubbles.indices) return

        val cluster = collectSameColorCluster(lastPlacedIndex)
        var removedMatch = 0
        var removedDrop = 0

        if (cluster.size >= 3) {
            removedMatch = cluster.size
            for (i in cluster.sortedDescending()) if (i in topBubbles.indices) topBubbles.removeAt(i)

            if (topBubbles.isNotEmpty()) {
                val connected = collectConnectedToCeiling()
                val toDrop = ArrayList<Int>()
                for (i in topBubbles.indices) if (!connected[i]) toDrop.add(i)
                removedDrop = toDrop.size
                for (i in toDrop.sortedDescending()) if (i in topBubbles.indices) topBubbles.removeAt(i)
            }

            val add = removedMatch * 20 + removedDrop * 10
            if (add > 0) {
                score += add
                onScoreChanged?.invoke(score)
            }
        }

        val colorsLeft = topBubbles.map { it.color }.distinct()
        if (colorsLeft.isNotEmpty() && nextBubbleColor !in colorsLeft) {
            nextBubbleColor = colorsLeft.random()
        }
    }

    private fun checkWin() {
        if (topBubbles.isEmpty()) {
            running = false
            onBoardCleared?.invoke()
        }
    }

    private fun stickCurrentBubble() {
        val (sx0, sy0) = snapToGrid(bubbleX, bubbleY)
        val (sx, sy) = if (isOccupied(sx0, sy0)) findNearestFreeSpot(sx0, sy0) else sx0 to sy0

        topBubbles.add(TopBubble(sx, sy, bubbleColor))
        val placedIndex = topBubbles.lastIndex

        score += 5
        onScoreChanged?.invoke(score)

        resolveMatchesAndDrops(placedIndex)
        checkWin()
        resetBubble()
    }

    private fun update(dt: Float) {
        if (bubbleY < 0f) return

        bubbleX += bubbleVX * dt
        bubbleY += bubbleVY * dt

        if (bubbleX < bubbleR) { bubbleX = bubbleR; bubbleVX *= -1f }
        else if (bubbleX > width - bubbleR) { bubbleX = width - bubbleR; bubbleVX *= -1f }

        if (bubbleY <= bubbleR) { bubbleY = bubbleR; stickCurrentBubble(); return }

        for (b in topBubbles) {
            val dx = bubbleX - b.x
            val dy = bubbleY - b.y
            if (sqrt(dx * dx + dy * dy) <= bubbleR * 2f) { stickCurrentBubble(); return }
        }

        if (bubbleY > height + bubbleR) resetBubble()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        // update por frame (solo si running)
        val now = System.nanoTime()
        if (lastFrameTimeNs == 0L) lastFrameTimeNs = now
        var dt = (now - lastFrameTimeNs) / 1_000_000_000f
        lastFrameTimeNs = now
        if (dt > maxDeltaSeconds) dt = maxDeltaSeconds
        if (running) update(dt)

        // ✅ guía entrepunteada
        drawAimGuide(canvas)

        // tablero
        for (b in topBubbles) drawBubble(canvas, b.x, b.y, bubbleR, b.color)

        // burbuja actual / lista
        if (bubbleY >= 0f) drawBubble(canvas, bubbleX, bubbleY, bubbleR, bubbleColor)
        else drawBubble(canvas, shooterX, shooterY - bubbleR - 10f, bubbleR, bubbleColor)

        // siguiente burbuja
        drawBubble(
            canvas,
            shooterX + bubbleR * 2.6f,
            shooterY - bubbleR * 0.2f,
            bubbleR * 0.75f,
            nextBubbleColor
        )

        // cañón
        val cannonLeft = cannonX - cannonScaled.width / 2f
        canvas.drawBitmap(cannonScaled, cannonLeft, cannonY, null)

        // loop siempre vivo
        postInvalidateOnAnimation()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!running) return true
        if (isTouchInHud(event.y)) return false
        if (bubbleY >= 0f) return true

        when (event.action) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                aiming = true
                val dx = event.x - shooterX
                val dy = event.y - shooterY
                val safeDy = min(dy, -1f)

                var angleDeg = Math.toDegrees(atan2(safeDy.toDouble(), dx.toDouble())).toFloat()
                if (angleDeg < 0f) angleDeg += 360f
                if (angleDeg > 180f) angleDeg = 360f - angleDeg
                aimAngleDeg = angleDeg.coerceIn(minAngleDeg, maxAngleDeg)
            }

            MotionEvent.ACTION_UP -> {
                aiming = false
                val angleRad = Math.toRadians(aimAngleDeg.toDouble()).toFloat()
                val dirX = cos(angleRad)
                val dirY = -sin(angleRad)

                bubbleX = shooterX
                bubbleY = shooterY - bubbleR - 10f
                bubbleVX = speed * dirX
                bubbleVY = speed * dirY
            }

            MotionEvent.ACTION_CANCEL -> aiming = false
        }
        return true
    }

    fun pauseGame() {
        running = false
        aiming = false
    }

    fun resumeGame() {
        running = true
        aiming = false
        lastFrameTimeNs = 0L
        postInvalidateOnAnimation()
    }

    fun resetBubble() {
        bubbleX = -1f
        bubbleY = -1f
        bubbleVX = 0f
        bubbleVY = 0f
        bubbleColor = nextBubbleColor
        nextBubbleColor = pickColorInPlay()
    }

    fun getScore() = score
}
