package br.com.novais.controletv

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min

const val HOLD_DELAY = 400L
const val HOLD_INTERVAL = 130L

val BODY = Color.parseColor("#17181B")
val KEY = Color.parseColor("#26282D")
val KEY_PRESSED = Color.parseColor("#3D414A")
val INK = Color.parseColor("#F2F3F5")
val RED_INK = Color.parseColor("#FF5A5F")

enum class Icon { NONE, POWER, MUTE, BACK, HOME, PLAY_PAUSE, COLORS, PLUS, MINUS, UP, DOWN }

/** Tecla arredondada com ícone desenhado ou texto. */
@SuppressLint("ViewConstructor")
class KeyView(
    context: Context,
    private val icon: Icon,
    var label: String,
    description: String,
    private val ink: Int = INK,
) : View(context) {
    /** Chamado a cada repetição enquanto a tecla está pressionada. */
    var onHold: (() -> Unit)? = null

    private val d = resources.displayMetrics.density
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2 * d
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = ink
    }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ink
        textAlign = Paint.Align.CENTER
        textSize = 15 * resources.displayMetrics.scaledDensity
        isFakeBoldText = true
    }
    private val timer = Handler(Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() {
            onHold?.invoke()
            timer.postDelayed(this, HOLD_INTERVAL)
        }
    }

    init {
        contentDescription = description
        isClickable = true
        isFocusable = true
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (onHold == null) return super.onTouchEvent(event)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                isPressed = true
                performClick()
                timer.postDelayed(tick, HOLD_DELAY)
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                isPressed = false
                timer.removeCallbacks(tick)
            }
        }
        return true
    }

    override fun performClick(): Boolean {
        performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        return super.performClick()
    }

    override fun onDetachedFromWindow() {
        timer.removeCallbacks(tick)
        super.onDetachedFromWindow()
    }

    override fun drawableStateChanged() {
        super.drawableStateChanged()
        invalidate()
    }

    override fun onDraw(c: Canvas) {
        fill.color = if (isPressed) KEY_PRESSED else KEY
        val r = min(width, height) / 2f
        c.drawRoundRect(0f, 0f, width.toFloat(), height.toFloat(), r, r, fill)
        val x = width / 2f
        val y = height / 2f
        val s = 9 * d
        when (icon) {
            Icon.NONE -> {
                val max = width - 16 * d
                val w = text.measureText(label)
                if (w > max) text.textSize *= max / w
                c.drawText(label, x, y - (text.ascent() + text.descent()) / 2, text)
            }
            Icon.POWER -> {
                c.drawArc(RectF(x - s, y - s, x + s, y + s), -60f, 300f, false, stroke)
                c.drawLine(x, y - s * 1.2f, x, y - s * 0.1f, stroke)
            }
            Icon.MUTE -> {
                val p = Path().apply {
                    moveTo(x - s * 1.2f, y - s * .4f); lineTo(x - s * .7f, y - s * .4f)
                    lineTo(x, y - s); lineTo(x, y + s)
                    lineTo(x - s * .7f, y + s * .4f); lineTo(x - s * 1.2f, y + s * .4f); close()
                }
                c.drawPath(p, stroke)
                c.drawLine(x + s * .5f, y - s * .4f, x + s * 1.3f, y + s * .4f, stroke)
                c.drawLine(x + s * 1.3f, y - s * .4f, x + s * .5f, y + s * .4f, stroke)
            }
            Icon.BACK -> {
                val p = Path().apply {
                    moveTo(x - s * .4f, y - s * 1.1f); lineTo(x - s, y - s * .5f); lineTo(x - s * .4f, y + s * .1f)
                    moveTo(x - s, y - s * .5f); lineTo(x + s * .3f, y - s * .5f)
                    arcTo(RectF(x - s * .4f, y - s * .5f, x + s, y + s * .9f), -90f, 180f)
                    lineTo(x - s * .6f, y + s * .9f)
                }
                c.drawPath(p, stroke)
            }
            Icon.HOME -> {
                val p = Path().apply {
                    moveTo(x - s * 1.1f, y); lineTo(x, y - s); lineTo(x + s * 1.1f, y)
                    moveTo(x - s * .75f, y - s * .2f); lineTo(x - s * .75f, y + s)
                    lineTo(x + s * .75f, y + s); lineTo(x + s * .75f, y - s * .2f)
                }
                c.drawPath(p, stroke)
            }
            Icon.PLAY_PAUSE -> {
                val p = Path().apply {
                    moveTo(x - s * 1.2f, y - s * .8f); lineTo(x, y); lineTo(x - s * 1.2f, y + s * .8f); close()
                }
                c.drawPath(p, stroke)
                c.drawLine(x + s * .6f, y - s * .8f, x + s * .6f, y + s * .8f, stroke)
                c.drawLine(x + s * 1.2f, y - s * .8f, x + s * 1.2f, y + s * .8f, stroke)
            }
            Icon.COLORS -> listOf("#FF5A5F", "#3FB984", "#F6C945", "#5B9BFF").forEachIndexed { i, hex ->
                fill.color = Color.parseColor(hex)
                c.drawCircle(x + (i - 1.5f) * 10 * d, y, 3.5f * d, fill)
            }
            Icon.PLUS, Icon.MINUS -> {
                c.drawLine(x - s, y, x + s, y, stroke)
                if (icon == Icon.PLUS) c.drawLine(x, y - s, x, y + s, stroke)
            }
            Icon.UP, Icon.DOWN -> {
                val k = if (icon == Icon.UP) s / 2 else -s / 2
                c.drawLine(x - s, y + k, x, y - k, stroke)
                c.drawLine(x, y - k, x + s, y + k, stroke)
            }
        }
    }
}

/** Disco direcional: anel com quatro direções e OK no centro. */
@SuppressLint("ViewConstructor")
class DirectionPad(
    context: Context,
    private val onPress: (Int) -> Unit,
    private val onRepeat: (Int) -> Unit,
) : View(context) {
    private val d = resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = INK
        textAlign = Paint.Align.CENTER
        textSize = 18 * d
        isFakeBoldText = true
    }
    private var active: Int? = null
    private val timer = Handler(Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() {
            active?.let(onRepeat)
            timer.postDelayed(this, HOLD_INTERVAL)
        }
    }

    init {
        contentDescription = "Direcional. O toque duplo confirma"
        isClickable = true
        isFocusable = true
    }

    fun commandAt(x: Float, y: Float): Int? {
        val dx = x - width / 2f
        val dy = y - height / 2f
        val r = min(width, height) / 2f
        val dist = hypot(dx, dy)
        return when {
            dist > r -> null
            dist < r * INNER -> Samsung32.OK
            abs(dx) > abs(dy) -> if (dx > 0) Samsung32.RIGHT else Samsung32.LEFT
            else -> if (dy > 0) Samsung32.DOWN else Samsung32.UP
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                val command = commandAt(event.x, event.y) ?: return false
                active = command
                press(command)
                // OK não repete: segurar abriria itens em sequência.
                if (command != Samsung32.OK) timer.postDelayed(tick, HOLD_DELAY)
                invalidate()
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                timer.removeCallbacks(tick)
                active = null
                invalidate()
            }
        }
        return true
    }

    private fun press(command: Int) {
        performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        onPress(command)
    }

    override fun performClick(): Boolean {
        super.performClick()
        press(Samsung32.OK)
        return true
    }

    // Leitores de tela não tocam por posição, então cada direção vira uma ação.
    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        DIRECTIONS.forEach { (id, name, _) ->
            info.addAction(AccessibilityNodeInfo.AccessibilityAction(id, name))
        }
    }

    override fun performAccessibilityAction(action: Int, arguments: Bundle?): Boolean {
        val direction = DIRECTIONS.firstOrNull { it.first == action }
            ?: return super.performAccessibilityAction(action, arguments)
        press(direction.third)
        return true
    }

    override fun onDetachedFromWindow() {
        timer.removeCallbacks(tick)
        super.onDetachedFromWindow()
    }

    override fun onDraw(c: Canvas) {
        val x = width / 2f
        val y = height / 2f
        val r = min(width, height) / 2f
        paint.color = KEY
        c.drawCircle(x, y, r, paint)
        val angle = when (active) {
            Samsung32.RIGHT -> -45f
            Samsung32.DOWN -> 45f
            Samsung32.LEFT -> 135f
            Samsung32.UP -> 225f
            else -> null
        }
        if (angle != null) {
            paint.color = KEY_PRESSED
            c.drawArc(RectF(x - r, y - r, x + r, y + r), angle, 90f, true, paint)
        }
        paint.color = BODY
        c.drawCircle(x, y, r * INNER + 3 * d, paint)
        paint.color = if (active == Samsung32.OK) KEY_PRESSED else KEY
        c.drawCircle(x, y, r * INNER, paint)
        c.drawText("OK", x, y - (text.ascent() + text.descent()) / 2, text)

        paint.color = INK
        val m = r * (1 + INNER) / 2
        for ((dx, dy) in listOf(0 to -1, 0 to 1, -1 to 0, 1 to 0)) {
            c.drawCircle(x + dx * m, y + dy * m, 3 * d, paint)
        }
    }

    private companion object {
        const val INNER = 0.5f
        val DIRECTIONS = listOf(
            Triple(0x01000001, "Cima", Samsung32.UP),
            Triple(0x01000002, "Baixo", Samsung32.DOWN),
            Triple(0x01000003, "Esquerda", Samsung32.LEFT),
            Triple(0x01000004, "Direita", Samsung32.RIGHT),
        )
    }
}
