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
import com.google.firebase.firestore.SetOptions
import java.util.Calendar
import java.util.Locale

class StudentDashboardActivity : AppCompatActivity() {

    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    private val db: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }

    private var tvStudentAcademyName: TextView? = null
    private var tvStudentName: TextView? = null
    private var tvStudentId: TextView? = null
    private var tvStudentBelt: TextView? = null
    private var tvStudentStatus: TextView? = null
    private var tvStudentPhone: TextView? = null

    private var tvAttendanceRate: TextView? = null
    private var tvAttendanceBreakdown: TextView? = null
    private var tvLastAttendanceDate: TextView? = null
    private var tvFeeStatusHeadline: TextView? = null
    private var tvFeeAmounts: TextView? = null
    private var tvFeeDates: TextView? = null

    private var ivStudentQrPass: ImageView? = null
    private var ivStudentAvatar: ImageView? = null
    private var ivAcademyBadge: ImageView? = null
    private var btnViewFullCard: Button? = null
    private var btnStudentLogout: Button? = null

    private var activeStudentLookupKey: String = ""
    private var isGeneratingStudentId: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val currentUser = auth.currentUser
        if (currentUser == null) {
            startActivity(Intent(this, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            })
            finish()
            return
        }

        val prefs = getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
        val cachedRole = UserRole.fromValue(prefs.getString("user_role", null))
        if (cachedRole != null && cachedRole != UserRole.STUDENT) {
            RoleRouter.routeUser(this, currentUser.uid)
            finish()
            return
        }

        prefs.edit().putString("user_role", UserRole.STUDENT.name.lowercase(Locale.US)).apply()

        val layoutRes = resources.getIdentifier("activity_student_dashboard", "layout", packageName)
        if (layoutRes != 0) {
            setContentView(layoutRes)
        } else {
            setContentView(R.layout.activity_student_card)
        }

        bindViews()
        bindAcademyLogo()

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
            bindAcademyLogo()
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

        tvAttendanceRate = findOptionalTextView("tvAttendanceRate")
        tvAttendanceBreakdown = findOptionalTextView("tvAttendanceBreakdown")
        tvLastAttendanceDate = findOptionalTextView("tvLastAttendanceDate")
        tvFeeStatusHeadline = findOptionalTextView("tvFeeStatusHeadline")
        tvFeeAmounts = findOptionalTextView("tvFeeAmounts")
        tvFeeDates = findOptionalTextView("tvFeeDates")

        ivStudentQrPass = findOptionalImageView("ivStudentQrPass", "ivStudentQr")
        ivStudentAvatar = findOptionalImageView("ivStudentAvatar", "ivCardStudentPhoto")
        ivAcademyBadge = findOptionalImageView("ivAcademyBadge", "ivCardAcademyLogo")

        btnViewFullCard = findOptionalButton("btnViewFullCard", "btnGenerateCard")
        btnStudentLogout = findOptionalButton("btnStudentLogout", "btnLogout")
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

    private fun bindSummaryCards(studentId: String, studentName: String) {
        val uid = auth.currentUser?.uid.orEmpty()
        val rateView = tvAttendanceRate ?: return
        val breakdownView = tvAttendanceBreakdown ?: return
        val lastDateView = tvLastAttendanceDate ?: return
        val feeHeadlineView = tvFeeStatusHeadline ?: return
        val feeAmountsView = tvFeeAmounts ?: return
        val feeDatesView = tvFeeDates ?: return

        if (uid.isBlank()) return

        val summaryViews = StudentSummaryLoader.SummaryViews(
            tvAttendanceRate = rateView,
            tvAttendanceBreakdown = breakdownView,
            tvLastAttendanceDate = lastDateView,
            tvFeeStatusHeadline = feeHeadlineView,
            tvFeeAmounts = feeAmountsView,
            tvFeeDates = feeDatesView
        )

        StudentSummaryLoader().loadStudentSummaries(
            activity = this,
            uid = uid,
            studentId = studentId,
            studentName = studentName,
            views = summaryViews
        )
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

                val currentId = card.studentId.trim()
                val needsGeneratedId = currentId.isBlank() ||
                    (currentId == auth.currentUser?.uid && !currentId.startsWith("NSKA-", ignoreCase = true))

                val displayId = if (currentId.isNotBlank()) currentId else lookupKey
                val resolvedName = card.studentName.ifBlank { "Student" }
                activeStudentLookupKey = displayId

                tvStudentAcademyName?.text = card.academyName.uppercase(Locale.US)
                tvStudentName?.text = resolvedName
                tvStudentId?.text = "ID: $displayId"
                tvStudentBelt?.text = card.beltRank
                tvStudentStatus?.text = card.status
                tvStudentPhone?.text = card.phone

                bindSummaryCards(studentId = displayId, studentName = resolvedName)

                if (needsGeneratedId && !isGeneratingStudentId) {
                    generateAndSaveStudentId(currentId.ifBlank { auth.currentUser?.uid ?: lookupKey })
                } else if (currentId.isNotBlank()) {
                    getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
                        .edit()
                        .putString("student_id", currentId)
                        .apply()
                }
            },
            onError = { messageOrError: Any? ->
                if (isFinishing || isDestroyed) return@findStudentForCard
                val errorMessage = when (messageOrError) {
                    is Throwable -> messageOrError.localizedMessage
                    else -> messageOrError?.toString()
                } ?: "Failed to load student dashboard"

                val fallbackName = auth.currentUser?.email ?: "Student"
                tvStudentName?.text = fallbackName
                tvStudentId?.text = "ID: $lookupKey"
                bindSummaryCards(studentId = lookupKey, studentName = fallbackName)
                Toast.makeText(this, errorMessage, Toast.LENGTH_SHORT).show()
            }
        )
    }

    private fun generateAndSaveStudentId(docOrLookupKey: String) {
        if (docOrLookupKey.isBlank()) return
        isGeneratingStudentId = true

        val year = Calendar.getInstance().get(Calendar.YEAR)
        val counterRef = db.collection("counters").document("student_id_counter_$year")

        db.runTransaction { transaction ->
            val snapshot = transaction.get(counterRef)
            val currentSeq = (snapshot.getLong("lastSequence") ?: 0L) + 1L
            transaction.set(
                counterRef,
                mapOf(
                    "year" to year,
                    "lastSequence" to currentSeq
                ),
                SetOptions.merge()
            )
            String.format(Locale.US, "NSKA-%d-%04d", year, currentSeq)
        }.addOnSuccessListener { generatedId ->
            isGeneratingStudentId = false
            if (isFinishing || isDestroyed) return@addOnSuccessListener

            activeStudentLookupKey = generatedId
            tvStudentId?.text = "ID: $generatedId"
            getSharedPreferences("academy_prefs", Context.MODE_PRIVATE)
                .edit()
                .putString("student_id", generatedId)
                .apply()

            val targetDocId = auth.currentUser?.uid?.takeIf { it.isNotBlank() } ?: docOrLookupKey
            db.collection("students").document(targetDocId)
                .set(
                    mapOf(
                        "studentId" to generatedId,
                        "student_id" to generatedId
                    ),
                    SetOptions.merge()
                )
        }.addOnFailureListener {
            isGeneratingStudentId = false
        }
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
