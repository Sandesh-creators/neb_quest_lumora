package com.lumora.learning.common

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.lumora.learning.R

/** Small helpers for building clean, accessible dynamic views with >=48dp touch targets. */
object UiKit {
    fun dp(ctx: Context, value: Int): Int = (value * ctx.resources.displayMetrics.density).toInt()

    fun card(ctx: Context, orientation: Int = LinearLayout.VERTICAL): LinearLayout {
        val ll = LinearLayout(ctx)
        ll.orientation = orientation
        ll.setBackgroundColor(ctx.resources.getColor(R.color.card_bg_light, ctx.theme))
        ll.setPadding(dp(ctx, 16), dp(ctx, 14), dp(ctx, 16), dp(ctx, 14))
        val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        lp.bottomMargin = dp(ctx, 10)
        ll.layoutParams = lp
        return ll
    }

    fun text(ctx: Context, text: String, sizeSp: Float = 14f, bold: Boolean = false, color: Int = ctx.resources.getColor(R.color.text_primary_light, ctx.theme)): TextView {
        val tv = TextView(ctx)
        tv.text = text
        tv.textSize = sizeSp
        tv.setTextColor(color)
        if (bold) tv.setTypeface(null, Typeface.BOLD)
        tv.setLineSpacing(0f, 1.15f)
        return tv
    }

    fun primaryButton(ctx: Context, label: String): Button {
        val b = Button(ctx)
        b.text = label
        b.textSize = 15f
        b.setTextColor(Color.WHITE)
        b.setBackgroundResource(R.drawable.btn_primary)
        b.minHeight = dp(ctx, 48)
        b.setPadding(dp(ctx, 12), dp(ctx, 10), dp(ctx, 12), dp(ctx, 10))
        b.isAllCaps = false
        return b
    }

    fun outlineButton(ctx: Context, label: String): Button {
        val b = Button(ctx)
        b.text = label
        b.textSize = 14f
        b.setTextColor(ctx.resources.getColor(R.color.accent_primary, ctx.theme))
        b.setBackgroundResource(R.drawable.btn_outline)
        b.minHeight = dp(ctx, 48)
        b.setPadding(dp(ctx, 12), dp(ctx, 10), dp(ctx, 12), dp(ctx, 10))
        b.isAllCaps = false
        return b
    }

    fun smallButton(ctx: Context, label: String, primary: Boolean = true): Button {
        val b = if (primary) primaryButton(ctx, label) else outlineButton(ctx, label)
        b.textSize = 13f
        b.minHeight = dp(ctx, 48)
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
        val tv = text(ctx, msg, 13f, false, ctx.resources.getColor(R.color.text_secondary_light, ctx.theme))
        tv.setPadding(0, dp(ctx, 4), 0, dp(ctx, 12))
        return tv
    }

    fun row(ctx: Context): LinearLayout {
        val ll = LinearLayout(ctx)
        ll.orientation = LinearLayout.HORIZONTAL
        ll.gravity = Gravity.CENTER_VERTICAL
        return ll
    }
}
