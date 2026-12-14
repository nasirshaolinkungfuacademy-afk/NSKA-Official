package com.nska.app

import android.app.DatePickerDialog
import android.content.Context
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.Spinner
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

    private var academyId: String = ""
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

    private val examLevels = listOf(
        "Level 1",
        "Level 2",
        "Level 3",
        "Level 4"
    )

    private fun academyDocRef() = firestore.collection("academies")
        .document(academyId.ifEmpty { "default_academy" })

    private fun findOptionalView(idName: String): View? {
        val id = resources.getIdentifier(idName, "id", packageName)
        return if (id != 0) findViewById(id) else null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityBeltExamBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val prefs = getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
        academyId = intent.getStringExtra("EXTRA_USER_UID")
            ?.trim()
            .orEmpty()
            .ifEmpty { intent.getStringExtra("academy_id")?.trim().orEmpty() }
            .ifEmpty { prefs.getString("academy_id", "").orEmpty().trim() }
            .ifEmpty { auth.currentUser?.uid.orEmpty() }

        findOptionalView("btnBack")?.setOnClickListener { finish() }

        val rankAdapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            beltRanks
        ).also {
            it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        binding.spinnerTargetBeltRank.adapter = rankAdapter

        val levelSpinner = findOptionalView("spinnerExamLevel") as? Spinner
        if (levelSpinner != null) {
            val levelAdapter = ArrayAdapter(
                this,
                android.R.layout.simple_spinner_item,
                examLevels
            ).also {
                it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            }
            levelSpinner.adapter = levelAdapter
        }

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
        val selectedLevel = ((findOptionalView("spinnerExamLevel") as? Spinner)?.selectedItem?.toString()?.trim())
            .orEmpty()
            .ifEmpty { examLevels.first() }
        val examDate = binding.etBeltExamDate.text?.toString()?.trim().orEmpty().ifBlank { selectedDate }
        val notes = binding.etBeltExamNotes.text?.toString()?.trim().orEmpty()

        // Optional fee/payment fields (no fee charged by default for level advancement)
        val feeText = (findOptionalView("etExamFeePkr") as? EditText)?.text?.toString()?.trim().orEmpty()
        val paidText = (findOptionalView("etPaidAmountPkr") as? EditText)?.text?.toString()?.trim().orEmpty()
        val examTime = (findOptionalView("etExamTime") as? EditText)?.text?.toString()?.trim().orEmpty()
        val examinerName = (findOptionalView("etExaminerName") as? EditText)?.text?.toString()?.trim().orEmpty()

        val examFee = feeText.toDoubleOrNull() ?: 0.0
        val paidAmount = paidText.toDoubleOrNull() ?: 0.0
        val dueAmount = (examFee - paidAmount).coerceAtLeast(0.0)

        if (studentQuery.isEmpty() || nextRank.isEmpty()) {
            Toast.makeText(this, "Enter warrior ID or name and target rank", Toast.LENGTH_SHORT).show()
            return
        }

        if (academyId.isEmpty()) {
            Toast.makeText(this, "Academy session not found", Toast.LENGTH_SHORT).show()
            return
        }

        binding.btnPromoteWarriorBelt.isEnabled = false
        val docRef = academyDocRef().collection("belt_exams").document()
        val record = BeltExamRecord(
            id = docRef.id,
            studentName = studentQuery,
            nextRank = nextRank,
            examLevel = selectedLevel,
            examFeePkr = examFee,
            paidAmountPkr = paidAmount,
            dueAmountPkr = dueAmount,
            examDate = examDate,
            examTime = examTime,
            venue = notes,
            examinerName = examinerName,
            createdAt = System.currentTimeMillis()
        )

        docRef.set(record)
            .addOnSuccessListener {
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                binding.btnPromoteWarriorBelt.isEnabled = true
                Toast.makeText(this, "Belt rank promotion saved", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener { e ->
                if (isFinishing || isDestroyed) return@addOnFailureListener
                binding.btnPromoteWarriorBelt.isEnabled = true
                Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }
}
