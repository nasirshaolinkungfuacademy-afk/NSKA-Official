package com.nska.app.ui

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.nska.app.databinding.ActivityMarkAttendanceBinding
import com.nska.app.databinding.ItemAttendanceMarkBinding
import com.nska.app.model.AttendanceRecord
import com.nska.app.model.StudentModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class MarkAttendanceActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMarkAttendanceBinding
    private val auth by lazy { FirebaseAuth.getInstance() }
    private val firestore by lazy { FirebaseFirestore.getInstance() }

    private val students = mutableListOf<StudentModel>()
    private val statusMap = mutableMapOf<String, String>() // studentId -> "P", "A", "L"
    private lateinit var adapter: MarkAttendanceAdapter

    private val calendar = Calendar.getInstance()
    private val dateFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val monthFormatter = SimpleDateFormat("yyyy-MM", Locale.US)

    private fun academyDocRef() = firestore.collection("academies")
        .document(auth.currentUser?.uid ?: "default_academy")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMarkAttendanceBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        adapter = MarkAttendanceAdapter(
            students = students,
            statusMap = statusMap,
            onStatusChanged = { _, _ -> updateSummaryCounts() }
        )
        binding.rvMarkAttendance.layoutManager = LinearLayoutManager(this)
        binding.rvMarkAttendance.adapter = adapter

        updateDateLabel()

        binding.btnPickDate.setOnClickListener {
            DatePickerDialog(
                this,
                { _, year, month, dayOfMonth ->
                    calendar.set(year, month, dayOfMonth)
                    updateDateLabel()
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            ).show()
        }

        binding.btnMarkAllPresent.setOnClickListener {
            for (s in students) {
                statusMap[s.id] = "P"
            }
            adapter.notifyDataSetChanged()
            updateSummaryCounts()
        }

        binding.btnSaveAttendance.setOnClickListener {
            saveAttendanceToFirestore()
        }

        loadStudentsForAttendance()
    }

    private fun updateDateLabel() {
        binding.tvAttendanceDateLabel.text = "Date: ${dateFormatter.format(calendar.time)}"
    }

    private fun loadStudentsForAttendance() {
        academyDocRef().collection("students").get()
            .addOnSuccessListener { snap ->
                students.clear()
                for (doc in snap.documents) {
                    val s = doc.toObject(StudentModel::class.java)?.copy(id = doc.id)
                    if (s != null) {
                        students.add(s)
                        if (!statusMap.containsKey(s.id)) {
                            statusMap[s.id] = "P"
                        }
                    }
                }
                adapter.notifyDataSetChanged()
                updateSummaryCounts()
            }
    }

    private fun updateSummaryCounts() {
        val pCount = statusMap.values.count { it == "P" }
        val aCount = statusMap.values.count { it == "A" }
        val lCount = statusMap.values.count { it == "L" }
        binding.tvAttendanceSummaryCounts.text = "P: $pCount | A: $aCount | L: $lCount"
    }

    private fun saveAttendanceToFirestore() {
        if (students.isEmpty()) {
            Toast.makeText(this, "No students found", Toast.LENGTH_SHORT).show()
            return
        }

        val dateStr = dateFormatter.format(calendar.time)
        val monthStr = monthFormatter.format(calendar.time)
        val batch = firestore.batch()
        val colRef = academyDocRef().collection("attendance")

        for (s in students) {
            val st = statusMap[s.id] ?: "P"
            val docId = "${dateStr}_${s.id}"
            val record = AttendanceRecord(
                id = docId,
                studentId = s.id,
                studentName = s.fullName,
                studentCode = s.studentCode,
                branchName = s.branchName,
                date = dateStr,
                monthKey = monthStr,
                status = st,
                markedBy = auth.currentUser?.email ?: "Academy / Coach"
            )
            batch.set(colRef.document(docId), record)
        }

        binding.btnSaveAttendance.isEnabled = false
        batch.commit()
            .addOnSuccessListener {
                binding.btnSaveAttendance.isEnabled = true
                Toast.makeText(this, "Attendance saved for $dateStr", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener { e ->
                binding.btnSaveAttendance.isEnabled = true
                Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }

    private class MarkAttendanceAdapter(
        private val students: List<StudentModel>,
        private val statusMap: MutableMap<String, String>,
        private val onStatusChanged: (String, String) -> Unit
    ) : RecyclerView.Adapter<MarkAttendanceAdapter.VH>() {

        class VH(val binding: ItemAttendanceMarkBinding) : RecyclerView.ViewHolder(binding.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val b = ItemAttendanceMarkBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            return VH(b)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val s = students[position]
            val b = holder.binding
            b.tvAttStudentName.text = s.fullName
            b.tvAttStudentMeta.text = listOf(s.studentCode, s.beltRank)
                .filter { it.isNotBlank() }
                .joinToString(" • ")

            b.rgAttendanceStatus.setOnCheckedChangeListener(null)
            when (statusMap[s.id] ?: "P") {
                "A" -> b.rbAbsent.isChecked = true
                "L" -> b.rbLeave.isChecked = true
                else -> b.rbPresent.isChecked = true
            }

            b.rgAttendanceStatus.setOnCheckedChangeListener { _, checkedId ->
                val chosen = when (checkedId) {
                    b.rbAbsent.id -> "A"
                    b.rbLeave.id -> "L"
                    else -> "P"
                }
                statusMap[s.id] = chosen
                onStatusChanged(s.id, chosen)
            }
        }

        override fun getItemCount(): Int = students.size
    }
}
