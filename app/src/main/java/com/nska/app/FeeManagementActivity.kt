package com.nska.app

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.nska.app.adapters.FeeAdapter
import com.nska.app.models.FeeRecord
import com.nska.app.models.Student
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FeeManagementActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()
    private val allFees = mutableListOf<FeeRecord>()

    private lateinit var etSearch: EditText
    private lateinit var rvFeeRecords: RecyclerView
    private lateinit var feeAdapter: FeeAdapter

    private val currentMonthLabel: String
        get() = SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(Date())

    private val todayDate: String
        get() = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_fee_management)

        etSearch = findViewById(R.id.etFeeSearch)
        rvFeeRecords = findViewById(R.id.rvFeeRecords)
        val fabAddFee = findViewById<FloatingActionButton>(R.id.fabAddFee)

        feeAdapter = FeeAdapter(
            feeList = emptyList(),
            onToggleStatusClick = { record -> toggleFeeStatus(record) }
        )

        rvFeeRecords.layoutManager = LinearLayoutManager(this)
        rvFeeRecords.adapter = feeAdapter

        fabAddFee.setOnClickListener { showAddFeeDialog() }

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filterFees(s.toString())
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        listenToFeeRecords()
    }

    private fun showAddFeeDialog() {
        val view = LayoutInflater.from(this).inflate(R.layout.dialog_fee_entry, null)
        val etCode = view.findViewById<EditText>(R.id.etFeeStudentCode)
        val etMonth = view.findViewById<EditText>(R.id.etFeeMonth)
        val etAmount = view.findViewById<EditText>(R.id.etFeeAmount)
        val etNotes = view.findViewById<EditText>(R.id.etFeeNotes)

        etMonth.setText(currentMonthLabel)

        AlertDialog.Builder(this)
            .setView(view)
            .setPositiveButton("Save") { _, _ ->
                val code = etCode.text.toString().trim().uppercase(Locale.getDefault())
                val month = etMonth.text.toString().trim()
                val amount = etAmount.text.toString().trim()
                val notes = etNotes.text.toString().trim()

                if (code.isEmpty()) {
                    Toast.makeText(this, "Student code is required", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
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
                        val studentUid = student?.uid?.ifBlank { doc.id } ?: doc.id

                        val feeDoc = db.collection("fees").document()
                        val record = FeeRecord(
                            id = feeDoc.id,
                            studentUid = studentUid,
                            studentCode = code,
                            studentName = studentName,
                            monthLabel = month.ifBlank { currentMonthLabel },
                            amount = amount,
                            status = "Unpaid",
                            paidDate = "",
                            notes = notes
                        )

                        feeDoc.set(record)
                            .addOnSuccessListener {
                                Toast.makeText(this, "Fee record saved for $code", Toast.LENGTH_SHORT).show()
                            }
                            .addOnFailureListener { e ->
                                Toast.makeText(this, "Failed: ${e.message}", Toast.LENGTH_SHORT).show()
                            }
                    }
                    .addOnFailureListener { e ->
                        Toast.makeText(this, "Lookup failed: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun toggleFeeStatus(record: FeeRecord) {
        if (record.id.isBlank()) return
        val currentlyPaid = record.status.equals("Paid", ignoreCase = true)
        val newStatus = if (currentlyPaid) "Unpaid" else "Paid"
        val newPaidDate = if (currentlyPaid) "" else todayDate

        db.collection("fees").document(record.id)
            .update(
                mapOf(
                    "status" to newStatus,
                    "paidDate" to newPaidDate
                )
            )
            .addOnSuccessListener {
                Toast.makeText(this, "Marked $newStatus (${record.studentCode})", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Update failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun listenToFeeRecords() {
        db.collection("fees")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshots, error ->
                if (error != null) {
                    Toast.makeText(this, "Error loading fees: ${error.message}", Toast.LENGTH_SHORT).show()
                    return@addSnapshotListener
                }
                allFees.clear()
                snapshots?.forEach { doc ->
                    val item = doc.toObject(FeeRecord::class.java).apply {
                        if (id.isBlank()) id = doc.id
                    }
                    allFees.add(item)
                }
                filterFees(etSearch.text.toString())
            }
    }

    private fun filterFees(query: String) {
        val q = query.trim().lowercase(Locale.getDefault())
        if (q.isEmpty()) {
            feeAdapter.updateList(allFees)
        } else {
            val filtered = allFees.filter {
                it.studentName.lowercase(Locale.getDefault()).contains(q) ||
                    it.studentCode.lowercase(Locale.getDefault()).contains(q) ||
                    it.monthLabel.lowercase(Locale.getDefault()).contains(q)
            }
            feeAdapter.updateList(filtered)
        }
    }
}
