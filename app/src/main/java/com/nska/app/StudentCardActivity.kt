package com.nska.app

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.nska.app.databinding.ActivityStudentCardBinding

class StudentCardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityStudentCardBinding
    private lateinit var dbHelper: DBHelper
    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityStudentCardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val currentUid = auth.currentUser?.uid
        if (currentUid == null) {
            Toast.makeText(this, "Session expired. Please login again.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        dbHelper = DBHelper(this)
        DataHelper.ensureCurrentOwner()

        DataHelper.students.firstOrNull()?.let { first ->
            renderCard(
                name = first.name,
                belt = first.belt,
                rank = first.rank,
                phone = first.phone.ifBlank { "Not Provided" },
                status = if (
                    first.paid.equals("Yes", ignoreCase = true) ||
                    first.paid.toIntOrNull()?.let { it > 0 } == true
                ) {
                    "ACTIVE • PAID"
                } else {
                    "ACTIVE MEMBER"
                }
            )
        }

        binding.btnGenerateCard.setOnClickListener {
            loadStudentCard(currentUid)
        }
    }

    private fun loadStudentCard(uid: String) {
        val queryName = binding.etSearchStudent.text?.toString()?.trim().orEmpty()
        binding.etSearchStudent.error = null

        if (queryName.isEmpty()) {
            binding.etSearchStudent.error = "Please enter student name"
            binding.etSearchStudent.requestFocus()
            return
        }

        DataHelper.ensureCurrentOwner()

        val matchedStudent = DataHelper.findStudentByName(queryName)
        if (matchedStudent != null) {
            renderCard(
                name = matchedStudent.name,
                belt = matchedStudent.belt,
                rank = matchedStudent.rank,
                phone = matchedStudent.phone.ifBlank { "Not Provided" },
                status = "ACTIVE MEMBER"
            )
            Toast.makeText(this, "Student card loaded", Toast.LENGTH_SHORT).show()
            return
        }

        val dbMatch = dbHelper.getStudents().firstOrNull { entry ->
            entry.split("|").firstOrNull()?.trim()?.equals(queryName, ignoreCase = true) == true
        }

        if (dbMatch != null) {
            val parts = dbMatch.split("|").map { it.trim() }
            val name = parts.getOrNull(0).orEmpty().ifBlank { queryName }
            val belt = parts.getOrNull(1).orEmpty().ifBlank { "White" }
            val fee = parts.getOrNull(2).orEmpty()
            val phone = DataHelper.studentsMap[name].orEmpty().ifBlank { "Saved Locally" }
            val status = if (fee.isNotBlank() && fee != "0") "FEE: $fee" else "ACTIVE MEMBER"

            renderCard(
                name = name,
                belt = belt,
                rank = "Academy Member",
                phone = phone,
                status = status
            )
            Toast.makeText(this, "Student card loaded", Toast.LENGTH_SHORT).show()
            return
        }

        binding.btnGenerateCard.isEnabled = false
        firestore.collection("academies")
            .document(uid)
            .collection("students")
            .get()
            .addOnSuccessListener { result ->
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                binding.btnGenerateCard.isEnabled = true

                val doc = result.documents.firstOrNull {
                    it.getString("name")?.trim()?.equals(queryName, ignoreCase = true) == true
                }

                if (doc != null) {
                    val name = doc.getString("name")?.trim().orEmpty().ifBlank { queryName }
                    val belt = doc.getString("belt")?.trim().orEmpty().ifBlank { "White" }
                    val rank = doc.getString("rank")?.trim().orEmpty().ifBlank { "Academy Member" }
                    val phone = doc.getString("phone")?.trim().orEmpty().ifBlank { "Not Provided" }
                    val fee = doc.getString("fee")?.trim().orEmpty()
                    val status = if (fee.isNotBlank() && fee != "0") "FEE: $fee" else "ACTIVE MEMBER"

                    renderCard(
                        name = name,
                        belt = belt,
                        rank = rank,
                        phone = phone,
                        status = status
                    )
                    Toast.makeText(this, "Student card loaded", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "No student found with this name", Toast.LENGTH_SHORT).show()
                }
            }
            .addOnFailureListener { e ->
                if (isFinishing || isDestroyed) return@addOnFailureListener
                binding.btnGenerateCard.isEnabled = true
                Toast.makeText(
                    this,
                    e.localizedMessage ?: "No student found with this name",
                    Toast.LENGTH_SHORT
                ).show()
            }
    }

    private fun renderCard(
        name: String,
        belt: String,
        rank: String,
        phone: String,
        status: String
    ) {
        binding.tvCardStudentName.text = name
        binding.tvCardBeltRank.text = "$belt Belt • $rank"
        binding.tvCardPhone.text = "Phone: $phone"
        binding.tvCardStatus.text = status
    }
}
