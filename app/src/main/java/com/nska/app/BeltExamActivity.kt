package com.nska.app.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.nska.app.databinding.ActivityBeltExamBinding
import com.nska.app.model.BeltExamRecord
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class BeltExamActivity : AppCompatActivity() {

    private lateinit var binding: ActivityBeltExamBinding
    private val auth by lazy { FirebaseAuth.getInstance() }
    private val firestore by lazy { FirebaseFirestore.getInstance() }

    private val cal = Calendar.getInstance()
    private var selectedDate: String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    private var selectedTime: String = "17:00"

    private fun academyDocRef() = firestore.collection("academies")
        .document(auth.currentUser?.uid ?: "default_academy")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBeltExamBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }
        binding.btnPickExamDate.text = selectedDate
        binding.btnPickExamTime.text = selectedTime

        binding.btnPickExamDate.setOnClickListener {
            DatePickerDialog(
                this,
                { _, y, m, d ->
                    cal.set(y, m, d)
                    selectedDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
                    binding.btnPickExamDate.text = selectedDate
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
            ).show()
        }

        binding.btnPickExamTime.setOnClickListener {
            TimePickerDialog(
                this,
                { _, hour, minute ->
                    selectedTime = String.format(Locale.US, "%02d:%02d", hour, minute)
                    binding.btnPickExamTime.text = selectedTime
                },
                17,
                0,
                true
            ).show()
        }

        binding.btnSaveExamRecord.setOnClickListener {
            saveExam()
        }
    }

    private fun saveExam() {
        val studentQuery = binding.etSearchExamStudent.text?.toString()?.trim().orEmpty()
        val nextRank = binding.etNextRank.text?.toString()?.trim().orEmpty()
        val fee = binding.etExamFeeRs.text?.toString()?.trim()?.toDoubleOrNull() ?: 0.0
        val paid = binding.etExamPaidRs.text?.toString()?.trim()?.toDoubleOrNull() ?: 0.0
        val venue = binding.etExamVenue.text?.toString()?.trim().orEmpty()
        val examiner = binding.etExaminerName.text?.toString()?.trim().orEmpty()

        if (studentQuery.isEmpty() || nextRank.isEmpty()) {
            Toast.makeText(this, "Enter student and next rank", Toast.LENGTH_SHORT).show()
            return
        }

        binding.btnSaveExamRecord.isEnabled = false
        val docRef = academyDocRef().collection("belt_exams").document()
        val record = BeltExamRecord(
            id = docRef.id,
            studentName = studentQuery,
            nextRank = nextRank,
            examFeePkr = fee,
            paidAmountPkr = paid,
            examDate = selectedDate,
            examTime = selectedTime,
            venue = venue,
            examinerName = examiner
        )

        docRef.set(record)
            .addOnSuccessListener {
                binding.btnSaveExamRecord.isEnabled = true
                Toast.makeText(this, "Belt exam scheduled", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener { e ->
                binding.btnSaveExamRecord.isEnabled = true
                Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }
}
