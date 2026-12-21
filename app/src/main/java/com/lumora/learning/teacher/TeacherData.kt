package com.lumora.learning.teacher

import android.content.Context
import com.lumora.learning.PreferencesManager
import com.lumora.learning.data.cache.LocalCache
import com.lumora.learning.data.cache.OfflineStore
import com.lumora.learning.data.supabase.Subject
import com.lumora.learning.data.supabase.SupabaseRepository

object TeacherData {
    private const val KEY_ASSIGNED = "teacher_assigned_subjects_full"

    fun isRemoteReady(ctx: Context): Boolean =
        SupabaseRepository.isConfigured() &&
        !PreferencesManager.getAccessToken().isNullOrBlank() &&
        PreferencesManager.getAccessToken() != "offline" &&
        OfflineStore.isOnline(ctx)

    /** Teachers only see subjects assigned to them by a supervisor. */
    fun assignedSubjects(ctx: Context): List<Subject> {
        if (isRemoteReady(ctx)) {
            val uid = PreferencesManager.getUserId() ?: ""
            val idRes = SupabaseRepository.fetchTeacherSubjects(uid)
            val allRes = SupabaseRepository.fetchAllSubjects()
            if (idRes.isSuccess && allRes.isSuccess) {
                val ids = idRes.getOrNull().orEmpty().toSet()
                val assigned = allRes.getOrNull().orEmpty().filter { it.id in ids && it.isActive }
                LocalCache.write(ctx, KEY_ASSIGNED, OfflineStore.subjectsToJsonArray(assigned).toString())
                return assigned
            }
        }
        val cached = OfflineStore.subjectsFromJsonString(LocalCache.read(ctx, KEY_ASSIGNED))
        if (cached.isNotEmpty()) return cached
        // Offline/dev fallback only when Supabase isn't configured at all
        if (!SupabaseRepository.isConfigured() || PreferencesManager.getAccessToken() == "offline") {
            return OfflineStore.builtInSubjects()
        }
        return emptyList()
    }
}
