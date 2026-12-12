package com.nska.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Locale

class CoachDashboardActivity : AppCompatActivity() {

    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    private val db: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }

    private var ivCoachLogo: ImageView? = null
    private var tvCoachTitle: TextView? = null
    private var tvCoachAcademyName: TextView? = null
    private var tvCoachRoleBadge: TextView? = null

    private var btnCoachStudents: Button? = null
    private var btnCoachAttendance: Button? = null
    private var btnCoachFees: Button? = null
    private var btnCoachAcademyUpdate: Button? = null
    private var btnCoachFingerprint: Button? = null
    private var btnCoachSupport: Button? = null
    private var btnCoachLogout: Button? = null

    private var activeAcademyId: String = ""
    private var activeAcademyName: String = "Nasir Shaolin Kung Fu Academy"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val currentUser = auth.currentUser
        if (currentUser == null) {
            navigateToLogin()
            return
        }

        val prefs = getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
        val cachedRole = prefs.getString("user_role", "")?.trim()?.lowercase(Locale.US).orEmpty()
        if (cachedRole.isNotBlank() && cachedRole !in setOf("coach", "instructor", "sifu", "academy", "owner", "admin")) {
            RoleRouter.routeUser(this, currentUser.uid)
            finish()
            return
        }

        val layoutRes = resources.getIdentifier("activity_coach_dashboard", "layout", packageName)
        if (layoutRes != 0) {
            setContentView(layoutRes)
        } else {
            setContentView(R.layout.activity_main)
        }

        activeAcademyId = (
            intent.getStringExtra("ACADEMY_ID")
                ?: prefs.getString("academy_id", "")
                ?: currentUser.uid
            ).trim().ifEmpty { currentUser.uid }

        activeAcademyName = (
            intent.getStringExtra("ACADEMY_NAME")
                ?: prefs.getString("academy_name", "")
                ?: "Nasir Shaolin Kung Fu Academy"
            ).trim().ifEmpty { "Nasir Shaolin Kung Fu Academy" }

        prefs.edit()
            .putString("academy_id", activeAcademyId)
            .putString("academy_name", activeAcademyName)
            .apply()

        bindViews()
        bindAcademyLogo()
        renderHeader(cachedRole)
        wireActions()
        loadCoachProfile(currentUser.uid)
    }

    override fun onResume() {
        super.onResume()
        if (auth.currentUser != null) {
            bindAcademyLogo()
            loadCoachProfile(auth.currentUser!!.uid)
        }
    }

    private fun bindViews() {
        ivCoachLogo = findViewById(R.id.ivCoachLogo)
        tvCoachTitle = findViewById(R.id.tvCoachTitle)
        tvCoachAcademyName = findViewById(R.id.tvCoachAcademyName)
        tvCoachRoleBadge = findViewById(R.id.tvCoachRoleBadge)

        btnCoachStudents = findViewById(R.id.btnCoachStudents)
        btnCoachAttendance = findViewById(R.id.btnCoachAttendance)
        btnCoachFees = findViewById(R.id.btnCoachFees)
        btnCoachAcademyUpdate = findViewById(R.id.btnCoachAcademyUpdate)
        btnCoachFingerprint = findViewById(R.id.btnCoachFingerprint)
        btnCoachSupport = findViewById(R.id.btnCoachSupport)
        btnCoachLogout = findViewById(R.id.btnCoachLogout)
    }

    private fun bindAcademyLogo() {
        val drawableCandidates = listOf(
            "nska_logo",
            "academy_logo",
            "ic_academy_logo",
            "ic_nska_badge",
            "logo_nska"
        )
        for (name in drawableCandidates) {
            val resId = resources.getIdentifier(name, "drawable", packageName)
            if (resId != 0) {
                ivCoachLogo?.setImageResource(resId)
                return
            }
        }
        val fallbackId = resources.getIdentifier("ic_launcher_foreground", "mipmap", packageName)
        if (fallbackId != 0) {
            ivCoachLogo?.setImageResource(fallbackId)
        }
    }

    private fun renderHeader(role: String) {
        val normalizedRole = role.ifBlank { "coach" }.uppercase(Locale.US)
        tvCoachTitle?.text = "COACH DASHBOARD"
        tvCoachAcademyName?.text = activeAcademyName
        tvCoachRoleBadge?.text = "Role: $normalizedRole"
    }

    private fun loadCoachProfile(uid: String) {
        db.collection("users")
            .document(uid)
            .get()
            .addOnSuccessListener { doc ->
                if (isFinishing || isDestroyed || !doc.exists()) return@addOnSuccessListener

                val role = doc.getString("role")?.trim()?.lowercase(Locale.US).orEmpty()
                val academyId = doc.getString("academyId")?.trim().orEmpty()
                val academyName = doc.getString("academyName")?.trim().orEmpty()
                val coachName = doc.getString("name")?.trim()
                    ?: doc.getString("fullName")?.trim()
                    ?: ""

                if (academyId.isNotBlank()) {
                    activeAcademyId = academyId
                }
                if (academyName.isNotBlank()) {
                    activeAcademyName = academyName
                }

                getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
                    .edit()
                    .putString("academy_id", activeAcademyId)
                    .putString("academy_name", activeAcademyName)
                    .apply()

                tvCoachAcademyName?.text = activeAcademyName
                val displayRole = role.ifBlank { "coach" }.uppercase(Locale.US)
                tvCoachRoleBadge?.text = if (coachName.isNotBlank()) {
                    "$coachName • $displayRole"
                } else {
                    "Role: $displayRole"
                }
            }
    }

    private fun wireActions() {
        btnCoachStudents?.setOnClickListener {
            openActivityByCandidates(
                classNames = listOf(
                    "com.nska.app.StudentsListActivity",
                    "com.nska.app.ManageStudentsActivity",
                    "com.nska.app.AddStudentActivity",
                    "com.nska.app.MainActivity"
                ),
                missingMessage = "Students screen is not configured yet."
            )
        }

        btnCoachAttendance?.setOnClickListener {
            openActivityByCandidates(
                classNames = listOf(
                    "com.nska.app.AttendanceActivity",
                    "com.nska.app.MarkAttendanceActivity"
                ),
                missingMessage = "Attendance screen is not configured yet."
            )
        }

        btnCoachFees?.setOnClickListener {
            openActivityByCandidates(
                classNames = listOf(
                    "com.nska.app.FeesActivity",
                    "com.nska.app.ManageFeesActivity"
                ),
                missingMessage = "Fees screen is not configured yet."
            )
        }

        btnCoachAcademyUpdate?.setOnClickListener {
            openActivityByCandidates(
                classNames = listOf(
                    "com.nska.app.AcademyUpdateActivity",
                    "com.nska.app.AcademyProfileActivity",
                    "com.nska.app.AcademyDashboardActivity"
                ),
                missingMessage = "Academy update screen is not configured yet."
            )
        }

        btnCoachFingerprint?.setOnClickListener {
            openActivityByCandidates(
                classNames = listOf(
                    "com.nska.app.FingerprintSettingsActivity",
                    "com.nska.app.BiometricSettingsActivity"
                ),
                missingMessage = "Fingerprint settings screen is not configured yet."
            )
        }

        btnCoachSupport?.setOnClickListener {
            openActivityByCandidates(
                classNames = listOf(
                    "com.nska.app.SupportActivity",
                    "com.nska.app.HelpSupportActivity"
                ),
                missingMessage = "Support screen is not configured yet."
            )
        }

        btnCoachLogout?.setOnClickListener {
            auth.signOut()
            getSharedPreferences("academy_prefs", Context.MODE_PRIVATE).edit().clear().apply()
            Toast.makeText(this, "Signed out successfully.", Toast.LENGTH_SHORT).show()
            navigateToLogin()
        }
    }

    private fun openActivityByCandidates(classNames: List<String>, missingMessage: String) {
        for (className in classNames) {
            try {
                val clazz = Class.forName(className)
                val intent = Intent(this, clazz).apply {
                    putExtra("ACADEMY_ID", activeAcademyId)
                    putExtra("ACADEMY_NAME", activeAcademyName)
                }
                startActivity(intent)
                return
            } catch (_: ClassNotFoundException) {
                // Try next candidate class name
            } catch (_: Exception) {
                Toast.makeText(this, missingMessage, Toast.LENGTH_SHORT).show()
                return
            }
        }
        Toast.makeText(this, missingMessage, Toast.LENGTH_SHORT).show()
    }

    private fun navigateToLogin() {
        val intent = Intent(this, LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish()
    }
}
