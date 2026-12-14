package com.nska.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.nska.app.databinding.ActivityFeesDueBinding
import com.nska.app.databinding.ItemFeeDueBinding
import java.text.NumberFormat
import java.util.Locale

data class StudentModel(
    val id: String = "",
    val fullName: String = "",
    val name: String = "",
    val studentCode: String = "",
    val phone: String = "",
    val style: String = "",
    val branchName: String = "",
    val monthlyFee: Double = 0.0,
    val pendingDue: Double = 0.0
) {
    val displayName: String
        get() = fullName.ifBlank { name }
}

data class DueItem(
    val student: StudentModel,
    val dueAmountPkr: Double,
    val dueMonthsLabel: String
)

class FeesDueActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFeesDueBinding
    private val auth by lazy { FirebaseAuth.getInstance() }
    private val firestore by lazy { FirebaseFirestore.getInstance() }

    private var academyId: String = ""
    private var academyName: String = ""

    private val allDueItems = mutableListOf<DueItem>()
    private val visibleDueItems = mutableListOf<DueItem>()
    private lateinit var adapter: FeesDueAdapter

    private fun academyDocRef() = firestore.collection("academies")
        .document(academyId.ifEmpty { "default_academy" })

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFeesDueBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val prefs = getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
        academyId = intent.getStringExtra("EXTRA_USER_UID")
            ?.trim()
            .orEmpty()
            .ifEmpty { intent.getStringExtra("academy_id")?.trim().orEmpty() }
            .ifEmpty { prefs.getString("academy_id", "").orEmpty().trim() }
            .ifEmpty { auth.currentUser?.uid.orEmpty() }

        academyName = intent.getStringExtra("ACADEMY_NAME")
            ?.trim()
            .orEmpty()
            .ifEmpty { prefs.getString("academy_name", "").orEmpty().trim() }

        val backId = resources.getIdentifier("btnBack", "id", packageName)
        if (backId != 0) {
            binding.layoutFeesDueHeader.root.findViewById<View?>(backId)?.setOnClickListener { finish() }
        }

        adapter = FeesDueAdapter(
            items = visibleDueItems,
            onRemindClick = { item -> sendWhatsappReminder(item) },
            onCollectClick = { item -> markDueCollected(item) }
        )
        binding.rvFeesDueList.layoutManager = LinearLayoutManager(this)
        binding.rvFeesDueList.adapter = adapter

        binding.etSearchFeesDue.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filterDueItems()
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })

        binding.btnTriggerFeeReminders.setOnClickListener {
            sendBulkReminderSummary()
        }

        loadDues()
    }

    private fun updateTotalDueHeader(totalDue: Double) {
        val totalId = resources.getIdentifier("tvTotalPendingDues", "id", packageName)
        if (totalId != 0) {
            val tv = binding.layoutFeesDueHeader.root.findViewById<TextView?>(totalId)
            tv?.text = formatPkr(totalDue)
        }
    }

    private fun loadDues() {
        if (academyId.isEmpty()) {
            Toast.makeText(this, "Academy session not found", Toast.LENGTH_SHORT).show()
            updateTotalDueHeader(0.0)
            filterDueItems()
            return
        }

        academyDocRef().collection("students").get()
            .addOnSuccessListener { studentSnap ->
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                val students: List<StudentModel> = studentSnap.documents.mapNotNull { doc ->
                    doc.toObject(StudentModel::class.java)?.copy(id = doc.id)
                }

                academyDocRef().collection("fee_transactions").get()
                    .addOnSuccessListener { txSnap ->
                        if (isFinishing || isDestroyed) return@addOnSuccessListener
                        val transactions: List<FeeTransaction> = txSnap.documents.mapNotNull { doc ->
                            doc.toObject(FeeTransaction::class.java)?.copy(id = doc.id)
                        }

                        allDueItems.clear()
                        var totalDue = 0.0

                        for (student in students) {
                            val studentTx: List<FeeTransaction> = transactions.filter { tx ->
                                tx.studentId == student.id ||
                                    (student.studentCode.isNotBlank() && tx.studentCode == student.studentCode)
                            }
                            val dueAmount: Double = studentTx.sumOf { tx -> tx.dueAmountPkr }

                            if (dueAmount > 0.0) {
                                val months: String = studentTx
                                    .filter { tx -> tx.dueAmountPkr > 0.0 && tx.feeMonth.isNotBlank() }
                                    .map { tx -> tx.feeMonth }
                                    .distinct()
                                    .joinToString(", ")
                                    .ifBlank { "Pending" }

                                allDueItems.add(DueItem(student, dueAmount, months))
                                totalDue += dueAmount
                            }
                        }

                        updateTotalDueHeader(totalDue)
                        filterDueItems()
                    }
                    .addOnFailureListener {
                        if (isFinishing || isDestroyed) return@addOnFailureListener
                        Toast.makeText(this, "Failed to load fee transactions", Toast.LENGTH_SHORT).show()
                    }
            }
            .addOnFailureListener {
                if (isFinishing || isDestroyed) return@addOnFailureListener
                Toast.makeText(this, "Failed to load students", Toast.LENGTH_SHORT).show()
            }
    }

    private fun filterDueItems() {
        val q = binding.etSearchFeesDue.text?.toString()?.trim()?.lowercase(Locale.US).orEmpty()
        visibleDueItems.clear()
        for (item in allDueItems) {
            val studentName = item.student.displayName
            if (q.isEmpty() ||
                studentName.lowercase(Locale.US).contains(q) ||
                item.student.studentCode.lowercase(Locale.US).contains(q) ||
                item.student.phone.lowercase(Locale.US).contains(q) ||
                item.dueMonthsLabel.lowercase(Locale.US).contains(q)
            ) {
                visibleDueItems.add(item)
            }
        }
        binding.tvFeesDueEmpty.visibility = if (visibleDueItems.isEmpty()) View.VISIBLE else View.GONE
        adapter.notifyDataSetChanged()
    }

    private fun sendBulkReminderSummary() {
        if (visibleDueItems.isEmpty()) {
            Toast.makeText(this, "No pending dues to remind", Toast.LENGTH_SHORT).show()
            return
        }
        val header = if (academyName.isNotBlank()) {
            "$academyName Fee Due Reminders:\n\n"
        } else {
            "Fee Due Reminders:\n\n"
        }
        val sb = StringBuilder(header)
        for (item in visibleDueItems) {
            val code = item.student.studentCode.ifBlank { item.student.id }
            val studentName = item.student.displayName.ifBlank { "Warrior" }
            sb.append("• $studentName ($code): ${formatPkr(item.dueAmountPkr)} [${item.dueMonthsLabel}]\n")
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, sb.toString().trim())
        }
        startActivity(Intent.createChooser(intent, "Share Fee Reminders"))
    }

    private fun sendWhatsappReminder(item: DueItem) {
        val rawPhone = item.student.phone.replace(Regex("[^0-9]"), "")
        if (rawPhone.isBlank()) {
            Toast.makeText(this, "Student phone number not found", Toast.LENGTH_SHORT).show()
            return
        }
        val normalizedPhone = when {
            rawPhone.startsWith("92") -> rawPhone
            rawPhone.startsWith("0") -> "92${rawPhone.drop(1)}"
            else -> "92$rawPhone"
        }
        val code = item.student.studentCode.ifBlank { item.student.id }
        val studentName = item.student.displayName.ifBlank { "Warrior" }
        val message = "Assalam-o-Alaikum, fee reminder for $studentName ($code) - Pending Due: ${formatPkr(item.dueAmountPkr)} (${item.dueMonthsLabel})."
        val intent = Intent(Intent.ACTION_VIEW).apply {
            data = Uri.parse("https://wa.me/$normalizedPhone?text=${Uri.encode(message)}")
        }
        startActivity(intent)
    }

    private fun markDueCollected(item: DueItem) {
        if (academyId.isEmpty() || item.student.id.isEmpty()) return
        academyDocRef().collection("fee_transactions")
            .whereEqualTo("studentId", item.student.id)
            .get()
            .addOnSuccessListener { snap ->
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                val batch = firestore.batch()
                var hasUpdates = false
                for (doc in snap.documents) {
                    val currentDue = doc.getDouble("dueAmountPkr") ?: 0.0
                    if (currentDue > 0.0) {
                        val currentPaid = doc.getDouble("amountPkr") ?: 0.0
                        batch.update(
                            doc.reference,
                            mapOf<String, Any>(
                                "amountPkr" to (currentPaid + currentDue),
                                "dueAmountPkr" to 0.0
                            )
                        )
                        hasUpdates = true
                    }
                }
                if (!hasUpdates) {
                    Toast.makeText(this, "No pending due found on records", Toast.LENGTH_SHORT).show()
                    return@addOnSuccessListener
                }
                batch.commit()
                    .addOnSuccessListener {
                        if (isFinishing || isDestroyed) return@addOnSuccessListener
                        Toast.makeText(this, "Due marked as collected", Toast.LENGTH_SHORT).show()
                        loadDues()
                    }
                    .addOnFailureListener { e ->
                        if (isFinishing || isDestroyed) return@addOnFailureListener
                        Toast.makeText(this, "Update failed: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
            }
            .addOnFailureListener { e ->
                if (isFinishing || isDestroyed) return@addOnFailureListener
                Toast.makeText(this, "Update failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun formatPkr(amount: Double): String {
        val f = NumberFormat.getNumberInstance(Locale.US).format(amount.toLong())
        return "PKR $f"
    }

    private class FeesDueAdapter(
        private val items: List<DueItem>,
        private val onRemindClick: (DueItem) -> Unit,
        private val onCollectClick: (DueItem) -> Unit
    ) : RecyclerView.Adapter<FeesDueAdapter.VH>() {

        class VH(val binding: ItemFeeDueBinding) : RecyclerView.ViewHolder(binding.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val b = ItemFeeDueBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            return VH(b)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val item = items[position]
            val b = holder.binding
            val formatted = NumberFormat.getNumberInstance(Locale.US).format(item.dueAmountPkr.toLong())
            val codeText = item.student.studentCode.ifBlank { item.student.id }

            b.tvFeeDueStudentName.text = item.student.displayName.ifBlank { "Warrior" }
            b.tvFeeDueIdAndMonth.text = "ID: $codeText • DUE: ${item.dueMonthsLabel}"
            b.tvFeeDueStatus.text = "STATUS: OVERDUE / PENDING"
            b.tvFeeDueAmountBadge.text = "DUE: PKR $formatted"

            b.cardFeeDueRoot.setOnClickListener { onRemindClick(item) }
            b.cardFeeDueRoot.setOnLongClickListener {
                onCollectClick(item)
                true
            }
        }

        override fun getItemCount(): Int = items.size
    }
}
