package com.lumora.learning.data.cache

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.lumora.learning.PreferencesManager
import com.lumora.learning.data.supabase.SupabaseClient
import com.lumora.learning.data.supabase.SupabaseRepository
import org.json.JSONArray
import java.util.concurrent.Executors

/** Syncs queued offline lesson progress and quiz attempts to Supabase when connectivity returns. */
object SyncManager {
    private val io = Executors.newSingleThreadExecutor()
    @Volatile private var running = false

    fun syncAsync(ctx: Context) {
        if (running) return
        if (PreferencesManager.getAccessToken().isNullOrBlank() || PreferencesManager.getAccessToken() == "offline") return
        if (!SupabaseRepository.isConfigured() || !OfflineStore.isOnline(ctx)) return
        if (!LocalCache.hasPending(ctx)) return
        val appCtx = ctx.applicationContext
        running = true
        io.execute {
            try {
                val token = PreferencesManager.getAccessToken() ?: return@execute
                // progress
                val progress = LocalCache.readArray(appCtx, "pending_progress") ?: JSONArray()
                val remainProgress = JSONArray()
                for (i in 0 until progress.length()) {
                    val o = progress.getJSONObject(i)
                    val r = SupabaseClient.upsert("lesson_progress", o, token, "student_id,lesson_id")
                    if (!r.ok) remainProgress.put(o)
                }
                LocalCache.write(appCtx, "pending_progress", remainProgress.toString())

                // attempts
                val attempts = LocalCache.readArray(appCtx, "pending_attempts") ?: JSONArray()
                val remainAttempts = JSONArray()
                for (i in 0 until attempts.length()) {
                    val o = attempts.getJSONObject(i)
                    val r = SupabaseClient.insert("quiz_attempts", o, token)
                    if (!r.ok) remainAttempts.put(o)
                }
                LocalCache.write(appCtx, "pending_attempts", remainAttempts.toString())
            } catch (_: Exception) {
            } finally {
                running = false
            }
        }
    }
}
