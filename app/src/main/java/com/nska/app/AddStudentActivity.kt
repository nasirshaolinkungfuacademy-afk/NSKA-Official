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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AddStudentActivity : AppCompatActivity() {

    private lateinit var dbHelper: DBHelper
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_student)

        dbHelper = DBHelper(this)
        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        val currentUid = auth.currentUser?.uid
        if (currentUid == null) {
            Toast.makeText(this, "Session expired. Please login again.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        val tvAcademySub = findViewById<TextView?>(R.id.tvAcademySub)
        val cachedAcademy = getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
            .getString("academy_name", "")
            ?.trim()
            .orEmpty()
        tvAcademySub?.text = if (cachedAcademy.isNotEmpty()) cachedAcademy else "Universal Warrior Academy"

        val etName = findViewById<EditText>(R.id.etName)
        val etFather = findViewById<EditText>(R.id.etFather)
        val etPhone = findViewById<EditText>(R.id.etPhone)
        val spinnerBelt = findViewById<Spinner>(R.id.spinnerBelt)
        val spinnerRank = findViewById<Spinner>(R.id.spinnerRank)
        val etFee = findViewById<EditText>(R.id.etFee)
        val etPaid = findViewById<EditText>(R.id.etPaid)
        val btnSave = findViewById<Button>(R.id.btnSave)

        val belts = arrayOf("White", "Yellow", "Green", "Blue", "Brown", "Black")
        val beltAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, belts)
        beltAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerBelt.adapter = beltAdapter

        val ranks = arrayOf("Rank 1", "Rank 2", "Rank 3", "Rank 4", "Rank 5")
        val rankAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, ranks)
        rankAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerRank.adapter = rankAdapter

        btnSave.setOnClickListener {
            val uid = auth.currentUser?.uid
            if (uid == null) {
                Toast.makeText(this, "Please sign in first", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val name = etName.text.toString().trim()
            val father = etFather.text.toString().trim()
            val phone = etPhone.text.toString().trim()
            val belt = spinnerBelt.selectedItem?.toString().orEmpty()
            val rank = spinnerRank.selectedItem?.toString().orEmpty()
            val fee = etFee.text.toString().trim().ifEmpty { "0" }
            val paid = etPaid.text.toString().trim().ifEmpty { "0" }

            etName.error = null
            etPhone.error = null

            if (name.isEmpty()) {
                etName.error = "Please enter student name"
                etName.requestFocus()
                Toast.makeText(this, "Please enter student name", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (phone.isEmpty()) {
                etPhone.error = "Please enter phone number"
                etPhone.requestFocus()
                Toast.makeText(this, "Please enter phone number", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            btnSave.isEnabled = false
            val currentDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
            val savedInLocalDb = dbHelper.addStudent(name, phone, belt, fee, currentDate)

            // Keep in-memory helper updated safely
            DataHelper.students.add(
                DataHelper.Student(
                    name = name,
                    father = father,
                    phone = phone,
                    belt = belt,
                    rank = rank,
                    fee = fee,
                    paid = paid
                )
            )
            DataHelper.studentsMap[name] = phone

            val academyName = getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
                .getString("academy_name", "Universal Warrior Academy")
                ?.trim()
                .orEmpty()
                .ifEmpty { "Universal Warrior Academy" }

            val studentRecord = hashMapOf(
                "ownerUid" to uid,
                "academyId" to uid,
                "academyName" to academyName,
                "name" to name,
                "father" to father,
                "phone" to phone,
                "belt" to belt,
                "rank" to rank,
                "fee" to fee,
                "paid" to paid,
                "joinedDate" to currentDate,
                "createdAt" to FieldValue.serverTimestamp()
            )

            db.collection("academies")
                .document(uid)
                .collection("students")
                .add(studentRecord)
                .addOnSuccessListener {
                    if (isFinishing || isDestroyed) return@addOnSuccessListener
                    btnSave.isEnabled = true
                    Toast.makeText(this, "Student added successfully!", Toast.LENGTH_SHORT).show()
                    finish()
                }
                .addOnFailureListener { e ->
                    if (isFinishing || isDestroyed) return@addOnFailureListener
                    btnSave.isEnabled = true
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
    }
}
