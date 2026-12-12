package com.nska.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class AcademyDashboardActivity : AppCompatActivity() {

    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    private val db: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }

    private var tvAcademyTitle: TextView? = null
    private var tvAcademySubtitle: TextView? = null
    private var tvTotalStudents: TextView? = null
    private var tvStaffSummary: TextView? = null
    private var tvActiveFees: TextView? = null
    private var tvTodayAttendance: TextView? = null
    private var ivAcademyBadge: ImageView? = null

    private var btnManageStudents: Button? = null
    private var btnManageStaff: Button? = null
    private var btnOpenFees: Button? = null
    private var btnOpenAttendance: Button? = null
    private var btnOpenIdCard: Button? = null
    private var btnBiometricSettings: Button? = null
    private var btnAcademyLogout: Button? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val currentUser = auth.currentUser
        if (currentUser == null) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        val prefs = getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
        val cachedRole = prefs.getString("user_role", "")?.trim()?.uppercase()
        if (
            cachedRole != "ADMIN" &&
            cachedRole != "ACADEMY" &&
            cachedRole != "COACH" &&
            cachedRole != "ACCOUNTANT" &&
            cachedRole != "STAFF"
        ) {
            RoleRouter.routeUser(this, currentUser.uid)
            finish()
            return
        }

        val layoutRes = resources.getIdentifier("activity_academy_dashboard", "layout", packageName)
        if (layoutRes != 0) {
            setContentView(layoutRes)
        } else {
            setContentView(R.layout.activity_student_card)
        }

        bindViews()
        bindAcademyLogo()
        setupActions(prefs, cachedRole ?: "ADMIN")
        loadAcademySummary(cachedRole ?: "ADMIN")
    }

    override fun onResume() {
        super.onResume()
        if (auth.currentUser != null) {
            val prefs = getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
            val cachedRole = prefs.getString("user_role", "ADMIN")?.trim()?.uppercase() ?: "ADMIN"
            loadAcademySummary(cachedRole)
        }
    }

    private fun bindViews() {
        tvAcademyTitle = findOptionalTextView("tvAcademyTitle", "tvStudentAcademyName", "tvCardAcademyName")
        tvAcademySubtitle = findOptionalTextView("tvAcademySubtitle", "tvCardStatus")
        tvTotalStudents = findOptionalTextView("tvTotalStudents", "tvCardStudentName")
        tvStaffSummary = findOptionalTextView("tvStaffSummary", "tvStaffOverview")
        tvActiveFees = findOptionalTextView("tvActiveFees", "tvCardBeltRank")
        tvTodayAttendance = findOptionalTextView("tvTodayAttendance", "tvCardPhone")

        ivAcademyBadge = findOptionalImageView("ivAcademyBadge", "ivCardAcademyLogo")

        btnManageStudents = findOptionalButton("btnManageStudents", "btnGenerateCard")
        btnManageStaff = findOptionalButton("btnManageStaff", "btnStaffList")
        btnOpenFees = findOptionalButton("btnOpenFees", "btnFees")
        btnOpenAttendance = findOptionalButton("btnOpenAttendance", "btnAttendance")
        btnOpenIdCard = findOptionalButton("btnOpenIdCard")
        btnBiometricSettings = findOptionalButton("btnBiometricSettings")
        btnAcademyLogout = findOptionalButton("btnAcademyLogout", "btnLogout")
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
                ivAcademyBadge?.setImageResource(resId)
                return
            }
        }
        val fallbackId = resources.getIdentifier("ic_launcher_foreground", "mipmap", packageName)
        if (fallbackId != 0) {
            ivAcademyBadge?.setImageResource(fallbackId)
        }
    }

    private fun setupActions(prefs: android.content.SharedPreferences, role: String) {
        btnManageStudents?.setOnClickListener {
            startActivity(Intent(this, StudentsListActivity::class.java))
        }

        btnManageStaff?.setOnClickListener {
            if (role != "ADMIN" && role != "ACADEMY") {
                Toast.makeText(this, "Only Admin can update staff & academy profile.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            startActivity(Intent(this, AcademyProfileActivity::class.java))
        }

        btnOpenFees?.setOnClickListener {
            startActivity(Intent(this, FeeActivity::class.java))
        }

        btnOpenAttendance?.setOnClickListener {
            if (role == "ACCOUNTANT") {
                Toast.makeText(this, "Accountant role focuses on Fees & Accounts.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            startActivity(Intent(this, AttendanceActivity::class.java))
        }

        btnOpenIdCard?.setOnClickListener {
            startActivity(Intent(this, StudentCardActivity::class.java))
        }

        btnBiometricSettings?.setOnClickListener {
            startActivity(Intent(this, FingerprintSettingsActivity::class.java))
        }

        btnAcademyLogout?.setOnClickListener {
            auth.signOut()
            prefs.edit().clear().apply()
            Toast.makeText(this, "Signed out.", Toast.LENGTH_SHORT).show()
            startActivity(Intent(this, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            })
            finish()
        }
    }

    private fun loadAcademySummary(role: String) {
        tvAcademyTitle?.text = "NSKA ACADEMY HQ"
        tvAcademySubtitle?.text = "Role: $role | Academy, Staff & Accounts"

        db.collection("students").get()
            .addOnSuccessListener { snapshot ->
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                tvTotalStudents?.text = "Total Students: ${snapshot.size()}"
            }
            .addOnFailureListener {
                if (isFinishing || isDestroyed) return@addOnFailureListener
                tvTotalStudents?.text = "Total Students: --"
            }

        db.collection("staff").get()
            .addOnSuccessListener { snapshot ->
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                val staffCount = snapshot.size()
                tvStaffSummary?.text = "Staff (Accountant, Coaches & Desk): $staffCount"
            }
            .addOnFailureListener {
                if (isFinishing || isDestroyed) return@addOnFailureListener
                tvStaffSummary?.text = "Staff: Accountant, Coaches & Desk"
            }

        tvActiveFees?.text = "Accounts & Fee Ledger: Active"
        tvTodayAttendance?.text = "Attendance & Biometrics: Active"
    }

    private fun findOptionalTextView(vararg viewNames: String): TextView? {
        return findOptionalView<TextView>(*viewNames)
    }

    private fun findOptionalImageView(vararg viewNames: String): ImageView? {
        return findOptionalView<ImageView>(*viewNames)
    }

    private fun findOptionalButton(vararg viewNames: String): Button? {
        return findOptionalView<Button>(*viewNames)
    }

    private inline fun <reified T : View> findOptionalView(vararg viewNames: String): T? {
        for (name in viewNames) {
            val id = resources.getIdentifier(name, "id", packageName)
            if (id != 0) {
                val view = findViewById<View>(id)
                if (view is T) {
                    return view
                }
            }
        }
        return null
    }
}
