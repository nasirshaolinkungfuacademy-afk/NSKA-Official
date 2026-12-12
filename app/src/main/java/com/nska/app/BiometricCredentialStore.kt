package com.nska.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.nska.app.databinding.ActivityLoginBinding
import java.util.concurrent.Executor

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        updateFingerprintButtonLabel()

        binding.btnLogin.setOnClickListener {
            val email = binding.etEmail.text?.toString()?.trim().orEmpty()
            val password = binding.etPassword.text?.toString()?.trim().orEmpty()

            binding.tilEmail.error = null
            binding.tilPassword.error = null

            if (email.isEmpty()) {
                binding.tilEmail.error = "Please enter your email"
                binding.etEmail.requestFocus()
                return@setOnClickListener
            }

            if (password.isEmpty()) {
                binding.tilPassword.error = "Please enter your password"
                binding.etPassword.requestFocus()
                return@setOnClickListener
            }

            setLoading(true)
            auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener { result ->
                    if (isFinishing || isDestroyed) return@addOnSuccessListener
                    val uid = result.user?.uid ?: auth.currentUser?.uid
                    if (uid != null) {
                        routeAuthenticatedUser(uid)
                    } else {
                        setLoading(false)
                        Toast.makeText(this, "Login successful", Toast.LENGTH_SHORT).show()
                        openFallbackMainScreen()
                    }
                }
                .addOnFailureListener { e ->
                    if (isFinishing || isDestroyed) return@addOnFailureListener
                    setLoading(false)
                    Toast.makeText(
                        this,
                        e.localizedMessage ?: "Login failed",
                        Toast.LENGTH_LONG
                    ).show()
                }
        }

        binding.btnCreateAccount.setOnClickListener {
            try {
                startActivity(Intent(this, CreateAccountActivity::class.java))
            } catch (e: Exception) {
                Toast.makeText(this, "Unable to open registration screen", Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnFingerprint.setOnClickListener {
            checkAndShowFingerprint()
        }
    }

    override fun onResume() {
        super.onResume()
        updateFingerprintButtonLabel()
    }

    private fun updateFingerprintButtonLabel() {
        binding.btnFingerprint.text = if (BiometricCredentialStore.isEnabled(this)) {
            "FINGERPRINT LOGIN"
        } else {
            "FINGERPRINT LOGIN (SETUP AFTER LOGIN)"
        }
    }

    private fun routeAuthenticatedUser(uid: String) {
        RoleRouter.routeUser(this, uid, db) { success ->
            if (isFinishing || isDestroyed) return@routeUser
            if (success) {
                setLoading(false)
                return@routeUser
            }
            loadFallbackSessionAndOpenMain(uid)
        }
    }

    private fun loadFallbackSessionAndOpenMain(uid: String) {
        db.collection("users")
            .document(uid)
            .get()
            .addOnSuccessListener { doc ->
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                val academyId = doc.getString("academyId")?.trim().orEmpty().ifEmpty { uid }
                val academyName = doc.getString("academyName")?.trim().orEmpty()
                if (academyName.isNotEmpty()) {
                    cacheFallbackSession(academyId, academyName)
                    setLoading(false)
                    openFallbackMainScreen()
                } else {
                    loadFromAcademiesFallback(uid, academyId)
                }
            }
            .addOnFailureListener {
                if (isFinishing || isDestroyed) return@addOnFailureListener
                loadFromAcademiesFallback(uid, uid)
            }
    }

    private fun loadFromAcademiesFallback(uid: String, academyId: String) {
        db.collection("academies")
            .document(academyId.ifBlank { uid })
            .get()
            .addOnSuccessListener { doc ->
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                val academyName = doc.getString("academyName")?.trim().orEmpty()
                cacheFallbackSession(
                    academyId = academyId.ifBlank { uid },
                    academyName = academyName.ifEmpty
                    
