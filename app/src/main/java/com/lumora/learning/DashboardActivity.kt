package com.lumora.learning

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity

class DashboardActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_dashboard)

        findViewById<LinearLayout>(R.id.subject_math).setOnClickListener {
            startActivity(Intent(this, SubjectActivity::class.java).apply {
                putExtra("subject", "Mathematics")
            })
        }
        findViewById<LinearLayout>(R.id.subject_physics).setOnClickListener {
            startActivity(Intent(this, SubjectActivity::class.java).apply {
                putExtra("subject", "Physics")
            })
        }
        findViewById<LinearLayout>(R.id.subject_chemistry).setOnClickListener {
            startActivity(Intent(this, SubjectActivity::class.java).apply {
                putExtra("subject", "Chemistry")
            })
        }
    }
}
