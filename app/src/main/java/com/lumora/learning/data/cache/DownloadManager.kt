package com.lumora.learning.data.cache

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import com.lumora.learning.BuildConfig
import com.lumora.learning.PreferencesManager
import com.lumora.learning.data.supabase.Lesson
import com.lumora.learning.data.supabase.StudyMaterial
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.min

/**
 * Selective offline download manager:
 * - Streams files with OkHttp to private app storage filesDir/offline/<subject>/<lesson>/<item>.<ext>
 * - Bounded queue (max 2 concurrent), ~100ms throttled byte progress
 * - Writes to .part and atomically renames on completion
 * - Supports pause / cancel / retry / remove, update detection via remote updated_at
 * - Auto-caches lightweight lesson markdown + quiz packs without downloading large PDFs
 */
object DownloadManager {
    private const val TAG = "LumoraDownload"
    private const val MAX_CONCURRENT = 2
    private const val STORAGE_BUCKET = "study-materials"
    private const val MIN_PROGRESS_MS = 100L

    data class SubjectUsage(val subjectId: String, val bytes: Long, val count: Int)
    data class StorageSummary(val totalBytes: Long, val count: Int, val bySubject: List<SubjectUsage>)

    interface Listener {
        fun onDownloadStateChanged(itemId: String, item: OfflineItem?, progress: Int, pendingCount: Int)
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    private val executor = Executors.newFixedThreadPool(MAX_CONCURRENT)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val listeners = CopyOnWriteArrayList<Listener>()

    private val queue = ArrayDeque<String>()
    private val active = ConcurrentHashMap.newKeySet<String>()
    private val activeCalls = ConcurrentHashMap<String, Call>()
    private val progressMap = ConcurrentHashMap<String, Int>()
    private val manualPause = ConcurrentHashMap.newKeySet<String>()
    private val removed = ConcurrentHashMap.newKeySet<String>()
    private val lock = Any()
    private val dispatchScheduled = AtomicInteger(0)

    fun addListener(l: Listener) {
        if (!listeners.contains(l)) listeners.add(l)
    }

    fun removeListener(l: Listener) {
        listeners.remove(l)
    }

    private fun db(ctx: Context): OfflineDbHelper = OfflineDbHelper.get(ctx)

    private fun notifyChanged(ctx: Context, itemId: String) {
        val item = try { db(ctx).getItem(itemId) } catch (_: Exception) { null }
        val prog = progressMap[itemId] ?: 0
        val pending = try { db(ctx).pendingCount() } catch (_: Exception) { 0 }
        mainHandler.post {
            listeners.forEach {
                try { it.onDownloadStateChanged(itemId, item, prog, pending) } catch (_: Exception) {}
            }
        }
    }

    private fun supabaseUrl(path: String): String {
        val base = BuildConfig.SUPABASE_URL.trimEnd('/')
        val encoded = path.split("/").joinToString("/") { URLEncoder.encode(it, "UTF-8").replace("+", "%20") }
        return "$base/storage/v1/object/$STORAGE_BUCKET/$encoded"
    }

    private fun safeSeg(s: String): String = s.replace(Regex("[^A-Za-z0-9._-]"), "_").take(80).ifBlank { "item" }

    private fun extensionFor(type: String, remotePath: String, title: String): String {
        val fromPath = (remotePath.substringAfterLast('.', "") .ifBlank { title.substringAfterLast('.', "") }).lowercase()
        val cleaned = fromPath.filter { it.isLetterOrDigit() }.take(6)
        return when (type.lowercase()) {
            "lesson_md", "markdown", "note" -> "md"
            "quiz_pack" -> "json"
            "link" -> "txt"
            "pdf" -> "pdf"
            "image" -> if (cleaned in listOf("png", "jpg", "jpeg", "webp", "gif")) cleaned else "jpg"
            "document" -> if (cleaned.isNotBlank() && cleaned.length <= 5) cleaned else "bin"
            else -> if (cleaned.isNotBlank() && cleaned.length <= 5) cleaned else "bin"
        }
    }

    fun offlinePath(ctx: Context, subjectId: String, lessonId: String, itemId: String, ext: String): File {
        val dir = File(File(ctx.filesDir, "offline"), "${safeSeg(subjectId)}/${safeSeg(lessonId)}")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "${safeSeg(itemId)}.$ext")
    }

    // ---------------- request builders ----------------
    fun buildMaterialRequest(ctx: Context, subjectId: String, lessonId: String, m: StudyMaterial): OfflineItem {
        val ext = extensionFor(m.materialType, m.storagePath, m.title)
        val path = offlinePath(ctx, subjectId, lessonId.ifBlank { "general" }, m.id, ext)
        val inline = when (m.materialType.lowercase()) {
            "note" -> m.noteText
            "markdown" -> if (m.storagePath.isBlank()) m.noteText else ""
            "link" -> m.externalUrl.ifBlank { m.noteText }
            else -> ""
        }
        return OfflineItem(
            itemId = m.id,
            subjectId = subjectId,
            lessonId = lessonId.ifBlank { "general" },
            materialType = m.materialType.lowercase(),
            title = m.title,
            localPath = path.absolutePath,
            remotePath = m.storagePath,
            externalUrl = m.externalUrl,
            inlineText = inline,
            sizeBytes = m.fileSizeBytes,
            remoteUpdatedAt = m.updatedAt,
            status = "queued",
            downloadedAt = 0,
            isRequired = m.isRequired
        )
    }

    fun lessonMarkdownText(lesson: Lesson): String {
        if (lesson.contentMarkdown.isNotBlank()) return lesson.contentMarkdown
        return buildString {
            if (lesson.summary.isNotBlank()) { appendLine("# ${lesson.chapterTitle}"); appendLine(); appendLine(lesson.summary); appendLine() }
            else appendLine("# ${lesson.chapterTitle}")
            if (lesson.keyConcepts.isNotEmpty()) {
                appendLine(); appendLine("## Key Concepts"); lesson.keyConcepts.forEach { appendLine("- $it") }
            }
            if (lesson.examples.isNotEmpty()) {
                appendLine(); appendLine("## Worked Examples"); lesson.examples.forEach { appendLine("- $it") }
            }
        }.trim()
    }

    fun buildLessonMdRequest(ctx: Context, subjectId: String, lesson: Lesson): OfflineItem {
        val itemId = "lesson_md_${lesson.id}"
        val path = offlinePath(ctx, subjectId, lesson.id, itemId, "md")
        return OfflineItem(
            itemId = itemId,
            subjectId = subjectId,
            lessonId = lesson.id,
            materialType = "lesson_md",
            title = lesson.chapterTitle,
            localPath = path.absolutePath,
            inlineText = lessonMarkdownText(lesson),
            remoteUpdatedAt = lesson.updatedAt,
            status = "queued",
            isRequired = true
        )
    }

    fun buildQuizPackRequest(ctx: Context, subjectId: String, lesson: Lesson, quizJson: String): OfflineItem {
        val itemId = "quiz_pack_${lesson.id}"
        val path = offlinePath(ctx, subjectId, lesson.id, itemId, "json")
        return OfflineItem(
            itemId = itemId,
            subjectId = subjectId,
            lessonId = lesson.id,
            materialType = "quiz_pack",
            title = "${lesson.chapterTitle} — Quiz pack",
            localPath = path.absolutePath,
            inlineText = quizJson,
            remoteUpdatedAt = lesson.updatedAt,
            status = "queued",
            isRequired = true
        )
    }

    // ---------------- auto-cache ----------------
    /** Lightweight auto-cache on lesson open: lesson .md + quiz JSON. Never large PDFs/images. */
    fun autoCacheLesson(ctx: Context, subjectId: String, lesson: Lesson, quizJson: String?) {
        try {
            val md = buildLessonMdRequest(ctx, subjectId, lesson)
            writeInlineReady(ctx, md)
            if (!quizJson.isNullOrBlank()) {
                val pack = buildQuizPackRequest(ctx, subjectId, lesson, quizJson)
                writeInlineReady(ctx, pack)
            }
        } catch (e: Exception) {
            Log.w(TAG, "autoCacheLesson failed", e)
        }
    }

    private fun writeInlineReady(ctx: Context, item: OfflineItem) {
        val f = File(item.localPath)
        f.parentFile?.mkdirs()
        val tmp = File(f.absolutePath + ".part")
        tmp.writeText(item.inlineText)
        if (f.exists()) f.delete()
        if (!tmp.renameTo(f)) { f.writeText(item.inlineText); tmp.delete() }
        val ready = item.copy(
            status = "ready",
            sizeBytes = f.length(),
            downloadedAt = System.currentTimeMillis(),
            errorMessage = ""
        )
        db(ctx).upsert(ready)
        progressMap[item.itemId] = 100
        notifyChanged(ctx, item.itemId)
    }

    // ---------------- queue operations ----------------
    /** Enqueue an item request (queues and starts if a slot is free). */
    fun enqueue(ctx: Context, request: OfflineItem) {
        removed.remove(request.itemId)
        manualPause.remove(request.itemId)
        val existing = db(ctx).getItem(request.itemId)
        // Preserve downloaded file/status until replacement completes if this is an update.
        val queued = request.copy(
            status = "queued",
            downloadedAt = existing?.downloadedAt ?: 0,
            localPath = request.localPath.ifBlank { existing?.localPath ?: "" },
            sizeBytes = maxOf(request.sizeBytes, existing?.sizeBytes ?: 0),
            errorMessage = ""
        )
        db(ctx).upsert(queued)
        synchronized(lock) {
            if (!queue.contains(queued.itemId)) queue.addLast(queued.itemId)
        }
        progressMap[queued.itemId] = 0
        notifyChanged(ctx, queued.itemId)
        dispatch(ctx.applicationContext)
    }

    /** Enqueue a material if not already ready (or if remote updated). Returns true when queued. */
    fun enqueueMaterial(ctx: Context, subjectId: String, lessonId: String, m: StudyMaterial, force: Boolean = false): Boolean {
        val itemId = m.id
        val existing = db(ctx).getItem(itemId)
        if (!force && existing?.status == "ready" && !needsUpdate(ctx, itemId, m.updatedAt)) return false
        enqueue(ctx, buildMaterialRequest(ctx, subjectId, lessonId, m))
        return true
    }

    fun enqueueLessonBundle(ctx: Context, subjectId: String, lesson: Lesson, materials: List<StudyMaterial>, quizJson: String?): Int {
        var count = 0
        enqueue(ctx, buildLessonMdRequest(ctx, subjectId, lesson)); count++
        if (!quizJson.isNullOrBlank()) {
            enqueue(ctx, buildQuizPackRequest(ctx, subjectId, lesson, quizJson)); count++
        }
        materials.filter { it.isRequired }.forEach { m ->
            val existing = db(ctx).getItem(m.id)
            if (existing?.status != "ready" || needsUpdate(ctx, m.id, m.updatedAt)) {
                enqueue(ctx, buildMaterialRequest(ctx, subjectId, lesson.id, m)); count++
            }
        }
        return count
    }

    fun pause(ctx: Context, itemId: String) {
        val item = db(ctx).getItem(itemId) ?: return
        if (item.status !in listOf("queued", "downloading")) return
        manualPause.add(itemId)
        synchronized(lock) { queue.remove(itemId) }
        activeCalls[itemId]?.cancel()
        // If it was queued (not active) mark paused right away
        if (!active.contains(itemId)) {
            db(ctx).updateStatus(itemId, "paused")
            notifyChanged(ctx, itemId)
        }
    }

    fun resume(ctx: Context, itemId: String) {
        val item = db(ctx).getItem(itemId) ?: return
        if (item.status !in listOf("paused", "error")) return
        manualPause.remove(itemId)
        removed.remove(itemId)
        db(ctx).updateStatus(itemId, "queued", errorMessage = "")
        synchronized(lock) { if (!queue.contains(itemId)) queue.addLast(itemId) }
        notifyChanged(ctx, itemId)
        dispatch(ctx.applicationContext)
    }

    fun retry(ctx: Context, itemId: String) = resume(ctx, itemId)

    /** Permanently remove one offline item and only its own file(s). */
    fun remove(ctx: Context, itemId: String) {
        val item = db(ctx).getItem(itemId)
        removed.add(itemId)
        manualPause.remove(itemId)
        synchronized(lock) { queue.remove(itemId) }
        activeCalls[itemId]?.cancel()
        db(ctx).delete(itemId)
        item?.let { deleteItemFiles(it) }
        // Also attempt to delete known path if row vanished
        progressMap.remove(itemId)
        notifyChanged(ctx, itemId)
    }

    private fun deleteItemFiles(item: OfflineItem) {
        try {
            if (item.localPath.isNotBlank()) {
                val f = File(item.localPath)
                if (f.exists()) f.delete()
                val part = File(item.localPath + ".part")
                if (part.exists()) part.delete()
            }
        } catch (_: Exception) {}
    }

    fun removeLessonItems(ctx: Context, lessonId: String) {
        db(ctx).getForLesson(lessonId).forEach { remove(ctx, it.itemId) }
    }

    fun removeBundleItems(ctx: Context, lessonId: String) {
        removeLessonItems(ctx, lessonId)
    }

    fun clearAll(ctx: Context) {
        db(ctx).getAll().forEach { remove(ctx, it.itemId) }
    }

    fun removeUnused(ctx: Context, validItemIds: Set<String>) {
        db(ctx).getAll().filter { it.itemId !in validItemIds }.forEach { remove(ctx, it.itemId) }
    }

    // ---------------- queries ----------------
    fun getItem(ctx: Context, itemId: String): OfflineItem? = db(ctx).getItem(itemId)
    fun getAll(ctx: Context): List<OfflineItem> = db(ctx).getAll()
    fun getAllForLesson(ctx: Context, lessonId: String): List<OfflineItem> = db(ctx).getForLesson(lessonId)
    fun getAllForSubject(ctx: Context, subjectId: String): List<OfflineItem> = db(ctx).getForSubject(subjectId)
    fun pendingCount(ctx: Context): Int = db(ctx).pendingCount()
    fun progressFor(itemId: String): Int = progressMap[itemId] ?: 0
    fun isActive(itemId: String): Boolean = active.contains(itemId)

    fun needsUpdate(ctx: Context, itemId: String, remoteUpdatedAt: String): Boolean {
        if (remoteUpdatedAt.isBlank()) return false
        val item = db(ctx).getItem(itemId) ?: return false
        return item.status == "ready" && item.remoteUpdatedAt.isNotBlank() && item.remoteUpdatedAt != remoteUpdatedAt
    }

    fun localFile(ctx: Context, itemId: String): File? {
        val item = db(ctx).getItem(itemId) ?: return null
        val f = item.localPath.takeIf { it.isNotBlank() }?.let { File(it) } ?: return null
        return if (f.exists() && f.length() > 0) f else null
    }

    fun readText(ctx: Context, itemId: String): String? {
        return try { localFile(ctx, itemId)?.readText() } catch (_: Exception) { null }
    }

    fun readQuizPack(ctx: Context, lessonId: String): String? {
        val item = db(ctx).getItem("quiz_pack_$lessonId") ?: return null
        if (item.status != "ready") return null
        return readText(ctx, item.itemId)
    }

    fun lessonMarkdown(ctx: Context, lessonId: String): String? {
        val item = db(ctx).getItem("lesson_md_$lessonId") ?: return null
        if (item.status != "ready") return null
        return readText(ctx, item.itemId)
    }

    /** True if a lesson has an offline bundle (lesson md + quiz pack + all required materials). */
    fun isLessonBundleReady(ctx: Context, lessonId: String, requiredMaterialIds: Collection<String>): Boolean {
        val md = db(ctx).getItem("lesson_md_$lessonId")
        if (md == null || md.status != "ready" || !File(md.localPath).exists()) return false
        return requiredMaterialIds.all { id ->
            val it = db(ctx).getItem(id)
            it != null && it.status == "ready" && it.localPath.isNotBlank() && File(it.localPath).exists()
        }
    }

    fun isLessonBundleComplete(ctx: Context, lessonId: String, requiredMaterialIds: Collection<String>): Boolean {
        val items = db(ctx).getForLesson(lessonId)
        val md = items.firstOrNull { it.itemId == "lesson_md_$lessonId" } ?: return false
        if (md.status != "ready") return false
        val quiz = items.firstOrNull { it.itemId == "quiz_pack_$lessonId" } ?: return false
        if (quiz.status != "ready") return false
        return requiredMaterialIds.all { id -> items.any { it.itemId == id && it.status == "ready" } }
    }

    fun storageSummary(ctx: Context): StorageSummary {
        val items = db(ctx).getAll().filter { it.status == "ready" }
        var total = 0L
        val perSubject = mutableMapOf<String, Pair<Long, Int>>()
        items.forEach { item ->
            val size = try {
                val f = File(item.localPath)
                if (item.localPath.isNotBlank() && f.exists()) f.length() else item.sizeBytes
            } catch (_: Exception) { item.sizeBytes }
            total += size
            val prev = perSubject[item.subjectId] ?: (0L to 0)
            perSubject[item.subjectId] = (prev.first + size) to (prev.second + 1)
        }
        val breakdown = perSubject.entries
            .map { SubjectUsage(it.key, it.value.first, it.value.second) }
            .sortedByDescending { it.bytes }
        return StorageSummary(total, items.size, breakdown)
    }

    // ---------------- worker ----------------
    private fun dispatch(appCtx: Context) {
        if (dispatchScheduled.getAndSet(1) == 1) return
        executor.execute {
            dispatchScheduled.set(0)
            while (true) {
                val nextId: String = synchronized(lock) {
                    while (active.size < MAX_CONCURRENT && queue.isNotEmpty()) {
                        val id = queue.removeFirst()
                        if (active.contains(id) || manualPause.contains(id) || removed.contains(id)) continue
                        active.add(id)
                        return@synchronized id
                    }
                    return@synchronized ""
                }
                if (nextId.isBlank()) break
                executor.execute { runDownload(appCtx, nextId) }
            }
        }
    }

    private fun runDownload(appCtx: Context, itemId: String) {
        val db = db(appCtx)
        var call: Call? = null
        var partFile: File? = null
        try {
            // If queue dispatch used the fixed pool for both scheduling and downloads, ensure capacity:
            val item = db.getItem(itemId) ?: return
            if (item.status == "ready") return
            if (!removed.contains(itemId)) db.updateStatus(itemId, "downloading", errorMessage = "")
            notifyChanged(appCtx, itemId)

            val finalFile = File(item.localPath.ifBlank {
                offlinePath(appCtx, item.subjectId, item.lessonId, item.itemId,
                    extensionFor(item.materialType, item.remotePath, item.title)).absolutePath
            })
            finalFile.parentFile?.mkdirs()
            partFile = File(finalFile.absolutePath + ".part")

            val hasRemote = item.remotePath.isNotBlank() || item.externalUrl.startsWith("http")
            if (!hasRemote) {
                // Inline content (note / markdown text / link / lesson md / quiz pack)
                val content = item.inlineText
                partFile.writeText(content)
                if (finalFile.exists()) finalFile.delete()
                if (!partFile.renameTo(finalFile)) { finalFile.writeText(content); partFile.delete() }
                if (removed.contains(itemId)) {
                    finalFile.delete()
                    return
                }
                db.updateStatus(
                    itemId, "ready",
                    localPath = finalFile.absolutePath,
                    sizeBytes = finalFile.length(),
                    downloadedAt = System.currentTimeMillis(),
                    errorMessage = ""
                )
                progressMap[itemId] = 100
                notifyChanged(appCtx, itemId)
                return
            }

            val url = if (item.remotePath.isNotBlank()) supabaseUrl(item.remotePath) else item.externalUrl
            val builder = Request.Builder().url(url)
            if (item.remotePath.isNotBlank()) {
                builder.header("apikey", BuildConfig.SUPABASE_ANON_KEY)
                val token = PreferencesManager.getAccessToken().takeIf { !it.isNullOrBlank() && it != "offline" }
                    ?: BuildConfig.SUPABASE_ANON_KEY
                builder.header("Authorization", "Bearer $token")
            }
            call = client.newCall(builder.build())
            activeCalls[itemId] = call
            val response = call.execute()
            response.use { resp ->
                if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}")
                val body = resp.body ?: throw IOException("Empty response")
                val total = body.contentLength()
                val stream = body.byteStream()
                var written = 0L
                var lastEmit = 0L
                FileOutputStream(partFile).use { out ->
                    val buf = ByteArray(16 * 1024)
                    while (true) {
                        if (call.isCanceled() || manualPause.contains(itemId) || removed.contains(itemId)) {
                            throw IOException("cancelled")
                        }
                        val read = stream.read(buf)
                        if (read <= 0) break
                        out.write(buf, 0, read)
                        written += read
                        val now = SystemClock.elapsedRealtime()
                        if (now - lastEmit >= MIN_PROGRESS_MS) {
                            lastEmit = now
                            val pct = if (total > 0) ((written * 100) / total).toInt().coerceIn(0, 99) else 50
                            progressMap[itemId] = pct
                            try { db.updateStatus(itemId, "downloading", sizeBytes = written) } catch (_: Exception) {}
                            notifyChanged(appCtx, itemId)
                        }
                    }
                }
                if (removed.contains(itemId)) {
                    partFile.delete()
                    return
                }
                if (manualPause.contains(itemId)) {
                    partFile.delete()
                    db.updateStatus(itemId, "paused")
                    notifyChanged(appCtx, itemId)
                    return
                }
                // Atomic rename
                if (finalFile.exists()) finalFile.delete()
                if (!partFile.renameTo(finalFile)) {
                    partFile.copyTo(finalFile, overwrite = true)
                    partFile.delete()
                }
                progressMap[itemId] = 100
                db.updateStatus(
                    itemId, "ready",
                    localPath = finalFile.absolutePath,
                    sizeBytes = finalFile.length(),
                    downloadedAt = System.currentTimeMillis(),
                    errorMessage = ""
                )
                notifyChanged(appCtx, itemId)
            }
        } catch (e: Exception) {
            if (!removed.contains(itemId)) {
                if (manualPause.contains(itemId)) {
                    try { partFile?.delete() } catch (_: Exception) {}
                    db.updateStatus(itemId, "paused")
                } else if (e is IOException && e.message == "cancelled") {
                    try { partFile?.delete() } catch (_: Exception) {}
                    db.updateStatus(itemId, "paused")
                } else {
                    try { partFile?.delete() } catch (_: Exception) {}
                    db.updateStatus(itemId, "error", errorMessage = e.message ?: "Download failed")
                }
                notifyChanged(appCtx, itemId)
            }
        } finally {
            activeCalls.remove(itemId)
            manualPause.remove(itemId)
            active.remove(itemId)
            if (!removed.contains(itemId)) {
                // Re-dispatch if slots opened (only after current executor task returns)
                mainHandler.post { dispatch(appCtx) }
            }
        }
    }

    /** Parse a cached quiz pack into local question json (array). */
    fun quizPackArray(ctx: Context, lessonId: String): JSONArray? {
        val json = readQuizPack(ctx, lessonId) ?: return null
        return try { JSONArray(json) } catch (_: Exception) { null }
    }
}
