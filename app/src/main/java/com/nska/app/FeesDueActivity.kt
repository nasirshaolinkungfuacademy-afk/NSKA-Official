package com.nska.app.ui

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
import com.nska.app.model.FeeTransaction
import com.nska.app.model.StudentModel
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FeesDueActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFeesDueBinding
    private val auth by lazy { FirebaseAuth.getInstance() }
    private val firestore by lazy { FirebaseFirestore.getInstance() }

    private val dueList = mutableListOf<DueItem>()
    private val studentPhones = mutableMapOf<String, String>()
    private lateinit var adapter: FeesDueAdapter

    data class DueItem(
        val tx: FeeTransaction,
        val phone: String
    )

    private fun academyDocRef() = firestore.collection("academies")
        .document(auth.currentUser?.uid ?: "default_academy")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFeesDueBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        adapter = FeesDueAdapter(
            items = dueList,
            onRemind = { item -> sendWhatsappReminder(item) },
            onCollect = { item -> settleDue(item) }
        )
        binding.rvFeesDue.layoutManager = LinearLayoutManager(this)
        binding.rvFeesDue.adapter = adapter

        loadStudentsAndDues()
    }

    private fun loadStudentsAndDues() {
        academyDocRef().collection("students").get()
            .addOnSuccessListener { sSnap ->
                studentPhones.clear()
                for (doc in sSnap.documents) {
                    val s = doc.toObject(StudentModel::class.java)?.copy(id = doc.id)
                    if (s != null) {
                        studentPhones[s.id] = s.phone
                    }
                }
                loadDueTransactions()
            }
    }

    private fun loadDueTransactions() {
        academyDocRef().collection("fee_transactions")
            .whereGreaterThan("dueAmountPkr", 0.0)
            .addSnapshotListener { snap, err ->
                if (err != null || snap == null) return@addSnapshotListener
                dueList.clear()
                var totalDue = 0.0
                for (doc in snap.documents) {
                    val tx = doc.toObject(FeeTransaction::class.java)?.copy(id = doc.id)
                    if (tx != null && tx.dueAmountPkr > 0.0) {
                        val phone = studentPhones[tx.studentId].orEmpty()
                        dueList.add(DueItem(tx, phone))
                        totalDue += tx.dueAmountPkr
                    }
                }
                val formatted = NumberFormat.getNumberInstance(Locale.US).format(totalDue.toLong())
                binding.tvTotalPendingDues.text = "Rs $formatted"
                adapter.notifyDataSetChanged()
            }
    }

    private fun sendWhatsappReminder(item: DueItem) {
        val amountStr = NumberFormat.getNumberInstance(Locale.US).format(item.tx.dueAmountPkr.toLong())
        val msg = "Assalam-o-Alaikum ${item.tx.studentName} (${item.tx.studentCode}), your pending fee balance is Rs $amountStr for ${item.tx.feeMonth}."
        val cleanPhone = item.phone.replace("+", "").replace(" ", "").replace("-", "")

        val intent = if (cleanPhone.isNotEmpty()) {
            Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$cleanPhone?text=${Uri.encode(msg)}"))
        } else {
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, msg)
            }
        }
        startActivity(Intent.createChooser(intent, "Send Fee Reminder"))
    }

    private fun settleDue(item: DueItem) {
        if (item.tx.id.isEmpty()) return
        val addedPaid = item.tx.amountPkr + item.tx.dueAmountPkr
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

        academyDocRef().collection("fee_transactions").document(item.tx.id)
            .update(
                mapOf(
                    "amountPkr" to addedPaid,
                    "dueAmountPkr" to 0.0,
                    "paidDate" to today
                )
            )
            .addOnSuccessListener {
                Toast.makeText(this, "Fee cleared for ${item.tx.studentName}", Toast.LENGTH_SHORT).show()
            }
    }

    private class FeesDueAdapter(
        private val items: List<DueItem>,
        private val onRemind: (DueItem) -> Unit,
        private val onCollect: (DueItem) -> Unit
    ) : RecyclerView.Adapter<FeesDueAdapter.VH>() {

        class VH(val binding: ItemFeeDueBinding) : RecyclerView.ViewHolder(binding.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val b = ItemFeeDueBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            return VH(b)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val item = items[position]
            val b = holder.binding
            b.tvDueStudentName.text = item.tx.studentName
            val dueFormatted = NumberFormat.getNumberInstance(Locale.US).format(item.tx.dueAmountPkr.toLong())
            b.tvDueAmountPkr.text = "Rs $dueFormatted"
            b.tvDueIdAndPhone.text = listOf(item.tx.studentCode, item.phone)
                .filter { it.isNotBlank() }
                .joinToString(" • ")
            b.tvDueMonths.text = "Due Month: ${item.tx.feeMonth.ifBlank { "-" }}"
            b.btnRemindWhatsapp.setOnClickListener { onRemind(item) }
            b.btnCollectDueNow.setOnClickListener { onCollect(item) }
        }

        override fun getItemCount(): Int = items.size
    }
}
