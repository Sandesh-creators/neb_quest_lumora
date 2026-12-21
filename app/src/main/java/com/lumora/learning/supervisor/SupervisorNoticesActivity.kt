package com.lumora.learning.supervisor

import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import com.lumora.learning.R
import com.lumora.learning.common.UiKit
import com.lumora.learning.data.cache.OfflineStore
import com.lumora.learning.data.supabase.Announcement
import com.lumora.learning.data.supabase.Subject
import com.lumora.learning.data.supabase.SupabaseRepository

class SupervisorNoticesActivity : SupervisorBaseActivity() {

    private var subjects: List<Subject> = emptyList()
    private var announcements: List<Announcement> = emptyList()
    private var questionCounts: Map<String, Int> = emptyMap()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupHeader("Notices & Question Bank", "School-wide announcements and subject bank health")
        loadData()
    }

    private fun remoteReady() = SupabaseRepository.isConfigured() && OfflineStore.isOnline(this)

    private fun loadData() {
        val c = contentContainer()
        c.removeAllViews()
        if (!remoteReady()) {
            c.addView(UiKit.emptyText(this, "Connect to Supabase to manage notices and inspect the question bank."))
            return
        }
        c.addView(UiKit.emptyText(this, "Loading notices & question bank health…"))
        runAsync({
            val subs = SupabaseRepository.fetchAllSubjects().getOrNull().orEmpty()
            val anns = SupabaseRepository.fetchAnnouncements(null).getOrNull().orEmpty()
            val counts = mutableMapOf<String, Int>()
            subs.forEach { s ->
                counts[s.id] = SupabaseRepository.fetchQuestionsForSubject(s.id).getOrNull()?.size ?: 0
            }
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                subjects = subs
                announcements = anns
                questionCounts = counts
                render()
            }
        })
    }

    private fun render() {
        val c = contentContainer()
        c.removeAllViews()

        val postBtn = UiKit.primaryButton(this, "+ Post School-Wide Notice")
        postBtn.setOnClickListener { showPostDialog() }
        c.addView(postBtn)
        c.addView(UiKit.space(this, 10))

        c.addView(UiKit.text(this, "Recent Announcements (${announcements.size})", 17f, true, resources.getColor(R.color.text_primary_light, theme)))
        if (announcements.isEmpty()) {
            c.addView(UiKit.emptyText(this, "No announcements posted yet."))
        } else {
            announcements.forEach { a ->
                val card = UiKit.card(this)
                card.addView(UiKit.text(this, a.title, 15f, true, resources.getColor(R.color.text_primary_light, theme)))
                card.addView(UiKit.text(this, a.body, 13f, false, resources.getColor(R.color.text_secondary_light, theme)))
                val scope = if (a.subjectId == null) "School-wide" else (subjects.firstOrNull { it.id == a.subjectId }?.name ?: "Subject")
                card.addView(UiKit.text(this, "$scope · ${a.createdAt.take(10)}", 11f, false, resources.getColor(R.color.accent_secondary, theme)))
                c.addView(card)
            }
        }

        c.addView(UiKit.space(this, 12))
        c.addView(UiKit.text(this, "Question Bank Health", 17f, true, resources.getColor(R.color.text_primary_light, theme)))
        c.addView(UiKit.space(this, 6))
        if (subjects.isEmpty()) {
            c.addView(UiKit.emptyText(this, "No subjects created yet."))
        } else {
            subjects.forEach { s ->
                val count = questionCounts[s.id] ?: 0
                val status = when {
                    count == 0 -> "❌ No questions — students can't take checks"
                    count < 5 -> "⚠ Low ($count) — add more questions"
                    else -> "✅ Healthy ($count questions)"
                }
                val card = UiKit.card(this)
                card.addView(UiKit.text(this, s.name, 15f, true, resources.getColor(R.color.text_primary_light, theme)))
                card.addView(UiKit.text(this, status, 12f, false, resources.getColor(
                    when { count == 0 -> R.color.accent_warning; count < 5 -> R.color.accent_warning; else -> R.color.accent_success }, theme)))
                c.addView(card)
            }
        }
    }

    private fun showPostDialog() {
        val view = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(UiKit.dp(this@SupervisorNoticesActivity, 20), UiKit.dp(this@SupervisorNoticesActivity, 8), UiKit.dp(this@SupervisorNoticesActivity, 20), 0) }
        val etTitle = EditText(this).apply { hint = "Notice title"; minHeight = UiKit.dp(this@SupervisorNoticesActivity, 48) }
        val etBody = EditText(this).apply { hint = "Message for all students & teachers"; minHeight = UiKit.dp(this@SupervisorNoticesActivity, 100); inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE }
        listOf(etTitle, etBody).forEach { view.addView(it) }
        AlertDialog.Builder(this)
            .setTitle("School-Wide Announcement")
            .setView(ScrollView(this).apply { addView(view) })
            .setPositiveButton("Post") { _, _ ->
                val title = etTitle.text.toString().trim()
                if (title.isBlank()) { toast("Title required"); return@setPositiveButton }
                runAsync({
                    val res = SupabaseRepository.postAnnouncement(title, etBody.text.toString().trim(), null)
                    runOnUiThread {
                        toast(if (res.isSuccess) "School-wide notice posted" else "Failed: ${res.exceptionOrNull()?.message}")
                        loadData()
                    }
                })
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
