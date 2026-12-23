package com.lumora.learning.auth

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.transition.AutoTransition
import androidx.transition.TransitionManager
import com.lumora.learning.PreferencesManager
import com.lumora.learning.R
import com.lumora.learning.common.BaseActivity
import com.lumora.learning.common.LumoraApp
import com.lumora.learning.common.LumoraMotion
import com.lumora.learning.common.UiKit
import com.lumora.learning.data.cache.OfflineStore
import com.lumora.learning.data.supabase.Subject
import com.lumora.learning.data.supabase.SupabaseRepository
import com.lumora.learning.student.StudentHomeActivity
import com.lumora.learning.teacher.TeacherHomeActivity
import com.lumora.learning.supervisor.SupervisorHomeActivity

class AuthActivity : BaseActivity() {

    private var subjects: List<Subject> = emptyList()
    private val selectedSubjectSlugs = mutableSetOf<String>()
    private var selectedRole = "student"
    private var glowAnim: ObjectAnimator? = null
    private var glowPulse: ValueAnimator? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (PreferencesManager.isLoggedIn()) {
            if (SupabaseRepository.isConfigured() && PreferencesManager.getAccessToken() != "offline" && OfflineStore.isOnline(this)) {
                setContentView(R.layout.activity_auth)
                applyAccessibility()
                setupUi()
                showStatus("Checking your account…")
                fetchProfileAndRoute(null)
            } else {
                routeByRole(PreferencesManager.getUserRole(), PreferencesManager.getApprovalStatus())
            }
            return
        }
        setContentView(R.layout.activity_auth)
        applyAccessibility()
        setupUi()
        loadSubjectsForTeacherForm()
    }

    override fun onContentChanged() {
        super.onContentChanged()
        styleAuthBackground()
    }

    private fun styleAuthBackground() {
        val root = findViewById<View>(R.id.root_auth) ?: return
        val primaryContainer = UiKit.primaryContainer(this)
        val canvas = UiKit.canvas(this)
        root.background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(primaryContainer, canvas, canvas))
        val glow = findViewById<View>(R.id.view_glow) ?: return
        val glowColor = UiKit.primary(this)
        val c1 = Color.argb(110, Color.red(glowColor), Color.green(glowColor), Color.blue(glowColor))
        val c2 = Color.argb(0, Color.red(glowColor), Color.green(glowColor), Color.blue(glowColor))
        glow.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            gradientType = GradientDrawable.RADIAL_GRADIENT
            gradientRadius = UiKit.dp(this@AuthActivity, 100).toFloat()
            colors = intArrayOf(c1, c2)
        }
        glow.setTag(R.id.tag_high_contrast_safe, true)
        root.setTag(R.id.tag_high_contrast_safe, false)
    }

    private fun startBreathingGlow() {
        val glow = findViewById<View>(R.id.view_glow) ?: return
        if (isReducedMotion()) {
            glow.alpha = 0.6f
            return
        }
        glowAnim?.cancel(); glowPulse?.cancel()
        glowAnim = ObjectAnimator.ofFloat(glow, View.ALPHA, 0.35f, 0.9f).apply {
            duration = 2600L
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            start()
        }
        glowPulse = ValueAnimator.ofFloat(0.9f, 1.14f).apply {
            duration = 3400L
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            addUpdateListener { anim ->
                val s = anim.animatedValue as Float
                glow.scaleX = s; glow.scaleY = s
            }
            start()
        }
    }

    private fun setupUi() {
        val roleStudent = findViewById<View>(R.id.role_student)
        val roleTeacher = findViewById<View>(R.id.role_teacher)
        val roleSupervisor = findViewById<View>(R.id.role_supervisor)
        roleStudent.setOnClickListener { selectRole("student", animate = true) }
        roleTeacher.setOnClickListener { selectRole("teacher", animate = true) }
        roleSupervisor.setOnClickListener { selectRole("supervisor", animate = true) }
        listOf(roleStudent, roleTeacher, roleSupervisor).forEach { LumoraMotion.bindPressScale(it, 0.97f) }

        findViewById<Button>(R.id.btn_student_login).setOnClickListener { doStudentLogin() }
        findViewById<Button>(R.id.btn_student_signup).setOnClickListener { doStudentSignup() }
        findViewById<Button>(R.id.btn_teacher_login).setOnClickListener { doTeacherLogin() }
        findViewById<Button>(R.id.btn_teacher_apply).setOnClickListener { doTeacherApply() }
        findViewById<Button>(R.id.btn_supervisor_login).setOnClickListener { doSupervisorLogin() }
        listOf(
            R.id.btn_student_login, R.id.btn_student_signup,
            R.id.btn_teacher_login, R.id.btn_teacher_apply,
            R.id.btn_supervisor_login
        ).forEach { LumoraMotion.bindPressScale(findViewById(it)) }

        findViewById<View>(R.id.btn_refresh_status).setOnClickListener {
            if (SupabaseRepository.isConfigured() && OfflineStore.isOnline(this)) {
                fetchProfileAndRoute(PreferencesManager.getUserRole())
            } else {
                LumoraMotion.bounceIcon(findViewById(R.id.btn_refresh_status))
                toast("You're offline — showing saved application status")
            }
        }
        findViewById<TextView>(R.id.tv_toggle_mode).setOnClickListener {
            styledDialog()
                .setTitle("Signing in to Lumora")
                .setMessage(
                    "1. Pick Student, Teacher or Supervisor above.\n" +
                        "2. Approved teachers can sign in with email + password.\n" +
                        "3. New teachers apply with qualifications and subjects; a supervisor reviews the application.\n" +
                        "4. Supervisors are created by the school — there is no public sign-up."
                )
                .setPositiveButton("Got it", null)
                .show()
        }

        selectRole("student", animate = false)
        styleAuthBackground()
        startBreathingGlow()
    }

    private fun selectRole(role: String, animate: Boolean) {
        selectedRole = role
        val container = findViewById<ViewGroup>(R.id.auth_container)
        if (animate && container != null && !isReducedMotion()) {
            TransitionManager.beginDelayedTransition(container, AutoTransition().apply {
                duration = LumoraMotion.STANDARD
            })
        }
        findViewById<View>(R.id.form_student).visibility = if (role == "student") View.VISIBLE else View.GONE
        findViewById<View>(R.id.form_teacher).visibility = if (role == "teacher") View.VISIBLE else View.GONE
        findViewById<View>(R.id.form_supervisor).visibility = if (role == "supervisor") View.VISIBLE else View.GONE
        findViewById<View>(R.id.panel_status).visibility = View.GONE
        styleRoleCards()
        if (animate) {
            val targetForm = findViewById<View>(
                when (role) {
                    "teacher" -> R.id.form_teacher
                    "supervisor" -> R.id.form_supervisor
                    else -> R.id.form_student
                }
            )
            targetForm.post {
                findViewById<androidx.core.widget.NestedScrollView>(R.id.scroll_auth)
                    ?.smoothScrollTo(0, maxOf(0, targetForm.top - UiKit.dp(this, 12)))
            }
        }
    }

    private fun styleRoleCards() {
        val primary = UiKit.primary(this)
        val onPrimary = UiKit.onPrimary(this)
        val container = UiKit.primaryContainer(this)
        val onContainer = UiKit.onPrimaryContainer(this)
        val card = UiKit.cardBgColor(this)
        val hairline = UiKit.hairline(this)
        val ink = UiKit.ink(this)
        val inkSec = UiKit.inkSecondary(this)

        fun style(cardId: Int, iconId: Int, labelId: Int, role: String) {
            val v = findViewById<View>(cardId)
            val icon = findViewById<ImageView>(iconId)
            val label = findViewById<TextView>(labelId)
            val iv = v as? LinearLayout
            val selected = selectedRole == role
            v.background = GradientDrawable().apply {
                cornerRadius = UiKit.dp(this@AuthActivity, 20).toFloat()
                if (selected) {
                    setColor(container)
                    setStroke(UiKit.dp(this@AuthActivity, 2), primary)
                } else {
                    setColor(card)
                    setStroke(UiKit.dp(this@AuthActivity, 1), hairline)
                }
            }
            icon.imageTintList = android.content.res.ColorStateList.valueOf(if (selected) primary else inkSec)
            label.setTextColor(if (selected) onContainer else ink)
            v.isSelected = selected
        }
        style(R.id.role_student, R.id.iv_role_student, R.id.tv_role_student, "student")
        style(R.id.role_teacher, R.id.iv_role_teacher, R.id.tv_role_teacher, "teacher")
        style(R.id.role_supervisor, R.id.iv_role_supervisor, R.id.tv_role_supervisor, "supervisor")
    }

    private fun loadSubjectsForTeacherForm() {
        val container = findViewById<LinearLayout>(R.id.container_subject_choices)
        container.removeAllViews()
        val fallback = listOf("physics" to "Physics", "mathematics" to "Mathematics", "chemistry" to "Chemistry", "biology" to "Biology")
        renderSubjectChoices(container, fallback)
        if (SupabaseRepository.isConfigured()) {
            io.execute {
                val res = SupabaseRepository.fetchSubjects()
                if (res.isSuccess) {
                    subjects = res.getOrNull().orEmpty()
                    runOnUiThread {
                        if (subjects.isNotEmpty() && !isFinishing && !isDestroyed) {
                            renderSubjectChoices(container, subjects.map { it.slug to it.name })
                        }
                    }
                }
            }
        }
    }

    private fun renderSubjectChoices(container: LinearLayout, choices: List<Pair<String, String>>) {
        container.removeAllViews()
        val primary = UiKit.primary(this)
        val onPrimary = UiKit.onPrimary(this)
        val ink = UiKit.ink(this)
        choices.forEachIndexed { index, (slug, name) ->
            if (index % 2 == 0) {
                val newRow = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                        bottomMargin = UiKit.dp(this@AuthActivity, 8)
                    }
                }
                container.addView(newRow)
            }
            val chip = TextView(this).apply {
                text = name
                textSize = 13f
                gravity = Gravity.CENTER
                minHeight = UiKit.dp(this@AuthActivity, 48)
                setPadding(UiKit.dp(this@AuthActivity, 8), UiKit.dp(this@AuthActivity, 8), UiKit.dp(this@AuthActivity, 8), UiKit.dp(this@AuthActivity, 8))
                isClickable = true
                isFocusable = true
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    if (index % 2 == 0) marginEnd = UiKit.dp(this@AuthActivity, 4) else marginStart = UiKit.dp(this@AuthActivity, 4)
                }
                try { typeface = androidx.core.content.res.ResourcesCompat.getFont(this@AuthActivity, R.font.lexend_semibold) } catch (_: Exception) {}
            }
            fun refresh() {
                val checked = selectedSubjectSlugs.contains(slug)
                chip.isSelected = checked
                chip.setTextColor(if (checked) onPrimary else ink)
                chip.setBackgroundResource(if (checked) R.drawable.bg_pill_selected else R.drawable.bg_pill_unselected)
            }
            chip.setOnClickListener {
                if (selectedSubjectSlugs.contains(slug)) selectedSubjectSlugs.remove(slug) else selectedSubjectSlugs.add(slug)
                refresh()
                LumoraMotion.pop(chip, 1.04f)
            }
            refresh()
            (container.getChildAt(container.childCount - 1) as? LinearLayout)?.addView(chip)
        }
        if (choices.size % 2 == 1) {
            val lastRow = container.getChildAt(container.childCount - 1) as? LinearLayout
            lastRow?.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f).apply {
                marginStart = UiKit.dp(this@AuthActivity, 4)
            })
        }
    }

    private fun setBusy(busy: Boolean) {
        findViewById<ProgressBar>(R.id.progress_auth).visibility = if (busy) View.VISIBLE else View.GONE
        findViewById<Button>(R.id.btn_student_login).isEnabled = !busy
        findViewById<Button>(R.id.btn_student_signup).isEnabled = !busy
        findViewById<Button>(R.id.btn_teacher_login).isEnabled = !busy
        findViewById<Button>(R.id.btn_teacher_apply).isEnabled = !busy
        findViewById<Button>(R.id.btn_supervisor_login).isEnabled = !busy
    }

    private fun showStatus(msg: String) {
        val panel = findViewById<View>(R.id.panel_status)
        val tv = findViewById<TextView>(R.id.tv_status)
        panel.visibility = View.VISIBLE
        tv.text = msg
        findViewById<View>(R.id.btn_signout_status).visibility = View.GONE
        val stepper = findViewById<LinearLayout>(R.id.container_stepper)
        if (stepper != null) stepper.removeAllViews()
        val chips = findViewById<LinearLayout>(R.id.container_requested_subjects)
        if (chips != null) chips.removeAllViews()
        findViewById<TextView>(R.id.tv_status_heading).text = "Account Status"
    }

    private fun doStudentLogin() {
        val email = findViewById<EditText>(R.id.et_student_email).text.toString().trim()
        val pass = findViewById<EditText>(R.id.et_student_password).text.toString()
        if (email.isBlank() || pass.isBlank()) { toast("Enter email and password"); return }
        if (!SupabaseRepository.isConfigured()) { offlineStudentLogin(email); return }
        setBusy(true)
        io.execute {
            val res = SupabaseRepository.signIn(email, pass)
            runOnUiThread {
                if (res.isFailure) { setBusy(false); toast(res.exceptionOrNull()?.message ?: "Login failed"); return@runOnUiThread }
                val s = res.getOrNull()!!
                PreferencesManager.setSession(s.accessToken, s.refreshToken, s.userId, s.email, "student", null, "approved")
                fetchProfileAndRoute("student")
            }
        }
    }

    private fun doStudentSignup() {
        val name = findViewById<EditText>(R.id.et_student_name).text.toString().trim()
        val email = findViewById<EditText>(R.id.et_student_email).text.toString().trim()
        val pass = findViewById<EditText>(R.id.et_student_password).text.toString()
        val grade = findViewById<EditText>(R.id.et_student_grade).text.toString().trim()
        val section = findViewById<EditText>(R.id.et_student_section).text.toString().trim()
        if (name.isBlank() || email.isBlank() || pass.length < 6) { toast("Enter name, valid email, and password (6+ chars)"); return }
        if (!SupabaseRepository.isConfigured()) { offlinePreview(email, "student", name); return }
        setBusy(true)
        io.execute {
            val res = SupabaseRepository.signUpStudent(email, pass, name, grade, section)
            runOnUiThread {
                if (res.isFailure) { setBusy(false); toast(res.exceptionOrNull()?.message ?: "Sign up failed"); return@runOnUiThread }
                val s = res.getOrNull()!!
                PreferencesManager.setSession(s.accessToken, s.refreshToken, s.userId, s.email, "student", name, "approved")
                fetchProfileAndRoute("student")
            }
        }
    }

    private fun doTeacherLogin() {
        val email = findViewById<EditText>(R.id.et_teacher_email).text.toString().trim()
        val pass = findViewById<EditText>(R.id.et_teacher_password).text.toString()
        if (email.isBlank() || pass.isBlank()) { toast("Enter email and password"); return }
        if (!SupabaseRepository.isConfigured()) { offlinePreview(email, "teacher", email.substringBefore("@")); return }
        setBusy(true)
        io.execute {
            val res = SupabaseRepository.signIn(email, pass)
            runOnUiThread {
                if (res.isFailure) { setBusy(false); toast(res.exceptionOrNull()?.message ?: "Login failed"); return@runOnUiThread }
                val s = res.getOrNull()!!
                PreferencesManager.setSession(s.accessToken, s.refreshToken, s.userId, s.email, "teacher", null, "pending")
                fetchProfileAndRoute("teacher")
            }
        }
    }

    private fun doTeacherApply() {
        val name = findViewById<EditText>(R.id.et_teacher_name).text.toString().trim()
        val email = findViewById<EditText>(R.id.et_teacher_email).text.toString().trim()
        val pass = findViewById<EditText>(R.id.et_teacher_password).text.toString()
        val qual = findViewById<EditText>(R.id.et_teacher_quals).text.toString().trim()
        if (name.isBlank() || email.isBlank() || pass.length < 6) { toast("Enter name, email, and password (6+ chars)"); return }
        if (selectedSubjectSlugs.isEmpty()) { toast("Select at least one subject you can teach"); return }
        if (!SupabaseRepository.isConfigured()) {
            PreferencesManager.setSession("offline", null, "local-teacher", email, "teacher", name, "pending")
            routeByRole("teacher", "pending")
            return
        }
        setBusy(true)
        io.execute {
            val res = SupabaseRepository.signUpTeacher(email, pass, name, qual, selectedSubjectSlugs.toList())
            runOnUiThread {
                if (res.isFailure) { setBusy(false); toast(res.exceptionOrNull()?.message ?: "Application failed"); return@runOnUiThread }
                val s = res.getOrNull()!!
                PreferencesManager.setSession(s.accessToken, s.refreshToken, s.userId, s.email, "teacher", name, "pending")
                fetchProfileAndRoute("teacher")
            }
        }
    }

    private fun doSupervisorLogin() {
        val email = findViewById<EditText>(R.id.et_supervisor_email).text.toString().trim()
        val pass = findViewById<EditText>(R.id.et_supervisor_password).text.toString()
        if (email.isBlank() || pass.isBlank()) { toast("Enter email and password"); return }
        if (!SupabaseRepository.isConfigured()) { offlinePreview(email, "supervisor", "Supervisor"); return }
        setBusy(true)
        io.execute {
            val res = SupabaseRepository.signIn(email, pass)
            runOnUiThread {
                if (res.isFailure) { setBusy(false); toast(res.exceptionOrNull()?.message ?: "Login failed"); return@runOnUiThread }
                val s = res.getOrNull()!!
                PreferencesManager.setSession(s.accessToken, s.refreshToken, s.userId, s.email, "supervisor", null, "approved")
                fetchProfileAndRoute("supervisor")
            }
        }
    }

    private fun fetchProfileAndRoute(expectedRole: String? = null) {
        setBusy(true)
        io.execute {
            val p = SupabaseRepository.fetchMyProfile()
            runOnUiThread {
                setBusy(false)
                if (p.isSuccess) {
                    val prof = p.getOrNull()!!
                    if (expectedRole != null && prof.role != expectedRole) {
                        SupabaseRepository.signOut()
                        val roleLabel = prof.role.replaceFirstChar { it.uppercase() }
                        toast("This account is registered as $roleLabel. Use the $roleLabel tab to sign in.")
                        recreate()
                        return@runOnUiThread
                    }
                    PreferencesManager.setSession(
                        PreferencesManager.getAccessToken(), PreferencesManager.getRefreshToken(),
                        prof.id, prof.email, prof.role, prof.fullName, prof.approvalStatus
                    )
                    if (prof.role == "teacher" && prof.approvalStatus != "approved") {
                        if (findViewById<View>(R.id.panel_status) == null) {
                            setContentView(R.layout.activity_auth); applyAccessibility(); setupUi()
                        }
                        showTeacherStatus(prof.approvalStatus, prof.rejectionReason, prof.requestedSubjects)
                        return@runOnUiThread
                    }
                    if (prof.role == "supervisor" && prof.approvalStatus != "approved") {
                        SupabaseRepository.signOut()
                        toast("Supervisor account is not approved. Contact the school administrator.")
                        recreate(); return@runOnUiThread
                    }
                    routeByRole(prof.role, prof.approvalStatus)
                } else {
                    routeByRole(PreferencesManager.getUserRole(), PreferencesManager.getApprovalStatus())
                }
            }
        }
    }

    private fun showTeacherStatus(status: String, reason: String, requested: List<String> = emptyList()) {
        val panel = findViewById<View>(R.id.panel_status)
        panel.visibility = View.VISIBLE
        // Ensure teacher form is selected behind the status panel
        selectedRole = "teacher"
        styleRoleCards()
        findViewById<TextView>(R.id.tv_status_heading).text = when (status) {
            "pending" -> "Teacher Application"
            "rejected" -> "Application Not Approved"
            "suspended" -> "Account Suspended"
            else -> "Application Status"
        }
        val msg = when (status) {
            "pending" -> "Your application is with a supervisor. We'll unlock the Teacher workspace as soon as it's approved and subjects are assigned."
            "rejected" -> "Your teacher application was rejected.\n\nReason: ${reason.ifBlank { "No reason provided." }}\n\nYou may contact your supervisor."
            "suspended" -> "Your teacher account has been suspended.\n\nReason: ${reason.ifBlank { "Contact your supervisor." }}"
            else -> "Your account status: $status"
        }
        findViewById<TextView>(R.id.tv_status).text = msg

        buildStepper(findViewById(R.id.container_stepper), status, reason)
        renderRequestedSubjectChips(findViewById(R.id.container_requested_subjects), requested)

        val signOut = findViewById<Button>(R.id.btn_signout_status)
        signOut.visibility = View.VISIBLE
        LumoraMotion.bindPressScale(signOut)
        signOut.setOnClickListener {
            SupabaseRepository.signOut()
            recreate()
        }
        val refresh = findViewById<View>(R.id.btn_refresh_status)
        refresh.visibility = View.VISIBLE
        if (status == "pending" && !isReducedMotion()) {
            LumoraMotion.pulse(refresh, 0.55f, 1f, 1100L)
        } else {
            LumoraMotion.stopPulse(refresh)
        }
        if (!isReducedMotion()) {
            LumoraMotion.slideUpIn(panel, 16, LumoraMotion.STANDARD)
        }
        findViewById<androidx.core.widget.NestedScrollView>(R.id.scroll_auth)
            ?.post { findViewById<androidx.core.widget.NestedScrollView>(R.id.scroll_auth)?.smoothScrollTo(0, 0) }
    }

    private fun buildStepper(container: LinearLayout, status: String, reason: String) {
        container.removeAllViews()
        val steps = when (status) {
            "pending" -> listOf(Triple("Applied", "done", "You submitted your application."), Triple("Under Review", "active", "A supervisor is reviewing."), Triple("Approved", "todo", "Teacher workspace unlocks."))
            "rejected" -> listOf(Triple("Applied", "done", "You submitted your application."), Triple("Under Review", "rejected", reason.ifBlank { "Not approved." }), Triple("Approved", "todo", "Not approved."))
            "suspended" -> listOf(Triple("Applied", "done", "Account created."), Triple("Under Review", "rejected", "Suspended."), Triple("Approved", "todo", "Contact supervisor."))
            else -> listOf(Triple("Applied", "done", ""), Triple("Under Review", "done", ""), Triple("Approved", "done", ""))
        }
        val primary = UiKit.primary(this)
        val success = UiKit.success(this)
        val warning = UiKit.warning(this)
        val danger = UiKit.danger(this)
        val tonal = UiKit.tonal(this)
        val ink = UiKit.ink(this)
        val inkSec = UiKit.inkSecondary(this)

        steps.forEachIndexed { index, (label, state, note) ->
            val step = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            val dotColor = when (state) {
                "done" -> success
                "active" -> warning
                "rejected" -> danger
                else -> tonal
            }
            val dot = TextView(this).apply {
                text = when (state) {
                    "done" -> "✓"
                    "active" -> "●"
                    "rejected" -> "✕"
                    else -> (index + 1).toString()
                }
                textSize = 13f
                gravity = Gravity.CENTER
                minWidth = UiKit.dp(this@AuthActivity, 34)
                minHeight = UiKit.dp(this@AuthActivity, 34)
                setTextColor(
                    when (state) {
                        "done" -> Color.WHITE
                        "active" -> Color.parseColor("#1F1300")
                        "rejected" -> Color.WHITE
                        else -> inkSec
                    }
                )
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(if (state == "todo") tonal else dotColor)
                }
                try { typeface = androidx.core.content.res.ResourcesCompat.getFont(this@AuthActivity, R.font.lexend_semibold) } catch (_: Exception) {}
            }
            step.addView(dot)
            step.addView(UiKit.text(this, label, 11f, state != "todo", if (state == "todo") inkSec else ink).apply {
                gravity = Gravity.CENTER
                setPadding(0, UiKit.dp(this@AuthActivity, 6), 0, 0)
                maxLines = 1
            })
            if (state == "active" && !isReducedMotion()) {
                LumoraMotion.pulse(dot, 0.55f, 1f, 900L)
            }
            container.addView(step)
            if (index < steps.lastIndex) {
                val line = View(this).apply {
                    background = GradientDrawable().apply {
                        cornerRadius = UiKit.dp(this@AuthActivity, 2).toFloat()
                        setColor(if (state == "done") success else tonal)
                    }
                    layoutParams = LinearLayout.LayoutParams(UiKit.dp(this@AuthActivity, 20), UiKit.dp(this@AuthActivity, 3)).apply {
                        bottomMargin = UiKit.dp(this@AuthActivity, 22)
                    }
                }
                container.addView(line)
            }
        }
    }

    private fun renderRequestedSubjectChips(container: LinearLayout, requested: List<String>) {
        container.removeAllViews()
        if (requested.isEmpty()) return
        val nameById = subjects.associate { it.id to it.name }
        val nameBySlug = (subjects.associate { it.slug.lowercase() to it.name } +
            mapOf("physics" to "Physics", "mathematics" to "Mathematics", "math" to "Mathematics", "chemistry" to "Chemistry", "biology" to "Biology"))
        val names = requested.map { slug ->
            nameById[slug] ?: nameBySlug[slug.lowercase()] ?: slug.replaceFirstChar { it.uppercase() }
        }
        container.addView(UiKit.text(this, "Requested subjects", 12f, true, UiKit.inkSecondary(this)))
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, UiKit.dp(this@AuthActivity, 6), 0, 0)
        }
        val chipContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        // Lay out chips in rows of 2 inside a vertical container
        var r: LinearLayout? = null
        names.forEachIndexed { i, name ->
            if (i % 2 == 0) {
                r = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                        bottomMargin = UiKit.dp(this@AuthActivity, 6)
                    }
                }
                chipContainer.addView(r)
            }
            val color = UiKit.subjectColor(this, name)
            val tint = UiKit.subjectTint(this, name)
            val chip = TextView(this).apply {
                text = name
                textSize = 12f
                gravity = Gravity.CENTER
                minHeight = UiKit.dp(this@AuthActivity, 36)
                setPadding(UiKit.dp(this@AuthActivity, 12), UiKit.dp(this@AuthActivity, 6), UiKit.dp(this@AuthActivity, 12), UiKit.dp(this@AuthActivity, 6))
                setTextColor(color)
                background = GradientDrawable().apply {
                    cornerRadius = UiKit.dp(this@AuthActivity, 18).toFloat()
                    setColor(tint)
                }
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    if (i % 2 == 0) marginEnd = UiKit.dp(this@AuthActivity, 4) else marginStart = UiKit.dp(this@AuthActivity, 4)
                }
                try { typeface = androidx.core.content.res.ResourcesCompat.getFont(this@AuthActivity, R.font.lexend_semibold) } catch (_: Exception) {}
            }
            r?.addView(chip)
        }
        container.addView(chipContainer)
    }

    private fun routeByRole(role: String?, approval: String?) {
        val r = role?.lowercase() ?: "student"
        if (r == "teacher" && approval != "approved") {
            setContentView(R.layout.activity_auth)
            applyAccessibility()
            setupUi()
            showTeacherStatus(approval ?: "pending", "")
            return
        }
        val intent = when (r) {
            "supervisor" -> Intent(this, SupervisorHomeActivity::class.java)
            "teacher" -> Intent(this, TeacherHomeActivity::class.java)
            else -> Intent(this, StudentHomeActivity::class.java)
        }
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }

    private fun offlinePreview(email: String, role: String, name: String) {
        toast("Offline preview mode — set Supabase keys in local.properties for live accounts")
        PreferencesManager.setSession("offline", null, "local-$role", email, role, name, "approved")
        routeByRole(role, "approved")
    }

    private fun offlineStudentLogin(email: String) {
        PreferencesManager.setSession("offline", null, "local-student", email, "student", email.substringBefore("@"), "approved")
        routeByRole("student", "approved")
    }

    private fun toast(msg: String) = LumoraApp.showToast(this, msg)

    override fun onDestroy() {
        glowAnim?.cancel()
        glowPulse?.cancel()
        super.onDestroy()
    }
}
