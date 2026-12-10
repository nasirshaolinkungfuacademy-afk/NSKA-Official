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

        val etName = findViewById<EditText>(R.id.etName)
        val etBelt = findViewById<EditText>(R.id.etBelt)
        val etFee = findViewById<EditText>(R.id.etFee)
        val btnSave = findViewById<Button>(R.id.btnSave)

        btnSave.setOnClickListener {
            val name = etName.text.toString()
            val belt = etBelt.text.toString()
            val fee = etFee.text.toString()
            if (name.isNotEmpty()) {
                DataHelper.students.add(Student(name, belt, fee))
                Toast.makeText(this, "Student Added", Toast.LENGTH_SHORT).show()
                finish()
            } else {
                Toast.makeText(this, "Name Likho", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
