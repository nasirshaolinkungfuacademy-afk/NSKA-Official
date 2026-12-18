package com.nska.app

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore
import com.nska.app.ui.AcademySettingsActivity
import com.nska.app.ui.AppRoutes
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
            AppRoutes.openScreen(this, PortalLoginActivity::class.java)
        }
        findViewById<Button>(R.id.btnMainCoachDashboard).setOnClickListener {
            AppRoutes.openScreen(this, CoachDashboardActivity::class.java)
        }
        findViewById<Button>(R.id.btnMainStudentDashboard).setOnClickListener {
            AppRoutes.openScreen(this, StudentDashboardActivity::class.java)
        }
        findViewById<Button>(R.id.btnMainAttendance).setOnClickListener {
            AppRoutes.openAttendance(this)
        }
        findViewById<Button>(R.id.btnMainFeeManagement).setOnClickListener {
            AppRoutes.openFees(this)
        }
        findViewById<Button>(R.id.btnMainSettings).setOnClickListener {
            AppRoutes.openScreen(this, AcademySettingsActivity::class.java)
        }
        findViewById<Button>(R.id.btnMainHelpSupport).setOnClickListener {
            AppRoutes.openScreen(this, HelpSupportActivity::class.java)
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
