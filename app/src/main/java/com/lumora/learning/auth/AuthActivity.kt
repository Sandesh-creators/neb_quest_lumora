package com.lumora.learning.auth

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.*
import com.lumora.learning.R
import com.lumora.learning.common.BaseActivity
import com.lumora.learning.common.LumoraApp
import com.lumora.learning.PreferencesManager
import com.lumora.learning.data.cache.OfflineStore
import com.lumora.learning.data.supabase.SupabaseRepository
import com.lumora.learning.data.supabase.Subject
import com.lumora.learning.student.StudentHomeActivity
import com.lumora.learning.teacher.TeacherHomeActivity
import com.lumora.learning.supervisor.SupervisorHomeActivity

class AuthActivity : BaseActivity() {

    private var subjects: List<Subject> = emptyList()
    private val selectedSubjectSlugs = mutableSetOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // If already logged in, verify the profile with Supabase (when reachable) before routing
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

    private fun setupUi() {
        val roleSpinner = findViewById<Spinner>(R.id.spinner_role)
        val roles = listOf("Student", "Teacher", "Supervisor")
        roleSpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, roles)

        val studentForm = findViewById<View>(R.id.form_student)
        val teacherForm = findViewById<View>(R.id.form_teacher)
        val supervisorForm = findViewById<View>(R.id.form_supervisor)
        val statusPanel = findViewById<View>(R.id.panel_status)

        roleSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                studentForm.visibility = if (position == 0) View.VISIBLE else View.GONE
                teacherForm.visibility = if (position == 1) View.VISIBLE else View.GONE
                supervisorForm.visibility = if (position == 2) View.VISIBLE else View.GONE
                statusPanel.visibility = View.GONE
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        findViewById<Button>(R.id.btn_student_login).setOnClickListener { doStudentLogin() }
        findViewById<Button>(R.id.btn_student_signup).setOnClickListener { doStudentSignup() }
        findViewById<Button>(R.id.btn_teacher_login).setOnClickListener { doTeacherLogin() }
        findViewById<Button>(R.id.btn_teacher_apply).setOnClickListener { doTeacherApply() }
        findViewById<Button>(R.id.btn_supervisor_login).setOnClickListener { doSupervisorLogin() }
        findViewById<TextView>(R.id.tv_toggle_mode).setOnClickListener {
            // toggle signup/login visibility handled by buttons; keep simple
            LumoraApp.showToast(this, "Use the buttons below to Login or Sign up / Apply.")
        }
    }

    private fun loadSubjectsForTeacherForm() {
        val container = findViewById<LinearLayout>(R.id.container_subject_choices)
        container.removeAllViews()
        val fallback = listOf("physics" to "Physics", "mathematics" to "Mathematics", "chemistry" to "Chemistry", "biology" to "Biology")
        fallback.forEach { (slug, name) ->
            val cb = CheckBox(this).apply {
                text = name
                tag = slug
                setOnCheckedChangeListener { _, checked ->
                    if (checked) selectedSubjectSlugs.add(slug) else selectedSubjectSlugs.remove(slug)
                }
            }
            container.addView(cb)
        }
        // try to refresh from supabase if configured
        if (SupabaseRepository.isConfigured()) {
            io.execute {
                val res = SupabaseRepository.fetchSubjects()
                if (res.isSuccess) {
                    subjects = res.getOrNull().orEmpty()
                    runOnUiThread {
                        if (subjects.isNotEmpty()) {
                            container.removeAllViews()
                            selectedSubjectSlugs.clear()
                            subjects.forEach { s ->
                                val cb = CheckBox(this).apply {
                                    text = s.name
                                    tag = s.slug
                                    setOnCheckedChangeListener { _, checked ->
                                        if (checked) selectedSubjectSlugs.add(s.slug) else selectedSubjectSlugs.remove(s.slug)
                                    }
                                }
                                container.addView(cb)
                            }
                        }
                    }
                }
            }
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
                        showTeacherStatus(prof.approvalStatus, prof.rejectionReason)
                        return@runOnUiThread
                    }
                    if (prof.role == "supervisor" && prof.approvalStatus != "approved") {
                        SupabaseRepository.signOut()
                        toast("Supervisor account is not approved. Contact the school administrator.")
                        recreate(); return@runOnUiThread
                    }
                    routeByRole(prof.role, prof.approvalStatus)
                } else {
                    // fallback to stored role
                    routeByRole(PreferencesManager.getUserRole(), PreferencesManager.getApprovalStatus())
                }
            }
        }
    }

    private fun showTeacherStatus(status: String, reason: String) {
        val msg = when (status) {
            "pending" -> "Your teacher application is pending supervisor approval.\n\nYou will get access to the Teacher workspace once a supervisor approves your account and assigns subjects."
            "rejected" -> "Your teacher application was rejected.\n\nReason: ${reason.ifBlank { "No reason provided." }}\n\nYou may contact your supervisor."
            "suspended" -> "Your teacher account has been suspended.\n\nReason: ${reason.ifBlank { "Contact your supervisor." }}"
            else -> "Your account status: $status"
        }
        showStatus(msg)
        findViewById<Button>(R.id.btn_signout_status).apply {
            visibility = View.VISIBLE
            setOnClickListener {
                SupabaseRepository.signOut()
                recreate()
            }
        }
    }

    private fun routeByRole(role: String?, approval: String?) {
        val r = role?.lowercase() ?: "student"
        if (r == "teacher" && approval != "approved") {
            // stay on auth screen and show status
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
        // Dev/offline fallback: allow local student session so app remains usable without Supabase
        PreferencesManager.setSession("offline", null, "local-student", email, "student", email.substringBefore("@"), "approved")
        routeByRole("student", "approved")
    }

    private fun toast(msg: String) = LumoraApp.showToast(this, msg)
}
