package com.lumora.learning.reader

import com.lumora.learning.SpeechHelper

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.lumora.learning.R
import com.lumora.learning.common.BaseActivity
import com.lumora.learning.common.LumoraApp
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_material_reader)
        tts = SpeechHelper(this)
        applyAccessibility()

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

        ReaderControls.bind(this, window.decorView, tts) { readableText() }

        updateViewedUi()
        findViewById<View>(R.id.btn_mark_viewed).setOnClickListener { markViewed(showToast = true) }

        renderContent()
    }

    private fun readableText(): String {
        return when (materialType) {
            "note" -> noteText.ifBlank { materialTitle }
            "link" -> "$materialTitle. Link: $externalUrl"
            "pdf" -> if (pageCount > 0) "$materialTitle. PDF document with $pageCount pages. Current page ${currentPage + 1}." else "$materialTitle. PDF document."
            "image" -> "$materialTitle. Image study material."
            else -> noteText.ifBlank { "$materialTitle. Open externally to read." }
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

        when (materialType.lowercase()) {
            "note" -> {
                tv.visibility = View.VISIBLE
                tv.text = noteText.ifBlank { "No notes provided." }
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
                val cached = File(getExternalFilesDirCompat(), "materials/${safeName()}.pdf")
                if (cached.exists() && cached.length() > 0) {
                    pdfFile = cached
                    openPdf(cached)
                } else if (storagePath.isNotBlank() && SupabaseRepository.isConfigured()) {
                    downloadThenOpenPdf(cached)
                } else if (externalUrl.isNotBlank()) {
                    tv.text = "PDF isn't cached offline. Tap \"Open Externally\" to view."
                    btnExternal.visibility = View.VISIBLE
                    btnExternal.text = "Open Externally"
                    btnExternal.setOnClickListener { openExternal(externalUrl) }
                } else {
                    tv.text = "PDF file is not available. Ask your teacher to re-upload, or check your connection."
                }
            }
            "image" -> {
                tv.visibility = View.VISIBLE
                tv.text = "Loading image…"
                val cached = File(getExternalFilesDirCompat(), "materials/${safeName()}.img")
                if (cached.exists() && cached.length() > 0) {
                    showImage(cached)
                } else if (storagePath.isNotBlank() && SupabaseRepository.isConfigured()) {
                    runAsync({
                        val bytes = SupabaseClient.download("study-materials", storagePath, com.lumora.learning.PreferencesManager.getAccessToken() ?: "")
                        if (bytes != null && bytes.isNotEmpty()) {
                            cached.parentFile?.mkdirs()
                            cached.writeBytes(bytes)
                            runOnUiThread { showImage(cached) }
                        } else runOnUiThread { tv.text = "Could not download image."; showExternalFallback(btnExternal) }
                    })
                } else {
                    tv.text = "Image not cached offline."
                    showExternalFallback(btnExternal)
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
            val token = com.lumora.learning.PreferencesManager.getAccessToken() ?: ""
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
            findViewById<View>(R.id.pdf_controls).visibility = View.VISIBLE
            findViewById<View>(R.id.pdf_zoom_row).visibility = View.VISIBLE
            findViewById<View>(R.id.pdf_scroll).visibility = View.VISIBLE
            findViewById<View>(R.id.btn_prev_page).setOnClickListener {
                if (currentPage > 0) { currentPage--; renderPdfPage() }
            }
            findViewById<View>(R.id.btn_next_page).setOnClickListener {
                if (currentPage < pageCount - 1) { currentPage++; renderPdfPage() }
            }
            findViewById<View>(R.id.btn_zoom_in).setOnClickListener {
                zoom = (zoom + 0.25f).coerceAtMost(3.0f); renderPdfPage()
            }
            findViewById<View>(R.id.btn_zoom_out).setOnClickListener {
                zoom = (zoom - 0.25f).coerceAtLeast(1.0f); renderPdfPage()
            }
            renderPdfPage()
            if (!viewed) markViewed(showToast = false)
        } catch (e: Exception) {
            tv.visibility = View.VISIBLE
            tv.text = "Could not open PDF: ${e.message}"
            showExternalFallback(findViewById(R.id.btn_open_external))
        }
    }

    private fun renderPdfPage() {
        val renderer = pdfRenderer ?: return
        val container = findViewById<LinearLayout>(R.id.container_pdf)
        container.removeAllViews()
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
            iv.contentDescription = "PDF page ${currentPage + 1} of $pageCount"
            container.addView(iv)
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
    }

    override fun onDestroy() {
        super.onDestroy()
        closePdf()
        tts.shutdown()
    }
}
