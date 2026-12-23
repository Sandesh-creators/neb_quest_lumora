package com.lumora.learning.data.supabase

import android.util.Log
import com.lumora.learning.PreferencesManager
import org.json.JSONArray
import org.json.JSONObject

/**
 * Thin repository over SupabaseClient. All methods synchronous.
 */
object SupabaseRepository {
    private const val TAG = "SupabaseRepo"

    private fun token(): String = PreferencesManager.getAccessToken() ?: ""
    private fun uid(): String = PreferencesManager.getUserId() ?: ""

    fun isConfigured(): Boolean {
        val url = com.lumora.learning.BuildConfig.SUPABASE_URL
        return url.startsWith("https://") && !url.contains("YOUR-PROJECT")
    }

    // ---------- Auth ----------
    data class AuthSession(val accessToken: String, val refreshToken: String, val userId: String, val email: String)

    fun signIn(email: String, password: String): Result<AuthSession> = runCatching {
        val r = SupabaseClient.signIn(email, password)
        if (!r.ok) error(parseError(r.body))
        val j = r.json() ?: error("Invalid response")
        AuthSession(
            accessToken = j.getString("access_token"),
            refreshToken = j.optString("refresh_token"),
            userId = j.getJSONObject("user").getString("id"),
            email = j.getJSONObject("user").optString("email", email)
        )
    }

    fun signUpStudent(email: String, password: String, fullName: String, grade: String, section: String): Result<AuthSession> = runCatching {
        val meta = JSONObject().apply {
            put("full_name", fullName)
            put("role", "student")
            put("grade_level", grade)
            put("section", section)
        }
        val r = SupabaseClient.signUp(email, password, meta)
        if (!r.ok) error(parseError(r.body))
        val j = r.json() ?: error("Invalid response")
        val session = j.optJSONObject("session")
        if (session != null) {
            AuthSession(session.getString("access_token"), session.optString("refresh_token"), j.getJSONObject("user").getString("id"), email)
        } else {
            // email confirmation may be required; try sign-in
            signIn(email, password).getOrThrow()
        }
    }

    fun signUpTeacher(email: String, password: String, fullName: String, qualifications: String, requestedSubjectSlugs: List<String>): Result<AuthSession> = runCatching {
        val meta = JSONObject().apply {
            put("full_name", fullName)
            put("role", "teacher")
            put("qualifications", qualifications)
            put("requested_subjects", requestedSubjectSlugs.joinToString(","))
        }
        val r = SupabaseClient.signUp(email, password, meta)
        if (!r.ok) error(parseError(r.body))
        val j = r.json() ?: error("Invalid response")
        val session = j.optJSONObject("session")
        if (session != null) {
            AuthSession(session.getString("access_token"), session.optString("refresh_token"), j.getJSONObject("user").getString("id"), email)
        } else {
            signIn(email, password).getOrThrow()
        }
    }

    fun fetchMyProfile(): Result<Profile> = runCatching {
        val r = SupabaseClient.select("profiles", "select=*&id=eq.${uid()}", token())
        if (!r.ok) error(parseError(r.body))
        val arr = r.jsonArray() ?: JSONArray(r.body)
        if (arr.length() == 0) error("Profile not found. Ask supervisor to confirm your account.")
        profileFrom(arr.getJSONObject(0))
    }

    fun signOut() {
        try { if (token().isNotBlank()) SupabaseClient.signOut(token()) } catch (_: Exception) {}
        PreferencesManager.clearSession()
    }

    // ---------- Subjects ----------
    fun fetchSubjects(): Result<List<Subject>> = runCatching {
        val r = SupabaseClient.select("subjects", "select=*&is_active=eq.true&order=name.asc", token())
        if (!r.ok) error(parseError(r.body))
        val arr = r.jsonArray() ?: JSONArray()
        (0 until arr.length()).map { subjectFrom(arr.getJSONObject(it)) }
    }

    fun fetchAllSubjects(): Result<List<Subject>> = runCatching {
        val r = SupabaseClient.select("subjects", "select=*&order=name.asc", token())
        if (!r.ok) error(parseError(r.body))
        val arr = r.jsonArray() ?: JSONArray()
        (0 until arr.length()).map { subjectFrom(arr.getJSONObject(it)) }
    }

    fun upsertSubject(s: Subject): Result<Unit> = runCatching {
        val payload = JSONObject().apply {
            if (s.id.isNotBlank()) put("id", s.id)
            put("slug", s.slug); put("name", s.name); put("color_hex", s.colorHex)
            put("description", s.description); put("is_active", s.isActive)
        }
        val r = if (s.id.isBlank()) SupabaseClient.insert("subjects", payload, token())
                else SupabaseClient.update("subjects", "id=eq.${s.id}", payload, token())
        if (!r.ok) error(parseError(r.body))
    }

    // ---------- Lessons ----------
    fun fetchLessonsForSubject(subjectId: String): Result<List<Lesson>> = runCatching {
        val r = SupabaseClient.select("lessons", "select=*&subject_id=eq.$subjectId&is_published=eq.true&order=order_index.asc", token())
        if (!r.ok) error(parseError(r.body))
        val arr = r.jsonArray() ?: JSONArray()
        (0 until arr.length()).map { lessonFrom(arr.getJSONObject(it)) }
    }

    fun fetchLessonsForSubjectAll(subjectId: String): Result<List<Lesson>> = runCatching {
        val r = SupabaseClient.select("lessons", "select=*&subject_id=eq.$subjectId&order=order_index.asc", token())
        if (!r.ok) error(parseError(r.body))
        val arr = r.jsonArray() ?: JSONArray()
        (0 until arr.length()).map { lessonFrom(arr.getJSONObject(it)) }
    }

    fun upsertLesson(l: Lesson): Result<String> = runCatching {
        val payload = JSONObject().apply {
            if (l.id.isNotBlank()) put("id", l.id)
            put("subject_id", l.subjectId)
            put("teacher_id", uid())
            put("chapter_title", l.chapterTitle)
            put("summary", l.summary)
            put("content_markdown", l.contentMarkdown)
            put("key_concepts", JSONArray(l.keyConcepts))
            put("examples", JSONArray(l.examples))
            put("order_index", l.orderIndex)
            put("is_published", l.isPublished)
            put("estimated_minutes", l.estimatedMinutes)
            put("difficulty", l.difficulty)
        }
        val r = if (l.id.isBlank()) SupabaseClient.insert("lessons", payload, token())
                else SupabaseClient.update("lessons", "id=eq.${l.id}", payload, token())
        if (!r.ok) error(parseError(r.body))
        val arr = r.jsonArray(); if (arr != null && arr.length() > 0) arr.getJSONObject(0).optString("id") else l.id
    }

    // ---------- Materials ----------
    fun fetchMaterialsForSubject(subjectId: String): Result<List<StudyMaterial>> = runCatching {
        val r = SupabaseClient.select("study_materials", "select=*&subject_id=eq.$subjectId&order=created_at.desc", token())
        if (!r.ok) error(parseError(r.body))
        val arr = r.jsonArray() ?: JSONArray()
        (0 until arr.length()).map { materialFrom(arr.getJSONObject(it)) }
    }

    fun fetchMaterialsForLesson(lessonId: String): Result<List<StudyMaterial>> = runCatching {
        val r = SupabaseClient.select("study_materials", "select=*&lesson_id=eq.$lessonId&order=created_at.desc", token())
        if (!r.ok) error(parseError(r.body))
        val arr = r.jsonArray() ?: JSONArray()
        (0 until arr.length()).map { materialFrom(arr.getJSONObject(it)) }
    }

    fun createMaterial(m: StudyMaterial): Result<Unit> = runCatching {
        createMaterialReturningId(m).getOrThrow()
        Unit
    }

    fun createMaterialReturningId(m: StudyMaterial): Result<String> = runCatching {
        val payload = JSONObject().apply {
            put("lesson_id", m.lessonId ?: JSONObject.NULL); put("subject_id", m.subjectId)
            put("uploaded_by", uid()); put("title", m.title)
            put("material_type", m.materialType); put("storage_path", m.storagePath)
            put("external_url", m.externalUrl); put("note_text", m.noteText)
            put("file_size_bytes", m.fileSizeBytes); put("is_required", m.isRequired)
            put("is_published", m.isPublished)
            if (m.materialType == "markdown" || m.conversionStatus != "none" || m.convertedMdPath.isNotBlank()) {
                put("converted_md_path", m.convertedMdPath)
                put("conversion_status", m.conversionStatus.ifBlank { "none" })
                put("conversion_error", m.conversionError)
                if (m.sourceMaterialId != null) put("source_material_id", m.sourceMaterialId)
            }
        }
        val r = SupabaseClient.insert("study_materials", payload, token())
        if (!r.ok) error(parseError(r.body))
        val arr = r.jsonArray()
        arr?.optJSONObject(0)?.optString("id") ?: ""
    }

    fun updateMaterial(materialId: String, payload: JSONObject): Result<Unit> = runCatching {
        val r = SupabaseClient.update("study_materials", "id=eq.$materialId", payload, token())
        if (!r.ok) error(parseError(r.body))
    }

    fun updateMaterialConversion(materialId: String, status: String, extra: JSONObject = JSONObject()): Result<Unit> = runCatching {
        val payload = JSONObject().apply {
            put("conversion_status", status)
            val keys = extra.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                put(k, extra.get(k))
            }
        }
        updateMaterial(materialId, payload).getOrThrow()
    }

    // ---------- Questions ----------
    fun fetchQuestionsForSubject(subjectId: String): Result<List<QuestionItemRemote>> = runCatching {
        val r = SupabaseClient.select("questions", "select=*&subject_id=eq.$subjectId&is_active=eq.true&order=created_at.desc", token())
        if (!r.ok) error(parseError(r.body))
        val arr = r.jsonArray() ?: JSONArray()
        (0 until arr.length()).map { questionFrom(arr.getJSONObject(it)) }
    }

    fun createQuestion(q: JSONObject): Result<Unit> = runCatching {
        q.put("created_by", uid())
        val r = SupabaseClient.insert("questions", q, token())
        if (!r.ok) error(parseError(r.body))
    }

    // ---------- Progress / Attempts ----------
    fun upsertLessonProgress(lessonId: String, readCompleted: Boolean, completedMaterialIds: List<String>, unlockedQuiz: Boolean): Result<Unit> = runCatching {
        val payload = JSONObject().apply {
            put("student_id", uid()); put("lesson_id", lessonId)
            put("read_completed", readCompleted)
            put("completed_material_ids", JSONArray(completedMaterialIds))
            put("unlocked_quiz", unlockedQuiz)
            put("updated_at", java.time.OffsetDateTime.now().toString())
        }
        val r = SupabaseClient.upsert("lesson_progress", payload, token(), "student_id,lesson_id")
        if (!r.ok) error(parseError(r.body))
    }

    fun fetchMyProgress(): Result<List<LessonProgress>> = runCatching {
        val r = SupabaseClient.select("lesson_progress", "select=*&student_id=eq.${uid()}", token())
        if (!r.ok) error(parseError(r.body))
        val arr = r.jsonArray() ?: JSONArray()
        (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            val ids = mutableListOf<String>()
            val a = o.optJSONArray("completed_material_ids") ?: JSONArray()
            for (i in 0 until a.length()) ids.add(a.optString(i))
            LessonProgress(o.optString("lesson_id"), o.optBoolean("read_completed"), ids, o.optBoolean("unlocked_quiz"))
        }
    }

    fun recordQuizAttempt(subjectId: String, lessonId: String?, score: Int, total: Int): Result<Unit> = runCatching {
        val payload = JSONObject().apply {
            put("student_id", uid()); put("subject_id", subjectId)
            if (lessonId != null) put("lesson_id", lessonId) else put("lesson_id", JSONObject.NULL)
            put("score", score); put("total_questions", total); put("answers", JSONArray())
        }
        val r = SupabaseClient.insert("quiz_attempts", payload, token())
        if (!r.ok) error(parseError(r.body))
    }

    fun fetchMyAttempts(): Result<JSONArray> = runCatching {
        val r = SupabaseClient.select("quiz_attempts", "select=*&student_id=eq.${uid()}&order=created_at.desc&limit=50", token())
        if (!r.ok) error(parseError(r.body))
        r.jsonArray() ?: JSONArray()
    }

    // ---------- Announcements ----------
    fun fetchAnnouncements(subjectId: String? = null): Result<List<Announcement>> = runCatching {
        val q = if (subjectId != null) "select=*&or=(subject_id.is.null,subject_id.eq.$subjectId)&order=created_at.desc&limit=20"
                else "select=*&order=created_at.desc&limit=20"
        val r = SupabaseClient.select("announcements", q, token())
        if (!r.ok) error(parseError(r.body))
        val arr = r.jsonArray() ?: JSONArray()
        (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            Announcement(o.optString("id"), o.optString("subject_id", null), o.optString("title"), o.optString("body"), o.optString("created_at"))
        }
    }

    fun postAnnouncement(title: String, body: String, subjectId: String?): Result<Unit> = runCatching {
        val payload = JSONObject().apply {
            put("author_id", uid()); put("title", title); put("body", body)
            if (subjectId != null) put("subject_id", subjectId) else put("subject_id", JSONObject.NULL)
        }
        val r = SupabaseClient.insert("announcements", payload, token())
        if (!r.ok) error(parseError(r.body))
    }

    // ---------- Teacher / Supervisor ----------
    fun fetchTeacherApplications(status: String = "pending"): Result<List<Profile>> = runCatching {
        val r = SupabaseClient.select("profiles", "select=*&role=eq.teacher&approval_status=eq.$status&order=created_at.desc", token())
        if (!r.ok) error(parseError(r.body))
        val arr = r.jsonArray() ?: JSONArray()
        (0 until arr.length()).map { profileFrom(arr.getJSONObject(it)) }
    }

    fun fetchAllProfiles(): Result<List<Profile>> = runCatching {
        val r = SupabaseClient.select("profiles", "select=*&order=created_at.desc&limit=200", token())
        if (!r.ok) error(parseError(r.body))
        val arr = r.jsonArray() ?: JSONArray()
        (0 until arr.length()).map { profileFrom(arr.getJSONObject(it)) }
    }

    fun setTeacherApproval(teacherId: String, status: String, reason: String = ""): Result<Unit> = runCatching {
        val payload = JSONObject().apply { put("approval_status", status); put("rejection_reason", reason) }
        val r = SupabaseClient.update("profiles", "id=eq.$teacherId", payload, token())
        if (!r.ok) error(parseError(r.body))
    }

    fun assignTeacherSubject(teacherId: String, subjectId: String): Result<Unit> = runCatching {
        val payload = JSONObject().apply { put("teacher_id", teacherId); put("subject_id", subjectId); put("assigned_by", uid()) }
        val r = SupabaseClient.upsert("teacher_subjects", payload, token(), "teacher_id,subject_id")
        if (!r.ok) error(parseError(r.body))
    }

    fun removeTeacherSubject(teacherId: String, subjectId: String): Result<Unit> = runCatching {
        val r = SupabaseClient.deleteWhere("teacher_subjects", "teacher_id=eq.$teacherId&subject_id=eq.$subjectId", token())
        if (!r.ok) error(parseError(r.body))
    }

    fun fetchTeacherSubjects(teacherId: String): Result<List<String>> = runCatching {
        val r = SupabaseClient.select("teacher_subjects", "select=subject_id&teacher_id=eq.$teacherId", token())
        if (!r.ok) error(parseError(r.body))
        val arr = r.jsonArray() ?: JSONArray()
        (0 until arr.length()).map { arr.getJSONObject(it).optString("subject_id") }
    }

    fun fetchAllTeacherSubjects(): Result<List<Pair<String, String>>> = runCatching {
        val r = SupabaseClient.select("teacher_subjects", "select=teacher_id,subject_id", token())
        if (!r.ok) error(parseError(r.body))
        val arr = r.jsonArray() ?: JSONArray()
        (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            o.optString("teacher_id") to o.optString("subject_id")
        }
    }

    fun updateProfileRole(profileId: String, role: String): Result<Unit> = runCatching {
        val r = SupabaseClient.update("profiles", "id=eq.$profileId", JSONObject().put("role", role), token())
        if (!r.ok) error(parseError(r.body))
    }

    fun deleteSubject(subjectId: String): Result<Unit> = runCatching {
        val r = SupabaseClient.deleteWhere("subjects", "id=eq.$subjectId", token())
        if (!r.ok) error(parseError(r.body))
    }

    fun countRows(table: String, filter: String = ""): Result<Int> = runCatching {
        val q = "select=id" + if (filter.isNotBlank()) "&$filter" else ""
        val r = SupabaseClient.select(table, q, token())
        if (!r.ok) error(parseError(r.body))
        r.jsonArray()?.length() ?: 0
    }

    // ---------- Assignments ----------
    fun createAssignment(subjectId: String, title: String, instructions: String, dueAt: String?): Result<Unit> = runCatching {
        val payload = JSONObject().apply {
            put("subject_id", subjectId); put("teacher_id", uid()); put("title", title); put("instructions", instructions)
            if (dueAt != null) put("due_at", dueAt) else put("due_at", JSONObject.NULL)
        }
        val r = SupabaseClient.insert("assignments", payload, token())
        if (!r.ok) error(parseError(r.body))
    }

    fun fetchAssignmentsForSubject(subjectId: String): Result<JSONArray> = runCatching {
        val r = SupabaseClient.select("assignments", "select=*&subject_id=eq.$subjectId&order=created_at.desc", token())
        if (!r.ok) error(parseError(r.body))
        r.jsonArray() ?: JSONArray()
    }

    fun submitAssignment(assignmentId: String, note: String): Result<Unit> = runCatching {
        val payload = JSONObject().apply {
            put("assignment_id", assignmentId); put("student_id", uid())
            put("status", "submitted"); put("note", note)
            put("submitted_at", java.time.OffsetDateTime.now().toString())
        }
        val r = SupabaseClient.upsert("assignment_submissions", payload, token(), "assignment_id,student_id")
        if (!r.ok) error(parseError(r.body))
    }

    // ---------- helpers ----------
    private fun parseError(body: String): String {
        return try {
            val j = JSONObject(body)
            j.optString("error_description", j.optString("msg", j.optString("message", body)))
        } catch (_: Exception) { body.take(200) }
    }

    private fun profileFrom(o: JSONObject): Profile {
        val req = mutableListOf<String>()
        o.optJSONArray("requested_subjects")?.let { arr ->
            for (i in 0 until arr.length()) req.add(arr.optString(i))
        }
        return Profile(
            id = o.optString("id"),
            fullName = o.optString("full_name"),
            email = o.optString("email"),
            role = o.optString("role", "student"),
            approvalStatus = o.optString("approval_status", "approved"),
            gradeLevel = o.optString("grade_level", ""),
            qualifications = o.optString("qualifications", ""),
            rejectionReason = o.optString("rejection_reason", ""),
            requestedSubjects = req
        )
    }

    private fun subjectFrom(o: JSONObject) = Subject(
        id = o.optString("id"),
        slug = o.optString("slug"),
        name = o.optString("name"),
        colorHex = o.optString("color_hex", "#3B82F6"),
        description = o.optString("description", ""),
        isActive = o.optBoolean("is_active", true)
    )

    private fun lessonFrom(o: JSONObject): Lesson {
        fun arr(key: String): List<String> {
            val a = o.optJSONArray(key) ?: return emptyList()
            return (0 until a.length()).map { a.optString(it) }
        }
        return Lesson(
            id = o.optString("id"),
            subjectId = o.optString("subject_id"),
            chapterTitle = o.optString("chapter_title"),
            summary = o.optString("summary", ""),
            contentMarkdown = o.optString("content_markdown", ""),
            keyConcepts = arr("key_concepts"),
            examples = arr("examples"),
            orderIndex = o.optInt("order_index", 0),
            isPublished = o.optBoolean("is_published", false),
            estimatedMinutes = o.optInt("estimated_minutes", 20),
            difficulty = o.optString("difficulty", "beginner"),
            updatedAt = o.optString("updated_at", "")
        )
    }

    private fun materialFrom(o: JSONObject) = StudyMaterial(
        id = o.optString("id"),
        lessonId = o.optString("lesson_id", null),
        subjectId = o.optString("subject_id"),
        title = o.optString("title"),
        materialType = o.optString("material_type", "pdf"),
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

    private fun questionFrom(o: JSONObject): QuestionItemRemote {
        val opts = mutableListOf<QuestionOptionRemote>()
        val oa = o.optJSONArray("options") ?: JSONArray()
        for (i in 0 until oa.length()) {
            val oo = oa.getJSONObject(i)
            opts.add(QuestionOptionRemote(oo.optString("label"), oo.optBoolean("correct"), oo.optString("rationale","")))
        }
        val steps = mutableListOf<QuestionStepRemote>()
        val sa = o.optJSONArray("steps") ?: JSONArray()
        for (i in 0 until sa.length()) {
            val so = sa.getJSONObject(i)
            steps.add(QuestionStepRemote(so.optString("title"), so.optString("detail")))
        }
        return QuestionItemRemote(
            id = o.optString("id"), subjectId = o.optString("subject_id"),
            badge = o.optString("badge",""), mode = o.optString("mode",""),
            prompt = o.optString("prompt"), formula = o.optString("formula", null),
            hint = o.optString("hint", null), steps = steps, options = opts
        )
    }
}

data class QuestionOptionRemote(val label: String, val correct: Boolean, val rationale: String)
data class QuestionStepRemote(val title: String, val detail: String)
data class QuestionItemRemote(
    val id: String, val subjectId: String, val badge: String, val mode: String,
    val prompt: String, val formula: String?, val hint: String?,
    val steps: List<QuestionStepRemote>, val options: List<QuestionOptionRemote>
)
