package com.nska.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import com.google.android.material.textfield.TextInputLayout
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.nska.app.databinding.ActivityLoginBinding
import java.util.Locale
import java.util.concurrent.Executor

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore

    private fun findView(idName: String): View? {
        val id = resources.getIdentifier(idName, "id", packageName)
        return if (id != 0) binding.root.findViewById(id) else null
    }

    private fun btnLogin(): Button? = findView("btnLogin") as? Button
    private fun etEmail(): EditText? = findView("etEmail") as? EditText
    private fun etPassword(): EditText? = findView("etPassword") as? EditText
    private fun tilEmail(): TextInputLayout? = findView("tilEmail") as? TextInputLayout
    private fun tilPassword(): TextInputLayout? = findView("tilPassword") as? TextInputLayout
    private fun tvForgotPassword(): TextView? = findView("tvForgotPassword") as? TextView
    private fun btnCreateAccount(): View? = findView("btnCreateAccount")
    private fun btnFingerprint(): Button? = findView("btnFingerprint") as? Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        val existingUser = auth.currentUser
        if (existingUser != null) {
            routeAuthenticatedUser(existingUser.uid)
            return
        }

        updateFingerprintButtonLabel()

        btnLogin()?.setOnClickListener {
            val email = etEmail()?.text?.toString()?.trim().orEmpty()
            val password = etPassword()?.text?.toString()?.trim().orEmpty()

            tilEmail()?.error = null
            tilPassword()?.error = null

            if (email.isEmpty()) {
                tilEmail()?.error = "Please enter your email"
                etEmail()?.requestFocus()
                return@setOnClickListener
            }

            if (password.isEmpty()) {
                tilPassword()?.error = "Please enter your password"
                etPassword()?.requestFocus()
                return@setOnClickListener
            }

            setLoading(true)

            auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener { result ->
                    if (isFinishing || isDestroyed) return@addOnSuccessListener

                    val uid = result.user?.uid ?: auth.currentUser?.uid
                    if (uid != null) {
                        saveCredentialsForBiometricIfPossible(email, password, uid)
                        routeAuthenticatedUser(uid)
                    } else {
                        setLoading(false)
                        Toast.makeText(this, "Login successful", Toast.LENGTH_SHORT).show()
                        openFallbackAcademyScreen()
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

        tvForgotPassword()?.setOnClickListener {
            handleForgotPassword()
        }

        btnCreateAccount()?.setOnClickListener {
            try {
                startActivity(Intent(this, CreateAccountActivity::class.java))
            } catch (e: Exception) {
                Toast.makeText(
                    this,
                    "Unable to open registration screen",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        btnFingerprint()?.setOnClickListener {
            checkAndShowFingerprint()
        }
    }

    override fun onResume() {
        super.onResume()
        updateFingerprintButtonLabel()
    }

    private fun handleForgotPassword() {
        val email = etEmail()?.text?.toString()?.trim().orEmpty()
        tilEmail()?.error = null
        
