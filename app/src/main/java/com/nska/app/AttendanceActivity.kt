package com.nska.app

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.nska.app.models.AttendanceRecord
import com.nska.app.models.Student
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AttendanceActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()
    private val allRecords = mutableListOf<AttendanceRecord>()

    private lateinit var tvCurrentDate: TextView
    private lateinit var etCodeInput: EditText
    private lateinit var etFilterDate: EditText
    private lateinit var rvHistory: RecyclerView
    private lateinit var attendanceAdapter: AttendanceAdapter

    private val todayDate: String
        get() = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

    private val currentTime: String
        get() = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_attendance)

        tvCurrentDate = findViewById(R.id.tvCurrentDate)
        etCodeInput = findViewById(R.id.etStudentCodeInput)
        etFilterDate = findViewById(R.id.etFilterDate)
        rvHistory = findViewById(R.id.rvAttendanceHistory)
        val btnMarkPresent = findViewById<Button>(R.id.btnMarkPresent)

        tvCurrentDate.text = "Date: $todayDate"
        etFilterDate.setText(todayDate)

        attendanceAdapter = AttendanceAdapter(emptyList())
        rvHistory.layoutManager = LinearLayoutManager(this)
        rvHistory.adapter = attendanceAdapter

        btnMarkPresent.setOnClickListener {
            val code = etCodeInput.text.toString().trim().uppercase(Locale.getDefault())
            if (code.isEmpty()) {
                Toast.makeText(this, "Please enter student code", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            markAttendanceByCode(code, "Present")
        }

        etFilterDate.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                renderFilteredHistory(s.toString().trim())
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        listenToAttendanceHistory()
    }

    private fun markAttendanceByCode(studentCode: String, status: String) {
        db.collection("students")
            .whereEqualTo("studentCode", studentCode)
            .limit(1)
            .get()
            .addOnSuccessListener { snapshot ->
                if (snapshot.isEmpty) {
                    Toast.makeText(this, "Student not found: $studentCode", Toast.LENGTH_SHORT).show()
                    return@addOnSuccessListener
                }
                val doc = snapshot.documents[0]
                val student = doc.toObject(Student::class.java)
                val studentName = student?.fullName ?: "Unknown"
                val studentUid = student?.uid?.ifBlank { doc.id } ?: doc.id

                val recordDoc = db.collection("attendance").document()
                val record = AttendanceRecord(
                    id = recordDoc.id,
                    studentUid = studentUid,
                    studentCode = studentCode,
                    studentName = studentName,
                    date = todayDate,
                    time = currentTime,
                    status = status,
                    markedBy = "Admin"
                )

                recordDoc.set(record)
                    .addOnSuccessListener {
                        etCodeInput.text.clear()
                        Toast.makeText(this, "$status marked for $studentCode", Toast.LENGTH_SHORT).show()
                    }
                    .addOnFailureListener { e ->
                        Toast.makeText(this, "Failed: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Lookup failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun listenToAttendanceHistory() {
        db.collection("attendance")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshots, error ->
                if (error != null) {
                    Toast.makeText(this, "History error: ${error.message}", Toast.LENGTH_SHORT).show()
                    return@addSnapshotListener
                }
                allRecords.clear()
                snapshots?.forEach { doc ->
                    val item = doc.toObject(AttendanceRecord::class.java).apply {
                        if (id.isBlank()) id = doc.id
                    }
                    allRecords.add(item)
                }
                renderFilteredHistory(etFilterDate.text.toString().trim())
            }
    }

    private fun renderFilteredHistory(dateFilter: String) {
        val filtered = if (dateFilter.isEmpty()) {
            allRecords
        } else {
            allRecords.filter { it.date.contains(dateFilter, ignoreCase = true) }
        }
        attendanceAdapter.updateRecords(filtered)
    }

    private class AttendanceAdapter(
        private var records: List<AttendanceRecord>
    ) : RecyclerView.Adapter<AttendanceAdapter.ViewHolder>() {

        class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val tvTitle: TextView = view.findViewById(android.R.id.text1)
            val tvSubtitle: TextView = view.findViewById(android.R.id.text2)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(android.R.layout.simple_list_item_2, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val item = records[position]
            holder.tvTitle.text = "${item.studentCode} - ${item.studentName} (${item.status})"
            holder.tvSubtitle.text = "${item.date} ${item.time}"
        }

        override fun getItemCount(): Int = records.size

        fun updateRecords(newRecords: List<AttendanceRecord>) {
            records = newRecords
            notifyDataSetChanged()
        }
    }
}
