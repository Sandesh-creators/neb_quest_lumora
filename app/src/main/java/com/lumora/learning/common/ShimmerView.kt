package com.lumora.learning.common

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View

/**
 * Simple skeleton shimmer placeholder: rounded tonal block with a moving highlight sweep.
 * The sweep animates only when motion is allowed; reduced motion shows a calm static block.
 */
class ShimmerView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFEFEFE9.toInt() }
    private val hiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x55FFFFFF }
    private val rect = RectF()
    private var sweep = 0f
    private var anim: android.animation.ValueAnimator? = null
    private val radius = 14f * resources.displayMetrics.density

    fun setColors(base: Int, highlight: Int) {
        basePaint.color = base
        hiPaint.color = highlight
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        rect.set(0f, 0f, width.toFloat(), height.toFloat())
        canvas.drawRoundRect(rect, radius, radius, basePaint)
        if (!LumoraMotion.reduced(context) && width > 0) {
            val bandW = width * 0.35f
            val x = -bandW + (width + bandW) * sweep
            canvas.save()
            canvas.clipRect(rect)
            val r = RectF(x, 0f, x + bandW, height.toFloat())
            canvas.drawRect(r, hiPaint)
            canvas.restore()
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (!LumoraMotion.reduced(context)) {
            anim?.cancel()
            anim = android.animation.ValueAnimator.ofFloat(0f, 1f).apply {
                duration = LumoraMotion.SHIMMER
                repeatCount = android.animation.ValueAnimator.INFINITE
                addUpdateListener {
                    sweep = it.animatedValue as Float
                    invalidate()
                }
                start()
            }
        }
    }

    override fun onDetachedFromWindow() {
        anim?.cancel()
        anim = null
        super.onDetachedFromWindow()
    }

    companion object {
        fun skeleton(ctx: Context, heightDp: Int = 88): ShimmerView = ShimmerView(ctx).apply {
            layoutParams = android.view.ViewGroup.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                (heightDp * ctx.resources.displayMetrics.density).toInt()
            )
            setColors(0xFFEFEFE9.toInt(), 0x55FFFFFF)
        }

        fun swap(skeleton: View, content: View, durationMs: Long = 200) {
            if (skeleton.visibility != View.VISIBLE) {
                skeleton.visibility = View.GONE
                content.visibility = View.VISIBLE
                content.alpha = 1f
                return
            }
            LumoraMotion.crossFade(skeleton, content, durationMs)
        }
    }
}

/** Cross-fades skeleton and real content in 200ms; reduced motion snaps. */
object SkeletonSwapper {
    fun swap(skeleton: View, content: View) {
        LumoraMotion.crossFade(skeleton, content, 200)
    }
}

/** Shared skeleton helpers: rounded shimmer blocks + 200ms cross-fade swap. */
object Shimmers {
    fun skeleton(ctx: Context, heightDp: Int = 88): ShimmerView =
        ShimmerView.skeleton(ctx, heightDp)

    fun swap(skeleton: View, content: View, durationMs: Long = 200) {
        if (skeleton.visibility != View.VISIBLE) {
            skeleton.visibility = View.GONE
            content.visibility = View.VISIBLE
            content.alpha = 1f
            return
        }
        LumoraMotion.crossFade(skeleton, content, durationMs)
    }
}
