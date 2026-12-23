package com.lumora.learning.data.cache

import android.content.Context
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
        val pendingDb = try { OfflineDbHelper.get(ctx).pendingSyncCount() } catch (_: Exception) { 0 }
        if (!LocalCache.hasPending(ctx) && pendingDb <= 0) return
        val appCtx = ctx.applicationContext
        running = true
        io.execute {
            try {
                val token = PreferencesManager.getAccessToken() ?: return@execute
                // legacy JSON progress queue
                val progress = LocalCache.readArray(appCtx, "pending_progress") ?: JSONArray()
                val remainProgress = JSONArray()
                for (i in 0 until progress.length()) {
                    val o = progress.getJSONObject(i)
                    val r = SupabaseClient.upsert("lesson_progress", o, token, "student_id,lesson_id")
                    if (!r.ok) remainProgress.put(o)
                }
                LocalCache.write(appCtx, "pending_progress", remainProgress.toString())

                // legacy JSON attempts queue
                val attempts = LocalCache.readArray(appCtx, "pending_attempts") ?: JSONArray()
                val remainAttempts = JSONArray()
                for (i in 0 until attempts.length()) {
                    val o = attempts.getJSONObject(i)
                    val r = SupabaseClient.insert("quiz_attempts", o, token)
                    if (!r.ok) remainAttempts.put(o)
                }
                LocalCache.write(appCtx, "pending_attempts", remainAttempts.toString())

                // SQLite offline_sync_queue
                val db = OfflineDbHelper.get(appCtx)
                for (entry in db.listSync(100)) {
                    val ok = try {
                        val r = when (entry.kind) {
                            "progress" -> SupabaseClient.upsert("lesson_progress", entry.payload, token, "student_id,lesson_id")
                            "quiz_attempt" -> SupabaseClient.insert("quiz_attempts", entry.payload, token)
                            else -> { db.deleteSync(entry.id); continue }
                        }
                        r.ok
                    } catch (_: Exception) { false }
                    if (ok) db.deleteSync(entry.id) else db.bumpSyncAttempt(entry.id)
                }
            } catch (_: Exception) {
            } finally {
                running = false
            }
        }
    }
}
