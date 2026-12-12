package com.nska.app.ui

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.tabs.TabLayout
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.nska.app.R
import com.nska.app.databinding.ActivityEquipmentDetailsBinding
import com.nska.app.databinding.ItemEquipmentRecordBinding
import com.nska.app.model.EquipmentSaleRecord
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class EquipmentDetailsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEquipmentDetailsBinding
    private val auth by lazy { FirebaseAuth.getInstance() }
    private val firestore by lazy { FirebaseFirestore.getInstance() }

    private val allRecords = mutableListOf<EquipmentSaleRecord>()
    private val shownRecords = mutableListOf<EquipmentSaleRecord>()
    private lateinit var adapter: EquipmentAdapter
    private var showOnlyPendingDues = true

    private fun academyDocRef() = firestore.collection("academies")
        .document(auth.currentUser?.uid ?: "default_academy")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEquipmentDetailsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        adapter = EquipmentAdapter(
            items = shownRecords,
            onEdit = { rec -> showEquipmentDialog(rec) },
            onDelete = { rec -> deleteEquipmentRecord(rec) }
        )
        binding.rvEquipmentRecords.layoutManager = LinearLayoutManager(this)
        binding.rvEquipmentRecords.adapter = adapter

        binding.btnSaleEquipment.setOnClickListener {
            showEquipmentDialog(existing = null)
        }

        binding.tabEquipmentFilter.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                showOnlyPendingDues = (tab?.position == 0)
                applyTabFilter()
            }
            override fun onTabUnselected(tab: TabLayout.Tab?) = Unit
            override fun onTabReselected(tab: TabLayout.Tab?) = Unit
        })

        loadEquipmentRecords()
    }

    private fun loadEquipmentRecords() {
        academyDocRef().collection("equipment_sales")
            .addSnapshotListener { snap, err ->
                if (err != null || snap == null) return@addSnapshotListener
                allRecords.clear()
                for (doc in snap.documents) {
                    val rec = doc.toObject(EquipmentSaleRecord::class.java)?.copy(id = doc.id)
                    if (rec != null) allRecords.add(rec)
                }
                applyTabFilter()
            }
    }

    private fun applyTabFilter() {
        shownRecords.clear()
        for (rec in allRecords) {
            val hasDue = rec.totalAmountPkr > rec.paidAmountPkr
            if (!showOnlyPendingDues || hasDue) {
                shownRecords.add(rec)
            }
        }
        adapter.notifyDataSetChanged()
    }

    private fun showEquipmentDialog(existing: EquipmentSaleRecord?) {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 8)
        }

        val etBuyer = EditText(this).apply {
            hint = "Student / Buyer Name"
            setText(existing?.studentName.orEmpty())
        }
        val etCode = EditText(this).apply {
            hint = "Student ID / Code"
            setText(existing?.studentCode.orEmpty())
        }
        val etItem = EditText(this).apply {
            hint = "Equipment Item (e.g. Gloves, Uniform)"
            setText(existing?.itemName.orEmpty())
        }
        val etTotal = EditText(this).apply {
            hint = "Total Amount (Rs)"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
            setText(if (existing != null && existing.totalAmountPkr > 0) existing.totalAmountPkr.toLong().toString() else "")
        }
        val etPaid = EditText(this).apply {
            hint = "Paid Amount (Rs)"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
            setText(if (existing != null && existing.paidAmountPkr > 0) existing.paidAmountPkr.toLong().toString() else "")
        }

        listOf(etBuyer, etCode, etItem, etTotal, etPaid).forEach { container.addView(it) }

        AlertDialog.Builder(this)
            .setTitle(if (existing == null) "Record Equipment Sale" else "Edit Equipment Record")
            .setView(container)
            .setPositiveButton("Save") { _, _ ->
                val buyer = etBuyer.text.toString().trim()
                val item = etItem.text.toString().trim()
                val total = etTotal.text.toString().trim().toDoubleOrNull() ?: 0.0
                val paid = etPaid.text.toString().trim().toDoubleOrNull() ?: 0.0

                if (buyer.isEmpty() || item.isEmpty() || total <= 0.0) {
                    Toast.makeText(this, "Enter buyer, item and total amount", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                val docRef = if (existing != null && existing.id.isNotEmpty()) {
                    academyDocRef().collection("equipment_sales").document(existing.id)
                } else {
                    academyDocRef().collection("equipment_sales").document()
                }

                val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                val record = (existing ?: EquipmentSaleRecord()).copy(
                    id = docRef.id,
                    studentName = buyer,
                    studentCode = etCode.text.toString().trim(),
                    itemName = item,
                    totalAmountPkr = total,
                    paidAmountPkr = paid,
                    saleDate = existing?.saleDate?.ifBlank { today } ?: today,
                    updatedAt = System.currentTimeMillis()
                )

                docRef.set(record)
                    .addOnSuccessListener {
                        Toast.makeText(this, "Equipment record saved", Toast.LENGTH_SHORT).show()
                    }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun deleteEquipmentRecord(record: EquipmentSaleRecord) {
        if (record.id.isEmpty()) return
        AlertDialog.Builder(this)
            .setTitle("Delete Record")
            .setMessage("Delete ${record.itemName} for ${record.studentName}?")
            .setPositiveButton("Delete") { _, _ ->
                academyDocRef().collection("equipment_sales").document(record.id).delete()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private class EquipmentAdapter(
        private val items: List<EquipmentSaleRecord>,
        private val onEdit: (EquipmentSaleRecord) -> Unit,
        private val onDelete: (EquipmentSaleRecord) -> Unit
    ) : RecyclerView.Adapter<EquipmentAdapter.VH>() {

        class VH(val binding: ItemEquipmentRecordBinding) : RecyclerView.ViewHolder(binding.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val b = ItemEquipmentRecordBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            return VH(b)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val rec = items[position]
            val b = holder.binding
            val ctx = holder.itemView.context
            val nf = NumberFormat.getNumberInstance(Locale.US)

            b.tvEquipBuyer.text = if (rec.studentCode.isNotBlank()) {
                "${rec.studentName} (${rec.studentCode})"
            } else {
                rec.studentName
            }
            b.tvEquipItemName.text = "Item: ${rec.itemName}"
            b.tvEquipTotalPkr.text = "Total: Rs ${nf.format(rec.totalAmountPkr.toLong())}"
            b.tvEquipPaidPkr.text = "Paid: Rs ${nf.format(rec.paidAmountPkr.toLong())}"

            val isPaid = rec.paidAmountPkr >= rec.totalAmountPkr
            if (isPaid) {
                b.tvEquipStatusBadge.text = "PAID"
                b.tvEquipStatusBadge.setTextColor(ctx.getColor(R.color.nska_green_success))
                b.tvEquipStatusBadge.setBackgroundResource(R.drawable.bg_status_green)
            } else {
                b.tvEquipStatusBadge.text = "DUE"
                b.tvEquipStatusBadge.setTextColor(ctx.getColor(R.color.nska_amber_warning))
                b.tvEquipStatusBadge.setBackgroundResource(R.drawable.bg_status_amber)
            }

            b.btnEditEquipment.setOnClickListener { onEdit(rec) }
            b.btnDeleteEquipment.setOnClickListener { onDelete(rec) }
        }

        override fun getItemCount(): Int = items.size
    }
}
