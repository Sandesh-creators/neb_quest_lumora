package com.lumora.learning.common

import android.app.Activity
import android.content.Context
import android.graphics.Typeface
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat
import com.lumora.learning.PreferencesManager
import com.lumora.learning.R

/**
 * Applies persisted accessibility preferences to a live view tree:
 * - font scale, line spacing, letter spacing, font family (Lexend / OpenDyslexic)
 * - real high contrast (themed overlay + strong borders / pure ink)
 * - never touches ImageView (keeps ic_lightbulb PNG untinted)
 */
object AccessibilityStyler {

    @JvmStatic
    fun apply(activity: Activity) {
        PreferencesManager.init(activity)
        val root = activity.window.decorView
        // Window-level contrast background
        if (PreferencesManager.isHighContrast()) {
            root.setBackgroundColor(android.graphics.Color.BLACK)
        }
        applyTree(activity, root)
    }

    fun applyToView(ctx: Context, root: View) {
        PreferencesManager.init(ctx)
        applyTree(ctx, root)
    }

    private fun applyTree(ctx: Context, root: View) {
        val scale = PreferencesManager.getFontScale()
        val line = PreferencesManager.getLineSpacing()
        val letter = PreferencesManager.getLetterSpacing()
        val hc = PreferencesManager.isHighContrast()
        val dark = PreferencesManager.isDarkMode()
        val dyslexic = PreferencesManager.getFontFamily() == "opendyslexic"
        val regular = try {
            ResourcesCompat.getFont(ctx, if (dyslexic) R.font.opendyslexic_regular else R.font.lexend_regular)
        } catch (_: Exception) { null }
        val bold = try {
            ResourcesCompat.getFont(ctx, if (dyslexic) R.font.opendyslexic_bold else R.font.lexend_semibold)
        } catch (_: Exception) { null }

        walk(root, scale, line, letter, hc, dark, regular, bold, ctx)
    }

    private fun walk(
        v: View,
        scale: Float,
        line: Float,
        letter: Float,
        hc: Boolean,
        dark: Boolean,
        regular: Typeface?,
        bold: Typeface?,
        ctx: Context
    ) {
        // Skip subtrees that own their typography/tint (e.g. the read-only Markdown viewer).
        if (v.getTag(R.id.tag_skip_styler) == true) return
        // Never tint/mutate ImageViews (ic_lightbulb PNG must remain untouched).
        if (v is android.widget.ImageView) return

        if (v is TextView) {
            val key = R.id.tag_base_text_size
            val baseSize = (v.getTag(key) as? Float) ?: run {
                val density = v.resources.displayMetrics.scaledDensity
                val s = if (density > 0f) v.textSize / density else 14f
                v.setTag(key, s)
                s
            }
            // Guard against divide-by-zero or absurd values
            if (baseSize > 0f) v.textSize = (baseSize * scale).coerceIn(8f, 64f)
            v.setLineSpacing(0f, line)
            v.letterSpacing = letter

            // Apply selected font family while preserving bold/italic style.
            if (regular != null) {
                val style = v.typeface?.style ?: Typeface.NORMAL
                val isBold = (style and Typeface.BOLD) != 0 || v.text.toString().isEmpty() && false
                val chosen = if (isBold && bold != null) bold else regular
                try {
                    v.typeface = Typeface.create(chosen, style and (Typeface.BOLD or Typeface.ITALIC))
                } catch (_: Exception) {}
            }

            if (hc) {
                v.alpha = 1f
                if (v is EditText) {
                    if (v.getTag(R.id.tag_hc_applied) != true) {
                        v.setBackgroundResource(R.drawable.bg_hc_card_dark)
                        v.setTag(R.id.tag_hc_applied, true)
                    }
                    v.setTextColor(android.graphics.Color.WHITE)
                    v.setHintTextColor(android.graphics.Color.parseColor("#DDDDDD"))
                } else if (v !is Button) {
                    // Text views: pure white on black cards; containers themselves become bordered black cards.
                    v.setTextColor(android.graphics.Color.WHITE)
                } else if (v.getTag(R.id.tag_hc_applied) != true) {
                    // Buttons: keep themed primary/outline backgrounds; force high-contrast text
                    val bg = v.background
                    if (bg == null) {
                        v.setBackgroundResource(R.drawable.bg_hc_card_dark)
                        v.setTextColor(android.graphics.Color.WHITE)
                    } else {
                        // Determine if background is a filled primary pill; we can't inspect easily,
                        // so rely on our btn_primary/outline drawables using ?attr tokens.
                        if (v.textColors.defaultColor == android.graphics.Color.WHITE) {
                            // white text: ensure background is dark/bordered
                            v.setBackgroundResource(R.drawable.bg_hc_card_dark)
                        }
                    }
                    v.setTag(R.id.tag_hc_applied, true)
                }
                if (v is Button) v.isAllCaps = false
                return
            }
            return
        }

        if (v is ViewGroup) {
            if (hc && v !is android.widget.AdapterView<*> && v.getTag(R.id.tag_high_contrast_safe) != true && v.getTag(R.id.tag_hc_applied) != true) {
                if (v.background != null) {
                    v.setBackgroundResource(R.drawable.bg_hc_card_dark)
                    v.setTag(R.id.tag_hc_applied, true)
                }
            }
            for (i in 0 until v.childCount) {
                walk(v.getChildAt(i), scale, line, letter, hc, dark, regular, bold, ctx)
            }
        }
    }
}
