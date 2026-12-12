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

class MainActivity : AppCompatActivity() {

    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }

    private var ivDashboardLogo: ImageView? = null
    private var tvDashboardAcademyName: TextView? = null
    private var btnComplaintsInbox: Button? = null
    private var btnSupport: Button? = null
    private var btnFingerprintSettings: Button? = null
    private var btnLogout: Button? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val currentUser = auth.currentUser
        if (currentUser == null) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        val cachedRole = UserRole.fromValue(
            getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
                .getString("user_role", null)
        )
        if (cachedRole == UserRole.STUDENT) {
            RoleRouter.routeUser(this, currentUser.uid)
            finish()
            return
        }

        setContentView(R.layout.activity_main)

        DataHelper.ensureCurrentOwner()

        ivDashboardLogo = findViewById(R.id.ivDashboardLogo)
        tvDashboardAcademyName = findViewById(R.id.tvDashboardAcademyName)
        btnComplaintsInbox = findOptionalButton("btnComplaintsInbox", "btnCoachComplaints", "btnComplaints")
        btnSupport = findOptionalButton("btnSupport", "btnSupportTicket", "btnSupportSettings")
        btnFingerprintSettings = findOptionalButton("btnFingerprintSettings", "btnSettings")
        btnLogout = findViewById(R.id.btnLogout)

        loadAcademyHeader()
        wireModuleButtons()

        btnComplaintsInbox?.setOnClickListener {
            startActivity(Intent(this, CoachComplaintsActivity::class.java))
        }

        btnSupport?.setOnClickListener {
            startActivity(Intent(this, SupportActivity::class.java))
        }

        btnFingerprintSettings?.setOnClickListener {
            startActivity(Intent(this, SupportSettingsActivity::class.java))
        }

        btnLogout?.setOnClickListener {
            auth.signOut()
            getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
                .edit()
                .clear()
                .apply()
            Toast.makeText(this, "Signed out.", Toast.LENGTH_SHORT).show()
            startActivity(Intent(this, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            })
            finish()
        }
    }

    override fun onResume() {
        super.onResume()
        if (auth.currentUser != null) {
            DataHelper.ensureCurrentOwner()
            loadAcademyHeader()
        }
    }

    private fun loadAcademyHeader() {
        StudentRepository.fetchAcademyLogoBase64 { logoBase64, academyName ->
            if (isFinishing || isDestroyed) return@fetchAcademyLogoBase64

            if (academyName.isNotBlank()) {
                tvDashboardAcademyName?.text = academyName.uppercase()
            }

            val logoBitmap = StudentImageHelper.decodeBase64ToBitmap(logoBase64)
            if (logoBitmap != null) {
                ivDashboardLogo?.setImageBitmap(logoBitmap)
            } else {
                ivDashboardLogo?.setImageResource(android.R.drawable.sym_def_app_icon)
            }
        }
    }

    private fun wireModuleButtons() {
        bindLaunch(
            viewIds = listOf(R.id.btnAcademyProfile),
            targetClass = AcademyProfileActivity::class.java
        )

        bindLaunch(
            viewIds = listOf(R.id.btnStudentsList),
            targetClass = StudentsListActivity::class.java
        )

        bindLaunch(
            viewIds = listOf(R.id.btnStudentCard),
            targetClass = StudentCardActivity::class.java
        )

        bindLaunch(
            viewIds = listOf(R.id.btnQrScanner),
            targetClass = QrScannerActivity::class.java
        )

        bindLaunch(
            viewIds = listOf(R.id.btnAttendance),
            targetClass = AttendanceActivity::class.java
        )

        bindLaunch(
            viewIds = listOf(R.id.btnFees),
            targetClass = FeeActivity::class.java
        )

        bindLaunch(
            viewIds = listOf(R.id.btnStudentProgress),
            targetClass = StudentProgressActivity::class.java
        )

        bindLaunch(
            viewIds = listOf(R.id.btnAcademyUpdates),
            targetClass = UpdatesActivity::class.java
        )
    }

    private fun bindLaunch(viewIds: List<Int>, targetClass: Class<*>) {
        for (id in viewIds) {
            val view: View? = findViewById(id)
            if (view != null) {
                view.setOnClickListener {
                    startActivity(Intent(this, targetClass))
                }
                return
            }
        }
    }

    private fun findOptionalButton(vararg names: String): Button? {
        for (name in names) {
            val id = resources.getIdentifier(name, "id", packageName)
            if (id != 0) return findViewById(id)
        }
        return null
    }
}
