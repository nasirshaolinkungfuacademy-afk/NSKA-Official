package com.nska.app

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth

class MainActivity : AppCompatActivity() {

    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }

    private var ivDashboardLogo: ImageView? = null
    private var tvDashboardAcademyName: TextView? = null
    private var btnComplaintsInbox: View? = null
    private var btnSupport: View? = null
    private var btnFingerprintSettings: View? = null
    private var btnLogout: View? = null
    private var activeAcademyId: String = ""

    private fun findViewByName(idName: String): View? {
        val id = resources.getIdentifier(idName, "id", packageName)
        return if (id != 0) findViewById(id) else null
    }

    private fun resolveAcademyId(): String {
        val prefs = getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
        return prefs.getString("academy_id", "").orEmpty().trim()
            .ifEmpty { auth.currentUser?.uid.orEmpty().trim() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val currentUser = auth.currentUser
        if (currentUser == null) {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        val prefs = getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
        val cachedRole = UserRole.fromValue(prefs.getString("user_role", null))
        if (cachedRole == UserRole.STUDENT) {
            RoleRouter.routeUser(this, currentUser.uid)
            finish()
            return
        }

        val layoutId = resources.getIdentifier("activity_main", "layout", packageName)
        if (layoutId != 0) {
            setContentView(layoutId)
        }

        activeAcademyId = resolveAcademyId()
        DataHelper.ensureCurrentOwner()

        ivDashboardLogo = findViewByName("ivDashboardLogo") as? ImageView
        tvDashboardAcademyName = findViewByName("tvDashboardAcademyName") as? TextView
        btnComplaintsInbox = findOptionalView("btnComplaintsInbox", "btnCoachComplaints", "btnComplaints")
        btnSupport = findOptionalView("btnSupport", "btnSupportTicket", "btnSupportSettings")
        btnFingerprintSettings = findOptionalView("btnFingerprintSettings", "btnSettings")
        btnLogout = findViewByName("btnLogout")

        loadAcademyHeader()
        wireModuleButtons()
        wireBottomShortcuts()

        btnComplaintsInbox?.setOnClickListener {
            launchScreen(CoachComplaintsActivity::class.java)
        }

        btnSupport?.setOnClickListener {
            launchScreen(SupportActivity::class.java)
        }

        btnFingerprintSettings?.setOnClickListener {
            launchScreen(SupportSettingsActivity::class.java)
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
            activeAcademyId = resolveAcademyId()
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

    private fun wireBottomShortcuts() {
        bindLaunchByName(listOf("navHome", "btnBottomHome", "btnHome"), MainActivity::class.java)
        bindLaunchByName(listOf("navStudents", "btnBottomStudents"), StudentsListActivity::class.java)
        bindLaunchByName(listOf("navAttendance", "btnBottomAttendance"), AttendanceActivity::class.java)
        bindLaunchByName(listOf("navFees", "btnBottomFees"), FeeActivity::class.java)
        bindLaunchByName(listOf("navSettings", "btnBottomSettings"), SupportSettingsActivity::class.java)
    }

    private fun bindLaunchByName(viewNames: List<String>, targetClass: Class<*>) {
        for (name in viewNames) {
            val view: View? = findViewByName(name)
            if (view != null) {
                view.setOnClickListener {
                    if (targetClass == MainActivity::class.java) {
                        scrollToTopIfPresent()
                    } else {
                        launchScreen(targetClass)
                    }
                }
                return
            }
        }
    }

    private fun launchScreen(targetClass: Class<*>) {
        val id = resolveAcademyId()
        val intent = Intent(this, targetClass).apply {
            if (id.isNotEmpty()) {
                putExtra("EXTRA_USER_UID", id)
                putExtra("academy_id", id)
            }
        }
        try {
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            if (!isFinishing && !isDestroyed) {
                Toast.makeText(this, "Screen unavailable", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun scrollToTopIfPresent() {
        val scrollNames = listOf("scrollMainDashboard", "scrollDashboard", "nestedScrollMain")
        for (name in scrollNames) {
            val view = findViewByName(name)
            if (view != null) {
                view.scrollTo(0, 0)
                return
            }
        }
    }

    private fun findOptionalView(vararg names: String): View? {
        for (name in names) {
            val view = findViewByName(name)
            if (view != null) return view
        }
        return null
    }
}
