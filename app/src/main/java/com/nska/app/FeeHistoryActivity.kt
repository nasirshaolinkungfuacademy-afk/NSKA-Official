package com.nska.app

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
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
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.util.Locale

data class FeeTransaction(
    val id: String = "",
    val receiptId: String = "",
    val receiptNo: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val studentCode: String = "",
    val branchName: String = "",
    val style: String = "",
    val feeMonth: String = "",
    val amountPaid: Double = 0.0,
    val amountPkr: Double = 0.0,
    val dueAmountPkr: Double = 0.0,
    val remainingDue: Double = 0.0,
    val advanceCredit: Double = 0.0,
    val currencyCode: String = "PKR",
    val paymentMethod: String = "Cash",
    val remarks: String = "",
    val paidDate: String = "",
    val date: String = "",
    val timestamp: Long = 0L,
    val createdAt: Long = 0L
) {
    val effectiveReceiptNo: String
        get() = receiptNo.ifBlank { receiptId }

    val effectiveAmount: Double
        get() = if (amountPkr > 0.0) amountPkr else amountPaid

    val effectiveDue: Double
        get() = if (dueAmountPkr > 0.0) dueAmountPkr else remainingDue

    val effectiveDate: String
        get() = paidDate.ifBlank { date }
}

class FeeHistoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFeeHistoryBinding
    private val auth by lazy { FirebaseAuth.getInstance() }
    private val firestore by lazy { FirebaseFirestore.getInstance() }

    private var academyId: String = ""
    private var academyName: String = ""

    private val allTx = mutableListOf<FeeTransaction>()
    private val visibleTx = mutableListOf<FeeTransaction>()
    private lateinit var adapter: FeeHistoryAdapter

    private fun academyDocRef() = firestore.collection("academies")
        .document(academyId.ifEmpty { "default_academy" })

    private fun findViewByName(idName: String): View? {
        val id = resources.getIdentifier(idName, "id", packageName)
        return if (id != 0) findViewById(id) else null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFeeHistoryBinding.inflate(layoutInflater)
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
        if (academyId.isEmpty()) {
            Toast.makeText(this, "Academy session not found", Toast.LENGTH_SHORT).show()
            binding.tvTotalCollectedAmount.text = formatPkr(0.0)
            filterTransactions()
            return
        }

        academyDocRef().collection("fee_transactions")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, err ->
                if (err != null || snap == null || isFinishing || isDestroyed) return@addSnapshotListener
                allTx.clear()
                var totalCollected = 0.0
                for (doc in snap.documents) {
                    val item = doc.toObject(FeeTransaction::class.java)?.copy(id = doc.id)
                    if (item != null) {
                        allTx.add(item)
                        totalCollected += item.effectiveAmount
                    }
                }
                binding.tvTotalCollectedAmount.text = formatPkr(totalCollected)
                filterTransactions()
            }
    }

    private fun filterTransactions() {
        val q = binding.etSearchFeeHistory.text?.toString()?.trim()?.lowercase(Locale.US).orEmpty()
        visibleTx.clear()
        for (tx in allTx) {
            val receiptLabel = tx.effectiveReceiptNo
            if (q.isEmpty() ||
                tx.studentName.lowercase(Locale.US).contains(q) ||
                tx.studentCode.lowercase(Locale.US).contains(q) ||
                receiptLabel.lowercase(Locale.US).contains(q) ||
                tx.paymentMethod.lowercase(Locale.US).contains(q)
            ) {
                visibleTx.add(tx)
            }
        }

        val emptyView = (findViewByName("tvEmptyFeeHistory") ?: findViewByName("tvFeeHistoryEmpty")) as? TextView
        emptyView?.visibility = if (visibleTx.isEmpty()) View.VISIBLE else View.GONE

        adapter.notifyDataSetChanged()
    }

    private fun exportReceiptPdf(tx: FeeTransaction) {
        try {
            val doc = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(420, 620, 1).create()
            val page = doc.startPage(pageInfo)
            val canvas: Canvas = page.canvas

            val bgPaint = Paint().apply { color = Color.parseColor("#121216") }
            val redPaint = Paint().apply { color = Color.parseColor("#D90429") }
            val titlePaint = Paint().apply {
                color = Color.WHITE
                textSize = 18f
                isFakeBoldText = true
            }
            val bodyPaint = Paint().apply {
                color = Color.LTGRAY
                textSize = 14f
            }

            canvas.drawRect(0f, 0f, 420f, 620f, bgPaint)
            canvas.drawRect(0f, 0f, 420f, 70f, redPaint)
            val receiptNoStr = tx.effectiveReceiptNo
            val headerLabel = if (academyName.isNotBlank()) {
                "$academyName • $receiptNoStr"
            } else {
                "FEE RECEIPT • $receiptNoStr"
            }
            canvas.drawText(headerLabel, 20f, 42f, titlePaint)

            var y = 115f
            val lines = listOf(
                "Receipt No: ${receiptNoStr.ifBlank { "-" }}",
                "Warrior: ${tx.studentName.ifBlank { "Warrior" }}",
                "Warrior ID: ${tx.studentCode.ifBlank { "-" }}",
                "Branch: ${tx.branchName.ifBlank { "Main" }}",
                "Fee Month: ${tx.feeMonth.ifBlank { "-" }}",
                "Paid Amount: ${formatPkr(tx.effectiveAmount)}",
                "Remaining Due: ${formatPkr(tx.effectiveDue)}",
                "Method: ${tx.paymentMethod.ifBlank { "Cash" }}",
                "Date: ${tx.effectiveDate.ifBlank { "-" }}",
                "Remarks: ${tx.remarks.ifBlank { "-" }}"
            )
            for (line in lines) {
                canvas.drawText(line, 24f, y, bodyPaint)
                y += 38f
            }

            doc.finishPage(page)

            val safeReceipt = receiptNoStr.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "receipt" }
            val outDir = File(cacheDir, "receipts").apply { mkdirs() }
            val outFile = File(outDir, "$safeReceipt.pdf")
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
                putExtra(Intent.EXTRA_SUBJECT, "Fee Receipt - $receiptNoStr")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(shareIntent, "Share Fee Receipt PDF"))
        } catch (e: Exception) {
            Toast.makeText(this, "PDF export failed: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun formatPkr(amount: Double): String {
        val f = NumberFormat.getNumberInstance(Locale.US).format(amount.toLong())
        return "PKR $f"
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
            b.tvFeeStudentName.text = tx.studentName.ifBlank { "Warrior" }
            b.tvFeeIdAndMethod.text = "${tx.studentCode} • ${tx.paymentMethod}"
            b.tvFeeReceiptNo.text = "Receipt: ${tx.effectiveReceiptNo}"
            val formatted = NumberFormat.getNumberInstance(Locale.US).format(tx.effectiveAmount.toLong())
            b.tvFeeAmountPkr.text = "PKR $formatted"
            b.tvFeePaidDate.text = tx.effectiveDate
            b.btnExportFeePdf.setOnClickListener { onPdfClick(tx) }
        }

        override fun getItemCount(): Int = items.size
    }
}
