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

    private val db by lazy { FirebaseFirestore.getInstance() }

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

            btnStudentLogin.isEnabled = false
            loginStudent(code, password) {
                btnStudentLogin.isEnabled = true
            }
        }

        btnCoachLogin.setOnClickListener {
            startActivity(Intent(this, CoachDashboardActivity::class.java))
        }
    }

    private fun loginStudent(studentCode: String, password: String, onDone: () -> Unit) {
        db.collection("students")
            .whereEqualTo("studentCode", studentCode)
            .limit(1)
            .get()
            .addOnSuccessListener { snapshot ->
                onDone()
                if (snapshot.isEmpty) {
                    Toast.makeText(this, "Student code not found", Toast.LENGTH_SHORT).show()
                    return@addOnSuccessListener
                }

                val doc = snapshot.documents[0]
                val student = doc.toObject(Student::class.java)
                val storedPassword = student?.password?.trim()
                    ?: doc.getString("password")?.trim()

                if (student == null || storedPassword != password) {
                    Toast.makeText(this, "Invalid student code or password", Toast.LENGTH_SHORT).show()
                    return@addOnSuccessListener
                }

                val resolvedCode = student.studentCode.ifBlank { studentCode }
                val intent = Intent(this, StudentDashboardActivity::class.java).apply {
                    putExtra("STUDENT_CODE", resolvedCode)
                }
                startActivity(intent)
            }
            .addOnFailureListener { e ->
                onDone()
                Toast.makeText(this, "Login error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
}
