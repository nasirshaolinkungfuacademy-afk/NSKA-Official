package com.nska.app.ui

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.nska.app.R
import com.nska.app.models.Student
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class BeltExamActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()

    private lateinit var etCode: EditText
    private lateinit var etNewBelt: EditText
    private lateinit var etEvaluator: EditText
    private lateinit var etRemarks: EditText
    private lateinit var tvRecentExams: TextView

    private val todayDate: String
        get() = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_belt_exam)

        etCode = findViewById(R.id.etExamStudentCode)
        etNewBelt = findViewById(R.id.etExamNewBelt)
        etEvaluator = findViewById(R.id.etExamEvaluator)
        etRemarks = findViewById(R.id.etExamRemarks)
        tvRecentExams = findViewById(R.id.tvRecentExamsList)
        val btnSave = findViewById<Button>(R.id.btnSaveBeltExam)

        btnSave.setOnClickListener { saveBeltExamAndPromote() }

        listenToRecentExams()
    }

    private fun saveBeltExamAndPromote() {
        val code = etCode.text.toString().trim().uppercase(Locale.getDefault())
        val newBelt = etNewBelt.text.toString().trim()
        val examiner = etEvaluator.text.toString().trim()
        val remarks = etRemarks.text.toString().trim()

        if (code.isEmpty()) {
            Toast.makeText(this, "Please enter student code", Toast.LENGTH_SHORT).show()
            return
        }
        if (newBelt.isEmpty()) {
            Toast.makeText(this, "Please enter new belt or rank", Toast.LENGTH_SHORT).show()
            return
        }

        db.collection("students")
            .whereEqualTo("studentCode", code)
            .limit(1)
            .get()
            .addOnSuccessListener { snapshot ->
                if (snapshot.isEmpty) {
                    Toast.makeText(this, "Student not found: $code", Toast.LENGTH_SHORT).show()
                    return@addOnSuccessListener
                }

                val doc = snapshot.documents[0]
                val student = doc.toObject(Student::class.java)
                val studentName = student?.fullName ?: "Student"
                val previousBelt = student?.belt ?: ""

                val examDoc = db.collection("belt_exams").document()
                val examData = hashMapOf(
                    "id" to examDoc.id,
                    "studentCode" to code,
                    "studentName" to studentName,
                    "previousBelt" to previousBelt,
                    "newBelt" to newBelt,
                    "examiner" to examiner,
                    "remarks" to remarks,
                    "examDate" to todayDate,
                    "timestamp" to System.currentTimeMillis()
                )

                examDoc.set(examData)
                    .addOnSuccessListener {
                        doc.reference.update("belt", newBelt)
                        etCode.text.clear()
                        etNewBelt.text.clear()
                        etRemarks.text.clear()
                        Toast.makeText(this, "Belt updated to $newBelt for $code", Toast.LENGTH_SHORT).show()
                    }
                    .addOnFailureListener { e ->
                        Toast.makeText(this, "Save failed: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Lookup failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun listenToRecentExams() {
        db.collection("belt_exams")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .limit(10)
            .addSnapshotListener { snapshots, error ->
                if (error != null) {
                    tvRecentExams.text = "Unable to load exam logs."
                    return@addSnapshotListener
                }

                if (snapshots == null || snapshots.isEmpty) {
                    tvRecentExams.text = "No exam records yet."
                    return@addSnapshotListener
                }

                val sb = StringBuilder()
                snapshots.forEach { doc ->
                    val code = doc.getString("studentCode") ?: ""
                    val name = doc.getString("studentName") ?: ""
                    val newBelt = doc.getString("newBelt") ?: ""
                    val date = doc.getString("examDate") ?: ""
                    if (sb.isNotEmpty()) sb.append("\n\n")
                    sb.append("• $code ($name) → $newBelt [$date]")
                }
                tvRecentExams.text = sb.toString()
            }
    }
}
