package com.nska.app

import android.os.Bundle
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FeeActivity : AppCompatActivity() {

    private lateinit var etBillingMonth: EditText
    private lateinit var etStudentId: EditText
    private lateinit var etStudentName: EditText
    private lateinit var etTotalFee: EditText
    private lateinit var etPaidAmount: EditText
    private lateinit var etFeeNote: EditText
    private lateinit var tvRemainingPreview: TextView
    private lateinit var btnSaveFee: Button
    private lateinit var btnLoadFees: Button
    private lateinit var rvFeeList: RecyclerView
    private lateinit var tvFeeEmpty: TextView

    private val feeRecords = mutableListOf<FeeRecord>()
    private lateinit var adapter: FeeAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_fee)

        etBillingMonth = findViewById(R.id.etBillingMonth)
        etStudentId = findViewById(R.id.etStudentId)
        etStudentName = findViewById(R.id.etStudentName)
        etTotalFee = findViewById(R.id.etTotalFee)
        etPaidAmount = findViewById(R.id.etPaidAmount)
        etFeeNote = findViewById(R.id.etFeeNote)
        tvRemainingPreview = findViewById(R.id.tvRemainingPreview)
        btnSaveFee = findViewById(R.id.btnSaveFee)
        btnLoadFees = findViewById(R.id.btnLoadFees)
        rvFeeList = findViewById(R.id.rvFeeList)
        tvFeeEmpty = findViewById(R.id.tvFeeEmpty)

        val currentMonth = SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(Date())
        etBillingMonth.setText(currentMonth)

        adapter = FeeAdapter(feeRecords)
        rvFeeList.layoutManager = LinearLayoutManager(this)
        rvFeeList.adapter = adapter

        btnSaveFee.setOnClickListener { saveFee() }
        btnLoadFees.setOnClickListener { loadFees() }

        updateRemainingPreview()
        loadFees()
    }

    private fun updateRemainingPreview() {
        val total = etTotalFee.text.toString().trim().toDoubleOrNull() ?: 0.0
        val paid = etPaidAmount.text.toString().trim().toDoubleOrNull() ?: 0.0
        val (remaining, status) = FeeCalculator.calculate(total, paid)
        tvRemainingPreview.text = "Remaining: ${remaining.toInt()} | Status: ${status.label}"
    }

    private fun saveFee() {
        val month = etBillingMonth.text.toString().trim()
        val studentId = etStudentId.text.toString().trim()
        val studentName = etStudentName.text.toString().trim()
        val totalFee = etTotalFee.text.toString().trim().toDoubleOrNull() ?: 0.0
        val paidAmount = etPaidAmount.text.toString().trim().toDoubleOrNull() ?: 0.0
        val note = etFeeNote.text.toString().trim()

        updateRemainingPreview()

        btnSaveFee.isEnabled = false
        FeeRepository.saveFeeRecord(
            studentId = studentId,
            studentName = studentName,
            billingMonth = month,
            totalFee = totalFee,
            paidAmount = paidAmount,
            note = note,
            onSuccess = { saved ->
                btnSaveFee.isEnabled = true
                etStudentId.text.clear()
                etStudentName.text.clear()
                etTotalFee.text.clear()
                etPaidAmount.text.clear()
                etFeeNote.text.clear()
                updateRemainingPreview()
                Toast.makeText(
                    this,
                    "Saved (${saved.status}) • Remaining: ${saved.remainingAmount.toInt()}",
                    Toast.LENGTH_SHORT
                ).show()
                loadFees()
            },
            onError = { err ->
                btnSaveFee.isEnabled = true
                Toast.makeText(this, err, Toast.LENGTH_SHORT).show()
            }
        )
    }

    private fun loadFees() {
        val month = etBillingMonth.text.toString().trim()
        if (month.isEmpty()) {
            Toast.makeText(this, "Enter billing month first.", Toast.LENGTH_SHORT).show()
            return
        }

        FeeRepository.fetchFeesByMonth(
            billingMonth = month,
            onResult = { list ->
                feeRecords.clear()
                feeRecords.addAll(list)
                adapter.notifyDataSetChanged()
                tvFeeEmpty.visibility = if (feeRecords.isEmpty()) View.VISIBLE else View.GONE
                rvFeeList.visibility = if (feeRecords.isEmpty()) View.GONE else View.VISIBLE
            },
            onError = { err ->
                Toast.makeText(this, err, Toast.LENGTH_SHORT).show()
            }
        )
    }

    private class FeeAdapter(
        private val items: List<FeeRecord>
    ) : RecyclerView.Adapter<FeeAdapter.FeeViewHolder>() {

        class FeeViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val tvStatus: TextView = view.findViewById(R.id.tvFeeStatus)
            val tvStudentName: TextView = view.findViewById(R.id.tvFeeStudentName)
            val tvAmounts: TextView = view.findViewById(R.id.tvFeeAmounts)
            val tvMeta: TextView = view.findViewById(R.id.tvFeeMeta)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FeeViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_fee_record, parent, false)
            return FeeViewHolder(view)
        }

        override fun onBindViewHolder(holder: FeeViewHolder, position: Int) {
            val item = items[position]
            val statusLabel = FeeStatus.entries
                .firstOrNull { it.name == item.status }?.label ?: item.status

            holder.tvStatus.text = statusLabel.uppercase()
            holder.tvStudentName.text = item.studentName
            holder.tvAmounts.text =
                "Total: ${item.totalFee.toInt()} | Paid: ${item.paidAmount.toInt()} | Remaining: ${item.remainingAmount.toInt()}"
            val notePart = if (item.note.isNotBlank()) " • ${item.note}" else ""
            holder.tvMeta.text = "Month: ${item.billingMonth}$notePart"
        }

        override fun getItemCount(): Int = items.size
    }
}
