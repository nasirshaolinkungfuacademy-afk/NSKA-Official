package com.nska.app

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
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
            findTextView("tvStudentName")?.text = passedName
        }

        loadStudentProfile()
        setupActions()
    }

    private fun findView(idName: String): View? {
        val id = resources.getIdentifier(idName, "id", packageName)
        return if (id != 0) binding.root.findViewById(id) else null
    }

    private fun findTextView(idName: String): TextView? = findView(idName) as? TextView

    private fun loadStudentProfile() {
        if (studentCode.isEmpty() && studentId.isEmpty()) return

        val query = if (studentCode.isNotEmpty()) {
            firestore.collectionGroup("students").whereEqualTo("studentCode", studentCode).limit(1)
        } else {
            firestore.collectionGroup("students").whereEqualTo("id", studentId).limit(1)
        }

        query.get().addOnSuccessListener { snap ->
            if (isFinishing || isDestroyed) return@addOnSuccessListener
            val doc = snap.documents.firstOrNull() ?: return@addOnSuccessListener
            val name = doc.getString("fullName").orEmpty()
            val code = doc.getString("studentCode").orEmpty()
            val branch = doc.getString("branchName").orEmpty()
            val program = doc.getString("program").orEmpty()
            val rank = doc.getString("beltRank").orEmpty()
            val fee = doc.getDouble("monthlyFeePkr") ?: 0.0

            if (name.isNotBlank()) findTextView("tvStudentName")?.text = name
            if (rank.isNotBlank()) findTextView("tvStudentBeltBadge")?.text = rank
            findTextView("tvStudentMeta")?.text = listOf(code, branch, program)
                .filter { it.isNotBlank() }
                .joinToString(" • ")

            val formattedFee = NumberFormat.getNumberInstance(Locale.US).format(fee.toLong())
            findTextView("tvStudentFeeStatus")?.text = "Rs $formattedFee/mo"
        }
    }

    private fun setupActions() {
        findView("cardStudentQuests")?.setOnClickListener {
            openScreen("DailyQuestsActivity")
        }

        findView("cardStudentLeaderboard")?.setOnClickListener {
            startActivity(Intent(this, LeaderboardActivity::class.java))
        }

        findView("cardStudentAttendanceHistory")?.setOnClickListener {
            openScreen("AttendanceHistoryActivity", mapOf("EXTRA_STUDENT_ID" to studentId))
        }

        findView("cardStudentEventsNotices")?.setOnClickListener {
            openScreen("TournamentCampActivity")
        }
    }

    private fun openScreen(simpleClassName: String, extras: Map<String, String> = emptyMap()) {
        val candidates = listOf(
            "com.nska.app.$simpleClassName",
            "com.nska.app.ui.$simpleClassName"
        )
        for (className in candidates) {
            try {
                val clazz = Class.forName(className)
                val intent = Intent(this, clazz)
                extras.forEach { (k, v) -> intent.putExtra(k, v) }
                startActivity(intent)
                return
            } catch (_: ClassNotFoundException) {
            }
        }
        Toast.makeText(this, "$simpleClassName not available", Toast.LENGTH_SHORT).show()
    }
}
