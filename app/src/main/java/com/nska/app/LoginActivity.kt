package com.nska.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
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
import com.nska.app.ui.PortalLoginActivity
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

    private fun firstAvailableView(vararg idNames: String): View? {
        for (name in idNames) {
            val v = findView(name)
            if (v != null) return v
        }
        return null
    }

    private fun findViewByExactText(root: View, targetText: String): View? {
        if (root is TextView) {
            val current = root.text?.toString()?.trim().orEmpty()
            if (current.equals(targetText, ignoreCase = true)) {
                return root
            }
        }
        if (root is ViewGroup) {
            for (i in 0 until root.childCount) {
                val found = findViewByExactText(root.getChildAt(i), targetText)
                if (found != null) return found
            }
        }
        return null
    }

    private fun findFirstEditText(root: View): EditText? {
        if (root is EditText) return root
        if (root is ViewGroup) {
            for (i in 0 until root.childCount) {
                val found = findFirstEditText(root.getChildAt(i))
                if (found != null) return found
            }
        }
        return null
    }

    private fun btnLogin(): Button? {
        val v = firstAvailableView("btnLogin", "btnSignIn", "btnCommandCenter", "btnLoginCommandCenter")
        return (v as? Button) ?: (findViewByExactText(binding.root, "SIGN IN TO COMMAND CENTER") as? Button)
    }

    private fun btnStudentCoachPortal(): View? {
        return firstAvailableView("btnStudentCoachPortal", "btnPortal", "btnStudentPortal", "btnCoachPortal")
            ?: findViewByExactText(binding.root, "STUDENT / COACH PORTAL")
    }

    private fun etEmail(): EditText? {
        val v = firstAvailableView("etEmail", "etIdentifier", "etUserId", "etLoginId", "etEmailOrId")
        return (v as? EditText) ?: findFirstEditText(binding.root)
    }

    private fun etPassword(): EditText? {
        val v = firstAvailableView("etPassword", "etPass") as? EditText
        if (v != null) return v
        val allEdits = mutableListOf<EditText>()
        collectEditTexts(binding.root, allEdits)
        return allEdits.getOrNull(1)
    }

    private fun collectEditTexts(view: View, out: MutableList<EditText>) {
        if (view is EditText) {
            out.add(view)
        } else if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                collectEditTexts(view.getChildAt(i), out)
            }
        }
    }

    private fun tilEmail(): TextInputLayout? =
        firstAvailableView("tilEmail", "tilIdentifier", "tilUserId", "tilLoginId") as? TextInputLayout

    private fun tilPassword(): TextInputLayout? =
        firstAvailableView("tilPassword", "tilPass") as? TextInputLayout

    private fun tvForgotPassword(): TextView? =
        firstAvailableView("tvForgotPassword", "btnForgotPassword") as? TextView

    private fun btnCreateAccount(): View? {
        return firstAvailableView("btnCreateAccount", "btnRegister", "tvRegister", "tvCreateAccount", "btnRegisterWarrior")
            ?: findViewByExactText(binding.root, "NEW ACCOUNT? REGISTER WARRIOR")
    }

    private fun btnFingerprint(): Button? =
        firstAvailableView("btnFingerprint", "btnBiometric") as? Button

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

        btnStudentCoachPortal()?.setOnClickListener {
            try {
                startActivity(Intent(this, PortalLoginActivity::class.java))
            } catch (e: Exception) {
                Toast.makeText(
                    this,
                    "Unable to open student/coach portal",
                    Toast.LENGTH_SHORT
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

        if (email.isEmpty()) {
            tilEmail()?.error = "Enter your email first to reset password"
            etEmail()?.requestFocus()
            return
        }

        setLoading(true)

        auth.sendPasswordResetEmail(email)
            .addOnSuccessListener {
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                setLoading(false)
                Toast.makeText(
                    this,
                    "Password reset link sent to $email. Check inbox or spam.",
                    Toast.LENGTH_LONG
                ).show()
            }
            .addOnFailureListener { e ->
                if (isFinishing || isDestroyed) return@addOnFailureListener
                setLoading(false)
                Toast.makeText(
                    this,
                    e.localizedMessage ?: "Failed to send reset email",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    private fun saveCredentialsForBiometricIfPossible(
        email: String,
        password: String,
        uid: String
    ) {
        BiometricCredentialStore.saveUid(this, uid)
        if (BiometricCredentialStore.isEnabled(this)) {
            BiometricCredentialStore.saveCredentials(this, uid, email, password)
        }
    }

    private fun updateFingerprintButtonLabel() {
        val hasStoredAccount =
            BiometricCredentialStore.getEmail(this).isNotBlank() &&
                BiometricCredentialStore.getPassword(this).isNotBlank()

        btnFingerprint()?.text =
            if (BiometricCredentialStore.isEnabled(this) && hasStoredAccount) {
                "FINGERPRINT LOGIN"
            } else if (BiometricCredentialStore.isEnabled(this)) {
                "FINGERPRINT LOGIN (LINK ACCOUNT)"
            } else {
                "FINGERPRINT LOGIN (SETUP AFTER LOGIN)"
            }
    }

    private fun routeAuthenticatedUser(uid: String) {
        RoleRouter.routeUser(this, uid, db) { success ->
            if (isFinishing || isDestroyed) return@routeUser
            if (success) {
                return@routeUser
            }
            loadFallbackSessionAndOpenDashboard(uid)
        }
    }

    private fun loadFallbackSessionAndOpenDashboard(uid: String) {
        db.collection("users")
            .document(uid)
            .get()
            .addOnSuccessListener { doc ->
                if (isFinishing || isDestroyed) return@addOnSuccessListener

                val role = doc.getString("role")
                    ?.trim()
                    ?.lowercase(Locale.US)
                    .orEmpty()

                val academyId = doc.getString("academyId")
                    ?.trim()
                    .orEmpty()
                    .ifEmpty { uid }

                val academyName = doc.getString("academyName")
                    ?.trim()
                    .orEmpty()

                val studentId = doc.getString("studentId")
                    ?.trim()
                    .orEmpty()

                getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
                    .edit()
                    .putString("academy_id", academyId)
                    .putString("user_role", role)
                    .putString("student_id", studentId)
                    .apply()

                setLoading(false)

                when (role) {
                    "student" -> openFallbackStudentScreen()
                    "coach", "instructor", "sifu" -> {
                        cacheFallbackSession(
                            academyId,
                            academyName.ifEmpty {
                                "Universal Warrior"
                            }
                        )
                        openFallbackCoachScreen()
                    }
                    else -> {
                        cacheFallbackSession(
                            academyId,
                            academyName.ifEmpty {
                                "Universal Warrior"
                            }
                        )
                        openFallbackAcademyScreen()
                    }
                }
            }
            .addOnFailureListener {
                if (isFinishing || isDestroyed) return@addOnFailureListener
                cacheFallbackSession(uid, "Universal Warrior")
                setLoading(false)
                openFallbackAcademyScreen()
            }
    }

    private fun cacheFallbackSession(
        academyId: String,
        academyName: String
    ) {
        getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString("academy_id", academyId)
            .putString("academy_name", academyName)
            .apply()
    }

    private fun setLoading(isLoading: Boolean) {
        btnLogin()?.isEnabled = !isLoading
        btnStudentCoachPortal()?.isEnabled = !isLoading
        btnCreateAccount()?.isEnabled = !isLoading
        btnFingerprint()?.isEnabled = !isLoading
        tvForgotPassword()?.isEnabled = !isLoading

        btnLogin()?.text = if (isLoading) {
            "LOGGING IN..."
        } else {
            "SIGN IN TO COMMAND CENTER"
        }
    }

    private fun openFallbackStudentScreen() {
        try {
            val intent = Intent(
                this,
                MainActivity::class.java
            ).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(intent)
            finish()
        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Unable to open student dashboard",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun openFallbackCoachScreen() {
        try {
            val intent = Intent(
                this,
                MainActivity::class.java
            ).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(intent)
            finish()
        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Unable to open coach dashboard",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun openFallbackAcademyScreen() {
        try {
            val intent = Intent(
                this,
                AcademyDashboardActivity::class.java
            ).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(intent)
            finish()
        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Unable to open academy dashboard",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun checkAndShowFingerprint() {
        val biometricManager = BiometricManager.from(this)

        val authenticators =
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK

        when (biometricManager.canAuthenticate(authenticators)) {
            BiometricManager.BIOMETRIC_SUCCESS -> {
                if (!BiometricCredentialStore.isEnabled(this)) {
                    Toast.makeText(
                        this,
                        "Sign in with email & password first, then enable Fingerprint in Settings.",
                        Toast.LENGTH_LONG
                    ).show()
                    return
                }
                showFingerprintPrompt(authenticators)
            }
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE ->
                Toast.makeText(
                    this,
                    "No fingerprint sensor found on this device",
                    Toast.LENGTH_SHORT
                ).show()
            BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE ->
                Toast.makeText(
                    this,
                    "Fingerprint sensor is currently unavailable",
                    Toast.LENGTH_SHORT
                ).show()
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED ->
                Toast.makeText(
                    this,
                    "Please enroll a fingerprint in device settings first",
                    Toast.LENGTH_LONG
                ).show()
            else ->
                Toast.makeText(
                    this,
                    "Biometric login is currently unavailable",
                    Toast.LENGTH_SHORT
                ).show()
        }
    }

    private fun showFingerprintPrompt(authenticators: Int) {
        val executor: Executor = ContextCompat.getMainExecutor(this)

        val prompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(
                    result: BiometricPrompt.AuthenticationResult
                ) {
                    super.onAuthenticationSucceeded(result)
                    if (isFinishing || isDestroyed) return

                    val savedEmail = BiometricCredentialStore.getEmail(this@LoginActivity)
                    val savedPassword = BiometricCredentialStore.getPassword(this@LoginActivity)
                    val fallbackUid = auth.currentUser?.uid
                        ?: BiometricCredentialStore
                            .getUid(this@LoginActivity)
                            .takeIf { it.isNotBlank() }

                    if (savedEmail.isNotBlank() && savedPassword.isNotBlank()) {
                        setLoading(true)
                        auth.signInWithEmailAndPassword(savedEmail, savedPassword)
                            .addOnSuccessListener { signInResult ->
                                if (isFinishing || isDestroyed) return@addOnSuccessListener
                                val uid = signInResult.user?.uid
                                    ?: auth.currentUser?.uid
                                    ?: fallbackUid

                                if (uid != null) {
                                    routeAuthenticatedUser(uid)
                                } else {
                                    setLoading(false)
                                    Toast.makeText(
                                        this@LoginActivity,
                                        "Unable to resolve user account.",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                            .addOnFailureListener { e ->
                                if (isFinishing || isDestroyed) return@addOnFailureListener
                                setLoading(false)
                                Toast.makeText(
                                    this@LoginActivity,
                                    e.localizedMessage ?: "Biometric sign-in failed.",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                    } else if (fallbackUid != null && auth.currentUser != null) {
                        setLoading(true)
                        routeAuthenticatedUser(fallbackUid)
                    } else {
                        Toast.makeText(
                            this@LoginActivity,
                            "Please sign in with email and password once to link your fingerprint.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }

                override fun onAuthenticationError(
                    errorCode: Int,
                    errString: CharSequence
                ) {
                    super.onAuthenticationError(errorCode, errString)
                    if (isFinishing || isDestroyed) return
                    Toast.makeText(
                                           this@LoginActivity,
                        errString.toString().ifBlank { "Biometric authentication error" },
                        Toast.LENGTH_SHORT
                    ).show()
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    if (isFinishing || isDestroyed) return
                    Toast.makeText(
                        this@LoginActivity,
                        "Fingerprint not recognized. Try again.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Fingerprint Login")
            .setSubtitle("Authenticate to access Nasir Shaolin Kung Fu Academy")
            .setAllowedAuthenticators(authenticators)
            .setNegativeButtonText("Cancel")
            .build()

        prompt.authenticate(promptInfo)
    }
}
