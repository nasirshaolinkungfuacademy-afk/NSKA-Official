package com.nska.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.nska.app.databinding.ActivityCreateAccountBinding

class CreateAccountActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCreateAccountBinding
    private var auth: FirebaseAuth? = null
    private var db: FirebaseFirestore? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            binding = ActivityCreateAccountBinding.inflate(layoutInflater)
            setContentView(binding.root)
        } catch (e: Exception) {
            Toast.makeText(this, "Layout error: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        try {
            auth = FirebaseAuth.getInstance()
            db = FirebaseFirestore.getInstance()
        } catch (e: Exception) {
            Toast.makeText(this, "Firebase init error: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
        }

        binding.btnCreate.setOnClickListener {
            try {
                handleCreateAccount()
            } catch (e: Exception) {
                setLoading(false)
                Toast.makeText(this, "Action error: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
            }
        }

        binding.tvLogin.setOnClickListener {
            try {
                startActivity(Intent(this, LoginActivity::class.java))
                finish()
            } catch (e: Exception) {
                Toast.makeText(this, "Unable to open login screen", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun handleCreateAccount() {
        val name = binding.etName.text?.toString()?.trim().orEmpty()
        val academyName = binding.etAcademyName.text?.toString()?.trim().orEmpty()
        val email = binding.etEmail.text?.toString()?.trim().orEmpty()
        val password = binding.etPassword.text?.toString()?.trim().orEmpty()

        binding.etName.error = null
        binding.etAcademyName.error = null
        binding.etEmail.error = null
        binding.etPassword.error = null

        if (name.isEmpty()) {
            binding.etName.error = "Please enter your name"
            binding.etName.requestFocus()
            return
        }

        if (academyName.isEmpty()) {
            binding.etAcademyName.error = "Please enter your academy name"
            binding.etAcademyName.requestFocus()
            return
        }

        if (email.isEmpty()) {
            binding.etEmail.error = "Please enter your email"
            binding.etEmail.requestFocus()
            return
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.etEmail.error = "Please enter a valid email address"
            binding.etEmail.requestFocus()
            return
        }

        if (password.length < 6) {
            binding.etPassword.error = "Password must be at least 6 characters"
            binding.etPassword.requestFocus()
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
                        cacheAcademyName(academyName)
                        navigateToMainAfterCreate()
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
        cacheAcademyName(academyName)

        val firestore = db
        if (firestore == null) {
            navigateToMainAfterCreate()
            return
        }

        val userProfileData = hashMapOf(
            "uid" to uid,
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
                            "academyName" to academyName,
                            "ownerName" to ownerName,
                            "ownerUid" to uid,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    .addOnCompleteListener(this) {
                        if (isFinishing || isDestroyed) return@addOnCompleteListener
                        navigateToMainAfterCreate()
                    }
            }
    }

    private fun cacheAcademyName(academyName: String) {
        getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString("academy_name", academyName)
            .apply()
    }

    private fun navigateToMainAfterCreate() {
        setLoading(false)
        Toast.makeText(this, "Account created successfully!", Toast.LENGTH_SHORT).show()
        try {
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        } catch (e: Exception) {
            Toast.makeText(this, "Unable to open dashboard: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }

    private fun setLoading(isLoading: Boolean) {
        binding.btnCreate.isEnabled = !isLoading
        binding.tvLogin.isEnabled = !isLoading
        binding.btnCreate.text = if (isLoading) "CREATING ACCOUNT..." else "CREATE ACCOUNT"
    }
}
