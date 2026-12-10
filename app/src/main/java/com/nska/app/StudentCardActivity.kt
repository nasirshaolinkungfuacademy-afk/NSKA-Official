package com.nska.app

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.nska.app.databinding.ActivityStudentCardBinding

class StudentCardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityStudentCardBinding
    private lateinit var dbHelper: DBHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityStudentCardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        dbHelper = DBHelper(this)

        // Agar pehla student DataHelper mein ho to default card dikha dein
        DataHelper.students.firstOrNull()?.let { first ->
            renderCard(
                name = first.name,
                belt = first.belt,
                rank = first.rank,
                phone = first.phone.ifBlank { "Not Provided" },
                status = if (first.paid.equals("Yes", ignoreCase = true) || first.paid.toIntOrNull()?.let { it > 0 } == true) "ACTIVE • PAID" else "ACTIVE MEMBER"
            )
        }

        binding.btnGenerateCard.setOnClickListener {
            loadStudentCard()
        }
    }

    private fun loadStudentCard() {
        val queryName = binding.etSearchStudent.text?.toString()?.trim().orEmpty()
        binding.etSearchStudent.error = null

        if (queryName.isEmpty()) {
            binding.etSearchStudent.error = "Student ka naam likho"
            binding.etSearchStudent.requestFocus()
            return
        }

        // 1. Pehle DataHelper.students mein search karein
        val matchedStudent = DataHelper.findStudentByName(queryName)
        if (matchedStudent != null) {
            renderCard(
                name = matchedStudent.name,
                belt = matchedStudent.belt,
                rank = matchedStudent.rank,
                phone = matchedStudent.phone.ifBlank { "Not Provided" },
                status = "ACTIVE MEMBER"
            )
            Toast.makeText(this, "Student card load ho gaya", Toast.LENGTH_SHORT).show()
            return
        }

        // 2. Warna DBHelper.getStudents() ("Name | Belt | Fee") mein search karein
        val dbMatch = dbHelper.getStudents().firstOrNull { entry ->
            entry.split("|").firstOrNull()?.trim()?.equals(queryName, ignoreCase = true) == true
        }

        if (dbMatch != null) {
            val parts = dbMatch.split("|").map { it.trim() }
            val name = parts.getOrNull(0).orEmpty().ifBlank { queryName }
            val belt = parts.getOrNull(1).orEmpty().ifBlank { "White" }
            val fee = parts.getOrNull(2).orEmpty()
            val phone = DataHelper.studentsMap[name].orEmpty().ifBlank { "Saved in NSKA.db" }
            val status = if (fee.isNotBlank() && fee != "0") "FEE: $fee" else "ACTIVE MEMBER"

            renderCard(
                name = name,
                belt = belt,
                rank = "NSKA Student",
                phone = phone,
                status = status
            )
            Toast.makeText(this, "Student card load ho gaya", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "Is naam ka student nahi mila", Toast.LENGTH_SHORT).show()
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
