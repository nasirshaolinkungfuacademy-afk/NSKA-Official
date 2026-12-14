package com.nska.app.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore
import com.nska.app.AttendanceActivity
import com.nska.app.FeeManagementActivity
import com.nska.app.NoticeBoardActivity
import com.nska.app.R
import com.nska.app.StudentsListActivity
import com.nska.app.TournamentCampActivity

class CoachDashboardActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()
    private lateinit var tvAcademyName: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_coach_dashboard)

        tvAcademyName = findViewById(R.id.tvCoachAcademyName)

        findViewById<Button>(R.id.btnCoachStudents).setOnClickListener {
            startActivity(Intent(this, StudentsListActivity::class.java))
        }
        findViewById<Button>(R.id.btnCoachAttendance).setOnClickListener {
            startActivity(Intent(this, AttendanceActivity::class.java))
        }
        findViewById<Button>(R.id.btnCoachFees).setOnClickListener {
            startActivity(Intent(this, FeeManagementActivity::class.java))
        }
        findViewById<Button>(R.id.btnCoachBeltExam).setOnClickListener {
            startActivity(Intent(this, BeltExamActivity::class.java))
        }
        findViewById<Button>(R.id.btnCoachEquipment).setOnClickListener {
            startActivity(Intent(this, EquipmentDetailsActivity::class.java))
        }
        findViewById<Button>(R.id.btnCoachEvents).setOnClickListener {
            startActivity(Intent(this, TournamentCampActivity::class.java))
        }
        findViewById<Button>(R.id.btnCoachNotices).setOnClickListener {
            startActivity(Intent(this, NoticeBoardActivity::class.java))
        }
        findViewById<Button>(R.id.btnCoachProfile).setOnClickListener {
            startActivity(Intent(this, AcademyProfileActivity::class.java))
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
