package com.nska.app

import android.content.Context
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AddStudentActivity : AppCompatActivity() {

    private lateinit var dbHelper: DBHelper
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private lateinit var tvAddStudentTitle: TextView
    private lateinit var etStudentCode: EditText
    private lateinit var etStudentName: EditText
    private lateinit var etStudentPhone: EditText
    private lateinit var spinnerProgram: Spinner
    private lateinit var spinnerBeltRank: Spinner
    private lateinit var etMonthlyFee: EditText
    private lateinit var btnSaveStudent: Button
    private lateinit var btnCancelStudent: Button

    private var academyId: String = ""
    private var editingDocId: String = ""

    private val programs = arrayOf(
        "Shaolin Kung Fu",
        "Sanda / Kickboxing",
        "Weapons Training",
        "Self-Defense"
    )

    private val beltRanks = arrayOf(
        "White Belt",
        "Yellow Belt",
        "Green Belt",
        "Blue Belt",
        "Brown Belt",
        "Black Belt - Rank 1",
        "Black Belt - Rank 2",
        "Black Belt - Rank 3"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_student)

        dbHelper = DBHelper(this)
        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        val prefs = getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
        val currentUid = auth.currentUser?.uid
        academyId = intent.getStringExtra("EXTRA_USER_UID")
            ?.trim()
            .orEmpty()
            .ifEmpty { intent.getStringExtra("academy_id")?.trim().orEmpty() }
            .ifEmpty { prefs.getString("academy_id", "").orEmpty().trim() }
            .ifEmpty { currentUid.orEmpty() }

        if (currentUid == null && academyId.isEmpty()) {
            Toast.makeText(this, "Session expired. Please sign in again.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        bindViews()
        setupSpinners()
        wireListeners()

        val incomingId = intent.getStringExtra("STUDENT_ID")?.trim().orEmpty()
        if (incomingId.isNotEmpty()) {
            editingDocId = incomingId
            etStudentCode.setText(incomingId)
            tvAddStudentTitle.text = "EDIT WARRIOR"
            btnSaveStudent.text = "UPDATE WARRIOR"
            loadExistingStudent(incomingId)
        }
    }

    private fun bindViews() {
        tvAddStudentTitle = findViewById(R.id.tvAddStudentTitle)
        etStudentCode = findViewById(R.id.etStudentCode)
        etStudentName = findViewById(R.id.etStudentName)
        etStudentPhone = findViewById(R.id.etStudentPhone)
        spinnerProgram = findViewById(R.id.spinnerProgram)
        spinnerBeltRank = findViewById(R.id.spinnerBeltRank)
        etMonthlyFee = findViewById(R.id.etMonthlyFee)
        btnSaveStudent = findViewById(R.id.btnSaveStudent)
        btnCancelStudent = findViewById(R.id.btnCancelStudent)
    }

    private fun setupSpinners() {
        spinnerProgram.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, programs).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        spinnerBeltRank.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, beltRanks).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
    }

    private fun wireListeners() {
        btnSaveStudent.setOnClickListener { saveStudent() }
        btnCancelStudent.setOnClickListener { finish() }
    }

    private fun loadExistingStudent(docId: String) {
        if (academyId.isEmpty()) return

        db.collection("academies")
            .document(academyId)
            .collection("students")
            .document(docId)
            .get()
            .addOnSuccessListener { doc ->
                if (isFinishing || isDestroyed || !doc.exists()) return@addOnSuccessListener
                etStudentCode.setText(doc.getString("studentCode") ?: doc.id)
                etStudentName.setText(doc.getString("name").orEmpty())
                etStudentPhone.setText(doc.getString("phone").orEmpty())

                val feeNum = doc.getDouble("monthlyFeePkr")
                    ?: doc.getLong("monthlyFeePkr")?.toDouble()
                    ?: doc.getString("fee")?.toDoubleOrNull()
                    ?: 0.0
                etMonthlyFee.setText(if (feeNum % 1.0 == 0.0) feeNum.toLong().toString() else feeNum.toString())

                val program = doc.getString("style") ?: doc.getString("program")
                val progIdx = programs.indexOfFirst { it.equals(program, ignoreCase = true) }
                if (progIdx >= 0) spinnerProgram.setSelection(progIdx)

                val belt = doc.getString("belt") ?: doc.getString("rank")
                val beltIdx = beltRanks.indexOfFirst { it.equals(belt, ignoreCase = true) }
                if (beltIdx >= 0) spinnerBeltRank.setSelection(beltIdx)
            }
    }

    private fun saveStudent() {
        val ownerUid = auth.currentUser?.uid ?: academyId
        if (ownerUid.isEmpty() || academyId.isEmpty()) {
            Toast.makeText(this, "Please sign in first.", Toast.LENGTH_SHORT).show()
            return
        }

        val name = etStudentName.text?.toString()?.trim().orEmpty()
        val phone = etStudentPhone.text?.toString()?.trim().orEmpty()
        val program = spinnerProgram.selectedItem?.toString().orEmpty()
        val beltRank = spinnerBeltRank.selectedItem?.toString().orEmpty()
        val feeText = etMonthlyFee.text?.toString()?.trim().orEmpty().ifEmpty { "0" }
        val feeAmount = feeText.toDoubleOrNull() ?: 0.0
        val enteredCode = etStudentCode.text?.toString()?.trim().orEmpty()

        etStudentName.error = null
        etStudentPhone.error = null

        if (name.isEmpty()) {
            etStudentName.error = "Please enter student full name"
            etStudentName.requestFocus()
            Toast.makeText(this, "Please enter student full name", Toast.LENGTH_SHORT).show()
            return
        }

        if (phone.isEmpty()) {
            etStudentPhone.error = "Please enter phone number"
            etStudentPhone.requestFocus()
            Toast.makeText(this, "Please enter phone number", Toast.LENGTH_SHORT).show()
            return
        }

        val docId = editingDocId.ifBlank {
            enteredCode.ifBlank {
                val datePrefix = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
                "NSKA-$datePrefix-${(100..999).random()}"
            }
        }
        etStudentCode.setText(docId)

        setLoading(true)
        val currentDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val savedInLocalDb = dbHelper.addStudent(name, phone, beltRank, feeText, currentDate)

        DataHelper.students.removeAll { it.name.equals(name, ignoreCase = true) }
        DataHelper.students.add(
            DataHelper.Student(
                name = name,
                father = "",
                phone = phone,
                belt = beltRank,
                rank = program,
                fee = feeText,
                paid = "0"
            )
        )
        DataHelper.studentsMap[name] = phone

        val prefs = getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
        val academyName = prefs.getString("academy_name", "Nasir Shaolin Kung Fu Academy")
            ?.trim()
            .orEmpty()
            .ifEmpty { "Nasir Shaolin Kung Fu Academy" }

        val studentRecord = hashMapOf<String, Any>(
            "studentId" to docId,
            "studentCode" to docId,
            "ownerUid" to ownerUid,
            "academyId" to academyId,
            "academyName" to academyName,
            "name" to name,
            "phone" to phone,
            "style" to program,
            "program" to program,
            "belt" to beltRank,
            "rank" to beltRank,
            "status" to "Active",
            "fee" to feeText,
            "monthlyFeePkr" to feeAmount,
            "currencyCode" to "PKR",
            "paid" to "0",
            "joinedDate" to currentDate,
            "updatedAt" to FieldValue.serverTimestamp(),
            "createdAt" to FieldValue.serverTimestamp()
        )

        db.collection("academies")
            .document(academyId)
            .collection("students")
            .document(docId)
            .set(studentRecord, SetOptions.merge())
            .addOnSuccessListener {
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                setLoading(false)
                Toast.makeText(this, "Warrior saved successfully!", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener { e ->
                if (isFinishing || isDestroyed) return@addOnFailureListener
                setLoading(false)
                if (savedInLocalDb) {
                    Toast.makeText(
                        this,
                        "Saved locally. Cloud sync pending: ${e.localizedMessage ?: "Network error"}",
                        Toast.LENGTH_LONG
                    ).show()
                    finish()
                } else {
                    Toast.makeText(
                        this,
                        "Failed to save student: ${e.localizedMessage ?: "Unknown error"}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
    }

    private fun setLoading(loading: Boolean) {
        btnSaveStudent.isEnabled = !loading
        btnCancelStudent.isEnabled = !loading
    }
}
