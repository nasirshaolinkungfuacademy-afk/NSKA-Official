package com.nska.app

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class CoachDashboardActivity : AppCompatActivity() {

    private val auth by lazy { FirebaseAuth.getInstance() }
    private val firestore by lazy { FirebaseFirestore.getInstance() }

    private var tvCoachName: TextView? = null
    private var tvCoachBranchInfo: TextView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layoutId = resources.getIdentifier("activity_coach_dashboard", "layout", packageName)
        if (layoutId != 0) {
            setContentView(layoutId)
        }

        bindViews()
        loadCoachProfile()
        setupActions()
    }

    private fun findViewByName(name: String): View? {
        val id = resources.getIdentifier(name, "id", packageName)
        return if (id != 0) findViewById(id) else null
    }

    private fun bindViews() {
        tvCoachName = findViewByName("tvCoachName") as? TextView
        tvCoachBranchInfo = findViewByName("tvCoachBranchInfo") as? TextView
    }

    private fun loadCoachProfile() {
        val uid = intent.getStringExtra("EXTRA_USER_UID")
            ?: auth.currentUser?.uid.orEmpty()
        if (uid.isEmpty()) return

        firestore.collection("academies").document(uid)
            .get()
            .addOnSuccessListener { doc ->
                if (isFinishing || isDestroyed) return@addOnSuccessListener
                if (doc.exists()) {
                    val coachName = doc.getString("headCoachName").orEmpty()
                    val academyName = doc.getString("academyName").orEmpty()
                    if (coachName.isNotBlank()) tvCoachName?.text = coachName
                    if (academyName.isNotBlank()) tvCoachBranchInfo?.text = academyName
                }
            }
    }

    private fun openActivityByName(className: String) {
        try {
            val clazz = Class.forName(className)
            startActivity(Intent(this, clazz))
        } catch (_: ClassNotFoundException) {
            // Skip if screen is not present in this build
        }
    }

    private fun setupActions() {
        findViewByName("btnMarkAttendance")?.setOnClickListener {
            openActivityByName("com.nska.app.MarkAttendanceActivity")
        }
        findViewByName("cardCoachStudents")?.setOnClickListener {
            openActivityByName("com.nska.app.StudentDirectoryActivity")
        }
        findViewByName("cardCoachQuests")?.setOnClickListener {
            openActivityByName("com.nska.app.DailyQuestsActivity")
        }
        findViewByName("cardCoachLeaderboard")?.setOnClickListener {
            openActivityByName("com.nska.app.LeaderboardActivity")
        }
        findViewByName("cardCoachNotices")?.setOnClickListener {
            openActivityByName("com.nska.app.NoticeBoardActivity")
        }
    }
}
