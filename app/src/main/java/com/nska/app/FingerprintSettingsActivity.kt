package com.nska.app

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import com.google.android.material.switchmaterial.SwitchMaterial
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.google.firebase.auth.FirebaseAuth
import java.util.concurrent.Executor

class FingerprintSettingsActivity : AppCompatActivity() {

    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }

    private lateinit var tvBiometricStatus: TextView
    private lateinit var tvLinkedAccount: TextView
    private lateinit var switchFingerprintEnabled: SwitchMaterial
    private var tilLinkEmail: TextInputLayout? = null
    private lateinit var etLinkEmail: TextInputEditText
    private var tilLinkPassword: TextInputLayout? = null
    private lateinit var etLinkPassword: TextInputEditText
    private lateinit var btnLinkFingerprintAccount: Button
    private lateinit var btnUnlinkFingerprint: Button
    private lateinit var btnBackFromFingerprint: Button

    private var isUpdatingSwitchProgrammatically: Boolean = false
    private val authenticators: Int =
        BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.BIOMETRIC_WEAK

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_fingerprint_settings)

        bindViews()
        prefillKnownEmail()
        refreshUiState()
        wireListeners()
    }

    override fun onResume() {
        super.onResume()
        refreshUiState()
    }

    private fun findOptionalTextInputLayout(name: String): TextInputLayout? {
        val resId = resources.getIdentifier(name, "id", packageName)
        return if (resId != 0) findViewById(resId) else null
    }

    private fun bindViews() {
        tvBiometricStatus = findViewById(R.id.tvBiometricStatus)
        tvLinkedAccount = findViewById(R.id.tvLinkedAccount)
        switchFingerprintEnabled = findViewById(R.id.switchFingerprintEnabled)
        tilLinkEmail = findOptionalTextInputLayout("tilLinkEmail")
        etLinkEmail = findViewById(R.id.etLinkEmail)
        tilLinkPassword = findOptionalTextInputLayout("tilLinkPassword")
        etLinkPassword = findViewById(R.id.etLinkPassword)
        btnLinkFingerprintAccount = findViewById(R.id.btnLinkFingerprintAccount)
        btnUnlinkFingerprint = findViewById(R.id.btnUnlinkFingerprint)
        btnBackFromFingerprint = findViewById(R.id.btnBackFromFingerprint)
    }

    private fun prefillKnownEmail() {
        val currentEmail = auth.currentUser?.email?.trim().orEmpty()
        val storedEmail = BiometricCredentialStore.getEmail(this).trim()
        val initialEmail = currentEmail.ifBlank { storedEmail }
        if (initialEmail.isNotBlank() && etLinkEmail.text.isNullOrBlank()) {
            etLinkEmail.setText(initialEmail)
        }
    }

    private fun wireListeners() {
        switchFingerprintEnabled.setOnCheckedChangeListener { _, isChecked ->
            if (isUpdatingSwitchProgrammatically) return@setOnCheckedChangeListener

            if (isChecked) {
                if (!canUseBiometrics(showToastIfUnavailable = true)) {
                    setSwitchSilently(false)
                    return@setOnCheckedChangeListener
                }

                val hasLinkedCredentials = BiometricCredentialStore.getEmail(this).isNotBlank() &&
                    BiometricCredentialStore.getPassword(this).isNotBlank()

                if (!hasLinkedCredentials) {
                    setSwitchSilently(false)
                    Toast.makeText(
                        this,
                        "Enter your account email and password below, then tap Verify & Link Fingerprint.",
                        Toast.LENGTH_LONG
                    ).show()
                    return@setOnCheckedChangeListener
                }

                promptFingerprintVerification(
                    title = "Confirm Fingerprint",
                    subtitle = "Verify your fingerprint to enable biometric login",
                    onVerified = {
                        setBiometricEnabledState(true)
                        refreshUiState()
                        Toast.makeText(this, "Fingerprint login enabled.", Toast.LENGTH_SHORT).show()
                    },
                    onCancelOrError = {
                        setSwitchSilently(false)
                        refreshUiState()
                    }
                )
            } else {
                setBiometricEnabledState(false)
                refreshUiState()
                Toast.makeText(this, "Fingerprint login disabled.", Toast.LENGTH_SHORT).show()
            }
        }

        btnLinkFingerprintAccount.setOnClickListener {
            verifyCredentialsAndLinkFingerprint()
        }

        btnUnlinkFingerprint.setOnClickListener {
            clearStoredCredentials()
            setBiometricEnabledState(false)
            etLinkPassword.text?.clear()
            refreshUiState()
            Toast.makeText(this, "Fingerprint account unlinked and disabled.", Toast.LENGTH_SHORT).show()
        }

        btnBackFromFingerprint.setOnClickListener {
            finish()
        }
    }

    private fun verifyCredentialsAndLinkFingerprint() {
        tilLinkEmail?.error = null
        tilLinkPassword?.error = null

        val email = etLinkEmail.text?.toString()?.trim().orEmpty()
        val password = etLinkPassword.text?.toString()?.trim().orEmpty()

        if (email.isEmpty()) {
            tilLinkEmail?.error = "Please enter your account email"
            etLinkEmail.requestFocus()
            return
        }

        if (password.isEmpty()) {
            tilLinkPassword?.error = "Please enter your account password"
            etLinkPassword.requestFocus()
            return
        }

        if (!canUseBiometrics(showToastIfUnavailable = true)) {
            return
        }

        setLoading(true)
        auth.signInWithEmailAndPassword(email, password)
            .addOnSuccessListener { result ->
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                setLoading(false)

                val uid = result.user?.uid ?: auth.currentUser?.uid
                if (uid.isNullOrBlank()) {
                    Toast.makeText(this, "Unable to verify account user ID.", Toast.LENGTH_SHORT).show()
                    return@addOnSuccessListener
                }

                promptFingerprintVerification(
                    title = "Link Fingerprint to Account",
                    subtitle = "Scan your fingerprint to link $email",
                    onVerified = {
                        BiometricCredentialStore.saveUid(this, uid)
                        BiometricCredentialStore.saveCredentials(this, uid, email, password)
                        setBiometricEnabledState(true)
                        etLinkPassword.text?.clear()
                        refreshUiState()
                        Toast.makeText(
                            this,
                            "Fingerprint linked to $email.",
                            Toast.LENGTH_LONG
                        ).show()
                    },
                    onCancelOrError = {
                        refreshUiState()
                    }
                )
            }
            .addOnFailureListener { e ->
                if (isFinishing || isDestroyed) return@addOnFailureListener
                setLoading(false)
                Toast.makeText(
                    this,
                    e.localizedMessage ?: "Account verification failed.",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    private fun promptFingerprintVerification(
        title: String,
        subtitle: String,
        onVerified: () -> Unit,
        onCancelOrError: () -> Unit
    ) {
        val executor: Executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    if (isFinishing || isDestroyed) return
                    onVerified()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    if (isFinishing || isDestroyed) return
                    onCancelOrError()
                    Toast.makeText(this@FingerprintSettingsActivity, errString, Toast.LENGTH_SHORT).show()
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    if (isFinishing || isDestroyed) return
                    Toast.makeText(
                        this@FingerprintSettingsActivity,
                        "Fingerprint not recognized. Try again.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(authenticators)
            .build()

        prompt.authenticate(promptInfo)
    }

    private fun canUseBiometrics(showToastIfUnavailable: Boolean): Boolean {
        val biometricManager = BiometricManager.from(this)
        return when (biometricManager.canAuthenticate(authenticators)) {
            BiometricManager.BIOMETRIC_SUCCESS -> true
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> {
                if (showToastIfUnavailable) {
                    Toast.makeText(this, "No fingerprint sensor found on this device.", Toast.LENGTH_SHORT).show()
                }
                false
            }
            BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> {
                if (showToastIfUnavailable) {
                    Toast.makeText(this, "Fingerprint sensor is currently unavailable.", Toast.LENGTH_SHORT).show()
                }
                false
            }
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> {
                if (showToastIfUnavailable) {
                    Toast.makeText(
                        this,
                        "Please enroll a fingerprint in device settings first.",
                        Toast.LENGTH_LONG
                    ).show()
                }
                false
            }
            else -> {
                if (showToastIfUnavailable) {
                    Toast.makeText(this, "Biometric authentication is unavailable.", Toast.LENGTH_SHORT).show()
                }
                false
            }
        }
    }

    private fun refreshUiState() {
        val biometricManager = BiometricManager.from(this)
        val statusText = when (biometricManager.canAuthenticate(authenticators)) {
            BiometricManager.BIOMETRIC_SUCCESS -> "Status: Fingerprint sensor ready"
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> "Status: No fingerprint sensor on device"
            BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> "Status: Fingerprint sensor unavailable"
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> "Status: No fingerprint enrolled in device settings"
            else -> "Status: Biometric authentication unavailable"
        }
        tvBiometricStatus.text = statusText

        val linkedEmail = BiometricCredentialStore.getEmail(this).trim()
        val hasPassword = BiometricCredentialStore.getPassword(this).isNotBlank()
        tvLinkedAccount.text = if (linkedEmail.isNotBlank() && hasPassword) {
            "Linked Account: $linkedEmail"
        } else if (linkedEmail.isNotBlank()) {
            "Linked Account: $linkedEmail (password missing - re-link required)"
        } else {
            "Linked Account: None"
        }

        val enabled = BiometricCredentialStore.isEnabled(this) && linkedEmail.isNotBlank() && hasPassword
        setSwitchSilently(enabled)
    }

    private fun setBiometricEnabledState(enabled: Boolean) {
        try {
            val method = BiometricCredentialStore::class.java.getMethod(
                "setEnabled",
                android.content.Context::class.java,
                Boolean::class.javaPrimitiveType
            )
            method.invoke(BiometricCredentialStore, this, enabled)
        } catch (_: Exception) {
            getSharedPreferences("biometric_prefs", MODE_PRIVATE)
                .edit()
                .putBoolean("biometric_enabled", enabled)
                .apply()
        }
    }

    private fun setSwitchSilently(checked: Boolean) {
        isUpdatingSwitchProgrammatically = true
        switchFingerprintEnabled.isChecked = checked
        isUpdatingSwitchProgrammatically = false
    }

    private fun clearStoredCredentials() {
        val uid = BiometricCredentialStore.getUid(this)
        BiometricCredentialStore.saveCredentials(this, uid, "", "")
    }

    private fun setLoading(isLoading: Boolean) {
        btnLinkFingerprintAccount.isEnabled = !isLoading
        btnUnlinkFingerprint.isEnabled = !isLoading
        btnBackFromFingerprint.isEnabled = !isLoading
        switchFingerprintEnabled.isEnabled = !isLoading
        btnLinkFingerprintAccount.text = if (isLoading) "VERIFYING..." else "VERIFY & LINK FINGERPRINT"
    }
}
