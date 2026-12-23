package com.lumora.learning.reader

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.widget.SwitchCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.lumora.learning.PreferencesManager
import com.lumora.learning.R
import com.lumora.learning.SpeechHelper
import com.lumora.learning.common.BaseActivity
import com.lumora.learning.common.LumoraApp
import com.lumora.learning.common.LumoraMotion
import com.lumora.learning.common.Shimmers
import com.lumora.learning.common.UiKit
import com.lumora.learning.data.cache.DownloadManager
import com.lumora.learning.data.cache.OfflineStore
import com.lumora.learning.data.supabase.StudyMaterial
import com.lumora.learning.data.supabase.SupabaseClient
import com.lumora.learning.data.supabase.SupabaseRepository
import java.io.File

/**
 * Strictly read-only Markdown viewer for students.
 * - Native lightweight renderer (MarkdownRenderer)
 * - Reader Accessibility bottom sheet: font family, size, line/letter spacing,
 *   reading tint (Light / Sepia / Dark / High Contrast)
 * - Optional TTS (only when enabled in preferences): strips Markdown before speaking,
 *   highlights and advances section-by-section when reduced motion is off
 * - Floating action bar marks read for lesson/quiz gating
 */
class MarkdownViewerActivity : BaseActivity() {

    private lateinit var tts: SpeechHelper
    private val handler = Handler(Looper.getMainLooper())

    private var materialId = ""
    private var itemId = ""
    private var lessonId = ""
    private var subjectId = ""
    private var subjectName = ""
    private var title = "Lesson Notes"
    private var readOnly = true
    private var isRequired = false
    private var rawMarkdown = ""
    private var sections: List<MdSection> = emptyList()
    private var fromOffline = false
    private var readCompleted = false
    private var currentHighlight = -1

    private val progressRunnable = Runnable { advanceTtsSection() }
    private val rerenderRunnable = Runnable { if (!isDestroyed) renderMarkdown() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_markdown_viewer)
        // Viewer owns typography/colouring; keep AccessibilityStyler off this subtree.
        findViewById<View>(R.id.md_root).setTag(R.id.tag_skip_styler, true)

        tts = SpeechHelper(this)
        materialId = intent.getStringExtra("material_id") ?: ""
        itemId = intent.getStringExtra("item_id") ?: ""
        lessonId = intent.getStringExtra("lesson_id") ?: ""
        subjectId = intent.getStringExtra("subject_id") ?: ""
        subjectName = intent.getStringExtra("subject_name") ?: intent.getStringExtra("subject") ?: ""
        title = intent.getStringExtra("title") ?: intent.getStringExtra("material_title") ?: "Lesson Notes"
        isRequired = intent.getBooleanExtra("is_required", false)

        val subtitleParts = mutableListOf("Read-only")
        if (subjectName.isNotBlank()) subtitleParts.add(subjectName)
        if (isRequired) subtitleParts.add("Required")
        findViewById<TextView>(R.id.tv_md_title).text = title
        findViewById<TextView>(R.id.tv_md_subtitle).text = subtitleParts.joinToString(" · ")

        findViewById<View>(R.id.btn_md_back).setOnClickListener { stopTts(); finish() }
        findViewById<View>(R.id.btn_md_mark_read).setOnClickListener { markRead() }
        findViewById<View>(R.id.btn_md_reader_settings).setOnClickListener { openSheet() }
        findViewById<View>(R.id.btn_md_tts_play).setOnClickListener { playTts() }
        findViewById<View>(R.id.btn_md_tts_stop).setOnClickListener { stopTts() }

        bindSheet()
        setupReaderUi()
        loadContent()
        updateReadUi()
    }

    private fun loadContent() {
        val container = findViewById<LinearLayout>(R.id.container_markdown)
        container.removeAllViews()
        repeat(4) { i ->
            val s = Shimmers.skeleton(this, if (i == 0) 30 else 74)
            val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, UiKit.dp(this, if (i == 0) 30 else 74))
            lp.bottomMargin = UiKit.dp(this, 14)
            s.layoutParams = lp
            container.addView(s)
        }
        val directMarkdown = intent.getStringExtra("markdown")
        val noteExtra = intent.getStringExtra("note_text")
        val subjectArg = subjectName
        val sId = subjectId
        val lId = lessonId
        val mId = materialId
        val iId = itemId

        runAsync({
            var text = directMarkdown ?: ""
            var offline = false
            if (text.isBlank() && iId.isNotBlank()) {
                val cached = DownloadManager.readText(this, iId)
                if (!cached.isNullOrBlank()) { text = cached; offline = true }
            }
            if (text.isBlank() && mId.isNotBlank()) {
                val dbItem = try { DownloadManager.getItem(this, mId) } catch (_: Exception) { null }
                if (dbItem?.status == "ready") {
                    val cached = DownloadManager.readText(this, mId)
                    if (!cached.isNullOrBlank()) { text = cached; offline = true }
                }
            }
            if (text.isBlank() && mId.isNotBlank()) {
                val mat = resolveMaterial(mId, sId, lId, subjectArg)
                if (mat != null) {
                    if (mat.noteText.isNotBlank()) text = mat.noteText
                    if (text.isBlank() && mat.storagePath.isNotBlank()) {
                        val req = try { DownloadManager.buildMaterialRequest(this, mat.subjectId.ifBlank { sId }, lId, mat) } catch (_: Exception) { null }
                        val local = req?.localPath?.takeIf { it.isNotBlank() }?.let { File(it) }
                        if (local != null && local.exists() && local.length() > 0) {
                            text = try { local.readText() } catch (_: Exception) { "" }
                            if (text.isNotBlank()) offline = true
                        }
                        if (text.isBlank() && SupabaseRepository.isConfigured() && OfflineStore.isOnline(this)) {
                            val bytes = SupabaseClient.download("study-materials", mat.storagePath, PreferencesManager.getAccessToken() ?: "")
                            if (bytes != null && bytes.isNotEmpty()) text = String(bytes)
                        }
                        if (text.isBlank() && mat.convertedMdPath.isNotBlank() && SupabaseRepository.isConfigured() && OfflineStore.isOnline(this)) {
                            val bytes = SupabaseClient.download("study-materials", mat.convertedMdPath, PreferencesManager.getAccessToken() ?: "")
                            if (bytes != null && bytes.isNotEmpty()) text = String(bytes)
                        }
                    }
                }
            }
            if (text.isBlank() && !noteExtra.isNullOrBlank()) text = noteExtra
            if (text.isBlank() && lId.isNotBlank()) {
                val cached = try { DownloadManager.lessonMarkdown(this, lId) } catch (_: Exception) { null }
                if (!cached.isNullOrBlank()) { text = cached; offline = true }
                else {
                    val subject = OfflineStore.subjects(this).firstOrNull { it.id == sId }
                        ?: OfflineStore.findSubject(this, subjectArg)
                    val lesson = subject?.let { OfflineStore.lessons(this, it).firstOrNull { l -> l.id == lId } }
                    if (lesson != null) {
                        text = DownloadManager.lessonMarkdownText(lesson)
                    }
                }
            }
            if (text.isBlank()) {
                text = "# $title\n\nContent isn't available offline yet. Open this lesson once while connected to cache its notes."
            }
            if (!OfflineStore.isOnline(this)) offline = true
            val finalText = text
            val finalOffline = offline
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                rawMarkdown = finalText
                fromOffline = finalOffline
                renderMarkdown()
                updateOfflineNote()
            }
        })
    }

    private fun resolveMaterial(materialId: String, subjectId: String, lessonId: String, subjectName: String): StudyMaterial? {
        if (subjectId.isBlank() && subjectName.isBlank()) return null
        return try {
            val subject = OfflineStore.subjects(this).firstOrNull { it.id == subjectId }
                ?: OfflineStore.findSubject(this, subjectName)
                ?: return null
            val lessons = OfflineStore.lessons(this, subject)
            val lids = if (lessonId.isNotBlank()) listOf(lessonId) else lessons.map { it.id }
            for (lid in lids) {
                val mats = OfflineStore.materials(this, subject, lid)
                mats.firstOrNull { it.id == materialId }?.let { return it }
            }
            null
        } catch (_: Exception) { null }
    }

    // ---------------- reader palette / style ----------------
    private data class Palette(
        val bg: Int, val card: Int, val text: Int, val secondary: Int,
        val accent: Int, val accentContainer: Int, val codeBg: Int,
        val divider: Int, val onAccent: Int, val dark: Boolean
    )

    private fun subjectAccentBase(): Int = try {
        if (subjectName.isBlank()) UiKit.primary(this) else UiKit.subjectColor(this, subjectName)
    } catch (_: Exception) { Color.parseColor("#5B6AF0") }

    private fun palette(): Palette {
        val base = subjectAccentBase()
        return when (PreferencesManager.getReaderTint()) {
            "sepia" -> {
                val accent = MarkdownRenderer.darken(base, 0.28f)
                Palette(
                    bg = Color.parseColor("#F6EEDC"), card = Color.parseColor("#FBF5E6"),
                    text = Color.parseColor("#3B2F1E"), secondary = Color.parseColor("#6B5B45"),
                    accent = accent, accentContainer = Color.parseColor("#EFE3C9"),
                    codeBg = Color.parseColor("#EADBC0"), divider = Color.parseColor("#E2D3B4"),
                    onAccent = Color.WHITE, dark = false
                )
            }
            "dark" -> {
                val accent = MarkdownRenderer.lighten(base, 0.32f)
                Palette(
                    bg = Color.parseColor("#0C101B"), card = Color.parseColor("#151B2C"),
                    text = Color.parseColor("#F4F6FB"), secondary = Color.parseColor("#9AA4B8"),
                    accent = accent, accentContainer = Color.parseColor("#1E263B"),
                    codeBg = Color.parseColor("#1E263B"), divider = Color.parseColor("#2A344D"),
                    onAccent = Color.parseColor("#0C101B"), dark = true
                )
            }
            "high_contrast" -> Palette(
                bg = Color.BLACK, card = Color.BLACK, text = Color.WHITE,
                secondary = Color.parseColor("#F2F2F2"), accent = Color.parseColor("#FFE600"),
                accentContainer = Color.parseColor("#111111"), codeBg = Color.parseColor("#141414"),
                divider = Color.WHITE, onAccent = Color.BLACK, dark = true
            )
            else -> Palette(
                bg = Color.parseColor("#F7F7F3"), card = Color.WHITE,
                text = Color.parseColor("#171923"), secondary = Color.parseColor("#5A6070"),
                accent = base, accentContainer = MarkdownRenderer.blend(base, Color.WHITE, 0.88f),
                codeBg = Color.parseColor("#EFEFE9"), divider = Color.parseColor("#E4E4DC"),
                onAccent = Color.WHITE, dark = false
            )
        }
    }

    private fun currentStyle(p: Palette): MarkdownStyle {
        val scale = PreferencesManager.getReaderTextSize()
        return MarkdownStyle(
            baseSizeSp = (15f * scale).coerceIn(11f, 28f),
            textColor = p.text,
            headingColor = p.text,
            mutedColor = p.secondary,
            accentColor = p.accent,
            accentContainer = p.accentContainer,
            codeBg = p.codeBg,
            cardBg = p.card,
            dividerColor = p.divider,
            lineSpacingMult = (1.35f * PreferencesManager.getReaderLineSpacing()).coerceIn(1.1f, 2.4f),
            letterSpacing = PreferencesManager.getReaderLetterSpacing(),
            fontFamily = PreferencesManager.getReaderFont()
        )
    }

    private fun rounded(color: Int, radiusDp: Int, strokeColor: Int? = null, strokeDp: Int = 0): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = UiKit.dp(this@MarkdownViewerActivity, radiusDp).toFloat()
            setColor(color)
            if (strokeColor != null && strokeDp > 0) setStroke(UiKit.dp(this@MarkdownViewerActivity, strokeDp), strokeColor)
        }
    }

    private fun setupReaderUi() {
        applyChrome()
        val ttsOn = PreferencesManager.isTtsEnabled()
        findViewById<View>(R.id.md_tts_bar).visibility = if (ttsOn) View.VISIBLE else View.GONE
        updateOfflineNote()
    }

    private fun applyChrome() {
        val p = palette()
        val root = findViewById<View>(R.id.md_root)
        root.background = rounded(p.bg, 0)
        findViewById<View>(R.id.md_scroll).setBackgroundColor(p.bg)
        findViewById<View>(R.id.md_header).setBackgroundColor(p.bg)

        findViewById<TextView>(R.id.tv_md_title).setTextColor(p.text)
        findViewById<TextView>(R.id.tv_md_subtitle).setTextColor(p.secondary)
        val badge = findViewById<TextView>(R.id.tv_md_badge)
        badge.setTextColor(p.accent)
        badge.background = rounded(p.accentContainer, 28, MarkdownRenderer.blend(p.accent, p.card, 0.55f), 1)
        tintIcon(R.id.btn_md_back, p.text)
        tintIcon(R.id.btn_md_reader_settings, p.text)

        // Bottom bars
        val bottomCard = findViewById<LinearLayout>(R.id.md_bottom_wrap).getChildAt(1) as LinearLayout
        bottomCard.background = rounded(p.card, 20, p.divider, 1)
        findViewById<TextView>(R.id.tv_md_gate_title).setTextColor(p.text)
        findViewById<TextView>(R.id.tv_md_gate_sub).setTextColor(p.secondary)

        val ttsBar = findViewById<LinearLayout>(R.id.md_tts_bar)
        ttsBar.background = rounded(p.card, 28, p.divider, 1)
        tintIcon(R.id.btn_md_tts_play, p.accent)
        tintIcon(R.id.btn_md_tts_stop, p.secondary)
        findViewById<TextView>(R.id.tv_md_tts_label).setTextColor(p.text)

        val offlineNote = findViewById<LinearLayout>(R.id.md_offline_note)
        offlineNote.background = rounded(p.accentContainer, 16, MarkdownRenderer.blend(p.accent, p.card, 0.55f), 1)
        findViewById<TextView>(R.id.tv_md_offline).setTextColor(p.text)
        tintIcon(R.id.iv_md_offline, p.accent)

        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.isAppearanceLightStatusBars = !p.dark
        // Navigation bar sits over the app canvas; keep icons dark only on light tints.
        controller.isAppearanceLightNavigationBars = !p.dark

        updateReadUi()
    }

    private fun tintIcon(id: Int, color: Int) {
        try {
            val v = findViewById<ImageView>(id)
            v.imageTintList = android.content.res.ColorStateList.valueOf(color)
        } catch (_: Exception) {}
    }

    private fun renderMarkdown() {
        val container = findViewById<LinearLayout>(R.id.container_markdown)
        val p = palette()
        val density = resources.displayMetrics.density
        val screenWidthDp = (resources.displayMetrics.widthPixels / density).toInt()
        val style = currentStyle(p)
        sections = MarkdownRenderer.render(this, container, rawMarkdown, style)
        currentHighlight = -1
        if (screenWidthDp >= 720) {
            val maxW = (640 * density).toInt()
            val availW = ((screenWidthDp - 40) * density).toInt()
            val side = ((availW - maxW).coerceAtLeast(0)) / 2
            container.setPadding(side, 0, side, 0)
        } else {
            container.setPadding(0, 0, 0, 0)
        }
    }

    private fun updateOfflineNote() {
        val note = findViewById<View>(R.id.md_offline_note)
        if (fromOffline) {
            note.visibility = View.VISIBLE
            findViewById<TextView>(R.id.tv_md_offline).text = "Saved offline on this device"
        } else {
            note.visibility = View.GONE
        }
    }

    // ---------------- read gating ----------------
    private fun updateReadUi() {
        val p = palette()
        val existing = if (lessonId.isNotBlank()) OfflineStore.getProgressFor(this, lessonId) else null
        readCompleted = existing?.readCompleted == true
        val materialViewed = materialId.isBlank() || (existing?.materialIds?.contains(materialId) == true)
        val done = readCompleted && materialViewed
        val btn = findViewById<Button>(R.id.btn_md_mark_read)
        btn.text = if (done) "Read ✓" else "Mark as read"
        if (done) {
            btn.background = rounded(p.accentContainer, 28, p.accent, 1)
            btn.setTextColor(p.accent)
            btn.textSize = 13f
        } else {
            btn.background = rounded(p.accent, 28)
            btn.setTextColor(p.onAccent)
            btn.textSize = 13f
        }
        val gateTitle = findViewById<TextView>(R.id.tv_md_gate_title)
        val gateSub = findViewById<TextView>(R.id.tv_md_gate_sub)
        if (done) {
            gateTitle.text = "Marked as read"
            gateSub.text = if (isRequired) "Required reading complete for this lesson" else "Reading progress saved"
        } else if (readCompleted && !materialViewed) {
            gateTitle.text = "Almost there"
            gateSub.text = "Tap Mark as read to finish this material"
        } else {
            gateTitle.text = "Reading progress"
            gateSub.text = "Mark as read to unlock your Knowledge Check"
        }
    }

    private fun markRead() {
        val existing = if (lessonId.isNotBlank()) OfflineStore.getProgressFor(this, lessonId) else null
        val materialViewed = materialId.isBlank() || (existing?.materialIds?.contains(materialId) == true)
        if (existing?.readCompleted == true && materialViewed && lessonId.isNotBlank()) {
            LumoraApp.showToast(this, "Already marked as read")
            return
        }
        if (lessonId.isNotBlank()) {
            val ids = (existing?.materialIds ?: emptySet()).toMutableSet()
            if (materialId.isNotBlank()) ids.add(materialId)
            val read = true
            OfflineStore.saveProgress(
                this, lessonId, read, ids,
                existing?.unlockedQuiz ?: false,
                subjectId.takeIf { it.isNotBlank() }
            )
        }
        readCompleted = true
        updateReadUi()
        LumoraMotion.pop(findViewById(R.id.btn_md_mark_read), 1.06f)
        LumoraApp.showToast(this, if (lessonId.isNotBlank()) "Marked as read" else "Reading noted")
    }

    // ---------------- accessibility sheet ----------------
    private fun bindSheet() {
        val overlay = findViewById<View>(R.id.md_sheet_overlay)
        val sheet = findViewById<View>(R.id.md_sheet)
        val seekSize = findViewById<SeekBar>(R.id.seek_reader_size)
        val seekLine = findViewById<SeekBar>(R.id.seek_reader_line)
        val seekLetter = findViewById<SeekBar>(R.id.seek_reader_letter)
        val btnLexend = findViewById<Button>(R.id.btn_font_lexend)
        val btnDyslexic = findViewById<Button>(R.id.btn_font_dyslexic)
        val btnTintLight = findViewById<Button>(R.id.btn_tint_light)
        val btnTintSepia = findViewById<Button>(R.id.btn_tint_sepia)
        val btnTintDark = findViewById<Button>(R.id.btn_tint_dark)
        val btnTintHc = findViewById<Button>(R.id.btn_tint_hc)
        val switchTts = findViewById<SwitchCompat>(R.id.switch_reader_tts)

        fun syncSheetControls() {
            seekSize.progress = (((PreferencesManager.getReaderTextSize() - 0.85f) / 0.06f).toInt()).coerceIn(0, 20)
            seekLine.progress = (((PreferencesManager.getReaderLineSpacing() - 0.8f) / 0.055f).toInt()).coerceIn(0, 20)
            seekLetter.progress = ((PreferencesManager.getReaderLetterSpacing() / 0.006f).toInt()).coerceIn(0, 20)
            updateSheetLabels()
            styleFontButtons(btnLexend, btnDyslexic)
            styleTintButtons(btnTintLight, btnTintSepia, btnTintDark, btnTintHc)
            switchTts.isChecked = PreferencesManager.isTtsEnabled()
        }
        syncSheetControls()

        findViewById<View>(R.id.md_sheet_scrim).setOnClickListener { closeSheet() }
        findViewById<View>(R.id.btn_md_sheet_close).setOnClickListener { closeSheet() }
        findViewById<View>(R.id.btn_md_reset_style).setOnClickListener {
            PreferencesManager.setReaderTextSize(1.0f)
            PreferencesManager.setReaderLineSpacing(1.0f)
            PreferencesManager.setReaderLetterSpacing(0f)
            PreferencesManager.setReaderFont("lexend")
            PreferencesManager.setReaderTint("light")
            syncSheetControls()
            applyChrome()
            renderMarkdown()
            LumoraApp.showToast(this, "Reader appearance reset")
        }

        fun onSlide() {
            PreferencesManager.setReaderTextSize(0.85f + seekSize.progress * 0.06f)
            PreferencesManager.setReaderLineSpacing(0.8f + seekLine.progress * 0.055f)
            PreferencesManager.setReaderLetterSpacing(seekLetter.progress * 0.006f)
            updateSheetLabels()
            scheduleRerender()
        }
        val listener = object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) onSlide()
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        }
        seekSize.setOnSeekBarChangeListener(listener)
        seekLine.setOnSeekBarChangeListener(listener)
        seekLetter.setOnSeekBarChangeListener(listener)

        btnLexend.setOnClickListener {
            PreferencesManager.setReaderFont("lexend")
            styleFontButtons(btnLexend, btnDyslexic)
            renderMarkdown()
        }
        btnDyslexic.setOnClickListener {
            PreferencesManager.setReaderFont("opendyslexic")
            styleFontButtons(btnLexend, btnDyslexic)
            renderMarkdown()
        }

        fun pickTint(tint: String) {
            PreferencesManager.setReaderTint(tint)
            styleTintButtons(btnTintLight, btnTintSepia, btnTintDark, btnTintHc)
            applyChrome()
            renderMarkdown()
        }
        btnTintLight.setOnClickListener { pickTint("light") }
        btnTintSepia.setOnClickListener { pickTint("sepia") }
        btnTintDark.setOnClickListener { pickTint("dark") }
        btnTintHc.setOnClickListener { pickTint("high_contrast") }

        switchTts.setOnCheckedChangeListener { _, checked ->
            PreferencesManager.setTtsEnabled(checked)
            findViewById<View>(R.id.md_tts_bar).visibility = if (checked) View.VISIBLE else View.GONE
            if (!checked) stopTts()
            LumoraApp.showToast(this, if (checked) "Read aloud enabled" else "Read aloud disabled")
        }

        // Close on back press via onBackPressed when sheet open
        sheet.tag = "sheet"
    }

    private fun updateSheetLabels() {
        val size = PreferencesManager.getReaderTextSize()
        val line = PreferencesManager.getReaderLineSpacing()
        val letter = PreferencesManager.getReaderLetterSpacing()
        findViewById<TextView>(R.id.tv_reader_size_label).text = "Text size · ${(size * 100).toInt()}%"
        findViewById<TextView>(R.id.tv_reader_line_label).text = "Line spacing · ${"%.2f".format(line)}×"
        findViewById<TextView>(R.id.tv_reader_letter_label).text = "Letter spacing · ${"%.3f".format(letter)} em"
    }

    private fun styleFontButtons(lexend: Button, dyslexic: Button) {
        val useDyslexic = PreferencesManager.getReaderFont() == "opendyslexic"
        applyPillSelection(lexend, !useDyslexic)
        applyPillSelection(dyslexic, useDyslexic)
    }

    private fun styleTintButtons(light: Button, sepia: Button, dark: Button, hc: Button) {
        val tint = PreferencesManager.getReaderTint()
        applyPillSelection(light, tint == "light")
        applyPillSelection(sepia, tint == "sepia")
        applyPillSelection(dark, tint == "dark")
        applyPillSelection(hc, tint == "high_contrast")
    }

    private fun applyPillSelection(btn: Button, selected: Boolean) {
        if (selected) {
            btn.setBackgroundResource(R.drawable.bg_pill_selected)
            btn.setTextColor(UiKit.onPrimary(this))
        } else {
            btn.setBackgroundResource(R.drawable.bg_pill_unselected)
            btn.setTextColor(UiKit.ink(this))
        }
    }

    private fun scheduleRerender() {
        handler.removeCallbacks(rerenderRunnable)
        if (LumoraMotion.reduced(this)) renderMarkdown()
        else handler.postDelayed(rerenderRunnable, 70)
    }

    private fun openSheet() {
        val overlay = findViewById<View>(R.id.md_sheet_overlay)
        val sheet = findViewById<View>(R.id.md_sheet)
        overlay.visibility = View.VISIBLE
        LumoraMotion.slideUpIn(sheet, 30, LumoraMotion.STANDARD)
    }

    private fun closeSheet() {
        val overlay = findViewById<View>(R.id.md_sheet_overlay)
        val sheet = findViewById<View>(R.id.md_sheet)
        if (overlay.visibility != View.VISIBLE) return
        if (LumoraMotion.reduced(this)) {
            overlay.visibility = View.GONE
            sheet.translationY = 0f; sheet.alpha = 1f
        } else {
            sheet.animate().translationY(resources.displayMetrics.density * 40).alpha(0f)
                .setDuration(LumoraMotion.MICRO).withEndAction {
                    overlay.visibility = View.GONE
                    sheet.translationY = 0f; sheet.alpha = 1f
                }.start()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        val overlay = findViewById<View>(R.id.md_sheet_overlay)
        if (overlay.visibility == View.VISIBLE) { closeSheet(); return }
        stopTts()
        super.onBackPressed()
    }

    // ---------------- TTS ----------------
    private fun ttsBarVisible(): Boolean = findViewById<View>(R.id.md_tts_bar).visibility == View.VISIBLE

    private fun isTtsPlaying(): Boolean = currentHighlight >= 0 || findViewById<TextView>(R.id.tv_md_tts_label).text == "Reading…"

    private fun playTts() {
        if (!PreferencesManager.isTtsEnabled()) {
            LumoraApp.showToast(this, "Enable Read aloud in reader settings first")
            return
        }
        if (rawMarkdown.isBlank()) return
        stopTts()
        val plain = MarkdownRenderer.stripMarkdown(rawMarkdown)
        if (plain.isBlank()) return
        tts.speak(plain)
        findViewById<TextView>(R.id.tv_md_tts_label).text = "Reading…"
        LumoraMotion.pulse(findViewById(R.id.btn_md_tts_play), 0.6f, 1f, 900)
        if (!LumoraMotion.reduced(this) && sections.isNotEmpty()) {
            // Highlight/advance section-by-section while TTS speaks.
            currentHighlight = 0
            applyHighlight(0, scroll = true)
            scheduleNextSection()
        }
    }

    private fun scheduleNextSection() {
        handler.removeCallbacks(progressRunnable)
        val idx = currentHighlight
        if (idx !in sections.indices) return
        val words = sections[idx].plainText.split(Regex("\\s+")).count { it.isNotBlank() }
        val ms = (words * 330L).coerceIn(1500L, 12000L)
        handler.postDelayed(progressRunnable, ms)
    }

    private fun advanceTtsSection() {
        val next = currentHighlight + 1
        if (next >= sections.size) {
            clearHighlight()
            return
        }
        currentHighlight = next
        applyHighlight(next, scroll = true)
        scheduleNextSection()
    }

    private fun applyHighlight(index: Int, scroll: Boolean) {
        val p = palette()
        for ((i, section) in sections.withIndex()) {
            if (i == index) {
                section.wrapper.setBackground(rounded(MarkdownRenderer.blend(p.accentContainer, p.bg, 0.25f), 14, p.accent, 1))
            } else {
                section.wrapper.background = null
            }
        }
        if (scroll && index in sections.indices) {
            val target = sections[index].wrapper
            val scrollView = findViewById<androidx.core.widget.NestedScrollView>(R.id.md_scroll)
            scrollView.post { scrollView.smoothScrollTo(0, target.top) }
        }
    }

    private fun clearHighlight() {
        for (section in sections) section.wrapper.background = null
        currentHighlight = -1
    }

    private fun stopTts() {
        handler.removeCallbacks(progressRunnable)
        tts.stop()
        clearHighlight()
        LumoraMotion.stopPulse(findViewById(R.id.btn_md_tts_play))
        findViewById<TextView>(R.id.tv_md_tts_label).text = "Read aloud"
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(progressRunnable)
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacksAndMessages(null)
        tts.shutdown()
    }

    companion object {
        /** Launch helper for standalone markdown / material viewer. */
        fun intentForMaterial(
            ctx: android.content.Context,
            material: StudyMaterial,
            subjectId: String,
            subjectName: String,
            lessonId: String,
            markdown: String? = null
        ): Intent = Intent(ctx, MarkdownViewerActivity::class.java).apply {
            putExtra("material_id", material.id)
            putExtra("title", material.title)
            putExtra("material_type", material.materialType)
            putExtra("subject_id", subjectId.ifBlank { material.subjectId })
            putExtra("lesson_id", lessonId.ifBlank { material.lessonId ?: "" })
            putExtra("subject_name", subjectName)
            putExtra("is_required", material.isRequired)
            putExtra("note_text", material.noteText)
            if (!markdown.isNullOrBlank()) putExtra("markdown", markdown)
        }
    }
}
