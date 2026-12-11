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
                    DataHelper.ensureCurrentOwner()
                    val uid = result.user?.uid ?: auth.currentUser?.uid
                    if (uid != null) {
                        loadAcademyAndOpenMain(uid)
                    } else {
                        setLoading(false)
                        Toast.makeText(this, "Login successful", Toast.LENGTH_SHORT).show()
                        openMainScreen()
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

    private fun loadAcademyAndOpenMain(uid: String) {
        db.collection("users")
            .document(uid)
            .get()
            .addOnSuccessListener { doc ->
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                val academyName = doc.getString("academyName")?.trim().orEmpty()
                if (academyName.isNotEmpty()) {
                    cacheAcademySession(uid, academyName)
                    setLoading(false)
                    openMainScreen()
                } else {
                    loadFromAcademiesFallback(uid)
                }
            }
            .addOnFailureListener {
                if (isFinishing || isDestroyed) return@addOnFailureListener
                loadFromAcademiesFallback(uid)
            }
    }

    private fun loadFromAcademiesFallback(uid: String) {
        db.collection("academies")
            .document(uid)
            .get()
            .addOnSuccessListener { doc ->
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                val academyName = doc.getString("academyName")?.trim().orEmpty()
                cacheAcademySession(uid, academyName.ifEmpty { "Universal Warrior Academy" })
                setLoading(false)
                openMainScreen()
            }
            .addOnFailureListener {
                if (isFinishing || isDestroyed) return@addOnFailureListener
                cacheAcademySession(uid, "Universal Warrior Academy")
                setLoading(false)
                openMainScreen()
            }
    }

    private fun cacheAcademySession(uid: String, academyName: String) {
        getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString("academy_id", uid)
            .putString("academy_name", academyName)
            .apply()
    }

    private fun setLoading(isLoading: Boolean) {
        binding.btnLogin.isEnabled = !isLoading
        binding.btnCreateAccount.isEnabled = !isLoading
        binding.btnFingerprint.isEnabled = !isLoading
        binding.btnLogin.text = if (isLoading) "LOGGING IN..." else "LOGIN"
    }

    private fun openMainScreen() {
        try {
            val intent = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(intent)
            finish()
        } catch (e: Exception) {
            Toast.makeText(this, "Unable to open dashboard", Toast.LENGTH_SHORT).show()
        }
    }

    private fun checkAndShowFingerprint() {
        val biometricManager = BiometricManager.from(this)
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL

        when (biometricManager.canAuthenticate(authenticators)) {
            BiometricManager.BIOMETRIC_SUCCESS -> showFingerprintPrompt(authenticators)
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE ->
                Toast.makeText(this, "No fingerprint sensor found on this device", Toast.LENGTH_SHORT).show()
            BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE ->
                Toast.makeText(this, "Fingerprint sensor is currently unavailable", Toast.LENGTH_SHORT).show()
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED ->
                Toast.makeText(this, "Please enroll a fingerprint in device settings first", Toast.LENGTH_LONG).show()
            else ->
                Toast.makeText(this, "Biometric login is currently unavailable", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showFingerprintPrompt(authenticators: Int) {
        val executor: Executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    if (isFinishing || isDestroyed) return
                    DataHelper.ensureCurrentOwner()
                    val currentUser = auth.currentUser
                    if (currentUser != null) {
                        setLoading(true)
                        loadAcademyAndOpenMain(currentUser.uid)
                    } else {
                        Toast.makeText(
                            this@LoginActivity,
                            "Please sign in with email and password once to link your academy",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    if (isFinishing || isDestroyed) return
                    Toast.makeText(this@LoginActivity, errString, Toast.LENGTH_SHORT).show()
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    if (isFinishing || isDestroyed) return
                    Toast.makeText(this@LoginActivity, "Fingerprint not recognized", Toast.LENGTH_SHORT).show()
                }
            }
        )

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Universal Warrior Biometric Login")
            .setSubtitle("Touch the sensor to access your academy")
            .setAllowedAuthenticators(authenticators)
            .build()

        prompt.authenticate(promptInfo)
    }
}
