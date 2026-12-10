package com.nska.app

import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class AddStudentActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_student)
        val btn = findViewById<Button>(R.id.btnSaveStudent)
        btn.setOnClickListener {
            Toast.makeText(this, "Student Save Ho Gaya!", Toast.LENGTH_SHORT).show()
            finish()
        }
    }
}
