package com.nska.app

import android.app.DatePickerDialog
import android.content.Context
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.nska.app.databinding.ActivityAttendanceHistoryBinding
import com.nska.app.databinding.ItemAttendanceHistoryBinding
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

data class StudentAttendanceSummary(
    val studentId: String,
    val studentName: String,
    val studentCode: String,
    val totalClasses: Int,
    val presentCount: Int,
    val absentCount: Int,
    val leaveCount: Int,
    val percentage: Int,
    val latestDate: String,
    val branchName: String
)

class AttendanceHistoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAttendanceHistoryBinding
    private val auth by lazy { FirebaseAuth.getInstance() }
    private val firestore by lazy { FirebaseFirestore.getInstance() }

    private var academyId: String = ""
    private val monthFormatter = SimpleDateFormat("yyyy-MM", Locale.US)
    private val selectedMonthCal: Calendar = Calendar.getInstance()
    private var selectedMonthStr: String = ""

    private val allSummaries = mutableListOf<StudentAttendanceSummary>()
    private val displayedSummaries = mutableListOf<StudentAttendanceSummary>()
    private lateinit var adapter: AttendanceHistoryAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAttendanceHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val prefs = getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
        academyId = intent.getStringExtra("EXTRA_USER_UID")
            ?.trim()
            .orEmpty()
            .ifEmpty { intent.getStringExtra("academy_id")?.trim().orEmpty() }
            .ifEmpty { prefs.getString("academy_id", "").orEmpty().trim() }
            .ifEmpty { auth.currentUser?.uid.orEmpty() }

        selectedMonthStr = monthFormatter.format(selectedMonthCal.time)
        binding.tvAttendanceHistoryMonth.text = selectedMonthStr

        adapter = AttendanceHistoryAdapter(displayedSummaries)
        binding.rvAttendanceHistoryList.layoutManager = LinearLayoutManager(this)
        binding.rvAttendanceHistoryList.adapter = adapter

        binding.btnBack.setOnClickListener { finish() }
        binding.tvAttendanceHistoryMonth.setOnClickListener { showMonthPicker() }

        setupSearchFilter()

        val filterStudentId = intent.getStringExtra("EXTRA_STUDENT_ID")?.trim().orEmpty()
        loadAttendanceForMonth(selectedMonthStr, filterStudentId)
    }

    private fun showMonthPicker() {
        DatePickerDialog(
            this,
            { _, year, month, dayOfMonth ->
                selectedMonthCal.set(Calendar.YEAR, year)
                selectedMonthCal.set(Calendar.MONTH, month)
                selectedMonthCal.set(Calendar.DAY_OF_MONTH, dayOfMonth)
                selectedMonthStr = monthFormatter.format(selectedMonthCal.time)
                binding.tvAttendanceHistoryMonth.text = selectedMonthStr
                val filterStudentId = intent.getStringExtra("EXTRA_STUDENT_ID")?.trim().orEmpty()
                loadAttendanceForMonth(selectedMonthStr, filterStudentId)
            },
            selectedMonthCal.get(Calendar.YEAR),
            selectedMonthCal.get(Calendar.MONTH),
            selectedMonthCal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun setupSearchFilter() {
        binding.etSearchAttendanceHistory.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                applyFilter(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })
    }

    private fun applyFilter(queryText: String) {
        val q = queryText.trim().lowercase(Locale.US)
        displayedSummaries.clear()
        if (q.isEmpty()) {
            displayedSummaries.addAll(allSummaries)
        } else {
            displayedSummaries.addAll(
                allSummaries.filter { item ->
                    item.studentName.lowercase(Locale.US).contains(q) ||
                        item.studentCode.lowercase(Locale.US).contains(q) ||
                        item.studentId.lowercase(Locale.US).contains(q) ||
                        item.branchName.lowercase(Locale.US).contains(q)
                }
            )
        }
        binding.tvAttendanceHistoryEmpty.visibility =
            if (displayedSummaries.isEmpty()) View.VISIBLE else View.GONE
        adapter.notifyDataSetChanged()
    }

    private fun loadAttendanceForMonth(monthKey: String, filterStudentId: String) {
        if (academyId.isEmpty()) {
            Toast.makeText(this, "Academy session not found", Toast.LENGTH_SHORT).show()
            binding.tvAttendanceHistoryEmpty.visibility = View.VISIBLE
            return
        }

        val attendanceCol = firestore.collection("academies")
            .document(academyId)
            .collection("attendance")

        attendanceCol.get()
            .addOnSuccessListener { daySnap ->
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                val matchingDays = daySnap.documents.filter { doc ->
                    val dateVal = (doc.getString("date") ?: doc.id).trim()
                    dateVal.startsWith(monthKey)
                }

                if (matchingDays.isEmpty()) {
                    allSummaries.clear()
                    applyFilter(binding.etSearchAttendanceHistory.text?.toString().orEmpty())
                    return@addOnSuccessListener
                }

                data class RawEntry(
                    val studentId: String,
                    val studentName: String,
                    val studentCode: String,
                    val statusCode: String,
                    val date: String,
                    val branchName: String
                )

                val collectedEntries = mutableListOf<RawEntry>()
                var pending = matchingDays.size

                for (dayDoc in matchingDays) {
                    val dayDate = (dayDoc.getString("date") ?: dayDoc.id).trim()
                    val dayBranch = dayDoc.getString("branchName").orEmpty().trim()

                    dayDoc.reference.collection("records").get()
                        .addOnSuccessListener { recSnap ->
                            for (rec in recSnap.documents) {
                                val sId = (rec.getString("studentId") ?: rec.id).trim()
                                if (filterStudentId.isNotEmpty() && sId != filterStudentId) continue
                                collectedEntries.add(
                                    RawEntry(
                                        studentId = sId,
                                        studentName = (rec.getString("studentName") ?: "Warrior").trim(),
                                        studentCode = (rec.getString("studentCode") ?: sId.take(8)).trim(),
                                        statusCode = (rec.getString("status") ?: "P").trim().uppercase(Locale.US),
                                        date = (rec.getString("date") ?: dayDate).trim(),
                                        branchName = (rec.getString("branchName") ?: dayBranch).trim()
                                    )
                                )
                            }
                        }
                        .addOnCompleteListener {
                            pending--
                            if (pending == 0 && !isFinishing && !isDestroyed) {
                                buildSummaries(collectedEntries)
                            }
                        }
                }
            }
            .addOnFailureListener { e ->
                if (isFinishing || isDestroyed) return@addOnFailureListener
                Toast.makeText(this, "Failed to load history: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun buildSummaries(entries: List<*>) {
        @Suppress("UNCHECKED_CAST")
        val typed = entries as List<RawEntryStub>
        val grouped = typed.groupBy { it.studentId }

        val list = mutableListOf<StudentAttendanceSummary>()
        for ((studentId, rows) in grouped) {
            val total = rows.size
            val present = rows.count { it.statusCode == "P" || it.statusCode == "PRESENT" }
            val absent = rows.count { it.statusCode == "A" || it.statusCode == "ABSENT" }
            val leave = rows.count { it.statusCode == "L" || it.statusCode == "LEAVE" }
            val pct = if (total > 0) ((present * 100.0) / total).roundToInt() else 0
            val latestDate = rows.maxOfOrNull { it.date }.orEmpty()
            val sample = rows.first()

            list.add(
                StudentAttendanceSummary(
                    studentId = studentId,
                    studentName = sample.studentName,
                    studentCode = sample.studentCode,
                    totalClasses = total,
                    presentCount = present,
                    absentCount = absent,
                    leaveCount = leave,
                    percentage = pct,
                    latestDate = latestDate,
                    branchName = sample.branchName
                )
            )
        }

        allSummaries.clear()
        allSummaries.addAll(list.sortedByDescending { it.percentage })
        applyFilter(binding.etSearchAttendanceHistory.text?.toString().orEmpty())
    }

    private data class RawEntryStub(
        val studentId: String,
        val studentName: String,
        val studentCode: String,
        val statusCode: String,
        val date: String,
        val branchName: String
    )

    private class AttendanceHistoryAdapter(
        private val items: List<StudentAttendanceSummary>
    ) : RecyclerView.Adapter<AttendanceHistoryAdapter.VH>() {

        class VH(val binding: ItemAttendanceHistoryBinding) : RecyclerView.ViewHolder(binding.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val b = ItemAttendanceHistoryBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
            return VH(b)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val item = items[position]
            val b = holder.binding

            b.tvAttendanceHistoryDate.text = item.latestDate.ifBlank { "MONTHLY SUMMARY" }
            b.tvAttendanceHistoryWarrior.text = listOf(item.studentName, item.studentCode)
                .filter { it.isNotBlank() }
                .joinToString(" • ")
                .ifBlank { "WARRIOR" }
            b.tvAttendanceHistoryMode.text =
                "Total: ${item.totalClasses} • P: ${item.presentCount} • A: ${item.absentCount} • L: ${item.leaveCount}"

            b.tvAttendanceHistoryStatusBadge.text = "${item.percentage}%"
            when {
                item.percentage >= 75 -> {
                    b.tvAttendanceHistoryStatusBadge.setTextColor(
                        holder.itemView.context.getColor(R.color.nska_green_success)
                    )
                    b.tvAttendanceHistoryStatusBadge.setBackgroundResource(R.drawable.bg_status_green)
                }
                item.percentage >= 50 -> {
                    b.tvAttendanceHistoryStatusBadge.setTextColor(
                        holder.itemView.context.getColor(R.color.nska_amber_warning)
                    )
                    b.tvAttendanceHistoryStatusBadge.setBackgroundResource(R.drawable.bg_status_amber)
                }
                else -> {
                    b.tvAttendanceHistoryStatusBadge.setTextColor(
                        holder.itemView.context.getColor(R.color.nska_red_bright)
                    )
                    b.tvAttendanceHistoryStatusBadge.setBackgroundResource(R.drawable.bg_red_pill_badge)
                }
            }
        }

        override fun getItemCount(): Int = items.size
    }
}
