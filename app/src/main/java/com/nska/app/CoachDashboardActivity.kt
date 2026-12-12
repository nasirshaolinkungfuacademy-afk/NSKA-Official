package com.nska.app.ui

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.nska.app.databinding.ActivityCoachDashboardBinding

class CoachDashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCoachDashboardBinding
    private val auth by lazy { FirebaseAuth.getInstance() }
    private val firestore by lazy { FirebaseFirestore.getInstance() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCoachDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        loadCoachProfile()
        setupActions()
    }

    private fun loadCoachProfile() {
        val uid = intent.getStringExtra("EXTRA_USER_UID")
            ?: auth.currentUser?.uid.orEmpty()
        if (uid.isEmpty()) return

        firestore.collection("academies").document(uid)
            .get()
            .addOnSuccessListener { doc ->
                if (doc.exists()) {
                    val coachName = doc.getString("headCoachName").orEmpty()
                    val academyName = doc.getString("academyName").orEmpty()
                    if (coachName.isNotBlank()) binding.tvCoachName.text = coachName
                    if (academyName.isNotBlank()) binding.tvCoachBranchInfo.text = academyName
                }
            }
    }

    private fun setupActions() {
        binding.btnMarkAttendance.setOnClickListener {
            startActivity(Intent(this, MarkAttendanceActivity::class.java))
        }

        binding.cardCoachStudents.setOnClickListener {
            startActivity(Intent(this, StudentDirectoryActivity::class.java))
        }

        binding.cardCoachQuests.setOnClickListener {
            startActivity(Intent(this, DailyQuestsActivity::class.java))
        }

        binding.cardCoachLeaderboard.setOnClickListener {
            startActivity(Intent(this, LeaderboardActivity::class.java))
        }

        binding.cardCoachNotices.setOnClickListener {
            startActivity(Intent(this, NoticeBoardActivity::class.java))
        }
    }
}
