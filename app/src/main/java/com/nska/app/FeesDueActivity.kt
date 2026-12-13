package com.nska.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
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

data class DueItem(
    val student: StudentModel,
    val dueAmountPkr: Double,
    val dueMonthsLabel: String
)

class FeesDueActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFeesDueBinding
    private val auth by lazy { FirebaseAuth.getInstance() }
    private val firestore by lazy { FirebaseFirestore.getInstance() }

    private val dueItems = mutableListOf<DueItem>()
    private lateinit var adapter: FeesDueAdapter

    private fun academyDocRef() = firestore.collection("academies")
        .document(auth.currentUser?.uid ?: "default_academy")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFeesDueBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        adapter = FeesDueAdapter(
            items = dueItems,
            onRemindClick = { item -> sendWhatsappReminder(item) },
            onCollectClick = { item -> markDueCollected(item) }
        )
        binding.rvFeesDue.layoutManager = LinearLayoutManager(this)
        binding.rvFeesDue.adapter = adapter

        loadDues()
    }

    private fun loadDues() {
        academyDocRef().collection("students").get()
            .addOnSuccessListener { studentSnap ->
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                val students = studentSnap.documents.mapNotNull { doc ->
                    doc.toObject(StudentModel::class.java)?.copy(id = doc.id)
                }

                academyDocRef().collection("fee_transactions").get()
                    .addOnSuccessListener { txSnap ->
                        if (isFinishing || isDestroyed) return@addOnSuccessListener
                        val transactions = txSnap.documents.mapNotNull { doc ->
                            doc.toObject(FeeTransaction::class.java)?.copy(id = doc.id)
                        }

                        dueItems.clear()
                        var totalDue = 0.0

                        for (student in students) {
                            val studentTx = transactions.filter {
                                it.studentId == student.id ||
                                    (student.studentCode.isNotBlank() && it.studentCode == student.studentCode)
                            }
                            val explicitDue = studentTx.sumOf { it.dueAmountPkr }
                            val dueAmount = if (explicitDue > 0.0) explicitDue else 0.0

                            if (dueAmount > 0.0) {
                                val months = studentTx
                                    .filter { it.dueAmountPkr > 0.0 && it.feeMonth.isNotBlank() }
                                    .map { it.feeMonth }
                                    .distinct()
                                    .joinToString(", ")
                                    .ifBlank { "Pending" }

                                dueItems.add(DueItem(student, dueAmount, months))
                                totalDue += dueAmount
                            }
                        }

                        binding.tvTotalPendingDues.text = formatRs(totalDue)
                        adapter.notifyDataSetChanged()
                    }
                    .addOnFailureListener {
                        Toast.makeText(this, "Failed to load fee transactions", Toast.LENGTH_SHORT).show()
                    }
            }
            .addOnFailureListener {
                Toast.makeText(this, "Failed to load students", Toast.LENGTH_SHORT).show()
            }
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
        val message = "Assalam-o-Alaikum, fee reminder for ${item.student.fullName} (${item.student.studentCode}) - Pending Due: ${formatRs(item.dueAmountPkr)} (${item.dueMonthsLabel})."
        val intent = Intent(Intent.ACTION_VIEW).apply {
            data = Uri.parse("https://wa.me/$normalizedPhone?text=${Uri.encode(message)}")
        }
        startActivity(intent)
    }

    private fun markDueCollected(item: DueItem) {
        academyDocRef().collection("fee_transactions")
            .whereEqualTo("studentId", item.student.id)
            .get()
            .addOnSuccessListener { snap ->
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                for (doc in snap.documents) {
                    val currentDue = doc.getDouble("dueAmountPkr") ?: 0.0
                    if (currentDue > 0.0) {
                        val currentPaid = doc.getDouble("amountPkr") ?: 0.0
                        doc.reference.update(
                            mapOf<String, Any>(
                                "amountPkr" to (currentPaid + currentDue),
                                "dueAmountPkr" to 0.0
                            )
                        )
                    }
                }
                Toast.makeText(this, "Due marked as collected", Toast.LENGTH_SHORT).show()
                loadDues()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Update failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun formatRs(amount: Double): String {
        val f = NumberFormat.getNumberInstance(Locale.US).format(amount.toLong())
        return "Rs $f"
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
            b.tvDueStudentName.text = item.student.fullName
            val formatted = NumberFormat.getNumberInstance(Locale.US).format(item.dueAmountPkr.toLong())
            b.tvDueAmountPkr.text = "Rs $formatted"
            b.tvDueIdAndPhone.text = "${item.student.studentCode} • ${item.student.phone.ifBlank { "No Phone" }}"
            b.tvDueMonths.text = "Months: ${item.dueMonthsLabel}"
            b.btnRemindWhatsapp.setOnClickListener { onRemindClick(item) }
            b.btnCollectDueNow.setOnClickListener { onCollectClick(item) }
        }

        override fun getItemCount(): Int = items.size
    }
}
