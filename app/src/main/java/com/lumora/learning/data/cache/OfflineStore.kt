package com.lumora.learning.data.cache

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.lumora.learning.LessonContent
import com.lumora.learning.PreferencesManager
import com.lumora.learning.QuestionItem
import com.lumora.learning.QuestionLoader
import com.lumora.learning.data.supabase.*
import org.json.JSONArray
import org.json.JSONObject

data class LocalProgress(
    val lessonId: String,
    val readCompleted: Boolean,
    val materialIds: Set<String>,
    val unlockedQuiz: Boolean
)

data class LocalAttempt(
    val subjectId: String,
    val lessonId: String?,
    val score: Int,
    val total: Int,
    val timestamp: Long
)

/**
 * Offline-first data access: Supabase when configured+online, cached JSON otherwise,
 * built-in fallback last. Also stores local progress/attempts and sync queues.
 */
object OfflineStore {
    private const val LOCAL_PREFS = "lumora_local_store"

    // ---------------- connectivity / config ----------------
    fun isOnline(ctx: Context): Boolean {
        return try {
            val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val net = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(net) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Exception) { false }
    }

    private fun remoteReady(ctx: Context) = SupabaseRepository.isConfigured() && PreferencesManager.getAccessToken() != null && PreferencesManager.getAccessToken() != "offline" && isOnline(ctx)

    // ---------------- subjects ----------------
    fun builtInSubjects(): List<Subject> = listOf(
        Subject("local-physics", "physics", "Physics", "#7C3AED", "Heat and Thermodynamics", true),
        Subject("local-mathematics", "mathematics", "Mathematics", "#2563EB", "Calculus", true),
        Subject("local-chemistry", "chemistry", "Chemistry", "#DC2626", "Benzene Reactions", true),
        Subject("local-biology", "biology", "Biology", "#059669", "Cell", true)
    )

    fun subjects(ctx: Context): List<Subject> {
        if (remoteReady(ctx)) {
            val res = SupabaseRepository.fetchSubjects()
            if (res.isSuccess) {
                val list = res.getOrNull().orEmpty()
                if (list.isNotEmpty()) {
                    LocalCache.cacheSubjects(ctx, subjectsToJson(list).toString())
                    return list
                }
            }
        }
        LocalCache.getSubjects(ctx)?.let { arr ->
            val cached = (0 until arr.length()).map { subjectFromJson(arr.getJSONObject(it)) }
            if (cached.isNotEmpty()) return cached
        }
        return builtInSubjects()
    }

    fun findSubject(ctx: Context, nameOrSlug: String): Subject? {
        return subjects(ctx).firstOrNull {
            it.slug.equals(nameOrSlug, true) || it.name.equals(nameOrSlug, true) ||
            it.id == nameOrSlug
        } ?: builtInSubjects().firstOrNull {
            it.slug.equals(nameOrSlug, true) || it.name.equals(nameOrSlug, true)
        }
    }

    // ---------------- lessons ----------------
    fun lessons(ctx: Context, subject: Subject): List<Lesson> {
        if (remoteReady(ctx) && !subject.id.startsWith("local-")) {
            val res = SupabaseRepository.fetchLessonsForSubject(subject.id)
            if (res.isSuccess) {
                val list = res.getOrNull().orEmpty()
                LocalCache.cacheLessons(ctx, subject.id, lessonsToJson(list).toString())
                if (list.isNotEmpty()) return list
            }
        }
        LocalCache.getLessons(ctx, subject.id)?.let { arr ->
            val cached = (0 until arr.length()).map { lessonFromJson(arr.getJSONObject(it)) }
            if (cached.isNotEmpty()) return cached
        }
        return builtInLesson(subject).let { listOf(it) }
    }

    private fun builtInLesson(subject: Subject): Lesson {
        val chapter = LessonContent.getChapter(subject.name)
        val title = chapter?.chapter ?: "${subject.name} Essentials"
        val desc = chapter?.description ?: "Core concepts of ${subject.name}."
        val concepts = chapter?.keyConcepts ?: emptyList()
        val examples = chapter?.examples ?: emptyList()
        val content = buildString {
            appendLine(desc); appendLine()
            if (concepts.isNotEmpty()) {
                appendLine("KEY CONCEPTS"); concepts.forEach { appendLine("• $it") }; appendLine()
            }
            if (examples.isNotEmpty()) {
                appendLine("EXAMPLES"); examples.forEach { appendLine("• $it") }
            }
        }
        return Lesson(
            id = "local-lesson-${subject.slug}",
            subjectId = subject.id,
            chapterTitle = title,
            summary = desc,
            contentMarkdown = content,
            keyConcepts = concepts,
            examples = examples,
            orderIndex = 0,
            isPublished = true,
            estimatedMinutes = 20,
            difficulty = "beginner"
        )
    }

    // ---------------- materials ----------------
    fun materials(ctx: Context, subject: Subject, lessonId: String): List<StudyMaterial> {
        if (remoteReady(ctx) && !subject.id.startsWith("local-")) {
            val res = SupabaseRepository.fetchMaterialsForLesson(lessonId)
            if (res.isSuccess) {
                val list = res.getOrNull().orEmpty()
                LocalCache.cacheMaterials(ctx, lessonId, materialsToJson(list).toString())
                return list
            }
        }
        LocalCache.getMaterials(ctx, lessonId)?.let { arr ->
            val cached = (0 until arr.length()).map { materialFromJson(arr.getJSONObject(it)) }
            if (cached.isNotEmpty()) return cached
        }
        // Built-in required note material (so gating works offline)
        val chapter = LessonContent.getChapter(subject.name)
        val noteText = buildString {
            appendLine("${chapter?.chapter ?: subject.name} — Study Notes")
            appendLine()
            appendLine(chapter?.description ?: "")
            appendLine()
            (chapter?.keyConcepts ?: emptyList()).forEachIndexed { i, c -> appendLine("${i + 1}. $c") }
            appendLine()
            (chapter?.examples ?: emptyList()).forEach { appendLine("• $it") }
        }
        return listOf(
            StudyMaterial(
                id = "local-material-${subject.slug}-notes",
                lessonId = lessonId,
                subjectId = subject.id,
                title = "${chapter?.chapter ?: subject.name} — Required Notes",
                materialType = "note",
                noteText = noteText,
                isRequired = true
            )
        )
    }

    fun materialsForSubject(ctx: Context, subject: Subject): List<StudyMaterial> {
        val result = mutableListOf<StudyMaterial>()
        lessons(ctx, subject).forEach { lesson ->
            result.addAll(materials(ctx, subject, lesson.id))
        }
        return result
    }

    // ---------------- questions ----------------
    fun questions(ctx: Context, subject: Subject): List<QuestionItem> {
        if (remoteReady(ctx) && !subject.id.startsWith("local-")) {
            val res = SupabaseRepository.fetchQuestionsForSubject(subject.id)
            if (res.isSuccess) {
                val remotes = res.getOrNull().orEmpty()
                val json = remoteQuestionsToLocalJson(remotes, subject)
                LocalCache.cacheQuestions(ctx, subject.id, json.toString())
                if (remotes.isNotEmpty()) return QuestionLoader.parseQuestions(json.toString())
            }
        }
        LocalCache.getQuestions(ctx, subject.id)?.let { arr ->
            val parsed = QuestionLoader.parseQuestions(arr.toString())
            if (parsed.isNotEmpty()) return parsed
        }
        // fallback to bundled assets
        val loader = QuestionLoader(ctx)
        loader.loadQuestions()
        return loader.getQuestionsForSubject(subject.name)
    }

    // ---------------- announcements ----------------
    fun announcements(ctx: Context, subjectId: String?): List<Announcement> {
        if (remoteReady(ctx)) {
            val res = SupabaseRepository.fetchAnnouncements(subjectId?.takeIf { !it.startsWith("local-") })
            if (res.isSuccess) return res.getOrNull().orEmpty()
        }
        LocalCache.readArray(ctx, "announcements")?.let { arr ->
            return (0 until arr.length()).map {
                val o = arr.getJSONObject(it)
                Announcement(o.optString("id"), o.optString("subject_id", null), o.optString("title"), o.optString("body"), o.optString("created_at"))
            }
        }
        return emptyList()
    }

    // ---------------- local progress & attempts ----------------
    private fun prefs(ctx: Context) = ctx.getSharedPreferences(LOCAL_PREFS, Context.MODE_PRIVATE)

    fun getProgress(ctx: Context): Map<String, LocalProgress> {
        val raw = prefs(ctx).getString("progress", null) ?: return emptyMap()
        return try {
            val obj = JSONObject(raw)
            val out = mutableMapOf<String, LocalProgress>()
            obj.keys().forEach { key ->
                val o = obj.getJSONObject(key)
                val ids = mutableSetOf<String>()
                val a = o.optJSONArray("materials") ?: JSONArray()
                for (i in 0 until a.length()) ids.add(a.optString(i))
                out[key] = LocalProgress(key, o.optBoolean("read", false), ids, o.optBoolean("unlocked", false))
            }
            out
        } catch (_: Exception) { emptyMap() }
    }

    fun getProgressFor(ctx: Context, lessonId: String): LocalProgress? = getProgress(ctx)[lessonId]

    fun saveProgress(ctx: Context, lessonId: String, readCompleted: Boolean, materialIds: Set<String>, unlockedQuiz: Boolean, subjectId: String?) {
        val map = getProgress(ctx).toMutableMap()
        map[lessonId] = LocalProgress(lessonId, readCompleted, materialIds, unlockedQuiz)
        val obj = JSONObject()
        map.forEach { (k, p) ->
            obj.put(k, JSONObject().apply {
                put("read", p.readCompleted)
                put("materials", JSONArray(p.materialIds.toList()))
                put("unlocked", p.unlockedQuiz)
            })
        }
        prefs(ctx).edit().putString("progress", obj.toString()).apply()

        // queue for Supabase sync
        if (SupabaseRepository.isConfigured() && PreferencesManager.getAccessToken() != "offline") {
            val payload = JSONObject().apply {
                put("student_id", PreferencesManager.getUserId())
                put("lesson_id", lessonId)
                put("read_completed", readCompleted)
                put("completed_material_ids", JSONArray(materialIds.toList()))
                put("unlocked_quiz", unlockedQuiz)
                put("updated_at", java.time.OffsetDateTime.now().toString())
            }
            OfflineDbHelper.get(ctx).queueSync("progress", payload)
            SyncManager.syncAsync(ctx)
        }
    }

    fun getAttempts(ctx: Context): List<LocalAttempt> {
        val raw = prefs(ctx).getString("attempts", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map {
                val o = arr.getJSONObject(it)
                LocalAttempt(
                    o.optString("subject_id"), o.optString("lesson_id", null),
                    o.optInt("score"), o.optInt("total"), o.optLong("ts")
                )
            }
        } catch (_: Exception) { emptyList() }
    }

    fun recordAttempt(ctx: Context, subjectId: String, lessonId: String?, score: Int, total: Int) {
        val existing = getAttempts(ctx).toMutableList()
        existing.add(0, LocalAttempt(subjectId, lessonId, score, total, System.currentTimeMillis()))
        val arr = JSONArray()
        existing.take(100).forEach {
            arr.put(JSONObject().apply {
                put("subject_id", it.subjectId)
                if (it.lessonId != null) put("lesson_id", it.lessonId) else put("lesson_id", JSONObject.NULL)
                put("score", it.score); put("total", it.total); put("ts", it.timestamp)
            })
        }
        prefs(ctx).edit().putString("attempts", arr.toString()).apply()

        if (SupabaseRepository.isConfigured() && PreferencesManager.getAccessToken() != "offline") {
            val payload = JSONObject().apply {
                put("student_id", PreferencesManager.getUserId())
                put("subject_id", subjectId)
                if (lessonId != null) put("lesson_id", lessonId) else put("lesson_id", JSONObject.NULL)
                put("score", score)
                put("total_questions", total)
                put("answers", JSONArray())
            }
            OfflineDbHelper.get(ctx).queueSync("quiz_attempt", payload)
            SyncManager.syncAsync(ctx)
        }
    }

    // ---------------- helpers: serialization ----------------
    fun subjectsToJsonArray(list: List<Subject>): JSONArray = subjectsToJson(list)
    fun subjectsFromJsonString(json: String?): List<Subject> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).map { subjectFromJson(arr.getJSONObject(it)) }
        } catch (_: Exception) { emptyList() }
    }

    private fun subjectsToJson(list: List<Subject>) = JSONArray().apply {
        list.forEach { s -> put(JSONObject().apply {
            put("id", s.id); put("slug", s.slug); put("name", s.name)
            put("color_hex", s.colorHex); put("description", s.description); put("is_active", s.isActive)
        }) }
    }
    private fun subjectFromJson(o: JSONObject) = Subject(
        o.optString("id"), o.optString("slug"), o.optString("name"),
        o.optString("color_hex", "#3B82F6"), o.optString("description", ""), o.optBoolean("is_active", true)
    )

    private fun lessonsToJson(list: List<Lesson>) = JSONArray().apply {
        list.forEach { l -> put(lessonToJson(l)) }
    }
    fun lessonToJson(l: Lesson) = JSONObject().apply {
        put("id", l.id); put("subject_id", l.subjectId); put("chapter_title", l.chapterTitle)
        put("summary", l.summary); put("content_markdown", l.contentMarkdown)
        put("key_concepts", JSONArray(l.keyConcepts)); put("examples", JSONArray(l.examples))
        put("order_index", l.orderIndex); put("is_published", l.isPublished)
        put("estimated_minutes", l.estimatedMinutes); put("difficulty", l.difficulty)
        put("updated_at", l.updatedAt)
    }
    private fun lessonFromJson(o: JSONObject): Lesson {
        fun arr(k: String): List<String> {
            val a = o.optJSONArray(k) ?: return emptyList()
            return (0 until a.length()).map { a.optString(it) }
        }
        return Lesson(
            o.optString("id"), o.optString("subject_id"), o.optString("chapter_title"),
            o.optString("summary", ""), o.optString("content_markdown", ""),
            arr("key_concepts"), arr("examples"), o.optInt("order_index", 0),
            o.optBoolean("is_published", true), o.optInt("estimated_minutes", 20),
            o.optString("difficulty", "beginner"), o.optString("updated_at", "")
        )
    }

    private fun materialsToJson(list: List<StudyMaterial>) = JSONArray().apply {
        list.forEach { m -> put(materialToJson(m)) }
    }
    fun materialToJson(m: StudyMaterial) = JSONObject().apply {
        put("id", m.id); if (m.lessonId != null) put("lesson_id", m.lessonId) else put("lesson_id", JSONObject.NULL)
        put("subject_id", m.subjectId); put("title", m.title); put("material_type", m.materialType)
        put("storage_path", m.storagePath); put("external_url", m.externalUrl); put("note_text", m.noteText)
        put("is_required", m.isRequired); put("file_size_bytes", m.fileSizeBytes)
        put("updated_at", m.updatedAt); put("is_published", m.isPublished)
        put("converted_md_path", m.convertedMdPath)
        put("conversion_status", m.conversionStatus); put("conversion_error", m.conversionError)
        if (m.sourceMaterialId != null) put("source_material_id", m.sourceMaterialId) else put("source_material_id", JSONObject.NULL)
    }
    private fun materialFromJson(o: JSONObject) = StudyMaterial(
        id = o.optString("id"),
        lessonId = o.optString("lesson_id", null),
        subjectId = o.optString("subject_id"),
        title = o.optString("title"),
        materialType = o.optString("material_type", "note"),
        storagePath = o.optString("storage_path", ""),
        externalUrl = o.optString("external_url", ""),
        noteText = o.optString("note_text", ""),
        isRequired = o.optBoolean("is_required", false),
        fileSizeBytes = o.optLong("file_size_bytes", 0),
        updatedAt = o.optString("updated_at", ""),
        isPublished = o.optBoolean("is_published", true),
        convertedMdPath = o.optString("converted_md_path", ""),
        conversionStatus = o.optString("conversion_status", "none").ifBlank { "none" },
        conversionError = o.optString("conversion_error", ""),
        sourceMaterialId = o.optString("source_material_id", "").takeIf { it.isNotBlank() }
    )

    fun questionsToJsonString(list: List<QuestionItem>): String {
        val arr = JSONArray()
        list.forEach { q ->
            arr.put(JSONObject().apply {
                put("id", q.id); put("subject", q.subject); put("badge", q.badge); put("mode", q.mode)
                put("prompt", q.prompt); put("formula", q.formula ?: ""); put("hint", q.hint ?: "")
                if (!q.visualType.isNullOrBlank()) put("visualType", q.visualType)
                put("steps", JSONArray().apply {
                    q.steps.forEach { st -> put(JSONObject().put("title", st.title).put("detail", st.detail)) }
                })
                put("options", JSONArray().apply {
                    q.options.forEach { o -> put(JSONObject().put("label", o.label).put("correct", o.correct).put("rationale", o.rationale)) }
                })
            })
        }
        return arr.toString()
    }

    /** Best available quiz JSON for offline caching (remote cache -> assets fallback). */
    fun quizJsonForSubject(ctx: Context, subject: Subject): String {
        val qs = questions(ctx, subject)
        if (qs.isNotEmpty()) return questionsToJsonString(qs)
        return try {
            ctx.assets.open("questions.json").bufferedReader().use { it.readText() }
        } catch (_: Exception) { "[]" }
    }

    private fun remoteQuestionsToLocalJson(remotes: List<QuestionItemRemote>, subject: Subject): JSONArray {
        val slug = when (subject.slug.lowercase()) {
            "mathematics", "math", "maths" -> "math"
            else -> subject.slug.lowercase()
        }
        return JSONArray().apply {
            remotes.forEach { q ->
                put(JSONObject().apply {
                    put("id", q.id); put("subject", slug); put("badge", q.badge); put("mode", q.mode)
                    put("prompt", q.prompt); put("formula", q.formula ?: ""); put("hint", q.hint ?: "")
                    put("steps", JSONArray().apply {
                        q.steps.forEach { s -> put(JSONObject().put("title", s.title).put("detail", s.detail)) }
                    })
                    put("options", JSONArray().apply {
                        q.options.forEach { o -> put(JSONObject().put("label", o.label).put("correct", o.correct).put("rationale", o.rationale)) }
                    })
                })
            }
        }
    }
}
