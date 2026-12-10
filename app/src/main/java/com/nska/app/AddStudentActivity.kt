package com.nska.app

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class AddStudentActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_student)
        findViewById<Button>(R.id.btnSaveStudent).setOnClickListener {
            val name = findViewById<EditText>(R.id.etStudentName).text.toString()
            val father = findViewById<EditText>(R.id.etFatherName).text.toString()
            val phone = findViewById<EditText>(R.id.etPhone).text.toString()
            val belt = findViewById<EditText>(R.id.etBelt).text.toString()
            val fee = findViewById<EditText>(R.id.etFee).text.toString()
            if (name.isNotEmpty()) {
                DataHelper.students.add(DataHelper.Student(name, father, phone, belt, fee, "0"))
                Toast.makeText(this, "Student Save Ho Gaya: $name", Toast.LENGTH_SHORT).show()
                finish()
            } else Toast.makeText(this, "Naam Likhein", Toast.LENGTH_SHORT).show()
        }
    }
}
