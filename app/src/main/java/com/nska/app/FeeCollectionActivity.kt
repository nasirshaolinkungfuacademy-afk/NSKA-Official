package com.nska.app

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class StudentModel(
    val id: String = "",
    val fullName: String = "",
    val studentCode: String = "",
    val branchName: String = "",
    val phone: String = "",
    val monthlyFeePkr: Double = 0.0,
    val practiceMinutes: Int = 0,
    val beltRank: String = "",
    val streakDays: Int = 0
)

data class FeeTransaction(
    val id: String = "",
    val receiptNo: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val studentCode: String = "",
    val branchName: String = "",
    val amountPkr: Double = 0.0,
    val dueAmountPkr: Double = 0.0,
    val feeMonth: String = "",
    val paymentMethod: String = "",
    val remarks: String = "",
    val paidDate: String = "",
    @ServerTimestamp val timestamp: Date? = null
)

class FeeCollectionActivity : AppCompatActivity() {

    private val auth by lazy { FirebaseAuth.getInstance() }
    private val firestore by lazy { FirebaseFirestore.getInstance() }

    private val allStudents = mutableListOf<StudentModel>()
    private var selectedStudent: StudentModel? = null

    private val paymentMethods = listOf("Cash", "Bank Transfer", "JazzCash", "EasyPaisa")

    private var spPaymentMethod: Spinner? = null
    private var etFeeMonth: EditText? = null
    private var etSearchStudentFee: EditText? = null
    private var tvSelectedStudentSummary: TextView? = null
    private var etFeeAmountPkr: EditText? = null
    private var etRemainingDuePkr: EditText? = null
    private var etFeeRemarks: EditText? = null
    private var btnSaveFeeReceipt: Button? = null

    private fun academyDocRef() = firestore.collection("academies")
        .document(auth.currentUser?.uid ?: "default_academy")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layoutId = resources.getIdentifier("activity_fee_collection", "layout", packageName)
        if (layoutId == 0) {
            Toast.makeText(this, "Fee collection layout not found.", Toast.LENGTH_LONG).show()
            finish()
            return
        }
        setContentView(layoutId)

        bindViews()
        setupListeners()
        loadStudents()
    }

    private fun findViewByName(name: String): View? {
        val id = resources.getIdentifier(name, "id", packageName)
        return if (id != 0) findViewById(id) else null
    }

    private fun bindViews() {
        findViewByName("btnBack")?.setOnClickListener { finish() }

        spPaymentMethod = findViewByName("spPaymentMethod") as? Spinner
        etFeeMonth = findViewByName("etFeeMonth") as? EditText
        etSearchStudentFee = findViewByName("etSearchStudentFee") as? EditText
        tvSelectedStudentSummary = findViewByName("tvSelectedStudentSummary") as? TextView
        etFeeAmountPkr = findViewByName("etFeeAmountPkr") as? EditText
        etRemainingDuePkr = findViewByName("etRemainingDuePkr") as? EditText
        etFeeRemarks = findViewByName("etFeeRemarks") as? EditText
        btnSaveFeeReceipt = findViewByName("btnSaveFeeReceipt") as? Button

        spPaymentMethod?.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            paymentMethods
        )

        etFeeMonth?.setText(SimpleDateFormat("yyyy-MM", Locale.US).format(Date()))
    }

    private fun setupListeners() {
        findViewByName("btnOpenFeeHistory")?.setOnClickListener {
            safeStartActivity("FeeHistoryActivity")
        }

        findViewByName("btnOpenFeesDue")?.setOnClickListener {
            safeStartActivity("FeesDueActivity")
        }

        etSearchStudentFee?.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val q = s?.toString()?.trim()?.lowercase(Locale.getDefault()).orEmpty()
                if (q.length >= 2) {
                    val matches = allStudents.filter {
                        it.fullName.lowercase(Locale.getDefault()).contains(q) ||
                            it.studentCode.lowercase(Locale.getDefault()).contains(q)
                    }
                    if (matches.size == 1) {
                        selectStudent(matches.first())
                    }
                }
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })

        tvSelectedStudentSummary?.setOnClickListener {
            showStudentPickerDialog()
        }

        btnSaveFeeReceipt?.setOnClickListener {
            collectFeeAndSave()
        }
    }

    private fun safeStartActivity(className: String) {
        try {
            val clazz = Class.forName("com.nska.app.$className")
            startActivity(Intent(this, clazz))
        } catch (_: ClassNotFoundException) {
            Toast.makeText(this, "Screen $className not found", Toast.LENGTH_SHORT).show()
        }
    }

    private fun loadStudents() {
        academyDocRef().collection("students").get()
            .addOnSuccessListener { snap ->
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                allStudents.clear()
                for (doc in snap.documents) {
                    val s = doc.toObject(StudentModel::class.java)?.copy(id = doc.id)
                    if (s != null) allStudents.add(s)
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, "Failed to load students", Toast.LENGTH_SHORT).show()
            }
    }

    private fun showStudentPickerDialog() {
        if (allStudents.isEmpty()) {
            Toast.makeText(this, "No students available", Toast.LENGTH_SHORT).show()
            return
        }
        val labels = allStudents.map { "${it.fullName} (${it.studentCode})" }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Select Student")
            .setItems(labels) { _, which ->
                selectStudent(allStudents[which])
            }
            .show()
    }

    private fun selectStudent(student: StudentModel) {
        selectedStudent = student
        val feeFormatted = NumberFormat.getNumberInstance(Locale.US).format(student.monthlyFeePkr.toLong())
        tvSelectedStudentSummary?.text =
            "${student.fullName} (${student.studentCode}) • Monthly Fee: Rs $feeFormatted"
        if (etFeeAmountPkr?.text.isNullOrBlank() && student.monthlyFeePkr > 0) {
            etFeeAmountPkr?.setText(student.monthlyFeePkr.toLong().toString())
        }
    }

    private fun collectFeeAndSave() {
        val student = selectedStudent
        if (student == null) {
            Toast.makeText(this, "Tap student box to select a student", Toast.LENGTH_SHORT).show()
            return
        }

        val paid = etFeeAmountPkr?.text?.toString()?.trim()?.toDoubleOrNull() ?: 0.0
        val due = etRemainingDuePkr?.text?.toString()?.trim()?.toDoubleOrNull() ?: 0.0
        val month = etFeeMonth?.text?.toString()?.trim().orEmpty()
        val method = spPaymentMethod?.selectedItem?.toString() ?: "Cash"
        val remarks = etFeeRemarks?.text?.toString()?.trim().orEmpty()

        if (paid <= 0.0 && due <= 0.0) {
            etFeeAmountPkr?.error = "Enter paid or due amount"
            return
        }

        btnSaveFeeReceipt?.isEnabled = false
        val docRef = academyDocRef().collection("fee_transactions").document()
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val receiptNo = "RCP-${(100000..999999).random()}"

        val tx = FeeTransaction(
            id = docRef.id,
            receiptNo = receiptNo,
            studentId = student.id,
            studentName = student.fullName,
            studentCode = student.studentCode,
            branchName = student.branchName,
            amountPkr = paid,
            dueAmountPkr = due,
            feeMonth = month,
            paymentMethod = method,
            remarks = remarks,
            paidDate = today
        )

        docRef.set(tx)
            .addOnSuccessListener {
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                btnSaveFeeReceipt?.isEnabled = true
                Toast.makeText(this, "Receipt $receiptNo saved", Toast.LENGTH_SHORT).show()
                safeStartActivity("FeeHistoryActivity")
                finish()
            }
            .addOnFailureListener { e ->
                if (isFinishing || isDestroyed) return@addOnFailureListener
                btnSaveFeeReceipt?.isEnabled = true
                Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }
}
