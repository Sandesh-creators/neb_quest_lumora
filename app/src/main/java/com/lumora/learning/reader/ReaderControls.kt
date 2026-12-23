package com.lumora.learning.reader

import android.app.Activity
import android.view.View
import android.widget.Button
import android.widget.SeekBar
import android.widget.TextView
import com.lumora.learning.PreferencesManager
import com.lumora.learning.R
import com.lumora.learning.SpeechHelper
import com.lumora.learning.common.AccessibilityStyler
import com.lumora.learning.common.LumoraApp
import com.lumora.learning.common.LumoraMotion

/** Wires the shared accessibility/read-aloud control panel used in lesson and material readers. */
object ReaderControls {
    fun bind(
        activity: Activity,
        root: View,
        tts: SpeechHelper,
        readTextProvider: () -> String,
        onTtsStart: (() -> Unit)? = null,
        onTtsStop: (() -> Unit)? = null
    ) {
        val seekFont = root.findViewById<SeekBar>(R.id.seek_font)
        val seekLine = root.findViewById<SeekBar>(R.id.seek_line)
        val seekLetter = root.findViewById<SeekBar>(R.id.seek_letter)
        val tvFont = root.findViewById<TextView>(R.id.tv_font_label)
        val tvLine = root.findViewById<TextView>(R.id.tv_line_label)
        val tvLetter = root.findViewById<TextView>(R.id.tv_letter_label)

        fun fontToProgress(scale: Float): Int = ((scale - 0.85f) / 0.075f).toInt().coerceIn(0, 10)
        fun lineToProgress(v: Float): Int = ((v - 0.8f) / 0.1f).toInt().coerceIn(0, 10)
        fun letterToProgress(v: Float): Int = ((v / 0.015f).toInt()).coerceIn(0, 10)

        seekFont.progress = fontToProgress(PreferencesManager.getFontScale())
        seekLine.progress = lineToProgress(PreferencesManager.getLineSpacing())
        seekLetter.progress = letterToProgress(PreferencesManager.getLetterSpacing())

        fun updateLabels() {
            tvFont.text = "Text size: ${"%.2f".format(PreferencesManager.getFontScale())}x"
            tvLine.text = "Line spacing: ${"%.1f".format(PreferencesManager.getLineSpacing())}x"
            tvLetter.text = "Letter spacing: ${"%.2f".format(PreferencesManager.getLetterSpacing())}em"
        }
        updateLabels()

        val applyPrefs = {
            AccessibilityStyler.apply(activity)
        }

        seekFont.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                if (!fromUser) return
                PreferencesManager.setFontScale(0.85f + progress * 0.075f)
                updateLabels(); applyPrefs()
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })
        seekLine.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                if (!fromUser) return
                PreferencesManager.setLineSpacing(0.8f + progress * 0.1f)
                updateLabels(); applyPrefs()
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })
        seekLetter.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                if (!fromUser) return
                PreferencesManager.setLetterSpacing(progress * 0.015f)
                updateLabels(); applyPrefs()
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })

        val btnRead = root.findViewById<Button>(R.id.btn_read_aloud)
        val btnStop = root.findViewById<Button>(R.id.btn_stop_aloud)
        // TTS controls appear/activate only when TTS is enabled in Settings
        val ttsOn = PreferencesManager.isTtsEnabled()
        btnRead.visibility = if (ttsOn) View.VISIBLE else View.GONE
        btnStop.visibility = if (ttsOn) View.VISIBLE else View.GONE
        btnRead.setOnClickListener {
            if (!PreferencesManager.isTtsEnabled()) {
                LumoraApp.showToast(activity, "Text-to-Speech is off. Enable it in Settings.")
            } else {
                tts.speak(readTextProvider())
                LumoraApp.showToast(activity, "Reading aloud…")
                LumoraMotion.pulse(btnRead, 0.7f, 1f)
                onTtsStart?.invoke()
            }
        }
        btnStop.setOnClickListener {
            LumoraMotion.stopPulse(btnRead)
            tts.stop()
            onTtsStop?.invoke()
        }

        val btnTheme = root.findViewById<Button>(R.id.btn_reader_theme)
        val btnContrast = root.findViewById<Button>(R.id.btn_reader_contrast)
        val btnMotion = root.findViewById<Button>(R.id.btn_reader_motion)
        btnTheme.text = if (PreferencesManager.isDarkMode()) "Theme: Dark" else "Theme: Light"
        btnContrast.text = if (PreferencesManager.isHighContrast()) "Contrast: High" else "Contrast: Normal"
        btnMotion.text = if (PreferencesManager.isReducedMotion()) "Motion: Reduced" else "Motion: Normal"

        btnTheme.setOnClickListener {
            val dark = !PreferencesManager.isDarkMode()
            PreferencesManager.setDarkMode(dark)
            LumoraApp.refreshTheme(activity)
        }
        btnContrast.setOnClickListener {
            PreferencesManager.setHighContrast(!PreferencesManager.isHighContrast())
            activity.recreate()
        }
        btnMotion.setOnClickListener {
            PreferencesManager.setReducedMotion(!PreferencesManager.isReducedMotion())
            activity.recreate()
        }
    }
}

/** Public bridge to re-apply BaseActivity accessibility settings after live changes. */
object AccessibilityApplier {
    fun apply(activity: Activity) {
        AccessibilityStyler.apply(activity)
    }
}
