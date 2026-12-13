package com.nska.app

import android.content.Intent
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.textfield.TextInputLayout
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.nska.app.databinding.ActivityPortalLoginBinding
import java.util.Locale

class PortalLoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPortalLoginBinding
    private val auth by lazy { FirebaseAuth.getInstance() }
    private val firestore by lazy { FirebaseFirestore.getInstance() }

    private var activeRole: String = "COACH"

    private fun findViewByName(idName: String): View? {
        val id = resources.getIdentifier(idName, "id", packageName)
        return if (id != 0) binding.root.findViewById(id) else null
    }

    private fun tvRoleBadge(): TextView? = findViewByName("tvRoleBadge") as? TextView
    private fun tvLoginTitle(): TextView? = findViewByName("tvLoginTitle") as? TextView
    private fun tvLoginSubtitle(): TextView? = findViewByName("tvLoginSubtitle") as? TextView
    private fun tilPrimaryId(): TextInputLayout? = findViewByName("tilPrimaryId") as? TextInputLayout
    private fun etPrimaryId(): EditText? = findViewByName("etPrimaryId") as? EditText
    private fun tilPassword(): TextInputLayout? = findViewByName("tilPassword") as? TextInputLayout
    private fun etPassword(): EditText? = findViewByName("etPassword") as? EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPortalLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        activeRole = intent.getStringExtra("EXTRA_USER_ROLE")?.trim()?.uppercase(Locale.US)
            ?: intent.getStringExtra("role")?.trim()?.uppercase(Locale.US)
            ?: "COACH"

        setupRoleUi(activeRole)

        findViewByName("btnBack")?.setOnClickListener { finish() }

        findViewByName("btnGoRegister")?.setOnClickListener {
            openScreen("RegisterBranchActivity")
        }

        findViewByName("btnLoginSubmit")?.setOnClickListener {
            attemptLogin()
        }
    }

    private fun setupRoleUi(role: String) {
        when (role) {
            "STUDENT" -> {
                tvRoleBadge()?.text = "STUDENT / WARRIOR PORTAL"
                tvLoginTitle()?.text = "Warrior Login"
                tvLoginSubtitle()?.text = "Sign in with your Student ID and Access PIN"
                tilPrimaryId()?.hint = "Student ID (e.g. NSKA-0001)"
                etPrimaryId()?.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
                tilPassword()?.hint = "Access PIN / Password"
            }
            "ACADEMY" -> {
                tvRoleBadge()?.text = "ACADEMY OWNER PORTAL"
                tvLoginTitle()?.text = "Academy Command Login"
                tvLoginSubtitle()?.text = "Sign in with your registered academy email"
                tilPrimaryId()?.hint = "Academy Email"
                etPrimaryId()?.inputType = InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
                tilPassword()?.hint = "Password"
            }
            else -> {
                tvRoleBadge()?.text = "COACH / INSTRUCTOR PORTAL"
                tvLoginTitle()?.text = "Coach Login"
                tvLoginSubtitle()?.text = "Sign in with your instructor credentials"
                tilPrimaryId()?.hint = "Coach Email"
                etPrimaryId()?.inputType = InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
                tilPassword()?.hint = "Password"
            }
        }
    }

    private fun attemptLogin() {
        val primaryInput = etPrimaryId()?.text?.toString()?.trim().orEmpty()
        val password = etPassword()?.text?.toString()?.trim().orEmpty()

        tilPrimaryId()?.error = null
        tilPassword()?.error = null

        if (primaryInput.isEmpty()) {
            tilPrimaryId()?.error = "Required field"
            etPrimaryId()?.requestFocus()
            return
        }

        if (password.isEmpty()) {
            tilPassword()?.error = "Required field"
            etPassword()?.requestFocus()
            return
        }

        if (activeRole == "STUDENT" && !primaryInput.contains("@")) {
            firestore.collectionGroup("students")
                .whereEqualTo("studentCode", primaryInput)
                .limit(1)
                .get()
                .addOnSuccessListener { snap ->
                    if (isFinishing || isDestroyed) return@addOnSuccessListener
                    val doc = snap.documents.firstOrNull()
                    if (doc == null) {
                        Toast.makeText(this, "Student ID not found", Toast.LENGTH_SHORT).show()
                        return@addOnSuccessListener
                    }
                    val email = doc.getString("email")?.trim().orEmpty()
                    if (email.isNotBlank()) {
                        signInWithEmail(email, password)
                    } else {
                        val studentId = doc.getString("id")?.trim().orEmpty().ifEmpty { doc.id }
                        val code = doc.getString("studentCode")?.trim().orEmpty()
                        val name = doc.getString("fullName")?.trim().orEmpty()
                        startActivity(
                            Intent(this, StudentDashboardActivity::class.java).apply {
                                putExtra("EXTRA_STUDENT_ID", studentId)
                                putExtra("EXTRA_STUDENT_CODE", code)
                                putExtra("EXTRA_STUDENT_NAME", name)
                            }
                        )
                        finish()
                    }
                }
                .addOnFailureListener { e ->
                    if (isFinishing || isDestroyed) return@addOnFailureListener
                    Toast.makeText(this, e.localizedMessage ?: "Lookup failed", Toast.LENGTH_LONG).show()
                }
            return
        }

        signInWithEmail(primaryInput, password)
    }

    private fun signInWithEmail(email: String, password: String) {
        auth.signInWithEmailAndPassword(email, password)
            .addOnSuccessListener {
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                Toast.makeText(this, "Login successful", Toast.LENGTH_SHORT).show()
                when (activeRole) {
                    "STUDENT" -> startActivity(Intent(this, StudentDashboardActivity::class.java))
                    "ACADEMY" -> startActivity(Intent(this, AcademyDashboardActivity::class.java))
                    else -> startActivity(Intent(this, MainActivity::class.java))
                }
                finish()
            }
            .addOnFailureListener { e ->
                if (isFinishing || isDestroyed) return@addOnFailureListener
                Toast.makeText(this, e.localizedMessage ?: "Login failed", Toast.LENGTH_LONG).show()
            }
    }

    private fun openScreen(simpleClassName: String) {
        for (pkg in listOf("com.nska.app", "com.nska.app.ui")) {
            try {
                val clazz = Class.forName("$pkg.$simpleClassName")
                startActivity(Intent(this, clazz))
                return
            } catch (_: ClassNotFoundException) {
            }
        }
        Toast.makeText(this, "$simpleClassName not available", Toast.LENGTH_SHORT).show()
    }
}
