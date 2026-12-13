package com.nska.app.ui

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.nska.app.databinding.ActivityFeeCollectionBinding
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class StudentModel(
    val id: String = "",
    val fullName: String = "",
    val studentCode: String = "",
    val branchName: String = "",
    val monthlyFeePkr: Double = 0.0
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
    val paidDate: String = ""
)

class FeeCollectionActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFeeCollectionBinding
    private val auth by lazy { FirebaseAuth.getInstance() }
    private val firestore by lazy { FirebaseFirestore.getInstance() }

    private val allStudents = mutableListOf<StudentModel>()
    private var selectedStudent: StudentModel? = null

    private val paymentMethods = listOf("Cash", "Bank Transfer", "JazzCash", "EasyPaisa")

    private fun academyDocRef() = firestore.collection("academies")
        .document(auth.currentUser?.uid ?: "default_academy")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFeeCollectionBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        binding.spPaymentMethod.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            paymentMethods
        )

        binding.etFeeMonth.setText(SimpleDateFormat("yyyy-MM", Locale.US).format(Date()))

        binding.btnOpenFeeHistory.setOnClickListener {
            startActivity(Intent(this, FeeHistoryActivity::class.java))
        }

        binding.btnOpenFeesDue.setOnClickListener {
            startActivity(Intent(this, FeesDueActivity::class.java))
        }

        binding.etSearchStudentFee.addTextChangedListener(object : TextWatcher {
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

        binding.tvSelectedStudentSummary.setOnClickListener {
            showStudentPickerDialog()
        }

        binding.btnSaveFeeReceipt.setOnClickListener {
            collectFeeAndSave()
        }

        loadStudents()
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
                if (isFinishing || isDestroyed) return@addOnFailureListener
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
        binding.tvSelectedStudentSummary.text =
            "${student.fullName} (${student.studentCode}) • Monthly Fee: Rs $feeFormatted"
        if (binding.etFeeAmountPkr.text.isNullOrBlank() && student.monthlyFeePkr > 0) {
            binding.etFeeAmountPkr.setText(student.monthlyFeePkr.toLong().toString())
        }
    }

    private fun collectFeeAndSave() {
        val student = selectedStudent
        if (student == null) {
            Toast.makeText(this, "Tap student box to select a student", Toast.LENGTH_SHORT).show()
            return
        }

        val paid = binding.etFeeAmountPkr.text?.toString()?.trim()?.toDoubleOrNull() ?: 0.0
        val due = binding.etRemainingDuePkr.text?.toString()?.trim()?.toDoubleOrNull() ?: 0.0
        val month = binding.etFeeMonth.text?.toString()?.trim().orEmpty()
        val method = binding.spPaymentMethod.selectedItem?.toString() ?: "Cash"
        val remarks = binding.etFeeRemarks.text?.toString()?.trim().orEmpty()

        if (paid <= 0.0 && due <= 0.0) {
            binding.etFeeAmountPkr.error = "Enter paid or due amount"
            return
        }

        binding.btnSaveFeeReceipt.isEnabled = false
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
                binding.btnSaveFeeReceipt.isEnabled = true
                Toast.makeText(this, "Receipt $receiptNo saved", Toast.LENGTH_SHORT).show()
                startActivity(Intent(this, FeeHistoryActivity::class.java))
                finish()
            }
            .addOnFailureListener { e ->
                if (isFinishing || isDestroyed) return@addOnFailureListener
                binding.btnSaveFeeReceipt.isEnabled = true
                Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }
}
