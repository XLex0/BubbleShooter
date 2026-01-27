package com.maldonado.pablo.bubbleshooter

import android.content.Context
import android.graphics.*
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.*

class GameView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    // -----------------------------
    // HUD block (para no disparar cuando tocas arriba)
    // -----------------------------
    private var hudBlockHeightPx = 0f
    fun setHudBlockHeightPx(px: Float) { hudBlockHeightPx = px }
    private fun isTouchInHud(y: Float) = y <= (hudBlockHeightPx + 8f)

    // -----------------------------
    // Callbacks
    // -----------------------------
    var onScoreChanged: ((Int) -> Unit)? = null
    var onBoardCleared: (() -> Unit)? = null
    var onGameOver: ((Int) -> Unit)? = null

    private fun triggerGameOver() {
        if (!running) return
        running = false
        aiming = false
        onGameOver?.invoke(score)
    }

    // -----------------------------
    // Nivel / dificultad
    // -----------------------------
    private var level: Int = 1
    fun setLevel(lv: Int) {
        level = lv.coerceAtLeast(1)
        if (width > 0 && height > 0) restartGame()
    }

    private val initialRows: Int get() = (3 + (level - 1) / 2).coerceIn(3, 7)
    private val colorsForLevelCount: Int get() = (3 + (level - 1) / 3).coerceIn(3, 5)
    private val shotsToDropRow: Int get() = (10 - (level - 1)).coerceIn(4, 10)
    private val specialEvery: Int get() = (8 - (level - 1) / 2).coerceIn(4, 8)

    // -----------------------------
    // Vibración
    // -----------------------------
    private val vibrator: Vibrator? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(android.os.VibratorManager::class.java)
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }

    private fun vibrateShort(ms: Long = 30L) {
        val v = vibrator ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(ms)
            }
        } catch (_: Throwable) {}
    }

    // -----------------------------
    // Sonidos
    // -----------------------------
    private val soundPool: SoundPool
    private var soundShoot = 0
    private var soundPop = 0
    private var soundWin = 0
    private var soundsLoaded = 0
    private val totalSounds = 3
    private var soundsReady = false

    private fun play(soundId: Int, volume: Float = 0.9f) {
        if (!soundsReady || soundId == 0) return
        soundPool.play(soundId, volume, volume, 1, 0, 1f)
    }

    init {
        val aa = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        soundPool = SoundPool.Builder()
            .setMaxStreams(6)
            .setAudioAttributes(aa)
            .build()

        soundPool.setOnLoadCompleteListener { _, _, status ->
            if (status == 0) {
                soundsLoaded++
                if (soundsLoaded >= totalSounds) soundsReady = true
            }
        }

        soundShoot = soundPool.load(context, R.raw.shoot, 1)
        soundPop = soundPool.load(context, R.raw.pop, 1)
        soundWin = soundPool.load(context, R.raw.win, 1)
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        try { soundPool.release() } catch (_: Throwable) {}
    }

    // -----------------------------
    // Cañón / shooter
    // -----------------------------
    private val cannonBitmap = BitmapFactory.decodeResource(resources, R.drawable.ic_cannon)
    private lateinit var cannonScaled: Bitmap
    private var cannonX = 0f
    private var cannonY = 0f
    private val cannonHeightPercent = 0.22f

    private var shooterX = 0f
    private var shooterY = 0f

    // -----------------------------
    // Rotación del cañón (según apuntado)
    // -----------------------------
    private var cannonRotDeg = 0f
    private var cannonTargetRotDeg = 0f
    private val cannonRotSmooth = 14f
    private var cannonPivotX = 0f
    private var cannonPivotY = 0f

    // ✅ boca del cañón (para que la bola salga donde debe)
    private var muzzleDist = 0f

    private fun muzzlePoint(angleDeg: Float): Pair<Float, Float> {
        val rad = Math.toRadians(angleDeg.toDouble()).toFloat()
        val dx = cos(rad) * muzzleDist
        val dy = -sin(rad) * muzzleDist
        return (cannonPivotX + dx) to (cannonPivotY + dy)
    }

    // -----------------------------
    // Base que sostiene la burbuja siguiente
    // -----------------------------
    private val baseBitmap = BitmapFactory.decodeResource(resources, R.drawable.ic_base)
    private lateinit var baseScaled: Bitmap

    // -----------------------------
    // Burbuja actual / siguiente
    // -----------------------------
    private var bubbleX = -1f
    private var bubbleY = -1f
    private var bubbleVX = 0f
    private var bubbleVY = 0f
    private var bubbleR = 0f

    private var bubbleColor: Int = Color.CYAN
    private var nextBubbleColor: Int = Color.CYAN

    private enum class BubbleType { NORMAL, BOMB, RAINBOW }
    private var bubbleType: BubbleType = BubbleType.NORMAL
    private var nextBubbleType: BubbleType = BubbleType.NORMAL

    // -----------------------------
    // Tablero
    // -----------------------------
    data class TopBubble(var x: Float, var y: Float, var color: Int)
    private val topBubbles = mutableListOf<TopBubble>()

    private val allColors = listOf(Color.RED, Color.YELLOW, Color.CYAN, Color.MAGENTA, Color.GREEN)
    private fun paletteForLevel(): List<Int> = allColors.take(colorsForLevelCount)

    // -----------------------------
    // Score / combo
    // -----------------------------
    private var score = 0
    private var comboStreak = 0
    private val comboMultiplier: Int get() = (1 + comboStreak).coerceIn(1, 5)
    private fun resetCombo() { comboStreak = 0 }

    // -----------------------------
    // Loop
    // -----------------------------
    private var running = true
    private var lastFrameTimeNs: Long = 0L
    private val maxDeltaSeconds = 0.05f

    // -----------------------------
    // Disparo + guía
    // -----------------------------
    private val speed = 1680f
    private val minAngleDeg = 15f
    private val maxAngleDeg = 165f
    private var aiming = false
    private var aimAngleDeg = 90f
    private val guideDots = 26

    // -----------------------------
    // Grilla
    // -----------------------------
    private var cellStepX = 0f
    private var cellStepY = 0f
    private var gridCols = 8
    private val neighborDistFactor = 2.08f
    private val ceilingEps = 0.6f

    // -----------------------------
    // DIFICULTAD por tiros
    // -----------------------------
    private var shotsFired = 0

    // -----------------------------
    // GAME OVER LINE (límite)
    // -----------------------------
    private var loseLineY = 0f
    private val loseLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 6f
        color = Color.argb(170, 255, 80, 80)
        pathEffect = DashPathEffect(floatArrayOf(18f, 14f), 0f)
    }
    private val loseGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 14f
        color = Color.argb(70, 255, 80, 80)
        pathEffect = DashPathEffect(floatArrayOf(18f, 14f), 0f)
    }

    private fun computeLoseLine() {
        loseLineY = (cannonY - bubbleR * 0.4f).coerceIn(bubbleR * 2f, height - bubbleR * 2f)
    }

    private fun checkLoseCondition() {
        if (!running) return
        for (b in topBubbles) {
            if (b.y + bubbleR >= loseLineY) {
                triggerGameOver()
                return
            }
        }
    }

    // -----------------------------
    // Animaciones pop / caída (simple)
    // -----------------------------
    private data class BubbleAnim(
        var x: Float, var y: Float, var r: Float, var color: Int,
        var alpha: Int = 255, var scale: Float = 1f,
        var vy: Float = 0f, var type: Int = TYPE_POP, var life: Float = 0f
    ) {
        companion object { const val TYPE_POP = 0; const val TYPE_DROP = 1 }
    }

    private val anims = mutableListOf<BubbleAnim>()
    private val popDuration = 0.18f
    private val dropGravity = 3200f
    private val dropFadeStartYFactor = 0.80f

    // -----------------------------
    // Textos flotantes combo
    // -----------------------------
    private data class FloatText(var x: Float, var y: Float, var text: String, var alpha: Int = 255, var vy: Float = -220f)
    private val floatTexts = mutableListOf<FloatText>()
    private fun addFloatText(x: Float, y: Float, t: String) { floatTexts.add(FloatText(x, y, t)) }

    private fun updateFloatTexts(dt: Float) {
        val it = floatTexts.listIterator()
        while (it.hasNext()) {
            val f = it.next()
            f.y += f.vy * dt
            f.alpha = (f.alpha - (420 * dt).toInt()).coerceIn(0, 255)
            if (f.alpha <= 0) it.remove()
        }
    }

    private fun drawFloatTexts(canvas: Canvas) {
        if (floatTexts.isEmpty()) return
        paint.style = Paint.Style.FILL
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = bubbleR * 0.95f
        for (f in floatTexts) {
            paint.color = Color.WHITE
            paint.alpha = f.alpha
            paint.setShadowLayer(8f, 0f, 3f, Color.argb((f.alpha * 0.7f).toInt(), 0, 0, 0))
            canvas.drawText(f.text, f.x, f.y, paint)
        }
        paint.clearShadowLayer()
        paint.alpha = 255
    }

    // -----------------------------
    // Helpers tablero
    // -----------------------------
    private fun initBoard() {
        topBubbles.clear()
        val colors = paletteForLevel()
        val rows = initialRows
        for (row in 0 until rows) {
            val offset = if (row % 2 == 1) bubbleR else 0f
            for (col in 0 until gridCols) {
                val x = bubbleR + col * cellStepX + offset
                if (x > width - bubbleR) continue
                val y = bubbleR + row * cellStepY
                topBubbles.add(TopBubble(x, y, colors.random()))
            }
        }
    }

    private fun pickColorInPlay(): Int {
        val colors = paletteForLevel()
        val inPlay = topBubbles.asSequence().map { it.color }.distinct().filter { it in colors }.toList()
        return (if (inPlay.isNotEmpty()) inPlay else colors).random()
    }

    private fun pickNextType(): BubbleType {
        val nextShot = shotsFired + 1
        return if (nextShot % specialEvery == 0) {
            if ((nextShot / specialEvery) % 2 == 1) BubbleType.BOMB else BubbleType.RAINBOW
        } else BubbleType.NORMAL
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

        // pivote de giro del cañón (ajusta 0.88f si necesitas)
        cannonPivotX = cannonX
        cannonPivotY = cannonY + cannonScaled.height * 0.88f

        // boca del cañón (distancia desde pivote hasta la punta)
        muzzleDist = cannonScaled.height * 0.78f

        // escalar base (más grande)
        val baseTargetW = (bubbleR * 4.6f).toInt().coerceAtLeast(1)
        val baseAspect = baseBitmap.height.toFloat() / baseBitmap.width.toFloat()
        val baseTargetH = (baseTargetW * baseAspect).toInt().coerceAtLeast(1)
        baseScaled = Bitmap.createScaledBitmap(baseBitmap, baseTargetW, baseTargetH, true)

        computeLoseLine()
        restartGame()
    }

    fun restartGame() {
        score = 0
        onScoreChanged?.invoke(score)
        anims.clear()
        floatTexts.clear()

        shotsFired = 0
        resetCombo()

        initBoard()

        bubbleX = -1f; bubbleY = -1f
        bubbleVX = 0f; bubbleVY = 0f

        bubbleType = BubbleType.NORMAL
        nextBubbleType = pickNextType()

        bubbleColor = pickColorInPlay()
        nextBubbleColor = pickColorInPlay()

        cannonRotDeg = 0f
        cannonTargetRotDeg = 0f

        running = true
        aiming = false
        lastFrameTimeNs = 0L

        computeLoseLine()
        checkLoseCondition()

        postInvalidateOnAnimation()
    }

    private fun drawBubble(canvas: Canvas, x: Float, y: Float, r: Float, color: Int, alpha: Int = 255, scale: Float = 1f) {
        val rr = r * scale
        paint.style = Paint.Style.FILL
        paint.color = color
        paint.alpha = alpha
        canvas.drawCircle(x, y, rr, paint)

        paint.color = Color.WHITE
        paint.alpha = (alpha * 0.43f).toInt().coerceIn(0, 255)
        canvas.drawCircle(x - rr * 0.35f, y - rr * 0.35f, rr * 0.35f, paint)
        paint.alpha = 255
    }

    private fun drawSpecialBadge(canvas: Canvas, x: Float, y: Float, r: Float, type: BubbleType) {
        if (type == BubbleType.NORMAL) return
        paint.style = Paint.Style.FILL
        paint.textAlign = Paint.Align.CENTER
        paint.textSize = r * 0.95f
        paint.setShadowLayer(6f, 0f, 2f, Color.argb(180, 0, 0, 0))
        paint.color = Color.WHITE
        val badge = if (type == BubbleType.BOMB) "💣" else "🌈"
        canvas.drawText(badge, x, y + r * 0.33f, paint)
        paint.clearShadowLayer()
    }

    private fun drawAimGuide(canvas: Canvas) {
        if (!aimAssist) return
        if (!aiming || bubbleY >= 0f) return

        val auraColor = when (prefs.avatarColor) {
            1 -> Color.CYAN
            2 -> Color.GREEN
            else -> Color.RED
        }

        val angleRad = Math.toRadians(aimAngleDeg.toDouble()).toFloat()
        val (startX, startY) = muzzlePoint(aimAngleDeg)
        var x = startX
        var y = startY

        var vx = cos(angleRad) * (bubbleR * 0.95f)
        var vy = -sin(angleRad) * (bubbleR * 0.95f)
        val dotR = bubbleR * 0.16f

        val topY = boardTopY()

        for (i in 0 until guideDots) {
            val a = (200 - i * 6).coerceIn(40, 200)
            paint.color = auraColor
            paint.alpha = a

            var nx = x + vx
            var ny = y + vy

            if (nx < bubbleR) { nx = bubbleR; vx *= -1f }
            else if (nx > width - bubbleR) { nx = width - bubbleR; vx *= -1f }

            canvas.drawCircle(nx, ny, dotR, paint)
            x = nx; y = ny
            if (y <= bubbleR) break
        }
        paint.alpha = 255
    }

    private fun snapToGrid(x: Float, y: Float): Pair<Float, Float> {
        val topY = boardTopY()
        // Forzamos a que la fila mínima sea 0
        val row = max(0, round((y - topY) / cellStepY).toInt())
        val offset = if (row % 2 == 1) bubbleR else 0f
        val col = round((x - bubbleR - offset) / cellStepX).toInt()

        val sx = (bubbleR + col * cellStepX + offset).coerceIn(bubbleR, width - bubbleR)
        // ✅ SY calculado siempre a partir del techo real
        val sy = topY + (row * cellStepY)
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
        val topY = boardTopY()
        val baseRow = max(0, round((y - topY) / cellStepY).toInt())

        for (dr in 0..7) {
            val candidates = intArrayOf(baseRow - dr, baseRow + dr)
            for (row in candidates) {
                if (row < 0) continue // Evita buscar posiciones por encima del HUD
                val offset = if (row % 2 == 1) bubbleR else 0f
                val baseCol = round((x - bubbleR - offset) / cellStepX).toInt()
                for (dc in 0..7) {
                    val cols = intArrayOf(baseCol - dc, baseCol + dc)
                    for (col in cols) {
                        val sx = (bubbleR + col * cellStepX + offset).coerceIn(bubbleR, width - bubbleR)
                        val sy = topY + (row * cellStepY)
                        if (!isOccupied(sx, sy)) return sx to sy
                    }
                }
            }
        }
        return snapToGrid(x, topY)
    }

    private fun neighborsOf(index: Int): IntArray {
        val a = topBubbles[index]
        val maxDist2 = (bubbleR * neighborDistFactor).pow(2)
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

        val topY = boardTopY()
        val ceilingY = topY + bubbleR * ceilingEps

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

    private fun addPopAnim(b: TopBubble) {
        anims.add(BubbleAnim(x = b.x, y = b.y, r = bubbleR, color = b.color, type = BubbleAnim.TYPE_POP))
    }

    private fun addDropAnim(b: TopBubble) {
        anims.add(BubbleAnim(x = b.x, y = b.y, r = bubbleR, color = b.color, type = BubbleAnim.TYPE_DROP, vy = 280f))
    }

    private fun updateAnims(dt: Float) {
        if (anims.isEmpty()) return
        val fadeStartY = height * dropFadeStartYFactor
        val it = anims.listIterator()
        while (it.hasNext()) {
            val a = it.next()
            a.life += dt
            when (a.type) {
                BubbleAnim.TYPE_POP -> {
                    val t = (a.life / popDuration).coerceIn(0f, 1f)
                    a.scale = 1f + 0.25f * t
                    a.alpha = (255f * (1f - t)).toInt().coerceIn(0, 255)
                    if (t >= 1f) it.remove()
                }
                BubbleAnim.TYPE_DROP -> {
                    a.vy += dropGravity * dt
                    a.y += a.vy * dt
                    if (a.y >= fadeStartY) {
                        val t = ((a.y - fadeStartY) / (height - fadeStartY)).coerceIn(0f, 1f)
                        a.alpha = (255f * (1f - t)).toInt().coerceIn(0, 255)
                    }
                    if (a.y > height + a.r * 2f || a.alpha <= 0) it.remove()
                }
            }
        }
    }

    private fun bestColorForRainbowAt(x: Float, y: Float): Int {
        val colors = paletteForLevel()
        val counts = HashMap<Int, Int>()
        val maxDist2 = (bubbleR * neighborDistFactor).pow(2)
        for (b in topBubbles) {
            val dx = x - b.x
            val dy = y - b.y
            if (dx * dx + dy * dy <= maxDist2) {
                if (b.color in colors) counts[b.color] = (counts[b.color] ?: 0) + 1
            }
        }
        if (counts.isEmpty()) return pickColorInPlay()
        return counts.entries.maxByOrNull { it.value }!!.key
    }

    private fun bombExplodeAt(cx: Float, cy: Float): IntArray {
        val radius = bubbleR * 2.6f
        val r2 = radius * radius
        val toRemove = ArrayList<Int>()
        for (i in topBubbles.indices) {
            val b = topBubbles[i]
            val dx = b.x - cx
            val dy = b.y - cy
            if (dx * dx + dy * dy <= r2) toRemove.add(i)
        }
        return toRemove.toIntArray()
    }

    private fun resolveMatchesAndDrops(lastPlacedIndex: Int, causedBySpecial: Boolean = false): Boolean {
        if (lastPlacedIndex !in topBubbles.indices) return false
        val cluster = collectSameColorCluster(lastPlacedIndex)
        var removedMatch = 0
        var removedDrop = 0
        var madeMatch = false

        if (cluster.size >= 3) {
            madeMatch = true
            removedMatch = cluster.size

            play(soundPop, 0.95f)
            if (removedMatch >= 4) vibrateShort(35)

            val toRemoveMatch = cluster.sortedDescending()
            for (i in toRemoveMatch) if (i in topBubbles.indices) addPopAnim(topBubbles[i])
            for (i in toRemoveMatch) if (i in topBubbles.indices) topBubbles.removeAt(i)

            // drops
            if (topBubbles.isNotEmpty()) {
                val connected = collectConnectedToCeiling()
                val toDrop = ArrayList<Int>()
                for (i in topBubbles.indices) if (!connected[i]) toDrop.add(i)
                removedDrop = toDrop.size

                val toRemoveDrop = toDrop.sortedDescending()
                for (i in toRemoveDrop) if (i in topBubbles.indices) addDropAnim(topBubbles[i])
                for (i in toRemoveDrop) if (i in topBubbles.indices) topBubbles.removeAt(i)
            }

            comboStreak = (comboStreak + 1).coerceAtMost(4)
            addFloatText(shooterX, cannonY - bubbleR * 5f, "COMBO x$comboMultiplier")

            val base = removedMatch * 20 + removedDrop * 10
            val add = base * comboMultiplier
            score += add
            onScoreChanged?.invoke(score)

        } else if (!causedBySpecial) {
            resetCombo()
        }

        val colorsLeft = topBubbles.map { it.color }.distinct()
        if (colorsLeft.isNotEmpty() && nextBubbleColor !in colorsLeft) nextBubbleColor = colorsLeft.random()

        return madeMatch
    }

    private fun checkWin() {
        if (topBubbles.isEmpty()) {
            running = false
            play(soundWin, 1f)
            onBoardCleared?.invoke()
        }
    }

    private fun dropRow() {
        for (b in topBubbles) b.y += cellStepY

        val colors = paletteForLevel()
        val offset = 0f
        for (col in 0 until gridCols) {
            val x = bubbleR + col * cellStepX + offset
            if (x > width - bubbleR) continue
            val y = bubbleR
            topBubbles.add(TopBubble(x, y, colors.random()))
        }

        checkLoseCondition()
    }

    private fun stickCurrentBubble() {
        val (sx0, sy0) = snapToGrid(bubbleX, bubbleY)
        val (sx, sy) = if (isOccupied(sx0, sy0)) findNearestFreeSpot(sx0, sy0) else sx0 to sy0

        val placedColor = when (bubbleType) {
            BubbleType.RAINBOW -> bestColorForRainbowAt(sx, sy)
            else -> bubbleColor
        }

        topBubbles.add(TopBubble(sx, sy, placedColor))
        val placedIndex = topBubbles.lastIndex

        var madeMatch = false

        if (bubbleType == BubbleType.BOMB) {
            val toRemove = bombExplodeAt(sx, sy).sortedDescending()
            if (toRemove.isNotEmpty()) {
                play(soundPop, 0.95f)
                vibrateShort(45)
                for (i in toRemove) {
                    val b = topBubbles.removeAt(i)
                    anims.add(BubbleAnim(b.x, b.y, bubbleR, b.color, type = BubbleAnim.TYPE_POP))
                }
                madeMatch = true
                score += toRemove.size * 15
                onScoreChanged?.invoke(score)
            } else resetCombo()
        } else {
            madeMatch = resolveMatchesAndDrops(placedIndex, causedBySpecial = (bubbleType == BubbleType.RAINBOW))
        }

        var madeMatch = false

        if (bubbleType == BubbleType.BOMB) {
            val toRemove = bombExplodeAt(sx, sy).sortedDescending()
            if (toRemove.isNotEmpty()) {
                play(soundPop, 0.95f); vibrateShort(45)
                for (i in toRemove) if (i in topBubbles.indices) addPopAnim(topBubbles[i])
                for (i in toRemove) if (i in topBubbles.indices) topBubbles.removeAt(i)

                if (topBubbles.isNotEmpty()) {
                    val connected = collectConnectedToCeiling()
                    val toDrop = ArrayList<Int>()
                    for (i in topBubbles.indices) if (!connected[i]) toDrop.add(i)
                    val dropSorted = toDrop.sortedDescending()
                    for (i in dropSorted) if (i in topBubbles.indices) addDropAnim(topBubbles[i])
                    for (i in dropSorted) if (i in topBubbles.indices) topBubbles.removeAt(i)
                }

                comboStreak = (comboStreak + 1).coerceAtMost(4)
                addFloatText(shooterX, cannonY - bubbleR * 5f, "COMBO x$comboMultiplier")
                val add = (toRemove.size * 15) * comboMultiplier
                score += add
                onScoreChanged?.invoke(score)
                madeMatch = true
            } else resetCombo()
        } else {
            madeMatch = resolveMatchesAndDrops(placedIndex, causedBySpecial = (bubbleType == BubbleType.RAINBOW))
        }

        checkWin()

        shotsFired++
        if (shotsFired % shotsToDropRow == 0) dropRow()

        resetBubble()

        if (!madeMatch && bubbleType == BubbleType.RAINBOW) resetCombo()

        checkLoseCondition()
    }

    private fun update(dt: Float) {
        updateAnims(dt)
        updateFloatTexts(dt)

        // rotación objetivo: 90° (arriba) => 0° de rotación
        cannonTargetRotDeg = if (aiming && bubbleY < 0f) (90f - aimAngleDeg) else 0f
        val t = (dt * cannonRotSmooth).coerceIn(0f, 1f)
        cannonRotDeg += (cannonTargetRotDeg - cannonRotDeg) * t

        if (!running || bubbleY < 0f) return

        bubbleX += bubbleVX * dt
        bubbleY += bubbleVY * dt

        if (bubbleX < bubbleR) { bubbleX = bubbleR; bubbleVX *= -1f }
        else if (bubbleX > width - bubbleR) { bubbleX = width - bubbleR; bubbleVX *= -1f }

        // ✅ techo real
        val topY = boardTopY()
        if (bubbleY <= topY) { bubbleY = topY; stickCurrentBubble(); return }

        for (b in topBubbles) {
            val dx = bubbleX - b.x
            val dy = bubbleY - b.y
            if (sqrt(dx * dx + dy * dy) <= bubbleR * 2f) { stickCurrentBubble(); return }
        }

        if (bubbleY > height + bubbleR) resetBubble()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val now = System.nanoTime()
        if (lastFrameTimeNs == 0L) lastFrameTimeNs = now
        var dt = (now - lastFrameTimeNs) / 1_000_000_000f
        lastFrameTimeNs = now
        if (dt > maxDeltaSeconds) dt = maxDeltaSeconds
        update(dt)

        // Línea límite
        canvas.drawLine(0f, loseLineY, width.toFloat(), loseLineY, loseGlowPaint)
        canvas.drawLine(0f, loseLineY, width.toFloat(), loseLineY, loseLinePaint)

        // Guía
        drawAimGuide(canvas)

        // Tablero
        for (b in topBubbles) drawBubble(canvas, b.x, b.y, bubbleR, b.color)

        // Anims
        for (a in anims) drawBubble(canvas, a.x, a.y, a.r, a.color, a.alpha, a.scale)

        // Combo texts
        drawFloatTexts(canvas)

        // Burbuja actual o lista (si no se ha disparado, queda en la boca del cañón)
        if (bubbleY >= 0f) {
            drawBubble(canvas, bubbleX, bubbleY, bubbleR, bubbleColor)
            drawSpecialBadge(canvas, bubbleX, bubbleY, bubbleR, bubbleType)
        } else {
            val (px, py) = muzzlePoint(aimAngleDeg)
            drawBubble(canvas, px, py, bubbleR, bubbleColor)
            drawSpecialBadge(canvas, px, py, bubbleR, bubbleType)
        }

        // ✅ Siguiente: lo mandamos a la derecha para que no estorbe
        val nx = width - bubbleR * 1.6f
        val ny = cannonY + cannonScaled.height * 0.45f

        // Base (más grande)
        val baseLeft = nx - baseScaled.width / 2f
        val baseTop  = ny + bubbleR * 1.05f - baseScaled.height / 2f
        canvas.drawBitmap(baseScaled, baseLeft, baseTop, null)

        // Next bubble
        drawBubble(canvas, nx, ny, bubbleR * 0.75f, nextBubbleColor)
        drawSpecialBadge(canvas, nx, ny, bubbleR * 0.75f, nextBubbleType)

        // Cañón rotado
        val cannonLeft = cannonX - cannonScaled.width / 2f
        canvas.save()
        canvas.rotate(cannonRotDeg, cannonPivotX, cannonPivotY)
        canvas.drawBitmap(cannonScaled, cannonLeft, cannonY, null)
        canvas.restore()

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
                val safeDy = min(dy, -1f) // fuerza a apuntar arriba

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

                // ✅ Disparo desde la boca del cañón
                val (mx, my) = muzzlePoint(aimAngleDeg)
                bubbleX = mx
                bubbleY = my
                bubbleVX = speed * dirX
                bubbleVY = speed * dirY

                play(soundShoot, 0.9f)
            }

            MotionEvent.ACTION_CANCEL -> aiming = false
        }
        return true
    }

    fun pauseGame() { running = false; aiming = false }

    fun resumeGame() {
        running = true
        aiming = false
        lastFrameTimeNs = 0L
        postInvalidateOnAnimation()
    }

    // ✅ reset completo
    fun resetBubble() {
        bubbleX = -1f
        bubbleY = -1f
        bubbleVX = 0f
        bubbleVY = 0f

        bubbleColor = nextBubbleColor
        bubbleType = nextBubbleType

        nextBubbleType = pickNextType()
        nextBubbleColor = pickColorInPlay()
    }

    fun getScore() = score
}
