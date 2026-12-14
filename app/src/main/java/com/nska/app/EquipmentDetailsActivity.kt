package com.nska.app.ui

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.os.Bundle
import android.text.InputType
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.tabs.TabLayout
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class EquipmentSaleRecord(
    val id: String = "",
    val studentName: String = "",
    val studentCode: String = "",
    val itemName: String = "",
    val totalAmountPkr: Double = 0.0,
    val paidAmountPkr: Double = 0.0,
    val saleDate: String = "",
    val updatedAt: Long = 0L
)

class EquipmentDetailsActivity : AppCompatActivity() {

    private val auth by lazy { FirebaseAuth.getInstance() }
    private val firestore by lazy { FirebaseFirestore.getInstance() }

    private var academyId: String = ""

    private val allRecords = mutableListOf<EquipmentSaleRecord>()
    private val shownRecords = mutableListOf<EquipmentSaleRecord>()
    private lateinit var adapter: EquipmentAdapter
    private var showOnlyPendingDues = true

    private fun academyDocRef() = firestore.collection("academies")
        .document(academyId.ifEmpty { "default_academy" })

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layoutId = resources.getIdentifier("activity_equipment_details", "layout", packageName)
        if (layoutId == 0) {
            Toast.makeText(this, "Equipment details layout not found.", Toast.LENGTH_LONG).show()
            finish()
            return
        }
        setContentView(layoutId)

        val prefs = getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
        academyId = intent.getStringExtra("EXTRA_USER_UID")
            ?.trim()
            .orEmpty()
            .ifEmpty { intent.getStringExtra("academy_id")?.trim().orEmpty() }
            .ifEmpty { prefs.getString("academy_id", "").orEmpty().trim() }
            .ifEmpty { auth.currentUser?.uid.orEmpty() }

        findViewByName("btnBack")?.setOnClickListener { finish() }

        adapter = EquipmentAdapter(
            items = shownRecords,
            onEdit = { rec -> showEquipmentDialog(rec) },
            onDelete = { rec -> deleteEquipmentRecord(rec) }
        )

        val rvEquipmentRecords = findViewByName("rvEquipmentRecords") as? RecyclerView
        rvEquipmentRecords?.layoutManager = LinearLayoutManager(this)
        rvEquipmentRecords?.adapter = adapter

        findViewByName("btnSaleEquipment")?.setOnClickListener {
            showEquipmentDialog(existing = null)
        }

        val tabEquipmentFilter = findViewByName("tabEquipmentFilter") as? TabLayout
        tabEquipmentFilter?.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                showOnlyPendingDues = (tab?.position == 0)
                applyTabFilter()
            }
            override fun onTabUnselected(tab: TabLayout.Tab?) = Unit
            override fun onTabReselected(tab: TabLayout.Tab?) = Unit
        })

        loadEquipmentRecords()
    }

    private fun findViewByName(name: String): View? {
        val id = resources.getIdentifier(name, "id", packageName)
        return if (id != 0) findViewById(id) else null
    }

    private fun loadEquipmentRecords() {
        if (academyId.isEmpty()) {
            Toast.makeText(this, "Academy session not found", Toast.LENGTH_SHORT).show()
            applyTabFilter()
            return
        }

        academyDocRef().collection("equipment_sales")
            .addSnapshotListener { snap, err ->
                if (err != null || snap == null || isFinishing || isDestroyed) return@addSnapshotListener
                allRecords.clear()
                for (doc in snap.documents) {
                    val rec = doc.toObject(EquipmentSaleRecord::class.java)?.copy(id = doc.id)
                    if (rec != null) allRecords.add(rec)
                }
                allRecords.sortByDescending { it.updatedAt }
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

        val emptyView = (findViewByName("tvEquipmentEmpty") ?: findViewByName("tvNoEquipmentRecords")) as? TextView
        emptyView?.visibility = if (shownRecords.isEmpty()) View.VISIBLE else View.GONE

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
            hint = "Total Amount (PKR)"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            setText(if (existing != null && existing.totalAmountPkr > 0) existing.totalAmountPkr.toLong().toString() else "")
        }
        val etPaid = EditText(this).apply {
            hint = "Paid Amount (PKR)"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            setText(if (existing != null && existing.paidAmountPkr > 0) existing.paidAmountPkr.toLong().toString() else "")
        }

        listOf(etBuyer, etCode, etItem, etTotal, etPaid).forEach { container.addView(it) }

        AlertDialog.Builder(this)
            .setTitle(if (existing == null) "Record Equipment Sale" else "Edit Equipment Record")
            .setView(container)
            .setPositiveButton("Save") { _, _ ->
                if (academyId.isEmpty()) {
                    Toast.makeText(this, "Academy session not found", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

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
                        if (isFinishing || isDestroyed) return@addOnSuccessListener
                        Toast.makeText(this, "Equipment record saved", Toast.LENGTH_SHORT).show()
                    }
                    .addOnFailureListener { e ->
                        if (isFinishing || isDestroyed) return@addOnFailureListener
                        Toast.makeText(this, "Save failed: ${e.message}", Toast.LENGTH_LONG).show()
                    }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun deleteEquipmentRecord(record: EquipmentSaleRecord) {
        if (record.id.isEmpty() || academyId.isEmpty()) return
        AlertDialog.Builder(this)
            .setTitle("Delete Record")
            .setMessage("Delete ${record.itemName} for ${record.studentName}?")
            .setPositiveButton("Delete") { _, _ ->
                academyDocRef().collection("equipment_sales").document(record.id).delete()
                    .addOnFailureListener { e ->
                        if (isFinishing || isDestroyed) return@addOnFailureListener
                        Toast.makeText(this, "Delete failed: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private class EquipmentAdapter(
        private val items: List<EquipmentSaleRecord>,
        private val onEdit: (EquipmentSaleRecord) -> Unit,
        private val onDelete: (EquipmentSaleRecord) -> Unit
    ) : RecyclerView.Adapter<EquipmentAdapter.VH>() {

        class VH(itemView: View) : RecyclerView.ViewHolder(itemView) {
            private fun findId(name: String): Int {
                return itemView.resources.getIdentifier(name, "id", itemView.context.packageName)
            }

            val tvEquipBuyer: TextView? = itemView.findViewById(findId("tvEquipBuyer"))
            val tvEquipItemName: TextView? = itemView.findViewById(findId("tvEquipItemName"))
            val tvEquipTotalPkr: TextView? = itemView.findViewById(findId("tvEquipTotalPkr"))
            val tvEquipPaidPkr: TextView? = itemView.findViewById(findId("tvEquipPaidPkr"))
            val tvEquipStatusBadge: TextView? = itemView.findViewById(findId("tvEquipStatusBadge"))
            val btnEditEquipment: View? = itemView.findViewById(findId("btnEditEquipment"))
            val btnDeleteEquipment: View? = itemView.findViewById(findId("btnDeleteEquipment"))
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val context = parent.context
            val layoutRes = context.resources.getIdentifier(
                "item_equipment_record",
                "layout",
                context.packageName
            )
            val resolvedLayout = if (layoutRes != 0) layoutRes else android.R.layout.simple_list_item_2
            val view = LayoutInflater.from(context).inflate(resolvedLayout, parent, false)
            return VH(view)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val rec = items[position]
            val ctx = holder.itemView.context
            val nf = NumberFormat.getNumberInstance(Locale.US)

            holder.tvEquipBuyer?.text = if (rec.studentCode.isNotBlank()) {
                "${rec.studentName} (${rec.studentCode})"
            } else {
                rec.studentName
            }
            holder.tvEquipItemName?.text = "Item: ${rec.itemName}"
            holder.tvEquipTotalPkr?.text = "Total: PKR ${nf.format(rec.totalAmountPkr.toLong())}"

            val due = (rec.totalAmountPkr - rec.paidAmountPkr).coerceAtLeast(0.0)
            val paidText = "Paid: PKR ${nf.format(rec.paidAmountPkr.toLong())}"
            holder.tvEquipPaidPkr?.text = if (due > 0.0) {
                "$paidText • Due: PKR ${nf.format(due.toLong())}"
            } else {
                paidText
            }

            val isPaid = rec.paidAmountPkr >= rec.totalAmountPkr
            val badge = holder.tvEquipStatusBadge
            if (badge != null) {
                if (isPaid) {
                    badge.text = "PAID"
                    val greenRes = ctx.resources.getIdentifier("nska_green_success", "color", ctx.packageName)
                    badge.setTextColor(if (greenRes != 0) ctx.getColor(greenRes) else Color.parseColor("#2E7D32"))
                    val greenBg = ctx.resources.getIdentifier("bg_status_green", "drawable", ctx.packageName)
                    if (greenBg != 0) badge.setBackgroundResource(greenBg)
                } else {
                    badge.text = "DUE"
                    val amberRes = ctx.resources.getIdentifier("nska_amber_warning", "color", ctx.packageName)
                    badge.setTextColor(if (amberRes != 0) ctx.getColor(amberRes) else Color.parseColor("#EF6C00"))
                    val amberBg = ctx.resources.getIdentifier("bg_status_amber", "drawable", ctx.packageName)
                    if (amberBg != 0) badge.setBackgroundResource(amberBg)
                }
            }

            holder.btnEditEquipment?.setOnClickListener { onEdit(rec) }
            holder.btnDeleteEquipment?.setOnClickListener { onDelete(rec) }
        }

        override fun getItemCount(): Int = items.size
    }
}
