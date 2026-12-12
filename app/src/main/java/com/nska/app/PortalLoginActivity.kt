package com.nska.app.ui

import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.nska.app.databinding.ActivityPortalLoginBinding

class PortalLoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPortalLoginBinding
    private val auth by lazy { FirebaseAuth.getInstance() }
    private val firestore by lazy { FirebaseFirestore.getInstance() }

    private var activeRole: String = "COACH"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPortalLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        activeRole = intent.getStringExtra(RoleSelectionActivity.EXTRA_USER_ROLE) ?: "COACH"
        setupRoleUi(activeRole)

        binding.btnBack.setOnClickListener { finish() }

        binding.btnGoRegister.setOnClickListener {
            startActivity(Intent(this, RegisterBranchActivity::class.java))
        }

        binding.btnLoginSubmit.setOnClickListener {
            attemptLogin()
        }
    }

    private fun setupRoleUi(role: String) {
        when (role) {
            "STUDENT" -> {
                binding.tvRoleBadge.text = "STUDENT / WARRIOR PORTAL"
                binding.tvLoginTitle.text = "Warrior Login"
                binding.tvLoginSubtitle.text = "Sign in with your Student ID and Access PIN"
                binding.tilPrimaryId.hint = "Student ID (e.g. NSKA-0001)"
                binding.etPrimaryId.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
                binding.tilPassword.hint = "Access PIN / Password"
            }
            "ACADEMY" -> {
                binding.tvRoleBadge.text = "ACADEMY OWNER PORTAL"
                binding.tvLoginTitle.text = "Academy Command Login"
                binding.tvLoginSubtitle.text = "Sign in with your registered academy email"
                binding.tilPrimaryId.hint = "Academy Email"
                binding.etPrimaryId.inputType = InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
                binding.tilPassword.hint = "Password"
            }
            else -> {
                binding.tvRoleBadge.text = "COACH / INSTRUCTOR PORTAL"
                binding.tvLoginTitle.text = "Coach Login"
                binding.tvLoginSubtitle.text = "Sign in with your instructor credentials"
                binding.tilPrimaryId.hint = "Coach Email"
                binding.etPrimaryId.inputType = InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
                binding.tilPassword.hint = "Password"
            }
        }
    }

    private fun attemptLogin() {
        val primaryInput = binding.etPrimaryId.text?.toString()?.trim().orEmpty()
        val password = binding.etPassword.text?.toString().orEmpty()

        if (primaryInput.isEmpty()) {
            binding.tilPrimaryId.error = "Required field"
            return
        }
        binding.tilPrimaryId.error = null

        if (password.isEmpty()) {
            binding.tilPassword.error = "Required field"
            return
        }
        binding.tilPassword.error = null

        binding.btnLoginSubmit.isEnabled = false

        if (activeRole == "STUDENT") {
            loginStudentById(primaryInput, password)
        } else {
            loginWithEmailAndPassword(primaryInput, password)
        }
    }

    private fun loginWithEmailAndPassword(email: String, password: String) {
        auth.signInWithEmailAndPassword(email, password)
            .addOnSuccessListener { result ->
                binding.btnLoginSubmit.isEnabled = true
                val uid = result.user?.uid.orEmpty()
                val targetActivity = if (activeRole == "ACADEMY") {
                    AcademyDashboardActivity::class.java
                } else {
                    CoachDashboardActivity::class.java
                }
                startActivity(
                    Intent(this, targetActivity).apply {
                        putExtra("EXTRA_USER_UID", uid)
                        putExtra("EXTRA_USER_ROLE", activeRole)
                    }
                )
                finish()
            }
            .addOnFailureListener { e ->
                binding.btnLoginSubmit.isEnabled = true
                Toast.makeText(this, "Login failed: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }

    private fun loginStudentById(studentCode: String, pin: String) {
        firestore.collectionGroup("students")
            .whereEqualTo("studentCode", studentCode)
            .limit(1)
            .get()
            .addOnSuccessListener { snapshot ->
                binding.btnLoginSubmit.isEnabled = true
                val doc = snapshot.documents.firstOrNull()
                if (doc == null) {
                    Toast.makeText(this, "Student ID not found", Toast.LENGTH_SHORT).show()
                    return@addOnSuccessListener
                }

                val savedPin = doc.getString("accessPin") ?: "1234"
                if (pin != savedPin) {
                    binding.tilPassword.error = "Invalid Access PIN"
                    return@addOnSuccessListener
                }

                val studentId = doc.getString("id") ?: doc.id
                val studentName = doc.getString("fullName") ?: "Warrior"
                startActivity(
                    Intent(this, StudentDashboardActivity::class.java).apply {
                        putExtra("EXTRA_STUDENT_ID", studentId)
                        putExtra("EXTRA_STUDENT_CODE", studentCode)
                        putExtra("EXTRA_STUDENT_NAME", studentName)
                    }
                )
                finish()
            }
            .addOnFailureListener { e ->
                binding.btnLoginSubmit.isEnabled = true
                Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }
}
