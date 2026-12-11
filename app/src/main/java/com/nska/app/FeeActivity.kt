package com.nska.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.nska.app.databinding.ActivityFeeBinding
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class FeeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFeeBinding
    private lateinit var dbHelper: DBHelper
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private var dueStudents = mutableListOf<String>()
    private var totalFee = 0
    private var totalPaid = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFeeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val currentUid = auth.currentUser?.uid
        if (currentUid == null) {
            Toast.makeText(this, "Session expired. Please login again.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        dbHelper = DBHelper(this)
        binding.tvFeeAcademySub?.text = getAcademyName()

        loadFees(currentUid)

        val day = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
        if (day == 28) {
            Toast.makeText(this, "Today is Fee Reminder Day", Toast.LENGTH_LONG).show()
        }

        binding.btnSaveFee.setOnClickListener {
            saveFeeRecord(currentUid)
        }

        binding.btnSendReminder.setOnClickListener {
            if (dueStudents.isEmpty()) {
                Toast.makeText(this, "No pending fees", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val academyName = getAcademyName()
            val msg = StringBuilder("Fee Reminder from $academyName:\n\n")
            dueStudents.forEach { msg.append(it).append("\n") }
            msg.append("\nPlease clear the remaining fee at your earliest convenience. Thank you!")
            val intent = Intent(Intent.ACTION_VIEW)
            intent.data = Uri.parse("https://wa.me/?text=" + Uri.encode(msg.toString()))
            try {
                startActivity(intent)
            } catch (e: Exception) {
                startActivity(Intent.createChooser(intent, "Share Via"))
            }
        }
    }

    private fun getAcademyName(): String {
        return getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
            .getString("academy_name", "Universal Warrior Academy")
            ?.trim()
            .orEmpty()
            .ifEmpty { "Universal Warrior Academy" }
    }

    private fun saveFeeRecord(uid: String) {
        val studentName = binding.etStudentName.text?.toString()?.trim().orEmpty()
        val amountText = binding.etFeeAmount.text?.toString()?.trim().orEmpty()

        binding.etStudentName.error = null
        binding.etFeeAmount.error = null

        if (studentName.isEmpty()) {
            binding.etStudentName.error = "Please enter student name"
            binding.etStudentName.requestFocus()
            return
        }

        val amountValue = amountText.toIntOrNull()
        if (amountText.isEmpty() || amountValue == null || amountValue <= 0) {
            binding.etFeeAmount.error = "Please enter a valid fee amount"
            binding.etFeeAmount.requestFocus()
            return
        }

        binding.btnSaveFee.isEnabled = false
        val currentDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val savedLocally = dbHelper.addFee(studentName, amountValue.toString(), currentDate)

        val feeRecord = hashMapOf(
            "ownerUid" to uid,
            "academyId" to uid,
            "academyName" to getAcademyName(),
            "name" to studentName,
            "fee" to amountValue.toString(),
            "paid" to amountValue.toString(),
            "date" to currentDate,
            "createdAt" to FieldValue.serverTimestamp()
        )

        db.collection("academies")
            .document(uid)
            .collection("fees")
            .add(feeRecord)
            .addOnSuccessListener {
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                binding.btnSaveFee.isEnabled = true
                Toast.makeText(this, "Fee record saved successfully", Toast.LENGTH_SHORT).show()
                binding.etStudentName.text?.clear()
                binding.etFeeAmount.text?.clear()
                binding.etStudentName.requestFocus()
                loadFees(uid)
            }
            .addOnFailureListener { e ->
                if (isFinishing || isDestroyed) return@addOnFailureListener
                binding.btnSaveFee.isEnabled = true
                if (savedLocally) {
                    Toast.makeText(
                        this,
                        "Saved locally. Cloud sync pending: ${e.localizedMessage ?: "Network error"}",
                        Toast.LENGTH_LONG
                    ).show()
                    binding.etStudentName.text?.clear()
                    binding.etFeeAmount.text?.clear()
                    binding.etStudentName.requestFocus()
                    loadFees(uid)
                } else {
                    Toast.makeText(
                        this,
                        "Failed to save fee record: ${e.localizedMessage ?: "Unknown error"}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
    }

    private fun loadFees(uid: String) {
        db.collection("academies")
            .document(uid)
            .collection("fees")
            .get()
            .addOnSuccessListener { result ->
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                totalFee = 0
                totalPaid = 0
                dueStudents.clear()
                val items = mutableListOf<String>()
                for (doc in result) {
                    val name = doc.getString("name")?.trim().orEmpty()
                    val fee = doc.getString("fee")?.toIntOrNull()
                        ?: doc.getLong("fee")?.toInt()
                        ?: 0
                    val paid = doc.getString("paid")?.toIntOrNull()
                        ?: doc.getLong("paid")?.toInt()
                        ?: 0
                    totalFee += fee
                    totalPaid += paid
                    val balance = fee - paid
                    if (balance > 0) {
                        val line = "$name - Due: $balance"
                        dueStudents.add(line)
                        items.add(line)
                    } else if (name.isNotEmpty() || fee > 0) {
                        items.add("$name - Paid ($paid)")
                    }
                }
                if (items.isEmpty()) {
                    items.add("No Fee Records Found")
                }
                binding.txtTotalFee.text = "Total Fee: $totalFee | Paid: $totalPaid | Due: ${totalFee - totalPaid}"
                binding.listFee.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, items)
            }
            .addOnFailureListener { e ->
                if (isFinishing || isDestroyed) return@addOnFailureListener
                val localFees = dbHelper.getFees()
                if (localFees.isNotEmpty()) {
                    binding.listFee.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, localFees)
                    Toast.makeText(
                        this,
                        "Offline mode: showing cached local fee records",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    binding.listFee.adapter = ArrayAdapter(
                        this,
                        android.R.layout.simple_list_item_1,
                        listOf("No Fee Records Found")
                    )
                    Toast.makeText(
                        this,
                        "Error: ${e.localizedMessage ?: "Unable to load fees"}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
    }
}
