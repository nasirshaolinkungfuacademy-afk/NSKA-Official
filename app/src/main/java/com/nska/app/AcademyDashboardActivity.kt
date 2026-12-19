package com.nska.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class AcademyDashboardActivity : AppCompatActivity() {

    private val firestore by lazy { FirebaseFirestore.getInstance() }
    private val auth by lazy { FirebaseAuth.getInstance() }

    private var academyId: String = ""
    private var academyName: String = ""
    private var academyMotto: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_academy_dashboard)

        resolveAcademySession()
        applyAcademyHeaderText()
        setupHeaderActions()
        loadAcademyHeaderDetails()
        setupQuickActionsIfPresent()
        setupAddWarriorButtonIfPresent()
        setupAcademyManagementGrid()
        setupBottomNavigation()
    }

    override fun onResume() {
        super.onResume()
        resolveAcademySession()
        applyAcademyHeaderText()
        loadAcademyHeaderDetails()
        findViewById<BottomNavigationView>(R.id.bottomNavigation)?.let { nav ->
            if (nav.selectedItemId != R.id.nav_home) {
                nav.menu.findItem(R.id.nav_home)?.isChecked = true
            }
        }
    }

    private fun resolveAcademySession() {
        val prefs = getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
        academyId = intent.getStringExtra("EXTRA_USER_UID")
            ?.trim()
            .orEmpty()
            .ifEmpty { intent.getStringExtra("academy_id")?.trim().orEmpty() }
            .ifEmpty { prefs.getString("academy_id", "").orEmpty().trim() }
            .ifEmpty { auth.currentUser?.uid.orEmpty() }

        if (academyId.isNotEmpty()) {
            prefs.edit().putString("academy_id", academyId).apply()
        }

        val intentName = intent.getStringExtra("ACADEMY_NAME")
            ?.trim()
            .orEmpty()
            .ifEmpty { intent.getStringExtra("academy_name")?.trim().orEmpty() }

        val intentMotto = intent.getStringExtra("ACADEMY_MOTTO")
            ?.trim()
            .orEmpty()
            .ifEmpty { intent.getStringExtra("academy_motto")?.trim().orEmpty() }

        academyName = intentName
            .ifEmpty { prefs.getString("academy_name", "").orEmpty().trim() }

        academyMotto = intentMotto
            .ifEmpty { prefs.getString("academy_motto", "").orEmpty().trim() }

        if (academyName.isNotEmpty()) {
            prefs.edit().putString("academy_name", academyName).apply()
        }
        if (academyMotto.isNotEmpty()) {
            prefs.edit().putString("academy_motto", academyMotto).apply()
        }
    }

    private fun applyAcademyHeaderText() {
        findViewById<TextView>(R.id.tvAcademyName)?.text =
            if (academyName.isNotEmpty()) academyName else "Academy"
        findViewById<TextView>(R.id.tvAcademyMotto)?.text = academyMotto
        findViewById<TextView>(R.id.tvAcademyMotto)?.visibility =
            if (academyMotto.isNotEmpty()) View.VISIBLE else View.GONE
    }

    private fun loadAcademyHeaderDetails() {
        if (academyId.isEmpty()) return

        firestore.collection("academies")
            .document(academyId)
            .get()
            .addOnSuccessListener { doc ->
                if (isFinishing || isDestroyed || !doc.exists()) return@addOnSuccessListener
                val fetchedName = (doc.getString("academyName")
                    ?: doc.getString("name")
                    ?: doc.getString("title")
                    ?: "").trim()

                val fetchedMotto = (doc.getString("motto")
                    ?: doc.getString("tagline")
                    ?: "").trim()

                val prefs = getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
                if (fetchedName.isNotEmpty()) {
                    academyName = fetchedName
                    prefs.edit().putString("academy_name", academyName).apply()
                }
                if (fetchedMotto.isNotEmpty()) {
                    academyMotto = fetchedMotto
                    prefs.edit().putString("academy_motto", academyMotto).apply()
                }
                applyAcademyHeaderText()
            }
    }

    private fun setupHeaderActions() {
        findViewById<View>(R.id.btnNotifications)?.setOnClickListener {
            launchModule(NoticeBoardActivity::class.java, "Notice Board")
        }

        findViewById<ImageButton>(R.id.btnLogout)?.setOnClickListener {
            confirmLogout()
        }
    }

    private fun findOptionalViewByIdName(name: String): View? {
        val id = resources.getIdentifier(name, "id", packageName)
        return if (id != 0) findViewById(id) else null
    }

    private fun setupAddWarriorButtonIfPresent() {
        val candidateIds = listOf(
            "fabAddWarrior",
            "btnAddWarrior",
            "fabAddStudent",
            "btnAddStudent"
        )
        for (idName in candidateIds) {
            findOptionalViewByIdName(idName)?.setOnClickListener {
                launchModule(AddStudentActivity::class.java, "Add Warrior")
            }
        }
    }

    private fun setupQuickActionsIfPresent() {
        findOptionalViewByIdName("cardQuickAttendance")?.setOnClickListener {
            launchModule(MarkAttendanceActivity::class.java, "Mark Attendance")
        }
        findOptionalViewByIdName("cardQuickStudents")?.setOnClickListener {
            launchModule(StudentDirectoryActivity::class.java, "Student List")
        }
        findOptionalViewByIdName("cardQuickFeeCollection")?.setOnClickListener {
            launchModule(FeeCollectionActivity::class.java, "Fee Collection")
        }
        findOptionalViewByIdName("cardQuickNoticeBoard")?.setOnClickListener {
            launchModule(NoticeBoardActivity::class.java, "Notice Board")
        }
    }

    private fun setupAcademyManagementGrid() {
        findViewById<View>(R.id.cardMgmtStudentManagement)?.setOnClickListener {
            launchModule(StudentDirectoryActivity::class.java, "Student Management")
        }

        findViewById<View>(R.id.cardMgmtAttendance)?.setOnClickListener {
            launchModule(MarkAttendanceActivity::class.java, "Attendance")
        }

        findViewById<View>(R.id.cardMgmtAttendanceHistory)?.setOnClickListener {
            launchModule(AttendanceHistoryActivity::class.java, "Attendance History")
        }

        findViewById<View>(R.id.cardMgmtDailyQuests)?.setOnClickListener {
            launchModule(DailyQuestsActivity::class.java, "Daily Quests")
        }

        findViewById<View>(R.id.cardMgmtLeaderboard)?.setOnClickListener {
            launchModule(LeaderboardActivity::class.java, "Practice Leaderboard")
        }

        findViewById<View>(R.id.cardMgmtTournamentCamp)?.setOnClickListener {
            launchModule(TournamentCampActivity::class.java, "Tournament / Camp")
        }

        findViewById<View>(R.id.cardMgmtFeeCollection)?.setOnClickListener {
            launchModule(FeeCollectionActivity::class.java, "Fee Collection")
        }

        findViewById<View>(R.id.cardMgmtFeeHistory)?.setOnClickListener {
            launchModule(FeeHistoryActivity::class.java, "Fee History")
        }

        findViewById<View>(R.id.cardMgmtFeesDue)?.setOnClickListener {
            launchModule(FeesDueActivity::class.java, "Fees Due")
        }

        findViewById<View>(R.id.cardMgmtBeltExam)?.setOnClickListener {
            launchModule(BeltExamActivity::class.java, "Belt Examination")
        }

        findViewById<View>(R.id.cardMgmtEquipmentDetails)?.setOnClickListener {
            launchModule(EquipmentDetailsActivity::class.java, "Equipment Details")
        }

        findViewById<View>(R.id.cardMgmtNoticeBoard)?.setOnClickListener {
            launchModule(NoticeBoardActivity::class.java, "Notice Board")
        }

        findViewById<View>(R.id.cardMgmtHelpSupport)?.setOnClickListener {
            launchModule(HelpSupportActivity::class.java, "Help & Support")
        }

        findViewById<View>(R.id.cardMgmtSettings)?.setOnClickListener {
            launchModule(AcademySettingsActivity::class.java, "Settings")
        }
    }

    private fun setupBottomNavigation() {
        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNavigation) ?: return
        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> true
                R.id.nav_students -> {
                    launchModule(StudentDirectoryActivity::class.java, "Students")
                    true
                }
                R.id.nav_attendance -> {
                    launchModule(MarkAttendanceActivity::class.java, "Attendance")
                    true
                }
                R.id.nav_fees -> {
                    launchModule(FeeCollectionActivity::class.java, "Fees")
                    true
                }
                R.id.nav_settings -> {
                    launchModule(AcademySettingsActivity::class.java, "Settings")
                    true
                }
                else -> false
            }
        }
    }

    private fun launchModule(targetActivity: Class<*>, moduleTitle: String) {
        try {
            val intent = Intent(this, targetActivity).apply {
                if (academyId.isNotEmpty()) {
                    putExtra("EXTRA_USER_UID", academyId)
                    putExtra("academy_id", academyId)
                }
                if (academyName.isNotEmpty()) {
                    putExtra("ACADEMY_NAME", academyName)
                }
                putExtra("MODULE_TITLE", moduleTitle)
            }
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Unable to open $moduleTitle: ${e.message}",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun confirmLogout() {
        val targetLabel = if (academyName.isNotEmpty()) academyName else "this academy"
        AlertDialog.Builder(this)
            .setTitle("Sign Out")
            .setMessage("Are you sure you want to log out from $targetLabel?")
            .setPositiveButton("Log Out") { _, _ ->
                getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
                    .edit()
                    .remove("academy_id")
                    .remove("academy_name")
                    .remove("academy_motto")
                    .apply()
                auth.signOut()
                try {
                    val loginIntent = Intent(this, LoginActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    }
                    startActivity(loginIntent)
                } catch (_: Exception) {
                    finish()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}

class BeltExamActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Toast.makeText(this, "Belt Examination module coming soon", Toast.LENGTH_SHORT).show()
        finish()
    }
}

class DailyQuestsActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Toast.makeText(this, "Daily Quests module coming soon", Toast.LENGTH_SHORT).show()
        finish()
    }
}

class EquipmentDetailsActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Toast.makeText(this, "Equipment Details module coming soon", Toast.LENGTH_SHORT).show()
        finish()
    }
}

class HelpSupportActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Toast.makeText(this, "Help & Support module coming soon", Toast.LENGTH_SHORT).show()
        finish()
    }
}

class AcademySettingsActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Toast.makeText(this, "Academy Settings module coming soon", Toast.LENGTH_SHORT).show()
        finish()
    }
}
