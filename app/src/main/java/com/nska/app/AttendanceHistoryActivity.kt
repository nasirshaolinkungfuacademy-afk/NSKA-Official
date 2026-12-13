package com.nska.app.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.nska.app.R
import com.nska.app.databinding.ActivityAttendanceHistoryBinding
import com.nska.app.databinding.ItemAttendanceHistoryBinding
import com.nska.app.model.AttendanceRecord

class AttendanceHistoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAttendanceHistoryBinding
    private val auth by lazy { FirebaseAuth.getInstance() }
    private val firestore by lazy { FirebaseFirestore.getInstance() }

    private val records = mutableListOf<AttendanceRecord>()
    private lateinit var adapter: AttendanceHistoryAdapter

    private fun academyDocRef() = firestore.collection("academies")
        .document(auth.currentUser?.uid ?: "default_academy")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAttendanceHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        adapter = AttendanceHistoryAdapter(records)
        binding.rvAttendanceHistory.layoutManager = LinearLayoutManager(this)
        binding.rvAttendanceHistory.adapter = adapter

        val filterStudentId = intent.getStringExtra("EXTRA_STUDENT_ID").orEmpty()
        loadAttendanceRecords(filterStudentId)
    }

    private fun loadAttendanceRecords(filterStudentId: String) {
        val baseQuery = academyDocRef().collection("attendance")
            .orderBy("timestamp", Query.Direction.DESCENDING)

        val finalQuery = if (filterStudentId.isNotEmpty()) {
            baseQuery.whereEqualTo("studentId", filterStudentId)
        } else {
            baseQuery
        }

        finalQuery.get().addOnSuccessListener { snap ->
            records.clear()
            var presentCount = 0
            var absentCount = 0
            var leaveCount = 0

            for (doc in snap.documents) {
                val r = doc.toObject(AttendanceRecord::class.java)
                if (r != null) {
                    records.add(r)
                    when (r.status) {
                        "P" -> presentCount++
                        "A" -> absentCount++
                        "L" -> leaveCount++
                    }
                }
            }

            val total = records.size
            val pct = if (total > 0) ((presentCount * 100) / total) else 0
            binding.tvOverallAttendancePct.text = "$pct%"
            binding.pbOverallAttendance.progress = pct
            binding.tvAttendanceBreakdown.text =
                "Present: $presentCount • Absent: $absentCount • Leave: $leaveCount"
            adapter.notifyDataSetChanged()
        }
    }

    private class AttendanceHistoryAdapter(
        private val items: List<AttendanceRecord>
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
            val r = items[position]
            val b = holder.binding
            b.tvHistTitle.text = "${r.studentName} • ${r.date}"
            b.tvHistSub.text = listOf(r.studentCode, r.branchName.ifBlank { "General" })
                .filter { it.isNotBlank() }
                .joinToString(" • ")

            when (r.status) {
                "A" -> {
                    b.tvHistBadge.text = "ABSENT"
                    b.tvHistBadge.setTextColor(holder.itemView.context.getColor(R.color.nska_red_bright))
                    b.tvHistBadge.setBackgroundResource(R.drawable.bg_red_pill_badge)
                }
                "L" -> {
                    b.tvHistBadge.text = "LEAVE"
                    b.tvHistBadge.setTextColor(holder.itemView.context.getColor(R.color.nska_amber_warning))
                    b.tvHistBadge.setBackgroundResource(R.drawable.bg_status_amber)
                }
                else -> {
                    b.tvHistBadge.text = "PRESENT"
                    b.tvHistBadge.setTextColor(holder.itemView.context.getColor(R.color.nska_green_success))
                    b.tvHistBadge.setBackgroundResource(R.drawable.bg_status_green)
                }
            }
        }

        override fun getItemCount(): Int = items.size
    }
}
