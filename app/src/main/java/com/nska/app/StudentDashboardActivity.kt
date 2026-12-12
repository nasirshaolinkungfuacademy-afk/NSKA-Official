package com.nska.app.ui

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore
import com.nska.app.databinding.ActivityStudentDashboardBinding
import java.text.NumberFormat
import java.util.Locale

class StudentDashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityStudentDashboardBinding
    private val firestore by lazy { FirebaseFirestore.getInstance() }

    private var studentId: String = ""
    private var studentCode: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityStudentDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        studentId = intent.getStringExtra("EXTRA_STUDENT_ID").orEmpty()
        studentCode = intent.getStringExtra("EXTRA_STUDENT_CODE").orEmpty()
        val passedName = intent.getStringExtra("EXTRA_STUDENT_NAME").orEmpty()
        if (passedName.isNotBlank()) {
            binding.tvStudentName.text = passedName
        }

        loadStudentProfile()
        setupActions()
    }

    private fun loadStudentProfile() {
        if (studentCode.isEmpty() && studentId.isEmpty()) return

        val query = if (studentCode.isNotEmpty()) {
            firestore.collectionGroup("students").whereEqualTo("studentCode", studentCode).limit(1)
        } else {
            firestore.collectionGroup("students").whereEqualTo("id", studentId).limit(1)
        }

        query.get().addOnSuccessListener { snap ->
            val doc = snap.documents.firstOrNull() ?: return@addOnSuccessListener
            val name = doc.getString("fullName").orEmpty()
            val code = doc.getString("studentCode").orEmpty()
            val branch = doc.getString("branchName").orEmpty()
            val program = doc.getString("program").orEmpty()
            val rank = doc.getString("beltRank").orEmpty()
            val fee = doc.getDouble("monthlyFeePkr") ?: 0.0

            if (name.isNotBlank()) binding.tvStudentName.text = name
            if (rank.isNotBlank()) binding.tvStudentBeltBadge.text = rank
            binding.tvStudentMeta.text = listOf(code, branch, program)
                .filter { it.isNotBlank() }
                .joinToString(" • ")

            val formattedFee = NumberFormat.getNumberInstance(Locale.US).format(fee.toLong())
            binding.tvStudentFeeStatus.text = "Rs $formattedFee/mo"
        }
    }

    private fun setupActions() {
        binding.cardStudentQuests.setOnClickListener {
            startActivity(Intent(this, DailyQuestsActivity::class.java))
        }

        binding.cardStudentLeaderboard.setOnClickListener {
            startActivity(Intent(this, LeaderboardActivity::class.java))
        }

        binding.cardStudentAttendanceHistory.setOnClickListener {
            startActivity(
                Intent(this, AttendanceHistoryActivity::class.java).apply {
                    putExtra("EXTRA_STUDENT_ID", studentId)
                }
            )
        }

        binding.cardStudentEventsNotices.setOnClickListener {
            startActivity(Intent(this, TournamentCampActivity::class.java))
        }
    }
}
