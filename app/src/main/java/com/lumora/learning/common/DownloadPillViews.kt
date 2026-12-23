package com.lumora.learning.common

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.lumora.learning.PreferencesManager
import com.lumora.learning.R
import com.lumora.learning.data.cache.DownloadManager
import com.lumora.learning.data.cache.OfflineItem
import com.lumora.learning.data.cache.OfflineStore
import com.lumora.learning.data.supabase.Lesson
import com.lumora.learning.data.supabase.StudyMaterial

/** Shared download state label + formatting used by pills and lists. */
object DownloadUi {
    fun formatSize(bytes: Long): String = when {
        bytes <= 0L -> ""
        bytes >= 1024L * 1024L -> String.format("%.1f MB", bytes / (1024.0 * 1024.0))
        bytes >= 1024L -> String.format("%.0f KB", bytes / 1024.0)
        else -> "$bytes B"
    }

    fun sizeLabel(m: StudyMaterial): String {
        val explicit = formatSize(m.fileSizeBytes)
        if (explicit.isNotBlank()) return explicit
        val inline = when (m.materialType.lowercase()) {
            "note", "markdown" -> m.noteText
            "link" -> m.externalUrl
            else -> ""
        }
        return formatSize(inline.toByteArray().size.toLong())
    }
}

/**
 * Pill showing a material's offline state:
 *   ↓ 1.4 MB -> circular progress -> ✓ Offline (tap to remove) / Update ↑ (remote changed)
 * Self-registers as a DownloadManager listener while attached so it refreshes live.
 */
class MaterialDownloadPill(context: Context) : LinearLayout(context), DownloadManager.Listener {
    private val progress: ProgressBar
    private val label: TextView
    private var material: StudyMaterial? = null
    private var subjectId = ""
    private var lessonId = ""
    private var attachedListener = false

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER
        minimumHeight = UiKit.dp(context, 40)
        setPadding(UiKit.dp(context, 12), UiKit.dp(context, 6), UiKit.dp(context, 12), UiKit.dp(context, 6))
        setBackgroundResource(R.drawable.bg_download_pill)
        isClickable = true
        isFocusable = true
        progress = ProgressBar(context, null, android.R.attr.progressBarStyleSmall).apply {
            indeterminateTintList = ColorStateList.valueOf(UiKit.primary(context))
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(UiKit.dp(context, 16), UiKit.dp(context, 16)).apply {
                marginEnd = UiKit.dp(context, 6)
            }
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        label = TextView(context).apply {
            textSize = 12f
            setTextColor(UiKit.ink(context))
            try { typeface = ResourcesCompat.getFont(context, R.font.lexend_semibold) } catch (_: Exception) { setTypeface(null, Typeface.BOLD) }
        }
        addView(progress)
        addView(label)
        AccessibilityStyler.applyToView(context, this)
        LumoraMotion.bindPressScale(this, 0.96f)
    }

    fun bind(m: StudyMaterial, subjectId: String, lessonId: String) {
        this.material = m
        this.subjectId = subjectId
        this.lessonId = lessonId
        setOnClickListener { handleClick() }
        setOnLongClickListener { handleLongClick(); true }
        refresh()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (!attachedListener) {
            DownloadManager.addListener(this)
            attachedListener = true
        }
        refresh()
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        if (attachedListener) {
            DownloadManager.removeListener(this)
            attachedListener = false
        }
    }

    override fun onDownloadStateChanged(itemId: String, item: OfflineItem?, progress: Int, pendingCount: Int) {
        val m = material ?: return
        if (itemId == m.id) refresh()
    }

    private fun refresh() {
        val m = material ?: return
        val ctx = context
        val item = try { DownloadManager.getItem(ctx, m.id) } catch (_: Exception) { null }
        val hasRemote = m.storagePath.isNotBlank() || m.externalUrl.startsWith("http")
        val inlineOk = m.materialType.lowercase() in listOf("note", "markdown", "link")
        val canDownload = hasRemote || inlineOk
        val sizeTxt = DownloadUi.sizeLabel(m)
        progress.visibility = View.GONE
        when {
            item == null -> {
                if (!canDownload) {
                    label.text = "Not downloadable"
                    isEnabled = false
                    alpha = 0.7f
                } else {
                    label.text = if (sizeTxt.isNotBlank() && hasRemote) "↓ $sizeTxt" else "↓ Download"
                    isEnabled = true
                    alpha = 1f
                }
            }
            item.status == "ready" -> {
                if (DownloadManager.needsUpdate(ctx, m.id, m.updatedAt)) {
                    label.text = "Update ↑"
                    label.setTextColor(UiKit.accent(ctx))
                } else {
                    label.text = "✓ Offline"
                    label.setTextColor(if (PreferencesManager.isHighContrast()) UiKit.ink(ctx) else UiKit.success(ctx))
                }
                isEnabled = true; alpha = 1f
            }
            item.status == "queued" -> {
                label.text = "Queued"
                label.setTextColor(UiKit.inkSecondary(ctx))
                isEnabled = true; alpha = 1f
            }
            item.status == "downloading" -> {
                progress.visibility = View.VISIBLE
                val p = DownloadManager.progressFor(m.id).let { if (it <= 0) progressValue() else it }
                label.text = if (p > 0) "Downloading $p%" else "Downloading…"
                label.setTextColor(UiKit.primary(ctx))
                isEnabled = true; alpha = 1f
            }
            item.status == "paused" -> {
                label.text = "Paused · Resume"
                label.setTextColor(UiKit.warning(ctx))
                isEnabled = true; alpha = 1f
            }
            item.status == "error" -> {
                label.text = "Retry ↓"
                label.setTextColor(UiKit.danger(ctx))
                isEnabled = true; alpha = 1f
            }
            else -> {
                label.text = "↓ Download"
                isEnabled = true; alpha = 1f
            }
        }
        contentDescription = "Offline download: ${m.title}, ${label.text}"
    }

    private fun progressValue(): Int = try {
        DownloadManager.progressFor(material?.id ?: "")
    } catch (_: Exception) { 0 }

    private fun handleClick() {
        val m = material ?: return
        val ctx = context
        if (!isEnabled) return
        val item = try { DownloadManager.getItem(ctx, m.id) } catch (_: Exception) { null }
        when {
            item == null -> {
                DownloadManager.enqueueMaterial(ctx, subjectId, lessonId, m, force = false)
                LumoraApp.showToast(ctx, "Downloading ${m.title}…")
            }
            item.status == "ready" -> {
                if (DownloadManager.needsUpdate(ctx, m.id, m.updatedAt)) {
                    DownloadManager.enqueueMaterial(ctx, subjectId, lessonId, m, force = true)
                    LumoraApp.showToast(ctx, "Updating ${m.title}…")
                } else {
                    DownloadManager.remove(ctx, m.id)
                    LumoraApp.showToast(ctx, "Removed offline copy of ${m.title}")
                    LumoraMotion.pop(this, 0.96f)
                }
            }
            item.status == "downloading" -> {
                DownloadManager.pause(ctx, m.id)
            }
            item.status == "queued" -> {
                DownloadManager.pause(ctx, m.id)
            }
            item.status == "paused" || item.status == "error" -> {
                DownloadManager.resume(ctx, m.id)
            }
            else -> DownloadManager.enqueueMaterial(ctx, subjectId, lessonId, m, force = true)
        }
    }

    private fun handleLongClick() {
        val m = material ?: return
        val ctx = context
        val item = try { DownloadManager.getItem(ctx, m.id) } catch (_: Exception) { null }
        if (item == null) return
        if (item.status == "ready") {
            DownloadManager.remove(ctx, m.id)
            LumoraApp.showToast(ctx, "Removed offline copy of ${m.title}")
        } else {
            DownloadManager.remove(ctx, m.id)
            LumoraApp.showToast(ctx, "Download cancelled")
        }
    }
}

/**
 * Per-lesson Offline Bundle toggle pill: queues lesson .md + required materials + quiz pack.
 * Shows live progress and flips to "✓ Bundle" when ready; tap when ready removes the bundle.
 */
class LessonBundleToggle(context: Context) : LinearLayout(context), DownloadManager.Listener {
    private val progress: ProgressBar
    private val label: TextView
    private var lesson: Lesson? = null
    private var subjectId = ""
    private var materials: List<StudyMaterial> = emptyList()
    private var quizJson: String = "[]"
    private var attachedListener = false
    private var onStateChanged: (() -> Unit)? = null

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER
        minimumHeight = UiKit.dp(context, 44)
        setPadding(UiKit.dp(context, 14), UiKit.dp(context, 8), UiKit.dp(context, 14), UiKit.dp(context, 8))
        setBackgroundResource(R.drawable.bg_download_pill)
        isClickable = true
        isFocusable = true
        progress = ProgressBar(context, null, android.R.attr.progressBarStyleSmall).apply {
            indeterminateTintList = ColorStateList.valueOf(UiKit.primary(context))
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(UiKit.dp(context, 16), UiKit.dp(context, 16)).apply {
                marginEnd = UiKit.dp(context, 6)
            }
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        label = TextView(context).apply {
            textSize = 12f
            setTextColor(UiKit.ink(context))
            try { typeface = ResourcesCompat.getFont(context, R.font.lexend_semibold) } catch (_: Exception) { setTypeface(null, Typeface.BOLD) }
        }
        addView(progress)
        addView(label)
        AccessibilityStyler.applyToView(context, this)
        LumoraMotion.bindPressScale(this, 0.96f)
    }

    fun bind(lesson: Lesson, subjectId: String, materials: List<StudyMaterial>, quizJson: String, onStateChanged: (() -> Unit)? = null) {
        this.lesson = lesson
        this.subjectId = subjectId
        this.materials = materials
        this.quizJson = quizJson.ifBlank { "[]" }
        this.onStateChanged = onStateChanged
        setOnClickListener { toggle() }
        refresh()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (!attachedListener) {
            DownloadManager.addListener(this)
            attachedListener = true
        }
        refresh()
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        if (attachedListener) {
            DownloadManager.removeListener(this)
            attachedListener = false
        }
    }

    override fun onDownloadStateChanged(itemId: String, item: OfflineItem?, progress: Int, pendingCount: Int) {
        val l = lesson ?: return
        if (itemId == "lesson_md_${l.id}" || itemId == "quiz_pack_${l.id}" || itemId in materials.map { it.id } || item?.lessonId == l.id) {
            refresh()
        }
    }

    private fun refresh() {
        val l = lesson ?: return
        val ctx = context
        val items = try { DownloadManager.getAllForLesson(ctx, l.id) } catch (_: Exception) { emptyList() }
        val required = materials.filter { it.isRequired }
        val mdId = "lesson_md_${l.id}"
        val quizId = "quiz_pack_${l.id}"
        val requiredIds = required.map { it.id }
        val allIds = requiredIds + mdId + quizId
        val readyCount = allIds.count { id -> items.any { it.itemId == id && it.status == "ready" } }
        val active = items.any { it.itemId in allIds && it.status in listOf("queued", "downloading") }
        val failed = items.any { it.itemId in allIds && it.status == "error" }
        progress.visibility = if (active) View.VISIBLE else View.GONE
        when {
            readyCount == allIds.size && allIds.isNotEmpty() -> {
                label.text = "✓ Offline bundle"
                label.setTextColor(if (PreferencesManager.isHighContrast()) UiKit.ink(ctx) else UiKit.success(ctx))
            }
            active -> {
                label.text = "Saving bundle $readyCount/${allIds.size}…"
                label.setTextColor(UiKit.primary(ctx))
            }
            failed -> {
                label.text = "Retry bundle"
                label.setTextColor(UiKit.danger(ctx))
            }
            readyCount > 0 -> {
                label.text = "Bundle $readyCount/${allIds.size}"
                label.setTextColor(UiKit.inkSecondary(ctx))
            }
            else -> {
                label.text = "↓ Offline bundle"
                label.setTextColor(UiKit.ink(ctx))
            }
        }
        contentDescription = "Offline bundle for ${l.chapterTitle}: ${label.text}"
    }

    private fun toggle() {
        val l = lesson ?: return
        val ctx = context
        val requiredIds = materials.filter { it.isRequired }.map { it.id }
        val complete = DownloadManager.isLessonBundleComplete(ctx, l.id, requiredIds)
        if (complete) {
            DownloadManager.removeBundleItems(ctx, l.id)
            LumoraApp.showToast(ctx, "Offline bundle removed")
            LumoraMotion.pop(this, 0.96f)
        } else {
            // pause/remove any failed/paused leftovers for a clean re-queue
            val existing = DownloadManager.getAllForLesson(ctx, l.id)
            existing.filter { it.status == "paused" || it.status == "error" || it.status == "queued" || it.status == "downloading" }.forEach {
                DownloadManager.remove(ctx, it.itemId)
            }
            val count = DownloadManager.enqueueLessonBundle(ctx, subjectId, l, materials, quizJson.ifBlank { "[]" })
            LumoraApp.showToast(ctx, if (count > 0) "Queued offline bundle ($count items)" else "Bundle already offline")
        }
        refresh()
        onStateChanged?.invoke()
    }
}
