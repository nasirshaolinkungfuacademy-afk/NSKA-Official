package com.nska.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.nska.app.databinding.ActivityFeeCollectionBinding
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class FeeStudentOption(
    val id: String,
    val name: String,
    val studentCode: String,
    val style: String,
    val monthlyFee: Double,
    val pendingDue: Double,
    val currencyCode: String
) {
    val displayLabel: String
        get() = "$name ($studentCode)"
}

class FeeCollectionActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFeeCollectionBinding
    private val firestore by lazy { FirebaseFirestore.getInstance() }
    private val auth by lazy { FirebaseAuth.getInstance() }

    private var academyId: String = ""
    private val students = mutableListOf<FeeStudentOption>()
    private var selectedStudent: FeeStudentOption? = null

    private val allCurrencies: List<CurrencyOption> by lazy {
        CurrencyManager.getAllWorldCurrencies()
    }
    private var selectedCurrencyCode: String = "PKR"

    private val feeMonths: List<String> by lazy {
        val fmt = SimpleDateFormat("MMM yyyy", Locale.US)
        val cal = Calendar.getInstance()
        cal.add(Calendar.MONTH, -1)
        val months = mutableListOf<String>()
        repeat(5) {
            months.add(fmt.format(cal.time))
            cal.add(Calendar.MONTH, 1)
        }
        months.distinct()
    }
    private var selectedFeeMonth: String = ""

    private val paymentMethods = listOf(
        "Cash",
        "JazzCash",
        "EasyPaisa",
        "Bank Transfer",
        "Online Payment",
        "UPI",
        "Other"
    )
    private var selectedPaymentMethod: String = "Cash"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFeeCollectionBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val prefs = getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
        academyId = intent.getStringExtra("EXTRA_USER_UID")
            ?.trim()
            .orEmpty()
            .ifEmpty { intent.getStringExtra("academy_id")?.trim().orEmpty() }
            .ifEmpty { prefs.getString("academy_id", "").orEmpty().trim() }
            .ifEmpty { auth.currentUser?.uid.orEmpty() }

        selectedCurrencyCode = CurrencyManager.getDefaultCurrencyCode(this)
        selectedFeeMonth = feeMonths.getOrElse(1) { feeMonths.first() }

        binding.btnBack.setOnClickListener { finish() }

        setupCurrencyPicker()
        setupFeeMonthSpinner()
        setupPaymentMethodSpinner()
        setupSearchWatcher()
        setupAmountWatcher()
        setupCollectAction()
        loadStudentsForFee()
    }

    private fun setupCurrencyPicker() {
        updateCurrencyBadge()
        binding.cardCurrencyPicker.setOnClickListener {
            showWorldCurrencySearchDialog()
        }
    }

    private fun updateCurrencyBadge() {
        val match = allCurrencies.find { it.code == selectedCurrencyCode }
        binding.tvSelectedCurrency.text = if (match != null) {
            "${match.code} (${match.symbol})"
        } else {
            selectedCurrencyCode
        }
        refreshStudentCardsAndPreview()
    }

    private fun showWorldCurrencySearchDialog() {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 24, 32, 8)
        }

        val searchInput = EditText(this).apply {
            hint = "Search any world currency (PKR, USD, AED, SAR...)"
            setTextColor(0xFFFFFFFF.toInt())
            setHintTextColor(0xFF8E8E98.toInt())
            maxLines = 1
        }

        val listView = ListView(this)
        val filtered = allCurrencies.toMutableList()
        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_list_item_1,
            filtered.map { it.label }
        )
        listView.adapter = adapter

        container.addView(searchInput)
        container.addView(listView)

        val dialog = AlertDialog.Builder(this)
            .setTitle("Select World Currency (${allCurrencies.size})")
            .setView(container)
            .setNegativeButton("Close", null)
            .create()

        searchInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val q = s?.toString()?.trim()?.lowercase(Locale.US).orEmpty()
                filtered.clear()
                if (q.isEmpty()) {
                    filtered.addAll(allCurrencies)
                } else {
                    filtered.addAll(
                        allCurrencies.filter {
                            it.code.lowercase(Locale.US).contains(q) ||
                                it.displayName.lowercase(Locale.US).contains(q) ||
                                it.symbol.lowercase(Locale.US).contains(q)
                        }
                    )
                }
                adapter.clear()
                adapter.addAll(filtered.map { it.label })
                adapter.notifyDataSetChanged()
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })

        listView.setOnItemClickListener { _, _, position, _ ->
            if (position in filtered.indices) {
                val chosen = filtered[position]
                selectedCurrencyCode = chosen.code
                CurrencyManager.setDefaultCurrencyCode(this, chosen.code)
                updateCurrencyBadge()
                dialog.dismiss()
            }
        }

        dialog.show()
    }

    private fun setupFeeMonthSpinner() {
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, feeMonths).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        binding.spFeeMonth.adapter = adapter
        val defaultIndex = feeMonths.indexOf(selectedFeeMonth).coerceAtLeast(0)
        binding.spFeeMonth.setSelection(defaultIndex)
        binding.spFeeMonth.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                selectedFeeMonth = feeMonths[position]
            }

            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }
    }

    private fun setupPaymentMethodSpinner() {
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, paymentMethods).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        binding.spPaymentMethod.adapter = adapter
        binding.spPaymentMethod.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                selectedPaymentMethod = paymentMethods[position]
            }

            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }
    }

    private fun setupSearchWatcher() {
        binding.actvSearchStudent.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val currentText = s?.toString()?.trim().orEmpty()
                val currentSelected = selectedStudent
                if (currentSelected != null && !currentSelected.displayLabel.equals(currentText, ignoreCase = true)) {
                    selectedStudent = null
                    binding.cardStudentSummary.visibility = View.GONE
                    binding.tvBalancePreview.visibility = View.GONE
                }
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })
    }

    private fun setupAmountWatcher() {
        binding.etPaymentAmount.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                refreshBalancePreview()
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })
    }

    private fun loadStudentsForFee() {
        if (academyId.isEmpty()) {
            Toast.makeText(this, "Academy session not found", Toast.LENGTH_SHORT).show()
            return
        }
        val defaultCurr = CurrencyManager.getDefaultCurrencyCode(this)

        firestore.collection("academies")
            .document(academyId)
            .collection("students")
            .get()
            .addOnSuccessListener { snap ->
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                students.clear()
                for (doc in snap.documents) {
                    val name = doc.getString("name")
                        ?: doc.getString("fullName")
                        ?: doc.getString("studentName")
                        ?: "Warrior"
                    val code = doc.getString("studentCode")
                        ?: doc.getString("rollNumber")
                        ?: doc.getString("id")
                        ?: doc.id.take(10).uppercase(Locale.US)
                    val style = doc.getString("style")
                        ?: doc.getString("martialArtStyle")
                        ?: "Martial Arts"
                    val fee = doc.getDouble("monthlyFeePkr")
                        ?: doc.getDouble("feeAmount")
                        ?: doc.getDouble("fee")
                        ?: doc.getLong("monthlyFeePkr")?.toDouble()
                        ?: doc.getLong("feeAmount")?.toDouble()
                        ?: doc.getLong("fee")?.toDouble()
                        ?: 0.0
                    val due = doc.getDouble("pendingDue")
                        ?: doc.getDouble("dueAmountPkr")
                        ?: doc.getLong("pendingDue")?.toDouble()
                        ?: doc.getLong("dueAmountPkr")?.toDouble()
                        ?: fee
                    val curr = doc.getString("currencyCode")
                        ?: doc.getString("currency")
                        ?: defaultCurr

                    students.add(
                        FeeStudentOption(
                            id = doc.id,
                            name = name.trim(),
                            studentCode = code.trim(),
                            style = style.trim(),
                            monthlyFee = fee,
                            pendingDue = due,
                            currencyCode = curr.trim().ifEmpty { defaultCurr }
                        )
                    )
                }
                bindStudentAutocomplete()
            }
            .addOnFailureListener { e ->
                if (isFinishing || isDestroyed) return@addOnFailureListener
                Toast.makeText(this, "Failed to load students: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun bindStudentAutocomplete() {
        val suggestions = students.map { it.displayLabel }
        val adapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, suggestions)
        binding.actvSearchStudent.setAdapter(adapter)

        binding.actvSearchStudent.setOnItemClickListener { _, _, position, _ ->
            val pickedLabel = adapter.getItem(position).orEmpty()
            val matched = students.find { it.displayLabel == pickedLabel }
            if (matched != null) {
                selectedStudent = matched
                val suggestedAmount = if (matched.pendingDue > 0.0) matched.pendingDue else matched.monthlyFee
                if (suggestedAmount > 0.0) {
                    val cleanVal = if (suggestedAmount % 1.0 == 0.0) {
                        suggestedAmount.toLong().toString()
                    } else {
                        suggestedAmount.toString()
                    }
                    binding.etPaymentAmount.setText(cleanVal)
                }
                if (allCurrencies.any { it.code == matched.currencyCode }) {
                    selectedCurrencyCode = matched.currencyCode
                    updateCurrencyBadge()
                }
                refreshStudentCardsAndPreview()
            }
        }
    }

    private fun refreshStudentCardsAndPreview() {
        val student = selectedStudent
        if (student == null) {
            binding.cardStudentSummary.visibility = View.GONE
            binding.tvBalancePreview.visibility = View.GONE
            return
        }

        val monthlyFormatted = CurrencyManager.formatAmount(student.monthlyFee, selectedCurrencyCode, this)
        val dueFormatted = CurrencyManager.formatAmount(student.pendingDue, selectedCurrencyCode, this)

        binding.cardStudentSummary.visibility = View.VISIBLE
        binding.tvSelectedStudentInfo.text = "${student.name} (${student.studentCode}) • ${student.style}"
        binding.tvStudentFeeBreakdown.text = "Monthly Fee: $monthlyFormatted  •  Current Due: $dueFormatted"
        refreshBalancePreview()
    }

    private fun refreshBalancePreview() {
        val student = selectedStudent ?: return
        val paid = binding.etPaymentAmount.text?.toString()?.trim()?.toDoubleOrNull()
        if (paid == null || paid <= 0.0) {
            binding.tvBalancePreview.visibility = View.GONE
            return
        }

        val diff = student.pendingDue - paid
        binding.tvBalancePreview.visibility = View.VISIBLE
        binding.tvBalancePreview.text = if (diff >= 0.0) {
            "Remaining Due After Payment: ${CurrencyManager.formatAmount(diff, selectedCurrencyCode, this)}"
        } else {
            val advance = kotlin.math.abs(diff)
            "Advance Credit After Payment: ${CurrencyManager.formatAmount(advance, selectedCurrencyCode, this)}"
        }
    }

    private fun setupCollectAction() {
        binding.btnCollectFee.setOnClickListener {
            val typedQuery = binding.actvSearchStudent.text?.toString()?.trim().orEmpty()
            val student = selectedStudent ?: students.find {
                it.displayLabel.equals(typedQuery, ignoreCase = true) ||
                    it.name.equals(typedQuery, ignoreCase = true) ||
                    it.studentCode.equals(typedQuery, ignoreCase = true)
            }

            if (student == null) {
                Toast.makeText(this, "Please select a valid student", Toast.LENGTH_SHORT).show()
                return
            }

            val amountVal = binding.etPaymentAmount.text?.toString()?.trim()?.toDoubleOrNull()
            if (amountVal == null || amountVal <= 0.0) {
                Toast.makeText(this, "Enter a valid payment amount", Toast.LENGTH_SHORT).show()
                return
            }

            if (academyId.isEmpty()) {
                Toast.makeText(this, "Academy session missing", Toast.LENGTH_SHORT).show()
                return
            }

            saveFeeTransaction(
                student = student,
                amount = amountVal,
                currencyCode = selectedCurrencyCode,
                feeMonth = selectedFeeMonth,
                method = selectedPaymentMethod,
                remarks = binding.etRemarks.text?.toString()?.trim().orEmpty()
            )
        }
    }

    private fun saveFeeTransaction(
        student: FeeStudentOption,
        amount: Double,
        currencyCode: String,
        feeMonth: String,
        method: String,
        remarks: String
    ) {
        binding.btnCollectFee.isEnabled = false
        val receiptId = "RCP-${System.currentTimeMillis().toString().takeLast(6)}"
        val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val remainingDue = (student.pendingDue - amount).coerceAtLeast(0.0)
        val advanceCredit = if (amount > student.pendingDue) (amount - student.pendingDue) else 0.0

        val txPayload = hashMapOf<String, Any>(
            "receiptId" to receiptId,
            "studentId" to student.id,
            "studentName" to student.name,
            "studentCode" to student.studentCode,
            "style" to student.style,
            "feeMonth" to feeMonth,
            "amountPaid" to amount,
            "dueAmountPkr" to remainingDue,
            "remainingDue" to remainingDue,
            "advanceCredit" to advanceCredit,
            "currencyCode" to currencyCode,
            "paymentMethod" to method,
            "remarks" to remarks,
            "date" to dateStr,
            "createdAt" to System.currentTimeMillis()
        )

        val studentUpdate = mapOf(
            "pendingDue" to remainingDue,
            "dueAmountPkr" to remainingDue,
            "currencyCode" to currencyCode,
            "lastFeePaidAt" to dateStr,
            "lastReceiptId" to receiptId
        )

        val batch = firestore.batch()
        val txRef = firestore.collection("academies")
            .document(academyId)
            .collection("fee_transactions")
            .document()
        val studentRef = firestore.collection("academies")
            .document(academyId)
            .collection("students")
            .document(student.id)

        batch.set(txRef, txPayload)
        batch.set(studentRef, studentUpdate, SetOptions.merge())

        batch.commit()
            .addOnSuccessListener {
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                binding.btnCollectFee.isEnabled = true
                val formattedAmount = CurrencyManager.formatAmount(amount, currencyCode, this)
                val formattedRemaining = CurrencyManager.formatAmount(remainingDue, currencyCode, this)
                showReceiptDialog(
                    receiptId = receiptId,
                    studentName = "${student.name} (${student.studentCode})",
                    feeMonth = feeMonth,
                    formattedAmount = formattedAmount,
                    formattedRemaining = formattedRemaining,
                    method = method,
                    dateStr = dateStr,
                    remarks = remarks
                )
            }
            .addOnFailureListener { e ->
                if (isFinishing || isDestroyed) return@addOnFailureListener
                binding.btnCollectFee.isEnabled = true
                Toast.makeText(this, "Fee save failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun showReceiptDialog(
        receiptId: String,
        studentName: String,
        feeMonth: String,
        formattedAmount: String,
        formattedRemaining: String,
        method: String,
        dateStr: String,
        remarks: String
    ) {
        val remarkLine = if (remarks.isNotEmpty()) "\nRemarks/Ref: $remarks" else ""
        val receiptText =
            "FEE RECEIPT (#$receiptId)\n" +
                "Date: $dateStr\n" +
                "Warrior: $studentName\n" +
                "Month: $feeMonth\n" +
                "Paid: $formattedAmount\n" +
                        val receiptId = "RCP-${System.currentTimeMillis().toString().takeLast(6)}"
        val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val remainingDue = (student.pendingDue - amount).coerceAtLeast(0.0)
        val advanceCredit = if (amount > student.pendingDue) (amount - student.pendingDue) else 0.0

        val txPayload = hashMapOf<String, Any>(
            "receiptId" to receiptId,
            "studentId" to student.id,
            "studentName" to student.name,
            "studentCode" to student.studentCode,
            "style" to student.style,
            "feeMonth" to feeMonth,
            "amountPaid" to amount,
            "dueAmountPkr" to remainingDue,
            "remainingDue" to remainingDue,
            "advanceCredit" to advanceCredit,
            "currencyCode" to currencyCode,
            "paymentMethod" to method,
            "remarks" to remarks,
            "date" to dateStr,
            "createdAt" to System.currentTimeMillis()
        )

        val studentUpdate = mapOf(
            "pendingDue" to remainingDue,
            "dueAmountPkr" to remainingDue,
            "currencyCode" to currencyCode,
            "lastFeePaidAt" to dateStr,
            "lastReceiptId" to receiptId
        )

        val batch = firestore.batch()
        val txRef = firestore.collection("academies")
            .document(academyId)
            .collection("fee_transactions")
            .document()
        val studentRef = firestore.collection("academies")
            .document(academyId)
            .collection("students")
            .document(student.id)

        batch.set(txRef, txPayload)
        batch.set(studentRef, studentUpdate, SetOptions.merge())

        batch.commit()
            .addOnSuccessListener {
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                binding.btnCollectFee.isEnabled = true
                val formattedAmount = CurrencyManager.formatAmount(amount, currencyCode, this)
                val formattedRemaining = CurrencyManager.formatAmount(remainingDue, currencyCode, this)
                showReceiptDialog(
                    receiptId = receiptId,
                    studentName = "${student.name} (${student.studentCode})",
                    feeMonth = feeMonth,
                    formattedAmount = formattedAmount,
                    formattedRemaining = formattedRemaining,
                    method = method,
                    dateStr = dateStr,
                    remarks = remarks
                )
            }
            .addOnFailureListener { e ->
                if (isFinishing || isDestroyed) return@addOnFailureListener
                binding.btnCollectFee.isEnabled = true
                Toast.makeText(this, "Fee save failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun showReceiptDialog(
        receiptId: String,
        studentName: String,
        feeMonth: String,
        formattedAmount: String,
        formattedRemaining: String,
        method: String,
        dateStr: String,
        remarks: String
    ) {
        val remarkLine = if (remarks.isNotEmpty()) "\nRemarks/Ref: $remarks" else ""
        val receiptText =
            "FEE RECEIPT (#$receiptId)\n" +
                "Date: $dateStr\n" +
                "Warrior: $studentName\n" +
                "Month: $feeMonth\n" +
                "Paid: $formattedAmount\n" +
                "Remaining Due: $formattedRemaining\n" +
                "Method: $method$remarkLine"

        AlertDialog.Builder(this)
            .setTitle("Fee Receipt Generated")
            .setMessage(receiptText)
            .setPositiveButton("Done") { _, _ ->
                binding.actvSearchStudent.setText("")
                binding.etPaymentAmount.setText("")
                binding.etRemarks.setText("")
                selectedStudent = null
                binding.cardStudentSummary.visibility = View.GONE
                binding.tvBalancePreview.visibility = View.GONE
                loadStudentsForFee()
            }
            .setNeutralButton("Share") { _, _ ->
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, receiptText)
                }
                startActivity(Intent.createChooser(shareIntent, "Share Fee Receipt"))
            }
            .show()
    }
}
