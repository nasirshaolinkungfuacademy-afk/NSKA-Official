package com.nska.app

import android.app.DatePickerDialog
import android.os.Bundle
import android.widget.ArrayAdapter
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

    private val beltRanks = listOf(
        "White Sash",
        "Yellow Sash",
        "Orange Sash",
        "Green Sash",
        "Blue Sash",
        "Brown Sash",
        "Black Belt (1st Duan)"
    )

    private fun academyDocRef() = firestore.collection("academies")
        .document(auth.currentUser?.uid ?: "default_academy")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBeltExamBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val rankAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            beltRanks
        ).also {
            it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        binding.spinnerTargetBeltRank.adapter = rankAdapter

        binding.etBeltExamDate.setText(selectedDate)
        binding.etBeltExamDate.setOnClickListener {
            DatePickerDialog(
                this,
                { _, y, m, d ->
                    cal.set(y, m, d)
                    selectedDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
                    binding.etBeltExamDate.setText(selectedDate)
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
            ).show()
        }

        binding.btnPromoteWarriorBelt.setOnClickListener {
            saveExam()
        }
    }

    private fun saveExam() {
        val studentQuery = binding.etBeltExamStudent.text?.toString()?.trim().orEmpty()
        val nextRank = binding.spinnerTargetBeltRank.selectedItem?.toString()?.trim().orEmpty()
        val examDate = binding.etBeltExamDate.text?.toString()?.trim().orEmpty().ifBlank { selectedDate }
        val notes = binding.etBeltExamNotes.text?.toString()?.trim().orEmpty()

        if (studentQuery.isEmpty() || nextRank.isEmpty()) {
            Toast.makeText(this, "Enter warrior ID or name and target rank", Toast.LENGTH_SHORT).show()
            return
        }

        binding.btnPromoteWarriorBelt.isEnabled = false
        val docRef = academyDocRef().collection("belt_exams").document()
        val record = BeltExamRecord(
            id = docRef.id,
            studentName = studentQuery,
            nextRank = nextRank,
            examFeePkr = 0.0,
            paidAmountPkr = 0.0,
            examDate = examDate,
            examTime = "",
            venue = notes,
            examinerName = ""
        )

        docRef.set(record)
            .addOnSuccessListener {
                binding.btnPromoteWarriorBelt.isEnabled = true
                Toast.makeText(this, "Belt rank promotion saved", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener { e ->
                binding.btnPromoteWarriorBelt.isEnabled = true
                Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }
}
