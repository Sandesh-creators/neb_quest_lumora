package com.lumora.learning.reader

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.lumora.learning.PreferencesManager
import com.lumora.learning.R
import com.lumora.learning.SpeechHelper
import com.lumora.learning.common.BaseActivity
import com.lumora.learning.common.LumoraApp
import com.lumora.learning.common.LumoraMotion
import com.lumora.learning.common.UiKit
import com.lumora.learning.data.cache.DownloadManager
import com.lumora.learning.data.cache.OfflineStore
import com.lumora.learning.data.supabase.SupabaseClient
import com.lumora.learning.data.supabase.SupabaseRepository
import java.io.File

class MaterialReaderActivity : BaseActivity() {

    private lateinit var tts: SpeechHelper
    private var materialId = ""
    private var materialTitle = "Study Material"
    private var materialType = "note"
    private var noteText = ""
    private var externalUrl = ""
    private var storagePath = ""
    private var lessonId = ""
    private var subjectId = ""
    private var subjectName = ""
    private var lessonTitle = ""
    private var isRequired = false
    private var viewed = false

    // PDF state
    private var pdfFile: File? = null
    private var pdfRenderer: PdfRenderer? = null
    private var pdfFd: ParcelFileDescriptor? = null
    private var pageCount = 0
    private var currentPage = 0
    private var zoom = 1.0f
    private var pdfStage: FrameLayout? = null
    private var currentPageView: ImageView? = null
    private var pdfControlsVisible = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        materialId = intent.getStringExtra("material_id") ?: ""
        materialTitle = intent.getStringExtra("material_title") ?: "Study Material"
        materialType = intent.getStringExtra("material_type") ?: "note"
        noteText = intent.getStringExtra("note_text") ?: ""
        externalUrl = intent.getStringExtra("external_url") ?: ""
        storagePath = intent.getStringExtra("storage_path") ?: ""
        lessonId = intent.getStringExtra("lesson_id") ?: ""
        subjectId = intent.getStringExtra("subject_id") ?: ""
        subjectName = intent.getStringExtra("subject_name") ?: ""
        lessonTitle = intent.getStringExtra("lesson_title") ?: ""
        isRequired = intent.getBooleanExtra("is_required", false)

        // Markdown materials always open in the read-only Markdown Viewer.
        if (materialType.lowercase() == "markdown") {
            startActivity(Intent(this, MarkdownViewerActivity::class.java).apply {
                putExtra("material_id", materialId)
                putExtra("title", materialTitle)
                putExtra("material_type", materialType)
                putExtra("subject_id", subjectId)
                putExtra("lesson_id", lessonId)
                putExtra("subject_name", subjectName)
                putExtra("is_required", isRequired)
                putExtra("note_text", noteText)
            })
            finish()
            return
        }

        setContentView(R.layout.activity_material_reader)
        tts = SpeechHelper(this)
        applyAccessibility()

        val existing = if (lessonId.isNotBlank()) OfflineStore.getProgressFor(this, lessonId) else null
        viewed = existing?.materialIds?.contains(materialId) == true

        findViewById<TextView>(R.id.tv_material_title).text = materialTitle
        findViewById<TextView>(R.id.tv_material_meta).text = listOf(
            materialType.uppercase(),
            if (isRequired) "Required" else "Optional",
            subjectName,
            lessonTitle
        ).filter { it.isNotBlank() }.joinToString(" · ")

        findViewById<View>(R.id.btn_back).setOnClickListener { tts.stop(); finish() }
        findViewById<View>(R.id.btn_reader_settings).setOnClickListener { showReaderSettings() }

        val indicator = findViewById<View>(R.id.indicator_tts)
        val indicatorIcon = findViewById<ImageView>(R.id.iv_tts_indicator)
        ReaderControls.bind(
            this, window.decorView, tts, { readableText() },
            onTtsStart = {
                if (PreferencesManager.isTtsEnabled()) {
                    indicator.visibility = View.VISIBLE
                    LumoraMotion.pulse(indicatorIcon, 0.5f, 1f)
                }
            },
            onTtsStop = {
                LumoraMotion.stopPulse(indicatorIcon)
                indicator.visibility = View.GONE
            }
        )

        updateViewedUi()
        findViewById<View>(R.id.btn_mark_viewed).setOnClickListener { markViewed(showToast = true) }

        applyReaderStyle()
        renderContent()
    }

    private fun applyReaderStyle() {
        val tv = findViewById<TextView>(R.id.tv_material_text) ?: return
        tv.setTag(R.id.tag_skip_styler, true)
        val scale = PreferencesManager.getReaderTextSize()
        tv.textSize = 16f * scale
        tv.setLineSpacing(0f, PreferencesManager.getReaderLineSpacing())
        tv.letterSpacing = PreferencesManager.getReaderLetterSpacing()
        val tint = PreferencesManager.getReaderTint()
        val bgColor: Int
        val fgColor: Int
        var hcBorder = false
        when (tint) {
            "sepia" -> { bgColor = Color.parseColor("#F5EBDC"); fgColor = Color.parseColor("#3B2F1F") }
            "dark" -> { bgColor = Color.parseColor("#151B2C"); fgColor = Color.parseColor("#F4F6FB") }
            "high_contrast" -> { bgColor = Color.BLACK; fgColor = Color.WHITE; hcBorder = true }
            else -> { bgColor = UiKit.cardBgColor(this); fgColor = UiKit.ink(this) }
        }
        val gd = GradientDrawable().apply {
            cornerRadius = UiKit.dp(this@MaterialReaderActivity, 20).toFloat()
            setColor(bgColor)
            if (hcBorder) setStroke(UiKit.dp(this@MaterialReaderActivity, 2), Color.WHITE)
        }
        tv.background = gd
        tv.setTextColor(fgColor)
        try {
            val font = if (PreferencesManager.getReaderFont() == "opendyslexic") R.font.opendyslexic_regular else R.font.lexend_regular
            tv.typeface = ResourcesCompat.getFont(this, font)
        } catch (_: Exception) {}
    }

    private fun showReaderSettings() {
        val sheet = BottomSheetDialog(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(16), dp(20), dp(28))
            setBackgroundResource(R.drawable.bg_bottom_sheet)
        }
        val handle = View(this).apply {
            setBackgroundColor(UiKit.hairline(this@MaterialReaderActivity))
            layoutParams = LinearLayout.LayoutParams(dp(40), dp(4)).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                bottomMargin = dp(12)
            }
        }
        content.addView(handle)
        content.addView(UiKit.text(this, "Reader settings", 18f, true, UiKit.ink(this)))
        content.addView(UiKit.text(this, "Tune text size, spacing, font and page tint.", 12f, false, UiKit.inkSecondary(this)).apply {
            setPadding(0, dp(2), 0, dp(12))
        })

        fun sliderLabel(label: String): TextView = UiKit.text(this, label, 12f, true, UiKit.inkSecondary(this))
        fun styledSeek(max: Int, value: Int, onChange: (Int) -> Unit): SeekBar {
            val sb = SeekBar(this)
            sb.max = max
            sb.progress = value.coerceIn(0, max)
            sb.progressTintList = android.content.res.ColorStateList.valueOf(UiKit.primary(this))
            sb.thumbTintList = android.content.res.ColorStateList.valueOf(UiKit.primary(this))
            sb.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            sb.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    if (fromUser) onChange(progress)
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
            return sb
        }

        val sizeLabel = sliderLabel("Font size · ${"%.2f".format(PreferencesManager.getReaderTextSize())}x")
        content.addView(sizeLabel)
        content.addView(styledSeek(10, ((PreferencesManager.getReaderTextSize() - 0.85f) / 0.075f).toInt()) { p ->
            PreferencesManager.setReaderTextSize(0.85f + p * 0.075f)
            sizeLabel.text = "Font size · ${"%.2f".format(PreferencesManager.getReaderTextSize())}x"
            applyReaderStyle()
        })

        val lineLabel = sliderLabel("Line spacing · ${"%.1f".format(PreferencesManager.getReaderLineSpacing())}x")
        content.addView(lineLabel)
        content.addView(styledSeek(10, ((PreferencesManager.getReaderLineSpacing() - 0.8f) / 0.1f).toInt()) { p ->
            PreferencesManager.setReaderLineSpacing(0.8f + p * 0.1f)
            lineLabel.text = "Line spacing · ${"%.1f".format(PreferencesManager.getReaderLineSpacing())}x"
            applyReaderStyle()
        })

        val letterLabel = sliderLabel("Letter spacing · ${"%.2f".format(PreferencesManager.getReaderLetterSpacing())}em")
        content.addView(letterLabel)
        content.addView(styledSeek(10, (PreferencesManager.getReaderLetterSpacing() / 0.012f).toInt()) { p ->
            PreferencesManager.setReaderLetterSpacing(p * 0.012f)
            letterLabel.text = "Letter spacing · ${"%.2f".format(PreferencesManager.getReaderLetterSpacing())}em"
            applyReaderStyle()
        })

        // Font family
        content.addView(sliderLabel("Font").apply { setPadding(0, dp(10), 0, dp(6)) })
        val fontRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val fontBtns = mutableMapOf<String, TextView>()
        fun refreshFontButtons() {
            fontBtns.forEach { (key, btn) ->
                val selected = PreferencesManager.getReaderFont() == key
                btn.setTextColor(if (selected) UiKit.onPrimary(this) else UiKit.ink(this))
                btn.setBackgroundResource(if (selected) R.drawable.bg_pill_selected else R.drawable.bg_pill_unselected)
            }
        }
        listOf("lexend" to "Lexend", "opendyslexic" to "OpenDyslexic").forEachIndexed { index, (key, label) ->
            val b = TextView(this).apply {
                text = label
                textSize = 13f
                gravity = Gravity.CENTER
                minHeight = dp(44)
                isClickable = true
                isFocusable = true
                setPadding(dp(12), dp(8), dp(12), dp(8))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    if (index == 0) marginEnd = dp(6) else marginStart = dp(6)
                }
                setOnClickListener {
                    PreferencesManager.setReaderFont(key)
                    refreshFontButtons()
                    applyReaderStyle()
                }
            }
            fontBtns[key] = b
            fontRow.addView(b)
        }
        refreshFontButtons()
        content.addView(fontRow)

        // Page tint
        content.addView(sliderLabel("Reading tint").apply { setPadding(0, dp(12), 0, dp(6)) })
        val tintRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val tintBtns = mutableMapOf<String, TextView>()
        fun refreshTintButtons() {
            tintBtns.forEach { (key, btn) ->
                val selected = PreferencesManager.getReaderTint() == key
                btn.setTextColor(if (selected) UiKit.onPrimary(this) else UiKit.ink(this))
                btn.setBackgroundResource(if (selected) R.drawable.bg_pill_selected else R.drawable.bg_pill_unselected)
            }
        }
        listOf("light" to "Light", "sepia" to "Sepia", "dark" to "Dark", "high_contrast" to "High contrast").forEach { (key, label) ->
            val b = TextView(this).apply {
                text = label
                textSize = 11f
                gravity = Gravity.CENTER
                minHeight = dp(44)
                isClickable = true
                isFocusable = true
                setPadding(dp(4), dp(8), dp(4), dp(8))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginEnd = if (key == "high_contrast") 0 else dp(4)
                    marginStart = if (key == "light") 0 else dp(4)
                }
                setOnClickListener {
                    PreferencesManager.setReaderTint(key)
                    refreshTintButtons()
                    applyReaderStyle()
                }
            }
            tintBtns[key] = b
            tintRow.addView(b)
        }
        refreshTintButtons()
        content.addView(tintRow)

        val done = UiKit.primaryButton(this, "Done")
        done.setOnClickListener { sheet.dismiss() }
        content.addView(done, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(16)
        })

        val scroll = android.widget.ScrollView(this).apply { addView(content) }
        sheet.setContentView(scroll)
        sheet.show()
    }

    private fun readableText(): String {
        val cached = if (materialId.isNotBlank()) DownloadManager.readText(this, materialId) else null
        val text = cached ?: noteText
        return when (materialType.lowercase()) {
            "note" -> text.ifBlank { materialTitle }
            "link" -> "$materialTitle. Link: $externalUrl"
            "pdf" -> if (pageCount > 0) "$materialTitle. PDF document with $pageCount pages. Current page ${currentPage + 1}." else "$materialTitle. PDF document."
            "image" -> "$materialTitle. Image study material."
            else -> text.ifBlank { "$materialTitle. Open externally to read." }
        }
    }

    private fun updateViewedUi() {
        val btn = findViewById<Button>(R.id.btn_mark_viewed)
        btn.text = if (viewed) "Viewed ✓ (tap to mark again)" else "Mark as Viewed"
    }

    private fun markViewed(showToast: Boolean) {
        if (lessonId.isBlank() || materialId.isBlank()) {
            viewed = true; updateViewedUi(); return
        }
        val existing = OfflineStore.getProgressFor(this, lessonId)
        val ids = (existing?.materialIds ?: emptySet()).toMutableSet()
        ids.add(materialId)
        val read = existing?.readCompleted ?: false
        OfflineStore.saveProgress(this, lessonId, read, ids, existing?.unlockedQuiz ?: false, subjectId.ifBlank { null })
        viewed = true
        updateViewedUi()
        if (showToast) LumoraApp.showToast(this, "Marked \"$materialTitle\" as viewed")
    }

    private fun renderContent() {
        val tv = findViewById<TextView>(R.id.tv_material_text)
        val btnExternal = findViewById<Button>(R.id.btn_open_external)
        val cached = if (materialId.isNotBlank()) DownloadManager.localFile(this, materialId) else null

        when (materialType.lowercase()) {
            "note" -> {
                tv.visibility = View.VISIBLE
                tv.text = (if (materialId.isNotBlank()) DownloadManager.readText(this, materialId) else null)
                    ?: noteText.ifBlank { "No notes provided." }
                // Auto-mark notes as viewed on open
                if (!viewed) markViewed(showToast = false)
            }
            "link" -> {
                tv.visibility = View.VISIBLE
                tv.text = buildString {
                    if (noteText.isNotBlank()) appendLine(noteText)
                    appendLine(externalUrl)
                }.trim()
                btnExternal.visibility = View.VISIBLE
                btnExternal.text = "Open Link"
                btnExternal.setOnClickListener { openExternal(externalUrl) }
                if (!viewed) markViewed(showToast = false)
            }
            "pdf" -> {
                tv.visibility = View.VISIBLE
                tv.text = "Loading PDF…"
                if (cached != null && cached.exists() && cached.length() > 0) {
                    pdfFile = cached
                    openPdf(cached)
                } else {
                    val legacy = File(getExternalFilesDirCompat(), "materials/${safeName()}.pdf")
                    if (legacy.exists() && legacy.length() > 0) {
                        pdfFile = legacy
                        openPdf(legacy)
                    } else if (storagePath.isNotBlank() && SupabaseRepository.isConfigured()) {
                        downloadThenOpenPdf(legacy)
                    } else if (externalUrl.isNotBlank()) {
                        tv.text = "PDF isn't cached offline. Tap \"Open Externally\" to view."
                        btnExternal.visibility = View.VISIBLE
                        btnExternal.text = "Open Externally"
                        btnExternal.setOnClickListener { openExternal(externalUrl) }
                    } else {
                        tv.text = "PDF file is not available. Ask your teacher to re-upload, or check your connection."
                    }
                }
            }
            "image" -> {
                tv.visibility = View.VISIBLE
                tv.text = "Loading image…"
                if (cached != null && cached.exists() && cached.length() > 0) {
                    showImage(cached)
                } else {
                    val legacy = File(getExternalFilesDirCompat(), "materials/${safeName()}.img")
                    if (legacy.exists() && legacy.length() > 0) {
                        showImage(legacy)
                    } else if (storagePath.isNotBlank() && SupabaseRepository.isConfigured()) {
                        runAsync({
                            val bytes = SupabaseClient.download("study-materials", storagePath, PreferencesManager.getAccessToken() ?: "")
                            if (bytes != null && bytes.isNotEmpty()) {
                                legacy.parentFile?.mkdirs()
                                legacy.writeBytes(bytes)
                                runOnUiThread { if (!isFinishing && !isDestroyed) showImage(legacy) }
                            } else runOnUiThread { if (!isFinishing && !isDestroyed) { tv.text = "Could not download image."; showExternalFallback(btnExternal) } }
                        })
                    } else {
                        tv.text = "Image not cached offline."
                        showExternalFallback(btnExternal)
                    }
                }
            }
            else -> {
                tv.visibility = View.VISIBLE
                tv.text = noteText.ifBlank { "This study material opens in an external viewer." }
                showExternalFallback(btnExternal)
                if (!viewed) markViewed(showToast = false)
            }
        }
    }

    private fun showExternalFallback(btnExternal: Button) {
        val url = externalUrl.ifBlank {
            if (storagePath.isNotBlank() && SupabaseRepository.isConfigured())
                "${com.lumora.learning.BuildConfig.SUPABASE_URL.trimEnd('/')}/storage/v1/object/authenticated/study-materials/$storagePath"
            else ""
        }
        if (url.isNotBlank()) {
            btnExternal.visibility = View.VISIBLE
            btnExternal.text = "Open Externally"
            btnExternal.setOnClickListener { openExternal(url) }
        }
    }

    private fun getExternalFilesDirCompat(): File {
        val dir = File(filesDir, "materials")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun safeName(): String = materialId.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { materialTitle.replace(Regex("[^A-Za-z0-9_-]"), "_") }

    private fun downloadThenOpenPdf(cached: File) {
        val tv = findViewById<TextView>(R.id.tv_material_text)
        val btnExternal = findViewById<Button>(R.id.btn_open_external)
        runAsync({
            val token = PreferencesManager.getAccessToken() ?: ""
            val bytes = SupabaseClient.download("study-materials", storagePath, token)
            if (bytes != null && bytes.isNotEmpty()) {
                cached.parentFile?.mkdirs()
                cached.writeBytes(bytes)
                runOnUiThread {
                    if (isFinishing || isDestroyed) return@runOnUiThread
                    pdfFile = cached
                    openPdf(cached)
                }
            } else {
                runOnUiThread {
                    if (isFinishing || isDestroyed) return@runOnUiThread
                    tv.text = "Couldn't download PDF. Check connection or open externally."
                    showExternalFallback(btnExternal)
                }
            }
        })
    }

    private fun openPdf(file: File) {
        val tv = findViewById<TextView>(R.id.tv_material_text)
        try {
            closePdf()
            val fd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            pdfFd = fd
            val renderer = PdfRenderer(fd)
            pdfRenderer = renderer
            pageCount = renderer.pageCount
            currentPage = 0
            if (pageCount == 0) {
                tv.text = "PDF has no pages."
                return
            }
            tv.visibility = View.GONE
            findViewById<View>(R.id.pdf_section).visibility = View.VISIBLE
            findViewById<View>(R.id.pdf_scroll).visibility = View.VISIBLE
            pdfControlsVisible = true
            setPdfControlsVisible(true, animate = false)
            findViewById<View>(R.id.btn_prev_page).setOnClickListener {
                if (currentPage > 0) { currentPage--; renderPdfPage(animate = true) }
            }
            findViewById<View>(R.id.btn_next_page).setOnClickListener {
                if (currentPage < pageCount - 1) { currentPage++; renderPdfPage(animate = true) }
            }
            findViewById<View>(R.id.btn_zoom_in).setOnClickListener {
                zoom = (zoom + 0.25f).coerceAtMost(3.0f); renderPdfPage(animate = false)
            }
            findViewById<View>(R.id.btn_zoom_out).setOnClickListener {
                zoom = (zoom - 0.25f).coerceAtLeast(1.0f); renderPdfPage(animate = false)
            }
            val container = findViewById<LinearLayout>(R.id.container_pdf)
            container.removeAllViews()
            val stage = FrameLayout(this)
            stage.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            container.addView(stage)
            pdfStage = stage
            currentPageView = null
            renderPdfPage(animate = false)
            if (!viewed) markViewed(showToast = false)
        } catch (e: Exception) {
            tv.visibility = View.VISIBLE
            tv.text = "Could not open PDF: ${e.message}"
            showExternalFallback(findViewById(R.id.btn_open_external))
        }
    }

    private fun setPdfControlsVisible(show: Boolean, animate: Boolean) {
        val controls = findViewById<View>(R.id.pdf_controls) ?: return
        val zoomRow = findViewById<View>(R.id.pdf_zoom_row) ?: return
        if (!animate || isReducedMotion()) {
            controls.visibility = if (show) View.VISIBLE else View.GONE
            zoomRow.visibility = if (show) View.VISIBLE else View.GONE
            controls.alpha = 1f; zoomRow.alpha = 1f
            return
        }
        if (show) {
            controls.visibility = View.VISIBLE; zoomRow.visibility = View.VISIBLE
            controls.alpha = 0f; zoomRow.alpha = 0f
            controls.animate().alpha(1f).setDuration(LumoraMotion.MICRO).start()
            zoomRow.animate().alpha(1f).setDuration(LumoraMotion.MICRO).start()
        } else {
            controls.animate().alpha(0f).setDuration(LumoraMotion.MICRO).withEndAction {
                controls.visibility = View.GONE; controls.alpha = 1f
            }.start()
            zoomRow.animate().alpha(0f).setDuration(LumoraMotion.MICRO).withEndAction {
                zoomRow.visibility = View.GONE; zoomRow.alpha = 1f
            }.start()
        }
    }

    private fun togglePdfControls() {
        pdfControlsVisible = !pdfControlsVisible
        setPdfControlsVisible(pdfControlsVisible, animate = true)
    }

    private fun renderPdfPage(animate: Boolean = false) {
        val renderer = pdfRenderer ?: return
        val stage = pdfStage ?: return
        if (currentPage !in 0 until pageCount) return
        try {
            val page = renderer.openPage(currentPage)
            val screenW = resources.displayMetrics.widthPixels - dp(64)
            val targetW = (screenW * zoom).toInt().coerceAtLeast(320)
            val targetH = (targetW.toFloat() * page.height / page.width).toInt().coerceAtLeast(1)
            val bmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
            bmp.eraseColor(Color.WHITE)
            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            page.close()
            val iv = ImageView(this)
            iv.setImageBitmap(bmp)
            iv.adjustViewBounds = true
            iv.contentDescription = "PDF page ${currentPage + 1} of $pageCount. Tap to toggle controls."
            iv.setOnClickListener { togglePdfControls() }
            val old = currentPageView
            stage.addView(iv, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT))
            if (animate && old != null && !isReducedMotion()) {
                LumoraMotion.fadePageSwap(old, iv)
                old.postDelayed({
                    if (old.parent === stage && old !== currentPageView) stage.removeView(old)
                }, 420L)
            } else {
                old?.let { if (it.parent === stage) stage.removeView(it) }
                iv.alpha = 1f
            }
            currentPageView = iv
            findViewById<TextView>(R.id.tv_page_info).text = "${currentPage + 1} / $pageCount"
        } catch (e: Exception) {
            LumoraApp.showToast(this, "Page render failed: ${e.message}")
        }
    }

    private fun showImage(file: File) {
        try {
            val bmp = BitmapFactory.decodeFile(file.absolutePath)
            if (bmp == null) {
                findViewById<TextView>(R.id.tv_material_text).text = "Could not decode image."
                showExternalFallback(findViewById(R.id.btn_open_external))
                return
            }
            findViewById<TextView>(R.id.tv_material_text).visibility = View.GONE
            val iv = findViewById<ImageView>(R.id.iv_material_image)
            iv.visibility = View.VISIBLE
            iv.setImageBitmap(bmp)
            if (!viewed) markViewed(showToast = false)
        } catch (e: Exception) {
            findViewById<TextView>(R.id.tv_material_text).text = "Image error: ${e.message}"
        }
    }

    private fun openExternal(url: String) {
        if (url.isBlank()) return
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (e: ActivityNotFoundException) {
            LumoraApp.showToast(this, "No app available to open this file")
        } catch (e: Exception) {
            LumoraApp.showToast(this, "Could not open link: ${e.message}")
        }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun closePdf() {
        try { pdfRenderer?.close() } catch (_: Exception) {}
        try { pdfFd?.close() } catch (_: Exception) {}
        pdfRenderer = null; pdfFd = null
        pdfStage = null; currentPageView = null
    }

    override fun onDestroy() {
        super.onDestroy()
        closePdf()
        tts.shutdown()
    }
}
