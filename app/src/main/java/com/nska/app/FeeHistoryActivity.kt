package com.nska.app.ui

import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.nska.app.databinding.ActivityFeeHistoryBinding
import com.nska.app.databinding.ItemFeeHistoryBinding
import com.nska.app.model.FeeTransaction
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.util.Locale

class FeeHistoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFeeHistoryBinding
    private val auth by lazy { FirebaseAuth.getInstance() }
    private val firestore by lazy { FirebaseFirestore.getInstance() }

    private val allTx = mutableListOf<FeeTransaction>()
    private val visibleTx = mutableListOf<FeeTransaction>()
    private lateinit var adapter: FeeHistoryAdapter

    private fun academyDocRef() = firestore.collection("academies")
        .document(auth.currentUser?.uid ?: "default_academy")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFeeHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        adapter = FeeHistoryAdapter(visibleTx) { tx -> exportReceiptPdf(tx) }
        binding.rvFeeHistory.layoutManager = LinearLayoutManager(this)
        binding.rvFeeHistory.adapter = adapter

        binding.etSearchFeeHistory.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filterTransactions()
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })

        loadTransactions()
    }

    private fun loadTransactions() {
        academyDocRef().collection("fee_transactions")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, err ->
                if (err != null || snap == null) return@addSnapshotListener
                allTx.clear()
                var totalCollected = 0.0
                for (doc in snap.documents) {
                    val item = doc.toObject(FeeTransaction::class.java)?.copy(id = doc.id)
                    if (item != null) {
                        allTx.add(item)
                        totalCollected += item.amountPkr
                    }
                }
                binding.tvTotalCollectedAmount.text = formatRs(totalCollected)
                filterTransactions()
            }
    }

    private fun filterTransactions() {
        val q = binding.etSearchFeeHistory.text?.toString()?.trim()?.lowercase(Locale.getDefault()).orEmpty()
        visibleTx.clear()
        for (tx in allTx) {
            if (q.isEmpty() ||
                tx.studentName.lowercase(Locale.getDefault()).contains(q) ||
                tx.studentCode.lowercase(Locale.getDefault()).contains(q) ||
                tx.receiptNo.lowercase(Locale.getDefault()).contains(q)
            ) {
                visibleTx.add(tx)
            }
        }
        adapter.notifyDataSetChanged()
    }

    private fun exportReceiptPdf(tx: FeeTransaction) {
        try {
            val doc = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(420, 600, 1).create()
            val page = doc.startPage(pageInfo)
            val canvas: Canvas = page.canvas

            val bgPaint = Paint().apply { color = Color.parseColor("#121216") }
            val redPaint = Paint().apply { color = Color.parseColor("#D90429") }
            val titlePaint = Paint().apply {
                color = Color.WHITE
                textSize = 20f
                isFakeBoldText = true
            }
            val bodyPaint = Paint().apply {
                color = Color.LTGRAY
                textSize = 14f
            }

            canvas.drawRect(0f, 0f, 420f, 600f, bgPaint)
            canvas.drawRect(0f, 0f, 420f, 70f, redPaint)
            canvas.drawText("FEE RECEIPT • ${tx.receiptNo}", 20f, 42f, titlePaint)

            var y = 115f
            val lines = listOf(
                "Student: ${tx.studentName}",
                "Student ID: ${tx.studentCode}",
                "Branch: ${tx.branchName.ifBlank { "Main" }}",
                "Fee Month: ${tx.feeMonth}",
                "Paid Amount: ${formatRs(tx.amountPkr)}",
                "Remaining Due: ${formatRs(tx.dueAmountPkr)}",
                "Method: ${tx.paymentMethod}",
                "Date: ${tx.paidDate}",
                "Remarks: ${tx.remarks.ifBlank { "-" }}"
            )
            for (line in lines) {
                canvas.drawText(line, 24f, y, bodyPaint)
                y += 38f
            }

            doc.finishPage(page)

            val outDir = File(cacheDir, "receipts").apply { mkdirs() }
            val outFile = File(outDir, "${tx.receiptNo}.pdf")
            FileOutputStream(outFile).use { doc.writeTo(it) }
            doc.close()

            val uri = FileProvider.getUriForFile(
                this,
                "${packageName}.fileprovider",
                outFile
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(shareIntent, "Share Fee Receipt PDF"))
        } catch (e: Exception) {
            Toast.makeText(this, "PDF error: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun formatRs(amount: Double): String {
        val f = NumberFormat.getNumberInstance(Locale.US).format(amount.toLong())
        return "Rs $f"
    }

    private class FeeHistoryAdapter(
        private val items: List<FeeTransaction>,
        private val onPdfClick: (FeeTransaction) -> Unit
    ) : RecyclerView.Adapter<FeeHistoryAdapter.VH>() {

        class VH(val binding: ItemFeeHistoryBinding) : RecyclerView.ViewHolder(binding.root)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val b = ItemFeeHistoryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
            return VH(b)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val tx = items[position]
            val b = holder.binding
            b.tvFeeStudentName.text = tx.studentName
            b.tvFeeIdAndMethod.text = "${tx.studentCode} • ${tx.paymentMethod}"
            b.tvFeeReceiptNo.text = "Receipt: ${tx.receiptNo}"
            val formatted = NumberFormat.getNumberInstance(Locale.US).format(tx.amountPkr.toLong())
            b.tvFeeAmountPkr.text = "Rs $formatted"
            b.tvFeePaidDate.text = tx.paidDate
            b.btnExportFeePdf.setOnClickListener { onPdfClick(tx) }
        }

        override fun getItemCount(): Int = items.size
    }
}
