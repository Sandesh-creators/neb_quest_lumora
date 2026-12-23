package com.lumora.learning.common

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import android.view.animation.PathInterpolator

/**
 * Lightweight circular progress / mastery ring with animated sweep.
 * Reduced motion snaps instantly to the target value.
 */
class RingView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var progress = 0f // 0..100
    private var strokeDp = 9f
    private var trackColor = 0xFFE4E4DC.toInt()
    private var progressColor = 0xFF5B6AF0.toInt()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val rect = RectF()
    private var anim: ValueAnimator? = null

    fun setRingColors(track: Int, accent: Int) {
        trackColor = track
        progressColor = accent
        invalidate()
    }

    fun setStrokeDp(dp: Float) {
        strokeDp = dp
        invalidate()
    }

    fun getProgress(): Float = progress

    fun setProgress(value: Float, animated: Boolean = true) {
        val target = value.coerceIn(0f, 100f)
        anim?.cancel()
        if (!animated || LumoraMotion.reduced(context)) {
            progress = target
            invalidate()
            return
        }
        val start = progress
        anim = ValueAnimator.ofFloat(start, target).apply {
            duration = LumoraMotion.PROGRESS + 100
            interpolator = PathInterpolator(0.2f, 0f, 0f, 1f)
            addUpdateListener {
                progress = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val density = resources.displayMetrics.density
        val stroke = strokeDp * density
        paint.strokeWidth = stroke
        val pad = stroke / 2f + 2f * density
        rect.set(pad, pad, width - pad, height - pad)
        paint.color = trackColor
        canvas.drawArc(rect, -90f, 360f, false, paint)
        if (progress > 0f) {
            paint.color = progressColor
            canvas.drawArc(rect, -90f, 360f * (progress / 100f), false, paint)
        }
    }

    override fun onDetachedFromWindow() {
        anim?.cancel()
        super.onDetachedFromWindow()
    }
}
