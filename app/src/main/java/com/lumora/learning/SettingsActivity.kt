package com.lumora.learning

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatDelegate
import com.lumora.learning.common.BaseActivity
import com.lumora.learning.common.DownloadUi
import com.lumora.learning.common.LumoraApp
import com.lumora.learning.common.LumoraMotion
import com.lumora.learning.common.UiKit
import com.lumora.learning.data.cache.DownloadManager
import com.lumora.learning.data.cache.LocalCache
import com.lumora.learning.data.cache.OfflineStore
import com.lumora.learning.data.supabase.SupabaseRepository
import com.lumora.learning.student.DownloadManagerActivity

class SettingsActivity : BaseActivity() {

    private lateinit var tts: SpeechHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        tts = SpeechHelper(this)
        applyAccessibility()
        loadPreferences()
        setupClicks()
    }

    override fun onResume() {
        super.onResume()
        refreshStorageSummary()
        refreshCacheStatus()
    }

    private fun refreshStorageSummary() {
        val tv = findViewById<TextView>(R.id.tv_storage_summary) ?: return
        try {
            val summary = DownloadManager.storageSummary(this)
            tv.text = if (summary.count == 0) {
                "Manage offline lessons, materials & storage"
            } else {
                "${DownloadUi.formatSize(summary.totalBytes).ifBlank { "0 B" }} used · ${summary.count} offline item(s)"
            }
        } catch (_: Exception) {}
    }

    private fun refreshCacheStatus() {
        val online = OfflineStore.isOnline(this) && SupabaseRepository.isConfigured()
        val pending = (LocalCache.readArray(this, "pending_attempts")?.length() ?: 0) +
                (LocalCache.readArray(this, "pending_progress")?.length() ?: 0)
        val sqlPending = try {
            DownloadManager.getAll(this).count { it.status == "queued" || it.status == "downloading" }
        } catch (_: Exception) { 0 }
        val cachedSubjects = LocalCache.getSubjects(this)?.length() ?: 0
        findViewById<TextView>(R.id.tv_cache_status).text =
            "Offline cache: $cachedSubjects subject(s) cached · $pending queued sync item(s)" +
                (if (sqlPending > 0) " · $sqlPending download(s) pending" else "") +
                " · ${if (online) "Online" else "Offline mode"}"
    }

    private fun updateFontFamilyUi() {
        val isDyslexic = PreferencesManager.getFontFamily() == "opendyslexic"
        val lexend = findViewById<TextView>(R.id.btn_font_lexend)
        val dyslexic = findViewById<TextView>(R.id.btn_font_opendyslexic)
        lexend.setTextColor(if (!isDyslexic) UiKit.onPrimary(this) else UiKit.ink(this))
        lexend.setBackgroundResource(if (!isDyslexic) R.drawable.bg_pill_selected else R.drawable.bg_pill_unselected)
        dyslexic.setTextColor(if (isDyslexic) UiKit.onPrimary(this) else UiKit.ink(this))
        dyslexic.setBackgroundResource(if (isDyslexic) R.drawable.bg_pill_selected else R.drawable.bg_pill_unselected)
    }

    private fun loadPreferences() {
        findViewById<CheckBox>(R.id.cb_tts).isChecked = PreferencesManager.isTtsEnabled()
        findViewById<CheckBox>(R.id.cb_contrast).isChecked = PreferencesManager.isHighContrast()
        findViewById<CheckBox>(R.id.cb_motion).isChecked = PreferencesManager.isReducedMotion()
        findViewById<Button>(R.id.btn_theme_toggle).text = if (PreferencesManager.isDarkMode()) "Switch to Light" else "Switch to Dark"
        findViewById<TextView>(R.id.tv_theme_subtitle).text = if (PreferencesManager.isDarkMode()) "Dark mode active" else "Light mode active"

        val seekFont = findViewById<SeekBar>(R.id.seek_font_settings)
        val seekLine = findViewById<SeekBar>(R.id.seek_line_settings)
        val seekLetter = findViewById<SeekBar>(R.id.seek_letter_settings)
        val tvFont = findViewById<TextView>(R.id.tv_font_value)
        val tvLine = findViewById<TextView>(R.id.tv_line_value)
        val tvLetter = findViewById<TextView>(R.id.tv_letter_value)

        seekFont.progress = ((PreferencesManager.getFontScale() - 0.85f) / 0.075f).toInt().coerceIn(0, 10)
        seekLine.progress = ((PreferencesManager.getLineSpacing() - 0.8f) / 0.1f).toInt().coerceIn(0, 10)
        seekLetter.progress = (PreferencesManager.getLetterSpacing() / 0.015f).toInt().coerceIn(0, 10)

        tvFont.text = "Font size: ${"%.2f".format(PreferencesManager.getFontScale())}x"
        tvLine.text = "Line spacing: ${"%.1f".format(PreferencesManager.getLineSpacing())}x"
        tvLetter.text = "Letter spacing: ${"%.2f".format(PreferencesManager.getLetterSpacing())}em"

        val applyPrefs = { reapplyAccessibility() }
        seekFont.setOnSeekBarChangeListener(simpleSeek { progress ->
            PreferencesManager.setFontScale(0.85f + progress * 0.075f)
            tvFont.text = "Font size: ${"%.2f".format(PreferencesManager.getFontScale())}x"
            applyPrefs()
        })
        seekLine.setOnSeekBarChangeListener(simpleSeek { progress ->
            PreferencesManager.setLineSpacing(0.8f + progress * 0.1f)
            tvLine.text = "Line spacing: ${"%.1f".format(PreferencesManager.getLineSpacing())}x"
            applyPrefs()
        })
        seekLetter.setOnSeekBarChangeListener(simpleSeek { progress ->
            PreferencesManager.setLetterSpacing(progress * 0.015f)
            tvLetter.text = "Letter spacing: ${"%.2f".format(PreferencesManager.getLetterSpacing())}em"
            applyPrefs()
        })

        updateFontFamilyUi()
        refreshStorageSummary()
        refreshCacheStatus()
    }

    private fun simpleSeek(onChange: (Int) -> Unit) = object : SeekBar.OnSeekBarChangeListener {
        override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
            if (fromUser) onChange(progress)
        }
        override fun onStartTrackingTouch(seekBar: SeekBar?) {}
        override fun onStopTrackingTouch(seekBar: SeekBar?) {}
    }

    private fun setupClicks() {
        findViewById<View>(R.id.btn_back).setOnClickListener { finish() }

        findViewById<View>(R.id.btn_storage_downloads).setOnClickListener {
            startActivity(Intent(this, DownloadManagerActivity::class.java))
        }

        val lexend = findViewById<View>(R.id.btn_font_lexend)
        LumoraMotion.bindPressScale(lexend)
        lexend.setOnClickListener {
            PreferencesManager.setFontFamily("lexend")
            updateFontFamilyUi()
            reapplyAccessibility()
            LumoraMotion.pop(lexend, 1.04f)
        }
        val dyslexic = findViewById<View>(R.id.btn_font_opendyslexic)
        LumoraMotion.bindPressScale(dyslexic)
        dyslexic.setOnClickListener {
            PreferencesManager.setFontFamily("opendyslexic")
            updateFontFamilyUi()
            reapplyAccessibility()
            LumoraMotion.pop(dyslexic, 1.04f)
        }

        findViewById<CheckBox>(R.id.cb_tts).setOnCheckedChangeListener { _, checked ->
            PreferencesManager.setTtsEnabled(checked)
            if (checked) tts.speak("Text to speech enabled")
            LumoraApp.showToast(this, "Text-to-Speech ${if (checked) "enabled" else "disabled"}")
        }
        findViewById<CheckBox>(R.id.cb_contrast).setOnCheckedChangeListener { _, checked ->
            PreferencesManager.setHighContrast(checked)
            LumoraApp.showToast(this, "High Contrast ${if (checked) "enabled" else "disabled"}")
            recreate()
        }
        findViewById<CheckBox>(R.id.cb_motion).setOnCheckedChangeListener { _, checked ->
            PreferencesManager.setReducedMotion(checked)
            LumoraApp.showToast(this, "Reduced Motion ${if (checked) "enabled" else "disabled"}")
            recreate()
        }

        findViewById<Button>(R.id.btn_theme_toggle).setOnClickListener {
            val dark = !PreferencesManager.isDarkMode()
            PreferencesManager.setDarkMode(dark)
            AppCompatDelegate.setDefaultNightMode(if (dark) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO)
            recreate()
        }

        findViewById<Button>(R.id.btn_reset).setOnClickListener {
            PreferencesManager.setTtsEnabled(false)
            PreferencesManager.setHighContrast(false)
            PreferencesManager.setReducedMotion(false)
            PreferencesManager.setFontScale(1.0f)
            PreferencesManager.setLineSpacing(1.0f)
            PreferencesManager.setLetterSpacing(0f)
            PreferencesManager.setFontFamily("lexend")
            LumoraApp.showToast(this, "Preferences reset")
            recreate()
        }
        findViewById<Button>(R.id.btn_signout).setOnClickListener { confirmSignOut() }
        findViewById<Button>(R.id.btn_done).setOnClickListener { finish() }
    }

    private fun confirmSignOut() {
        styledDialog()
            .setTitle("Sign out")
            .setMessage("Sign out of Lumora?")
            .setPositiveButton("Sign out") { _, _ ->
                SupabaseRepository.signOut()
                val i = Intent(this, Class.forName("com.lumora.learning.auth.AuthActivity")).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                }
                startActivity(i); finish()
            }
            .setNegativeButton("Cancel", null).show()
    }

    override fun onDestroy() {
        super.onDestroy()
        tts.shutdown()
    }
}
