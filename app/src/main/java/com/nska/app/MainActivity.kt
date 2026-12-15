package com.nska.app

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore
import com.nska.app.ui.AcademySettingsActivity
import com.nska.app.ui.CoachDashboardActivity
import com.nska.app.ui.HelpSupportActivity
import com.nska.app.ui.PortalLoginActivity
import com.nska.app.ui.StudentDashboardActivity

class MainActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()
    private lateinit var tvAcademyName: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvAcademyName = findViewById(R.id.tvMainAcademyName)

        findViewById<Button>(R.id.btnMainPortalLogin).setOnClickListener {
            startActivity(Intent(this, PortalLoginActivity::class.java))
        }
        findViewById<Button>(R.id.btnMainCoachDashboard).setOnClickListener {
            startActivity(Intent(this, CoachDashboardActivity::class.java))
        }
        findViewById<Button>(R.id.btnMainStudentDashboard).setOnClickListener {
            startActivity(Intent(this, StudentDashboardActivity::class.java))
        }
        findViewById<Button>(R.id.btnMainAttendance).setOnClickListener {
            startActivity(Intent(this, AttendanceActivity::class.java))
        }
        findViewById<Button>(R.id.btnMainFeeManagement).setOnClickListener {
            startActivity(Intent(this, FeeManagementActivity::class.java))
        }
        findViewById<Button>(R.id.btnMainSettings).setOnClickListener {
            startActivity(Intent(this, AcademySettingsActivity::class.java))
        }
        findViewById<Button>(R.id.btnMainHelpSupport).setOnClickListener {
            startActivity(Intent(this, HelpSupportActivity::class.java))
        }

        loadAcademyTitle()
    }

    override fun onResume() {
        super.onResume()
        loadAcademyTitle()
    }

    private fun loadAcademyTitle() {
        db.collection("academy_profile").document("main")
            .get()
            .addOnSuccessListener { doc ->
                val name = doc?.getString("academyName")?.trim().orEmpty()
                if (name.isNotEmpty()) {
                    tvAcademyName.text = name
                }
            }
    }
}
