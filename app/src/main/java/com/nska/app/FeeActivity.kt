package com.nska.app

import android.content.Context
import android.os.Bundle
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class FeeRecordItem(
    val id: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val billingMonth: String = "",
    val monthlyFee: Long = 0L,
    val paidAmount: Long = 0L,
    val balanceAmount: Long = 0L,
    val status: String = "Pending",
    val nextDueDate: String = "",
    val academyName: String = ""
)

class FeeActivity : AppCompatActivity() {

    private val auth by lazy { FirebaseAuth.getInstance() }
    private val db by lazy { FirebaseFirestore.getInstance() }
    private val feeRepository by lazy { FeeRepository(db) }

    private lateinit var etBillingMonth: TextInputEditText
    private lateinit var etStudentId: TextInputEditText
    private lateinit var etStudentName: TextInputEditText
    private lateinit var etTotalFee: TextInputEditText
    private lateinit var etPaidAmount: TextInputEditText
    private lateinit var btnSaveFee: MaterialButton
    private lateinit var rvFeeRecords: RecyclerView

    private lateinit var adapter: FeeAdapter
    private var activeUid: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val currentUser = auth.currentUser
        if (currentUser == null) {
            Toast.makeText(this, "Please sign in first.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        activeUid = currentUser.uid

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
        val month = etBillingMonth.text?.toString()?.trim().orEmpty()
        val studentId = etStudentId.text?.toString()?.trim().orEmpty()
        val studentName = etStudentName.text?.toString()?.trim().orEmpty()

        val totalFee = etTotalFee.text?.toString()?.trim()?.toDoubleOrNull()
        val paidAmount = etPaidAmount.text?.toString()?.trim()?.toDoubleOrNull()

        if (!month.matches(Regex("\\d{4}-(0[1-9]|1[0-2])"))) {
            etBillingMonth.error = "Enter month as YYYY-MM"
            return
        }

        if (studentName.isBlank()) {
            etStudentName.error = "Enter student name"
            return
        }

        if (totalFee == null || totalFee <= 0.0) {
            etTotalFee.error = "Enter valid total fee"
            return
        }

        if (paidAmount == null || paidAmount < 0.0) {
            etPaidAmount.error = "Enter valid paid amount"
            return
        }

        if (paidAmount > totalFee) {
            etPaidAmount.error = "Paid amount cannot exceed total fee"
            return
        }

        val prefs = getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
        val academyName = prefs.getString("academy_name", "")
            ?.trim()
            .orEmpty()
            .ifEmpty { "Nasir Shaolin Kung Fu Academy" }

        val actionDate = try {
            SimpleDateFormat("yyyy-MM-dd", Locale.US).parse("$month-01") ?: Date()
        } catch (_: Exception) {
            Date()
        }

        btnSaveFee.isEnabled = false

        feeRepository.saveOrUpdateFeeRecord(
            uid = activeUid,
            academyName = academyName,
            studentId = studentId,
            studentName = studentName,
            monthlyFee = totalFee.toLong().toString(),
            paidAmount = paidAmount.toLong().toString(),
            isNewRecord = true,
            actionDate = actionDate,
            onSuccess = { _, _, _ ->
                if (isFinishing || isDestroyed) return@saveOrUpdateFeeRecord
                btnSaveFee.isEnabled = true
                Toast.makeText(
                    this,
                    "Fee record saved successfully.",
                    Toast.LENGTH_SHORT
                ).show()
                clearFields()
                loadFeeRecords()
            },
            onError = { errorMsg ->
                if (isFinishing || isDestroyed) return@saveOrUpdateFeeRecord
                btnSaveFee.isEnabled = true
                Toast.makeText(
                    this,
                    "Save failed: ${errorMsg.ifBlank { "Unknown error" }}",
                    Toast.LENGTH_LONG
                ).show()
            }
        )
    }

    private fun clearFields() {
        etStudentId.text?.clear()
        etStudentName.text?.clear()
        etTotalFee.text?.clear()
        etPaidAmount.text?.clear()
    }

    private fun loadFeeRecords() {
        if (activeUid.isBlank()) return

        db.collection("academies")
            .document(activeUid)
            .collection("fees")
            .get()
            .addOnSuccessListener { snapshot ->
                if (isFinishing || isDestroyed) return@addOnSuccessListener

                val records = snapshot.documents.map { doc ->
                    val feeVal = doc.getLong("monthlyFee")
                        ?: doc.getLong("totalFee")
                        ?: doc.getDouble("totalFee")?.toLong()
                        ?: 0L
                    val paidVal = doc.getLong("paidAmount")
                        ?: doc.getLong("paid")
                        ?: doc.getDouble("paidAmount")?.toLong()
                        ?: 0L
                    val balanceVal = doc.getLong("balanceAmount")
                        ?: doc.getLong("remaining")
                        ?: (feeVal - paidVal).coerceAtLeast(0L)
                    val statusVal = doc.getString("status")?.takeIf { it.isNotBlank() } ?: when {
                        feeVal > 0L && balanceVal == 0L -> "Paid"
                        paidVal > 0L -> "Partial"
                        else -> "Unpaid"
                    }

                    FeeRecordItem(
                        id = doc.id,
                        studentId = doc.getString("studentId").orEmpty(),
                        studentName = doc.getString("studentName").orEmpty(),
                        billingMonth = doc.getString("billingMonth").orEmpty(),
                        monthlyFee = feeVal,
                        paidAmount = paidVal,
                        balanceAmount = balanceVal,
                        status = statusVal,
                        nextDueDate = doc.getString("nextDueDate").orEmpty(),
                        academyName = doc.getString("academyName").orEmpty()
                    )
                }.sortedByDescending { it.billingMonth }

                adapter.updateRecords(records)
            }
            .addOnFailureListener { e ->
                if (isFinishing || isDestroyed) return@addOnFailureListener
                Toast.makeText(
                    this,
                    "Could not load records: ${e.localizedMessage ?: "Unknown error"}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    inner class FeeAdapter : RecyclerView.Adapter<FeeAdapter.FeeViewHolder>() {

        private val records = mutableListOf<FeeRecordItem>()

        fun updateRecords(newRecords: List<FeeRecordItem>) {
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
            val textColorRes = parent.context.resources.getIdentifier(
                "nska_text_primary",
                "color",
                parent.context.packageName
            )
            val resolvedColor = if (textColorRes != 0) {
                ContextCompat.getColor(parent.context, textColorRes)
            } else {
                android.graphics.Color.WHITE
            }

            val textView = TextView(parent.context).apply {
                textSize = 14f
                setPadding(24, 24, 24, 24)
                setTextColor(resolvedColor)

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
            val balance = (record.monthlyFee - record.paidAmount).coerceAtLeast(0L)
            val status = record.status.ifBlank {
                when {
                    balance == 0L && record.monthlyFee > 0L -> "Paid"
                    record.paidAmount > 0L -> "Partial"
                    else -> "Unpaid"
                }
            }

            holder.textView.text = """
                Student: ${record.studentName}
                Month: ${record.billingMonth}
                Total Fee: ${formatMoney(record.monthlyFee.toDouble())}
                Paid: ${formatMoney(record.paidAmount.toDouble())}
                Remaining: ${formatMoney(balance.toDouble())}
                Status: $status
            """.trimIndent()
        }

        override fun getItemCount(): Int = records.size
    }

    private fun formatMoney(amount: Double): String {
        return String.format(Locale.US, "PKR %.2f", amount)
    }
}
