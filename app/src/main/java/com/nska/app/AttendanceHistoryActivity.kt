package com.nska.app

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.nska.app.databinding.ActivityAttendanceHistoryBinding
import com.nska.app.databinding.ItemAttendanceHistoryBinding
import com.nska.app.model.AttendanceRecord

class AttendanceHistoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAttendanceHistoryBinding
    private val auth by lazy { FirebaseAuth.getInstance() }
    private val firestore by lazy { FirebaseFirestore.getInstance() }

    private val allRecords = mutableListOf<AttendanceRecord>()
    private val displayedRecords = mutableListOf<AttendanceRecord>()
    private lateinit var adapter: AttendanceHistoryAdapter

    private fun academyDocRef() = firestore.collection("academies")
        .document(auth.currentUser?.uid ?: "default_academy")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAttendanceHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        adapter = AttendanceHistoryAdapter(displayedRecords)
        binding.rvAttendanceHistoryList.layoutManager = LinearLayoutManager(this)
        binding.rvAttendanceHistoryList.adapter = adapter

        setupSearchFilter()

        val filterStudentId = intent.getStringExtra("EXTRA_STUDENT_ID").orEmpty()
        loadAttendanceRecords(filterStudentId)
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
        val q = queryText.trim().lowercase()
        displayedRecords.clear()
        if (q.isEmpty()) {
            displayedRecords.addAll(allRecords)
        } else {
            displayedRecords.addAll(
                allRecords.filter { r ->
                    r.studentName.lowercase().contains(q) ||
                        r.studentCode.lowercase().contains(q) ||
                        r.studentId.lowercase().contains(q) ||
                        r.date.lowercase().contains(q) ||
                        r.branchName.lowercase().contains(q)
                }
            )
        }
        binding.tvAttendanceHistoryEmpty.visibility =
            if (displayedRecords.isEmpty()) View.VISIBLE else View.GONE
        adapter.notifyDataSetChanged()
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
            allRecords.clear()
            for (doc in snap.documents) {
                val r = doc.toObject(AttendanceRecord::class.java)
                if (r != null) {
                    allRecords.add(r)
                }
            }
            applyFilter(binding.etSearchAttendanceHistory.text?.toString().orEmpty())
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

            b.tvAttendanceHistoryDate.text = r.date.ifBlank { "ATTENDANCE RECORD" }
            b.tvAttendanceHistoryWarrior.text = listOf(r.studentName, r.studentCode)
                .filter { it.isNotBlank() }
                .joinToString(" • ")
                .ifBlank { "WARRIOR" }
            b.tvAttendanceHistoryMode.text = listOf(
                r.branchName.ifBlank { "General" },
                r.note.ifBlank { "Attendance Log" }
            ).joinToString(" • ")

            when (r.status.uppercase()) {
                "A", "ABSENT" -> {
                    b.tvAttendanceHistoryStatusBadge.text = "ABSENT"
                    b.tvAttendanceHistoryStatusBadge.setTextColor(
                        holder.itemView.context.getColor(R.color.nska_red_bright)
                    )
                    b.tvAttendanceHistoryStatusBadge.setBackgroundResource(R.drawable.bg_red_pill_badge)
                }
                "L", "LEAVE" -> {
                    b.tvAttendanceHistoryStatusBadge.text = "LEAVE"
                    b.tvAttendanceHistoryStatusBadge.setTextColor(
                        holder.itemView.context.getColor(R.color.nska_amber_warning)
                    )
                    b.tvAttendanceHistoryStatusBadge.setBackgroundResource(R.drawable.bg_status_amber)
                }
                else -> {
                    b.tvAttendanceHistoryStatusBadge.text = "PRESENT"
                    b.tvAttendanceHistoryStatusBadge.setTextColor(
                        holder.itemView.context.getColor(R.color.nska_green_success)
                    )
                    b.tvAttendanceHistoryStatusBadge.setBackgroundResource(R.drawable.bg_status_green)
                }
            }
        }

        override fun getItemCount(): Int = items.size
    }
}
