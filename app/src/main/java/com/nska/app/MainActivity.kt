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

    private fun findViewByName(idName: String): View? {
        val id = resources.getIdentifier(idName, "id", packageName)
        return if (id != 0) findViewById(id) else null
    }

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

        val layoutId = resources.getIdentifier("activity_main", "layout", packageName)
        if (layoutId != 0) {
            setContentView(layoutId)
        }

        DataHelper.ensureCurrentOwner()

        ivDashboardLogo = findViewByName("ivDashboardLogo") as? ImageView
        tvDashboardAcademyName = findViewByName("tvDashboardAcademyName") as? TextView
        btnComplaintsInbox = findOptionalButton("btnComplaintsInbox", "btnCoachComplaints", "btnComplaints")
        btnSupport = findOptionalButton("btnSupport", "btnSupportTicket", "btnSupportSettings")
        btnFingerprintSettings = findOptionalButton("btnFingerprintSettings", "btnSettings")
        btnLogout = findViewByName("btnLogout") as? Button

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
        bindLaunchByName(listOf("btnAcademyProfile"), AcademyProfileActivity::class.java)
        bindLaunchByName(listOf("btnStudentsList"), StudentsListActivity::class.java)
        bindLaunchByName(listOf("btnStudentCard"), StudentCardActivity::class.java)
        bindLaunchByName(listOf("btnQrScanner"), QrScannerActivity::class.java)
        bindLaunchByName(listOf("btnAttendance"), AttendanceActivity::class.java)
        bindLaunchByName(listOf("btnFees"), FeeActivity::class.java)
        bindLaunchByName(listOf("btnStudentProgress"), StudentProgressActivity::class.java)
        bindLaunchByName(listOf("btnAcademyUpdates"), UpdatesActivity::class.java)
    }

    private fun bindLaunchByName(viewNames: List<String>, targetClass: Class<*>) {
        for (name in viewNames) {
            val view: View? = findViewByName(name)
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
            val view = findViewByName(name)
            if (view is Button) return view
        }
        return null
    }
}
