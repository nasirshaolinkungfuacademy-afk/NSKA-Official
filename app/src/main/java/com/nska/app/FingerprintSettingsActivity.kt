package com.nska.app

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth
import java.util.concurrent.Executor

class FingerprintSettingsActivity : AppCompatActivity() {

    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }

    private var tvStatus: TextView? = null
    private var etConfirmPassword: TextInputEditText? = null
    private var btnEnableFingerprint: Button? = null
    private var btnTestFingerprint: Button? = null
    private var btnDisableFingerprint: Button? = null
    private var btnOpenDeviceSettings: Button? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layoutId = resources.getIdentifier("activity_fingerprint_settings", "layout", packageName)
        if (layoutId == 0) {
            Toast.makeText(this, "activity_fingerprint_settings.xml missing", Toast.LENGTH_LONG).show()
            finish()
            return
        }
        setContentView(layoutId)

        bindViews()
        refreshUi()

        btnEnableFingerprint?.setOnClickListener {
            enableFingerprintWithCurrentSession()
        }

        btnTestFingerprint?.setOnClickListener {
            runBiometricCheck(
                title = "Test Fingerprint",
                subtitle = "Apna fingerprint scan kar ke test karein"
            ) {
                Toast.makeText(this, "Fingerprint test successful!", Toast.LENGTH_SHORT).show()
            }
        }

        btnDisableFingerprint?.setOnClickListener {
            BiometricCredentialStore.clear(this)
            refreshUi()
            Toast.makeText(this, "Fingerprint login disable ho gaya.", Toast.LENGTH_SHORT).show()
        }

        btnOpenDeviceSettings?.setOnClickListener {
            openDeviceBiometricSettings()
        }
    }

    override fun onResume() {
        super.onResume()
        refreshUi()
    }

    private fun bindViews() {
        tvStatus = findViewById(resources.getIdentifier("tvFingerprintStatus", "id", packageName))
        etConfirmPassword = findViewById(resources.getIdentifier("etFpConfirmPassword", "id", packageName))
        btnEnableFingerprint = findViewById(resources.getIdentifier("btnEnableFingerprint", "id", packageName))
        btnTestFingerprint = findViewById(resources.getIdentifier("btnTestFingerprint", "id", packageName))
        btnDisableFingerprint = findViewById(resources.getIdentifier("btnDisableFingerprint", "id", packageName))
        btnOpenDeviceSettings = findViewById(resources.getIdentifier("btnOpenDeviceSettings", "id", packageName))
    }

    private fun refreshUi() {
        val enabled = BiometricCredentialStore.isEnabled(this)
        val linkedEmail = BiometricCredentialStore.getEmail(this)
        val sensorState = getSensorStatusText()

        val activeText = if (enabled) {
            "Status: ENABLED (${linkedEmail.ifBlank { "Linked Account" }})"
        } else {
            "Status: DISABLED"
        }

        tvStatus?.text = "$activeText\nDevice:$sensorState"
        btnDisableFingerprint?.isEnabled = enabled
    }

    private fun getSensorStatusText(): String {
        val manager = BiometricManager.from(this)
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL

        return when (manager.canAuthenticate(authenticators)) {
            BiometricManager.BIOMETRIC_SUCCESS -> "Fingerprint ready"
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> "No fingerprint enrolled on device"
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> "No biometric sensor"
            BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> "Sensor unavailable"
            else -> "Check device security settings"
        }
    }

    private fun enableFingerprintWithCurrentSession() {
        val user = auth.currentUser
        val email = user?.email?.trim().orEmpty().ifEmpty { BiometricCredentialStore.getEmail(this) }
        val password = etConfirmPassword?.text?.toString()?.trim().orEmpty()

        if (user == null || email.isEmpty()) {
            Toast.makeText(
                this,
                "Pehle email aur password se login karein.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        if (password.length < 6) {
            etConfirmPassword?.error = "Password darj karein (min 6 chars)"
            etConfirmPassword?.requestFocus()
            return
        }

        runBiometricCheck(
            title = "Set Up Fingerprint Login",
            subtitle = "Fingerprint verify kar ke account link karein"
        ) {
            BiometricCredentialStore.saveCredentials(
                context = this,
                uid = user.uid,
                email = email,
                password = password
            )
            etConfirmPassword?.text?.clear()
            refreshUi()
            Toast.makeText(this, "Fingerprint login set ho gaya!", Toast.LENGTH_SHORT).show()
        }
    }

    private fun runBiometricCheck(
        title: String,
        subtitle: String,
        onVerified: () -> Unit
    ) {
        val manager = BiometricManager.from(this)
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL

        when (manager.canAuthenticate(authenticators)) {
            BiometricManager.BIOMETRIC_SUCCESS -> {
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
                            Toast.makeText(this@FingerprintSettingsActivity, errString, Toast.LENGTH_SHORT).show()
                        }

                        override fun onAuthenticationFailed() {
                            super.onAuthenticationFailed()
                            if (isFinishing || isDestroyed) return
                            Toast.makeText(this@FingerprintSettingsActivity, "Fingerprint match nahi hua.", Toast.LENGTH_SHORT).show()
                        }
                    }
                )

                val promptInfoBuilder = BiometricPrompt.PromptInfo.Builder()
                    .setTitle(title)
                    .setSubtitle(subtitle)

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    promptInfoBuilder.setAllowedAuthenticators(authenticators)
                } else {
                    promptInfoBuilder.setDeviceCredentialAllowed(true)
                }

                prompt.authenticate(promptInfoBuilder.build())
            }

            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> {
                Toast.makeText(
                    this,
                    "Device mein pehle fingerprint enroll karein.",
                    Toast.LENGTH_LONG
                ).show()
                openDeviceBiometricSettings()
            }

            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> {
                Toast.makeText(
                    this,
                    "Is device par biometric sensor mojood nahi hai.",
                    Toast.LENGTH_LONG
                ).show()
            }

            BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> {
                Toast.makeText(
                    this,
                    "Biometric sensor abhi available nahi hai.",
                    Toast.LENGTH_LONG
                ).show()
            }

            else -> {
                Toast.makeText(
                    this,
                    "Device security settings check karein.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun openDeviceBiometricSettings() {
        val intents = listOf(
            Intent(Settings.ACTION_BIOMETRIC_ENROLL),
            Intent(Settings.ACTION_FINGERPRINT_ENROLL),
            Intent(Settings.ACTION_SECURITY_SETTINGS),
            Intent(Settings.ACTION_SETTINGS)
        )

        for (intent in intents) {
            try {
                startActivity(intent)
                return
            } catch (_: Exception) {
                // Try next fallback settings intent
            }
        }
    }
}
