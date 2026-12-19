package com.nska.app

import android.app.DatePickerDialog
import android.content.Context
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.nska.app.databinding.ActivityMarkAttendanceBinding
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

data class AttendanceStudentItem(
    val id: String,
    val name: String,
    val code: String,
    var status: AttendanceRecordStatus = AttendanceRecordStatus.PRESENT
)

class MarkAttendanceActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMarkAttendanceBinding
    private val firestore by lazy { FirebaseFirestore.getInstance() }
    private val auth by lazy { FirebaseAuth.getInstance() }

    private var academyId: String = ""
    private val dateFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val selectedCalendar: Calendar = Calendar.getInstance()
    private var selectedDateStr: String = ""
    private var showPercentageFirst: Boolean = false

    private val students = mutableListOf<AttendanceStudentItem>()
    private lateinit var adapter: AttendanceAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            binding = ActivityMarkAttendanceBinding.inflate(layoutInflater)
            setContentView(binding.root)
        } catch (e: Exception) {
            Toast.makeText(this, "Layout error: ${e.message}", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        val prefs = getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
        academyId = intent.getStringExtra("EXTRA_USER_UID")
            ?.trim()
            .orEmpty()
            .ifEmpty { intent.getStringExtra("academy_id")?.trim().orEmpty() }
            .ifEmpty { prefs.getString("academy_id", "").orEmpty().trim() }
            .ifEmpty { auth.currentUser?.uid.orEmpty() }

        setDateFromCalendar(selectedCalendar, loadSaved = false)

        adapter = AttendanceAdapter(students) {
            updateSummaryText()
        }
        binding.rvAttendanceStudents.layoutManager = LinearLayoutManager(this)
        binding.rvAttendanceStudents.adapter = adapter

        binding.btnBack.setOnClickListener { finish() }

        binding.btnChangeDate.setOnClickListener {
            showDatePicker()
        }

        binding.tvAttendanceSummary.setOnClickListener {
            showPercentageFirst = !showPercentageFirst
            updateSummaryText()
        }

        binding.btnMarkAllPresent.setOnClickListener {
            students.forEach { it.status = AttendanceRecordStatus.PRESENT }
            adapter.notifyDataSetChanged()
            updateSummaryText()
        }

        binding.btnSubmitAttendance.setOnClickListener {
            saveAttendance()
        }

        updateSummaryText()
        loadStudentsForAttendance()
    }

    private fun setDateFromCalendar(cal: Calendar, loadSaved: Boolean) {
        selectedDateStr = dateFormatter.format(Date(cal.timeInMillis))
        binding.tvSelectedDate.text = selectedDateStr
        if (loadSaved && students.isNotEmpty()) {
            loadSavedAttendanceForDate(selectedDateStr)
        }
    }

    private fun showDatePicker() {
        DatePickerDialog(
            this,
            { _, year, month, dayOfMonth ->
                selectedCalendar.set(Calendar.YEAR, year)
                selectedCalendar.set(Calendar.MONTH, month)
                selectedCalendar.set(Calendar.DAY_OF_MONTH, dayOfMonth)
                setDateFromCalendar(selectedCalendar, loadSaved = true)
            },
            selectedCalendar.get(Calendar.YEAR),
            selectedCalendar.get(Calendar.MONTH),
            selectedCalendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun loadStudentsForAttendance() {
        if (academyId.isEmpty()) {
            Toast.makeText(this, "Academy session not found", Toast.LENGTH_SHORT).show()
            return
        }

        firestore.collection("academies")
            .document(academyId)
            .collection("students")
            .get()
            .addOnSuccessListener { snap ->
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                students.clear()
                for (doc in snap.documents) {
                    val name = doc.getString("name")
                        ?: doc.getString("fullName")
                        ?: doc.getString("studentName")
                        ?: "Warrior"
                    val code = doc.getString("studentCode")
                        ?: doc.getString("rollNumber")
                        ?: doc.getString("id")
                        ?: doc.id.take(8).uppercase(Locale.US)

                    students.add(
                        AttendanceStudentItem(
                            id = doc.id,
                            name = name.trim(),
                            code = code.trim(),
                            status = AttendanceRecordStatus.PRESENT
                        )
                    )
                }
                adapter.notifyDataSetChanged()
                updateSummaryText()
                loadSavedAttendanceForDate(selectedDateStr)
            }
            .addOnFailureListener { e ->
                if (isFinishing || isDestroyed) return@addOnFailureListener
                Toast.makeText(this, "Failed to load students: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun loadSavedAttendanceForDate(dateKey: String) {
        if (academyId.isEmpty() || dateKey.isEmpty()) return

        firestore.collection("academies")
            .document(academyId)
            .collection("attendance")
            .document(dateKey)
            .collection("records")
            .get()
            .addOnSuccessListener { snap ->
                if (isFinishing || isDestroyed || snap.isEmpty) return@addOnSuccessListener
                val statusMap = mutableMapOf<String, AttendanceRecordStatus>()
                for (doc in snap.documents) {
                    val code = doc.getString("status").orEmpty().uppercase(Locale.US)
                    val parsed = when (code) {
                        "A", "ABSENT" -> AttendanceRecordStatus.ABSENT
                        "L", "LEAVE" -> AttendanceRecordStatus.LEAVE
                        else -> AttendanceRecordStatus.PRESENT
                    }
                    statusMap[doc.id] = parsed
                }
                students.forEach { item ->
                    statusMap[item.id]?.let { item.status = it }
                }
                adapter.notifyDataSetChanged()
                updateSummaryText()
            }
    }

    private fun calculateStats(): AttendanceStats {
        val total = students.size
        val pCount = students.count { it.status == AttendanceRecordStatus.PRESENT }
        val aCount = students.count { it.status == AttendanceRecordStatus.ABSENT }
        val lCount = students.count { it.status == AttendanceRecordStatus.LEAVE }
        val percentage = if (total > 0) ((pCount * 100.0) / total).roundToInt() else 0
        return AttendanceStats(total, pCount, aCount, lCount, percentage)
    }

    private fun updateSummaryText() {
        val stats = calculateStats()
        binding.tvAttendanceSummary.text = if (showPercentageFirst) {
            "${stats.percentage}% Present  •  Count: ${stats.present}/${stats.total} (A:${stats.absent} L:${stats.leave})"
        } else {
            "P: ${stats.present}/${stats.total} (${stats.percentage}%)  •  A: ${stats.absent}  •  L: ${stats.leave}"
        }
    }

    private fun saveAttendance() {
        if (academyId.isEmpty()) {
            Toast.makeText(this, "Academy ID missing", Toast.LENGTH_SHORT).show()
            return
        }
        if (students.isEmpty()) {
            Toast.makeText(this, "No students found to save", Toast.LENGTH_SHORT).show()
            return
        }

        binding.btnSubmitAttendance.isEnabled = false
        val stats = calculateStats()
        val batch = firestore.batch()
        val dayDocRef = firestore.collection("academies")
            .document(academyId)
            .collection("attendance")
            .document(selectedDateStr)

        batch.set(
            dayDocRef,
            mapOf(
                "date" to selectedDateStr,
                "totalStudents" to stats.total,
                "presentCount" to stats.present,
                "absentCount" to stats.absent,
                "leaveCount" to stats.leave,
                "attendancePercentage" to stats.percentage,
                "updatedAt" to System.currentTimeMillis()
            )
        )

        for (student in students) {
            val recordRef = dayDocRef.collection("records").document(student.id)
            val statusCode = when (student.status) {
                AttendanceRecordStatus.PRESENT -> "P"
                AttendanceRecordStatus.ABSENT -> "A"
                AttendanceRecordStatus.LEAVE -> "L"
            }
            batch.set(
                recordRef,
                mapOf(
                    "studentId" to student.id,
                    "studentName" to student.name,
                    "studentCode" to student.code,
                    "status" to statusCode,
                    "date" to selectedDateStr
                )
            )
        }

        batch.commit()
            .addOnSuccessListener {
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                binding.btnSubmitAttendance.isEnabled = true
                Toast.makeText(
                    this,
                    "Saved: ${stats.present}/${stats.total} (${stats.percentage}%) for $selectedDateStr",
                    Toast.LENGTH_SHORT
                ).show()
            }
            .addOnFailureListener { e ->
                if (isFinishing || isDestroyed) return@addOnFailureListener
                binding.btnSubmitAttendance.isEnabled = true
                Toast.makeText(this, "Save failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private data class AttendanceStats(
        val total: Int,
        val present: Int,
        val absent: Int,
        val leave: Int,
        val percentage: Int
    )

    private class AttendanceAdapter(
        private val items: List<AttendanceStudentItem>,
        private val onStatusChanged: () -> Unit
    ) : RecyclerView.Adapter<AttendanceAdapter.ViewHolder>() {

        class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val tvStudentName: TextView? = view.findViewById(
                view.resources.getIdentifier("tvStudentName", "id", view.context.packageName)
            ) ?: view.findViewById(android.R.id.text1)
            val tvStudentId: TextView? = view.findViewById(
                view.resources.getIdentifier("tvStudentId", "id", view.context.packageName)
            ) ?: view.findViewById(android.R.id.text2)
            val btnPresent: View? = view.findViewById(
                view.resources.getIdentifier("btnPresent", "id", view.context.packageName)
            )
            val btnAbsent: View? = view.findViewById(
                view.resources.getIdentifier("btnAbsent", "id", view.context.packageName)
            )
            val btnLeave: View? = view.findViewById(
                view.resources.getIdentifier("btnLeave", "id", view.context.packageName)
            )
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val inflater = LayoutInflater.from(parent.context)
            val layoutId = parent.resources.getIdentifier(
                "item_attendance_student",
                "layout",
                parent.context.packageName
            )
            val view = if (layoutId != 0) {
                inflater.inflate(layoutId, parent, false)
            } else {
                inflater.inflate(android.R.layout.simple_list_item_2, parent, false)
            }
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val item = items[position]

            holder.tvStudentName?.text = item.name
            holder.tvStudentId?.text = "ID: ${item.code}"

            fun applyButtonStyles() {
                val neutralBg = Color.parseColor("#1B1B20")
                val neutralText = Color.parseColor("#B8B8C2")

                holder.btnPresent?.apply {
                    setBackgroundColor(
                        if (item.status == AttendanceRecordStatus.PRESENT) Color.parseColor("#2E9E44") else neutralBg
                    )
                    (this as? Button)?.setTextColor(
                        if (item.status == AttendanceRecordStatus.PRESENT) Color.WHITE else neutralText
                    )
                }

                holder.btnAbsent?.apply {
                    setBackgroundColor(
                        if (item.status == AttendanceRecordStatus.ABSENT) Color.parseColor("#D32F2F") else neutralBg
                    )
                    (this as? Button)?.setTextColor(
                        if (item.status == AttendanceRecordStatus.ABSENT) Color.WHITE else neutralText
                    )
                }

                holder.btnLeave?.apply {
                    setBackgroundColor(
                        if (item.status == AttendanceRecordStatus.LEAVE) Color.parseColor("#D9822B") else neutralBg
                    )
                    (this as? Button)?.setTextColor(
                        if (item.status == AttendanceRecordStatus.LEAVE) Color.WHITE else neutralText
                    )
                }
            }

            applyButtonStyles()

            holder.btnPresent?.setOnClickListener {
                item.status = AttendanceRecordStatus.PRESENT
                applyButtonStyles()
                onStatusChanged()
            }

            holder.btnAbsent?.setOnClickListener {
                item.status = AttendanceRecordStatus.ABSENT
                applyButtonStyles()
                onStatusChanged()
            }

            holder.btnLeave?.setOnClickListener {
                item.status = AttendanceRecordStatus.LEAVE
                applyButtonStyles()
                onStatusChanged()
            }
        }

        override fun getItemCount(): Int = items.size
    }
}
