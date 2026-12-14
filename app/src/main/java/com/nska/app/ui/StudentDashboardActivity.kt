package com.nska.app.ui

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.nska.app.R
import com.nska.app.models.AttendanceRecord
import com.nska.app.models.FeeRecord
import com.nska.app.models.Student
import com.nska.app.utils.QrCardHelper
import java.util.Locale

class StudentDashboardActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()
    private var currentStudent: Student? = null

    private lateinit var tvCode: TextView
    private lateinit var tvName: TextView
    private lateinit var tvStyleBelt: TextView
    private lateinit var tvAttendanceSummary: TextView
    private lateinit var tvFeeSummary: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_student_dashboard)

        tvCode = findViewById(R.id.tvDashCode)
        tvName = findViewById(R.id.tvDashName)
        tvStyleBelt = findViewById(R.id.tvDashStyleBelt)
        tvAttendanceSummary = findViewById(R.id.tvDashAttendanceSummary)
        tvFeeSummary = findViewById(R.id.tvDashFeeSummary)
        val btnViewQrCard = findViewById<Button>(R.id.btnViewQrCard)

        val studentCode = (intent.getStringExtra("STUDENT_CODE") ?: "NSKA001")
            .trim()
            .uppercase(Locale.getDefault())

        tvCode.text = studentCode

        btnViewQrCard.setOnClickListener {
            val student = currentStudent ?: Student(
                studentCode = studentCode,
                fullName = tvName.text.toString()
            )
            QrCardHelper.showStudentQrCard(this, student)
        }

        loadStudentProfile(studentCode)
        loadAttendanceSummary(studentCode)
        loadLatestFeeStatus(studentCode)
    }

    private fun loadStudentProfile(studentCode: String) {
        db.collection("students")
            .whereEqualTo("studentCode", studentCode)
            .limit(1)
            .get()
            .addOnSuccessListener { snapshot ->
                if (!snapshot.isEmpty) {
                    val doc = snapshot.documents[0]
                    val student = doc.toObject(Student::class.java)?.apply {
                        if (uid.isBlank()) uid = doc.id
                        if (this.studentCode.isBlank()) this.studentCode = studentCode
                    }
                    currentStudent = student
                    student?.let {
                        tvCode.text = it.studentCode
                        tvName.text = it.fullName.ifBlank { "Student" }
                        val style = it.style.ifBlank { "Martial Arts" }
                        val belt = it.belt.ifBlank { "No Belt" }
                        tvStyleBelt.text = "$style • $belt"
                    }
                } else {
                    tvName.text = "Student Not Found"
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Profile error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun loadAttendanceSummary(studentCode: String) {
        db.collection("attendance")
            .whereEqualTo("studentCode", studentCode)
            .get()
            .addOnSuccessListener { snapshot ->
                var presentCount = 0
                var absentCount = 0
                snapshot.forEach { doc ->
                    val record = doc.toObject(AttendanceRecord::class.java)
                    when (record.status.lowercase(Locale.getDefault())) {
                        "present" -> presentCount++
                        "absent" -> absentCount++
                    }
                }
                tvAttendanceSummary.text = "Present: $presentCount • Absent: $absentCount"
            }
            .addOnFailureListener {
                tvAttendanceSummary.text = "Present: 0 • Absent: 0"
            }
    }

    private fun loadLatestFeeStatus(studentCode: String) {
        db.collection("fees")
            .whereEqualTo("studentCode", studentCode)
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .limit(1)
            .get()
            .addOnSuccessListener { snapshot ->
                if (snapshot.isEmpty) {
                    tvFeeSummary.text = "Latest Fee: No Record"
                    return@addOnSuccessListener
                }
                val fee = snapshot.documents[0].toObject(FeeRecord::class.java)
                if (fee != null) {
                    val amt = if (fee.amount.isNotBlank()) fee.amount else "Not Set"
                    val month = if (fee.monthLabel.isNotBlank()) fee.monthLabel else "Current"
                    tvFeeSummary.text = "$month • $amt • ${fee.status}"
                }
            }
            .addOnFailureListener {
                tvFeeSummary.text = "Latest Fee: Unavailable"
            }
    }
}
