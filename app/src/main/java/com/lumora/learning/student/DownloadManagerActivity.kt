package com.lumora.learning.student

import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.res.ResourcesCompat
import com.lumora.learning.R
import com.lumora.learning.common.BaseActivity
import com.lumora.learning.common.LumoraApp
import com.lumora.learning.common.LumoraMotion
import com.lumora.learning.common.Shimmers
import com.lumora.learning.common.UiKit
import com.lumora.learning.data.cache.DownloadManager
import com.lumora.learning.data.cache.LocalCache
import com.lumora.learning.data.cache.OfflineItem
import com.lumora.learning.data.cache.OfflineStore
import com.lumora.learning.data.supabase.Lesson
import com.lumora.learning.data.supabase.Subject

/**
 * 3-level selective offline Download Manager:
 * Storage summary -> Subject -> Lesson -> Materials tree with tri-state checkboxes
 * and a sticky bottom action bar. State stays in sync with DownloadManager.
 */
class DownloadManagerActivity : BaseActivity(), DownloadManager.Listener {

    private data class LessonGroup(val lesson: Lesson, val items: List<OfflineItem>)
    private data class SubjectGroup(val subject: Subject, val lessons: List<LessonGroup>)

    private var groups: List<SubjectGroup> = emptyList()
    private val requests = linkedMapOf<String, OfflineItem>()
    private val selected = linkedSetOf<String>()
    private val expandedSubjects = mutableSetOf<String>()
    private val expandedLessons = mutableSetOf<String>()
    private val offlineNow = mutableMapOf<String, OfflineItem?>()
    private val statusViews = mutableMapOf<String, TextView>()
    private var loaded = false
    private var barVisible = false
    private var lastPending = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_download_manager)
        applyAccessibility()

        findViewById<View>(R.id.btn_back).setOnClickListener { finish() }
        findViewById<View>(R.id.btn_refresh).setOnClickListener {
            LumoraMotion.bounceIcon(findViewById(R.id.btn_refresh))
            refreshFromDb()
            loadData(forceSkeleton = true)
        }
        findViewById<View>(R.id.btn_clear_unused).setOnClickListener { confirmClearUnused() }
        findViewById<View>(R.id.btn_remove_all).setOnClickListener { confirmRemoveAll() }
        findViewById<View>(R.id.btn_download_selected).setOnClickListener { applySelection() }
        buildSkeleton()
        loadData(forceSkeleton = true)
    }

    override fun onStart() {
        super.onStart()
        DownloadManager.addListener(this)
    }

    override fun onStop() {
        super.onStop()
        DownloadManager.removeListener(this)
    }

    private fun buildSkeleton() {
        val sk = findViewById<LinearLayout>(R.id.container_skeleton)
        if (sk.childCount > 0) return
        listOf(92, 72, 72, 96, 72).forEach { h ->
            val s = Shimmers.skeleton(this, h)
            sk.addView(s)
        }
    }

    private fun loadData(forceSkeleton: Boolean = false) {
        val skeleton = findViewById<View>(R.id.container_skeleton)
        val tree = findViewById<LinearLayout>(R.id.container_tree)
        if (forceSkeleton || !loaded) {
            skeleton.visibility = View.VISIBLE
            tree.visibility = View.GONE
        }
        runAsync({
            val subjects = try { OfflineStore.subjects(this) } catch (_: Exception) { OfflineStore.builtInSubjects() }
            val built = mutableListOf<SubjectGroup>()
            val allRequests = linkedMapOf<String, OfflineItem>()
            subjects.forEach { s ->
                val lessons = try { OfflineStore.lessons(this, s) } catch (_: Exception) { emptyList() }
                val quizJson = LocalCache.read(this, "questions_${s.id}") ?: "[]"
                val lg = lessons.map { l ->
                    val mats = try { OfflineStore.materials(this, s, l.id) } catch (_: Exception) { emptyList() }
                    val reqs = mutableListOf<OfflineItem>()
                    reqs.add(DownloadManager.buildLessonMdRequest(this, s.id, l))
                    reqs.add(DownloadManager.buildQuizPackRequest(this, s.id, l, quizJson))
                    mats.forEach { m -> reqs.add(DownloadManager.buildMaterialRequest(this, s.id, l.id, m)) }
                    reqs.forEach { req ->
                        if (req.sizeBytes <= 0 && req.inlineText.isNotBlank()) {
                            allRequests[req.itemId] = req.copy(sizeBytes = req.inlineText.toByteArray().size.toLong())
                        } else allRequests[req.itemId] = req
                    }
                    LessonGroup(l, reqs)
                }
                if (lg.isNotEmpty()) built.add(SubjectGroup(s, lg))
            }
            val dbItems = try { DownloadManager.getAll(this) } catch (_: Exception) { emptyList() }
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                groups = built
                requests.clear()
                requests.putAll(allRequests)
                offlineNow.clear()
                dbItems.forEach { offlineNow[it.itemId] = it }
                if (!loaded) {
                    // Default selection mirrors what is already saved or in flight.
                    selected.clear()
                    requests.keys.forEach { id ->
                        val st = offlineNow[id]?.status
                        if (st == "ready" || st == "queued" || st == "downloading") selected.add(id)
                    }
                }
                loaded = true
                renderSummary()
                renderTree()
                Shimmers.swap(skeleton, tree)
            }
        })
    }

    private fun refreshFromDb() {
        offlineNow.clear()
        try { DownloadManager.getAll(this).forEach { offlineNow[it.itemId] = it } } catch (_: Exception) {}
    }

    // ---------------- summary ----------------
    private fun renderSummary() {
        val summary = try { DownloadManager.storageSummary(this) } catch (_: Exception) {
            DownloadManager.StorageSummary(0, 0, emptyList())
        }
        findViewById<TextView>(R.id.tv_storage_total).text = "${LumoraApp.formatBytes(summary.totalBytes)} used"
        val extra = if (lastPending > 0) " · $lastPending downloading" else ""
        findViewById<TextView>(R.id.tv_storage_sub).text = "${summary.count} offline item(s) kept$extra"

        val bar = findViewById<LinearLayout>(R.id.storage_bar)
        bar.removeAllViews()
        val legend = findViewById<LinearLayout>(R.id.container_storage_legend)
        legend.removeAllViews()
        if (summary.totalBytes <= 0 || summary.bySubject.isEmpty()) {
            val empty = View(this).apply {
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT)
                setBackgroundColor(UiKit.tonal(this@DownloadManagerActivity))
            }
            bar.addView(empty)
            legend.addView(UiKit.text(this, "Nothing saved offline yet. Tick items below to download.", 12f, false, UiKit.inkSecondary(this)))
            return
        }
        val subjectNames = groups.associate { it.subject.id to it.subject.name }
        summary.bySubject.forEach { usage ->
            val name = subjectNames[usage.subjectId] ?: usage.subjectId
            val color = UiKit.subjectColor(this, name)
            val seg = View(this)
            val lp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, usage.bytes.toFloat().coerceAtLeast(1f))
            lp.marginEnd = UiKit.dp(this, 2)
            seg.layoutParams = lp
            seg.background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = UiKit.dp(this@DownloadManagerActivity, 6).toFloat()
                setColor(color)
            }
            bar.addView(seg)

            val row = UiKit.row(this)
            val dot = View(this).apply {
                layoutParams = LinearLayout.LayoutParams(UiKit.dp(this@DownloadManagerActivity, 10), UiKit.dp(this@DownloadManagerActivity, 10))
                background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(color) }
            }
            row.addView(dot)
            val label = UiKit.text(this, "$name · ${usage.count} item(s)", 12f, false, UiKit.inkSecondary(this))
            label.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = UiKit.dp(this@DownloadManagerActivity, 8)
            }
            row.addView(label)
            row.addView(UiKit.text(this, LumoraApp.formatBytes(usage.bytes), 12f, true, UiKit.ink(this)))
            row.setPadding(0, UiKit.dp(this, 4), 0, UiKit.dp(this, 2))
            legend.addView(row)
        }
    }

    // ---------------- tree ----------------
    private fun renderTree() {
        val container = findViewById<LinearLayout>(R.id.container_tree)
        container.removeAllViews()
        statusViews.clear()
        if (groups.isEmpty()) {
            container.addView(UiKit.emptyState(this, R.drawable.ic_download, "No subjects to download yet", "Once subjects and lessons are available, choose them here for offline use."))
            updateBar()
            return
        }
        groups.forEach { g -> container.addView(buildSubjectCard(g)) }
        updateBar()
    }

    private fun idsForSubject(g: SubjectGroup): List<String> = g.lessons.flatMap { it.items.map { r -> r.itemId } }
    private fun idsForLesson(l: LessonGroup): List<String> = l.items.map { it.itemId }

    private fun triState(ids: List<String>): Int {
        if (ids.isEmpty()) return 0
        val c = ids.count { it in selected }
        return when (c) { 0 -> 0; ids.size -> 2; else -> 1 }
    }

    private fun buildTriCheck(state: Int, onClick: () -> Unit): CheckBox {
        val cb = CheckBox(this)
        cb.buttonDrawable = null
        cb.text = ""
        cb.gravity = android.view.Gravity.CENTER
        cb.isClickable = true
        cb.isFocusable = true
        cb.layoutParams = LinearLayout.LayoutParams(UiKit.dp(this, 48), UiKit.dp(this, 48))
        cb.setPadding(UiKit.dp(this, 12), UiKit.dp(this, 12), UiKit.dp(this, 12), UiKit.dp(this, 12))
        cb.background = null
        val res = when (state) {
            2 -> R.drawable.ic_checkbox_on
            1 -> R.drawable.ic_checkbox_partial
            else -> R.drawable.ic_checkbox_off
        }
        try { cb.buttonDrawable = ResourcesCompat.getDrawable(resources, res, theme) } catch (_: Exception) {}
        cb.setOnClickListener { onClick() }
        LumoraMotion.bindPressScale(cb, 0.9f)
        return cb
    }

    private fun buildSubjectCard(g: SubjectGroup): View {
        val ids = idsForSubject(g)
        val expanded = g.subject.id in expandedSubjects
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(UiKit.cardBgRes(this@DownloadManagerActivity))
            setPadding(UiKit.dp(this@DownloadManagerActivity, 8), UiKit.dp(this@DownloadManagerActivity, 10), UiKit.dp(this@DownloadManagerActivity, 8), UiKit.dp(this@DownloadManagerActivity, 10))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = UiKit.dp(this@DownloadManagerActivity, 12)
            }
        }
        val header = UiKit.row(this)
        header.minimumHeight = UiKit.dp(this, 48)
        header.addView(buildTriCheck(triState(ids)) {
            if (triState(ids) == 2) selected.removeAll(ids.toSet()) else selected.addAll(ids)
            renderTree()
        })
        val icon = UiKit.icon(this, UiKit.subjectIcon(g.subject.name), 28, UiKit.subjectColor(this, g.subject.name))
        icon.layoutParams = LinearLayout.LayoutParams(UiKit.dp(this, 28), UiKit.dp(this, 28)).apply {
            marginStart = UiKit.dp(this@DownloadManagerActivity, 4)
            marginEnd = UiKit.dp(this@DownloadManagerActivity, 12)
        }
        header.addView(icon)
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        col.addView(UiKit.text(this, g.subject.name, 16f, true, UiKit.ink(this)))
        val readyCount = ids.count { offlineNow[it]?.status == "ready" }
        val pendingCount = ids.count { offlineNow[it]?.status in listOf("queued", "downloading") }
        col.addView(UiKit.text(this, "${g.lessons.size} lesson(s) · $readyCount saved" + if (pendingCount > 0) " · $pendingCount downloading" else "", 12f, false, UiKit.inkSecondary(this)))
        header.addView(col)
        val chev = UiKit.icon(this, if (expanded) R.drawable.ic_chevron_up else R.drawable.ic_chevron_down, 24, UiKit.inkSecondary(this))
        chev.layoutParams = LinearLayout.LayoutParams(UiKit.dp(this, 48), UiKit.dp(this, 48))
        chev.setPadding(UiKit.dp(this, 12), UiKit.dp(this, 12), UiKit.dp(this, 12), UiKit.dp(this, 12))
        header.addView(chev)
        header.isClickable = true
        LumoraMotion.bindPressScale(header, 0.99f)
        header.setOnClickListener {
            if (expanded) expandedSubjects.remove(g.subject.id) else expandedSubjects.add(g.subject.id)
            renderTree()
        }
        card.addView(header)

        if (expanded) g.lessons.forEach { lg -> card.addView(buildLessonBlock(g.subject, lg)) }
        return card
    }

    private fun buildLessonBlock(subject: Subject, lg: LessonGroup): View {
        val ids = idsForLesson(lg)
        val expanded = lg.lesson.id in expandedLessons
        val wrap = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(UiKit.tonalBgRes(this@DownloadManagerActivity))
            setPadding(UiKit.dp(this@DownloadManagerActivity, 4), UiKit.dp(this@DownloadManagerActivity, 4), UiKit.dp(this@DownloadManagerActivity, 4), UiKit.dp(this@DownloadManagerActivity, 6))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                topMargin = UiKit.dp(this@DownloadManagerActivity, 8)
            }
        }
        val header = UiKit.row(this)
        header.minimumHeight = UiKit.dp(this, 48)
        header.addView(buildTriCheck(triState(ids)) {
            if (triState(ids) == 2) selected.removeAll(ids.toSet()) else selected.addAll(ids)
            renderTree()
        })
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
            marginStart = UiKit.dp(this@DownloadManagerActivity, 4)
        }
        col.addView(UiKit.text(this, lg.lesson.chapterTitle, 15f, true, UiKit.ink(this)))
        val reqCount = lg.items.count { it.itemId !in listOf("lesson_md_${lg.lesson.id}", "quiz_pack_${lg.lesson.id}") }
        val readyCount = ids.count { offlineNow[it]?.status == "ready" }
        col.addView(UiKit.text(this, "Lesson .md + quiz pack + $reqCount material(s) · $readyCount/${ids.size} saved", 11f, false, UiKit.inkSecondary(this)))
        header.addView(col)
        val chev = UiKit.icon(this, if (expanded) R.drawable.ic_chevron_up else R.drawable.ic_chevron_down, 20, UiKit.inkSecondary(this))
        chev.layoutParams = LinearLayout.LayoutParams(UiKit.dp(this, 48), UiKit.dp(this, 48))
        chev.setPadding(UiKit.dp(this, 12), UiKit.dp(this, 12), UiKit.dp(this, 12), UiKit.dp(this, 12))
        header.addView(chev)
        header.isClickable = true
        header.setOnClickListener {
            if (expanded) expandedLessons.remove(lg.lesson.id) else expandedLessons.add(lg.lesson.id)
            renderTree()
        }
        wrap.addView(header)
        if (expanded) lg.items.forEach { req -> wrap.addView(buildItemRow(subject, lg.lesson, req)) }
        return wrap
    }

    private fun itemTypeLabel(type: String): String = when (type) {
        "lesson_md" -> "LESSON"
        "quiz_pack" -> "QUIZ"
        "markdown" -> "MARKDOWN"
        "pdf" -> "PDF"
        "image" -> "IMAGE"
        "note" -> "NOTE"
        "link" -> "LINK"
        "document" -> "DOC"
        else -> type.uppercase()
    }

    private fun itemIcon(type: String): Int = when (type) {
        "lesson_md", "markdown", "note" -> R.drawable.ic_markdown
        "quiz_pack" -> R.drawable.ic_quiz
        "pdf", "document" -> R.drawable.ic_lesson
        "image" -> R.drawable.ic_image
        "link" -> R.drawable.ic_link
        else -> R.drawable.ic_download
    }

    private fun estimateSize(req: OfflineItem): Long {
        val saved = offlineNow[req.itemId]
        if (saved?.status == "ready" && saved.sizeBytes > 0) return saved.sizeBytes
        if (req.sizeBytes > 0) return req.sizeBytes
        if (req.inlineText.isNotBlank()) return req.inlineText.toByteArray().size.toLong()
        return 0
    }

    private fun statusTextFor(req: OfflineItem): String {
        return when (offlineNow[req.itemId]?.status) {
            "ready" -> if (DownloadManager.needsUpdate(this, req.itemId, req.remoteUpdatedAt)) "Update available" else "✓ Offline"
            "queued" -> "Queued…"
            "downloading" -> "Downloading ${DownloadManager.progressFor(req.itemId)}%"
            "paused" -> "Paused"
            "error" -> "Failed · tap to retry"
            else -> "Not saved"
        }
    }

    private fun statusColorFor(req: OfflineItem): Int {
        return when (offlineNow[req.itemId]?.status) {
            "ready" -> if (DownloadManager.needsUpdate(this, req.itemId, req.remoteUpdatedAt)) UiKit.warning(this) else UiKit.success(this)
            "downloading", "queued" -> UiKit.primary(this)
            "paused", "error" -> UiKit.warning(this)
            else -> UiKit.inkSecondary(this)
        }
    }

    private fun buildItemRow(subject: Subject, lesson: Lesson, req: OfflineItem): View {
        val row = UiKit.row(this)
        row.setPadding(UiKit.dp(this, 8), 0, 0, 0)
        row.minimumHeight = UiKit.dp(this, 48)
        row.addView(UiKit.icon(this, itemIcon(req.materialType), 20, UiKit.inkSecondary(this)))
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
            marginStart = UiKit.dp(this@DownloadManagerActivity, 10)
            topMargin = UiKit.dp(this@DownloadManagerActivity, 6)
            bottomMargin = UiKit.dp(this@DownloadManagerActivity, 6)
        }
        col.addView(UiKit.text(this, req.title, 13f, true, UiKit.ink(this)))
        val meta = buildString {
            append(itemTypeLabel(req.materialType))
            val sz = estimateSize(req)
            if (sz > 0) append(" · ${LumoraApp.formatBytes(sz)}")
            append(" · ")
            append(statusTextFor(req))
        }
        val tvMeta = UiKit.text(this, meta, 11f, false, statusColorFor(req))
        statusViews[req.itemId] = tvMeta
        col.addView(tvMeta)
        row.addView(col)
        row.addView(buildTriCheck(if (req.itemId in selected) 2 else 0) {
            if (req.itemId in selected) selected.remove(req.itemId) else selected.add(req.itemId)
            renderTree()
        })
        row.setOnClickListener {
            val saved = offlineNow[req.itemId]
            if (saved?.status == "paused" || saved?.status == "error") {
                DownloadManager.resume(this, req.itemId)
                LumoraApp.showToast(this, "Retrying download")
            } else if (saved?.status == "ready" && DownloadManager.needsUpdate(this, req.itemId, req.remoteUpdatedAt)) {
                DownloadManager.enqueue(this, req)
                selected.add(req.itemId)
                LumoraApp.showToast(this, "Updating offline copy")
            }
        }
        return row
    }

    // ---------------- selection / action bar ----------------
    private fun needsDownload(id: String): Boolean {
        val req = requests[id] ?: return false
        return when (offlineNow[id]?.status) {
            null -> true
            "ready" -> DownloadManager.needsUpdate(this, id, req.remoteUpdatedAt)
            "queued", "downloading" -> false
            else -> true
        }
    }

    private fun readyOrActiveIds(): Set<String> = requests.keys.filter {
        val st = offlineNow[it]?.status
        st == "ready" || st == "queued" || st == "downloading"
    }.toSet()

    private fun updateBar() {
        val bar = findViewById<View>(R.id.download_bar)
        if (!loaded) return
        val active = readyOrActiveIds()
        val adds = selected.filter { needsDownload(it) }
        val removes = active.filter { it !in selected }
        if (adds.isEmpty() && removes.isEmpty()) {
            if (barVisible) {
                LumoraMotion.slideDownOut(bar)
                barVisible = false
            }
            return
        }
        val addSize = adds.sumOf { estimateSize(requests[it]!!) }
        val summary = buildString {
            append("${adds.size} to download")
            if (addSize > 0) append(" (${LumoraApp.formatBytes(addSize)})")
            if (removes.isNotEmpty()) append(" · ${removes.size} to remove")
        }
        findViewById<TextView>(R.id.tv_selection_summary).text = summary
        findViewById<Button>(R.id.btn_download_selected).text = when {
            adds.isNotEmpty() && removes.isEmpty() -> "Download ${adds.size} items · ${if (addSize > 0) LumoraApp.formatBytes(addSize) else "…"}"
            adds.isEmpty() -> "Remove ${removes.size} item(s)"
            else -> "Apply · ↓${adds.size} ↑${removes.size}"
        }
        if (!barVisible) {
            LumoraMotion.slideUpIn(bar, 24, LumoraMotion.STANDARD)
            barVisible = true
        } else bar.visibility = View.VISIBLE
    }

    private fun applySelection() {
        val active = readyOrActiveIds()
        val adds = selected.filter { needsDownload(it) }
        val removes = active.filter { it !in selected }
        adds.forEach { id -> requests[id]?.let { DownloadManager.enqueue(this, it) } }
        removes.forEach { id -> DownloadManager.remove(this, id) }
        if (adds.isNotEmpty()) LumoraApp.showToast(this, "Queued ${adds.size} offline download(s)")
        if (removes.isNotEmpty()) LumoraApp.showToast(this, "Removed ${removes.size} offline item(s)")
        refreshFromDb()
        renderSummary()
        renderTree()
    }

    // ---------------- confirmations ----------------
    private fun confirmClearUnused() {
        styledDialog()
            .setTitle("Clear unused storage?")
            .setMessage("Remove offline items no longer linked to any subject, lesson or material in this list. Other downloads stay untouched.")
            .setPositiveButton("Clear unused") { _, _ ->
                val valid = requests.keys
                runAsync({
                    DownloadManager.removeUnused(this, valid)
                    runOnUiThread {
                        if (isFinishing || isDestroyed) return@runOnUiThread
                        LumoraApp.showToast(this, "Unused offline files cleared")
                        refreshFromDb(); renderSummary(); renderTree()
                    }
                })
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun confirmRemoveAll() {
        styledDialog()
            .setTitle("Remove all downloads?")
            .setMessage("Delete every offline file from private app storage, including lesson notes, materials and quiz packs? You'll need internet to download them again.")
            .setPositiveButton("Remove all") { _, _ ->
                DownloadManager.clearAll(this)
                selected.clear()
                offlineNow.clear()
                lastPending = 0
                LumoraApp.showToast(this, "Offline downloads removed")
                renderSummary(); renderTree() // renderSummary reads DB
                renderSummary()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    // ---------------- listener ----------------
    override fun onDownloadStateChanged(itemId: String, item: OfflineItem?, progress: Int, pendingCount: Int) {
        lastPending = pendingCount
        offlineNow[itemId] = item
        if (item == null) selected.remove(itemId)
        val req = requests[itemId]
        statusViews[itemId]?.let { tv ->
            if (req != null) {
                tv.text = statusTextFor(req)
                tv.setTextColor(statusColorFor(req))
            }
        }
        renderSummary()
        updateBar()
    }

    override fun onResume() {
        super.onResume()
        if (loaded) {
            refreshFromDb()
            renderSummary()
            renderTree()
        }
    }
}
