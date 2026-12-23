package com.lumora.learning.common

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Path
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.animation.AnimationUtils
import android.view.animation.Interpolator
import android.view.animation.LinearInterpolator
import android.view.animation.OvershootInterpolator
import android.view.animation.PathInterpolator
import android.widget.ProgressBar
import android.widget.TextView
import com.lumora.learning.PreferencesManager
import com.lumora.learning.R
import kotlin.math.roundToInt

/**
 * Lumora motion tokens and helpers.
 * All animations are gated by the global Reduced Motion preference -> 0ms snaps,
 * zero infinite loops and zero spring/overshoot.
 */
object LumoraMotion {
    const val MICRO = 140L
    const val STANDARD = 240L
    const val EMPHASIZED = 380L
    const val STAGGER = 45L
    const val STAGGER_CAP = 6
    const val SHIMMER = 1100L
    const val PROGRESS = 500L
    const val THEME_FADE = 220L
    const val PRESS = 110L

    private const val TAG_LOOP_ANIM = "lumora_loop_anim"
    private const val TAG_PRESS_BOUND = "lumora_press_bound"

    fun reduced(context: Context? = null): Boolean = try {
        if (!isPrefsReady()) {
            // PreferencesManager.init is always called in BaseActivity.onCreate
            false
        } else PreferencesManager.isReducedMotion()
    } catch (_: Exception) { false }

    private fun isPrefsReady(): Boolean = try { PreferencesManager.isReducedMotion(); true } catch (_: Exception) { false }

    fun entrance(): Interpolator = PathInterpolator(0.2f, 0f, 0f, 1f)
    fun overshoot(): Interpolator = OvershootInterpolator(1.2f)
    fun exit(): Interpolator = LinearInterpolator()

    fun duration(base: Long, ctx: Context? = null): Long = if (reduced(ctx)) 0L else base

    /** Tactile press scale 0.97 over 110ms; safe in reduced motion (no-op). */
    fun bindPressScale(view: View, scale: Float = 0.97f) {
        if (view.getTag(R.id.tag_press_bound) == true) return
        view.setTag(R.id.tag_press_bound, true)
        view.isClickable = true
        view.setOnTouchListener { v, event ->
            if (reduced(v.context)) return@setOnTouchListener false
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> if (v.isEnabled) {
                    v.animate().cancel()
                    v.animate().scaleX(scale).scaleY(scale).setDuration(PRESS).setInterpolator(entrance()).start()
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.animate().cancel()
                    v.animate().scaleX(1f).scaleY(1f).setDuration(PRESS).setInterpolator(overshoot()).start()
                }
            }
            false
        }
    }

    /** Staggered fade + 18dp slide-up entrance, 45ms stagger capped at 6. */
    fun entranceView(view: View, index: Int = 0) {
        if (reduced(view.context)) {
            view.alpha = 1f
            view.translationY = 0f
            return
        }
        val delay = index.coerceAtMost(STAGGER_CAP) * STAGGER
        view.alpha = 0f
        view.translationY = 18f * view.resources.displayMetrics.density
        view.animate()
            .alpha(1f)
            .translationY(0f)
            .setStartDelay(delay)
            .setDuration(STANDARD)
            .setInterpolator(entrance())
            .start()
    }

    fun staggerChildren(container: ViewGroup, startDelay: Long = 0L) {
        val cap = STAGGER_CAP
        for (i in 0 until minOf(container.childCount, cap)) {
            val child = container.getChildAt(i)
            if (reduced(container.context)) {
                child.alpha = 1f; child.translationY = 0f
            } else {
                val delay = startDelay + i * STAGGER
                child.alpha = 0f
                child.translationY = 18f * container.resources.displayMetrics.density
                child.animate().alpha(1f).translationY(0f)
                    .setStartDelay(delay).setDuration(STANDARD).setInterpolator(entrance()).start()
            }
        }
    }

    /** Animated count-up for streaks/points. */
    fun countUp(tv: TextView, from: Int, to: Int, durationMs: Long = PROGRESS, suffix: String = "") {
        if (from == to || reduced(tv.context)) {
            tv.text = "$to$suffix"
            return
        }
        val anim = ValueAnimator.ofInt(from, to)
        anim.duration = durationMs
        anim.interpolator = entrance()
        anim.addUpdateListener { tv.text = "${it.animatedValue as Int}$suffix" }
        anim.start()
    }

    fun animateProgress(bar: ProgressBar, target: Int, durationMs: Long = PROGRESS) {
        if (reduced(bar.context)) {
            bar.progress = target
            return
        }
        val anim = ValueAnimator.ofInt(bar.progress, target)
        anim.duration = durationMs
        anim.interpolator = entrance()
        anim.addUpdateListener { bar.progress = it.animatedValue as Int }
        anim.start()
    }

    /** One-shot pop: 1.0 -> 1.12 -> 1.0 for badges / checkmarks. */
    fun pop(view: View, peak: Float = 1.12f) {
        if (reduced(view.context)) {
            view.scaleX = 1f; view.scaleY = 1f
            return
        }
        view.animate().cancel()
        view.scaleX = 1f; view.scaleY = 1f
        view.animate().scaleX(peak).scaleY(peak).setDuration(EMPHASIZED / 2)
            .setInterpolator(overshoot())
            .setListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    view.animate().scaleX(1f).scaleY(1f).setDuration(EMPHASIZED / 2)
                        .setInterpolator(entrance()).setListener(null).start()
                }
            }).start()
    }

    /** Bottom nav icon bounce 1.0 -> 1.12 -> 1.0. */
    fun bounceIcon(view: View) = pop(view, 1.12f)

    /** Infinite gentle pulse; paused and snapped to resting alpha when reduced motion is on. */
    fun pulse(view: View, minAlpha: Float = 0.55f, maxAlpha: Float = 1f, durationMs: Long = 900L) {
        stopPulse(view)
        if (reduced(view.context)) {
            view.alpha = maxAlpha
            return
        }
        val anim = ObjectAnimator.ofFloat(view, View.ALPHA, maxAlpha, minAlpha, maxAlpha)
        anim.duration = durationMs
        anim.repeatCount = ValueAnimator.INFINITE
        anim.repeatMode = ValueAnimator.RESTART
        anim.interpolator = entrance()
        view.setTag(R.id.tag_loop_anim, anim)
        anim.start()
    }

    fun stopPulse(view: View) {
        val anim = view.getTag(R.id.tag_loop_anim) as? ValueAnimator
        if (anim != null && anim.isStarted) {
            anim.cancel()
        }
        view.alpha = 1f
    }

    /** Shimmer pulse for skeletons. Uses alpha cycling to stay lightweight. */
    fun startShimmer(view: View) {
        if (reduced(view.context)) {
            view.alpha = 0.85f
            return
        }
        val anim = ObjectAnimator.ofFloat(view, View.ALPHA, 0.45f, 0.95f, 0.45f)
        anim.duration = SHIMMER
        anim.repeatCount = ValueAnimator.INFINITE
        anim.interpolator = LinearInterpolator()
        view.setTag(R.id.tag_loop_anim, anim)
        anim.start()
    }

    fun stopShimmer(view: View) {
        (view.getTag(R.id.tag_loop_anim) as? ValueAnimator)?.cancel()
        view.alpha = 1f
    }

    /** Cross-fade content swap (200ms default). */
    fun crossFade(outView: View, inView: View, durationMs: Long = 200L, onEnd: (() -> Unit)? = null) {
        if (reduced(inView.context)) {
            outView.visibility = View.GONE
            inView.visibility = View.VISIBLE
            inView.alpha = 1f
            onEnd?.invoke()
            return
        }
        inView.visibility = View.VISIBLE
        inView.alpha = 0f
        outView.animate().alpha(0f).setDuration(durationMs / 2).setInterpolator(exit())
            .withEndAction {
                outView.visibility = View.GONE
                outView.alpha = 1f
                inView.animate().alpha(1f).setDuration(durationMs / 2)
                    .setInterpolator(entrance())
                    .withEndAction { onEnd?.invoke() }.start()
            }.start()
    }

    /** Slide a view in from bottom (sheets / sticky bars). */
    fun slideUpIn(view: View, distanceDp: Int = 24, durationMs: Long = STANDARD) {
        view.visibility = View.VISIBLE
        if (reduced(view.context)) {
            view.translationY = 0f; view.alpha = 1f
            return
        }
        view.translationY = distanceDp * view.resources.displayMetrics.density
        view.alpha = 0f
        view.animate().translationY(0f).alpha(1f).setDuration(durationMs)
            .setInterpolator(entrance()).start()
    }

    fun slideDownOut(view: View, distanceDp: Int = 24, durationMs: Long = MICRO) {
        if (reduced(view.context)) {
            view.visibility = View.GONE
            return
        }
        view.animate().translationY(distanceDp * view.resources.displayMetrics.density)
            .alpha(0f).setDuration(durationMs).setInterpolator(exit())
            .withEndAction {
                view.visibility = View.GONE
                view.translationY = 0f; view.alpha = 1f
            }.start()
    }

    fun slideInFromTop(view: View, distanceDp: Int = 18) {
        view.visibility = View.VISIBLE
        if (reduced(view.context)) {
            view.translationY = 0f; view.alpha = 1f
            return
        }
        view.translationY = -distanceDp * view.resources.displayMetrics.density
        view.alpha = 0f
        view.animate().translationY(0f).alpha(1f).setDuration(STANDARD)
            .setInterpolator(entrance()).start()
    }

    /** Fade the activity root in for theme changes / screen entrance. */
    fun themeFade(root: View) {
        if (reduced(root.context)) {
            root.alpha = 1f
            return
        }
        root.alpha = 0f
        root.animate().alpha(1f).setDuration(THEME_FADE).setInterpolator(entrance()).start()
    }

    /** Tab/pill indicator slide + width morph. */
    fun slideIndicator(indicator: View, targetLeft: Int, targetWidth: Int, durationMs: Long = STANDARD) {
        val lp = indicator.layoutParams
        if (reduced(indicator.context)) {
            indicator.translationX = targetLeft.toFloat()
            if (lp != null) {
                lp.width = targetWidth
                indicator.layoutParams = lp
            }
            return
        }
        indicator.animate().translationX(targetLeft.toFloat()).setDuration(durationMs)
            .setInterpolator(entrance()).start()
        if (lp != null && lp.width > 0 && lp.width != targetWidth) {
            val anim = ValueAnimator.ofInt(lp.width, targetWidth)
            anim.duration = durationMs
            anim.interpolator = entrance()
            anim.addUpdateListener {
                lp.width = it.animatedValue as Int
                indicator.layoutParams = lp
            }
            anim.start()
        } else if (lp != null) {
            lp.width = targetWidth
            indicator.layoutParams = lp
        }
    }

    /** Run [action] after delay, or immediately if reduced motion. */
    fun postAnimated(view: View, delayMs: Long, action: () -> Unit) {
        if (reduced(view.context)) action() else view.postDelayed(action, delayMs)
    }

    fun fadePageSwap(old: View, new: View) {
        new.visibility = View.VISIBLE
        if (reduced(new.context)) {
            old.visibility = View.GONE; new.alpha = 1f
            return
        }
        new.alpha = 0f
        old.animate().alpha(0f).setDuration(MICRO).withEndAction {
            old.visibility = View.GONE; old.alpha = 1f
            new.animate().alpha(1f).setDuration(STANDARD).setInterpolator(entrance()).start()
        }.start()
    }
}
