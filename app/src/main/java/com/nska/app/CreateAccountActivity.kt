package com.nska.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

class CreateAccountActivity : AppCompatActivity() {

    private var auth: FirebaseAuth? = null
    private var db: FirebaseFirestore? = null

    private var btnCreate: Button? = null
    private var tvLogin: TextView? = null
    private var etName: EditText? = null
    private var etAcademyName: EditText? = null
    private var etEmail: EditText? = null
    private var etPassword: EditText? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            val layoutId = resources.getIdentifier("activity_create_account", "layout", packageName)
            if (layoutId == 0) {
                Toast.makeText(this, "Layout not found", Toast.LENGTH_LONG).show()
                finish()
                return
            }
            setContentView(layoutId)
        } catch (e: Exception) {
            Toast.makeText(this, "Layout error: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        bindViews()

        try {
            auth = FirebaseAuth.getInstance()
            db = FirebaseFirestore.getInstance()
        } catch (e: Exception) {
            Toast.makeText(this, "Firebase init error: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
        }

        btnCreate?.setOnClickListener {
            try {
                handleCreateAccount()
            } catch (e: Exception) {
                setLoading(false)
                Toast.makeText(this, "Action error: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
            }
        }

        tvLogin?.setOnClickListener {
            try {
                startActivity(Intent(this, LoginActivity::class.java))
                finish()
            } catch (e: Exception) {
                Toast.makeText(this, "Unable to open login screen", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun findViewByName(name: String): View? {
        val id = resources.getIdentifier(name, "id", packageName)
        return if (id != 0) findViewById(id) else null
    }

    private fun bindViews() {
        btnCreate = findViewByName("btnCreate") as? Button
        tvLogin = findViewByName("tvLogin") as? TextView
        etName = findViewByName("etName") as? EditText
        etAcademyName = findViewByName("etAcademyName") as? EditText
        etEmail = findViewByName("etEmail") as? EditText
        etPassword = findViewByName("etPassword") as? EditText
    }

    private fun handleCreateAccount() {
        val name = etName?.text?.toString()?.trim().orEmpty()
        val academyName = etAcademyName?.text?.toString()?.trim().orEmpty()
        val email = etEmail?.text?.toString()?.trim().orEmpty()
        val password = etPassword?.text?.toString()?.trim().orEmpty()

        etName?.error = null
        etAcademyName?.error = null
        etEmail?.error = null
        etPassword?.error = null

        if (name.isEmpty()) {
            etName?.error = "Please enter your name"
            etName?.requestFocus()
            return
        }

        if (academyName.isEmpty()) {
            etAcademyName?.error = "Please enter your academy name"
            etAcademyName?.requestFocus()
            return
        }

        if (email.isEmpty()) {
            etEmail?.error = "Please enter your email"
            etEmail?.requestFocus()
            return
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail?.error = "Please enter a valid email address"
            etEmail?.requestFocus()
            return
        }

        if (password.length < 6) {
            etPassword?.error = "Password must be at least 6 characters"
            etPassword?.requestFocus()
            return
        }

        val firebaseAuth = auth ?: run {
            Toast.makeText(this, "Authentication service unavailable", Toast.LENGTH_LONG).show()
            return
        }

        setLoading(true)
        firebaseAuth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener(this) { task ->
                if (isFinishing || isDestroyed) return@addOnCompleteListener

                if (task.isSuccessful) {
                    val user = firebaseAuth.currentUser
                    if (user != null) {
                        val profileUpdates = UserProfileChangeRequest.Builder()
                            .setDisplayName(name)
                            .build()

                        user.updateProfile(profileUpdates).addOnCompleteListener(this) {
                            if (isFinishing || isDestroyed) return@addOnCompleteListener
                            saveAcademyProfile(user.uid, name, academyName, email)
                        }
                    } else {
                        cacheAcademyPrefs(academyId = "", academyName = academyName, role = UserRole.COACH.value)
                        navigateAfterCreate(uid = null)
                    }
                } else {
                    setLoading(false)
                    val errorMsg = task.exception?.localizedMessage ?: "Failed to create account"
                    Toast.makeText(this, "Error: $errorMsg", Toast.LENGTH_LONG).show()
                }
            }
    }

    private fun saveAcademyProfile(
        uid: String,
        ownerName: String,
        academyName: String,
        email: String
    ) {
        val assignedRole = UserRole.COACH.value
        cacheAcademyPrefs(academyId = uid, academyName = academyName, role = assignedRole)

        val firestore = db
        if (firestore == null) {
            navigateAfterCreate(uid)
            return
        }

        val userProfileData = hashMapOf(
            "uid" to uid,
            "role" to assignedRole,
            "academyId" to uid,
            "ownerName" to ownerName,
            "academyName" to academyName,
            "email" to email,
            "createdAt" to FieldValue.serverTimestamp()
        )

        firestore.collection("users")
            .document(uid)
            .set(userProfileData)
            .addOnCompleteListener(this) {
                if (isFinishing || isDestroyed) return@addOnCompleteListener

                firestore.collection("academies")
                    .document(uid)
                    .set(
                        hashMapOf(
                            "academyId" to uid,
                            "academyName" to academyName,
                            "ownerName" to ownerName,
                            "ownerUid" to uid,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    .addOnCompleteListener(this) {
                        if (isFinishing || isDestroyed) return@addOnCompleteListener
                        navigateAfterCreate(uid)
                    }
            }
    }

    private fun cacheAcademyPrefs(academyId: String, academyName: String, role: String) {
        getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString("academy_id", academyId)
            .putString("academy_name", academyName)
            .putString("user_role", role)
            .apply()
    }

    private fun navigateAfterCreate(uid: String?) {
        val firestore = db
        if (!uid.isNullOrBlank() && firestore != null) {
            RoleRouter.routeUser(this, uid, firestore) { success ->
                if (isFinishing || isDestroyed) return@routeUser
                setLoading(false)
                if (success) {
                    Toast.makeText(this, "Account created successfully!", Toast.LENGTH_SHORT).show()
                } else {
                    fallbackToMain()
                }
            }
        } else {
            setLoading(false)
            fallbackToMain()
        }
    }

    private fun fallbackToMain() {
        Toast.makeText(this, "Account created successfully!", Toast.LENGTH_SHORT).show()
        try {
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        } catch (e: Exception) {
            Toast.makeText(this, "Unable to open dashboard: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }

    private fun setLoading(isLoading: Boolean) {
        btnCreate?.isEnabled = !isLoading
        tvLogin?.isEnabled = !isLoading
        btnCreate?.text = if (isLoading) "CREATING ACCOUNT..." else "CREATE ACCOUNT"
    }
}
