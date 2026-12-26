package com.kurdkey.smartkeyboard.ime

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.View
import com.kurdkey.smartkeyboard.data.KeyboardTheme
import com.kurdkey.smartkeyboard.data.KeyboardThemes
import kotlin.math.abs

class KeyboardCanvasView(context: Context) : View(context) {

    interface Listener {
        fun onKeyPressed(key: KeySpec)
        fun onKeyTextSelected(text: String)
        fun onBackspaceRepeat()
        fun onSpaceCursorMove(deltaSteps: Int)
        fun onGestureWord(swipedChars: String)
        fun onLanguageSwipe(forward: Boolean)
        fun onKeyTouchFeedback(key: KeySpec)
    }

    var listener: Listener? = null

    private var rows: List<List<KeySpec>> = emptyList()
    private var theme: KeyboardTheme = KeyboardThemes.all.first()
    private var cornerRadiusDp: Float = 8f
    private var showKeyBorders: Boolean = true
    private var showPopupPreview: Boolean = true
    private var fontScale: Float = 1.0f
    private var heightScale: Float = 1.0f
    private var isShiftActive: Boolean = false
    private var isCapsLock: Boolean = false
    private var gestureTypingEnabled: Boolean = true

    private data class RenderedKey(
        val spec: KeySpec,
        val rect: RectF
    )

    private val renderedKeys = mutableListOf<RenderedKey>()
    private val density = context.resources.displayMetrics.density

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val keyPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
    }
    private val boldTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    private val hintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.RIGHT
    }
    private val popupPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val popupShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(90, 0, 0, 0)
    }
    private val trailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    // Active pointers mapped to their pressed key (fast multi-touch typing!)
    private val activePointerKeys = HashMap<Int, RenderedKey>()
    private var activePreviewKey: RenderedKey? = null

    // Backspace hold-to-repeat
    private val handler = Handler(Looper.getMainLooper())
    private var backspaceRepeating = false
    private val backspaceRunnable = object : Runnable {
        override fun run() {
            if (!backspaceRepeating) return
            listener?.onBackspaceRepeat()
            handler.postDelayed(this, 65L)
        }
    }

    // Spacebar cursor slide
    private var spacePointerId: Int = -1
    private var spaceDownX: Float = 0f
    private var spaceLastStepX: Float = 0f
    private var spaceDidSlide: Boolean = false

    // Long-press variants popup
    private var longPressPointerId: Int = -1
    private var longPressTarget: RenderedKey? = null
    private var popupOptions: List<String> = emptyList()
    private var popupSelectedIndex: Int = 0
    private val popupOptionRects = mutableListOf<RectF>()
    private val longPressRunnable = Runnable {
        val target = longPressTarget ?: return@Runnable
        if (target.spec.popupChars.isNotEmpty()) {
            popupOptions = target.spec.popupChars
            popupSelectedIndex = 0
            computePopupOptionRects(target)
            invalidate()
        }
    }

    // Gesture swipe typing
    private var gesturePointerId: Int = -1
    private var gestureActive = false
    private val gesturePath = Path()
    private val gestureChars = StringBuilder()
    private var gestureStartX = 0f
    private var gestureStartY = 0f

    private var cachedBgHeight = -1

    fun updateState(
        newRows: List<List<KeySpec>>,
        newTheme: KeyboardTheme,
        newCornerRadiusDp: Float,
        newShowBorders: Boolean,
        newShowPopup: Boolean,
        newFontScale: Float,
        newHeightScale: Float,
        newShiftActive: Boolean,
        newCapsLock: Boolean,
        newGestureEnabled: Boolean
    ) {
        val heightChanged = abs(heightScale - newHeightScale) > 0.001f || rows.size != newRows.size
        rows = newRows
        theme = newTheme
        cornerRadiusDp = newCornerRadiusDp
        showKeyBorders = newShowBorders
        showPopupPreview = newShowPopup
        fontScale = newFontScale
        heightScale = newHeightScale
        isShiftActive = newShiftActive
        isCapsLock = newCapsLock
        gestureTypingEnabled = newGestureEnabled
        cachedBgHeight = -1
        if (heightChanged) {
            requestLayout()
        }
        computeKeyRects(width, height)
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val rowCount = rows.size.coerceAtLeast(4)
        val baseRowDp = if (rowCount >= 5) 46f else 54f
        val desiredHeight = (rowCount * baseRowDp * heightScale * density + 12f * density).toInt()
        setMeasuredDimension(w, desiredHeight)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        cachedBgHeight = -1
        computeKeyRects(w, h)
    }

    private fun computeKeyRects(w: Int, h: Int) {
        renderedKeys.clear()
        if (w <= 0 || h <= 0 || rows.isEmpty()) return

        val padH = 3f * density
        val padTop = 5f * density
        val padBottom = 6f * density
        val keyGapX = 4f * density
        val keyGapY = 6f * density

        val availH = (h - padTop - padBottom).coerceAtLeast(1f)
        val rowH = (availH - keyGapY * (rows.size - 1)) / rows.size

        for (r in rows.indices) {
            val row = rows[r]
            if (row.isEmpty()) continue
            val totalWeight = row.sumOf { it.weight.toDouble() }.toFloat().coerceAtLeast(1f)
            val rowAvailW = (w - padH * 2f - keyGapX * (row.size - 1)).coerceAtLeast(1f)

            // Center 9-key rows slightly like standard mobile keyboards
            val extraSidePad = if (row.size == 9 && rows.size >= 4 && r == 1) w * 0.045f else 0f
            val effectiveW = (rowAvailW - extraSidePad * 2f).coerceAtLeast(1f)

            var curX = padH + extraSidePad
            val topY = padTop + r * (rowH + keyGapY)

            for (spec in row) {
                val kw = effectiveW * (spec.weight / totalWeight)
                val rect = RectF(curX, topY, curX + kw, topY + rowH)
                renderedKeys.add(RenderedKey(spec, rect))
                curX += kw + keyGapX
            }
        }
    }

    private fun findKey(x: Float, y: Float): RenderedKey? {
        // Direct hit first
        for (rk in renderedKeys) {
            if (rk.rect.contains(x, y)) return rk
        }
        // Fallback nearest key (so fast edge taps never miss!)
        var best: RenderedKey? = null
        var bestDist = Float.MAX_VALUE
        val maxSnap = 26f * density
        for (rk in renderedKeys) {
            val dx = when {
                x < rk.rect.left -> rk.rect.left - x
                x > rk.rect.right -> x - rk.rect.right
                else -> 0f
            }
            val dy = when {
                y < rk.rect.top -> rk.rect.top - y
                y > rk.rect.bottom -> y - rk.rect.bottom
                else -> 0f
            }
            val d = dx * dx + dy * dy
            if (d < bestDist && d <= maxSnap * maxSnap) {
                bestDist = d
                best = rk
            }
        }
        return best
    }

    private fun computePopupOptionRects(anchor: RenderedKey) {
        popupOptionRects.clear()
        val count = popupOptions.size
        if (count == 0) return
        val itemW = (38f * density).coerceAtLeast(anchor.rect.width())
        val itemH = 44f * density
        val totalW = itemW * count
        var startX = anchor.rect.centerX() - totalW / 2f
        if (startX < 4f * density) startX = 4f * density
        if (startX + totalW > width - 4f * density) startX = width - totalW - 4f * density
        val topY = (anchor.rect.top - itemH - 6f * density).coerceAtLeast(2f * density)

        for (i in 0 until count) {
            popupOptionRects.add(RectF(startX + i * itemW, topY, startX + (i + 1) * itemW, topY + itemH))
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (cachedBgHeight != height) {
            bgPaint.shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                theme.backgroundColor, theme.backgroundEndColor,
                Shader.TileMode.CLAMP
            )
            cachedBgHeight = height
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        val cornerPx = cornerRadiusDp * density
        borderPaint.strokeWidth = 1f * density
        borderPaint.color = theme.borderColor

        val pressedSet = activePointerKeys.values.toSet()

        for (rk in renderedKeys) {
            val isPressed = pressedSet.contains(rk)
            val spec = rk.spec
            val isSpecial = spec.type != KeyType.CHAR && spec.type != KeyType.SPACE

            keyPaint.color = when {
                spec.type == KeyType.ENTER -> if (isPressed) theme.keyPressedColor else theme.accentColor
                spec.type == KeyType.SHIFT && (isShiftActive || isCapsLock) -> theme.accentColor
                isPressed -> theme.keyPressedColor
                isSpecial -> theme.specialKeyColor
                else -> theme.keyColor
            }

            canvas.drawRoundRect(rk.rect, cornerPx, cornerPx, keyPaint)
            if (showKeyBorders && !isPressed) {
                canvas.drawRoundRect(rk.rect, cornerPx, cornerPx, borderPaint)
            }

            val isLightFill = spec.type == KeyType.ENTER || (spec.type == KeyType.SHIFT && (isShiftActive || isCapsLock))
            val labelColor = when {
                isLightFill -> contrastColor(theme.accentColor)
                isSpecial -> theme.specialTextColor
                else -> theme.keyTextColor
            }

            val paint = if (spec.type == KeyType.ENTER || spec.type == KeyType.MODE_SYMBOLS || spec.type == KeyType.MODE_ALPHA || spec.type == KeyType.MODE_SYMBOLS_2) {
                boldTextPaint
            } else {
                textPaint
            }

            val baseTextSp = when {
                spec.type == KeyType.SPACE -> 11.5f
                spec.type == KeyType.ENTER -> 13f
                spec.type == KeyType.MODE_SYMBOLS || spec.type == KeyType.MODE_ALPHA || spec.type == KeyType.MODE_SYMBOLS_2 -> 12.5f
                spec.label.length >= 2 && spec.type == KeyType.CHAR -> 16.5f
                spec.type == KeyType.SHIFT || spec.type == KeyType.BACKSPACE -> 19f
                else -> 20.5f
            }
            paint.textSize = baseTextSp * fontScale * density
            paint.color = labelColor

            val textLabel = when {
                spec.type == KeyType.SHIFT && isCapsLock -> "⇪"
                else -> spec.label
            }

            val fm = paint.fontMetrics
            val baseline = rk.rect.centerY() - (fm.ascent + fm.descent) / 2f
            canvas.drawText(textLabel, rk.rect.centerX(), baseline, paint)

            // Corner hint
            val hint = spec.hint ?: if (spec.popupChars.isNotEmpty() && spec.type == KeyType.CHAR && spec.popupChars.first().length == 1) {
                spec.popupChars.first()
            } else null
            if (hint != null) {
                hintPaint.textSize = 9f * density
                hintPaint.color = theme.hintTextColor
                canvas.drawText(hint, rk.rect.right - 4.5f * density, rk.rect.top + 11f * density, hintPaint)
            }
        }

        // Draw gesture swipe trail
        if (gestureActive && !gesturePath.isEmpty) {
            trailPaint.color = theme.accentColor
            trailPaint.alpha = 200
            trailPaint.strokeWidth = 6f * density
            canvas.drawPath(gesturePath, trailPaint)
        }

        // Draw long-press variants popup if visible
        if (popupOptions.isNotEmpty() && popupOptionRects.isNotEmpty()) {
            val first = popupOptionRects.first()
            val last = popupOptionRects.last()
            val box = RectF(first.left - 3f * density, first.top - 3f * density, last.right + 3f * density, last.bottom + 3f * density)
            val shadowBox = RectF(box.left, box.top + 3f * density, box.right, box.bottom + 3f * density)
            canvas.drawRoundRect(shadowBox, 10f * density, 10f * density, popupShadowPaint)
            popupPaint.color = theme.toolbarColor
            canvas.drawRoundRect(box, 10f * density, 10f * density, popupPaint)
            borderPaint.color = theme.accentColor
            canvas.drawRoundRect(box, 10f * density, 10f * density, borderPaint)

            popupOptionRects.forEachIndexed { idx, rect ->
                if (idx == popupSelectedIndex) {
                    popupPaint.color = theme.accentColor
                    canvas.drawRoundRect(rect, 7f * density, 7f * density, popupPaint)
                    textPaint.color = contrastColor(theme.accentColor)
                } else {
                    textPaint.color = theme.keyTextColor
                }
                textPaint.textSize = 20f * fontScale * density
                val fm = textPaint.fontMetrics
                canvas.drawText(
                    popupOptions[idx],
                    rect.centerX(),
                    rect.centerY() - (fm.ascent + fm.descent) / 2f,
                    textPaint
                )
            }
        } else if (showPopupPreview) {
            // Draw single-key floating preview popup
            val preview = activePreviewKey
            if (preview != null && preview.spec.type == KeyType.CHAR && preview.rect.top > 20f * density) {
                val pW = preview.rect.width() * 1.25f
                val pH = 48f * density
                val left = (preview.rect.centerX() - pW / 2f).coerceIn(2f * density, (width - pW - 2f * density).coerceAtLeast(2f * density))
                val top = (preview.rect.top - pH - 6f * density).coerceAtLeast(2f * density)
                val rect = RectF(left, top, left + pW, top + pH)
                val sRect = RectF(rect.left, rect.top + 3f * density, rect.right, rect.bottom + 3f * density)
                canvas.drawRoundRect(sRect, 10f * density, 10f * density, popupShadowPaint)
                popupPaint.color = theme.keyPressedColor
                canvas.drawRoundRect(rect, 10f * density, 10f * density, popupPaint)
                boldTextPaint.textSize = 26f * fontScale * density
                boldTextPaint.color = contrastColor(theme.keyPressedColor)
                val fm = boldTextPaint.fontMetrics
                canvas.drawText(
                    preview.spec.label,
                    rect.centerX(),
                    rect.centerY() - (fm.ascent + fm.descent) / 2f,
                    boldTextPaint
                )
            }
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val actionIndex = event.actionIndex
        val pointerId = event.getPointerId(actionIndex)

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                val x = event.getX(actionIndex)
                val y = event.getY(actionIndex)
                val rk = findKey(x, y) ?: return true

                activePointerKeys[pointerId] = rk
                activePreviewKey = if (rk.spec.type == KeyType.CHAR) rk else null
                listener?.onKeyTouchFeedback(rk.spec)

                when (rk.spec.type) {
                    KeyType.BACKSPACE -> {
                        listener?.onKeyPressed(rk.spec)
                        backspaceRepeating = true
                        handler.removeCallbacks(backspaceRunnable)
                        handler.postDelayed(backspaceRunnable, 380L)
                    }
                    KeyType.SPACE -> {
                        spacePointerId = pointerId
                        spaceDownX = x
                        spaceLastStepX = x
                        spaceDidSlide = false
                    }
                    KeyType.CHAR -> {
                        if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                            longPressPointerId = pointerId
                            longPressTarget = rk
                            handler.removeCallbacks(longPressRunnable)
                            if (rk.spec.popupChars.isNotEmpty()) {
                                handler.postDelayed(longPressRunnable, 380L)
                            }
                            if (gestureTypingEnabled) {
                                gesturePointerId = pointerId
                                gestureStartX = x
                                gestureStartY = y
                                gesturePath.reset()
                                gesturePath.moveTo(x, y)
                                gestureChars.clear()
                                gestureChars.append(rk.spec.output)
                                gestureActive = false
                            }
                        }
                    }
                    else -> Unit
                }
                invalidate()
            }

            MotionEvent.ACTION_MOVE -> {
                for (i in 0 until event.pointerCount) {
                    val pid = event.getPointerId(i)
                    val x = event.getX(i)
                    val y = event.getY(i)

                    // Popup option drag selection
                    if (popupOptions.isNotEmpty() && pid == longPressPointerId) {
                        var closest = 0
                        var bestDist = Float.MAX_VALUE
                        popupOptionRects.forEachIndexed { idx, rect ->
                            val d = abs(x - rect.centerX())
                            if (d < bestDist) {
                                bestDist = d
                                closest = idx
                            }
                        }
                        if (closest != popupSelectedIndex) {
                            popupSelectedIndex = closest
                            invalidate()
                        }
                        continue
                    }

                    // Spacebar cursor slide
                    if (pid == spacePointerId) {
                        val stepPx = 18f * density
                        val dxTotal = x - spaceDownX
                        if (abs(dxTotal) > 12f * density) {
                            spaceDidSlide = true
                        }
                        val dxStep = x - spaceLastStepX
                        if (abs(dxStep) >= stepPx) {
                            val steps = (dxStep / stepPx).toInt()
                            listener?.onSpaceCursorMove(steps)
                            spaceLastStepX += steps * stepPx
                        }
                        continue
                    }

                    // Gesture swipe typing detection
                    if (gestureTypingEnabled && pid == gesturePointerId && popupOptions.isEmpty()) {
                        val dist = abs(x - gestureStartX) + abs(y - gestureStartY)
                        if (dist > 34f * density) {
                            gestureActive = true
                            handler.removeCallbacks(longPressRunnable)
                            activePreviewKey = null
                            gesturePath.lineTo(x, y)
                            val over = findKey(x, y)
                            if (over != null && over.spec.type == KeyType.CHAR) {
                                val ch = over.spec.output
                                if (ch.length == 1 && (gestureChars.isEmpty() || gestureChars.last().toString() != ch)) {
                                    gestureChars.append(ch)
                                }
                            }
                            invalidate()
                        }
                    }
                }
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                val rk = activePointerKeys.remove(pointerId)
                handler.removeCallbacks(longPressRunnable)

                if (pointerId == longPressPointerId && popupOptions.isNotEmpty()) {
                    val chosen = popupOptions.getOrNull(popupSelectedIndex)
                    popupOptions = emptyList()
                    popupOptionRects.clear()
                    longPressPointerId = -1
                    longPressTarget = null
                    activePreviewKey = null
                    if (chosen != null) {
                        listener?.onKeyTextSelected(chosen)
                    }
                    invalidate()
                    return true
                }

                if (pointerId == gesturePointerId && gestureActive) {
                    val swiped = gestureChars.toString()
                    gestureActive = false
                    gesturePath.reset()
                    gesturePointerId = -1
                    activePreviewKey = null
                    if (swiped.length >= 2) {
                        listener?.onGestureWord(swiped)
                    }
                    invalidate()
                    return true
                }
                if (pointerId == gesturePointerId) {
                    gesturePointerId = -1
                    gestureActive = false
                    gesturePath.reset()
                }

                if (rk != null) {
                    when (rk.spec.type) {
                        KeyType.BACKSPACE -> {
                            backspaceRepeating = false
                            handler.removeCallbacks(backspaceRunnable)
                        }
                        KeyType.SPACE -> {
                            if (pointerId == spacePointerId) {
                                if (!spaceDidSlide) {
                                    listener?.onKeyPressed(rk.spec)
                                }
                                spacePointerId = -1
                                spaceDidSlide = false
                            }
                        }
                        else -> listener?.onKeyPressed(rk.spec)
                    }
                }

                if (activePointerKeys.isEmpty()) {
                    activePreviewKey = null
                }
                invalidate()
            }

            MotionEvent.ACTION_CANCEL -> {
                activePointerKeys.clear()
                activePreviewKey = null
                backspaceRepeating = false
                gestureActive = false
                gesturePath.reset()
                popupOptions = emptyList()
                popupOptionRects.clear()
                handler.removeCallbacks(backspaceRunnable)
                handler.removeCallbacks(longPressRunnable)
                invalidate()
            }
        }
        return true
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        handler.removeCallbacks(backspaceRunnable)
        handler.removeCallbacks(longPressRunnable)
    }

    private fun contrastColor(bg: Int): Int {
        val luminance = (0.299 * Color.red(bg) + 0.587 * Color.green(bg) + 0.114 * Color.blue(bg)) / 255.0
        return if (luminance > 0.62) Color.parseColor("#0F172A") else Color.WHITE
    }
}
