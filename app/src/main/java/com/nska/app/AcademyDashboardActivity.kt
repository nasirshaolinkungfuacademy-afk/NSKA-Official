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
    private var academyName: String = "Nasir Shaolin Kung Fu Academy"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_academy_dashboard)

        resolveAcademySession()
        setupHeaderActions()
        loadAcademyHeaderDetails()
        setupQuickActionsIfPresent()
        setupAcademyManagementGrid()
        setupBottomNavigation()
    }

    override fun onResume() {
        super.onResume()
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
    }

    private fun loadAcademyHeaderDetails() {
        if (academyId.isEmpty()) return

        firestore.collection("academies")
            .document(academyId)
            .get()
            .addOnSuccessListener { doc ->
                if (isFinishing || isDestroyed || !doc.exists()) return@addOnSuccessListener
                val fetchedName = doc.getString("academyName")
                    ?: doc.getString("name")
                    ?: doc.getString("title")
                val fetchedMotto = doc.getString("motto")
                    ?: doc.getString("tagline")
                    ?: "DISCIPLINE • CONFIDENCE • SELF DEFENSE"

                if (!fetchedName.isNullOrBlank()) {
                    academyName = fetchedName.trim()
                    findViewById<TextView>(R.id.tvAcademyName)?.text = academyName
                }
                findViewById<TextView>(R.id.tvAcademyMotto)?.text = fetchedMotto.trim()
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

    private fun setupQuickActionsIfPresent() {
        findViewById<View>(R.id.cardQuickAttendance)?.setOnClickListener {
            launchModule(MarkAttendanceActivity::class.java, "Mark Attendance")
        }
        findViewById<View>(R.id.cardQuickStudents)?.setOnClickListener {
            launchModule(StudentDirectoryActivity::class.java, "Student List")
        }
        findViewById<View>(R.id.cardQuickFeeCollection)?.setOnClickListener {
            launchModule(FeeCollectionActivity::class.java, "Fee Collection")
        }
        findViewById<View>(R.id.cardQuickNoticeBoard)?.setOnClickListener {
            launchModule(NoticeBoardActivity::class.java, "Notice Board")
        }
    }

    private fun setupAcademyManagementGrid() {
        // Row 1: Student Management | Attendance | Attendance History
        findViewById<View>(R.id.cardMgmtStudentManagement)?.setOnClickListener {
            launchModule(StudentDirectoryActivity::class.java, "Student Management")
        }

        findViewById<View>(R.id.cardMgmtAttendance)?.setOnClickListener {
            launchModule(MarkAttendanceActivity::class.java, "Attendance")
        }

        findViewById<View>(R.id.cardMgmtAttendanceHistory)?.setOnClickListener {
            launchModule(AttendanceHistoryActivity::class.java, "Attendance History")
        }

        // Row 2: Daily Quests | Practice Leaderboard | Tournament / Camp
        findViewById<View>(R.id.cardMgmtDailyQuests)?.setOnClickListener {
            launchModule(DailyQuestsActivity::class.java, "Daily Quests")
        }

        findViewById<View>(R.id.cardMgmtLeaderboard)?.setOnClickListener {
            launchModule(LeaderboardActivity::class.java, "Practice Leaderboard")
        }

        findViewById<View>(R.id.cardMgmtTournamentCamp)?.setOnClickListener {
            launchModule(TournamentCampActivity::class.java, "Tournament / Camp")
        }

        // Row 3: Fee Collection | Fee History | Fees Due
        findViewById<View>(R.id.cardMgmtFeeCollection)?.setOnClickListener {
            launchModule(FeeCollectionActivity::class.java, "Fee Collection")
        }

        findViewById<View>(R.id.cardMgmtFeeHistory)?.setOnClickListener {
            launchModule(FeeHistoryActivity::class.java, "Fee History")
        }

        findViewById<View>(R.id.cardMgmtFeesDue)?.setOnClickListener {
            launchModule(FeesDueActivity::class.java, "Fees Due")
        }

        // Row 4: Belt Examination | Equipment Details | Notice Board
        findViewById<View>(R.id.cardMgmtBeltExam)?.setOnClickListener {
            launchModule(BeltExamActivity::class.java, "Belt Examination")
        }

        findViewById<View>(R.id.cardMgmtEquipmentDetails)?.setOnClickListener {
            launchModule(EquipmentDetailsActivity::class.java, "Equipment Details")
        }

        findViewById<View>(R.id.cardMgmtNoticeBoard)?.setOnClickListener {
            launchModule(NoticeBoardActivity::class.java, "Notice Board")
        }

        // Row 5: Help & Support | Settings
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
                putExtra("ACADEMY_NAME", academyName)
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
        AlertDialog.Builder(this)
            .setTitle("Sign Out")
            .setMessage("Are you sure you want to log out from $academyName?")
            .setPositiveButton("Log Out") { _, _ ->
                getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
                    .edit()
                    .remove("academy_id")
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
