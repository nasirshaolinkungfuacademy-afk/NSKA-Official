package com.nska.app

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AddStudentActivity : AppCompatActivity() {

    private lateinit var dbHelper: DBHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_student)

        dbHelper = DBHelper(this)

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
                etName.error = "Name likho"
                etName.requestFocus()
                Toast.makeText(this, "Name likho", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (phone.isEmpty()) {
                etPhone.error = "Phone number likho"
                etPhone.requestFocus()
                Toast.makeText(this, "Phone number likho", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val currentDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
            val savedInDb = dbHelper.addStudent(name, phone, belt, fee, currentDate)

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

            if (savedInDb) {
                Toast.makeText(this, "Student Added!", Toast.LENGTH_SHORT).show()
                finish()
            } else {
                Toast.makeText(this, "Database mein save nahi ho saka", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
