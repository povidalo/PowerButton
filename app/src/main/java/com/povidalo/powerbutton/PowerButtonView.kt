package com.povidalo.powerbutton

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.animation.DecelerateInterpolator

class PowerButtonView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val accent = Color.parseColor("#5B8CFF")
    private val glyphColor = Color.parseColor("#A9C4FF")
    private val ringColor = Color.parseColor("#26324A")

    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val discPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val glyphPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val arcBounds = RectF()

    private var glowShader: RadialGradient? = null
    private var discShader: LinearGradient? = null
    private var highlightShader: RadialGradient? = null

    init {
        isClickable = true
        isFocusable = true
        contentDescription = context.getString(R.string.lock_screen)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> animateScale(0.94f)
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> animateScale(1f)
        }
        return super.onTouchEvent(event)
    }

    override fun performClick(): Boolean {
        performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
        return super.performClick()
    }

    private fun animateScale(target: Float) {
        animate().cancel()
        animate()
            .scaleX(target)
            .scaleY(target)
            .setDuration(120)
            .setInterpolator(DecelerateInterpolator())
            .start()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val cx = w / 2f
        val cy = h / 2f
        val size = minOf(w, h).toFloat()
        val discRadius = size * 0.405f
        glowShader = RadialGradient(
            cx, cy, size * 0.52f,
            intArrayOf(
                withAlpha(accent, 70),
                withAlpha(accent, 22),
                Color.TRANSPARENT
            ),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        discShader = LinearGradient(
            cx, cy - discRadius, cx, cy + discRadius,
            Color.parseColor("#1D2738"), Color.parseColor("#090D14"),
            Shader.TileMode.CLAMP
        )
        highlightShader = RadialGradient(
            cx - discRadius * 0.35f, cy - discRadius * 0.45f, discRadius * 0.9f,
            intArrayOf(Color.parseColor("#1FFFFFFF"), Color.TRANSPARENT),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val size = minOf(width, height).toFloat()
        val discRadius = size * 0.405f

        glowShader?.let {
            glowPaint.shader = it
            canvas.drawCircle(cx, cy, size * 0.52f, glowPaint)
            glowPaint.shader = null
        }

        discShader?.let {
            discPaint.shader = it
            canvas.drawCircle(cx, cy, discRadius, discPaint)
            discPaint.shader = null
        }

        highlightShader?.let {
            highlightPaint.shader = it
            canvas.drawCircle(cx, cy, discRadius, highlightPaint)
            highlightPaint.shader = null
        }

        ringPaint.color = ringColor
        ringPaint.strokeWidth = dp(1.6f)
        canvas.drawCircle(cx, cy, discRadius, ringPaint)

        ringPaint.color = withAlpha(accent, 90)
        ringPaint.strokeWidth = dp(1.2f)
        canvas.drawCircle(cx, cy, discRadius * 0.9f, ringPaint)

        val glyphRadius = size * 0.115f
        glyphPaint.color = glyphColor
        glyphPaint.strokeWidth = dp(3.4f)
        arcBounds.set(
            cx - glyphRadius, cy - glyphRadius,
            cx + glyphRadius, cy + glyphRadius
        )
        canvas.drawArc(arcBounds, 302f, 296f, false, glyphPaint)
        canvas.drawLine(
            cx, cy - glyphRadius * 1.55f,
            cx, cy - glyphRadius * 0.55f,
            glyphPaint
        )
    }

    private fun dp(value: Float): Float = value * resources.displayMetrics.density

    private fun withAlpha(color: Int, alpha: Int): Int =
        Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))
}
