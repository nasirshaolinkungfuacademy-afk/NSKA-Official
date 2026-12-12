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

class StudentDashboardActivity : AppCompatActivity() {

    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    private val db: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }

    private var tvStudentAcademyName: TextView? = null
    private var tvStudentName: TextView? = null
    private var tvStudentId: TextView? = null
    private var tvStudentBelt: TextView? = null
    private var tvStudentStatus: TextView? = null
    private var tvStudentPhone: TextView? = null
    private var tvStudentFeeStatus: TextView? = null
    private var tvStudentAttendance: TextView? = null
    private var tvStudentHomeTraining: TextView? = null
    private var ivStudentQrPass: ImageView? = null
    private var ivStudentAvatar: ImageView? = null
    private var ivAcademyBadge: ImageView? = null
    private var btnViewFullCard: Button? = null
    private var btnStudentLogout: Button? = null

    private var activeStudentLookupKey: String = ""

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
        if (cachedRole != UserRole.STUDENT) {
            RoleRouter.routeUser(this, currentUser.uid)
            finish()
            return
        }

        val layoutRes = resources.getIdentifier("activity_student_dashboard", "layout", packageName)
        if (layoutRes != 0) {
            setContentView(layoutRes)
        } else {
            setContentView(R.layout.activity_student_card)
        }

        bindViews()

        activeStudentLookupKey = (
            intent.getStringExtra("STUDENT_ID")
                ?: prefs.getString("student_id", "")
                ?: currentUser.uid
            ).trim()

        btnViewFullCard?.setOnClickListener {
            startActivity(Intent(this, StudentCardActivity::class.java).apply {
                putExtra("STUDENT_NAME", activeStudentLookupKey)
                putExtra("STUDENT_ID", activeStudentLookupKey)
            })
        }

        btnStudentLogout?.setOnClickListener {
            auth.signOut()
            prefs.edit().clear().apply()
            Toast.makeText(this, "Signed out.", Toast.LENGTH_SHORT).show()
            startActivity(Intent(this, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            })
            finish()
        }

        loadStudentDashboard(activeStudentLookupKey)
    }

    override fun onResume() {
        super.onResume()
        if (auth.currentUser != null && activeStudentLookupKey.isNotBlank()) {
            loadStudentDashboard(activeStudentLookupKey)
        }
    }

    private fun bindViews() {
        tvStudentAcademyName = findOptionalTextView("tvStudentAcademyName", "tvCardAcademyName")
        tvStudentName = findOptionalTextView("tvStudentName", "tvCardStudentName")
        tvStudentId = findOptionalTextView("tvStudentId", "tvCardStudentId")
        tvStudentBelt = findOptionalTextView("tvStudentBelt", "tvCardBeltRank")
        tvStudentStatus = findOptionalTextView("tvStudentStatus", "tvCardStatus")
        tvStudentPhone = findOptionalTextView("tvStudentPhone", "tvCardPhone")
        tvStudentFeeStatus = findOptionalTextView("tvStudentFeeStatus", "tvFeeStatus", "tvStudentFee")
        tvStudentAttendance = findOptionalTextView("tvStudentAttendance", "tvAttendanceSummary")
        tvStudentHomeTraining = findOptionalTextView("tvStudentHomeTraining", "tvHomeTrainingSummary")

        ivStudentQrPass = findOptionalImageView("ivStudentQrPass", "ivStudentQr")
        ivStudentAvatar = findOptionalImageView("ivStudentAvatar", "ivCardStudentPhoto")
        ivAcademyBadge = findOptionalImageView("ivAcademyBadge", "ivCardAcademyLogo")

        btnViewFullCard = findOptionalButton("btnViewFullCard", "btnGenerateCard")
        btnStudentLogout = findOptionalButton("btnStudentLogout", "btnLogout")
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

    private fun loadStudentDashboard(lookupKey: String) {
        if (lookupKey.isBlank()) {
            Toast.makeText(this, "Student profile ID is missing.", Toast.LENGTH_SHORT).show()
            return
        }

        QrIdCardRepository.findStudentForCard(
            queryText = lookupKey,
            onResult = { card: StudentIdCardData ->
                if (isFinishing || isDestroyed) return@findStudentForCard

                val resolvedId = card.studentId.takeIf { it.isNotBlank() } ?: lookupKey
                activeStudentLookupKey = resolvedId

                tvStudentAcademyName?.text = card.academyName.uppercase()
                tvStudentName?.text = card.studentName.ifBlank { "Student" }
                tvStudentId?.text = "ID: $resolvedId"
                tvStudentBelt?.text = card.beltRank
                tvStudentStatus?.text = card.status
                tvStudentPhone?.text = card.phone
                tvStudentFeeStatus?.text = "Fee Status: Active"
                tvStudentAttendance?.text = "Attendance: Tracked in Records"
                tvStudentHomeTraining?.text = "Home Training: Active"
            },
            onError = { messageOrError: Any? ->
                if (isFinishing || isDestroyed) return@findStudentForCard
                val errorMessage = when (messageOrError) {
                    is Throwable -> messageOrError.localizedMessage
                    else -> messageOrError?.toString()
                } ?: "Failed to load student dashboard"
                Toast.makeText(this, errorMessage, Toast.LENGTH_SHORT).show()
            }
        )
    }
}
