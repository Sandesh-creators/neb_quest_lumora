package com.lumora.learning.data.cache

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

object LocalCache {
    private fun file(ctx: Context, name: String) = File(ctx.filesDir, "cache_$name.json")

    fun write(ctx: Context, name: String, content: String) {
        try { file(ctx, name).writeText(content) } catch (_: Exception) {}
    }
    fun read(ctx: Context, name: String): String? {
        return try { val f = file(ctx, name); if (f.exists()) f.readText() else null } catch (_: Exception) { null }
    }
    fun readArray(ctx: Context, name: String): JSONArray? = try { read(ctx, name)?.let { JSONArray(it) } } catch (_: Exception) { null }
    fun readObject(ctx: Context, name: String): JSONObject? = try { read(ctx, name)?.let { JSONObject(it) } } catch (_: Exception) { null }

    fun cacheQuestions(ctx: Context, subjectId: String, json: String) = write(ctx, "questions_$subjectId", json)
    fun getQuestions(ctx: Context, subjectId: String): JSONArray? = readArray(ctx, "questions_$subjectId")

    fun cacheLessons(ctx: Context, subjectId: String, json: String) = write(ctx, "lessons_$subjectId", json)
    fun getLessons(ctx: Context, subjectId: String): JSONArray? = readArray(ctx, "lessons_$subjectId")

    fun cacheMaterials(ctx: Context, subjectId: String, json: String) = write(ctx, "materials_$subjectId", json)
    fun getMaterials(ctx: Context, subjectId: String): JSONArray? = readArray(ctx, "materials_$subjectId")

    fun cacheSubjects(ctx: Context, json: String) = write(ctx, "subjects", json)
    fun getSubjects(ctx: Context): JSONArray? = readArray(ctx, "subjects")

    // Pending sync queues
    fun queueAttempt(ctx: Context, payload: JSONObject) {
        val arr = readArray(ctx, "pending_attempts") ?: JSONArray()
        arr.put(payload)
        write(ctx, "pending_attempts", arr.toString())
    }
    fun drainAttempts(ctx: Context): JSONArray {
        val arr = readArray(ctx, "pending_attempts") ?: JSONArray()
        write(ctx, "pending_attempts", "[]")
        return arr
    }
    fun queueProgress(ctx: Context, payload: JSONObject) {
        val arr = readArray(ctx, "pending_progress") ?: JSONArray()
        // replace same lesson_id+student
        val out = JSONArray()
        val lid = payload.optString("lesson_id")
        var replaced = false
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            if (o.optString("lesson_id") == lid) { out.put(payload); replaced = true } else out.put(o)
        }
        if (!replaced) out.put(payload)
        write(ctx, "pending_progress", out.toString())
    }
    fun drainProgress(ctx: Context): JSONArray {
        val arr = readArray(ctx, "pending_progress") ?: JSONArray()
        write(ctx, "pending_progress", "[]")
        return arr
    }

    fun hasPending(ctx: Context): Boolean {
        return ((readArray(ctx, "pending_attempts")?.length() ?: 0) > 0) ||
               ((readArray(ctx, "pending_progress")?.length() ?: 0) > 0)
    }
}
