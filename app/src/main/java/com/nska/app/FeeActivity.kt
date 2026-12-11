package com.nska.app

import android.os.Bundle
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Locale

class FeeActivity : AppCompatActivity() {

    private val auth by lazy { FirebaseAuth.getInstance() }
    private val db by lazy { FirebaseFirestore.getInstance() }

    private lateinit var etBillingMonth: TextInputEditText
    private lateinit var etStudentId: TextInputEditText
    private lateinit var etStudentName: TextInputEditText
    private lateinit var etTotalFee: TextInputEditText
    private lateinit var etPaidAmount: TextInputEditText
    private lateinit var btnSaveFee: MaterialButton
    private lateinit var rvFeeRecords: RecyclerView

    private lateinit var adapter: FeeAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (auth.currentUser == null) {
            Toast.makeText(this, "Please sign in first.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        setContentView(R.layout.activity_fee)

        etBillingMonth = findViewById(R.id.etBillingMonth)
        etStudentId = findViewById(R.id.etStudentId)
        etStudentName = findViewById(R.id.etStudentName)
        etTotalFee = findViewById(R.id.etTotalFee)
        etPaidAmount = findViewById(R.id.etPaidAmount)
        btnSaveFee = findViewById(R.id.btnSaveFee)
        rvFeeRecords = findViewById(R.id.rvFeeRecords)

        adapter = FeeAdapter()
        rvFeeRecords.layoutManager = LinearLayoutManager(this)
        rvFeeRecords.adapter = adapter

        btnSaveFee.setOnClickListener {
            saveFeeRecord()
        }

        loadFeeRecords()
    }

    private fun saveFeeRecord() {

        val userId = auth.currentUser?.uid ?: return

        val month = etBillingMonth.text.toString().trim()
        val studentId = etStudentId.text.toString().trim()
        val studentName = etStudentName.text.toString().trim()

        val totalFee = etTotalFee.text.toString().toDoubleOrNull()
        val paidAmount = etPaidAmount.text.toString().toDoubleOrNull()

        if (!month.matches(Regex("\\d{4}-(0[1-9]|1[0-2])"))) {
            etBillingMonth.error = "Enter month as YYYY-MM"
            return
        }

        if (studentName.isBlank()) {
            etStudentName.error = "Enter student name"
            return
        }

        if (totalFee == null || totalFee <= 0) {
            etTotalFee.error = "Enter valid total fee"
            return
        }

        if (paidAmount == null || paidAmount < 0) {
            etPaidAmount.error = "Enter valid paid amount"
            return
        }

        if (paidAmount > totalFee) {
            etPaidAmount.error = "Paid amount cannot exceed total fee"
            return
        }

        val balance = totalFee - paidAmount

        val status = when {
            balance == 0.0 -> "Paid"
            paidAmount > 0.0 -> "Partial"
            else -> "Unpaid"
        }

        val feeRecord = hashMapOf(
            "ownerId" to userId,
            "billingMonth" to month,
            "studentId" to studentId,
            "studentName" to studentName,
            "totalFee" to totalFee,
            "paidAmount" to paidAmount,
            "balance" to balance,
            "status" to status,
            "createdAt" to FieldValue.serverTimestamp()
        )

        btnSaveFee.isEnabled = false

        db.collection("fee_records")
            .add(feeRecord)
            .addOnSuccessListener {
                Toast.makeText(
                    this,
                    "Fee record saved successfully.",
                    Toast.LENGTH_SHORT
                ).show()

                clearFields()
                loadFeeRecords()
            }
            .addOnFailureListener { error ->
                Toast.makeText(
                    this,
                    "Save failed: ${error.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
            .addOnCompleteListener {
                btnSaveFee.isEnabled = true
            }
    }

    private fun clearFields() {
        etStudentId.text?.clear()
        etStudentName.text?.clear()
        etTotalFee.text?.clear()
        etPaidAmount.text?.clear()
    }

    private fun loadFeeRecords() {

        val userId = auth.currentUser?.uid ?: return

        db.collection("fee_records")
            .whereEqualTo("ownerId", userId)
            .get()
            .addOnSuccessListener { documents ->

                val records = documents.map { document ->

                    FeeRecord(
                        month = document.getString("billingMonth") ?: "",
                        studentName = document.getString("studentName") ?: "",
                        totalFee = document.getDouble("totalFee") ?: 0.0,
                        paidAmount = document.getDouble("paidAmount") ?: 0.0,
                        balance = document.getDouble("balance") ?: 0.0,
                        status = document.getString("status") ?: "Unpaid"
                    )
                }.sortedByDescending { it.month }

                adapter.updateRecords(records)
            }
            .addOnFailureListener { error ->
                Toast.makeText(
                    this,
                    "Could not load records: ${error.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    data class FeeRecord(
        val month: String,
        val studentName: String,
        val totalFee: Double,
        val paidAmount: Double,
        val balance: Double,
        val status: String
    )

    inner class FeeAdapter : RecyclerView.Adapter<FeeAdapter.FeeViewHolder>() {

        private val records = mutableListOf<FeeRecord>()

        fun updateRecords(newRecords: List<FeeRecord>) {
            records.clear()
            records.addAll(newRecords)
            notifyDataSetChanged()
        }

        inner class FeeViewHolder(val textView: TextView) :
            RecyclerView.ViewHolder(textView)

        override fun onCreateViewHolder(
            parent: ViewGroup,
            viewType: Int
        ): FeeViewHolder {

            val textView = TextView(parent.context).apply {
                textSize = 14f
                setPadding(24, 24, 24, 24)
                setTextColor(android.graphics.Color.BLACK)

                layoutParams = RecyclerView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    setMargins(0, 8, 0, 8)
                }
            }

            return FeeViewHolder(textView)
        }

        override fun onBindViewHolder(
            holder: FeeViewHolder,
            position: Int
        ) {

            val record = records[position]

            holder.textView.text = """
                Student: ${record.studentName}
                Month: ${record.month}
                Total Fee: ${formatMoney(record.totalFee)}
                Paid: ${formatMoney(record.paidAmount)}
                Remaining: ${formatMoney(record.balance)}
                Status: ${record.status}
            """.trimIndent()
        }

        override fun getItemCount(): Int = records.size
    }

    private fun formatMoney(amount: Double): String {
        return String.format(Locale.US, "PKR %.2f", amount)
    }
}
