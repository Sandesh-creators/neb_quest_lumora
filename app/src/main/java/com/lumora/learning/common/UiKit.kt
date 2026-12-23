package com.lumora.learning.common

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat
import com.lumora.learning.PreferencesManager
import com.lumora.learning.R

/** Helpers for building Lumora-styled, accessible dynamic views (>=48dp touch targets). */
object UiKit {
    fun dp(ctx: Context, value: Int): Int = (value * ctx.resources.displayMetrics.density).toInt()

    fun color(ctx: Context, attrRes: Int): Int {
        val tv = TypedValue()
        return if (ctx.theme.resolveAttribute(attrRes, tv, true)) {
            if (tv.resourceId != 0) androidx.core.content.ContextCompat.getColor(ctx, tv.resourceId)
            else tv.data
        } else Color.GRAY
    }

    fun ink(ctx: Context): Int =
        if (PreferencesManager.isHighContrast()) Color.WHITE else color(ctx, R.attr.lumoraInk)

    fun inkSecondary(ctx: Context): Int =
        if (PreferencesManager.isHighContrast()) Color.parseColor("#EDEDED") else color(ctx, R.attr.lumoraInkSecondary)

    fun primary(ctx: Context): Int = color(ctx, R.attr.lumoraPrimary)
    fun onPrimary(ctx: Context): Int = color(ctx, R.attr.lumoraOnPrimary)
    fun primaryContainer(ctx: Context): Int = color(ctx, R.attr.lumoraPrimaryContainer)
    fun onPrimaryContainer(ctx: Context): Int = color(ctx, R.attr.lumoraOnPrimaryContainer)
    fun canvas(ctx: Context): Int = color(ctx, R.attr.lumoraCanvas)
    fun cardBgColor(ctx: Context): Int = color(ctx, R.attr.lumoraCard)
    fun tonal(ctx: Context): Int = color(ctx, R.attr.lumoraTonal)
    fun hairline(ctx: Context): Int = color(ctx, R.attr.lumoraHairline)
    fun accent(ctx: Context): Int = if (PreferencesManager.isHighContrast()) Color.parseColor("#FFE600") else color(ctx, R.attr.lumoraAccent)

    fun success(ctx: Context): Int = if (PreferencesManager.isHighContrast()) Color.parseColor("#7CFFB2") else androidx.core.content.ContextCompat.getColor(ctx, R.color.success)
    fun warning(ctx: Context): Int = if (PreferencesManager.isHighContrast()) Color.parseColor("#FFE600") else androidx.core.content.ContextCompat.getColor(ctx, R.color.warning)
    fun danger(ctx: Context): Int = if (PreferencesManager.isHighContrast()) Color.parseColor("#FF8A8A") else androidx.core.content.ContextCompat.getColor(ctx, R.color.danger)

    /** 0 = Student (Calm Explorer), 1 = Teacher (Focused Studio), 2 = Supervisor (Command Console). */
    fun roleStyle(ctx: Context): Int {
        val tv = TypedValue()
        return if (ctx.theme.resolveAttribute(R.attr.lumoraRoleStyle, tv, true)) tv.data else 0
    }

    fun cardBgRes(ctx: Context): Int = when {
        PreferencesManager.isHighContrast() -> R.drawable.bg_hc_card_dark
        roleStyle(ctx) == 1 -> R.drawable.bg_card_teacher
        roleStyle(ctx) == 2 -> R.drawable.bg_card_supervisor
        else -> R.drawable.bg_card
    }

    fun tonalBgRes(ctx: Context): Int = when {
        PreferencesManager.isHighContrast() -> R.drawable.bg_hc_card_dark
        roleStyle(ctx) == 1 -> R.drawable.bg_card_teacher_tonal
        roleStyle(ctx) == 2 -> R.drawable.bg_card_supervisor_tonal
        else -> R.drawable.bg_card_tonal
    }

    fun outlinedBgRes(ctx: Context): Int = when {
        PreferencesManager.isHighContrast() -> R.drawable.bg_hc_card_dark
        roleStyle(ctx) == 1 -> R.drawable.bg_card_teacher_outlined
        roleStyle(ctx) == 2 -> R.drawable.bg_card_supervisor_outlined
        else -> R.drawable.bg_card_outlined
    }

    fun subjectColor(ctx: Context, name: String): Int {
        val res = when (name.lowercase()) {
            "physics" -> R.color.physics
            "mathematics", "math", "maths" -> R.color.mathematics
            "chemistry" -> R.color.chemistry
            "biology" -> R.color.biology
            else -> null
        }
        return if (res != null) androidx.core.content.ContextCompat.getColor(ctx, res)
        else try { Color.parseColor("#5B6AF0") } catch (_: Exception) { Color.parseColor("#5B6AF0") }
    }

    fun subjectTint(ctx: Context, name: String): Int {
        val res = when (name.lowercase()) {
            "physics" -> R.color.tint_physics
            "mathematics", "math", "maths" -> R.color.tint_mathematics
            "chemistry" -> R.color.tint_chemistry
            "biology" -> R.color.tint_biology
            else -> null
        }
        return if (res != null) androidx.core.content.ContextCompat.getColor(ctx, res) else tonal(ctx)
    }

    fun subjectIcon(name: String): Int = when (name.lowercase()) {
        "physics" -> R.drawable.ic_subject_physics
        "mathematics", "math", "maths" -> R.drawable.ic_subject_math
        "chemistry" -> R.drawable.ic_subject_chemistry
        "biology" -> R.drawable.ic_subject_biology
        else -> R.drawable.ic_subjects
    }

    fun card(ctx: Context, orientation: Int = LinearLayout.VERTICAL): LinearLayout {
        val style = roleStyle(ctx)
        val pad = when (style) { 1 -> 15; 2 -> 12; else -> 18 }
        val gap = when (style) { 1 -> 10; 2 -> 8; else -> 14 }
        val ll = LinearLayout(ctx)
        ll.orientation = orientation
        ll.setBackgroundResource(cardBgRes(ctx))
        ll.setPadding(dp(ctx, pad), dp(ctx, pad), dp(ctx, pad), dp(ctx, pad))
        ll.layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(ctx, gap) }
        return ll
    }

    fun tonalCard(ctx: Context, orientation: Int = LinearLayout.VERTICAL): LinearLayout {
        val style = roleStyle(ctx)
        val pad = when (style) { 1 -> 15; 2 -> 12; else -> 16 }
        val gap = when (style) { 1 -> 10; 2 -> 8; else -> 12 }
        val ll = LinearLayout(ctx)
        ll.orientation = orientation
        ll.setBackgroundResource(tonalBgRes(ctx))
        ll.setPadding(dp(ctx, pad), dp(ctx, pad - 1), dp(ctx, pad), dp(ctx, pad - 1))
        ll.layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(ctx, gap) }
        return ll
    }

    fun text(
        ctx: Context,
        text: String,
        sizeSp: Float = 15f,
        bold: Boolean = false,
        color: Int = ink(ctx)
    ): TextView {
        val tv = TextView(ctx)
        tv.text = text
        tv.textSize = sizeSp
        tv.setTextColor(color)
        applyBaseFont(ctx, tv, bold)
        tv.setLineSpacing(dp(ctx, 2).toFloat(), 1f)
        if (sizeSp <= 15f) {
            tv.maxWidth = dp(ctx, 640)
        }
        // Apply current user accessibility preferences so dynamically added views match.
        AccessibilityStyler.applyToView(ctx, tv)
        return tv
    }

    fun applyBaseFont(ctx: Context, tv: TextView, bold: Boolean) {
        val fontRes = if (bold) R.font.lexend_semibold else R.font.lexend_regular
        try {
            val tf = ResourcesCompat.getFont(ctx, fontRes)
            tv.setTypeface(tf, if (bold) Typeface.BOLD else Typeface.NORMAL)
        } catch (_: Exception) {
            tv.setTypeface(null, if (bold) Typeface.BOLD else Typeface.NORMAL)
        }
    }

    fun primaryButton(ctx: Context, label: String): Button {
        val b = Button(ctx)
        b.text = label
        b.textSize = 15f
        b.setTextColor(onPrimary(ctx))
        b.setBackgroundResource(if (PreferencesManager.isHighContrast()) R.drawable.bg_hc_button_dark else R.drawable.btn_primary)
        b.minHeight = dp(ctx, 48)
        b.setPadding(dp(ctx, 20), dp(ctx, 12), dp(ctx, 20), dp(ctx, 12))
        b.isAllCaps = false
        b.stateListAnimator = null
        b.gravity = Gravity.CENTER
        applyBaseFont(ctx, b, true)
        AccessibilityStyler.applyToView(ctx, b)
        LumoraMotion.bindPressScale(b)
        return b
    }

    fun outlineButton(ctx: Context, label: String): Button {
        val b = Button(ctx)
        b.text = label
        b.textSize = 14f
        b.setTextColor(if (PreferencesManager.isHighContrast()) UiKit.ink(ctx) else primary(ctx))
        b.setBackgroundResource(if (PreferencesManager.isHighContrast()) R.drawable.bg_hc_card_dark else R.drawable.btn_outline)
        b.minHeight = dp(ctx, 48)
        b.setPadding(dp(ctx, 18), dp(ctx, 12), dp(ctx, 18), dp(ctx, 12))
        b.isAllCaps = false
        b.stateListAnimator = null
        b.gravity = Gravity.CENTER
        applyBaseFont(ctx, b, true)
        AccessibilityStyler.applyToView(ctx, b)
        LumoraMotion.bindPressScale(b)
        return b
    }

    fun tonalButton(ctx: Context, label: String): Button {
        val b = Button(ctx)
        b.text = label
        b.textSize = 14f
        b.setTextColor(onPrimaryContainer(ctx))
        b.setBackgroundResource(if (PreferencesManager.isHighContrast()) R.drawable.bg_hc_card_dark else R.drawable.btn_tonal)
        b.minHeight = dp(ctx, 48)
        b.setPadding(dp(ctx, 18), dp(ctx, 12), dp(ctx, 18), dp(ctx, 12))
        b.isAllCaps = false
        b.stateListAnimator = null
        b.gravity = Gravity.CENTER
        applyBaseFont(ctx, b, true)
        AccessibilityStyler.applyToView(ctx, b)
        LumoraMotion.bindPressScale(b)
        return b
    }

    fun smallButton(ctx: Context, label: String, primary: Boolean = true): Button {
        val b = if (primary) primaryButton(ctx, label) else outlineButton(ctx, label)
        b.textSize = 13f
        b.minHeight = dp(ctx, 48)
        b.minWidth = 0
        b.setPadding(dp(ctx, 14), dp(ctx, 10), dp(ctx, 14), dp(ctx, 10))
        val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        lp.marginEnd = dp(ctx, 6)
        b.layoutParams = lp
        return b
    }

    fun space(ctx: Context, heightDp: Int): View {
        val v = View(ctx)
        v.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(ctx, heightDp))
        return v
    }

    fun emptyText(ctx: Context, msg: String): TextView {
        val tv = text(ctx, msg, 13f, false, inkSecondary(ctx))
        tv.setPadding(dp(ctx, 4), dp(ctx, 4), dp(ctx, 4), dp(ctx, 12))
        return tv
    }

    fun emptyState(ctx: Context, iconRes: Int, title: String, body: String): LinearLayout {
        val wrapper = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundResource(tonalBgRes(ctx))
            setPadding(dp(ctx, 24), dp(ctx, 28), dp(ctx, 24), dp(ctx, 28))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(ctx, 12) }
        }
        val icon = ImageView(ctx).apply {
            setImageResource(iconRes)
            imageTintList = android.content.res.ColorStateList.valueOf(primary(ctx))
            layoutParams = LinearLayout.LayoutParams(dp(ctx, 40), dp(ctx, 40))
        }
        wrapper.addView(icon)
        wrapper.addView(space(ctx, 12))
        val t = text(ctx, title, 16f, true, ink(ctx)).apply { gravity = Gravity.CENTER }
        wrapper.addView(t)
        if (body.isNotBlank()) {
            wrapper.addView(space(ctx, 6))
            val b = text(ctx, body, 13f, false, inkSecondary(ctx)).apply { gravity = Gravity.CENTER }
            wrapper.addView(b)
        }
        return wrapper
    }

    fun row(ctx: Context): LinearLayout {
        val ll = LinearLayout(ctx)
        ll.orientation = LinearLayout.HORIZONTAL
        ll.gravity = Gravity.CENTER_VERTICAL
        return ll
    }

    fun icon(ctx: Context, res: Int, sizeDp: Int = 24, tint: Int = ink(ctx)): ImageView {
        val iv = ImageView(ctx)
        iv.setImageResource(res)
        iv.imageTintList = android.content.res.ColorStateList.valueOf(tint)
        iv.layoutParams = LinearLayout.LayoutParams(dp(ctx, sizeDp), dp(ctx, sizeDp))
        iv.contentDescription = ""
        return iv
    }

    fun iconButton(ctx: Context, res: Int, description: String, tint: Int = ink(ctx)): ImageView {
        val iv = icon(ctx, res, 24, tint)
        iv.layoutParams = LinearLayout.LayoutParams(dp(ctx, 48), dp(ctx, 48))
        iv.setPadding(dp(ctx, 12), dp(ctx, 12), dp(ctx, 12), dp(ctx, 12))
        iv.contentDescription = description
        iv.isClickable = true
        iv.isFocusable = true
        iv.setBackgroundResource(android.R.color.transparent)
        LumoraMotion.bindPressScale(iv, 0.94f)
        return iv
    }

    /** Small rounded status/category chip. */
    fun chip(ctx: Context, label: String, bgColor: Int, textColor: Int): TextView {
        val tv = TextView(ctx)
        tv.text = label
        tv.textSize = 12f
        tv.setTextColor(textColor)
        tv.setPadding(dp(ctx, 12), dp(ctx, 6), dp(ctx, 12), dp(ctx, 6))
        val bg = GradientDrawable()
        bg.shape = GradientDrawable.RECTANGLE
        bg.cornerRadius = dp(ctx, 28).toFloat()
        bg.setColor(bgColor)
        tv.background = bg
        tv.gravity = Gravity.CENTER
        tv.minHeight = dp(ctx, 28)
        applyBaseFont(ctx, tv, true)
        AccessibilityStyler.applyToView(ctx, tv)
        return tv
    }

    fun pill(ctx: Context, label: String, selected: Boolean, activeColor: Int = primary(ctx)): TextView {
        val tv = TextView(ctx)
        tv.text = label
        tv.textSize = 13f
        tv.minHeight = dp(ctx, 48)
        tv.gravity = Gravity.CENTER
        tv.setPadding(dp(ctx, 18), dp(ctx, 10), dp(ctx, 18), dp(ctx, 10))
        tv.isClickable = true
        tv.isFocusable = true
        if (selected) {
            tv.setTextColor(onPrimary(ctx))
            tv.setBackgroundResource(if (PreferencesManager.isHighContrast()) R.drawable.bg_hc_button_dark else R.drawable.subject_tab_selected)
        } else {
            tv.setTextColor(ink(ctx))
            tv.setBackgroundResource(R.drawable.subject_tab_unselected)
        }
        applyBaseFont(ctx, tv, selected)
        AccessibilityStyler.applyToView(ctx, tv)
        LumoraMotion.bindPressScale(tv)
        return tv
    }

    fun progressBar(ctx: Context, max: Int = 100, value: Int = 0, tint: Int = primary(ctx)): ProgressBar {
        val pb = ProgressBar(ctx, null, android.R.attr.progressBarStyleHorizontal)
        pb.max = max
        pb.progress = value
        pb.progressTintList = android.content.res.ColorStateList.valueOf(tint)
        pb.progressBackgroundTintList = android.content.res.ColorStateList.valueOf(tonal(ctx))
        pb.progressTintMode = android.graphics.PorterDuff.Mode.SRC_IN
        pb.progressBackgroundTintMode = android.graphics.PorterDuff.Mode.SRC_IN
        return pb
    }

    fun divider(ctx: Context): View {
        return View(ctx).apply {
            setBackgroundColor(hairline(ctx))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(ctx, 1)).apply {
                topMargin = dp(ctx, 4); bottomMargin = dp(ctx, 8)
            }
        }
    }

    fun minorLabel(ctx: Context, label: String): TextView =
        text(ctx, label.uppercase(), 12f, true, inkSecondary(ctx)).apply {
            letterSpacing = 0.06f
        }
}
