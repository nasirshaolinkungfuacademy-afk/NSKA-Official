package com.nska.app.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.FirebaseFirestore
import com.nska.app.R
import com.nska.app.models.Student
import java.util.Locale

class PortalLoginActivity : AppCompatActivity() {

    private val db = FirebaseFirestore.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_portal_login)

        val etCode = findViewById<EditText>(R.id.etPortalStudentCode)
        val etPassword = findViewById<EditText>(R.id.etPortalPassword)
        val btnStudentLogin = findViewById<Button>(R.id.btnPortalStudentLogin)
        val btnCoachLogin = findViewById<Button>(R.id.btnPortalCoachLogin)

        btnStudentLogin.setOnClickListener {
            val code = etCode.text.toString().trim().uppercase(Locale.getDefault())
            val password = etPassword.text.toString().trim()

            if (code.isEmpty()) {
                Toast.makeText(this, "Please enter student code", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (password.isEmpty()) {
                Toast.makeText(this, "Please enter password", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            loginStudent(code, password)
        }

        btnCoachLogin.setOnClickListener {
            startActivity(Intent(this, CoachDashboardActivity::class.java))
        }
    }

    private fun loginStudent(studentCode: String, password: String) {
        db.collection("students")
            .whereEqualTo("studentCode", studentCode)
            .limit(1)
            .get()
            .addOnSuccessListener { snapshot ->
                if (snapshot.isEmpty) {
                    Toast.makeText(this, "Student code not found", Toast.LENGTH_SHORT).show()
                    return@addOnSuccessListener
                }

                val student = snapshot.documents[0].toObject(Student::class.java)
                if (student == null || student.password != password) {
                    Toast.makeText(this, "Invalid student code or password", Toast.LENGTH_SHORT).show()
                    return@addOnSuccessListener
                }

                val intent = Intent(this, StudentDashboardActivity::class.java).apply {
                    putExtra("STUDENT_CODE", student.studentCode.ifBlank { studentCode })
                }
                startActivity(intent)
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Login error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
}
